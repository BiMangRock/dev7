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
import net.minecraft.util.Mth;

import java.util.Arrays;

/** 바닥에서 솟는 프리즘 기둥, 신도가 숨는 고해소, 신의 심장이 든 유물. 쫓아오는 빛은 DawnScreen이 그린다. */
final class DawnPropRenderer extends EntityRenderer<DawnProp> {
    private static final ResourceLocation TEXTURE = MobModels.texture("dawn_prism");
    private static final double DEPTH = 3.5;
    private static final float DOOR_OPEN = 109;
    private static final float DOOR_TICKS = 12;

    DawnPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(DawnProp prop) {
        return TEXTURE;
    }

    @Override
    public void render(DawnProp prop, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        switch (prop.type()) {
            case ORB -> {
            }
            case PRISM -> prism(prop, partial, pose, buffers);
            case BOOTH -> booth(prop, partial, pose, buffers, light);
            case RELIC -> {
                Models.get("dawn_relic").reset();
                Models.render("dawn_relic", pose, buffers, light);
            }
        }
    }

    /** 잠겼을 때는 쇠사슬이 걸려 있고, 풀리면 문이 열린다. 누가 들어가면 문이 닫히고 불이 켜진다. */
    private static void booth(DawnProp prop, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel bones = Models.get("dawn_booth");
        bones.reset();
        float moved = Mth.clamp((prop.changedFor() + partial) / DOOR_TICKS, 0, 1), eased = moved * moved * (3 - 2 * moved);
        boolean shut = prop.left() == DawnProp.SHUT;
        bones.bone("door").rotation[1] = prop.left() == DawnProp.LOCKED ? 0 : DOOR_OPEN * (shut ? 1 - eased : eased);
        hide(bones, "chain", prop.left() == DawnProp.LOCKED ? 1 : prop.left() == DawnProp.OPEN ? 1 - moved : 0);
        hide(bones, "lit", shut && moved > 0.6F ? 1 : 0);
        hide(bones, "empty", shut && moved > 0.6F ? 0 : 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(prop.aim()));
        Models.render("dawn_booth", pose, buffers, light);
        pose.popPose();
    }

    private static void hide(BoneModel bones, String name, float shown) {
        Arrays.fill(bones.bone(name).scale, Math.max(0.001F, shown));
    }

    private static void prism(DawnProp prop, float partial, PoseStack pose, MultiBufferSource buffers) {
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
