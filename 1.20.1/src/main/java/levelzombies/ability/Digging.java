package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.IntStream;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** [땅꾼] 표적까지 길이 막히면 앞의 블록을 부순다. */
final class Digging {
    /** 레벨마다 새로 부술 수 있게 되는 블록. data/levelzombies/tags/blocks/digger에 있다. */
    private static final List<TagKey<Block>> BLOCKS = IntStream.rangeClosed(1, 5)
            .mapToObj(lv -> BlockTags.create(LevelZombies.id("digger/" + lv))).toList();
    private static final double REACH = 3;

    private Digging() {
    }

    static void tick(Zombie zombie, ZombieData data, int lv, int ticksPerBlock) {
        LivingEntity target = zombie.getTarget();
        if (data.digging == null) {
            if (target == null || zombie.tickCount % 5 != 0 || !zombie.onGround() || zombie.isPassenger()) return;
            if (!Motion.cannotReach(zombie) || zombie.distanceToSqr(target) < 4 && zombie.hasLineOfSight(target)) return;
            if (!ForgeEventFactory.getMobGriefingEvent(zombie.level(), zombie)) return;
            data.digging = choose(zombie, target, lv);
            data.digTicks = 0;
            return;
        }

        BlockPos pos = data.digging;
        BlockState state = zombie.level().getBlockState(pos);
        if (target == null || !canDig(state, lv) || zombie.distanceToSqr(Vec3.atCenterOf(pos)) > REACH * REACH) {
            stop(zombie, data);
            return;
        }
        zombie.getNavigation().stop();
        zombie.getLookControl().setLookAt(Vec3.atCenterOf(pos));
        data.digTicks++;
        if (data.digTicks % 8 == 0) {
            zombie.swing(InteractionHand.MAIN_HAND);
            zombie.level().levelEvent(2001, pos, Block.getId(state));
            Stage.showAt(Scene.DIG, zombie, Vec3.atCenterOf(pos), 0, 0);
        }
        zombie.level().destroyBlockProgress(zombie.getId(), pos, data.digTicks * 10 / ticksPerBlock);
        if (data.digTicks < ticksPerBlock) return;
        stop(zombie, data);
        if (ForgeEventFactory.getMobGriefingEvent(zombie.level(), zombie)
                && ForgeEventFactory.onEntityDestroyBlock(zombie, pos, state)) {
            zombie.level().destroyBlock(pos, true, zombie);
        }
    }

    /** 금이 간 표시를 지우고 그만둔다. */
    static void stop(Zombie zombie, ZombieData data) {
        if (data.digging != null) zombie.level().destroyBlockProgress(zombie.getId(), data.digging, -1);
        data.digging = null;
    }

    @Nullable
    private static BlockPos choose(Zombie zombie, LivingEntity target, int lv) {
        BlockPos feet = zombie.blockPosition();
        Vec3 gap = target.position().subtract(zombie.position());
        Direction front = Direction.getNearest(gap.x, 0, gap.z);
        double flat = Math.sqrt(gap.x * gap.x + gap.z * gap.z);
        BlockPos ahead = feet.relative(front);
        // 표적이 위나 아래에 있으면 계단처럼 파고, 아니면 머리와 발 높이의 앞을 판다.
        List<BlockPos> order;
        if (gap.y > 1.2) order = List.of(feet.above(2), ahead.above(2), ahead.above());
        else if (gap.y < -1.2 && flat < 2) order = List.of(feet.below());
        else if (gap.y < -1.2) order = List.of(ahead.above(), ahead, ahead.below());
        else order = List.of(ahead.above(), ahead);
        for (BlockPos pos : order) {
            BlockState state = zombie.level().getBlockState(pos);
            if (canDig(state, lv) && !state.getCollisionShape(zombie.level(), pos).isEmpty()) return pos;
        }
        return null;
    }

    static boolean canDig(BlockState state, int lv) {
        return BLOCKS.subList(0, Math.min(lv, BLOCKS.size())).stream().anyMatch(state::is);
    }
}
