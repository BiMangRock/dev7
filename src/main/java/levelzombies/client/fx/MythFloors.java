package levelzombies.client.fx;

import levelzombies.client.fx.Solid.Kind;

import static levelzombies.client.fx.Solid.TAU;
import static levelzombies.client.fx.Solid.dice;
import static levelzombies.client.fx.Solid.lin;
import static levelzombies.client.fx.Solid.mix;
import static levelzombies.client.fx.Solid.smooth;
import static levelzombies.client.fx.Solid.spring;
import static levelzombies.client.fx.Solids.border;
import static levelzombies.client.fx.Solids.colors;
import static levelzombies.client.fx.Solids.count;
import static levelzombies.client.fx.Solids.crater;
import static levelzombies.client.fx.Solids.plan;
import static levelzombies.client.fx.Solids.road;

/** 신화 능력과 신화 무기, 승급과 모루가 바닥에 세우는 블록 */
final class MythFloors {
    private static final int[] CYAN = {0x7CECFF, 0x2BB4E0, 0xD8FBFF, 0x1B7FB0};
    private static final int[] GOLD = {0xFFD24A, 0xFFB01C, 0xFFF0A8};
    private static final int[] PINK = {0xFF8CC4, 0xFFC4E2, 0xF0569C, 0xFFF0F8};
    /** 번개 모양이 꺾이는 자리 {옆, 높이}와 도막의 굵기 */
    private static final double[][] ZIGZAG = {{0.5, 1.35}, {0.12, 0.72}, {-0.22, 0.12}, {0.3, 0.16}, {0.02, -0.5}, {-0.2, -1}, {-0.36, -1.45}};
    private static final double[] THICK = {0.5, 0.5, 0.42, 0.4, 0.3, 0.16};

    private MythFloors() {
    }

    static void register() {
        plan("circle_zeus", 3.1, (g, s) -> zeus(g, s, 6, 3.1));
        plan("target_yellow", 1.7, (g, s) -> zeus(g, s, 3, 1.6));
        plan("target_teal", 1.7, MythFloors::tridents);
        plan("circle_hades", 3.1, MythFloors::hades);
        plan("circle_clock", 5.6, MythFloors::clock);
        plan("clock_hour", 5.6, (g, s) -> hand(g, s, 2.6, 0.42, 0.85, 0xA99CFF, 0xD8D2FF));
        plan("clock_minute", 5.6, (g, s) -> hand(g, s, 3.6, 0.28, 1.2, 0xF4F2FF, 0xFFFFFF));
        plan("circle_charm", 6, MythFloors::charm);
        plan("circle_judge", 0, MythFloors::judge);
        plan("circle_gate", 0, MythFloors::threshold);
        plan("rift", 4.7, MythFloors::rift);
        plan("circle_garden", 6.6, (g, s) -> {
            g.glow(0xA4E84C, 6, 0.25 * s.show(0, 0.8));
            serpent(g, s, 6, 6, -1.6, 90, 1, 0x4C9A34, 0x5CB03C, 0xC8DC58, 0x8CD04C);
            serpent(g, s, 3.9, 4, 2, 56, 0.8, 0x2C8C6C, 0x38A47C, 0xA8E8A0, 0x5CD0A0);
        });
        plan("circle_snake", 2.4, (g, s) -> {
            border(g, 2.4, s.show(0, 0.4), 1, 0x8CD04C, 0x4C9A34);
            serpent(g, s, 1.7, 3, Math.abs(s.spin()) < 0.01 ? 2.4 : 2.4 * Math.signum(s.spin()), 34, 0.42, 0x4C9A34, 0x5CB03C, 0xC8DC58, 0x8CD04C);
        });
        plan("circle_spring", 2.6, MythFloors::blossom);
        plan("meadow", 8, MythFloors::meadow);
        plan("circle_harvest", 2.6, MythFloors::harvest);
        plan("circle_wine", 4.4, MythFloors::barrel);
        plan("circle_promote", 3.4, (g, s) -> star(g, s, new int[][]{{0xD89018, 0xE8A428}, {0xFFC83C, 0xFFB01C}, {0xFFE896, 0xFFF0B8}}, GOLD));
        plan("circle_evolve", 3.4, (g, s) -> star(g, s, new int[][]{{0x5A22B8, 0x6C34C8}, {0x9A62F4, 0x7A3FE0}, {0xE2CCFF, 0xC8A8FF}}, colors("purple")));
        plan("circle_forge", 4.1, MythFloors::gear);
        road("lane_sun", MythFloors::sunRoad);
    }

    /** 땅을 향해 서서 도는 번개 조각. 때가 되면 가운데로 모인다. */
    private static void zeus(Solid g, Span s, int count, double far) {
        double t = s.age(), w = s.fill(), k = s.gone(0.2);
        g.glow(0xFFF0A0, far * 1.4, 0.2 + 0.4 * w);
        g.border(far, count(far, 0.95), 0.42, s.up(0, 0.3) * k, w, 0xFFF27A, 0xB8841C);
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count + t * 2.2 * (1 + w), r = mix(far * 0.75, 0.6, lin(0.72, 1, w)), q = s.up(i * 0.05, 0.3) * k * (count < 6 ? 0.7 : 1);
            double y = 1.6 + 0.2 * Math.sin(t * 5 + i) + lin(0.8, 1, w) * 0.8, x = Math.sin(a) * r, z = Math.cos(a) * r, ca = Math.cos(a), sa = Math.sin(a);
            for (int j = 0; j < 6; j++) {
                double u = ZIGZAG[j][0] * q, v = ZIGZAG[j][1] * q, m = ZIGZAG[j + 1][0] * q, n = ZIGZAG[j + 1][1] * q;
                g.bar(Kind.GLOW, x + ca * u, y + v, z - sa * u, x + ca * m, y + n, z - sa * m, 0.26 * q, THICK[j] * q, j == 0 ? 0xFFF8B0 : j < 4 ? 0xFFDC4C : 0xFFB01C);
            }
        }
        g.orbit(Kind.GLOW, far * 0.38, 8, 0.12, new int[]{0xFFF27A, 0xFFC81C}, -t * 2, 0.32 * w * k, 0.36, 0.72, 0);
    }

    private static void tridents(Solid g, Span s) {
        double t = s.age(), w = s.fill(), k = s.gone(0.2);
        g.glow(0x4CE0D4, 2.4, 0.2 + 0.35 * w);
        g.border(1.6, count(1.6, 0.8), 0.42, s.up(0, 0.3) * k, w, 0xA8F4EA, 0x1C7C80);
        for (int i = 0; i < 3; i++) {
            double a = i * TAU / 3 + t * 2, r = mix(1.15, 0.45, lin(0.7, 1, w)), q = s.up(i * 0.05, 0.3) * k, y = 1.2 + 0.12 * Math.sin(t * 5 + i), x = Math.sin(a) * r, z = Math.cos(a) * r;
            g.box(Kind.SMOOTH, x, y + 0.5 * q, z, 0.12 * q, 1.2 * q, 0.12 * q, 0xD8B048, 0, a, 0);
            g.box(Kind.GLOW, x, y - 0.12 * q, z, 0.74 * q, 0.14 * q, 0.14 * q, 0x2CC0B4, 0, a, 0);
            for (int j = -1; j <= 1; j++) g.box(Kind.GLOW, x + Math.cos(a) * j * 0.3 * q, y - 0.42 * q, z - Math.sin(a) * j * 0.3 * q, 0.13 * q, (j == 0 ? 0.7 : 0.5) * q, 0.13 * q, j == 0 ? 0xDCFFF8 : 0x7CECDC, 0, a, 0);
        }
    }

    /** 나선 계단처럼 꺼진 구덩이와 가장자리를 붙잡은 해골 손 */
    private static void hades(Solid g, Span s) {
        double t = s.age(), k = s.show(0, 0.7);
        g.glow(0x28B8E8, 5.5, 0.6 * k);
        boolean open = crater(g, 0, 0, 2.6, k, Kind.STONE, new int[]{0x38505A, 0x2C414C, 0x445E68}, 0x2BB4E0,
                (x, z, r) -> (r < 1 ? 2.3 : 0.3 + (int) ((Math.atan2(x, z) + Math.PI) / TAU * 7.99) * 0.24) * k);
        if (open) g.rim(k, 2.6, 13, 0.5, 0.26, 0, 0);
        else border(g, 2.8, k, 1, 0x2BB4E0, 0x2BB4E0);
        for (int i = 0; i < 7; i++) {
            double a = i * TAU / 7 + 0.35, q = s.show(0.35 + i * 0.07, 0.4), sin = Math.sin(a), cos = Math.cos(a), drop = open ? -1.6 * (1 - q) : 0;
            if (q < 0.05) continue;
            double size = open ? 1 : q;
            g.bar(Kind.SMOOTH, sin * 1.95, drop - 0.8 * size, cos * 1.95, sin * 2.4, drop + 0.6 * size, cos * 2.4, 0.24, 0.24, 0x8CC0CC);
            g.box(Kind.SMOOTH, sin * 2.6, drop + 0.66 * size, cos * 2.6, 0.56, 0.2, 0.46, 0xA8DCE8, 0.2, a, 0);
            for (int f = 0; f < 4; f++) {
                double side = (f - 1.5) * 0.17, tap = 0.05 * Math.sin(t * 6 + i + f);
                finger(g, sin, cos, 2.8, drop + 0.7 * size, side, 3.15, drop + 0.6 * size + tap, side * 1.35, 0.12, 0xBCE8F0);
                finger(g, sin, cos, 3.15, drop + 0.6 * size + tap, side * 1.35, 3.36, drop + 0.2, side * 1.45, 0.1, 0x8CC0CC);
            }
        }
        for (int i = 0; i < 26; i++) {
            double p = (t * 1.1 + dice(i)) % 1, a = dice(i + 8) * TAU + p, far = mix(2.4, 1.4, p) * (0.6 + 0.4 * dice(i + 2)), size = 0.36 * (1 - p) * Math.min(1, p * 5) * k;
            g.box(i % 3 == 0 ? Kind.GLOW : Kind.SMOOTH, Math.sin(a) * far, 0.1 + p * 2.2, Math.cos(a) * far, size, size * 1.5, size, i % 3 == 0 ? 0x2BB4E0 : i % 3 == 1 ? 0x143040 : 0x0A1016, 0, a + p * 3, 0);
        }
        for (int i = 0; i < 5; i++) {
            double a = i * TAU / 5 - t * 2.4, y = 0.6 + 0.4 * Math.sin(t * 2 + i);
            for (int j = 0; j < 5; j++) {
                double size = (0.36 - j * 0.06) * k;
                g.box(Kind.GLOW, Math.sin(a + j * 0.17) * 1.9, y - j * 0.03, Math.cos(a + j * 0.17) * 1.9, size, size, size, j == 0 ? 0xD8FBFF : CYAN[j % 2], 0, a, 0);
            }
        }
    }

    private static void finger(Solid g, double sin, double cos, double r1, double y1, double w1, double r2, double y2, double w2, double thick, int color) {
        g.bar(Kind.SMOOTH, sin * r1 + cos * w1, y1, cos * r1 - sin * w1, sin * r2 + cos * w2, y2, cos * r2 - sin * w2, thick, thick, color);
    }

    /** 둥글게 밀려나가는 물벽 */
    static void surge(Solid g, Span s, double far, double k) {
        double high = Math.min(1.9, 0.3 * g.radius) * k, t = s.age();
        int n = count(far, 1.1);
        g.glow(0x4CE8DC, far, 0.35 * k);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n, v = high * (0.8 + 0.24 * Math.sin(a * 5 + t * 5) + 0.18 * dice(i)), wide = TAU * far / n * 1.02, sin = Math.sin(a), cos = Math.cos(a);
            g.box(Kind.WATER, sin * far, v * 0.4, cos * far, wide, v * 0.8, 0.7, i % 3 == 0 ? 0x188F9C : 0x1FA8A4, 0.16, a, 0);
            g.box(Kind.WATER, sin * (far - 0.6), v * 0.22, cos * (far - 0.6), wide, v * 0.44, 0.6, 0x2CC0B4, 0, a, 0);
            g.box(Kind.WATER, sin * (far + 0.2), v * 0.84, cos * (far + 0.2), wide, v * 0.18, 0.75, 0x7CECDC, 0.4, a, 0);
            g.box(Kind.GLOW, sin * (far + 0.5), v * 0.95, cos * (far + 0.5), wide * 0.96, 0.24 * k, 0.55, i % 2 == 0 ? 0xC8FAF2 : 0xFFFFFF, 0.75, a, 0);
            if (i % 2 == 0) continue;
            double size = (0.18 + 0.2 * dice(i + 7)) * k, out = 0.7 + 0.5 * dice(i + 3);
            g.box(Kind.GLOW, sin * (far + out), v * (0.55 + 0.5 * dice(i)), cos * (far + out), size, size, size, 0xF0FFFC, i, a, 0);
        }
    }

    /** 돌로 짠 시계판과 숫자 자리의 기둥 열둘 */
    private static void clock(Solid g, Span s) {
        double t = s.age(), k = s.show(0, 0.7);
        int now = (int) (t * 75 / 30) % 12;
        g.glow(0x9A8CFF, 7, 0.35 * k);
        double[][] rows = {{1, 8, 1.1}, {2.1, 14, 1.05}, {3.2, 20, 1.05}, {4.35, 26, 1.15}};
        for (int row = 0; row < 4; row++) {
            double far = rows[row][0];
            int n = (int) rows[row][1];
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n, q = s.show(far * 0.1 + dice(i) * 0.2, 0.4);
                g.box(Kind.STONE, Math.sin(a) * far, 0.1 * q, Math.cos(a) * far, TAU * (far + 0.5) / n * 0.97, 0.2 * q, rows[row][2], row % 2 == 0 ? i % 2 == 0 ? 0x6A68A8 : 0x8886C4 : i % 2 == 0 ? 0x5C5A94 : 0x7674B0, 0, a, 0);
            }
        }
        for (int i = 0; i < 24; i++) {
            double a = i * TAU / 24 + t * 0.12;
            g.box(Kind.SMOOTH, Math.sin(a) * 5.45, 0.2 * k, Math.cos(a) * 5.45, i % 2 == 0 ? 1.3 : 1.1, 0.42 * k, i % 2 == 0 ? 1.1 : 0.6, i % 2 == 0 ? 0xB8B4E0 : 0x8C88C0, 0, a, 0);
        }
        for (int i = 0; i < 12; i++) {
            boolean big = i % 3 == 0, on = now == i;
            double a = -i * TAU / 12 + Math.PI, q = s.show(0.3 + i * 0.04, 0.5), high = (big ? 1.8 : 1.1) * q, x = Math.sin(a) * 4.4, z = Math.cos(a) * 4.4;
            g.anchor(x, z);
            g.box(Kind.STONE, x, 0.15 + high / 2, z, big ? 0.85 : 0.6, high, big ? 0.7 : 0.5, 0xA8A4D4, 0, a, 0);
            g.box(Kind.GLOW, x, 0.2 + high, z, big ? 0.95 : 0.68, 0.24 * q, big ? 0.8 : 0.58, on ? 0xFFFFFF : 0x8A78F0, 0, a, 0);
            if (on) g.box(Kind.BEAM, x, 2.4, z, 0.7, 4, 0.6, 0x8A78F0, 0, a, 0);
        }
        g.free();
        for (int i = 0; i < 30; i++) {
            double a = dice(i) * TAU, far = 1 + 4 * dice(i + 4), size = 0.17 * k * (0.6 + dice(i + 2));
            g.box(Kind.GLOW, Math.sin(a) * far, (1 + 2.2 * dice(i + 8)) * k + 0.05 * Math.sin(t + i), Math.cos(a) * far, size, size * 1.5, size, i % 3 == 0 ? 0xFFE8A0 : 0xD8D2FF, 0, i + t * 0.1, 0);
        }
    }

    /** 떠서 도는 시곗바늘. 앞을 가리킨다. */
    private static void hand(Solid g, Span s, double length, double wide, double y, int color, int tip) {
        double a = s.spin() + Math.PI, k = s.show(0.2, 0.5), sin = Math.sin(a), cos = Math.cos(a);
        g.anchor(0, 0);
        g.box(Kind.GLOW, sin * length * 0.42, y, cos * length * 0.42, wide * k, 0.28 * k, length * k, color, 0, a, 0);
        for (int j = 0; j < 4; j++) g.box(Kind.GLOW, sin * (length * 0.95 + j * 0.22), y, cos * (length * 0.95 + j * 0.22), (2.6 - j * 0.7) * wide * k, 0.28 * k, 0.24 * k, tip, 0, a, 0);
        g.box(Kind.GLOW, -sin * length * 0.16, y, -cos * length * 0.16, wide * 1.9 * k, 0.3 * k, 0.5 * k, tip, 0, a, 0);
        g.free();
    }

    private static boolean outsideHeart(double x, double z) {
        double a = x / 5.1, b = -(z - 0.6) / 4.9 + 0.1, v = a * a + b * b - 0.62;
        return v * v * v - a * a * b * b * b * 1.1 > 0;
    }

    /** 두근거리는 하트 무대 */
    private static void charm(Solid g, Span s) {
        double t = s.age(), k = s.gone(0.7), beat = 1 + 0.16 * Math.max(0, Math.sin(t * 7)), cell = 0.6;
        g.glow(0xFF7CB8, 7, 0.4 * k);
        for (int i = -9; i <= 9; i++) {
            for (int j = -9; j <= 9; j++) {
                double x = i * cell, z = j * cell;
                if (outsideHeart(x, z)) continue;
                boolean edge = outsideHeart(x + cell, z) || outsideHeart(x - cell, z) || outsideHeart(x, z + cell) || outsideHeart(x, z - cell);
                double q = s.up(Math.hypot(x, z) * 0.09, 0.45) * k, high = (edge ? 0.6 : 0.26) * q * beat;
                g.box(edge ? Kind.GLOW : Kind.SMOOTH, x, high / 2, z, cell, high, cell, edge ? PINK[i + j + 60 & 1] : (i + j & 1) == 0 ? 0xEA84AC : 0xF49CC0);
                if (edge && (i + j) % 2 == 0) g.box(Kind.GLOW, x, high + 0.2 * q, z, 0.5 * q, 0.5 * q, 0.13, i % 2 == 0 ? 0xFFC4E2 : 0xFFF0F8, 0.4 + 0.15 * Math.sin(t * 3 + x), Math.atan2(x, z), 0);
            }
        }
        for (int i = 0; i < 30; i++) {
            double p = (t * 0.3 + dice(i)) % 1, a = dice(i + 3) * TAU + p * 3, far = 1 + 5 * dice(i + 7), size = 0.26 * k * Math.sin(p * Math.PI);
            g.box(Kind.GLOW, Math.sin(a) * far, 0.7 + 2.6 * p, Math.cos(a) * far, size, size * 0.3, size * 1.4, PINK[i % 4], p * 8, i, p * 5);
        }
    }

    /** 번개를 부르는 황금 기둥 여섯. 차례로 켜지며 사이를 전기로 잇는다. */
    private static void judge(Solid g, Span s) {
        double far = g.radius, t = s.age(), size = Math.max(0.5, Math.min(1.1, far / 6)), ring = far * 0.7;
        g.glow(0xFFF0A0, far, 0.3 * s.show(0, 0.8));
        int n = count(far, 1.15);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n, high = 0.38 * s.up(0.6 * i / n, 0.25) * s.gone(0.6);
            g.box(Kind.GLOW, Math.sin(a) * far, high * 0.4, Math.cos(a) * far, 1.05, high, 0.38, (i + (int) (t * 12)) % 5 == 0 ? 0xFFFBD0 : 0xE8B020, 0.15, a, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6, x = Math.sin(a) * ring, z = Math.cos(a) * ring, q = s.show(0.2 + i * 0.1, 0.5) * size, hit = s.life() * (0.28 + i * 0.09);
            boolean on = t > hit;
            g.anchor(x, z);
            g.box(Kind.STONE, x, 0.25 * q, z, 1.7 * size, 0.5 * q, 1.7 * size, 0xA8A49C, 0, a, 0);
            g.box(Kind.STONE, x, 0.65 * q, z, 1.2 * size, 0.4 * q, 1.2 * size, 0xC4C0B4, 0, a, 0);
            for (int j = 0; j < 4; j++) g.box(Kind.SMOOTH, x, (1.1 + j * 0.6) * q, z, (0.62 - j * 0.08) * size, 0.6 * q, (0.62 - j * 0.08) * size, j % 2 == 0 ? 0xFFC83C : 0xD89A28, 0, a + j % 2 * 0.78, 0);
            for (int j = 0; j < 3; j++) g.box(Kind.GLOW, x, (1.4 + j * 0.6) * q, z, (0.95 - j * 0.1) * size, 0.14 * q, (0.95 - j * 0.1) * size, on ? 0xFFFBD0 : 0x8A6A28, 0, a, 0);
            g.box(Kind.GLOW, x, 3.6 * q, z, 0.5 * q, 0.8 * q, 0.5 * q, on ? 0xFFFFFF : 0xFFD83C, 0, t * 2, 0);
            g.free();
            g.burst(Kind.GLOW, t - hit, x, 3.4 * size, z, 16, new int[]{0xFFF27A, 0xFFFFFF, 0xFFB01C}, 3.5, 2.5, 0.2, 0.8, i * 30);
            if (t > hit && t < hit + 0.22) bolt(g, x, 11, z, x, 3.6 * size, z, 7, 0.24, i * 9 + (int) (t * 20), 1.2, 1);
            double next = (i + 1) * TAU / 6;
            if (on && t > s.life() * (0.28 + (i + 1) % 6 * 0.09)) bolt(g, x, 3.5 * size, z, Math.sin(next) * ring, 3.5 * size, Math.cos(next) * ring, 6, 0.13, i * 7 + (int) (t * 14) * 3, 0.5, s.gone(0.3));
        }
    }

    /** 두 자리를 잇는 들쭉날쭉한 전기 */
    private static void bolt(Solid g, double x1, double y1, double z1, double x2, double y2, double z2, int steps, double wide, int seed, double shake, double k) {
        double x = x1, y = y1, z = z1;
        for (int j = 1; j <= steps; j++) {
            double f = (double) j / steps, e = j < steps ? shake : 0, u = mix(x1, x2, f) + (dice(seed + j) - 0.5) * e, v = mix(y1, y2, f) + (dice(seed + j + 5) - 0.5) * e, w = mix(z1, z2, f) + (dice(seed + j + 9) - 0.5) * e;
            g.bar(Kind.GLOW, x, y, z, u, v, w, wide * k, wide * k, j % 2 == 0 ? 0xFFFFFF : 0xFFE86A);
            x = u;
            y = v;
            z = w;
        }
    }

    /** 저승문을 부르는 푸른 돌 고리와 촛불 */
    private static void threshold(Solid g, Span s) {
        double far = g.radius, k = s.show(0, 0.7), t = s.age();
        g.glow(0x3CC8F4, far * 1.2, 0.35 * k);
        for (int row = 0; row < 2; row++) {
            double r = far * (row == 0 ? 0.96 : 0.6);
            int n = count(r, 1.2);
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n + s.spin() * (row == 0 ? 1 : -1);
                g.box(Kind.STONE, Math.sin(a) * r, 0.12 * k, Math.cos(a) * r, TAU * r / n * 0.92, 0.3 * k, 0.7, i % 2 == 0 ? 0x38424C : 0x4A5560, 0, a, 0);
                if (i % 2 == 0) g.box(Kind.GLOW, Math.sin(a) * r, 0.3 * k, Math.cos(a) * r, 0.5, 0.1 * k, 0.24, CYAN[i / 2 % 4], 0, a, 0);
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6, x = Math.sin(a) * far * 0.78, z = Math.cos(a) * far * 0.78, f = k * (0.8 + 0.2 * Math.sin(t * 11 + i * 2));
            g.anchor(x, z);
            g.box(Kind.SMOOTH, x, 0.3 * k, z, 0.3, 0.6 * k, 0.3, 0xD8D4C0);
            g.box(Kind.GLOW, x, 0.85 * k, z, 0.22 * f, 0.5 * f, 0.22 * f, 0x7CECFF, 0, t * 2, 0);
        }
        g.free();
    }

    /** 번개 모양으로 갈라진 푸른 협곡 */
    private static void rift(Solid g, Span s) {
        double k = s.show(0, 0.6), t = s.age();
        g.glow(0x3CC8F4, 6, 0.6 * k);
        boolean open = g.pit(new Solid.Pit(Solid.Pit.RIFT, 0, 0, 4.7, 0, k), () -> {
            for (int i = -8; i <= 8; i++) {
                double x = i * 0.6, middle = crackLine(x);
                for (int j = -5; j <= 5; j++) {
                    double z = middle + j * 0.45, far = Math.abs(j) * 0.45, top = far > 1.5 ? 0 : -2.5 + far * 1.2 + 0.25 * dice(i * 3 + j);
                    g.box(Kind.STONE, x, (top - 5) / 2, z, 0.56, top + 5, 0.42, j % 2 == 0 ? 0x3C5A6C : 0x30485A);
                    if (far < 1.5) g.box(Kind.GLOW, x, top - 0.2, z, 0.62, 0.12, 0.47, far < 0.6 ? 0xA8F4FF : 0x1C90C0);
                }
                for (int side = -1; side <= 1; side += 2) g.box(Kind.DIRT, x, -2.5, middle + side * 3.4, 0.62, 5, 2, 0xE0D8D0);
            }
        });
        for (int i = -7; i <= 7; i++) {
            double x = i * 0.62, half = 1.5 * (1 - x * x / 22.1) * k;
            // 울퉁불퉁한 땅에서는 틈 대신 빛이 새는 돌을 깐다.
            if (!open) g.box(Kind.GLOW, x, 0.05, crackLine(x), 0.63, 0.16 * k, half * 1.7, i % 2 == 0 ? 0x1C90C0 : 0x7CECFF);
            for (int side = -1; side <= 1; side += 2) {
                double lift = (0.2 + 0.2 * dice(i * 5 + side)) * k;
                g.box(Kind.TURF, x, lift - 0.32, crackLine(x) + side * (half + 0.42), 0.6, 0.7, 0.85, 0xF0F0F0, -side * 0.45 * k, 0, (dice(i) - 0.5) * 0.3 * k);
            }
        }
        for (int i = 0; i < 30; i++) {
            double p = (t * 0.8 + dice(i)) % 1, x = (dice(i + 3) - 0.5) * 7.4, size = 0.32 * k * Math.sin(p * Math.PI);
            g.box(Kind.GLOW, x + 0.3 * Math.sin(p * 6 + i), p * 2.8, crackLine(x) + (dice(i + 6) - 0.5) * 0.8, size, size * 1.5, size, CYAN[i % 4], 0, i, 0);
        }
    }

    private static double crackLine(double x) {
        return 0.9 * Math.sin(x * 1.25) + 0.45 * Math.sin(x * 2.9);
    }

    /** 등을 굽이치며 둥글게 도는 큰 뱀. waves는 굽이의 수, speed가 음수면 거꾸로 돈다. */
    private static void serpent(Solid g, Span s, double far, int waves, double speed, int parts, double big, int skin, int second, int stripe, int bright) {
        double t = s.age(), k = Math.min(1, s.show(0, 0.8));
        for (int i = 0; i < parts; i++) {
            double a = i * TAU / parts, phase = a * waves - t * speed, turns = Math.floor(phase / TAU), lead = phase - turns * TAU, high = (Math.sin(phase) * 1.1 + 0.3) * big;
            // 한 굽이는 머리 앞의 빈자리다.
            if (high < -0.5 * big || ((turns % waves) + waves) % waves == 0 && (speed < 0 ? lead < 1.2 : lead > 1.94 && lead < 4.4)) continue;
            double slope = Math.cos(phase) * 1.1 * big * waves / far, length = TAU * far / parts * Math.min(1.9, Math.hypot(1, slope)) * 1.04, y = mix(-1.4 * big, high, k), x = Math.sin(a) * far, z = Math.cos(a) * far, tilt = Math.atan(slope);
            g.box(Kind.SMOOTH, x, y, z, length, 0.72 * big, 0.74 * big, i % 4 == 0 ? stripe : i % 2 == 0 ? skin : second, 0, a, tilt);
            g.box(Kind.SMOOTH, x, y - 0.12 * big, z, length, 0.48 * big, 0.8 * big, 0xD8E0A0, 0, a, tilt);
            if (Math.abs(high) < 0.16 * big && k > 0.5) g.box(Kind.DIRT, x, 0.05, z, 0.9 * big, 0.26 * big, 1.1 * big, 0xFFFFFF, 0, a + i, 0);
        }
        double phase = speed < 0 ? 1.15 : 1.99, base = Math.floor((-t * speed - phase) / TAU / waves) * waves + waves, a = (phase + base * TAU + t * speed) / waves;
        g.snakeHead(Math.sin(a) * far, mix(-1.4 * big, (Math.sin(phase) * 1.1 + 0.3) * big, k), Math.cos(a) * far, speed < 0 ? a + Math.PI : a, 0.12, big * 1.05, skin, bright, 0.35 + 0.2 * Math.sin(t * 7 + waves));
    }

    /** 가운데에서 세 겹으로 열리는 큰 꽃 */
    private static void blossom(Solid g, Span s) {
        double o = Math.min(1.08, s.show(0.1, 0.9)), t = s.age();
        int[][] petals = {{0xE04890, 0xF878B4, 0xFFB0D4}, {0xFF8CC4, 0xFFB0D8, 0xFFE4F2}, {0xFFD0E8, 0xFFF0F8, 0xFFFFFF}};
        g.glow(0xFFB8D8, 4, 0.35 * o);
        for (int ring = 0; ring < 3; ring++) {
            int n = 8 - ring;
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n + ring * 0.4 + s.spin() * 0.2, lean = (1.25 - ring * 0.42) * Math.min(1, o), size = 1 - ring * 0.18;
                for (int j = 0; j < 3; j++) {
                    double d = (0.36 + j * 0.62) * (1 - ring * 0.2) * o, far = 0.5 - ring * 0.1 + Math.sin(lean) * d;
                    g.box(Kind.WATER, Math.sin(a) * far, 0.16 + Math.cos(lean) * d * 0.8 + ring * 0.1, Math.cos(a) * far, (j == 0 ? 0.72 : j == 1 ? 1 : 0.66) * size * o, 0.18, 0.66 * o, petals[ring][j], lean - Math.PI / 2, a, 0);
                }
            }
        }
        g.box(Kind.GLOW, 0, 0.5 * o, 0, 0.6 * o, 0.5 * o, 0.6 * o, 0xFFD83C, 0, t, 0);
        g.rise(t, 14, 2.4, PINK, 2.6, 0.18, Math.min(1, o), 0, 0, 0);
    }

    /** 번져 나가며 피는 들꽃 */
    private static void meadow(Solid g, Span s) {
        double front = 7.6 * Math.min(1, s.up(0, 1.6)), k = s.gone(0.7), t = s.age(), wave = (1 - smooth(1, 1.8, t)) * k;
        if (wave > 0.02 && front > 0.5) g.orbit(Kind.GLOW, front, count(front, 1.1), 0.2, PINK, 0, 0.42 * wave, 0.36, 0.85, -0.4);
        int[][] blooms = {{0xFF8CC4, 0xFFE04A}, {0xFFFFFF, 0xFFC83C}, {0xC88CF4, 0xFFF0A0}, {0xFF6A7A, 0xFFE8A0}};
        for (int i = 0; i < 110; i++) {
            double a = i * 2.4, far = 7.5 * Math.sqrt((i + 0.5) / 110), q = spring((front - far) * 0.9) * k;
            if (q < 0.03) continue;
            flower(g, Math.sin(a) * far, Math.cos(a) * far, (0.4 + 0.5 * dice(i)) * q, q, i, blooms[i % 4]);
        }
        for (int i = 0; i < 26; i++) {
            double p = (t * 0.22 + dice(i)) % 1, a = dice(i + 5) * TAU + p * 2, far = 7 * Math.sqrt(dice(i + 8)), size = Math.min(1, t) * k * Math.min(1, p * 6);
            g.box(Kind.GLOW, Math.sin(a) * far, 3.4 * (1 - p), Math.cos(a) * far, 0.2 * size, 0.06, 0.15 * size, PINK[i % 4], p * 9, i, p * 7);
        }
    }

    private static void flower(Solid g, double x, double z, double high, double q, int seed, int[] color) {
        double size = 0.32 * q;
        g.anchor(x, z);
        for (int j = 0; j < 3; j++) g.box(Kind.SMOOTH, x + Math.sin(seed + j * 2.1) * 0.26, 0.07, z + Math.cos(seed + j * 2.1) * 0.26, 0.24 * q, 0.12 * q, 0.54 * q, j == 0 ? 0x6CC04C : 0x4CA83C, -0.25, seed + j * 2.1, 0);
        g.box(Kind.SMOOTH, x, high / 2, z, 0.12, high, 0.12, 0x3C8A30);
        for (int j = 0; j < 4; j++) {
            double a = j * TAU / 4 + seed;
            g.box(Kind.WATER, x + Math.sin(a) * size * 0.85, high + 0.04, z + Math.cos(a) * size * 0.85, size, 0.16 * q, size, color[0], -0.3, a, 0);
        }
        g.box(Kind.WATER, x, high + 0.12, z, size * 0.8, 0.22 * q, size * 0.8, color[1], 0, seed, 0);
        g.free();
    }

    /** 둥글게 선 밀 이삭 */
    private static void harvest(Solid g, Span s) {
        double k = s.show(0, 0.6), t = s.age();
        g.glow(0xF0C850, 3.6, 0.35 * k);
        border(g, 2.55, k, 1, 0xF0C850, 0xC8902C);
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4, far = 1.1 + 1.2 * dice(i + 2), q = s.show(0.1 + dice(i) * 0.4, 0.5), lean = 0.12 + 0.05 * Math.sin(t * 2 + i), x = Math.sin(a) * far, z = Math.cos(a) * far, high = (1 + 0.5 * dice(i)) * q;
            g.anchor(x, z);
            g.box(Kind.SMOOTH, x, high / 2, z, 0.09, high, 0.09, 0xC8A040, lean, a, 0);
            for (int j = 0; j < 4; j++) {
                double y = high * 0.75 + j * 0.16 * q, r = lean * y;
                g.box(Kind.WATER, x + Math.sin(a) * r, y, z + Math.cos(a) * r, (0.3 - j * 0.05) * q, 0.14 * q, (0.3 - j * 0.05) * q, j % 2 == 0 ? 0xF0C850 : 0xFFE08A, lean, a + j * 0.78, 0);
            }
        }
        g.free();
        g.rise(t, 16, 2.4, colors("wheat"), 2.4, 0.16, k, 0, 0, 0);
    }

    /** 널빤지를 두른 통에 포도주가 차오른다. */
    private static void barrel(Solid g, Span s) {
        double t = s.age(), k = s.show(0.1, 0.7), full = Math.min(1, s.show(0.5, 0.9));
        int[] wood = {0xB07C40, 0x946232, 0xC08C4C};
        g.glow(0xD060E8, 6, 0.35 * k);
        for (int i = 0; i < 26; i++) {
            double a = i * TAU / 26, q = s.show(0.1 + i * 0.02, 0.4), high = 0.95 + 0.12 * dice(i);
            g.box(Kind.STONE, Math.sin(a) * 4.2, high / 2 * q, Math.cos(a) * 4.2, 1.02, high * q, 0.4, wood[i % 3], 0.1, a, 0);
            for (int j = 0; j < 2; j++) g.box(Kind.SMOOTH, Math.sin(a) * 4.47, (0.24 + j * 0.46) * k, Math.cos(a) * 4.47, 1.12, 0.15 * k, 0.14, 0x54545C, 0.1, a, 0);
        }
        SkillFloors.water(g, 3.9, t, full * 1.5, new int[]{0x7A1C8A, 0x8A2498}, 0xB43CCC);
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + t * 0.25, far = 1.7 + i % 2 * 1.2, x = Math.sin(a) * far, z = Math.cos(a) * far;
            for (int j = 0; j < 8; j++) g.box(Kind.SMOOTH, x + (dice(j + i) - 0.5) * 0.7, 0.5 + 0.28 * dice(j * 2 + i), z + (dice(j + 5 + i) - 0.5) * 0.7, 0.34 * full, 0.34 * full, 0.34 * full, j % 3 == 0 ? 0x6A2CA8 : j % 3 == 1 ? 0x9A4CD8 : 0x5A1C90, i, a, 0);
            g.box(Kind.SMOOTH, x, 0.92, z, 0.4 * full, 0.12 * full, 0.4 * full, 0x5CB03C, 0.3, i, 0);
        }
        g.rise(t, 24, 3.4, new int[]{0xD060E8, 0xF0A8FF, 0x8A3CC8}, 2.4, 0.19, full, 0, 0.5, 0);
    }

    /** 다섯 갈래 별 모양의 낮은 단 세 겹 */
    private static void star(Solid g, Span s, int[][] steps, int[] lights) {
        double t = s.age(), all = s.show(0, 0.5);
        g.glow(lights[1], 5, 0.45 * all);
        g.orbit(Kind.GLOW, 3.3, 22, 0.13 * all, new int[]{lights[1], lights[2]}, -t * 0.2, 0.34 * all, 0.36, 0.9, 0);
        for (int i = 0; i < 3; i++) {
            double q = s.show(0.2 + i * 0.3, 0.5), size = 1.25 - i * 0.3, high = 0.16 * q, y = i * 0.15 * Math.min(1, q);
            for (int arm = 0; arm < 5; arm++) {
                double a = arm * TAU / 5 + s.spin() * 0.5;
                for (int j = 0; j < 5; j++) {
                    double far = (0.35 + j * 0.52) * size, wide = (1.5 - j * 0.28) * size;
                    g.box(i % 2 == 0 ? Kind.SMOOTH : Kind.WATER, Math.sin(a) * far, y + high / 2, Math.cos(a) * far, wide, high, 0.54 * size, j == 4 ? lights[2] : steps[i][j % 2], 0, a, 0);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            double a = i * TAU / 5 + t * 1.2, y = 1.2 + 0.25 * Math.sin(t * 2 + i), size = 0.42 * all, x = Math.sin(a) * 2.7, z = Math.cos(a) * 2.7;
            for (int j = 0; j < 5; j++) {
                double c = j * TAU / 5 + t * 2, side = Math.sin(c) * size * 0.55;
                g.box(Kind.GLOW, x + Math.cos(a) * side, y + Math.cos(c) * size * 0.55, z - Math.sin(a) * side, size * 0.6, size * 0.6, 0.2 * all, lights[0], 0, a, -c);
            }
            g.box(Kind.GLOW, x, y, z, size * 0.8, size * 0.8, 0.26 * all, lights[2], 0, a, 0);
        }
        g.rise(t, 20, 3, lights, 3, 0.2, all, 0, 0, 0);
    }

    /** 쇳물 위에서 도는 톱니바퀴 */
    private static void gear(Solid g, Span s) {
        double t = s.age(), k = s.show(0, 0.7), step = Math.floor(t * 1.4), turn = (step + spring((t * 1.4 - step) * 2.5)) * TAU / 24, y = 0.16 * k;
        g.glow(0xFFA040, 5.4, 0.5 * k);
        double[][] rows = {{3, 18}, {2, 12}, {0.9, 6}};
        for (double[] row : rows) {
            for (int i = 0; i < row[1]; i++) {
                double a = i * TAU / row[1];
                g.box(Kind.WATER, Math.sin(a) * row[0], 0.05 * k, Math.cos(a) * row[0], TAU * (row[0] + 0.5) / row[1], 0.1 * k, 1.05, (i + (int) (t * 4)) % 3 == 0 ? 0xFF9A2C : 0xE85A14, 0, a, 0);
            }
        }
        for (int i = 0; i < 12; i++) {
            double a = i * TAU / 12 + turn;
            g.box(Kind.STONE, Math.sin(a) * 3.55, y, Math.cos(a) * 3.55, 1, 0.34 * k, 1.05, 0x8C9098, 0, a, 0);
            g.box(Kind.STONE, Math.sin(a + 0.26) * 2.95, y, Math.cos(a + 0.26) * 2.95, 1.62, 0.3 * k, 0.62, 0xA4A8B0, 0, a + 0.26, 0);
            g.box(Kind.GLOW, Math.sin(a) * 3.55, y + 0.2 * k, Math.cos(a) * 3.55, 0.4, 0.1 * k, 0.4, 0xFFB01C, 0, a, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + turn;
            g.box(Kind.STONE, Math.sin(a) * 1.9, y, Math.cos(a) * 1.9, 0.55, 0.28 * k, 1.7, 0x8C9098, 0, a, 0);
        }
        for (int i = 0; i < 14; i++) {
            double a = i * TAU / 14 - turn * 1.4;
            g.box(Kind.SMOOTH, Math.sin(a) * 1.35, y, Math.cos(a) * 1.35, 0.6, 0.32 * k, 0.42, i % 2 == 0 ? 0xD89A28 : 0xB87818, 0, a, 0);
        }
        g.rise(t, 14, 3.4, new int[]{0xFF8A1C, 0xFFD24A, 0xFF5418}, 1.6, 0.15, k, 0, 0, 0);
    }

    /** 햇빛이 지나갈 길 양옆의 촛대와 떠오른 색유리 판 */
    private static void sunRoad(Solid g, Span s, double half, double length, double shown) {
        double k = s.gone(0.3), t = s.age();
        candles(g, half, length, shown, k, t);
        int n = (int) Math.min(48, length / 1.05), across = Math.max(1, (int) Math.round(half * 2 / 0.95));
        double wide = half * 2 / across;
        for (int i = 0; i < n; i++) {
            double z = -0.5 - i * length / n, q = spring((shown + z) * 0.7) * k;
            for (int j = 0; j < across; j++) {
                double x = -half + (j + 0.5) * wide;
                g.box(Kind.GLOW, x, 0.1 + 0.06 * Math.sin(t * 6 + i), z, wide * 0.88 * q, 0.14 * q, 0.86 * q, (i + j) % 3 == 0 ? 0xFFF0B0 : (i + j) % 3 == 1 ? 0xF0A428 : 0xFFD050);
            }
        }
    }

    /** 길 양옆에 차례로 서서 불이 붙는 금촛대 */
    static void candles(Solid g, double half, double length, double shown, double k, double t) {
        int n = (int) Math.min(22, Math.max(2, length / 2));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i <= n; i++) {
                double x = side * (half + 0.35), z = -length * i / n, q = spring((shown + z) * 0.6 + 0.3) * k * 0.85;
                if (q < 0.03) continue;
                double f = q * (0.85 + 0.2 * Math.sin(t * 13 + i * 3 + side));
                g.anchor(x, z);
                g.box(Kind.SMOOTH, x, 0.1 * q, z, 0.7, 0.2 * q, 0.7, 0xC88C1C);
                g.box(Kind.SMOOTH, x, 0.6 * q, z, 0.22, q, 0.22, 0xE8B030);
                g.box(Kind.SMOOTH, x, 1.12 * q, z, 0.54, 0.16 * q, 0.54, 0xFFD050);
                g.box(Kind.SMOOTH, x, 1.45 * q, z, 0.28, 0.55 * q, 0.28, 0xFFF4DC);
                g.box(Kind.GLOW, x, 1.95 * q, z, 0.28 * f, 0.5 * f, 0.28 * f, 0xFFB01C, 0, t * 2, 0);
            }
        }
        g.free();
    }
}
