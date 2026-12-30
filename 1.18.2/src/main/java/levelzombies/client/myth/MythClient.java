package levelzombies.client.myth;

import levelzombies.LevelZombies;
import levelzombies.client.scroll.ScrollGlint;
import levelzombies.myth.MythItems;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 신화 아이템과 관련된 그리기를 게임에 등록한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MythClient {
    private MythClient() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MythItems.REVENANT.get(), RevenantRenderer::new);
        event.registerBlockEntityRenderer(MythItems.GODS_ANVIL_ENTITY.get(), context -> new AnvilRenderer());
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ScrollGlint::register);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new PlayerAura(renderer));
        }
    }
}
