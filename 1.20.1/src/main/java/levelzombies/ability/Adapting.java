package levelzombies.ability;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** [적응] 한 마리가 기억하는 무기들. 저장하지 않는다. */
public final class Adapting {
    /** 이만큼 맞으면 다 굳는다. */
    public static final int FULL = 5;

    /** 무기마다 맞은 횟수. 오래전에 맞은 것부터 */
    private final Map<WeaponKind, Integer> hits = new LinkedHashMap<>();
    @Nullable
    private WeaponKind last;

    /** 그 무기의 다음 피해가 줄어드는 비율 */
    float reduction(WeaponKind kind, int lv) {
        return (float) (Ability.at(lv, 0.4, 0.5, 0.6, 0.7, 0.8) * Math.min(1, hits.getOrDefault(kind, 0) / (FULL - 1.0)));
    }

    /** 한 대 맞았다. 모르는 무기라서 굳은 판이 깨졌으면 true */
    boolean learn(WeaponKind kind, int lv) {
        boolean broken = !hits.containsKey(kind) && count() > 0;
        int count = Math.min(FULL, hits.getOrDefault(kind, 0) + 1);
        hits.remove(kind);
        for (Iterator<WeaponKind> old = hits.keySet().iterator(); hits.size() >= memory(lv); ) {
            old.next();
            old.remove();
        }
        hits.put(kind, count);
        last = kind;
        return broken;
    }

    static int memory(int lv) {
        return (int) Ability.at(lv, 1, 2, 2, 3, 3);
    }

    /** 마지막에 맞은 무기로 맞은 횟수. 몸에 굳은 판의 수를 정한다. */
    public int count() {
        return last == null ? 0 : hits.getOrDefault(last, 0);
    }

    /** 기억하는 무기마다 한 자리씩 */
    public int remembered() {
        int bits = 0;
        for (WeaponKind kind : hits.keySet()) bits |= 1 << kind.ordinal();
        return bits;
    }
}
