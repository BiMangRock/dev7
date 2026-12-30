package levelzombies.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.client.scroll.ScrollGlint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 보스의 힘을 새긴 무기는 반짝임이 그 보스의 색이 된다. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void levelzombies$begin(ItemStack stack, ItemTransforms.TransformType type, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo info) {
        ScrollGlint.begin(stack);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void levelzombies$end(ItemStack stack, ItemTransforms.TransformType type, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo info) {
        ScrollGlint.end();
    }

    @Inject(method = {"getFoilBuffer", "getFoilBufferDirect"}, at = @At("HEAD"), cancellable = true)
    private static void levelzombies$foil(MultiBufferSource buffers, RenderType type, boolean item, boolean foil, CallbackInfoReturnable<VertexConsumer> info) {
        VertexConsumer covered = ScrollGlint.cover(buffers, type);
        if (covered != null) info.setReturnValue(covered);
    }
}
