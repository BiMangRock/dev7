package levelzombies.ability;

import levelzombies.growth.TickEndQueue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** [과충전]의 마법구. 입자로만 그려지고 적을 따라간다. */
final class MagicOrb {
    private static final double SPEED = 0.8;
    private static final int MAX_TICKS = 40;
    private static final int SLOW_TICKS = 30;
    private static final double BURST_RANGE = 2;
    private static final double BOUNCE_RANGE = 8;

    private final Zombie zombie;
    private final float damage;
    private final boolean bursts;
    private final Set<UUID> hit = new HashSet<>();
    private LivingEntity target;
    private Vec3 position;
    private int bounces;
    private int ticks;

    private MagicOrb(Zombie zombie, LivingEntity target, float damage, boolean bursts, int bounces) {
        this.zombie = zombie;
        this.target = target;
        this.damage = damage;
        this.bursts = bursts;
        this.bounces = bounces;
        this.position = zombie.getEyePosition().add(0, 0.6, 0);
    }

    static void shoot(Zombie zombie, LivingEntity target, float damage, boolean bursts, int bounces) {
        zombie.playSound(SoundEvents.EVOKER_CAST_SPELL, 0.7F, 1.4F);
        MagicOrb orb = new MagicOrb(zombie, target, damage, bursts, bounces);
        orb.show();
        TickEndQueue.add(1, orb::fly);
    }

    /** 다음 적까지 날아가는 모습. 벽에 막히면 거기까지만 보인다. */
    private void show() {
        Vec3 goal = target.position().add(0, target.getBbHeight() / 2, 0);
        HitResult wall = zombie.level.clip(new ClipContext(position, goal, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
        boolean blocked = wall.getType() != HitResult.Type.MISS;
        Vec3 end = blocked ? wall.getLocation() : goal;
        Stage.showFrom(Scene.ORB, zombie, blocked ? null : target, position, Math.min(MAX_TICKS, end.distanceTo(position) / SPEED + 1) / 20, List.of(end));
    }

    private void fly() {
        if (!zombie.isAlive() || !target.isAlive() || target.level != zombie.level || ++ticks > MAX_TICKS) return;
        ServerLevel level = (ServerLevel) zombie.level;
        Vec3 goal = target.position().add(0, target.getBbHeight() / 2, 0);
        Vec3 gap = goal.subtract(position);
        Vec3 next = gap.length() <= SPEED ? goal : position.add(gap.normalize().scale(SPEED));
        boolean wall = level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie))
                .getType() != HitResult.Type.MISS;
        if (wall) return;
        position = next;
        if (next == goal) land(level);
        else TickEndQueue.add(1, this::fly);
    }

    private void land(ServerLevel level) {
        hit.add(target.getUUID());
        strike(target);
        Stage.showAt(Scene.ORB_HIT, zombie, position, 0, bursts ? BURST_RANGE : 0);
        if (bursts) {
            level.playSound(null, target.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, zombie.getSoundSource(), 1, 1);
            Nearby.foes(zombie, position, BURST_RANGE).stream().filter(foe -> foe != target).forEach(this::strike);
        }
        if (bounces-- <= 0) return;
        Nearby.foes(zombie, position, BOUNCE_RANGE).stream().filter(foe -> !hit.contains(foe.getUUID()))
                .min(Comparator.comparingDouble(foe -> foe.distanceToSqr(position))).ifPresent(foe -> {
                    target = foe;
                    ticks = 0;
                    show();
                    TickEndQueue.add(1, this::fly);
                });
    }

    private void strike(LivingEntity victim) {
        Sides.strike(zombie, victim, damage);
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 2), zombie);
        CrowdControl.markSlowed(victim, SLOW_TICKS);
    }
}
