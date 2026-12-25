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
    private record Task(int tick, Runnable work) {
    }

    private static List<Task> tasks = new ArrayList<>();
    private static int now;

    private TickEndQueue() {
    }

    public static void add(Runnable work) {
        add(0, work);
    }

    /** delay틱 뒤에 한다. 서버가 꺼지면 잊어버리므로 짧은 일에만 쓴다. */
    public static void add(int delay, Runnable work) {
        tasks.add(new Task(now + delay, work));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Task> all = tasks;
        // 일을 하는 도중에 새로 추가되는 것은 다음 틱에 본다.
        tasks = new ArrayList<>();
        for (Task task : all) {
            if (task.tick <= now) task.work.run();
            else tasks.add(task);
        }
        now++;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        tasks.clear();
    }
}
