package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 스킬과 따로 흘러가는 벌: 신도를 벤 뒤의 심판의 빛, 멀리서 쏜 화살을 되돌리는 심판경 */
abstract class Judgement {
    final DawnPriest boss;
    final LivingEntity sinner;
    private int age;

    private Judgement(DawnPriest boss, LivingEntity sinner) {
        this.boss = boss;
        this.sinner = sinner;
    }

    /** 한 틱 지난다. 다 끝났으면 true */
    final boolean isOver(DawnPriest boss) {
        return !tick(age++);
    }

    abstract boolean tick(int age);

    /** 죄가 많을수록 크고 뜨거운 빛기둥 */
    static final class Pillar extends Judgement {
        private static final int WARN = 22;
        private static final int DELAY = 20;

        private final int sin;
        private final double radius;
        private Vec3 place = Vec3.ZERO;

        Pillar(DawnPriest boss, LivingEntity sinner, int sin) {
            super(boss, sinner);
            this.sin = sin;
            radius = 0.8 + 0.25 * sin;
        }

        @Override
        boolean tick(int age) {
            if (age == DELAY) {
                place = boss.ground(sinner.position());
                boss.show(Kind.PILLAR, place, (float) radius);
            }
            if (age < DELAY + WARN) return true;
            ModSounds.playAt(boss.level(), place, ModSounds.DAWN_PILLAR, 1.5F + 0.3F * sin, 1.1F - 0.06F * sin);
            for (LivingEntity victim : boss.foesAt(place, radius)) boss.strike(victim, 5 + 1.5F * sin, null);
            return false;
        }
    }

    /** 바닥에 예고한 뒤 솟거나 떨어지는 빛. 정해진 몫만큼 다친다. */
    static final class Spot extends Judgement {
        private static final int WARN = 22;

        private final Vec3 place;
        private final double radius;
        private final float share;

        Spot(DawnPriest boss, Vec3 place, double radius, float share) {
            super(boss, null);
            this.place = place;
            this.radius = radius;
            this.share = share;
            boss.show(Kind.PILLAR, place, (float) radius);
        }

        @Override
        boolean tick(int age) {
            if (age < WARN) return true;
            ModSounds.playAt(boss.level(), place, ModSounds.DAWN_PILLAR, 1.2F, 1.1F);
            for (LivingEntity victim : boss.foesAt(place, radius)) boss.scorch(victim, share, null);
            return false;
        }
    }

    /** 화살은 거울에 멈췄다가 빛의 창 셋이 되어 돌아온다. 세게 쏠수록 아프다. */
    static final class Echo extends Judgement {
        private static final int AIM = 24;
        private static final int LAND = 28;
        private static final double SPREAD = 0.94;
        private static final double RANGE = 0.6;
        /** 하늘에 뜬 신이 되돌리는 창 하나가 앗아 가는 몫 */
        private static final float SHARE = 0.12F;

        private final float strength;
        /** 가운데에서 한쪽으로 몇 자루인가 */
        private final int half;
        private Vec3 place = Vec3.ZERO;
        private Vec3 from = Vec3.ZERO;

        Echo(DawnPriest boss, LivingEntity sinner, float strength, int spears) {
            super(boss, sinner);
            this.strength = strength;
            half = spears / 2;
        }

        @Override
        boolean tick(int age) {
            if (age == 0) {
                Vec3 way = sinner.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
                from = boss.position().add(way.scale(2.9)).add(0, 3.2, 0);
                boss.send(new Vision(Kind.ECHO, boss.getId(), sinner.getId(), from, Mth.clamp(strength / 10, 0.6F, 1.5F), List.of(sinner.getEyePosition(), new Vec3(half, 0, 0))));
                ModSounds.playAt(boss.level(), from, ModSounds.DAWN_ECHO_MIRROR, 3, 1);
            }
            if (age == AIM) {
                place = boss.ground(sinner.position());
                boss.show(Kind.ECHO_AIM, place, 0);
                ModSounds.playAt(boss.level(), from, ModSounds.DAWN_ECHO_RETURN, 3, 1);
            }
            if (age < LAND) return true;
            Vec3 side = place.subtract(from).multiply(1, 0, 1).normalize().yRot(Mth.HALF_PI).scale(SPREAD);
            for (int i = -half; i <= half; i++) {
                for (LivingEntity victim : boss.foesAt(place.add(side.scale(i)), RANGE)) {
                    if (boss.isLast()) boss.scorch(victim, SHARE, from);
                    else boss.strike(victim, Mth.clamp(strength * 0.6F, 3, 9), from);
                }
            }
            ModSounds.playAt(boss.level(), place, ModSounds.DAWN_SPEAR_HIT, 2, 0.9F);
            return false;
        }
    }
}
