package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.LevelZombies;
import levelzombies.ability.GhostHorse;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
    private static final ResourceLocation RIDER = MobModels.texture("horseman");

    /** 지금 그리는 말이 드러난 정도 */
    private static float shown;

    private GhostHorseRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0);
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, GhostHorse horse, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
                getParentModel().renderRider(pose, buffers.getBuffer(RenderType.entityTranslucent(RIDER)));
            }
        });
    }

    /** 넋들이 모여 모양을 이루는 동안 차츰 또렷해진다. */
    @Override
    public void render(GhostHorse horse, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        shown = Math.min(1, Math.max(0, (horse.tickCount + partial - 4) / 12));
        if (shown <= 0) return;
        try {
            super.render(horse, yaw, partial, pose, buffers, light);
        } finally {
            BoneModel.simplify(BoneModel.EVERY);
        }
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
        /** 도안에서 말이 앞발을 들었다가 달리기 시작하는 시각(초) */
        private static final float RUNS_AT = 1.5F;
        private static final float SEAT = 10 / 16F;
        private static final int SIMPLE = 90;

        private final BoneModel rider;

        private Model(ResourceManager resources) {
            super(resources, "skeleton_horse");
            rider = new BoneModel(resources, "horseman");
        }

        /** 앞발을 들고 있다가 달린다. */
        @Override
        protected void animate(GhostHorse horse, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float time = Math.max(0, RUNS_AT + (age - GhostHorse.WARNING_TICKS) / 20);
            rider.reset();
            for (BoneModel one : new BoneModel[]{bones, rider}) {
                one.play("idle", time, true, 1);
                one.play("cavalry", time, false, 1);
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            BoneModel.simplify(SIMPLE);
            super.renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, overlay, 0.45F, 0.95F, 1, shown * 0.55F);
        }

        /** 말의 지금 자세에 맞춰 기수를 태운다. */
        private void renderRider(PoseStack pose, VertexConsumer buffer) {
            pose.pushPose();
            bones.follow("saddle", pose);
            pose.translate(0, -SEAT, 0);
            rider.render(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.45F, 0.95F, 1, shown * 0.55F);
            pose.popPose();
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
