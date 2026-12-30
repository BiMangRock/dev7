package levelzombies.client.look;

import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** 몹마다 지금 보여 주는 스킬 동작 */
public final class Acts {
    /**
     * @param clip  동작 이름
     * @param start 시작한 시각
     * @param skip  동작의 앞부분에서 건너뛰는 시간. 준비하는 동안에는 발동하는 순간의 시각이다. 음수면 준비만 따로 있는 동작이다.
     * @param ready 0보다 크면 이 시간 동안 발동하는 순간까지 늘이거나 줄여서 보여 준다.
     * @param fresh 준비 없이 바로 시작했는가
     * @param end   끊긴 시각. 끊기지 않았으면 무한대
     */
    public record Act(String clip, double start, double skip, double ready, boolean fresh, double end) {
        /** 준비가 끝났는데 발동 소식이 늦을 때 기다리는 시간 */
        private static final double WAIT = 0.3;
        private static final double BLEND = 0.15;

        /** 지금 보여 줄 동작 안의 시각. 끝났으면 음수 */
        public double time(double length) {
            double now = Math.min(EffectScreen.now(), end), age = now - start;
            if (EffectScreen.now() > end + BLEND) return -1;
            if (ready > 0) return age > ready + WAIT ? -1 : Math.min(1, age / ready) * (skip < 0 ? length * 0.999 : skip);
            return age + skip >= length ? -1 : age + skip;
        }

        /** 동작이 몸을 차지하는 정도. 준비 자세는 천천히 잡고 천천히 풀며, 준비에서 발동으로는 바로 이어진다. */
        private double weight(double length) {
            double age = EffectScreen.now() - start, into = ready > 0 || fresh ? age / BLEND : 1;
            double out = ready > 0 ? skip < 0 ? 1 : (ready + WAIT - age) / BLEND : (length - skip - age) / BLEND;
            return Math.max(0, Math.min(1, Math.min(Math.min(into, out), (end + BLEND - EffectScreen.now()) / BLEND)));
        }

        /** 지금 자세 위에 동작을 덮는다. 끝났거나 이 모델에 없는 동작이면 false */
        public boolean show(BoneModel bones) {
            return show(bones, clip) > 0;
        }

        /** 이름이 name인 동작으로 덮고, 몸을 차지한 정도를 돌려준다. */
        float show(BoneModel bones, String name) {
            if (!bones.has(name)) return 0;
            float length = bones.length(name);
            double time = time(length);
            if (time < 0) return 0;
            float weight = (float) weight(length);
            float[] before = weight < 1 ? bones.save(null) : null;
            bones.play(name, (float) time, false, 1);
            if (before != null) bones.pullBack(before, 1 - weight);
            return weight;
        }
    }

    private static final Map<Integer, Act> ACTS = new HashMap<>();

    private Acts() {
    }

    /** seconds 동안 준비한다. impact는 동작에서 발동하는 순간의 시각이다. */
    public static void ready(int entity, String clip, double impact, double seconds) {
        ACTS.put(entity, new Act(clip, EffectScreen.now(), impact, Math.max(0.05, seconds), false, Double.POSITIVE_INFINITY));
    }

    /** 특수 좀비가 아닌 좀비도 함께 쓰는 스킬의 자세. 하고 있던 동작이 있으면 그대로 둔다. */
    public static void pose(int entity, String clip, double seconds) {
        Act now = ACTS.get(entity);
        if (now == null || EffectScreen.now() - now.start > now.ready + 1) ready(entity, clip + "_ready", -1, seconds);
    }

    /** 같은 동작을 준비하고 있었으면 그대로 이어 간다. */
    public static void play(int entity, String clip, double skip) {
        Act now = ACTS.get(entity);
        boolean follows = now != null && now.clip.equals(clip) && now.ready > 0 && now.end > EffectScreen.now() && EffectScreen.now() - now.start < now.ready + Act.WAIT;
        ACTS.put(entity, new Act(clip, EffectScreen.now(), skip, 0, !follows, Double.POSITIVE_INFINITY));
    }

    /** 다른 동작을 하고 있지 않을 때만 */
    public static void playIfFree(int entity, String clip, double seconds) {
        Act now = ACTS.get(entity);
        if (now == null || now.end < EffectScreen.now() || EffectScreen.now() - now.start > (now.ready > 0 ? now.ready + Act.WAIT : seconds)) play(entity, clip, 0);
    }

    /** 하던 동작을 멈추고 자세를 푼다. */
    public static void stop(int entity) {
        ACTS.computeIfPresent(entity, (id, act) -> new Act(act.clip, act.start, act.skip, act.ready, act.fresh, Math.min(act.end, EffectScreen.now())));
    }

    static void forget(int entity) {
        ACTS.remove(entity);
    }

    /** 지금 이 동작을 하고 있는가 */
    public static boolean is(int entity, String clip) {
        Act now = ACTS.get(entity);
        return now != null && now.clip.equals(clip) && now.end > EffectScreen.now();
    }

    @Nullable
    public static Act get(Entity entity) {
        return ACTS.get(entity.getId());
    }

    public static void clear() {
        ACTS.clear();
    }
}
