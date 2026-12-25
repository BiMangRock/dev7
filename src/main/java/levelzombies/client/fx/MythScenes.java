package levelzombies.client.fx;

import levelzombies.client.myth.Poses;
import levelzombies.client.myth.Poses.Act;
import levelzombies.client.myth.SkyView;
import levelzombies.myth.AnvilRecipe;
import levelzombies.net.Show;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lane;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.pillar;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.sheet;

/** 신화 무기, 생활 도구, 모루의 장면. 단위는 Scenes와 같다: 1/16블록, 초, 앞은 -Z */
final class MythScenes {
    private static final double CIRCLE = Math.PI * 2;
    private static final double BLOCK = 16;

    private final SceneView view;
    private final Show show;
    private final Entity source;
    private final Entity target;
    private final int id;
    private final double end;
    private final List<Vec3> places;

    MythScenes(SceneView view, Show show, Entity source, Entity target) {
        this.view = view;
        this.show = show;
        this.source = source;
        this.target = target;
        id = show.source();
        end = show.seconds();
        places = show.places().stream().map(view::local).toList();
    }

    private void add(Effect... effects) {
        view.add(effects);
    }

    void fill() {
        switch (show.scene()) {
            case MYTH_LEVEL_UP -> levelUp();
            case CHAIN -> chain();
            case DASH -> dash();
            case JUDGE -> judge();
            case JUDGE_BOLT -> {
                bolt(Vec3.ZERO, 0, 38);
                SkyView.flash();
            }
            case SOUL_TAKEN -> soulTaken();
            case SOUL_SHOT -> soulShot();
            case SOUL_BURST -> soulBurst();
            case GATE -> gate();
            case REVENANT -> {
                view.follow(id);
                add(sheet("heart").at(time -> new Vec3(0, source != null && source.isAlive() ? 40 + Math.sin(time * 4) : -900, 0)).size(5).time(0.4, end).frames(time -> time * 2 % 2),
                        parts("soul_flame", 14).at(0, 4, 0).spread(8, 2, 8).speed(0, 24, 0).size(12).life(0.7).time(0, 1.2), ring("ring_cyan", 0, 50, 0.5));
            }
            case REVENANT_LEAVE -> {
                add(burst("soul_flame", 0, new Vec3(0, 14, 0), 14, 26, 13, 20, 0.6),
                        sheet("soul").at(time -> new Vec3(Math.sin(time * 5) * 4, 16 + time * 40, 0)).size(11).time(0, 0.9).loop(9));
            }
            case ENDURE -> endure();
            case BLOCKED -> blocked();
            case GAZE -> gaze();
            case GARDEN -> garden();
            case SHIELD_IMMUNE -> {
                view.follow(id);
                add(sheet("shield_gold").at(0, 17, 0).size(48).time(0, 0.9).frames(new double[]{0, 0}, new double[]{0.5, 3}, new double[]{0.6, 4}, new double[]{0.9, 4.9}),
                        ring("ring_lime", 0.3, 90, 0.5), burst("spark_green", 0.3, new Vec3(0, 16, 0), 12, 30, 9, 20, 0.7));
            }
            case PIPES -> pipes();
            case CALLED -> add(burst("leaf", 0, new Vec3(0, 6, 0), 12, 34, 8, 26, 0.8), burst("cloud", 0, new Vec3(0, 5, 0), 6, 16, 11, 6, 0.5),
                    ring("ring_leaf", 0, 40, 0.4));
            case BLOOM -> bloom();
            case RIPEN -> ripen();
            case WINE -> wine();
            case WINE_FRIEND -> {
                view.follow(id);
                add(ring("ring_wine", 0, 60, 0.7), parts("grape", 10).at(0, 6, 0).spread(9, 4, 9).speed(0, 28, 0).size(8).life(1).time(0, 1.4));
            }
            case ANVIL_CRAFT -> craft();
            default -> { }
        }
    }

    // ---- 자주 쓰는 것 ----

    private static Vec3 around(double angle, double radius, double height) {
        return new Vec3(Math.sin(angle) * radius, height, Math.cos(angle) * radius);
    }

    private static Effect ring(String sprite, double from, double size, double seconds) {
        return ring(sprite, Vec3.ZERO, from, size, seconds);
    }

    private static Effect ring(String sprite, Vec3 at, double from, double size, double seconds) {
        return decal(sprite).at(at).size(size).time(from, from + seconds).grow(0);
    }

    private static Effect burst(String sprite, double from, Vec3 at, int count, double jitter, double size, double up, double life) {
        return parts(sprite, count).at(at).spread(2, 2, 2).jitter(jitter, jitter * 0.7, jitter).speed(0, up, 0).size(size).life(life).burst(from);
    }

    private void bolt(Vec3 at, double from, double size) {
        add(sheet("bolt").at(at.add(0, size * 1.45, 0)).size(size).standing().time(from, from + 0.26), decal("scorch").at(at).size(size * 0.9).time(from, from + 4).grow(0.05),
                ring("ring_yellow", at, from, size * 1.9, 0.45), burst("spark_yellow", from, at.add(0, 4, 0), 10, 46, 8, 20, 0.45));
    }

    private static double ease(double k) {
        return k * k * (3 - 2 * k);
    }

    private static Vec3 mix(Vec3 a, Vec3 b, double k) {
        return a.add(b.subtract(a).scale(k));
    }

    /** {시각, x, y, z}를 곧게 잇는다. */
    private static Effect.Place path(double[]... keys) {
        return time -> {
            if (time <= keys[0][0]) return new Vec3(keys[0][1], keys[0][2], keys[0][3]);
            for (int i = 1; i < keys.length; i++) {
                if (time >= keys[i][0]) continue;
                double k = (time - keys[i - 1][0]) / (keys[i][0] - keys[i - 1][0]);
                return new Vec3(lerp(keys[i - 1][1], keys[i][1], k), lerp(keys[i - 1][2], keys[i][2], k), lerp(keys[i - 1][3], keys[i][3], k));
            }
            double[] last = keys[keys.length - 1];
            return new Vec3(last[1], last[2], last[3]);
        };
    }

    /** 바깥에서 가운데로 모여드는 빛 */
    private static Effect.Path gather(double radius, double height) {
        return (index, age) -> around(index * 2.4, radius * (1 - age), height + Math.cos(index) * 12 * (1 - age));
    }

    /** 몸 둘레를 도는 영혼. index번째 */
    static Vec3 orbit(double time, int index) {
        return around(time * 1.7 + index * CIRCLE / 5, 19, 20 + Math.sin(time * 2.3 + index * 1.9) * 4);
    }

    private void levelUp() {
        view.follow(id);
        add(decal("circle_level").size(46).time(0, 1.9).spin(60), ring("ring_gold", 0.1, 74, 0.6),
                parts("spark_gold", 26).path((index, age) -> around(index * 1.1 + age * 5, 14, age * 40)).life(0.9).time(0.1, 2),
                pillar("gold", Vec3.ZERO, 26, 90).time(0, 1.2));
    }

    // ---- 제우스의 검 ----

    private void chain() {
        Vec3 center = new Vec3(0, 18, 0);
        add(ring("ring_yellow", 0, 90, 0.5), burst("spark_yellow", 0, center, 20, 60, 9, 10, 0.6), sheet("impact").at(center).size(46).time(0, 0.25));
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            double from = 0.04 + i * 0.05;
            add(new Zap(time -> center, time -> place, 7, 1.7, i).time(from, from + 0.6), burst("spark_yellow", from + 0.06, place, 9, 34, 8, 8, 0.5));
        }
    }

    private void dash() {
        if (places.isEmpty()) return;
        Vec3 goal = places.get(0);
        add(lane("lane_sun", Vec3.ZERO, goal, 9).time(0, 1.4).grow(0.08).speed(6));
        for (int i = 0; i < 3; i++) {
            double height = 12 + i * 7;
            add(new Zap(time -> new Vec3(0, height, 0), time -> goal.add(0, height, 0), 14, 2.4 - i * 0.5, i).spread(11).time(0, 0.5 - i * 0.08));
        }
        bolt(Vec3.ZERO, 0, 30);
        bolt(goal, 0.06, 38);
    }

    private void judge() {
        Poses.play(id, Act.RAISE, 0, 1.4);
        SkyView.darken(end + 1, 0.42F, 0x07060F);
        double reach = show.number() * BLOCK;
        add(decal("circle_judge").size(reach * 1.5).time(0, end + 0.6).spin(16).grow(1.1).alpha(0.85));
        bolt(Vec3.ZERO, 1.1, 34);
        // 머리 위에서 소용돌이치는 먹구름
        add(parts("smoke", 150).path((index, age) -> around(index * 2.4 + age * 0.7, 14 + reach * 0.75 * Math.sqrt(random(index * 13 + 3)),
                118 + random(index * 13 + 4) * 14 + (age < 0.12 ? (0.12 - age) * 200 : age > 0.88 ? (age - 0.88) * 200 : 0))).size(52).life(3.2).time(0.1, end + 0.8));
        for (int i = 0; i < 9; i++) {
            double angle = i * 2.1, far = 40 + 90 * random(i), from = 1.3 + i * (end - 1.6) / 9;
            add(new Zap(time -> around(angle, far, 116), time -> around(angle + 0.8, far, 112), 6, 1.4, i).spread(8).time(from, from + 0.3));
        }
    }

    // ---- 하데스의 낫 ----

    private void soulTaken() {
        view.follow(id);
        int index = (int) show.number();
        // 주인이 움직여도 죽은 자리에서 출발한다.
        Vec3 start = show.places().isEmpty() ? show.origin() : show.places().get(0).add(0, 0.7, 0);
        double begun = EffectScreen.now();
        add(sheet("soul").size(10).loop(8).time(0, 0.9).at(time -> mix(view.local(start), orbit(begun + time, index), ease(clamp(time / 0.9))).add(0, Math.sin(clamp(time / 0.9) * Math.PI) * 16, 0)));
        add(burst("soul_flame", 0, places.isEmpty() ? Vec3.ZERO : places.get(0).add(0, 8, 0), 8, 16, 12, 16, 0.7));
    }

    private void soulShot() {
        int index = (int) show.number();
        double leave = index * 0.15, hit = leave + end;
        if (index == 0) Poses.play(id, Act.THRUST, 0, 0.9);
        Effect.Place goal = target != null ? view.on(target, 0.55) : time -> places.isEmpty() ? Vec3.ZERO : places.get(0).add(0, 14, 0);
        Vec3 start = orbit(EffectScreen.now() + leave, index);
        double side = index % 2 == 0 ? -34 : 34;
        Effect.Place flight = time -> {
            double k = clamp((time - leave) / end), arc = Math.sin(k * Math.PI);
            return mix(start, goal.at(time), k * k * 0.6 + k * 0.4).add(arc * side, arc * (12 + index * 5), 0);
        };
        if (index == 0) add(decal("circle_hades").size(56).time(0, 1.3).spin(70));
        add(sheet("soul").at(flight).size(14).loop(14).time(0, hit),
                parts("soul_flame", 22).at(flight).spread(1, 1, 1).size(11).life(0.35).time(leave, hit + 0.3));
    }

    private void soulBurst() {
        add(parts("soul_flame", 16).at(0, 14, 0).spread(3, 6, 3).jitter(44, 30, 44).speed(0, 18, 0).size(14).life(0.5).burst(0),
                ring("ring_cyan", 0, show.number() * 2.4 * BLOCK, 0.45), sheet("impact").at(0, 18, 0).size(30).time(0, 0.22));
    }

    private void gate() {
        Poses.play(id, Act.PLANT, 0, 2.6);
        SkyView.darken(3.5, 0.34F, 0x061018);
        double back = 88, open = 2.75, close = end;
        Vec3 foot = new Vec3(0, 0, back);
        add(decal("circle_gate").size(130).time(0.9, close + 0.8).spin(-14).grow(0.8), decal("rift").at(new Vec3(0, 0, back - 8)).size(150).time(0.9, close + 1).grow(0.5),
                decal("crack").size(50).time(0.9, 6).grow(0.06), ring("ring_cyan", 0.9, 120, 0.6),
                parts("dust", 50).at(0, 2, back - 6).spread(36, 0, 8).jitter(10, 14, 14).speed(0, 22, 0).size(17).life(0.8).time(1, 2.9),
                parts("stone_chip", 36).at(0, 2, back - 8).spread(36, 0, 6).jitter(20, 20, 20).speed(0, 60, 0).gravity(150).size(6).life(0.9).time(1, 2.8));
        add(new ModelEffect("hades_gate").at(path(new double[]{1, 0, -76, back}, new double[]{2.4, 0, -0.5, back},
                        new double[]{close + 0.3, 0, -0.5, back}, new double[]{close + 1.2, 0, -76, back}))
                .time(1, close + 1.2).play(0, "idle", true).play(open, "open", false).play(open + 1, "opened", true).play(close - 0.3, "close", false));
        double glow = close - open;
        add(parts("mist", (int) (glow * 6)).at(0, 5, back - 10).spread(16, 3, 2).jitter(18, 4, 4).speed(0, 2, -24).size(18).life(1.6).time(open, close),
                parts("soul_flame", (int) (glow * 9)).at(foot.add(0, 6, -8)).spread(30, 2, 2).speed(0, 24, 0).size(13).life(0.8).time(open - 0.3, close));
    }

    private void endure() {
        view.follow(id);
        for (int i = 0; i < 5; i++) {
            int index = i;
            add(sheet("soul").size(9).loop(8).time(0, 0.6).at(time -> mix(orbit(time * 2, index), new Vec3(0, 18, 0), clamp(time / 0.55) * clamp(time / 0.55))));
        }
        add(parts("black_flame", 40).at(0, 5, 0).spread(9, 5, 7).speed(0, 28, 0).size(14).life(0.6).time(0, 1.4), pillar("cyan", Vec3.ZERO, 34, 80).time(0.5, 1.6),
                parts("soul_flame", 40).at(0, 18, 0).spread(4, 8, 4).jitter(70, 40, 70).speed(0, 10, 0).size(14).life(0.8).burst(0.5), ring("ring_cyan", 0.5, 130, 0.6),
                sheet("shield_blue").at(0, 17, 0).size(46).time(0.5, 1.9));
    }

    // ---- 메두사의 방패 ----

    private void blocked() {
        Vec3 front = new Vec3(0, 19, -14);
        add(sheet("impact").at(front).size(28).time(0, 0.25), burst("spark_green", 0, front, 10, 34, 8, 10, 0.5), ring("ring_lime", new Vec3(0, 0, -14), 0, 50, 0.4));
        if (target == null) return;
        int count = Math.min(3, (int) show.number());
        for (int i = 0; i < count; i++) {
            double side = (i - (count - 1) / 2.0) * 10;
            boolean last = i == count - 1;
            add(sheet("ic_eye").at(time -> view.on(target, 1).at(time).add(side, 10, 0)).size(9).time(0, 1.6).frame(0)
                    .scale(last ? new double[][]{{0, 2}, {0.2, 1}} : new double[][]{{0, 1}}));
        }
        if (count == 3) add(decal("ring_dust").at(view.on(target, 0)).size(70).time(0, 0.5).grow(0));
    }

    /** 방패가 보는 쪽을 따라 도는 부채꼴 */
    private void gaze() {
        view.face(id);
        double reach = show.number() * BLOCK;
        add(decal("cone_gaze").at(new Vec3(0, 0, -reach / 2)).size(reach).time(0, end).grow(0.35).alpha(0.9), decal("circle_gaze").size(50).time(0, end).spin(40),
                parts("gaze_wave", (int) (end * 5)).path((index, age) -> new Vec3((index % 3 - 1) * 24 * age, 18, -16 - age * (reach - 30))).size(20).life(0.8).time(0.1, end),
                parts("spark_green", 22).path((index, age) -> new Vec3(Math.sin(index * 2.4) * 26 * (1 - age), 19 + Math.cos(index * 2.4) * 26 * (1 - age), -17))
                        .size(7).life(0.5).time(0, 0.9));
    }

    private void garden() {
        double reach = show.number() * BLOCK, bind = 1.1, stone = end;
        Poses.play(id, Act.PLANT, 0, 0.7);
        SkyView.darken(stone + 2, 0.2F, 0x0A1A0C);
        double leave = stone + 1.6;
        add(decal("circle_garden").size(reach * 1.8).time(0, leave + 0.3).spin(12).grow(0.5), ring("ring_lime", new Vec3(0, 0, -10), 0, 150, 0.6),
                decal("crack").at(new Vec3(0, 0, -14)).size(44).time(0, leave).grow(0.05), burst("poison", 0, new Vec3(0, 8, -14), 16, 50, 14, 20, 0.6),
                parts("poison", 50).at(0, 2, 0).spread(reach * 0.7, 0, reach * 0.7).speed(0, 12, 0).size(9).life(1.2).time(0.3, leave));
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            for (int j = 0; j < 3; j++) snake(place, i, j, bind, leave);
            double turn = stone + 0.05;
            add(ring("ring_dust", place, turn, 60, 0.5), parts("dust", 10).at(place.add(0, 6, 0)).spread(5, 5, 5).jitter(24, 12, 24).size(12).life(0.7).burst(turn));
        }
    }

    /** 방패에서 튀어나와 기어가서 적을 휘감는 뱀 한 마리. 셋이 아래, 가운데, 위를 감는다. */
    private void snake(Vec3 place, int which, int part, double bind, double leave) {
        double from = part * 0.06, angle = Math.toRadians(part * 120 + which * 40), curve = (part - 1) * 24;
        double x = place.x, z = place.z, lift = place.y;
        double nearX = x + Math.cos(angle) * 8, nearZ = z - Math.sin(angle) * 8, height = lift + part * 7;
        double yaw = Math.toDegrees(Math.atan2(-x, -z)), wrap = Math.toDegrees(angle);
        double grab = bind + part * 0.08;
        add(new ModelEffect("snake").time(from, leave).scale(new double[]{from, 0.3}, new double[]{from + 0.15, 1.25})
                .play(0, "walk", true).play(grab, "coil", false).play(grab + 0.5, "coil_hold", true)
                .at(path(new double[]{from, -2, 14, -14}, new double[]{from + 0.18, x * 0.3 + curve * 0.3, 16, lerp(-14, z, 0.3)},
                        new double[]{from + 0.36, x * 0.5 + curve, lift, lerp(-14, z, 0.5)}, new double[]{from + 0.68, x * 0.8 + curve * 0.7, lift, lerp(-14, z, 0.85)},
                        new double[]{grab, nearX, lift, nearZ}, new double[]{grab + 0.3, nearX, height, nearZ}))
                .turn(path(new double[]{from, 30, yaw, 0}, new double[]{from + 0.2, -20, yaw - curve, 0}, new double[]{from + 0.36, 0, yaw - curve, 0},
                        new double[]{grab - 0.1, 0, yaw + curve, 0}, new double[]{grab + 0.2, 0, wrap, 0})));
        add(burst("poison", leave, new Vec3(nearX, height + 3, nearZ), 5, 16, 10, 10, 0.6));
    }

    // ---- 생활 도구 ----

    private void pipes() {
        view.follow(id);
        Poses.play(id, Act.PIPE, 0, end);
        add(decal("circle_pan").size(78).time(0, end + 1.6).spin(50).grow(0.8), ring("ring_leaf", end, 110, 0.6),
                parts("leaf", 60).path((index, age) -> around(index * 1.1 + age * 7, 12 + 26 * (1 - age) + random(index * 7) * 8, 2 + age * 44)).size(7).life(1.3).animate(9).time(0.1, end + 1),
                parts("note_leaf", 9).path((index, age) -> new Vec3(Math.sin(index * 2.3) * 8 + Math.sin(age * 7 + index) * 3, 28 + age * 24, -9 - age * 8)).size(9).life(1.1).time(0.2, end + 0.6));
    }

    private void bloom() {
        double reach = show.number() * BLOCK, plant = 1.05;
        Poses.play(id, Act.PLANT, 0, plant + 0.9);
        double slow = reach / BLOCK / 0.2 / 20;
        add(decal("meadow").size(reach * 2.1).time(plant, end).grow(slow).alpha(0.8), decal("circle_spring").size(84).time(0.2, 2.8).spin(40).grow(0.8),
                pillar("pink", Vec3.ZERO, 34, 90).time(plant, plant + 1.4), burst("petal", plant, new Vec3(6, 34, -12), 30, 70, 7, 20, 1.2),
                parts("petal", 90).path((index, age) -> around(index * 0.7 + age * 4, 10 + age * reach, 6 + Math.sin(age * 3.1) * 22)).size(6).life(1.4).animate(7).time(plant, plant + 2.6),
                parts("spark_pink", 40).path(gather(30, 34)).size(7).life(0.6).time(0.1, plant));
        for (int i = 0; i < 3; i++) add(ring("ring_pink", plant + i * 0.35, reach * 2.1, Math.max(0.8, slow)));
        fall("petal", (int) (end * 7), plant + 1.2, end, reach, 70, 4, 5.5);
    }

    /** 위에서 하늘거리며 떨어진다. */
    private void fall(String sprite, int count, double from, double to, double radius, double height, double life, double size) {
        add(parts(sprite, count).path((index, age) -> {
            double angle = random(index * 3.1) * CIRCLE, far = radius * Math.sqrt(random(index * 7.7));
            return around(angle, far, height * (1 - age)).add(Math.sin(age * 9 + index) * 6, 1, Math.cos(age * 7 + index) * 5);
        }).size(size).life(life).time(from, to));
    }

    private void ripen() {
        double reach = show.number() * BLOCK, plant = 1.05;
        Poses.play(id, Act.PLANT, 0, plant + 0.8);
        add(decal("circle_harvest").size(84).time(0.2, 3).spin(40).grow(0.8), ring("ring_wheat", plant, reach * 2.2, 1.4), ring("ring_wheat", plant + 0.4, reach * 2.2, 1.4),
                pillar("wheat", Vec3.ZERO, 34, 90).time(plant, plant + 1.4), parts("gold_mote", 40).path(gather(28, 34)).size(5).life(0.6).time(0.1, plant));
        fall("gold_mote", 90, plant + 0.4, plant + 4.5, reach, 60, 2.6, 3.6);
        boolean reaped = end > 0;
        double cut = plant + 2.25;
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            double grown = plant + Math.sqrt(place.x * place.x + place.z * place.z) / BLOCK / 0.2 / 20, leave = cut + i * 0.02;
            if (i % 2 == 0) {
                add(sheet("ear_spirit").standing().size(13).frame(0).time(grown, grown + 1.1)
                        .at(time -> place.add(0, 14 + Math.min(1, (time - grown) * 4) * 16 + (time - grown) * 8, 0))
                        .scale(new double[]{grown, 0.5}, new double[]{grown + 0.15, 1}, new double[]{grown + 0.8, 1}, new double[]{grown + 1.1, 0.1}));
            }
            add(burst("gold_mote", grown, place.add(0, 10, 0), 4, 14, 4, 22, 0.8));
            if (!reaped) continue;
            Effect.Place home = source == null ? time -> Vec3.ZERO : view.on(source, 0.4);
            String crop = new String[]{"crop_wheat", "crop_carrot", "crop_berry"}[i % 3];
            add(sheet(crop).size(10).frame(3).time(leave, leave + 0.9).at(time -> {
                double k = clamp((time - leave) / 0.9);
                return mix(place.add(0, 8, 0), home.at(time), k * k).add(0, Math.sin(k * Math.PI) * 34, 0);
            }));
        }
        if (reaped) add(ring("ring_wheat", cut, reach * 2.2, 0.9));
    }

    private void wine() {
        view.follow(id);
        double reach = show.number() * BLOCK;
        add(decal("circle_wine").size(90).time(0, end + 0.4).spin(50).grow(0.5), parts("grape", 60).at(0, 3, 0).spread(reach * 0.6, 0, reach * 0.6).jitter(6, 5, 6).speed(0, 26, 0).size(8).life(1.5).time(0, end + 0.6),
                parts("note", 34).path((index, age) -> around(index * 1.9 + age * 1.4, 24 + index % 4 * 14, 16 + age * 36 + Math.sin(age * 9 + index) * 3)).size(10).life(1.4).time(0, end + 0.4),
                parts("note_gold", 16).path((index, age) -> around(index * 2.7 - age * 1.6, 18, 24 + age * 30)).size(9).life(1.3).time(0, end),
                pillar("wine", Vec3.ZERO, 30, 80).time(0, 1.2), burst("spark_wine", 0, new Vec3(0, 30, 0), 24, 50, 7, 10, 0.8));
        for (int i = 0; i < 3; i++) add(ring("ring_wine", i * 1.4, reach * 2, 1));
    }

    // ---- 신들의 모루 ----

    private void craft() {
        AnvilRecipe recipe = AnvilRecipe.values()[(int) show.number()];
        double hit = 2.2;
        Vec3 top = new Vec3(0, 25, 0);
        add(decal("circle_forge").size(96).time(0, 4).spin(36));
        for (int i = 0; i < recipe.fragments(); i++) {
            int index = i;
            String fragment = recipe.fragmentIcon(i).getItem().getRegistryName().getPath();
            add(sheet("it_" + fragment).size(10).frame(0).time(i * 0.06, hit).at(time -> {
                double k = clamp((time - 0.9) / 1.1);
                return around(index * CIRCLE / recipe.fragments() + time * 1.6 + k * k * 5, 38 * (1 - k * k), lerp(44 + Math.sin(time * 3 + index) * 3, 27, k * k));
            }));
        }
        add(sheet("hammer_spark").at(top).size(46).time(hit, hit + 0.25), parts("spark_gold", 40).at(top).jitter(80, 40, 80).speed(0, 34, 0).gravity(110).size(8).life(0.9).burst(hit),
                ring("ring_gold", top, hit, 110, 0.4), pillar("gold", Vec3.ZERO, 40, 110).time(hit, hit + 1.5));
        String model = recipe.result().getItem().getRegistryName().getPath();
        add(new ModelEffect(model).play(0, "loop", true).time(hit + 0.05, 3.75)
                .at(path(new double[]{hit, 0, 26, 0}, new double[]{hit + 0.9, 0, 44, 0})).turn(time -> new Vec3(0, (time - hit) * 160, 0))
                .scale(new double[]{hit, 0.2}, new double[]{hit + 0.35, 1.1}, new double[]{hit + 0.55, 1}, new double[]{3.6, 1}, new double[]{3.75, 0.1}));
    }
}
