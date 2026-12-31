package levelzombies.client.fx;

import levelzombies.ability.BodySize;
import levelzombies.ability.Treasure;
import levelzombies.client.look.Acts;
import levelzombies.client.look.Grips;
import levelzombies.client.look.Looks;
import levelzombies.net.Show;
import levelzombies.net.TreasureCue;
import levelzombies.net.ZombieSync;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.decal;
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

/** 보물 좀비가 쏟는 금화와, 터지거나 상자 속으로 사라지는 장면 */
final class TreasureScenes {
    private static final int ESSENCE = 0xB070FF, GOLD = 0xFFD040;
    private static final int[] COINS = {0xFFD040, 0xF0B428, 0xFFE27A}, JEWELS = {0xE83850, 0x38B0E8, 0x30C878, 0xA868F0};
    /** 상자가 땅에 닿고, 닫히고, 사라지는 때(초) */
    private static final double DOWN = 0.6, SHUT = 2.05, GONE = 3;
    private static final double BURST = 3.6;

    private TreasureScenes() {
    }

    // ---- 모양 ----

    private static void coin(Wear w, Vec3 at, Twist turn, double s, int i) {
        if (s < 0.05) return;
        w.box(at, 2.8 * s, 0.6 * s, 1.7 * s, COINS[i % 3], turn);
        w.box(at, 1.7 * s, 0.62 * s, 2.8 * s, COINS[i % 3], turn);
        w.lit(at, 1.1 * s, 0.76 * s, 1.1 * s, 0xFFF0A0, turn);
    }

    private static void jewel(Wear w, Vec3 at, double s, int color, Twist turn) {
        if (s < 0.05) return;
        Twist diamond = turn.then(Twist.lean(PI / 4));
        w.lit(at, s, s, s, color, diamond);
        w.lit(at, s * 0.7, s * 0.7, s * 1.3, shade(color, 0.45, 0xFFFFFF), diamond);
    }

    /** 반짝이는 십자 */
    private static void sparkle(Wear w, Vec3 at, double s, double t, int i) {
        double a = Math.pow(Math.max(0, sin(t * PI + i * 2.1)), 3) * s;
        if (a < 0.1) return;
        w.lit(at, a * 2.2, a * 0.24, a * 0.24, 0xFFFFFF, Twist.NONE);
        w.lit(at, a * 0.24, a * 2.2, a * 0.24, 0xFFFFFF, Twist.NONE);
        w.lit(at, a * 0.24, a * 0.24, a * 2.2, 0xFFE890, Twist.NONE);
    }

    // ---- 늘 두르는 것 ----

    static void wear(Wear w, double t, LivingEntity zombie, ZombieSync info) {
        int lv = Math.max(1, info.abilities().getOrDefault(Treasure.TREASURE, 1));
        if (Acts.is(zombie.getId(), "escape")) return;
        // 땅에 비치는 금빛과, 서 있는 동안 발밑에 쌓인 금화
        w.plot(61, 7 + lv, 3.4, cell -> {
            if (cell.far() > 1 || cell.chance() < cell.far() * 0.9 + 0.15) return;
            w.tile(cell, 0.15 + 0.5 * dice(cell.id(), 3) * (1 - cell.far() * cell.far()), cell.id() % 3 == 0 ? 0x9A6414 : cell.id() % 3 == 1 ? 0xB87C1C : 0xC88C24);
        });
        w.ember(26 + lv * 4, 0xFFB020, 0.5);
        // 상자에서 올라오는 금빛
        w.halo(0, 30, -9, 20 + lv * 6, 0xFFB830, 0.28 + 0.05 * lv);
        w.swirl(4 + lv * 3, (i, a) -> {
            double k = wrap(t * 0.6 + dice(i, 1)), x = (dice(i, 2) - 0.5) * (9 + lv * 2);
            w.lit(x * (1 + k * 0.5), 28 + k * (10 + lv * 2), -9 + (dice(i, 3) - 0.5) * 6, 0.7 * (1 - k), 2.2 * (1 - k) + 0.3, 0.7 * (1 - k), i % 3 == 1 ? 0xD8A0FF : 0xFFE080, Twist.NONE);
        });
        for (int i = 0; i < 5 + lv * 2; i++) sparkle(w, new Vec3((dice(i, 1) - 0.5) * (9 + lv * 2.4), 25 + dice(i, 2) * 11, -3 - dice(i, 3) * 10), 1.5 + lv * 0.25, t, i);
        // 뛸 때 상자에서 쏟아지는 금화와 보석
        int count = 5 + lv * 3;
        for (int i = 0; i < count; i++) {
            if (!w.near && i % 2 > 0) continue;
            double a = wrap(t * 0.75 + dice(i, 1)), turn = PI + (dice(i, 2) - 0.5) * 3.2, far = 9 + a * 14 * (0.5 + 0.7 * dice(i, 3));
            double y = 29 + a * 30 * (0.35 + 0.5 * dice(i, 4)) - a * a * 66;
            if (y < 0.5) continue;
            Vec3 at = new Vec3(sin(turn) * far, y, cos(turn) * far);
            Twist spin = q(i + a * 9, a * 7, i);
            if (i % 8 == 5) jewel(w, at, 1.6, ESSENCE, spin);
            else if (i % 8 == 2) jewel(w, at, 1.5, JEWELS[i % 4], spin);
            else coin(w, at, spin, 0.95, i);
        }
        if (lv < 5) return;
        // 지팡이 끝의 정수
        Vec3 rest = new Vec3(6, 22, -0.6), orb = w.inside(new Spot(zombie.getPosition(net.minecraft.client.Minecraft.getInstance().getFrameTime()), zombie.yBodyRot, BodySize.scale(zombie))
                .toWorld(Grips.of(zombie.getId(), "m5scepter", rest, rest)));
        w.halo(orb.x, orb.y, orb.z, 17, 0xB060FF, 0.75);
        for (int i = 0; i < 5; i++) {
            double a = i * CIRCLE / 5 + t * PI;
            w.lit(orb.add(cos(a) * 3.4, 1.6 * sin(a * 2), sin(a) * 3.4), 0.7, 0.7, 0.7, i % 2 > 0 ? 0xE8C8FF : ESSENCE, q(a, a, 0));
        }
    }

    // ---- 순간들 ----

    /** view는 시전이 끊기면 함께 지워지는 장면이다. */
    static void fill(SceneView view, Show show, @Nullable Entity source) {
        if (!(source instanceof LivingEntity zombie)) return;
        double size = BodySize.scale(zombie);
        switch (TreasureCue.of(show.number())) {
            case SPOTTED -> scene(show, zombie, 0.9, size, true, (w, t) -> {
                w.halo(0, 24, 0, 60, GOLD, 0.8 * (1 - t / 0.9));
                burstCoins(w, t, 14, 2, 30);
            });
            case SPILL -> scene(show, zombie, 1, size, false, (w, t) -> {
                w.flash(0, 24, 2, t, 15, ESSENCE);
                burstCoins(w, t, 14, 2, 34);
                for (int i = 0; i < 3; i++) {
                    DeathScenes.Thrown h = DeathScenes.Thrown.of((i - 1) * 4, 28, 3, i + 40, t, 2.4, 34);
                    jewel(w, new Vec3(h.x(), h.y(), h.z()), 2.2 * (1 - ramp(0.6, 0.95, t)), ESSENCE, q(h.time() * 7, i, 0));
                }
            });
            case ESCAPE -> escape(view, show, zombie, size);
            case BURST -> {
                int lv = (int) Math.max(1, show.seconds());
                Looks.hide(show.source());
                view.add(decal("ring_gold").size(120 + lv * 20).time(0, 0.7).grow(0), decal("ring_purple").size(90 + lv * 20).time(0.12, 0.8).grow(0));
                int[] shape = DeathScenes.shape("treasure");
                int skip = switch (levelzombies.client.Quality.get()) {
                    case HIGH -> 2;
                    case NORMAL -> 3;
                    case LOW -> 6;
                };
                scene(show, zombie, BURST, size, false, (w, t) -> burst(w, t, lv, shape, skip));
            }
        }
    }

    private static void scene(Show show, LivingEntity zombie, double seconds, double size, boolean follows, Wear.Drawing drawing) {
        SceneView view = EffectScreen.add(new SceneView(new Spot(show.origin(), 0, 1), show.origin(), show.source(), false, EffectScreen.now())
                .add(new Wear(0, seconds, (w, t) -> {
                    w.frame(Vec3.ZERO, follows ? zombie.yBodyRot : show.yaw(), size);
                    drawing.draw(w, t);
                })));
        if (follows) view.follow(show.source());
    }

    /** 등의 상자에서 튀어나와 땅에 구르는 금화 */
    private static void burstCoins(Wear w, double t, int count, double wide, double up) {
        double s = 1 - ramp(0.7, 0.9, t);
        w.swirl(count, (i, a) -> {
            DeathScenes.Thrown h = DeathScenes.Thrown.of(cos(a) * 5, 29, sin(a) * 5, i, t, wide, up);
            coin(w, new Vec3(h.x(), h.y(), h.z()), h.down() ? Twist.turn(i) : q(h.time() * 9, h.time() * 7, i), s, i);
        });
    }

    /** 상자를 내려놓고 그 속으로 뛰어든다. 상자가 닫히면 보랏빛 구멍이 상자째 삼킨다. */
    private static void escape(SceneView view, Show show, LivingEntity zombie, double size) {
        Acts.play(show.source(), "escape", 0);
        Vec3 chest = new Vec3(0, 0, -14);
        view.add(new ModelEffect("treasure_chest").at(time -> chest).play(0, "open", false).time(0.38, GONE + 0.02));
        boolean[] caught = {false};
        scene(show, zombie, GONE + 1.2, size, false, (w, t) -> {
            // 사라지기 전에 잡혔으면 구멍도 닫힌다.
            if (t < GONE - 0.15 && (!zombie.isAlive() || zombie.isRemoved())) caught[0] = true;
            if (caught[0]) return;
            double z = 14;
            if (t < GONE) {
                if (t > DOWN - 0.1 && t < DOWN + 0.4) dust(w, z, (t - DOWN + 0.1) / 0.5);
                if (t > DOWN) w.halo(0, 14, z, 46, 0xFFC040, t < SHUT ? 0.55 : 0.2);
                if (t > DOWN && t < SHUT) w.swirl(16, (i, a) -> {
                    double k = wrap(t * 1.2 + dice(i, 1));
                    w.lit((dice(i, 2) - 0.5) * 14 * (1 + k), 11 + k * 24, z + (dice(i, 3) - 0.5) * 8, 0.9 * (1 - k), 3.4 * (1 - k), 0.9 * (1 - k), i % 2 > 0 ? 0xFFD860 : 0xFFF0B0, Twist.NONE);
                });
                if (t > SHUT) w.flash(0, 14, z + 8, t - SHUT, 14, 0xFFE890);
                double k = ramp(SHUT - 0.1, GONE, t);
                if (k <= 0) return;
                w.swirl(46, (i, a) -> {
                    double far = Math.sqrt((i + 0.5) / 46) * 19 * k;
                    w.box(cos(a) * far, 0.25 + 0.01 * i, z + sin(a) * far, 5.4 * k, 0.4, 5.4 * k, i % 3 > 0 ? 0x1C0830 : 0x2C1048, Twist.turn(a));
                });
                w.swirl(44, (i, a) -> {
                    double up = wrap(i / 44.0 + t * 0.9), turn = up * CIRCLE * 2 + i, far = lerp(24, 11, up) * k;
                    w.lit(cos(turn) * far, 1 + up * 22 * k, z + sin(turn) * far, 1, 2.8 * (1 - up) + 0.4, 1, i % 3 > 0 ? ESSENCE : GOLD, Twist.turn(-turn));
                });
                w.halo(0, 8, z, 70 * k, ESSENCE, 0.7 * k);
                return;
            }
            double b = t - GONE, k = clamp(b / 1.2);
            w.flash(0, 10, z, b, 36, ESSENCE);
            w.swirl(40, (i, a) -> {
                double far = 3 + b * 24 * (0.3 + 0.7 * dice(i, 1)), s = 7 * (1 - k) * (0.3 + 0.7 * dice(i, 3));
                w.box(cos(a) * far, 5 + b * 20 * dice(i, 2), z + sin(a) * far, s, i % 3 == 0 ? 0x9878B8 : i % 3 == 1 ? 0xC8B0DC : 0x685080, q(i, b * 3, 0));
            });
            for (int i = 0; i < 6; i++) {
                DeathScenes.Thrown h = DeathScenes.Thrown.of((i - 2) * 3, 14, 2, i, b, 2, 30);
                coin(w, new Vec3(h.x(), h.y(), h.z() + z), h.down() ? Twist.turn(i) : q(h.time() * 9, i, 0), 1.15 * (1 - ramp(0.95, 1.2, b)), i);
            }
        });
    }

    private static void dust(Wear w, double z, double k) {
        for (int i = 0; i < 18; i++) {
            double a = i * CIRCLE / 18, far = 9 + 13 * k;
            w.box(cos(a) * far, 1 + 4 * k * dice(i, 1), z + sin(a) * far, 3 * (1 - k), 0xC8B088, Twist.turn(i));
        }
    }

    /** 몸이 터지며 금화 기둥이 솟는다. 정수와 큐브는 진짜 아이템이 함께 튀어 오른다. */
    private static void burst(Wear w, double b, int lv, int[] shape, int skip) {
        double strong = 0.45 + 0.11 * lv, live = 1 - ramp(3, 3.5, b);
        w.flash(0, 22, 0, b, 52 * strong, 0xFFE890);
        w.flash(0, 22, 0, b - 0.08, 38 * strong, ESSENCE);
        w.flash(0, 40, 0, b - 0.2, 30 * strong, 0xFFC040);
        if (b < 0.25) w.halo(0, 24, 0, (190 * (1 - b / 0.25) + 40) * strong, 0xFFF0B0, 1 - b / 0.25);
        // 땅을 훑는 두 고리
        for (int k = 0; k < 2; k++) {
            double u = (b - k * 0.14) / 0.75;
            if (u <= 0 || u >= 1) continue;
            for (int i = 0; i < 48; i++) {
                double a = i * CIRCLE / 48, far = 4 + u * (k > 0 ? 34 : 50) * (0.6 + strong * 0.4);
                w.lit(cos(a) * far, 0.9 + 2 * k, sin(a) * far, far * CIRCLE / 48 * 0.8, 1.4, 3.2 * (1 - u) + 0.1, k > 0 ? 0xFFFFFF : i % 4 > 0 ? GOLD : ESSENCE, Twist.turn(PI / 2 - a));
            }
        }
        double glow = ramp(0, 0.25, b) * (1 - ramp(2.2, 3, b));
        w.halo(0, 34, 0, 84 * glow * strong, 0xFFB830, 0.4 * glow);
        // 솟구치는 빛
        w.swirl(18 + lv * 8, (i, a) -> {
            double k = wrap(b * 1.3 + dice(i, 1)), far = 3 + 9 * dice(i, 2);
            w.lit(cos(a) * far, 4 + k * 70 * strong, sin(a) * far, 1.1 * glow, 9 * (1 - k) * glow, 1.1 * glow, i % 3 > 0 ? 0xFFE080 : 0xD8A0FF, Twist.NONE);
        });
        double big = Math.sqrt(skip), fade = 1 - ramp(1, 1.6, b);
        if (fade > 0.02) DeathScenes.pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
            DeathScenes.Thrown h = DeathScenes.Thrown.of(x, y, z, i, Math.max(0, b - y * 0.002), 4.6, 46);
            w.box(h.x(), h.y(), h.z(), 1.5 * big * fade, i / skip % 3 == 0 ? COINS[i / skip / 3 % 3] : shade(color, 0.22, 0xFFE0A0), q(i + h.time() * 7, h.time() * 5, i));
        });
        w.swirl(40 + lv * 26, (i, a) -> {
            double age = b - dice(i, 6) * 1.1;
            if (age < 0) return;
            DeathScenes.Thrown h = DeathScenes.Thrown.of(cos(a) * 2.6, 14, sin(a) * 2.6, i + 50, age, 1.5 + 5 * dice(i, 7), 40 + 34 * strong);
            Vec3 at = new Vec3(h.x(), Math.max(0.5, h.y()), h.z());
            if (i % 9 == 4) jewel(w, at.add(0, 0.5, 0), 1.9 * live, JEWELS[i / 9 % 4], q(h.time() * 6, i, h.time() * 4));
            else coin(w, at, h.down() ? q((dice(i, 3) - 0.5) * 0.6, i, 0) : q(i + h.time() * 9, h.time() * 8, i), 1.15 * live, i);
        });
    }
}
