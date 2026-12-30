package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.lord.LordProp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 망자의 군주가 세우거나 내보낸 것 */
final class LordPropRenderer extends EntityRenderer<LordProp> {
    private static final ItemStack BONE = new ItemStack(Items.BONE);
    private static final float RISE_TICKS = 4;
    /** 해골이 불을 쏘기 전에 입을 벌리는 동작에서, 쏘는 순간의 시각 */
    private static final float SPIT = 0.35F;

    LordPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LordProp prop) {
        return MobModels.texture(model(prop.type()));
    }

    private static String model(LordProp.Type type) {
        return switch (type) {
            case HAND, BONE -> "grave_hand";
            case COCOON -> "cocoon";
            case ROD -> "bone_rod";
            case BANNER, REVIVAL_BANNER -> "war_banner";
            case SPEAR -> "bone_trident";
            case SKULL -> "lord_skull";
        };
    }

    @Override
    public void render(LordProp prop, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        LordProp.Type type = prop.type();
        float age = prop.tickCount + partial, seconds = age / 20;
        String name = model(type);
        BoneModel bones = Models.get(name);
        bones.reset();
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, prop.yRotO, prop.getYRot())));
        switch (type) {
            case HAND -> {
                // 손바닥을 바닥에 대고 손가락으로 기어간다.
                bones.play("grab", seconds * 3, true, 1);
                pose.translate(0, 0.25 + Math.abs(Mth.sin(age * 0.45F)) * 0.15, 0.4);
                pose.mulPose(Vector3f.XP.rotationDegrees(-77 + 9 * Mth.sin(age * 0.9F)));
                pose.scale(0.85F, 0.85F, 0.85F);
            }
            case COCOON -> {
                float left = (type.life - age) / 20;
                pose.scale(1, Mth.clamp(age / 20, 0.15F, 1), 1);
                if (left < 0.8F) pose.mulPose(Vector3f.ZP.rotationDegrees(4 * Mth.sin(age * 1.3F)));
            }
            case ROD, BANNER, REVIVAL_BANNER -> {
                pose.translate(0, -2 * (1 - Math.min(1, age / RISE_TICKS)), 0);
                if (bones.has("idle")) bones.play("idle", seconds, true, 1);
            }
            case SPEAR -> {
                pose.translate(0, 0.55, 1.1);
                pose.mulPose(Vector3f.XP.rotationDegrees(-32));
            }
            case SKULL -> {
                float shot = (prop.sinceShot() + partial) / 20 + SPIT, size = 0.95F * Math.min(1, age / 10);
                if (shot < bones.length("spit")) bones.play("spit", shot, false, 1);
                pose.translate(0, 0.2 + 0.15 * Mth.sin(age * 0.15F), 0);
                pose.mulPose(Vector3f.XP.rotationDegrees(-22));
                pose.scale(size, size, size);
            }
            case BONE -> {
                pose.translate(0, 0.3, 0);
                pose.mulPose(Vector3f.YP.rotationDegrees(age * 18));
                pose.mulPose(Vector3f.XP.rotationDegrees(age * 25));
                pose.scale(1.6F, 1.6F, 1.6F);
                Minecraft.getInstance().getItemRenderer().renderStatic(BONE, ItemTransforms.TransformType.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, prop.getId());
            }
        }
        if (type != LordProp.Type.BONE) Models.render(name, pose, buffers, light);
        pose.popPose();
        super.render(prop, yaw, partial, pose, buffers, light);
    }
}
