package levelzombies.client.mob;

import net.minecraft.world.phys.Vec3;

/** 뼈마다 저마다 다르게 떨리게 하는 계산. seed가 다르면 서로 다르게 움직인다. */
public final class Wobble {
    public static final double TAU = Math.PI * 2;

    private Wobble() {
    }

    public static double clamp(double x) {
        return Math.min(1, Math.max(0, x));
    }

    public static double mix(double a, double b, double k) {
        return a + (b - a) * k;
    }

    public static Vec3 mix(Vec3 a, Vec3 b, double k) {
        return a.add(b.subtract(a).scale(k));
    }

    public static double lin(double from, double to, double x) {
        return clamp((x - from) / (to - from));
    }

    public static double ramp(double from, double to, double x) {
        double k = lin(from, to, x);
        return k * k * (3 - 2 * k);
    }

    /** a에서 b까지 켜지고 c에서 d까지 꺼진다. */
    public static double bump(double a, double b, double c, double d, double x) {
        return ramp(a, b, x) * (1 - ramp(c, d, x));
    }

    /** 늘 같은 값이 나오는 0~1의 아무 수 */
    public static double dice(double a, double b) {
        double v = Math.sin(a * 127.1 + b * 311.7 + 17.3) * 43758.5453;
        return v - Math.floor(v);
    }

    public static double wrap(double x, double size) {
        return (x % size + size) % size;
    }

    /** 천천히 흐른다. -1에서 1까지 */
    public static double drift(double seed, double t) {
        double i = Math.floor(t), a = dice(i, seed) * 2 - 1, b = dice(i + 1, seed) * 2 - 1;
        return mix(a, b, ramp(0, 1, t - i));
    }

    /** snap초 만에 홱 움직이고 멈추기를 every초마다 되풀이한다. */
    public static double jerk(double seed, double t, double every, double snap) {
        double u = t / every + dice(seed, 3) * 9, i = Math.floor(u);
        return mix(dice(i - 1, seed) * 2 - 1, dice(i, seed) * 2 - 1, ramp(0, snap / every, u - i));
    }

    /** every초에 한 번쯤 length초 동안 켜졌다 꺼진다. */
    public static double fits(double seed, double t, double every, double length, double odds) {
        double u = t / every + dice(seed, 7) * 9, i = Math.floor(u), a = (u - i) * every;
        return dice(i, seed + 50) < odds && a < length ? Math.sin(a / length * Math.PI) : 0;
    }

    /** 넘쳤다가 흔들리며 1에 멈춘다. */
    public static double spring(double x) {
        return x <= 0 ? 0.001 : Math.max(0.001, 1 - Math.exp(-4.6 * x) * Math.cos(7 * x));
    }

    /** 도는 쪽이 q일 때의 자리. q가 0이면 앞(-Z)이다. */
    public static Vec3 around(double q, double far, double y) {
        return new Vec3(Math.sin(q) * far, y, -Math.cos(q) * far);
    }
}
