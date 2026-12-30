package levelzombies.mob;

import levelzombies.LevelZombies;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 뼈 들개에게 물린 시든 자국. 남아 있는 동안 체력이 회복되지 않고, 우유를 마셔도 지워지지 않는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class WiltMark {
    private static final String KEY = "LevelZombiesWilted";

    private WiltMark() {
    }

    static void leave(LivingEntity victim, int ticks) {
        victim.getPersistentData().putLong(KEY, victim.level.getGameTime() + ticks);
    }

    public static boolean isOn(LivingEntity victim) {
        return victim.level.getGameTime() < victim.getPersistentData().getLong(KEY);
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (isOn(event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.tickCount % 5 != 0 || !(victim.level instanceof ServerLevel level) || !isOn(victim)) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.BROWN_TERRACOTTA.defaultBlockState()), victim.getX(), victim.getY(0.7), victim.getZ(), 2, 0.3, 0.3, 0.3, 0);
    }
}
