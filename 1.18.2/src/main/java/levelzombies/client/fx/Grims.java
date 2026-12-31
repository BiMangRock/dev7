package levelzombies.client.fx;

import levelzombies.client.ClientZombies;
import levelzombies.net.Grim;
import levelzombies.net.ZombieSync;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** 적응, 영역 전개, 복사, 사망 선고의 지금 상태. 서버가 바뀔 때만 알려 주므로 그 사이의 시간은 여기서 센다. */
public final class Grims {
    private static final double GROW = 0.35;

    private static final class Memory {
        private Grim grim = Grim.NONE;
        private double heard;
        /** 바뀌기 전의 맞은 횟수와 바뀐 시각 */
        private int before;
        private double changed = -9;
    }

    private static final Map<Integer, Memory> KNOWN = new HashMap<>();

    private Grims() {
    }

    public static void receive(ZombieSync info) {
        Grim grim = info.grim();
        if (grim.equals(Grim.NONE)) {
            KNOWN.remove(info.entityId());
            return;
        }
        Memory memory = KNOWN.computeIfAbsent(info.entityId(), id -> new Memory());
        double now = EffectScreen.now();
        if (memory.grim.hits() != grim.hits()) {
            memory.before = memory.grim.hits();
            memory.changed = now;
        }
        memory.grim = grim;
        memory.heard = now;
    }

    public static void forget(int entity) {
        KNOWN.remove(entity);
    }

    public static void clear() {
        KNOWN.clear();
    }

    public static Grim of(int entity) {
        Memory memory = KNOWN.get(entity);
        return memory == null ? Grim.NONE : memory.grim;
    }

    /** 이만큼 남았다고 들었던 것이 지금은 몇 초 남았는가 */
    private static double left(int entity, int ticks) {
        Memory memory = KNOWN.get(entity);
        return memory == null ? 0 : Math.max(0, ticks / 20.0 - (EffectScreen.now() - memory.heard));
    }

    /** 사망 선고가 남은 초. 내리지 않았으면 0 */
    public static double doom(int entity) {
        return left(entity, of(entity).doomTicks());
    }

    /** 돔이 열려 있을 남은 초 */
    static double dome(int entity) {
        return left(entity, of(entity).domeTicks());
    }

    static double domeAge(int entity) {
        Memory memory = KNOWN.get(entity);
        return memory == null ? 0 : memory.grim.age() / 20.0 + EffectScreen.now() - memory.heard;
    }

    static double copy(int entity) {
        return left(entity, of(entity).copyTicks());
    }

    /** 돋아 있는 판의 수. 하나씩 자라는 중이면 소수다. */
    public static double plates(int entity, int lv) {
        Memory memory = KNOWN.get(entity);
        if (memory == null) return 0;
        double k = Math.min(1, (EffectScreen.now() - memory.changed) / GROW);
        // 깨질 때는 한꺼번에 사라지고, 굳을 때는 자란다.
        int from = memory.before < memory.grim.hits() ? memory.before : 0;
        return Math.min(2.0 * lv, 2 * (from + (memory.grim.hits() - from) * k));
    }

    public static boolean isMarked(Entity player) {
        for (Map.Entry<Integer, Memory> one : KNOWN.entrySet()) if (one.getValue().grim.marked() == player.getId() && doom(one.getKey()) > 0) return true;
        return false;
    }

    /** 이 사람에게 선고를 내린 좀비. 없으면 -1 */
    static int doomer(int player) {
        for (Map.Entry<Integer, Memory> one : KNOWN.entrySet()) if (one.getValue().grim.marked() == player && doom(one.getKey()) > 0) return one.getKey();
        return -1;
    }

    static Iterable<Integer> all() {
        return KNOWN.keySet();
    }

    static int level(int entity, levelzombies.ability.Ability ability) {
        Entity zombie = net.minecraft.client.Minecraft.getInstance().level.getEntity(entity);
        ZombieSync info = zombie == null ? null : ClientZombies.get(zombie);
        return info == null ? 1 : Math.max(1, info.abilities().getOrDefault(ability, 1));
    }
}
