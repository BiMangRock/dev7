package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.Motion;
import levelzombies.mob.Medusa.Action;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 에메랄드 메두사: 뱀 알, 독니 비, 거대 뱀 돌진 */
final class EmeraldSkills {
    private static final int EGGS = 6;
    private static final int EGG_AT = 20;
    private static final int SPIT_AT = 18, POOLS_AT = 16;
    /** 송곳니가 떨어지고 뱀이 기어 나올 때까지 */
    private static final int SNAKE_AFTER = 26;
    private static final int SOAK_EVERY = 20;
    /** 웅덩이만으로 쌓이는 독 */
    private static final int SOAK_MOST = 2;
    private static final float FANG_DAMAGE = 4;
    /** 솟는 구멍과 상대 사이 */
    private static final double HOLE_AWAY = 3.6;
    private static final double GIANT_WIDE = 1.5;
    private static final float GIANT_DAMAGE = 12;
    private static final int GIANT_STACKS = 2;
    private static final double RANGE = 18;

    private static final class Pool {
        private final Vec3 place;
        private final double wide;
        private final int start;

        private Pool(Vec3 place, double wide, int start) {
            this.place = place;
            this.wide = wide;
            this.start = start;
        }
    }

    private final HardMedusa medusa;
    private final List<Pool> pools = new ArrayList<>();
    private Vec3 hole = Vec3.ZERO;
    private Vec3 strike = Vec3.ZERO;

    EmeraldSkills(HardMedusa medusa) {
        this.medusa = medusa;
    }

    List<SnakeEgg> eggs() {
        return medusa.level.getEntitiesOfClass(SnakeEgg.class, medusa.getBoundingBox().inflate(48), egg -> egg.isOf(medusa));
    }

    int pools() {
        return pools.size();
    }

    void forget() {
        pools.clear();
        eggs().forEach(SnakeEgg::shatter);
    }

    boolean choose(LivingEntity target) {
        if (!medusa.skillReady() || medusa.distanceTo(target) > RANGE || !medusa.hasLineOfSight(target)) return false;
        medusa.start(switch (medusa.turn() % 3) {
            case 0 -> Action.EGGS;
            case 1 -> Action.RAIN;
            default -> Action.GIANT;
        });
        medusa.useSkill(170);
        return true;
    }

    void act(Action action, int age) {
        LivingEntity target = medusa.getTarget();
        switch (action) {
            case EGGS -> {
                if (age == EGG_AT) layEggs(target);
            }
            case RAIN -> {
                if (age == POOLS_AT) rain(target);
                if (age == SPIT_AT) {
                    MedusaCue.SPIT.show(medusa);
                    medusa.playSound(ModSounds.MEDUSA_RELEASE, 1.5F, 1.4F);
                }
            }
            case GIANT -> giant(target, age);
            default -> {
            }
        }
    }

    // ---- 뱀 알 ----

    private void layEggs(LivingEntity target) {
        medusa.playSound(ModSounds.MEDUSA_RELEASE, 1.5F, 0.8F);
        Vec3 middle = target == null ? medusa.position().add(medusa.facing().scale(5)) : medusa.position().lerp(target.position(), 0.7);
        List<Vec3> places = new ArrayList<>();
        double from = medusa.getRandom().nextDouble() * Math.PI;
        for (int i = 0; i < EGGS; i++) {
            double far = i % 2 == 0 ? 2.4 : 4.4, angle = from + i * Math.PI / 3;
            Vec3 place = Motion.findFloor(medusa, middle.x + Math.sin(angle) * far, middle.z + Math.cos(angle) * far);
            if (place == null) place = Motion.findFloor(medusa, middle.x + Math.sin(angle) * 1.4, middle.z + Math.cos(angle) * 1.4);
            if (place == null) continue;
            SnakeEgg.lay(medusa, place, i);
            places.add(place);
        }
        MedusaCue.EGGS.show(medusa, 0, places);
    }

    // ---- 독니 비 ----

    private void rain(LivingEntity target) {
        Vec3 middle = target == null ? medusa.position().add(medusa.facing().scale(5)) : target.position();
        List<Vec3> places = new ArrayList<>();
        double from = medusa.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < MedusaCue.POOL_WIDE.length; i++) {
            double far = i == 0 ? 0 : 2.6 + 0.7 * (i % 2), angle = from + i * Math.PI / 2;
            Vec3 place = Motion.findFloor(medusa, middle.x + Math.sin(angle) * far, middle.z + Math.cos(angle) * far);
            if (place == null && i > 0) continue;
            if (place == null) place = middle;
            pools.add(new Pool(place, MedusaCue.POOL_WIDE[places.size()], medusa.tickCount + (int) Math.round((MedusaCue.POOL_WARN + places.size() * MedusaCue.POOL_LATER) * 20)));
            places.add(place);
        }
        MedusaCue.POOLS.show(medusa, 0, places);
    }

    /** 동작이 끝난 뒤에도 웅덩이는 남는다. */
    void tick() {
        for (Pool pool : List.copyOf(pools)) {
            int age = medusa.tickCount - pool.start;
            if (age < 0) continue;
            if (age == 0) {
                medusa.level.playSound(null, pool.place.x, pool.place.y, pool.place.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
                for (LivingEntity victim : inside(pool)) victim.hurt(DamageSource.mobAttack(medusa), FANG_DAMAGE);
            }
            if (age % SOAK_EVERY == 0) for (LivingEntity victim : inside(pool)) VenomEffect.soak(victim, SOAK_MOST);
            if (age == SNAKE_AFTER) HeadSnake.hatch(medusa, pool.place);
            if (age > MedusaCue.POOL_LASTS * 20) pools.remove(pool);
        }
    }

    private List<LivingEntity> inside(Pool pool) {
        double wide = pool.wide;
        return medusa.level.getEntitiesOfClass(LivingEntity.class, new AABB(pool.place, pool.place).inflate(wide, 0.5, wide),
                victim -> medusa.canBurn(victim) && victim.position().subtract(pool.place).horizontalDistance() < wide + 0.2);
    }

    // ---- 거대 뱀 돌진 ----

    private void giant(LivingEntity target, int age) {
        Vec3 there = target == null ? medusa.position().add(medusa.facing().scale(6)) : target.position();
        if (age == 1) MedusaCue.BRAID.show(medusa);
        if (age == MedusaCue.GIANT_DIG) {
            hole = findHole(there);
            MedusaCue.TUNNEL.show(medusa, 0, List.of(hole));
            medusa.playSound(ModSounds.STONE_WAKE, 2, 0.6F);
        }
        if (age == MedusaCue.GIANT_UP) {
            strike = there;
            MedusaCue.GIANT_RISE.showFrom(medusa, hole, there, 0, List.of());
            sound(hole, ModSounds.HEAD_SNAKE_IDLE, 0.4F);
            sound(hole, SoundEvents.GENERIC_EXPLODE, 0.7F);
        }
        if (age == MedusaCue.GIANT_AIM) {
            Vec3 gap = there.subtract(hole);
            // 목이 닿는 데까지만 내리꽂는다.
            double far = Math.max(2.2, Math.min(5.5, gap.horizontalDistance()));
            strike = hole.add((gap.horizontalDistance() < 0.1 ? medusa.facing() : Medusa.flat(gap)).scale(far)).add(0, gap.y, 0);
            MedusaCue.GIANT_STRIKE.showFrom(medusa, hole, strike, 0, List.of(strike));
        }
        if (age != MedusaCue.GIANT_HIT) return;
        sound(strike, ModSounds.SNAKE_BITE, 0.5F);
        sound(strike, SoundEvents.GENERIC_EXPLODE, 1.3F);
        for (LivingEntity victim : medusa.level.getEntitiesOfClass(LivingEntity.class, new AABB(strike, strike).inflate(GIANT_WIDE, 1.5, GIANT_WIDE), medusa::canBurn)) {
            if (victim.position().subtract(strike).horizontalDistance() > GIANT_WIDE + 0.2) continue;
            victim.invulnerableTime = 0;
            if (victim.hurt(DamageSource.mobAttack(medusa), GIANT_DAMAGE)) VenomEffect.bite(victim, GIANT_STACKS);
        }
    }

    private Vec3 findHole(Vec3 there) {
        Vec3 back = medusa.position().subtract(there).multiply(1, 0, 1);
        back = back.lengthSqr() < 0.01 ? medusa.facing().scale(-1) : back.normalize();
        for (int turn : new int[]{0, 40, -40, 80, -80, 130, -130, 180}) {
            Vec3 way = back.yRot((float) Math.toRadians(turn)).scale(HOLE_AWAY);
            Vec3 place = Motion.findFloor(medusa, there.x + way.x, there.z + way.z);
            if (place != null && Math.abs(place.y - there.y) < 2.5) return place;
        }
        return there.add(back);
    }

    private void sound(Vec3 at, SoundEvent sound, float pitch) {
        medusa.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 2, pitch);
    }
}
