package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.DeadBloom;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 시든 장미. 시든 만개에서는 달아오르며 벌어지고 터지기 직전에 부푼다. 뿌리와 빛은 장면이 그린다. */
class DeadBloomRenderer extends EntityRenderer<DeadBloom> {
    private static final String MODEL = Flora.name("wilt_rose");
    private static final int FRAMES = 24;

    DeadBloomRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(DeadBloom bloom) {
        return MobModels.texture(MODEL);
    }

    @Override
    public void render(DeadBloom bloom, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = bloom.tickCount + partial, seconds = age / 20, opened = bloom.opened(partial), seed = bloom.getId();
        float swell = bloom.openTicks() == 0 ? 0 : (float) ChlorisCue.ease(-ChlorisCue.SWELL_TICKS, 0, bloom.rootedAge(partial) - ChlorisCue.ROOT_TICKS - bloom.openTicks());
        float hurt = Math.max(0, bloom.hurtTime - partial) / 10;
        float size = DeadBloom.SIZE * (float) ChlorisCue.ease(0, 1.4, seconds) * (1 + 0.1F * opened + 0.35F * swell) * (1 + 0.05F * swell * Mth.sin(age * 2));
        pose.pushPose();
        pose.translate(0.08 * swell * Mth.sin(age * 2.2F), 0, 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(bloom.getYRot() + 3 * Mth.sin(seconds * 0.9F + seed)));
        pose.mulPose(Vector3f.XP.rotation(0.04F * Mth.sin(seconds * 1.3F + seed)));
        pose.mulPose(Vector3f.ZP.rotation(0.05F * Mth.sin(seconds * 1.1F + seed * 2) + 0.16F * hurt * Mth.sin(age * 2)));
        if (bloom.isWilting()) {
            float over = bloom.wiltedAge(partial) / DeadBloom.WILT_TICKS;
            size *= 1 - (float) ChlorisCue.ease(0.75, 1, over);
            if (size > 0.01F) draw("wither", Math.min(1, over * 1.4F), MODEL, size, pose, buffers, light);
        } else if (size > 0.01F) {
            float heat = opened + swell;
            draw("open", 0.5F * (float) ChlorisCue.ease(0.7, 2.2, seconds) + 0.5F * opened, heat > 0.62F ? MODEL + "_hot" : opened > 0.16F || hurt > 0 ? MODEL + "_warm" : MODEL, size, pose, buffers, light);
        }
        pose.popPose();
        super.render(bloom, yaw, partial, pose, buffers, light);
    }

    private static void draw(String clip, float part, String skin, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.scale(size, size, size);
        Flora.draw(MODEL, skin, clip, part, false, FRAMES, pose, buffers, light, Flora.Change.NONE);
    }
}
