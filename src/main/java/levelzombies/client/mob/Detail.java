package levelzombies.client.mob;

import levelzombies.LevelZombies;
import levelzombies.client.Quality;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** 멀리 있는 몹을 몇 단계로 간단히 그릴지 정한다. 맞는 범위는 모습과 상관없이 같다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class Detail {
    /** 다시 자세해지려면 이만큼 더 가까워져야 한다. 경계에서 모습이 깜빡이지 않는다. */
    private static final double BACK = 2;
    private static final Map<Integer, Integer> STEPS = new HashMap<>();

    private Detail() {
    }

    /** 0이면 자세히, 1부터는 갈수록 간단히. away는 단계마다 간단해지는 거리(블록)다. */
    public static int step(Entity entity, double distance, double... away) {
        int before = STEPS.getOrDefault(entity.getId(), 0), step = 0;
        double reach = Quality.get().reach;
        while (step < away.length && distance > away[step] * reach - (step < before ? BACK : 0)) step++;
        if (step != before) STEPS.put(entity.getId(), step);
        return step;
    }

    @SubscribeEvent
    public static void onUnload(WorldEvent.Unload event) {
        if (event.getWorld().isClientSide()) STEPS.clear();
    }
}
