package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.FIRE;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/**
 * 능력마다 몸 둘레에 두르는 기운과 발밑의 땅. 몸의 모습을 정한 능력은 wear가 모두 그리고,
 * 나중에 얻은 능력은 hint가 작은 조각만 조금 더한다.
 */
final class AbilityLooks {
    private AbilityLooks() {
    }

    static void wear(String ability, Wear w, double t) {
        switch (ability) {
            case "venom" -> venom(w, t);
            case "blazing" -> blazing(w, t);
            case "frost" -> frost(w, t);
            case "thorns" -> thorns(w, t);
            case "cursed" -> cursed(w, t);
            case "vampiric" -> vampiric(w, t);
            case "explosive" -> explosive(w, t);
            case "infectious" -> infectious(w, t);
            default -> { }
        }
    }

    // ---- 맹독 ----

    private static void venom(Wear w, double t) {
        pool(w, 5, 12.5, t, 0x2F7414, 0x46A01C, 0x1D4A12, 0xC8FF70, 0.5);
        w.ember(44, 0x58C018, 0.5);
        // 부풀었다 터지는 거품
        w.swirl(9, (i, a) -> {
            double k = wrap(t / 2 + dice(i, 1)), far = 9 * Math.sqrt(dice(i, 2)), x = cos(a) * far, z = sin(a) * far;
            if (k < 0.92) w.lit(x, 0.5 + 0.66 * k, z, 2.2 * k, 0xA8F04A, Twist.turn(i));
            else for (int j = 0; j < 5; j++) w.lit(x + cos(j * 2.4) * (k - 0.9) * 22, 1 + 8 * (k - 0.92), z + sin(j * 2.4) * (k - 0.9) * 22, 0.5, 0xE0FFA0, Twist.NONE);
        });
        // 입가와 손끝에서 늘어지다 떨어지는 독
        Vec3[] from = {new Vec3(-2.1, 20.6, 4.8), new Vec3(2.1, 20.6, 4.8), w.onArm(-1.06, 12, -1.5), w.onArm(1.04, 12, -1.5), w.onArm(-0.85, 11.6, -1.5)};
        double[] offset = {0, 0.5, 0.25, 0.7, 0.9};
        for (int i = 0; i < from.length; i++) {
            double a = wrap(t / 2 + offset[i]), fall = a < 0.35 ? 0 : Math.pow((a - 0.35) / 0.65, 2), wide = 0.55 + 0.2 * (1 - fall);
            w.lit(from[i].x, lerp(from[i].y, 0.4, fall), from[i].z, wide, 0.7 + a * (a < 0.35 ? 2 : 1) + fall, wide, 0xB8FF50, Twist.NONE);
            if (fall == 0) w.lit(from[i].x, from[i].y + 0.8, from[i].z, 0.35, 2.8 * a, 0.35, 0x8DFF2E, Twist.NONE);
        }
        w.swirl(22, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), far = 7 + 6 * dice(i, 2) + k * 3, turn = a + t * PI / 2;
            w.lit(cos(turn) * far, 2 + k * 24, sin(turn) * far, (0.5 + 0.6 * dice(i, 3)) * sin(k * PI), 0xA8FF40, Twist.NONE);
        });
        w.halo(0, 18, -3, 46, 0x4CC018, 0.4);
    }

    /** 가운데가 도톰하고 가장자리가 어두운 웅덩이 */
    private static void pool(Wear w, int seed, double radius, double t, int deep, int mid, int rim, int shine, double high) {
        w.plot(seed, radius, 5, cell -> {
            if (cell.far() > 1) return;
            double wave = sin(cell.worldX() * 0.55 + t * PI) * 0.5 + sin(cell.worldZ() * 0.6 - t * PI + cell.worldX() * 0.2) * 0.5;
            boolean edge = cell.far() > 0.86, bright = !edge && wave > 0.8 && cell.chance() > 0.35;
            if (bright) w.gleam(cell, high + 0.2, shine);
            else w.tile(cell, edge ? high * 0.5 : high + wave * 0.1, edge ? rim : wave > 0.35 ? mid : deep);
        });
    }

    // ---- 화염 ----

    private static final double[][] HAIR = {{0, 32.4, -0.6, 10, 3.6}, {-2.2, 32, -1.8, 7.6, 3}, {2.2, 32, -1.8, 8, 3}, {-1.2, 32, -3.2, 8.6, 2.8}, {1.4, 32, -3.4, 7, 2.6}, {-3.4, 31.6, 0.4, 5, 2.2}, {3.4, 31.6, 0.4, 5.4, 2.2}};
    private static final double[][] CAMPFIRES = {{8.6, 6.4, 3.4}, {-9.4, 3.6, 3}, {-5, 9.6, 2.6}, {10, -4, 3.6}, {-8, -6.6, 3.2}, {2.6, -10, 3}};

    private static void blazing(Wear w, double t) {
        for (int i = 0; i < HAIR.length; i++) if (w.near || i % 2 == 0) w.tongue(HAIR[i][0], HAIR[i][1], HAIR[i][2], HAIR[i][3], HAIR[i][4], t, i * 1.9, FIRE, 2.5);
        for (int s = -1; s <= 1; s += 2) {
            w.tongue(s * 6.4, 24.8, -1.4, 6.4, 2.4, t, s * 3 + 5, FIRE, 2);
            Vec3 wrist = w.onArm(s * 1.1, 8.5, 2.4), hand = w.onArm(s * 0.9, 11, 2);
            w.tongue(wrist.x, wrist.y, wrist.z, 4.6, 1.8, t, s * 4 + 2, FIRE, 0);
            if (!w.near) continue;
            w.tongue(s * 7.4, 23.4, 0.8, 4.4, 1.9, t, s * 2 + 9, FIRE, 1);
            w.tongue(hand.x, hand.y, hand.z, 3.4, 1.5, t, s * 5 + 7, FIRE, 0);
        }
        w.swirl(34, (i, a) -> {
            double k = wrap(t / 2 + dice(i, 1)), far = 3 + 7 * dice(i, 2);
            w.lit(cos(a) * far + sin(t * PI + i) * 2 * k, 3 + dice(i, 3) * 24 + k * 18, sin(a) * far - k * 3, (0.8 * dice(i, 4) + 0.3) * (1 - k), k < 0.5 ? 0xFFD860 : 0xFF6A18, q(i, i, 0));
        });
        w.swirl(12, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1));
            w.box(cos(a) * 2.5 + k * 5, 41 + k * 15, sin(a) * 2.5 - 3 - k * 5, 3.4 * sin(k * PI) * (1 - k * 0.4), i % 2 == 0 ? 0x2A2226 : 0x3A3034, q(i + t * PI / 2, a, 0));
        });
        lava(w, 3, 17, 6.4, t, 1.08);
        for (int i = 0; i < CAMPFIRES.length && w.near; i++) w.tongue(CAMPFIRES[i][0], 0.2, CAMPFIRES[i][1], CAMPFIRES[i][2], 1.5, t, i * 2.3 + 20, FIRE, 0);
        w.ember(62, 0xFF5A10, 0.85);
        w.halo(0, 36, -2, 46, 0xFF6A14, 0.5);
        w.halo(0, 18, 2, 52, 0xFF5010, 0.28);
    }

    /** 식은 껍질 사이로 용암이 흐르는 땅 */
    private static void lava(Wear w, int seed, double radius, double gap, double t, double heat) {
        w.plot(seed, radius, gap, cell -> {
            double d = cell.far(), k = cell.chance();
            if (d > 0.9 && k < (d - 0.9) * 5) return;
            if (cell.edge() < 2.1 * (1.12 - d * 0.62) && d < 0.97) {
                double hot = heat * (1.12 - d * 0.8) + 0.2 * (0.5 + 0.5 * sin(t * PI - d * 5 + k * 2)) - cell.edge() * 0.16;
                w.gleam(cell, 0.16, hot > 0.92 ? 0xFFE890 : hot > 0.72 ? 0xFFB83C : hot > 0.5 ? 0xFF8020 : hot > 0.3 ? 0xD84410 : 0x7C220C);
            } else {
                int[] crust = {0x1B1416, 0x261C1D, 0x302423, 0x201819};
                w.tile(cell, d > 0.85 ? 0.2 : 0.35 + 0.55 * dice(cell.id(), seed) * (1 - d * 0.6) + (k > 0.86 ? 0.25 : 0), crust[(int) (dice(cell.id(), 3) * 3 + k * 0.9) % 4]);
            }
        });
    }

    // ---- 서리 ----

    private static void frost(Wear w, double t) {
        int[] ice = {0x5AA8D4, 0x9CDCF4, 0xE8FBFF};
        for (int i = 0; i < 9; i++) {
            double a = i * CIRCLE / 9 + 0.2, high = (2.4 + 3.6 * dice(i, 1)) * w.power, far = 9.5 + 2.5 * dice(i, 2);
            for (int j = 0; j < 3; j++) {
                double side = 1.9 - j * 0.6, out = far + j * 0.7;
                w.box(cos(a) * out, high * (0.2 + j * 0.3), sin(a) * out, side, high * 0.42, side, ice[j], q(sin(a) * 0.32, a, -cos(a) * 0.32));
            }
        }
        int[] sheet = {0x74B8DC, 0x86C6E6, 0x68ACD2};
        w.plot(11, 14, 5, cell -> {
            double d = cell.far(), k = cell.chance();
            if (d > 0.95 && k < 0.45) return;
            boolean line = cell.edge() < 0.8 && d < 0.86;
            if (d < 0.8 && !line && Math.floorMod((long) (cell.worldX() + cell.worldZ() * 0.6), 9L) < 1) w.gleam(cell, 0.34, 0xC8F0FF);
            else w.tile(cell, d > 0.84 ? 0.25 + k * 0.3 : 0.3, line ? 0xF2FDFF : d > 0.84 ? 0xE6F4FA : sheet[cell.id() % 3]);
        });
        w.ember(40, 0x60B8E8, 0.3);
        // 둘레를 도는 눈송이
        w.swirl(w.near ? 38 : 24, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), far = 8 + 8 * dice(i, 2), size = (0.55 + 0.75 * dice(i, 3)) * Math.min(1, sin(k * PI) * 3), turn = a + t * PI / 2 * (i % 2);
            double x = cos(turn) * far, y = 40 - k * 39, z = sin(turn) * far;
            Twist spin = q(t * PI / 2 + i, i, t * PI / 2);
            w.lit(x, y, z, size, size * 0.3, size * 0.3, 0xF4FDFF, spin);
            w.lit(x, y, z, size * 0.3, size, size * 0.3, 0xF4FDFF, spin);
            if (w.near) w.lit(x, y, z, size * 0.3, size * 0.3, size, 0xF4FDFF, spin);
        });
        // 하얀 입김
        double breath = wrap(t / 2);
        if (breath < 0.6 && w.near) {
            for (int i = 0; i < 5; i++) w.halo(sin(i * 3) * 1.5 * breath, 25.6 + i * 0.2, 5.5 + breath * 13 + i * 0.9, 4 + breath * 7, 0xD8F4FF, 0.3 * (1 - breath / 0.6));
        }
        Vec3[] glints = {new Vec3(0, 40.4, 0), new Vec3(6.6, 30.4, -0.4), w.onArm(-0.95, 11, 2), new Vec3(-1, 31, -6)};
        for (int i = 0; i < 4; i++) {
            double k = Math.pow(Math.max(0, sin(t * PI + i * 1.6)), 12);
            w.lit(glints[i], 3.4 * k, 0.25, 0.25, 0xFFFFFF, q(0, 0.4, 0.5));
            w.lit(glints[i], 0.25, 3.4 * k, 0.25, 0xFFFFFF, q(0, 0.4, 0.5));
        }
        w.halo(0, 24, -5, 52, 0x4AA8E0, 0.35);
    }

    // ---- 가시 ----

    private static void thorns(Wear w, double t) {
        int[] soil = {0x3A2C22, 0x463628, 0x2E231C};
        w.plot(25, 14, 4.6, cell -> {
            double d = cell.far(), k = cell.chance();
            if (d > 0.76 && k < (d - 0.76) * 3) return;
            boolean split = cell.edge() < 1.1;
            w.tile(cell, split ? 0.12 : 0.3 + 0.45 * dice(cell.id(), 4) * (1 - d * 0.5), split ? 0x0E0A0C : soil[(int) (k * 3)]);
        });
        // 땅을 뚫고 바깥으로 기운 가시. 차례로 솟았다가 들어간다.
        int count = w.near ? 17 : 10;
        for (int i = 0; i < count; i++) {
            double a = i * CIRCLE / count + dice(i, 1) * 0.25, far = (8.6 + 4.6 * dice(i, 2)) * w.power, up = 0.62 + 0.38 * ramp(-0.4, 0.5, sin(t * PI - i * CIRCLE / count * 2));
            double high = (6 + 5 * dice(i, 3)) * up * w.power, tilt = 0.42 + 0.3 * dice(i, 4);
            Vec3 way = new Vec3(cos(a) * sin(tilt), cos(tilt), sin(a) * sin(tilt)), root = new Vec3(cos(a) * far, -0.3, sin(a) * far);
            Twist lean = Twist.up(way);
            w.box(root.add(way.scale(high * 0.2)), 2.1, high * 0.42, 2.1, 0x20161C, lean);
            w.box(root.add(way.scale(high * 0.56)), 1.4, high * 0.34, 1.4, 0x382630, lean);
            w.box(root.add(way.scale(high * 0.86)), 0.75, high * 0.28, 0.75, 0x9C2C40, lean);
            for (int j = 0; j < 3 && w.near; j++) w.box(root.x + (dice(i, j + 5) - 0.5) * 3.4, 0.5, root.z + (dice(i, j + 9) - 0.5) * 3.4, 1 + 0.6 * dice(i, j), 0x4A3A2C, q(i, j, 0));
        }
        int[] leaves = {0x2C4A1C, 0x3E6226, 0x241A1E};
        w.swirl(10, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), far = 6 + 7 * dice(i, 2);
            w.box(cos(a + k * 2) * far + sin(k * 14 + i) * 1.5, 26 * (1 - k) + 0.4, sin(a + k * 2) * far + 4, 1.3 * Math.min(1, (1 - k) * 8), 0.2, 0.8, leaves[i % 3], q(k * 8 + i, i, k * 6));
        });
    }

    // ---- 저주 ----

    private static final int[] SOUL = {0xFBE8FF, 0xD890FF, 0xA848F0, 0x6A20B0, 0x3A1070};

    private static void cursed(Wear w, double t) {
        // 등 뒤에서 도는 두 겹의 고리와 글자
        for (int ring = 0; ring < 2; ring++) {
            double far = ring > 0 ? 13 : 10.4;
            int count = ring > 0 ? 40 : 32;
            for (int i = 0; i < count; i++) {
                if (ring > 0 && i % 5 == 4) continue;
                double a = i * CIRCLE / count + (ring > 0 ? -1 : 1) * t * CIRCLE / 32;
                w.lit(cos(a) * far, 29 + sin(a) * far, -8, far * CIRCLE / count * 0.86, ring > 0 ? 0.4 : 0.8, 0.4, ring > 0 ? 0x9040E0 : 0xC878FF, Twist.lean(a + PI / 2));
            }
        }
        for (int i = 0; i < 6 && w.near; i++) {
            double a = i * CIRCLE / 6 + t * CIRCLE / 12;
            w.rune(new Vec3(cos(a) * 11.8, 29 + sin(a) * 11.8, -7.5), Twist.lean(a - PI / 2), 0.36, i, 0xF4D0FF);
        }
        // 둘레를 도는 부적
        for (int i = 0; i < 5; i++) {
            double a = i * CIRCLE / 5 - t * CIRCLE / 12;
            Vec3 at = new Vec3(cos(a) * 15, 14 + 2 * sin(t * PI + i * 2), sin(a) * 15);
            Twist turn = q(0, PI / 2 - a, 0.08 * sin(t * PI + i));
            w.box(at, 4.4, 6.2, 0.8, 0x1C1230, turn);
            Vec3 face = turn.at(0, 0, 0.5);
            w.rune(at.add(face), turn, 0.56, i + 2, 0xD890FF);
            if (!w.near) continue;
            w.rune(at.subtract(face), turn, 0.56, i + 2, 0xD890FF);
            for (int s = -1; s <= 1; s += 2) {
                w.box(at.add(turn.at(0, s * 3.1, 0)), 4.6, 0.3, 1.1, 0x9A7430, turn);
                w.box(at.add(turn.at(s * 2.2, 0, 0)), 0.3, 6.4, 1.1, 0x9A7430, turn);
            }
        }
        int[] dark = {0x120A1C, 0x1C102C, 0x160C24};
        w.plot(21, 14, 6, cell -> {
            double d = cell.far(), v = 0.5 + 0.5 * sin(t * PI - d * 6);
            if (d > 1) return;
            if (cell.edge() < 0.75 && d < 0.94) w.gleam(cell, 0.2, v > 0.6 ? 0xD890FF : v > 0.25 ? 0x9840E0 : 0x5A1C98);
            else w.tile(cell, d > 0.88 ? 0.2 : 0.34, dark[cell.id() % 3]);
        });
        w.ember(46, 0x7020C0, 0.55);
        int[] smoke = {0x1A0E28, 0x2A1840, 0x140A20};
        w.swirl(30, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), far = 5 + 7 * k, turn = a + t * PI / 2;
            w.box(cos(turn) * far, 0.6 + k * 5 * dice(i, 2), sin(turn) * far, 3.4 * sin(k * PI), smoke[i % 3], q(i, k * 3, 0));
        });
        w.swirl(16, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 5)), far = 8 + 4 * dice(i, 2);
            w.lit(cos(a - k * 3) * far, 2 + k * 32, sin(a - k * 3) * far, 0.9 * sin(k * PI), 0xC060FF, q(i, t, 0));
        });
        for (int s = -1; s <= 1; s += 2) {
            Vec3 hand = w.onArm(s * 1.1, 11.5, 1.6);
            w.tongue(hand.x, hand.y, hand.z, 4.6, 1.7, t, s + 4, SOUL, 0);
        }
        w.halo(0, 29, -9, 58, 0x7020C0, 0.5);
        w.halo(0, 31, 5, 13, 0xC060FF, 0.6);
    }

    // ---- 흡혈 ----

    private static void vampiric(Wear w, double t) {
        int[] blood = {0x7A0C1C, 0xB01428, 0xE02C40, 0xFF6A70};
        // 심장으로 빨려 드는 세 줄기 피
        int drops = w.near ? 30 : 16;
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < drops; i++) {
                double u = wrap(i / (double) drops + t / 4), a = j * CIRCLE / 3 + u * CIRCLE * 1.05 + 0.4, far = lerp(19, 2.4, Math.pow(u, 1.5));
                double x = cos(a) * far, y = lerp(2, 20, ramp(0, 1, u)) + sin(u * 9 + j) * 1.6, z = sin(a) * far * (1 - u * 0.2) + 4.6 * u;
                double size = (1.7 * sin(PI * Math.min(1, u * 1.1)) + 0.25) * (0.7 + 0.5 * dice(i, j));
                w.box(x, y, z, size, size * 1.15, size, blood[(i + j) % 4], q(i, u * 9, 0));
                if (i % 6 == 0 && w.near) w.lit(x + 0.4, y + 0.4, z + 0.6, size * 0.4, 0xFFB0B0, Twist.NONE);
            }
        }
        for (int i = 0; i < (w.near ? 3 : 2); i++) bat(w, t, i);
        Vec3[] from = {w.onArm(1.1, 12, -2), w.onArm(-1.1, 12, -2), w.onArm(0.85, 11.6, -2)};
        for (int i = 0; i < from.length; i++) {
            double a = wrap(t / 2 + new double[]{0, 0.5, 0.8}[i]);
            w.box(from[i].x, lerp(from[i].y, 0.4, a * a), from[i].z, 0.6, 1.2, 0.6, 0xB01428, Twist.NONE);
        }
        pool(w, 14, 10.5, t, 0x5A0A18, 0x7C1022, 0x36060F, 0xD83C50, 0.4);
        w.ember(36, 0xB01020, 0.35);
        double beat = Math.pow(Math.max(0, sin(t * CIRCLE)), 4);
        w.halo(0, 20.6, 5, 14 + 12 * beat, 0xFF2040, 0.7);
        w.halo(0, 22, -7, 52, 0x90101C, 0.4);
    }

    private static void bat(Wear w, double t, int i) {
        double a = i * CIRCLE / 3 + t * CIRCLE / 4, flap = sin(t * CIRCLE * 3 + i) * 0.7;
        Vec3 at = new Vec3(cos(a) * 17, 32 + 3 * sin(t * PI + i * 2), sin(a) * 14 - 2);
        Twist turn = Twist.turn(-a);
        w.box(at, 1.4, 1.5, 2.4, 0x1C1218, turn);
        for (int s = -1; s <= 1; s += 2) {
            w.box(at.add(turn.at(s * 0.4, 1, 1)), 0.4, 0.8, 0.4, 0x1C1218, turn);
            w.lit(at.add(turn.at(s * 0.35, 0.2, 1.3)), 0.3, 0.3, 0.2, 0xFF3040, turn);
            Twist wing = turn.then(Twist.lean(s * flap));
            w.box(at.add(wing.at(s * 2, 0, 0)), 2.8, 0.3, 2.6, 0x3A121C, wing);
            w.box(at.add(turn.at(s * 4.2, sin(flap) * 2.6, -0.4)), 2.4, 0.3, 1.9, 0x521824, turn.then(Twist.lean(s * flap * 0.2)));
        }
    }

    // ---- 폭발 ----

    private static void explosive(Wear w, double t) {
        double beat = Math.pow(0.5 + 0.5 * sin(t * CIRCLE), 2);
        w.halo(0, 17.4, 6, 22 + 14 * beat, 0xFF7A10, 0.22 + 0.3 * beat);
        w.halo(0, 17.4, 7, 9 + 5 * beat, 0xFFC060, 0.3);
        w.swirl(20, (i, a) -> {
            double k = wrap(t + dice(i, 1));
            Vec3 way = new Vec3(cos(a) * 0.9, sin(a) * 0.7 + 0.2, 0.8 + dice(i, 2) * 0.4);
            w.lit(new Vec3(0, 17.4 - k * k * 5, 4).add(way.scale(3 + k * 11)), 0.45, 0.45, 1.8 * (1 - k), k < 0.4 ? 0xFFF0A0 : 0xFF9A20, Twist.along(way));
        });
        // 머리에 꽂힌 도화선 셋
        double[][] fuses = {{-2.5, 26.6, -4.4}, {0, 28, -3.9}, {2.5, 26.6, -4.4}};
        for (double[] fuse : fuses) {
            double x = fuse[0], y = fuse[1], z = fuse[2];
            if (w.near) w.halo(x, y, z, 7 + 2 * sin(t * CIRCLE * 4 + x), 0xFFB040, 0.7);
            w.swirl(9, (i, a) -> {
                double k = wrap(t * 2 + dice(i, x + 5));
                w.lit(x + cos(a) * 4 * k, y + (0.9 + dice(i, 2)) * k * 5 - k * k * 4, z + sin(a) * 4 * k, 0.65 * (1 - k), i % 2 > 0 ? 0xFFFFFF : 0xFFC040, Twist.NONE);
            });
            for (int i = 0; i < 5; i++) {
                double k = wrap(t / 2 + i / 5.0 + x);
                w.box(x + sin(k * 5 + i) * 1.4, y + 1 + k * 13, z - k * 3, 2.2 * sin(k * PI), i % 2 == 0 ? 0x5A5054 : 0x443C40, q(i, k * 4, 0));
            }
        }
        lava(w, 8, 11.5, 4.6, t, 0.38 + 0.62 * beat);
        w.ember(44, 0xFF7010, 0.3 + 0.45 * beat);
    }

    // ---- 전염 ----

    private static final double[][] MUSHROOMS = {{9, 5, 3, 4.6}, {-10, 3, 2.4, 3.6}, {-7.6, 8.6, 1.6, 2.6}, {11.5, -3, 2, 3}, {6, 10, 1.2, 2}, {-11, -5, 2.8, 4}};

    private static void infectious(Wear w, double t) {
        for (int i = 0; i < MUSHROOMS.length; i++) {
            double x = MUSHROOMS[i][0], z = MUSHROOMS[i][1], high = MUSHROOMS[i][2] * w.power, wide = MUSHROOMS[i][3] * w.power, k = 1 + 0.04 * sin(t * PI + i);
            Twist lean = q(0.08 * sin(i * 2), i, 0.1 * cos(i * 3));
            w.box(x, high / 2, z, wide * 0.3, high, wide * 0.3, 0xD8CCA8, lean);
            w.box(x, high, z, wide * 0.8, 0.5, wide * 0.8, 0x7C3A26, lean);
            w.box(x, high + wide * 0.16 * k, z, wide, wide * 0.3 * k, wide, 0xC04C28, lean);
            w.box(x, high + wide * 0.4 * k, z, wide * 0.66, wide * 0.22, wide * 0.66, 0xE87444, lean);
            for (int j = 0; j < 4 && w.near; j++) {
                double a = j * 1.9 + i;
                w.box(x + cos(a) * wide * 0.36, high + wide * 0.36, z + sin(a) * wide * 0.36, wide * 0.2, wide * 0.12, wide * 0.2, 0xFFF0D8, lean);
            }
        }
        int[] web = {0xD8CCA0, 0xC4B688}, moss = {0x4C4A28, 0x5C5A32, 0x40401F};
        w.plot(17, 13.5, 4.4, cell -> {
            double d = cell.far(), k = cell.chance();
            if (d > 0.8 && k < (d - 0.8) * 3.2) return;
            if (k > 0.955) w.gleam(cell, 0.9, 0xE0FF70);
            else if (cell.edge() < 0.95) w.tile(cell, 0.62, web[(int) (k * 2)]);
            else w.tile(cell, 0.3 + k * 0.19, moss[(int) (k * 3)]);
        });
        w.ember(40, 0x90A020, 0.35);
        int[] spores = {0xE8FF80, 0xFFD080, 0xC8E850};
        w.swirl(52, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), far = 3 + 11 * dice(i, 2) * (0.4 + k);
            w.lit(cos(a + k * 2) * far, 6 + dice(i, 3) * 26 + k * 9, sin(a + k * 2) * far, (0.35 + 0.65 * dice(i, 4)) * sin(k * PI), spores[i % 3], q(i, t, 0));
        });
        // 머리 버섯이 뿜는 포자
        double puff = wrap(t / 2);
        w.swirl(18, (i, a) -> {
            double far = 1 + puff * 9;
            w.lit(cos(a) * far - 1.2, 40.5 - far * 0.1 - puff * 4 * dice(i, 2), sin(a) * far, 0.9 * (1 - puff), 0xFFD890, Twist.NONE);
        });
        w.halo(0, 22, -6, 50, 0x90A020, 0.3);
    }

    // ---- 나중에 얻은 능력 ----

    /** 몸과 바닥은 그대로 두고 작은 조각만 조금 더한다. */
    static void hint(String ability, Wear w, double t) {
        switch (ability) {
            case "venom" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 2 + dice(i, 41)), far = 7.5 + 3 * dice(i, 42), fall = k < 0.3 ? 0 : Math.pow((k - 0.3) / 0.7, 2), size = (0.75 + 0.5 * dice(i, 43)) * Math.min(1, k * 4);
                w.lit(cos(a) * far, lerp(12 + 10 * dice(i, 44), 0.5, fall), sin(a) * far + 2, size * (1 - fall * 0.3), size * (1 + fall), size * (1 - fall * 0.3), i % 3 > 0 ? 0x86F02C : 0xD0FF80, Twist.NONE);
            });
            case "explosive" -> {
                for (int k = 0; k < 3; k++) spark(w, t, k);
            }
            case "blazing" -> w.swirl(11, (i, a) -> {
                double k = wrap(t / 2 + dice(i, 45)), far = 7 + 3.4 * dice(i, 46);
                w.lit(cos(a + k) * far, 6 + 12 * dice(i, 47) + k * 15, sin(a + k) * far + 1, (0.6 + 0.7 * dice(i, 48)) * sin(PI * Math.pow(k, 0.6)), k < 0.45 ? 0xFFC840 : 0xFF6A18, q(i, t * 2, 0));
            });
            case "frost" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 4 + dice(i, 51)), far = 8 + 4 * dice(i, 52), size = (0.7 + 0.5 * dice(i, 53)) * Math.min(1, sin(k * PI) * 3), x = cos(a + t * 0.6) * far, y = 32 - k * 30, z = sin(a + t * 0.6) * far;
                Twist spin = q(t + i, i, t);
                w.lit(x, y, z, size, size * 0.3, size * 0.3, 0xE8FBFF, spin);
                w.lit(x, y, z, size * 0.3, size, size * 0.3, 0xE8FBFF, spin);
            });
            case "thorns" -> w.swirl(7, (i, a) -> {
                double turn = i * CIRCLE / 7 + t * 0.8, high = 13 + 7 * dice(i, 54) + sin(t * PI + i) * 1.2;
                Vec3 way = new Vec3(-sin(turn), 0.25, cos(turn));
                w.box(new Vec3(cos(turn) * 10.5, high, sin(turn) * 10.5), 0.8, 0.8, 2.6, 0x382630, Twist.along(way));
                w.box(new Vec3(cos(turn) * 10.5, high, sin(turn) * 10.5).add(way.scale(1.7)), 0.45, 0.45, 1.3, 0x9C2C40, Twist.along(way));
            });
            case "cursed" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 4 + dice(i, 55)), far = 8 + 3 * dice(i, 56), size = 1.2 * sin(k * PI);
                if (i % 2 == 0) w.lit(cos(a - k * 3) * far, 2 + k * 26, sin(a - k * 3) * far, size * 0.8, 0xC060FF, q(i, t, 0));
                else w.box(cos(a - k * 3) * far, 2 + k * 18, sin(a - k * 3) * far, size * 1.5, 0x2A1840, q(i, k * 3, 0));
            });
            case "vampiric" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 3 + dice(i, 57)), far = lerp(12, 3, k * k), size = (0.7 + 0.6 * dice(i, 58)) * Math.min(1, k * 5) * Math.min(1, (1 - k) * 5);
                w.box(cos(a + k * 3) * far, lerp(4 + 8 * dice(i, 59), 20, k), sin(a + k * 3) * far + 3 * k, size, size * 1.2, size, i % 3 > 0 ? 0xB01428 : 0xFF6A70, q(i, k * 6, 0));
            });
            case "infectious" -> w.swirl(11, (i, a) -> {
                double k = wrap(t / 4 + dice(i, 61)), far = 6 + 6 * dice(i, 62);
                w.lit(cos(a + k * 2) * far, 6 + dice(i, 63) * 20 + k * 6, sin(a + k * 2) * far, (0.5 + 0.5 * dice(i, 64)) * sin(k * PI), i % 2 > 0 ? 0xE8FF80 : 0xFFD080, q(i, t, 0));
            });
            default -> { }
        }
    }

    /** 몸 둘레 여기저기서 톡 터지는 불똥과 연기 */
    private static void spark(Wear w, double t, int k) {
        double u = t * 1.25 + k / 3.0, turn = Math.floor(u) % 97, a = u - Math.floor(u), angle = dice(turn, k + 50) * CIRCLE;
        Vec3 at = new Vec3(cos(angle) * 9.5, 12 + 16 * dice(turn, k + 60), sin(angle) * 7 + 3);
        if (a < 0.5) {
            double b = a * 2;
            w.lit(at, 2.3 * (1 - b), 2.3 * (1 - b), 2.3 * (1 - b), 0xFFFFFF, q(b * 3, b * 2, 0));
            for (int i = 0; i < 8; i++) {
                if (!w.near && i % 2 > 0) continue;
                Vec3 way = new Vec3(cos(i * 2.4), 0.5 - dice(i, k) * 1.2, sin(i * 2.4)).normalize();
                w.lit(at.add(way.scale(1.4 + b * 5)), 0.55, 0.55, 2.6 * (1 - b), i % 2 > 0 ? 0xFFF4C0 : 0xFFD030, Twist.along(way));
            }
        } else {
            double b = a * 2 - 1;
            w.box(at.x, at.y + b * 4, at.z, 1.7 * clamp(sin(b * PI)), 0x6A6266, q(b * 2, k, 0));
        }
    }

    // ---- 높은 등급 ----

    /** 4등급의 불티와 5등급의 보랏빛 어깨 불 */
    static void grade(int grade, Wear w, double t) {
        if (grade >= 5) {
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 6; i++) {
                    double k = wrap(t * 1.5 + i / 6.0);
                    w.lit(s * (6 + k * 5), 27.6 + k * 6 + sin(k * 9 + i) * 0.6, 3.6 - k * 5, 1.3 * (1 - k), i % 2 > 0 ? 0xB04CFF : 0xF0C8FF, Twist.NONE);
                }
            }
        } else {
            w.swirl(8, (i, a) -> {
                double k = wrap(t * 0.5 + dice(i, 1));
                w.lit((dice(i, 2) - 0.5) * 18, 4 + k * 34, (dice(i, 3) - 0.5) * 12, 0.8 * sin(k * PI), 0xFF8A1C, Twist.NONE);
            });
        }
    }

    // ---- 상태와 신화 능력 ----

    /** 분노: 어깨와 뒷덜미에서 치솟는 불길, 콧김, 발을 구를 때 튀는 돌 */
    static void rage(Wear w, double t) {
        double[][] vents = {{-7, 25.5, -1, 1, 26}, {7, 25.5, -1, 1, 26}, {0, 31, -5, 0.9, 18}};
        int[][] fire = {{0xFFA020, 0xFF8A1C}, {0xF04818, 0xD83414}};
        for (double[] v : vents) {
            w.swirl((int) v[4], (i, a) -> {
                double k = wrap(t * 1.3 + dice(i, v[0])), size = (2.7 - 2.2 * k) * v[3], out = 2.9 * (1 - k) * v[3];
                int color = k < 0.14 ? 0xFFDC60 : k < 0.36 ? fire[0][i % 2] : k < 0.66 ? fire[1][i % 2] : 0x8C1420;
                w.lit(v[0] + cos(a) * out + Math.signum(v[0]) * k * 3 + sin(t * CIRCLE + i) * k, v[1] + k * (10 + 8 * dice(i, 5)) * v[3], v[2] + sin(a) * out - k * 4, size, size * 1.8, size, color, q(0, a + t * 3, sin(k * 5 + i) * 0.25));
            });
        }
        w.halo(0, 30, -2, 50, 0xFF3010, 0.4);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 7; i++) {
                double k = clamp(wrap(t) * 2.2 - i * 0.07);
                if (k > 0 && k < 1) w.box(s * (1.2 + k * 9), 26 - k * 2, 5.5 + k * 9, (1 + k * 3) * (1 - k) + 0.3, 0xF4E4E0, q(i, k * 3, 0));
            }
        }
        for (int i = 0; i < 14; i++) {
            double a = i * CIRCLE / 14, hop = Math.pow(sin(wrap(t * 2 + dice(i, 1)) * PI), 2);
            w.box(cos(a) * 13, 0.6 + hop * 2.4, sin(a) * 13, 1.8, i % 2 > 0 ? 0x5A4632 : 0x6E563C, q(i, a, hop * 2));
            w.lit(cos(a) * 9.5, 0.3, sin(a) * 9.5, 5, 0.35, 0.7, 0xFF4A18, Twist.turn(-a));
        }
    }

    /** 하데스: 둘레를 도는 영혼 해골 셋과 푸른 불 */
    static void hades(Wear w, double t) {
        for (int j = 0; j < 3; j++) {
            double a = j * CIRCLE / 3 - t * CIRCLE / 9, y = 19 + sin(t * CIRCLE / 4.5 + j * 2) * 3;
            Vec3 at = new Vec3(cos(a) * 17, y, sin(a) * 17);
            w.skull(at, 0.62, Twist.turn(PI - a), 0.3 + 0.3 * sin(t * 4 + j), 0x8FDCF0, 0x0C2430, 0xFFFFFF);
            for (int i = 0; i < 14; i++) {
                double b = a + 0.12 + i * 0.075;
                w.lit(cos(b) * 17, y + 0.6 + sin(i * 0.8 + t * 4) * 0.8, sin(b) * 17, 3.4 * (1 - i / 14.0), i < 4 ? 0xB8F6FF : i < 9 ? 0x40C0F0 : 0x1C62C0, q(i, b, 0));
            }
            w.halo(at.x, at.y, at.z, 22, 0x40C0FF, 0.5);
        }
        int[][] fire = {{0x62D8FA, 0x40BCEE}, {0x2A86DC, 0x2A86DC}};
        w.swirl(48, (i, a) -> {
            double k = wrap(t + dice(i, 1)), far = 11 - 3 * k, size = 2.2 * (1 - k * 0.8);
            w.lit(cos(a) * far, 0.8 + k * (9 + 6 * dice(i, 3)), sin(a) * far, size, size * 1.8, size, k < 0.18 ? 0xC8FBFF : k < 0.45 ? fire[0][i % 2] : k < 0.72 ? fire[1][i % 2] : 0x1C4CA8, Twist.turn(a));
        });
    }

    /** 포세이돈: 몸을 휘감아 오르는 두 물줄기와 발밑의 물결 */
    static void poseidon(Wear w, double t) {
        int[] water = {0x2A90D8, 0x38B0E8, 0x62D0F4};
        int count = w.near ? 46 : 24;
        for (int j = 0; j < 2; j++) {
            for (int i = 0; i < count; i++) {
                double u = i / (double) count, a = u * CIRCLE * 1.4 + j * PI + t * 2.2, far = 16 - 4 * u, size = (3.6 * sin(PI * Math.min(1, u * 1.15 + 0.08)) + 0.5) * (w.near ? 1 : 1.7);
                w.box(cos(a) * far, 1 + u * 25, sin(a) * far, size * 1.1, size * 0.8, size * 0.55, i % 7 < 2 ? 0xE8FDFF : water[i % 3], q(0.3, PI / 2 - a, 0));
            }
        }
        for (int i = 0; i < 20; i++) {
            double a = i * CIRCLE / 20, high = 3 + 2.4 * sin(a * 3 + t * 4);
            Twist lean = q(0.25, PI / 2 - a, 0);
            w.box(cos(a) * 15.5, high / 2, sin(a) * 15.5, 4.4, high, 2, 0x2F9CE0, lean);
            w.box(cos(a) * 15.9, high + 0.4, sin(a) * 15.9, 4, 1.1, 2.4, 0xF0FEFF, lean);
        }
        w.swirl(12, (i, a) -> {
            double k = wrap(t * 0.6 + dice(i, 1)), far = 10 + 4 * dice(i, 2);
            w.box(cos(a) * far, 3 + k * 34, sin(a) * far, 1.8 * sin(k * PI), 0xD8F8FF, q(t + i, i, 0));
        });
    }
}
