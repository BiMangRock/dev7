package levelzombies.client.fx;

import levelzombies.ability.Ability;
import levelzombies.ability.BodySize;
import levelzombies.client.HexView;
import levelzombies.net.Grim;
import levelzombies.net.GrimCue;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.GrimProps.GOLD;
import static levelzombies.client.fx.GrimProps.PINK;
import static levelzombies.client.fx.GrimProps.PRISM;
import static levelzombies.client.fx.GrimProps.RED;
import static levelzombies.client.fx.GrimProps.TAU;
import static levelzombies.client.fx.GrimProps.thrown;
import static levelzombies.client.fx.GrimProps.v;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인이 일어나는 순간들 */
final class GrimScenes {
    /** 선고를 받은 플레이어 머리 위의 해골 */
    private static final Map<Integer, SceneView> SKULLS = new HashMap<>();

    private GrimScenes() {
    }

    static void clear() {
        SKULLS.clear();
    }

    private static Entity entity(int id) {
        return Minecraft.getInstance().level.getEntity(id);
    }

    private static boolean isFirstPerson(Entity entity) {
        Minecraft game = Minecraft.getInstance();
        return entity == game.getCameraEntity() && game.options.getCameraType().isFirstPerson();
    }

    /** 그 몸을 따라다니는 장면. 몸이 보는 쪽이 +Z다. */
    private static void on(Entity body, double seconds, Wear.Drawing drawing) {
        EffectScreen.add(follow(body).add(new Wear(0, seconds, framed(body, drawing))));
    }

    private static SceneView follow(Entity body) {
        return new SceneView(new Spot(body.position(), 0, 1), body.position(), body.getId(), false, EffectScreen.now()).follow(body.getId());
    }

    private static Wear.Drawing framed(Entity body, Wear.Drawing drawing) {
        return (w, t) -> {
            float part = Minecraft.getInstance().getFrameTime();
            if (body instanceof LivingEntity alive) w.frame(Vec3.ZERO, Mth.rotLerp(part, alive.yBodyRotO, alive.yBodyRot), BodySize.scale(alive) * (alive.isBaby() ? 0.5 : 1));
            drawing.draw(w, t);
        };
    }

    /** 다른 몸의 한 자리를 이 몸에서 잰 것 */
    private static Vec3 across(Wear w, Entity other, double height) {
        return w.inside(SceneView.position(other, Minecraft.getInstance().getFrameTime()).add(0, height, 0));
    }

    static void onTick() {
        Set<Integer> wanted = new HashSet<>();
        for (int zombie : Grims.all()) {
            Grim grim = Grims.of(zombie);
            if (grim.marked() < 0 || Grims.doom(zombie) <= 0 || !(entity(grim.marked()) instanceof LivingEntity victim)) continue;
            wanted.add(victim.getId());
            SKULLS.computeIfAbsent(victim.getId(), id -> EffectScreen.add(follow(victim).forever().add(new Wear(0, Double.MAX_VALUE, framed(victim, (w, t) -> {
                int doomer = Grims.doomer(id);
                if (doomer < 0 || isFirstPerson(victim)) return;
                double left = Grims.doom(doomer) / levelzombies.ability.Dooms.SECONDS;
                int color = GrimProps.urgent(left, 0xFFD890, 0xFF8A28, RED);
                Vec3 at = v(0, 47 + sin(t * PI), 0);
                w.skull(at, 0.62, GrimProps.face(w, at), 0.3, 0xE6DCC8, 0x1A0808, color);
                w.halo(at.x, at.y, at.z, 24, color, 0.5);
            })))));
        }
        SKULLS.entrySet().removeIf(one -> {
            if (wanted.contains(one.getKey())) return false;
            EffectScreen.remove(one.getValue());
            return true;
        });
    }

    static void play(Show show) {
        Entity source = entity(show.source()), target = entity(show.target());
        int extra = GrimCue.extra(show.number());
        Vec3 place = show.places().isEmpty() ? show.origin() : show.places().get(0);
        switch (GrimCue.of(show.number())) {
            case ADAPT_BLOCK -> {
                if (source != null) on(source, 0.9, (w, t) -> blocked(w, t, target, extra / 100.0, Grims.of(show.source()).hits()));
            }
            case ADAPT_BREAK -> {
                if (source != null) on(source, 1.1, (w, t) -> {
                    w.flash(0, 22, 5, t, 16, 0xFFF0C0);
                    w.swirl(8 + extra * 5, (i, a) -> {
                        double age = Math.max(0, t), k = 1 - t / 1.1;
                        w.box(thrown(sin(a) * 6, 8 + 22 * dice(i, 4), cos(a) * 5, i, age, 3, 30), 3 * k, 2.4 * k, 0.9 * k, i % 3 > 0 ? 0xE4E8EA : 0xE0B040, q(i + t * 8, t * 6, i));
                    });
                });
            }
            case DOME_WALL -> Domes.bump(place, show.source());
            case DOME_BREAK -> Domes.shatter(place, extra, show.source());
            case COPY -> {
                if (source != null && target != null) copy(source, target, show.seconds(), extra);
            }
            case COPY_END -> {
                if (source != null) on(source, 1.2, (w, t) -> w.swirl(40, (i, a) -> {
                    Vec3 seat = GrimLooks.SEATS[i % 5];
                    w.box(thrown(seat.x + cos(a) * 3, seat.y + sin(a) * 3, seat.z, i, t, 1.6, 20), 1.7 * (1 - t / 1.2), 1.7 * (1 - t / 1.2), 1.7 * (1 - t / 1.2), PRISM[i % 3], q(i + t * 7, t * 5, 0));
                }));
            }
            case DOOM_MARK -> {
                if (source != null && target != null) on(source, 1.4, (w, t) -> mark(w, t, across(w, target, target.getBbHeight() * 0.8)));
            }
            case DOOM_FALL -> {
                if (source != null) fall(source);
            }
            case DOOM_BREAK -> {
                if (source != null) on(source, 2.2, (w, t) -> spared(w, t, extra));
            }
            case SEAL -> {
                if (source != null) seal(source, target, show.seconds(), extra);
            }
            case SEAL_BREAK -> {
                if (source == null) return;
                if (source == Minecraft.getInstance().player) HexView.unseal();
                if (!isFirstPerson(source)) on(source, 1, (w, t) -> {
                    w.flash(-6, 14, 5, t, 14, 0xFFE890);
                    w.swirl(26, (i, a) -> {
                        double k = 1.5 * (1 - t);
                        w.box(thrown(-6 + cos(a) * 2, 12 + 8 * dice(i, 4), 5 + sin(a) * 2, i, t, 1, 24), k, k, k, i % 3 > 0 ? 0x8A94A4 : 0xF4CC50, q(i + t * 7, t * 5, 0));
                    });
                });
            }
        }
    }

    // ---- 적응 ----

    /** 튕긴 불꽃과, 이 무기에 얼마나 굳었는지 보여 주는 다섯 칸 */
    private static void blocked(Wear w, double t, Entity attacker, double part, int hits) {
        Vec3 way = attacker == null ? v(0, 0, 1) : across(w, attacker, 0).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? v(0, 0, 1) : way.normalize();
        Vec3 at = way.scale(6).add(0, 22, 0);
        w.flash(at.x, at.y, at.z, t, 12 - 8 * part, part > 0.5 ? 0xC8D0DC : 0xFFF0C0);
        Vec3 side = v(way.z, 0, -way.x), ahead = way;
        if (t < 0.35) {
            w.swirl((int) (4 + 14 * part), (i, a) -> {
                Vec3 spark = at.add(ahead.scale(t * 40 * (0.5 + dice(i, 1)))).add(side.scale(cos(a) * t * 34)).add(0, sin(a) * t * 34, 0);
                w.lit(spark, 0.4, 0.4, 1.6, GOLD, Twist.along(spark.subtract(at).add(0, 0.01, 0)));
            });
        }
        double fade = 1 - ramp(0.7, 0.9, t);
        Vec3 middle = v(0, 62, 0);
        Twist turn = GrimProps.face(w, middle);
        for (int i = 0; i < 5; i++) {
            Vec3 pip = middle.add(turn.at((i - 2) * 4.6, 0, 0));
            double size = 3.4 * fade;
            if (i < hits) w.lit(pip, size, size, 1.4 * fade, i == hits - 1 && t < 0.3 ? 0xFFFFFF : GOLD, turn);
            else w.box(pip, size, size, 1.2 * fade, 0x2C3240, turn);
        }
    }

    // ---- 복사 ----

    private static void copy(Entity copier, Entity from, double delay, int index) {
        on(from, 0.7, (w, t) -> {
            for (int j = 0; j < 24; j++) {
                double a = j * TAU / 24;
                w.lit(cos(a) * 9, t * 60, sin(a) * 9, 1.6, 1, 1.6, light(copier, index), Twist.turn(-a));
            }
            w.halo(0, 20, 0, 44, light(copier, index), 0.8 * (1 - t / 0.7));
        });
        on(copier, delay + 1.5, (w, t) -> {
            double age = t - delay;
            Ability ability = ability(copier, index);
            Vec3 seat = ability == null ? GrimLooks.SEATS[index % 5] : GrimLooks.seat(ability, index);
            GrimProps.stream(w, across(w, from, from.getBbHeight() * 0.6), seat, age, light(copier, index), 34);
            w.flash(seat.x, seat.y, seat.z, age - 0.6, 11, light(copier, index));
            if (index == 0 && t < 1) {
                for (int i = 0; i < 60; i++) {
                    double a = i * TAU / 60;
                    w.lit(cos(a) * t * 46, 1.2, sin(a) * t * 46, 1.2, 1.4, t * 4 + 1, PRISM[i % 3], Twist.turn(-a));
                }
            }
        });
    }

    private static Ability ability(Entity copier, int index) {
        List<Ability> copied = Grims.of(copier.getId()).copied();
        return index < copied.size() ? copied.get(index) : null;
    }

    private static int light(Entity copier, int index) {
        Ability ability = ability(copier, index);
        return ability == null ? PRISM[index % 3] : GrimLooks.light(ability, index);
    }

    // ---- 사망 선고 ----

    /** 왼손으로 가리키면 붉은 사슬이 상대의 발까지 이어진다. */
    private static void mark(Wear w, double t, Vec3 victim) {
        Vec3 hand = v(6, 21, 9);
        for (int i = 0; i < 24; i++) {
            double u = i / 24.0, k = 2 * (1 - ramp(0.9, 1.3, t));
            if (u < t / 0.4) w.lit(hand.lerp(victim, u).add(0, sin(u * PI) * 5, 0), k, 0.5 * k, 0.5 * k, RED, q(0, 0, u));
        }
        if (t > 0.3) GrimProps.chain(w, v(0, 3, 6), v(victim.x, 3, victim.z), 22, 1.5, 0.9 * (1 - ramp(1, 1.4, t)), 0x7A2A28);
        w.flash(victim.x, victim.y, victim.z, t - 0.4, 14, RED);
    }

    /** 거대한 낫이 휘둘러 내려온다. 보는 사람 쪽에서 옆으로 베는 모습이다. */
    private static void fall(Entity victim) {
        boolean mine = isFirstPerson(victim);
        if (victim == Minecraft.getInstance().player) HexView.strike();
        Vec3 look = victim.getLookAngle().multiply(-1, 0, -1).normalize();
        EffectScreen.add(follow(victim).add(new Wear(0, 1.6, (w, time) -> {
            double t = time - 0.35, high = victim.getBbHeight() * 16;
            Vec3 at = mine ? look.scale(40) : Vec3.ZERO, eye = w.inside(w.painter.camera());
            // frame의 앞을 카메라 쪽으로 돌린다.
            w.frame(at, 180 - Math.toDegrees(Math.atan2(eye.x - at.x, eye.z - at.z)), 1);
            scythe(w, t, high);
            GrimProps.wave(w, Vec3.ZERO, t - 0.12, 0.9, 40, RED, 0xFF9A80);
            w.flash(0, high * 0.55, 4, t - 0.12, 24, 0xFF5040);
            if (t < 0.12) return;
            w.swirl(26, (i, a) -> {
                double size = 2 * (1 - ramp(0.8, 1.2, t));
                w.box(thrown(cos(a) * 3, 14 + 14 * dice(i, 4), sin(a) * 3, i, t - 0.12, 0.3, 32), size, size, size, i % 2 > 0 ? 0xA01418 : 0x5A0C10, q(i + t * 6, 0, 0));
            });
        })));
    }

    private static void scythe(Wear w, double t, double high) {
        if (t > 1.2) return;
        double swing = lerp(2.3, -1.15, ramp(0, 0.16, t)), fade = 1 - ramp(0.7, 1.2, t);
        Vec3 grip = v(-22, 20, -4);
        for (int i = 0; i < 16; i++) w.lit(grip.add(cos(swing) * i * 2.7, sin(swing) * i * 2.7, 0), 2.8, 1.5 * fade, 1.5 * fade, i % 4 > 0 ? 0x8A1414 : 0xFF6A50, Twist.lean(swing));
        for (int i = 0; i < 13; i++) {
            double k = i / 12.0, a = swing - 0.12 - k * 1.05, r = 43 - k * 7, wide = 9 * (1 - k * 0.85) * fade;
            w.lit(grip.add(cos(a) * r, sin(a) * r, 0), wide, 4.2, 1.3, i % 2 > 0 ? 0xFF2A24 : 0xD01818, Twist.lean(a));
            w.lit(grip.add(cos(a) * (r - wide * 0.5), sin(a) * (r - wide * 0.5), 0), 1.2 * fade, 4.4, 1.6, 0xFFE0D0, Twist.lean(a));
        }
        if (t <= 0 || t >= 0.4) return;
        for (int j = 0; j < 26; j++) {
            double a = lerp(2.2, -1.1, j / 26.0);
            w.lit(grip.add(cos(a) * 42, sin(a) * 42, 0), 8 * (1 - t / 0.4), 3.4, 0.6, 0xFF5A48, Twist.lean(a));
        }
    }

    /** 60초가 되기 전에 좀비를 잡았다. 숫자가 깨져 흩어진다. */
    private static void spared(Wear w, double t, int seconds) {
        Vec3 at = v(0, 74, 0);
        if (t < 0.12) GrimProps.number(w, at, seconds, 1.7, 0xFFF0C0);
        else {
            w.swirl(26, (i, a) -> {
                double size = 1.7 * (1 - ramp(1, 1.6, t));
                Vec3 bit = thrown((dice(i, 5) - 0.5) * 14, at.y + (dice(i, 6) - 0.5) * 9, 0, i, t - 0.12, 3, 24);
                w.lit(bit, size, size, size, i % 2 > 0 ? 0xFFC060 : 0xFFF0C0, q(t * 8, t * 6, i));
            });
        }
        w.flash(at.x, at.y, at.z, t - 0.12, 18, 0xFFD070);
        w.swirl(30, (i, a) -> {
            double k = clamp((t - 0.2) / 1.8), size = 1.2 * (1 - k);
            if (k > 0 && k < 1) w.lit(cos(a) * (2 + k * 16), 18 * (1 - k) + k * 30 * dice(i, 1), sin(a) * (2 + k * 12), size, size, size, GOLD, Twist.NONE);
        });
    }

    // ---- 봉인 ----

    /** 부적이 날아와 손에 감기고, 사슬과 자물쇠가 채워진다. */
    private static void seal(Entity victim, Entity zombie, double seconds, int slots) {
        if (victim == Minecraft.getInstance().player) HexView.seal();
        on(victim, seconds, (w, t) -> {
            if (isFirstPerson(victim)) return;
            Vec3 hand = v(-6, 11, 4);
            double k = clamp((t - 0.1) / 0.45);
            if (zombie != null && zombie.isAlive() && t < 1.6) {
                Vec3 lock = across(w, zombie, zombie.getBbHeight() * 0.5);
                for (int i = 0; i < 14; i++) {
                    double u = i / 13.0, size = 0.9 * (0.8 + 0.5 * Math.pow(Math.max(0, sin(u * 7 - t * TAU)), 4)) * (1 - ramp(1.2, 1.6, t));
                    if (u < t / 0.3) w.lit(hand.lerp(lock, u).add(0, sin(u * PI) * 8, 0), size, size, size, i % 2 > 0 ? GOLD : 0xFF5A30, Twist.NONE);
                }
            }
            for (int i = 0; i < Math.min(5, 2 + slots); i++) {
                double a = i * TAU / Math.min(5, 2 + slots) + t * (k < 1 ? 6 : 0.8), r = lerp(16, 3.4, k);
                GrimProps.talisman(w, hand.add(cos(a) * r, (i % 3 - 1) * 3.4 * k, sin(a) * r), Twist.turn(PI / 2 - a), 0.5, i);
            }
            if (k >= 1) {
                for (int side = -1; side <= 1; side += 2) GrimProps.chain(w, hand.add(0, -6 * side, -3), hand.add(0, 6 * side, 3), 8, 0, 0.9, 0x8A94A4);
                GrimProps.padlock(w, hand.add(0, 0, 4), Twist.NONE, 0.95, 0);
            }
            w.flash(hand.x, hand.y, hand.z, t, 12, GOLD);
            w.flash(hand.x, hand.y, hand.z, t - 0.55, 14, 0xFF6030);
        });
    }

    // ---- 죽는 모습 ----

    static DeathScenes.Ending ending(String body) {
        int light = switch (body) {
            case "adapt" -> GOLD;
            case "domain" -> PINK;
            case "copy" -> 0xB8D0FF;
            case "doom" -> 0xFFB050;
            default -> 0xFFD050;
        };
        return (w, t, shape, skip) -> {
            double big = Math.sqrt(skip), fade = DeathScenes.fade(t) * big;
            w.flash(0, 20, 2, t, 20, light);
            DeathScenes.pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
                DeathScenes.Thrown piece = DeathScenes.Thrown.of(x, y, z, i, Math.max(0, t - y * 0.004), 2, 26);
                double size = 2 * fade;
                w.box(piece.x(), piece.y(), piece.z(), size, piece.down() ? size * 0.6 : size, size, shade(color, piece.down() ? 0.3 : 0, 0x1A1418), q(i + piece.time() * 7, piece.time() * 5, 0));
            });
            w.swirl(24, (i, a) -> {
                double k = clamp(t / 1.8), size = 1.1 * (1 - k);
                w.lit(cos(a) * (3 + k * 14), 6 + 34 * k * dice(i, 1), sin(a) * (3 + k * 14), size, size, size, body.equals("copy") ? PRISM[i % 3] : light, Twist.NONE);
            });
        };
    }
}
