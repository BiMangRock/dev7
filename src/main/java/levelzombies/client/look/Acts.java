package levelzombies.client.look;

import levelzombies.client.fx.EffectScreen;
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

        /** 지금 보여 줄 동작 안의 시각. 끝났으면 음수 */
        public double time(double length) {
            double age = EffectScreen.now() - start;
            if (ready > 0) return age > ready + WAIT ? -1 : Math.min(1, age / ready) * length * 0.999;
            return age + skip >= length ? -1 : age + skip;
        }
    }

    private static final Map<Integer, Act> ACTS = new HashMap<>();

    private Acts() {
    }

    public static void ready(int entity, String clip, double seconds) {
        ACTS.put(entity, new Act(clip + "_ready", EffectScreen.now(), 0, Math.max(0.05, seconds)));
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
