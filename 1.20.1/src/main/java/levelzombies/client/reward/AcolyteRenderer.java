package levelzombies.client.reward;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.reward.Acolyte;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** [여섯 촛불]이 부른 신도. 보스 싸움의 신도와 같은 모델이다. */
final class AcolyteRenderer extends EntityRenderer<Acolyte> {
    /** 빛에서 나타나는 시간(틱) */
    private static final float APPEAR = 10;
    private static final float ACT = 24;
    /** 신도의 모델은 두 배로 촘촘하다. */
    private static final float SIZE = 0.5F;

    AcolyteRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(Acolyte entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Acolyte entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        String name = "dawn_" + entity.kind().id();
        float age = entity.tickCount + partial, size = SIZE * (0.2F + 0.8F * Math.min(1, age / APPEAR));
        BoneModel model = Models.get(name);
        model.reset();
        model.play("idle", age / 20 + entity.getId() % 7 * 0.37F, true, 1);
        float walk = Mth.lerp(partial, entity.walkAnimation.speed(0), entity.walkAnimation.speed());
        model.play("walk", (entity.walkAnimation.position() - entity.walkAnimation.speed() * (1 - partial)) * 0.09F, true, Math.min(1, walk));
        float acted = age - entity.actedAt();
        if (acted >= 0 && acted < ACT) model.play("act", acted / 20, false, Mth.sin(acted / ACT * Mth.PI));
        BoneModel.Bone head = model.bone("head");
        head.rotation[0] -= entity.getViewXRot(partial) * 0.7F;
        head.rotation[1] -= Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)) * 0.7F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)));
        pose.scale(size, size, size);
        Models.render(name, pose, buffers, light);
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }
}
