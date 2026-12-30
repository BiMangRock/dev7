package levelzombies.mixin;

import levelzombies.client.look.Looks;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 죽는 모습을 장면이 대신 그리는 몸에서는 하얀 연기가 나지 않는다. */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
    private void levelzombies$quiet(CallbackInfo info) {
        if (Looks.isGone(((LivingEntity) (Object) this).getId())) info.cancel();
    }
}
