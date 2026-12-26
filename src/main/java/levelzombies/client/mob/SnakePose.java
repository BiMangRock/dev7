package levelzombies.client.mob;

import levelzombies.mob.SmallSnake;
import levelzombies.mob.SnakeCue;
import levelzombies.mob.SnakeMove;
import levelzombies.mob.SnakeStage;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static levelzombies.client.mob.Curve.bump;
import static levelzombies.client.mob.Curve.key;
import static levelzombies.client.mob.Curve.of;
import static levelzombies.client.mob.Curve.ramp;
import static levelzombies.client.mob.Curve.timed;
import static levelzombies.client.mob.Curve.value;

/**
 * 뱀 한 마리의 지금 자세. 꼬리는 지나온 길을 그대로 따라가고, 목은 동작마다 정한 모양으로 휘며,
 * 목 끝과 머리와 눈동자는 언제나 노려보는 상대를 향한다. 도안의 시간표를 그대로 옮겼다.
 */
final class SnakePose {
    /** 모델 좌표 32칸이 1블록 */
    private static final double UNIT = 32;
    /** 단계마다 몸이 좌우로 흔들리는 폭과 한 번 휘는 길이 */
    private static final double[][] SWAY = {{3.4, 26}, {7, 58}, {10.5, 92}, {19, 205}};
    /** 눈동자가 움직이는 폭 */
    private static final double[][] PUPIL = {{0.5, 0.5}, {1, 0.3}, {1, 0.5}, {2.4, 0.6}};

    private static final Curve[] CALM = {
            of(0, 2, 0.3, 26, 0.6, 30, 1, 6), of(0, 2, 0.3, 28, 0.6, 32, 1, 4),
            of(0, 10, 0.15, 44, 0.34, 88, 0.6, 94, 0.82, 70, 1, 22), of(0, 6, 0.14, 36, 0.34, 78, 0.56, 88, 0.78, 66, 1, 22)};
    private static final double[] CALM_HEAD = {-2, -3, -7, -9};

    private final BoneModel bones;
    private final int stage;
    private final double link;
    private final double high;
    private final BoneModel.Bone root;
    private final BoneModel.Bone[] neck;
    private final BoneModel.Bone[] tail;
    private final BoneModel.Bone head;
    /** 가늘어지는 꼬리가 땅에 붙어 있게 기울이는 각도 */
    private final double[] sag;

    SnakePose(BoneModel bones, SnakeStage stage) {
        this.bones = bones;
        this.stage = stage.ordinal();
        root = bones.bone("root");
        head = bones.bone("head");
        neck = chain("n");
        tail = chain("t");
        high = root.pivot(1);
        link = Math.abs(neck[1].pivot(2) - neck[0].pivot(2));
        sag = new double[tail.length];
        for (int i = 1; i < tail.length; i++) {
            double next = i + 1 < tail.length ? tail[i + 1].tall() : 0;
            sag[i] = Math.toDegrees(Math.asin(Mth.clamp((tail[i].tall() - next) / 2 / link, 0, 0.9)));
        }
    }

    private BoneModel.Bone[] chain(String name) {
        int count = 0;
        while (bones.bone(name + (count + 1)) != null) count++;
        BoneModel.Bone[] chain = new BoneModel.Bone[count];
        for (int i = 0; i < count; i++) chain[i] = bones.bone(name + (i + 1));
        return chain;
    }

    // ---- 한 번 그릴 때의 상태 ----

    /** 몸의 가운데, 땅 높이 */
    private Vec3 at = Vec3.ZERO;
    private double scale;
    private double base;
    /** 목: 위아래, 좌우. 꼬리: 좌우, 위아래 */
    private Curve lift = Curve.ZERO;
    private Curve bend = Curve.ZERO;
    private Curve swing = Curve.ZERO;
    private Curve raise = Curve.ZERO;
    /** 꼬리가 길을 따르지 않고 곧게 펴진 정도 */
    private double flat;
    private double headYaw;
    private double headPitch;
    private double jaw;
    private double hood = 1;
    /** 공격하느라 상대를 노려보지 않는 정도 */
    private double hold;

    void apply(SmallSnake snake, float partial, double size) {
        double now = snake.tickCount + partial;
        SnakeMove move = snake.move();
        double age = Math.max(0, snake.moveAge() + partial);
        scale = size / UNIT;
        at = new Vec3(Mth.lerp(partial, snake.xOld, snake.getX()), Mth.lerp(partial, snake.yOld, snake.getY()), Mth.lerp(partial, snake.zOld, snake.getZ()));
        base = 180 - Mth.rotLerp(partial, snake.headingOld, snake.heading);
        double going = Mth.lerp(partial, snake.goingOld, snake.going);
        double breath = Math.sin(now * 0.09 + snake.getId()) * 2.5;
        Curve calm = CALM[stage];
        lift = s -> calm.at(s) + breath * s;
        bend = s -> 5 * Math.sin(now * 0.22) * s * going;
        swing = raise = Curve.ZERO;
        flat = headYaw = jaw = hold = 0;
        headPitch = CALM_HEAD[stage] - breath * 0.6;
        hood = 1;

        boolean whole = false;
        String clip = null;
        switch (move) {
            case BITE -> {
                if (stage < 3) clip = "bite";
            }
            case CHASE_BITE -> chaseBite(age / 20, calm);
            case POUNCE -> pounce(0.75 + age / 20, calm);
            case COIL -> {
                clip = "coil3";
                whole = true;
            }
            case SWEEP -> sweep(SnakeCue.SWEEP_FROM + age / 20, calm, snake);
            case THROW -> hurl(0.1 + age / 20, calm);
            case RAM -> ram(age / 20, calm, snake);
            case BURST -> jaw = value((age - SnakeMove.BURST.ready) / 20 + 1, 0, 4, 0.9, 56, 1.35, 60, 1.7, 6, 3.2, 4);
            default -> {
            }
        }
        if (snake.deathTime > 0) collapse(snake.deathTime + partial);

        if (whole) {
            coil(snake, clip, age, partial);
        } else {
            Path path = move == SnakeMove.BURST && !snake.isDeadOrDying() ? leap(snake, age) : move == SnakeMove.DIG && !snake.isDeadOrDying() ? dive(snake, age) : trail(snake);
            if (clip != null && age / 20 < bones.length(clip)) strikeFrom(clip, age / 20, path);
            else ride(path);
            if (move == SnakeMove.SPRAY) cast(age / 20);
        }
        if (!snake.isDeadOrDying()) stare(snake, partial, now);
        tongue(now, snake);
        Vec3 mouth = headPlace().add(headTurn().apply(new Vec3(0, -high * 0.6, -link * 3).scale(scale)));
        snake.mouth = mouth;
    }

    // ---- 동작마다의 모양 ----

    private void chaseBite(double age, Curve calm) {
        if (stage == 0) {
            double c = 0.7 + age;
            Curve back = of(0, 8, 0.3, 70, 0.6, 100, 1, 30);
            Curve go = of(0, 0, 0.5, 8, 1, 6);
            lift = timed(c, key(0.7, calm), key(0.85, calm), key(1.12, back), key(1.3, go), key(1.6, go), key(2.1, calm));
            if (c > 1.5 && c < 2.1) bend = s -> 14 * Math.sin(c * 26) * s;
            headPitch = value(c, 0.7, -2, 1.1, 14, 1.3, 8, 2.1, -2);
            jaw = value(c, 0.85, 0, 1.12, 30, 1.3, 66, 1.36, 66, 1.42, 0);
            hold = bump(c, 1.18, 1.3, 1.42, 1.8);
        } else if (stage == 1) {
            double c = 0.9 + age;
            Curve back = of(0, 6, 0.25, 58, 0.5, 106, 0.8, 80, 1, 20);
            Curve go = of(0, 8, 0.4, 34, 1, 14);
            Curve ess = s -> -30 * Math.sin(6.28 * s);
            lift = timed(c, key(0.9, calm), key(1.35, back), key(1.48, back), key(1.6, go), key(1.85, go), key(2.2, calm));
            bend = timed(c, key(0.85, Curve.ZERO), key(1.35, ess), key(1.48, ess), key(1.6, Curve.ZERO), key(2.2, Curve.ZERO));
            headPitch = value(c, 0.9, -3, 1.35, 6, 1.6, 16, 1.75, -10, 2.25, -3);
            jaw = value(c, 0.95, 0, 1.4, 26, 1.56, 74, 1.62, 74, 1.7, 4, 2.2, 0);
            hold = bump(c, 1.48, 1.58, 1.7, 2.15);
        } else {
            double c = 0.85 + age;
            Curve back = of(0, 10, 0.15, 52, 0.34, 108, 0.6, 122, 0.82, 98, 1, 44);
            Curve go = of(0, 4, 0.2, 46, 0.5, 36, 0.8, -8, 1, -24);
            lift = timed(c, key(0.85, calm), key(1.3, back), key(1.48, back), key(1.62, go), key(1.95, go), key(2.5, calm));
            headPitch = value(c, 0.85, -7, 1.3, 8, 1.62, -14, 1.95, -22, 2.5, -7);
            jaw = value(c, 0.9, 4, 1.3, 20, 1.56, 76, 1.62, 76, 1.7, 6, 2.5, 4);
            hood = value(c, 0.85, 1, 1.3, 1.36, 1.48, 1.36, 1.62, 0.75, 1.95, 0.8, 2.5, 1);
            hold = bump(c, 1.46, 1.58, 1.78, 2.25);
        }
    }

    private void pounce(double c, Curve calm) {
        Curve low = of(0, 6, 0.25, 50, 0.5, 92, 0.8, 66, 1, 10);
        Curve ess = s -> 46 * Math.sin(6.28 * s);
        lift = timed(c, key(0.75, calm), key(1.15, low), key(1.3, low), key(1.5, Curve.ZERO), key(2.2, Curve.ZERO), key(2.6, calm));
        bend = timed(c, key(0.75, Curve.ZERO), key(1.15, ess), key(1.3, ess), key(1.45, Curve.ZERO), key(2.6, Curve.ZERO));
        headPitch = value(c, 0.75, -3, 1.2, 6, 1.5, 16, 1.98, 22, 2.2, -4, 2.6, -3);
        jaw = value(c, 0.8, 0, 1.2, 24, 1.55, 72, 1.98, 74, 2.08, 4, 2.6, 0);
        hold = bump(c, 1.9, 1.96, 2.1, 2.35);
    }

    private void sweep(double c, Curve calm, SmallSnake snake) {
        base = 180 - snake.moveYaw();
        Curve low = of(0, 4, 0.14, 24, 0.34, 48, 0.56, 52, 0.78, 34, 1, 6);
        Curve stand = of(0, 10, 0.14, 46, 0.34, 92, 0.56, 106, 0.78, 88, 1, 26);
        double tuck = bump(c, 1.8, 2.1, 2.8, 3.3);
        double shake = 5 * Math.sin(c * 46) * bump(c, 1.2, 1.4, 1.75, 1.85);
        double curl = 20 * bump(c, 1.15, 1.5, 1.75, 1.9);
        lift = timed(c, key(1.1, calm), key(1.6, low), key(1.74, low), key(2.05, stand), key(2.75, stand), key(3.4, calm));
        bend = s -> -SnakeCue.sweep(c + 0.05 * s) - 66 * s * tuck;
        headYaw = -SnakeCue.sweep(c + 0.07) - 78 * tuck;
        headPitch = value(c, 1.1, -9, 1.7, 2, 2.6, -4, 3.5, -9);
        flat = 0.95 * bump(c, 1.15, 1.7, 3.1, 3.6);
        swing = s -> -SnakeCue.sweep(c - 0.13 * s) + shake * s * s;
        raise = s -> -ramp(0.55, 1, s) * curl;
        jaw = value(c, 1.1, 8, 1.6, 44, 2.5, 40, 3.1, 4);
        hold = bump(c, 1.66, 1.82, 2.02, 2.4);
    }

    private void hurl(double c, Curve calm) {
        Curve dig = of(0, 4, 0.18, 52, 0.4, 38, 0.65, -14, 1, -58);
        Curve cock = of(0, 6, 0.14, 50, 0.34, 110, 0.56, 126, 0.78, 112, 1, 70);
        Curve whip = of(0, 4, 0.18, 52, 0.42, 60, 0.7, 38, 1, 2);
        lift = timed(c, key(0.1, calm), key(0.2, calm), key(0.8, dig), key(0.9, dig), key(1.4, calm), key(2, cock), key(2.25, cock),
                key(2.45, whip), key(2.8, whip), key(3.8, calm));
        headPitch = value(c, 0.1, -9, 0.85, -34, 1.4, -6, 2, 34, 2.45, -14, 3.8, -9);
        jaw = value(c, 0.1, 4, 0.6, 54, 0.82, 56, 0.91, 34, 2.31, 34, 2.43, 60, 3, 26, 3.8, 4);
        hold = ramp(0.1, 0.4, c) * (1 - ramp(0.95, 1.4, c)) + bump(c, 1.75, 2.05, 2.7, 3.1);
    }

    /** 고개를 젖혔다가 앞으로 내리꽂는다. */
    private void ram(double c, Curve calm, SmallSnake snake) {
        base = 180 - snake.moveYaw();
        Curve cock = of(0, 6, 0.14, 50, 0.34, 110, 0.56, 126, 0.78, 112, 1, 70);
        Curve slam = of(0, 4, 0.18, 40, 0.42, 34, 0.7, 6, 1, -10);
        lift = timed(c, key(0, calm), key(0.7, cock), key(1.17, cock), key(1.35, slam), key(1.75, slam), key(2.6, calm));
        headPitch = value(c, 0, -9, 0.7, 26, 1.17, 28, 1.35, -26, 1.75, -22, 2.6, -9);
        jaw = value(c, 0, 4, 0.7, 14, 1.3, 0, 1.75, 0, 2.6, 4);
        hold = bump(c, 0.5, 0.8, 1.9, 2.5);
    }

    /** 힘이 풀려 고개가 땅에 떨어진다. */
    private void collapse(double age) {
        Curve before = lift;
        double fall = ramp(0, 14, age);
        double bounce = 6 * bump(age, 12, 15, 15, 20);
        lift = s -> before.at(s) * (1 - fall) + bounce * s;
        headPitch = Mth.lerp(fall, headPitch, 0);
        bend = s -> 40 * Math.sin(4.5 * s) * fall;
        jaw = 34 * ramp(4, 14, age);
        hood = 1 - 0.5 * fall;
    }

    /** 목 둘레의 독니를 던질 때마다 목을 젖혔다가 튕긴다. */
    private void cast(double age) {
        for (double from : new double[]{0.5, 1.45, 2.4}) {
            double v = age - from;
            if (v < 0 || v > 0.9) continue;
            bones.play("cast", (float) v, false, (float) (ramp(0, 0.1, v) * (1 - ramp(0.75, 0.9, v))));
        }
    }

    // ---- 몸이 놓이는 길 ----

    /** 몸 가운데에서 앞(+)이나 뒤(-)로 along블록 떨어진 자리 */
    @FunctionalInterface
    private interface Path {
        Vec3 at(double along);
    }

    private Path trail(SmallSnake snake) {
        double length = SWAY[stage][1] * scale;
        double width = SWAY[stage][0] * scale;
        Vec3 front = Vec3.directionFromRotation(0, (float) (180 - base));
        double[] way = new double[1];
        snake.trail.behind(at, 0.001, way);
        double start = way[0];
        return along -> {
            if (along >= 0) return sway(at.add(front.scale(along)), front, (start + along) / length, width);
            Vec3 here = snake.trail.behind(at, -along, way);
            double gone = way[0];
            Vec3 next = snake.trail.behind(at, -along + 0.12, way);
            Vec3 toward = here.subtract(next).multiply(1, 0, 1);
            return sway(here, toward.lengthSqr() < 1.0E-8 ? front : toward.normalize(), gone / length, width);
        };
    }

    private static Vec3 sway(Vec3 place, Vec3 front, double turns, double width) {
        double side = Math.sin(turns * Math.PI * 2) * width;
        return place.add(-front.z * side, 0, front.x * side);
    }

    /** 땅을 뚫고 솟았다가 다시 땅으로 들어가는 길 */
    private Path leap(SmallSnake snake, double age) {
        double front = Math.max(-SnakeCue.FRONT, Math.min(SnakeCue.WHOLE, (age - SnakeMove.BURST.ready) * SnakeCue.RUSH - SnakeCue.FRONT));
        Vec3 from = snake.movePlace();
        float yaw = snake.moveYaw();
        double rise = snake.moveRise();
        base = 180 - yaw;
        lift = Curve.ZERO;
        headPitch = 0;
        hold = 0.75;
        return along -> {
            double k = front + along;
            return SnakeCue.leap(from, yaw, k).add(0, rise * Mth.clamp(k / SnakeCue.WHOLE, 0, 1), 0);
        };
    }

    /** 앞의 땅에 머리를 박고 몸이 차례로 빨려 들어가는 길 */
    private Path dive(SmallSnake snake, double age) {
        Vec3 from = snake.movePlace();
        base = 180 - snake.moveYaw();
        Vec3 front = Vec3.directionFromRotation(0, snake.moveYaw());
        double gone = Math.max(0, age - 3) * SnakeCue.DIVE;
        double lost = ramp(0, 6, age);
        Curve calm = lift;
        lift = s -> calm.at(s) * (1 - lost);
        jaw = 30 * bump(age, 1, 4, 6, 9);
        hold = 1;
        Path before = trail(snake);
        return along -> {
            double k = gone + along;
            if (k < 0) return before.at(k);
            double flat = SnakeCue.HOLE - 2;
            if (k < flat) return from.add(front.scale(k));
            double turn = Math.min(Math.PI / 2, (k - flat) / 2);
            double deep = Math.max(0, k - flat - Math.PI);
            return from.add(front.scale(flat + 2 * Math.sin(turn))).add(0, -2 * (1 - Math.cos(turn)) - deep, 0);
        };
    }

    // ---- 뼈에 옮기기 ----

    private static Turn along(Vec3 from, Vec3 to, double yaw, double pitch, double calm, double base) {
        Vec3 way = to.subtract(from).normalize();
        double turn = Math.toDegrees(Math.atan2(-way.x, -way.z));
        double flat = way.horizontalDistance() < 1.0E-4 ? base : base + Mth.wrapDegrees(turn - base) * (1 - calm);
        return Turn.look(flat + yaw, Math.toDegrees(Math.asin(Mth.clamp(way.y, -1, 1))) + pitch);
    }

    private void placeRoot(Vec3 place, Vec3 extra) {
        Vec3 way = place.subtract(at).scale(1 / scale).add(extra);
        root.position[0] = (float) way.x;
        root.position[1] = (float) way.y;
        root.position[2] = (float) way.z;
        root.rotation[0] = root.rotation[2] = 0;
        root.rotation[1] = (float) Mth.wrapDegrees(base);
    }

    private void ride(Path path) {
        double step = link * scale;
        Vec3 start = path.at(0);
        placeRoot(start, Vec3.ZERO);
        Turn last = Turn.look(base, 0);
        Vec3 here = start;
        for (int i = 0; i < neck.length; i++) {
            double s = (i + 0.6) / neck.length;
            Vec3 next = path.at(step * (i + 1));
            Turn turn = along(here, next, bend.at(s), lift.at(s), 0.7 * s, base);
            last.back().then(turn).write(neck[i]);
            last = turn;
            here = next;
        }
        Turn turn = along(here, path.at(step * (neck.length + 1)), headYaw, headPitch, 0.85, base);
        last.back().then(turn).write(head);
        layTail(path, start, 0);
        bones.bone("jaw").rotation[0] = (float) (-jaw * 0.8);
        for (int i = 3; bones.bone("hood" + i) != null; i++) bones.bone("hood" + i).scale[0] = (float) hood;
    }

    /** 꼬리는 shift블록 앞으로 나간 몸을 따라간다. */
    private void layTail(Path path, Vec3 start, double shift) {
        double step = link * scale;
        Turn last = Turn.look(base, 0);
        Vec3 here = start;
        for (int i = 0; i < tail.length; i++) {
            double s = (i + 0.5) / tail.length;
            Vec3 next = path.at(shift - step * (i + 1));
            Turn turn = along(next, here, swing.at(s), raise.at(s) + sag[i], flat * Math.min(1, s * 5), base);
            last.back().then(turn).write(tail[i]);
            last = turn;
            here = next;
        }
    }

    /** 제자리 물기는 구워 둔 동작의 목을 쓰고, 몸이 튀어 나간 만큼 꼬리가 끌려간다. */
    private void strikeFrom(String clip, double time, Path path) {
        bones.play(clip, (float) time, false, 1);
        Vec3 lunge = new Vec3(root.position[0], root.position[1], root.position[2]);
        double shift = -lunge.z * scale;
        Vec3 start = path.at(shift);
        placeRoot(path.at(0), Turn.look(base, 0).apply(lunge));
        layTail(path, start, shift);
        hold = bump(time, 0, 0.1, bones.length(clip) - 0.35, bones.length(clip));
    }

    /** 휘감기: 몸 전체가 구워 둔 길을 따라 상대 둘레를 돈다. */
    private void coil(SmallSnake snake, String clip, double age, float partial) {
        double time = age / 20;
        bones.play(clip, (float) time, false, 1);
        base = snake.moveYaw();
        Vec3 offset = new Vec3(root.position[0], root.position[1], root.position[2]);
        Vec3 centre = snake.coilCentre;
        if (snake.coiled() != null) centre = snake.coiled().getPosition(partial);
        // 고리의 크기는 뱀이 덜 자랐어도 똑같다.
        Vec3 way = Turn.look(base, 0).apply(new Vec3(offset.x / UNIT, offset.y * scale, offset.z / UNIT));
        placeRoot(centre.add(way), Vec3.ZERO);
        hold = ramp(1.9, 2.3, time);
    }

    // ---- 응시 ----

    private Turn headTurn() {
        Turn turn = Turn.read(root);
        for (BoneModel.Bone bone : neck) turn = turn.then(Turn.read(bone));
        return turn.then(Turn.read(head));
    }

    private Vec3 headPlace() {
        Turn turn = Turn.read(root);
        Vec3 place = new Vec3(root.position[0], root.position[1] + high, root.position[2]);
        for (int i = 0; i < neck.length; i++) {
            turn = turn.then(Turn.read(neck[i]));
            BoneModel.Bone next = i + 1 < neck.length ? neck[i + 1] : head;
            place = place.add(turn.apply(new Vec3(next.pivot(0) - neck[i].pivot(0), next.pivot(1) - neck[i].pivot(1), next.pivot(2) - neck[i].pivot(2))));
        }
        return at.add(place.scale(scale));
    }

    /** 목 끝과 머리를 돌려 상대의 얼굴을 바라보고, 눈동자도 따라간다. */
    private void stare(SmallSnake snake, float partial, double now) {
        var watched = snake.watched();
        snake.staring = Mth.clamp(snake.staring + (watched == null ? -0.04F : 0.04F), 0, 1);
        if (watched == null || snake.staring <= 0) return;
        double weight = snake.staring * (1 - Mth.clamp(hold, 0, 1));
        Vec3 to = watched.getEyePosition(partial);
        int last = neck.length - 1;
        double[] parts = {0.12, 0.2, 0.3};
        for (int i = 0; i < 3 && weight > 0.01; i++) {
            int index = last - 2 + i;
            Turn turn = headTurn();
            Vec3 front = turn.apply(new Vec3(0, 0, -1));
            Vec3 way = to.subtract(headPlace()).normalize();
            double angle = Math.acos(Mth.clamp(front.dot(way), -1, 1));
            Turn add = Turn.NONE.toward(Turn.between(front, way), parts[i] * weight * Math.min(1, 1.5 / Math.max(0.01, angle)));
            Turn parent = Turn.read(root);
            for (int j = 0; j < index; j++) parent = parent.then(Turn.read(neck[j]));
            Turn world = parent.then(Turn.read(neck[index]));
            parent.back().then(add.then(world)).write(neck[index]);
        }
        if (weight > 0.01) {
            Turn parent = Turn.read(root);
            for (BoneModel.Bone bone : neck) parent = parent.then(Turn.read(bone));
            Vec3 way = to.subtract(headPlace()).normalize();
            Turn aim = Turn.look(Math.toDegrees(Math.atan2(-way.x, -way.z)), Math.toDegrees(Math.asin(way.y)));
            double gap = parent.gap(aim);
            if (gap > 1.35) aim = parent.toward(aim, 1.35 / gap);
            Turn world = parent.then(Turn.read(head));
            parent.back().then(world.toward(aim, weight)).write(head);
        }
        Vec3 look = headTurn().back().apply(to.subtract(headPlace()).normalize());
        for (String name : new String[]{"pupil0", "pupil2"}) {
            BoneModel.Bone pupil = bones.bone(name);
            pupil.position[1] = (float) (Mth.clamp(look.y * 2, -1, 1) * PUPIL[stage][1] * snake.staring);
            pupil.position[2] = (float) (Mth.clamp(look.z * 1.3, -1, 1) * PUPIL[stage][0] * snake.staring);
        }
    }

    private void tongue(double now, SmallSnake snake) {
        double beat = Math.sin(now * 0.45 + snake.getId()) * Math.sin(now * 0.05 + snake.getId() * 3);
        bones.bone("tongue").scale[2] = jaw > 8 || beat < 0.35 || snake.isDeadOrDying() ? 0.01F : 1;
    }
}
