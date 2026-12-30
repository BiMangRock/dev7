package levelzombies.mixin;

import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WalkAnimationState.class)
public interface WalkAccess {
    @Accessor("speedOld")
    void levelzombies$setSpeedOld(float speed);

    @Accessor("speed")
    void levelzombies$setSpeed(float speed);

    @Accessor("position")
    void levelzombies$setPosition(float position);
}
