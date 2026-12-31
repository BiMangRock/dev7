package levelzombies.mixin;

import levelzombies.client.MoonView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 붉은 달이 뜨면 하늘을 붉게 한다. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void levelzombies$redden(Vec3 place, float partial, CallbackInfoReturnable<Vec3> info) {
        if (MoonView.strength() > 0) info.setReturnValue(MoonView.redden(info.getReturnValue()));
    }
}
