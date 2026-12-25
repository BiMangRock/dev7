package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.ArmorStand;

/** [응급 토템]. 땅에서 솟아올라 보석과 고리가 돈다. */
final class TotemRenderer extends EntityRenderer<ArmorStand> {
    private static final String NAME = "healing_totem";
    private static final float RISE_TICKS = 8;

    private final BoneModel model;
    private final ResourceLocation texture = MobModels.texture(NAME);
    private final RenderType glow = RenderType.eyes(MobModels.texture(NAME + "_glow"));

    TotemRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new BoneModel(context.getResourceManager(), NAME);
        shadowRadius = 0.35F;
    }

    @Override
    public ResourceLocation getTextureLocation(ArmorStand stand) {
        return texture;
    }

    @Override
    public void render(ArmorStand stand, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = stand.tickCount + partial;
        model.reset();
        model.play("loop", age / 20, true, 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - yaw));
        pose.translate(0, Math.min(0, age / RISE_TICKS - 1), 0);
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        model.render(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
        super.render(stand, yaw, partial, pose, buffers, light);
    }
}
