package levelzombies.reward;

import levelzombies.LevelZombies;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 지금 벌어지고 있는 유물의 일들. 서버 스레드에서만 쓴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
final class Deeds {
    private static final List<Deed> ALL = new ArrayList<>();

    private Deeds() {
    }

    static void add(Deed deed) {
        ALL.add(deed);
    }

    /** 첫 무리는 바로, 나머지는 다음 틱부터 */
    static void sweep(ServerPlayer player, List<LivingEntity> foes, Consumer<LivingEntity> act) {
        Deed.Sweep sweep = new Deed.Sweep(player, foes, act);
        if (sweep.tick()) add(sweep);
    }

    @Nullable
    static <T extends Deed> T of(@Nullable Player player, Class<T> type) {
        for (Deed deed : ALL) if (deed.player == player && type.isInstance(deed)) return type.cast(deed);
        return null;
    }

    static void drop(Predicate<Deed> which) {
        List<Deed> gone = ALL.stream().filter(which).toList();
        ALL.removeAll(gone);
        gone.forEach(Deed::end);
    }

    private static boolean isCut(Deed deed) {
        return deed.isBound() && (!deed.player.isAlive() || deed.player.isRemoved() || deed.player.level() != deed.level || deed.player.isSpectator());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ALL.isEmpty()) return;
        // 일을 하는 도중에 새로 생긴 것은 다음 틱부터 흐른다.
        for (Deed deed : List.copyOf(ALL)) {
            if (!ALL.contains(deed)) continue;
            deed.age++;
            if (!isCut(deed) && deed.tick()) continue;
            if (ALL.remove(deed)) deed.end();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }
}
