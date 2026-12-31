package levelzombies.ability;

import levelzombies.Harm;
import levelzombies.ModSounds;
import java.util.List;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 피해를 주고받을 때 능력이 끼어드는 순서를 정한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class AbilityEvents {
    private static final float MAX_REDUCTION = 0.8F;
    private static final double MAX_GUARD_RANGE = 8;

    private AbilityEvents() {
    }

    /** 방어구를 계산하기 전 */
    @SubscribeEvent
    public static void beforeArmor(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getAmount() > 0 && event.getSource().getEntity() instanceof Zombie attacker && Sides.isDirectHit(event.getSource(), attacker)) {
            ZombieData attackerData = ZombieData.ready(attacker);
            if (attackerData != null) {
                attackerData.forEachAbility((ability, lv) ->
                        event.setAmount(event.getAmount() * ability.damageMultiplier(victim, lv)));
                if (!Shots.isRepeating()) {
                    attackerData.forEachAbility((ability, lv) -> event.setAmount(event.getAmount() + ability.bonusDamage(lv)));
                }
            }
        }
        ZombieData data = ZombieData.ready(victim);
        if (data != null && !Harm.isAbsolute(event.getSource())) {
            float[] taken = {1 - guard((Zombie) victim)};
            data.forEachAbility((ability, lv) -> taken[0] *= ability.hurtMultiplier((Zombie) victim, event.getSource(), lv));
            event.setAmount(event.getAmount() * Math.max(1 - MAX_REDUCTION, taken[0]));
        }
    }

    /** 주변 수호자 중 가장 높은 하나의 피해 감소 */
    private static float guard(Zombie zombie) {
        ZombieData own = ZombieData.ready(zombie);
        // [철벽 대형]과 겹치지 않고 높은 쪽만
        float[] best = {own == null ? 0 : 0.05F * own.formation};
        Zombie[] guardian = {null};
        Nearby.zombies(zombie, MAX_GUARD_RANGE, (other, data) -> {
            int lv = data.level(MidAbilities.GUARDIAN);
            if (lv > 0 && other.distanceToSqr(zombie) <= (3 + lv) * (3 + lv) && 0.05F + 0.05F * lv > best[0]) {
                best[0] = 0.05F + 0.05F * lv;
                guardian[0] = other;
            }
        });
        if (guardian[0] != null) {
            Stage.show(Scene.GUARDED, zombie, guardian[0], 0, 0, List.of());
            ModSounds.playRarely(guardian[0], ModSounds.GUARD, 20, 0.7F, 1);
        }
        return best[0];
    }

    /** 방어구 계산이 끝나고 체력이 깎이기 전. 때린 쪽의 경험치 계산(LOW)보다 먼저다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void afterArmor(LivingDamageEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null || event.getAmount() <= 0) return;
        Zombie zombie = (Zombie) event.getEntity();
        float left = Charm.shield(zombie, data, event.getSource(), event.getAmount());
        float damage = Minions.sacrifice(zombie, data, event.getSource(), left);
        if (damage <= 0) {
            event.setAmount(0);
            return;
        }
        event.setAmount(Healing.absorb(zombie, data, damage));
        data.forEachAbility((ability, lv) -> ability.onHurt(zombie, data, event.getSource(), damage, lv));
        SpecialGoals.onHurt(zombie, data, event.getSource());
    }

    /** [하데스의 힘] 다른 처리(보상, 분열, 폭발)보다 먼저 죽음을 막는다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeDeath(LivingDeathEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null && !event.getEntity().level().isClientSide
                && MythicAbilities.cheatDeath((Zombie) event.getEntity(), data, event.getSource())) event.setCanceled(true);
    }

    /** 쓰러져 있는 동안은 피해를 받지 않는다. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null && data.fallenUntil() > 0 && !Harm.isAbsolute(event.getSource())) event.setCanceled(true);
        if (data != null && Treasure.isInside(data) && !Harm.isAbsolute(event.getSource())) event.setCanceled(true);
        // 4단계까지의 분신은 때리는 시늉만 한다.
        ZombieData attacker = ZombieData.ready(event.getSource().getEntity());
        if (attacker != null && attacker.decoy() > 0 && attacker.decoy() < 5) event.setCanceled(true);
    }

    /** 분신은 한 대만 맞아도 사라진다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDecoyHurt(LivingHurtEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null || data.decoy() == 0 || event.getAmount() <= 0) return;
        event.setCanceled(true);
        TickEndQueue.add(() -> Minions.vanish((Zombie) event.getEntity(), data));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        // 부른 좀비를 따라 쓰러지는 소환수는 죽을 때의 능력이 발동하지 않는다.
        if (data == null || data.collapsed) return;
        data.forEachAbility((ability, lv) -> ability.onDeath((Zombie) event.getEntity(), lv));
        Minions.harvest((Zombie) event.getEntity(), data);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null) return;
        boolean safe = event.getEntity().level().getGameTime() < data.safeFallUntil || data.level(HighAbilities.FLYING) > 0;
        if (!safe) return;
        event.setCanceled(true);
        if (event.getDistance() <= 1.5F) return;
        Stage.show(Scene.LANDED, event.getEntity());
        ModSounds.playRarely(event.getEntity(), ModSounds.SOFT_LAND, 20, 0.7F, 1);
    }

    /** 철골렘이 [투명한], [은신] 좀비를 늦게 알아챈다. */
    @SubscribeEvent
    public static void onSight(LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getLookingEntity() instanceof AbstractGolem golem)) return;
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null) event.modifyVisibility(HighAbilities.golemSight(data, golem.getAttributeValue(Attributes.FOLLOW_RANGE)));
    }
}
