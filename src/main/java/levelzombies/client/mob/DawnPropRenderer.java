package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.dawn.DawnScreen;
import levelzombies.dawn.DawnProp;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** 바닥에서 솟는 프리즘 기둥. 쫓아오는 빛은 DawnScreen이 그린다. */
final class DawnPropRenderer extends EntityRenderer<DawnProp> {
    private static final ResourceLocation TEXTURE = MobModels.texture("dawn_prism");
    private static final double DEPTH = 3.5;

    DawnPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(DawnProp prop) {
        return TEXTURE;
    }

    @Override
    public void render(DawnProp prop, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (prop.type() != DawnProp.Type.PRISM) return;
        BoneModel bones = Models.get("dawn_prism");
        bones.reset();
        bones.play("idle", (prop.tickCount + partial) / 20, true, 1);
        pose.pushPose();
        pose.translate(0, -DEPTH * (1 - DawnScreen.raised()), 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(prop.turned(partial)));
        Models.render("dawn_prism", pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
