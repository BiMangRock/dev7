package levelzombies.client.fx;

import com.google.gson.Gson;
import levelzombies.LevelZombies;
import levelzombies.ability.BodySize;
import levelzombies.client.Quality;
import levelzombies.client.look.Looks;
import levelzombies.data.Kind;
import levelzombies.growth.Gear;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** 옆으로 쓰러지는 대신 능력과 등급에 맞게 사라지는 모습. 몸을 작은 조각으로 나누어 놓고 움직인다. */
final class DeathScenes {
    private static final double SECONDS = 2.35;
    private static final double RANGE = 30;
    /** 이 거리부터는 조각을 절반만 놓는다. */
    private static final double SIMPLE = 13;

    private static final Map<String, int[]> SHAPES = new HashMap<>();
    /** 이미 정한 몸 */
    private static final Set<Integer> SEEN = new HashSet<>();
    /** 나오고 있는 장면이 끝나는 시각 */
    private static final List<Double> PLAYING = new ArrayList<>();

    interface Ending {
        void draw(Wear w, double t, int[] shape, int skip);
    }

    private DeathScenes() {
    }

    static void clear() {
        SEEN.clear();
        PLAYING.clear();
    }

    /** 죽은 좀비마다 한 번만 정한다. 한꺼번에 여럿이 죽으면 나머지는 게임의 모습대로 쓰러진다. */
    static void begin(ZombieSync info, LivingEntity zombie) {
        if (SEEN.size() > 500) SEEN.clear();
        if (!SEEN.add(zombie.getId()) || info.kind() != Kind.NORMAL || zombie.isInvisible() || zombie.isPassenger() || Looks.isGone(zombie.getId())) return;
        double now = EffectScreen.now(), away = zombie.position().distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        PLAYING.removeIf(end -> end < now);
        int most = switch (Quality.get()) {
            case HIGH -> 5;
            case NORMAL -> 3;
            case LOW -> 2;
        };
        if (away > RANGE || PLAYING.size() >= most) return;
        String body = Looks.body(info);
        Ending ending = switch (body == null ? "" : body) {
            case "frost" -> DeathScenes::shatter;
            case "blazing" -> DeathScenes::burn;
            case "venom" -> DeathScenes::melt;
            case "cursed" -> DeathScenes::drag;
            case "absorption" -> DevourScenes::burst;
            case "adapt", "domain", "copy", "doom", "seal" -> GrimScenes.ending(body);
            default -> null;
        };
        int grade = Math.min(5, info.grade());
        if (ending == null && grade < 5) return;
        String armor = grade > 0 && Gear.isGear(zombie.getItemBySlot(EquipmentSlot.CHEST)) ? "armor_grade" + grade : null;
        int[] shape;
        if (ending == null) {
            int[] plates = shape("armor_grade5");
            shape = join(plates, shape("grade5"));
            ending = (w, t, all, skip) -> crumble(w, t, all, plates.length, skip);
        } else shape = armor == null ? shape(body) : join(shape(body), shape(armor));

        Looks.hide(zombie.getId());
        PLAYING.add(now + SECONDS);
        // 품질이 낮거나 멀면 조각을 띄엄띄엄 놓고 그만큼 크게 그린다.
        int skip = Math.max(1, (int) Math.round(shape.length / 4.0 / (Quality.get() == Quality.HIGH ? 1300 : Quality.get() == Quality.NORMAL ? 700 : 350))) * (away > SIMPLE ? 2 : 1);
        double size = BodySize.scale(zombie) * (zombie.isBaby() ? 0.5 : 1);
        float yaw = zombie.yBodyRot;
        Ending chosen = ending;
        EffectScreen.add(new SceneView(new Spot(zombie.position(), 0, 1), zombie.position(), zombie.getId(), false, now).follow(zombie.getId())
                .add(new Wear(0, SECONDS, (w, t) -> {
                    w.frame(Vec3.ZERO, yaw, size);
                    chosen.draw(w, t, shape, skip);
                })));
    }

    private static int[] shape(String name) {
        return SHAPES.computeIfAbsent(name, key -> {
            try (InputStream file = Minecraft.getInstance().getResourceManager().getResource(LevelZombies.id("voxels/" + key + ".json")).getInputStream();
                 InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
                return new Gson().fromJson(reader, int[].class);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static int[] join(int[] a, int[] b) {
        int[] all = new int[a.length + b.length];
        System.arraycopy(a, 0, all, 0, a.length);
        System.arraycopy(b, 0, all, a.length, b.length);
        return all;
    }

    interface Piece {
        void put(double x, double y, double z, int color, int index);
    }

    static void pieces(int[] shape, int from, int to, int skip, Piece piece) {
        for (int i = from; i < to; i += 4 * skip) piece.put(shape[i] / 10.0, shape[i + 1] / 10.0, shape[i + 2] / 10.0, shape[i + 3], i / 4);
    }

    /** 띄엄띄엄 놓은 만큼 커지는 조각의 크기 */
    private static double grow(int skip) {
        return Math.sqrt(skip);
    }

    static double fade(double t) {
        return 1 - ramp(1.95, 2.3, t);
    }

    /** 튀어 나가 땅에 멈추는 조각 */
    record Thrown(double x, double y, double z, double time, boolean down) {
        static Thrown of(double x, double y, double z, int i, double age, double wide, double up) {
            double vx = x * wide + (dice(i, 1) - 0.5) * 30, vz = z * wide + (dice(i, 2) - 0.5) * 30, vy = up * (0.4 + dice(i, 3)), g = 90;
            double lands = (vy + Math.sqrt(vy * vy + 4 * g * Math.max(0, y - 0.8))) / (2 * g), k = Math.min(age, lands);
            return new Thrown(x + vx * k, y + vy * k - g * k * k, z + vz * k, k, age >= lands);
        }
    }

    // ---- 5등급: 갑옷이 부서지고 뼈가 무너진다 ----

    private static void crumble(Wear w, double t, int[] shape, int plates, int skip) {
        double c = t - 0.55, big = grow(skip);
        if (c < 0) {
            double shake = sin(t * 95) * 0.7 * ramp(0.1, 0.55, t);
            pieces(shape, plates, shape.length, skip, (x, y, z, color, i) -> w.box(x + shake, y, z, 2 * big, color, Twist.NONE));
            pieces(shape, 0, plates, skip, (x, y, z, color, i) -> w.box(x + shake, y, z, 2 * big, color, Twist.NONE));
            for (int i = 0; i < 16; i++) {
                if (t > 0.1 + i * 0.026) w.lit((dice(i, 1) - 0.5) * 11 + shake, 4 + dice(i, 2) * 28, 5.6 + dice(i, 4) * 0.4, 0.6, 2 + 3 * dice(i, 3), 0.5, 0xE8B8FF, Twist.lean((dice(i, 5) - 0.5) * 2.4));
            }
            return;
        }
        w.flash(0, 20, 2, c, 22, 0xB860FF);
        double f = fade(t) * big;
        pieces(shape, 0, plates, skip, (x, y, z, color, i) -> {
            Thrown h = Thrown.of(x, y, z, i, c, 4.5, 46);
            w.box(h.x, h.y, h.z, 1.9 * f, 1.9 * f, (h.down ? 0.8 : 1.4) * f, color, h.down ? q(PI / 2, 0, i) : q(i + h.time * 9, h.time * 7, i));
        });
        pieces(shape, plates, shape.length, skip, (x, y, z, color, i) -> {
            double b = Math.max(0, c - 0.08 - y * 0.012);
            Thrown h = Thrown.of(x, y, z, i + 900, b, 0.5, 5);
            w.box(h.x, h.y, h.z, 2 * f, color, b > 0 ? q(h.time * 3, i * h.time, 0) : Twist.NONE);
        });
        if (c < 0.35) return;
        double a = clamp((c - 0.35) / 1.4), y = 6 + a * 34;
        w.skull(new Vec3(sin(a * 9) * 3, y, 0), 0.62 * sin(Math.min(1, a * 1.25) * PI), Twist.turn(sin(a * 7) * 0.5), 0.6, 0xC8A8FF, 0x2A1040, 0xFFFFFF);
        w.halo(sin(a * 9) * 3, y, 0, 26, 0xA050FF, 0.6 * sin(a * PI));
    }

    // ---- 서리: 얼어서 산산조각 ----

    private static void shatter(Wear w, double t, int[] shape, int skip) {
        double c = t - 0.8, big = grow(skip);
        if (c < 0) {
            double k = ramp(0, 0.55, t);
            pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> w.box(x, y, z, 2 * big, shade(color, clamp(k * 1.6 - y / 45) * 0.75, i % 3 > 0 ? 0xA8E4F6 : 0xE8FBFF), Twist.NONE));
            for (int i = 0; i < 10; i++) {
                double s = ramp(0.15 + i * 0.03, 0.5 + i * 0.03, t), a = i * CIRCLE / 10;
                w.box(cos(a) * 8, s * 3, sin(a) * 6.5, 2.4 * s, (5 + 5 * dice(i, 2)) * s, 2.4 * s, 0xC4F0FF, q(sin(a) * 0.35, 0, -cos(a) * 0.35));
            }
            for (int i = 0; i < 7 && t > 0.6; i++) w.lit((dice(i, 1) - 0.5) * 8, 8 + dice(i, 2) * 22, 4.6, 0.4, 4 * dice(i, 3) + 2, 0.4, 0xFFFFFF, Twist.lean((dice(i, 4) - 0.5) * 2));
            return;
        }
        w.flash(0, 18, 0, c, 20, 0xA8F0FF);
        double f = fade(t) * big;
        pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
            Thrown h = Thrown.of(x, y, z, i, c, 5, 34);
            double s = (0.9 + 1.3 * dice(i, 8)) * f;
            w.box(h.x, h.y, h.z, s, s * 1.5, s, shade(color, 0.75, i % 3 > 0 ? 0x9ADCF2 : 0xF0FDFF), q(i + h.time * 8, h.time * 6, i));
        });
        double a = clamp(c / 1.3);
        w.swirl(26, (i, turn) -> w.lit(cos(turn) * (6 + 18 * a), 4 + dice(i, 1) * 24 - a * 4, sin(turn) * (6 + 18 * a), 1.1 * (1 - a), 0xE8FFFF, Twist.NONE));
    }

    // ---- 화염: 머리부터 재로 ----

    private static void burn(Wear w, double t, int[] shape, int skip) {
        double line = lerp(36, -3, clamp((t - 0.15) / 1.35)), f = fade(t), big = grow(skip);
        pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
            double edge = line + (dice(i, 1) - 0.5) * 4;
            if (y < edge - 3) w.box(x, y, z, 2 * big, shade(color, 0.15, 0x1A1210), Twist.NONE);
            else if (y < edge) w.lit(x, y, z, 2.1 * big, dice(i, Math.floor(t * 12)) < 0.5 ? 0xFFB030 : 0xFF5A10, Twist.NONE);
            else {
                double a = (y - edge) / 26 * 1.1;
                if (a < 1) w.box(x + a * a * 22 + sin(i + a * 8) * 2, y + a * 12 * dice(i, 3) - a * 4, z + (dice(i, 4) - 0.5) * 14 * a, 1.7 * (1 - a) * big, a < 0.15 ? 0xFF7A20 : i % 2 > 0 ? 0x4A4448 : 0x2C282C, q(i + a * 5, a * 4, 0));
            }
        });
        if (line > 0) {
            w.halo(0, line, 2, 32, 0xFF6A10, 0.55);
            w.swirl(16, (i, turn) -> {
                double a = wrap(t * 2 + dice(i, 1));
                w.lit((dice(i, 2) - 0.5) * 13, line + a * 9, (dice(i, 3) - 0.5) * 7, 2.6 * (1 - a), a < 0.4 ? 0xFFD040 : 0xFF6A14, Twist.NONE);
            });
        }
        double m = ramp(0.7, 1.6, t) * f;
        for (int i = 0; i < 40; i++) {
            double a = i * 2.4, r = Math.sqrt(i / 40.0) * 9;
            w.box(cos(a) * r, 0.5 + (1 - r / 9) * 2.4 * m, sin(a) * r * 0.8, 2.6 * m, 1.4 * m, 2.6 * m, i % 3 > 0 ? 0x3A3438 : 0x57505A, Twist.turn(i));
            if (i % 5 == 0) w.lit(cos(a) * r, 1.3 + (1 - r / 9) * 3 * m, sin(a) * r * 0.8, 0.8 * m, 0xFF7A20, Twist.NONE);
        }
    }

    // ---- 맹독: 녹아서 웅덩이로 ----

    private static void melt(Wear w, double t, int[] shape, int skip) {
        double k = ramp(0.1, 1.5, t), f = fade(t), big = grow(skip);
        if (k < 0.97) {
            double wide = lerp(1, 1.5, k) * 2 * big, high = lerp(1, 0.5, k) * 2 * big;
            pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
                double spread = 1 + k * k * 1.5 * (1 - y / 50) + k * 0.5, sway = sin(t * 9 + y * 0.4) * k * 1.4 * (1 - k);
                w.box(x * spread + sway, Math.max(0.5, y * (1 - k * 0.97) - k * dice(i, 2) * 1.5), z * spread, wide, high, wide, shade(color, clamp(k * 1.3) * 0.85, i % 3 > 0 ? 0x5FB82A : 0x86DC3C), Twist.NONE);
            });
        }
        int[] pool = {0x4A9A20, 0x62B82C, 0x7CD43A};
        double r = lerp(2, 17, k) * f;
        for (int i = 0; i < 46; i++) {
            double a = i * 2.4, d = Math.sqrt(i / 46.0) * r;
            w.box(cos(a) * d, 0.35, sin(a) * d * 0.85, r * 0.34, 0.6 + 0.01 * i, r * 0.34, pool[i % 3], Twist.turn(a));
        }
        for (int i = 0; i < 14; i++) {
            double a = wrap(t * 1.1 + dice(i, 1)), turn = i * 2.4, d = r * 0.8 * Math.sqrt(dice(i, 2));
            if (a < 0.9) w.box(cos(turn) * d, 0.8 + a * 1.6, sin(turn) * d * 0.8, 3.2 * a * k * f, 0xB4F45C, Twist.turn(i));
            else w.lit(cos(turn) * d, 3 + 20 * (a - 0.9), sin(turn) * d * 0.8, 0.8 * f, 0xE0FFA0, Twist.NONE);
        }
        if (k > 0.5) w.box(-3, 1.2, 3, 3 * f, 2.2 * f, 2 * f, 0xE8E4CC, q(0.4, 0.6, 0.3));
    }

    // ---- 저주: 땅속으로 끌려간다 ----

    private static void drag(Wear w, double t, int[] shape, int skip) {
        double down = Math.pow(clamp((t - 0.55) / 1.2), 1.6) * 40, open = ramp(0, 0.35, t) * (1 - ramp(1.9, 2.25, t)), shake = t > 0.4 && t < 1.7 ? sin(t * 60) * 0.5 : 0, big = grow(skip);
        pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
            if (y - down > 0.4) w.box(x + shake, y - down, z, 2 * big, shade(color, clamp(down / 40) * 0.6, 0x1A0A28), Twist.NONE);
        });
        for (int i = 0; i < 34; i++) {
            double a = i * 2.4, d = Math.sqrt(i / 34.0) * 11 * open;
            w.box(cos(a) * d, 0.2, sin(a) * d, 4 * open, 0.4 + 0.01 * i, 4 * open, i % 3 > 0 ? 0x120818 : 0x24102E, Twist.turn(a));
        }
        for (int i = 0; i < 18; i++) {
            double a = i * CIRCLE / 18 + t;
            w.lit(cos(a) * 13.5 * open, 0.6, sin(a) * 13.5 * open, 3 * open, 0.5, 0.8, 0xB050FF, Twist.turn(PI / 2 - a));
        }
        w.halo(0, 2, 0, 44, 0x8030D0, 0.5 * open);
        // 몸을 붙잡아 끌어내리는 손
        for (int i = 0; i < 6; i++) {
            double a = i * CIRCLE / 6 + 0.4, g = ramp(0.2 + i * 0.04, 0.55, t) * (1 - ramp(1.7, 1.95, t)), length = Math.max(0, 13 - down * 0.22 + 3 * dice(i, 1)) * g;
            if (length < 1) continue;
            Vec3 root = new Vec3(cos(a) * 9.5, 0, sin(a) * 8.5), top = new Vec3(cos(a) * 5.4, length, sin(a) * 4.4), way = top.subtract(root);
            w.box(root.add(top).scale(0.5), 1.6, 1.6, way.length(), 0x4A2A66, Twist.along(way));
            Twist turn = Twist.turn(-a - PI / 2);
            w.box(top, 3.4, 2.6, 1.4, 0x6A3E90, turn);
            for (int j = -1; j <= 1; j++) w.box(top.add(turn.at(j * 1.2, 2, -1)), 0.8, 2.2, 0.8, 0x8A58B4, turn);
        }
    }
}
