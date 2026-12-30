package levelzombies.client.mob;

import levelzombies.LevelZombies;
import levelzombies.client.Quality;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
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

    /** 한 화면에 이만큼까지는 정한 거리대로 그린다. 더 많으면 많을수록 가까이서부터 간단해진다. */
    private static final double CROWD = 14;
    private static final double CROWDED = 0.45;
    private static int seen;
    private static double crowd = 1;

    /** 한 화면에 많이 모이는 몹에 쓰는 step */
    public static int crowdStep(Entity entity, double distance, double... away) {
        seen++;
        return step(entity, distance / crowd, away);
    }

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        // 수가 갑자기 바뀌어도 모습이 한꺼번에 바뀌지 않게 천천히 따라간다.
        crowd += (Mth.clamp(CROWD / Math.max(1, seen), CROWDED, 1) - crowd) * 0.1;
        seen = 0;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) STEPS.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) STEPS.clear();
    }
}
