package levelzombies.relic;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.myth.HadesScythe;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythGear;
import levelzombies.myth.Revenant;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 부하와 분신의 싸움 규칙, 유물과 영혼이 맞고 때릴 때 하는 일 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class RelicEvents {
    private RelicEvents() {
    }

    /** 레벨이 없는 유물의 피해 */
    public static boolean strike(Player player, LivingEntity victim, float damage) {
        victim.invulnerableTime = 0;
        return victim.hurt(new EntityDamageSource("levelzombies.relic", player), damage);
    }

    /** 부하가 쏜 것과 터뜨린 것은 같은 편을 다치게 하지 않는다. */
    private static boolean isSpared(Friend attacker, Entity victim) {
        return victim instanceof Friend || victim instanceof Revenant || victim instanceof LivingEntity living && !attacker.isPrey(living);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Friend friend && isSpared(friend, victim)) {
            event.setCanceled(true);
            return;
        }
        if (!(victim instanceof Player player) || attacker == null || attacker == player || event.getSource().isBypassInvul()) return;
        // 방패나 무적으로 이미 막은 공격까지 피하지는 않는다.
        if (player.invulnerableTime <= 10 && !player.isDamageSourceBlocked(event.getSource()) && !player.getAbilities().invulnerable && JackMask.dodge(player, attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getEntity().level.isClientSide || !(event.getProjectile().getOwner() instanceof Friend friend)) return;
        if (event.getRayTraceResult() instanceof EntityHitResult hit && isSpared(friend, hit.getEntity())) event.setCanceled(true);
    }

    /** 부하의 불덩이와 해골이 블록을 태우거나 부수지 않는다. */
    @SubscribeEvent
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity() instanceof Friend) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide) return;
        Entity attacker = event.getSource().getEntity(), direct = event.getSource().getDirectEntity();
        if (attacker instanceof Follower follower && direct instanceof Projectile) {
            if (follower.owner() != null) victim.setLastHurtByPlayer(follower.owner());
            event.setAmount(follower.power() * (direct instanceof SmallFireball ? 0.6F : 1));
            if (direct instanceof ThrownTrident) follower.skills.onTridentHit(victim);
        }
        if (victim instanceof Follower follower && attacker instanceof LivingEntity living && direct == attacker) follower.skills.onHurtBy(living);
        if (victim instanceof Player player && attacker instanceof LivingEntity living) JackMask.steal(player, living);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !(victim instanceof Enemy) || event.getAmount() <= 0) return;
        if (event.getSource().getEntity() instanceof Player player) {
            ItemStack weapon = MythEvents.weaponOf(event.getSource());
            if (!weapon.isEmpty()) SoulPowers.onHit(player, weapon, victim);
        } else if (event.getSource().getEntity() instanceof JackClone clone && clone.owner() != null) {
            ItemStack mask = JackMask.worn(clone.owner());
            if (!mask.isEmpty()) MythGear.addExperience(clone.owner(), mask, Math.min(event.getAmount(), victim.getHealth()));
        }
    }

    // ---- 죽음 ----

    /** 죽음을 막는 것은 모두 여기에서 차례로 본다. 죽음을 세는 곳(LOW, LOWEST)보다 먼저여야 살아난 사람을 죽은 것으로 치지 않는다. */
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof Player player) || player.level.isClientSide || event.getSource().isBypassInvul()) return;
        if (FollowerSkills.pray(player) || JackMask.encore(player) || HadesScythe.endure(player)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !(victim instanceof Enemy) || victim instanceof Revenant) return;
        // 끝없이 불러낼 수 있는 소환수로는 크지 않는다.
        ZombieData data = ZombieData.ready(victim);
        boolean empty = data != null && (data.isMinion() || data.decoy() > 0);
        Entity killer = event.getSource().getEntity();
        if (killer instanceof Follower follower && follower.owner() != null) {
            if (!empty) Crown.reward(follower.owner(), follower, victim);
            follower.skills.onKill(follower.owner(), victim);
        } else if (killer instanceof Player player && !empty) {
            ItemStack mask = JackMask.worn(player);
            if (!mask.isEmpty()) MythGear.addExperience(player, mask, Math.min(100, victim.getMaxHealth() / 2));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level.isClientSide && !JackMask.worn(event.player).isEmpty()) JackMask.onTick(event.player);
    }
}
