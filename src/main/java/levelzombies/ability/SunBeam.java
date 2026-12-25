package levelzombies.ability;

import com.mojang.math.Vector3f;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** [아폴론의 힘] 조준선을 보여 준 뒤 쏘는 직선 광선 */
final class SunBeam {
    private static final int FOLLOW_TICKS = 20;
    private static final int AIM_TICKS = 30;
    private static final double LENGTH = 20;
    private static final ParticleOptions THIN = new DustParticleOptions(new Vector3f(1, 0.85F, 0.2F), 0.5F);
    private static final ParticleOptions THICK = new DustParticleOptions(new Vector3f(1, 0.7F, 0.1F), 1.6F);

    private SunBeam() {
    }

    static void tick(Ability ability, Zombie zombie, ZombieData data, int lv) {
        LivingEntity target = zombie.getTarget();
        if (data.aimTicks == 0) {
            if (zombie.tickCount % 5 != 0 || target == null || zombie.isPassenger() || CrowdControl.isHelpless(target)) return;
            double distance = zombie.distanceTo(target);
            if (distance < 6 || distance > 16 || !zombie.hasLineOfSight(target)) return;
            if (!data.useCooldown(ability, zombie.level.getGameTime(), (13 - lv) * 20 + AIM_TICKS)) return;
        }
        // 피할 수 없는 상태면 풀린 뒤에 처음부터 다시 조준한다.
        if (target != null && CrowdControl.isHelpless(target)) {
            data.aimTicks = 1;
            return;
        }
        if (target == null && data.aimTicks < FOLLOW_TICKS) {
            data.aimTicks = 0;
            return;
        }
        data.aimTicks++;
        // 처음 조준할 때와 다시 조준할 때 모두 2를 지난다.
        if (data.aimTicks == 2) zombie.playSound(ModSounds.WARN_APOLLO, 1.5F, 1);
        zombie.getNavigation().stop();
        if (data.aimTicks <= FOLLOW_TICKS) data.aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(zombie.getEyePosition()).normalize();
        zombie.getLookControl().setLookAt(zombie.getEyePosition().add(data.aim.scale(8)));
        boolean fixed = data.aimTicks > FOLLOW_TICKS;
        if (data.aimTicks % 2 == 0) line(zombie, data.aim, fixed ? THICK : THIN, 0.5);
        if (data.aimTicks < AIM_TICKS) return;
        fire(zombie, data.aim, lv);
        data.aimTicks = 0;
    }

    private static Vec3 end(Zombie zombie, Vec3 direction) {
        Vec3 from = zombie.getEyePosition();
        return zombie.level.clip(new ClipContext(from, from.add(direction.scale(LENGTH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie)).getLocation();
    }

    private static void line(Zombie zombie, Vec3 direction, ParticleOptions particle, double gap) {
        Vec3 from = zombie.getEyePosition();
        double length = end(zombie, direction).distanceTo(from);
        for (double at = 0.6; at < length; at += gap) {
            Vec3 point = from.add(direction.scale(at));
            ((ServerLevel) zombie.level).sendParticles(particle, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }

    private static void fire(Zombie zombie, Vec3 direction, int lv) {
        Vec3 from = zombie.getEyePosition();
        Vec3 to = end(zombie, direction);
        line(zombie, direction, ParticleTypes.FLAME, 0.3);
        line(zombie, direction, ParticleTypes.END_ROD, 0.5);
        zombie.playSound(ModSounds.APOLLO, 2, 1);
        for (LivingEntity victim : zombie.level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), Sides::isFoe)) {
            AABB box = victim.getBoundingBox().inflate(0.3);
            if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
            Sides.strike(zombie, victim, 2.5F + 1.5F * lv);
            victim.setSecondsOnFire(2);
        }
    }
}
