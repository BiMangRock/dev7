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

/** 특수 좀비들의 스킬 바닥에 서는 입체 도안. 길이는 1/16블록, 앞은 -Z다. */
final class SkillFigures {
    private SkillFigures() {
    }

    static void register() {
        disc("circle_necro", 46, 0.45, 1.3, SkillFigures::yard);
        disc("grave", 21, 0.7, 1.2, SkillFigures::grave);
        disc("circle_soul", 21, 0.7, 1.3, SkillFigures::souls);
        disc("circle_overlord", 64, 0.7, 1.5, SkillFigures::skull);
        disc("circle_summon", 21, 0.8, 1.3, SkillFigures::coffin);
        disc("cage", 21, 0.8, 1.2, SkillFigures::cage);
        disc("circle_heal", 28, 0.8, 1.5, SkillFigures::potion);
        disc("circle_revive", 46, 0.7, 1.2, SkillFigures::lotus);
        disc("cone_slash", 45, 0.5, 1.4, SkillFigures::cleaver);
        disc("circle_blood", 44, 0.6, 1.2, SkillFigures::altar);
        disc("circle_command", 104, 0.7, 1.7, SkillFigures::command);
        disc("target_red", 30, 0.45, 1.5, SkillFigures::target);
        disc("circle_assault", 30, 0.45, 1.5, SkillFigures::target);
        disc("target_teal", 20, 0.6, 1.4, SkillFigures::swirl);
        disc("circle_blast", 74, 0.45, 1.6, SkillFigures::fuse);
        disc("circle_pull", 100, 0.6, 1.8, SkillFigures::pull);
        disc("circle_storm", 96, 0.35, 2.2, SkillFigures::storm);
        disc("cone_storm", 78, 0.5, 1.6, SkillFigures::gale);
        disc("slam", 34, 0.5, 1.6, SkillFigures::slam);
        disc("puddle", 42, 0.3, 2.4, (g, t) -> water(g, t, ease(0, 0.6, t) * g.stay(1.2)));
        disc("poison_pool", 42, 0.3, 2.4, SkillFigures::venom);
        road("lane_red", 25, 0.45, 1.4, (g, t) -> lane(g, t, "red", 0xFF5040));
        road("lane_ghost", 25, 0.45, 1.4, (g, t) -> lane(g, t, "ghost", 0x50D8FF));
    }

    // ---- 네크로맨서 ----

    private static final double[][] FENCES = {{-40, 26, 0.75}, {-22, 42, 0.35}, {4, 47, -0.05}, {-47, 2, 1.45}, {46, 6, -1.5}, {41, -20, -1.15}};

    /** 마른 나무와 쇠 울타리가 에워싼 묘지 */
    private static void yard(Statue g, double t) {
        double k = g.stay(1), out = 1 - k, grow = pop(0.1, 0.9, t);
        g.pool(150, 0x40D8F0, 0.4 * k * ease(0, 0.8, t));
        Vec3 tree = g.foot(32, 0, 32);
        g.up("dtree", tree.add(0, -90 * (1 - Math.min(1, grow)) - 96 * out, 0), 0.4 + 0.02 * Math.sin(t * 1.5), 1);
        g.clods(tree, t - 0.1, 30, 14, 2);
        for (int i = 0; i < FENCES.length; i++) {
            double[] f = FENCES[i];
            double up = pop(0.3 + i * 0.08, 0.75 + i * 0.08, t) * k;
            Vec3 foot = g.foot(f[0], 0, f[1]);
            g.put("ifence", foot.add(0, -34 * (1 - Math.min(1, up)), 0), 0.05 * Math.sin(i * 3), f[2], 0.07 * Math.sin(i * 5), 0.72);
            g.clods(foot, t - 0.3 - i * 0.08, 14, 5, i);
        }
        for (int i = 0; i < 4; i++) {
            double part = wrap(t * 0.25 + i / 4.0, 1);
            g.play("soul", "swim", wrap(t * 1.2 + i * 0.3, 1), around(i * 1.6 + part * 3, 34, 10 + 50 * part), 0.3, i, 0, 0.4 * Math.sin(part * Math.PI) * k * ramp(0.4, 1, t));
        }
        for (int i = 0; i < 6; i++) g.smoke(i, wrap(t * 0.4 + i / 6.0, 1), around(i * 1.05, 34, 6), 36, 0x90D8E8, 0.22 * k * ease(0.4, 1.4, t));
        for (int i = 0; i < 2; i++) g.burn("gflame", g.foot(i == 0 ? -34 : 26, 0, i == 0 ? -24 : -36), t, 0.4 * k * ramp(0.6, 1, t), 0x50E0FF, i);
        g.motes(O, 48, 0x90F0FF, k, 24, t, 60, 3.6);
    }

    /** 비석 앞의 흙이 갈라지고 손이 올라와 더듬는다. */
    private static void grave(Statue g, double t) {
        double k = g.stay(0.8), up = pop(0, 0.45, t) * k, u = t - 0.45, hand = ease(0, 0.5, u) * (1 - ramp(0.2, 0.5, 1.1 - g.left)), turn = 0.5 * (dice(g.life, 1) - 0.5);
        g.put(dice(g.life, 2) > 0.5 ? "tomb_a" : "tomb_b", at(0, -30 * (1 - Math.min(1, up)) - 1, 16), -0.1, turn, 0.12, 0.76 * Math.min(1, up * 1.2));
        g.clods(at(0, 0, 14), t, 18, 10, 3);
        if (u <= 0) return;
        for (int j = 0; j < 14; j++) {
            int side = j % 2 * 2 - 1;
            g.clay(at(side * 9 + 2 * (dice(j, 1) - 0.5), 0.8, (j / 2 / 6.0 - 0.5) * 30 - 3), 0.4 * dice(j, 1), j, 0.5 * side, (0.26 + 0.16 * dice(j, 3)) * k * ramp(0, 0.3, u), 0xA89C90);
        }
        if (hand > 0.02) g.play("grave_hand", "grab", 0.5 + 0.5 * Math.sin(u * 5), at(-3, -15 * (1 - hand), -2), 0, 0.5 * Math.sin(u * 2), 0.2, 0.66);
        g.clods(at(0, 0, -2), 1.2 - g.left, 18, 9, 40);
        g.glow(at(0, 5, -2), 54, 0x50E0FF, 0.5 * k * ramp(0, 0.3, u));
    }

    private static void souls(Statue g, double t) {
        double k = g.stay(0.5) * ramp(0, 0.3, t);
        g.pool(80, 0x50D8FF, 0.45 * k);
        for (int i = 0; i < 5; i++) {
            double a = i * CIRCLE / 5 + 0.4, part = wrap(t * 0.5 + i / 5.0, 1);
            g.burn("gflame", around(a, 18, 0), t, 0.36 * k, 0x50E0FF, i);
            g.play("soul", "swim", wrap(t * 1.3 + i * 0.3, 1), around(a + part * 4, 14 - 6 * part, 4 + 34 * part), 0.3, -a - part * 4, 0, 0.36 * Math.sin(part * Math.PI) * k);
        }
        g.clods(O, t, 24, 12, 6);
    }

    /** 땅에서 솟은 거대한 해골이 앞을 보고 입을 벌려 유령을 쏟는다. 군주는 그 앞에 선다. */
    private static void skull(Statue g, double t) {
        double born = g.life - 1.6, k = g.stay(0.9), out = 1 - k, rise = ease(0.1, Math.min(1.4, born * 0.6), t), size = 1.5, u = t - born;
        double roar = bump(-0.4, 0, 0.6, 1, u), open = clamp(0.12 * bump(-1.3, -1.2, -1.1, -1, u) + pop(-0.8, -0.1, u)) * (1 - 0.06 * roar * (0.5 + 0.5 * Math.sin(t * 40))) * k;
        Vec3 c = at(0, -105 * (1 - rise) - 110 * out + 1.5 * Math.sin(t * 30) * bump(0.1, 0.4, 1.1, 1.5, t), 36);
        g.pool(at(0, 0, 10), 230, 0xA050FF, (0.4 + 0.3 * roar) * k * rise);
        g.play("gskull", "open", open, c, 0.03 * roar * Math.sin(t * 37), 0, 0, size);
        for (int i = 0; i < 22; i++) {
            double a = i * 2.4, r = 42 + 17 * dice(i, 1), x = Math.sin(a) * r, z = 36 + Math.cos(a) * r * 0.9;
            if (z < 8 && Math.abs(x) < 30) continue;
            g.clay(at(x, 0.5, z), 0.6 * (dice(i, 3) - 0.5), i, 0.6 * (dice(i, 4) - 0.5), (0.5 + 0.5 * dice(i, 5)) * pop(0.2 + 0.4 * dice(i, 2), 0.6 + 0.4 * dice(i, 2), t) * k, 0xA898B0);
        }
        g.clods(at(0, 0, 36), t - 0.1, 80, 34, 2);
        g.puffs(at(0, 0, 30), t - 0.1, 80, 16, 0xB0A0C8, 36, 1.4);
        // 눈은 머리와 함께 뒤로 젖혀진다.
        double lit = ramp(0.8, 1.2, t) * k, tilt = open * 0.768;
        for (int s = -1; s <= 1; s += 2) {
            double y = 18, z = 38.5;
            Vec3 eye = c.add(new Vec3(s * 11.5, 16 + y * Math.cos(tilt) + z * Math.sin(tilt), 16 - z * Math.cos(tilt) + y * Math.sin(tilt)).scale(size));
            g.glow(eye, 40, 0xC070FF, 0.6 * lit);
            g.burn("pflame", eye.add(0, 0, -2), t, 0.36 * lit, 0xB868FF, s + 2);
        }
        Vec3 throat = c.add(new Vec3(0, 16, -18).scale(size));
        if (open > 0.05) g.glow(throat, 110, 0xA050FF, 0.55 * open);
        for (int i = 0; i < 26; i++) {
            double part = (u + 0.2 - 1.2 * i / 26) / 1.2;
            if (part <= 0 || part >= 1 || !Quality.keeps(i)) continue;
            double a = (dice(i, 1) - 0.5) * 1.5, r = 125 * Math.pow(part, 0.8);
            Vec3 at = at(-Math.sin(a) * r + Math.sin(part * 7 + i) * 9 * part, 24 + (10 + 60 * dice(i, 2)) * part + 4 * Math.sin(part * 11 + i), 30 - Math.cos(a) * r);
            g.play("soul", "swim", wrap(t * 1.6 + i * 0.3, 1), at, -0.12, a, 0.2 * Math.sin(t * 6 + i), (0.4 + 0.45 * dice(i, 3)) * Math.min(1, part * 6) * Math.min(1, (1 - part) * 4));
        }
        g.flash(throat, u + 0.2, 220, 0xC080FF, 0.5);
        g.shards(throat, u + 0.2, 26, 80, 0xD8A0FF, 2.8, 5, 1);
        for (int i = 0; i < 2; i++) {
            double up = pop(0.7 + i * 0.2, 1.1 + i * 0.2, t) * k, x = i == 0 ? -54 : 54;
            Vec3 foot = g.foot(x, 0, -8);
            g.up("skull_pillar", foot.add(0, -26 * (1 - Math.min(1, up)), 0), i == 0 ? -0.5 : 0.5, 0.75 * Math.min(1, up * 1.2));
            if (up > 0.5) g.burn("pflame", foot.add(0, 28, 0), t, (0.65 + 0.35 * roar) * up, 0xB868FF, i);
            g.clods(foot, t - 0.7 - i * 0.2, 18, 7, i + 20);
        }
        g.motes(O, 62, 0xC890FF, k * rise, 34, t, 80, 4.4);
    }

    // ---- 소환 ----

    /** 비스듬히 솟은 관의 뚜껑이 열린다. */
    private static void coffin(Statue g, double t) {
        double k = g.stay(0.5), up = pop(0.05, 0.5, t), y = -30 * (1 - Math.min(1, up)) - 34 * (1 - k), open = ease(g.life * 0.45, g.life * 0.75, t);
        g.play("coffin", "open", open, at(0, y + 10, 7), 0.62, 0.2, 0, 0.95);
        g.clods(O, t - 0.05, 28, 14, 1);
        g.pool(100, 0x50E8FF, 0.5 * k * Math.min(1, up));
        g.glow(at(0, 22, 0), 74, 0x60E8FF, 0.5 * open * k);
        for (int i = 0; i < 6; i++) {
            double part = wrap(t * 0.6 + i / 6.0, 1);
            g.play("soul", "swim", wrap(t + i * 0.3, 1), at(12 * Math.sin(i * 2 + part * 4), 14 + 44 * part, 6 * Math.cos(i)), 0.3, i, 0, 0.32 * Math.sin(part * Math.PI) * open * k);
        }
        g.burn("gflame", at(-20, 0, -12), t, 0.36 * k * up, 0x50E0FF, 1);
        g.burn("gflame", at(20, 0, 12), t, 0.36 * k * up, 0x50E0FF, 3);
    }

    /** 부르는 쪽의 머리 위에서 도는 보랏빛 스포너 */
    private static void cage(Statue g, double t) {
        double k = g.stay(0.35) * pop(0, 0.35, t), y = 46 + 2 * Math.sin(t * 3);
        g.pool(70, 0xB060FF, 0.45 * k);
        g.up("spawner", at(0, y, 0), t * (1.5 + 3 * t / g.life), 0.5 * k);
        g.glow(at(0, y + 8, 0), 60, 0xB060FF, 0.6 * k);
        for (int i = 0; i < 4; i++) g.burn("pflame", around(i * CIRCLE / 4 + t * 1.2, 18, 0), t, 0.36 * k, 0xB868FF, i);
    }

    // ---- 힐러 ----

    /** 머리 위에서 기울어진 물약이 쏟아지고 하트가 떠오른다. */
    private static void potion(Statue g, double t) {
        double k = g.stay(0.7), pace = Math.min(1, g.life / 4), s = t / pace, up = pop(0.05, 0.5, s) * k, tip = ease(0.5, 0.9, s) * (1 - ease(0, 0.3, 0.9 - g.left)), size = 1.05;
        double lean = 1.95 * tip, pour = lin(0.75, 1, s) * ramp(0.55, 0.8, g.left);
        Vec3 flask = at(-37, 60 + 2.5 * Math.sin(t * 2.4), 4), mouth = flask.add(Math.sin(lean) * 33 * size, 12 + Math.cos(lean) * 33 * size - 12 * tip, 0);
        g.put("potion", flask.add(0, 12 - 12 * tip, 0), 0, 0, -lean + 0.05 * Math.sin(t * 3), size * up);
        g.glow(flask, 70, 0xFF6090, 0.3 * up);
        double c = s - 0.52, fallen = 90 + 60 * c - 170 * c * c;
        g.put("cork", c < 0 ? flask.add(0, 12 + 33 * size, 0) : at(flask.x - 26 * c, Math.max(1, fallen), 24 * c), Math.max(0, c) * 9, 0, Math.max(0, c) * 6, size * up * (1 - ramp(1.2, 1.6, c)));
        if (pour > 0.02) {
            for (int i = 0; i < 26; i++) {
                double part = wrap(t * 1.7 + i / 26.0, 1), wide = (4.2 - 1.4 * part + dice(i, 1)) * pour;
                g.slab(at(mix(mouth.x, 0, Math.sqrt(part)), mix(mouth.y, 36, part * part), 4 * (1 - part) + 1.5 * Math.sin(i * 2)), 0, 0, 0, wide, wide, wide, new int[]{0xE03468, 0xFC5C8C, 0xFF98B4}[i % 3]);
            }
            for (int i = 0; i < 16; i++) {
                double part = wrap(t * 1.9 + dice(i, 3), 1), wide = 2.6 * (1 - part) * pour;
                g.slab(around(i * 2.4, 6 + 16 * part, 38 + 20 * part * (1 - part) - 36 * part * part), part * 3, i * 2.4, 0, wide, wide, wide, 0xFF80A4);
            }
        }
        double spread = ease(0.9, 1.9, s) * k;
        for (int i = 0; i < 46 && spread > 0.03; i++) {
            double r = 26 * Math.sqrt(i / 46.0) * spread, wide = 8 * Math.min(1, spread * 2);
            g.slab(at(4 * Math.round(Math.sin(i * 2.4) * r / 4), 0.8 + 0.3 * (i % 3), 4 * Math.round(Math.cos(i * 2.4) * r / 4)), 0, 0, 0, wide, 1.4, wide, new int[]{0xE03468, 0xFC5C8C, 0xF04878, 0xFFA4BC}[i % 4]);
        }
        g.pool(100, 0xFF5080, 0.5 * spread);
        for (int i = 0; i < 9; i++) {
            double part = wrap(t / 1.6 + i / 9.0, 1), shown = pop(0, 0.2, part) * (1 - ramp(0.75, 1, part)) * ramp(0.9, 1.3, s) * k;
            Vec3 at = at((i % 2 * 2 - 1) * (16 + 8 * (i % 3)) + 3 * Math.sin(part * 6 + i), 12 + 56 * part, 8 * Math.cos(i * 2));
            g.up("hp", at, g.face(at) + 0.25 * Math.sin(t * 3 + i), 0.6 * shown);
            g.glow(at, 30, 0xFF4060, 0.3 * shown);
        }
    }

    /** 연꽃 겹마다 꽃잎 수, 자리, 크기, 오므린 정도, 피는 때 */
    private static final double[][] ROWS = {{7, 9, 0.62, 1, 0.55}, {8, 17, 0.92, 0.86, 0.3}, {11, 28, 1.12, 0.62, 0.12}, {13, 41, 1.05, 0.34, 0}};

    /** 금빛 못에서 연꽃이 벌어진다. */
    private static void lotus(Statue g, double time) {
        double t = g.grown(time), k = g.stay(0.8), open = ease(0.4, g.instant ? 2 : Math.max(1.5, g.life - 1.2), t) * (0.4 + 0.6 * k), pond = ease(0, 0.7, t) * k;
        g.pool(150, 0xFFC840, 0.45 * pond);
        if (pond > 0.03) {
            g.cells(Liquid.GOLD, true, 64, 10, (u, v) -> {
                double a = u * CIRCLE, r = 45 * pond * v * (1 + 0.05 * Math.sin(a * 3 + 1) + 0.03 * Math.sin(a * 7 + t)), w = Math.sin(v * 16 - t * 3.2);
                return new Point(Math.sin(a) * r, (2.6 + 0.7 * w * (1 - v * 0.4)) * pond * ramp(1, 0.9, v) + 0.3, -Math.cos(a) * r, 0.1 + 0.5 * ramp(0.9, 0.97, v) + 0.22 * ramp(0.86, 1, w), 0.8 + 0.3 * w * v, u, v * 1.4 - t * 0.12);
            });
        }
        double size = 0.78;
        for (int j = 0; j < ROWS.length; j++) {
            double[] row = ROWS[j];
            for (int i = 0; i < row[0]; i++) {
                double from = row[4] + 0.05 * dice(i, j + 9), a = (i + j * 0.5) * CIRCLE / row[0] + 0.12 * (dice(i, j) - 0.5), shown = pop(from, from + 0.6, open * 1.5) * k;
                if (shown < 0.02) continue;
                g.play("lotus_gold", "open", clamp(ramp(from, 1, open) * (1 - row[3] * 0.42) + 0.04 * Math.sin(t * 2 + i)), around(a, row[1] * 0.52 * size * (0.4 + 0.6 * open), 3 - j * 0.7),
                        0.035 * Math.sin(t * 1.6 + i), -a, 0.035 * Math.sin(t * 1.6 + i + 3), row[2] * 0.74 * shown * size);
            }
        }
        g.up("lotus_pod", at(0, 2, 0), t * 0.1, 0.62 * k * size * pop(0.3, 0.8, open));
        g.glow(at(0, 18, 0), 80, 0xFFD060, 0.3 * k * open);
        for (int i = 0; i < 8; i++) {
            double a = i * CIRCLE / 8 + 0.5 * dice(i, 1), shown = pop(0.4 + 0.06 * i, 0.9 + 0.06 * i, t) * k;
            g.lay("lily_pad", around(a, 37 + 5 * dice(i, 2), 3.2 + 0.5 * Math.sin(t * 2 + i)), a * 3, 0.05 * Math.sin(t * 1.7 + i), 0, (0.24 + 0.1 * dice(i, 3)) * shown, 1);
        }
        for (int i = 0; i < 7; i++) {
            double a = i * CIRCLE / 7 + t * 0.8;
            g.curve(List.of(around(a, 24, 6), around(a + 0.5, 20, 60), around(a + 1, 6, 118)), q -> 11 * Math.sin(q * Math.PI) + 2, 0xFFD870, 0.4 * k * open);
        }
        if (g.instant) {
            g.flash(at(0, 26, 0), time, 190, 0xFFE8A0, 0.45);
            g.wave(2, time, 170, 0xFFD860, 1);
        }
        for (int i = 0; i < 22; i++) {
            double part = wrap(t * 0.24 + dice(i, 21), 1), a = i * 2.4 + part * 1.6;
            if (Quality.keeps(i)) g.plain("bloom_petal", (t * 8 + i) % 6, around(a, 40 * Math.sqrt(dice(i, 22)), 6 + 70 * part), 5).tint(0xFFE8A0).turn(t * 2 + i).alpha(Math.sin(part * Math.PI) * k * open);
        }
        g.motes(O, 42, 0xFFE8A0, k * open, 34, t, 80, 4);
    }

    // ---- 살인자 ----

    private static final double ARC = 0.95;

    /** 부채꼴 풀밭 위로 식칼을 치켜든다. 자리는 부채꼴의 가운데이고, 쥔 사람은 뒤에 있다. */
    private static void cleaver(Statue g, double t) {
        double back = g.far, k = g.stay(0.12), raise = ease(0, g.life * 0.6, t), wind = ease(g.life * 0.5, g.life, t);
        g.pool(150, 0xFF2838, (0.2 + 0.2 * t / g.life) * k);
        grass(g, t, back, -1);
        g.put("cleaver", at(0, 20 + 14 * raise, back - 14), 0, Math.PI / 2, -(0.5 - 1.35 * raise - 0.25 * wind + 0.02 * Math.sin(t * 40) * wind), 0.95 * pop(0.05, 0.4, t));
        g.glow(at(0, 70, back - 10), 80, 0xFF4050, 0.35 * raise);
        g.motes(at(0, 0, back - 50), 50, 0xFF7080, ramp(0, 0.4, t), 18, t, 40, 3.6);
    }

    /** cut은 베인 뒤의 초. 베이기 전이면 음수 */
    private static void grass(Statue g, double t, double back, double cut) {
        double reach = g.far * 2, k = cut < 0 ? 1 : g.stay(0.8);
        for (int i = 0; i < 46; i++) {
            if (!Quality.keeps(i)) continue;
            double a = -ARC + 2 * ARC * (i * 0.618 % 1), r = 14 + (reach - 18) * Math.sqrt(dice(i, 2)), size = (0.6 + 0.35 * dice(i, 3)) * k, e = cut - 0.18 * (a + ARC) / (2 * ARC);
            Vec3 foot = g.foot(Math.sin(a) * r, 0, back - Math.cos(a) * r);
            if (cut < 0 || e < 0) {
                g.put("grass_t", foot, 0.08 * Math.sin(t * 3 + i), i, 0.08 * Math.sin(t * 2 + i), size * (cut < 0 ? pop(0, 0.3, t) : 1));
                continue;
            }
            g.put("grass_t", foot, 0, i, 0, size, 0.24 * size, size);
            double high = 8 + 90 * e - 150 * e * e;
            if (high > 0 && e < 0.9) g.put("grass_t", foot.add(Math.sin(a) * 40 * e, high, -Math.cos(a) * 40 * e), e * 7, i, e * 5, 0.8 * size * (1 - e));
        }
    }

    /** 내리찍은 자리에서 땅이 한 줄로 쪼개지고 초승달 칼바람이 날아간다. reach는 부채꼴의 길이 */
    static Effect slashed(double reach) {
        double size = Math.max(0.5, Math.min(1.4, reach / 90));
        return Statue.of(0, 2.8, size, (g, t) -> {
            g.far = reach / 2 / size;
            double k = g.stay(0.8), swing = lin(0, 0.2, t), sweep = mix(ARC, -ARC, swing * swing * (3 - 2 * swing));
            grass(g, t, 0, t);
            double seen = 1 - ramp(0.5, 0.75, t), jolt = t > 0.06 ? 0.06 * Math.sin(t * 40) * Math.exp(-t * 9) : 0;
            g.put("cleaver", at(0, 12, -14), 0, Math.PI / 2, -(mix(-0.9, 1.5, clamp(t / 0.06)) + jolt), 1.1 * seen);
            double w = 1 - ramp(0.2, 0.42, t);
            for (int n = 0; n < 2 && w > 0.02; n++) {
                List<Vec3> trail = new ArrayList<>();
                for (int i = 0; i < 9; i++) trail.add(around(mix(ARC, sweep, i / 8.0), n == 0 ? 62 : 48, 20));
                double wide = n == 0 ? 26 : 13;
                g.curve(trail, q -> wide * q + 1, n == 0 ? 0xFF3848 : 0xFFB0A8, 0.8 * w);
            }
            double fly = lin(0.08, 0.7, t), shown = Math.min(1, fly * 9) * (1 - ramp(0.7, 1, fly)), wide = 0.8 + 0.9 * fly;
            if (fly > 0 && fly < 1) {
                g.put("cresc", at(0, 15, -(6 + 84 * fly)), FLAT + 0.05, 0, 0, wide * shown, wide * 1.25 * shown, 2.2 * shown);
                g.glow(at(0, 16, -(24 + 84 * fly)), 110, 0xFF4050, 0.4 * shown);
            }
            for (int j = 0; j < 12; j++) {
                double z = -16 - j * 7, e = t - 0.05 - j * 0.018, up = ramp(0, 0.07, e) * k, half = (9.5 - j * 0.45) * (1 + 0.5 * bump(0, 0.1, 0.2, 0.5, e)), x = 1.5 * Math.sin(j * 1.7), hop = 12 * bump(0, 0.09, 0.14, 0.5, e) * (1 - j / 18.0);
                if (up < 0.02) continue;
                g.slab(at(x, 0.5, z), 0, 0, 0, half * 1.1 * up, 1.2, 7.4 * up, 0x1A0508);
                if (j % 2 == 0) g.ribbon("bloom_beam", List.of(at(x, 2, z + 7), at(1.5 * Math.sin(j * 1.7 + 1.7), 2, z - 7)), q -> 5 * up, 0xFF3040, 0.8 * up * (1 - ramp(0.3, 1.7, t)), true);
                for (int s = -1; s <= 1; s += 2) g.clay(at(x + s * (half + 2.5), 1 + hop + 3 * dice(j, s + 3), z), 0.25 * (dice(j, s + 5) - 0.5), 0.3 * (dice(j, s + 7) - 0.5), -s * (0.55 + 0.4 * dice(j, s + 9)), (0.75 - j * 0.03) * up, 0xFFFFFF);
                g.clods(at(0, 0, z), e, 28, 2, j * 3);
            }
            g.flash(at(0, 14, -30), t, 180, 0xFF6060, 0.4);
            g.puffs(at(0, 0, -40), t, 50, 12, 0xD8C0B0, 28, 1.1);
            g.shards(at(0, 10, -40), t, 26, 66, 0xFFB0A0, 2.8, 5, 0.8);
        });
    }

    /** 뒤에서 솟은 제단에 단검이 꽂히고 피가 앞으로 흐른다. */
    private static void altar(Statue g, double time) {
        double hit = g.instant ? 0 : g.life - 0.05, t = g.grown(time), k = g.instant ? g.stay(0.6) : 1, up = pop(0.05, 0.6, t), u = time - hit, z0 = 28, y0 = -30 * (1 - Math.min(1, up)) - 34 * (1 - k), flow = g.instant ? ease(0, 0.8, time) * k : 0;
        g.pool(140, 0xFF1830, 0.5 * k * Math.min(1, up));
        g.up("altar_sq", at(0, y0, z0), 0, 1);
        g.clods(at(0, 0, z0), t - 0.05, 40, 18, 1);
        g.puffs(at(0, 0, z0), t - 0.05, 40, 8, 0xC8B8B8, 26, 1.1);
        double hover = g.instant ? 0 : down(80, hit, time);
        g.put("ritual", at(0, hover + 20 + y0, z0), thud(u), 0.5, thud(u, 0.06), 1.5 * (g.instant ? 1 : ease(0.4, 0.8, time)));
        g.flash(at(0, 28, z0), u, 150, 0xFF4050, 0.45);
        g.shards(at(0, 26, z0), u, 22, 50, 0xFF4050, 2.6, 6, 0.8);
        if (flow < 0.03) return;
        g.cells(Liquid.GORE, true, 36, 22, (q, v) -> {
            double s = (q - 0.5) * 2, wide = 7 + 26 * ramp(0.2, 1, v) * flow + 5 * Math.sin(v * 9 + 1) + 4 * Math.sin(s * 9 + v * 4) * v, rip = Math.sin(v * 26 - t * 6);
            double round = Math.sqrt(Math.max(0.01, 1 - Math.pow(ramp(0.45, 1, v), 2) * 0.99));
            return new Point(s * wide * (v < 0.45 ? 1 : round), (2.3 + 1.4 * rip * (1 - s * s) + 2.6 * ramp(0.9, 0.97, v)) * ramp(1, 0.8, Math.abs(s)) * ramp(0, 0.2, flow) + 0.4, z0 - 22 - v * 46 * flow,
                    0.12 + 0.3 * ramp(0.8, 1, rip) + 0.3 * ramp(0.85, 0.95, v), 0.8 + 0.2 * Math.abs(s), q * 2, v * 2 - t * 0.3);
        });
        g.motes(O, 44, 0xFF5060, k, 22, t, 60, 3.6);
    }

    // ---- 지휘관과 기마병 ----

    /** 쐐기꼴로 꽂히는 군기와 화로 */
    private static void command(Statue g, double t) {
        double k = g.stay(0.9), go = t - Math.max(1.4, g.life - 3);
        g.pool(2.1 * g.far, 0xFF4838, 0.3 * ease(0, 1, t) * k);
        for (int i = 0; i < 7; i++) {
            int side = i == 0 ? 0 : i % 2 * 2 - 1, n = (i + 1) / 2;
            double x = side * n * 27, z = i == 0 ? 30 : 6 + n * 24, set = 0.3 + n * 0.12, e = t - set - 0.3;
            Vec3 foot = g.foot(x, 0, z);
            if (t > set) g.play("ban_red", "wave", wrap(t * 0.8 + i * 0.21, 1), foot.add(0, down(130, set + 0.3, t) - 80 * (1 - k), 0), thud(e) + 0.08, 0, thud(e, 0.08), i == 0 ? 0.98 : 0.74);
            g.drive(foot, e, i == 0 ? 28 : 20, i);
            if (i < 3) continue;
            double lit = pop(set + 0.5, set + 0.9, t) * k;
            Vec3 bowl = g.foot(x + side * 15, 0, z + 10);
            g.up("brazier", bowl, 0, 0.68 * lit);
            if (lit > 0.5) g.burn("rflame", bowl.add(0, 21 * lit, 0), t, 0.62 * lit, 0xFF6040, i);
        }
        for (int i = 1; i < 7; i++) {
            int side = i % 2 * 2 - 1, n = (i + 1) / 2;
            double up = pop(0.7 + n * 0.1, 1.1 + n * 0.1, t) * k;
            Vec3 foot = g.foot(side * n * 20, 3 - 40 * (1 - Math.min(1, up)), -40 + n * 15);
            g.put("kshield", foot, -0.12, 0, 0.05 * side, 0.62);
        }
        g.flash(at(0, 40, -10), go, 200, 0xFF6040, 0.5);
        for (int i = 0; i < 6 && go > 0; i++) {
            double part = wrap(t * 0.8 + i / 6.0, 1);
            int side = i % 2 * 2 - 1;
            g.curve(List.of(at(side * 10, 10, -40 - 60 * part), at(side * 50, 10, -6 - 60 * part), at(side * 96, 10, 36 - 60 * part)), q -> 9 * (1 - q) + 1, 0xFF6040, 0.6 * Math.sin(part * Math.PI) * k);
        }
        g.motes(O, 96, 0xFF8050, k * 0.9, 36, t, 60, 4.2);
    }

    /** 네모 조준틀이 조여 오고 화살이 내리꽂힌다. 틀이 멈춘 자리가 맞는 범위다. */
    static void target(Statue g, double t) {
        double hit = Math.max(0.1, g.life - 0.12), u = t - hit, f = clamp(t / hit), far = g.far + (g.far * 1.3 + 8) * (1 - ease(0, 1, f)), beat = 0.5 + 0.5 * Math.sin(t * (5 + 12 * f)), k = pop(0, Math.min(0.3, hit * 0.4), t), size = Math.min(1.2, g.far / 26);
        g.pool(g.far * 3.4, 0xFF3020, (0.2 + 0.4 * f) * k);
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            Vec3 at = g.foot(corners[i][0] * far, 2 + 1.5 * Math.sin(t * 3), corners[i][1] * far);
            g.up("corner_r", at, -i * Math.PI / 2, size * k);
            g.glow(at.add(0, 6, 0), 36 * size, 0xFF5040, 0.25 + 0.35 * beat * f);
            Vec3 next = g.foot(corners[(i + 1) % 4][0] * far, 4, corners[(i + 1) % 4][1] * far);
            g.ribbon("bloom_beam", List.of(mix(at, next, 0.22), mix(at, next, 0.78)), q -> 3 * size, 0xFF5040, (0.3 + 0.5 * beat * f) * k, true);
        }
        double fall = lin(-0.2, 0, u), high = mix(62 + 4 * Math.sin(t * 4), 96, bump(-0.5, -0.25, -0.2, 0, u)) * (1 - fall * fall);
        g.up("arrow_big", at(0, high, 0), t * 1.4, 0.95 * k);
        g.flash(at(0, 12, 0), u, 120, 0xFF6040, 0.12);
    }

    /** 양옆에 창이 서고 화살촉이 앞으로 흐르는 길 */
    private static void lane(Statue g, double t, String kind, int color) {
        double k = g.stay(0.6), half = g.far;
        int count = (int) Math.max(2, Math.min(14, g.length / 26));
        for (int i = 0; i <= count; i++) {
            for (int side = -1; side <= 1; side += 2) {
                double set = i * 0.4 / count, up = pop(set, set + 0.25, t) * k;
                if (up < 0.02) continue;
                Vec3 foot = g.foot(side * half, 0, -g.length * i / count);
                g.play("lance_" + kind, "wave", wrap(t * 0.9 + i * 0.17, 1), foot.add(0, -40 * (1 - Math.min(1, up)), 0), -0.3, 0, -0.3 * side + 0.02 * Math.sin(t * 3 + i), 0.5);
                g.clods(foot, t - set, 11, 4, i * 2 + side);
                if (kind.equals("ghost") && i % 3 == 0) g.burn("gflame", foot.add(side * 5, 0, 0), t, 0.4 * up, color, i);
                else if (i % 4 == 0) g.glow(foot.add(0, 30, 0), 30, color, 0.4 * up);
            }
        }
        int arrows = (int) Math.max(2, Math.min(9, g.length / 40));
        for (int i = 0; i < arrows; i++) {
            double part = wrap(t * 0.7 * Math.min(2, 200 / Math.max(60, g.length)) + i / (double) arrows, 1), shown = Math.sin(part * Math.PI) * k * ramp(0.15, 0.5, t);
            Vec3 at = g.foot(0, 6 + 1.5 * Math.sin(t * 5 + i), -part * g.length);
            g.lay("arrow_" + kind, at, 0, 0, 0, 0.62 * shown, 1);
            if (shown > 0.2) g.glow(at, 40, color, 0.3 * shown);
        }
    }

    // ---- 폭발과 끌어당김 ----

    /** 부풀어 오르는 용암 껍질 위로 도화선이 안으로 타들어 간다. */
    private static void fuse(Statue g, double t) {
        double hit = g.life - 0.1, fill = lin(Math.min(0.3, hit * 0.2), hit, t), swell = ramp(0.1 * hit, hit, t), throb = 0.5 + 0.5 * Math.sin(t * t * 5), r = g.far - 8, quick = Math.min(1, hit / 1.6);
        g.pool(g.far * 3, 0xFF5010, 0.3 * swell + 0.2 * swell * throb);
        g.cells(Liquid.LAVA, false, 64, 9, (q, v) -> {
            double a = q * CIRCLE, far = r * 0.94 * ease(0.05, 0.7 * quick, t) * v * (1 + 0.05 * Math.sin(a * 5));
            return new Point(Math.sin(a) * far, (3 + 11 * swell * (1 - v * v) + 1.4 * Math.sin(a * 6 + v * 7 - t * 4)) * ramp(1, 0.86, v), -Math.cos(a) * far, 0.1 + 0.5 * ramp(0.6, 1, swell) * (1 - v), 0.75 + 0.35 * throb * swell, q * 3, v * 1.2 - t * 0.06);
        });
        for (int i = 0; i < 44; i++) {
            double v = Math.sqrt((i + 0.6) / 44), a = i * 2.39996, up = ease((0.05 + v * 0.4) * quick, (0.5 + v * 0.4) * quick, t), size = (0.42 + 0.2 * dice(i, 2)) * (1 - 0.18 * swell) * up * r / 70;
            Vec3 at = around(a, r * v * (1 + 0.05 * swell), (4 + 11 * swell * (1 - v * v) + 1.6 * throb * swell) * ramp(1.05, 0.8, v) + 1);
            g.put("crust" + i % 3, at, FLAT + 0.16 * swell * v * Math.cos(a) + 0.05 * Math.sin(t * 9 + i) * swell, 0.16 * swell * v * Math.sin(a), i, size, size, 0.8 * up);
        }
        for (int i = (int) (fill * 74); i < 74; i++) {
            if (t < i / 74.0 * 0.3 * quick) continue;
            Vec3 a = way(r, i / 74.0, swell), d = way(r, (i + 1) / 74.0, swell).subtract(a);
            double length = d.length();
            g.put("fuse_bit", a, Math.PI / 2 - Math.asin(d.y / length), Math.atan2(d.x, d.z), 0, 0.75, length / 8.4, 0.75);
        }
        Vec3 spark = way(r, Math.min(0.99, fill), swell);
        g.glow(spark, 46, 0xFFC040, 0.9);
        g.light("bloom_star", wrap(t * 14, 4), spark, 22);
        for (int i = 0; i < 8; i++) {
            double part = wrap(t * 2.4 + dice(i, 7), 1), a = i * 2.4 + Math.floor(t * 2.4 + dice(i, 7)), y = 14 * part - 16 * part * part;
            g.streak(spark.add(around(a, 13 * part, y)), spark.add(around(a, 13 * part + 4, y + 1)), 1.8, 0xFFE090, 1 - part);
        }
        // 폭탄은 터지는 좀비의 발치 앞에 놓인다.
        Vec3 bomb = at(0, 12 + 11 * swell, -24);
        g.put("bomb", bomb, 0.06 * Math.sin(t * 20) * swell, 0.4, 0.05 * Math.sin(t * 17) * swell, 0.7 * (1 + 0.1 * throb * swell) * pop(0.1, 0.5, t));
        g.glow(bomb.add(0, 12, -8), 60, 0xFF6020, 0.7 * throb * swell);
    }

    private static Vec3 way(double r, double part, double swell) {
        return around(part * 11 + 0.4, mix(r + 8, 22, part), 6 + 12 * swell * part * part);
    }

    /** 굳은 껍질이 날아가고 불길이 솟았다가 연기가 남는다. */
    static Effect exploded(double reach) {
        double size = Math.max(0.5, Math.min(1.8, reach / 74));
        return Statue.of(0, 3.2, size, (g, t) -> {
            for (int i = 0; i < 24; i++) {
                double a = i * 2.4, s = 0.5 + dice(i, 1), y = 90 * s * t - 150 * t * t;
                if (y > -4) g.put("crust" + i % 3, around(a, 95 * s * t + 12, y + 10), t * 9 + i, i, t * 7, 0.5 * (1 - ramp(0.8, 1.2, t)));
            }
            for (int i = 0; i < 16; i++) g.burn("rflame", around(i * 2.4, 8 + 44 * Math.sqrt(dice(i, 5)) * ease(0, 0.3, t), 0), t, (0.8 + 0.8 * dice(i, 6)) * bump(0, 0.08, 0.25 + 0.3 * dice(i, 4), 0.6 + 0.4 * dice(i, 4), t), 0xFF7020, i);
            for (int i = 0; i < 7; i++) g.burn("rflame", around(i * 2.4 + 1, 14 + 26 * dice(i, 8), 0), t, 0.5 * bump(0.4, 0.7, 2, 2.9, t), 0xFF7020, i);
            g.flash(at(0, 20, 0), t, 320, 0xFFC060, 0.5);
            g.glow(at(0, 26, 0), 170, 0xFF7018, 1 - ramp(0, 0.7, t));
            g.wave(1, t, 220, 0xFFA040, 0.7);
            g.wave(1, t - 0.1, 270, 0xFF6020, 0.8);
            g.shards(at(0, 14, 0), t, 44, 110, 0xFFD070, 3.2, 3, 0.9);
            g.clods(O, t, 70, 44, 5);
            for (int i = 0; i < 18; i++) g.smoke(i, t / 1.8, around(i * 2.4, (12 + 34 * dice(i, 9)) * ease(0, 1.8, t), 14 + 44 * t * (0.4 + dice(i, 10))), 48, 0x6C6058, 0.8);
        });
    }

    /** 머리 위 검은 구슬로 흙과 돌이 두 갈래로 감겨 올라간다. */
    private static void pull(Statue g, double time) {
        double t = g.grown(time), k = g.stay(0.5), full = g.instant ? 1 : ease(0, g.life * 0.8, time), orb = (g.instant ? 1 : pop(0.1, 0.8, time)) * k, high = 58 + 3 * Math.sin(t * 2), pull = (g.instant ? 1 : 0.35 * full) * k, r0 = g.far;
        g.pool(r0 * 2.3, 0x7038E0, 0.4 * orb);
        g.put("void_orb", at(0, high, 0), t * 0.6, t, 0, 0.95 * orb * (0.5 + 0.5 * full) * (1 + 0.04 * Math.sin(t * 12)));
        g.glow(at(0, high, 0), 130, 0x8040FF, 0.4 * orb);
        for (int i = 0; i < 2; i++) g.put("void_ring", at(0, high, 0), FLAT + 0.35 + 0.1 * Math.sin(t), i * 0.3, t * (2 + i), (0.68 + 0.25 * i) * orb * full);
        for (int arm = 0; arm < 2; arm++) {
            for (int i = 0; i < 46; i++) {
                if (!Quality.keeps(i)) continue;
                double part = wrap(t * 0.32 + i / 46.0, 1), loose = 12 * (1 - part), size = (0.3 + 0.55 * dice(i, arm + 2)) * Math.min(1, part * 9) * (1 - Math.pow(part, 4)) * pull;
                Vec3 at = spiral(arm, part, r0, high).add(loose * (dice(i, arm * 5 + 1) - 0.5), loose * (dice(i, arm * 5 + 2) - 0.5) + 3, loose * (dice(i, arm * 5 + 3) - 0.5));
                g.clay(at, t * 2 + i, i, t * 1.5, size, i % 3 > 0 ? 0xFFFFFF : 0xB0A0D0);
                if (i % 5 != 0) continue;
                List<Vec3> trail = new ArrayList<>();
                for (int j = 0; j < 4; j++) trail.add(spiral(arm, Math.min(1, part + j * 0.03), r0, high).add(0, 3, 0));
                g.curve(trail, q -> 7, 0xA070FF, 0.6 * pull * Math.sin(part * Math.PI));
            }
        }
        for (int i = 0; i < 30; i++) {
            double a = i * CIRCLE / 30, up = (g.instant ? 1 : pop(0.1 + i * 0.012, 0.5 + i * 0.012, time)) * k;
            g.clay(g.foot(Math.sin(a) * r0, -1, -Math.cos(a) * r0), 0.4 * (dice(i, 2) - 0.5), i, 0.4 * (dice(i, 3) - 0.5), (0.45 + 0.3 * dice(i, 4)) * up, 0xB0A0C8);
        }
        g.motes(at(0, 20, 0), 80, 0xC8A0FF, k * orb, 30, t, 40, 3.6);
    }

    private static Vec3 spiral(int arm, double part, double r0, double high) {
        return around(arm * Math.PI + 0.5 + 4.6 * part, r0 * Math.pow(1 - part, 0.8) + 8, 3 + (high - 3) * Math.pow(part, 1.9));
    }

    // ---- 응급 토템 ----

    private static final String[] HEADS = {"tot_jag", "tot_man", "tot_bird"};
    private static final int[] HUES = {0xFFA040, 0x70FFD8, 0xFFE070};

    /** 재규어, 사람, 독수리 얼굴이 포개진 토템. begun은 장면이 시작될 때 토템이 서 있던 시간이다. */
    static Effect totem(double begun, double seconds) {
        return Statue.of(0, seconds, 0.5, (g, time) -> {
            double t = begun + time, turn = 0.15, on = ramp(1.5, 1.8, t), bt = (t - 1.7) / 0.75, beat = t > 1.7 ? Math.pow(Math.max(0, 1 - wrap(bt, 1) * 1.5), 2) : 0;
            int who = Math.floorMod((int) Math.floor(bt), 3);
            g.pool(230, 0xFFC050, (0.18 + 0.25 * beat) * on);
            for (int i = 0; i < 3; i++) {
                double up = pop(0.05 + i * 0.13, 0.4 + i * 0.13, t), size = 0.9 + 0.1 * Math.min(1, up);
                if (up > 0) g.up("tot_step" + i, at(0, i * 11 - 26 * (1 - Math.min(1, up)), 0), turn, size);
            }
            g.clods(O, t - 0.05, 66, 24, 1);
            g.puffs(O, t - 0.05, 78, 14, 0xD8C8A8, 34, 1.1);
            for (int i = 0; i < 4; i++) {
                double x = i % 2 == 0 ? -49 : 49, z = i < 2 ? -49 : 49, up = pop(0.45, 0.8, t);
                Vec3 at = at(x * Math.cos(turn) + z * Math.sin(turn), 13, z * Math.cos(turn) - x * Math.sin(turn));
                g.up("tot_brazier", at, turn, up);
                if (up > 0.5) g.burn("rflame", at.add(0, 16, 0), t, (0.62 + 0.3 * beat) * ramp(0.8, 1.1, t), 0xFF9030, i);
            }
            for (int i = 0; i < 3; i++) {
                double y = 33 + 34 * i, u = t - 0.75 - i * 0.28, fall = lin(-0.28, 0, u), mine = who == i ? on * beat : 0, jolt = u > 0 ? 3 * Math.sin(u * 26) * Math.exp(-u * 7) : 0, size = 1 + 0.035 * mine;
                if (fall <= 0) continue;
                g.put(HEADS[i], "talk", Math.max(mine, 0.12 * on), at(0, y + 150 * (1 - fall * fall) - Math.max(0, jolt), 0), 0.05 * mine, turn + (1 - fall) * 0.8 + 0.12 * mine * (i % 2 * 2 - 1), 0, size, size * (1 - 0.05 * Math.abs(jolt) / 3), size);
                g.puffs(at(0, y, 0), u, 38, 8, 0xE0D0B0, 18, 0.6);
                g.glow(at(-5, y + 9, -34), 95, HUES[i], 0.75 * mine);
                g.glow(at(-4, y + 20, -26), 60, HUES[i], (0.12 + 0.3 * mine) * on);
            }
            double spread = pop(1.35, 1.75, t), flap = 0.5 + 0.5 * Math.sin(t * 2.6) * on;
            if (spread > 0) {
                g.play("tot_wings", "flap", spread < 1 ? spread * 0.5 : clamp(flap * 0.7 + 0.3 * beat), at(0, 101, 0), 0, turn, 0, 0.4 + 0.6 * Math.min(1, spread));
                g.up("tot_crown", at(0, 135 + (who == 2 ? 3 * beat : 0), 0), turn, pop(1.45, 1.85, t));
            }
            g.motes(at(0, 20, 0), 80, 0xFFE0A0, on, 26, t, 130, 3.6);
        });
    }

    // ---- 삼지창과 폭풍 ----

    /** 떨어질 자리에 소용돌이치는 물. 범위까지 다 차오르면 맞는다. */
    private static void swirl(Statue g, double t) {
        double fill = clamp(t / Math.max(0.1, g.life - 0.12)), shown = ease(0, 0.3, t) * (0.35 + 0.65 * fill), r = g.far;
        g.pool(r * 3, 0x30D0E0, 0.3 + 0.3 * fill);
        g.cells(Liquid.WATER, true, 48, 8, (u, v) -> {
            double a = u * CIRCLE, w = Math.pow(0.5 + 0.5 * Math.sin(a * 3 + v * 8 + t * 5), 2), far = r * shown * v;
            return new Point(Math.sin(a) * far, 1 + (1.5 + 2 * w) * v, -Math.cos(a) * far, 0.1 + 0.4 * ramp(0.75, 1, w) + 0.4 * ramp(0.88, 1, v), 0.75 + 0.3 * w, u * 3, v - t * 0.1);
        });
        for (int i = 0; i < 6; i++) {
            double a = i * CIRCLE / 6 + t * 1.6;
            g.put("curl" + i % 2, around(a, r * shown, 1), 0.1, -a + Math.PI / 2, 0, 0.22 * shown);
        }
        g.wave(2, wrap(t, 0.8), r * 2.4, 0x90F0F8, 0.8);
    }

    /** 커다란 삼지창이 꽂히고 파도가 둘레로 솟았다가 웅덩이로 남는다. */
    static Effect trident() {
        return Statue.of(0, 4, 0.5, (g, t) -> {
            double k = g.stay(1), tall = 34 * bump(0, 0.16, 0.3, 0.75, t), r = 14 + 46 * ease(0, 0.6, t);
            g.pool(170, 0x30D0E0, 0.4 * k);
            g.put("trident", at(0, 104 - 130 * ramp(1.6, 2.6, t), 0), Math.PI + thud(t, 0.08), 0, 0.1, 1.2);
            g.cells(Liquid.WATER, false, 56, 12, (u, v) -> {
                double a = u * CIRCLE, crest = Math.exp(-Math.pow((v - 0.84) * 7, 2)), rip = Math.sin(v * 18 - t * 7 + 2 * Math.sin(a * 3)), far = r * v * (1 + 0.06 * Math.sin(a * 5 + 1));
                return new Point(Math.sin(a) * far, ((2.4 + rip) * k + tall * crest * (0.8 + 0.2 * Math.sin(a * 7 + t * 5))) * ramp(1, 0.94, v) + 0.4, -Math.cos(a) * far, 0.1 + 0.75 * crest * ramp(4, 20, tall) + 0.2 * ramp(0.8, 1, rip), 0.8 + 0.25 * crest, u * 4, v * 2 - t * 0.3);
            });
            for (int i = 0; i < 20 && tall > 3; i++) {
                double a = i * CIRCLE / 20, part = wrap(t * 1.7 + dice(i, 1), 1);
                g.up("foam" + i % 3, around(a, r * 0.86 + 12 * part, tall * 0.9 + 14 * part * (1 - part) * 4), i, (0.25 + 0.3 * dice(i, 2)) * (1 - part) * Math.min(1, tall / 16));
            }
            for (int i = 0; i < 18; i++) {
                double high = 100 * t * (0.6 + dice(i, 2)) - 150 * t * t;
                if (high > 0 && Quality.keeps(i)) g.up("drop" + i % 2, around(i * 2.4, 60 * t, high), i, 0.35 + 0.3 * dice(i, 4));
            }
            g.flash(at(0, 24, 0), t, 200, 0x90F8FF, 0.45);
            g.clods(O, t, 50, 18, 1);
            g.motes(O, 60, 0xA0F8FF, k, 20, t, 60, 3.6);
        });
    }

    /** 솟구친 물벽이 도는 폭풍의 눈. 벽이 선 자리가 범위의 끝이다. */
    private static void storm(Statue g, double t) {
        double k = ease(0.1, 0.8, t), out = 1 - g.stay(0.9), up = pop(0.3, 1.1, t) * (1 - out), turn = t * 2.6, r = g.far * 0.94;
        g.pool(g.far * 2.7, 0x3098D8, 0.35 * k * (1 - out));
        g.cells(Liquid.STORM, false, 72, 10, (u, v) -> {
            double a = u * CIRCLE, far = (0.12 + 0.86 * v) * r * k, w = Math.pow(0.5 + 0.5 * Math.sin(a * 4 + v * 9 - turn * 1.4), 2);
            return new Point(Math.sin(a) * far, (1 + 3.2 * w * v) * k * (1 - out), -Math.cos(a) * far, 0.1 + 0.4 * ramp(0.75, 1, w) * v, 0.7 + 0.35 * w, u * 3, v * 1.5 - turn * 0.04);
        });
        g.tower(Liquid.STORM, 60, 10, (u, v) -> {
            double a = u * CIRCLE, far = r + 13 * (1 - v) * (1 - v) * 1.2 - 15 * Math.pow(v, 3) + 1.6 * Math.sin(a * 9 - turn * 2 + v * 4);
            return new Point(Math.sin(a) * far, crest(a, turn) * up * Math.min(1, v * 1.04), -Math.cos(a) * far, 0.1 + 0.85 * ramp(0.68, 0.94, v) + 0.25 * ramp(0.12, 0, v), 0.62 + 0.5 * v, -turn * 0.12, -t * 0.1);
        });
        for (int i = 0; i < 20; i++) {
            double a = i * CIRCLE / 20 + turn * 0.33;
            g.put("curl" + i % 2, around(a, r - 8, crest(a, turn) * up * 0.72), 0.1, -a - Math.PI / 2 + 0.3, 0, 0.5 * (0.5 + 0.5 * dice(i, 3)) * up);
        }
        for (int i = 0; i < 40; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(t * 0.9 + dice(i, 6), 1), a = i * 2.4 + turn * 0.5 + part;
            g.up("drop" + i % 2, around(a, r - 6 + 22 * part, crest(a, turn) * up + 52 * part * (1 - part)), i, (0.14 + 0.16 * dice(i, 7)) * Math.sin(part * Math.PI) * up);
        }
        if (up > 0.7) {
            double s = Math.floor(t * 11);
            for (int i = 0; i < 6; i++) {
                if (dice(i, s) < 0.45) continue;
                double a = i * CIRCLE / 6 + s * 0.4, b = a + 0.7;
                g.volts(jag(around(a, r - 9, crest(a, turn)), around(b, r - 9, crest(b, turn)), s + i, 6, 5), q -> 1.6 * (1 - 0.6 * q) + 0.3, 0.3);
            }
        }
        g.motes(O, r, 0xA0E8FF, up, 36, t, 70, 3.6);
    }

    private static double crest(double a, double turn) {
        return 34 + 11 * Math.sin(a * 3 - turn) + 6 * Math.sin(a * 7 + turn * 1.6);
    }

    /** 부채꼴로 뻗어 나가는 회오리 넷. 자리는 부채꼴의 가운데다. */
    private static void gale(Statue g, double t) {
        double back = g.far, go = lin(0.2, g.life * 0.9, t), k0 = g.stay(0.4);
        for (int i = 0; i < 4; i++) {
            double a = -0.45 + 0.3 * i, up = pop(i * 0.05, 0.5 + i * 0.05, t) * k0, r = 16 + (g.far * 2 - 22) * go, high = 46 * up * (0.8 + 0.4 * go), turn = t * 9 + i * 2;
            if (up < 0.03) continue;
            int n = i;
            Vec3 c = g.foot(Math.sin(a) * r, 0, back - Math.cos(a) * r);
            g.tower(Liquid.WIND, 16, 9, (u, v) -> {
                double q = u * CIRCLE, sway = 5 * Math.sin(v * 4 - t * 5 + n) * v, wide = (3.5 + 14 * Math.pow(v, 1.5)) * up * (1 + 0.14 * Math.sin(q * 3 + v * 12 - turn)), s = Math.sin(q * 3 + v * 12 - turn);
                return new Point(c.x + Math.sin(q) * wide + sway, c.y + v * high, c.z - Math.cos(q) * wide + sway * 0.5, 0.1 + 0.3 * ramp(0.5, 1, s) + 0.3 * ramp(0.9, 1, v), 0.8 + 0.25 * s, -turn * 0.05, -t * 0.5);
            });
            for (int j = 0; j < 8; j++) {
                double part = wrap(t * 1.2 + dice(j, i), 1), q = j * 2.4 + t * 9, wide = 7 + 15 * Math.pow(part, 1.4);
                g.clay(c.add(around(q, wide, part * high)), t * 5 + j, j, t * 4, (0.08 + 0.12 * dice(j, 5)) * Math.sin(part * Math.PI) * up, 0xFFFFFF);
                g.plain("bloom_leaf", (t * 9 + j) % 6, c.add(around(q + 2, wide + 4, part * high + 3)), 5).turn(t * 6 + j).alpha(Math.sin(part * Math.PI) * up);
            }
            for (int j = 0; j < 5; j++) g.plain("bloom_dust" + j % 3, wrap(t * 8 + j, 9), c.add(around(j * CIRCLE / 5 + t * 5, 12 * up, 4)), 18).tint(0xE0ECE8).alpha(0.6 * up);
            for (int j = 0; j < 2; j++) {
                List<Vec3> trail = new ArrayList<>();
                for (int m = 0; m < 7; m++) trail.add(c.add(around(turn * 0.7 + j * Math.PI + m * 0.7, 8 + 16 * Math.pow(0.15 + 0.13 * m, 1.5), (0.15 + 0.13 * m) * high)));
                g.curve(trail, q -> 5 * Math.sin(q * Math.PI) + 1, 0xFFFFFF, 0.6 * up);
            }
        }
    }

    // ---- 웅덩이와 내려찍기 ----

    static void water(Statue g, double t, double k) {
        g.pool(130, 0x40D0E8, 0.25 * k);
        g.puddle(Liquid.WATER, O, 42, k, t, 2);
        for (int i = 0; i < 8; i++) {
            double part = wrap(t * 0.8 + dice(i, 11), 1), e = part * 2;
            Vec3 at = around(i * 2.4 + 1, 30 * Math.sqrt(dice(i, 12)), 0);
            g.groundLight("bloom_ring", part * 7.9, at.add(0, 3.4, 0), 26 * part + 4).tint(0xD8FFFF).alpha(0.8 * (1 - part) * k);
            if (part < 0.5) g.up("drop" + i % 2, at.add(0, 3 + 44 * (1 - e) * (1 - e), 0), i, 0.2 * k);
        }
        g.motes(O, 36, 0xB0F4FF, k * 0.6, 12, t, 24, 3.6);
    }

    private static final double[][] SHROOMS = {{0.4, 40, 0, 0.5}, {1.5, 38, 1, 0.36}, {2.6, 42, 0, 0.42}, {3.7, 39, 1, 0.55}, {5, 41, 1, 0.4}, {5.7, 38, 0, 0.32}};

    private static void venom(Statue g, double t) {
        double k = ease(0, 0.4, t) * g.stay(0.6);
        g.pool(130, 0x90E020, 0.3 * k);
        g.puddle(Liquid.VENOM, O, 42, k, t, 5);
        for (int i = 0; i < 10; i++) {
            double part = wrap(t * 0.5 + dice(i, 1), 1), size = (0.2 + 0.3 * dice(i, 3)) * k;
            Vec3 at = around(i * 2.4, 34 * Math.sqrt(dice(i, 2)), 3);
            if (part < 0.75) g.put("vblob", at.add(0, -3 + 5 * part, 0), 0, i, 0, size * part * 1.2, size * part * (1 + 0.3 * Math.sin(t * 9 + i)), size * part * 1.2);
            else g.plain("bloom_venom" + i % 3, (part - 0.75) * 36, at.add(0, 8, 0), 24).tint(0xB0F040).alpha(3.2 * (1 - part));
        }
        for (int i = 0; i < SHROOMS.length; i++) {
            double[] s = SHROOMS[i];
            double up = pop(0.3 + i * 0.07, 0.7 + i * 0.07, t) * k;
            g.put(s[2] > 0 ? "shroom_b" : "shroom_a", around(s[0], s[1], 0), 0.16 * Math.sin(t * 2 + i), i, 0.12, s[3] * up);
        }
        g.motes(O, 40, 0xC8FF60, k, 18, t, 40, 3.6);
    }

    /** 내려찍은 자리에서 땅이 겹겹이 젖혀지고 바위가 솟는다. */
    private static void slam(Statue g, double t) {
        double k = g.stay(0.8), scale = g.far / 88;
        for (int r = 0; r < 3; r++) {
            int n = 9 + r * 5;
            for (int i = 0; i < n; i++) {
                double a = (i + 0.5 * dice(i, r)) * CIRCLE / n, e = t - r * 0.05, up = ramp(0, 0.1, e) * k, hop = 100 * Math.max(0, e) * Math.exp(-e * 7) * scale, size = (0.95 - r * 0.2) * (0.75 + 0.5 * dice(i, r + 3)) * scale;
                if (up > 0.02) g.clay(around(a, (28 + r * 19) * scale, 1 + hop), (0.62 - r * 0.17) * up, -a, 0.3 * (dice(i, r + 6) - 0.5), size, size * 0.5, size * 0.8, 0xE0DCD8);
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * CIRCLE / 9 + 0.3 * dice(i, 1), e = t - 0.05 - 0.05 * (i % 3), up = pop(0, 0.22, e) * k, size = (0.62 + 0.34 * dice(i, 2)) * scale * Math.min(1.1, up);
            g.put(i % 2 > 0 ? "rock_a" : "rock_b", around(a, (36 + 13 * (i % 3)) * scale, -14 * (1 - Math.min(1, up)) * scale), 0.34, -a + Math.PI, 0.1 * Math.sin(i), size);
        }
        g.flash(at(0, 8, 0), t, 150 * scale, 0xFFF0D0, 0.25);
        g.wave(1, t, 200 * scale, 0xF0E4C8, 0.6);
        g.puffs(O, t, 80 * scale, 20, 0xD8CCB8, 40 * scale, 1.4);
        g.clods(O, t, 60 * scale, 26, 7);
    }
}
