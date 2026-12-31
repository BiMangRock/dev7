package levelzombies.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.PetrifyView;
import levelzombies.client.StoneView;
import levelzombies.client.look.Looks;
import levelzombies.client.mob.Flinch;
import levelzombies.client.relic.GhostView;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 석화된 몸 위에 돌 무늬를 덮어 그린다. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Unique
    private static final float LEAN = 8;

    @Shadow
    protected M model;

    @SuppressWarnings("unchecked")
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"))
    private void levelzombies$stone(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        RenderType stone = entity.isInvisible() ? null : PetrifyView.overlay(entity);
        if (!entity.isInvisible()) StoneView.cover(entity, model, ((EntityRenderer<T>) (Object) this).getTextureLocation(entity), pose, buffers, light);
        if (stone != null) model.renderToBuffer(pose, buffers.getBuffer(stone), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void levelzombies$ghost(T entity, boolean visible, boolean ghost, boolean outline, CallbackInfoReturnable<RenderType> info) {
        RenderType type = info.getReturnValue(), shown = GhostView.body(type, ((EntityRenderer<T>) (Object) this).getTextureLocation(entity));
        if (shown != type) info.setReturnValue(shown);
        else if (type != null && visible && Looks.skipBody(entity)) info.setReturnValue(null);
    }

    /** 맞은 좀비는 발을 디딘 채 온몸이 뒤로 밀린다. */
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void levelzombies$flinch(T entity, PoseStack pose, float age, float yaw, float partial, CallbackInfo info) {
        if (entity instanceof Zombie && !entity.isPassenger()) pose.mulPose(Vector3f.XP.rotationDegrees(LEAN * Flinch.of(entity, partial).amount()));
    }

    /** 석상은 갑옷이나 털 같은 겉모습을 그리지 않는다. */
    @Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSpectator()Z"))
    private boolean levelzombies$bare(LivingEntity entity) {
        return entity.isSpectator() || PetrifyView.isStatue(entity) || StoneView.isCovered(entity);
    }

    /** 굳은 몹은 틱 사이에서도 흔들리지 않는다. */
    @ModifyVariable(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float levelzombies$still(float partial, T entity) {
        return StoneView.isStill(entity) ? 1 : partial;
    }
}
