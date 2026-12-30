package levelzombies.mixin;

import levelzombies.client.ClientZombies;
import levelzombies.client.look.Looks;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    /** [투명한] 좀비는 멀리서 몸, 장비, 그림자, 머리 위 글까지 모두 그리지 않는다. */
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void levelzombies$hide(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> info) {
        if (ClientZombies.isHidden(entity)) info.setReturnValue(false);
    }

    /** 특수 좀비, 기마병의 말, 좀비가 쏜 것은 직접 만든 모습으로 그린다. */
    @Inject(method = "getRenderer", at = @At("HEAD"), cancellable = true)
    private void levelzombies$look(Entity entity, CallbackInfoReturnable<EntityRenderer<?>> info) {
        EntityRenderer<?> look = Looks.rendererOf(entity);
        if (look != null) info.setReturnValue(look);
    }
}
