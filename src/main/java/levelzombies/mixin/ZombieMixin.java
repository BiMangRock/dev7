package levelzombies.mixin;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
public class ZombieMixin {
    /** 5레벨부터 햇빛에 타지 않는다. */
    @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
    private void levelzombies$ignoreSun(CallbackInfoReturnable<Boolean> info) {
        ZombieData data = ZombieData.ready((Zombie) (Object) this);
        if (data != null && data.level() >= 5) info.setReturnValue(false);
    }
}
