package levelzombies.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 눈빛 광선. 눈에 빛을 모았다가 땅을 훑고 되돌아온다. 땅에 닿는 끝을 뛰어넘거나 방패로 막는다. */
final class MedusaBeam {
    private static final float DAMAGE = 8;
    private static final int AIM_AT = 14;
    static final double RANGE = 16;
    /** 모델에서 눈의 높이와 앞으로 나온 거리 (블록) */
    static final double EYE_HIGH = 2.3, EYE_OUT = 0.35;

    private final Medusa medusa;
    private final Set<LivingEntity> burnt = new HashSet<>();
    private Vec3 center = Vec3.ZERO;
    private Vec3 front = Vec3.ZERO;
    private int side = 1;

    MedusaBeam(Medusa medusa) {
        this.medusa = medusa;
    }

    void tick(int age) {
        if (age == 1) {
            MedusaCue.CHARGE.show(medusa);
            medusa.playSound(SoundEvents.BEACON_ACTIVATE, 2, 1.8F);
        }
        if (age == 22) medusa.playSound(SoundEvents.GUARDIAN_ATTACK, 2, 0.7F);
        if (age == AIM_AT) aim();
        double seconds = age / 20.0;
        if (age <= AIM_AT || seconds < MedusaCue.BEAM_FROM || seconds > MedusaCue.BEAM_TO) return;
        if (Math.abs(seconds - MedusaCue.BEAM_TURNS) < 0.026) burnt.clear();
        for (double part : new double[]{0, 0.5}) burn(MedusaCue.beamSpot(center, front, side, seconds + part / 20));
    }

    /** 쏘기 직전의 자리를 훑는다. 그 뒤에는 따라가지 않는다. */
    private void aim() {
        burnt.clear();
        LivingEntity target = medusa.getTarget();
        Vec3 gap = target == null ? medusa.facing().scale(6) : target.position().subtract(medusa.position());
        double far = Math.max(3, Math.min(RANGE, gap.horizontalDistance()));
        front = Medusa.flat(gap.horizontalDistance() < 0.1 ? medusa.facing() : gap);
        center = medusa.position().add(front.scale(far)).add(0, gap.y, 0);
        side = medusa.getRandom().nextBoolean() ? 1 : -1;
        MedusaCue.BEAM.show(medusa, side, List.of(center));
    }

    private void burn(Vec3 spot) {
        Level level = medusa.level;
        Vec3 eye = medusa.position().add(medusa.facing().scale(EYE_OUT)).add(0, EYE_HIGH, 0);
        Vec3 end = end(level, medusa, eye, spot);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), medusa::canBurn)) {
            if (burnt.contains(victim)) continue;
            AABB box = victim.getBoundingBox().inflate(0.15, 0, 0.15);
            if (box.clip(eye, end).isEmpty() && !box.contains(end.add(0, 0.05, 0))) continue;
            burnt.add(victim);
            victim.invulnerableTime = 0;
            victim.hurt(DamageSource.mobAttack(medusa), DAMAGE);
        }
    }

    /** 벽이나 돌기둥에 막히면 거기서 끝난다. */
    static Vec3 end(Level level, Medusa medusa, Vec3 eye, Vec3 spot) {
        HitResult wall = level.clip(new ClipContext(eye, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, medusa));
        return wall.getType() == HitResult.Type.MISS ? spot : wall.getLocation();
    }

    static boolean isPerson(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof Enemy);
    }
}
