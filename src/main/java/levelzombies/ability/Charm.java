package levelzombies.ability;

import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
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
    private static final double SEARCH_RANGE = 48;
    /** 한 좀비가 홀린 몹과 한 플레이어 주변의 홀린 몹은 각각 이만큼까지 */
    private static final int MAX_CHARMED = 10;
    private static final int FREED_TICKS = 200;
    private static final String FREED = "LevelZombiesFreed";
    private static final double SHIELD_RANGE = 3;
    private static final DamageSource SHIELD = new DamageSource("levelzombies.shield").bypassArmor();
    private static final int WEAKEN_TICKS = 100;

    static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1, 0.45F, 0.7F), 1);

    /** 지금 넣는 공격은 밀치지 않는다. */
    private static boolean withoutPush;

    private Charm() {
    }

    static boolean isCharmed(Entity entity) {
        return entity.getPersistentData().contains(CHARM);
    }

    private static boolean isCharmedBy(Entity entity, Zombie zombie) {
        return isCharmed(entity) && entity.getPersistentData().getCompound(CHARM).getUUID("Zombie").equals(zombie.getUUID());
    }

    private static List<Mob> charmedBy(Zombie zombie) {
        return zombie.level.getEntitiesOfClass(Mob.class, zombie.getBoundingBox().inflate(SEARCH_RANGE), mob -> isCharmedBy(mob, zombie));
    }

    /** 때렸을 때. 홀릴 몹이 없으면 플레이어가 이 좀비에게 주는 피해가 줄어든다. */
    static void cast(Zombie zombie, ZombieData data, Player player) {
        int lv = data.level(MythicAbilities.APHRODITE);
        zombie.playSound(ModSounds.CHARM, 1, 1);
        if (charmAll(zombie, data, player, zombie.position(), RANGE, 1 + lv)) return;
        CompoundTag tag = new CompoundTag();
        tag.putLong("Until", zombie.level.getGameTime() + WEAKEN_TICKS);
        tag.putUUID("Zombie", zombie.getUUID());
        tag.putFloat("Reduction", 0.25F + 0.05F * lv);
        player.getPersistentData().put(WEAKENED, tag);
        ((ServerLevel) player.level).sendParticles(ParticleTypes.HEART, player.getX(), player.getY(1), player.getZ(), 5, 0.4, 0.3, 0.4, 0);
    }

    /** [범위 매혹] 원 안의 몹을 모두 */
    static void castAt(Zombie zombie, ZombieData data, Player player, Vec3 center, double radius) {
        charmAll(zombie, data, player, center, radius, MAX_CHARMED);
        ModSounds.playAt(zombie.level, center, ModSounds.CHARM_WIDE, 2, 1);
        ((ServerLevel) zombie.level).sendParticles(ParticleTypes.HEART, center.x, center.y + 1, center.z, 30, radius / 2, 0.5, radius / 2, 0);
    }

    /** [범위 매혹]의 원을 놓을 자리. 홀릴 수 있는 몹이 가장 많이 들어가는 곳이고, 골렘은 셋으로 친다. */
    @Nullable
    static Vec3 bestCenter(Zombie zombie, double radius) {
        List<Mob> mobs = zombie.level.getEntitiesOfClass(Mob.class, zombie.getBoundingBox().inflate(16), Charm::canCharm);
        Mob best = null;
        int most = 0;
        for (Mob center : mobs.subList(0, Math.min(24, mobs.size()))) {
            int count = mobs.stream().filter(mob -> mob.distanceToSqr(center) <= radius * radius)
                    .mapToInt(mob -> mob instanceof IronGolem ? 3 : 1).sum();
            if (count <= most) continue;
            most = count;
            best = center;
        }
        return best == null ? null : best.position();
    }

    private static boolean charmAll(Zombie zombie, ZombieData data, Player player, Vec3 center, double range, int limit) {
        int lv = data.level(MythicAbilities.APHRODITE);
        List<Mob> owned = charmedBy(zombie);
        int left = Math.min(limit, Math.min(MAX_CHARMED - owned.size(), MAX_CHARMED - countAround(player)));
        long golems = (lv >= 4 ? 2 : 1) - owned.stream().filter(mob -> mob instanceof IronGolem).count();
        List<Mob> found = zombie.level.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(range),
                mob -> canCharm(mob) && mob.distanceToSqr(center) <= range * range);
        // 철골렘을 가장 먼저 빼앗는다.
        found.sort(Comparator.comparing((Mob mob) -> !(mob instanceof IronGolem)).thenComparingDouble(mob -> mob.distanceToSqr(player)));
        boolean any = false;
        for (Mob mob : found) {
            if (left <= 0) break;
            boolean golem = mob instanceof IronGolem;
            if (golem && golems-- <= 0) continue;
            charm(mob, zombie, player, zombie.level.getGameTime() + (4 + lv) * 20L, golem && lv >= 5, false);
            left--;
            any = true;
        }
        if (!any) return false;
        for (Zombie other : zombie.level.getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(GIVE_UP_RANGE))) {
            if (other.getTarget() != null && isCharmed(other.getTarget())) other.setTarget(null);
        }
        return true;
    }

    private static int countAround(Player player) {
        return player.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(GIVE_UP_RANGE), Charm::isCharmed).size();
    }

    /** stolen이면 그 좀비가 죽을 때까지 풀리지 않는다. infected는 다른 동물에게서 옮은 것 */
    private static void charm(Mob mob, Zombie zombie, Player player, long until, boolean stolen, boolean infected) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Until", until);
        tag.putUUID("Zombie", zombie.getUUID());
        tag.putUUID("Player", player.getUUID());
        tag.putBoolean("Stolen", stolen);
        tag.putBoolean("Infected", infected);
        mob.getPersistentData().put(CHARM, tag);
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
                && !mob.isPassenger() && !isCharmed(mob) && !Revenge.isRevenge(mob)
                && mob.level.getGameTime() >= mob.getPersistentData().getLong(FREED);
    }

    // ---- 홀린 동안의 행동 ----

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level instanceof ServerLevel level) || !isCharmed(mob)) return;
        CompoundTag tag = mob.getPersistentData().getCompound(CHARM);
        Zombie zombie = level.getEntity(tag.getUUID("Zombie")) instanceof Zombie found && found.isAlive() ? found : null;
        ZombieData data = ZombieData.ready(zombie);
        boolean stolen = tag.getBoolean("Stolen");
        if (data == null || !stolen && level.getGameTime() >= tag.getLong("Until")) {
            release(mob);
            return;
        }
        Player player = level.getPlayerByUUID(tag.getUUID("Player"));
        if (!isPrey(player, mob)) {
            player = stolen ? level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), GIVE_UP_RANGE, other -> isPrey((Player) other, mob)) : null;
            if (player == null && !stolen) {
                release(mob);
                return;
            }
            if (player != null) tag.putUUID("Player", player.getUUID());
        }
        // 원래 하던 행동을 멈춘다. 게임이 몇 틱마다 다시 켜므로 끝나면 저절로 돌아온다.
        for (Goal.Flag flag : Goal.Flag.values()) {
            mob.goalSelector.disableControlFlag(flag);
            mob.targetSelector.disableControlFlag(flag);
        }
        if (mob.tickCount % 10 == 0) {
            level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY(1) + 0.4, mob.getZ(), 1, 0.2, 0.1, 0.2, 0);
            level.sendParticles(PINK, mob.getX(), mob.getY(0.6), mob.getZ(), 4, 0.4, 0.4, 0.4, 0);
        }
        if (player == null) {
            // 빼앗긴 골렘은 싸울 상대가 없으면 좀비를 따라다닌다.
            if (mob.tickCount % 10 == 0 && mob.distanceToSqr(zombie) > 36) mob.getNavigation().moveTo(zombie, 1);
            return;
        }
        if (mob.tickCount % 10 == 0 && !tag.getBoolean("Infected")) infect(mob, zombie, player, tag.getLong("Until"));
        if (mob.tickCount % 20 == 0) chooseGuard(mob, zombie, data);
        mob.getLookControl().setLookAt(player, 30, 30);
        if (data.guard == mob) {
            Vec3 front = zombie.position().add(player.position().subtract(zombie.position()).multiply(1, 0, 1).normalize().scale(1.3));
            if (mob.tickCount % 3 == 0) mob.getNavigation().moveTo(front.x, front.y, front.z, speed(mob) * 1.2);
        } else if (mob.tickCount % 5 == 0) {
            mob.getNavigation().moveTo(player, speed(mob));
        }
        double reach = mob.getBbWidth() + player.getBbWidth() + 0.6;
        if (mob.distanceToSqr(player) > reach * reach || level.getGameTime() < tag.getLong("NextHit") || CrowdControl.isStunned(mob)) return;
        tag.putLong("NextHit", level.getGameTime() + 20);
        attack(mob, player, level.getGameTime());
    }

    private static boolean isPrey(@Nullable Player player, Mob mob) {
        return player != null && player.isAlive() && Sides.isFoe(player) && player.distanceToSqr(mob) <= GIVE_UP_RANGE * GIVE_UP_RANGE;
    }

    /** [전염되는 사랑] 옆을 지나는 동물을 들이받아 함께 홀린다. 옮은 동물은 다시 옮기지 않는다. */
    private static void infect(Mob mob, Zombie zombie, Player player, long until) {
        if (mob instanceof IronGolem) return;
        List<Mob> near = mob.level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(1), other -> !(other instanceof IronGolem) && canCharm(other));
        if (near.isEmpty() || charmedBy(zombie).size() >= MAX_CHARMED || countAround(player) >= MAX_CHARMED) return;
        mob.swing(InteractionHand.MAIN_HAND);
        charm(near.get(0), zombie, player, until, false, true);
    }

    /** [사랑의 방패] 둘 이상 홀렸으면 한 마리가 좀비 앞을 막는다. 플레이어의 동물은 방패로 쓰지 않는다. */
    private static void chooseGuard(Mob mob, Zombie zombie, ZombieData data) {
        if (data.guard != null && data.guard.isAlive() && isCharmedBy(data.guard, zombie)) return;
        data.guard = mob instanceof IronGolem || isProtected(mob) || charmedBy(zombie).size() < 2 ? null : mob;
    }

    /** 앞을 막은 동물이 대신 맞고, 좀비가 받을 피해를 돌려준다. */
    static float shield(Zombie zombie, ZombieData data, DamageSource source, float damage) {
        Mob guard = data.guard;
        if (guard == null || source.getEntity() == null || source.isBypassInvul()) return damage;
        if (!guard.isAlive() || !isCharmedBy(guard, zombie) || guard.distanceToSqr(zombie) > SHIELD_RANGE * SHIELD_RANGE) return damage;
        float moved = Math.min(damage, guard.getHealth());
        guard.invulnerableTime = 0;
        guard.hurt(SHIELD, moved);
        return damage - moved;
    }

    private static boolean isProtected(LivingEntity entity) {
        return isTamed(entity) || entity.hasCustomName();
    }

    /** 골렘에게 철괴를, 동물에게 좋아하는 먹이를 주면 바로 풀리고 10초 동안 다시 홀리지 않는다. */
    @SubscribeEvent
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Mob mob) || mob.level.isClientSide || !isCharmed(mob)) return;
        ItemStack stack = event.getItemStack();
        boolean gift = mob instanceof IronGolem ? stack.is(Items.IRON_INGOT) : mob instanceof Animal animal && animal.isFood(stack);
        if (!gift) return;
        if (!event.getPlayer().getAbilities().instabuild) stack.shrink(1);
        mob.getPersistentData().putLong(FREED, mob.level.getGameTime() + FREED_TICKS);
        release(mob);
        ((ServerLevel) mob.level).sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY(0.7), mob.getZ(), 15, 0.5, 0.5, 0.5, 0);
        mob.playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.6F);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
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
        if (isCharmed(victim) && attacker instanceof Player && isProtected(victim)) {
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
