package levelzombies.client.fx;

import levelzombies.child.Age;
import levelzombies.child.Form;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.atan2;
import static java.lang.Math.cos;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

/** 여섯 모습이 저마다 쓰는 기술: 기본 공격과, 숙련, 달인, 명인이 되면서 얻는 것. 때는 규칙(Fights)과 같다. */
final class ChildArts extends ChildStage.Piece {
    private static final int[] BLADE = {0xF8687C, 0xE03854, 0xB81C3C, 0xFFC8D0}, STAFF = {0xFFB820, 0xFFD848, 0xFFF0A0, 0xFFFBE0}, FLAMES = {0xFFA030, 0xFFE0A0, 0xFF7820, 0xFFF0C0};
    /** 해바라기밭의 옆, 앞뒤, 크기. 주인과 아이를 가리지 않게 비워 둔다. */
    private static final double[][] FIELD = {{-24, 4, 0.62}, {25, -7, 0.7}, {-10, 19, 0.5}, {10, -20, 0.75}, {-14, -17, 0.72}, {29, 14, 0.5}, {38, -18, 0.66}, {-31, -12, 0.58}, {24, -27, 0.72},
            {-2, -31, 0.66}, {42, 2, 0.54}, {-27, 20, 0.46}, {8, 25, 0.42}, {-22, -30, 0.6}};
    private static final double[] FIELD_SIZES = IntStream.range(0, FIELD.length).mapToDouble(i -> FIELD[i][2]).toArray();
    private static final double[] RING_SIZES = {0.6, 0.74};
    /** 오래 남는 것이 사라지는 때 */
    private static final double SHADE_ENDS = 9.2, SUN_ENDS = 7.6;

    private final String model;
    private final double size;
    private final Vec3 start;

    ChildArts(ChildStage stage) {
        super(stage, length(stage));
        model = stage.model();
        size = stage.size;
        start = stage.owner(0);
    }

    private static double length(ChildStage stage) {
        return switch (stage.act()) {
            case MASTER -> stage.look.form() == Form.TREE ? SHADE_ENDS + 0.6 : stage.look.form() == Form.YELLOW ? SUN_ENDS + 0.8 : 5.4;
            case ATTACK -> stage.look.form() == Form.YELLOW ? 6.2 : 5.2;
            default -> 5;
        };
    }

    @Override
    void draw(double a) {
        switch (stage.act()) {
            case SKILLED -> skilled(a);
            case EXPERT -> expert(a);
            case MASTER -> master(a);
            default -> attack(a);
        }
    }

    // ---- 도구 ----

    private String clip() {
        return stage.act().clip(look.form());
    }

    private void blade(double a, double power, String clip, String bone) {
        trail(model, clip, a, me, yaw, size, power, bone, BLADE);
    }

    private void staff(double a, double power) {
        streak(model, clip(), a, me, yaw, size, power, -9, 9, STAFF);
    }

    private void wand(double a, double power) {
        streak(model, clip(), a, me, yaw, size, power, -13, 9, HUES);
    }

    /** 요술봉을 휘두르는 때 */
    private static double waving(double a) {
        return max(max(bump(0.36, 0.5, 0.8, 1, a), bump(1.05, 1.15, 1.4, 1.6, a)), max(bump(1.8, 1.9, 2.15, 2.35, a), bump(2.38, 2.46, 2.7, 2.95, a)));
    }

    private static double swinging(double a) {
        return max(bump(0.44, 0.5, 0.76, 0.9, a), max(bump(0.86, 0.93, 1.12, 1.28, a), bump(1.72, 1.8, 2, 2.16, a)));
    }

    private Vec3 tip(double a) {
        return tip(model, clip(), a, me, yaw, size, "sf", 2);
    }

    /** 아이와 주인 사이의 해바라기밭 */
    private void field(int count, double k, double end) {
        Vec3 middle = mix(land(me), land(own), 0.6);
        List<Vec3> places = IntStream.range(0, count).mapToObj(i -> land(middle.add(FIELD[i][0], 0, FIELD[i][1]))).toList();
        garden(places, FIELD_SIZES, k, end, 0.05);
    }

    private void healing(double a, double from, double full, double out, double gone) {
        helix(own, a, ramp(from, full, a), ramp(out, gone, a), 10, 40, GOLDS);
    }

    // ---- 기본 공격 ----

    private void attack(double a) {
        boolean grown = look.age() == Age.ADULT;
        int[] C = colors;
        switch (look.form()) {
            case RED -> {
                Vec3 moved = stage.moved();
                if (moved.length() > 2.4 && a < 2.5) for (int i = 0; i < 16; i++)
                    leaf(me.subtract(moved.scale(i / 5.0)).add(4 * sin(i * 4), 10 + 12 * sin(i * 2.3), 4 * cos(i * 5)), a * 7 + i, i, a * 5, 0.5 * (1 - i / 17.0), C[i % 4]);
                if (a < 2.8) blade(a, swinging(a), "atk", "wp");
                // 힘을 모을 때 꽃잎이 칼로 모여든다.
                for (double[] when : new double[][]{{0.1, 0.46, 18}, {1.12, 1.4, 26}}) {
                    if (a <= when[0] || a >= when[1]) continue;
                    double u = lin(when[0], when[1], a);
                    for (int i = 0; i < when[2]; i++) {
                        double v = clamp(u * 1.5 - dice(i, 3) * 0.5), q = i * 2.4 + a * 5, r = 34 * (1 - v) + 4;
                        leaf(me.add(sin(q) * r, 4 + 20 * dice(i, 8) * (1 - v) + 10 * v, cos(q) * r), a * 8 + i, i, a * 5, 0.6 * sin(v * PI), C[i % 4]);
                    }
                }
                double[] hits = {0.56, 0.98, 1.92};
                for (int i = 0; i < 3; i++) {
                    double k = a - hits[i];
                    boom(body(0, a), k, i == 2 ? 44 : 22, i == 2 ? 46 : 30, C, i * 5, 0.7, 1.5);
                    struck(0, a, k);
                    dust(land(me), k, i == 2 ? 22 : 8);
                }
                boom(up(land(me).add(front(yaw).scale(12)), 3), a - 1.92, 40, 52, C, 11, 0.75, 1.8, 0.7);
            }
            case YELLOW -> {
                double k = a - 1.72;
                int[] gold = fire ? FLAMES : GOLDS;
                Vec3 M = land(own), Q = land(me);
                if (a < 3) {
                    gather(tip(a), a, bump(0.02, 0.2, 0.5, 0.8, a), 40, 34, gold);
                    streak(model, "atk", a, me, yaw, size, bump(0.3, 0.5, 1.6, 1.82, a), -9, 9, gold[2], gold[0], gold[1], gold[3]);
                    helix(me, a * 1.4, ramp(0.6, 1.3, a), ramp(1.5, 1.8, a), 13, 46, gold);
                }
                // 짚은 자리에서 주인 쪽으로 해바라기가 차례로 피어 간다.
                int ring = grown ? 9 : 5;
                List<Vec3> places = IntStream.range(0, 4 + ring).mapToObj(i -> {
                    if (i < 4) return land(mix(Q, M, i < 2 ? 0.28 : 0.52).add(i % 2 == 0 ? -3 : 3, 0, i % 2 == 0 ? -11 : 11));
                    return land(M.add(around((i - 4) * CIRCLE / ring + 0.5, i % 2 == 0 ? 19 : 24, 0)));
                }).toList();
                garden(places, RING_SIZES, k, 3.7, 0.06);
                helix(own, a, ramp(0.45, 1.2, k), ramp(3.1, 3.9, k), 11, 42, gold);
                if (k > 0.4 && k < 3.6) for (int i = 0; i < 16; i++) {
                    double v = wrap(k * 0.55 + dice(i, 3), 1), q = i * 2.4 + k;
                    if (i % 4 > 0) bud(own.add(sin(q) * 17, 4 + 40 * v, cos(q) * 17), 0.5 * sin(v * PI), gold[i % 4], k * 2 + i);
                    else heart(own.add(12 * sin(i * 2.1 + k), 20 + 22 * v, 9), 0.6 * sin(v * PI), toEye(own));
                }
                glowing(ownUp(16), 0.24 * bump(0.2, 0.7, 3, 3.8, k), 0xFFE080, 90);
                burst(up(Q, 4), k, 14, 30, gold, 2);
                dust(Q, k, 12);
            }
            case TREE -> {
                Vec3 shield = meUp(20).add(front(yaw).scale(9));
                pop(shield, a - 0.92, 34, 0xFFF0C8);
                boom(shield, a - 0.92, 12, 22, new int[]{0xA4825C, 0x846244, 0xE0CAA4}, 1, 0.5, 1);
                double k = a - 1.72;
                if (k > 0 && k < 1) for (int i = 0; i < 40; i++) {
                    double y = yaw + (dice(i, 8) - 0.5) * 1.5, r = 10 + 56 * (1 - pow(1 - k, 2.4)) * (0.5 + 0.6 * dice(i, 9));
                    leaf(me.add(-sin(y) * r, 5 + 20 * dice(i, 7) + 5 * sin(k * 8 + i), -cos(y) * r), k * 7 + i, i, k * 5, 0.8 * (1 - ramp(0.5, 1, k)), C[i % 3]);
                }
                boom(shield, k, 34, 40, C, 4);
                pop(shield, k, 80, 0xE4FFC0);
                for (int i = 0; i < foes(3); i++) burn(fire, feet(i, a), k, a);
            }
            case WITHER -> {
                slash(meUp(17), yaw, a - 1.04, 27, C, -1.5, 1.5, 0.2);
                boom(body(0, a), a - 1.12, 26, 32, C, 4, 0.7, 1.5);
                struck(0, a, a - 1.12);
                Vec3 hand = meUp(17), goal = body(1, a);
                double u = (a - 2.08) / 0.45, k = a - 2.53;
                if (u > 0 && u < 1) {
                    boxRose(up(mix(hand, goal, u), 16 * sin(u * PI)), 0.8, 0.6, a * 9, BLACK_ROSE, 0);
                    for (int i = 1; i < 8; i++) {
                        double v = max(0, u - i * 0.05);
                        chip(up(mix(hand, goal, v), 16 * sin(v * PI)), i, a, 0, 1.8 - 0.2 * i, i % 2 > 0 ? 0x32283E : 0xD8389C);
                    }
                }
                boom(goal, k, 30, 26, C, 6);
                if (k > 0 && k < 2.4) motes(feet(1, a), a, 1 - ramp(1.9, 2.4, k), 30, 13, 40, 0xD8389C, 0x32283E, 0x685476);
            }
            case RAINBOW -> {
                if (a < 3.2) {
                    gather(tip(a), a, max(bump(0.02, 0.2, 0.45, 0.6, a), bump(2.15, 2.3, 2.45, 2.6, a)), 44, 36, HUES);
                    wand(a, waving(a));
                }
                Vec3 one = body(0, a), two = body(1, a), heart = ownUp(20);
                Vec3 wand = tip(min(a, 0.6));
                for (int w = -1; w < 2; w++) comet(wand, one, (a - 0.62 - 0.03 * abs(w)) / 0.3, THREE[0], 4 + 5 * abs(w), 15 * w, w != 0 ? 0.8 : 1.15);
                burst(one, a - 0.92, 14, 26, THREE[0], 1);
                struck(0, a, a - 0.92);
                wand = tip(min(a, 1.3));
                for (int w = -1; w < 2; w += 2) comet(wand, heart, (a - 1.32) / 0.35, THREE[1], 16, 12 * w);
                burst(heart, a - 1.67, 8, 16, THREE[1], 3);
                helix(own, a, ramp(1.62, 2.22, a), ramp(2.8, 3.5, a), 11, 42, THREE[1]);
                wand = tip(min(a, 2));
                for (int w = -1; w < 2; w += 2) comet(wand, ownUp(14), (a - 2.02) / 0.32, THREE[2], 8, 14 * w);
                guard(own, a, bump(2.27, 2.62, 4.4, 5.1, a));
                Vec3 top = tip(min(a, 2.55));
                fan(top, a - 2.55, 46, HUES);
                for (int n = 0; n < 2; n++) {
                    Vec3 goal = n == 0 ? one : two;
                    double far = 0.25 + 0.05 * n;
                    for (int i = 0; i < 6; i++) comet(top, goal, (a - 2.55 - 0.01 * i) / far, new int[]{HUES[i], WHITE}, 12, (i - 2.5) * 7, 0.75, 14);
                    burst(goal, a - 2.55 - far, 18, 32, HUES, n * 7);
                    struck(n, a, a - 2.55 - far);
                }
            }
            case RAGE -> {
                motes(me, a, 0.4 + 0.6 * bump(0, 0.6, 2.76, 3.76, a), 26, 15, 40, 0xCC1828, 0xFF8070, 0xFFC060);
                if (a < 1.1) for (int i = 0; i < few(40); i++) {
                    double u = wrap(a * 0.9 + dice(i, 1), 1), q = i * 2.4 + a * 2;
                    leaf(me.add(sin(q) * 48 * (1 - u), 8 + 18 * dice(i, 2) * (1 - u) + 10 * u, cos(q) * 48 * (1 - u)), a * 5 + i, i, a * 4, 0.7 * u, C[i % 4]);
                }
                double k = a - 1.1;
                if (k > 0 && k < 1) for (int i = 0; i < 60; i++) {
                    double q = i * CIRCLE / 60 + k, r = 10 + 46 * (1 - pow(1 - k, 2.2)) * (0.85 + 0.3 * dice(i, 4));
                    leaf(me.add(sin(q) * r, 6 + 22 * dice(i, 6), cos(q) * r), k * 8 + i, q, k * 5, 0.95 * (1 - ramp(0.6, 1, k)), C[i % 4]);
                }
                pop(meUp(18), k, 130, 0xFF5040);
                double[] throwing = {1.6, 2.2, 2.76};
                for (int i = 0; i < 3; i++) {
                    double u = (a - throwing[i]) / 0.2, hit = a - throwing[i] - 0.16;
                    Vec3 goal = body(i, a);
                    for (int j = 0; j < (i == 2 ? 34 : 18); j++) {
                        double v = u - 0.035 * j;
                        if (v < 0 || v > 1) continue;
                        double wild = 16 + 14 * sin(v * PI);
                        leaf(mix(meUp(20), goal, v).add((dice(j, i) - 0.5) * wild, (dice(j, i + 3) - 0.5) * wild, (dice(j, i + 6) - 0.5) * wild), a * 12 + j, j, a * 9, 1.05, C[j % 4]);
                    }
                    boom(goal, hit, i == 2 ? 50 : 26, i == 2 ? 48 : 32, C, i * 3, 0.8, 1.5);
                    pop(goal, hit, 60, 0xFF6050);
                    burn(fire, feet(i, a), hit, a);
                }
            }
        }
    }

    // ---- 숙련 ----

    /** 꽃잎이 초승달 모양으로 날아간다. */
    private void crescent(Vec3 from, Vec3 way, double age, double radius, double lean) {
        if (age < 0 || age > 0.55) return;
        double k = 1 - ramp(0.35, 0.55, age);
        Vec3 c = from.add(way.scale(14 + 150 * age)), side = new Vec3(way.z, 0, -way.x);
        for (int i = 0; i < 72; i++) {
            double u = (i % 24 / 23.0 - 0.5) * 2, q = u * 1.25;
            int row = i / 24;
            double b = radius * (cos(q) - 0.55) - row * 2.6;
            leaf(c.add(way.scale(b)).add(side.scale(radius * sin(q))).add(0, lean * u * radius * 0.6 + 1.4 * sin(i * 5), 0), age * 9 + i, i, age * 6, (1.05 - 0.45 * abs(u)) * k, colors[row > 0 ? i % 2 : 3]);
        }
    }

    private void skilled(double a) {
        int[] C = colors;
        switch (look.form()) {
            case RED -> {
                blade(a, a < 2.8 ? swinging(a) : 0, "atk", "wp");
                double[] when = {0.52, 0.92, 1.92}, hits = {0.62, 0.98, 1.98}, lean = {0.3, -0.3, 0.02};
                for (int i = 0; i < 3; i++) {
                    crescent(meUp(13), flat(feet(i, a).subtract(me)).normalize(), a - when[i], i == 2 ? 22 : 16, lean[i]);
                    struck(i, a, a - hits[i]);
                    boom(body(i, a), a - hits[i], 12, 22, C, i);
                }
            }
            case YELLOW -> {
                staff(a, bump(0.3, 0.5, 1.6, 1.82, a));
                double k = a - 1.72;
                burst(up(land(me), 4).add(front(yaw).scale(6)), k, 12, 26, GOLDS, 2);
                field(14, k, 2.1);
                healing(a, 2.12, 2.82, 3.72, 4.32);
                helix(me, a, ramp(0.6, 1.3, k), ramp(2, 2.6, k), 11, 44, GOLDS);
                glowing(mix(me, own, 0.6), 0.4 * bump(0.2, 0.7, 2, 2.6, k), 0xFFE080, 130);
            }
            case TREE -> {
                double k = a - 0.5;
                for (int i = 0; i < 7; i++) {
                    double g = ramp(0.07 * i, 0.45 + 0.07 * i, k) * (1 - ramp(3.2, 3.6, k));
                    Vec3 p = land(at((i - 3) * 11, 0, -20 + 2 * pow(abs(i - 3), 1.2)));
                    sapling(p, (1.75 + 0.3 * (i % 2)) * g, i);
                    boom(up(p, 3), k - 0.07 * i, 6, 12, C, i, 0.45, 0.9);
                }
                boom(meUp(14).add(front(yaw).scale(16)), a - 1.72, 30, 44, C, 3);
                for (int i = 0; i < foes(3); i++) struck(i, a, a - 1.72);
            }
            case WITHER -> {
                slash(meUp(17), yaw, a - 1.04, 24, C, -1.5, 1.5, 0.2);
                for (int i = 0; i < foes(3); i++) {
                    for (int j = 0; j < 4; j++) {
                        double hit = a - 1.75 - 0.2 * i - j * 0.1, u = clamp((hit + 0.5) / 0.5);
                        Vec3 c = feet(i, a).add(7 * sin(j * 2.2 + i), 0, 7 * cos(j * 2.2 + i));
                        if (u > 0 && hit < 1.5) boxRose(up(c, u < 1 ? 74 * (1 - u * u) + (j > 0 ? 0 : 30) : 0), (0.75 + 0.15 * (j % 2)) * (1 - ramp(1.1, 1.5, hit)), u < 1 ? 0.75 : 0.85, u < 1 ? a * 5 + j : j, BLACK_ROSE, u < 1 ? 0 : 3);
                        boom(c, hit, 8, 16, C, i * 4 + j, 0.5, 1);
                    }
                    struck(i, a, a - 1.75 - 0.2 * i);
                }
            }
            case RAINBOW -> {
                wand(a, waving(a));
                for (int n = 0; n < 3; n++) {
                    double h = 0.6 + 0.7 * n;
                    Vec3 from = tip(min(a, h));
                    for (int m = 0; m < 3; m++) {
                        Vec3 goal = m == 0 ? body(n, a) : m == 1 ? ownUp(18) : meUp(16);
                        comet(from, goal, (a - h) / 0.35, THREE[m], 8 + 6 * m, (m == 0 ? -9 : m == 1 ? 10 : 0) * (n % 2 > 0 ? -1 : 1));
                        burst(goal, a - h - 0.35, m > 0 ? 6 : 12, m > 0 ? 15 : 26, THREE[m], n * 5 + m);
                    }
                    struck(n, a, a - h - 0.35);
                }
                helix(own, a, ramp(1.65, 2.3, a), ramp(3, 3.6, a), 10, 40, THREE[1]);
                guard(me, a, bump(2.35, 2.7, 4, 4.7, a));
                fan(meUp(34), a - 2.55, 46, HUES);
            }
            case RAGE -> {
                double k = a - 1.4;
                if (k > 0 && k < 1.6) for (int i = 0; i < few(150); i++) {
                    double g = 1 - pow(1 - clamp(k / 0.9), 2.4), q = i * 2.4 + k * 5, r = 6 + 78 * g * (0.3 + 0.7 * dice(i, 2));
                    leaf(me.add(sin(q) * r, 3 + 34 * dice(i, 9) * (0.4 + 0.6 * g), cos(q) * r), k * 7 + i, i, k * 5, 0.95 * (1 - ramp(1, 1.6, k)), C[i % 4]);
                }
                pop(meUp(18), k, 130, 0xFF5040);
                for (int i = 0; i < foes(3); i++) struck(i, a, a - 1.65);
            }
        }
    }

    // ---- 달인 ----

    private void expert(double a) {
        int[] C = colors;
        switch (look.form()) {
            case RED -> {
                double both = max(bump(1.24, 1.32, 1.46, 1.6, a), bump(1.7, 1.8, 2.4, 2.55, a));
                blade(a, max(bump(0.3, 0.38, 0.5, 0.62, a), both), "dual", "wp");
                blade(a, max(bump(0.6, 0.68, 0.8, 0.92, a), both), "dual", "r2");
                if (a > 1.7 && a < 2.7) for (int i = 0; i < 40; i++) {
                    double q = i * 2.4 + a * 11, r = 12 + 16 * dice(i, 2);
                    leaf(me.add(sin(q) * r, 3 + 26 * wrap(dice(i, 4) + a * 0.7, 1), cos(q) * r), a * 8 + i, i, a * 5, 0.75 * bump(1.7, 1.9, 2.4, 2.7, a), C[i % 4]);
                }
                double[] hits = {0.42, 0.72, 1.4, 1.95, 2.35};
                for (int i = 0; i < 5; i++) {
                    boom(body(i / 2, a), a - hits[i], 16, 28, C, i * 5, 0.7, 1.5);
                    struck(i / 2, a, a - hits[i]);
                }
            }
            case YELLOW -> {
                staff(a, bump(0.3, 0.5, 2.3, 2.6, a));
                field(7, a - 0.7, 2.6);
                healing(a, 0.9, 1.6, 3, 3.6);
                for (int i = 0; i < foes(3); i++) sunbeam(i, a, a - 0.75 - 0.45 * i);
            }
            case TREE -> {
                double g = ramp(0.7, 1.4, a) * (1 - ramp(3.6, 4, a));
                if (g < 0.03) return;
                for (int n = 0; n < foes(5); n++) {
                    Vec3 c = feet(n, a);
                    bind(c, n, g);
                    Vec3 from = land(me), gap = c.subtract(from);
                    double length = gap.length();
                    for (int i = 1; i < 20; i++) {
                        double u = i / 20.0, turn = atan2(gap.x, gap.z), sway = 3 * sin(i * 0.9 + n);
                        if (u < g * 1.4) slab(land(from.add(gap.scale(u)).add(cos(turn) * sway, 0, -sin(turn) * sway)).add(0, 1, 0), 0, turn + 0.5 * cos(i * 0.9 + n), 0, 1.5, 1.6, length / 17, i % 4 > 0 ? 0x448834 : 0x64AC44);
                    }
                    struck(n, a, a - 1.72 - 0.1 * n);
                    struck(n, a, a - 2.3 - 0.1 * n);
                    boom(up(c, 10), a - 1.72 - 0.1 * n, 12, 22, C, n);
                }
            }
            case WITHER -> {
                slash(meUp(18), yaw, a - 1.04, 26, C, -1.5, 1.5, -0.2);
                double g = ramp(0.3, 0.8, a) * (1 - ramp(3.4, 3.8, a));
                Vec3 mark = feet(1, a), side = flat(me.subtract(mark)).normalize().scale(17), q = mix(me.add(4, 0, -10), mark.add(side), ramp(0.5, 1, a));
                double turn = facing(mark.subtract(q));
                if (g > 0.03) actor(model, model, bones -> bones.play(a > 0.3 && a < 3.4 ? "atk" : "idle", (float) max(0, a - 0.28), false, 1), q, 0, turn, 0, size, size, size, 1 - g);
                motes(q, a, g, 40, 10, 38, 0x32283E, 0x685476, 0xD8389C);
                slash(up(q, 18), turn, a - 1.32, 24, C, -1.5, 1.5, 0.2);
                struck(0, a, a - 1.12);
                boom(body(0, a), a - 1.12, 18, 28, C, 1);
                for (double h : new double[]{1.4, 2.2}) {
                    struck(1, a, a - h);
                    boom(body(1, a), a - h, 18, 28, C, h);
                }
            }
            case RAINBOW -> bridge(a);
            case RAGE -> {
                for (int n = 0; n < 3; n++) {
                    double k = a - 1.5 - 0.25 * n;
                    if (k > 0 && k < 0.8) for (int i = 0; i < 64; i++) {
                        double q = i * CIRCLE / 64 + n, r = 8 + 105 * k;
                        leaf(me.add(sin(q) * r, 8 + 7 * n + 2 * sin(i * 3), cos(q) * r), k * 10 + i, q, 1.2, 1.05 * (1 - ramp(0.5, 0.8, k)), C[(i + n) % 4]);
                    }
                    pop(meUp(18), k, 90, 0xFF5040);
                    for (int i = 0; i < foes(3); i++) struck(i, a, a - 1.7 - 0.25 * n);
                }
            }
        }
    }

    /** 하늘에 뜬 작은 해가 적 하나를 내리쬔다. */
    private void sunbeam(int i, double a, double k) {
        if (k < 0) return;
        Vec3 foe = feet(i, a), top = foe.add(4, 60, 0);
        double g = ramp(0, 0.45, k) * (1 - ramp(1.15, 1.5, k)), v0 = bump(0.5, 0.62, 0.95, 1.2, k);
        thing("child_suncore", "spin", a * 2, true, top, -0.75, toEye(top), 0, 0.62 * g * (1 + 0.16 * bump(0.5, 0.6, 0.62, 0.85, k)));
        glowing(top, 0.28 * g, 0xFFD060, 60);
        if (v0 > 0.02) for (int j = 0; j < few(84); j++) {
            double v = wrap(dice(j, i) + k * 2.6, 1), q = j * 2.4 + v * 5, r = 2 + 7 * sqrt(dice(j, 5));
            leaf(foe.add(sin(q) * r + 4 * (1 - v), 62 * (1 - v), cos(q) * r), 1.4, q, v * 3, 0.8 * v0 * min(1, 5 * (1 - v)), GOLDS[j % 4]);
            if (j % 9 == 0) bud(foe.add(sin(q) * r, 62 * (1 - v), cos(q) * r), 0.5 * v0, GOLDS[j % 3], v * 9 + j);
        }
        burst(up(foe, 14), k - 0.85, 11, 26, GOLDS, i * 5);
        burn(true, foe, k - 0.85, a);
    }

    /** 적의 다리를 감고 올라가는 덩굴 */
    private void bind(Vec3 c, int n, double g) {
        for (int i = 0; i < 26; i++) {
            double u = i / 26.0, q = u * CIRCLE * 2.4 + n;
            if (u > g) break;
            slab(c.add(sin(q) * 6.4, 1 + 21 * u, cos(q) * 6.4), 0, q, 0.28, 4.2, 1.6, 1.6, i % 3 > 0 ? 0x448834 : 0x64AC44);
            if (i % 5 == 2) slab(c.add(sin(q) * 8, 3 + 21 * u, cos(q) * 8), 0.5, q, 0.5, 3, 0.7, 4, 0x8CCC5C);
            if (i % 9 == 4) bud(c.add(sin(q) * 8, 3 + 21 * u, cos(q) * 8), 0.6, 0xFFB0D0, q);
        }
    }

    /** 아이의 뒤에서 주인의 뒤까지 걸리는 무지개 */
    private static Vec3 arch(Vec3 from, Vec3 to, double u, double row) {
        double q = PI * u, r = 1 - row * 0.062, x = 0.5 - 0.5 * cos(q) * r;
        return at(mixed(from.x, to.x, x), mixed(from.y, to.y, x) + 58 * sin(q) * r, mixed(from.z, to.z, x));
    }

    private static double snap(double value) {
        return Math.round(value / 2.5) * 2.5;
    }

    /** 보는 사람 바로 앞에 걸린 것은 눈을 가리지 않게 작아진다. */
    private double clear(Vec3 at) {
        return ramp(24, 52, at.distanceTo(eye()));
    }

    private void bridge(double a) {
        wand(a, bump(0.45, 0.6, 1.55, 1.8, a));
        double g = ramp(0.55, 1.5, a), out = ramp(3.5, 4.1, a);
        // 무지개는 아이와 주인을 잇는 선보다 조금 더 멀리까지 걸린다.
        Vec3 way = flat(own.subtract(me)), middle = mix(land(me), land(own), 0.5);
        way = way.length() < 1 ? at(1, 0, 0) : way.normalize();
        double half = max(40, own.distanceTo(me) / 2 + 26);
        Vec3 from = land(middle.subtract(way.scale(half))), to = land(middle.add(way.scale(half)));
        Set<Vec3> seen = new HashSet<>();
        for (int r = 0; r < 6; r++) {
            for (int i = 0; i < 74; i++) {
                double u = i / 73.0;
                if (u > g || dice(i, r) < out) continue;
                Vec3 c = arch(from, to, u, r), cell = at(snap(c.x), snap(c.y), snap(c.z));
                if (!seen.add(cell)) continue;
                double fresh = g < 1 ? bump(0, 0.02, 0.05, 0.16, g - u) : 0;
                chip(cell, 0, 0, 0, 2.5 * (1 + 0.35 * fresh) * clear(cell), sin((u * 9 - a * 2.2) * 2) > 0.93 ? WHITE : HUES[r]);
            }
        }
        if (g < 1 && g > 0) for (int r = 0; r < 6; r++) {
            bud(arch(from, to, g, r), 1, HUES[r], a * 9 + r);
            for (int j = 1; j < 7; j++) leaf(arch(from, to, max(0, g - j * 0.02), r).add(3 * sin(j * 5 + r), 3 * cos(j * 4 + r), 3 * sin(j)), a * 8 + j, j, r, 0.7 - 0.08 * j, HUES[r]);
        }
        int[] clouds = {WHITE, 0xF2F6FF, 0xE4ECFA};
        for (int n = 0; n < 2; n++) {
            double h = n == 0 ? 0.55 : 1.45, k = ramp(h, h + 0.4, a) * (1 - out);
            Vec3 c = arch(from, to, n, 2.5);
            for (int i = 0; i < 16; i++) {
                double q = i * 2.4, r = 3 + 2.7 * sqrt(i);
                chip(c.add(sin(q) * r, 2.6 + 3.4 * dice(i, 4) * (1 - i / 22.0), cos(q) * r * 0.8), 0, 0, 0, (7 - i * 0.25) * k * clear(c), clouds[i % 3]);
                if (i % 2 > 0) bud(c.add(sin(q + 1) * (r + 4), 7 + 3 * dice(i, 5), cos(q + 1) * r), 0.8 * k, HUES[i % 6], i + a);
            }
            burst(up(c, 6), a - h, 10, 24, HUES, n * 4);
        }
        if (a > 1.5) for (int i = 0; i < few(60); i++) {
            double v = wrap(dice(i, 6) + a * 0.5, 1);
            Vec3 c = arch(from, to, 0.08 + 0.84 * dice(i, 2), 3);
            leaf(at(c.x + 4 * sin(a * 2 + i), from.y + (c.y - from.y) * (1 - v), c.z + 4 * cos(a * 2 + i)), a * 3 + i, i, a, 0.62 * sin(v * PI) * (1 - out) * ramp(1.5, 1.9, a), HUES[i % 6]);
        }
        for (int i = 0; i < foes(3); i++) {
            double h = 2.2 + 0.2 * i;
            comet(arch(from, to, 0.12 + 0.1 * i, 0), body(i, a), (a - h + 0.4) / 0.4, new int[]{HUES[i * 2], HUES[i * 2 + 1], WHITE}, 14, 0, 1.1);
            burst(body(i, a), a - h, 12, 26, HUES, i * 3);
            struck(i, a, a - h);
        }
        helix(own, a, ramp(1.6, 2.2, a), ramp(3.3, 3.9, a), 10, 40, HUES);
    }

    // ---- 명인 ----

    private void master(double a) {
        int[] C = colors;
        Vec3 middle = land(stage.middle);
        switch (look.form()) {
            case RED -> swords(a);
            case YELLOW -> sunrise(a);
            case TREE -> {
                double g = ramp(0.5, 1.7, a) * (1 - ramp(SHADE_ENDS, SHADE_ENDS + 0.5, a));
                boom(meUp(14).add(front(yaw).scale(12)), a - 1.75, 40, 50, C, 3);
                for (int i = 0; i < foes(3); i++) struck(i, a, a - 1.75);
                if (g < 0.03) return;
                // 주인의 등 뒤에 서서 가지로 덮는다.
                Vec3 back = flat(start.subtract(stage.middle));
                Vec3 c = land(start.add(back.length() < 1 ? at(0, 0, 20) : back.normalize().scale(20)));
                slab(up(c, 24 * g), 0, 0.3, 0, 7 * g, 48 * g, 7 * g, 0x7A5438);
                double[][] crowns = {{0, 52, 0, 38, 0x448834}, {-14, 47, 8, 22, 0x3C7428}, {15, 48, -6, 24, 0x3C7428}, {2, 61, 2, 26, 0x64AC44}, {-6, 67, -2, 15, 0x8CCC5C}};
                for (double[] crown : crowns) slab(c.add(crown[0] * g, crown[1] * g, crown[2] * g), 0, 0.3, 0, crown[3] * g, 11 * g, crown[3] * g, (int) crown[4]);
                for (int i = 0; i < 16; i++) {
                    double q = i * 2.4;
                    bud(c.add(sin(q) * 21 * g, (47 + 7 * dice(i, 3)) * g, cos(q) * 21 * g), 0.9 * g, i % 2 > 0 ? 0xFFF0F4 : 0xFFB0D0, i);
                    leaf(c.add(sin(q + a * 0.4) * 22, 46 * (1 - wrap(dice(i, 5) + a * 0.25, 1)), cos(q + a * 0.4) * 22), a * 2 + i, i, a, 0.6 * g, i % 2 > 0 ? 0xFFB0D0 : 0x8CCC5C);
                }
            }
            case WITHER -> {
                double k = a - 1;
                for (int i = 0; i < 30; i++) {
                    double g = ramp(0.03 * i, 0.5 + 0.03 * i, k) * (1 - ramp(2.9, 3.2, k)), q = i * 2.4;
                    if (g > 0) boxRose(land(middle.add(sin(q) * 11 * sqrt(i + 0.5), 0, cos(q) * 11 * sqrt(i + 0.5))), (0.7 + 0.3 * dice(i, 4)) * g, g, q, i % 4 > 0 ? BLACK_ROSE : PINK_ROSE, 7);
                }
                motes(middle, a, bump(0, 0.5, 2.6, 3.2, k), 70, 60, 46, 0xD8389C, 0x32283E, 0x685476);
                // 빼앗은 힘이 아이에게 흘러온다.
                if (k > 0.8 && k < 2.9) for (int i = 0; i < foes(6); i++) for (int j = 0; j < 7; j++) {
                    double v = wrap(k * 0.9 + j / 7.0, 1);
                    leaf(up(mix(body(i, a), meUp(18), v), 9 * sin(v * PI)), a * 4 + j, j, i, 0.6 * sin(v * PI), 0xFF6CC4);
                }
            }
            case RAINBOW -> petalRain(a, middle);
            case RAGE -> {
                double g = ramp(0.8, 1.7, a) * (1 - ramp(2.65, 2.8, a)), k = a - 2.7;
                if (g > 0.03) actor("flower_blood", bones -> bones.play("open", (float) ramp(1.2, 2.6, a) * bones.length("open") * 0.999F, false, 1), middle, 0, a * 0.4, 1.7 * g);
                motes(middle, a, bump(0.8, 1.2, 2.5, 2.8, a), 50, 40, 50, C);
                boom(up(middle, 22), k, 170, 88, C, 5, 1, 1.9, 0.9);
                pop(up(middle, 24), k, 170, 0xFF9080);
                for (int i = 0; i < foes(6); i++) struck(i, a, a - 2.78);
            }
        }
    }

    /** 등 뒤의 꽃잎 검 여섯 자루가 날아간다. */
    private void swords(double a) {
        if (a < 0.35 || a > 4) return;
        double g = ramp(0.35, 0.8, a), back = ramp(2.8, 3.3, a), aim = ramp(1, 1.28, a);
        for (int i = 0; i < 6; i++) {
            double launch = 1.3 + 0.05 * i, u = clamp((a - launch) / 0.42), q = i * CIRCLE / 6 + min(a, launch) * 2.2, r = 17 * g;
            Vec3 over = me.add(sin(q) * r, 27 + 6 * g, cos(q) * r), foe = feet(i % 3, a), end = foe.add(5 * sin(i * 2.4), 5, 5 * cos(i * 2.4)), way = end.subtract(over).normalize();
            if (u <= 0) rod("child_rosesword", over, mix(at(0, 1, 0), up(foe, 12).subtract(over).normalize(), aim), size);
            else if (back < 1) {
                Vec3 c = mix(over, end.subtract(way.scale(9)), u * u);
                rod("child_rosesword", c, way, size * (1 - back));
                if (u < 1) for (int j = 1; j < 9; j++) leaf(c.subtract(way.scale(j * 3.4)), a * 8 + j, j, i, 0.7 - 0.06 * j, colors[j % 4]);
            }
            boom(end, a - launch - 0.42, 16, 26, colors, i * 9, 0.6, 1.5);
            struck(i % 3, a, a - launch - 0.42);
        }
        if (a < 1.4) for (int i = 0; i < 26; i++) {
            double v = wrap(dice(i, 3) + a * 0.8, 1), q = i * 2.4 + a * 3;
            leaf(me.add(sin(q) * 18 * (1 - 0.3 * v), 40 * v, cos(q) * 18 * (1 - 0.3 * v)), a * 5 + i, i, a * 4, 0.65 * g * sin(v * PI), colors[i % 4]);
        }
    }

    /** 머리 위에 뜬 작은 해 */
    private void sunrise(double a) {
        staff(a, a < 3.8 ? max(bump(0.6, 0.8, 1.3, 1.6, a), bump(1.95, 2.05, 3, 3.2, a)) : 0);
        gather(meUp(16), a, bump(0.1, 0.3, 0.8, 1.2, a), 50, 40, GOLDS);
        field(14, a - 1.5, SUN_ENDS - 2);
        double g = ramp(0.75, 1.6, a) * (1 - ramp(SUN_ENDS, SUN_ENDS + 0.4, a)), beat = 0;
        if (g < 0.03) return;
        for (int i = 0; i < 3; i++) beat = max(beat, bump(1.98 + 0.4 * i, 2.1 + 0.4 * i, 2.12 + 0.4 * i, 2.35 + 0.4 * i, a));
        Vec3 c = me.add(0, 26 + 52 * ramp(0.75, 1.7, a), 0);
        thing("child_suncore", "spin", a * 1.6, true, c, -0.12, toEye(c), 0, g * (1.02 + 0.12 * beat));
        glowing(c, 0.25 * g + 0.15 * beat, 0xFFD060, 110);
        double[] turns = {1.5, -1.1, 0.8}, leans = {0.35, -0.45, 1.1};
        for (int i = 0; i < 54; i++) {
            int l = i % 3;
            double q = i * CIRCLE / 54 * 3 + a * turns[l], r = (28 + 5 * l) * g, w = leans[l];
            Vec3 p = c.add(sin(q) * r, cos(q) * r * sin(w), cos(q) * r * cos(w));
            if (i % 6 > 0) leaf(p, q, a * 3 + i, 0, 0.7 * g, GOLDS[i % 4]);
            else bud(p, 0.55 * g, GOLDS[i % 3], a * 3 + i);
        }
        for (int i = 0; i < 3; i++) {
            double h = 2.1 + 0.4 * i;
            for (int w = -1; w < 2; w++) comet(c, body(i, a), (a - h - abs(w) * 0.04) / 0.3, GOLDS, 6, 16 * w, w != 0 ? 0.7 : 1.15);
            burst(body(i, a), a - h - 0.3, 16, 32, GOLDS, i * 7);
            struck(i, a, a - h - 0.3);
        }
        healing(a, 1.8, 2.5, SUN_ENDS - 0.6, SUN_ENDS);
    }

    private void petalRain(double a, Vec3 middle) {
        wand(a, bump(0.4, 0.55, 1.4, 1.7, a));
        gather(meUp(22), a, bump(0.1, 0.3, 0.9, 1.2, a), 60, 44, HUES);
        helix(me, a * 2, ramp(0.45, 1, a), ramp(1.25, 1.5, a), 13, 50, HUES);
        Vec3 sky = up(middle, 88), from = tip(min(a, 1.35));
        double k = bump(1.4, 1.6, 3, 3.7, a);
        for (int i = 0; i < 6; i++) {
            double q = i * CIRCLE / 6;
            Vec3 e = sky.add(22 * sin(q), -4 * (i % 2), 22 * cos(q));
            comet(from, e, (a - 1.02 - i * 0.025) / 0.4, new int[]{HUES[i], HUES[(i + 1) % 6], WHITE}, 18, (i - 2.5) * 5, 1);
            burst(e, a - 1.42 - i * 0.025, 6, 20, new int[]{HUES[i], WHITE}, i);
        }
        shower(this, middle, a, k, 210, 84, 1.45, HUES);
        for (int i = 0; i < foes(3); i++) {
            burst(body(i, a), a - 1.8 - 0.4 * i, 18, 34, HUES, i * 6);
            struck(i, a, a - 1.8 - 0.4 * i);
        }
    }

    /** 하늘에서 쏟아지는 꽃비와, 땅에 닿은 자리에서 튀는 작은 꽃송이 */
    static void shower(Posy posy, Vec3 middle, double a, double k, int count, double high, double wide, int... colors) {
        if (k <= 0.02) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double v = wrap(dice(i, 6) + a * (0.9 + 0.3 * dice(i, 7)), 1), q = i * 2.4, r = 4 + 52 * wide * sqrt(i / (double) n), w = k * min(1, 7 * (1 - v)) * min(1, 6 * v);
            Vec3 c = middle.add(sin(q) * r + 3 * sin(a * 3 + i), high * (1 - v) + 1, cos(q) * r);
            if (i % 4 > 0) posy.leaf(c, a * 5 + i, i, a * 3, 0.9 * w, colors[i % colors.length]);
            else posy.bud(c, (0.6 + 0.5 * dice(i, 3)) * w, colors[i / 4 % colors.length], a * 4 + i);
        }
        if (k > 0.3) for (int i = 0; i < 16; i++) {
            double beat = a * 1.7 + dice(i, 9), w = wrap(beat, 1), n = Math.floor(beat), q = i * 2.4 + n, r = 8 + 40 * wide * dice(i, n);
            for (int j = 0; j < 5; j++)
                posy.bud(middle.add(sin(q) * r + sin(j * 1.26) * 7 * w, 1.5 + 9 * sin(w * PI), cos(q) * r + cos(j * 1.26) * 7 * w), 0.36 * k * (1 - w), colors[(i + (int) n) % colors.length], j + w * 5);
        }
    }
}
