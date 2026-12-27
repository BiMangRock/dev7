package levelzombies.client.fx;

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

/** 히든 기술 여섯. 때는 규칙(Secrets)과 같다. */
final class ChildSecrets extends ChildStage.Piece {
    static final int[] GHOSTS = {0xC8E6FF, 0xFFFFFF, 0xFFD8F0, 0xA8CCFF}, HOLY = {0xFFD848, 0xFFC4DC, 0xFFFFFF, 0xFF94C4}, CLOCK = {0x8CE0F0, 0xE8FCFF, 0xB8A4FF, 0xFFE8A0}, MOONS = {0xFFF4C0, 0xB8C8FF, 0xFFFFFF, 0xD8B8FF};
    private static final double STOP = 1.9, GO = 5.9, MOON_ENDS = 10.8, DRAW = 1.55, DONE = 3.05;
    private static final int[][] CRATERS = {{3, 3}, {6, 5}, {4, 7}, {7, 2}, {3, 4}, {6, 6}};

    /** 주문이 시작될 때 아이가 보던 각도 */
    private final double first;

    ChildSecrets(ChildStage stage) {
        super(stage, switch (stage.act()) {
            case MOON -> MOON_ENDS + 0.8;
            case GODDESS, TIME -> 8.2;
            case PETAL -> 6;
            case TOGETHER -> 5.6;
            default -> 4.6;
        });
        first = stage.yaw();
    }

    static int[] colorsOf(ChildStage stage) {
        return switch (stage.act()) {
            case GHOST -> GHOSTS;
            case GODDESS -> HOLY;
            case TIME -> CLOCK;
            case MOON -> MOONS;
            default -> stage.colors;
        };
    }

    @Override
    void draw(double a) {
        switch (stage.act()) {
            case GHOST -> friend(a);
            case GODDESS -> goddess(a);
            case TIME -> time(a);
            case PETAL -> petal(a);
            case MOON -> moon(a);
            default -> together(a);
        }
    }

    /** 남겨진 꽃이 피었다가, 그 자리에 떠난 아이가 나타난다. */
    private void friend(double a) {
        Vec3 there = at(cos(first), 0, -sin(first)).scale(25.6), ground = land(there);
        double form = ramp(1.4, 2.2, a);
        actor("child_flower_left", "child_flower_left_all", bones -> bones.play("open", (float) (0.999 * ramp(0.3, 1.2, a) * bones.length("open")), false, 1), ground, 0, toEye(ground), 0, open(a), open(a), open(a), 0);
        gather(up(there, 18), a, bump(0.6, 1, 1.9, 2.3, a), 110, 40, GHOSTS);
        helix(there, a, ramp(1, 1.9, a), ramp(2.2, 2.9, a), 11, 44, GHOSTS);
        motes(there, a, form * (1 - ramp(3.6, 4.4, a)), 34, 11, 44, GHOSTS);
        glowing(up(there, 18), 0.34 * form * (1 - ramp(3, 4.4, a)), 0xB8D8FF, 66);
        burst(up(there, 18), a - 1.5, 14, 34, GHOSTS, 3);
        for (int i = 0; i < 3; i++) comet(meUp(34), up(ground, 10), (a - 0.1 - 0.1 * i) / 0.5, GHOSTS, 16, (i - 1) * 8);
    }

    private static double open(double a) {
        return 0.62 * ramp(0.1, 0.5, a) * (1 - ramp(1.5, 2, a));
    }

    /** 거대한 클로리스가 등 뒤에 나타나 꽃잎 폭풍을 부른다. */
    private void goddess(double a) {
        Vec3 middle = land(stage.middle), back = front(first).scale(-1), D = land(back.scale(54).add(cos(first) * 8, 0, -sin(first) * 8));
        double born = ramp(1, 2, a), bye = ramp(6.6, 7.6, a), blow = bump(2.3, 2.9, 5.1, 5.6, a), k = a - 5.5;
        gather(up(D, 50), a, bump(0.5, 0.9, 1.8, 2.2, a), 150, 90, HOLY);
        for (int i = 0; i < 6; i++) comet(meUp(34), D.add(18 * sin(i), 50 + 20 * cos(i * 2), 0), (a - 0.8 - i * 0.05) / 0.5, HOLY, 26, (i - 2.5) * 8, 1.2);
        if (born > 0.02 && bye < 0.98) {
            glowing(up(D, 62), 0.36 * born * (1 - bye), 0xFFE0A0, 230);
            actor("chloris_goddess", "chloris_goddess", bones -> {
                if (a > 1.7 && a < 6.1) bones.play("raise", (float) (a - 1.7), false, 1);
                else bones.play("idle", (float) a, true, 1);
            }, up(D, 3 * sin(a * 1.3)), 0, facing(middle.subtract(D)), 0, 1.12, 1.12, 1.12, a < 3 ? 1 - born : bye);
        }
        swarm(middle, a, blow, 420, 84, 78, HOLY, 1.15, 1.5);
        if (blow > 0.1) for (int i = 0; i < 3; i++) for (int j = 0; j < 46; j++) {
            double v = j / 46.0, q = a * 5 + i * CIRCLE / 3 + v * 5, r = (10 + 60 * v) * (0.6 + 0.4 * blow);
            leaf(middle.add(sin(q) * r, 2 + 66 * v, cos(q) * r), a * 8 + j, q, a * 3, 1.5 * blow * (1 - 0.3 * v), HOLY[(i + j) % 4]);
        }
        thing("child_petalshell", "open", k < 0 ? 0.999 * (1 - ramp(4.7, 5.35, a)) : 0.999 * ramp(0, 0.45, k), false, middle, 0, 0.3 + 0.5 * ramp(4, 5.5, a), 0,
                1.72 * ramp(4, 4.6, a) * (1 - ramp(0.7, 1.15, k)) * (1 + 0.04 * sin(a * 40) * bump(5.2, 5.4, 5.45, 5.5, a)));
        burst(up(middle, 26), k, 60, 130, HOLY, 5);
        boom(up(middle, 26), k, 190, 140, HOLY, 9, 1.1, 2.2, 0.9);
        pop(up(middle, 30), k, 260, 0xFFF0C0);
        for (int i = 0; i < foes(6); i++) {
            for (double h : new double[]{2.8, 3.4, 4, 4.6}) struck(i, a, a - h);
            struck(i, a, a - 5.55);
        }
    }

    /** 하늘에 뜬 꽃 시계가 멈추면 적도 꽃잎도 멈춘다. */
    private void time(double a) {
        // 멈춘 동안에는 이 시각도 멈춘다.
        double still = a < STOP ? a : a < GO ? STOP : a - GO + STOP, g = ramp(0.6, 1.4, a) * (1 - ramp(GO, GO + 0.5, a));
        Vec3 middle = land(stage.middle), c = up(middle, 58);
        double turn = toEye(c);
        Vec3 X = at(-cos(turn), 0, sin(turn)), out = front(turn);
        thing("child_petalshell", "open", 0.999 * ramp(0.7, 1.5, a), false, c.subtract(out.scale(5)), -PI / 2, turn, 0, 0.46 * g);
        for (int i = 0; i < 12; i++) {
            double q = i * CIRCLE / 12, z = ramp(0.8 + i * 0.05, 1.1 + i * 0.05, a) * (1 - ramp(GO, GO + 0.4, a)), e = (i % 3 > 0 ? 1.5 : 2.3) * z;
            if (z < 0.05) continue;
            Vec3 p = c.add(X.scale(sin(q) * 30)).add(0, cos(q) * 30, 0);
            for (int n = 0; n < 5; n++) {
                double w = n * CIRCLE / 5 + q;
                int color = i % 3 > 0 ? n % 2 > 0 ? 0x90E0F4 : 0xB8F0FC : n % 2 > 0 ? 0xFFD860 : 0xFFE890;
                slab(p.add(X.scale(sin(w) * 1.7 * e)).add(0, cos(w) * 1.7 * e, 0), 0, turn, w, 1.9 * e, 2.2 * e, 0.7 * e, color);
            }
            slab(p.add(out.scale(0.6)), 0, turn, 0.4, 1.5 * e, 1.5 * e, e, WHITE);
            for (int j = 0; j < 4; j++) {
                double w = q + (j + 1) * CIRCLE / 60;
                slab(c.add(X.scale(sin(w) * 30)).add(0, cos(w) * 30, 0), 0, turn, 0, 1.3 * z, 1.3 * z, 1.3 * z, 0xE8FCFF);
            }
        }
        // 바늘
        double spin = a < STOP ? 13 * (1 - sqrt(1 - clamp(a / STOP))) : a < GO ? 13 + 0.05 * sin(a * 24) * bump(STOP, STOP + 0.02, STOP + 0.1, STOP + 0.5, a) : 13 + 9 * (a - GO);
        for (int h = 0; h < 2; h++) {
            double w = h == 0 ? spin : spin / 12 + 1, length = h == 0 ? 22 : 15;
            int n = h == 0 ? 13 : 9;
            for (int j = 0; j < n; j++) {
                double r = length * (j + 0.5) / n;
                boolean end = j > n - 3;
                double size = (end ? 3.6 : 2.5) * g;
                slab(c.add(out.scale(15)).add(X.scale(sin(w) * r)).add(0, cos(w) * r, 0), 0, turn, 0, size, size, size, end ? WHITE : h == 0 ? 0x3C6CC0 : 0x7848B0);
            }
        }
        for (int i = 0; i < few(190); i++) {
            double v = wrap(dice(i, 6) + still * 0.35, 1), q = i * 2.4 + still * 0.7, r = 10 + 110 * sqrt(dice(i, 9));
            leaf(middle.add(sin(q) * r, 58 * (1 - v) + 2, cos(q) * r), still * 3 + i, i, still, 0.85 * ramp(0.7, 1.4, a) * (1 - ramp(GO + 0.8, GO + 1.8, a)) * min(1, 6 * v), CLOCK[i % 4]);
        }
        pop(c, a - STOP, 240, 0xC8F4FF);
        pop(c, a - GO, 240, WHITE);
        if (a > STOP && a < GO) glowing(c, 0.24, 0x90E0F8, 150);
        for (int i = 0; i < foes(6); i++) {
            // 멈춘 적 둘레에는 꽃잎이 허공에 걸려 있다.
            if (a > STOP && a < GO + 0.1) for (int j = 0; j < 10; j++) {
                double q = j * CIRCLE / 10 + i;
                leaf(feet(i, a).add(sin(q) * 10, 6 + 20 * dice(j, i), cos(q) * 10), j, q, i, 0.75, CLOCK[j % 4]);
            }
            burst(body(i, a), a - GO - 0.06 - 0.05 * i, 9, 26, join(CLOCK, colors), i);
            struck(i, a, a - GO - 0.05 * i);
        }
    }

    /** 커다란 꽃이 주인을 감쌌다가 활짝 피며 적을 밀어낸다. */
    private void petal(double a) {
        int[] C = join(colors, WHITE);
        double shut = ramp(0.05, 0.35, a), open = a - 1.45;
        for (int i = 0; i < 5; i++) comet(meUp(20), ownUp(18), (a - 0.03 * i) / 0.35, C, 14, (i - 2) * 9, 1.1);
        if (open < 0.8) {
            double part = open < 0 ? 0.55 * (1 - shut) + 0.03 * abs(sin(a * 9)) : ramp(0, 0.4, open);
            thing("child_petalshell", "open", 0.999 * part, false, land(own), 0, 0.3, 0, 1.02 * (0.4 + 0.6 * shut) * (1 - ramp(0.5, 0.8, open)));
            glowing(ownUp(22), 0.34 * shut * (1 - ramp(0.3, 0.8, open)), 0xFFF0D0, 120);
            helix(own, a * 1.6, shut, ramp(0, 0.5, open), 25, 58, C);
        }
        burst(ownUp(22), open, 46, 84, C, 4);
        pop(ownUp(22), open, 210, 0xFFF4D8);
        motes(own, a, bump(1.45, 1.75, 4, 5.4, a), 44, 18, 48, C);
        for (int i = 0; i < 5; i++) heart(ownUp(44 + 3 * sin(a * 3)).add(cos(toEye(own)) * (i - 2) * 6, 0, -sin(toEye(own)) * (i - 2) * 6), 0.7 * bump(1.5 + 0.12 * i, 1.7 + 0.12 * i, 3.4, 3.8, a), toEye(own));
    }

    /** 커다란 보름달이 뜨고 둘레에 달빛 꽃밭이 핀다. */
    private void moon(double a) {
        double g = ramp(0.4, 1.5, a), off = 1 - ramp(MOON_ENDS, MOON_ENDS + 0.6, a);
        Vec3 c = front(first).scale(150).add(0, mixed(20, 118, g), 0);
        double turn = toEye(c);
        Vec3 X = at(cos(turn), 0, -sin(turn));
        if (g > 0.02) {
            for (int i = 0; i < 10; i++) for (int j = 0; j < 10; j++) {
                if (Math.hypot(i - 4.5, j - 4.5) > 5.1) continue;
                boolean crater = false;
                for (int[] spot : CRATERS) crater |= spot[0] == i && spot[1] == j;
                slab(c.add(X.scale((i - 4.5) * 5.6)).add(0, (j - 4.5) * 5.6, 0), 0, turn, 0, 5.7 * off, 5.7 * off, 4, crater ? 0xE0D4A0 : (i + j) % 3 > 0 ? 0xFFF8DC : 0xFFF0C4);
            }
            glowing(c, 0.5 * g * off, 0xD8D8FF, 190);
        }
        int count = max(70, few(190));
        for (int i = 0; i < count; i++) {
            double r = 9 + 128 * sqrt(i / (double) count), q = i * 2.4, k = ramp(0, 0.6, a - 1 - r * 0.01) * off, s = 0.8 + 0.7 * dice(i, 3), h = (5 + 6 * dice(i, 4)) * k, sway = 0.8 * sin(a * 1.6 + i);
            if (k < 0.03) continue;
            Vec3 p = land(at(sin(q) * r, 0, cos(q) * r));
            slab(p.add(sway * 0.4, h / 2, 0), 0, i, 0.05 * sway, 0.7, h, 0.7, 0x4C9C70);
            slab(p.add(1.4 * k, h * 0.35, 0), 0, i, 0.5, 2.6 * k, 0.5, 1.3 * k, 0x64BC84);
            bloom(p.add(sway, h + 0.6, 0), 0.25, i, 0.1 * sway, 1.05 * s * k, MOONS[i % 4]);
            if (i % 9 == 0) glowing(up(p, h + 2), 0.3 * k, 0xC8D0FF, 26);
        }
        motes(land(Vec3.ZERO), a, ramp(1.3, 2, a) * off, 110, 110, 52, MOONS);
        for (int i = 0; i < foes(6) && stage.count() > 0; i++) for (int j = 0; j < 12; j++) {
            double q = j * CIRCLE / 12 + a * 0.8, z = ramp(1.5, 2.2, a) * off;
            leaf(feet(i, a).add(sin(q) * 8, 5 + 3 * sin(j * 2 + a), cos(q) * 8), a + j, q, 0, 0.8 * z, MOONS[j % 4]);
        }
        helix(own, a, ramp(1.8, 2.8, a), ramp(MOON_ENDS - 0.8, MOON_ENDS, a), 11, 42, MOONS);
    }

    // ---- 둘이서 한 송이 ----

    /** 꽃 모양을 그리는 선 */
    private static Vec3 outline(Vec3 c, Vec3 X, double q) {
        double r = 46 * (0.24 + 0.76 * abs(sin(q * 2.5)));
        return c.add(X.scale(sin(q) * r)).add(0, cos(q) * r, 0);
    }

    /** 주인과 아이의 꽃잎이 공중에서 반쪽씩 그어 커다란 꽃 한 송이를 만든다. */
    private void together(double a) {
        int[] C = join(colors, WHITE);
        Vec3 middle = land(stage.middle), c = up(middle, 58);
        double turn = toEye(c), dv = clamp((a - DRAW) / (DONE - DRAW)) * PI, fade = 1 - ramp(DONE + 0.25, DONE + 0.55, a), k = a - DONE - 0.25;
        Vec3 X = at(cos(turn), 0, -sin(turn));
        gather(ownUp(18), a, bump(0.1, 0.3, 0.8, 1, a), 40, 30, C);
        gather(meUp(18), a, bump(0.1, 0.3, 0.8, 1, a), 40, 30, C);
        for (int w = 0; w < 2; w++) {
            double from = w * PI;
            Vec3 start = w == 0 ? meUp(20) : ownUp(22);
            comet(start, outline(c, X, from), (a - 0.95) / (DRAW - 0.95), C, 14, w == 0 ? 10 : -10, 1.4);
            for (int i = 0; i < 95; i++) {
                double v = i / 95.0 * PI;
                if (v > dv) break;
                Vec3 p = outline(c, X, v + from);
                double z = fade * (1 + 0.8 * bump(0, 0.03, 0.05, 0.2, (dv - v) / PI));
                leaf(p, i, turn, a * 2 + i, 1.7 * z, C[i % C.length]);
                leaf(mix(p, c, 0.13).add(sin(i * 3), cos(i * 2), 1), i * 2, i, a, 1.15 * z, C[(i + 2) % C.length]);
                chip(p, 0, turn, i, 3.2 * z, i % 3 > 0 && w > 0 ? 0xFFF4F8 : C[1]);
                if (i % 6 == 0) bloom(p, -PI / 2, turn, 0, 0.8 * z, C[i % C.length]);
            }
            if (dv > 0 && dv < PI) bud(outline(c, X, dv + from), 1.6, WHITE, a * 14);
        }
        double fill = ramp(DONE - 0.35, DONE + 0.05, a) * fade;
        if (fill > 0.02) for (int i = 0; i < few(260); i++) {
            double m = sqrt(dice(i, 2)) * 0.92;
            leaf(mix(c, outline(c, X, dice(i, 1) * CIRCLE), m * fill).add(0, 0, 2 * sin(i)), i + a, i, a, 1.25 * fill, C[(int) (m * 4.2 + dice(i, 5)) % C.length]);
        }
        burst(c, k, 60, 90, C, 6);
        boom(c, k, 170, 130, C, 3, 1.1, 2, 0.5);
        pop(c, k, 260, 0xFFF4E0);
        // 떨어지는 꽃잎이 적을 벤다.
        for (int i = 0; i < foes(6); i++) {
            for (double h : new double[]{2, 2.6, 3.33}) {
                struck(i, a, a - h);
                comet(c, body(i, a), (a - h + 0.25) / 0.25, C, 4, (i % 2 > 0 ? 9 : -9), 1, 14);
            }
            boom(body(i, a), a - 3.33, 20, 36, C, i);
        }
        Vec3 palms = up(mix(me, own, 0.5), 32);
        burst(palms, a - 4.3, 12, 24, C, 2);
    }
}
