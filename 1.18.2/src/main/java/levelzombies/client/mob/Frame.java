package levelzombies.client.mob;

import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
import net.minecraft.world.phys.Vec3;

/**
 * 모델 좌표(1/16블록, Y가 위, 앞이 -Z)에서 뼈를 옮기는 행렬. 한 번 만들면 바뀌지 않는다.
 * 세 줄에 네 칸씩이고 마지막 칸이 옮기는 거리다.
 */
public final class Frame {
    static final Frame STILL = new Frame(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0});

    private final double[] m;

    private Frame(double[] m) {
        this.m = m;
    }

    /** 회전. 게임의 것과 달리 바뀌지 않는다. */
    public record Turn(double x, double y, double z, double w) {
        static final Turn NONE = new Turn(0, 0, 0, 1);
        private static final double RAD = Math.PI / 180;

        /** X, Y, Z 순서로 돌린다. (도) */
        static Turn degrees(double x, double y, double z) {
            return about(0, 0, 1, z * RAD).then(about(0, 1, 0, y * RAD)).then(about(1, 0, 0, x * RAD));
        }

        /** 길이가 1인 축을 중심으로 도는 회전 */
        public static Turn about(double x, double y, double z, double angle) {
            double s = Math.sin(angle / 2);
            return new Turn(x * s, y * s, z * s, Math.cos(angle / 2));
        }

        static Turn about(Vec3 axis, double angle) {
            Vec3 way = axis.normalize();
            return about(way.x, way.y, way.z, angle);
        }

        /** 길이가 1인 from을 to로 돌리는 가장 짧은 회전 */
        static Turn between(Vec3 from, Vec3 to) {
            double dot = from.dot(to);
            if (dot < -0.99999) {
                Vec3 side = Math.abs(from.x) > 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
                return about(from.cross(side), Math.PI);
            }
            Vec3 axis = from.cross(to);
            return new Turn(axis.x, axis.y, axis.z, 1 + dot).unit();
        }

        private Turn unit() {
            double size = Math.sqrt(x * x + y * y + z * z + w * w);
            return new Turn(x / size, y / size, z / size, w / size);
        }

        /** 먼저 o만큼 돌린 다음 이만큼 돌린다. */
        public Turn then(Turn o) {
            return new Turn(w * o.x + x * o.w + y * o.z - z * o.y, w * o.y - x * o.z + y * o.w + z * o.x, w * o.z + x * o.y - y * o.x + z * o.w, w * o.w - x * o.x - y * o.y - z * o.z);
        }

        Turn back() {
            return new Turn(-x, -y, -z, w);
        }

        Vec3 turn(Vec3 v) {
            double a = 2 * (y * v.z - z * v.y), b = 2 * (z * v.x - x * v.z), c = 2 * (x * v.y - y * v.x);
            return new Vec3(v.x + w * a + y * c - z * b, v.y + w * b + z * a - x * c, v.z + w * c + x * b - y * a);
        }

        /** 두 회전 사이의 각도 (라디안) */
        double angleTo(Turn o) {
            return 2 * Math.acos(Math.min(1, Math.abs(x * o.x + y * o.y + z * o.z + w * o.w)));
        }

        /** o 쪽으로 k(0~1)만큼 간 회전 */
        Turn toward(Turn o, double k) {
            double dot = x * o.x + y * o.y + z * o.z + w * o.w, sign = dot < 0 ? -1 : 1, a = 1 - k, b = k;
            dot = Math.abs(dot);
            if (dot < 0.9995) {
                double angle = Math.acos(dot), sin = Math.sin(angle);
                a = Math.sin((1 - k) * angle) / sin;
                b = Math.sin(k * angle) / sin;
            }
            b *= sign;
            return new Turn(x * a + o.x * b, y * a + o.y * b, z * a + o.z * b, w * a + o.w * b).unit();
        }

        /** 게임의 모델 좌표는 X와 Y가 뒤집혀 있다. */
        Quaternion inGame() {
            return new Quaternion((float) -x, (float) -y, (float) z, (float) w);
        }

        private static Turn of(Vec3 x, Vec3 y, Vec3 z) {
            double trace = x.x + y.y + z.z;
            if (trace > 0) {
                double s = 0.5 / Math.sqrt(trace + 1);
                return new Turn((y.z - z.y) * s, (z.x - x.z) * s, (x.y - y.x) * s, 0.25 / s);
            }
            if (x.x > y.y && x.x > z.z) {
                double s = 2 * Math.sqrt(1 + x.x - y.y - z.z);
                return new Turn(0.25 * s, (y.x + x.y) / s, (z.x + x.z) / s, (y.z - z.y) / s);
            }
            if (y.y > z.z) {
                double s = 2 * Math.sqrt(1 + y.y - x.x - z.z);
                return new Turn((y.x + x.y) / s, 0.25 * s, (z.y + y.z) / s, (z.x - x.z) / s);
            }
            double s = 2 * Math.sqrt(1 + z.z - x.x - y.y);
            return new Turn((z.x + x.z) / s, (z.y + y.z) / s, 0.25 * s, (x.y - y.x) / s);
        }

        /** 머리를 세운 채 앞(-Z)이 way를 보는 회전 */
        static Turn facing(Vec3 way) {
            Vec3 back = way.normalize().scale(-1), side = new Vec3(0, 1, 0).cross(back).normalize();
            if (side.lengthSqr() < 0.5) side = new Vec3(1, 0, 0);
            return of(side, back.cross(side), back);
        }
    }

    /** pivot을 중심으로 키우고 돌린 다음 at으로 옮긴다. */
    static Frame at(Vec3 at, Turn q, double sx, double sy, double sz, double px, double py, double pz) {
        double xx = q.x * q.x * 2, yy = q.y * q.y * 2, zz = q.z * q.z * 2, xy = q.x * q.y * 2, xz = q.x * q.z * 2, yz = q.y * q.z * 2, wx = q.w * q.x * 2, wy = q.w * q.y * 2, wz = q.w * q.z * 2;
        double[] m = {(1 - yy - zz) * sx, (xy - wz) * sy, (xz + wy) * sz, at.x, (xy + wz) * sx, (1 - xx - zz) * sy, (yz - wx) * sz, at.y, (xz - wy) * sx, (yz + wx) * sy, (1 - xx - yy) * sz, at.z};
        for (int i = 0; i < 12; i += 4) m[i + 3] -= m[i] * px + m[i + 1] * py + m[i + 2] * pz;
        return new Frame(m);
    }

    /** 이미 옮겨진 것을 pivot을 중심으로 키우고 돌려 at에 놓는다. */
    static Frame at(Vec3 at, Turn turn, double size, Vec3 pivot) {
        return at(at, turn, size, size, size, pivot.x, pivot.y, pivot.z);
    }

    Frame then(Frame o) {
        double[] r = new double[12];
        for (int i = 0; i < 12; i += 4) {
            for (int j = 0; j < 4; j++) r[i + j] = m[i] * o.m[j] + m[i + 1] * o.m[4 + j] + m[i + 2] * o.m[8 + j] + (j == 3 ? m[i + 3] : 0);
        }
        return new Frame(r);
    }

    Vec3 spot(double x, double y, double z) {
        return new Vec3(m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]);
    }

    Frame back() {
        double a = m[5] * m[10] - m[6] * m[9], b = m[6] * m[8] - m[4] * m[10], c = m[4] * m[9] - m[5] * m[8], det = m[0] * a + m[1] * b + m[2] * c;
        if (Math.abs(det) < 1e-12) return STILL;
        double[] r = {a / det, (m[2] * m[9] - m[1] * m[10]) / det, (m[1] * m[6] - m[2] * m[5]) / det, 0,
                b / det, (m[0] * m[10] - m[2] * m[8]) / det, (m[2] * m[4] - m[0] * m[6]) / det, 0, c / det, (m[1] * m[8] - m[0] * m[9]) / det, (m[0] * m[5] - m[1] * m[4]) / det, 0};
        for (int i = 0; i < 12; i += 4) r[i + 3] = -(r[i] * m[3] + r[i + 1] * m[7] + r[i + 2] * m[11]);
        return new Frame(r);
    }

    /** 크기를 뺀 회전 */
    Turn turn() {
        Vec3 x = new Vec3(m[0], m[4], m[8]).normalize(), z = x.cross(new Vec3(m[1], m[5], m[9])).normalize();
        return Turn.of(x, z.cross(x), z);
    }

    /** X와 Y가 뒤집힌 게임의 모델 좌표로 바꾼 것 */
    Matrix4f inGame() {
        Matrix4f out = new Matrix4f(new float[]{(float) m[0], (float) m[1], (float) -m[2], (float) (-m[3] / 16), (float) m[4], (float) m[5], (float) -m[6], (float) (-m[7] / 16),
                (float) -m[8], (float) -m[9], (float) m[10], (float) (m[11] / 16), 0, 0, 0, 1});
        return out;
    }
}
