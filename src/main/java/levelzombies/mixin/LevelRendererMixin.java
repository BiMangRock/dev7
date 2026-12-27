package levelzombies.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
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
