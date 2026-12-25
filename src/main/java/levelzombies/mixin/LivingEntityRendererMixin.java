package levelzombies.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.PetrifyView;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 석화된 몸 위에 돌 무늬를 덮어 그린다. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected M model;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"))
    private void levelzombies$stone(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        RenderType stone = entity.isInvisible() ? null : PetrifyView.overlay(entity);
        if (stone != null) model.renderToBuffer(pose, buffers.getBuffer(stone), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }

    /** 석상은 갑옷이나 털 같은 겉모습을 그리지 않는다. */
    @Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"))
    private boolean levelzombies$bare(LivingEntity entity) {
        return entity.isSpectator() || PetrifyView.isStatue(entity);
    }
}
