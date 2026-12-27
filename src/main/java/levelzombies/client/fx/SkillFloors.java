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
import static levelzombies.client.fx.Solids.over;
import static levelzombies.client.fx.Solids.plan;
import static levelzombies.client.fx.Solids.road;

/** 특수 좀비의 능력이 바닥에 세우는 블록 */
final class SkillFloors {
    private static final int[] PURPLE = {0xB98CFF, 0x7A3FE0, 0xE2CCFF, 0x5A22B8, 0x9A62F4};
    private static final int[] CYAN = {0x7CECFF, 0x2BB4E0, 0xD8FBFF, 0x1B7FB0};
    private static final int[] GOLD = {0xFFD24A, 0xFFB01C, 0xFFF0A8, 0xE08A10};
    static final int[] FIRE = {0xFF8A1C, 0xFFD24A, 0xFF5418, 0xFFF2A0};
    static final int[] CHAR = {0x2C2624, 0x3A302C, 0x4A3C34};
    private static final int[] WHITE = {0xFFFFFF};
    /** 금빛 연꽃과 푸른 연꽃의 꽃잎 색. 겹마다 네 도막 */
    private static final int[][] GOLD_PETALS = {{0xE8A428, 0xFFC83C, 0xE8A428, 0xF8E4B8}, {0xFFD050, 0xFFE490, 0xFFD050, 0xFFF4D8}};
    private static final int[][] GREEN_PETALS = {{0x3C9A40, 0x6CD060, 0x3C9A40, 0xE8FFC8}, {0x5CC050, 0xA0F080, 0x5CC050, 0xF4FFE0}};

    private SkillFloors() {
    }

    static void register() {
        plan("circle_pull", 4.5, SkillFloors::pull);
        plan("circle_blast", 0, SkillFloors::fuse);
        plan("scorch", 0, SkillFloors::scorch);
        plan("frost_floor", 2.7, (g, s) -> frost(g, s, new int[]{0x7CC0EE, 0x9FD4FA, 0x5CA8E2, 0xB8E4FF}, new int[]{0x4AA8E8, 0x8AD8FF, 0xF2FCFF}));
        plan("circle_necro", 0, (g, s) -> dais(g, s, 0x3B5A66, 0x4D6A70, CYAN, true));
        plan("circle_soul", 0, (g, s) -> dais(g, s, 0x2C4450, 0x3B5A66, CYAN, false));
        plan("grave", 1.15, SkillFloors::grave);
        plan("circle_overlord", 0, (g, s) -> dais(g, s, 0x3C2C5C, 0x4C3A74, PURPLE, true));
        plan("circle_summon", 0, (g, s) -> dais(g, s, 0x40305C, 0x54407A, PURPLE, false));
        plan("circle_feast", 6.2, SkillFloors::feast);
        plan("circle_blood", 0, (g, s) -> basin(g, s, 0x7A4046, 0x5E2C34, new int[]{0x8A1022, 0x7C0C1E}, 0xB41C30));
        plan("blood_pool", 0, (g, s) -> puddle(g, s, new int[]{0x8A1022, 0x6C0A1A, 0xA8182C}));
        plan("puddle", 0, (g, s) -> puddle(g, s, new int[]{0x4CD4C8, 0x2CB0B4, 0xA8F4EA}));
        plan("poison_pool", 0, (g, s) -> puddle(g, s, new int[]{0x8CC82C, 0x6CA020, 0xC8F060}));
        plan("circle_revive", 2.5, (g, s) -> lotus(g, s, GOLD_PETALS, GOLD, 2));
        plan("circle_heal", 2.5, (g, s) -> lotus(g, s, GREEN_PETALS, colors("green"), 1));
        plan("circle_totem", 0, SkillFloors::totem);
        plan("circle_command", 6.5, (g, s) -> command(g, s, 0xC22030, 0xFFD24A));
        plan("circle_pan", 6.5, (g, s) -> command(g, s, 0x3C8A30, 0xC8F08C));
        plan("circle_storm", 0, SkillFloors::storm);
        plan("cone_slash", 0, (g, s) -> slash(g, s));
        plan("cone_storm", 0, SkillFloors::gale);
        over("crack", 0, SkillFloors::crack);
        road("lane_red", (g, s, half, length, shown) -> charge(g, s, half, length, shown, new int[]{0xFFC4B8, 0xFF6A5C, 0xE2263A, 0xB01C30}, 0x5A1A20));
        road("lane_ghost", (g, s, half, length, shown) -> charge(g, s, half, length, shown, new int[]{0xD8FBFF, 0x7CECFF, 0x2BB4E0, 0x1B7FB0}, 0xC8D4D0));
    }

    /** 가운데가 꺼지고 조각들이 돌며 빨려 든다. */
    private static void pull(Solid g, Span s) {
        double t = s.age(), k = s.show(0, 0.9), on = s.show(0.3, 0.7);
        g.glow(0xA868FF, 6.5, 0.7 * on);
        boolean open = crater(g, 0, 0, 3.2, k, Kind.DIRT, new int[]{0xE0C8F0, 0xC0A8D8, 0xF0E0FF}, 0, (x, z, r) -> (0.5 + 1.5 * (1 - r / 3.7)) * k);
        if (open) g.rim(k, 3.1, 16, 0.6, 0.26, 0, 0);
        double y = 1.5 + 0.12 * Math.sin(t * 3), size = 1.3 * on;
        g.box(Kind.SMOOTH, 0, y, 0, size, size, size, 0x0B0512, t * 0.7, t, 0);
        for (int i = 0; i < 16; i++) g.box(Kind.GLOW, (dice(i) - 0.5) * size, y + (dice(i + 5) - 0.5) * size, (dice(i + 9) - 0.5) * size, 0.3 * on, 0.07 * on, 0.3 * on, PURPLE[i % 5], t * 0.7, t, 0);
        for (int j = 0; j < 5; j++) {
            double p = (j / 5.0 + t * 0.22) % 1, far = mix(4.4, 1.1, p), f = Math.min(1, p * 5) * Math.min(1, (1 - p) * 6) * on;
            g.orbit(Kind.GLOW, far, 9 + (int) Math.round(far * 4), mix(0.45, 1.5, p), j % 2 == 0 ? PURPLE : new int[]{0xFFFFFF, 0xD8BAFF, 0x8A4CF0}, -t * (1.3 + p * 3) + j, 0.3 * f, 0.24 * f, 0.6 * f + 0.02, 0.1);
        }
        for (int i = 0; i < 20; i++) {
            double p = (dice(i) + t * 0.5) % 1, a = dice(i + 7) * TAU - p * 5, far = mix(5, 0.5, p * p), q = 0.4 * on * (1 - p * 0.6) * Math.min(1, p * 6);
            g.box(i % 3 == 0 ? Kind.TURF : Kind.DIRT, Math.sin(a) * far, 0.25 + p * 1.3, Math.cos(a) * far, q, q, q, 0xFFFFFF, p * 9, i, 0);
        }
    }

    /** 땅이 부풀며 틈으로 불빛이 샌다. 둘레가 다 차면 터진다. */
    private static void fuse(Solid g, Span s) {
        double w = s.fill(), t = s.age(), far = g.radius;
        g.glow(0xFF8A2C, far * 1.5, 0.75 * w);
        border(g, far, s.up(0, 0.3), w, 0xFFB01C, 0x7A3A18);
        double cell = Math.max(0.8, far / 5);
        int n = (int) (far * 0.8 / cell);
        for (int x = -n; x <= n; x++) {
            for (int z = -n; z <= n; z++) {
                double r = Math.hypot(x, z) / (n + 0.5);
                if (r > 1) continue;
                double up = 0.42 * w * w * (1 - r * r) + Math.sin(t * 60 + x * 9 + z * 5) * 0.03 * w;
                if (up < 0.015) continue;
                g.box(Kind.GLOW, x * cell, up / 2, z * cell, cell, up, cell, FIRE[(Math.abs(x + z) + (int) (t * 8)) % 2 * 2]);
                g.box(Kind.TURF, x * cell, up - 0.3, z * cell, cell * (1 - 0.16 * w), 0.7, cell * (1 - 0.16 * w), 0xF0E0D0, z * 0.04 * w, 0, -x * 0.04 * w);
            }
        }
        g.rise(t, 22, far * 0.9, FIRE, 2.4, 0.24, w, 0, 0, 0);
    }

    /** 불에 녹아 파인 자리 */
    private static void scorch(Solid g, Span s) {
        double far = Math.min(g.radius, 3.2) * 0.72, t = s.age(), k = spring(t / 0.2) * s.gone(0.8), hot = 1 - smooth(1.2, 3, t);
        // 여러 발이 쏟아진 넓은 자리는 작은 구덩이 여럿으로 나눈다.
        if (g.radius > 4.2) {
            for (int i = 0; i < 22; i += 2) {
                // 불덩이가 떨어지는 자리와 때를 그대로 따른다.
                double a = dice(i) * TAU, r = g.radius * Math.sqrt(dice(i + 40)), at = t - i * 0.075;
                hole(g, Math.sin(a) * r, Math.cos(a) * r, 0.7 + 0.3 * dice(i), spring(at / 0.2) * s.gone(0.8), 1 - smooth(1.2, 3, at));
            }
            return;
        }
        g.glow(0xFF7A1C, far * 2.4, 0.6 * k * hot);
        hole(g, 0, 0, far, k, hot);
        g.rise(t, 10, far * 0.7, FIRE, 1.6, 0.2, k * hot, 0, 0, 0);
        g.dust(t, 0, 0, far * 2, 0x6C5C50, 0, 16);
        debris(g, t, 0, 0, 24, far * 1.8, 5.5, 0.14 + far * 0.07, 1.3, 0);
    }

    private static void hole(Solid g, double x, double z, double far, double k, double hot) {
        int lit = hot > 0.55 ? 0xFF7A1C : hot > 0.1 ? 0xB83A10 : 0;
        boolean open = crater(g, x, z, far, k, Kind.STONE, CHAR, lit, (px, pz, r) -> (0.3 + 0.75 * Math.min(1, far / 2) * (1 - r * r / far / far)) * k);
        if (open) g.rim(k, far, Math.max(7, count(far + 0.5, 1)), 0.6, far < 1.1 ? 0.1 : 0.26, x, z);
    }

    /** 두꺼운 얼음판과 바깥으로 자란 얼음 기둥 */
    static void frost(Solid g, Span s, int[] plates, int[] spikes) {
        double b = s.age(), end = s.gone(0.7);
        g.glow(spikes[1], 4, 0.45 * end);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                double m = Math.hypot(x, z) + (dice(x * 5 + z * 3) - 0.5) * 1.2, q = lin(0, 1, b * 14 - m) * end;
                if (m > 2.8) continue;
                double high = (0.16 + 0.22 * dice(x * 2 + z)) * q;
                g.box(Kind.STONE, x, high * 0.4, z, 0.98, high, 0.98, plates[(int) (dice(x * 3 + z) * 4)], (dice(x * 2 + z) - 0.5) * 0.22 * q, 0, (dice(x - z * 4) - 0.5) * 0.22 * q);
            }
        }
        for (int ring = 0; ring < 2; ring++) {
            int n = 6 + ring * 5;
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n + ring * 0.3 + dice(i) * 0.25, far = 1 + ring * 1.1, q = spring(lin(ring * 0.1 + dice(i) * 0.08, ring * 0.1 + 0.3, b)) * end;
                double high = (1.7 - ring * 0.35) * (0.7 + 0.6 * dice(i + ring * 9)) * q;
                g.anchor(Math.sin(a) * far, Math.cos(a) * far);
                for (int j = 0; j < 3; j++) {
                    double h = high * (0.18 + j * 0.32), w = (0.5 - j * 0.15) * Math.min(1, q);
                    g.box(j == 0 ? Kind.WATER : Kind.GLOW, Math.sin(a) * (far + h * 0.55), h * 0.85, Math.cos(a) * (far + h * 0.55), w, high * 0.36, w, spikes[j], 0.57, a, 0);
                }
            }
        }
        g.free();
        g.burst(Kind.GLOW, b, 0, 0.6, 0, 30, spikes, 3.2, 4.4, 0.16, 1.2, 0);
    }

    /** 돌을 둥글게 깐 제단. bones면 굽은 뼈가 둘레에 선다. */
    private static void dais(Solid g, Span s, int dark, int bright, int[] lights, boolean bones) {
        double far = g.radius, k = s.show(0, 0.6), t = s.age();
        g.glow(lights[1], far * 1.4, 0.5 * k);
        for (double r = Math.max(0.6, far - 0.75), i = 0; r > 0.4 && i < 3; r -= 1.15, i++) {
            int n = Math.max(5, count(r, 1.15));
            for (int j = 0; j < n; j++) {
                double a = j * TAU / n + i * 0.3;
                g.box(Kind.STONE, Math.sin(a) * r, 0.09 * k, Math.cos(a) * r, TAU * (r + 0.4) / n, 0.18 * k, 1.05, j % 2 == 0 ? dark : bright, 0, a, 0);
            }
        }
        g.orbit(Kind.GLOW, Math.max(0.5, far * 0.68), count(far * 0.68, 0.85), 0.26 * k, lights, s.spin() + t * 0.3, 0.18 * k, 0.22, 0.7, 0);
        int n = count(far, 0.85);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n, x = Math.sin(a), z = Math.cos(a);
            g.box(bones ? Kind.SMOOTH : Kind.STONE, x * far, 0.16 * k, z * far, 0.74, 0.4 * k, 0.36, bones ? i % 2 == 0 ? 0xD8D4C0 : 0xC4BFA8 : bright, 0.18 * k, a, 0);
            if (!bones || i % 4 != 0) continue;
            g.anchor(x * far, z * far);
            for (int j = 0; j < 4; j++) {
                double r = far - j * j * 0.06;
                g.box(Kind.SMOOTH, x * r, (0.4 + j * 0.36) * k, z * r, 0.25 - j * 0.04, 0.42 * k, 0.25 - j * 0.04, 0xE6E2D0, -0.16 * j, a, 0);
            }
            g.free();
        }
        g.rise(t, 14, far * 0.8, lights, 2, 0.2, k, 0, 0, 0);
    }

    /** 잔디 뚜껑이 열리고 푸른빛이 새는 무덤 */
    private static void grave(Solid g, Span s) {
        double t = s.age(), k = s.show(0.1, 0.7), a = 1.9 * k;
        g.glow(0x2BB4E0, 3, 0.6 * k);
        boolean open = g.pit(new Solid.Pit(Solid.Pit.SQUARE, 0, 0, 0.5 * Math.min(1, k), 1.2, k), () -> {
            for (int i = -2; i <= 2; i++) {
                for (int side = -1; side <= 1; side += 2) g.box(Kind.DIRT, side, -1, i, 1.02, 2.1, 1.02, 0xF0E8E0);
                if (Math.abs(i) == 2) g.box(Kind.DIRT, 0, -1, i * 0.85, 1.02, 2.1, 1.02, 0xE0D8D0);
            }
            g.box(Kind.GLOW, 0, -1.9, 0, 1.4, 0.2, 3.4, 0x7CECFF);
        });
        if (open) {
            for (int j = -1; j <= 1; j++) {
                g.box(Kind.TURF, 0.5 - 0.5 * Math.cos(a) + 0.25 * Math.sin(a), 0.5 * Math.sin(a) - 0.25 * Math.cos(a) + 0.04, j * 0.8, 1, 0.46, 0.79, 0xFFFFFF, 0, 0, -a);
            }
        } else border(g, 1, k, 1, 0x3B5A66, 0x3B5A66);
        g.shaft(0, 0, 0.45, 2.2, 0x2BB4E0, k * (0.7 + 0.1 * Math.sin(t * 5)), 0);
        // 머리맡의 비석
        g.anchor(0, -1.75);
        g.box(Kind.STONE, 0, 0.6 * k, -1.75, 0.95, 1.2 * k, 0.32, 0x8D9290);
        g.box(Kind.STONE, 0, 1.3 * k, -1.75, 0.62, 0.26 * k, 0.3, 0xA5AAA6);
        g.box(Kind.GLOW, 0, 0.8 * k, -1.57, 0.12, 0.5 * k, 0.05, 0x7CECFF);
        g.box(Kind.GLOW, 0, 0.88 * k, -1.57, 0.38, 0.12 * k, 0.05, 0x7CECFF);
        g.free();
        debris(g, t - 0.3, 0, 0, 16, 2, 4.6, 0.22, 1, 3);
        g.rise(t, 8, 0.5, CYAN, 3, 0.2, k, 0, 0, 0);
    }

    /** 피가 출렁이는 커다란 수반과 굽은 송곳니 울타리 */
    private static void feast(Solid g, Span s) {
        double t = s.age(), k = s.show(0, 1);
        g.glow(0xFF3040, 8.5, 0.35 * k);
        for (int i = 0; i < 32; i++) {
            double a = i * TAU / 32, q = s.show(i % 8 * 0.06, 0.5);
            g.box(Kind.STONE, Math.sin(a) * 5.5, 0.22 * q, Math.cos(a) * 5.5, 1.1, 0.6 * q, 1, i % 2 == 0 ? 0x5E2C34 : 0x7A4046, 0, a, 0);
            if (i % 4 == 0) g.box(Kind.GLOW, Math.sin(a) * 5.5, 0.56 * q, Math.cos(a) * 5.5, 0.5, 0.14 * q, 0.5, 0xE2263A, 0, a + 0.78, 0);
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double r = Math.hypot(x, z), wave = Math.sin(r * 1.7 - t * 4);
                if (r > 5.2) continue;
                double y = (0.28 + 0.09 * wave + 0.04 * Math.sin(x * 2 + t * 3)) * smooth(0.4, 1.4, t) * k;
                g.box(Kind.WATER, x * 0.98, y / 2, z * 0.98, 0.99, y, 0.99, wave > 0.6 ? 0xB41C30 : r < 1.6 ? 0x5C0818 : (x + z & 1) == 0 ? 0x7C0C1E : 0x8A1022);
            }
        }
        int[] shades = {0x3A1018, 0x54141F, 0x7A1A28, 0xC8A890, 0xE8D8C0, 0xFFF8EA};
        for (int i = 0; i < 16; i++) {
            double a = i * TAU / 16, q = s.show(0.5 + dice(i) * 0.3, 0.6), tall = i % 2 == 0 ? 0.75 : 1.15, x = Math.sin(a), z = Math.cos(a);
            g.anchor(x * 6.35, z * 6.35);
            for (int j = 0; j < 6; j++) {
                double w = (0.7 - j * 0.11) * tall, from = 6.35 - (j - 0.06) * (j - 0.06) * 0.085 * tall, to = 6.35 - (j + 1.06) * (j + 1.06) * 0.085 * tall;
                g.bar(Kind.SMOOTH, x * from, ((j - 0.06) * 0.5 * tall - 0.1) * q, z * from, x * to, ((j + 1.06) * 0.5 * tall - 0.1) * q, z * to, w, w, shades[j]);
            }
        }
        g.free();
        for (int i = 0; i < 26; i++) {
            double p = (t * 0.35 + dice(i)) % 1, a = dice(i + 20) * TAU, far = 4.6 * Math.sqrt(dice(i + 50)), size = 0.2 * k * Math.sin(p * Math.PI);
            g.box(Kind.GLOW, Math.sin(a) * far, 0.4 + p * 2.4, Math.cos(a) * far, size, size * 1.6, size, colors("red")[i % 3]);
        }
    }

    /** 돌 테두리 안에 차오른 물 */
    static void basin(Solid g, Span s, int stone, int dark, int[] water, int crest) {
        double far = g.radius, k = s.show(0, 0.6), full = s.show(0.3, 0.8), t = s.age();
        g.glow(crest, far * 1.4, 0.35 * k);
        int n = count(far, 0.95);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n;
            g.box(Kind.STONE, Math.sin(a) * far, 0.2 * k, Math.cos(a) * far, TAU * (far + 0.3) / n, 0.5 * k, 0.6, i % 2 == 0 ? stone : dark, 0, a, 0);
        }
        water(g, far - 0.2, t, full, water, crest);
        g.rise(t, 12, far * 0.8, new int[]{crest, water[0]}, 1.8, 0.18, full, 0, 0.3, 0);
    }

    static void water(Solid g, double far, double t, double full, int[] water, int crest) {
        double cell = Math.max(0.5, far / 6);
        int n = (int) Math.ceil(far / cell);
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                double x = i * cell, z = j * cell, r = Math.hypot(x, z);
                if (r > far + cell * 0.45) continue;
                double wave = Math.sin(x * 1.3 + t * 3) * Math.cos(z * 1.1 + t * 2.4), y = (0.24 + 0.09 * wave) * full;
                g.box(Kind.WATER, x, y / 2, z, cell * 1.01, y, cell * 1.01, wave > 0.66 ? crest : water[i + j & 1]);
            }
        }
    }

    /** 땅에 고여 천천히 마르는 물 */
    private static void puddle(Solid g, Span s, int[] colors) {
        double far = g.radius, k = s.show(0, 0.35), t = s.age();
        int n = (int) Math.min(46, 10 + far * far * 5);
        for (int i = 0; i < n; i++) {
            double a = i * 2.4, r = far * 0.92 * Math.sqrt((i + 0.3) / n), size = (0.55 + 0.45 * dice(i)) * Math.min(1.1, 0.45 + far * 0.25) * k * (1 - 0.4 * r / far);
            double high = 0.07 + 0.05 * dice(i + 9) + 0.025 * Math.sin(t * 3 + i);
            g.box(Kind.WATER, Math.sin(a) * r, high * k / 2, Math.cos(a) * r, size, high * k, size * 0.85, colors[i % 3 == 0 ? 0 : i % 7 == 0 ? 2 : 1], 0, i % 4 * TAU / 8, 0);
        }
        for (int i = 0; i < 6; i++) {
            double p = (t * 0.9 + dice(i)) % 1, a = dice(i + 5) * TAU, r = far * 0.7 * dice(i + 8), size = 0.2 * k * Math.sin(p * Math.PI);
            g.box(Kind.WATER, Math.sin(a) * r, 0.1 + 0.08 * p, Math.cos(a) * r, size, size, size, colors[2]);
        }
    }

    /** 봉오리에서 활짝 열리는 연꽃 */
    private static void lotus(Solid g, Span s, int[][] petals, int[] lights, int rings) {
        double t = s.age(), k = s.show(0, 0.5), open = Math.min(s.up(0.4, 0.9), 1) * s.gone(0.8);
        g.glow(lights[1], 4, 0.5 * k);
        for (int ring = 0; ring < rings; ring++) {
            for (int i = 0; i < 8; i++) {
                double a = (i + ring * 0.5) * TAU / 8 + s.spin() * 0.3, lean = mix(0.12, ring == 0 ? 1.34 : 1, open), size = (1 - ring * 0.2) * k, far = 1.05 - ring * 0.25, y = 0.1 + ring * 0.08;
                for (int j = 0; j < 4; j++) {
                    double bend = Math.max(0.05, lean - j * 0.16), step = 0.5 * size;
                    far += Math.sin(bend) * step / 2;
                    y += Math.cos(bend) * step / 2;
                    g.box(j % 2 == 0 ? Kind.SMOOTH : Kind.WATER, Math.sin(a) * far, y, Math.cos(a) * far, (j == 0 ? 0.85 : j == 1 ? 1.05 : j == 2 ? 0.85 : 0.42) * size, 0.15, step * 1.08, petals[ring][j], bend - Math.PI / 2, a, 0);
                    far += Math.sin(bend) * step / 2;
                    y += Math.cos(bend) * step / 2;
                }
            }
        }
        g.orbit(Kind.GLOW, 0.95, 10, 0.18, new int[]{lights[0], lights[2]}, t * 0.5, 0.24 * k, 0.32, 0.9, 0);
        g.rise(t, 18, 2.3, lights, 3, 0.18, k, 0, 0, 0);
        cross(g, 1.9, t * 1.3, 2, s.show(0.7, 0.5), lights);
    }

    /** 떠서 도는 십자 넷 */
    private static void cross(Solid g, double far, double turn, double high, double k, int[] lights) {
        for (int i = 0; i < 4; i++) {
            double a = turn + i * TAU / 4, y = high + 0.2 * Math.sin(turn * 1.6 + i), x = Math.sin(a) * far, z = Math.cos(a) * far;
            g.box(Kind.GLOW, x, y, z, 0.2 * k, 0.6 * k, 0.2 * k, lights[2], 0, a, 0);
            g.box(Kind.GLOW, x, y, z, 0.6 * k, 0.2 * k, 0.19 * k, lights[0], 0, a, 0);
        }
    }

    /** 응급 토템이 돌보는 넓이 */
    private static void totem(Solid g, Span s) {
        double far = g.radius, k = s.show(0, 0.5);
        int n = Math.max(6, count(far, 1.9));
        border(g, far, k, 1, 0xE8B030, 0xE8B030);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n, x = Math.sin(a) * far, z = Math.cos(a) * far, q = s.show(i * 0.03, 0.4);
            if (i % 2 != 0) continue;
            g.anchor(x, z);
            g.box(Kind.SMOOTH, x, 0.45 * q, z, 0.42, 0.9 * q, 0.42, 0xFFF4DC, 0, a, 0);
            g.box(Kind.GLOW, x, 1.15 * q, z, 0.2 * q, 0.6 * q, 0.2 * q, 0xFFF0A8, 0, a, 0);
            g.box(Kind.GLOW, x, 1.15 * q, z, 0.6 * q, 0.2 * q, 0.19 * q, 0xFFD24A, 0, a, 0);
        }
        g.free();
        g.rise(s.age(), (int) Math.min(40, far * 5), far * 0.95, GOLD, 2, 0.17, k, 0, 0, 0);
    }

    /** 돌단과, 명령이 닿는 끝에 선 깃발 기둥 여덟 */
    private static void command(Solid g, Span s, int cloth, int stripe) {
        double t = s.age(), k = s.show(0.1, 0.8);
        g.glow(stripe, 4, 0.35 * k);
        int[] stones = {0x8C8A84, 0xA09E96};
        for (int i = 0; i < 2; i++) {
            double q = s.show(0.1 + i * 0.2, 0.4), wide = 3.4 - i * 1.3;
            g.box(Kind.STONE, 0, (0.1 + i * 0.2) * q, 0, wide, 0.22 * q, wide, stones[i]);
            g.box(Kind.SMOOTH, 0, (0.17 + i * 0.2) * q, 0, wide + 0.1, 0.07 * q, wide + 0.1, 0xD8A02C);
        }
        for (int i = 0; i < 28; i++) {
            double a = i * TAU / 28, q = s.up(i / 28.0 * 0.6, 0.25) * s.gone(0.6);
            g.box(Kind.GLOW, Math.sin(a) * 6.5, 0.12 * q, Math.cos(a) * 6.5, 1.1, 0.26 * q, 0.28, i % 2 == 0 ? 0xFFE07A : 0xFFB01C, 0, a, 0);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * TAU / 8, q = s.show(0.3 + i * 0.06, 0.5), sin = Math.sin(a), cos = Math.cos(a), x = sin * 6.5, z = cos * 6.5;
            g.anchor(x, z);
            g.box(Kind.STONE, x, 0.4 * q, z, 1.1, 0.8 * q, 1.1, 0x8C8A84, 0, a, 0);
            g.box(Kind.STONE, x, 1.75 * q, z, 0.7, 1.9 * q, 0.7, 0xB4B0A6, 0, a, 0);
            g.box(Kind.SMOOTH, x, 2.8 * q, z, 0.95, 0.24 * q, 0.95, 0xE8B030, 0, a, 0);
            g.box(Kind.GLOW, x, 3.1 * q, z, 0.4 * q, 0.4 * q, 0.4 * q, 0xFFE07A, 0, a + 0.78, 0);
            for (int j = 0; j < 4; j++) {
                double f = 0.04 * Math.sin(t * 5 + i + j) * j;
                g.box(Kind.SMOOTH, x - sin * (0.42 + f), (2.5 - j * 0.4) * q, z - cos * (0.42 + f), 0.56, 0.42 * q, 0.09, j == 1 ? stripe : cloth, f, a, 0);
            }
        }
        g.free();
    }

    /** 폭풍의 눈. 먹구름은 장면이 따로 그리므로 둘레의 바람 벽만 세운다. */
    private static void storm(Solid g, Span s) {
        double far = g.radius, k = s.show(0, 0.8), t = s.age();
        g.glow(0xFFF0A0, far * 1.2, 0.3 * k);
        border(g, far, k, 1, 0xE8B020, 0xE8B020);
        for (int j = 0; j < 3; j++) {
            double r = far * (0.94 - j * 0.12);
            g.orbit(Kind.SMOOTH, r, count(r, 1.4), 0.4 + j * 0.5, new int[]{0x626A7A, 0x48505F, 0x8A93A4}, t * (1.6 - j * 0.3), 0.24 * k, 0.42, 0.55, 0);
        }
        int flash = (int) (t * 9);
        for (int i = 0; i < 4; i++) {
            double a = dice(flash + i * 5) * TAU, b = a + 0.9, y = 0.5 + dice(flash + i);
            g.bar(Kind.GLOW, Math.sin(a) * far * 0.95, y, Math.cos(a) * far * 0.95, Math.sin(b) * far * 0.95, y + 0.5, Math.cos(b) * far * 0.95, 0.1 * k, 0.1 * k, 0xFFFFFF);
        }
    }

    /** 휘두를 자리에 칼날처럼 선 붉은 조각들. 꼭짓점이 뒤쪽 끝이다. */
    private static void slash(Solid g, Span s) {
        double w = s.fill(), far = g.radius * 2, k = s.show(0, 0.2), back = g.radius;
        for (int row = 0; row < 3; row++) {
            double r = far * (0.42 + row * 0.28);
            int n = Math.max(4, (int) Math.round(r * 1.7 / 0.5));
            for (int i = 0; i < n; i++) {
                double part = (i + 0.5) / n, a = (part - 0.5) * 1.7;
                boolean on = part < w * 1.05;
                g.box(Kind.GLOW, Math.sin(a) * r, 0.14 * k, back - Math.cos(a) * r, r * 1.7 / n * 0.8, (on ? 0.5 : 0.24) * k, 0.2, on ? row == 2 ? 0xFFC4B8 : 0xFF5A48 : 0x8A2028, -0.5, -a, 0);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= 4; i++) {
                double r = far * i / 4.3;
                g.box(Kind.GLOW, Math.sin(side * 0.88) * r, 0.12 * k, back - Math.cos(0.88) * r, 0.2, 0.3 * k, far / 5, 0xE2263A, 0, -side * 0.88, 0);
            }
        }
    }

    /** 바람과 번개가 휩쓸 부채꼴 */
    private static void gale(Solid g, Span s) {
        double far = g.radius * 2, back = g.radius, k = s.show(0, 0.3), t = s.age(), half = 0.5;
        g.glow(0xFFE45C, g.radius, 0.3 * k);
        for (int side = -1; side <= 1; side += 2) {
            int n = Math.max(4, (int) (far / 1.1));
            for (int i = 1; i <= n; i++) {
                double r = far * i / n, a = side * half;
                g.box(Kind.GLOW, Math.sin(a) * r, 0.2 * k, back - Math.cos(a) * r, 0.34, 0.5 * k, 0.8, i / (double) n < s.fill() ? 0xFFF27A : 0xB8841C, 0, -a, 0);
            }
        }
        for (int i = 0; i < 6; i++) {
            double r = (t * 7 + i * far / 6) % far, f = Math.sin(r / far * Math.PI) * k;
            int n = 3 + (int) r;
            for (int j = 0; j <= n; j++) {
                double a = ((double) j / n - 0.5) * half * 1.8;
                g.box(j % 3 == 0 ? Kind.GLOW : Kind.SMOOTH, Math.sin(a) * r, 0.5 + 0.3 * Math.sin(j * 2 + t * 6), back - Math.cos(a) * r, r * half * 1.5 / n, 0.26 * f, 0.4 * f, j % 3 == 0 ? 0xFFF27A : 0x8A93A4, 0, -a, 0);
            }
        }
    }

    /** 갈라진 그림 위로 비스듬히 들린 땅판과 돌 */
    private static void crack(Solid g, Span s) {
        double far = g.radius, k = Math.min(1.05, spring(s.age() / 0.18)) * s.gone(0.8);
        int n = Math.max(5, count(far, 1.5));
        for (int i = 0; i < n; i++) {
            double a = (i + 0.6 * dice(i + 3)) * TAU / n, r = far * (0.55 + 0.3 * dice(i * 3)), size = Math.min(1.1, 0.35 + far * 0.2) * (0.7 + 0.5 * dice(i * 5)), lift = size * 0.32 * k;
            g.box(i % 3 == 2 ? Kind.DIRT : Kind.TURF, Math.sin(a) * r, lift - size * 0.4, Math.cos(a) * r, size, size * 0.8, size * 0.9, 0xF0F0F0, (0.35 + 0.3 * dice(i)) * k, a, (dice(i * 7) - 0.5) * 0.4 * k);
        }
        for (int i = 0; i < n / 2; i++) {
            double a = i * TAU / (n / 2.0) + 0.5, r = far * (0.35 + 0.5 * dice(i * 11)), size = Math.min(0.7, 0.2 + far * 0.1) * k;
            g.box(Kind.STONE, Math.sin(a) * r, size * 0.2, Math.cos(a) * r, size, size, size * 0.8, i % 2 == 0 ? 0x8D9290 : 0x767B7A, 0.5, a, 0.3);
        }
    }

    /** 말뚝 두 줄 사이로 화살이 달려 나간다. */
    private static void charge(Solid g, Span s, double half, double length, double shown, int[] arrows, int post) {
        double k = s.gone(0.4), t = s.age(), w = s.fill();
        int n = (int) Math.min(26, Math.max(2, length / 1.9));
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i <= n; i++) {
                double z = -length * i / n, x = side * half, q = spring((shown + z) * 0.8 + 0.4) * k;
                if (q < 0.02) continue;
                boolean on = i <= w * n;
                g.anchor(x, z);
                g.box(Kind.SMOOTH, x, 0.36 * q, z, 0.3, 0.76 * q, 0.3, post, 0, 0.78, 0);
                g.box(Kind.GLOW, x, 0.86 * q, z, 0.4 * q, 0.4 * q, 0.4 * q, on ? arrows[1] : arrows[3], 0, 0.78, 0);
                g.free();
                if (i < n) g.box(Kind.GLOW, x, 0.08, z - length / n / 2, 0.18, 0.16 * q, length / n * 0.72 * q, arrows[2]);
            }
        }
        int rows = (int) Math.min(9, Math.max(2, length / 2.6)), wide = (int) Math.min(9, Math.max(2, half / 0.42));
        double step = half * 0.78 / wide;
        for (int j = 0; j < rows; j++) {
            double p = (t * 0.8 + (double) j / rows) % 1, z = -length * p, f = Math.min(1, Math.sin(p * Math.PI) * 2.5) * k * (z > -shown ? 1 : 0);
            for (int i = 0; i <= wide; i++) {
                for (int side = -1; side <= (i == 0 ? -1 : 1); side += 2) {
                    double high = (0.2 + 0.2 * (1 - (double) i / wide)) * f;
                    g.box(Kind.GLOW, side * i * step, high * 0.5, z + i * Math.min(step, 0.4), step * 0.98, high, 0.44 * f, arrows[i * 3 / wide]);
                }
            }
        }
    }
}
