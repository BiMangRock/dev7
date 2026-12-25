package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** 망자의 군주의 네 모습 */
public final class LordRenderer extends MobRenderer<DeadLord, LordModel> {
    /** 왕좌에 앉은 몸의 발이 쉬는 자세에서 놓이는 자리 */
    private static final double SEAT = 18.5 / 16;
    private static final double SEAT_BACK = 1 / 16.0;
    private static final float GHOST_ALPHA = 0.13F;

    private static LordRenderer current;

    private final LordModel[] models = new LordModel[Form.values().length];

    LordRenderer(EntityRendererProvider.Context context) {
        super(context, new LordModel(context.getResourceManager(), Form.THREE), 0.9F);
        models[0] = model;
        for (int i = 1; i < models.length; i++) models[i] = new LordModel(context.getResourceManager(), Form.values()[i]);
        addLayer(new Eyes(this));
        current = this;
    }

    @Override
    public ResourceLocation getTextureLocation(DeadLord lord) {
        return MobModels.texture(lord.form().model);
    }

    @Override
    public void render(DeadLord lord, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (lord.isScattered()) return;
        model = models[lord.form().ordinal()];
        super.render(lord, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void setupRotations(DeadLord lord, PoseStack pose, float age, float yaw, float partial) {
        super.setupRotations(lord, pose, age, yaw, partial);
        turn(lord, pose, partial);
    }

    /** 천장이나 벽에 붙은 만큼 돌린다. pose는 Y가 위이고 앞이 -Z다. */
    private static void turn(DeadLord lord, PoseStack pose, float partial) {
        float flip = lord.flip(partial), climb = lord.climb(partial);
        if (flip > 0) {
            double height = lord.isHanging() ? lord.hitBox().getYsize() : DeadLord.HANG_DEPTH;
            pose.translate(0, height * flip, 0);
            pose.mulPose(Vector3f.ZP.rotationDegrees(180 * flip));
        }
        if (climb > 0) {
            pose.translate(0, climb * 0.8, -climb * 0.45);
            pose.mulPose(Vector3f.XP.rotationDegrees(90 * climb));
        }
    }

    @Override
    protected void scale(DeadLord lord, PoseStack pose, float partial) {
        float size = lord.size();
        if (lord.rage() > 0) size *= 1 + 0.012F * lord.rage() * Mth.sin((lord.tickCount + partial) * (0.4F + 0.25F * lord.rage()));
        pose.scale(size, size, size);
        shadowRadius = 0.9F + 0.3F * lord.form().ordinal();
    }

    /** 탄 몸을 지금 왕좌가 있는 자리로 옮긴다. pose는 탄 몸의 발밑이고 Y가 아래다. */
    public static void sit(DeadLord lord, LivingEntity rider, float partial, PoseStack pose) {
        LordModel model = current.models[lord.form().ordinal()];
        model.prepareMobModel(lord, 0, 0, partial);
        model.pose(lord, partial);
        pose.translate(0, Mth.lerp(partial, rider.yOld, rider.getY()) - Mth.lerp(partial, lord.yOld, lord.getY()), -SEAT_BACK);
        pose.scale(-1, -1, 1);
        turn(lord, pose, partial);
        float size = lord.size();
        pose.scale(-size, -size, size);
        pose.translate(0, -1.5, 0);
        model.bones.follow("seat", pose);
        pose.translate(0, 1.5 - SEAT, SEAT_BACK);
    }

    /** 빛나는 눈과 영혼 실, 그리고 [투명]의 희미한 몸 */
    private static final class Eyes extends RenderLayer<DeadLord, LordModel> {
        private Eyes(RenderLayerParent<DeadLord, LordModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DeadLord lord, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            LordModel model = getParentModel();
            ResourceLocation glow = MobModels.texture(lord.form().model + "_glow");
            model.render(LordModel.Pass.ALL, pose, buffers.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            if (!model.isGhost()) return;
            model.render(LordModel.Pass.BODY, pose, buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(lord))), light, getOverlayCoords(lord, 0),
                    1, 1, 1, GHOST_ALPHA);
        }
    }
}
