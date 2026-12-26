package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.DeadBloom;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 고개를 숙인 시든 꽃. 시든 만개에서는 뿌리로 클로리스와 이어지고, 달아오르며 벌어진다. */
class DeadBloomRenderer extends EntityRenderer<DeadBloom> {
    private static final String MODEL = "chloris_dead_bloom";
    private static final ResourceLocation TEXTURE = MobModels.texture(MODEL);
    private static final RenderType GLOW = RenderType.eyes(MobModels.texture(MODEL + "_glow"));
    private static final RenderType HOT = RenderType.eyes(MobModels.texture(MODEL + "_hot_glow"));
    private static final float SIZE = 0.46F;
    /** 뿌리 한 마디의 길이 (픽셀)와 블록마다의 마디 수 */
    private static final float LINK = 9.4F;
    private static final double LINKS = 2.2;

    DeadBloomRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(DeadBloom bloom) {
        return TEXTURE;
    }

    @Override
    public void render(DeadBloom bloom, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = bloom.tickCount + partial, opened = bloom.opened(partial);
        float swell = bloom.openTicks() == 0 ? 0 : (float) ChlorisCue.ease(-ChlorisCue.SWELL_TICKS, 0, bloom.rootedAge(partial) - ChlorisCue.ROOT_TICKS - bloom.openTicks());
        float hurt = Math.max(0, bloom.hurtTime - partial) / 10;
        BoneModel model = Models.get(MODEL);
        model.reset();
        if (bloom.isWilting()) model.play("wither", Math.min(2.99F, bloom.wiltedAge(partial) / 20), false, 1);
        else if (age < DeadBloom.GROW_TICKS) model.play("grow", age / 20, false, 1);
        else {
            model.play("idle", age / 20 + bloom.getId(), true, 1 - opened);
            if (opened > 0) model.play("open", opened * (model.length("open") - 0.01F), false, 1);
        }
        float size = SIZE * (1 + 0.2F * opened + swell * (0.4F + 0.05F * Mth.sin(age * 0.8F)));
        pose.pushPose();
        pose.translate(0.09 * swell * Mth.sin(age * 2.2F), 0, 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(bloom.getYRot()));
        pose.mulPose(Vector3f.ZP.rotationDegrees(9 * hurt * Mth.sin(age * 2)));
        pose.scale(-size, -size, size);
        pose.translate(0, -1.5, 0);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.pack(0, hurt > 0), 1, 1, 1, 1);
        model.render(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        if (opened > 0) model.render(pose, buffers.getBuffer(HOT), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, opened, opened, opened, 1);
        pose.popPose();
        Entity chloris = bloom.rootedTo();
        if (chloris != null) root(bloom, chloris, partial, pose, buffers, light);
        super.render(bloom, yaw, partial, pose, buffers, light);
    }

    /** 클로리스에게서 뻗어 와 땅을 기며 꽃에 닿는 뿌리 */
    private static void root(DeadBloom bloom, Entity chloris, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 from = chloris.getPosition(partial).subtract(bloom.getPosition(partial)), way = from.scale(-1);
        double length = way.horizontalDistance();
        if (length < 1 || length > 40) return;
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
        double grown = bloom.rootedAge(partial) / ChlorisCue.ROOT_TICKS;
        int count = (int) (length * LINKS);
        BoneModel link = Models.get("chloris_lash");
        Vec3 last = null;
        for (int i = 0; i <= count && i <= count * grown; i++) {
            double part = i / (double) count, bow = Math.sin(part * Math.PI);
            Vec3 place = from.add(way.scale(part)).add(side.scale(0.5 * bow * Math.sin(part * length * 0.9 + bloom.getId()))).add(0, 0.06 + 0.1 * Math.abs(Math.sin(i * 0.9)), 0);
            if (last != null) {
                Vec3 step = place.subtract(last);
                // 클로리스에게서 흘러나온 힘이 굵은 마디로 지나간다.
                float wide = 0.62F - 0.22F * (float) part + 0.22F * (float) Math.pow(Math.max(0, Math.sin(i * 0.5 - bloom.rootedAge(partial) * 0.3)), 4);
                link.reset();
                link.bone("l-1").scale[0] = i % 6 == 2 ? 1 : 0;
                link.bone("l1").scale[0] = i % 6 == 5 ? 1 : 0;
                pose.pushPose();
                pose.translate((last.x + place.x) / 2, (last.y + place.y) / 2, (last.z + place.z) / 2);
                pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(step.x, step.z)));
                pose.mulPose(Vector3f.XP.rotation((float) -Math.asin(step.y / step.length())));
                pose.scale(wide, wide, (float) step.length() * 16 / LINK * 1.08F);
                Models.render("chloris_lash", "chloris_lash_ash", pose, buffers, light);
                pose.popPose();
            }
            last = place;
        }
    }
}
