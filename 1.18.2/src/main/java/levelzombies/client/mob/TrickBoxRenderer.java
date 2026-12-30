package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.JackRenderer.PropModels;
import levelzombies.jack.TrickBox;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** 깜짝 상자. 잭이 숨긴 것은 보물 상자, 사람이 설치한 것은 선물 상자 모양이다. */
final class TrickBoxRenderer extends EntityRenderer<TrickBox> {
    TrickBoxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.45F;
    }

    @Override
    public ResourceLocation getTextureLocation(TrickBox box) {
        return MobModels.texture(texture(box));
    }

    private static String texture(TrickBox box) {
        return box.isPlaced() ? "jack_trickbox_gift" : "jack_trickbox_chest";
    }

    @Override
    public void render(TrickBox box, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel bones = Models.get("jack_trickbox");
        bones.reset();
        float pop = (box.sincePop() + partial) / 20, rattle = (box.sinceRattle() + partial) / 20;
        if (pop < bones.length("pop")) bones.play("pop", pop, false, 1);
        else if (rattle < bones.length("rattle")) bones.play("rattle", rattle, false, 1);
        else bones.play("still", box.tickCount / 20F, true, 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - box.getYRot()));
        pose.scale(0.5F, 0.5F, 0.5F);
        PropModels.draw("jack_trickbox", texture(box), pose, buffers, light);
        pose.popPose();
        super.render(box, yaw, partial, pose, buffers, light);
    }
}
