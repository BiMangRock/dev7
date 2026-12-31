package levelzombies.client.nemesis;

import levelzombies.nemesis.FlagStyle;

import java.util.Map;

import static levelzombies.client.nemesis.Cubes.PI;
import static levelzombies.client.nemesis.Cubes.TAU;
import static levelzombies.client.nemesis.Cubes.cos;
import static levelzombies.client.nemesis.Cubes.dice;
import static levelzombies.client.nemesis.Cubes.sin;
import static levelzombies.client.nemesis.Cubes.wrap;

/** 여덟 가지 깃발. 깃대는 x=0, z=0이고 천은 34~53에 걸린다. t는 초 */
final class Flags {
    private static final int GOLD = 0xE0AC3C, BLOOD = 0x7C1418;
    /** 색에 더하면 스스로 빛나는 천이 된다. */
    private static final int LIT = 1 << 24;
    private static final Map<FlagStyle, String[]> EMBLEMS = Map.of(
            FlagStyle.FIRE, new String[]{"...x....", "...xx...", ".x.xxx..", ".xxxxx.x", "xxxoxxxx", "xxooxxxx", "xxoooxx.", ".xxoxxx.", "..xxxx.."},
            FlagStyle.VENOM, new String[]{"x......x", "xx....xx", "xx....xx", "xxx..xxx", ".xx..xx.", ".x....x.", ".o....o.", "........", ".o....o."},
            FlagStyle.FROST, new String[]{"...xx...", "x..xx..x", ".x.xx.x.", "..xxxx..", "xxxooxxx", "..xxxx..", ".x.xx.x.", "x..xx..x", "...xx..."},
            FlagStyle.TRIDENT, new String[]{"x...x...x", "x...x...x", "x...x...x", "xxxxxxxxx", "....x....", "....x....", "....x...."},
            FlagStyle.NECRO, new String[]{"..xxxx..", ".xxxxxx.", "xxxxxxxx", "xoo..oox", "xoo..oox", ".xxxxxx.", "..x..x..", "..x..x.."},
            FlagStyle.HORSE, new String[]{"x......x", "x......x", "xo....ox", "xx....xx", "xo....ox", "xx....xx", ".xx..xx.", "..xxxx.."});

    private Flags() {
    }

    private interface Keep {
        boolean at(int i, int j);
    }

    private interface Paint {
        int at(int i, int j);
    }

    /** 문장의 한 칸. 없으면 0 */
    private static char mark(FlagStyle style, int i, int j) {
        String[] rows = EMBLEMS.get(style);
        if (j < 0 || j >= rows.length || i < 0 || i >= rows[j].length() || rows[j].charAt(i) == '.') return 0;
        return rows[j].charAt(i);
    }

    /** side면 바람에 옆으로 날리는 천이다. */
    private static void cloth(Cubes b, double t, int wide, int high, boolean side, Keep keep, Paint paint) {
        double x0 = side ? 1.4 : -(wide - 1) / 2.0 * 1.5;
        for (int i = 0; i < wide; i++) {
            for (int j = 0; j < high; j++) {
                if (!keep.at(i, j)) continue;
                double v = side ? sin(t * PI * 1.5 - i * 0.55) * 1.6 * i / wide : sin(t * PI - j * 0.45 + i * 0.5) * 0.7 * j / 8;
                int color = paint.at(i, j);
                double x = x0 + i * 1.5, y = 52 - j * 1.5 + (side ? v * 0.4 : 0);
                if ((color & LIT) != 0) b.lit(x, y, 0.8 + v, 1.55, 1.55, 0.6, color & 0xFFFFFF);
                else b.box(x, y, 0.8 + v, 1.55, 1.55, 0.6, color);
            }
        }
    }

    private static void bar(Cubes b, int color, int knob) {
        b.box(0, 53.4, 0.8, 20, 1.2, 1.2, color);
        b.box(0, 56.6, 0, 2.2, 2.4, 2.2, knob);
    }

    /** 깃대까지 그린다. */
    static void draw(Cubes b, FlagStyle style, double t, int[] face) {
        b.box(0, 28, 0, 1.2, 56, 1.2, 0x4A3222);
        cloth(b, style, t, face);
    }

    /** face는 이름의 주인의 얼굴 8x8. 보통 깃발에만 쓴다. */
    static void cloth(Cubes b, FlagStyle style, double t, int[] face) {
        switch (style) {
            case NORMAL -> normal(b, t, face);
            case FIRE -> fire(b, t);
            case VENOM -> venom(b, t);
            case FROST -> frost(b, t);
            case ABSORB -> absorb(b, t);
            case TRIDENT -> trident(b, t);
            case NECRO -> necro(b, t);
            case HORSE -> horse(b, t);
        }
    }

    private static void normal(Cubes b, double t, int[] face) {
        bar(b, 0x4A3222, GOLD);
        cloth(b, t, 12, 13, false, (i, j) -> !(j == 12 && i % 3 == 1), (i, j) -> {
            int x = i - 2, y = j - 2;
            if (y >= -1 && y < 9 && (x == y || 7 - x == y)) return LIT | 0xFF3A24;
            if (x >= 0 && x < 8 && y >= 0 && y < 8) return face[y * 8 + x];
            return i == 0 || i == 11 || j == 0 ? GOLD : BLOOD;
        });
    }

    private static void fire(Cubes b, double t) {
        bar(b, 0x2A1A18, 0xFF8A28);
        java.util.function.IntToDoubleFunction end = i -> 9.6 + 2.2 * sin(i * 2.1) + 1.2 * sin(t * TAU * 1.2 + i * 1.7);
        cloth(b, t, 12, 14, false, (i, j) -> j < end.applyAsDouble(i), (i, j) -> {
            double d = end.applyAsDouble(i) - j;
            if (d < 1) return LIT | 0xFFE48A;
            if (d < 2) return LIT | 0xFF8A24;
            if (d < 3) return 0x2A1412;
            char m = mark(FlagStyle.FIRE, i - 2, j);
            return m == 'o' ? LIT | 0xFFE48A : m != 0 ? LIT | 0xFF7A1C : (i + j * 3) % 7 != 0 ? 0x4A1A16 : 0x5C241C;
        });
        for (int i = 0; i < 9; i++) {
            double a = wrap(t * 0.8 + i / 9.0);
            b.lit((i - 4) * 2.2 + sin(a * 6 + i), 36 + a * 20, 2, 1.1 * (1 - a), 1.1 * (1 - a), 1, a < 0.4 ? 0xFFD060 : 0xFF6A1C);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < 3; j++) {
                double a = wrap(t * 1.5 + j / 3.0);
                b.lit(side * 9, 54 + a * 5, 0.8, 2 * (1 - a), a < 0.4 ? 0xFFE080 : 0xFF8428);
            }
        }
    }

    private static void venom(Cubes b, double t) {
        bar(b, 0x3A3A22, 0xA8E04A);
        cloth(b, t, 12, 15, false, (i, j) -> j < 9 + (int) (5 * dice(i, 3)), (i, j) -> {
            char m = mark(FlagStyle.VENOM, i - 2, j - 1);
            return m == 'o' ? LIT | 0xB8FF4A : m != 0 ? 0xF0ECD0 : j > 9 ? LIT | 0x86D83A : (i * 3 + j) % 5 != 0 ? 0x2C5A26 : 0x377030;
        });
        double[][] drops = {{-6.8, 0}, {-2, 0.35}, {2.6, 0.7}, {7, 0.5}};
        for (double[] drop : drops) {
            double a = wrap(t * 0.7 + drop[1]);
            b.lit(drop[0], 33 - 22 * a * a, 1, 1.3, 2, 1.3, 0xA8F04A);
        }
        for (int e = -1; e <= 1; e += 2) for (int j = 0; j < 5; j++) b.box(e * (10.4 + 0.8 * sin(j * 1.4 + t * 2)), 53 - j * 2, 0.8, 1.7, 2.1, 1.7, j == 4 ? 0xA8E04A : j % 2 > 0 ? 0x3C7A30 : 0x2C5A26);
    }

    private static final int[] ICICLES = {13, 10, 14, 9, 11, 15, 10, 12, 9, 14, 10, 13};

    private static void frost(Cubes b, double t) {
        bar(b, 0x7AA8C8, 0xD8F8FF);
        cloth(b, t * 0.25, 12, 16, false, (i, j) -> j < ICICLES[i], (i, j) -> {
            if (j >= ICICLES[i] - 1) return LIT | 0xF0FDFF;
            if (j >= ICICLES[i] - 3) return LIT | 0xA8E4FF;
            char m = mark(FlagStyle.FROST, i - 2, j);
            return m == 'o' ? LIT | 0xFFFFFF : m != 0 ? LIT | 0xC8F2FF : (i + j) % 4 != 0 ? 0x2C6A9C : 0x3A80B4;
        });
        for (int i = 0; i < 6; i++) b.box((i - 2.5) * 3.4, 51.6 - i % 2, 1.4, 1.1, 3 + i % 3 * 1.4, 1.1, 0xD8F6FF);
        for (int i = -1; i <= 1; i++) b.lit(i * 1.8, i == 0 ? 60.25 : 59, 0, 1.5, i == 0 ? 6.5 : 4, 1.5, 0xA8E4FF, 0, 0, -i * 0.35);
        for (int i = 0; i < 7; i++) {
            double a = wrap(t * 0.3 + i / 7.0);
            b.lit((i - 3) * 3 + sin(a * 6 + i) * 2, 54 - a * 26, 3, 0.7, 0xFFFFFF);
        }
    }

    private static void absorb(Cubes b, double t) {
        bar(b, 0x3A2C3A, 0x40FFD0);
        double open = 0.5 + 0.5 * sin(t * PI);
        cloth(b, t, 12, 14, false, (i, j) -> !(j == 13 && i % 2 > 0) && !(j == 12 && i % 4 == 1), (i, j) -> {
            double x = (i - 5.5) / 5.2, y = (j - 5.5) / (3 + 1.6 * open), r = x * x + y * y;
            if (r > 1.25) return (i + j) % 5 != 0 ? 0x2C1C34 : 0x3A2644;
            if (r > 0.8) return 0x8A2C4C;
            if (Math.abs(y) > 0.5 && i % 2 > 0) return 0xF6EED8;
            return LIT | (sin(Math.atan2(y, x) * 2 + r * 6 - t * PI * 2) > 0.2 ? 0x40FFD0 : 0x0C6A5C);
        });
        for (int j = 0; j < 7; j++) b.box(sin(t * PI - j * 0.6) * 0.5 * j / 2, 42 - j * 1.7, 2.4 + 0.3 * j, 3.4 - j * 0.22, 1.9, 1, j % 2 > 0 ? 0xD84A6C : 0xC03C5C);
        for (int e = -1; e <= 1; e += 2) b.lit(e * 5, 51, 1.7, 2, 1.6, 0.6, 0x40FFD0);
    }

    private static void trident(Cubes b, double t) {
        b.box(0, 57, 0, 1.2, 3, 1.2, 0x2FA8B8);
        b.box(0, 58.4, 0, 7.4, 1.2, 1.2, 0x7BE8E8);
        for (int x = -3; x <= 3; x += 3) b.box(x, x == 0 ? 62 : 61, 0, 1.2, x == 0 ? 7 : 5, 1.2, 0xB8FFF8);
        cloth(b, t, 18, 11, true, (i, j) -> i < 18 - Math.max(0, 6 - Math.abs(j - 5) * 1.3) && j >= i * 0.09 && j <= 10 - i * 0.09, (i, j) -> {
            if (mark(FlagStyle.TRIDENT, i - 2, j - 2) != 0) return LIT | 0xAEF8F4;
            return j <= i * 0.09 + 1 || j >= 9 - i * 0.09 ? 0xE8E0C0 : (i + j) % 5 != 0 ? 0x17647E : 0x1F7A94;
        });
    }

    private static void necro(Cubes b, double t) {
        b.box(0, 53.6, 0.8, 21, 1.7, 1.7, 0xE4DCC4);
        for (int e = -1; e <= 1; e += 2) for (int f = -1; f <= 1; f += 2) b.box(e * 10.8, 53.6 + f * 0.9, 0.8, 2, 1.8, 2, 0xF2ECD8);
        b.box(0, 60.4, 0, 6.4, 5, 6, 0xE4DCC4);
        b.box(0, 57.2, 0.6, 4.4, 1.8, 4.6, 0xD0C6AA);
        for (int e = -1; e <= 1; e += 2) {
            b.box(e * 1.5, 60.2, 3.1, 1.8, 1.8, 0.5, 0x18101E);
            b.lit(e * 1.5, 60.2, 3.4, 0.9, 0.9, 0.4, 0xC05CFF);
        }
        cloth(b, t, 12, 16, false, (i, j) -> j < 11 + 4 * dice(i, 7) && !(dice(i + 3, j + 1) > 0.93 && j > 9), (i, j) -> {
            char m = mark(FlagStyle.NECRO, i - 2, j - 1);
            return m == 'o' ? LIT | 0xB04CFF : m != 0 ? 0xCFC6B0 : (i + j * 2) % 7 != 0 ? 0x281A34 : 0x362446;
        });
        for (int e = -1; e <= 1; e += 2) {
            for (int j = 0; j < 4; j++) b.box(e * 9.6, 50.6 - j * 2.2, 0.8, j % 2 > 0 ? 0.8 : 1.8, 2, 1, 0x86808C);
            b.box(e * 9.6, 42, 0.8, 2.6, 2.6, 2.2, 0xE4DCC4);
            b.lit(e * 9.6, 42, 2, 1.6, 0.7, 0.4, 0xB04CFF);
        }
        for (int i = 0; i < 5; i++) {
            double a = wrap(t * 0.45 + i / 5.0);
            b.lit(sin(a * 5 + i * 2) * 9, 38 + a * 24, 3, 1.3 * (1 - a), 1.3 * (1 - a), 1, 0xB86CFF);
        }
    }

    private static void horse(Cubes b, double t) {
        b.box(0, 57.6, 0, 1.8, 2.4, 1.8, 0xC8CCD0);
        b.box(0, 60.4, 0, 1.2, 3.6, 1.2, 0xEEF0F2);
        b.box(0, 55.6, 0, 3.6, 1.6, 3.6, GOLD);
        for (int k = 0; k < 9; k++) {
            for (int j = 0; j < 11; j++) {
                double a = k / 9.0 * TAU, w = sin(t * PI * 1.3 - j * 0.5 + k) * 0.24 * j;
                b.box(cos(a) * 1.5 - j * 0.5 + w, 54.4 - j * 1.6, sin(a) * 1.5 - j * 0.12, 1, 1.9, 1, j > 8 ? 0x6A4A34 : (k + j) % 3 != 0 ? 0x2A1C18 : 0x3C2820);
            }
        }
        cloth(b, t, 17, 13, true, (i, j) -> Math.abs(j - 6) <= 6.4 - i * 0.38, (i, j) -> {
            char m = mark(FlagStyle.HORSE, i - 1, j - 2);
            return m == 'o' ? LIT | 0xFFF0B0 : m != 0 ? 0xD8DCE0 : Math.abs(j - 6) > 5.2 - i * 0.38 ? GOLD : (i + j) % 5 != 0 ? 0x5A2C70 : 0x6C3A84;
        });
    }
}
