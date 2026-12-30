package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.slab;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 상자 몇 개로 만드는 꽃잎, 하트, 작은 꽃과 그것들이 흩날리는 모양. 길이는 1/16블록이다. */
final class Snips {
    /** 하트의 줄마다 칸 */
    private static final String[] HEART = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
    private static final int[] HEART_COLORS = {0xFF6078, 0xFF2848, 0xF01840, 0xD81038, 0xB00C30, 0x880824};
    /** 반으로 깨진 하트의 줄마다 {가운데에서 먼 거리, 너비} */
    private static final double[][] HALF = {{2, 2}, {2, 3}, {2, 3}, {1.5, 3}, {1, 2}, {0.5, 1}};

    private Snips() {
    }

    /** 두께 있는 꽃잎 한 장. 밑동에서 turn 쪽으로 tilt만큼 벌어지고 끝은 다른 색이다. */
    static void petal(Solid ground, Vec3 base, double turn, double tilt, double wide, double high, double deep, int color, int tip, double far) {
        double curl = -0.16, out = far + Math.sin(tilt) * high * 0.68, up = Math.cos(tilt) * high * 0.68, end = tilt - curl;
        slab(ground, base.add(around(turn, far + Math.sin(tilt) * high * 0.34, Math.cos(tilt) * high * 0.34)), -tilt, -turn, 0, wide, high * 0.72, deep, color);
        slab(ground, base.add(around(turn, out + Math.sin(end) * high * 0.16, up + Math.cos(end) * high * 0.16)), -end, -turn, 0, wide * 0.76, high * 0.38, deep * 1.12, tip);
    }

    /** 흩날리는 꽃잎. 크기는 넝쿨잎을 1로 본다. */
    static void petal(Solid ground, Vec3 base, double turn, double tilt, double wide, double size, int[] colors, int index) {
        if (size > 0.05) petal(ground, base, turn, tilt, wide * size, wide * 1.65 * size, wide * 0.38 * size, colors[index % 2], colors[2], 0);
    }

    /** 얼굴처럼 하늘을 조금 보는 꽃. colors는 꽃잎 둘, 속, 줄기 */
    static void flower(Solid ground, Vec3 at, double size, double turn, int[] colors, int count, double cup) {
        if (size < 0.08) return;
        double high = 11 * size, lean = -0.75, cy = Math.cos(turn), sy = Math.sin(turn), cp = Math.cos(lean), sp = Math.sin(lean);
        slab(ground, at.add(0, high / 2, 0), 0, turn, 0, 1.1 * size, high, 1.1 * size, colors[3]);
        for (int i = 0; i <= count; i++) {
            boolean core = i == count;
            double angle = i * CIRCLE / count, far = core ? 0 : 3.5 * size, x = -Math.sin(angle) * far, y = Math.cos(angle) * far, w = core ? size : cup * size;
            double up = y * cp - w * sp, out = y * sp + w * cp;
            Vec3 place = at.add(x * cy + out * sy, high + up, -x * sy + out * cy);
            if (core) slab(ground, place, lean, turn, 0, 3 * size, 3 * size, 1.8 * size, colors[2]);
            else slab(ground, place, lean, turn, angle, Math.min(4.2, 15.0 / count) * size, 4.4 * size, 1.1 * size, colors[i % 2]);
        }
    }

    /** 어두운 곳에서도 밝은 조각 */
    private static void bright(Solid ground, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        ground.box(Solid.Kind.GLOW, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, tilt, turn, lean);
    }

    static void heart(Solid ground, Vec3 at, double size, double turn) {
        if (size < 0.05) return;
        double cos = Math.cos(turn), sin = Math.sin(turn);
        for (int row = 0; row < HEART.length; row++) {
            for (int i = 0, wide; i < 7; i += wide) {
                wide = 1;
                if (HEART[row].charAt(i) == '0') continue;
                while (i + wide < 7 && HEART[row].charAt(i + wide) == '1') wide++;
                double x = (i + wide / 2.0 - 3.5) * size;
                bright(ground, at.add(x * cos, (2.5 - row) * size, -x * sin), 0, turn, 0, wide * size, size, 2.6 * size, HEART_COLORS[row]);
            }
        }
        bright(ground, at.add(-1.5 * size * cos + 1.5 * size * sin, 1.5 * size, 1.5 * size * sin + 1.5 * size * cos), 0, turn, 0, size, size, 0.4 * size, 0xFFFFFF);
    }

    /** 하트가 반으로 갈라져 떨어진다. */
    static void broken(Solid ground, Vec3 at, double age, double size, double turn) {
        if (age < 0 || age > 0.9) return;
        double left = size * (1 - ramp(0.5, 0.9, age));
        for (int side = -1; side <= 1; side += 2) {
            double angle = side * age * 1.6, cos = Math.cos(angle), sin = Math.sin(angle);
            for (int row = 0; row < HALF.length; row++) {
                double x = side * (HALF[row][0] + row % 2 * 0.4) * left, y = (2.5 - row) * left, across = side * (1.5 + 16 * age) + x * cos + y * sin;
                bright(ground, at.add(across * Math.cos(turn), 22 * age - 62 * age * age + y * cos - x * sin, -across * Math.sin(turn)), 0, turn, -angle, HALF[row][1] * left, left, 2.6 * left, HEART_COLORS[row]);
            }
        }
    }

    /** 회복을 나타내는 초록 십자 */
    static void cross(Solid ground, Vec3 at, double size, double turn) {
        if (size < 0.3) return;
        bright(ground, at, 0, turn, 0, 3 * size, size, size, 0x7CF060);
        bright(ground, at, 0, turn, 0, size, 3 * size, size * 1.02, 0x7CF060);
        bright(ground, at, 0, turn, 0, size * 1.02, size * 1.02, size * 1.2, 0xE0FFC0);
    }

    /** 네모로 된 작은 해골 */
    static void skull(Solid ground, Vec3 at, double size, double turn) {
        if (size < 0.08) return;
        double cos = Math.cos(turn), sin = Math.sin(turn);
        double[][] parts = {{0, 0, 0, 9, 7, 5, 0xE8D8FF}, {0, -4.4, 0, 5.4, 3, 4.4, 0xC8B0EC}, {-2.2, -0.4, 2.2, 2.4, 2.6, 1.4, 0x3C1068}, {2.2, -0.4, 2.2, 2.4, 2.6, 1.4, 0x3C1068},
                {-1.2, -5, 2.1, 0.7, 2, 0.6, 0x3C1068}, {1.2, -5, 2.1, 0.7, 2, 0.6, 0x3C1068}};
        for (double[] p : parts) slab(ground, at.add((p[0] * cos + p[2] * sin) * size, p[1] * size, (p[2] * cos - p[0] * sin) * size), 0, turn, 0, p[3] * size, p[4] * size, p[5] * size, (int) p[6]);
    }

    /** 두꺼운 꽃잎이 고리를 이루며 날아간다. */
    static void gust(Solid ground, Vec3 center, double age, double size, int[] colors, double life, int count) {
        if (age < 0 || age > life) return;
        double part = age / life, radius = size / 2 * (0.18 + 0.82 * (1 - Math.pow(1 - part, 2.2)));
        for (int i = 0; i < count; i++) {
            double angle = i * CIRCLE / count + 1.6 * part + size, left = (1 - ramp(0.55, 1, part)) * (0.75 + 0.6 * dice(i, 62));
            double high = Math.max(1.5 - center.y, (3 + 15 * dice(i, 63)) * Math.sin(part * Math.PI) - 5 * part);
            petal(ground, center.add(around(angle, radius * (0.8 + 0.36 * dice(i, 61)), high)), angle + age * 5 + i, 1.1 + age * 6 + i, 3.4, left, colors, i);
        }
    }

    static void sparks(Solid ground, Vec3 center, double age, int count, double power, int color, double seed) {
        if (age < 0 || age > 0.6) return;
        double size = 2.2 * (1 - age / 0.6);
        for (int i = 0; i < count; i++) {
            double angle = CIRCLE * dice(i, seed + 5), up = dice(i, seed + 6) * 1.3 - 0.1, far = power * (0.4 + 0.8 * dice(i, seed + 7)) * (1 - Math.pow(1 - age / 0.6, 2));
            slab(ground, center.add(Math.sin(angle) * Math.cos(up) * far, Math.sin(up) * far, Math.cos(angle) * Math.cos(up) * far), age * 9, i, i, size, size, size, color);
        }
    }

    /** 범위를 알려 주는 가벼운 꽃잎. 범위 끝에서 식물 쪽으로 흘러들고, spreads면 범위 끝까지 퍼진다. */
    static void drift(Solid ground, double range, int count, double shown, double time, int[] colors, boolean spreads) {
        if (shown < 0.02) return;
        for (int i = 0; i < count; i++) {
            double part = wrap(time * 0.8 + dice(i, 71), 1), angle = i * 2.4 + part * 0.7, far = range * (spreads ? 0.3 + 0.7 * part : 1 - 0.6 * part * part);
            double size = shown * Math.min(1, Math.min(part * 5, (1 - part) * 5)) * (0.8 + 0.5 * dice(i, 72));
            petal(ground, around(angle, far, 4 + 7 * dice(i, 73) + 2 * Math.sin(time * 3 + i)), angle + time * 3, 1.3 + time * 2 + i, 1.8, size, colors, i);
        }
    }
}
