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
     * @param skip  동작의 앞부분에서 건너뛰는 시간
     * @param ready 0보다 크면 이 시간에 맞춰 늘이거나 줄이고, 끝난 뒤 잠깐 멈춰 있는다.
     */
    public record Act(String clip, double start, double skip, double ready) {
        /** 준비가 끝났는데 발동 소식이 늦을 때 기다리는 시간 */
        private static final double WAIT = 0.3;
        private static final double BLEND = 0.15;

        /** 지금 보여 줄 동작 안의 시각. 끝났으면 음수 */
        public double time(double length) {
            double age = EffectScreen.now() - start;
            if (ready > 0) return age > ready + WAIT ? -1 : Math.min(1, age / ready) * length * 0.999;
            return age + skip >= length ? -1 : age + skip;
        }

        /** 지금 자세 위에 동작을 덮는다. 끝났거나 이 모델에 없는 동작이면 false */
        public boolean show(BoneModel bones) {
            if (!bones.has(clip)) return false;
            float length = bones.length(clip);
            double time = time(length);
            if (time < 0) return false;
            // 준비 자세는 천천히 잡고, 발동한 뒤에는 천천히 푼다. 준비에서 발동으로는 바로 이어진다.
            double weight = ready > 0 ? (EffectScreen.now() - start) / BLEND : (length - time) / BLEND;
            bones.play(clip, (float) time, false, (float) Math.min(1, weight));
            return true;
        }
    }

    private static final Map<Integer, Act> ACTS = new HashMap<>();

    private Acts() {
    }

    public static void ready(int entity, String clip, double seconds) {
        ACTS.put(entity, new Act(clip + "_ready", EffectScreen.now(), 0, Math.max(0.05, seconds)));
    }

    /** 특수 좀비가 아닌 좀비도 함께 쓰는 스킬의 자세. 하고 있던 동작이 있으면 그대로 둔다. */
    public static void pose(int entity, String clip, double seconds) {
        Act now = ACTS.get(entity);
        if (now == null || EffectScreen.now() - now.start > now.ready + 1) ready(entity, clip, seconds);
    }

    public static void play(int entity, String clip, double skip) {
        ACTS.put(entity, new Act(clip, EffectScreen.now(), skip, 0));
    }

    public static void stop(int entity) {
        ACTS.remove(entity);
    }

    @Nullable
    public static Act get(Entity entity) {
        return ACTS.get(entity.getId());
    }

    public static void clear() {
        ACTS.clear();
    }
}
