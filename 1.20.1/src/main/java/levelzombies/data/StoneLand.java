package levelzombies.data;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.mob.StoneBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 메두사가 바라봐서 돌이 된 땅과 나무. 원래 블록을 적어 두었다가 그 메두사가 사라지면 바깥쪽부터 되돌린다.
 * 게임을 껐다 켜도 잊지 않도록 차원마다 저장한다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class StoneLand extends SavedData {
    private static final int UP = 4;
    private static final int DOWN = 4;
    private static final int MOST_LOGS = 160;
    private static final int MOST_LEAVES = 400;
    /** 잎이 이만큼은 달려 있어야 나무로 본다. 통나무로 지은 집은 건드리지 않는다. */
    private static final int LEAST_LEAVES = 6;
    /** 나무는 밑동부터 한 틱에 이만큼씩 돌이 된다. */
    private static final int TREE_SPEED = 14;
    private static final int RETURN_TICKS = 110;
    /** 옆 블록이 반응해서 풀이 떨어지거나 하지 않게 조용히 바꾼다. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Entry(BlockState before, BlockState stone, UUID by) {
    }

    private record Change(BlockPos pos, UUID by) {
    }

    private final Map<BlockPos, Entry> entries = new HashMap<>();
    /** 되돌릴 자리. 앞에서부터 되돌린다. */
    private final ArrayDeque<BlockPos> returning = new ArrayDeque<>();
    private int returnSpeed = 1;
    /** 아직 돌이 번지고 있는 나무 */
    private final ArrayDeque<Change> trees = new ArrayDeque<>();
    private final Set<BlockPos> planned = new HashSet<>();

    public static StoneLand get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(StoneLand::load, StoneLand::new, "levelzombies_stone_land");
    }

    public int size() {
        return entries.size();
    }

    // ---- 돌이 되기 ----

    /**
     * 눈길이 땅을 훑는다.
     *
     * @param near 이번에 훑는 거리의 시작
     * @param far  이번에 훑는 거리의 끝
     * @param cos  눈길이 벌어진 각의 코사인
     */
    public void sweep(ServerLevel level, LivingEntity medusa, Vec3 facing, double near, double far, double cos) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, medusa)) return;
        UUID by = medusa.getUUID();
        BlockPos feet = medusa.blockPosition();
        int reach = Mth.ceil(far);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance < near || distance >= far || distance > 1.5 && (x * facing.x + z * facing.z) / distance < cos) continue;
                BlockPos column = feet.offset(x, 0, z);
                if (!level.hasChunkAt(column) || level.isVillage(column)) continue;
                for (int y = UP; y >= -DOWN; y--) {
                    BlockPos pos = column.above(y);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || entries.containsKey(pos)) continue;
                    if (state.is(BlockTags.LOGS) || state.getBlock() instanceof LeavesBlock) {
                        // 잎만 보여도 그 나무가 통째로 돌이 된다.
                        BlockPos log = sees(level, medusa, pos) ? logOf(level, pos, state) : null;
                        if (log != null) tree(level, log, by);
                    } else if (stoneOf(level, pos, state) != null && isOpen(level, pos) && sees(level, medusa, pos)) {
                        change(level, pos, by);
                    }
                }
            }
        }
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (!level.getBlockState(next).isSolidRender(level, next)) return true;
        }
        return false;
    }

    /** 벽 너머의 땅은 바뀌지 않는다. */
    private static boolean sees(ServerLevel level, LivingEntity medusa, BlockPos pos) {
        // 비스듬히 보면 앞 땅에 가려지므로 윗면을 겨눈다.
        Vec3 eye = medusa.getEyePosition(), at = Vec3.atCenterOf(pos).add(0, 0.55, 0);
        var hit = level.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, medusa));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(at) < 4;
    }

    /** 이 블록이 변할 돌. 사람이 놓았을 법한 블록과 농작물은 null */
    @Nullable
    private static BlockState stoneOf(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (state.hasBlockEntity() || !state.getFluidState().isEmpty()) return null;
        if (block instanceof BushBlock) {
            boolean kept = block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock || block instanceof WaterlilyBlock;
            return kept ? null : StoneBlocks.PLANT.get().defaultBlockState();
        }
        if (state.is(BlockTags.LOGS)) {
            BlockState log = StoneBlocks.LOG.get().defaultBlockState();
            return state.hasProperty(RotatedPillarBlock.AXIS) ? log.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)) : log;
        }
        if (block instanceof LeavesBlock) return StoneBlocks.LEAVES.get().defaultBlockState();
        if (!state.is(BlockTags.DIRT) && !state.is(BlockTags.SAND) && !state.is(Blocks.GRAVEL) && !state.is(Blocks.CLAY) && !state.is(Blocks.SNOW_BLOCK)) return null;
        // 같은 자리는 언제나 같은 돌이 되게 자리로 고른다.
        int pick = Math.floorMod(Mth.getSeed(pos) >> 8, 20);
        return (pick < 11 ? Blocks.STONE : pick < 15 ? Blocks.COBBLESTONE : pick < 18 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
    }

    private boolean change(ServerLevel level, BlockPos pos, UUID by) {
        BlockState before = level.getBlockState(pos);
        if (entries.containsKey(pos)) return false;
        BlockState stone = stoneOf(level, pos, before);
        if (stone == null) return false;
        BlockPos kept = pos.immutable();
        entries.put(kept, new Entry(before, stone, by));
        level.setBlock(kept, stone, QUIET);
        setDirty();
        if (level.random.nextInt(4) == 0) dust(level, kept, stone);
        return true;
    }

    private static void dust(ServerLevel level, BlockPos pos, BlockState state) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.02);
    }

    /** 잎이 달린 통나무. 통나무까지의 거리가 줄어드는 쪽으로 따라간다. 사람이 놓은 잎이면 null */
    @Nullable
    private static BlockPos logOf(ServerLevel level, BlockPos pos, BlockState state) {
        while (!state.is(BlockTags.LOGS)) {
            if (!(state.getBlock() instanceof LeavesBlock) || state.getValue(LeavesBlock.PERSISTENT)) return null;
            int distance = state.getValue(LeavesBlock.DISTANCE);
            BlockPos nearer = null;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (!level.hasChunkAt(next)) continue;
                BlockState other = level.getBlockState(next);
                boolean closer = other.is(BlockTags.LOGS) ? distance == 1 : other.getBlock() instanceof LeavesBlock && other.getValue(LeavesBlock.DISTANCE) == distance - 1;
                if (closer) nearer = next;
            }
            if (nearer == null) return null;
            pos = nearer;
            state = level.getBlockState(pos);
        }
        return pos;
    }

    /** 이어진 통나무와 거기에 달린 잎을 모두 찾아 밑동부터 돌로 만든다. */
    private void tree(ServerLevel level, BlockPos start, UUID by) {
        if (planned.contains(start)) return;
        Set<BlockPos> logs = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        logs.add(start.immutable());
        open.add(start.immutable());
        while (!open.isEmpty() && logs.size() < MOST_LOGS) {
            BlockPos at = open.poll();
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (logs.contains(next) || !level.hasChunkAt(next) || !level.getBlockState(next).is(BlockTags.LOGS)) continue;
                logs.add(next.immutable());
                open.add(next.immutable());
            }
        }
        // 잎은 통나무까지의 거리를 알고 있다. 거리가 맞는 잎만 모으면 옆 나무의 잎은 따라오지 않는다.
        Set<BlockPos> leaves = new HashSet<>();
        List<BlockPos> edge = new ArrayList<>(logs);
        for (int distance = 1; distance < LeavesBlock.DECAY_DISTANCE; distance++) {
            List<BlockPos> further = new ArrayList<>();
            for (BlockPos at : edge) {
                for (Direction side : Direction.values()) {
                    BlockPos next = at.relative(side);
                    if (leaves.size() >= MOST_LEAVES || leaves.contains(next) || !level.hasChunkAt(next)) continue;
                    BlockState state = level.getBlockState(next);
                    if (!(state.getBlock() instanceof LeavesBlock) || state.getValue(LeavesBlock.PERSISTENT) || state.getValue(LeavesBlock.DISTANCE) != distance) continue;
                    leaves.add(next);
                    further.add(next);
                }
            }
            edge = further;
        }
        planned.addAll(logs);
        if (leaves.size() < LEAST_LEAVES) return;
        List<BlockPos> all = new ArrayList<>(logs);
        all.addAll(leaves);
        all.sort(Comparator.comparingInt(BlockPos::getY));
        for (BlockPos pos : all) trees.add(new Change(pos, by));
    }

    // ---- 되돌아오기 ----

    /** 그 메두사가 만든 돌을 되돌리기 시작한다. */
    public void release(ServerLevel level, UUID by, Vec3 center) {
        trees.removeIf(change -> change.by.equals(by));
        planned.clear();
        List<BlockPos> mine = new ArrayList<>();
        entries.forEach((pos, entry) -> {
            if (entry.by.equals(by)) mine.add(pos);
        });
        if (mine.isEmpty()) return;
        // 키 큰 풀의 위아래가 같이 돌아오도록 같은 기둥끼리 붙인다.
        mine.sort(Comparator.comparingDouble((BlockPos pos) -> -flat(pos, center)).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
        returning.addAll(mine);
        returnSpeed = Math.max(1, Mth.ceil((float) returning.size() / RETURN_TICKS));
        setDirty();
        level.playSound(null, center.x, center.y, center.z, ModSounds.PETRIFY_FREE, SoundSource.BLOCKS, 2, 0.7F);
    }

    private static double flat(BlockPos pos, Vec3 center) {
        double x = pos.getX() + 0.5 - center.x, z = pos.getZ() + 0.5 - center.z;
        return x * x + z * z;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) get(level).tick(level);
    }

    private void tick(ServerLevel level) {
        for (int i = 0; i < TREE_SPEED && !trees.isEmpty(); i++) {
            Change change = trees.poll();
            if (level.hasChunkAt(change.pos)) change(level, change.pos, change.by);
        }
        if (trees.isEmpty() && !planned.isEmpty()) planned.clear();
        for (int i = Math.min(returnSpeed, returning.size()); i > 0; i--) {
            BlockPos pos = returning.poll();
            if (!level.hasChunkAt(pos)) {
                // 멀리 있는 자리는 누가 다시 가까이 올 때까지 기다린다.
                returning.add(pos);
                continue;
            }
            Entry entry = entries.remove(pos);
            setDirty();
            // 그사이 캐거나 다른 블록을 놓은 자리는 그대로 둔다.
            if (entry == null || level.getBlockState(pos) != entry.stone) continue;
            level.setBlock(pos, entry.before, QUIET);
            if (level.random.nextInt(5) == 0) dust(level, pos, entry.before);
        }
    }

    // ---- 저장 ----

    public static StoneLand load(CompoundTag tag) {
        StoneLand result = new StoneLand();
        for (Tag element : tag.getList("Blocks", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            result.entries.put(BlockPos.of(entry.getLong("Pos")), new Entry(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry.getCompound("Before")), NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry.getCompound("Stone")), entry.getUUID("By")));
        }
        for (long pos : tag.getLongArray("Returning")) result.returning.add(BlockPos.of(pos));
        result.returnSpeed = Math.max(1, Mth.ceil((float) result.returning.size() / RETURN_TICKS));
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        entries.forEach((pos, value) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.put("Before", NbtUtils.writeBlockState(value.before));
            entry.put("Stone", NbtUtils.writeBlockState(value.stone));
            entry.putUUID("By", value.by);
            list.add(entry);
        });
        tag.put("Blocks", list);
        tag.putLongArray("Returning", returning.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }
}
