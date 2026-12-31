package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

/** 도안에서 쓰던 그대로의 회전. 세 축이 돌아간 방향을 차례로 적는다. */
final class Twist {
    static final Twist NONE = new Twist(1, 0, 0, 0, 1, 0, 0, 0, 1);

    /** X축, Y축, Z축이 가는 방향 */
    final double[] m;

    private Twist(double... m) {
        this.m = m;
    }

    /** 비튼 다음 돌리고 숙인다 (라디안). */
    static Twist of(double x, double y, double z) {
        double a = Math.cos(x), b = Math.sin(x), c = Math.cos(y), d = Math.sin(y), e = Math.cos(z), f = Math.sin(z);
        return new Twist(c * e, a * f + b * e * d, b * f - a * e * d, -c * f, a * e - b * f * d, b * e + a * f * d, d, -b * c, a * c);
    }

    static Twist turn(double y) {
        double c = Math.cos(y), s = Math.sin(y);
        return new Twist(c, 0, -s, 0, 1, 0, s, 0, c);
    }

    static Twist lean(double z) {
        double c = Math.cos(z), s = Math.sin(z);
        return new Twist(c, s, 0, -s, c, 0, 0, 0, 1);
    }

    /** from 쪽을 to 쪽으로 돌린다. 둘 다 길이가 1이다. */
    static Twist between(Vec3 from, Vec3 to) {
        Vec3 v = from.cross(to);
        double c = from.dot(to);
        if (c < -0.9999) return of(Math.PI, 0, 0);
        double k = 1 / (1 + c);
        return new Twist(v.x * v.x * k + c, v.x * v.y * k + v.z, v.x * v.z * k - v.y, v.x * v.y * k - v.z, v.y * v.y * k + c, v.y * v.z * k + v.x,
                v.x * v.z * k + v.y, v.y * v.z * k - v.x, v.z * v.z * k + c);
    }

    /** +Z를 그쪽으로 */
    static Twist along(Vec3 way) {
        return between(new Vec3(0, 0, 1), way.normalize());
    }

    /** +Y를 그쪽으로 */
    static Twist up(Vec3 way) {
        return between(new Vec3(0, 1, 0), way.normalize());
    }

    /** X축과 Y축이 가는 방향으로. 서로 조금 비뚤어도 곧게 고친다. */
    static Twist axes(Vec3 x, Vec3 y) {
        Vec3 side = x.normalize(), front = side.cross(y).normalize(), up = front.cross(side);
        return new Twist(side.x, side.y, side.z, up.x, up.y, up.z, front.x, front.y, front.z);
    }

    /** o 쪽으로 k(0~1)만큼 간 회전 */
    Twist toward(Twist o, double k) {
        if (k >= 1) return o;
        Vec3 x = at(1, 0, 0).lerp(o.at(1, 0, 0), k), y = at(0, 1, 0).lerp(o.at(0, 1, 0), k);
        return x.cross(y).lengthSqr() < 1e-6 ? k < 0.5 ? this : o : axes(x, y);
    }

    /** next로 돌린 다음 이것으로 돌린다. */
    Twist then(Twist next) {
        double[] n = next.m, out = new double[9];
        for (int c = 0; c < 9; c += 3) for (int r = 0; r < 3; r++) out[c + r] = m[r] * n[c] + m[3 + r] * n[c + 1] + m[6 + r] * n[c + 2];
        return new Twist(out);
    }

    Vec3 of(Vec3 v) {
        return new Vec3(m[0] * v.x + m[3] * v.y + m[6] * v.z, m[1] * v.x + m[4] * v.y + m[7] * v.z, m[2] * v.x + m[5] * v.y + m[8] * v.z);
    }

    Vec3 at(double x, double y, double z) {
        return of(new Vec3(x, y, z));
    }
}
