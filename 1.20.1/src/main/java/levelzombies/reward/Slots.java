package levelzombies.reward;

import levelzombies.net.Network;
import levelzombies.net.Vision;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 키로 쓰는 스킬을 다시 쓸 수 있는 때. 짧으므로 저장하지 않는다. */
public final class Slots {
    public enum Slot {
        /** 날개 */
        GUST, SLAM,
        /** 변신 */
        BEAT, RAIN, FLOOR
    }

    private static final Map<Player, Slots> ALL = new WeakHashMap<>();

    private final long[] ready = new long[Slot.values().length];

    private Slots() {
    }

    static Slots of(ServerPlayer player) {
        return ALL.computeIfAbsent(player, key -> new Slots());
    }

    /** 쓸 수 있으면 쓴 것으로 하고 본인의 화면에 알린다. */
    boolean use(ServerPlayer player, Slot slot, int ticks) {
        long now = player.level().getGameTime();
        if (now < ready[slot.ordinal()]) return false;
        ready[slot.ordinal()] = now + ticks;
        Network.vision(player, new Vision(Vision.Kind.REST, -1, player.getId(), player.position(), slot.ordinal(), List.of(new Vec3(ticks, 0, 0))));
        return true;
    }
}
