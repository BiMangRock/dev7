package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.LevelZombies;
import levelzombies.ability.CrowdControl;
import levelzombies.net.Network;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 수면가루. 가루 속에 있으면 졸음이 쌓이고, 가득 차면 3초 동안 잠든다. 맞거나 물에 들어가면 깬다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Drowsiness {
    private static final String KEY = "LevelZombiesDrowsy";
    public static final int SLEEP_TICKS = 60;
    private static final int FULL = 100;
    private static final int FADE_PER_TICK = 1;

    private Drowsiness() {
    }

    private static CompoundTag data(Entity entity) {
        return entity.getPersistentData().getCompound(KEY);
    }

    public static int amount(Entity entity) {
        return data(entity).getInt("Amount");
    }

    public static boolean isAsleep(Entity entity) {
        return entity.level().getGameTime() < data(entity).getLong("Until");
    }

    private static void set(LivingEntity entity, int amount, long until) {
        if (amount <= 0 && until <= entity.level().getGameTime()) {
            entity.getPersistentData().remove(KEY);
        } else {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Amount", amount);
            tag.putLong("Until", until);
            entity.getPersistentData().put(KEY, tag);
        }
        if (entity instanceof ServerPlayer player) Network.drowsy(player, amount, (int) Math.max(0, until - entity.level().getGameTime()));
    }

    /** 졸음을 쌓는다. 이번에 잠들었으면 true */
    static boolean gain(LivingEntity victim, int amount) {
        if (isAsleep(victim) || victim.isInWaterRainOrBubble()) return false;
        int now = Math.min(FULL, amount(victim) + amount);
        if (now < FULL || !CrowdControl.claimBind(victim)) {
            // 막 풀려나 잠들 수 없는 동안에는 가득 차기 직전에서 멈춘다.
            set(victim, Math.min(now, FULL - 1), 0);
            return false;
        }
        victim.stopUsingItem();
        set(victim, 0, victim.level().getGameTime() + SLEEP_TICKS);
        ModSounds.playAt(victim.level(), victim.position(), ModSounds.SLEEP_FALL, 1, 1);
        return true;
    }

    private static void wake(LivingEntity entity) {
        if (data(entity).getLong("Until") > 0) ModSounds.playAt(entity.level(), entity.position(), ModSounds.SLEEP_WAKE, 1, 1);
        set(entity, 0, 0);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !entity.getPersistentData().contains(KEY)) return;
        if (entity.isInWaterRainOrBubble()) {
            wake(entity);
        } else if (isAsleep(entity)) {
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
            }
            if (entity.tickCount % 10 == 0) level.sendParticles(ParticleTypes.ENCHANT, entity.getX(), entity.getEyeY() + 0.5, entity.getZ(), 5, 0.2, 0.2, 0.2, 0.2);
        } else if (data(entity).getLong("Until") > 0) {
            wake(entity);
        } else if (entity.tickCount % 5 == 0) {
            set(entity, amount(entity) - 5 * FADE_PER_TICK, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getAmount() > 0 && isAsleep(entity)) wake(entity);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getDirectEntity();
        if (attacker instanceof Mob && !attacker.level().isClientSide && isAsleep(attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && isAsleep(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent event) {
        if (event.isCancelable() && !event.getEntity().level().isClientSide && isAsleep(event.getEntity())) event.setCanceled(true);
    }
}
