package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.ability.BodySize;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 커진 몸을 발을 기준으로 확대해서 그린다. 갑옷과 무기도 함께 커진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class BodyScale {
    private BodyScale() {
    }

    // 다른 모드가 그리기를 취소한 뒤에는 불리지 않도록 가장 마지막에 키운다.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        Lift.before(event.getEntity(), event.getPoseStack());
        float scale = BodySize.scale(event.getEntity());
        if (scale != 1) event.getPoseStack().scale(scale, scale, scale);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        float scale = BodySize.scale(event.getEntity());
        if (scale != 1) event.getPoseStack().scale(1 / scale, 1 / scale, 1 / scale);
        Lift.after(event.getPoseStack());
    }
}
