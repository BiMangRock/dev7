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
import static levelzombies.client.fx.Solids.debris;
import static levelzombies.client.fx.Solids.plan;
import static levelzombies.client.fx.Solids.road;

/** 메두사와 뱀, 망자의 군주와 왕, 여명 교단이 바닥에 세우는 블록 */
final class BossFloors {
    private static final int[] ROCK = {0x8D9290, 0xA5AAA6, 0x767B7A, 0xB8BCB6};

    private BossFloors() {
    }

    static void register() {
        plan("cone_gaze", 0, BossFloors::gaze);
        plan("circle_gaze", 0, BossFloors::stare);
        plan("hole", 0, BossFloors::hole);
        for (String kind : new String[]{"shade", "venom", "stone"}) {
            int[] colors = colors(kind);
            plan("mark_" + kind + "_rim", 0, (g, s) -> border(g, g.radius, s.up(0, 0.3) * s.gone(0.15), s.fill(), colors[0], Solid.scale(colors[1], 0.6)));
            plan("mark_" + kind + "_fill", 0, (g, s) -> {
            });
        }
        plan("target_red", 0, BossFloors::target);
        plan("circle_assault", 0, BossFloors::target);
        plan("toll", 0, BossFloors::toll);
        plan("sun", 4.4, BossFloors::sun);
        plan("little_sun", 2.2, BossFloors::littleSun);
        road("lane_dawn", BossFloors::dawnRoad);
        road("lane_gaze", BossFloors::burrow);
    }

    /** 눈길이 지나간 땅에 돌 껍질이 앞으로 굳어 가고 양 끝에 돌 이빨이 선다. 꼭짓점이 뒤쪽 끝이다. */
    private static void gaze(Solid g, Span s) {
        double far = g.radius * 2, back = g.radius, t = s.age(), end = s.gone(0.7), front = far * 1.1 * smooth(0, Math.max(0.6, s.life() * 0.55), t), half = 0.5;
        g.glow(0xA4F040, g.radius, 0.25 * end);
        int row = 0;
        for (double r = 1.2; r < far; r += 0.92, row++) {
            int n = Math.max(2, (int) Math.round(r * half * 2 / 0.95));
            for (int j = 0; j < n; j++) {
                double a = ((j + 0.5) / n - 0.5) * half * 2, seed = dice(row * 13 + j), q = lin(0, 1, front - r + 1) * end, high = (0.12 + 0.3 * seed) * spring(q);
                if (q < 0.02) continue;
                g.box(Kind.STONE, Math.sin(a) * r, high / 2, back - Math.cos(a) * r, r * half * 2 / n * 0.97, high, 0.9, ROCK[(int) (seed * 4)], 0, -a + (seed - 0.5) * 0.1, 0);
            }
        }
        int n = (int) Math.max(3, far / 1.1);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= n; i++) {
                double r = far * i / n, a = side * (half + 0.05), x = Math.sin(a) * r, z = back - Math.cos(a) * r, q = spring(lin(0, 1, front - r + 1)) * end, high = 0.9 + 0.6 * dice(i + side);
                g.anchor(x, z);
                g.box(Kind.GLOW, x, 0.13 * end, z, 0.36, 0.26 * s.up(0, 0.4) * end, 0.8, 0xB4F050, 0, -a, 0);
                for (int j = 0; j < 3; j++) g.box(Kind.STONE, x - side * 0.07 * j * j, (0.2 + j * 0.4) * high * q, z, (0.58 - j * 0.17) * Math.min(1, q), 0.45 * high * q, (0.58 - j * 0.17) * Math.min(1, q), j == 0 ? 0x7C827C : j == 1 ? 0x9AA098 : 0xC8CCC0, 0, -a, side * j * 0.16);
            }
        }
        g.free();
        for (int i = 0; i < 5; i++) {
            double r = (t * 5 + i * far / 5) % far, f = Math.sin(r / far * Math.PI) * end;
            int count = 3 + (int) (r * 0.9);
            for (int j = 0; j <= count; j++) {
                double a = ((double) j / count - 0.5) * half * 1.7;
                g.box(Kind.GLOW, Math.sin(a) * r, 1.3 + 0.15 * Math.sin(j + t * 6), back - Math.cos(a) * r, r * 0.82 / count, 0.18 * f, 0.26 * f, i % 2 == 0 ? 0x7CCC30 : 0xD8FF70, 0, -a, 0);
            }
        }
    }

    private static void stare(Solid g, Span s) {
        double far = g.radius, k = s.show(0, 0.4), t = s.age();
        g.glow(0xA4F040, far * 1.4, 0.4 * k);
        border(g, far, k, 1, 0xB4F050, 0xB4F050);
        g.orbit(Kind.STONE, far * 0.62, count(far * 0.62, 0.7), 0.1 * k, ROCK, s.spin(), 0.22 * k, 0.5, 0.85, 0);
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + s.spin(), y = 0.1;
            for (int j = 0; j < 4; j++) {
                double r = far * (0.95 + j * 0.05), high = (0.2 + j * 0.2) * k, sway = Math.sin(t * 4 + i + j) * 0.07 * j;
                g.box(Kind.SMOOTH, Math.sin(a + sway) * r, y + high, Math.cos(a + sway) * r, 0.17, 0.24 * k, 0.17, j % 2 == 0 ? 0x4C9A34 : 0x6CB83C, 0.2, a, 0);
            }
        }
    }

    /** 뱀이 뚫고 나온 구멍 */
    private static void hole(Solid g, Span s) {
        double far = g.radius * 0.95, k = spring(s.age() / 0.2) * s.gone(0.7);
        boolean open = crater(g, 0, 0, far, k, Kind.DIRT, new int[]{0x9A8A80, 0x7A6A60, 0xB0A090}, 0, (x, z, r) -> (0.8 + 1.7 * (1 - r / far)) * k);
        if (open) g.rim(k, far, count(far + 0.5, 1), 0.78, 0.32, 0, 0);
        else {
            int n = count(far, 0.8);
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n;
                g.box(Kind.DIRT, Math.sin(a) * far, 0.1 * k, Math.cos(a) * far, 0.8, 0.6 * k, 0.8, 0xFFFFFF, 0.5, a, 0);
            }
            for (int i = 0; i < 12; i++) g.box(Kind.SMOOTH, Math.sin(i * 2.4) * far * 0.7 * Math.sqrt(i / 12.0), 0.05 * k, Math.cos(i * 2.4) * far * 0.7 * Math.sqrt(i / 12.0), 0.8 * far * 0.7, 0.1 * k, 0.8 * far * 0.7, 0x1C1410);
        }
        debris(g, s.age(), 0, 0, 30, 3.6, 7.5, 0.34, 1.6, 0);
        g.dust(s.age(), 0, 0, far * 2.4, 0xA88A68, 7, 18);
    }

    /** 차오르는 붉은 테두리와 도는 과녁. 다 차면 떨어진다. */
    private static void target(Solid g, Span s) {
        double far = g.radius, w = s.fill(), t = s.age(), k = s.up(0, 0.35) * s.gone(0.15);
        g.glow(0xFF4A3C, far * 1.35, 0.15 + 0.45 * w);
        border(g, far, k, w, 0xFF5A48, 0x7A2420);
        for (int i = 0; i < 2; i++) {
            double r = far * (i == 0 ? 0.64 : 0.32);
            g.orbit(Kind.GLOW, r, Math.max(5, count(r, 1)), 0.12, new int[]{0xD8402F, 0x8A2A24}, (i == 0 ? 1 : -1) * t * 0.8, 0.27 * k, Math.min(0.46, far * 0.16), 0.8, 0);
        }
        for (int i = 0; i < 4; i++) {
            double a = i * TAU / 4, r = mix(far + 1.4, far + 0.45, w);
            g.box(Kind.GLOW, Math.sin(a) * r, 0.26, Math.cos(a) * r, 0.44, 0.44 * k, 0.8, 0xFF5A48, 0, a, 0);
        }
    }

    /** 종이 울릴 때마다 하나둘 솟는 묘비의 원 */
    private static void toll(Solid g, Span s) {
        double far = g.radius, end = s.gone(0.6), t = s.age();
        double[] rings = {0.6, 1.5, 2.4};
        boolean last = t > rings[2];
        g.glow(last ? 0xFF5A4A : 0x48D0F0, far, 0.35 * s.show(0, 0.6));
        border(g, far, end, 1, last ? 0xFF6A58 : 0x2BB4E0, 0x2BB4E0);
        for (int i = 0; i < 24; i++) {
            int ring = i % 3;
            double q = spring((t - rings[ring]) / 0.35) * end, a = i * TAU / 24, r = far - 0.7 - ring * 0.7, tilt = (dice(i) - 0.5) * 0.3, high = 1.3 * q, x = Math.sin(a) * r, z = Math.cos(a) * r;
            if (q < 0.03) continue;
            g.anchor(x, z);
            g.box(Kind.STONE, x, high * 0.5, z, 0.9, high, 0.34, ROCK[i % 4], tilt, a, tilt * 0.7);
            g.box(Kind.STONE, x, high, z, 0.6, 0.3 * q, 0.32, ROCK[i % 4], tilt, a, tilt * 0.7);
            int light = last ? 0xFF6A58 : 0x7CECFF;
            g.box(Kind.GLOW, x - Math.sin(a) * 0.19, high * 0.62, z - Math.cos(a) * 0.19, 0.12, 0.5 * q, 0.06, light, tilt, a, tilt * 0.7);
            g.box(Kind.GLOW, x - Math.sin(a) * 0.19, high * 0.7, z - Math.cos(a) * 0.19, 0.36, 0.12 * q, 0.06, light, tilt, a, tilt * 0.7);
            g.box(Kind.STONE, x, 0.08, z, 1.2 * q, 0.2 * q, 0.76 * q, 0x6C706E, 0, a, 0);
        }
        g.free();
        for (int i = 0; i < 3; i++) {
            double q = t - rings[i], k = Solids.fading(q, 0.75);
            if (k <= 0) continue;
            double r = far * lin(0, 0.7, q) + 0.4, high = (i == 2 ? 1.5 : 0.8) * k;
            int n = count(r, 0.85);
            for (int j = 0; j < n; j++) {
                double a = j * TAU / n, h = high * (0.55 + 0.6 * dice(j + i));
                g.box(Kind.GLOW, Math.sin(a) * r, h / 2, Math.cos(a) * r, TAU * r / n * 0.9, h, 0.38, i == 2 ? j % 2 == 0 ? 0xFF5A48 : 0xD82A2C : j % 2 == 0 ? 0x48D0F0 : 0x1F9CCC, 0.12, a, 0);
            }
        }
    }

    /** 땅속으로 기어가는 뱀이 밀어 올린 흙 */
    private static void burrow(Solid g, Span s, double half, double length, double shown) {
        double t = s.age(), k = s.gone(0.4), wide = Math.min(half, 1.2);
        for (int side = -1; side <= 1; side += 2) {
            int n = (int) Math.min(24, Math.max(2, length / 1.6));
            for (int i = 0; i <= n; i++) {
                double z = -length * i / n, q = spring((shown + z) * 0.8 + 0.3) * k;
                g.box(Kind.GLOW, side * half, 0.12 * q, z, 0.24, 0.28 * q, 0.7, i % 2 == 0 ? 0x8CD04C : 0x4C9A34);
            }
        }
        int n = (int) Math.min(40, length / 0.7);
        double head = shown, wag = half * 0.4;
        for (int i = 0; i < n; i++) {
            double z = -length * i / n, behind = head + z, q = lin(-0.4, 0.8, behind) * k;
            if (q < 0.02) continue;
            double swell = 0.5 + 0.5 * Math.sin(i * 0.9 - t * 9), x = Math.sin(i * 0.5) * wag;
            for (int j = -1; j <= 1; j++) {
                double high = (j == 0 ? 0.42 : 0.2) * q * (0.6 + 0.4 * swell);
                g.box((i + j) % 3 == 0 ? Kind.DIRT : Kind.TURF, x + j * wide * 0.5, high - 0.3, z, wide * 0.56, 0.62, 0.74, 0xF0F0E0, 0, dice(i * 3 + j) * 0.3, -j * 0.4 * q);
            }
        }
    }

    /** 흰 대리석 원판 위에 맞춰지는 금빛 해. 기둥이 꽂히면 눌렸다가 튀어 오른다. */
    private static void sun(Solid g, Span s) {
        double t = s.age(), end = s.gone(0.6), k = s.show(0, 0.6), turn = s.spin();
        double[][] rows = {{4.35, 28, 0.7}, {3.4, 22, 1.2}, {2.2, 16, 1.2}, {1, 8, 1.4}};
        g.glow(0xFFE09A, 6, 0.35 * k);
        for (int row = 0; row < 4; row++) {
            double far = rows[row][0];
            for (int i = 0; i < rows[row][1]; i++) {
                double a = i * TAU / rows[row][1], q = s.up((4.4 - far) * 0.08, 0.4) * end, high = row == 0 ? 0.36 : 0.15;
                g.box(Kind.STONE, Math.sin(a) * far, high / 2 * q, Math.cos(a) * far, TAU * (far + rows[row][2] / 2) / rows[row][1] * 0.98, high * q, rows[row][2],
                        row == 0 ? i % 2 == 0 ? 0xC0A670 : 0xD4BC8C : i % 3 == 0 ? 0xC8BAA0 : i % 3 == 1 ? 0xB8A888 : 0xD6CAB2, 0, a, 0);
            }
        }
        for (int i = 0; i < 12; i++) {
            boolean big = i % 2 == 0;
            double a = i * TAU / 12 + turn, q = s.up(0.3 + i * 0.05, 0.4) * end, y = 0.1 + (big ? 0.22 : 0.12) * q;
            for (int j = 0; j < (big ? 6 : 4); j++) {
                double far = 1.75 + j * 0.45, wide = big ? 1.05 - j * 0.16 : 0.72 - j * 0.15;
                g.box(j % 2 == 0 ? Kind.GLOW : Kind.SMOOTH, Math.sin(a) * far, y + (j + 1) * 0.03 * q, Math.cos(a) * far, wide, 0.26 * q, 0.46, big ? j % 2 == 0 ? 0xFFBE2C : 0xFFE48C : j % 2 == 0 ? 0xD88C18 : 0xF0B848, -0.08 * q, a, 0);
            }
        }
        g.orbit(Kind.GLOW, 1.3, 12, 0.24 * k, new int[]{0xFFC83C, 0xFFF0B0}, -turn * 2, 0.32 * k, 0.4, 0.95, 0);
        g.rise(t, 16, 4, new int[]{0xFFD860, 0xFFF6D0}, 2.2, 0.18, k, 0, 0, 0);
    }

    /** 한꺼번에 여럿 꽂히는 작은 빛기둥의 해 */
    private static void littleSun(Solid g, Span s) {
        double end = s.gone(0.4), k = s.up(0, 0.5) * end, turn = s.spin();
        for (int i = 0; i < 16; i++) {
            double a = i * TAU / 16;
            g.box(Kind.STONE, Math.sin(a) * 2, 0.13 * k, Math.cos(a) * 2, 0.8, 0.3 * k, 0.42, i % 2 == 0 ? 0xC0A670 : 0xD4BC8C, 0, a, 0);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * TAU / 8 + turn, q = s.up(0.2 + i * 0.04, 0.3) * end, wide = i % 2 == 0 ? 1 : 0.7;
            for (int j = 0; j < 3; j++) {
                double far = 0.75 + j * 0.42;
                g.box(j % 2 == 0 ? Kind.GLOW : Kind.SMOOTH, Math.sin(a) * far, 0.14 * q, Math.cos(a) * far, (0.62 - j * 0.18) * wide, 0.26 * q, 0.43, j % 2 == 0 ? 0xFFBE2C : 0xFFE48C, 0, a, 0);
            }
        }
        g.box(Kind.GLOW, 0, 0.18 * k, 0, 0.8 * k, 0.34 * k, 0.8 * k, 0xFFF0B0, 0, -turn * 2, 0);
    }

    /** 촛대가 늘어선 길. 빛이 지나가면 가운데의 색유리가 하얗게 달아오른다. */
    private static void dawnRoad(Solid g, Span s, double half, double length, double shown) {
        double t = s.age(), k = s.gone(0.4);
        MythFloors.candles(g, half, length, shown, k, t);
        int n = (int) (length / 1.05), across = Math.max(1, (int) Math.round(half * 2 / 1.05));
        double wide = half * 2 / across;
        for (int i = 0; i < n; i++) {
            double z = -(i + 0.5) * length / n, q = spring((shown + z) * 0.5) * k;
            for (int j = 0; j < across; j++) {
                int color = (i + j) % 3 == 0 ? 0xFFF0B0 : (i + j) % 3 == 1 ? 0xF0A428 : 0xFFD050;
                g.box(Kind.GLOW, -half + (j + 0.5) * wide, 0.09 + 0.04 * Math.sin(t * 5 + i), z, wide * 0.86 * q, 0.13 * q, 0.86 * q, color);
            }
        }
    }
}
