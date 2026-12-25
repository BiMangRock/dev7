package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** 움직임을 바꾸는 능력들이 함께 쓰는 계산 */
public final class Motion {
    private static final double FLY_SPEED = 0.2;
    private static final double SINK_SPEED = 0.12;

    private Motion() {
    }

    /** 걸어서는 표적에게 갈 수 없는가 */
    static boolean cannotReach(Zombie zombie) {
        Path path = zombie.getNavigation().getPath();
        return path == null || path.isDone() || !path.canReach();
    }

    static boolean isBlocked(Zombie zombie) {
        return zombie.horizontalCollision || cannotReach(zombie);
    }

    /** 중력 0.08, 공기 저항 0.98에서 그 높이까지 올라가는 속도 */
    static double jumpSpeed(double height) {
        double speed = 0.1;
        while (true) {
            double top = 0;
            for (double v = speed; v > 0; v = (v - 0.08) * 0.98) top += v;
            if (top >= height) return speed;
            speed += 0.01;
        }
    }

    /** 천장에 닿지 않고 뜰 수 있는 높이 */
    static double freeHeight(Zombie zombie, double wanted) {
        double height = wanted;
        while (height > 0 && !zombie.level.noCollision(zombie, zombie.getBoundingBox().expandTowards(0, height, 0))) height -= 0.5;
        return Math.max(0, height);
    }

    /** 그 자리의 위아래 3블록에서 안전하게 설 수 있는 곳. 물, 용암, 벽 속, 허공은 고르지 않는다. */
    @Nullable
    public static Vec3 findFloor(Mob mob, double x, double z) {
        for (int step = 0; step <= 6; step++) {
            int up = step % 2 == 0 ? -step / 2 : (step + 1) / 2;
            BlockPos pos = new BlockPos(x, mob.getY() + up, z);
            if (!mob.level.isLoaded(pos)) return null;
            if (WalkNodeEvaluator.getBlockPathTypeStatic(mob.level, pos.mutable()) != BlockPathTypes.WALKABLE) continue;
            Vec3 place = new Vec3(x, pos.getY(), z);
            if (mob.level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(place))) return place;
        }
        return null;
    }

    /** 뛰거나 떠 있으면 그 아래의 땅 */
    static Vec3 floorBelow(LivingEntity entity) {
        Vec3 from = entity.position().add(0, 0.1, 0);
        return entity.level.clip(new ClipContext(from, from.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getLocation();
    }

    /** 거리 안의 무작위 자리 */
    @Nullable
    static Vec3 randomFloor(Zombie zombie, double min, double max) {
        for (int i = 0; i < 16; i++) {
            double angle = zombie.getRandom().nextDouble() * Math.PI * 2;
            double distance = min + zombie.getRandom().nextDouble() * (max - min);
            Vec3 place = findFloor(zombie, zombie.getX() + Math.cos(angle) * distance, zombie.getZ() + Math.sin(angle) * distance);
            if (place != null && place.distanceToSqr(zombie.position()) <= max * max) return place;
        }
        return null;
    }

    static void takeOff(Zombie zombie, ZombieData data, double height) {
        zombie.setDeltaMovement(zombie.getDeltaMovement().x, jumpSpeed(height), zombie.getDeltaMovement().z);
        zombie.hasImpulse = true;
        // 이번 틱에는 아직 땅에 있으므로 다음 틱부터 땅에 닿았는지 본다.
        zombie.setOnGround(false);
        data.flying = true;
        zombie.playSound(ModSounds.FLY, 1, 1);
    }

    /** 떠 있는 동안 표적 쪽으로 가면서 천천히 내려온다. */
    public static void onTick(Zombie zombie, ZombieData data) {
        if (!data.flying) return;
        if (zombie.isOnGround() || zombie.isInWater() || zombie.isInLava() || zombie.isPassenger()) {
            data.flying = false;
            return;
        }
        zombie.fallDistance = 0;
        Vec3 speed = zombie.getDeltaMovement();
        Vec3 toward = new Vec3(speed.x, 0, speed.z);
        LivingEntity target = zombie.getTarget();
        if (target != null) {
            Vec3 gap = target.position().subtract(zombie.position()).multiply(1, 0, 1);
            toward = gap.length() < 1 ? Vec3.ZERO : gap.normalize().scale(FLY_SPEED);
        }
        zombie.setDeltaMovement(toward.x, Math.max(speed.y, -SINK_SPEED), toward.z);
        zombie.hasImpulse = true;
        if (zombie.tickCount % 3 == 0) {
            ((ServerLevel) zombie.level).sendParticles(ParticleTypes.CLOUD, zombie.getX(), zombie.getY(), zombie.getZ(), 1, 0.2, 0, 0.2, 0);
        }
    }
}
