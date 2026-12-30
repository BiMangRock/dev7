package levelzombies.mob;

import levelzombies.LevelZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/** 평원의 꽃밭에 아주 드물게 꽃인 척하는 클로리스가 나타난다. 옆의 꽃을 꺾으면 깨어난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ChlorisSpawner {
    private static final int CHECK_TICKS = 1200;
    /** 1분마다 나타날 확률 %. 근처에 꽃밭이 있어야 해서 실제로는 더 드물다. */
    private static final int CHANCE = 4;
    private static final int TRIES = 30;
    private static final int MIN_DISTANCE = 20;
    private static final int MAX_DISTANCE = 40;
    private static final int FLOWERS = 10;
    private static final int FLOWER_RANGE = 6;
    private static final double PICK_RANGE = 12;

    private ChlorisSpawner() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        // 메두사와 같은 틱에 몰리지 않게 반 바퀴 어긋나게 센다.
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof ServerLevel level) || level.getGameTime() % CHECK_TICKS != CHECK_TICKS / 2) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isSpectator() && level.getRandom().nextInt(100) < CHANCE && spawnNear(level, player.blockPosition())) return;
        }
    }

    /** 불러온 곳에 이미 한 마리가 있으면 나타나지 않는다. */
    public static boolean spawnNear(ServerLevel level, BlockPos center) {
        if (!level.getEntities(ModMobs.CHLORIS.get(), chloris -> true).isEmpty()) return false;
        BlockPos place = findPlace(level, center);
        return place != null && ModMobs.CHLORIS.get().spawn(level, null, null, null, place, MobSpawnType.EVENT, false, false) != null;
    }

    @Nullable
    private static BlockPos findPlace(ServerLevel level, BlockPos center) {
        for (int i = 0; i < TRIES; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            double distance = MIN_DISTANCE + level.getRandom().nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);
            BlockPos column = center.offset(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            if (!level.isLoaded(column)) continue;
            BlockPos place = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (isPlain(level.getBiome(place)) && level.getBlockState(place.below()).is(BlockTags.DIRT) && level.getBlockState(place.below()).isFaceSturdy(level, place.below(), Direction.UP)
                    && level.noCollision(ModMobs.CHLORIS.get().getAABB(place.getX() + 0.5, place.getY(), place.getZ() + 0.5)) && hasFlowers(level, place)) {
                return place;
            }
        }
        return null;
    }

    private static boolean isPlain(Holder<Biome> biome) {
        return biome.is(Biomes.PLAINS) || biome.is(Biomes.SUNFLOWER_PLAINS) || biome.is(Biomes.FLOWER_FOREST);
    }

    private static boolean hasFlowers(ServerLevel level, BlockPos center) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-FLOWER_RANGE, -2, -FLOWER_RANGE), center.offset(FLOWER_RANGE, 2, FLOWER_RANGE))) {
            BlockState block = level.isLoaded(pos) ? level.getBlockState(pos) : null;
            // 두 칸짜리 꽃은 한 송이로 센다.
            if (block == null || !isFlower(block) || block.hasProperty(DoublePlantBlock.HALF) && block.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) continue;
            if (++count >= FLOWERS) return true;
        }
        return false;
    }

    private static boolean isFlower(BlockState block) {
        return block.is(BlockTags.SMALL_FLOWERS) || block.is(BlockTags.TALL_FLOWERS);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getWorld() instanceof ServerLevel level) || !isFlower(event.getState())) return;
        level.getEntitiesOfClass(Chloris.class, new net.minecraft.world.phys.AABB(event.getPos()).inflate(PICK_RANGE)).forEach(Chloris::wakeUp);
    }
}
