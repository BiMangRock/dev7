package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.relic.RelicItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** 등에 단 [꽃의 날개]. 땅에서는 접고, 날 때는 펴고, 솟아오를 때는 퍼덕인다. */
final class WingsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final String MODEL = "flower_wings";
    private static final float SIZE = 0.5F;

    WingsLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float walk, float walkAmount, float partial, float age, float headYaw, float headPitch) {
        if (!entity.getItemBySlot(EquipmentSlot.CHEST).is(RelicItems.WINGS.get()) || entity.isInvisible()) return;
        BoneModel model = Models.get(MODEL);
        model.reset();
        boolean rising = entity.getY() > entity.yo;
        model.play(!entity.isFallFlying() ? "idle" : rising ? "fly" : "glide", age / 20, true, 1);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // 모델의 원점은 몸통의 허리다.
        pose.translate(0, 12 / 16.0, 0);
        pose.scale(-SIZE, -SIZE, SIZE);
        Models.render(MODEL, pose, buffers, light);
        pose.popPose();
    }
}
