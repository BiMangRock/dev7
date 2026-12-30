package levelzombies.bounty;

import com.mojang.math.Axis;
import levelzombies.LevelZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.util.RandomSource;

/** 게시판을 지키는 포졸과, 처음부터 게시판이 있는 마을 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Constables {
    /** 게시판이 이미 서 있는 마을은 셋에 하나쯤 */
    private static final int VILLAGE_CHANCE = 30;
    /** 사람이 이만큼(틱) 머문 적이 있으면 새 마을이 아니다. */
    private static final long LIVED_IN = 20 * 60 * 5;

    private Constables() {
    }

    public static boolean isConstable(Villager villager) {
        return villager.getVillagerData().getProfession() == BountyItems.CONSTABLE.get();
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || villager.level().isClientSide || villager.tickCount % 20 != 0) return;
        BountyBoard board = BountyBoard.get(villager.getServer());
        if (isConstable(villager) && villager.isAlive()) board.addConstable(villager.getUUID());
        else board.removeConstable(villager.getUUID());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Villager villager)) return;
        Entity.RemovalReason reason = villager.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) BountyBoard.get(villager.getServer()).removeConstable(villager.getUUID());
    }

    /** 포졸은 물건을 팔지 않는다. 누르면 전단을 보여 준다. */
    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager) || !villager.isAlive() || villager.isBaby() || !isConstable(villager) || event.getEntity().isSecondaryUseActive()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(villager.level().isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        villager.getLookControl().setLookAt(player);
        villager.playSound(SoundEvents.VILLAGER_YES, 1, 0.85F);
        WantedBoard.open(player);
    }

    // ---- 새 마을 ----

    @SubscribeEvent
    public static void onPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 100 != 40 || player.level().dimension() != Level.OVERWORLD) return;
        ServerLevel level = player.serverLevel();
        level.getPoiManager().findClosest(place -> place.is(PoiTypes.MEETING), player.blockPosition(), 48, PoiManager.Occupancy.ANY).ifPresent(bell -> {
            if (!level.isLoaded(bell) || !BountyBoard.get(level.getServer()).visit(bell)) return;
            if (level.getChunkAt(bell).getInhabitedTime() > LIVED_IN || level.random.nextInt(100) >= VILLAGE_CHANCE) return;
            settle(level, bell);
        });
    }

    /** 종 가까이의 빈 땅에 게시판을 세우고 포졸 한 명을 둔다. 자리가 없으면 false */
    public static boolean settle(ServerLevel level, BlockPos bell) {
        RandomSource random = level.random;
        for (int i = 0; i < 60; i++) {
            double turn = random.nextDouble() * Math.PI * 2, far = 3 + random.nextDouble() * 9;
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bell.offset(Mth.floor(Math.sin(turn) * far), 0, Mth.floor(Math.cos(turn) * far)));
            if (Math.abs(spot.getY() - bell.getY()) > 4 || !fits(level, spot)) continue;
            Direction front = Direction.getNearest(bell.getX() - spot.getX(), 0, bell.getZ() - spot.getZ());
            if (front.getAxis() == Direction.Axis.Y) front = Direction.SOUTH;
            if (!level.getBlockState(spot.relative(front)).getCollisionShape(level, spot.relative(front)).isEmpty()) continue;
            BlockState board = BountyItems.BOARD.get().defaultBlockState().setValue(WantedBoard.FACING, front);
            level.setBlock(spot, board, Block.UPDATE_ALL);
            level.setBlock(spot.above(), board.setValue(WantedBoard.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            hire(level, spot.relative(front));
            return true;
        }
        return false;
    }

    private static boolean fits(ServerLevel level, BlockPos spot) {
        BlockState ground = level.getBlockState(spot.below());
        // 밭과 지붕 위에는 세우지 않는다.
        boolean solid = ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) || ground.is(net.minecraft.world.level.block.Blocks.DIRT_PATH) || ground.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK);
        return solid && level.getFluidState(spot).isEmpty() && level.getBlockState(spot).canBeReplaced() && level.getBlockState(spot.above()).isAir();
    }

    private static void hire(ServerLevel level, BlockPos spot) {
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return;
        villager.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.STRUCTURE, null, null);
        VillagerData data = villager.getVillagerData();
        // 한 번이라도 일한 주민처럼 만들어서 일터를 찾기 전에 직업을 잃지 않게 한다.
        villager.setVillagerData(data.setProfession(BountyItems.CONSTABLE.get()).setLevel(2));
        level.addFreshEntityWithPassengers(villager);
    }
}
