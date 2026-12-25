package levelzombies.growth;

import levelzombies.LevelZombies;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** 이번 틱의 계산이 모두 끝난 뒤에 할 일. 서버 스레드에서만 쓴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class TickEndQueue {
    private static List<Runnable> tasks = new ArrayList<>();

    private TickEndQueue() {
    }

    public static void add(Runnable task) {
        tasks.add(task);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || tasks.isEmpty()) return;
        List<Runnable> now = tasks;
        tasks = new ArrayList<>();
        now.forEach(Runnable::run);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        tasks.clear();
    }
}
