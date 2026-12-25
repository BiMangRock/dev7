package levelzombies.mob;

import levelzombies.LevelZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/** 밤의 늪지대에 아주 드물게 메두사 한 마리가 나타난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class MedusaSpawner {
    private static final int CHECK_TICKS = 1200;
    /** 늪에서 1분을 보낼 때마다 나타날 확률 %. 밤새 있으면 5번 중 1번쯤이다. */
    private static final int CHANCE = 2;
    private static final int MIN_DISTANCE = 20;
    private static final int MAX_DISTANCE = 40;

    private MedusaSpawner() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof ServerLevel level) || level.getGameTime() % CHECK_TICKS != 0) return;
        if (!level.isNight() || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isSpectator() && level.getRandom().nextInt(100) < CHANCE && spawnNear(level, player.blockPosition())) return;
        }
    }

    /** 불러온 곳에 이미 한 마리가 있으면 나타나지 않는다. */
    public static boolean spawnNear(ServerLevel level, BlockPos center) {
        if (!level.getEntities(ModMobs.MEDUSA.get(), medusa -> true).isEmpty()) return false;
        BlockPos place = findPlace(level, center);
        if (place == null || ModMobs.MEDUSA.get().spawn(level, null, null, null, place, MobSpawnType.EVENT, false, false) == null) return false;
        level.playSound(null, place, SoundEvents.CAT_HISS, SoundSource.HOSTILE, 4, 0.4F);
        return true;
    }

    @Nullable
    private static BlockPos findPlace(ServerLevel level, BlockPos center) {
        for (int i = 0; i < 20; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2;
            double distance = MIN_DISTANCE + level.getRandom().nextDouble() * (MAX_DISTANCE - MIN_DISTANCE);
            BlockPos column = center.offset(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            if (!level.isLoaded(column)) continue;
            BlockPos place = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (level.getBiome(place).is(Biomes.SWAMP) && level.getBlockState(place.below()).isFaceSturdy(level, place.below(), net.minecraft.core.Direction.UP)
                    && level.getBrightness(LightLayer.BLOCK, place) <= 7 && level.noCollision(ModMobs.MEDUSA.get().getAABB(place.getX() + 0.5, place.getY(), place.getZ() + 0.5))) {
                return place;
            }
        }
        return null;
    }
}
