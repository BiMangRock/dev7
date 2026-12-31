package levelzombies.client.fx;

import levelzombies.ability.BodySize;
import levelzombies.ability.Fishing;
import levelzombies.client.look.Acts;
import levelzombies.client.look.Grips;
import levelzombies.net.FisherCue;
import levelzombies.net.Show;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** 낚시꾼의 웅덩이와 물방울, 날아가는 바늘과 팽팽한 줄 */
final class FisherScenes {
    private static final int SEA = 0x58E8D8, LINE = 0xEAFCFF, TIGHT = 0xFFE08A, FOAM = 0xBFEEF0;
    private static final int[] FISH = {0xF08A40, 0x6AA8D0};
    /** 바늘을 이루는 상자: 가운데 X, Y, 너비, 높이, 두께, 기울기, 색 */
    private static final double[][] HOOK = {{0, -0.6, 1.7, 1.7, 0.95, 0, 0xC8D4E0}, {0, -3.6, 1, 5.4, 0.95, 0, 0xA8B8C8}, {0.4, -6.9, 1.1, 2, 0.95, 0.5, 0xB4C4D2}, {1.7, -8, 2.4, 1.1, 0.95, 0, 0xD4E0EA},
            {3.3, -7, 1.1, 2.2, 0.95, -0.5, 0xC0CEDA}, {4, -5.2, 1, 2.8, 0.95, 0, 0xE4EEF6}, {3.4, -4.2, 1.5, 0.9, 0.95, 0.7, 0xFFFFFF}};
    /** 잡아당기기 시작하는 때(초) */
    private static final double YANK = 0.3;

    private FisherScenes() {
    }

    // ---- 자리 ----

    /** 몸을 그릴 때 재어 둔, 뼈에 붙은 한 점이 세계에서 있는 자리 */
    private static Vec3 grip(LivingEntity body, String bone, double x, double y, double z) {
        float part = Minecraft.getInstance().getFrameTime();
        Vec3 rest = new Vec3(x, y, z), at = Grips.of(body.getId(), bone, rest, rest);
        return new Spot(SceneView.position(body, part), Mth.rotLerp(part, body.yBodyRotO, body.yBodyRot), BodySize.scale(body)).toWorld(at);
    }

    /** 낚싯대 끝 */
    private static Vec3 tip(LivingEntity body) {
        return grip(body, "tip", 6, 48, -0.6);
    }

    private static Vec3 chest(Entity one) {
        return SceneView.position(one, Minecraft.getInstance().getFrameTime()).add(0, one.getBbHeight() * 0.68, 0);
    }

    private static Vec3 hand(LivingEntity one) {
        float yaw = Mth.rotLerp(Minecraft.getInstance().getFrameTime(), one.yBodyRotO, one.yBodyRot);
        return SceneView.position(one, Minecraft.getInstance().getFrameTime()).add(Vec3.directionFromRotation(0, yaw + 40).scale(0.55)).add(0, one.getBbHeight() * 0.6, 0);
    }

    private static Vec3 arc(Vec3 from, Vec3 to, double part, double high) {
        return from.lerp(to, part).add(0, sin(part * PI) * high, 0);
    }

    // ---- 모양 ----

    /** 늘어지거나 팽팽한 줄. 두 끝은 이미 그리는 좌표다. */
    private static void line(Wear w, Vec3 from, Vec3 to, double sag, int color, double wide) {
        int count = w.near ? 22 : 12;
        Vec3 old = from;
        for (int i = 1; i <= count; i++) {
            double u = i / (double) count;
            Vec3 now = from.lerp(to, u).add(0, -sag * sin(u * PI), 0), way = now.subtract(old);
            if (way.lengthSqr() > 1e-4) w.lit(old.add(now).scale(0.5), wide, wide, way.length() + 0.1, color, Twist.along(way));
            old = now;
        }
    }

    /** at은 줄이 묶이는 고리 */
    private static void hook(Wear w, Vec3 at, double size, Twist turn) {
        for (double[] b : HOOK) w.box(at.add(turn.at(b[0] * size, b[1] * size, 0)), b[2] * size, b[3] * size, b[4] * size, (int) b[6], turn.then(Twist.lean(b[5])));
        w.lit(at.add(turn.at(4.1 * size, -3.4 * size, 0)), 0.7 * size, 1.3 * size, 0.95 * size, 0xFFFFFF, turn);
    }

    private static void bobber(Wear w, Vec3 at, double s) {
        w.box(at, 2.4 * s, 1.2 * s, 2.4 * s, 0xF4F0E8, Twist.NONE);
        w.box(at.add(0, 1.1 * s, 0), 2.4 * s, 1.2 * s, 2.4 * s, 0xE03424, Twist.NONE);
        w.box(at.add(0, 2 * s, 0), 1.4 * s, 0.8 * s, 1.4 * s, 0xB01C14, Twist.NONE);
        w.box(at.add(0, -0.9 * s, 0), 1.4 * s, 0.8 * s, 1.4 * s, 0xD8D0C4, Twist.NONE);
        w.box(at.add(0, 3 * s, 0), 0.4 * s, 1.6 * s, 0.4 * s, 0x2A1A10, Twist.NONE);
    }

    private static void fish(Wear w, Vec3 at, Twist turn, double s, int color) {
        double[][] parts = {{0, 0, 4, 2.2, 1.2, 0}, {0, -0.7, 3.4, 1, 1.3, 1}, {2.3, 0, 1, 1.4, 1, 2}, {-2.5, 0, 1.2, 1, 0.7, 0}, {-3.5, 0.9, 1.2, 1.5, 0.6, 3}, {-3.5, -0.9, 1.2, 1.5, 0.6, 3}, {1.6, 0.4, 0.5, 0.5, 1.4, 4}};
        int[] colors = {color, 0xE4F4FA, Wear.shade(color, 0.2, 0), Wear.shade(color, 0.3, 0xFFFFFF), 0x101018};
        for (double[] p : parts) w.box(at.add(turn.at(p[0] * s, p[1] * s, 0)), p[2] * s, p[3] * s, p[4] * s, colors[(int) p[5]], turn);
    }

    private static void splash(Wear w, Vec3 at, double age, double wide) {
        if (age < 0 || age > 0.6) return;
        double k = age / 0.6;
        w.swirl(26, (i, a) -> {
            double far = 2 + k * wide;
            w.lit(at.x + cos(a) * far, at.y + sin(k * PI) * 9 * dice(i, 2) + 0.6, at.z + sin(a) * far, 1.5 * (1 - k) + 0.05, i % 3 > 0 ? FOAM : 0xFFFFFF, Twist.NONE);
        });
    }

    // ---- 늘 두르는 것 ----

    static void wear(Wear w, double t, LivingEntity zombie, ZombieSync info) {
        int lv = Math.max(1, info.abilities().getOrDefault(Fishing.FISHING, 1));
        double radius = 9 + lv * 0.9;
        w.plot(5, radius, 5, cell -> {
            if (cell.far() > 1) return;
            double wave = sin(cell.worldX() * 0.55 + t * PI) * 0.5 + sin(cell.worldZ() * 0.6 - t * PI + cell.worldX() * 0.2) * 0.5;
            boolean edge = cell.far() > 0.86;
            if (!edge && wave > 0.8 && cell.chance() > 0.35) w.gleam(cell, 0.7, 0xDFFCFF);
            else w.tile(cell, edge ? 0.25 : 0.5 + wave * 0.1, edge ? FOAM : wave > 0.35 ? 0x1F7C90 : 0x145468);
        });
        w.ember(radius * 3.4, 0x30B8C8, 0.42);
        // 웅덩이에서 뛰어오르는 물고기
        for (int i = 0; i < 2 && w.near; i++) {
            double u = wrap(t / 2 + i * 0.5), a = Math.floor(t / 2 + i * 0.5) * 2.1 + i * 3, k = u / 0.5;
            if (u >= 0.5) continue;
            Twist turn = Twist.turn(-a);
            fish(w, turn.at(lerp(-5, 5, k), sin(k * PI) * 9, radius * 0.62), turn.then(Twist.lean(lerp(1.1, -1.1, k))), 0.85, FISH[i]);
        }
        // 담뱃대에서 나오는 물방울
        Vec3 pipe = w.inside(grip(zombie, "pipe", 1.7, 27, -9));
        for (int i = 0; i < 6; i++) {
            double a = wrap(t / 4 + i / 6.0), size = (0.5 + 1.1 * dice(i, 2)) * sin(Math.min(1, a * 3) * PI / 2);
            if (a < 0.94) w.lit(pipe.add(sin(a * 7 + i) * 2.2 * a, a * 17, cos(a * 6 + i) * 2 * a), size, size, size, 0x9FE8F4, q(i, a * 2, 0));
        }
        if (lv >= 3) {
            Vec3 lamp = w.inside(grip(zombie, "m3lamp", 0, 38, -12.5));
            w.halo(lamp.x, lamp.y, lamp.z, 17, SEA, 0.7);
        }
        int id = zombie.getId();
        if (Acts.is(id, "cast") && busy(zombie, 1.7) || Acts.is(id, "haul") && busy(zombie, 1.9) || Acts.is(id, "fall") && busy(zombie, 2.2)) return;
        // 쉬는 동안 늘어뜨린 바늘
        Vec3 tip = w.inside(tip(zombie));
        int count = lv < 4 ? 1 : lv < 5 ? 2 : 3;
        for (int i = 0; i < count; i++) {
            double sway = 0.25 * sin(t * PI + i * 1.4), side = (i - (count - 1) / 2.0) * 5.2;
            Vec3 end = tip.add(side + sway * 4, -13 - (i % 2) * 5, sway * 2);
            line(w, tip, end, 0, LINE, 0.34);
            if (i == count / 2) bobber(w, tip.lerp(end, 0.62), 0.8);
            hook(w, end, 0.68, q(0, t * PI / 2 + i, sway * 0.4));
        }
    }

    private static boolean busy(LivingEntity zombie, double seconds) {
        Acts.Act act = Acts.get(zombie);
        return act != null && (act.ready() > 0 ? act.time(1) >= 0 : EffectScreen.now() - act.start() < seconds - act.skip());
    }

    // ---- 순간들 ----

    /** view는 시전이 끊기면 함께 지워지는 장면이다. */
    static void fill(SceneView view, Show show, @Nullable Entity source, @Nullable Entity target) {
        if (!(source instanceof LivingEntity zombie)) return;
        int id = show.source();
        FisherCue cue = FisherCue.of(show.number());
        double end = show.seconds();
        switch (cue) {
            case READY -> Acts.ready(id, "cast", 0.9, end);
            case AIM -> show.places().forEach(place -> view.add(Effect.decal("target_red").at(view.local(place)).size(38).time(0, end + 0.05).grow(0.12).pulse(0.05)));
            case CAST -> {
                Acts.play(id, "cast", 0.9);
                scene(show, end + 0.6, true, (w, t) -> cast(w, t, end, zombie, show));
            }
            case HOOKED -> {
                Acts.play(id, "haul", 0);
                if (target != null) scene(show, end, true, (w, t) -> haul(w, t, end, zombie, target));
            }
            case STOLEN -> {
                Acts.play(id, "haul", 0);
                if (target instanceof LivingEntity prey) scene(show, end, true, (w, t) -> steal(w, t, end, zombie, prey));
            }
            case KEPT -> scene(show, 0.5, false, (w, t) -> {
                Vec3 at = w.inside(grip(zombie, "chest", 0, 27, 7));
                w.flash(at.x, at.y, at.z, t, 13, SEA);
            });
            case LANDED -> scene(show, 0.6, false, (w, t) -> splash(w, w.inside(show.places().isEmpty() ? show.origin() : show.places().get(0)), t, 17));
            case SLAPPED -> scene(show, 0.5, false, (w, t) -> {
                if (target == null) return;
                Vec3 at = w.inside(chest(target));
                w.flash(at.x, at.y, at.z, t, 16, 0xFFD070);
                splash(w, at, t, 12);
            });
            case CUT -> {
                Acts.play(id, "fall", 0);
                Vec3 middle = tip(zombie).lerp(target == null ? show.origin() : chest(target), 0.55), held = target == null ? show.origin() : chest(target);
                scene(show, 2.2, false, (w, t) -> cut(w, t, zombie, middle, held));
            }
        }
    }

    /** 돌지 않는 장면에 놓고, 세계의 자리를 그때그때 옮겨 그린다. */
    private static void scene(Show show, double seconds, boolean cancelable, Wear.Drawing drawing) {
        EffectScreen.add(new SceneView(new Spot(show.origin(), 0, 1), show.origin(), show.source(), cancelable, EffectScreen.now())
                .add(new Wear(0, seconds, (w, t) -> {
                    w.frame(Vec3.ZERO, 180, 1);
                    drawing.draw(w, t);
                })));
    }

    private static void cast(Wear w, double t, double land, LivingEntity zombie, Show show) {
        Vec3 tip = w.inside(tip(zombie));
        for (Vec3 place : show.places()) {
            Vec3 spot = w.inside(place).add(0, 8, 0);
            double high = Math.min(34, tip.distanceTo(spot) * 0.22);
            if (t < land + 0.12) {
                double k = clamp(t / land);
                Vec3 at = arc(tip, spot, k, high);
                line(w, tip, at, -high * 0.35 * k, LINE, 0.36);
                hook(w, at, 1.25, q(0, t * 9, 0.8));
                for (int i = 1; i < 7; i++) {
                    double old = k - i * 0.045;
                    if (old > 0) w.lit(arc(tip, spot, old, high).add(0, -3, 0), 1.6 - i * 0.2, 1.6 - i * 0.2, 1.6 - i * 0.2, 0xA8FFF4, Twist.NONE);
                }
            }
            splash(w, spot.add(0, -8, 0), t - land, 13);
        }
    }

    private static void haul(Wear w, double t, double end, LivingEntity zombie, Entity prey) {
        Vec3 tip = w.inside(tip(zombie)), at = w.inside(chest(prey));
        double shake = 0.5 * sin(t * 70);
        line(w, tip, at.add(0, shake, 0), 0, t > YANK ? TIGHT : Wear.shade(LINE, t / YANK, TIGHT), 0.5);
        hook(w, at, 1.2, q(0, t * 3, 0.8));
        w.flash(at.x, at.y, at.z, t, 14, 0xFFFFFF);
        // 버티며 미끄러지는 발밑의 흙과 끌려오는 자취
        if (t < YANK) w.swirl(14, (i, a) -> {
            double k = wrap(t * 4 + dice(i, 1));
            w.box(at.x + cos(a) * (3 + 6 * k), at.y - 18 + k * 5 * dice(i, 2), at.z + sin(a) * (3 + 6 * k), 1.6 * (1 - k), 0x7A8A5A, Twist.NONE);
        });
        else w.swirl(16, (i, a) -> {
            double k = wrap(t * 5 + dice(i, 1));
            Vec3 way = at.subtract(tip).normalize(), from = at.add(way.scale(4 + 22 * k)).add((dice(i, 2) - 0.5) * 9, (dice(i, 3) - 0.5) * 18 - 4, (dice(i, 4) - 0.5) * 9);
            w.lit(from, 0.5, 0.5, 5 * (1 - k), i % 3 > 0 ? 0xC8FBFF : 0xFFFFFF, Twist.along(way));
        });
    }

    private static void steal(Wear w, double t, double end, LivingEntity zombie, LivingEntity prey) {
        Vec3 tip = w.inside(tip(zombie)), hand = w.inside(hand(prey)), nest = w.inside(grip(zombie, "chest", 0, 30, 7));
        double k = clamp((t - YANK) / (end - YANK));
        Vec3 at = k > 0 ? arc(hand, nest, k, 20) : hand;
        line(w, tip, at, 0, k > 0 ? TIGHT : LINE, 0.5);
        hook(w, at, 1.1, q(0, 0, 0.7 + k * 9));
        w.flash(hand.x, hand.y, hand.z, t, 14, 0xFFFFFF);
        w.halo(at.x, at.y, at.z, 22, SEA, 0.7);
        if (k <= 0) return;
        // 도는 무기의 빛
        Twist turn = q(k * 14, 0.4, 0);
        w.lit(at, 1.1, 11, 0.6, 0xF4FBFF, turn);
        w.lit(at.add(turn.at(0, -4, 0)), 4, 1.1, 1, 0xBFEEF0, turn);
        for (int i = 1; i < 9; i++) {
            double old = k - i * 0.03;
            if (old > 0) w.lit(arc(hand, nest, old, 20), 1.8 - i * 0.2, 1.8 - i * 0.2, 1.8 - i * 0.2, i % 2 > 0 ? SEA : 0xFFFFFF, Twist.NONE);
        }
    }

    private static void cut(Wear w, double t, LivingEntity zombie, Vec3 place, Vec3 held) {
        Vec3 middle = w.inside(place), end = w.inside(held), tip = w.inside(tip(zombie));
        w.flash(middle.x, middle.y, middle.z, t, 22, 0xFFFFFF);
        if (t < 0.7) {
            double k = ramp(0, 0.5, t);
            line(w, tip, tip.lerp(middle, 1 - k * 0.75).add(0, -6 * k + sin(t * 30) * 3 * (1 - k), 0), 4 * sin(t * 18) * (1 - k), LINE, 0.4);
            w.swirl(20, (i, a) -> w.lit(middle.add(cos(a) * t * 34, sin(a) * t * 30, sin(a * 2) * t * 20), 1.3 * (1 - t / 0.7), 1.3 * (1 - t / 0.7), 1.3 * (1 - t / 0.7), i % 2 > 0 ? TIGHT : 0xFFFFFF, Twist.NONE));
        }
        if (t < 1) hook(w, new Vec3(end.x, Math.max(end.y - 16, end.y - 70 * t * t), end.z), 1.1, q(0, t * 4, 0.9 + t * 5));
        Vec3 foot = w.inside(SceneView.position(zombie, Minecraft.getInstance().getFrameTime()));
        splash(w, foot, t - 0.3, 22);
        // 넘어져 있는 동안 머리 위를 도는 별
        if (t > 0.35 && t < 1.9 && zombie.isAlive()) {
            Vec3 head = w.inside(grip(zombie, "head", 0, 29, 0));
            for (int i = 0; i < 4; i++) {
                double a = i * CIRCLE / 4 + t * 5;
                w.lit(head.add(cos(a) * 7, 6 + sin(a * 2), sin(a) * 7), 1.4, 1.4, 1.4, 0xFFE060, q(a, a, 0));
            }
        }
    }
}
