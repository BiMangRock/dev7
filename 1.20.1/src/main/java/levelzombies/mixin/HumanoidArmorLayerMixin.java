package levelzombies.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.ClientZombies;
import levelzombies.growth.Gear;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 등급이 입혀 준 갑옷은 등급마다 다른 모양으로 따로 그리므로 게임의 갑옷은 그리지 않는다. */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void levelzombies$hide(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> model, CallbackInfo info) {
        if (entity instanceof Zombie && ClientZombies.get(entity) != null && Gear.isGear(entity.getItemBySlot(slot))) info.cancel();
    }
}
