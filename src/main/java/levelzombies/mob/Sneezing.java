package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.net.Network;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 간질가루. 들이마시면 재채기를 세 번 하고, 할 때마다 뛰어오르며 손이 멈춘다. 물에 들어가면 씻긴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Sneezing {
    private static final String KEY = "LevelZombiesSneezing";
    private static final int SNEEZES = 3;
    private static final int EVERY = 28;
    private static final int FIRST = 8;
    /** 재채기하고 손이 멈춰 있는 동안 */
    private static final int BUSY_TICKS = 14;
    private static final double HOP = 0.45;
    private static final ParticleOptions DUST = new DustParticleOptions(new com.mojang.math.Vector3f(1, 0.85F, 0.35F), 1);

    private Sneezing() {
    }

    private static CompoundTag data(Entity entity) {
        return entity.getPersistentData().getCompound(KEY);
    }

    public static int left(Entity entity) {
        return data(entity).getInt("Left");
    }

    public static boolean isBusy(Entity entity) {
        return entity.level.getGameTime() < data(entity).getLong("BusyUntil");
    }

    static void gain(LivingEntity victim) {
        if (victim.isInWaterRainOrBubble()) return;
        CompoundTag tag = data(victim);
        if (tag.isEmpty()) tag.putLong("Next", victim.level.getGameTime() + FIRST);
        tag.putInt("Left", SNEEZES);
        victim.getPersistentData().put(KEY, tag);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerLevel level) || !entity.getPersistentData().contains(KEY)) return;
        CompoundTag tag = data(entity);
        long now = level.getGameTime();
        if (entity.isInWaterRainOrBubble() || tag.getInt("Left") <= 0 && !isBusy(entity)) {
            entity.getPersistentData().remove(KEY);
        } else if (tag.getInt("Left") > 0 && now >= tag.getLong("Next")) {
            tag.putInt("Left", tag.getInt("Left") - 1);
            tag.putLong("Next", now + EVERY);
            tag.putLong("BusyUntil", now + BUSY_TICKS);
            sneeze(level, entity);
        }
    }

    private static void sneeze(ServerLevel level, LivingEntity entity) {
        entity.stopUsingItem();
        level.playSound(null, entity.blockPosition(), SoundEvents.PANDA_SNEEZE, entity.getSoundSource(), 1.5F, 1.2F);
        Vec3 nose = entity.getEyePosition().add(entity.getLookAngle().scale(0.4));
        level.sendParticles(DUST, nose.x, nose.y - 0.1, nose.z, 14, 0.2, 0.15, 0.2, 0);
        if (!entity.isOnGround()) return;
        if (entity instanceof ServerPlayer player) Network.push(player, new Vec3(0, HOP, 0));
        else entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1).add(0, HOP, 0));
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getDirectEntity();
        if (attacker instanceof Mob && !attacker.level.isClientSide && isBusy(attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (!event.getPlayer().level.isClientSide && isBusy(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent event) {
        if (event.isCancelable() && !event.getPlayer().level.isClientSide && isBusy(event.getPlayer())) event.setCanceled(true);
    }
}
