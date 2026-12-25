package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.LevelZombies;
import levelzombies.ability.GhostHorse;
import levelzombies.client.mob.MobModels;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 기마병의 말과 같은 모양이고 푸르게 비친다. 어두운 곳에서도 스스로 빛난다. */
public class GhostHorseRenderer extends MobRenderer<GhostHorse, GhostHorseRenderer.Model> {
    private static final ResourceLocation TEXTURE = MobModels.texture("skeleton_horse");

    private GhostHorseRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0);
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

    static final class Model extends MobModels.Animated<GhostHorse> {
        private Model(ResourceManager resources) {
            super(resources, "skeleton_horse");
        }

        /** 앞발을 들고 있다가 달린다. */
        @Override
        protected void animate(GhostHorse horse, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float run = (age - GhostHorse.WARNING_TICKS) / 20;
            if (run < 0) {
                bones.play("charge_ready", (1 + run * 20 / GhostHorse.WARNING_TICKS) * bones.length("charge_ready"), false, 1);
            } else {
                bones.play("walk", run * 1.3F, true, 1);
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            super.renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, overlay, 0.45F, 0.95F, 1, 0.5F);
        }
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
