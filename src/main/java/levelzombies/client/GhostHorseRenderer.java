package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.ability.GhostHorse;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 그림 자체가 반투명하다. 어두운 곳에서도 스스로 빛난다. */
public class GhostHorseRenderer extends MobRenderer<GhostHorse, HorseModel<GhostHorse>> {
    private static final ResourceLocation TEXTURE = LevelZombies.id("textures/entity/ghost_horse.png");

    private GhostHorseRenderer(EntityRendererProvider.Context context) {
        super(context, new HorseModel<>(context.bakeLayer(ModelLayers.SKELETON_HORSE)), 0);
    }

    @Override
    public ResourceLocation getTextureLocation(GhostHorse horse) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(GhostHorse horse, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(TEXTURE);
    }

    @Override
    protected int getBlockLightLevel(GhostHorse horse, BlockPos pos) {
        return 15;
    }

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void onRegister(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(GhostHorse.TYPE.get(), GhostHorseRenderer::new);
        }
    }
}
