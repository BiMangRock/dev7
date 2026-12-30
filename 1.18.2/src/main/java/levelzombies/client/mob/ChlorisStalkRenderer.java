package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisStalk;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** 날아오는 두 색 씨앗과, 거기서 자라 클로리스를 피우고 땅속으로 들어가는 줄기 */
class ChlorisStalkRenderer extends EntityRenderer<ChlorisStalk> {
    private static final ResourceLocation TEXTURE = MobModels.texture("chloris_stalk");
    private static final RenderType GLOW = RenderType.eyes(MobModels.texture("chloris_stalk_glow"));
    private static final float SIZE = 0.5F;
    private static final double ARC = 9;
    private static final int TRAIL = 12;

    private static final ResourceLocation ASH = MobModels.texture("chloris_stalk_ash");
    private static final RenderType ASH_GLOW = RenderType.eyes(MobModels.texture("chloris_stalk_ash_glow"));

    private final BoneModel fresh;
    private final BoneModel ashen;

    ChlorisStalkRenderer(EntityRendererProvider.Context context) {
        super(context);
        fresh = new BoneModel(context.getResourceManager(), "chloris_stalk");
        ashen = new BoneModel(context.getResourceManager(), "chloris_stalk_ash");
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisStalk entity) {
        return TEXTURE;
    }

    @Override
    public void render(ChlorisStalk entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partial;
        if (age < ChlorisStalk.LANDED) seed(entity, age, pose, buffers);
        else stalk(entity, age, pose, buffers, light);
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    /** 씨앗은 높이 휘어 날아오고, 두 색 꽃잎이 꼬리로 따라온다. */
    private static void seed(ChlorisStalk entity, float age, PoseStack pose, MultiBufferSource buffers) {
        Vec3 from = entity.thrownFrom().subtract(entity.position());
        for (int i = TRAIL; i >= 0; i--) {
            float part = (age - i * 0.45F) / ChlorisStalk.LANDED;
            if (part < 0) continue;
            Vec3 place = from.scale(1 - part).add(0, ARC * 4 * part * (1 - part), 0);
            float swirl = i * 1.1F - age * 0.7F;
            pose.pushPose();
            pose.translate(place.x + Mth.sin(swirl) * i * 0.05F, place.y + Mth.cos(swirl) * i * 0.05F, place.z);
            pose.mulPose(Vector3f.YP.rotation(age * 0.4F + i));
            pose.mulPose(Vector3f.ZP.rotation(age * 0.35F + i));
            float size = i == 0 ? 0.95F : 0.2F * (1 - i / (TRAIL + 1F));
            pose.scale(size, size, size);
            String model = i == 0 ? entity.isAshen() ? "chloris_twin_seed_ash" : "chloris_twin_seed" : entity.isAshen() ? "chloris_petal" : i % 2 == 0 ? "chloris_petal" : "chloris_petal_dark";
            BoneModel bones = Models.get(model);
            bones.reset();
            bones.play("idle", age / 20, true, 1);
            // 씨앗은 가운데를 축으로 돈다.
            if (i == 0) pose.translate(0, -6 / 16.0, 0);
            Models.render(model, i > 0 && entity.isAshen() ? "chloris_petal_ash" : model, pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private void stalk(ChlorisStalk entity, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel stalk = entity.isAshen() ? ashen : fresh;
        stalk.reset();
        float grown = age - ChlorisStalk.LANDED, open = age - ChlorisStalk.GROWN;
        if (open < 0) stalk.play("grow", Math.min(2.99F, grown / 20 * 1.72F), false, 1);
        else stalk.play("open", Math.min(2.99F, open / 20), false, 1);
        float sink = (float) ChlorisCue.ease(ChlorisStalk.OPEN, ChlorisStalk.GONE, age);
        stalk.bone("rise").position[1] -= (float) (ChlorisCue.STALK_HEIGHT * 16 / SIZE) * sink * 1.25F;
        for (int i = 0; i < 3; i++) {
            BoneModel.Bone leaf = stalk.bone("lf" + i + "_0");
            for (int axis = 0; axis < 3; axis++) leaf.scale[axis] *= 1 - sink;
        }
        float shake = Math.max(0, entity.hurtTime - (age - entity.tickCount)) / 10F;
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(entity.getYRot()));
        pose.mulPose(Vector3f.ZP.rotationDegrees(Mth.sin(age * 2.2F) * 5 * shake));
        pose.scale(-SIZE, -SIZE, SIZE);
        pose.translate(0, -1.5, 0);
        boolean withered = entity.isWithered() && !entity.isAshen();
        stalk.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(entity.isAshen() ? ASH : TEXTURE)), light, OverlayTexture.pack(0, shake > 0), withered ? 0.66F : 1, withered ? 0.56F : 1, withered ? 0.72F : 1, 1);
        stalk.render(pose, buffers.getBuffer(entity.isAshen() ? ASH_GLOW : GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
}
