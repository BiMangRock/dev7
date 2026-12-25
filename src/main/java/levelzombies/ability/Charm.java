package levelzombies.ability;

import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/** [아프로디테의 힘] 주변 동물과 골렘을 홀려 플레이어를 공격하게 한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Charm {
    private static final String CHARM = "LevelZombiesCharm";
    private static final String LAST_PUSH = "LevelZombiesCharmPush";
    private static final String WEAKENED = "LevelZombiesEnthralled";
    private static final double RANGE = 10;
    private static final double GIVE_UP_RANGE = 32;
    private static final int MAX_AROUND_PLAYER = 8;
    private static final int WEAKEN_TICKS = 100;

    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1, 0.45F, 0.7F), 1);

    /** 지금 넣는 공격은 밀치지 않는다. */
    private static boolean withoutPush;

    private Charm() {
    }

    static boolean isCharmed(Entity entity) {
        return entity.getPersistentData().contains(CHARM);
    }

    /** 홀릴 몹이 없으면 플레이어가 이 좀비에게 주는 피해가 줄어든다. */
    static void cast(Zombie zombie, Player player, int lv) {
        long now = zombie.level.getGameTime();
        List<Mob> found = zombie.level.getEntitiesOfClass(Mob.class, zombie.getBoundingBox().inflate(RANGE),
                mob -> canCharm(mob) && mob.distanceToSqr(zombie) <= RANGE * RANGE);
        found.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
        long around = zombie.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(GIVE_UP_RANGE), Charm::isCharmed).size();
        long left = Math.min(1 + lv, MAX_AROUND_PLAYER - around);
        int golems = lv >= 4 ? 2 : 1;
        boolean any = false;
        for (Mob mob : found) {
            if (left <= 0) break;
            if (mob instanceof IronGolem && golems-- <= 0) continue;
            CompoundTag tag = new CompoundTag();
            tag.putLong("Until", now + (4 + lv) * 20L);
            tag.putUUID("Zombie", zombie.getUUID());
            tag.putUUID("Player", player.getUUID());
            mob.getPersistentData().put(CHARM, tag);
            left--;
            any = true;
        }
        if (any) {
            for (Zombie other : zombie.level.getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(GIVE_UP_RANGE))) {
                if (other.getTarget() != null && isCharmed(other.getTarget())) other.setTarget(null);
            }
        } else {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Until", now + WEAKEN_TICKS);
            tag.putUUID("Zombie", zombie.getUUID());
            tag.putFloat("Reduction", 0.25F + 0.05F * lv);
            player.getPersistentData().put(WEAKENED, tag);
            ((ServerLevel) player.level).sendParticles(ParticleTypes.HEART, player.getX(), player.getY(1), player.getZ(), 5, 0.4, 0.3, 0.4, 0);
        }
    }

    /** 이 공격자가 이 좀비에게 주는 피해가 줄어드는 비율 */
    static float reduction(Entity attacker, Zombie zombie) {
        CompoundTag tag = attacker.getPersistentData().getCompound(WEAKENED);
        boolean active = zombie.level.getGameTime() < tag.getLong("Until") && tag.getUUID("Zombie").equals(zombie.getUUID());
        return active ? tag.getFloat("Reduction") : 0;
    }

    private static boolean canCharm(Mob mob) {
        boolean kind = mob instanceof Cow || mob instanceof Pig || mob instanceof Sheep || mob instanceof Chicken
                || mob instanceof AbstractHorse || mob instanceof Goat || mob instanceof Bee || mob instanceof Wolf
                || mob instanceof IronGolem;
        return kind && !(mob instanceof Enemy) && mob.isAlive() && !mob.isBaby() && !mob.isNoAi() && !mob.isVehicle()
                && !mob.isPassenger() && !isCharmed(mob) && !Revenge.isRevenge(mob);
    }

    // ---- 홀린 동안의 행동 ----

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level instanceof ServerLevel level) || !isCharmed(mob)) return;
        CompoundTag tag = mob.getPersistentData().getCompound(CHARM);
        Player player = level.getPlayerByUUID(tag.getUUID("Player"));
        boolean over = level.getGameTime() >= tag.getLong("Until")
                || !(level.getEntity(tag.getUUID("Zombie")) instanceof Zombie zombie) || !zombie.isAlive()
                || player == null || !player.isAlive() || !Sides.isFoe(player)
                || player.distanceToSqr(mob) > GIVE_UP_RANGE * GIVE_UP_RANGE;
        if (over) {
            release(mob);
            return;
        }
        // 원래 하던 행동을 멈춘다. 게임이 몇 틱마다 다시 켜므로 끝나면 저절로 돌아온다.
        for (Goal.Flag flag : Goal.Flag.values()) {
            mob.goalSelector.disableControlFlag(flag);
            mob.targetSelector.disableControlFlag(flag);
        }
        mob.getLookControl().setLookAt(player, 30, 30);
        if (mob.tickCount % 5 == 0) mob.getNavigation().moveTo(player, speed(mob));
        if (mob.tickCount % 10 == 0) {
            level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY(1) + 0.4, mob.getZ(), 1, 0.2, 0.1, 0.2, 0);
            level.sendParticles(PINK, mob.getX(), mob.getY(0.6), mob.getZ(), 4, 0.4, 0.4, 0.4, 0);
        }
        double reach = mob.getBbWidth() + player.getBbWidth() + 0.6;
        if (mob.distanceToSqr(player) > reach * reach || level.getGameTime() < tag.getLong("NextHit") || CrowdControl.isStunned(mob)) return;
        tag.putLong("NextHit", level.getGameTime() + 20);
        attack(mob, player, level.getGameTime());
    }

    /** 다리 빠르기가 달라도 달리는 플레이어를 겨우 쫓아올 만큼 */
    private static double speed(Mob mob) {
        return mob instanceof AbstractHorse || mob instanceof IronGolem || mob instanceof Wolf ? 1.2 : 1.5;
    }

    private static void attack(Mob mob, Player player, long now) {
        // 여럿이 있어도 밀쳐지는 것은 1초에 한 번까지다.
        withoutPush = now - player.getPersistentData().getLong(LAST_PUSH) < 20;
        try {
            boolean hit;
            float push = 0;
            if (mob instanceof IronGolem || mob instanceof Wolf) {
                hit = mob.doHurtTarget(player);
            } else {
                mob.swing(InteractionHand.MAIN_HAND);
                hit = player.hurt(DamageSource.mobAttack(mob), damage(mob));
                push = mob instanceof Goat ? 1.5F : mob instanceof Cow || mob instanceof Pig || mob instanceof AbstractHorse ? 0.6F : 0;
            }
            if (!hit) return;
            if (mob instanceof Bee) player.addEffect(new MobEffectInstance(MobEffects.POISON, 60), mob);
            if (push > 0) player.knockback(push, mob.getX() - player.getX(), mob.getZ() - player.getZ());
            if (!withoutPush) player.getPersistentData().putLong(LAST_PUSH, now);
        } finally {
            withoutPush = false;
        }
    }

    private static float damage(Mob mob) {
        if (mob instanceof AbstractHorse) return 4;
        if (mob instanceof Cow) return 3;
        return mob instanceof Chicken ? 1 : 2;
    }

    private static void release(Mob mob) {
        mob.getPersistentData().remove(CHARM);
        mob.getNavigation().stop();
        mob.setTarget(null);
        if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
    }

    // ---- 피해 규칙 ----

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (withoutPush) event.setCanceled(true);
    }

    /** 길들인 동물은 주인 편이었으므로 절반만 아프다. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && isCharmed(attacker) && isTamed(living)) event.setAmount(event.getAmount() / 2);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntityLiving();
        Entity attacker = event.getSource().getEntity();
        if (victim.level.isClientSide || attacker == null) return;
        // 매혹 중인 내 동물은 플레이어의 공격으로 죽지 않는다.
        if (isCharmed(victim) && attacker instanceof Player && (isTamed(victim) || victim.hasCustomName())) {
            event.setAmount(Math.min(event.getAmount(), Math.max(0, victim.getHealth() - 1)));
        }
        if (isCharmed(attacker) && event.getAmount() > 0) {
            Entity zombie = ((ServerLevel) victim.level).getEntity(attacker.getPersistentData().getCompound(CHARM).getUUID("Zombie"));
            ZombieData data = ZombieData.ready(zombie);
            if (data != null) Growth.addExperience((Zombie) zombie, data, Math.min(event.getAmount(), victim.getHealth()) / 2);
        }
    }

    private static boolean isTamed(LivingEntity entity) {
        return entity instanceof TamableAnimal pet && pet.isTame() || entity instanceof AbstractHorse horse && horse.isTamed();
    }

    /** 좀비들은 홀린 몹을 공격하지 않는다. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof Zombie && !event.getEntity().level.isClientSide && isCharmed(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingSetAttackTargetEvent event) {
        if (event.getTarget() != null && event.getEntity() instanceof Zombie zombie && isCharmed(event.getTarget())) zombie.setTarget(null);
    }
}
