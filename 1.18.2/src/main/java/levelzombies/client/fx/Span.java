package levelzombies.client.fx;

/**
 * 바닥 도안이 지나고 있는 시각 (초).
 *
 * @param age     나타난 뒤
 * @param left    사라지기까지
 * @param spin    나타난 뒤로 돈 각도 (라디안)
 * @param instant 커지는 모습 없이 바로 나타나는가
 */
record Span(double age, double left, double spin, boolean instant) {
    /** 짧은 장면은 그만큼 빨리 세운다. */
    private static final double FULL = 2.4;

    double life() {
        return age + left;
    }

    /** delay초 뒤부터 seconds초 동안 솟는다. */
    double up(double delay, double seconds) {
        if (instant) return Solid.spring(age / 0.12);
        double pace = Math.min(1, life() / FULL);
        return Solid.spring(Solid.lin(delay * pace, (delay + seconds) * pace, age));
    }

    /** 끝나기 seconds초 앞서부터 꺼진다. */
    double gone(double seconds) {
        return Solid.smooth(0, Math.min(seconds, life() * 0.25), left);
    }

    double show(double delay, double seconds) {
        return up(delay, seconds) * gone(0.6);
    }

    /** 맞을 때까지 차오른 정도 */
    double fill() {
        return Solid.lin(0, Math.max(0.05, life() - 0.12), age);
    }
}
