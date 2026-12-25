package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.mob.Medusa;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

class MedusaRenderer extends MobRenderer<Medusa, MobModels.MedusaModel> {
    private static final RenderType CONE = RenderType.entityTranslucent(LevelZombies.id("textures/effect/cone_gaze.png"));
    private static final RenderType CIRCLE = RenderType.entityTranslucent(LevelZombies.id("textures/effect/circle_gaze.png"));
    private static final RenderType WAVE = RenderType.entityTranslucent(LevelZombies.id("textures/effect/gaze_wave.png"));
    /** 눈빛 고리 사이의 거리 */
    private static final float WAVE_STEP = 0.7F;

    MedusaRenderer(EntityRendererProvider.Context context) {
        super(context, new MobModels.MedusaModel(context.getResourceManager()), 0.6F);
        addLayer(new MobModels.Glow<>(this, "medusa_glow"));
    }

    @Override
    public ResourceLocation getTextureLocation(Medusa medusa) {
        return MobModels.texture("medusa");
    }

    @Override
    public void render(Medusa medusa, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(medusa, yaw, partial, pose, buffers, light);
        gaze(medusa, partial, pose, buffers, 1.75F);
    }

    /** 바닥의 부채꼴과 눈에서 나오는 빛. 하드가 눈을 감고 속일 때도 바닥은 똑같이 빛난다. */
    static void gaze(Medusa medusa, float partial, PoseStack pose, MultiBufferSource buffers, float eyes) {
        Medusa.Action action = medusa.action();
        if (action != Medusa.Action.GAZE && action != Medusa.Action.GAZE_READY && action != Medusa.Action.SHUT) return;
        float age = medusa.tickCount - medusa.actionStart() + partial;
        boolean firing = action == Medusa.Action.GAZE;
        float alpha = firing ? Mth.clamp((46 - age) / 4, 0, 1) : Mth.clamp(age / 8, 0, 1) * (0.55F + 0.25F * Mth.sin(age * 0.7F));
        if (alpha <= 0) return;

        pose.pushPose();
        // 앞쪽이 -Z가 되게 돌린다.
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, medusa.yBodyRotO, medusa.yBodyRot)));
        floor(pose, buffers.getBuffer(CIRCLE), -1.5F, -1.5F, 1.5F, 1.5F, 0.03F, alpha);
        float range = (float) Medusa.GAZE_RANGE;
        // 부채꼴 그림은 꼭짓점이 아래 가운데에 있다.
        floor(pose, buffers.getBuffer(CONE), -range * 0.62F, -range, range * 0.62F, 0, 0.05F, alpha);
        if (firing) waves(pose, buffers.getBuffer(WAVE), age, range, eyes, alpha);
        pose.popPose();
    }

    private static void floor(PoseStack pose, VertexConsumer buffer, float x0, float z0, float x1, float z1, float y, float alpha) {
        vertex(pose, buffer, x0, y, z0, 0, 0, alpha);
        vertex(pose, buffer, x0, y, z1, 0, 1, alpha);
        vertex(pose, buffer, x1, y, z1, 1, 1, alpha);
        vertex(pose, buffer, x1, y, z0, 1, 0, alpha);
    }

    /** 눈에서 앞으로 퍼져 나가는 빛 */
    private static void waves(PoseStack pose, VertexConsumer buffer, float age, float range, float eyes, float alpha) {
        for (float at = 0.6F + age * 0.35F % WAVE_STEP; at < range; at += WAVE_STEP) {
            float half = 0.25F + at * 0.1F;
            float y = eyes - at * 0.03F;
            float fade = alpha * (1 - at / range);
            vertex(pose, buffer, -half, y + 0.1F, -at, 0, 0, fade);
            vertex(pose, buffer, -half, y - 0.1F, -at, 0, 1, fade);
            vertex(pose, buffer, half, y - 0.1F, -at, 1, 1, fade);
            vertex(pose, buffer, half, y + 0.1F, -at, 1, 0, fade);
        }
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z, float u, float v, float alpha) {
        PoseStack.Pose last = pose.last();
        buffer.vertex(last.pose(), x, y, z).color(1, 1, 1, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(last.normal(), 0, 1, 0).endVertex();
    }
}
