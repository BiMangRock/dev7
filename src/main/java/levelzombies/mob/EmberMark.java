package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 몸에 붙은 불씨. 곁의 사람에게 옮고, 다섯이 되면 터진다. 물에 들어가면 꺼진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class EmberMark {
    private static final String KEY = "LevelZombiesEmbers";
    private static final int MOST = 5;
    private static final float DAMAGE = 6;
    /** 더 붙지 않으면 이만큼 뒤에 저절로 꺼진다. */
    private static final int LASTS = 240;
    private static final int SPREAD_EVERY = 40;
    private static final double SPREAD_RANGE = 2.2;

    private EmberMark() {
    }

    public static int count(LivingEntity victim) {
        return victim.getPersistentData().getCompound(KEY).getInt("Count");
    }

    static void stick(LivingEntity victim, HardChloris chloris) {
        stick(victim, chloris.getId());
    }

    private static void stick(LivingEntity victim, int chloris) {
        if (victim.isInWaterRainOrBubble()) return;
        int count = count(victim) + 1;
        if (count >= MOST) {
            victim.getPersistentData().remove(KEY);
            ChlorisCue.EMBER_BURST.show(victim);
            victim.level.playSound(null, victim.blockPosition(), ModSounds.POLLEN_BLAST, victim.getSoundSource(), 1.4F, 1.1F);
            victim.invulnerableTime = 0;
            victim.hurt(DamageSource.explosion(victim.level.getEntity(chloris) instanceof HardChloris owner ? owner : null), DAMAGE);
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("Count", count);
        tag.putInt("Chloris", chloris);
        tag.putLong("Until", victim.level.getGameTime() + LASTS);
        victim.getPersistentData().put(KEY, tag);
        victim.level.playSound(null, victim.blockPosition(), SoundEvents.FIRECHARGE_USE, victim.getSoundSource(), 0.6F, 1 + 0.15F * count);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (!(victim.level instanceof ServerLevel level) || !victim.getPersistentData().contains(KEY)) return;
        CompoundTag tag = victim.getPersistentData().getCompound(KEY);
        long now = level.getGameTime();
        if (victim.isInWaterRainOrBubble()) {
            level.playSound(null, victim.blockPosition(), SoundEvents.FIRE_EXTINGUISH, victim.getSoundSource(), 1, 1.2F);
            level.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
        }
        if (victim.isInWaterRainOrBubble() || now >= tag.getLong("Until")) {
            victim.getPersistentData().remove(KEY);
            return;
        }
        int count = tag.getInt("Count");
        // 붙은 수만큼 불꽃이 몸 둘레를 돈다.
        if (now % 2 == 0) {
            for (int i = 0; i < count; i++) {
                double angle = now * 0.12 + Math.PI * 2 * i / count;
                level.sendParticles(ParticleTypes.SMALL_FLAME, victim.getX() + Math.sin(angle) * 0.55, victim.getY(0.55) + 0.2 * Math.sin(now * 0.1 + i), victim.getZ() + Math.cos(angle) * 0.55, 1, 0, 0, 0, 0);
            }
        }
        if (now % SPREAD_EVERY != 0) return;
        for (Player other : level.getEntitiesOfClass(Player.class, victim.getBoundingBox().inflate(SPREAD_RANGE), other -> other != victim && other.isAlive() && !other.isCreative() && !other.isSpectator() && count(other) < count)) {
            stick(other, tag.getInt("Chloris"));
        }
    }
}
