package levelzombies.client.fx;

import levelzombies.mob.SmallSnake;
import levelzombies.mob.SnakeCue;
import levelzombies.mob.SnakeMove;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

import static levelzombies.client.fx.Bits.mix;
import static levelzombies.client.fx.Bits.part;
import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Effect.random;

/** 자라는 뱀의 공격 장면. 길이는 1/16블록, 앞은 -Z, 시각은 장면이 시작된 뒤의 초다. */
final class SnakeScenes {
    private static final double CIRCLE = Math.PI * 2;
    static final Bits.Colors VENOM = new Bits.Colors(true, 0xA8E03C, 0xD8FF6A, 0x6FAE24);
    static final Bits.Colors ROCKS = new Bits.Colors(false, 0x82887F, 0xA3A89C, 0x636966, 0xC6C9BA);
    static final Bits.Colors DIRT = new Bits.Colors(false, 0x6B5236, 0x5A7A42, 0x4A3E2C, 0x82887F);
    private static final Bits.Colors FANG = new Bits.Colors(false, 0xF4F1DC);
    private static final Bits.Colors SKIN = new Bits.Colors(false, 0xDDE3C4, 0xC3CFA0, 0xEFF2DF);

    private final SceneView view;
    private final Show show;
    @Nullable
    private final SmallSnake snake;
    private final List<Vec3> places;
    private Vec3 mouth;

    SnakeScenes(SceneView view, Show show, @Nullable Entity source) {
        this.view = view;
        this.show = show;
        snake = source instanceof SmallSnake found ? found : null;
        places = show.places().stream().map(view::local).toList();
        mouth = new Vec3(0, 20, -20);
    }

    private void add(Effect... effects) {
        view.add(effects);
    }

    private void bits(double from, double to, Bits.Drawing drawing) {
        add(new Bits(from, to, drawing));
    }

    private Vec3 mouth() {
        if (snake != null && snake.isAlive() && snake.mouth != Vec3.ZERO) mouth = view.local(snake.mouth);
        return mouth;
    }

    private boolean is(SnakeMove move) {
        return snake != null && snake.isAlive() && snake.move() == move;
    }

    void fill() {
        SnakeCue cue = SnakeCue.values()[(int) show.number()];
        switch (cue) {
            case GROW -> grow();
            case BOND -> bond();
            case FANGS -> fangs();
            case ROCK -> rock();
            case ROCKS -> rocks();
            case DIG -> dig();
            case BURST -> burst();
            case SWEEP -> sweep();
            case STALACTITE -> add(new Stalactite(show.seconds() * 16, show.origin()));
            case COIL -> coil();
        }
    }

    /** 멀리서 오는 공격의 예고. 안쪽이 다 차오르면 떨어진다. */
    private void mark(String kind, Vec3 place, double radius, double from, double land) {
        add(decal("mark_" + kind + "_fill").at(place).size(radius * 2).time(from, land + 0.05).scale(new double[]{from, 0.1}, new double[]{land, 1}).alpha(0.75),
                decal("mark_" + kind + "_rim").at(place).size(radius * 2).time(from, land + 0.05).grow(0.1));
    }

    // ---- 자라기와 동료애 ----

    private void grow() {
        if (snake != null) view.follow(snake.getId());
        double wide = snake == null ? 20 : 10 + 9 * snake.stage().ordinal();
        add(decal("ring_lime").size(wide * 4).time(0.35, 1).grow(0));
        bits(0, 1.8, (bits, time) -> {
            bits.burst(new Vec3(0, wide * 0.4, 0), time - 0.3, 34, SKIN, wide * 2.2, 1.3, wide * 0.16);
            bits.burst(new Vec3(0, wide * 0.4, 0), time - 0.35, 26, VENOM, wide * 2.8, 0.8, wide * 0.1);
        });
    }

    /** 쓰러진 동료에게서 초록 빛이 날아와 스며든다. */
    private void bond() {
        Vec3 from = places.isEmpty() ? Vec3.ZERO : places.get(0).add(0, 6, 0);
        Effect.Place to = snake == null ? time -> Vec3.ZERO : view.on(snake, 0.7);
        bits(0, 1.4, (bits, time) -> {
            Vec3 goal = to.at(time);
            for (int i = 0; i < 14; i++) {
                double k = (time - 0.1 - i * 0.025) / 0.6;
                if (k > 0 && k < 1) bits.put(mix(from, goal, k * k).add(Math.sin(k * 6 + i) * 3, Math.sin(k * Math.PI) * 18, Math.cos(k * 6 + i) * 3), 3.4 * (1 - i * 0.05), VENOM, i, time * 6 + i);
            }
            bits.burst(goal, time - 0.7, 24, VENOM, 26, 0.6, 2);
            if (time > 0.7) bits.souls(goal.add(0, -8, 0), 12, 26, 9, VENOM, 2 * (1.4 - time) / 0.7);
        });
    }

    // ---- 독니 ----

    private static void fang(Bits bits, Vec3 place, Vec3 way, double size, double spin) {
        for (int i = 0; i < 6; i++) bits.put(place.add(way.scale(i * size * 0.5)), size * (1 - i * 0.15), i < 2 || i == 5 ? VENOM : FANG, i, spin);
    }

    private void fangs() {
        double out = SnakeCue.FANG_OUT;
        double land = SnakeCue.FANG_LAND;
        Vec3[] start = new Vec3[places.size()];
        for (Vec3 place : places) mark("venom", place, 12, 0, land);
        bits(0, land + 1.1, (bits, time) -> {
            for (int i = 0; i < places.size(); i++) {
                Vec3 goal = places.get(i);
                if (time < out) {
                    // 던지기 전에는 머리 둘레를 돈다.
                    double angle = time * 5 + i * CIRCLE / places.size();
                    start[i] = mouth().add(Math.cos(angle) * 13, 4, Math.sin(angle) * 13);
                    fang(bits, start[i], new Vec3(Math.cos(angle) * 0.25, 1, Math.sin(angle) * 0.25), 3 * clamp(time * 5), 0);
                } else if (time < land && start[i] != null) {
                    Vec3 from = start[i];
                    double k = (time - out) / (land - out);
                    Vec3 here = fly(from, goal, k, 23);
                    fang(bits, here, fly(from, goal, k + 0.03, 23).subtract(here).normalize(), 4.6, 0);
                    for (int j = 1; j < 7; j++) if (k > j * 0.035) bits.put(fly(from, goal, k - j * 0.035, 23), 2.6 - j * 0.3, VENOM, j, time * 8 + j);
                } else {
                    bits.burst(goal.add(0, 2, 0), time - land, 18, VENOM, 26, 0.8, 1.7);
                    if (time < land + 0.6) fang(bits, goal.add(0, 6, 0), new Vec3(0, -1, 0), 3.4, 0);
                }
            }
        });
        for (Vec3 place : places) add(decal("poison_pool").at(place).size(26).time(land, land + 1.1).grow(0.1));
    }

    private static Vec3 fly(Vec3 from, Vec3 to, double k, double high) {
        return mix(from, to, k).add(0, high * 4 * k * (1 - k), 0);
    }

    // ---- 바위 ----

    /** 땅을 물어뜯어 입에 문 바위 */
    private void rock() {
        double hold = 1.5;
        Vec3 bite = mouth().multiply(1, 0, 1);
        bits(0, 1.2, (bits, time) -> bits.burst(bite.add(0, 3, 0), time, 40, ROCKS, 40, 1.1, 3));
        add(decal("hole").at(bite).size(30).time(0, 6).grow(0.08), decal("crack").at(bite).size(54).time(0, 6).grow(0.08));
        add(new Boulder(0, hold, time -> mouth(), time -> new Vec3(0, snake == null ? 0 : -snake.heading, 0), 1));
    }

    private void rocks() {
        double out = SnakeCue.ROCK_OUT;
        double land = SnakeCue.ROCK_LAND;
        boolean many = places.size() > 1;
        // 가장 높은 곳에서 갈라진다.
        double split = many ? 0.42 : 1;
        Vec3[] from = {mouth()};
        for (Vec3 place : places) mark("shade", place, many ? 19 : 24, 0, land);
        Effect.Place whole = time -> {
            if (time < out + 0.02) from[0] = mouth();
            return fly(from[0], places.get(0).add(0, 5, 0), clamp((time - out) / (land - out)), 21);
        };
        add(new Boulder(out, out + (land - out) * split, whole, time -> new Vec3((time - out) * -470, (time - out) * 130, 0), 1));
        double cut = out + (land - out) * split;
        Effect.Place middle = time -> fly(from[0], places.get(0).add(0, 5, 0), split, 21);
        if (many) {
            bits(cut, cut + 0.8, (bits, time) -> bits.burst(middle.at(0), time - cut, 40, ROCKS, 34, 0.8, 2.4));
            for (int i = 0; i < places.size(); i++) {
                Vec3 goal = places.get(i).add(0, 4, 0);
                int index = i;
                add(new Boulder(cut, land, time -> {
                    double k = (time - cut) / (land - cut);
                    return mix(middle.at(0), goal, k).add(0, 24 * k * (1 - k), 0);
                }, time -> new Vec3((time - cut) * -500, index * 70, (time - cut) * 90 * (index % 2 * 2 - 1)), 0.66));
            }
        }
        for (Vec3 place : places) {
            add(decal("crack").at(place).size(many ? 44 : 62).time(land, land + 4).grow(0.05), decal("ring_dust").at(place).size(many ? 60 : 90).time(land, land + 0.5).grow(0));
            bits(land, land + 1.1, (bits, time) -> {
                bits.burst(place.add(0, 5, 0), time - land, many ? 28 : 60, ROCKS, many ? 36 : 48, 1, 3.4);
                bits.burst(place.add(0, 2, 0), time - land, 16, DIRT, 34, 0.9, 2.6);
            });
        }
    }

    // ---- 땅속 추격과 솟구치기 ----

    private void dig() {
        Vec3 hole = places.isEmpty() ? new Vec3(0, 0, -70) : places.get(0);
        add(decal("hole").at(hole).size(46).time(0.15, 4).grow(0.15), decal("crack").at(hole).size(76).time(0.1, 4).grow(0.15));
        bits(0, 5.5, (bits, time) -> {
            for (int i = 0; i < 6; i++) bits.burst(hole.add(0, 2, 0), time - 0.15 - i * 0.12, 12, DIRT, 34, 0.7, 2.8);
            if (snake == null || !snake.isHidden()) return;
            // 솟은 흙길이 뱀을 따라온다.
            Vec3 front = SceneView.position(snake, Minecraft.getInstance().getFrameTime());
            double[] way = new double[1];
            for (int j = 0; j < 12; j++) {
                Vec3 at = view.local(snake.trail.behind(front, j * 0.8, way).add(0, 2, 0));
                double big = 1 - j / 12.0;
                for (int i = 0; i < 5; i++) {
                    double seed = Math.floor(way[0] / 0.8) * 7 + i;
                    bits.put(bits.onFloor(at.add((random(seed) - 0.5) * 20, 0, (random(seed + 3) - 0.5) * 20), 1), 9 * big * (0.6 + 0.7 * random(seed + 5)), i % 2 == 0 ? DIRT : ROCKS, i + j, seed);
                }
            }
            Vec3 head = bits.onFloor(view.local(front.add(0, 2, 0)), 2);
            for (int i = 0; i < 3; i++) bits.burst(head, (time + i * 0.13) % 0.4, 8, DIRT, 26, 0.4, 2.2);
        });
    }

    private void burst() {
        double up = show.seconds();
        double in = up + SnakeCue.SPAN / SnakeCue.RUSH / 20;
        Vec3 from = places.get(0);
        Vec3 to = places.get(1);
        add(decal("crack").at(time -> from.add(Math.sin(time * 70) * 0.8 * time, 0, Math.cos(time * 61) * 0.8 * time)).size(62).time(0, up).scale(new double[]{0, 0.3}, new double[]{up, 1}));
        mark("shade", from, 30, 0, up);
        for (int i = 0; i < 2; i++) {
            Vec3 place = i == 0 ? from : to;
            double at = i == 0 ? up : in;
            add(decal("hole").at(place).size(46).time(at - 0.04, at + 2.6).grow(0.08), decal("crack").at(place).size(84).time(at, at + 3.4).grow(0.05),
                    decal("ring_dust").at(place).size(110).time(at, at + 0.5).grow(0));
            bits(0, at + 1.8, (bits, time) -> {
                bits.burst(place.add(0, 2, 0), time - at, 70, DIRT, 62, 1.4, 4);
                bits.burst(place.add(0, 2, 0), time - at, 24, ROCKS, 70, 1.4, 4.4);
                for (int j = 1; j < 6; j++) bits.burst(place.add(0, 1, 0), time - at - j * 0.16, 10, DIRT, 34, 0.6, 2.4);
                if (time < at) for (int j = 0; j < 3; j++) bits.burst(place, (time + j * 0.1) % 0.3, time > at - 0.7 ? 7 : 0, DIRT, 20, 0.3, 1.8);
            });
        }
    }

    // ---- 꼬리 쓸기 ----

    private void sweep() {
        bits(0.5, 2.4, (bits, time) -> {
            if (!is(SnakeMove.SWEEP)) return;
            Vec3 body = SceneView.position(snake, Minecraft.getInstance().getFrameTime());
            double strong = Curved.bump(time, 0.62, 0.8, 1.7, 2.1);
            for (int i = 0; i < 40; i++) {
                double along = 0.3 + 0.7 * i / 40;
                double late = random(i + Math.floor(time * 14)) * 0.09;
                float yaw = (float) (snake.moveYaw() + 180 + SnakeCue.sweep(SnakeCue.SWEEP_FROM + time - 0.13 * along - late));
                Vec3 place = view.local(body.add(Vec3.directionFromRotation(0, yaw).scale(along * 9.2)));
                bits.put(bits.onFloor(place, 1 + late * 60), 3 * strong * (0.5 + random(i + 9) * 0.7), i % 3 == 0 ? ROCKS : DIRT, i, i);
            }
        });
    }

    // ---- 휘감기 ----

    /** 좁혀지는 바람 고리. 다 좁혀졌을 때 안에 있으면 감긴다. */
    private void coil() {
        double end = show.seconds();
        bits(0, end + 0.4, (bits, time) -> {
            bits.burst(mouth(), time - 0.25, 24, VENOM, 26, 0.5, 1.6);
            if (!is(SnakeMove.COIL)) return;
            Vec3 centre = view.local(snake.coilCentre);
            double radius = lerp(59, 13, Curved.ramp(0.6, end, time));
            double strong = Curved.bump(time, 0.3, 0.55, end, end + 0.35);
            for (int i = 0; i < 108; i++) {
                int arm = i % 4;
                double k = (i >> 2) / 27.0;
                double angle = arm * CIRCLE / 4 - time * (5 + arm % 2) - k * 1.25;
                double far = radius * (0.92 + 0.1 * (arm % 2));
                bits.put(centre.add(Math.cos(angle) * far, 1.5 + arm * 3.5 + k * 2.5, Math.sin(angle) * far), 3.1 * k * strong, VENOM, i >> 2, angle);
            }
        });
    }

    /** 시간에 따라 차올랐다 빠지는 값 */
    private static final class Curved {
        private static double ramp(double from, double to, double now) {
            double k = part(from, to, now);
            return k * k * (3 - 2 * k);
        }

        private static double bump(double now, double from, double full, double fade, double end) {
            return ramp(from, full, now) * (1 - ramp(fade, end, now));
        }
    }
}
