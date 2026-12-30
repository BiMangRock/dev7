package levelzombies.client.mob;

/** 몸을 따라 달라지는 값. s는 목이나 꼬리의 시작이 0, 끝이 1이다. */
@FunctionalInterface
interface Curve {
    Curve ZERO = s -> 0;

    double at(double s);

    /** (자리, 값)을 차례로 곧게 잇는다. */
    static Curve of(double... points) {
        return s -> {
            int i = 0;
            while (i < points.length - 4 && s > points[i + 2]) i += 2;
            double part = Math.max(0, Math.min(1, (s - points[i]) / (points[i + 2] - points[i])));
            return points[i + 1] + (points[i + 3] - points[i + 1]) * part;
        };
    }

    /** 정한 초에 지나가는 자세. */
    record Key(double at, Curve pose) {
    }

    static Key key(double at, Curve pose) {
        return new Key(at, pose);
    }

    /** 시간표를 따라 부드럽게 바뀌는 자세 */
    static Curve timed(double now, Key... keys) {
        int i = 0;
        while (i < keys.length - 2 && now > keys[i + 1].at) i++;
        Key from = keys[i];
        Key to = keys[i + 1];
        double part = ramp(from.at, to.at, now);
        return s -> from.pose.at(s) + (to.pose.at(s) - from.pose.at(s)) * part;
    }

    /** (초, 값)을 차례로 부드럽게 잇는다. */
    static double value(double now, double... keys) {
        int i = 0;
        while (i < keys.length - 4 && now > keys[i + 2]) i += 2;
        return keys[i + 1] + (keys[i + 3] - keys[i + 1]) * ramp(keys[i], keys[i + 2], now);
    }

    static double ramp(double from, double to, double now) {
        double part = Math.max(0, Math.min(1, (now - from) / (to - from)));
        return part * part * (3 - 2 * part);
    }

    /** from에서 full까지 차올랐다가 fade부터 end까지 사라진다. */
    static double bump(double now, double from, double full, double fade, double end) {
        return ramp(from, full, now) * (1 - ramp(fade, end, now));
    }
}
