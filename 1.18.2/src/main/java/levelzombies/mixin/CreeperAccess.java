package levelzombies.mixin;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Creeper.class)
public interface CreeperAccess {
    @Accessor("swell")
    void levelzombies$setSwell(int swell);

    @Accessor("oldSwell")
    void levelzombies$setOldSwell(int swell);
}
