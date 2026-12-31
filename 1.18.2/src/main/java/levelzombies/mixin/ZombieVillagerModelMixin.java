package levelzombies.mixin;

import levelzombies.client.look.Poses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ZombieVillagerModel.class)
public class ZombieVillagerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Zombie;FFFFF)V", at = @At("TAIL"))
    private void levelzombies$pose(Zombie zombie, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        Poses.apply((HumanoidModel<?>) (Object) this, zombie, age);
    }
}
