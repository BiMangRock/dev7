package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인이 함께 쓰는 소품: 숫자, 무기, 부적, 자물쇠, 사슬, 시계 */
final class GrimProps {
    static final double TAU = Math.PI * 2;
    static final int PINK = 0xFF3D9A, GOLD = 0xFFD050, RED = 0xFF2A24;
    private static final int INK = 0xC81C1C;
    static final int[] PAPER = {0xF4CC50, 0xFFE690};
    /** 거울이 내는 세 빛 */
    static final int[] PRISM = {0x28E0F0, 0xFF4AB0, 0xFFE040};
    private static final String[] DIGITS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001", "111100111001111", "111100111101111",
            "111001010010010", "111101111101111", "111101111001111"};
    private static final String[] GLYPHS = {"01110100011010110001011100010000100", "11111001000111000100010001000111110", "10001010100010001110001000101010001",
            "00100011101010100100011100010011111", "11011010100111000100011101010111011", "01110000100010011111001000100001110"};

    private GrimProps() {
    }

    private interface Block {
        void put(double x, double y, double z, double wide, double high, double deep, int color, boolean glows);
    }

    /** at에서 twist만큼 돌고 size배로 커진 좌표에 놓는 붓 */
    private static Block block(Wear w, Vec3 at, Twist twist, double size) {
        return (x, y, z, wide, high, deep, color, glows) -> {
            Vec3 place = at.add(twist.at(x * size, y * size, z * size));
            if (glows) w.lit(place, wide * size, high * size, deep * size, color, twist);
            else w.box(place, wide * size, high * size, deep * size, color, twist);
        };
    }

    static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** at에 놓은 것이 보는 사람을 향하는 회전 */
    static Twist face(Wear w, Vec3 at) {
        Vec3 eye = w.inside(w.painter.camera()).subtract(at);
        return Twist.turn(Math.atan2(eye.x, eye.z)).then(q(-Math.atan2(eye.y, Math.sqrt(eye.x * eye.x + eye.z * eye.z)), 0, 0));
    }

    /** 늘 보는 사람을 향하는 숫자 */
    static void number(Wear w, Vec3 at, int value, double size, int color) {
        String text = String.valueOf(Math.max(0, value));
        Twist turn = face(w, at);
        int wide = text.length() * 4 - 1;
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < text.length(); i++) {
                String digit = DIGITS[text.charAt(i) - '0'];
                for (int k = 0; k < 15; k++) {
                    if (digit.charAt(k) != '1') continue;
                    Vec3 place = at.add(turn.at((i * 4 + k % 3 - (wide - 1) / 2.0) * size, (2 - k / 3) * size, layer * 0.4 * size));
                    if (layer == 0) w.box(place, size * 1.7, size * 1.7, size * 0.5, 0x120A10, turn);
                    else w.lit(place, size, size, size * 0.5, color, turn);
                }
            }
        }
    }

    /** 튀어 올랐다가 사라지는 숫자 */
    static void pop(Wear w, Vec3 at, int value, double age, int color, double size) {
        if (age < 0 || age > 0.75) return;
        double k = age < 0.08 ? age / 0.08 : 1 - Strokes.ramp(0.5, 0.75, age);
        if (k > 0.05) number(w, at.add(0, age * 9, 0), value, size * k, color);
    }

    /** 무기. +Y가 날 끝이다. index는 검, 도끼, 활, 창, 마법의 차례. dim이면 빛을 잃은 모습 */
    static void gear(Wear w, int index, Vec3 at, Twist twist, double size, boolean dim) {
        Block plain = block(w, at, twist, size);
        Block b = !dim ? plain : (x, y, z, wide, high, deep, color, glows) -> plain.put(x, y, z, wide, high, deep, shade(color, 0.6, 0x2A2A38), false);
        switch (index) {
            case 0 -> {
                b.put(0, -1.6, 0, 1.1, 3.4, 1.1, 0x5A3A20, false);
                b.put(0, -3.6, 0, 1.6, 1.2, 1.6, 0xD8A030, false);
                b.put(0, 0.5, 0, 1.6, 1, 5, 0xD8A030, false);
                for (int i = 0; i < 6; i++) {
                    b.put(0, 2 + i * 2, -0.6, 0.7, 2, 1.4, 0x4CC8C4, false);
                    b.put(0, 2 + i * 2, 0.6, 0.7, 2, 1.2, 0xB8FFF8, false);
                }
                b.put(0, 13.8, 0, 0.7, 1.6, 1.2, 0xE8FFFF, false);
            }
            case 1 -> {
                b.put(0, 4, 0, 1, 15, 1, 0x7A5230, false);
                b.put(0, 9.6, 2.6, 0.9, 5.6, 3.6, 0xA8B4C0, false);
                b.put(0, 9.6, 4.8, 0.8, 7.4, 1.2, 0xF0F6FA, false);
                b.put(0, 9.6, -1.4, 1, 2.6, 2, 0x74808C, false);
            }
            case 2 -> {
                double[][] arc = {{0, 2.6, 4}, {3, 2, 3}, {-3, 2, 3}, {5.4, 0.8, 2.6}, {-5.4, 0.8, 2.6}, {7, -0.6, 1.6}, {-7, -0.6, 1.6}};
                for (double[] one : arc) b.put(0, one[0], one[1], 0.9, one[2] + 0.6, 2, 0x9A6A3A, false);
                b.put(0, 0, -0.9, 0.3, 14, 0.3, 0xF0F0F0, false);
                b.put(0, 0, 1.6, 0.5, 0.5, 9, 0xE0D0A8, false);
                b.put(0, 0, 6.6, 1, 1, 1.6, 0xE8F0F4, false);
            }
            case 3 -> {
                b.put(0, 3, 0, 0.9, 17, 0.9, 0x3A8078, false);
                b.put(0, 12.4, 0, 0.9, 4, 1.2, 0x7AF0DC, false);
                for (int side = -1; side <= 1; side += 2) b.put(0, 11.6, side * 2, 0.8, 3.4, 0.8, 0x7AF0DC, false);
                b.put(0, 10, 0, 0.9, 1, 5, 0x58C8B8, false);
            }
            case 4 -> {
                b.put(0, 3, 0, 1, 13, 1, 0x5A3A6A, false);
                b.put(0, 11, 0, 3, 3, 3, 0xB070FF, true);
                b.put(0, 8.8, 0, 2.4, 1, 2.4, 0xD8A030, false);
            }
            default -> b.put(0, 2, 0, 3, 4, 3, 0xC09070, false);
        }
    }

    /** 붉은 글자를 쓴 노란 부적. 앞이 +Z다. */
    static void talisman(Wear w, Vec3 at, Twist twist, double size, int index) {
        Block b = block(w, at, twist, size);
        b.put(0, 0, 0, 4, 7.4, 0.3, PAPER[index % 2], false);
        if (!w.near) return;
        String glyph = GLYPHS[(index + 2) % 6];
        for (int side = -1; side <= 1; side += 2) {
            for (int y = -1; y <= 1; y += 2) b.put(0, y * 3.2, side * 0.2, 3.4, 0.4, 0.2, INK, false);
            for (int i = 0; i < 35; i++) if (glyph.charAt(i) == '1') b.put((i % 5 - 2) * 0.56, (3 - i / 5) * 0.7, side * 0.2, 0.56, 0.7, 0.2, INK, false);
        }
    }

    /** open이 1이면 고리가 들려 있다. */
    static void padlock(Wear w, Vec3 at, Twist twist, double size, double open) {
        Block b = block(w, at, twist, size);
        b.put(0, 0, 0, 5, 4.2, 2, 0xB88C30, false);
        b.put(0, 1.9, 0, 5.2, 0.7, 2.2, 0xFFE08C, false);
        b.put(0, -1.8, 0, 5.2, 0.6, 2.2, 0x7A5418, false);
        b.put(0, 0.2, 1.1, 1.2, 1.2, 0.3, 0x140C06, false);
        b.put(0, -0.6, 1.1, 0.6, 1.2, 0.3, 0x140C06, false);
        b.put(0, 0.2, 1.25, 0.5, 0.5, 0.2, 0xFF4020, true);
        double up = open * 2;
        b.put(-1.5, 3 + up, 0, 0.8, 2.2, 0.9, 0x747E8E, false);
        b.put(1.5, 3 + up, 0, 0.8, open > 0 ? 1.2 : 2.2, 0.9, 0x747E8E, false);
        b.put(0, 4.2 + up, 0, 3.8, 0.8, 0.9, 0xA2ACBA, false);
    }

    /** 늘어진 사슬. sag는 가운데가 처진 깊이 */
    static void chain(Wear w, Vec3 from, Vec3 to, int count, double sag, double size, int color) {
        Vec3 last = from;
        for (int i = 1; i <= count; i++) {
            double u = i / (double) count;
            Vec3 now = from.lerp(to, u).add(0, -sag * sin(u * PI), 0), way = now.subtract(last);
            if (way.length() > 0.01) {
                boolean flat = i % 2 > 0;
                w.box(last.add(now).scale(0.5), (flat ? 1.5 : 0.5) * size, (flat ? 0.5 : 1.5) * size, way.length() + 0.3, i % 3 > 0 ? color : shade(color, 0.3, 0xFFFFFF), Twist.along(way));
            }
            last = now;
        }
    }

    // ---- 바닥과 하늘 ----

    private static int star(Wear.Cell cell) {
        double k = cell.chance() + cell.id() * 0.13;
        return k % 1 > 0.93 ? new int[]{0xFFFFFF, 0xFF9AD0, 0x9AB8FF}[cell.id() % 3] : 0;
    }

    /** 별이 비치는 검은 바닥 */
    static void abyss(Wear w, double radius, double t) {
        w.plot(41, radius, 6, cell -> {
            if (cell.far() > 1 || cell.far() > 0.88 && cell.chance() < 0.35) return;
            int star = star(cell);
            if (cell.far() > 0.86) w.gleam(cell, 0.5 + 0.3 * sin(t * PI + cell.chance() * 6), cell.chance() > 0.7 ? 0xFFB0DC : PINK);
            else if (star != 0 && sin(t * PI + cell.chance() * 40) > -0.4) w.gleam(cell, 0.4, star);
            else w.tile(cell, 0.3, new int[]{0x0A0916, 0x100E20, 0x07060F}[cell.id() % 3]);
        });
        w.ember(radius * 2.8, PINK, 0.45);
    }

    /** 검은 해. 테두리만 타오른다. */
    static void eclipse(Wear w, Vec3 at, double radius, double t, double rim) {
        double step = w.near ? 1.5 : 3;
        for (double y = -radius; y <= radius; y += step) {
            for (double x = -radius; x <= radius; x += step) {
                if (Math.sqrt(x * x + y * y) < radius - 0.4) w.box(at.x + x, at.y + y, at.z, step + 0.02, step + 0.02, 0.6, dice(Math.floor(x * 7), Math.floor(y * 5)) > 0.94 ? 0x8A7AB8 : 0x07060E, Twist.NONE);
            }
        }
        int count = (int) (radius * (w.near ? 4 : 2));
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count, flame = 1 + 0.9 * Math.pow(0.5 + 0.5 * sin(a * 5 + t * PI), 3) + 0.5 * sin(a * 11 - t * PI);
            w.lit(at.x + cos(a) * (radius + 0.3), at.y + sin(a) * (radius + 0.3), at.z + 0.1, 1.8 * rim, w.near ? 1.7 : 3.4, 0.9, 0xFFF0FA, Twist.lean(a));
            w.lit(at.x + cos(a) * (radius + 1.2 + flame * 0.9), at.y + sin(a) * (radius + 1.2 + flame * 0.9), at.z - 0.1, 1 + flame * 2, w.near ? 1 : 2, 0.7, i % 3 > 0 ? PINK : 0xFF8AC4, Twist.lean(a));
        }
        w.halo(at.x, at.y, at.z - 1, radius * 5.4, PINK, 0.55 * rim);
    }

    /** 금 간 거울 바닥 */
    static void mirror(Wear w, double radius, double t) {
        w.plot(47, radius, 5.4, cell -> {
            if (cell.far() > 1) return;
            double shine = wrap((cell.worldX() + cell.worldZ() * 0.5) * 0.06 - t * 0.25 + cell.id() * 0.17);
            if (cell.edge() < 0.75) w.gleam(cell, 0.16, PRISM[cell.id() % 3]);
            else w.tile(cell, 0.25 + 0.35 * dice(cell.id(), 6), shine < 0.12 ? 0xFFFFFF : new int[]{0x8C9CC8, 0xA4B4DC, 0x7888B4}[cell.id() % 3]);
        });
        w.ember(radius * 2.4, 0x8AB0FF, 0.32);
    }

    interface Paint {
        /** 칸의 색. 음수면 빛나는 색을 뒤집어 적은 것 */
        int of(double part, int index);
    }

    private static int glow(int color) {
        return ~color;
    }

    /** 바닥에 누운 고리 */
    private static void ring(Wear w, double radius, int count, double wide, double high, Paint paint) {
        for (int i = 0; i < count; i++) {
            double a = (i + 0.5) * TAU / count;
            int color = paint.of(i / (double) count, i);
            Vec3 at = v(sin(a) * radius, high / 2 + 0.06, -cos(a) * radius);
            if (color < 0) w.lit(at, radius * TAU / count * 0.93, high, wide, ~color, Twist.turn(-a));
            else w.box(at, radius * TAU / count * 0.93, high, wide, color, Twist.turn(-a));
        }
    }

    static int urgent(double left, int calm, int near, int last) {
        return left > 0.5 ? calm : left > 0.2 ? near : last;
    }

    /** 바닥에 새겨진 시계. left는 남은 비율 */
    static void clock(Wear w, double radius, double t, double left, double hot) {
        int color = urgent(left, 0xFFB84A, 0xFF7A1C, RED);
        w.plot(53, radius * 0.8, 4.6, cell -> {
            if (cell.far() < 1) w.tile(cell, 0.18, cell.edge() < 0.6 ? 0x0A080C : new int[]{0x1C1822, 0x241E2A, 0x17131D}[cell.id() % 3]);
        });
        ring(w, radius * 1.02, 48, 1.1, 1.1, (u, i) -> i % 4 > 0 ? 0x8A5C20 : 0xE0B050);
        ring(w, radius * 0.9, 60, 1.7, 0.8, (u, i) -> u < left ? glow(color) : 0x3A1C14);
        ring(w, radius * 0.79, 48, 0.6, 0.8, (u, i) -> 0xA87428);
        ring(w, radius * 0.36, 24, 0.8, 0.7, (u, i) -> i % 2 > 0 ? 0xC89038 : 0x7A5018);
        for (int i = 0; i < 12; i++) {
            Twist turn = Twist.turn(-i * TAU / 12);
            boolean on = i / 12.0 < left;
            for (int side = i % 3 == 0 ? -1 : 0; side <= 1; side += 2) {
                Vec3 at = turn.at(side * 0.85, 0.62, -radius * 0.62);
                if (on) w.lit(at, 0.7, 0.6, 3, 0xFFE6AE, turn);
                else w.box(at, 0.7, 0.6, 3, 0x4A2A20, turn);
            }
        }
        hand(w, left * TAU, radius * 0.74, 0.7, 0xFFFFFF);
        hand(w, left * TAU * 12, radius * 0.5, 0.5, 0xFFC890);
        w.ember(radius * 3, color, 0.5 + hot);
    }

    private static void hand(Wear w, double angle, double length, double wide, int color) {
        Twist turn = Twist.turn(-angle);
        w.lit(turn.at(0, 1.1, -length * 0.45), wide, 0.5, length * 0.9, color, turn);
        w.lit(turn.at(0, 1.1, -length * 0.86), wide * 2.6, 0.5, wide * 2.6, color, turn.then(Twist.turn(PI / 4)));
        w.lit(turn.at(0, 1.1, -length), wide * 0.8, 0.5, wide * 2, color, turn);
    }

    /** 남은 시간. 숫자 둘레의 예순 칸이 하나씩 꺼진다. */
    static void timer(Wear w, Vec3 at, int seconds, double left, double size) {
        int color = urgent(left, 0xFFDC9A, 0xFF9030, 0xFF3A30);
        Twist turn = face(w, at);
        double radius = size * 7.6;
        for (int i = 0; i < 60; i++) {
            if (!w.near && i % 2 > 0) continue;
            double a = (i + 0.5) * TAU / 60, high = size * 1.05 * (i % 5 == 0 ? 1.5 : 1);
            Vec3 place = at.add(turn.at(sin(a) * radius, cos(a) * radius, 0));
            Twist tick = turn.then(Twist.lean(-a));
            if (i / 60.0 < left) w.lit(place, size * 0.5, high, size * 0.5, color, tick);
            else w.box(place, size * 0.5, high, size * 0.5, 0x3C2C34, tick);
        }
        Twist jewel = turn.then(Twist.lean(PI / 4));
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2, far = radius + size * 1.7;
            w.box(at.add(turn.at(sin(a) * far, cos(a) * far, 0)), size * 1.3, size * 1.3, size * 1.3, 0x1A0E10, jewel);
            w.lit(at.add(turn.at(sin(a) * far, cos(a) * far, size * 0.5)), size * 0.7, size * 0.7, size * 0.7, color, jewel);
        }
        number(w, at, seconds, size, color);
        w.halo(at.x, at.y, at.z, radius * 3.4, color, 0.42);
    }

    /** 봉인의 진. 두 삼각형과 여섯 글자 */
    static void sealRing(Wear w, double radius, double t) {
        w.plot(59, radius * 0.95, 4.6, cell -> {
            if (cell.far() < 1) w.tile(cell, 0.18, cell.edge() < 0.6 ? 0x08080E : new int[]{0x181A26, 0x1F2230, 0x13141E}[cell.id() % 3]);
        });
        double run = wrap(t / 4);
        ring(w, radius, 48, 1.2, 1, (u, i) -> i % 4 > 0 ? 0x3C4454 : 0x8894A6);
        ring(w, radius * 0.88, 60, 0.8, 0.7, (u, i) -> glow(wrap(u - run) < 0.12 ? 0xFFD890 : 0xF04420));
        ring(w, radius * 0.5, 36, 0.7, 0.7, (u, i) -> glow(wrap(run - u) < 0.12 ? 0xFFD890 : 0xF04420));
        for (int k = 0; k < 2; k++) {
            for (int i = 0; i < 3; i++) {
                double a = k * PI + i * TAU / 3 + 0.26, b = a + TAU / 3;
                Vec3 from = v(sin(a), 0, -cos(a)).scale(radius * 0.85), to = v(sin(b), 0, -cos(b)).scale(radius * 0.85);
                w.lit(from.add(to).scale(0.5).add(0, 0.42, 0), 0.75, 0.6, from.distanceTo(to), k > 0 ? 0xFFB030 : 0xF04420, Twist.along(to.subtract(from)));
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + 0.26 + PI / 6;
            w.rune(v(sin(a) * radius * 0.69, 0.62, -cos(a) * radius * 0.69), q(-PI / 2, 0, -a), 0.36, i, 0xFFE0A0);
        }
        w.ember(radius * 3, 0xFF4818, 0.42);
    }

    /** 튀어 나가 떨어지는 조각의 자리 */
    static Vec3 thrown(double x, double y, double z, int index, double age, double wide, double up) {
        DeathScenes.Thrown piece = DeathScenes.Thrown.of(x, y, z, index, Math.max(0, age), wide, up);
        return v(piece.x(), piece.y(), piece.z());
    }

    /** from에서 to로 흘러가는 빛 조각. age는 흐르기 시작한 뒤의 초 */
    static void stream(Wear w, Vec3 from, Vec3 to, double age, int color, int count) {
        w.swirl(count, (i, a) -> {
            double u = clamp((age - i * 0.012) / 0.55);
            if (u <= 0 || u >= 1) return;
            double e = u * u * (3 - 2 * u), loose = 1 - e, size = 1.9 - u;
            Vec3 at = from.lerp(to, e).add((dice(i, 1) - 0.5) * 13 * loose, (dice(i, 2) - 0.5) * 18 * loose + sin(u * PI) * 8, (dice(i, 3) - 0.5) * 10 * loose);
            w.lit(at, size, size, size, i % 4 > 0 ? color : 0xFFFFFF, q(i, u * 6, 0));
        });
    }

    /** 땅을 따라 퍼지는 빛의 고리 */
    static void wave(Wear w, Vec3 at, double age, double seconds, double reach, int color, int bright) {
        if (age < 0 || age > seconds) return;
        double k = age / seconds, far = lerp(4, reach, k);
        for (int i = 0; i < 44; i++) {
            double a = i * TAU / 44;
            w.lit(at.x + cos(a) * far, at.y + 0.9, at.z + sin(a) * far, 2.6 * (1 - k), 1.2, far * 0.13, i % 2 > 0 ? color : bright, Twist.turn(-a));
        }
    }
}
