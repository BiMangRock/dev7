package levelzombies.client.fx;

import levelzombies.client.Quality;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

import static levelzombies.client.fx.Garden.EMBER;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 각성한 클로리스의 큰 기술 둘에서 함께 쓰는 시든 꽃잎, 뿌리, 재 연기와 빛줄기. 길이는 1/16블록이다. */
final class Wilts {
    static final int WARM = 0xFFB868, RED = 0xFF5A20, SUN = 0xFFE4A8;
    /** 시든 꽃잎의 색과 바싹 마른 껍질의 색 */
    static final int[] LEAFY = {0xFFFFFF, 0xFFD8C0, 0xE0A0A0, 0xB08898}, HUSK = {0xA09070, 0x80705C, 0xB89C78, 0x605448};
    private static final String[] PETALS = {"wilt_petal_a", "wilt_petal_b", "wilt_petal_c"};
    /** 뿌리 모델 한 마디의 길이 */
    private static final double ROOT_LONG = 33;

    private Wilts() {
    }

    /** 시든 꽃잎 한 장. 눈앞에서는 작아져서 화면을 가리지 않는다. */
    static void petal(Garden garden, int index, Vec3 at, double tilt, double turn, double lean, double size, int color) {
        double shown = size * 0.52 * (0.12 + 0.85 * ramp(8, 90, at.distanceTo(garden.eye())));
        String model = PETALS[index % 5 % 3];
        garden.piece(model, model, at, tilt, turn, lean, shown, shown, shown, color);
    }

    /** 터져 나와 빙글빙글 돌며 내려앉는 꽃잎들. power는 퍼지는 거리, up은 솟는 정도 */
    record Scatter(int[] colors, double size, double life, double up) {
        void draw(Garden garden, Vec3 center, double age, int count, double power, double seed) {
            if (age < 0 || age > life) return;
            for (int i = 0; i < count; i++) {
                if (!Quality.keeps(i)) continue;
                double angle = CIRCLE * dice(i, seed), far = power * (0.3 + 0.9 * dice(i, seed + 1)) * (1 - Math.exp(-age * 2.6)), lift = power * up * (0.25 + 0.8 * dice(i, seed + 2));
                double high = center.y + lift * (1 - Math.exp(-age * 4)) - (10 + 14 * dice(i, seed + 3)) * age * age, spin = age * (2 + 3 * dice(i, seed + 4));
                boolean lies = high < 1.2;
                Vec3 at = new Vec3(center.x + Math.sin(angle + age * 0.5) * far, Math.max(1.2, high), center.z + Math.cos(angle + age * 0.5) * far);
                petal(garden, i, at, lies ? 1.45 : spin + i, lies ? i : i + spin, lies ? 0 : spin * 0.7,
                        size * 0.62 * (0.6 + 0.8 * dice(i, seed + 5)) * (1 - ramp(life - 0.7, life, age)), colors[i % colors.length]);
            }
        }
    }

    /**
     * 굵은 마디가 이어지고 가는 뿌리가 감고 도는 뿌리.
     *
     * @param upto 자란 정도
     * @param beat 그 자리로 두근거림이 지나가는 정도. 1에 가까운 마디는 속이 달아오른다.
     */
    static void root(Garden garden, DoubleFunction<Vec3> path, int count, DoubleUnaryOperator wide, double upto, DoubleUnaryOperator beat) {
        Vec3 from = path.apply(0), twined = null;
        for (int i = 0; i < count; i++) {
            double part = (i + 1.0) / count, middle = part - 0.5 / count;
            if (part > upto + 1e-6) break;
            Vec3 to = path.apply(part), way = to.subtract(from);
            double length = way.length(), heat = beat.applyAsDouble(middle), thick = wide.applyAsDouble(middle) * (1 + 0.35 * heat);
            if (length < 0.3 || thick < 0.03) {
                from = to;
                continue;
            }
            link(garden, from, to, thick, i * 0.8, heat);
            Vec3 side = way.cross(Math.abs(way.y) > length * 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(way).normalize();
            Vec3 start = twined == null ? ring(from, side, up, 5.2 * thick, i * 1.25) : twined, end = ring(to, side, up, 5.2 * thick, (i + 1) * 1.25);
            link(garden, start, end, thick * 0.48, i * 1.7, heat);
            twined = end;
            if (heat > 0.35) garden.light(GLOW, 0, mix(from, to, 0.5), 30 * thick * heat + 10).tint(RED).alpha(0.5 * heat);
            from = to;
        }
    }

    private static Vec3 ring(Vec3 center, Vec3 side, Vec3 up, double far, double angle) {
        return center.add(side.scale(far * Math.cos(angle))).add(up.scale(far * Math.sin(angle)));
    }

    private static void link(Garden garden, Vec3 from, Vec3 to, double thick, double roll, double heat) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        garden.piece("ash_root", heat > 0.35 ? "ash_root_hot" : "ash_root", mix(from, to, 0.5), -Math.asin(Mth.clamp(way.y / length, -1, 1)), Math.atan2(way.x, way.z), roll,
                thick * 0.52, thick * 0.52, length / ROOT_LONG, 0xFFFFFF);
    }

    static void smoke(Garden garden, Vec3 center, double part, double far, double size, int count, int color, double alpha, double seed) {
        if (part <= 0 || part >= 1) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double angle = i * 2.4 + seed, away = far * (0.35 + 0.65 * dice(i, seed + 3)) * (1 - Math.pow(1 - part, 2.2));
            garden.plain("bloom_smoke" + i % 3, 1 + 7.5 * part, center.add(Math.sin(angle) * away, 4 + size * 0.4 * dice(i, seed + 4) + 14 * part, Math.cos(angle) * away), size * (1 + part))
                    .turn(i).tint(color).alpha(alpha * (1 - ramp(0.5, 1, part)));
        }
    }

    /** 구멍에서 땅까지 새어 드는 빛줄기. from과 to의 굵기는 절반이다. */
    static void shaft(Garden garden, Vec3 from, Vec3 to, double narrow, double wide, int color, double alpha, double time, double seed) {
        if (alpha < 0.02) return;
        Vec3 side = to.subtract(from).cross(garden.eye().subtract(mix(from, to, 0.5))).normalize();
        for (int i = 0; i < 2; i++) {
            double part = i == 0 ? 1 : 0.5;
            Vec3 above = side.scale(narrow * part), below = side.scale(wide * part);
            garden.band("w_shaft", new Vec3[]{from.add(above), to.add(below)}, new Vec3[]{from.subtract(above), to.subtract(below)}, color, 0.42 * alpha, true);
        }
        garden.groundLight(GLOW, 0, to, wide * 4.4).tint(color).alpha(0.75 * alpha);
        garden.light(GLOW, 0, from, narrow * 5).tint(color).alpha(0.8 * alpha);
        for (int i = 0; i < 14; i++) {
            double part = wrap(time * 0.09 * (1 + dice(i, seed)) + dice(i, seed + 1), 1), far = Mth.lerp(part, narrow, wide) * 0.8;
            garden.light("bloom_mote", i % 4, mix(from, to, part).add(far * Math.sin(i * 2.4 + time * 0.4), 0, far * Math.cos(i * 2.4 + time * 0.4)), 2.6).tint(0xFFF0C8).alpha(alpha * Math.sin(part * Math.PI));
        }
    }

    /** 두 번씩 뛰는 심장 */
    static double thump(double beats) {
        double part = wrap(beats, 1);
        return Math.exp(-Math.pow((part - 0.12) / 0.07, 2)) + 0.7 * Math.exp(-Math.pow((part - 0.34) / 0.07, 2));
    }

    /** 몸이나 꽃에서 떠오르는 불티 */
    static void embers(Garden garden, Vec3 at, double time, double seed, double alpha) {
        for (int i = 0; i < 9; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(time * 0.5 + i / 9.0 + seed * 0.3, 1);
            garden.light("bloom_mote", i % 4, at.add(Garden.around(i * 2.4 + time, 4 + 15 * part, 26 + 34 * part)), 3.2 * (1 - part) + 0.6).tint(i % 2 == 0 ? EMBER : WARM).alpha(alpha * (1 - part));
        }
    }
}
