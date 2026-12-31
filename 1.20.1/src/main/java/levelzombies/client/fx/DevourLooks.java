package levelzombies.client.fx;

import levelzombies.client.look.Gulps;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** [흡수] 좀비의 배에 열린 입과, 삼킬 때마다 몸에 하나씩 늘어나는 빼앗은 것 */
final class DevourLooks {
    static final int SOUL = 0x5AFFD8, PALE = 0xE0FFF6;
    private static final int DEEP = 0x0C8C7C;
    private static final int[] EXPERIENCE = {0x8DFF3C, 0xD8FF50, 0x50E060};
    /** 핫바에서 빼앗은 아홉 가지. 5칸 x 5칸 */
    private static final String[][] LOOT = {
            {"....c", "...cd", "d.cd.", ".dd..", "b.d.."}, {".ccc.", "c.bc.", "..b.c", ".b..c", "b...."}, {".bb..", ".s.b.", ".s..b", ".s.b.", ".bb.."},
            {"..b..", ".rrr.", "rwrrr", "rrrrr", ".rrr."}, {"..y..", "..o..", "..b..", "..b..", "..b.."}, {"ggggg", "gdgdg", "ddddd", "dbdbd", "ddddd"},
            {"..w..", "..w..", ".www.", "wpppw", ".ppp."}, {".....", ".ooo.", "oyoyo", "ooooo", "....."}, {".ggg.", "gdddg", "gdkdg", "gdddg", ".ggg."}};
    private static final Map<Character, Integer>[] PAINTS = paints();
    private static final String[] HEART = {".rr.rr.", "rwrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."};

    private DevourLooks() {
    }

    @SuppressWarnings("unchecked")
    private static Map<Character, Integer>[] paints() {
        return new Map[]{Map.of('c', 0xC8FFF8, 'd', 0x3CC8C0, 'b', 0x7A5230), Map.of('c', 0x5CE0D8, 'b', 0x7A5230), Map.of('b', 0x8A5C34, 's', 0xF0F0F0),
                Map.of('b', 0x6A4424, 'r', 0xE03038, 'w', 0xFFB0B0), Map.of('y', 0xFFF0A0, 'o', 0xFF9A20, 'b', 0x7A5230), Map.of('g', 0x5CA03C, 'd', 0x8A6040, 'b', 0x6A4830),
                Map.of('w', 0xD8E8F8, 'p', 0xFF50A0), Map.of('o', 0xC88438, 'y', 0xE8B868), Map.of('g', 0x0C5A4C, 'd', 0x18A088, 'k', 0x04201C)};
    }

    // ---- 늘 두르는 것 ----

    /**
     * @param stage 몸에 보이는 단계
     * @param front 입이 열린 자리의 앞쪽 거리
     * @param own   몸 전체가 [흡수]의 모습인가. 아니면 배의 입만 열려 있다.
     * @param age   삼키기 시작한 뒤 지난 시간. 음수면 삼키고 있지 않다.
     */
    static void wear(Wear w, double t, int stage, double front, boolean own, double age) {
        boolean sucking = age >= 0 && age < Gulps.SHUT, shut = age >= Gulps.SHUT && age < 2.8;
        double fast = sucking ? t * 3 : t;
        if (!shut) {
            if (own) gullet(w, front, fast, 10.6, 22.2, 3.4, 1);
            else gullet(w, front, fast, 12, 22.6, 2.8, 0.8);
        }
        haul(w, t, stage, front, shut ? 0 : own ? 1 : 0.8);
        if (!own) return;
        drain(w, 9 + stage * 1.15 + (age < 0 ? 0 : 6 * ramp(0.1, 0.6, age) * (1 - ramp(1.8, 2.6, age))), fast);
        w.halo(0, 20, -7, 44 + stage * 3, 0x18A890, 0.25 + 0.03 * stage);
    }

    /** 목구멍에서 도는 소용돌이 */
    private static void gullet(Wear w, double z, double t, double low, double high, double wide, double glow) {
        double middle = (low + high) / 2, tall = (high - low) / 2 - 1;
        int count = w.near ? 11 : 6;
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < count; i++) {
                double u = wrap(i / (double) count - t * 0.25), a = j * CIRCLE / 3 + u * 5 + t * PI / 2, size = 0.75 * (0.4 + u) * (w.near ? 1 : 1.5);
                w.lit(cos(a) * wide * u * 0.86, middle + sin(a) * tall * u, z + 0.25 + 0.1 * j, size, size, 0.35, u < 0.35 ? PALE : u < 0.7 ? SOUL : DEEP, Twist.lean(a));
            }
        }
        w.halo(0, middle, z + 1.5, 17 * glow, 0x20D0B0, 0.55);
    }

    /** 빨려 드는 땅. 조각이 소용돌이를 그리며 안으로 돈다. */
    private static void drain(Wear w, double radius, double t) {
        int[] rock = {0x1C1218, 0x2A1A22, 0x130C12};
        w.plot(33, radius, 5, cell -> {
            double d = cell.far();
            if (d > 1 || d > 0.86 && cell.chance() < 0.4) return;
            double x = w.sideOf(cell), z = w.frontOf(cell), v = wrap(Math.atan2(z, x) * 3 / CIRCLE + Math.log(d + 0.14) * 1.5 + t * 0.5);
            if (v < 0.3 && d < 0.95) w.gleam(cell, 0.14 + 0.3 * (1 - d), v < 0.08 ? 0xC8FFF0 : v < 0.18 ? SOUL : DEEP);
            else w.tile(cell, 0.5 * d + 0.1, rock[(int) (cell.chance() * 3) % 3]);
        });
        w.ember(radius * 2.6, 0x18B89C, 0.4);
    }

    /** 단계마다 빼앗은 것. heart는 입안에 보이는 심장의 크기 */
    static void haul(Wear w, double t, int stage, double front, double heart) {
        double beat = 1 + 0.16 * Math.pow(Math.max(0, sin(t * CIRCLE)), 4);
        if (heart > 0) heart(w, new Vec3(0, 17.2, front + 0.9), Twist.lean(0.08 * sin(t * PI)), 0.4 * beat * heart);
        if (stage < 3) {
            for (int i = 0; i < 3; i++) {
                double a = i * CIRCLE / 3 + t * CIRCLE / 4;
                heart(w, new Vec3(cos(a) * 11, 19 + 2 * sin(t * PI + i * 2), sin(a) * 9 + 2), Twist.turn(0.5 * sin(a)), 0.42);
            }
        }
        if (stage > 1) arms(w, front);
        if (stage == 3) {
            for (int i = 0; i < 7; i++) {
                double a = i * CIRCLE / 7 + t * CIRCLE / 4;
                orb(w, new Vec3(cos(a) * 12, 14 + 4 * sin(a * 2 + t * PI), sin(a) * 11 + 1), 1.7, i, t);
            }
        }
        if (stage > 3) {
            // 입으로 빨려 드는 두 줄기 경험치
            int count = (stage > 4 ? 8 : 13) / (w.near ? 1 : 2);
            for (int j = 0; j < 2; j++) {
                for (int i = 0; i < count; i++) {
                    double u = wrap(i / (double) count + t / 4 + j * 0.04), a = j * PI + u * CIRCLE * 0.95 + 0.5, far = lerp(17, 1.2, Math.pow(u, 1.3));
                    orb(w, new Vec3(cos(a) * far, lerp(3, 17, ramp(0, 0.9, u)), sin(a) * far * (1 - u * 0.4) + (front + 2) * u), 1.9 * (1 - u * 0.45) * Math.min(1, u * 7), i + j, t);
                }
            }
        }
        if (stage > 4) {
            for (int i = 0; i < 9; i++) {
                double a = PI * (0.04 + 0.92 * i / 8), far = stage > 5 ? 19.5 : 18;
                slot(w, new Vec3(-cos(a) * far, 17 + sin(a) * (far - 1) + 0.4 * sin(t * PI + i * 0.9), -7.5), 0.68, i);
            }
        }
        if (stage < 6) return;
        for (int i = 0; i < 4; i++) {
            double a = i * CIRCLE / 4 + t * CIRCLE / 12 + 0.75;
            plate(w, new Vec3(cos(a) * 15.5, 9 + 1.2 * sin(t * PI + i * 1.7), sin(a) * 13.5 + 1), q(0.12 * sin(t * PI + i), PI / 2 - a, 0), 1.12, i);
        }
        for (int i = 0; i < (w.near ? 3 : 1); i++) {
            double u = wrap(t / 4 + i / 3.0), a = i * 2.1 + u * 3;
            ghost(w, new Vec3(cos(a) * (8 - u * 2), 24 + u * 22, sin(a) * 4 - 5), Twist.turn(0.4 * sin(t * PI + i)), 0.75 * sin(u * PI));
        }
    }

    // ---- 물건 하나 ----

    private static void put(Wear w, Vec3 at, Twist turn, double x, double y, double z, double wide, double high, double deep, int color) {
        w.box(at.add(turn.at(x, y, z)), wide, high, deep, color, turn);
    }

    private static void glow(Wear w, Vec3 at, Twist turn, double x, double y, double z, double wide, double high, double deep, int color) {
        w.lit(at.add(turn.at(x, y, z)), wide, high, deep, color, turn);
    }

    /** 5칸 그림. 옆으로 이어진 같은 색은 한 상자로 놓는다. */
    static void icon(Wear w, Vec3 at, Twist turn, double size, int index) {
        String[] rows = LOOT[index % LOOT.length];
        Map<Character, Integer> paint = PAINTS[index % LOOT.length];
        for (int y = 0; y < 5; y++) {
            for (int x = 0, next; x < 5; x = next) {
                char c = rows[y].charAt(x);
                next = x + 1;
                while (next < 5 && rows[y].charAt(next) == c) next++;
                if (c != '.') put(w, at, turn, ((x + next - 1) / 2.0 - 2) * size, (2 - y) * size, 0, (next - x) * size, size, size * 1.3, paint.get(c));
            }
        }
    }

    private static void slot(Wear w, Vec3 at, double s, int index) {
        Twist none = Twist.NONE;
        put(w, at, none, 0, 0, -0.5 * s, 7 * s, 7 * s, 0.4 * s, 0x23302E);
        glow(w, at, none, 0, 3.7 * s, 0, 8.2 * s, 0.9 * s, 0.9 * s, SOUL);
        glow(w, at, none, 0, -3.7 * s, 0, 8.2 * s, 0.9 * s, 0.9 * s, 0x1C9C88);
        glow(w, at, none, 3.7 * s, 0, 0, 0.9 * s, 6.6 * s, 0.9 * s, 0x1C9C88);
        glow(w, at, none, -3.7 * s, 0, 0, 0.9 * s, 6.6 * s, 0.9 * s, SOUL);
        icon(w, at, none, s * 1.05, index);
    }

    private static void heart(Wear w, Vec3 at, Twist turn, double s) {
        for (int y = 0; y < HEART.length; y++) {
            for (int x = 0; x < 7; x++) {
                char c = HEART[y].charAt(x);
                if (c != '.') glow(w, at, turn, (x - 3) * s, (2.5 - y) * s, 0, s, s, s * 1.6, c == 'w' ? 0xFFD0D4 : x > 4 || y > 3 ? 0xC8203A : 0xFF3048);
            }
        }
    }

    private static final int[] PLATE = {0x5CE8DC, 0x36B8B0, 0xC8FFFA, 0x1F7C78};
    /** 투구, 갑옷, 바지, 신발. 상자마다 자리, 크기, 색 */
    private static final double[][][] PLATES = {
            {{0, 1.6, 0, 5, 1.4, 5, 2}, {0, 0, -2, 5, 2.6, 1, 1}, {2.1, -0.2, 0, 0.9, 2.8, 4.6, 0}, {-2.1, -0.2, 0, 0.9, 2.8, 4.6, 0}, {0, 0.6, 2.2, 5, 0.9, 0.8, 0}, {0, -0.6, 2.3, 0.9, 1.6, 0.7, 2}},
            {{0, -0.4, 1.2, 4.4, 4.6, 0.9, 0}, {0, -0.4, -1.2, 4.4, 4.6, 0.9, 1}, {2.9, 1.3, 0, 1.6, 1.8, 3.2, 2}, {-2.9, 1.3, 0, 1.6, 1.8, 3.2, 2}, {0, 0.8, 1.8, 2.4, 1, 0.4, 2}, {0, -1.4, 1.8, 1.4, 1.4, 0.4, 3}},
            {{0, 2, 0, 4.4, 1.3, 2.8, 2}, {1.3, -0.6, 0, 1.7, 4, 2.4, 0}, {-1.3, -0.6, 0, 1.7, 4, 2.4, 1}},
            {{-1.6, 0.4, -0.3, 1.9, 2.8, 2, 0}, {-1.6, -0.9, 0.7, 1.9, 1.2, 3.4, 2}, {1.6, 0.4, -0.3, 1.9, 2.8, 2, 0}, {1.6, -0.9, 0.7, 1.9, 1.2, 3.4, 2}}};

    static void plate(Wear w, Vec3 at, Twist turn, double s, int index) {
        for (double[] p : PLATES[index]) put(w, at, turn, p[0] * s, p[1] * s, p[2] * s, p[3] * s, p[4] * s, p[5] * s, PLATE[(int) p[6]]);
    }

    /** 어깨에 박힌 검과 팔에 붙은 방패. 복사한 공격력과 방어력이다. */
    private static void arms(Wear w, double front) {
        Twist lean = q(0.35, 0.3, -0.62), side = q(0, -0.55, 0.14);
        Vec3 sword = new Vec3(9.6, 27, -5.4), shield = new Vec3(-11.4, 20, 3.6);
        for (int i = 0; i < 6; i++) {
            put(w, sword, lean, -0.5, i * 2, 0, 1.3, 2.1, 0.9, i % 2 > 0 ? 0xC8D4E0 : 0xA8B4C4);
            put(w, sword, lean, 0.6, i * 2, 0, 1.1, 2.1, 0.7, 0xF4FAFF);
        }
        put(w, sword, lean, 0, 12.4, 0, 1.3, 1.8, 0.8, 0xF4FAFF);
        put(w, sword, lean, 0, -1.7, 0, 6, 1.4, 1.7, 0xD8A030);
        put(w, sword, lean, 0, -4, 0, 1.5, 3.4, 1.5, 0x6A4426);
        put(w, sword, lean, 0, -6.2, 0, 2.2, 1.6, 2.2, 0xFFD060);
        glow(w, sword, lean, 0, 5, 0, 0.5, 9, 1.1, SOUL);
        put(w, shield, side, 0, 0, 0, 7.4, 10, 1.2, 0x8A5C34);
        put(w, shield, side, 0, -5.8, 0, 4.6, 2.2, 1.2, 0x7A5030);
        for (int s = -1; s <= 1; s += 2) put(w, shield, side, s * 3.7, 0, 0.2, 1.1, 10.6, 1.6, 0xB8C4D0);
        put(w, shield, side, 0, 5.2, 0.2, 8.4, 1.1, 1.6, 0xD8E4F0);
        put(w, shield, side, 0, 0, 0.8, 1.3, 8, 0.8, 0xD8E4F0);
        put(w, shield, side, 0, 0.8, 0.8, 5.8, 1.3, 0.8, 0xD8E4F0);
        glow(w, shield, side, 0, 0.8, 1.4, 2, 2, 0.9, SOUL);
    }

    static void orb(Wear w, Vec3 at, double size, int index, double t) {
        double s = size * (0.8 + 0.3 * sin(t * CIRCLE * 1.5 + index));
        w.lit(at, s, s, s, EXPERIENCE[index % 3], q(t * 3 + index, index, 0));
        if (w.near) w.lit(at, s * 0.72, s * 0.72, s * 0.72, 0xFFFFD0, q(index, t * 2, 0));
    }

    /** 삼켜진 사람의 넋 */
    static void ghost(Wear w, Vec3 at, Twist turn, double s) {
        if (s < 0.05) return;
        double[][] parts = {{0, 0, 0, 5, 5, 4.6, 0x7FF0D8}, {0, 2, 0, 5.3, 1.4, 4.9, 0x2A9C88}, {0, 1.6, 2.4, 5.3, 0.9, 0.3, 0x2A9C88}, {-1.7, 0.2, 2.35, 0.8, 0.9, 0.3, 0xFFFFFF}, {-0.95, 0.2, 2.35, 0.8, 0.9, 0.3, 0x0C4A40},
                {1.7, 0.2, 2.35, 0.8, 0.9, 0.3, 0xFFFFFF}, {0.95, 0.2, 2.35, 0.8, 0.9, 0.3, 0x0C4A40}, {0, -1.4, 2.35, 1.6, 0.5, 0.3, 0x1C7060}, {0, -4.6, 0, 4.6, 4.4, 2.4, 0x3CC8B0}, {-3.2, -3.9, 0.3, 1.6, 3.6, 2, 0x58DCC4},
                {3.2, -3.9, 0.3, 1.6, 3.6, 2, 0x58DCC4}, {0, -7.6, 0, 3.4, 1.8, 2, 0x2CB09A}, {0.4, -9.2, 0, 2, 1.6, 1.4, 0x1C7868}};
        for (double[] p : parts) glow(w, at, turn, p[0] * s, p[1] * s, p[2] * s, p[3] * s, p[4] * s, p[5] * s, (int) p[6]);
    }

    /** 머리 위의 단계 표시. 이빨 여섯 개가 차례로 켜진다. */
    static void teeth(Wear w, double y, int lit) {
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 3; j++) {
                Vec3 at = new Vec3((2.5 - i) * 2.5, y - j, 0);
                double wide = 1.7 - j * 0.55;
                if (i < lit) w.lit(at, wide, 1, 0.9, j > 0 ? SOUL : PALE, Twist.NONE);
                else w.box(at, wide, 1, 0.9, 0x4A4458, Twist.NONE);
            }
        }
    }

    static int stained(int color, double part, int index) {
        return shade(color, part, index % 3 > 0 ? 0x2CC8AC : 0xB8FFF0);
    }

}
