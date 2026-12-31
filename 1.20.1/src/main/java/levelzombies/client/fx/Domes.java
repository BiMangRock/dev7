package levelzombies.client.fx;

import levelzombies.ability.Domains;
import levelzombies.client.Quality;
import levelzombies.client.myth.SkyView;
import levelzombies.net.Grim;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.GrimProps.PINK;
import static levelzombies.client.fx.GrimProps.TAU;
import static levelzombies.client.fx.GrimProps.v;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.sin;

/** [영역 전개]가 세운 검은 돔. 땅에서 솟아 닫히고, 별이 비치고, 끝나면 유리처럼 깨진다. */
final class Domes {
    /** 반지름을 몇 칸으로 나누는가 */
    private static final double TILES = 8.5;
    /** 언덕이나 구덩이에서도 틈이 없게 땅 아래로 더 내려가는 줄 */
    private static final int BELOW = 3;
    private static final double RISING = Domains.CLOSING / 20.0;

    private static final Map<Integer, SceneView> OPEN = new HashMap<>();

    private Domes() {
    }

    static void clear() {
        OPEN.clear();
    }

    static void onTick() {
        Set<Integer> wanted = new HashSet<>();
        for (int entity : Grims.all()) {
            Grim grim = Grims.of(entity);
            if (grim.radius() <= 0) continue;
            wanted.add(entity);
            if (OPEN.containsKey(entity)) continue;
            Floor floor = new Floor(grim.dome(), grim.radius());
            OPEN.put(entity, EffectScreen.add(new SceneView(new Spot(grim.dome(), 0, 1), grim.dome(), entity, false, EffectScreen.now()).forever()
                    .add(new Wear(0, Double.MAX_VALUE, (w, time) -> stand(w, entity, grim.radius(), floor)))));
        }
        OPEN.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            EffectScreen.remove(entry.getValue());
            return true;
        });
    }

    /** 돔 안의 바닥. 블록마다 높이를 재는 일은 1초에 한 번만 한다. */
    private static final class Floor {
        private final Vec3 center;
        private final int reach;
        private final double[] heights;
        private double measured = -9;

        private Floor(Vec3 center, double radius) {
            this.center = center;
            reach = (int) Math.ceil(radius);
            heights = new double[(reach * 2 + 1) * (reach * 2 + 1)];
        }

        private void draw(Wear w, double t, double radius) {
            boolean measure = t - measured > 1;
            if (measure) measured = t;
            int wide = reach * 2 + 1, baseX = (int) Math.floor(center.x), baseZ = (int) Math.floor(center.z);
            for (int i = 0; i < wide * wide; i++) {
                int bx = baseX + i % wide - reach, bz = baseZ + i / wide - reach;
                double x = bx + 0.5 - center.x, z = bz + 0.5 - center.z, away = Math.sqrt(x * x + z * z);
                if (away > radius - 0.4) continue;
                if (measure) heights[i] = w.painter.floorAt(new Vec3(bx + 0.5, center.y, bz + 0.5));
                double y = heights[i] - center.y, chance = dice(bx, bz);
                if (Double.isNaN(y) || Math.abs(y) > 5 || Quality.get() == Quality.LOW && chance < 0.4) continue;
                // 장면의 좌표는 세계와 앞뒤, 옆이 뒤집혀 있다.
                Wear.Cell cell = new Wear.Cell(-x * 16, y * 16, -z * 16, away / radius, 1, 0, chance, 0, 0, 16);
                w.tile(cell, 0.3, new int[]{0x0A0916, 0x120F22, 0x07060F}[(int) (chance * 977) % 3]);
                double k = dice(bz, bx);
                if (k > 0.55) {
                    double size = k > 0.93 ? 1.6 : 0.8, twinkle = 0.6 + 0.5 * sin(t * PI + k * 60);
                    w.gleam(new Wear.Cell(-x * 16 + (chance - 0.5) * 12, y * 16, -z * 16 + (k - 0.75) * 24, 0, 1, 0, 0, 0, 0, size * twinkle + 0.3), 0.5, k > 0.93 ? 0xFF9AD0 : k > 0.75 ? 0x9AB8FF : 0xFFFFFF);
                }
            }
        }
    }

    private static void stand(Wear w, int entity, double blocks, Floor floor) {
        double t = EffectScreen.now(), age = Grims.domeAge(entity), radius = blocks * 16;
        shell(w, radius, t, age < RISING ? ramp(0, RISING, age) : 1 + clamp((age - RISING) / 0.5) * 0.2, -1);
        double inner = ramp(RISING * 0.5, RISING, age);
        rim(w, radius, inner);
        if (age > RISING * 0.4) floor.draw(w, t, blocks * ramp(RISING * 0.3, RISING, age));
        Vec3 center = w.painter.world(Vec3.ZERO);
        if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(center) < blocks) SkyView.hold((float) (0.3 * inner), 0x0A0818);
    }

    private static void rim(Wear w, double radius, double strength) {
        if (strength < 0.05) return;
        for (int i = 0; i < 70; i++) {
            double a = i * TAU / 70;
            w.lit(cos(a) * radius * 0.97, 0.5, sin(a) * radius * 0.97, 2 * strength, 2.4, radius * 0.08, i % 3 > 0 ? PINK : 0xFFB0DC, Twist.turn(-a));
        }
    }

    /** up은 올라온 정도, broken은 깨지고 지난 시간. 아직 안 깨졌으면 음수 */
    private static void shell(Wear w, double radius, double t, double up, double broken) {
        double size = radius / TILES;
        int rows = (int) Math.ceil(PI / 2 * TILES);
        for (int j = -BELOW; j < rows; j++) {
            double lift = (j + 0.5) / rows * PI / 2, y = j < 0 ? (j + 0.5) * size : sin(lift) * radius, flat = j < 0 ? radius : cos(lift) * radius, risen = up * rows - j;
            if (risen <= 0 || broken > 0 && j < 0) continue;
            int count = (int) Math.max(3, Math.round(TAU * flat / size));
            for (int i = 0; i < count; i++) {
                double a = (i + 0.5 * (j & 1)) / count * TAU, k = clamp(risen), wide = size * 1.03 * k;
                Vec3 at = v(cos(a) * flat, y, sin(a) * flat);
                Twist turn = Twist.turn(-a).then(Twist.lean(j < 0 ? 0 : lift));
                if (broken > 0) {
                    double late = Math.max(0, broken - dice(i, j) * 0.25);
                    at = GrimProps.thrown(at.x, at.y, at.z, i * 7 + j, late, 0.4, 14);
                    turn = turn.then(q(late * 5, late * 4, i));
                    wide *= 1 - ramp(0.9, 1.5, broken);
                }
                if (wide < 0.5) continue;
                boolean edge = risen < 1.6 && up < 1.02;
                w.box(at, size * 0.17, wide, wide, edge ? 0x3A1430 : new int[]{0x0B0A18, 0x100E22, 0x080713}[Math.floorMod(i + j, 3)], turn);
                // 벽의 틈으로 새는 빛. 깨진 조각의 가장자리도 빛난다.
                if (!edge && dice(j * 5 + 2, i + 9) > (broken > 0 ? 0.5 : 0.86)) w.lit(at.add(turn.at(0, wide * 0.5, 0)), size * 0.2, wide * 0.05, wide, PINK, turn);
                if (edge) w.lit(at, size * 0.23, wide * 0.35, wide, PINK, turn);
                double chance = dice(i * 3 + 1, j + 2);
                if (chance <= 0.55 || k <= 0.9 || broken > 0.8) continue;
                double shine = (0.6 + 0.5 * sin(t * PI + chance * 30)) * size * (chance > 0.93 ? 0.13 : 0.06);
                // 안팎에서 모두 보이게 벽의 두 면에 놓는다.
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 star = at.add(turn.at(side * size * 0.12, (dice(i, j + 3) - 0.5) * size * 0.6, (dice(i, j + 5) - 0.5) * size * 0.6));
                    w.lit(star, shine, shine, shine, chance > 0.93 ? 0xFF9AD0 : chance > 0.8 ? 0x9AB8FF : 0xFFFFFF, turn);
                }
            }
        }
    }

    /** 벽에 부딪힌 자리에서 물결이 퍼진다. */
    static void bump(Vec3 wall, int zombie) {
        EffectScreen.add(new SceneView(new Spot(wall, 0, 1), wall, zombie, false, EffectScreen.now()).add(new Wear(0, 0.8, (w, t) -> {
            Twist turn = GrimProps.face(w, Vec3.ZERO);
            double k = t / 0.8;
            for (int ring = 0; ring < 3; ring++) {
                double far = 2 + t * 26 - ring * 4;
                if (far <= 0) continue;
                for (int i = 0; i < 30; i++) {
                    double a = i * TAU / 30;
                    w.lit(turn.at(cos(a) * far, sin(a) * far, 0), 1.6 * (1 - k), 1.6 * (1 - k), 0.8, ring % 2 > 0 ? 0xFFFFFF : PINK, turn.then(Twist.lean(a)));
                }
            }
            w.halo(0, 0, 0, 50 * (1 - k), PINK, 1 - k);
        })));
    }

    static void shatter(Vec3 center, double blocks, int zombie) {
        EffectScreen.add(new SceneView(new Spot(center, 0, 1), center, zombie, false, EffectScreen.now()).add(new Wear(0, 1.6, (w, t) -> {
            shell(w, blocks * 16, t, 1.2, t + 0.001);
            GrimProps.wave(w, Vec3.ZERO, t, 0.9, blocks * 18, PINK, 0xFFFFFF);
        })));
    }
}
