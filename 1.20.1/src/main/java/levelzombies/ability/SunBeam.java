package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** [아폴론의 힘] 조준선을 보여 준 뒤 쏘는 직선 광선 */
final class SunBeam {
    private static final int FOLLOW_TICKS = 20;
    private static final int AIM_TICKS = 30;
    private static final double LENGTH = 20;

    private SunBeam() {
    }

    static void tick(Ability ability, Zombie zombie, ZombieData data, int lv) {
        LivingEntity target = zombie.getTarget();
        if (data.aimTicks == 0) {
            if (zombie.tickCount % 5 != 0 || target == null || zombie.isPassenger() || CrowdControl.isHelpless(target)) return;
            double distance = zombie.distanceTo(target);
            if (distance < 6 || distance > 16 || !zombie.hasLineOfSight(target)) return;
            if (!data.useCooldown(ability, zombie.level().getGameTime(), (13 - lv) * 20 + AIM_TICKS)) return;
        }
        // 피할 수 없는 상태면 풀린 뒤에 처음부터 다시 조준한다.
        if (target != null && CrowdControl.isHelpless(target)) {
            if (data.aimTicks > 1) Stage.show(Scene.STOP, zombie);
            data.aimTicks = 1;
            return;
        }
        if (target == null && data.aimTicks < FOLLOW_TICKS) {
            data.aimTicks = 0;
            Stage.show(Scene.STOP, zombie);
            return;
        }
        data.aimTicks++;
        // 처음 조준할 때와 다시 조준할 때 모두 2를 지난다.
        if (data.aimTicks == 2) {
            zombie.playSound(ModSounds.WARN_APOLLO, 1.5F, 1);
            Stage.show(Scene.APOLLO_READY, zombie, target, (FOLLOW_TICKS - 1) / 20.0, 0, List.of());
        }
        zombie.getNavigation().stop();
        if (data.aimTicks <= FOLLOW_TICKS) data.aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(zombie.getEyePosition()).normalize();
        zombie.getLookControl().setLookAt(zombie.getEyePosition().add(data.aim.scale(8)));
        if (data.aimTicks == FOLLOW_TICKS) {
            Stage.show(Scene.APOLLO_LOCKED, zombie, null, (AIM_TICKS - FOLLOW_TICKS) / 20.0, 0, List.of(end(zombie, data.aim)));
        }
        if (data.aimTicks < AIM_TICKS) return;
        fire(zombie, data.aim, lv);
        data.aimTicks = 0;
    }

    private static Vec3 end(Zombie zombie, Vec3 direction) {
        Vec3 from = zombie.getEyePosition();
        return zombie.level().clip(new ClipContext(from, from.add(direction.scale(LENGTH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie)).getLocation();
    }

    private static void fire(Zombie zombie, Vec3 direction, int lv) {
        Vec3 from = zombie.getEyePosition();
        Vec3 to = end(zombie, direction);
        Stage.show(Scene.APOLLO, zombie, null, 0, 0, List.of(to));
        zombie.playSound(ModSounds.APOLLO, 2, 1);
        for (LivingEntity victim : zombie.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), Sides::isFoe)) {
            AABB box = victim.getBoundingBox().inflate(0.3);
            if (!box.contains(from) && box.clip(from, to).isEmpty()) continue;
            Sides.strike(zombie, victim, 2.5F + 1.5F * lv);
            victim.setSecondsOnFire(2);
        }
    }
}
