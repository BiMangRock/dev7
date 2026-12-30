package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisPillar;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** 땅에서 솟아 서 있다가 도로 들어가는 뿌리 기둥 */
class ChlorisPillarRenderer extends EntityRenderer<ChlorisPillar> {
    private static final String MODEL = "root_pillar";
    private static final ResourceLocation TEXTURE = MobModels.texture(MODEL);
    private static final float SIZE = 0.5F;

    ChlorisPillarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisPillar pillar) {
        return TEXTURE;
    }

    @Override
    public void render(ChlorisPillar pillar, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = pillar.age() + partial, sunk = age - ChlorisPillar.life();
        if (age <= 0) return;
        BoneModel model = Models.get(MODEL);
        model.reset();
        if (sunk > 0) model.play("sink", sunk / 20, false, 1);
        else if (age < 16) model.play("rise", age / 20, false, 1);
        else model.play("idle", age / 20, true, 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(pillar.getYRot()));
        if (pillar.isGrim()) pose.scale(0.8F, 0.9F, 0.8F);
        pose.scale(SIZE, SIZE, SIZE);
        Models.render(MODEL, pillar.isGrim() ? "root_pillar_ash" : MODEL, pose, buffers, pillar.isKey() ? LightTexture.FULL_BRIGHT : light);
        pose.popPose();
        super.render(pillar, yaw, partial, pose, buffers, light);
    }
}
