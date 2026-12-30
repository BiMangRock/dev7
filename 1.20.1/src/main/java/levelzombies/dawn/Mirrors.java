package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.dawn.LawRites.flat;

/**
 * 진리의 거울망: 거울이 둥근 울타리를 두른다. 금빛 길은 비키고 파란 빛은 방패로 받아친다.
 * 울타리 밖으로 나가 돌아오지 않으면 신이 광폭해지고, 다시 세운 거울의 파란 빛을 받아쳐야 풀린다.
 */
final class Mirrors extends Rite {
    enum Mode {PURGE, REVENGE, LAST}

    static final double RADIUS = 5.125;
    private static final double CENTER = -2.75;
    /** 머리 위의 거울이 뜨는 자리 */
    private static final double[] UPPER_ANGLES = {-65, 65, 180};
    private static final double UPPER_RADIUS = 3.6;
    private static final double UPPER_HEIGHT = 5.5;

    private static final double WARN = 1.4;
    private static final double HALF_WIDTH = 0.84;
    private static final double DROP_RADIUS = 1.1;
    private static final float GOLD = 0.12F;
    private static final float BLUE = 0.18F;
    private static final float PARRIED = 0.1F;
    private static final float WEAK = 1.5F;

    private static final double OUT = 0.7;
    private static final int LEAVE = 60;
    /** 처음에는 안으로 들어올 시간을 준다. */
    private static final double FENCED = 3;
    /** 최종 단계에서 금빛을 쏘는 때, 둘레의 수, 머리 위의 수. 구한 수마다 다르다. */
    private static final double[][][] VOLLEYS = {
            {{3.6, 1, 0}, {5, 2, 0}, {6.4, 2, 1}, {7.8, 1, 1}, {7.8, 0, 1}},
            {{3.7, 1, 0}, {5.2, 2, 0}, {6.6, 2, 1}, {7.8, 1, 1}},
            {{3.8, 1, 0}, {5.6, 2, 1}, {7.4, 1, 1}},
            {{3.8, 1, 0}, {5.7, 2, 0}, {7.5, 1, 1}},
            {{3.8, 1, 0}, {5.7, 1, 1}, {7.5, 1, 0}},
            {{3.8, 1, 0}, {6.4, 1, 0}, {7.8, 1, 0}},
            {{4, 1, 0}, {6.6, 1, 0}}};
    /** 금빛을 쏘는 거울이 서 있는 쪽(도) */
    private static final int[] LAST_ANGLES = {30, 210, 90, 250, 130, 300};

    /** 빛 하나. 겨눈 뒤에는 end가 정해진다. */
    private static final class Shot {
        private final int mirror;
        private final int at;
        private final boolean blue;
        private Vec3 end;
        private LivingEntity foe;

        private Shot(int mirror, double at, boolean blue) {
            this.mirror = mirror;
            this.at = ticks(at);
            this.blue = blue;
        }
    }

    private final Mode mode;
    private final Vec3 center;
    private final int around;
    private final List<Vec3> mirrors = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final Map<LivingEntity, Integer> outside = new HashMap<>();
    private int blues;
    private int parries;
    private int lastBlue;
    private int fellAt = -1;
    private boolean over;

    Mirrors(DawnPriest boss, Mode mode) {
        super(boss, mode == Mode.LAST ? 18.2 : mode == Mode.PURGE ? 14 : 10);
        this.mode = mode;
        center = boss.on(0, CENTER);
        boolean last = boss.isLast();
        around = last ? Mercy.MIRRORS[boss.saved()] : 6;
        for (int i = 0; i < around; i++) mirrors.add(circle((i + (last ? 0 : 0.5)) * 360 / around, RADIUS));
        if (last) for (int i = 0; i < Mercy.UPPER_MIRRORS[boss.saved()]; i++) mirrors.add(circle(UPPER_ANGLES[i], UPPER_RADIUS).add(0, UPPER_HEIGHT, 0));
        switch (mode) {
            case PURGE -> {
                gold(0, 3.8);
                gold(3, 5.7);
                gold(1, 5.7);
                gold(4, 7.6);
                gold(2, 7.6);
                blue(5, 10);
            }
            case REVENGE -> blue(near(330), 5.4);
            case LAST -> {
                int shot = 0, drop = 0, upper = mirrors.size() - around;
                for (double[] volley : VOLLEYS[boss.saved()]) {
                    for (int i = 0; i < volley[1]; i++) gold(near(LAST_ANGLES[shot++ % LAST_ANGLES.length]), volley[0] + i * 0.3);
                    if (upper > 0) for (int i = 0; i < volley[2]; i++) gold(around + drop++ % upper, volley[0] + 0.15);
                }
                blue(near(330), 9.8);
                blue(near(150), 12.1);
            }
        }
    }

    private Vec3 circle(double degrees, double radius) {
        double angle = degrees * Mth.DEG_TO_RAD;
        return center.add(Math.sin(angle) * radius, 0, -Math.cos(angle) * radius);
    }

    /** 그쪽에 가장 가까이 선 거울 */
    private int near(double degrees) {
        Vec3 want = circle(degrees, RADIUS);
        int best = 0;
        for (int i = 1; i < around; i++) if (flat(mirrors.get(i), want) < flat(mirrors.get(best), want)) best = i;
        return best;
    }

    private void gold(int mirror, double at) {
        shots.add(new Shot(mirror, at, false));
    }

    private void blue(int mirror, double at) {
        shots.add(new Shot(mirror, at, true));
        blues++;
        lastBlue = ticks(at);
    }

    @Override
    void tick(int age) {
        if (age == 0) {
            boss.start(Gesture.BEAT);
            boss.send(new Vision(Kind.MIRRORS, boss.getId(), -1, center, around, mirrors));
            boss.playSound(ModSounds.DAWN_MIRRORS, 4, 1);
            boss.foes().forEach(foe -> DawnPriest.tell(foe, mode == Mode.REVENGE ? "parry_blue" : "mirrors"));
        }
        if (at(age, 1.3)) boss.keep(Gesture.GENESIS);
        if (fellAt < 0) boss.hover(0, boss.isLast() ? DawnPriest.FLY : 3.6, 4.4);
        else fall(age - fellAt);
        for (Shot shot : shots) {
            if (age == shot.at - ticks(WARN)) aim(shot);
            if (age == shot.at) shoot(shot, age);
        }
        if (mode != Mode.REVENGE && age > ticks(FENCED) && age < lastBlue) watch(age);
    }

    // ---- 빛 ----

    private void aim(Shot shot) {
        List<LivingEntity> foes = boss.foes();
        if (foes.isEmpty()) return;
        Vec3 from = mirrors.get(shot.mirror);
        // 파란 빛은 방패를 든 사람을 먼저 겨눈다.
        LivingEntity foe = shot.blue ? foes.stream().min(Comparator.comparing((LivingEntity one) -> !one.isBlocking()).thenComparing(one -> !(one instanceof Player)).thenComparingDouble(one -> flat(one.position(), center))).orElseThrow() : boss.anyFoe();
        shot.foe = foe;
        Vec3 way = foe.position().subtract(from).multiply(1, 0, 1).normalize();
        boolean upper = shot.mirror >= around;
        shot.end = upper ? boss.ground(foe.position()) : from.add(way.scale(RADIUS * 2 + 1));
        Vec3 timing = new Vec3(WARN / boss.pace(), shot.mirror, 0);
        if (shot.blue) {
            boss.send(new Vision(Kind.AIM, boss.getId(), foe.getId(), from, 0, List.of(foe.position(), timing)));
            DawnPriest.tell(foe, "parry");
        } else boss.send(new Vision(upper ? Kind.DROP : Kind.RAY, boss.getId(), -1, from, (float) (upper ? DROP_RADIUS : HALF_WIDTH), List.of(shot.end, timing)));
    }

    private void shoot(Shot shot, int age) {
        if (shot.end == null) return;
        Vec3 from = mirrors.get(shot.mirror);
        ModSounds.playAt(boss.level(), from, ModSounds.DAWN_RAY, shot.blue ? 4 : 2, shot.blue ? 0.7F : 1.1F);
        ModSounds.playAt(boss.level(), from, ModSounds.DAWN_MIRROR_BREAK, 1.2F, 1.2F);
        if (shot.blue) meet(shot, from, age);
        else if (shot.mirror >= around) for (LivingEntity victim : boss.foesAt(shot.end, DROP_RADIUS)) boss.scorch(victim, GOLD, null);
        else {
            Vec3 way = shot.end.subtract(from);
            double angle = Math.atan2(way.x, way.z);
            for (LivingEntity foe : boss.foes()) if (LawRites.isIn(foe, from, angle, HALF_WIDTH) && foe.position().subtract(from).dot(way) > 0) boss.scorch(foe, GOLD, null);
        }
    }

    private void meet(Shot shot, Vec3 from, int age) {
        if (shot.foe == null || !shot.foe.isAlive()) return;
        if (DawnPriest.blocks(shot.foe, from)) {
            parries++;
            boss.show(Kind.PARRY, shot.foe);
            ModSounds.playAt(boss.level(), shot.foe.position(), ModSounds.DAWN_PARRY, 4, 1);
            if (parries < blues) return;
            fellAt = age;
            boss.calmDown();
        } else {
            boss.scorch(shot.foe, BLUE, null);
            if (mode == Mode.REVENGE) boss.stayEnraged();
        }
    }

    // ---- 떨어지면 ----

    private void fall(int age) {
        boss.hover(0, 0, 2.5, 3.4);
        if (age == 8) {
            boss.start(Gesture.HURT);
            boss.burnSelf(PARRIED);
        }
        if (age == 20) boss.keep(Gesture.TIRED);
        if (age == 66) boss.keep(Gesture.IDLE);
    }

    // ---- 울타리 ----

    private void watch(int age) {
        for (LivingEntity foe : boss.foes()) {
            if (!(foe instanceof Player) || flat(foe.position(), center) < RADIUS + OUT) {
                outside.remove(foe);
                continue;
            }
            int out = outside.merge(foe, 1, Integer::sum);
            if (out % 20 == 1) {
                boss.send(new Vision(Kind.STRAY, boss.getId(), foe.getId(), foe.position(), (LEAVE - out) / 20F, List.of()));
                DawnPriest.tell(foe, "stray");
            }
            if (out < LEAVE) continue;
            over = true;
            boss.enrage(foe);
            return;
        }
    }

    @Override
    boolean isOver(int age) {
        return over || super.isOver(age) || (fellAt >= 0 ? age - fellAt > 72 : age > lastBlue + 24);
    }

    @Override
    boolean guards(DamageSource source) {
        return mode == Mode.REVENGE && fellAt < 0;
    }

    @Override
    float weakness() {
        return fellAt >= 0 ? WEAK : 1;
    }
}
