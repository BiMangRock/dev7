package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.fx.ShotTrails;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import levelzombies.net.ShotLook;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** 좀비가 던진 삼지창과 기마병의 화살 */
final class ShotRenderer extends EntityRenderer<AbstractArrow> {
    private final BoneModel model;
    private final ResourceLocation texture;
    private final RenderType glow;
    /** 창끝이 박힌 자리에 오도록 뒤로 물리는 길이 */
    private final double back;
    private final ShotLook usual;
    /** 한 틱에 도는 라디안 */
    private static final float SPIN = 0.7F;

    ShotRenderer(EntityRendererProvider.Context context, String name) {
        super(context);
        model = new BoneModel(context.getResourceManager(), name);
        texture = MobModels.texture(name);
        glow = RenderType.eyes(MobModels.texture(name + "_glow"));
        usual = name.equals("trident_projectile") ? ShotLook.WATER : name.equals("storm_trident_projectile") ? ShotLook.STORM : ShotLook.ARROW;
        back = name.endsWith("trident_projectile") ? 13 / 16.0 : 0;
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractArrow arrow) {
        return texture;
    }

    @Override
    public void render(AbstractArrow arrow, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        ShotLook look = ShotTrails.follow(arrow, usual);
        model.reset();
        if (model.has("idle") && arrow.distanceToSqr(arrow.xo, arrow.yo, arrow.zo) > 0.01) model.play("idle", (arrow.tickCount + partial) / 20, true, 1);
        pose.pushPose();
        // 모델의 앞(-Z)이 날아가는 쪽을 보게 한다.
        pose.mulPose(Vector3f.YP.rotationDegrees(180 + Mth.rotLerp(partial, arrow.yRotO, arrow.getYRot())));
        pose.mulPose(Vector3f.XP.rotationDegrees(Mth.lerp(partial, arrow.xRotO, arrow.getXRot())));
        if (!look.isTrident()) {
            // 날 때는 빙글 돌고, 박히면 떨린다.
            pose.mulPose(Vector3f.XP.rotation(ShotTrails.shiver(arrow)));
            pose.mulPose(Vector3f.ZP.rotation(ShotTrails.isFlying(arrow) ? (arrow.tickCount + partial) * SPIN : 0));
        }
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, back);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        model.render(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
        super.render(arrow, yaw, partial, pose, buffers, light);
    }
}
