package levelzombies.client.mob;

import levelzombies.mob.Medusa;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 하드 메두사가 기는 모습. 몸은 가는 쪽으로 틀고, 꼬리는 지나온 길을 그대로 따라온다.
 * 떠날 때는 똬리가 그 자리에서 풀리고, 멈추면 다시 감긴다. 모델의 길이는 1/32블록이다.
 */
final class Slither {
    private static final int TAILS = 26;
    private static final double BONE = 8.4, UNIT = 32;
    /** 모델에서 꼬리의 끝까지 */
    private static final double LONG = 250;
    /** 이만큼 지나온 길을 기억한다 (블록) */
    private static final double REMEMBERED = 9;
    /** 걷는 동작 한 번에 나아가는 거리 (블록) */
    private static final double STRIDE = 44 / 16.0;
    private static final double MOVING = 0.008;
    private static final double COILING = 36;
    /** 몸을 한 번에 이보다 빨리 돌리지 않는다 (라디안/초). */
    private static final double MOST_TURN = 5.5;
    /** 똬리의 바닥 부분. 몸 한가운데에서 바깥으로 돈다. */
    private static final double[][] SPIRAL = spiral();

    private static final Map<Medusa, Slither> ALL = new WeakHashMap<>();

    /** 새 것이 앞에 있다. */
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private int tick = -1;
    private Vec3 at = Vec3.ZERO;
    private boolean moving, moved;
    private Vec3 left = Vec3.ZERO;
    private double leftYaw;
    private int stopped = -1000;
    private double yaw, yawOld, spin, spinOld;
    private double far, farOld;
    private double pace, paceOld;

    private Slither() {
    }

    static Slither of(Medusa medusa) {
        Slither found = ALL.computeIfAbsent(medusa, key -> new Slither());
        found.catchUp(medusa);
        return found;
    }

    private static double[][] spiral() {
        List<double[]> points = new ArrayList<>();
        points.add(new double[]{0, 7.5, 0});
        points.add(new double[]{0, 7.5, 5});
        for (int i = 1; i <= 60; i++) {
            double u = i / 60.0, a = 0.25 + u * Math.PI * 2 * 1.22, r = 9 + 14 * ramp(0, 0.2, u) + 7 * ramp(0.5, 1, u);
            points.add(new double[]{r * Math.sin(a) * 1.04, 7.8 - 5 * u + Math.max(0, u - 0.84) * 120, 1 + r * Math.cos(a)});
        }
        return points.toArray(double[][]::new);
    }

    private static double ramp(double from, double to, double now) {
        double k = Mth.clamp((now - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- 지나온 길 ----

    /** 도안에서 앞(-Z)을 보는 각도로 바꾼 몸의 방향 */
    private static double turn(float body) {
        return Math.PI - Math.toRadians(body);
    }

    private void catchUp(Medusa medusa) {
        if (medusa.tickCount == tick) return;
        double goal = turn(medusa.yBodyRot);
        Vec3 now = medusa.position();
        // 처음 보거나, 한참 못 보았거나, 순간이동했으면 새로 시작한다.
        if (tick < 0 || medusa.tickCount - tick > 3 || medusa.tickCount < tick || now.distanceToSqr(at) > 9) {
            trail.clear();
            moving = moved = false;
            stopped = medusa.tickCount - (int) COILING;
            yaw = yawOld = goal;
            spin = spinOld = pace = paceOld = 0;
            at = now;
            tick = medusa.tickCount;
            return;
        }
        tick = medusa.tickCount;
        double gone = now.subtract(at).horizontalDistance();
        at = now;
        farOld = far;
        paceOld = pace;
        yawOld = yaw;
        spinOld = spin;
        pace += (gone * 320 - pace) * 0.35;
        boolean was = moving;
        moving = gone > MOVING || was && pace > 6;
        if (moving && !was) {
            // 다 감기기 전에 다시 떠나면 있던 길을 이어 간다.
            if (!moved || medusa.tickCount - stopped > COILING * 0.7) {
                left = now;
                leftYaw = yaw;
                trail.clear();
                far = farOld = 0;
            }
            moved = true;
        }
        if (was && !moving) stopped = medusa.tickCount;
        far += gone;
        if (gone > 0.003 || trail.isEmpty()) trail.addFirst(now);
        double length = 0;
        Vec3 before = null;
        for (Iterator<Vec3> points = trail.iterator(); points.hasNext(); ) {
            Vec3 point = points.next();
            if (before != null) length += point.distanceTo(before);
            before = point;
            if (length > REMEMBERED) points.remove();
        }
        double wanted = Mth.clamp(wrap(goal - yaw) * 9, -MOST_TURN, MOST_TURN);
        // 시선이나 광선처럼 겨누는 동작에서는 서버가 아는 방향과 어긋나지 않아야 한다.
        if (medusa.action() != Medusa.Action.NONE && medusa.action() != Medusa.Action.BITE) wanted = wrap(goal - yaw) * 14;
        spin += (wanted - spin) * 0.5;
        if (Math.abs(spin * 0.05) > Math.abs(wrap(goal - yaw)) && spin * wrap(goal - yaw) > 0) spin = wrap(goal - yaw) * 20;
        yaw += spin * 0.05;
    }

    private static double wrap(double angle) {
        return Math.atan2(Math.sin(angle), Math.cos(angle));
    }

    /** 부드럽게 돌린 몸의 방향. 게임의 도 단위다. */
    float body(float partial) {
        return (float) Math.toDegrees(Math.PI - Mth.lerp(partial, yawOld, yaw));
    }

    /** 걷는 정도 0~1 */
    float walking(float partial) {
        return (float) ramp(2, 22, Mth.lerp(partial, paceOld, pace));
    }

    /** 걷는 동작이 몇 번째 걸음까지 갔는가 */
    float steps(float partial) {
        return (float) (Mth.lerp(partial, farOld, far) / STRIDE);
    }

    // ---- 꼬리 놓기 ----

    /** 지금 자세의 꼬리뼈를 길에 맞춘다. weight는 기는 자세를 쓰는 정도 */
    void lay(BoneModel bones, Medusa medusa, float partial, float weight) {
        double w = walking(partial) * weight;
        BoneModel.Bone up = bones.bone("up");
        up.rotation[2] += (float) (Mth.clamp(-Mth.lerp(partial, spinOld, spin) * 3.2, -9, 9) * weight);
        up.rotation[0] -= (float) (5 * w);
        double coil = moving ? 0 : moved ? ramp(0, COILING, medusa.tickCount + partial - stopped) : 1;
        if (coil >= 1 || weight <= 0) return;

        Vec3 now = new Vec3(Mth.lerp(partial, medusa.xOld, medusa.getX()), Mth.lerp(partial, medusa.yOld, medusa.getY()), Mth.lerp(partial, medusa.zOld, medusa.getZ()));
        double facing = Mth.lerp(partial, yawOld, yaw);
        BoneModel.Bone root = bones.bone("tail0");
        double x = root.pivot(0) + root.position[0], y = root.pivot(1) + root.position[1], z = root.pivot(2) + root.position[2];
        List<double[]> line = new ArrayList<>(trail.size() + SPIRAL.length + 1);
        line.add(new double[]{0, 0, 0, 1});
        int own = 1;
        boolean first = true;
        for (Vec3 point : trail) {
            // 이번 틱의 자리는 아직 가는 중이라 몸보다 앞에 있다.
            if (first) {
                first = false;
                continue;
            }
            line.add(local(point.subtract(now), facing));
            own++;
        }
        for (int i = 1; i < SPIRAL.length; i++) {
            double[] point = local(left.subtract(now).add(world(SPIRAL[i], leftYaw)), facing);
            point[1] = SPIRAL[i][1] + Mth.clamp((left.y - now.y) * UNIT, -20, 20);
            line.add(point);
        }
        List<double[]> points = new ArrayList<>();
        points.add(new double[]{x, y, z});
        points.add(new double[]{x * 0.9, y * 0.74, z - 4});
        points.add(new double[]{x * 0.5, y * 0.44, z * 0.6 - 5});
        points.add(new double[]{x * 0.2, y * 0.2 + 1.5, z * 0.3 - 1});
        double gone = Mth.lerp(partial, farOld, far) * UNIT;
        Along along = new Along(line), rest = new Along(List.of(SPIRAL));
        for (double s = 10; s < LONG; s += 5) {
            double[] on = along.at(s);
            boolean walked = along.index < own;
            double amount = (walked ? 1 : 0) * ramp(8, 60, s) * 12 * ramp(0, 60, gone - s + 60) * (1 - coil), wave = amount * Math.sin(Math.PI * 2 * (gone - s) / 88);
            double[] point = {on[0] + along.sideX * wave, walked ? 7.6 - 5 * s / 200 + Mth.clamp(on[1], -20, 20) : on[1], on[2] + along.sideZ * wave};
            double k = Mth.clamp(coil * 1.7 - 0.7 * s / LONG, 0, 1);
            if (k > 0) {
                double[] home = rest.at(s);
                double part = k * k * (3 - 2 * k);
                for (int axis = 0; axis < 3; axis++) point[axis] = Mth.lerp(part, point[axis], home[axis]);
            }
            points.add(point);
        }
        bend(bones, points, (float) ((1 - ramp(0.86, 1, coil)) * weight));
    }

    private static double[] local(Vec3 gap, double yaw) {
        double x = gap.x * UNIT, z = gap.z * UNIT, cos = Math.cos(yaw), sin = Math.sin(yaw);
        return new double[]{x * cos - z * sin, gap.y * UNIT, x * sin + z * cos};
    }

    private static Vec3 world(double[] point, double yaw) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        return new Vec3((point[0] * cos + point[2] * sin) / UNIT, 0, (-point[0] * sin + point[2] * cos) / UNIT);
    }

    /** 꺾은선을 앞에서부터 따라간다. 갈수록 먼 거리만 물어야 한다. */
    private static final class Along {
        private final List<double[]> line;
        private int index;
        private double passed;
        private double sideX, sideZ;

        private Along(List<double[]> line) {
            this.line = line;
        }

        private double[] at(double far) {
            double length;
            while (true) {
                double[] a = line.get(index), b = line.get(index + 1);
                length = Math.hypot(b[0] - a[0], b[2] - a[2]);
                if (index >= line.size() - 2 || far <= passed + length) break;
                passed += length;
                index++;
            }
            double[] a = line.get(index), b = line.get(index + 1);
            double wide = length < 1.0E-4 ? 1 : length, part = (far - passed) / wide;
            sideX = (b[2] - a[2]) / wide;
            sideZ = (a[0] - b[0]) / wide;
            return new double[]{a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * Math.min(1, part), a[2] + (b[2] - a[2]) * part};
        }
    }

    /** 점들을 같은 길이의 마디로 나눠 꼬리뼈의 각도로 바꾼다. */
    private static void bend(BoneModel bones, List<double[]> points, float weight) {
        double[] from = points.get(0);
        // 앞 마디의 세 축. 가로가 한 축이다.
        double[][] before = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        double[] top = {0, 1 / Math.sqrt(1.36), 0.6 / Math.sqrt(1.36)};
        for (int n = 0, i = 0; n < TAILS; n++) {
            while (i < points.size() - 2 && distance(points.get(i + 1), from) < BONE) i++;
            double[] a = points.get(i), b = points.get(i + 1), way = minus(b, a), back = minus(a, from);
            double aa = Math.max(1.0E-6, dot(way, way)), bb = dot(back, way), cc = dot(back, back) - BONE * BONE;
            double u = (-bb + Math.sqrt(Math.max(0, bb * bb - aa * cc))) / aa;
            u = Mth.clamp(u, 0, i == points.size() - 2 ? 99 : 1);
            double[] to = {a[0] + way[0] * u, a[1] + way[1] * u, a[2] + way[2] * u};
            double[] ahead = unit(minus(to, from));
            double lean = dot(top, ahead);
            double[] above = unit(new double[]{top[0] - ahead[0] * lean, top[1] - ahead[1] * lean, top[2] - ahead[2] * lean});
            double[][] axes = {cross(above, ahead), above, ahead};
            // 앞 마디에서 본 방향. m[줄][칸]
            double[][] m = new double[3][3];
            for (int column = 0; column < 3; column++) for (int row = 0; row < 3; row++) m[row][column] = dot(axes[column], before[row]);
            double turnY = Math.asin(-Mth.clamp(m[2][0], -1, 1)), turnX, turnZ;
            if (Math.abs(m[2][0]) < 0.9999999) {
                turnX = Math.atan2(m[2][1], m[2][2]);
                turnZ = Math.atan2(m[1][0], m[0][0]);
            } else {
                turnX = 0;
                turnZ = Math.atan2(-m[0][1], m[1][1]);
            }
            BoneModel.Bone bone = bones.bone("tail" + n);
            double[] angles = {turnX, turnY, turnZ};
            for (int axis = 0; axis < 3; axis++) {
                float goal = (float) Math.toDegrees(angles[axis]) - bone.rest(axis);
                bone.rotation[axis] = goal + (1 - weight) * Mth.wrapDegrees(bone.rotation[axis] - goal);
            }
            before = axes;
            from = to;
        }
    }

    private static double distance(double[] a, double[] b) {
        double[] gap = minus(a, b);
        return Math.sqrt(dot(gap, gap));
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] unit(double[] a) {
        double length = Math.max(1.0E-6, Math.sqrt(dot(a, a)));
        return new double[]{a[0] / length, a[1] / length, a[2] / length};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
