package levelzombies.mixin;

import levelzombies.client.myth.Poses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 신화 무기의 스킬을 쓰는 동안 플레이어가 도안의 자세를 취한다. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void levelzombies$pose(LivingEntity entity, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (entity instanceof Player) Poses.apply((HumanoidModel<?>) (Object) this, entity);
    }
}
