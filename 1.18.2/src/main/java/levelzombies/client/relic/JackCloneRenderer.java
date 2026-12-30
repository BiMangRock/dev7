package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.look.Acts;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import levelzombies.relic.JackClone;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** [분신 쇼]의 빨강, 파랑, 검정 잭 */
final class JackCloneRenderer extends MobRenderer<JackClone, JackCloneRenderer.Model> {
    /** 도안이 두 배로 촘촘하다. 보스 잭보다 조금 작게, 사람 키에 맞춘다. */
    private static final float SIZE = 0.4F;
    private static final String[] SKINS = {"relic_jack_red", "relic_jack_blue", "relic_jack_black"};
    /** 걷는 동작이 한 번 도는 걸음 */
    private static final float STEP = 9.4F;

    JackCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.4F);
        addLayer(new Eyes(this));
    }

    private static String skin(JackClone clone) {
        return SKINS[Math.floorMod(clone.color(), SKINS.length)];
    }

    @Override
    public ResourceLocation getTextureLocation(JackClone clone) {
        return MobModels.texture(skin(clone));
    }

    @Override
    protected void scale(JackClone clone, PoseStack pose, float partial) {
        pose.translate(0, 1.5 * (1 - SIZE), 0);
        pose.scale(SIZE, SIZE, SIZE);
    }

    static final class Model extends MobModels.Animated<JackClone> {
        private Model(ResourceManager resources) {
            super(resources, "relic_jack");
        }

        @Override
        protected void animate(JackClone clone, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float seconds = age / 20;
            bones.play("idle", seconds, true, 1);
            bones.play("walk", walk / STEP * bones.length("walk"), true, walkAmount);
            if (seconds < bones.length("appear")) bones.play("appear", seconds, false, Math.min(1, (bones.length("appear") - seconds) * 6));
            Acts.Act act = Acts.get(clone);
            if (act != null) act.show(bones);
            BoneModel.Bone head = bones.bone("head");
            head.rotation[0] -= headPitch * 0.6F;
            head.rotation[1] -= headYaw;
        }
    }

    private static final class Eyes extends RenderLayer<JackClone, Model> {
        private Eyes(RenderLayerParent<JackClone, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, JackClone clone, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(skin(clone) + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
