package levelzombies.mixin;

import levelzombies.ability.BodySize;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
public abstract class ZombieMixin extends Monster {
    private ZombieMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** 5레벨부터 햇빛에 타지 않는다. */
    @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
    private void levelzombies$ignoreSun(CallbackInfoReturnable<Boolean> info) {
        ZombieData data = ZombieData.ready(this);
        if (data != null && data.level() >= 5) info.setReturnValue(false);
    }

    /** 커진 몸이 화면 끝에서 갑자기 사라지지 않게 한다. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return BodySize.hitBox(this);
    }
}
