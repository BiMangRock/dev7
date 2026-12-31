package levelzombies.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.look.SwordView;
import levelzombies.client.myth.Held;
import levelzombies.client.nemesis.NemesisLook;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 아이템을 그리는 곳에서는 누가 들고 있는지 알 수 없으므로 여기서 알려 준다. */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void levelzombies$hold(LivingEntity holder, ItemStack stack, ItemTransforms.TransformType type, boolean left, PoseStack pose,
                                   MultiBufferSource buffers, int light, CallbackInfo info) {
        if (NemesisLook.hidesItem(holder, stack) || (type == ItemTransforms.TransformType.THIRD_PERSON_RIGHT_HAND || type == ItemTransforms.TransformType.THIRD_PERSON_LEFT_HAND) && SwordView.draw(holder, stack, pose, buffers, light)) {
            info.cancel();
            return;
        }
        Held.holder = holder;
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void levelzombies$release(LivingEntity holder, ItemStack stack, ItemTransforms.TransformType type, boolean left, PoseStack pose,
                                      MultiBufferSource buffers, int light, CallbackInfo info) {
        Held.holder = null;
    }
}
