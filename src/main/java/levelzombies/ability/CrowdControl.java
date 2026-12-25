package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.net.Network;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** 기절, 끌림, 느려짐이 한꺼번에 몰려 아무것도 못 하게 되는 일을 막는 공통 규칙 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class CrowdControl {
    private static final String KEY = "LevelZombiesControl";
    private static final int STUN_IMMUNE_TICKS = 160;
    private static final int PULL_IMMUNE_TICKS = 40;
    /** 이동 속도는 아무리 느려져도 40%가 남는다. */
    private static final double MIN_SPEED = 0.4;
    private static final UUID SPEED_ID = UUID.fromString("4c5a1c0f-6f3e-4b0e-8d43-1f5ff1a6c7d2");

    private CrowdControl() {
    }

    private static long get(Entity entity, String name) {
        return entity.getPersistentData().getCompound(KEY).getLong(name);
    }

    private static void set(Entity entity, String name, long value) {
        CompoundTag tag = entity.getPersistentData().getCompound(KEY);
        tag.putLong(name, value);
        entity.getPersistentData().put(KEY, tag);
    }

    // ---- 기절 ----

    public static boolean isStunned(Entity entity) {
        return entity.level.getGameTime() < get(entity, "StunUntil");
    }

    /** 한 번 걸리면 8초 동안 다시 안 걸리고, 끌려가는 중에는 걸리지 않는다. */
    public static boolean stun(LivingEntity victim, int ticks) {
        long now = victim.level.getGameTime();
        if (now < get(victim, "StunImmuneUntil") || isPulled(victim)) return false;
        set(victim, "StunImmuneUntil", now + STUN_IMMUNE_TICKS);
        hold(victim, ticks);
        victim.stopUsingItem();
        if (victim instanceof ServerPlayer player) Network.stun(player, ticks);
        return true;
    }

    /** 발을 묶거나 물거나 매혹해도 되는가. 되면 기절과 같은 8초 면역을 함께 쓴다. */
    public static boolean claimBind(LivingEntity victim) {
        long now = victim.level.getGameTime();
        if (now < get(victim, "StunImmuneUntil") || isPulled(victim)) return false;
        set(victim, "StunImmuneUntil", now + STUN_IMMUNE_TICKS);
        return true;
    }

    /** 면역과 상관없이 그 시간 동안 움직이지 못하게 한다. */
    public static void hold(LivingEntity entity, int ticks) {
        set(entity, "StunUntil", entity.level.getGameTime() + ticks);
    }

    // ---- 끌림 ----

    static boolean isPulled(Entity entity) {
        return entity.level.getGameTime() - get(entity, "PulledAt") <= 1;
    }

    /** 여럿이 동시에 써도 한 마리에게만 끌린다. */
    static boolean claimPull(Entity puller, LivingEntity victim) {
        long now = victim.level.getGameTime();
        if (now < get(victim, "StunUntil") + PULL_IMMUNE_TICKS) return false;
        if (isPulled(victim) && get(victim, "Puller") != puller.getId()) return false;
        set(victim, "PulledAt", now);
        set(victim, "Puller", puller.getId());
        return true;
    }

    /** 피할 수 없는 상태. 큰 공격은 풀릴 때까지 기다린다. */
    static boolean isHelpless(Entity entity) {
        return isStunned(entity) || isPulled(entity);
    }

    // ---- 느려짐 ----

    /** 이 모드가 느리게 만든 동안에만 속도 하한을 지킨다. 다른 원인의 감속은 건드리지 않는다. */
    public static void markSlowed(LivingEntity victim, int ticks) {
        set(victim, "SlowUntil", Math.max(get(victim, "SlowUntil"), victim.level.getGameTime() + ticks));
    }

    private static void limitSlow(LivingEntity victim) {
        AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean slowed = victim.level.getGameTime() < get(victim, "SlowUntil");
        AttributeModifier old = speed.getModifier(SPEED_ID);
        if (!slowed && old == null) return;
        double now = speed.getValue() / (old == null ? 1 : 1 + old.getAmount());
        double wanted = unslowed(speed) * MIN_SPEED;
        double boost = slowed && now > 0 && now < wanted ? wanted / now - 1 : 0;
        if (Math.abs(boost - (old == null ? 0 : old.getAmount())) < 0.001) return;
        speed.removeModifier(SPEED_ID);
        if (boost > 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "levelzombies", boost, Operation.MULTIPLY_TOTAL));
    }

    /** 느려지는 효과를 모두 뺀 속도 */
    private static double unslowed(AttributeInstance speed) {
        double base = speed.getBaseValue();
        for (AttributeModifier modifier : speed.getModifiers(Operation.ADDITION)) base += Math.max(0, modifier.getAmount());
        double value = base;
        for (AttributeModifier modifier : speed.getModifiers(Operation.MULTIPLY_BASE)) value += base * Math.max(0, modifier.getAmount());
        for (AttributeModifier modifier : speed.getModifiers(Operation.MULTIPLY_TOTAL)) {
            if (!modifier.getId().equals(SPEED_ID)) value *= 1 + Math.max(0, modifier.getAmount());
        }
        return value;
    }

    // ---- 적용 ----

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerLevel level) || !entity.getPersistentData().contains(KEY)) return;
        limitSlow(entity);
        if (!isStunned(entity)) return;
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(new Vec3(0, Math.min(0, mob.getDeltaMovement().y), 0));
        }
        if (entity.tickCount % 4 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    entity.getX(), entity.getY(0.6), entity.getZ(), 4, 0.3, 0.5, 0.3, 0);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getDirectEntity();
        if (attacker instanceof LivingEntity && !attacker.level.isClientSide && isStunned(attacker)
                && !Sides.isThorns(event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (!event.getPlayer().level.isClientSide && isStunned(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent event) {
        if (event.isCancelable() && !event.getPlayer().level.isClientSide && isStunned(event.getPlayer())) event.setCanceled(true);
    }
}
