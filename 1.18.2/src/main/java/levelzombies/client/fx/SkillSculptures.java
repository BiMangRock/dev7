package levelzombies.client.fx;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.bump;
import static levelzombies.client.fx.Sculptor.ease;
import static levelzombies.client.fx.Sculptor.lin;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.pop;
import static levelzombies.client.fx.Sculptor.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.clamp;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 특수 능력과 성장의 입체 도안: 피의 축제, 승급과 진화, 서리 */
final class SkillSculptures {
    private SkillSculptures() {
    }

    // ---- 피의 축제 ----

    private static final double POOL = 86;
    private static final double[][] FANGS = {{0.35, 1}, {0.95, 0.7}, {1.75, 0.92}, {2.3, 0.62}, {3.05, 1.02}, {3.75, 0.72}, {4.35, 0.95}, {5, 0.64}, {5.65, 0.9},
            {1.36, 0.56}, {2.02, 0.5}, {2.68, 0.6}, {3.4, 0.52}, {4.05, 0.58}, {4.68, 0.5}, {5.32, 0.6}};

    /** 피 웅덩이가 넓게 퍼져 end까지 출렁인다. */
    static Effect feast(double end) {
        return new Sculptor(0, end, (stage, t) -> feast(stage, t, end));
    }

    /** 두툼하게 고여 출렁이는 피의 높이. 맥박마다 물결이 번진다. */
    private static double gore(double out, double angle, double t) {
        double beat = wrap(t * 4.4 / CIRCLE, 1);
        return 0.62 * (4 + 6 * Math.exp(-out * out * 9) + 3.4 * Math.sin(angle * 3 + out * 9 - t * 2.4) * out + 2 * Math.sin(angle * 5 - out * 7 + t * 1.7)
                + 5 * Math.exp(-Math.pow((out - beat * 1.1) / 0.07, 2)) * (1 - beat)) * ramp(1, 0.8, out) + 0.6;
    }

    /** 피 웅덩이 한 칸. 높이는 2칸씩 끊고, 가장자리는 들쭉날쭉하며 바깥에 작은 웅덩이가 튄다. */
    private static Sculptor.Level puddle(double x, double z, double t, double k) {
        double far = Math.sqrt(x * x + z * z), angle = Math.atan2(x, -z);
        int cellX = (int) Math.floor(x / 8), cellZ = (int) Math.floor(z / 8);
        double jag = 7 * (dice(cellX * 37 + cellZ, 3) - 0.5) + 5 * (dice(Math.floorDiv(cellX, 2) * 53 + Math.floorDiv(cellZ, 2), 4) - 0.5);
        double edge = (POOL + 2) * k * (1 + 0.07 * Math.sin(angle * 5) + 0.05 * Math.sin(angle * 9 + 1)) + jag;
        if (far > edge) return far < edge + 15 * k && dice(cellX * 71 + cellZ, 9) > 0.8 ? new Sculptor.Level(1, 0.72) : null;
        if (far > edge - 6) return new Sculptor.Level(1, 0.74);
        double high = Math.max(1, 2 * Math.floor(gore(far / (POOL * k), angle, t) * k / 2) + 1);
        return new Sculptor.Level(high, Math.min(1.1, 0.84 + high * 0.02));
    }

    private static void feast(Sculptor stage, double t, double end) {
        double out = ramp(end - 1.1, end - 0.1, t), k = ease(0.15, 1.2, t) * (1 - out), beat = Math.pow(Math.max(0, Math.sin(t * 4.4)), 6) * k;
        stage.pool(270 * k, 0xFF1830, 0.12 + 0.1 * beat);
        if (k > 0.03) stage.pond(60, 4, t, (x, z) -> puddle(x, z, t, k));
        bubbles(stage, t, k);
        for (int i = 0; i < 30; i++) {
            double angle = i * CIRCLE / 30 + (dice(i, 1) - 0.5) * 0.16, wait = dice(i, 4) * 0.5, size = (0.55 + 0.5 * dice(i, 3)) * 0.62;
            double grown = ease(0.5 + wait, 1.1 + wait, t) * (1 - ramp(end - 1.2, end - 0.7, t)), burst = t < 1.6 ? bump(0, 0.4, 0.8, 1.3, t - 0.5 - wait * 0.6) * 0.5 : 0;
            size *= Math.min(1, grown * 1.2);
            stage.put(i % 3 > 0 ? "tongue_a" : "tongue_b", "rise", grown * (0.71 + 0.29 * Math.sin(t * (1.6 + dice(i, 4)) + i * 2.2)) + burst, stage.land(around(angle, (86 + 12 * dice(i, 2)) * k, 1)), 0, -angle, 0, size, size, size);
        }
        for (int i = 0; i < FANGS.length; i++) {
            double grown = pop(0.75 + i % 9 * 0.07, 1.35 + i % 9 * 0.07, t) * (1 - ramp(end - 1.1 + i % 9 * 0.03, end - 0.6 + i % 9 * 0.03, t)), angle = FANGS[i][0], size = FANGS[i][1] * grown;
            Vec3 foot = stage.land(around(angle, 101 + 5 * Math.sin(i * 4), 0));
            stage.put("fang", "rise", grown, foot.add(0, -30 * (1 - Math.min(1, grown)), 0), 0, Math.PI - angle, 0, size, size, size);
            stage.clods(foot, t - 0.75 - i % 9 * 0.07, 14, 7, i);
        }
        for (int i = 0; i < 5; i++) chalice(stage, i, t, pop(1.3 + i * 0.12, 1.9 + i * 0.12, t) * (1 - ramp(end - 1.4, end - 0.9, t)));
        for (int i = 0; i < 12; i++) {
            double size = 0.62 * ramp(1.1 + i * 0.08, 2, t) * (1 - ramp(end - 1.5, end - 0.9, t)), angle = t * (1.1 + 0.4 * dice(i, 5)) + i * 1.7;
            stage.put("bat", "flap", wrap(t * 3 + i * 0.37, 1), around(angle, 74 + 30 * dice(i, 6), 26 + 38 * dice(i, 7) + 6 * Math.sin(t * 2 + i)), 0, -angle - Math.PI / 2, 0.25, size, size, size);
        }
        stage.shards(new Vec3(0, 14, 0), t - 0.2, 34, 60, 0xFF3040, 2.6, 5, 0.8);
        stage.motes(3, 82, 0xFF4058, k * 0.9, 50, t, 46, 4.4);
    }

    /** 네모난 거품이 떠올랐다가 작은 조각으로 터진다. */
    private static void bubbles(Sculptor stage, double t, double k) {
        if (k < 0.05) return;
        int[] colors = {0xB01C30, 0xCC2C40, 0x8C1024};
        stage.soil(solid -> {
            for (int i = 0; i < 22; i++) {
                double part = wrap(t * 0.5 + dice(i, 61), 1), angle = i * 2.4, out = 0.2 + 0.66 * dice(i, 62), size = (3 + 3 * Math.floor(2.4 * dice(i, 63))) * Math.min(1, k * 1.2);
                double x = 4 * Math.round(Math.sin(angle) * (POOL - 8) * out * k / 4), z = -4 * Math.round(Math.cos(angle) * (POOL - 8) * out * k / 4), high = gore(out, angle, t) * k;
                if (part < 0.7) {
                    double wide = size * (0.4 + part), y = high - 1 + 2.5 * part;
                    bead(solid, x, y, z, wide, colors[i % 3]);
                    if (part > 0.3) solid.box(Solid.Kind.SMOOTH, (x - wide * 0.22) / 16, (y + wide * 0.5) / 16, (z - wide * 0.22) / 16, 1 / 16.0, 0.5 / 16, 1 / 16.0, 0xF07884);
                    continue;
                }
                for (int j = 0; j < 4; j++) {
                    double age = (part - 0.7) / 0.3, turn = j * CIRCLE / 4 + 0.8;
                    bead(solid, x + Math.sin(turn) * 11 * age, high + 44 * age * (1 - age) + 1, z + Math.cos(turn) * 11 * age, 1.8 * (1 - age) + 0.3, colors[i % 3]);
                }
            }
        });
    }

    private static void bead(Solid solid, double x, double y, double z, double size, int color) {
        solid.box(Solid.Kind.SMOOTH, x / 16, y / 16, z / 16, size / 16, size / 16, size / 16, color);
    }

    /** 떠서 도는 잔으로 피가 방울방울 올라간다. */
    private static void chalice(Sculptor stage, int index, double t, double grown) {
        double angle = index * CIRCLE / 5 + t * 0.35;
        Vec3 at = around(angle, 74, 27 + 3 * Math.sin(t * 2 + index * 1.3));
        stage.put("chalice", at, 0.12 * Math.sin(t * 1.7 + index), t * 0.7 + index, 0.14 * Math.cos(t * 1.4 + index), 0.66 * grown);
        if (grown < 0.8) return;
        stage.glow(at.add(0, 12, 0), 34, 0xFF3048, 0.35);
        for (int j = 0; j < 5; j++) {
            double part = wrap(t * 0.8 + j / 5.0 + index * 0.13, 1), wide = mix(1.25, 1, part);
            stage.plain("sculpt_drip", 0, new Vec3(at.x * wide, mix(2, at.y + 13, part) + 9 * Math.sin(part * Math.PI), at.z * wide), 2.4).tint(0xFF2848).alpha(Math.sin(part * Math.PI));
        }
    }

    // ---- 승급과 진화 ----

    /** 별이 모이는 바닥. peak에 빛이 터진다. */
    static Effect stars(double peak, double to, boolean purple, double zoom) {
        String skin = purple ? "_purple" : "";
        int warm = purple ? 0xB070FF : 0xFFD050, pale = purple ? 0xE4C8FF : 0xFFE490;
        return new Sculptor(0, to, (stage, now) -> {
            double t = now * 1.6 / peak, after = now - peak, out = ramp(to - 0.9, to - 0.1, now), k = pop(0.1, 0.9, t) * (1 - out);
            stage.pool(190, warm, 0.7 * k);
            star(stage, "star_big" + skin, 3 + 0.8 * Math.sin(now * 2), now * 0.22 + (1 - k) * 3, 0.92 * k, 0.03, now);
            star(stage, "star_big" + skin, 6.5 + Math.sin(now * 2 + 1), -now * 0.3 - (1 - k) * 4 + 0.6, 0.6 * k, 0.05, now);
            star(stage, "star_big" + skin, 10 + Math.sin(now * 2 + 2), now * 0.45 + (1 - k) * 5, 0.32 * k, 0.06, now);
            for (int i = 0; i < 10; i++) {
                double angle = i * CIRCLE / 10 + 0.3;
                stage.put("star_s" + skin, stage.land(around(angle, 78, 9 + 5 * Math.sin(now * 2 + i * 1.3))), 0, -angle, now * 0.8 + i, 0.5 * pop(0.3 + i * 0.05, 0.8 + i * 0.05, t) * (1 - out));
            }
            // 바깥에서 모여들어 몸을 돌며 떠오르는 별
            for (int i = 0; i < 14; i++) {
                double size = pop(0.2 + i * 0.07, 0.7 + i * 0.07, t) * (1 - ramp(to - 1.2, to - 0.5, now)), go = ramp(1, 1.7, t), angle = i * CIRCLE / 14 * 3 + now * (1.6 + go);
                Vec3 at = around(angle, mix(74, 38 + 26 * dice(i, 3), go), mix(6, 12 + 66 * dice(i, 4), go) + 4 * Math.sin(now * 3 + i));
                stage.put("star_s" + skin, at, 0, stage.face(at) + Math.sin(now * 2 + i) * 0.8, now * 1.4 + i, (0.42 + 0.3 * dice(i, 5)) * size);
                if (i % 2 > 0) stage.glow(at, 26, warm, 0.3 * size);
            }
            stage.flash(new Vec3(0, 30, 0), after, 300, pale, 0.6);
            stage.wave(1, after, 230, warm, 1);
            stage.wave(1, after - 0.25, 300, purple ? 0x8040E0 : 0xFFA830, 1.1);
            stage.shards(new Vec3(0, 30, 0), after, 50, 90, pale, 3, 6, 1);
            double beam = bump(0, 0.15, 0.6, 1.6, after);
            for (int i = 0; i < 7 && beam > 0; i++) {
                Vec3 foot = around(i * CIRCLE / 7 + now * 0.3, 24, 0);
                double wide = 8 + 6 * dice(i, 9);
                stage.ribbon("bloom_streak", List.of(foot.add(0, -60, 0), new Vec3(foot.x * 1.4, 75, foot.z * 1.4), new Vec3(foot.x * 1.9, 210, foot.z * 1.9)), part -> wide * 2.2 * (1 + part), warm, 0.34 * beam, true);
            }
            for (int i = 0; i < 26; i++) {
                double part = (after - 0.1 - dice(i, 21) * 0.8) / 1.8;
                if (part <= 0 || part >= 1) continue;
                stage.light("bloom_star", (now * 8 + i) % 4, around(i * 2.4 + part * 1.6, 24 + 60 * dice(i, 22) * Math.sqrt(part), 76 * (1 - part) + 4), 7).tint(pale).alpha(Math.sin(part * Math.PI));
            }
            stage.motes(0, 56, pale, k, 40, now, 72, 4);
        }).zoom(zoom);
    }

    private static void star(Sculptor stage, String name, double high, double spin, double size, double tilt, double t) {
        stage.lay(name, new Vec3(0, high, 0), spin, tilt * Math.sin(t * 1.1), tilt * Math.cos(t * 1.1), size, 1.5);
    }

    /** 몸이 떠오른 높이 */
    static double lift(double peak, double to, double t) {
        return (5 * ease(0.2, 0.7, t) + 7 * ease(0, 0.4, t - peak)) * (1 - ramp(to - 0.8, to - 0.2, t));
    }

    /** 등에서 날개가 활짝 펴지고 왕관이 내려앉는다. 몸의 크기와 방향을 따른다. */
    static Effect wings(LivingEntity body, double peak, double to) {
        return new Sculptor(0, to, (stage, t) -> {
            double after = t - peak, out = ramp(to - 0.7, to - 0.1, t), open = clamp(pop(0, 0.5, after)) * (1 - ramp(to - 1, to - 0.5, t)), grown = pop(-0.5, -0.05, after) * (1 - out), high = lift(peak, to, t);
            double flap = 6 * Math.sin(t * 3.4) * open;
            for (int side = -1; side <= 1 && grown > 0.02; side += 2) {
                stage.actor("wing", bones -> {
                    bones.play("open", open);
                    bones.turn("arm", 2, flap);
                    bones.turn("wrist", 2, flap * 0.8);
                }, new Vec3(side * -2.5, high + 17, 3.6), 0, Math.PI, 0, side * 0.6 * grown, 0.6 * grown, 0.6 * grown);
            }
            double crowned = after - 0.55;
            Vec3 top = new Vec3(0, high + 34.2, 0);
            if (crowned > -0.5) {
                double size = pop(-0.5, -0.1, crowned) * (1 - out), fall = lin(-0.5, 0, crowned), up = 50 * Math.pow(1 - fall, 2) + (crowned > 0 ? 4 * Math.abs(Math.sin(crowned * 9)) * Math.exp(-crowned * 5) : 0);
                stage.put("crown", top.add(0, up - 1.5, 0), 0, (1 - fall) * 6 + 0.2, 0, 0.34 * size);
                stage.glow(top.add(0, up + 5, 0), 50, 0xFFD860, 0.4 * size);
            }
            stage.flash(top.add(0, 5, 0), crowned, 130, 0xFFF0B0, 0.5);
            stage.shards(top.add(0, 5, 0), crowned, 26, 40, 0xFFF0B0, 2.2, 9, 0.8);
        }).on(body);
    }

    // ---- 서리 ----

    private static final double ICE = 62;
    /** 몹마다 지금 발밑에 얼어 있는 것. 다시 맞으면 겹치지 않고 새것이 이어받는다. */
    private static final Map<Integer, Effect> FROZEN = new HashMap<>();
    private static final double[][] FERNS = ferns();

    private static double[][] ferns() {
        double[][] all = new double[24][];
        int seed = 3;
        for (int i = 0; i < all.length; i++) {
            double[] roll = new double[6];
            for (int j = 0; j < 6; j++) roll[j] = dice(seed++, 77);
            // 종류, 자리의 각도, 거리, 뻗는 각도, 크기, 돋는 때
            if (i < 4) all[i] = new double[]{0, i * CIRCLE / 4 + 0.8 * roll[0], 3, i * CIRCLE / 4 + 0.8 * roll[0], 0.5 + 0.2 * roll[1], 0.08 * roll[2]};
            else if (i < 12) all[i] = new double[]{1, i * CIRCLE / 8 + 0.4 * roll[0], 26 + 12 * roll[1], i * CIRCLE / 8 + 0.4 * roll[0] + (roll[2] - 0.5) * 1.3, 0.5 + 0.2 * roll[3], 0.12 + 0.12 * roll[4]};
            else all[i] = new double[]{2, i * CIRCLE / 12 + 0.3 * roll[0], 42 + 17 * roll[1], i * CIRCLE / 12 + 0.3 * roll[0] + (roll[2] - 0.5) * 1.8, 0.56 + 0.28 * roll[3], 0.25 + 0.2 * roll[4]};
        }
        return all;
    }

    /** 발밑에서 서리 가지가 갈라지며 번지고 얼음이 솟는다. now는 지금 시각 */
    static Effect frost(int body, double now, double reach) {
        double[] start = {now};
        Effect before = FROZEN.get(body);
        boolean again = before != null && before.to > now;
        if (again) before.to = now + 0.12;
        FROZEN.values().removeIf(old -> old.to < now);
        Sculptor ice = new Sculptor(now, now + 2.6, (stage, time) -> frost(stage, time - start[0] + (again ? 0.9 : 0), again ? 0.9 : 0));
        FROZEN.put(body, ice.zoom(reach / ICE));
        return ice;
    }

    /** t는 얼기 시작한 뒤의 초. 이어받은 것은 skipped초부터 시작한다. */
    private static void frost(Sculptor stage, double t, double skipped) {
        double end = 2.6 + skipped, out = ramp(end - 0.6, end - 0.15, t), age = t - skipped;
        stage.pool(190, 0x80D8FF, 0.55 * ramp(0, 0.4, t) * (1 - out));
        String[] kinds = {"fern_a", "fern_b", "fern_c"};
        for (int i = 0; i < FERNS.length; i++) {
            double[] fern = FERNS[i];
            double grown = ease(fern[5], fern[5] + 0.45, t) * (1 - out), tilt = fern[0] == 0 ? 0.2 : fern[0] == 1 ? 0.42 + 0.25 * dice(i, 91) : 0.62 + 0.45 * dice(i, 91);
            if (grown > 0) stage.put(kinds[(int) fern[0]], "", 0, stage.land(around(fern[1], fern[2], 0.6)), tilt * grown, -fern[3], 0.25 * (dice(i, 92) - 0.5), fern[4] * mix(0.5, 1, grown), fern[4] * 1.6, fern[4] * grown);
        }
        for (int i = 0; i < 15; i++) {
            double angle = i * 2.39996 + dice(i, 61) * 0.9;
            crystal(stage, i % 3 == 0 ? "ice_b" : "ice_c", around(angle, mix(24, 62, Math.sqrt((i + 0.5) / 15)) + (dice(i, 62) - 0.5) * 9, 0), 0.75 + 0.55 * dice(i, 64), 0.2 + i * 0.03, i * 1.7, t, out, age);
        }
        crystal(stage, "ice_a", new Vec3(-22, 0, -20), 1.15, 0.4, 0.4, t, out, age);
        crystal(stage, "ice_b", new Vec3(24, 0, -16), 1.1, 0.46, 2, t, out, age);
        crystal(stage, "ice_b", new Vec3(6, 0, 27), 0.8, 0.5, 4, t, out, age);
        crystal(stage, "ice_c", new Vec3(-22, 0, 16), 1.05, 0.54, 1, t, out, age);
        for (int i = 0; i < 12; i++) {
            Vec3 at = around(i * 2.4 + t * 0.25, 16 + 44 * dice(i, 3), 16 + 36 * dice(i, 4) + 3 * Math.sin(t * 1.7 + i));
            stage.put("flake", at, 0, t * 0.8 + i, t * 0.6 + i, (0.24 + 0.24 * dice(i, 5)) * pop(0.4 + i * 0.03, 0.7 + i * 0.03, t) * (1 - out));
        }
        stage.flash(new Vec3(0, 30, 0), age, 150, 0xA8E8FF, 0.35);
        stage.wave(1, age, 170, 0x90E0FF, 0.7);
        stage.shards(new Vec3(0, 26, 0), age, 16, 46, 0xD0F4FF, 2.2, 7, 0.6);
        stage.shards(new Vec3(0, 8, 0), t - end + 0.5, 30, 56, 0xD0F4FF, 2.4, 3, 0.5);
        stage.motes(0, 58, 0xD8F6FF, ramp(0, 0.4, t) * (1 - out), 30, t, 30, 3.6);
    }

    private static void crystal(Sculptor stage, String name, Vec3 at, double size, double from, double turn, double t, double out, double age) {
        Vec3 foot = stage.land(at);
        stage.up(name, foot, turn, size * pop(from, from + 0.2, t) * (1 - out));
    }
}
