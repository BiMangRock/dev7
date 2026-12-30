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

/** 신화 무기와 유물의 스킬 바닥에 서는 입체 도안 */
final class MythFigures {
    private MythFigures() {
    }

    static void register() {
        disc("circle_judge", 96, 0.6, 1.8, MythFigures::judge);
        disc("circle_snake", 46, 0.6, 1.2, MythFigures::serpent);
        // 나무 한 그루가 봄꽃 들판의 처음부터 끝까지 서 있다. 심는 문양은 나무가 대신한다.
        disc("meadow", 96, 0.7, 1.6, MythFigures::blossom);
        disc("circle_spring", 40, 0.5, 1.5, MythFigures::sprout);
        disc("circle_forge", 72, 0.6, 1, MythFigures::forge);
        disc("circle_pan", 58, 0.6, 1.2, MythFigures::pan);
        disc("cone_gaze", 88, 0.3, 1.6, MythFigures::gaze);
        disc("circle_gaze", 30, 0.6, 1.2, (g, t) -> {
            double k = ramp(0, 0.3, t) * g.stay(0.4);
            g.pool(90, 0xB4F050, 0.45 * k);
            g.motes(O, 28, 0xC8FF80, k, 16, t, 40, 3.6);
        });
        road("lane_sun", 8, 0.55, 0.8, MythFigures::chariot);
    }

    // ---- 심판 ----

    /** 저울이 기울다가 판결의 검이 떨어진다. */
    private static void judge(Statue g, double t) {
        double hit = g.life - 0.6, u = t - hit, k = g.stay(0.5), out = 1 - k, up = pop(0.1, 0.9, t), size = 1.5, z0 = 52;
        double tip = t < 1 ? 0 : 24 * Math.sin(Math.min(t - 1, 1.2) * 6) * Math.exp(-(t - 1) * 1.1) * (u < 0 ? 1 : 0) + 22 * ramp(hit - 1, hit, t);
        g.pool(230, 0xFFD860, 0.4 * ease(0, 1, t) * k);
        g.actor("scale", pose -> {
            pose.turn("beam", 2, tip);
            pose.turn("pan_r", 2, -tip);
            pose.turn("pan_l", 2, -tip);
        }, at(0, -130 * (1 - Math.min(1, up)) - 140 * out, z0), 0, 0, 0, size, size, size);
        g.clods(at(0, 0, z0), t - 0.1, 44, 18, 1);
        double w = Math.toRadians(tip);
        if (up > 0.9) {
            for (int s = -1; s <= 1; s += 2) g.glow(at(s * 42 * size * Math.cos(w), (35 + s * 42 * Math.sin(w)) * size, z0), 70, s < 0 ? 0xFFFFFF : 0xFF5040, 0.5 * k * (s < 0 ? 1 : ramp(1, 2, t)));
        }
        double fall = lin(-0.3, 0, u), high = u < 0 ? mix(130, 0, fall * fall) : 0, hang = ease(Math.min(1.2, hit * 0.4), Math.min(1.9, hit * 0.7), t);
        Vec3 blade = at(0, 0, -46);
        if (hang > 0) g.put("judge_sword", blade.add(0, high - 8, 0), thud(u, 0.07), 0.5 + (u < 0 ? -u * 1.2 : 0), thud(u, 0.05), 2.1 * hang * k);
        g.motes(O, 80, 0xFFECA0, k * ease(0.3, 1, t), 28, t, 100, 3.6);
        if (u <= 0) return;
        g.ribbon("bloom_beam", List.of(blade, blade.add(0, 260, 0)), q -> 26 * (1 - ramp(0, 0.5, u)), 0xFFF0B0, 1 - ramp(0.1, 0.5, u), true);
        for (int i = 0; i < 22; i++) {
            int side = i % 2 * 2 - 1;
            g.clay(blade.add(side * (8 + 4.4 * i) * 0.9, 1 + 5 * bump(i * 0.015, 0.1 + i * 0.015, 0.15 + i * 0.015, 0.4 + i * 0.015, u), 6 * Math.sin(i * 1.9)), 0.4 * Math.sin(i), i, 0.5 * side, (0.7 - i * 0.02) * k * ramp(i * 0.01, 0.05 + i * 0.01, u), 0xD8C8A8);
        }
        g.clods(blade, u, 70, 26, 20);
        g.puffs(blade, u, 60, 12, 0xF0E4C8, 36, 1.1);
        g.flash(blade.add(0, 14, 0), u, 240, 0xFFE080, 0.45);
    }

    // ---- 하데스의 문 ----

    /** 솟은 문이 open초에 열리고 close초에 닫힌다. */
    static Effect gate(double back, double open, double close) {
        return Statue.of(0.9, close + 1.4, 1, (g, age) -> {
            double t = age + 0.9, up = ease(1, 2.4, t), out = ramp(close + 0.3, close + 1.2, t), k = 1 - out, y = -118 * (1 - up) - 122 * out, wide = ease(open, open + 0.8, t) * (1 - ease(close - 0.3, close + 0.2, t)), shake = 0.02 * Math.sin(t * 40) * (t < 2.4 ? 1 : 0);
            Vec3 foot = at(0, 0, back);
            g.pool(foot, 230, 0x30E0C0, (0.2 + 0.3 * wide) * up * k);
            g.actor("hell_gate", pose -> {
                pose.turn("door_r", 1, 105 * wide);
                pose.turn("door_l", 1, -105 * wide);
            }, foot.add(0, y, 0), 0, 0, shake, 1, 1, 1);
            for (int i = 0; i < 3; i++) g.clods(foot, t - 1 - i * 0.45, 48, 22, 2 + i);
            g.puffs(foot, t - 1.1, 60, 14, 0x90A8A4, 34, 1.4);
            if (wide > 0.02) {
                g.upright(Liquid.ABYSS, back + 8, 40, 12, (u, v) -> {
                    double a = u * CIRCLE, r = v * 27, sy = -Math.cos(a) * r * 1.55, h = Math.pow(0.5 + 0.5 * Math.sin(a * 3 + v * 9 - t * 4), 2);
                    return new Point(Math.sin(a) * r, Math.max(1, 42 + sy) + y, back + 1 + 6 * (1 - v) * (1 - v) - 1.5 * h, wide * (0.12 + 0.5 * h * (1 - v * 0.4) + 0.3 * (1 - v)), 0.7 + 0.6 * h, u * 3, v * 1.5 + t * 0.3);
                });
                g.glow(foot.add(0, 44 + y, -4), 120, 0x50FFE0, 0.55 * wide);
            }
            for (int i = 0; i < 6; i++) {
                int side = i % 2 * 2 - 1;
                double shown = pop(1.2 + i * 0.12, 1.7 + i * 0.12, t) * k;
                g.burn("gflame", g.foot(side * (34 + i / 2 * 12), 0, back - 14 - i / 2 * 18), t, 0.5 * shown * (0.4 + wide), 0x40FFD8, i);
            }
            for (int i = 0; i < 12; i++) {
                double part = wrap(t * 0.4 + dice(i, 1), 1);
                g.play("soul", "swim", wrap(t * 1.3 + i * 0.3, 1), foot.add(Math.sin(i * 2.4) * 60 * part, 20 + 70 * part, -60 * part * dice(i, 2)), 0.2, i, 0, 0.36 * Math.sin(part * Math.PI) * wide);
            }
            g.motes(foot.add(0, 0, -20), 60, 0x80FFE8, wide, 30, t, 80, 3.6);
            g.square(foot, t - open, 92, 0x60FFE0, 1);
        });
    }

    // ---- 뱀의 덤불 ----

    /** 뒤에서 솟아 노려보다가 끝에 앞을 덮치는 큰 뱀. 시각은 덮치는 때를 기준으로 잰다. */
    private static void serpent(Statue g, double t) {
        double hit = Math.max(0.6, g.life - 0.7), u = t - hit, k = g.stay(0.45), up = ease(0.05, Math.min(1, hit * 0.6), t), rear = ramp(-0.45, -0.12, u), bite = ramp(-0.1, 0, u) * (1 - ramp(0.25, 0.6, u));
        boolean strikes = g.life > 1.6 && g.far > 26;
        if (!strikes) rear = bite = 0;
        double high = mix(mix(-30, 74, up), 80, rear), sway = 7 * Math.sin(t * 2.1) * (1 - rear);
        Vec3 neck = mix(at(sway, high, 14 + 14 * rear), at(0, 24, -26), bite).add(0, -100 * (1 - k), 0), hole = at(0, 0, 40);
        double tilt = mix(mix(-0.1 + 0.1 * Math.sin(t * 3), 0.2, rear), -0.4, bite), jaw = strikes ? Math.max(0.12, Math.max(rear, bite)) * (1 - 0.7 * ramp(0, 0.08, u)) : 0.12 + 0.12 * Math.max(0, Math.sin(t * 17));
        g.pool(130, 0x60E060, 0.35 * up * k);
        Vec3 from = hole.add(0, -34, 0), over = at(neck.x * -0.6, 40 + 0.35 * Math.max(0, neck.y), 62), near = neck.add(0, -8 * Math.sin(-tilt), 44);
        for (int i = 0; i <= 26; i++) {
            double q = i / 26.0;
            Vec3 at = curve(from, over, near, neck, q), way = curve(from, over, near, neck, Math.min(1, q + 0.01)).subtract(curve(from, over, near, neck, Math.max(0, q - 0.01)));
            double wide = 0.86 - 0.2 * q + 0.03 * Math.sin(q * 9 - t * 5);
            if (at.y > -18) g.put("gsnake_seg", at, Math.atan2(way.y, -way.z), Math.max(-0.5, Math.min(0.5, -way.x / Math.max(0.01, way.length()) * 0.8)), 0, wide, wide, 0.9);
        }
        if (neck.y > -26) g.play("gsnake_head", "bite", clamp(jaw), neck, tilt, -sway * 0.02, 0, 0.8);
        for (int i = 0; i < 18; i++) {
            double a = i * CIRCLE / 18;
            g.clay(hole.add(around(a, 18 + 6 * dice(i, 1), 1.5)), 0.35 * Math.cos(a), i, 0.35 * Math.sin(a), (0.45 + 0.3 * dice(i, 5)) * pop(0.02 + 0.1 * dice(i, 2), 0.35 + 0.1 * dice(i, 2), t) * k, 0xFFFFFF);
        }
        g.clods(hole, t - 0.05, 44, 24, 1);
        g.puffs(hole, t - 0.05, 44, 8, 0xC8C0A0, 28, 1.1);
        for (int i = 0; i < 10; i++) {
            double a = 0.6 + i * 0.51, r = 38 + 10 * dice(i, 8);
            g.put(i % 3 > 0 ? "grass_t" : "fern_g", g.foot(Math.sin(a) * r, 0, -Math.cos(a) * r), 0.06 * Math.sin(t * 2 + i), i, 0.06 * Math.sin(t * 1.7 + i), (0.6 + 0.4 * dice(i, 9)) * pop(0.1, 0.5, t) * k);
        }
        if (strikes) {
            Vec3 mouth = at(0, 10, -52);
            g.flash(mouth, u, 130, 0xB0FF70, 0.3);
            g.shards(mouth, u, 20, 50, 0xB0FF70, 2.6, 3, 0.8);
            g.clods(at(0, 0, -52), u, 40, 16, 3);
        }
        g.motes(O, 46, 0xA0FF90, k, 18, t, 60, 3.6);
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double q) {
        double s = 1 - q;
        return a.scale(s * s * s).add(b.scale(3 * s * s * q)).add(c.scale(3 * s * q * q)).add(d.scale(q * q * q));
    }

    // ---- 봄꽃 들판과 수확 ----

    private static final double[][] CROWN = {{0, 74, 0, 1.25, 0}, {-36, 68, -2, 0.95, 1}, {36, 76, 12, 0.95, 0}, {8, 84, -30, 0.9, 1}, {-12, 86, 24, 0.92, 0}, {-20, 84, -16, 0.8, 0}, {22, 90, -8, 0.85, 1},
            {2, 98, 4, 0.95, 0}, {-48, 58, 10, 0.55, 0}, {50, 64, 22, 0.55, 1}, {16, 72, 30, 0.6, 1}};
    private static final int[] PINKS = {0xFF9CC4, 0xFFC4DC, 0xFFFFFF};

    private static void sprout(Statue g, double t) {
        double k = g.stay(0.6) * ramp(0, 0.5, t);
        g.pool(130, 0xFF9CC4, 0.4 * k);
        for (int i = 0; i < 30; i++) {
            double part = wrap(t * 0.6 + dice(i, 2), 1), a = i * 2.4 + part * 4;
            if (Quality.keeps(i)) g.plain("bloom_petal", (t * 9 + i) % 6, around(a, 10 + 30 * part, 4 + 40 * part), 5.5).tint(PINKS[i % 3]).turn(t * 3 + i).alpha(Math.sin(part * Math.PI) * k);
        }
    }

    /** 앞에 꽃나무가 자라고 꽃보라가 들판에 내려앉는다. */
    private static void blossom(Statue g, double t) {
        double k = g.stay(1), out = 1 - k, up = pop(0.05, 1, t), wind = ramp(1, 1.8, t) * k, sway = 0.03 * Math.sin(t * 2.2) - 0.05 * wind;
        Vec3 root = g.foot(0, 0, -62);
        double wide = 0.9 * Math.min(1, up + 0.1) * ease(0, 0.2, t);
        g.put("btree", root.add(0, -66 * out - 40 * (1 - Math.min(1, up)), 0), 0, 0.3, sway, wide, up * ease(0, 0.2, t), wide);
        g.clods(root, t - 0.05, 34, 22, 2);
        for (int i = 0; i < 8; i++) g.clay(root.add(around(i * CIRCLE / 8, 17, 1 - 8 * out)), 0.5, -i * CIRCLE / 8, 0.2 * Math.sin(i), 0.5 * Math.min(1, up) * k, 0xFFFFFF);
        double cos = Math.cos(0.3), sin = Math.sin(0.3);
        for (int i = 0; i < CROWN.length; i++) {
            double[] c = CROWN[i];
            g.put(c[4] > 0 ? "blos_b" : "blos_a", root.add(c[0] * cos + c[2] * sin - c[1] * sway + 1.5 * Math.sin(t * 2 + i) * wind, c[1] * Math.min(1, up) - 60 * out, c[2] * cos - c[0] * sin),
                    0.04 * Math.sin(t * 2.2 + i), i * 1.3, sway + 0.04 * Math.sin(t * 1.9 + i), c[3] * pop(0.6 + i * 0.07, 1.2 + i * 0.07, t) * k);
        }
        double r = g.far;
        for (int i = 0; i < 90; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(t * (0.26 + 0.12 * dice(i, 1)) + dice(i, 2), 1);
            Vec3 at = root.add(90 * (dice(i, 3) - 0.5) + (dice(i, 6) - 0.5) * 1.6 * r * part, 88 * (1 - part) * (0.7 + 0.4 * dice(i, 5)) + 3, 60 * (dice(i, 4) - 0.5) + (62 + 0.7 * r) * part * dice(i, 7) + 9 * Math.sin(part * 9 + i));
            g.plain("bloom_petal", (t * 9 + i) % 6, at, 6.5).tint(PINKS[i % 3]).turn(t * 3 + i).alpha(Math.min(1, 4 * Math.sin(part * Math.PI)) * k * ramp(0.8, 1.6, t));
        }
        for (int i = 0; i < 80; i++) {
            double from = 1.3 + 2.6 * dice(i, 9), shown = ramp(from, from + 0.3, t) * k;
            Vec3 at = g.foot(1.9 * r * (dice(i, 16) - 0.5), 0.7, 1.9 * r * (dice(i, 17) - 0.5));
            if (at.x * at.x + at.z * at.z < r * r) g.slab(at, 0, i, 0, 3.4 * shown, 0.7, 2.6 * shown, new int[]{0xFF9CC4, 0xFFC4DC, 0xFFE4EE}[i % 3]);
        }
        for (int i = 0; i < 5 && wind > 0.1; i++) {
            double part = wrap(t * 0.5 + i / 5.0, 1);
            List<Vec3> trail = new ArrayList<>();
            for (int j = 0; j < 5; j++) trail.add(at(-0.8 * r + 1.6 * r * part + j * 12, 30 + i * 12 + 6 * Math.sin(j + t * 3 + i), -50 + i * 22));
            g.curve(trail, q -> 4 * Math.sin(q * Math.PI), 0xFFE4F0, 0.5 * Math.sin(part * Math.PI) * wind);
        }
    }

    private static final double[][] BALES = {{-52, -30, 0.1, 0}, {-34, -30, 0.15, 0}, {-43, -30, 0.12, 1}, {48, 26, -0.2, 0}, {-50, 34, 0.3, 0}, {42, -40, 1.2, 0}};

    /** 둘레에 밀밭이 자라고, 거두면 커다란 낫이 한 바퀴 돌며 벤다. cut은 베기 시작하는 때(음수면 베지 않는다) */
    static Effect harvest(double reach, double plant, double cut) {
        double size = Math.max(0.6, Math.min(1.8, reach / 100)), to = cut < 0 ? plant + 4.6 : cut + 3;
        return Statue.of(0.2, to, size, (g, age) -> {
            double t = age + 0.2 - plant, k = g.stay(0.9), turn = 0.7, c0 = cut - plant, u = cut < 0 ? -9 : t - c0, swept = clamp(u / turn);
            double r = Math.min(100, reach / size) - 6;
            for (int c = -5; c <= 5; c++) {
                for (int d = -5; d <= 5; d++) {
                    double x = c * 18, z = d * 18, far = Math.hypot(x, z), up = pop(far * 0.004, far * 0.004 + 0.35, t) * k;
                    if (far > r || up < 0.02) continue;
                    g.put("farm", g.foot(x, 0.2 - 8 * (1 - Math.min(1, up)), z), 0, 0, 0, 1.13, 0.7 * Math.min(1, up), 1.13);
                }
            }
            int stalks = 190;
            for (int i = 0; i < stalks; i++) {
                if (i % 2 > 0 && !Quality.keeps(i)) continue;
                double a = i * 2.39996, far = 20 + (r - 22) * Math.sqrt((i + 0.5) / stalks), from = far * 0.005 + 0.2 * dice(i, 1), up = pop(from, from + 0.6, t) * k, e = u - turn * wrap(a, CIRCLE) / CIRCLE;
                if (up < 0.02) continue;
                Vec3 foot = g.foot(Math.sin(a) * far, 2, -Math.cos(a) * far);
                double gust = 0.09 * Math.sin(t * 2.4 + foot.x * 0.05 + foot.z * 0.02) - 0.25 * bump(-0.25, -0.05, 0, 0.05, e);
                if (e < 0) {
                    g.put("wheat", foot, 0.03 * Math.sin(t * 2 + foot.z * 0.06), i * 2.4, gust, 0.7 * up, (0.66 + 0.12 * dice(i, 2)) * up, 0.7 * up);
                    continue;
                }
                g.slab(foot.add(0, 1, 0), 0, i, 0, 1.6 * up, 5 * up, 1.6 * up, i % 2 > 0 ? 0xD8A838 : 0xB88420);
                if (e < 0.85 && i % 3 == 0) g.put("wheat", foot.add(Math.cos(a) * 60 * e, 4 + 150 * e * (0.85 - e) * (0.6 + 0.6 * dice(i, 5)), Math.sin(a) * 60 * e), e * 3, i, -4.5 * e, 0.6 * (1 - ramp(0.6, 0.85, e)));
            }
            Vec3 stick = g.foot(r * 0.45, 2 - 60 * (1 - pop(0.4, 1.1, t)) - 70 * (1 - k), -r * 0.55);
            g.put("scare", stick, 0, Math.PI, 0.04 * Math.sin(t * 2) + 0.2 * bump(0, 0.1, 0.2, 0.9, u - 0.1) * Math.sin(t * 24), 1.25);
            for (int i = 0; i < 4; i++) {
                double e = u - i * 0.12, a = 0.9 + i * 1.6, up = pop(0.8 + i * 0.08, 1.1 + i * 0.08, t) * k;
                if (cut < 0) e = t - 2.8 - i * 0.1;
                if (e < 0) g.play("crow", "flap", 0, g.foot(Math.sin(a) * r * 0.8, 14 + 40 * (1 - ramp(0.8, 1.3, t)), -Math.cos(a) * r * 0.8), 0, a, 0, 1.1 * up);
                else if (e < 2.4) g.play("crow", "flap", wrap(e * 5 + i * 0.3, 1), around(a, r * 0.8 + 70 * e, 14 + 58 * e), 0.35, -a, 0, 1.1 * (1 - ramp(1.8, 2.4, e)));
            }
            for (int i = 0; i < 30; i++) {
                double part = wrap(t * 0.4 + dice(i, 3), 1);
                if (Quality.keepsHaze(i)) g.plain("bloom_mote", i % 4, around(i * 2.4, r * Math.sqrt(dice(i, 2)), 14 + 50 * part), 5).tint(0xFFE48C).alpha(0.8 * Math.sin(part * Math.PI) * k * ramp(0.5, 1, t));
            }
            if (cut < 0) return;
            double shown = pop(-0.9, -0.4, u) * (1 - ramp(1, 1.4, u)), yaw = -swept * CIRCLE - 0.3 * ease(-0.7, -0.1, u) * (u < 0 ? -1 : 0);
            if (shown > 0.02) {
                g.put("gscythe", around(-yaw + Math.PI / 2, 21 * shown, 26 + 10 * (1 - ramp(-0.3, 0, u))), FLAT, yaw, 0, -shown, shown, 1.3 * shown);
                for (int j = 0; j < 3 && u > 0 && u < turn + 0.25; j++) {
                    List<Vec3> trail = new ArrayList<>();
                    for (int i = 0; i < 10; i++) trail.add(around(swept * CIRCLE - 1.1 * Math.min(1, swept * 4) * i / 9, new double[]{r * 0.95, r * 0.75, r * 0.58}[j], 14));
                    double wide = new double[]{36, 22, 13}[j];
                    g.curve(trail, q -> wide * (1 - q) + 1, new int[]{0xFFE080, 0xFFF4C0, 0xFFD050}[j], 0.75 * (1 - ramp(turn, turn + 0.25, u)));
                }
            }
            for (int i = 0; i < BALES.length; i++) {
                double[] b = BALES[i];
                double e = u - turn - 0.2 - i * 0.1, high = b[3] > 0 ? 18.5 : 0;
                if (e < 0) continue;
                Vec3 foot = g.foot(b[0], 2, b[1]);
                g.up("haybale", foot.add(0, high + 50 * Math.pow(1 - lin(0, 0.25, e), 2) + 3 * bump(0.25, 0.3, 0.32, 0.42, e), 0), b[2], 1.1 * pop(0, 0.2, e) * k);
                if (high == 0) g.puffs(foot, e - 0.25, 20, 4, 0xF0DC90, 16, 0.6);
            }
        });
    }

    // ---- 포도주 ----

    /** 시렁 앞에서 술통이 넘어져 포도주가 쏟아진다. 마시는 사람이 움직여도 그 자리에 남는다. */
    static Statue wine(double reach, double end) {
        return Statue.of(0, end + 0.8, Math.max(0.6, Math.min(1.3, reach / 100)), (g, t) -> {
            double k = g.stay(0.9), up = pop(0.05, 0.8, t), hit = 1.3, u = t - hit, sink = -104 * (1 - Math.min(1, up)) - 112 * (1 - k), tilt = ease(hit - 0.4, hit, t) - 0.12 * bump(hit - 0.6, hit - 0.45, hit - 0.43, hit - 0.33, t), flow = ease(0, 1.7, u) * k, x0 = -78;
            g.pool(230, 0xE03070, 0.35 * Math.max(flow, 0.25 * Math.min(1, up)) * k);
            g.put("pergola", at(0, sink, 62), 0, Math.PI, 0, 1.18);
            g.clods(at(-66, 0, 62), t - 0.05, 40, 12, 1);
            g.clods(at(66, 0, 62), t - 0.05, 40, 12, 2);
            for (int i = 0; i < 17; i++) g.put("gbunch", at(-68 + 136 * (i * 0.618 % 1), 85 - 9 * dice(i, 2) + sink, 88 - 42 * dice(i, 3)), 0.06 * Math.sin(t * 1.7 + i), i * 1.9, 0.07 * Math.sin(t * 1.4 + i * 2), 1.05 * (0.62 + 0.34 * dice(i, 4)) * pop(0.7 + 0.5 * dice(i, 5), 1.2 + 0.5 * dice(i, 5), t));
            g.put("cask", at(x0 + 8 * tilt, 33 * tilt + 6 * bump(0, 0.08, 0.1, 0.24, u) - 80 * (1 - k) - 70 * (1 - Math.min(1, up)), 8), 0, -0.12 * tilt, -Math.PI / 2 * tilt + (u > 0 ? 0.05 * Math.sin(u * 22) * Math.exp(-u * 5) : 0), 1.2);
            g.clods(at(x0 + 34, 0, 8), u, 44, 14, 3);
            g.puffs(at(x0 + 34, 0, 8), u, 40, 8, 0xD8C8B0, 26, 1.1);
            double c = u + 0.1, flown = Math.min(c, 0.97);
            for (int i = -1; i <= 1 && c > 0; i++) {
                boolean lies = c >= 0.97;
                double turn = lies ? 0.7 : 0.4;
                g.put("caskin", at(x0 + 62 + 100 * flown + i * 14 * Math.cos(turn), Math.max(1, 40 + 120 * flown - 170 * flown * flown), 8 + 50 * flown - i * 14 * Math.sin(turn)), lies ? 0 : c * 7, 0.7, 0, 0.9 * k, 0.9 * k, (2.6 - 0.7 * Math.abs(i)) * k);
            }
            if (flow > 0.03) {
                g.cells(Liquid.WINE, false, 32, 32, (q, v) -> {
                    double s = (q - 0.5) * 2, wide = 14 + 46 * Math.pow(v, 0.75) * flow + 6 * Math.sin(v * 8 + 1) + 5 * Math.sin(v * 17) * v + 3 * Math.sin(s * 11) * v, rip = Math.sin(v * 24 - t * 6 + 2 * s), full = 1 - Math.pow(Math.abs(s), 4), edge = Math.max(ramp(0.8, 0.95, Math.abs(s)), ramp(0.92, 0.985, v));
                    return new Point(x0 + 62 + v * (118 + 14 * Math.cos(s * 3) + 8 * Math.sin(s * 8)) * flow, (3.2 + 1.5 * rip * full + 7 * bump(0, 0.02, 0.08, 0.25, v) * k) * ramp(1, 0.86, Math.abs(s)) * ramp(1, 0.93, v) * ramp(0, 0.2, flow) + 0.4, 8 + s * wide,
                            0.06 + 0.16 * ramp(0.8, 1, rip) + 0.45 * edge * (0.5 + 0.5 * Math.sin(s * 23 + v * 31)), 0.82 + 0.16 * rip * full + 0.12 * Math.abs(s), q * 3, v * 3 - t * 0.3);
                });
            }
            double pour = ramp(0, 0.15, u) * k * ramp(0.6, 1.2, g.left);
            for (int i = 0; i < 34 && pour > 0.02; i++) {
                double part = wrap(t * 1.35 + i / 34.0, 1), a = (dice(i, 1) - 0.5) * 2, wide = 7 * pour;
                g.slab(at(x0 + 66 + 26 * part, 5 + (28 - 12 * Math.abs(a)) * (1 - part * part), 8 + a * 13 * (1 - 0.3 * part)), 0, 0, 0, wide, wide, wide, new int[]{0x8A1238, 0xB41E4C, 0xDC4870, 0x5C0A28}[i % 4]);
            }
            for (int i = 0; i < 4; i++) {
                double part = wrap(t * 0.16 + i / 4.0, 1);
                g.put("gbunch", at(mix(-10, 80, part), 7 + 1.2 * Math.sin(t * 3 + i), 8 + 44 * (dice(i, 2) - 0.5)), 1.2 + 0.1 * Math.sin(t * 2 + i), i * 2, 0.3, 0.55 * flow * Math.min(1, 6 * part) * Math.min(1, 6 * (1 - part)));
            }
            g.up("crate", at(-58, 0, -48), 0.3, 1.05 * pop(0.5, 0.95, t) * k);
            g.up("crate", at(-26, 0, -66), -0.4, 0.9 * pop(0.65, 1.1, t) * k);
            g.up("goblet", at(22, -40 * (1 - k), -66), 0.4, pop(0.8, 1.3, t));
            g.shards(at(x0 + 86, 14, 8), u, 24, 60, 0xFF6090, 3, 2, 0.8);
            g.motes(at(10, 0, 8), 80, 0xFF80A8, flow, 22, t, 70, 3.6);
        });
    }

    // ---- 모루 ----

    private static final double[] WAYS = {0.75, -0.95, 2.6};

    /** 모루에서 쇳물이 세 갈래로 갈라져 흐른다. */
    private static void forge(Statue g, double t) {
        double k = g.stay(0.9), hot = 1 - 0.6 * ramp(g.life * 0.6, g.life, t);
        g.pool(200, 0xFF7010, 0.45 * k * hot * ramp(0, 0.4, t));
        for (int n = 0; n < 3; n++) {
            double e = t - 0.15 - n * 0.4, way = WAYS[n], flow = ease(0, 0.4, e) * k, big = n == 2 ? 1.25 : 1;
            int j = n;
            if (flow < 0.03) continue;
            g.cells(Liquid.LAVA, true, 6, 26, (u, v) -> {
                double[] p = crack(way, v * flow, j);
                double wide = 12 * (1 - v * 0.75) * (u - 0.5) * big;
                return new Point(p[0] + Math.cos(way) * wide, 1.6, p[1] + Math.sin(way) * wide, 0.1 + 0.3 * hot, 0.75 + 0.3 * hot, u, v * 3 - t * 0.3);
            });
            for (int m = 0; m < 16; m++) {
                double v = m / 2 / 8.0 + 0.05, wide = (7.5 * (1 - v * 0.7) + 4) * big;
                int side = m % 2 * 2 - 1;
                if (v > flow) continue;
                double[] p = crack(way, v, j);
                g.clay(at(p[0] + Math.cos(way) * wide * side, 1.5 + 4 * bump(v * 0.3, v * 0.3 + 0.08, v * 0.3 + 0.1, v * 0.3 + 0.4, e), p[1] + Math.sin(way) * wide * side), 0.2, -way, -0.45 * side, (0.42 - 0.13 * v) * k, 0x9C948C);
            }
            g.clods(O, e, 50 * big, 14, n + 3);
            g.sparks(at(0, 20, 0), e, 18, 50, 0.24, n * 9);
        }
        for (int j = 0; j < 4; j++) {
            double r = 30 + j * 11;
            g.burn("rflame", at(-Math.sin(2.6) * r, 0, Math.cos(2.6) * r), t, (0.8 - j * 0.1) * bump(1, 1.2, 1.6, 2.4, t), 0xFF8020, j);
        }
        g.motes(O, 62, 0xFFB050, k * hot, 30, t, 80, 3.6);
    }

    private static double[] crack(double way, double v, int j) {
        double r = 18 + 52 * v * (j == 2 ? 1.15 : 1), z = 8 * (Math.abs(wrap(v * 2.5 + j * 0.3, 1) * 2 - 1) - 0.5);
        return new double[]{-Math.sin(way) * r + Math.cos(way) * z, Math.cos(way) * r + Math.sin(way) * z};
    }

    /** 커다란 망치가 뒤로 젖혀졌다가 모루를 내리친다. hits는 치는 때 */
    static Effect hammer(double hit, boolean big) {
        double size = big ? 1.15 : 0.85;
        return Statue.of(hit - 0.55, hit + 0.45, 1, (g, age) -> {
            double u = age - 0.55, lift = u < 0 ? bump(-0.55, -0.16, -0.1, 0, u) : 0.12 * Math.abs(Math.sin(u * 14)) * Math.exp(-u * 6), shown = pop(-0.55, -0.3, u) * (1 - ramp(0.25, 0.45, u)) * size;
            g.put("hammer", at(43 * size, 20, 0), mix(1.42, 0.1, lift), -Math.PI / 2, 0, shown);
            g.sparks(at(0, 26, 0), u, big ? 30 : 16, big ? 70 : 46, 0.28, big ? 4 : 1);
        });
    }

    // ---- 판의 피리 ----

    /** 앞에 선 피리 가락에 맞춰 소리 블록이 오르내린다. */
    private static void pan(Statue g, double t) {
        double k = g.stay(0.8), up = pop(0.1, 0.7, t) * k, b = 16.4, play = ramp(0.5, 1, t);
        double[] beat = {0, 2.1, 4.4, 1.2, 3.3, 5.2, 0.7};
        g.pool(200, 0x90F060, 0.25 * up);
        g.put("pipes", at(0, 14 - 70 * (1 - Math.min(1, up)) + 3 * Math.sin(t * 6) * play, -66), -0.1 + 0.05 * Math.sin(t * 3), Math.PI, 0.06 * Math.sin(t * 6), 1.2);
        g.clods(at(0, 0, -66), t - 0.1, 30, 12, 0);
        for (int c = 0; c < 7; c++) {
            for (int r = 0; r < 5; r++) {
                // 부는 사람이 선 자리는 비운다.
                if (Math.abs(c - 3) < 2 && Math.abs(r - 2) < 1) continue;
                double x = (c - 3) * b, z = (r - 2) * b - 8, set = 0.1 + 0.05 * (c + r), shown = pop(set, set + 0.35, t) * k, wave = Math.pow(Math.max(0, Math.sin(t * 5.2 - r * 0.7 + beat[c])), 2) * play, high = (3 + 20 * wave * k) * shown;
                boolean lit = wave > 0.55 && k > 0.5;
                if (shown < 0.02) continue;
                Vec3 foot = g.foot(x, high - 6 - 10 * (1 - Math.min(1, shown)), z);
                g.up(lit ? "noteblk_on" : "noteblk", foot, 0, Math.min(1, shown));
                if (high > 12) g.up("noteblk", foot.add(0, -16, 0), 0, 0.99 * Math.min(1, shown));
                if (lit) g.glow(foot.add(0, 14, 0), 40, new int[]{0x90FF60, 0xFFD050, 0x60C8FF}[(c + r) % 3], 0.4);
            }
        }
        for (int i = 0; i < 12; i++) {
            double part = wrap(t * 0.55 + dice(i, 1), 1);
            Vec3 at = at((i % 7 - 3) * b + 8 * Math.sin(part * 6 + i), 18 + 56 * part, (i % 5 - 2) * b - 8);
            g.put("note" + i % 3, at, 0, g.face(at), 0.3 * Math.sin(t * 4 + i), 0.9 * Math.sin(part * Math.PI) * k * play);
        }
    }

    // ---- 메두사의 눈길 ----

    private static void gaze(Statue g, double t) {
        double back = g.far, reach = g.far * 2, half = 0.5, k = g.stay(0.6), front = reach * 1.1 * lin(0, Math.min(1.1, g.life * 0.5), t);
        int row = 0;
        for (double r = 20; r < reach; r += 13, row++) {
            int n = Math.max(2, (int) (r * half * 2 / 13));
            for (int j = 0; j < n; j++) {
                double a = ((j + 0.5) / n - 0.5) * half * 2, seed = dice(j, row), e = (front - r) / 60, up = pop(0, 0.4, e) * k;
                if (up < 0.03) continue;
                Vec3 at = g.foot(Math.sin(a) * r, 2.4 + 3 * seed + 8 * bump(0, 0.15, 0.25, 0.5, e), back - Math.cos(a) * r);
                g.put("crustg" + (j + row) % 3, at, FLAT + 0.16 * (seed - 0.5), 0.16 * (dice(row, j) - 0.5), seed * 6, 0.52 * up, 0.52 * up, 1.1 * up);
            }
        }
        for (int i = 0; i < 18; i++) {
            double a = (dice(i, 1) - 0.5) * 0.9, r = 30 + (reach - 40) * dice(i, 2);
            if (r < front) g.put("grass_t", g.foot(Math.sin(a) * r, 3 * k, back - Math.cos(a) * r), 0.2, i, 0, (0.8 + 0.4 * dice(i, 3)) * k);
        }
        int teeth = (int) Math.max(3, reach / 19);
        for (int i = 0; i < teeth; i++) {
            for (int side = -1; side <= 1; side += 2) {
                double r = 30 + (reach - 34) * i / (teeth - 1.0), e = (front - r) / 60, up = pop(0, 0.3, e) * k, a = side * (half + 0.04);
                if (up < 0.02) continue;
                Vec3 foot = g.foot(Math.sin(a) * r, 0, back - Math.cos(a) * r);
                g.put("tooth_s", foot.add(0, -26 * (1 - Math.min(1, up)), 0), 0.12, -a, -0.25 * side, (0.45 + 0.3 * i / teeth) * Math.min(1, up * 1.4));
                g.clods(foot, e, 14, 4, i * 2 + side);
                g.glow(foot.add(0, 6, 0), 26, 0xB4F050, 0.3 * up);
            }
        }
        g.pool(reach * 0.9, 0xA4F040, 0.2 * k);
        g.motes(O, reach * 0.4, 0xC8FF80, k * ramp(0.2, 0.7, t), 26, t, 40, 3.6);
    }

    // ---- 태양의 길 ----

    /** 불의 전차가 길을 내달리고 바퀴 자국이 타오른다. */
    private static void chariot(Statue g, double t) {
        double run = clamp(t / 0.45), z = -g.length * run * (2 - run), k = g.stay(0.6), gone = 1 - ramp(0.5, 0.85, t);
        if (gone > 0.02) {
            for (int side = -1; side <= 1; side += 2) g.play("fhorse", "run", wrap(t * 2.6 + (side > 0 ? 0.22 : 0), 1), at(side * 11, 2 * Math.abs(Math.sin(t * 9 + side)), z - 42), 0, 0, 0, gone);
            g.play("chariot", "roll", wrap(-z / 70, 1), at(0, 0, z), 0, 0, 0, gone);
            g.glow(at(0, 24, z - 30), 130, 0xFFA020, 0.4 * gone);
        }
        int marks = (int) Math.min(40, g.length / 8.5);
        for (int i = 0; i < marks; i++) {
            double at = -8 - i * g.length / marks, hot = ramp(0, 0.06, (at - z) / 200) * k;
            if (hot < 0.02) continue;
            for (int side = -1; side <= 1; side += 2) {
                Vec3 foot = g.foot(side * 15.5, 0, at);
                g.put("scorch", foot.add(0, -1.2 + 0.8 * dice(i, side + 2), 0), 0.05, 0.12 * (dice(i, side + 5) - 0.5), 0.06 * side, 0.56 * hot, 0.5, 0.5);
                if (i % 2 > 0) g.clay(foot.add(side * 7, 1.4, 0), 0.3, i, -0.5 * side, 0.24 * hot, 0xFFFFFF);
                if (i % 3 > 0) continue;
                double part = wrap(t * 1.1 + dice(i, side + 7), 1);
                g.glow(foot.add(0, 5, 0), 34, 0xFF9020, 0.45 * hot);
                g.put("sunbit", foot.add(5 * Math.sin(i), 2 + 24 * part, 0), part * 4, i, part * 3, 0.22 * (1 - part) * hot);
            }
        }
        g.sparks(at(0, 10, -g.length), t - 0.45, 24, 60, 0.4, 3);
        g.puffs(at(0, 0, z + 20), wrap(t, 0.4), 26, run < 1 ? 6 : 0, 0xF0D8B0, 26, 0.8);
    }
}
