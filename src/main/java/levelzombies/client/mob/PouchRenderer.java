package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.grove.JadePouch;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** 날아가는 내 꽃가루 주머니 */
public final class PouchRenderer extends EntityRenderer<JadePouch> {
    private static final float SIZE = 0.29F;

    public PouchRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.25F;
    }

    private static String model(JadePouch pouch) {
        return "grove/pouch_" + pouch.dust().id();
    }

    @Override
    public ResourceLocation getTextureLocation(JadePouch pouch) {
        return MobModels.texture(model(pouch));
    }

    @Override
    public void render(JadePouch pouch, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Baked model = Baked.get(model(pouch));
        model.bones.reset();
        model.bones.play("fly", (pouch.tickCount + partial) / 20, true, 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees((pouch.tickCount + partial) * 14));
        pose.scale(SIZE, SIZE, SIZE);
        model.draw(pose, buffers, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        super.render(pouch, yaw, partial, pose, buffers, light);
    }
}
