package levelzombies.dawn;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.hostage.Hostages;
import levelzombies.mob.ModMobs;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 구름 위의 버려진 예배당. [여명의 종]을 울리면 하늘에 나타나고, 한 세계에 하나만 있다.
 * 불려 온 사람은 이기거나 쓰러질 때까지 머문다. 끝나면 종을 울린 자리로 돌아가고 예배당은 사라진다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Chapel extends SavedData {
    private enum State {
        /** 빛기둥이 사람들을 들어 올린다. */
        LIFTING,
        /** 교주를 기다린다. */
        WAITING, FIGHT,
        /** 이겼다. 잠시 뒤에 돌려보낸다. */
        DONE
    }

    /** 종을 울렸을 때의 대답 */
    enum Answer {CALLED, NOT_HERE, NO_SKY, PEACEFUL, BUSY}

    private static final String ID = "levelzombies_chapel";
    private static final String RETURN = "LevelZombiesDawnReturn";
    /** 발을 딛는 높이. 구름보다 높다. */
    private static final int HEIGHT = 240;
    private static final int HIGHEST_CALLER = 200;
    /** 이만큼 내려가면 스스로 올라올 수 없다. */
    private static final double LEDGE = 2.5;
    private static final int REACH = 24;
    private static final int DEPTH = 15;
    private static final int TOP = 24;
    private static final double CALL_RANGE = 6;
    private static final int LIFT_TICKS = 50;
    private static final int WAIT_TICKS = 50;
    private static final int EMPTY_TICKS = 60;
    private static final int DONE_TICKS = 500;
    private static final double ENTRANCE = -9.5;
    private static final float FALL_DAMAGE = 4;
    private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    @Nullable
    private static Map<BlockPos, BlockState> plan;

    @Nullable
    private BlockPos center;
    private State state = State.LIFTING;
    private int time;
    private int emptyTicks;
    @Nullable
    private UUID priest;
    /** 불려 온 사람과 돌아갈 자리 */
    private final Map<UUID, Vec3> guests = new HashMap<>();
    /** 신자가 데려온 주민들. 예배당이 열리면 제단 앞에서 기도하고 있다. */
    private final List<CompoundTag> converts = new ArrayList<>();

    public static Chapel of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Chapel::load, Chapel::new, ID);
    }

    // ---- 설계도 ----

    private static Map<BlockPos, BlockState> plan() {
        if (plan != null) return plan;
        JsonObject file;
        try (InputStreamReader reader = new InputStreamReader(LevelZombies.class.getResourceAsStream("/data/levelzombies/dawn/chapel.json"), StandardCharsets.UTF_8)) {
            file = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<BlockPos, BlockState> made = new HashMap<>();
        for (String kind : file.keySet()) {
            JsonArray cells = file.getAsJsonArray(kind);
            for (int i = 0; i < cells.size(); i += 3) made.put(new BlockPos(cells.get(i).getAsInt(), cells.get(i + 1).getAsInt(), cells.get(i + 2).getAsInt()), block(kind));
        }
        return plan = made;
    }

    private static BlockState block(String kind) {
        return switch (kind) {
            case "floor" -> Blocks.POLISHED_ANDESITE.defaultBlockState();
            case "brick" -> Blocks.STONE_BRICKS.defaultBlockState();
            case "cracked" -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            case "mossy" -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            case "rock" -> Blocks.ANDESITE.defaultBlockState();
            case "cloud" -> Blocks.WHITE_WOOL.defaultBlockState();
            case "carpet" -> Blocks.RED_TERRACOTTA.defaultBlockState();
            case "trim" -> Blocks.YELLOW_TERRACOTTA.defaultBlockState();
            case "gold" -> Blocks.GOLD_BLOCK.defaultBlockState();
            case "marble" -> Blocks.QUARTZ_BRICKS.defaultBlockState();
            case "pillar" -> Blocks.QUARTZ_PILLAR.defaultBlockState();
            case "pew" -> Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            case "lamp" -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            case "candle" -> Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
            case "rubble" -> Blocks.STONE_BRICK_SLAB.defaultBlockState();
            case "moss" -> Blocks.MOSS_CARPET.defaultBlockState();
            case "glass_white" -> Blocks.WHITE_STAINED_GLASS.defaultBlockState();
            case "glass_yellow" -> Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
            case "glass_orange" -> Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
            case "glass_pink" -> Blocks.PINK_STAINED_GLASS.defaultBlockState();
            case "glass_magenta" -> Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
            case "light" -> Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14);
            default -> throw new IllegalArgumentException("모르는 예배당 블록: " + kind);
        };
    }

    // ---- 짓기와 치우기 ----

    public boolean stands() {
        return center != null;
    }

    @Nullable
    public BlockPos center() {
        return center;
    }

    /** 하늘에 다른 것이 있으면 짓지 않는다. center는 발을 딛는 칸이다. */
    public boolean build(ServerLevel level, BlockPos center) {
        if (this.center != null) return false;
        for (BlockPos cell : plan().keySet()) if (!level.isEmptyBlock(center.offset(cell))) return false;
        this.center = center;
        state = State.LIFTING;
        time = 0;
        emptyTicks = 0;
        priest = null;
        guests.clear();
        // 촛불과 카펫은 받치는 블록이 먼저 있어야 한다.
        plan().entrySet().stream().sorted(Comparator.comparingInt(cell -> cell.getKey().getY())).forEach(cell -> level.setBlock(center.offset(cell.getKey()), cell.getValue(), UPDATE));
        setDirty();
        return true;
    }

    /** 남은 사람을 모두 돌려보내고 치운다. */
    public void remove(ServerLevel level) {
        if (center == null) return;
        if (priest != null && level.getEntity(priest) instanceof DawnPriest one) one.leave();
        for (UUID guest : List.copyOf(guests.keySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(guest);
            if (player != null) sendBack(player);
        }
        Hostages.sweep(level, new AABB(center).inflate(REACH, TOP, REACH));
        BlockPos old = center;
        center = null;
        guests.clear();
        plan().keySet().stream().sorted((a, b) -> b.getY() - a.getY()).forEach(cell -> level.setBlock(old.offset(cell), Blocks.AIR.defaultBlockState(), UPDATE));
        setDirty();
    }

    public void convert(CompoundTag villager) {
        converts.add(villager);
        setDirty();
    }

    /** 가장 먼저 온 주민. 없으면 null */
    @Nullable
    public CompoundTag takeConvert() {
        if (converts.isEmpty()) return null;
        setDirty();
        return converts.remove(0);
    }

    /** 이 교주가 지금 여기서 싸우고 있는가 */
    boolean hosts(DawnPriest one) {
        return stands() && one.getUUID().equals(priest);
    }

    private Vec3 stage() {
        return Vec3.atBottomCenterOf(center);
    }

    // ---- 부르기와 돌려보내기 ----

    static Answer call(ServerLevel level, Player caller) {
        if (level.dimension() != Level.OVERWORLD || caller.getY() > HIGHEST_CALLER) return Answer.NOT_HERE;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return Answer.PEACEFUL;
        Chapel chapel = of(level);
        // 모두 나가 버린 예배당은 치우고 새로 짓는다.
        if (chapel.stands() && chapel.state != State.LIFTING && chapel.present(level).isEmpty()) chapel.remove(level);
        if (chapel.stands()) return Answer.BUSY;
        if (!level.canSeeSky(caller.blockPosition().above())) return Answer.NO_SKY;
        if (!chapel.build(level, new BlockPos(caller.getX(), HEIGHT, caller.getZ()))) return Answer.NO_SKY;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.distanceTo(caller) < CALL_RANGE) chapel.invite(player);
        }
        Network.vision(caller, Vision.at(Kind.LIFT, -1, caller.position(), 0));
        ModSounds.playAt(level, caller.position(), ModSounds.DAWN_HANDBELL, 3, 0.9F);
        ModSounds.playAt(level, caller.position(), ModSounds.DAWN_DESCEND, 2, 1.2F);
        return Answer.CALLED;
    }

    void invite(ServerPlayer player) {
        guests.put(player.getUUID(), player.position());
        CompoundTag back = new CompoundTag();
        back.putDouble("X", player.getX());
        back.putDouble("Y", player.getY());
        back.putDouble("Z", player.getZ());
        player.getPersistentData().put(RETURN, back);
        setDirty();
    }

    private void lift(ServerPlayer player, int index) {
        Vec3 stage = stage();
        player.stopRiding();
        player.teleportTo((ServerLevel) player.level, stage.x + (index % 2 == 0 ? 1 : -1) * (index + 1) / 2 * 1.5, stage.y, stage.z + ENTRANCE, 0, 0);
        player.fallDistance = 0;
    }

    private static void sendBack(ServerPlayer player) {
        CompoundTag back = player.getPersistentData().getCompound(RETURN);
        if (back.isEmpty()) return;
        player.getPersistentData().remove(RETURN);
        ServerLevel level = player.getServer().overworld();
        player.teleportTo(level, back.getDouble("X"), back.getDouble("Y"), back.getDouble("Z"), player.getYRot(), 0);
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        ModSounds.playAt(level, player.position(), ModSounds.DAWN_DESCEND, 1, 1.2F);
    }

    // ---- 싸움 ----

    private List<ServerPlayer> present(ServerLevel level) {
        List<ServerPlayer> found = new ArrayList<>();
        for (UUID guest : guests.keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(guest);
            if (player != null && player.isAlive() && player.level == level) found.add(player);
        }
        return found;
    }

    void tick(ServerLevel level) {
        if (center == null || !level.isLoaded(center)) return;
        time++;
        List<ServerPlayer> present = present(level);
        switch (state) {
            case LIFTING -> {
                if (time < LIFT_TICKS) return;
                for (int i = 0; i < present.size(); i++) lift(present.get(i), i);
                next(State.WAITING);
            }
            case WAITING -> {
                catchFallen(present);
                if (time >= WAIT_TICKS) welcome(level);
            }
            case FIGHT -> {
                catchFallen(present);
                emptyTicks = present.isEmpty() ? emptyTicks + 1 : 0;
                boolean gone = priest == null || level.getEntity(priest) == null && time > 20 && !present.isEmpty();
                if (emptyTicks > EMPTY_TICKS || gone) remove(level);
            }
            case DONE -> {
                catchFallen(present);
                if (time > DONE_TICKS || present.isEmpty()) remove(level);
            }
        }
    }

    private void next(State state) {
        this.state = state;
        time = 0;
        setDirty();
    }

    private void welcome(ServerLevel level) {
        DawnPriest star = ModMobs.DAWN_PRIEST.get().create(level);
        if (star == null) return;
        star.descend(stage(), true);
        level.addFreshEntity(star);
        priest = star.getUUID();
        next(State.FIGHT);
    }

    /** 구름 밖으로 떨어지면 빛이 붙잡아 다시 올려놓는다. */
    private void catchFallen(List<ServerPlayer> present) {
        Vec3 stage = stage();
        for (ServerPlayer player : present) {
            if (player.isSpectator() || player.getY() > stage.y - LEDGE && player.position().subtract(stage).horizontalDistance() < REACH + 4) continue;
            lift(player, 0);
            player.hurt(DamageSource.FALL, FALL_DAMAGE);
            ModSounds.playAt(player.level, player.position(), ModSounds.DAWN_DESCEND, 1.5F, 1.3F);
        }
    }

    /** 신이 하늘로 돌아갔다. */
    void finish() {
        if (state != State.FIGHT) return;
        next(State.DONE);
        priest = null;
    }

    // ---- 게임의 일 ----

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) of(level).tick(level);
    }

    /** 싸우다 쓰러지면 안식의 말을 듣고, 가진 것은 종을 울린 땅으로 돌아간다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayer player) || !(player.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        Chapel chapel = of(level);
        Vec3 back = chapel.guests.get(player.getUUID());
        if (back == null || !chapel.stands()) return;
        event.getDrops().forEach(item -> {
            item.setPos(back.x, back.y + 0.5, back.z);
            item.setDeltaMovement(Vec3.ZERO);
        });
        chapel.guests.remove(player.getUUID());
        chapel.setDirty();
        Network.vision(player, Vision.at(Kind.SAY, -1, player.position(), Line.DEATH.ordinal()));
        player.sendMessage(new TranslatableComponent("message.levelzombies.chapel.items", (int) back.x, (int) back.y, (int) back.z), Util.NIL_UUID);
    }

    /** 나갔다 들어온 사이에 예배당이 사라졌으면 땅으로 돌려보낸다. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !player.getPersistentData().contains(RETURN)) return;
        Chapel chapel = of(player.getServer().overworld());
        if (!chapel.stands() || !chapel.guests.containsKey(player.getUUID())) sendBack(player);
    }

    /** 예배당의 블록인가. 부수거나 놓을 수 없다. */
    public static boolean covers(LevelAccessor world, BlockPos pos) {
        if (!(world instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return false;
        BlockPos center = of(level).center;
        if (center == null) return false;
        BlockPos gap = pos.subtract(center);
        return gap.getY() >= -DEPTH && gap.getY() <= TOP && Math.abs(gap.getX()) <= REACH && Math.abs(gap.getZ()) <= REACH;
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (covers(event.getWorld(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (covers(event.getWorld(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (event.getTarget() instanceof BlockHitResult hit && covers(event.getWorld(), hit.getBlockPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> covers(event.getWorld(), pos));
    }

    // ---- 저장 ----

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag taken = new ListTag();
        taken.addAll(converts);
        tag.put("Converts", taken);
        if (center == null) return tag;
        tag.put("Center", NbtUtils.writeBlockPos(center));
        tag.putString("State", state.name());
        if (priest != null) tag.putUUID("Priest", priest);
        ListTag list = new ListTag();
        guests.forEach((guest, back) -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Id", guest);
            one.putDouble("X", back.x);
            one.putDouble("Y", back.y);
            one.putDouble("Z", back.z);
            list.add(one);
        });
        tag.put("Guests", list);
        return tag;
    }

    private static Chapel load(CompoundTag tag) {
        Chapel chapel = new Chapel();
        for (Tag taken : tag.getList("Converts", Tag.TAG_COMPOUND)) chapel.converts.add((CompoundTag) taken);
        if (!tag.contains("Center")) return chapel;
        chapel.center = NbtUtils.readBlockPos(tag.getCompound("Center"));
        chapel.state = State.valueOf(tag.getString("State"));
        if (tag.hasUUID("Priest")) chapel.priest = tag.getUUID("Priest");
        for (Tag guest : tag.getList("Guests", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) guest;
            chapel.guests.put(one.getUUID("Id"), new Vec3(one.getDouble("X"), one.getDouble("Y"), one.getDouble("Z")));
        }
        return chapel;
    }
}
