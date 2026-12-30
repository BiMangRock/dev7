package levelzombies.client.fx;

import levelzombies.child.Form;
import levelzombies.client.mob.BoneModel;
import net.minecraft.world.phys.Vec3;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.exp;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

/** 보스 주문서와 주인에게서 배운 기술 일곱. 강화한 만큼 커지고 색이 진해진다. */
final class ChildMoves extends ChildStage.Piece {
    static final int[] STONES = {0x80E080, 0xB0B4A8, 0xD8DCCC, 0x788078}, JESTS = {0xFF4858, 0x4880FF, 0xFFD840, 0xB060FF, 0xFFFFFF}, SOULS = {0x60E8FF, 0xC0FFFF, 0x3090C0, 0x84E8E8},
            GLASS = {0xFF9AB0, 0xFFD060, 0x88E0A0, 0x88C8FF, 0xC8A0FF, 0xFFF4D0};
    private static final int[] DEEP = {0x3C9C40, 0xF0408C, 0xFFB0D4, 0x7CD848}, GOLDEN = {0xFFD040, 0xF0408C, 0xFFF0A0, 0x7CD848};
    private static final double SPREAD = 0.62;
    private static final Vec3 PALM = new Vec3(-5.2, 34.6, -0.6);

    private final int level, path;
    /** 한 단계 강화할 때마다 조금씩 커진다. */
    private final double more;
    private final int count;

    ChildMoves(ChildStage stage) {
        super(stage, 5.4);
        level = look.level();
        path = look.path();
        more = 1 + 0.08 * level + (path == 1 ? 0.25 : 0);
        count = path == 2 ? 5 : 3;
    }

    static int[] colorsOf(levelzombies.child.Act act) {
        return switch (act) {
            case BLOOM -> PINKS;
            case STONE -> STONES;
            case JEST -> JESTS;
            case WRAITH -> SOULS;
            case HOLY -> GLASS;
            default -> SPROUTS;
        };
    }

    @Override
    void draw(double a) {
        switch (stage.act()) {
            case BLOOM -> bloom(a);
            case STONE -> stone(a);
            case JEST -> jest(a);
            case WRAITH -> wraith(a);
            case HOLY -> holy(a);
            case ARROW -> arrow(a);
            default -> guarding(a);
        }
    }

    /** 기술을 쓸 때 등 뒤로 떠오르는 보스의 문양. 문양의 가운데를 돌려준다. */
    private Vec3 emblem(String id, double a, double size, double high, double from, double to, double back) {
        double g = ramp(from, from + 0.4, a) * (1 - ramp(to, to + 0.35, a));
        Vec3 c = me.add(front(yaw).scale(-back)).add(0, high - 6 * (1 - g), 0);
        if (g > 0.03) actor("sign_" + id, sign(a, a), c, 0, yaw, size * g * more * (1 + 0.06 * bump(0.7, 0.82, 0.86, 1.1, a)));
        return up(c, 34 * size);
    }

    private static java.util.function.Consumer<BoneModel> sign(double idle, double act) {
        return bones -> {
            bones.play("idle", (float) idle, true, 1);
            if (bones.has("act")) bones.add("act", (float) act, false, 1);
        };
    }

    private void bloom(double a) {
        Vec3 middle = land(stage.middle), sky = up(middle, 54);
        double g = ramp(0.95, 1.5, a) * (1 - ramp(3.5, 3.9, a)), k = bump(1.35, 1.6, 3, 3.6, a), wide = path == 2 ? 1.5 : 1, turn = toEye(sky);
        gather(meUp(20), a, bump(0.1, 0.3, 0.7, 0.95, a), 50, 36, PINKS);
        helix(me, a * 2, ramp(0.4, 0.95, a), ramp(1.2, 1.5, a), 12, 48, PINKS);
        for (int i = 0; i < 5; i++) comet(meUp(38), sky.add(10 * sin(i * 1.26), 9 * cos(i * 1.26), 0), (a - 0.8 - i * 0.03) / 0.42, new int[]{PINKS[i % 4], WHITE}, 16, (i - 2) * 6, 1);
        if (g > 0.03) actor("sign_bloom", sign(a, Effect.lerp(0, 2.9, clamp((a - 0.95) / 2.9))), up(sky, 6 * (1 - g) - 14), -0.5, turn, 0.56 * g * more * wide * (1 + 0.05 * sin(a * 7) * k));
        burst(sky, a - 1.28, 16, 34, PINKS, 3);
        ChildArts.shower(this, middle, a, k, 230, 56, 1.05 * wide, PINKS);
        for (int i = 0; i < foes(4); i++) for (int j = 0; j < 4; j++) struck(i, a, a - 1.7 - 0.4 * j);
    }

    private void stone(double a) {
        Vec3 c = emblem("stone", a, 0.62, 9, 0.15, 1.75, 17), eyes = me.add(front(yaw).scale(4)).add(0, 27, 0), side = new Vec3(cos(yaw), 0, -sin(yaw));
        double w = bump(0.78, 0.86, 1.45, 1.6, a);
        for (int n = 0; n < (path == 2 ? foes(3) : 1); n++) {
            Vec3 foe = feet(n, a), to = body(n, a);
            for (int s = -1; s < 2; s += 2) {
                Vec3 q = eyes.add(side.scale(1.6 * s));
                if (a > 0.55 && a < 1.7) {
                    light("bloom_star", min(3, (a - 0.55) * 9), q, 13 * bump(0.55, 0.8, 1.3, 1.7, a)).tint(0xC8FFB0);
                    light("bloom_star", min(3, (a - 0.55) * 9), c.add(side.scale(3.4 * s)).add(front(yaw).scale(9)).add(0, -3, 0), 20 * bump(0.6, 0.82, 1, 1.4, a)).tint(0xE8FFD0);
                }
                if (w > 0.02) for (int i = 0; i < 44; i++) {
                    double v = wrap(i / 44.0 + a * 2.6, 1), f = v * 13 + s * PI / 2 - a * 9, r = 0.6 + 2.6 * sin(v * PI);
                    if (v < (a - 0.78) * 6) chip(mix(q, to, v).add(side.scale(r * sin(f))).add(0, r * cos(f), 0), a * 5 + i, f, i, (1.1 + 1.3 * dice(i, 3)) * w * more, STONES[i % 4]);
                }
            }
            for (int i = 0; i < 40; i++) {
                double v = (a - 0.95) * 1.5 - dice(i, 2) * 0.5, q = i * 2.4, r = 11 * (1 - clamp(v)) + 5.6;
                if (v > 0 && v < 1) chip(foe.add(sin(q + v * 4) * r, 30 * dice(i, 5) * v + 1, cos(q + v * 4) * r), v * 5 + i, i, 0, 2.4 * sin(v * PI), STONES[1 + i % 3]);
            }
            pop(to, a - 1.35, 60, 0xD0FFC0);
            double k = a - 3.35;
            if (k > 0 && k < 1.2) for (int i = 0; i < few(70); i++) {
                double q = i * 2.4, s = (8 + 20 * dice(i, 1)) * (1 - exp(-k * 4)), y = max(1, 30 * dice(i, 4) + 42 * dice(i, 6) * k - 70 * k * k), spin = y > 1 ? k : 0;
                chip(foe.add(sin(q) * (4 + s), y, cos(q) * (4 + s)), spin * 7 + i, i, spin * 5, (1.6 + 2.4 * dice(i, 8)) * (1 - ramp(0.75, 1.2, k)), STONES[1 + i % 3]);
            }
        }
    }

    // ---- 깜짝 상자 ----

    private void jest(double a) {
        emblem("jest", a, 0.42, 13, 0.15, 1.2, 15);
        // 규칙(Fights.box)과 같은 자리
        Vec3 first = stage.show.places().size() > 3 ? stage.view.local(stage.show.places().get(3)) : at(0, 0, -48), box = first.scale(0.85);
        double u = clamp((a - 0.72) / 0.42), k = a - 1.14, out = ramp(1.95, 2.05, a), gone = a - 4.05, squash = 1 - 0.2 * bump(0, 0.06, 0.08, 0.26, k);
        Vec3 c = u < 1 ? up(mix(meUp(20), box, u), 24 * sin(u * PI)) : box;
        double z = 0.62 * more * ramp(0.6, 0.8, a) * (gone > 0 ? 1 - ramp(0, 0.18, gone) : 1 + 0.05 * sin(a * 42) * bump(3.6, 3.95, 4, 4.05, a));
        double spring = out > 0 ? 1 + 0.35 * exp(-(a - 1.98) * 3.2) * sin((a - 1.98) * 19) : 0, rattle = bump(1.4, 1.5, 1.85, 1.95, a);
        actor("jack_trickbox", "jack_trickbox_gift", bones -> spring(bones, a, out, spring, rattle), c, u < 1 ? u * CIRCLE : 0, toEye(box) + 0.25, 0.05 * sin(a * 26) * rattle, z / sqrt(squash), z * squash, z / sqrt(squash), 0);
        dust(box, k, 16);
        paper(up(box, 18), a - 1.97, 90, 30, 3);
        paper(up(box, 12), gone, 120, 42 * (path == 2 ? 1.5 : 1), 8);
        pop(up(box, 22), a - 1.97, 60, 0xFFE0A0);
        pop(up(box, 12), gone, 90, 0xFFD0A0);
        if (gone < 0 && out > 0) for (int i = 0; i < 12; i++) {
            double v = wrap(a * 0.7 + i / 12.0, 1), q = i * 2.4 + a, w = sin(v * PI);
            slab(box.add(sin(q) * 13, 6 + 34 * v, cos(q) * 13), a * 4 + i, i, a, 2.2 * w, 0.5 * w, 1.5 * w, JESTS[i % 5]);
        }
    }

    private static void spring(BoneModel bones, double a, double out, double spring, double rattle) {
        bones.bone("crank").rotation[0] = (float) (560 * ramp(1.2, 1.95, a));
        bones.bone("lid").rotation[0] = (float) (-112 * out - 10 * abs(sin(a * 12)) * rattle);
        float shown = (float) max(0.001, out);
        float[] scale = bones.bone("pup").scale;
        scale[0] = scale[2] = shown;
        scale[1] = (float) max(0.001, out * spring);
        for (int i = 0; i < 6; i++) {
            BoneModel.Bone coil = bones.bone("sp" + i);
            coil.rotation[0] = (float) (7 * sin(a * 5.4 - i * 0.5) * out);
            coil.rotation[2] = (float) (9 * sin(a * 4.1 - i * 0.6) * out);
            coil.position[1] = (float) (3.6 * out * spring);
        }
        bones.bone("ph").rotation[2] = (float) (16 * sin(a * 8.2) * out);
        bones.bone("pa0").rotation[2] = (float) ((26 + 30 * sin(a * 11)) * out);
        bones.bone("pa2").rotation[2] = (float) (-(26 + 30 * sin(a * 11)) * out);
    }

    /** 색종이 */
    private void paper(Vec3 o, double k, int count, double power, double seed) {
        if (k <= 0 || k >= 2.2) return;
        double left = 1 - ramp(1.7, 2.2, k);
        for (int i = 0; i < few(count); i++) {
            double q = CIRCLE * dice(i, seed), s = power * (0.25 + dice(i, seed + 1)) * (1 - exp(-k * 3)), y = o.y + power * (0.6 + dice(i, seed + 2)) * (1 - exp(-k * 5)) - 15 * k * k - 5 * k;
            slab(at(o.x + sin(q) * s + 2 * sin(k * 5 + i), max(floor + 0.6, y), o.z + cos(q) * s), k * 8 + i, i + k * 3, k * 6, 2.7 * left, 0.5 * left, 1.7 * left, JESTS[i % 5]);
        }
    }

    // ---- 영혼 손 ----

    private void wraith(double a) {
        emblem("wraith", a, 0.5, 11, 0.15, 1.6, 15);
        gather(meUp(14), a, bump(0.1, 0.25, 0.55, 0.8, a), 34, 26, SOULS);
        int[] earth = {0x5C4030, 0x8A684E, 0x60E8FF};
        for (int n = 0; n < foes(count); n++) {
            double k = a - 0.92 - n * 0.12, rise = 1 - pow(1 - lin(0, 0.3, k), 3), grip = ramp(0.26, 0.5, k), down = ramp(2.55, 3, k);
            if (k < 0 || k > 3.1) continue;
            Vec3 c = feet(n, a);
            for (int j = 0; j < 2; j++) {
                double q = toEye(c) - PI + (j > 0 ? 1.25 : -1.45) + 0.3 * n, big = (j > 0 ? 0.7 : 0.95) * more;
                Vec3 o = c.add(sin(q) * 10.5 * (big + 0.1), mixed(-34, 3, rise) * big - 34 * down + 1.2 * sin(a * 13 + j) * grip, cos(q) * 10.5 * (big + 0.1));
                actor("child_soulhand", "child_soulhand", bones -> clench(bones, a, rise, grip), o, -0.12 * grip, facing(c.subtract(o)), 0.06 * sin(a * 11 + j), big, big, big, 0);
            }
            motes(c, a, bump(0, 0.2, 2.4, 3, k), 26, 12, 44, SOULS);
            boom(up(c, 2), k, 16, 18, earth, n * 3, 0.5, 1);
            if (k < 0.7) for (int i = 0; i < 16; i++) {
                double v = clamp(k * 1.6), q = i * CIRCLE / 16, h = 9 * sin(min(1, v * 1.2) * PI);
                chip(c.add(sin(q) * (6 + 9 * v), h * (0.5 + dice(i, n)), cos(q) * (6 + 9 * v)), k * 8 + i, i, 0, 2.6 * (1 - v), i % 3 > 0 ? 0x7C5A42 : 0x5C9C38);
            }
            for (int j = 0; j < 3; j++) struck(n, a, a - 1.45 - 0.65 * j - 0.1 * n);
        }
    }

    private static void clench(BoneModel bones, double a, double rise, double grip) {
        bones.bone("palm").rotation[0] = (float) (22 * (1 - grip) * rise - 12 * grip);
        for (int i = 0; i < 4; i++) {
            double g = clamp(grip * 1.25 - i * 0.06);
            bones.bone("f" + i + "_0").rotation[0] = (float) (mixed(24, -58, g) + 4 * sin(a * 7 + i));
            bones.bone("f" + i + "_1").rotation[0] = (float) mixed(-12, -54, g);
            bones.bone("f" + i + "_2").rotation[0] = (float) mixed(-8, -34, g);
        }
        bones.bone("t_0").rotation[0] = (float) mixed(20, -66, grip);
        bones.bone("t_1").rotation[0] = (float) mixed(-8, -46, grip);
    }

    // ---- 새벽빛 ----

    private void holy(double a) {
        Vec3 c = emblem("holy", a, 0.72, 10 + 14 * ramp(0.6, 1.2, a), 0.4, 3.1, 13);
        double k = a - 0.95, far = 90 * (path == 2 ? 1.45 : 1);
        gather(meUp(22), a, bump(0.1, 0.3, 0.7, 0.95, a), 46, 34, GLASS);
        if (k < 0) return;
        glowing(c, 0.34 * bump(0, 0.2, 1.7, 2.3, k), 0xFFE0A0, 150);
        // 색유리 조각이 사방으로 퍼져 나간다.
        int rays = 20;
        for (int w = 0; w < 3; w++) for (int r = 0; r < rays; r++) {
            double q = r * CIRCLE / rays + w * 0.15, v = (k - w * 0.34) / 0.8;
            if (v <= 0 || v >= 1.15) continue;
            Vec3 d = front(q);
            for (int i = 0; i < 4; i++) {
                double e = 10 + far * (1 - pow(1 - min(1, v), 1.8)) - i * 7.5;
                if (e < 9) continue;
                double g = (1 - ramp(0.72, 1.15, v)) * (1 - i * 0.15) * more, y = mixed(26, 11 + 6 * (r % 3), min(1, e / 70));
                slab(me.add(d.scale(e)).add(0, y, 0), 0.26 * (1 - min(1, e / 70)), q, a * 4 + r, 0.5 * g, 1.3 * g, 2.6 * g, GLASS[(r + w + i) % 6]);
                leaf(me.add(d.scale(e - 3)).add(front(q + PI / 2).scale(2.6 * sin(i * 2 + a * 6))).add(0, y + 1.5 * cos(i * 2 + a * 6), 0), a * 5 + i, q, a * 4 + r, 0.8 * g, i > 0 ? GLASS[(r + w) % 6] : WHITE);
                for (int s = -1; s < 2; s += 2) leaf(me.add(d.scale(e + 2)).add(front(q + PI / 2).scale(4.5 * s)).add(0, y + 2 * sin(a * 5 + i * s), 0), a * 4 - i, q + s, a * 3 + i, 0.7 * g, GLASS[(r + w + i + s + 6) % 6]);
                if (i == 0 && r % 2 == 0) bud(me.add(d.scale(e + 4)).add(0, y, 0), 0.7 * g, GLASS[(r + w) % 6], a * 8);
            }
        }
        helix(own, a, ramp(0.35, 1.05, k), ramp(2, 2.6, k), 10, 40, GOLDS);
        motes(mix(me, own, 0.5), a, bump(0.2, 0.6, 2, 2.6, k), 44, 32, 44, GLASS);
        boom(meUp(22), k, 40, 40, GLASS, 4, 0.7, 1.5);
        for (int i = 0; i < foes(6); i++) struck(i, a, a - 1.45);
    }

    // ---- 씨앗 화살 ----

    /** 활을 당겼다가 놓는다. */
    private void bow(double a, Vec3 hand, Vec3 way, double size) {
        double g = ramp(0.12, 0.36, a) * (1 - ramp(1.75, 2.05, a)), u = ramp(0.42, 0.95, a) * (1 - ramp(1.2, 1.24, a));
        if (g < 0.03) return;
        thing("child_vinebow", "pull", u, false, hand, 0, yaw, 0, 0.62 * size * g);
        Vec3 nock = hand.subtract(way.scale((9.5 + 13 * u) * 0.62 * size));
        if (a <= 0.36 || a >= 1.2) return;
        double shown = 0.78 * size * ramp(0.36, 0.5, a);
        rod("child_seedarrow", nock, way, shown);
        if (path == 2 && a > 0.4) for (int w = -2; w < 3; w++) if (w != 0) rod("child_seedarrow", nock, way.add(w * 0.13 * way.z, 0.02, -w * 0.13 * way.x), 0.6 * ramp(0.4, 0.8, a));
    }

    private void fly(Vec3 from, Vec3 to, double u, double size, double high, int[] C, int count, double wild, boolean spins) {
        if (u <= 0 || u > 1.6) return;
        java.util.function.DoubleFunction<Vec3> way = v -> up(mix(from, to, v), high * sin(clamp(v) * PI));
        if (u < 1) {
            Vec3 p = way.apply(u), d = way.apply(u + 0.02).subtract(p).normalize();
            rod("child_seedarrow", p.subtract(d.scale(20 * size)), d, size);
            if (spins) for (int i = 0; i < 26; i++) {
                double v = u - i * 0.018, q = i * 0.8 + u * 22 + (i % 2) * PI;
                if (v > 0) leaf(way.apply(v).add(0, 5.5 * size * sin(q), 5.5 * size * cos(q)), u * 9 + i, i, q, (1.15 - i * 0.035) * size, C[i % C.length]);
            }
        }
        for (int i = 1; i < count; i++) {
            double v = u - i * 0.035;
            if (v > 0 && v < 1) leaf(way.apply(v).add(wild * sin(i * 2.4), wild * cos(i * 1.7) - 4 * (u - v), wild * sin(i * 4.1)), u * 8 + i, i, u * 5, size * (1.15 - i / (double) count), C[i % C.length]);
        }
    }

    private void arrow(double a) {
        int[] C = level < 2 ? SPROUTS : level < 3 ? DEEP : GOLDEN;
        Vec3 goal = body(0, a), hand = held(stage.model(), "bow", a, me, yaw, stage.size, "fo-1", PALM), from = me.add(front(yaw).scale(9)).add(0, 21, 0), way = goal.subtract(from).normalize();
        double k = a - 1.2;
        gather(hand, a, bump(0.05, 0.15, 0.4, 0.6, a), 16 + 8 * level, 14 + 4 * level, C);
        if (a < 2.4) bow(a, hand, way, path == 1 ? 1.35 : 1 + 0.06 * level);
        if (path == 1) {
            // 커다란 화살이 줄지어 선 적을 꿰뚫는다.
            Vec3 end = from.add(way.scale(230));
            if (a < 1.2) helix(me, a * 2, ramp(0.3, 1, a), 0, 13, 46, C);
            fly(from, end, k / 0.34, 1.45, 0, C, 24, 3.4, true);
            for (int i = 0; i < foes(6); i++) sprout(body(i, a), k - 0.2, 1.45, C, i, 1.7);
            if (k > 0 && k < 1.2) for (int q = 0; q < 60; q++) {
                double w = q / 60.0, on = k - w * 0.3;
                if (on > 0) leaf(mix(from, end, w).add(0, 6 * sin(q * 1.1 + a * 3) * (1 + on), 6 * cos(q * 1.1 + a * 3) * (1 + on)), on * 6 + q, q, on * 4, 1.05 * (1 - ramp(0.35, 0.9, on)), C[q % 4]);
            }
            struck(0, a, k - 0.2);
            return;
        }
        for (int i = 0; i < (path == 2 ? foes(5) : 1); i++) {
            Vec3 to = body(i, a);
            fly(from, to, (k - 0.01 * i) / 0.3, path == 3 ? SPREAD : 0.78 + 0.05 * level, 3, C, 14 + 5 * level, 1.6 + 0.5 * level, false);
            sprout(to, k - 0.3, 1 + 0.22 * level, C, i, 2);
            if (level > 0) for (int s = -1; s < 2; s += 2) sprout(feet(i, a).add(5, 1, 9 * s), k - 0.36, 0.8, C, s, 2);
            struck(i, a, k - 0.3);
        }
    }

    // ---- 잎 방패 ----

    private void guarding(double a) {
        double g = ramp(0.62, 1.3, a), left = 1 - ramp(4.2, 4.8, a);
        Vec3 c = me.add(front(yaw).scale(12)).add(0, 17, 0);
        gather(c, a, bump(0.2, 0.4, 0.8, 1.1, a), 36, 26, SPROUTS);
        thing("child_leafguard", "open", g, false, c, 0, yaw, 0.06 * sin(a * 3), 0.92 * more * left);
        burst(c, a - 1, 8, 22, SPROUTS, 3);
        if (path == 2) helix(own, a, ramp(1, 1.6, a), ramp(3.4, 4, a), 11, 40, SPROUTS);
        if (look.form() == Form.TREE) motes(me, a, bump(1, 1.3, 3.6, 4.4, a), 16, 14, 40, SPROUTS);
    }
}
