package levelzombies.client.dawn;

import levelzombies.client.mob.BoneModel;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Follower;
import levelzombies.net.Vision;
import net.minecraft.world.phys.Vec3;

import static levelzombies.client.dawn.Brush.CREAM;
import static levelzombies.client.dawn.Brush.DYES;
import static levelzombies.client.dawn.Brush.GOLD;
import static levelzombies.client.dawn.Brush.LIGHT;
import static levelzombies.client.dawn.Brush.RUBY;
import static levelzombies.client.dawn.Brush.WHITE;
import static levelzombies.client.dawn.Brush.hash;
import static levelzombies.client.dawn.Brush.lin;
import static levelzombies.client.dawn.Brush.mix;
import static levelzombies.client.dawn.Brush.ramp;

/** 마지막 제물과 여명의 하늘, 떨어지는 프리즘 */
final class LastSights {
    /** 구한 수마다의 하늘: 땅 가까이, 지평선, 하늘 꼭대기 */
    private static final int[][] SKIES = {
            {0x380818, 0xB42428, 0x08020C}, {0x601420, 0xE05030, 0x180618}, {0x8C2434, 0xF46A34, 0x240A2E}, {0xD87850, 0xFFBC60, 0x5C3C74},
            {0xE0A080, 0xFFD48C, 0x6C649C}, {0xE8D0C4, 0xFFECBC, 0x7894CC}, {0xF0E8EC, 0xFFFFFF, 0x84B4EC}};
    /** 신도에게서 떼어 낸 장비가 도는 자리 */
    private static final double ORBIT_X = 86;
    private static final double ORBIT_Z = 50;
    private static final double ORBIT_UP = 66;
    private static final double SPREAD = 10.6;

    private LastSights() {
    }

    // ---- 늘 보이는 것 ----

    static void sky(Brush b, int saved, double strength) {
        int[] colors = SKIES[saved];
        b.sky(colors[0], colors[1], colors[2], strength);
    }

    /** 제물이 된 신도의 장비가 신의 둘레를 돈다. */
    static void heirs(Brush b, DawnPriest priest) {
        int count = 0, index = 0;
        for (Follower.Kind kind : Follower.Kind.values()) if (priest.inherits(kind)) count++;
        for (Follower.Kind kind : Follower.Kind.values()) {
            if (!priest.inherits(kind)) continue;
            double a = b.clock * 0.5 + index++ * Math.PI * 2 / count;
            Vec3 at = new Vec3(Math.sin(a) * ORBIT_X, ORBIT_UP + 6 * Math.sin(b.clock * 1.6 + index), Math.cos(a) * ORBIT_Z);
            Brush.still("dawn_gear_" + kind.id());
            b.model("dawn_gear_" + kind.id(), "dawn_" + kind.id(), at, Math.toDegrees(a), 0, 0.75);
            b.glow(at, 46, GOLD, 0.7);
        }
    }

    /** 광폭해진 신을 두른 주황빛 불길 */
    static void rage(Brush b, double tall) {
        b.glow(0, tall * 0.55, 0, 200 + 20 * Math.sin(b.clock * 14), 0xFF7A20, 1);
        for (int i = 0; i < 26; i++) {
            double q = (b.clock * 1.3 + hash(i)) % 1, a = i * 2.4 + b.clock, r = 22 * (1 - q * 0.6);
            b.bit(Math.sin(a) * r, q * tall * 1.3, Math.cos(a) * r, 5 * (1 - q), i % 2 == 0 ? 0xFF7A20 : 0xFFB040, q * 7);
        }
    }

    /** 신의 곁에 늘 떠 있는 심판경 */
    static void mirror(Brush b, double tall) {
        double a = b.clock * 0.35;
        Vec3 at = new Vec3(Math.sin(a) * 38, tall * 0.9 + 4 * Math.sin(b.clock * 1.3), Math.cos(a) * 38);
        BoneModel hexa = Brush.still("dawn_hexa");
        hexa.bone("s").rotation[2] = (float) (b.clock * 20 % 360);
        b.model("dawn_hexa", at, Math.toDegrees(a) + 180, 0, 0.42);
        b.glow(at.add(0, 12, 0), 34, CREAM, 0.5);
    }

    // ---- 마지막 제물 ----

    static final class Offer extends Sight {
        Offer(Vision vision) {
            super(vision, 17, false);
        }

        @Override
        void draw(Brush b, double u) {
            int saved = (int) vision.number();
            Vec3 boss = boss(b), chest = boss.add(0, 52, 0);
            // 최종 단계의 모습이 되기 전까지는 여기서 하늘을 물들인다.
            if (priest() == null || !priest().isLast()) sky(b, saved, 0.7 * ramp(1, 8, u) * (1 - ramp(16, 17, u)));
            double cracks = ramp(0.2, 2.4, u) * (1 - ramp(11.4, 13, u));
            for (int i = 0; i < 14; i++) {
                Vec3 from = Vec3.ZERO;
                double a = i * 0.449;
                for (int j = 1; j <= 5; j++) {
                    a += (hash(i * 7 + j) - 0.5) * 0.9;
                    double part = Brush.clamp(cracks * 6 - j);
                    Vec3 to = from.add(Math.sin(a) * 34 * part, 0, Math.cos(a) * 34 * part);
                    b.ray(from.add(0, 1, 0), to.add(0, 1, 0), 3.4, DYES[saved], cracks);
                    b.ray(from.add(0, 1, 0), to.add(0, 1, 0), 1.4, WHITE, cracks);
                    if (j % 2 == 0) b.beam(to.x, to.z, 5, 60, CREAM, 0.4 * cracks * part);
                    from = to;
                }
            }
            for (int i = 0; i < vision.places().size(); i++) {
                Vec3 spot = b.local(vision.places().get(i));
                double burst = 4.4 + i * 0.34, on = ramp(2.2, 3.4, u) * (1 - ramp(burst + 0.4, burst + 1.2, u));
                b.beam(spot.x, spot.z, 13 * on, 420, CREAM, 1.1 * on, spot.y, b.clock);
                b.glow(spot.add(0, 24, 0), 90 * on, WHITE, on * ramp(burst - 1.4, burst, u));
                // 머리 위의 후광이 떠올라 신에게 날아간다.
                double fly = ramp(7.2 + i * 0.12, 8.5 + i * 0.1, u);
                if (u < burst || fly >= 1) continue;
                Vec3 halo = Sights.lerp(spot.add(0, 44 + 24 * ramp(burst, burst + 1.2, u), 0), chest, fly);
                b.seal(halo, 11 * (1 - 0.4 * fly), -Math.PI / 2 + 0.3, 0, b.clock * 3, GOLD, 1.6);
                b.glow(halo, 52, CREAM, 1.1);
                if (fly > 0) b.ray(halo, Sights.lerp(spot.add(0, 68, 0), chest, Math.max(0, fly - 0.2)), 5, GOLD, 0.8);
            }
            double in = ramp(7.6, 10.2, u) * (1 - ramp(10.5, 10.7, u));
            b.glow(chest, 260 * in, WHITE, 1.3 * in);
            for (int i = 0; i < 40; i++) {
                double q = (b.clock * 0.9 + hash(i)) % 1, a = hash(i * 3) * 6.28, r = 130 * (1 - q);
                b.bit(chest.x + Math.sin(a) * r, chest.y + (hash(i * 7) - 0.5) * 120 * (1 - q), chest.z + Math.cos(a) * r, 4 * in * Math.sin(q * Math.PI), LIGHT[i % 4], q * 6);
            }
            double w = u - SPREAD;
            if (w <= 0) return;
            double o = 1 - lin(0.6, 3.4, w);
            b.glow(chest, 700, DYES[saved], 1.6 * (1 - lin(0, 1.6, w)));
            for (int i = 0; i < 3; i++) b.sigil(boss.x, boss.z, 330 * (1 - Math.pow(1 - lin(i * 0.15, 1.8 + i * 0.3, w), 2)), i == 1 ? WHITE : DYES[saved], 1.2 * o, b.clock * (i - 1), 1.4);
            b.burst(chest.x, chest.y, chest.z, w, RUBY, 260, 130, 1.8, 6, 2);
            b.ring(boss.x, boss.z, w, 260, LIGHT, 110, 1.8, 5);
            b.falling(0, -20, w, 80, 190, 150, 11, 6);
        }
    }

    /** 신도 하나가 빛으로 흩어진다. */
    static final class Offered extends Sight {
        Offered(Vision vision) {
            super(vision, 2, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = 1 - lin(0.1, 1.2, u);
            b.glow(0, 20, 0, 260, WHITE, 1.5 * k);
            b.beam(0, 0, 26 * k, 420, CREAM, 1.3 * k);
            b.burst(0, 18, 0, u, LIGHT, 80, 60, 1.2, 4, start);
            b.ring(0, 0, u, 80, LIGHT, 46, 0.9, 3.6);
            b.falling(0, 0, u, 14, 40, 60, start * 3, 2);
        }
    }

    // ---- 하늘의 프리즘 ----

    /** 금테를 두른 색유리 보석이 곧게 떨어져 박히고 산산이 깨진다. */
    static final class PrismFall extends Sight {
        private static final double STAND = 0.35;
        private final double warn;

        PrismFall(Vision vision) {
            super(vision, (vision.places().isEmpty() ? 1.4 : vision.places().get(0).x) * 1.25 + 1.6, true);
            warn = vision.places().isEmpty() ? 1.4 : vision.places().get(0).x;
        }

        @Override
        void draw(Brush b, double u) {
            double w = u / pace - warn, size = vision.number(), radius = 16 * size, k = ramp(-warn, -warn * 0.5, w);
            int color = RUBY[vision.subject() < 0 ? 0 : vision.subject() % RUBY.length];
            if (w < 0.25) {
                // 바닥의 별 무늬 예고
                b.sigil(0, 0, radius * k, color, 1.2 + 0.4 * Math.sin(b.clock * 12) * ramp(-0.5, 0, w), b.clock * 0.8, 0.8);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4, far = radius * (i % 2 == 0 ? 1.15 : 0.6) * k;
                    b.ray(new Vec3(0, 1, 0), new Vec3(Math.sin(a) * far, 1, Math.cos(a) * far), 2, color, 0.9 * k);
                }
                b.beam(0, 0, 2 + radius * 0.25 * (1 - lin(-warn, 0, w)), 300, color, 0.5 * k);
            }
            if (w < STAND) {
                double fall = lin(-warn * 0.75, 0, w), y = 330 * (1 - fall * fall);
                b.gem(new Vec3(0, y - 3, 0), size * 0.95 * ramp(-warn * 0.9, -warn * 0.6, w), b.clock * 1.6 * (w < 0 ? 1 : 0) + start, 1);
                if (w < 0) b.ray(new Vec3(0, y + 58 * size, 0), new Vec3(0, y + 150 * size, 0), 6 * size, color, 0.7 * fall);
            }
            b.ring(0, 0, w, radius * 2.1, RUBY, 26, 0.6, 3 * Math.max(0.8, size));
            b.burst(0, mix(6, 30 * size, 0.6), 0, w - STAND, RUBY, 44 * size, 30, 0.8, 3.6 * size, start);
            b.glow(0, 10, 0, 90 * size, color, 1 - lin(0, 0.4, Math.abs(w)));
        }
    }
}
