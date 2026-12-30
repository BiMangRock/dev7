package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.Mix;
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
    /** 이보다 멀면(블록) 윤곽을 이루는 상자만 이만큼 그린다. */
    private static final double FAR = 32;
    private static final int FAR_BOXES = 200;
    /** 무너진 몸이 흩어져 사라지기 시작하는 때와 다 사라지는 때 (초). 더 작은 몸이 나올 때와 아주 끝날 때 */
    private static final float[] CRUMBLE = {0.5F, 1.25F};
    private static final float[] CRUMBLE_LAST = {1.1F, 2.3F};

    private static LordRenderer current;

    private final LordModel[] models = new LordModel[Form.values().length];

    LordRenderer(EntityRendererProvider.Context context) {
        super(context, new LordModel(context.getResourceManager(), Form.THREE), 0.9F);
        models[0] = model;
        for (int i = 1; i < models.length; i++) models[i] = new LordModel(context.getResourceManager(), Form.values()[i]);
        addLayer(new Bones(this));
        addLayer(new Eyes(this));
        addLayer(new Old(this));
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
        BoneModel.simplify(Detail.step(lord, Math.sqrt(entityRenderDispatcher.distanceToSqr(lord)), FAR) > 0 ? FAR_BOXES : BoneModel.EVERY);
        super.render(lord, yaw, partial, pose, buffers, light);
        BoneModel.simplify(BoneModel.EVERY);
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

    /** 아주 무너져 끝난 몸이 흩어지는 데 걸리는 시간 (초) */
    public static double lastsAfterEnd() {
        return CRUMBLE_LAST[1];
    }

    /** 끝난 뒤 k초가 지난 몸을 그린다. pose는 발밑이고 Y가 위, 앞이 -Z다. */
    public static void renderEnded(DeadLord lord, double k, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        turn(lord, pose, 1);
        float size = lord.size();
        pose.scale(-size, -size, size);
        pose.translate(0, -1.5, 0);
        crumble(lord, lord.form(), lord.mix(), 1, k, CRUMBLE_LAST, pose, buffers, light);
        pose.popPose();
    }

    private static void crumble(DeadLord lord, Form form, Mix mix, float partial, double k, float[] times, PoseStack pose, MultiBufferSource buffers, int light) {
        float part = (float) Wobble.ramp(times[0], times[1], k);
        if (part >= 1) return;
        LordModel model = current.models[form.ordinal()];
        model.collapse(lord, mix, partial, k);
        model.renderCrumbling(part, false, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(form.model))), light, OverlayTexture.NO_OVERLAY);
        model.renderCrumbling(part, true, pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(form.model + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** 폭풍 속에서 다시 붙는 동안 드러난 뼈 */
    private static final class Bones extends RenderLayer<DeadLord, LordModel> {
        private Bones(RenderLayerParent<DeadLord, LordModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DeadLord lord, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (getParentModel().bareness() <= 0) return;
            getParentModel().renderBones(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(lord.form().model + "_bone"))), light, OverlayTexture.NO_OVERLAY);
        }
    }

    /** 한 단계 작아질 때 무너져 내리는 옛 몸 */
    private static final class Old extends RenderLayer<DeadLord, LordModel> {
        private Old(RenderLayerParent<DeadLord, LordModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, DeadLord lord, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (lord.shrunkFrom() == null || lord.shrunkFrom() == lord.form()) return;
            crumble(lord, lord.shrunkFrom(), lord.shrunkMix(), partial, lord.sinceShrunk(partial) / 20, CRUMBLE, pose, buffers, light);
        }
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
