package levelzombies.mixin;

import levelzombies.client.look.Poses;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractZombieModel.class)
public class AbstractZombieModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Monster;FFFFF)V", at = @At("TAIL"))
    private void levelzombies$pose(Monster zombie, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        Poses.apply((HumanoidModel<?>) (Object) this, zombie, age);
    }
}
