package levelzombies.client.reward;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.reward.DawnWings;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 등에 멘 [여명의 날개]. 땅에서는 접고, 떨어지거나 날 때는 펴고, 스킬을 쓰면 그 동작을 한다. */
final class WingsOnBack<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final float SIZE = 0.5F;

    WingsOnBack(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
        ItemStack wings = DawnWings.worn(entity);
        if (wings.isEmpty() || entity.isInvisible()) return;
        String name = "dawn_wings_" + DawnWings.saved(wings);
        BoneModel model = Models.get(name);
        model.reset();
        RewardView.Flap flap = RewardView.flap(entity);
        if (flap != null) model.play(flap.clip(), flap.time(model.length(flap.clip())), false, 1);
        else if (entity.isFallFlying()) model.play(entity.getY() > entity.yo ? "fly" : "spread", age / 20, true, 1);
        else model.play(!entity.isOnGround() && entity.getDeltaMovement().y < -0.3 ? "spread" : "idle", age / 20, true, 1);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // 모델의 원점은 발밑이다.
        pose.translate(0, 24 / 16.0, 0);
        pose.scale(-SIZE, -SIZE, SIZE);
        Models.render(name, pose, buffers, light);
        pose.popPose();
    }
}
