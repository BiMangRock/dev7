package levelzombies.nemesis;

import levelzombies.bounty.Badge;
import levelzombies.bounty.BountyBoard;
import levelzombies.bounty.Guide;
import levelzombies.bounty.Rank;
import levelzombies.data.KeptZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import levelzombies.moon.Horde;
import levelzombies.moon.RedMoon;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 사람마다 한 마리뿐인 숙적의 기록. 오버월드에 하나만 있고, 숙적이 멀리 있어도 날짜를 센다. */
public final class Nemeses extends SavedData {
    /** 한 단계마다 오르는 레벨 */
    private static final int LEVELS = 4;
    /** 만난 날부터 쳐들어오기까지와, 이기고 간 뒤 쉬었다가 다시 오기까지의 날 */
    private static final int FIRST = 2, REST = 3;

    /** 한 사람과 숙적 사이의 일 */
    public static final class Feud {
        public final UUID player;
        String name = "";
        /** 숙적의 번호와 별명 */
        UUID zombie;
        int alias;
        int token;
        /** 되어야 할 단계. 멀리 있는 몸은 불러왔을 때 따라잡는다. */
        int stage;
        long met;
        /** 쳐들어오는 날 */
        long due;
        boolean lettered;
        /** 세계에 몸이 없는가. 사람이 가까이 오면 있던 자리에서 다시 나온다. */
        boolean stored;
        private String type = "minecraft:zombie";
        private CompoundTag body = new CompoundTag();
        ResourceLocation world = Level.OVERWORLD.location();
        BlockPos home = BlockPos.ZERO;

        private Feud(UUID player, UUID zombie) {
            this.player = player;
            this.zombie = zombie;
        }

        public UUID zombie() {
            return zombie;
        }

        public int stage() {
            return stage;
        }

        public long due() {
            return due;
        }

        public boolean lettered() {
            return lettered;
        }

        public boolean stored() {
            return stored;
        }

        /** 칼론 */
        public Component foe() {
            return new TranslatableComponent("levelzombies.bounty.name." + alias);
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Player", player);
            tag.putString("Name", name);
            tag.putUUID("Zombie", zombie);
            tag.putInt("Alias", alias);
            tag.putInt("Token", token);
            tag.putInt("Stage", stage);
            tag.putLong("Met", met);
            tag.putLong("Due", due);
            tag.putBoolean("Lettered", lettered);
            tag.putBoolean("Stored", stored);
            tag.putString("Type", type);
            tag.put("Body", body);
            tag.putString("World", world.toString());
            tag.putLong("Home", home.asLong());
            return tag;
        }

        private static Feud load(CompoundTag tag) {
            Feud feud = new Feud(tag.getUUID("Player"), tag.getUUID("Zombie"));
            feud.name = tag.getString("Name");
            feud.alias = tag.getInt("Alias");
            feud.token = tag.getInt("Token");
            feud.stage = tag.getInt("Stage");
            feud.met = tag.getLong("Met");
            feud.due = tag.getLong("Due");
            feud.lettered = tag.getBoolean("Lettered");
            feud.stored = tag.getBoolean("Stored");
            feud.type = tag.getString("Type");
            feud.body = tag.getCompound("Body");
            ResourceLocation world = ResourceLocation.tryParse(tag.getString("World"));
            if (world != null) feud.world = world;
            feud.home = BlockPos.of(tag.getLong("Home"));
            return feud;
        }
    }

    private final Map<UUID, Feud> feuds = new HashMap<>();

    public static Nemeses get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Nemeses::load, Nemeses::new, "levelzombies_nemeses");
    }

    public static long today(MinecraftServer server) {
        return RedMoon.day(server.overworld().getDayTime());
    }

    @Nullable
    public Feud of(UUID player) {
        return feuds.get(player);
    }

    Collection<Feud> all() {
        return List.copyOf(feuds.values());
    }

    /** 이 몸이 정말 그 사람의 숙적이면 그 기록 */
    @Nullable
    Feud of(Zombie zombie, ZombieData data) {
        Feud feud = data.grudge.isNemesis() ? feuds.get(data.grudge.owner()) : null;
        return feud != null && feud.token == data.grudge.token() && feud.zombie.equals(zombie.getUUID()) ? feud : null;
    }

    // ---- 생기고 자라기 ----

    /** 이 좀비가 그 사람의 이름을 기억한다. */
    public Feud remember(ServerPlayer player, Zombie zombie, ZombieData data) {
        Horde.leave(zombie);
        if (data.bounty.rank() == Rank.NONE) data.bounty.raise(Rank.WANTED, zombie.getRandom());
        Feud feud = new Feud(player.getUUID(), zombie.getUUID());
        feud.name = player.getGameProfile().getName();
        feud.token = 1;
        feud.alias = data.bounty.badge(data.kind()).name();
        feud.met = today(player.getServer());
        feud.due = feud.met + FIRST;
        data.grudge.remember(feud.player, feud.name, feud.token, FlagStyle.of(data));
        feuds.put(feud.player, feud);
        zombie.setPersistenceRequired();
        KeptZombies.get(player.getServer()).update(zombie, data);
        ZombieStats.refresh(zombie, data);
        settle(feud, zombie);
        write(feud, zombie);
        return feud;
    }

    /** 하루가 지날 때마다 우두머리까지 자란다. 원한의 왕은 다시 이겨야 된다. */
    void grow(Feud feud, long today) {
        int wanted = (int) Math.max(0, Math.min(Grudge.LAST - 1, today - feud.met));
        if (feud.stage >= wanted) return;
        feud.stage = wanted;
        setDirty();
    }

    /** 몸이 기록을 따라잡는다. */
    void catchUp(Feud feud, Zombie zombie, ZombieData data) {
        while (data.grudge.stage() < feud.stage && zombie.isAlive()) {
            data.grudge.rise();
            for (int i = 0; i < LEVELS; i++) Growth.levelUp(zombie, data);
            if (data.grudge.stage() == 1 || data.grudge.stage() == Grudge.LAST) data.grudge.learn();
            int lv = data.grudge.stage() == Grudge.LAST ? 3 : 2;
            for (Lesson lesson : data.grudge.lessons()) data.setAbility(lesson.ability(), Math.max(lv, data.ownLevel(lesson.ability())));
            data.grudge.setFlag(FlagStyle.of(data));
            ZombieStats.refresh(zombie, data);
            zombie.setHealth(zombie.getMaxHealth());
            if (zombie.tickCount > 0) Stage.show(Scene.NEMESIS, zombie, data.grudge.stage(), Moment.RISE.ordinal());
            write(feud, zombie);
        }
    }

    /** 이름의 주인을 또 쓰러뜨렸다. 찾아와서 이겼거나 이미 우두머리면 원한의 왕이 된다. */
    void triumph(Feud feud, boolean raiding, long today) {
        if (raiding || feud.stage >= Grudge.LAST - 1) feud.stage = Grudge.LAST;
        rest(feud, today);
    }

    /** 이틀 쉬고 그다음 날에 다시 온다. */
    void rest(Feud feud, long today) {
        feud.due = today + REST;
        feud.lettered = false;
        setDirty();
    }

    void put(Feud feud, long due, boolean lettered) {
        if (feud.due == due && feud.lettered == lettered) return;
        feud.due = due;
        feud.lettered = lettered;
        setDirty();
    }

    public void end(Feud feud) {
        feuds.remove(feud.player, feud);
        setDirty();
    }

    // ---- 몸 ----

    /** 지금 불러와져 있는 몸. 없으면 null */
    @Nullable
    static Zombie find(MinecraftServer server, Feud feud) {
        for (ServerLevel level : server.getAllLevels()) if (level.getEntity(feud.zombie) instanceof Zombie zombie && zombie.isAlive()) return zombie;
        return null;
    }

    /** 사는 곳을 적는다. */
    void settle(Feud feud, Zombie zombie) {
        feud.world = zombie.level.dimension().location();
        feud.home = zombie.blockPosition();
        feud.stored = false;
        setDirty();
    }

    /** 불러오지 못할 때 다시 만들 수 있게 몸을 적어 둔다. */
    void write(Feud feud, Zombie zombie) {
        feud.type = EntityType.getKey(zombie.getType()).toString();
        feud.body = zombie.saveWithoutId(new CompoundTag());
        setDirty();
    }

    /** 평화로움처럼 다른 까닭으로 사라졌다. 짐은 그때 모두 쏟았으므로 비워 둔다. */
    void lose(Feud feud, Zombie zombie) {
        write(feud, zombie);
        feud.body.getCompound("ForgeCaps").getCompound("levelzombies:data").remove("Stomach");
        feud.stored = true;
    }

    /** 삼킨 짐까지 그대로 가지고 살던 곳으로 물러난다. 전단과 길 안내는 이어진다. */
    void store(Feud feud, Zombie zombie, ZombieData data) {
        data.grudge.raiding = false;
        write(feud, zombie);
        data.stomach().empty();
        UUID next = UUID.randomUUID();
        MinecraftServer server = zombie.getServer();
        BountyBoard board = BountyBoard.get(server);
        board.move(zombie.getUUID(), next);
        board.place(next, feud.world, feud.home);
        Guide.move(zombie.getUUID(), next);
        feud.zombie = next;
        feud.token++;
        feud.stored = true;
        Stage.show(Scene.NEMESIS, zombie, 0, Moment.LEAVE.ordinal());
        if (zombie.getVehicle() != null) zombie.getVehicle().discard();
        zombie.discard();
        setDirty();
    }

    /** 적어 둔 몸을 그 자리에 다시 만든다. 불러오지 못한 옛 몸은 나중에 불러오면 사라진다. */
    @Nullable
    Zombie restore(Feud feud, ServerLevel level, Vec3 place) {
        if (!(EntityType.byString(feud.type).orElse(EntityType.ZOMBIE).create(level) instanceof Zombie zombie)) return null;
        CompoundTag tag = feud.body.copy();
        for (String key : new String[]{Entity.UUID_TAG, "Leash", "Passengers", "DeathTime", "FallDistance", "Motion"}) tag.remove(key);
        tag.putShort("Fire", (short) 0);
        zombie.load(tag);
        if (!feud.stored) {
            UUID next = UUID.randomUUID();
            BountyBoard.get(level.getServer()).move(feud.zombie, next);
            Guide.move(feud.zombie, next);
            feud.zombie = next;
            feud.token++;
        }
        zombie.setUUID(feud.zombie);
        zombie.moveTo(place.x, place.y, place.z, level.random.nextFloat() * 360, 0);
        ZombieData data = ZombieData.get(zombie);
        data.forgetHorse();
        data.grudge.setToken(feud.token);
        feud.stored = false;
        level.addFreshEntity(zombie);
        zombie.setHealth(zombie.getMaxHealth());
        setDirty();
        return zombie;
    }

    /** 살던 곳에 사람이 가까이 오면 다시 나온다. */
    void wake(Feud feud, MinecraftServer server, List<ServerPlayer> players) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registry.DIMENSION_REGISTRY, feud.world));
        if (level == null || !level.isLoaded(feud.home)) return;
        for (ServerPlayer player : players) {
            if (player.level != level || !player.isAlive() || player.isSpectator() || player.distanceToSqr(Vec3.atBottomCenterOf(feud.home)) > 48 * 48) continue;
            BlockPos place = feud.home;
            if (!level.noCollision(EntityType.ZOMBIE.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(place)))) place = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, place);
            restore(feud, level, Vec3.atBottomCenterOf(place));
            return;
        }
    }

    static void tell(ServerPlayer player, Component text, ChatFormatting color) {
        player.displayClientMessage(text.copy().withStyle(color), false);
    }

    /** 숙적의 별명. 수배된 이름과 같다. */
    public static Component alias(Badge badge) {
        return new TranslatableComponent("levelzombies.bounty.name." + badge.name());
    }

    // ---- 저장 ----

    private static Nemeses load(CompoundTag tag) {
        Nemeses nemeses = new Nemeses();
        for (Tag one : tag.getList("Feuds", Tag.TAG_COMPOUND)) {
            Feud feud = Feud.load((CompoundTag) one);
            nemeses.feuds.put(feud.player, feud);
        }
        return nemeses;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Feud feud : feuds.values()) list.add(feud.save());
        tag.put("Feuds", list);
        return tag;
    }
}
