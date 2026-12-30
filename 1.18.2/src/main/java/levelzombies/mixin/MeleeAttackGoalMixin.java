package levelzombies.mixin;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** [지휘관의 투구] 좀비에게는 공격 속도 수치가 없어서 다음 공격까지 기다리는 시간을 줄인다. */
@Mixin(MeleeAttackGoal.class)
public class MeleeAttackGoalMixin {
    @Shadow
    @Final
    protected PathfinderMob mob;
    @Shadow
    private int ticksUntilNextAttack;

    @Inject(method = "resetAttackCooldown", at = @At("TAIL"))
    private void levelzombies$attackFaster(CallbackInfo info) {
        ZombieData data = ZombieData.ready(mob);
        if (data != null && data.haste > 0) ticksUntilNextAttack = Math.round(ticksUntilNextAttack / (1 + data.haste));
    }
}
