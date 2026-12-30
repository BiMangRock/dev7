package levelzombies.client;

import levelzombies.client.fx.EffectScreen;

import java.util.HashMap;
import java.util.Map;

/** 체력바가 줄어드는 모습. 맞으면 번쩍이고, 잃은 만큼이 하얗게 남았다가 뒤따라 줄어든다. */
final class Gauge {
    private static final double FLASH = 0.12;
    private static final double HOLD = 0.4;
    /** 1초에 따라 줄어드는 비율 */
    private static final double SPEED = 0.9;
    private static final Map<Integer, Gauge> ALL = new HashMap<>();

    private double health;
    private double trail;
    private double hitAt = -1;
    private double seenAt;

    private Gauge(double health) {
        this.health = health;
        trail = health;
        seenAt = EffectScreen.now();
    }

    /** ratio는 지금 체력의 비율 */
    static Gauge of(int entity, double ratio) {
        Gauge gauge = ALL.computeIfAbsent(entity, id -> new Gauge(ratio));
        gauge.follow(ratio);
        return gauge;
    }

    private void follow(double ratio) {
        double now = EffectScreen.now();
        if (ratio < health - 1e-4) hitAt = now;
        health = ratio;
        if (now - hitAt > HOLD) trail -= Math.max(0, now - seenAt) * SPEED;
        trail = Math.max(trail, health);
        seenAt = now;
    }

    double trail() {
        return trail;
    }

    boolean flashes() {
        return hitAt >= 0 && EffectScreen.now() - hitAt < FLASH;
    }

    static void forget(int entity) {
        ALL.remove(entity);
    }

    static void clear() {
        ALL.clear();
    }
}
