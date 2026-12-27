package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.fx.Sculptor.Liquid;
import levelzombies.client.fx.Sculptor.Point;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.client.fx.Sculptor.FLAT;
import static levelzombies.client.fx.Sculptor.O;
import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.bump;
import static levelzombies.client.fx.Sculptor.ease;
import static levelzombies.client.fx.Sculptor.jag;
import static levelzombies.client.fx.Sculptor.lin;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.pop;
import static levelzombies.client.fx.Sculptor.wrap;
import static levelzombies.client.fx.Statue.at;
import static levelzombies.client.fx.Statue.disc;
import static levelzombies.client.fx.Statue.down;
import static levelzombies.client.fx.Statue.road;
import static levelzombies.client.fx.Statue.thud;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.clamp;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 거대 뱀, 망자의 군주, 여명의 신이 쓰는 스킬 바닥의 입체 도안 */
final class BossFigures {
    /** 해가 떨어진 뒤 땅에 박혀 있는 초. 이동안은 보이기만 하고 피해는 떨어질 때 한 번 준다. */
    static final double BURIED = 3.2;

    private BossFigures() {
    }

    static void register() {
        disc("sun", 90, 0.4, 1.8, BossFigures::sun);
        disc("little_sun", 30, 0.4, 2, BossFigures::littleSun);
        disc("toll", 108, 0.6, 1.4, BossFigures::toll);
        disc("mark_venom_rim", 40, 0.3, 1.5, BossFigures::splash);
        disc("mark_stone_rim", 40, 0.35, 1.5, BossFigures::cracks);
        disc("mark_shade_rim", 60, 0.35, 1.5, BossFigures::shade);
        for (String kind : new String[]{"venom", "stone", "shade"}) {
            // 차오르는 정도는 둘레의 도안이 함께 보여 준다.
            disc("mark_" + kind + "_fill", 40, 1, 1, (g, t) -> {
            });
        }
        road("lane_dawn", 30, 0.4, 2, BossFigures::glassRoad);
        road("lane_gaze", 22, 0.25, 1.3, BossFigures::burrow);
    }

    // ---- 여명의 해와 작은 해 ----

    /** 네모난 해의 그늘. 내려올수록 짙고 또렷하다. */
    private static void fallingShade(Statue g, double radius, double alpha) {
        g.shadow(at(0, 0.5, 0), radius * 2.5, alpha * 0.6);
        g.shadow(at(0, 0.6, 0), radius * 1.7, alpha * 0.85);
    }

    /** 닿기 전에는 그림자만 지고, 닿은 뒤에는 박혀서 둘레를 태운다. */
    private static void sun(Statue g, double t) {
        double hit = g.life - BURIED, u = t - hit, f = clamp(t / hit), cool = ramp(BURIED - 1.3, BURIED - 0.6, u), out = ramp(BURIED - 0.7, BURIED, u), size = 2.1, up = pop(0, 0.4, t);
        double high = u < 0 ? mix(210, 50, Math.pow(f, 2.4)) : mix(50, 20, ease(0, 0.1, u)) - 75 * out, beat = u > 0.4 ? Math.pow(Math.max(0, Math.sin((u - 0.4) * CIRCLE / 1.15)), 4) * (1 - cool) : 0;
        g.put("mcsun", at(0, high, 0), u < 0 ? 0.1 * Math.sin(t) : 0.2, u < 0 ? 0.4 + t * 0.15 : 0.85, u < 0 ? 0 : 0.13, size * up * (1 + 0.035 * beat) * (1 - 0.12 * cool));
        g.glow(at(0, high, 0), 260 * up, 0xFFB030, (0.5 + 0.3 * beat) * (1 - 0.8 * cool));
        for (int i = 0; i < 8; i++) {
            double a = i * CIRCLE / 8 + 0.5 + t * 0.15;
            for (int j = 0; j < 3; j++) {
                double r = (48 + j * 13 + 4 * Math.sin(t * 5 + i) + 8 * beat) * up * (i % 2 > 0 ? 1 : 1.3);
                g.up("sunbit", around(a, r, Math.max(8, high + (u > 0 ? 14 : 0)) + 4 * Math.sin(t * 2 + i + j)), -a, (1.8 - j * 0.5) * up * (1 - cool));
            }
        }
        if (u < 0) {
            fallingShade(g, mix(34, g.far * 0.9, f), mix(0.2, 0.8, f));
            return;
        }
        double hot = ramp(0, 0.1, u) * (1 - cool);
        g.pool(300, 0xFFC040, (0.7 + 0.3 * beat) * hot);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                double e = u - 0.04 - m * 0.04, shown = pop(0, 0.25, e) * (1 - ramp(BURIED - 0.7, BURIED, u));
                if (m < 2 || Math.hypot(x, z) * 14 > g.far || shown < 0.02) continue;
                boolean dark = (x + z) % 2 == 0;
                double hop = 9 * bump(0, 0.1, 0.15, 0.4, e) + 1.5 * dice(x + 3, z + 5) + 4 * beat * Math.max(0, 1 - Math.abs(m - 3 - 6 * wrap((u - 0.4) / 1.15, 1))), wide = (dark ? 0.87 : 1.14) * shown;
                g.put(dark ? "scorch" : "pane_o", g.foot(x * 14, (dark ? -4.6 : 0.6) + hop, z * 14), 0.08 * (dice(x + 20, z) - 0.5), 0, 0.08 * (dice(x, z + 20) - 0.5), wide);
            }
        }
        rim(g, 47, u, 1 - out, 3);
        fire(g, 46, 32, t, (1 - cool) * ramp(0, 0.3, u), 40);
        for (int i = 0; i < 3; i++) g.square(at(0, 2, 0), u - 0.65 - i * 1.15, g.far, 0xFFB040, 0.8);
        for (int i = 0; i < 8; i++) {
            double part = wrap(t * 0.5 + i / 8.0, 1);
            g.smoke(i, part, at(54 * Math.sin(i * 2.4), 34 + 80 * part, 54 * Math.cos(i * 2.4)), 50 + 34 * part, cool > 0.1 ? 0x786858 : 0xD8A868, 0.35 * Math.sin(part * Math.PI) * ramp(0.2, 0.8, u) * (1 - out));
        }
        g.flash(at(0, 34, 0), u, 380, 0xFFE0A0, 0.6);
        g.sparks(at(0, 18, 0), u, 60, 110, 0.7, 5);
        g.clods(O, u, 120, 50, 7);
        g.puffs(O, u, 130, 22, 0xF8E8C8, 54, 1.5);
        g.motes(O, 92, 0xFFECAA, hot, 32, t, 120, 3.6);
    }

    private static void littleSun(Statue g, double t) {
        double hit = Math.max(0.2, g.life - BURIED), u = t - hit, f = clamp(t / hit), cool = ramp(BURIED - 1.2, BURIED - 0.6, u), out = ramp(BURIED - 0.6, BURIED, u), hot = ramp(0, 0.1, u) * (1 - cool), beat = u > 0.3 ? 0.5 + 0.5 * Math.sin(u * 5) : 0;
        double turn = dice(Math.round(painterSeed(g)), 3) * 6;
        double r = 1 - lin(0.35, 1, f);
        if (u < 0) {
            fallingShade(g, mix(14, 27, f), mix(0.15, 0.8, f * f));
            if (f < 0.35) return;
        }
        Vec3 at = u < 0 ? at(-110 * r, 9 + 200 * r, -60 * r) : at(0, 9 - 40 * out + 3 * bump(0, 0.05, 0.08, 0.2, u), 0);
        g.put("mcsun", at, u < 0 ? t * 6 : 0.45, turn, u < 0 ? 0 : 0.2, (1 + 0.04 * beat) * (1 - 0.1 * cool));
        g.glow(at, 170, 0xFFB030, (0.5 + 0.2 * beat) * (1 - 0.85 * cool) * (1 - out));
        if (u < 0) {
            g.curve(List.of(at, at.add(-19, 31, -10), at.add(-38, 62, -21), at.add(-64, 104, -35)), q -> 48 * (1 - q) + 2, 0xFFA020, 0.6);
            for (int j = 0; j < 7; j++) {
                double q = (j + wrap(t * 6, 1)) / 7;
                g.put("sunbit", at.add(-62 * q + 7 * Math.sin(j * 5), 100 * q, -34 * q + 7 * Math.cos(j * 5)), t * 6 + j, j, 0, 0.8 * (1 - q));
            }
            return;
        }
        g.pool(150, 0xFFB030, (0.6 + 0.25 * beat) * hot);
        for (int j = 1; j < 9; j++) {
            double shown = pop(j * 0.02, 0.25 + j * 0.02, u) * (1 - out);
            g.put("scorch", at((j % 3 - 1) * 20, -1.4 + dice(3, j), (j / 3 - 1) * 20), 0, 0.1 * (dice(j, 3) - 0.5), 0, 1.24 * shown);
        }
        rim(g, 25, u, 1 - out, 7);
        fire(g, 23, 9, t, 0.8 * (1 - cool) * ramp(0, 0.3, u), 11);
        for (int j = 0; j < 3; j++) {
            double part = wrap(t * 0.6 + j / 3.0, 1);
            g.smoke(j, part, at(5 * Math.sin(j * 2), 22 + 44 * part, 0), 30 * (1 + part), cool > 0.1 ? 0x786858 : 0xC8A070, 0.4 * Math.sin(part * Math.PI) * (1 - out));
        }
        g.flash(at(0, 14, 0), u, 200, 0xFFE0A0, 0.4);
        g.sparks(O, u, 18, 60, 0.6, 5);
        g.clods(O, u, 56, 14, 3);
        g.puffs(O, u, 46, 8, 0xF0DCB8, 30, 1.1);
    }

    private static double painterSeed(Statue g) {
        Vec3 world = g.painter.world(O);
        return world.x * 3 + world.z * 7;
    }

    /** 박힌 자리의 가장자리 흙이 들려 기운다. */
    private static void rim(Statue g, double r, double u, double k, int seed) {
        int n = (int) Math.round(r / 5);
        for (int i = 0; i < n; i++) {
            double a = i * CIRCLE / n + 0.3 * dice(i, seed), size = (0.5 + 0.45 * dice(i, seed + 2)) * pop(0.01 * (i % 4), 0.22, u) * k * Math.min(1.3, r / 36);
            g.clay(around(a, r * (1 + 0.12 * dice(i, seed + 1)), 1 + 5 * bump(0, 0.08, 0.12, 0.4, u)), 0.55, -a, i % 2 * 0.3, size, 0xE0C8A8);
        }
    }

    private static void fire(Statue g, double r, int count, double t, double k, int seed) {
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(t * (0.7 + 0.5 * dice(i, seed)) + dice(i, seed + 1), 1);
            g.put("sunbit", around(i * 2.4, r * (0.85 + 0.35 * dice(i, seed + 2)), 2 + (26 + 44 * dice(i, seed + 3)) * part), part * 5 + i, i, part * 3, (0.25 + 0.5 * dice(i, seed + 4)) * (1 - part) * k);
        }
    }

    // ---- 여명의 길 ----

    /** 색유리 칸이 길을 따라 깔리다가 끝에 타오른다. 길의 가운데에 창이 선다. */
    private static void glassRoad(Statue g, double t) {
        double hit = Math.max(0.2, g.life - 1.4), u = t - hit, f = ease(0, hit * 0.7, t), hot = bump(-0.1, 0.05, 0.5, 1.2, u), k = g.stay(0.6);
        int columns = (int) Math.max(2, Math.round(g.far * 2 / 13.6)), rows = (int) Math.min(70, g.length / 15.5);
        double wide = g.far * 2 / columns;
        for (int row = 0; row < rows; row++) {
            double z = -(row + 0.5) * g.length / rows, on = ramp((double) row / rows * 0.85, (double) row / rows * 0.85 + 0.12, f), shown = pop(0, 1, on) * k;
            if (shown < 0.02) continue;
            Vec3 middle = g.foot(0, 1, z);
            for (int c = 0; c < columns; c++) {
                double hop = hot * 5 * Math.abs(Math.sin(t * 7 + row * 0.7 + c));
                g.put(new String[]{"pane_b", "pane_o", "pane_r"}[(row * 3 + c * 5 + row / 3) % 3], middle.add((c - (columns - 1) / 2.0) * wide, hop + 1.2 * dice(c, row), 0), 0.05 * Math.sin(t * 3 + row) * hot, 0, 0.05 * Math.cos(t * 3 + c) * hot, wide / 13.6 * 1.04 * Math.min(1, shown), 1, 1.12 * Math.min(1, shown));
                if (hot > 0.1 && (row + c) % 3 == 0) {
                    double part = wrap(t * 1.2 + dice(row, c), 1);
                    g.put("sunbit", middle.add((c - (columns - 1) / 2.0) * wide, 6 + 34 * part, 0), part * 4, c, 0, 0.3 * (1 - part) * hot);
                }
            }
            if (row % 3 == 1) g.glow(middle.add(0, 7, 0), 70, 0xFFC060, (0.1 + 0.3 * hot) * on * k);
        }
    }

    // ---- 왕의 종 ----

    private static final double[] BELLS = {0.6, 1.5, 2.4};

    /** 종이 울릴 때마다 땅의 블록이 물결치고 비석이 솟는다. */
    private static void toll(Statue g, double t) {
        double k = g.stay(0.5), far = g.far;
        boolean last = t > BELLS[2];
        int color = last ? 0xFF5A48 : 0x50D8FF;
        g.pool(far * 2.4, color, 0.4 * ease(0, 0.6, t) * k);
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                double high = 0;
                for (int i = 0; i < 3; i++) {
                    double e = (t - BELLS[i]) * 13 + 2 - m;
                    if (e > 0 && e < 2) high = Math.max(high, Math.sin(e * Math.PI / 2) * (1 + 0.35 * i) * (1 - m / 13.0));
                }
                if (m > 1 && high > 0.03) g.clay(g.foot(x * far / 9.3, -5 + 13 * high, z * far / 9.3), 0, 0, 0, 0.72, last ? 0xFFC0B0 : 0xFFFFFF);
            }
        }
        for (int i = 0; i < 3; i++) g.square(at(0, 2, 0), t - BELLS[i], far, i == 2 ? 0xFF6050 : 0x70E0FF, 0.85);
        for (int i = 0; i < 12; i++) {
            double a = i * 2.4 + 0.3, r = far * (0.5 + 0.42 * dice(i, 6)), set = BELLS[i / 4] + 0.05 + 0.02 * i, up = pop(set, set + 0.3, t);
            Vec3 foot = g.foot(Math.sin(a) * r, 0, Math.cos(a) * r);
            if (up > 0) g.put(i % 2 > 0 ? "toll_a" : "toll_b", foot.add(0, -46 * (1 - Math.min(1, up)) - 50 * (1 - k), 0), -0.1 + 0.16 * (dice(i, 1) - 0.5), a, 0.3 * (dice(i, 3) - 0.5), 0.8 + 0.3 * dice(i, 4));
            g.clods(foot, t - set, 18, 7, i);
            if (i % 3 == 0 && up > 0.5) g.burn("pflame", foot.add(12, 0, 8), t, 0.4 * k, 0x60E0FF, i);
        }
        g.motes(O, far, last ? 0xFF9080 : 0xA0ECFF, k, 30, t, 80, 3.6);
    }

    // ---- 거대 뱀 ----

    /** 떨어질 독이 번져 나온다. 다 번지면 맞는다. */
    private static void splash(Statue g, double t) {
        double f = clamp(t / Math.max(0.1, g.life - 0.05)), k = ramp(0, 0.15, t) * (0.25 + 0.75 * f), r = g.far;
        g.pool(r * 3, 0xB0F040, 0.2 + 0.4 * f);
        g.cells(Liquid.VENOM, r < 60, 56, 8, (q, v) -> {
            double a = q * CIRCLE, far = r * k * v * (0.8 + 0.2 * Math.pow(Math.abs(Math.sin(a * 2.5 + 1)), 2) + 0.1 * Math.sin(a * 7));
            return new Point(Math.sin(a) * far, (2.5 + 1.2 * Math.sin(v * 9 - t * 8)) * ramp(1, 0.84, v) + 0.4, -Math.cos(a) * far, 0.1 + 0.3 * ramp(0.85, 1, v), 0.85 + 0.2 * v, q * 2, v - t * 0.05);
        });
        for (int i = 0; i < 6; i++) {
            double part = wrap(t * 1.3 + i / 6.0, 1), size = 0.3 * Math.sin(part * Math.PI) * r / 40;
            g.put("vblob", around(i * CIRCLE / 6 + 0.4, r * 0.92, 1 + 8 * part * f), 0, i, 0, size);
        }
    }

    /** 바위가 떨어질 자리에서 금이 뻗고 돌이 떤다. */
    private static void cracks(Statue g, double t) {
        double f = clamp(t / Math.max(0.1, g.life - 0.05)), r = g.far;
        g.shadow(at(0, 0.6, 0), r * 2 * (0.5 + 0.9 * f), 0.75 * f);
        g.pool(r * 2.6, 0xD8D0B0, 0.25 * f);
        for (int j = 0; j < 8; j++) {
            double a = j * CIRCLE / 8 + 0.4 * dice(j, 1);
            for (int i = 0; i < 5; i++) {
                double up = ramp(i / 5.0, i / 5.0 + 0.2, f);
                if (up > 0) g.clay(g.foot(Math.sin(a + 0.25 * Math.sin(i * 2 + j)) * r * (0.24 + i * 0.18), 0.4 + 1.2 * Math.sin(t * 30 + i) * f, -Math.cos(a + 0.25 * Math.sin(i * 2 + j)) * r * (0.24 + i * 0.18)), 0.35 * (dice(i, j) - 0.5), a, 0.5 * (dice(j, i) - 0.5), (0.46 - i * 0.04) * up * r / 40, 0xB0ACA4);
            }
        }
        for (int i = 0; i < 9; i++) g.put(i % 2 > 0 ? "rock_a" : "rock_b", around(i * CIRCLE / 9, r, 1.5 * Math.abs(Math.sin(t * 24 + i)) * f), 0, i, 0, 0.22 * ramp(0, 0.3, t) * r / 40);
    }

    /** 땅 밑을 도는 뱀의 그림자. 다 이어지면 솟구친다. */
    private static void shade(Statue g, double t) {
        double f = clamp(t / Math.max(0.1, g.life - 0.05)), r = g.far, lit = ease(0, 1, f);
        g.pool(r * 2.6, 0x8050E0, 0.2 + 0.35 * f);
        for (int i = 0; i < 64; i++) {
            double q = i / 63.0;
            if (q > lit) break;
            double a = q * CIRCLE * 1.9 - t * 1.6, far = r * (1 - 0.42 * q), wide = (q > 0.94 ? 1.1 : 0.45 + 0.4 * Math.sin(Math.min(1, q * 1.1) * Math.PI)) * r / 60;
            g.slab(around(a, far, 1.6 + 1.5 * Math.sin(q * 9 + t * 4)), 0, -a, 0, 12.5 * r / 60, 3 + 3 * wide, 11 * wide, i % 4 < 2 ? 0x1C0F34 : 0x2C1850);
            if (i % 9 == 0) g.glow(around(a, far, 6), 30, 0x9060F0, 0.4);
        }
        for (int i = 0; i < 12; i++) g.clay(around(i * CIRCLE / 12, r, 0.5 + 1.5 * Math.abs(Math.sin(t * 26 + i)) * f), 0.3 * (dice(i, 1) - 0.5), i, 0.3 * (dice(i, 2) - 0.5), (0.3 + 0.2 * dice(i, 3)) * ramp(0, 0.3, t), 0xB0A8B8);
    }

    /** 흙이 불룩하게 밀려가고 끝에서 뱀이 솟아 문다. */
    private static void burrow(Statue g, double t) {
        double hit = Math.max(0.3, g.life - 0.4), f = clamp(t / hit), u = t - hit, k = g.stay(0.35), half = g.far;
        int count = (int) Math.max(4, Math.min(30, g.length / 7));
        for (int i = 0; i < count; i++) {
            double v = i / (double) count, e = (f - v) * 1.7, high = pop(0, 0.18, e) * (0.45 + 0.55 * (1 - ramp(0.2, 0.7, e))) * k, z = -v * g.length, x = 0.4 * half * Math.sin(z * 0.06);
            if (high < 0.03) continue;
            Vec3 foot = g.foot(x, 0, z);
            for (int s = -1; s <= 1; s++) g.clay(foot.add(s * 9 * (0.6 + 0.4 * high), (s == 0 ? 4.5 : 1) * high, 3 * dice(i, s + 2)), 0.25 * (dice(i, 1) - 0.5), dice(i, s + 4) - 0.5, -s * 0.75 * high, 0.62 * (0.5 + 0.5 * Math.min(1, high)), 0.4, 0.6, s == 0 ? 0xC8B8A8 : 0xFFFFFF);
            if (e > 0 && e < 0.12) g.clods(foot, 0.1 + e, 22, 4, i);
        }
        Vec3 end = at(0.4 * half * Math.sin(-g.length * 0.06), 0, -g.length);
        g.pool(at(0.4 * half * Math.sin(-g.length * f * 0.06), 1, -g.length * f), 80, 0x90E050, 0.5 * k);
        g.puffs(at(end.x, 0, -g.length * f), 0.2, 12, u < 0 ? 5 : 0, 0xC0A888, 20, 0.7);
        if (u < -0.12) return;
        double up = ease(-0.12, 0.15, u) * k;
        for (int i = 0; i < 9; i++) {
            Vec3 a = neck(end, i / 9.0, up, t), way = neck(end, (i + 1) / 9.0, up, t).subtract(a);
            if (a.y > -12) g.put("gsnake_seg", a, Math.atan2(way.y, -way.z), 0, 0, 0.5 - 0.02 * i, 0.5 - 0.02 * i, 0.5);
        }
        g.play("gsnake_head", "bite", bump(-0.1, 0.05, 0.12, 0.25, u), neck(end, 1, up, t), -0.1, 0, 0, 0.52);
        g.clods(end, u + 0.1, 44, 18, 5);
        g.shards(end.add(0, 20, 0), u, 16, 50, 0xB0FF70, 2.6, 3, 0.8);
    }

    private static Vec3 neck(Vec3 end, double q, double up, double t) {
        return end.add(6 * Math.sin(q * 4 + t * 3) * q, mix(-30, 44, q) * up - 30 * (1 - up), 14 - 26 * q * q);
    }
}
