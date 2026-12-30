package levelzombies.mixin;

import levelzombies.client.HeadLabel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 머리 위 표시를 모아 그릴 때를 알린다. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    /** 몹을 그리기 바로 앞. 그림자를 그리는 모드는 이보다 먼저 몹을 한 번 더 그리는데, 그때의 자리는 모으지 않는다. */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderBuffers;bufferSource()Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;", ordinal = 0))
    private void levelzombies$gatherLabels(CallbackInfo info) {
        HeadLabel.gather();
    }

    /** 몹을 다 그린 뒤, 물처럼 비치는 블록을 그리기 전 */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V", ordinal = 0))
    private void levelzombies$drawLabels(CallbackInfo info) {
        HeadLabel.draw(renderBuffers.bufferSource());
    }
}
