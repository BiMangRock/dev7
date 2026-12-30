package levelzombies.mixin;

import levelzombies.client.HeadLabel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.util.Mth;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 머리 위 표시를 모아 그릴 때를 알리고, 빛 계산을 여러 프레임에 나눈다.
 * <p>
 * 게임은 쌓인 빛 계산을 한 프레임에 모두 한다. 하늘 높이 예배당이 나타나거나 사라지면 그 아래 땅까지의 햇빛을 다시 재느라 화면이 몇 초 동안 얼어붙는다.
 * 한 프레임에 할 만큼만 하고 나머지는 다음 프레임에 잇는다. 다 잴 때까지는 앞의 밝기로 보인다.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    /** 한 번에 이만큼씩 재고 시계를 본다. */
    @Unique
    private static final int LEVELZOMBIES$LIGHTS = 256;
    /** 한 프레임에서 빛 계산이 쓰는 시간 (나노초) */
    @Unique
    private static final long LEVELZOMBIES$LEAST = 4_000_000, LEVELZOMBIES$MOST = 40_000_000;
    @Unique
    private long levelzombies$lastFrame;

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

    /** 빛 계산을 통째로 바꾸는 모드가 있으면 붙지 않아도 된다. */
    @Redirect(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/lighting/LevelLightEngine;runUpdates(IZZ)I"), require = 0)
    private int levelzombies$shareLight(LevelLightEngine engine, int most, boolean queueEmpty, boolean edges) {
        long now = System.nanoTime(), until = now + Mth.clamp((now - levelzombies$lastFrame) / 3, LEVELZOMBIES$LEAST, LEVELZOMBIES$MOST);
        levelzombies$lastFrame = now;
        int left;
        do left = engine.runUpdates(LEVELZOMBIES$LIGHTS, queueEmpty, edges);
        while (left <= 0 && System.nanoTime() < until);
        return left;
    }
}
