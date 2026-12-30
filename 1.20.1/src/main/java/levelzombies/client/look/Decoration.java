package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.ability.Ability;
import levelzombies.ability.Tier;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import levelzombies.net.ZombieSync;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 몸의 뼈마다 나눠 붙이는 모델. 신화 능력의 장식과 등급 갑옷 */
final class Decoration {
    private static final List<String> BONES = List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");

    private final BoneModel model;
    private final RenderType skin;
    private final RenderType glow;

    Decoration(ResourceManager resources, String name, Predicate<String> boxes) {
        model = new BoneModel(resources, name, boxes);
        skin = RenderType.entityCutoutNoCull(MobModels.texture(name));
        glow = RenderType.eyes(MobModels.texture(name + "_glow"));
        model.light(resources, MobModels.texture(name + "_glow"));
    }

    /** 레벨이 가장 높은 신화 능력. 여러 개를 함께 걸치면 겹쳐서 알아볼 수 없다. */
    @Nullable
    static String mythic(ZombieSync info) {
        return info.abilities().entrySet().stream().filter(entry -> entry.getKey().tier == Tier.MYTHIC)
                .max(Map.Entry.<Ability, Integer>comparingByValue().thenComparing(entry -> entry.getKey().id))
                .map(entry -> entry.getKey().id).orElse(null);
    }

    /** attach는 뼈 이름을 받아 pose를 그 뼈로 옮긴다. */
    void render(PoseStack pose, MultiBufferSource buffers, int light, Consumer<String> attach) {
        render(List.of(this), pose, buffers, light, attach);
    }

    /** 그림이 같은 것들을 함께 그린다. 겉을 모두 그린 뒤에 빛을 그려야 그림을 한 번씩만 바꾼다. */
    static void render(List<Decoration> set, PoseStack pose, MultiBufferSource buffers, int light, Consumer<String> attach) {
        for (Decoration one : set) {
            one.model.reset();
            if (one.model.has("loop")) one.model.play("loop", (float) (EffectScreen.now() % 3600), true, 1);
            one.draw(pose, buffers.getBuffer(one.skin), light, attach);
        }
        BoneModel.onlyLit(true);
        for (Decoration one : set) one.draw(pose, buffers.getBuffer(one.glow), LightTexture.FULL_BRIGHT, attach);
        BoneModel.onlyLit(false);
    }

    private void draw(PoseStack pose, VertexConsumer buffer, int light, Consumer<String> attach) {
        for (String bone : BONES) {
            if (model.bone(bone) == null) continue;
            pose.pushPose();
            attach.accept(bone);
            model.renderRoot(bone, pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
