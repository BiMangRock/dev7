package levelzombies.jack;

import net.minecraft.core.registries.BuiltInRegistries;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.growth.Deeds;
import levelzombies.mob.ModMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 밤에 평원에 생기는 서커스 천막. 한 세계에 하나만 있고, 낮이 되면 사라지면서 땅을 원래대로 돌려놓는다.
 * 안으로 들어가면 문이 닫히고 공연이 시작된다. 이기거나 져야 열린다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class CircusTent extends SavedData {
    private enum State {
        /** 비어 있다. 누가 들어오면 시작한다. */
        OPEN,
        SHOW,
        /** 잭을 이겼다. */
        DONE
    }

    /** 초대장을 썼을 때의 대답 */
    enum Answer {INVITED, NO_TENT, NOT_NOW, BUILT}

    private static final String ID = "levelzombies_circus";
    /** 천막이 차지하는 상자. 가운데 바닥에서 잰다. */
    private static final int REACH = 15;
    private static final int DEPTH = 5;
    private static final int TOP = 20;
    private static final int SPAN = REACH * 2 + 1;
    private static final int HEIGHT = DEPTH + TOP + 1;
    private static final int DOOR_HEIGHT = 4;
    private static final int DOOR_Z = -13;

    private static final int CHECK_TICKS = 1200;
    /** 밤에 1분마다 생길 확률 %. 평평한 평원이어야 해서 실제로는 더 드물다. */
    private static final int CHANCE = 12;
    private static final int TRIES = 12;
    private static final int MIN_DISTANCE = 36;
    private static final int MAX_DISTANCE = 72;
    private static final int UNEVEN = 3;
    private static final double INSIDE = 10;
    private static final double INVITE_RANGE = 24;
    private static final int NIGHT = 13000;
    private static final int DAWN = 23000;
    private static final int EMPTY_TICKS = 60;
    private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    @Nullable
    private static Map<BlockPos, BlockState> plan;

    @Nullable
    private BlockPos center;
    private State state = State.OPEN;
    private boolean hard;
    @Nullable
    private UUID jack;
    private int emptyTicks;
    private int waitTicks;
    /** 원래 있던 블록. 0은 공기다. */
    private final List<BlockState> palette = new ArrayList<>();
    private int[] old = new int[0];

    public static CircusTent of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CircusTent::load, CircusTent::new, ID);
    }

    // ---- 설계도 ----

    private static Map<BlockPos, BlockState> plan() {
        if (plan != null) return plan;
        JsonObject file;
        try (InputStreamReader reader = new InputStreamReader(LevelZombies.class.getResourceAsStream("/data/levelzombies/circus/tent.json"), StandardCharsets.UTF_8)) {
            file = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<BlockPos, BlockState> made = new HashMap<>();
        for (String kind : file.keySet()) {
            JsonArray cells = file.getAsJsonArray(kind);
            for (int i = 0; i < cells.size(); i += 3) {
                BlockPos pos = new BlockPos(cells.get(i).getAsInt(), cells.get(i + 1).getAsInt(), cells.get(i + 2).getAsInt());
                made.put(pos, block(kind, pos));
            }
        }
        // 좀비가 생기지 않게 보이지 않는 빛을 띄운다.
        for (int x = -8; x <= 8; x += 8) {
            for (int z = -8; z <= 8; z += 8) made.putIfAbsent(new BlockPos(x, 5, z), Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13));
        }
        return plan = made;
    }

    private static BlockState block(String kind, BlockPos pos) {
        return switch (kind) {
            case "red" -> Blocks.RED_WOOL.defaultBlockState();
            case "white" -> Blocks.WHITE_WOOL.defaultBlockState();
            case "gold" -> Blocks.YELLOW_CONCRETE.defaultBlockState();
            case "blue" -> Blocks.BLUE_WOOL.defaultBlockState();
            case "sand" -> Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            case "path" -> Blocks.COARSE_DIRT.defaultBlockState();
            case "plank" -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case "curb" -> Blocks.CRIMSON_SLAB.defaultBlockState();
            // 관객은 모두 무대를 본다.
            case "pumpkin" -> Blocks.JACK_O_LANTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.getNearest(-pos.getX(), 0, -pos.getZ()));
            case "door" -> Blocks.AIR.defaultBlockState();
            default -> throw new IllegalArgumentException("모르는 천막 블록: " + kind);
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

    private static int index(int x, int y, int z) {
        return ((y + DEPTH) * SPAN + z + REACH) * SPAN + x + REACH;
    }

    private static boolean isInRing(int x, int z) {
        return x * x + z * z <= REACH * REACH;
    }

    /** center는 무대 가운데 바닥 바로 위의 칸이다. */
    public void build(ServerLevel level, BlockPos center) {
        this.center = center;
        state = State.OPEN;
        hard = false;
        jack = null;
        waitTicks = 0;
        palette.clear();
        palette.add(Blocks.AIR.defaultBlockState());
        old = new int[SPAN * SPAN * HEIGHT];
        Map<BlockState, Integer> known = new HashMap<>();
        known.put(palette.get(0), 0);
        BlockState fill = Blocks.DIRT.defaultBlockState();
        forEachCell((x, y, z) -> {
            BlockPos pos = center.offset(x, y, z);
            BlockState now = level.getBlockState(pos);
            old[index(x, y, z)] = known.computeIfAbsent(now, key -> {
                palette.add(key);
                return palette.size() - 1;
            });
            BlockState wanted = plan().get(new BlockPos(x, y, z));
            if (wanted == null) wanted = y >= 0 ? Blocks.AIR.defaultBlockState() : now.canBeReplaced() ? fill : now;
            if (wanted != now) level.setBlock(pos, wanted, UPDATE);
        });
        setDirty();
        ModSounds.playAt(level, stage(), ModSounds.JACK_CHEER, 4, 1);
        level.sendParticles(ParticleTypes.FIREWORK, stage().x, stage().y + TOP, stage().z, 80, 3, 1, 3, 0.2);
    }

    /** 땅을 원래대로 돌려놓는다. */
    public void remove(ServerLevel level) {
        if (center == null) return;
        BlockPos center = this.center;
        this.center = null;
        // 아래에서부터 되돌려야 풀과 꽃이 떨어지지 않는다.
        forEachCell((x, y, z) -> {
            BlockPos pos = center.offset(x, y, z);
            BlockState before = palette.get(old[index(x, y, z)]);
            if (level.getBlockState(pos) != before) level.setBlock(pos, before, UPDATE);
        });
        palette.clear();
        old = new int[0];
        setDirty();
        level.sendParticles(ParticleTypes.CLOUD, center.getX() + 0.5, center.getY() + 5, center.getZ() + 0.5, 300, 7, 5, 7, 0.05);
        level.playSound(null, center, ModSounds.JACK_VANISH, SoundSource.HOSTILE, 4, 0.8F);
    }

    private interface Cell {
        void visit(int x, int y, int z);
    }

    private static void forEachCell(Cell cell) {
        for (int y = -DEPTH; y <= TOP; y++) {
            for (int z = -REACH; z <= REACH; z++) {
                for (int x = -REACH; x <= REACH; x++) if (isInRing(x, z)) cell.visit(x, y, z);
            }
        }
    }

    private void setDoor(ServerLevel level, boolean open) {
        if (center == null) return;
        for (int x = -1; x <= 1; x++) {
            for (int y = 0; y < DOOR_HEIGHT; y++) {
                level.setBlock(center.offset(x, y, DOOR_Z), open ? Blocks.AIR.defaultBlockState() : (x == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL).defaultBlockState(), UPDATE);
            }
        }
        level.playSound(null, center.offset(0, 0, DOOR_Z), ModSounds.JACK_TENT_DOOR,
                SoundSource.BLOCKS, 2, open ? 1.1F : 0.9F);
    }

    Vec3 stage() {
        return Vec3.atBottomCenterOf(center);
    }

    // ---- 자리 찾기 ----

    /** 사람이 놓은 블록이 없는 평평한 평원이면 짓는다. */
    public boolean buildNear(ServerLevel level, BlockPos around, int least, int most) {
        for (int i = 0; i < TRIES; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            double distance = least + level.getRandom().nextDouble() * (most - least);
            BlockPos place = findFloor(level, around.offset(BlockPos.containing(Math.cos(angle) * distance, 0, Math.sin(angle) * distance)));
            if (place == null) continue;
            build(level, place);
            return true;
        }
        return false;
    }

    @Nullable
    private static BlockPos findFloor(ServerLevel level, BlockPos middle) {
        if (!level.hasChunksAt(middle.offset(-REACH, 0, -REACH), middle.offset(REACH, 0, REACH))) return null;
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = -REACH; x <= REACH; x += 3) {
            for (int z = -REACH; z <= REACH; z += 3) {
                if (!isInRing(x, z)) continue;
                int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, middle.getX() + x, middle.getZ() + z);
                low = Math.min(low, height);
                high = Math.max(high, height);
            }
        }
        if (high - low > UNEVEN) return null;
        BlockPos center = new BlockPos(middle.getX(), high, middle.getZ());
        Holder<Biome> biome = level.getBiome(center);
        if (!biome.is(Biomes.PLAINS) && !biome.is(Biomes.SUNFLOWER_PLAINS)) return null;
        boolean[] natural = {true};
        forEachCell((x, y, z) -> {
            if (natural[0] && !isNatural(level.getBlockState(center.offset(x, y, z)))) natural[0] = false;
        });
        return natural[0] ? center : null;
    }

    private static boolean isNatural(BlockState block) {
        return block.isAir() || block.is(BlockTags.DIRT) || block.is(BlockTags.SAND) || block.is(BlockTags.BASE_STONE_OVERWORLD) || block.is(Blocks.GRAVEL)
                || block.is(BlockTags.FLOWERS) || block.is(Blocks.SNOW) || block.is(BlockTags.COAL_ORES) || block.is(BlockTags.IRON_ORES) || block.is(BlockTags.COPPER_ORES)
                || block.getFluidState().isEmpty() && block.canBeReplaced();
    }

    // ---- 공연 ----

    private static boolean isNight(Level level) {
        long time = level.getDayTime() % 24000;
        return time >= NIGHT && time < DAWN;
    }

    private List<ServerPlayer> guests(ServerLevel level, double range) {
        Vec3 stage = stage();
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()
                && player.getY() > stage.y - 2 && player.getY() < stage.y + TOP && player.position().subtract(stage).horizontalDistance() < range).toList();
    }

    void tick(ServerLevel level, int passed) {
        if (center == null || !level.isLoaded(center)) return;
        switch (state) {
            case OPEN -> {
                List<ServerPlayer> guests = guests(level, INSIDE);
                for (ServerPlayer guest : guests) Deeds.award(guest, "circus_tent");
                if (!isNight(level)) remove(level);
                else if (level.getDifficulty() != Difficulty.PEACEFUL && guests.stream().anyMatch(player -> !player.isCreative()) && (waitTicks -= passed) <= 0) open(level);
            }
            case SHOW -> watch(level, passed);
            case DONE -> {
                if (!isNight(level)) remove(level);
            }
        }
    }

    /** 문을 닫고 공연을 시작한다. */
    void open(ServerLevel level) {
        Jack star = (hard ? ModMobs.HARD_JACK : ModMobs.JACK).get().create(level);
        if (star == null) return;
        Vec3 stage = stage();
        star.enterTent(stage);
        star.moveTo(stage.x, stage.y, stage.z, 180, 0);
        star.yBodyRot = star.yHeadRot = 180;
        star.start(Jack.Action.BOW);
        level.addFreshEntity(star);
        jack = star.getUUID();
        emptyTicks = 0;
        state = State.SHOW;
        setDoor(level, false);
        // 문턱에 걸친 사람은 안으로 들인다.
        for (ServerPlayer player : guests(level, REACH)) {
            if (player.getZ() < stage.z + DOOR_Z + 2) player.teleportTo(stage.x, stage.y, stage.z + DOOR_Z + 3);
            player.displayClientMessage(Component.translatable("message.levelzombies.circus." + (hard ? "start_hard" : "start")), true);
        }
        setDirty();
    }

    private void watch(ServerLevel level, int passed) {
        Entity star = jack == null ? null : level.getEntity(jack);
        if (guests(level, REACH).isEmpty()) emptyTicks += passed;
        else emptyTicks = 0;
        if (star != null && emptyTicks < EMPTY_TICKS) return;
        // 모두 쓰러졌거나 나갔다. 잭도 웃으며 사라지고 다시 들어올 수 있다.
        if (star == null && emptyTicks == 0 && !level.isLoaded(center.offset(REACH, 0, REACH))) return;
        if (star instanceof Jack one) one.leave();
        state = State.OPEN;
        waitTicks = EMPTY_TICKS;
        setDoor(level, true);
        setDirty();
    }

    /** 잭이 쓰러졌다. */
    void finish(ServerLevel level) {
        if (state != State.SHOW) return;
        state = State.DONE;
        hard = false;
        setDoor(level, true);
        ModSounds.playAt(level, stage(), ModSounds.JACK_CHEER, 3, 1);
        setDirty();
    }

    Answer invite(ServerLevel level, Player player) {
        if (center == null) {
            if (!player.isCreative()) return Answer.NO_TENT;
            // 만든 것을 시험해 볼 수 있게 크리에이티브에서는 바로 앞에 세운다.
            BlockPos front = player.blockPosition().offset(BlockPos.containing(Vec3.directionFromRotation(0, player.getYRot()).scale(REACH + 6)));
            if (!isNight(level)) return Answer.NOT_NOW;
            BlockPos floor = new BlockPos(front.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, front.getX(), front.getZ()), front.getZ());
            build(level, floor);
            return Answer.BUILT;
        }
        if (player.position().distanceTo(stage()) > INVITE_RANGE) return Answer.NO_TENT;
        if (!isNight(level) || state == State.SHOW) return Answer.NOT_NOW;
        hard = true;
        state = State.OPEN;
        waitTicks = 40;
        setDirty();
        return Answer.INVITED;
    }

    // ---- 게임의 일 ----

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 10 != 0) return;
        CircusTent tent = of(level);
        tent.tick(level, 10);
        // 다른 보스와 같은 틱에 몰리지 않게 어긋나게 센다.
        if (tent.stands() || level.getGameTime() % CHECK_TICKS != 900 || !isNight(level) || level.getDayTime() % 24000 > 20000) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isSpectator() && level.getRandom().nextInt(100) < CHANCE && tent.buildNear(level, player.blockPosition(), MIN_DISTANCE, MAX_DISTANCE)) return;
        }
    }

    /** 천막이 차지한 곳인가. 되돌려 놓을 자리라서 부수거나 놓을 수 없다. */
    public static boolean covers(LevelAccessor world, BlockPos pos) {
        if (!(world instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return false;
        BlockPos center = of(level).center;
        if (center == null) return false;
        BlockPos gap = pos.subtract(center);
        return gap.getY() >= -DEPTH && gap.getY() <= TOP && Math.abs(gap.getX()) <= REACH && Math.abs(gap.getZ()) <= REACH && isInRing(gap.getX(), gap.getZ());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (covers(event.getLevel(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (covers(event.getLevel(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        if (event.getTarget() instanceof BlockHitResult hit && covers(event.getLevel(), hit.getBlockPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> covers(event.getLevel(), pos));
    }

    // ---- 저장 ----

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (center == null) return tag;
        tag.put("Center", NbtUtils.writeBlockPos(center));
        tag.putString("State", state.name());
        tag.putBoolean("Hard", hard);
        if (jack != null) tag.putUUID("Jack", jack);
        ListTag states = new ListTag();
        palette.forEach(block -> states.add(NbtUtils.writeBlockState(block)));
        tag.put("Palette", states);
        tag.putIntArray("Old", old);
        return tag;
    }

    private static CircusTent load(CompoundTag tag) {
        CircusTent tent = new CircusTent();
        if (!tag.contains("Center")) return tent;
        tent.center = NbtUtils.readBlockPos(tag.getCompound("Center"));
        tent.state = State.valueOf(tag.getString("State"));
        tent.hard = tag.getBoolean("Hard");
        if (tag.hasUUID("Jack")) tent.jack = tag.getUUID("Jack");
        for (Tag block : tag.getList("Palette", Tag.TAG_COMPOUND)) tent.palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) block));
        tent.old = tag.getIntArray("Old");
        return tent;
    }
}
