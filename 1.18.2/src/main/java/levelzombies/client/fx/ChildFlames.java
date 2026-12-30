package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

/** 불꽃 새싹에서 자란 아이만 쓰는 기술. 모습마다 하나씩이다. */
final class ChildFlames extends ChildStage.Piece {
    private static final int[] ROSE = {0xE85018, 0xFFC860, 0xFF8C30, 0xFFF0A0, 0x4A3430}, WISPS = {0xB060FF, 0xE8C0FF, 0x7030C0, 0xFF6CC4}, COALS = {0x3A2C28, 0x4A3430, 0x2C2220};
    private static final double SUN_ENDS = 7.3, COAL_ENDS = 10.6;

    /** 처음 겨눈 쪽 */
    private final Vec3 way;

    ChildFlames(ChildStage stage) {
        super(stage, switch (stage.look.form()) {
            case YELLOW -> SUN_ENDS + 0.6;
            case TREE -> COAL_ENDS + 0.4;
            default -> 5;
        });
        Vec3 gap = flat(stage.feet(0, 0));
        way = gap.length() < 1 ? at(0, 0, -1) : gap.normalize();
    }

    private void flame(Vec3 at, double a, int index, double size) {
        if (size > 0.4) plain("bloom_flame", (a * 12 + index * 3) % 8, at, size).alpha(0.92);
    }

    @Override
    void draw(double a) {
        switch (look.form()) {
            case RED -> roses(a);
            case YELLOW -> sun(a);
            case TREE -> coals(a);
            case WITHER -> wisps(a);
            case RAINBOW -> fireworks(a);
            case RAGE -> storm(a);
        }
    }

    /** 벤 자리를 따라 불꽃 장미가 줄지어 핀다. */
    private void roses(double a) {
        trail(stage.model(), "atk", a, me, yaw, stage.size, a < 2.8 ? max(bump(0.44, 0.5, 0.76, 0.9, a), max(bump(0.86, 0.93, 1.12, 1.28, a), bump(1.72, 1.8, 2, 2.16, a))) : 0, "wp", new int[]{0xFF8C30, 0xE85018, 0xC03010, 0xFFE0A0});
        gather(meUp(14), a, bump(0.02, 0.15, 0.35, 0.5, a), 30, 30, ORANGES);
        Vec3 side = new Vec3(way.z, 0, -way.x);
        for (int i = 0; i < 12; i++) {
            double k = a - 0.55 - 0.03 * i, g = ramp(0, 0.35, k) * (1 - ramp(2.6, 3, k));
            if (g <= 0) continue;
            Vec3 p = land(way.scale(12 + 12 * i).add(side.scale((i % 2 == 0 ? -6 : 6) + 4 * (dice(i, 3) - 0.5))));
            boxRose(p, (0.8 + 0.3 * dice(i, 4)) * g, g, i * 1.7, ROSE, 6);
            flame(up(p, 13 * g), a, i, 9 * g);
            boom(up(p, 6), k, 8, 18, ORANGES, i * 3, 0.55, 1.1);
        }
        cinders(land(way.scale(72)), a, 34 * bump(0.6, 0.9, 3, 3.6, a), 10);
        struck(0, a, a - 0.6);
    }

    /** 곁의 편은 낫고 적은 뜨거워지는 작은 태양 */
    private void sun(double a) {
        double g = ramp(0.7, 1.5, a) * (1 - ramp(SUN_ENDS, SUN_ENDS + 0.4, a));
        Vec3 c = me.add(0, 26 + 40 * ramp(0.7, 1.6, a), 0);
        gather(meUp(18), a, bump(0.05, 0.2, 0.7, 1, a), 44, 40, ORANGES);
        if (g < 0.03) return;
        thing("child_suncore", "spin", a * 2, true, c, -0.12, toEye(c), 0, 0.8 * g);
        glowing(c, 0.22 * g, 0xFF9040, 90);
        for (int i = 0; i < 9; i++) {
            double q = i * CIRCLE / 9 + a * 1.4;
            flame(c.add(sin(q) * 21 * g, 4 * sin(a * 3 + i), cos(q) * 21 * g), a, i, 10 * g);
        }
        // 햇살 꽃잎이 둘레 여섯 칸에 고루 내린다.
        for (int i = 0; i < few(90); i++) {
            double v = wrap(dice(i, 6) + a * 0.8, 1), q = i * 2.4 + a * 0.3, r = 92 * sqrt(dice(i, 8)) * min(1, 0.3 + v);
            leaf(me.add(sin(q) * r, mixed(c.y - me.y, 1, v), cos(q) * r), a * 5 + i, i, a * 3, 0.75 * g * min(1, 6 * (1 - v)), i % 3 > 0 ? GOLDS[i % 4] : ORANGES[i % 3]);
        }
        helix(own, a, ramp(1.6, 2.4, a), ramp(SUN_ENDS - 0.8, SUN_ENDS, a), 10, 40, GOLDS);
        for (int i = 0; i < foes(6) && stage.count() > 0; i++) burn(true, feet(i, a), wrap(a - 1.6, 1.6), a);
    }

    /** 몸 둘레를 도는 숯 조각. 때린 적이 불탄다. */
    private void coals(double a) {
        double g = ramp(0.4, 1, a) * (1 - ramp(COAL_ENDS - 0.5, COAL_ENDS, a));
        gather(meUp(16), a, bump(0.05, 0.2, 0.6, 0.9, a), 40, 34, ORANGES);
        burst(meUp(16), a - 0.8, 12, 30, ORANGES, 2);
        for (int l = 0; l < 3; l++) for (int i = 0; i < 6; i++) {
            double q = i * CIRCLE / 6 + a * (l == 1 ? -1.1 : 0.9) + l * 0.5, r = 12 + 1.5 * sin(a * 2 + i);
            Vec3 p = me.add(sin(q) * r, 6 + 10 * l + sin(i * 2 + a * 2), cos(q) * r);
            slab(p, 0.12, q, 0.1 * sin(i), 5.4 * g, 6.4 * g, 1.8 * g, COALS[(i + l) % 3]);
            slab(p.add(sin(q) * 0.7, 0, cos(q) * 0.7), 0.12, q, 0.1 * sin(i) + 0.5, 4 * g, 0.9 * g, 1.4 * g, 0xFF8C30);
            slab(p.add(sin(q) * 0.7, 0, cos(q) * 0.7), 0.12, q, 0.1 * sin(i) - 0.7, 3 * g, 0.8 * g, 1.4 * g, 0xFFC860);
            if ((i + l) % 4 == 0) flame(up(p, 5), a, i, 6 * g);
        }
        cinders(me, a, 40 * g, 14);
    }

    /** 도깨비불 여섯이 아이 둘레를 돌다가 차례로 날아간다. */
    private void wisps(double a) {
        gather(meUp(18), a, bump(0.05, 0.2, 0.6, 0.9, a), 40, 34, WISPS);
        for (int i = 0; i < 6; i++) {
            double leave = 1.35 + 0.35 * i, u = (a - leave) / 0.35, g = ramp(0.4 + 0.08 * i, 0.8 + 0.08 * i, a), q = i * CIRCLE / 6 + min(a, leave) * 3;
            Vec3 from = me.add(sin(q) * 18, 20 + 5 * sin(q * 2), cos(q) * 18), goal = body(i, a);
            if (u < 1) {
                double v = max(0, u);
                Vec3 p = up(mix(from, goal, v), 12 * sin(v * PI));
                bud(p, 0.95 * g, WISPS[i % 2], a * 6 + i);
                plain("bloom_flame", (a * 12 + i * 3) % 8, up(p, 3), 11 * g).tint(0xC080FF).alpha(0.92);
                for (int j = 1; j < 7; j++) {
                    double w = u > 0 ? max(0, u - j * 0.06) : 0, back = q - (u > 0 ? 0 : j * 0.13);
                    Vec3 tail = u > 0 ? up(mix(from, goal, w), 12 * sin(w * PI)) : me.add(sin(back) * 18, 20 + 5 * sin(back * 2), cos(back) * 18);
                    chip(tail, a * 5 + j, j, 0, (2.2 - 0.3 * j) * g, WISPS[j % 4]);
                }
            }
            burst(goal, a - leave - 0.35, 10, 24, WISPS, i * 5);
            struck(i, a, a - leave - 0.35);
        }
    }

    /** 적의 머리 위로 여섯 빛깔 불꽃을 쏘아 올린다. */
    private void fireworks(double a) {
        gather(meUp(22), a, bump(0.05, 0.2, 0.7, 1, a), 44, 38, HUES);
        for (int i = 0; i < min(6, max(1, stage.count())); i++) {
            double hit = 1.5 + 0.3 * i, k = a - hit;
            Vec3 foe = body(i, a), sky = up(foe, 36);
            comet(meUp(36), sky, (k + 0.5) / 0.5, new int[]{HUES[i], 0xFFE080, WHITE}, 26, (i - 2) * 6, 1);
            burst(sky, k, 26, 52, new int[]{HUES[i], HUES[(i + 1) % 6], WHITE}, i * 7);
            // 불꽃은 버들가지처럼 늘어지며 진다.
            if (k > 0 && k < 1.4) for (int j = 0; j < 12; j++) for (int n = 0; n < 6; n++) {
                double v = k - n * 0.04, q = j * CIRCLE / 12 + i, r = 40 * (1 - Math.exp(-max(0, v) * 4));
                if (v > 0) chip(sky.add(sin(q) * r, 14 * (1 - Math.exp(-v * 4)) * (j % 2 > 0 ? 1.4 : 0.4) - 26 * v * v, cos(q) * r), v * 5 + j, j, 0, (1.9 - 0.2 * n) * (1 - ramp(0.8, 1.4, k)), n == 0 ? WHITE : HUES[(i + j % 2) % 6]);
            }
            struck(i, a, k);
        }
        helix(own, a, ramp(1.7, 2.3, a), ramp(3.2, 3.8, a), 10, 40, HUES);
    }

    /** 적을 끌어들이는 핏빛 불꽃 회오리 */
    private void storm(double a) {
        Vec3 middle = land(stage.middle);
        double k = bump(0.8, 1.3, 3.4, 4, a);
        gather(meUp(18), a, bump(0.05, 0.2, 0.7, 1, a), 44, 38, colors);
        toss(meUp(24), middle, (a - 0.7) / 0.4, colors, 16, 20, 1);
        if (k > 0.02) for (int i = 0; i < few(190); i++) {
            double h = wrap(dice(i, 6) + a * 0.5, 1), q = i * 2.4 + a * (9 - 4 * h), r = (8 + 46 * pow(h, 1.3)) * k * (0.8 + 0.3 * dice(i, 8));
            Vec3 p = middle.add(sin(q) * r, 1 + 72 * h, cos(q) * r);
            if (i % 9 == 0) flame(p, a, i, 11 * k);
            else leaf(p, a * 8 + i, q, a * 5, 1.15 * k * pow(sin(min(1, h * 1.1) * PI), 0.4), i % 4 == 0 ? ORANGES[i % 3] : colors[i % 4]);
        }
        cinders(middle, a, 60 * k, 16);
        for (int i = 0; i < 7; i++) dust(middle, a - 1.2 - 0.35 * i, 10);
        for (int i = 0; i < foes(6); i++) for (int j = 0; j < 7; j += 2) struck(i, a, a - 1.2 - 0.35 * j);
    }
}
