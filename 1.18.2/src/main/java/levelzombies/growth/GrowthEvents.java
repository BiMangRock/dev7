package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.ability.Healing;
import levelzombies.ability.HighAbilities;
import levelzombies.ability.KindAbilities;
import levelzombies.ability.KindGoals;
import levelzombies.ability.Minions;
import levelzombies.ability.Motion;
import levelzombies.ability.Mount;
import levelzombies.ability.MythicAbilities;
import levelzombies.ability.Nyx;
import levelzombies.ability.Shots;
import levelzombies.ability.Sides;
import levelzombies.ability.SpecialAbilities;
import levelzombies.bounty.BountyEvents;
import levelzombies.data.KeptZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.data.ZombieDataProvider;
import levelzombies.enchant.GearEnchantments;
import levelzombies.net.GrimCue;
import levelzombies.net.Network;
import levelzombies.net.State;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class GrowthEvents {
    private GrowthEvents() {
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Zombie) {
            event.addCapability(LevelZombies.id("data"), new ZombieDataProvider());
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntity().level.isClientSide || !(event.getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.get(zombie);
        if (data == null || !zombie.isAlive()) return;
        if (!data.isReady()) {
            // 스폰 이벤트 때는 게임이 장비를 다 입히기 전일 수 있어서 첫 틱에 정한다.
            if (!ZombieData.isTarget(zombie)) return;
            Growth.initialize(zombie, data);
        }
        if (!data.refreshed) {
            // 저장된 수치에 최후의 발악이나 지휘관처럼 잠깐인 효과가 남아 있을 수 있다.
            data.refreshed = true;
            GearEnchantments.update(zombie, data);
            KindGoals.install(zombie, data);
            ZombieStats.refresh(zombie, data);
        }
        if (MythicAbilities.tickFallen(zombie, data)) {
            sync(zombie, data);
            return;
        }
        if (data.kind() == Kind.HORSEMAN) Mount.onTick(zombie, data);
        data.forEachAbility((ability, lv) -> ability.onTick(zombie, data, lv));
        SpecialAbilities.tickCast(zombie, data);
        if (zombie.tickCount % 20 == 0) {
            data.forEachAbility((ability, lv) -> ability.onSecond(zombie, data, lv));
            Healing.onSecond(zombie, data);
            HighAbilities.updateCommand(zombie, data);
            Nyx.onSecond(zombie, data);
            if (data.expireCopied(zombie.level.getGameTime())) {
                GrimCue.COPY_END.show(zombie, null, 0, 0);
                ZombieStats.refresh(zombie, data);
            }
            if (data.expireBoosts(zombie.level.getGameTime())) ZombieStats.refresh(zombie, data);
            Devouring.guide(zombie, data);
            Minions.onSecond(zombie, data);
            BountyEvents.onSecond(zombie, data);
        }
        if (zombie.tickCount % 4 == 0) BountyEvents.updateBar(zombie, data);
        Motion.onTick(zombie, data);
        sync(zombie, data);
    }

    private static void sync(Zombie zombie, ZombieData data) {
        if (zombie.tickCount % 2 == 0) {
            Set<State> states = State.of(data);
            boolean counting = data.kind() == Kind.NECROMANCER && zombie.tickCount % 20 == 0;
            int minions = counting ? Minions.countOf(zombie) : data.minionCount;
            data.dirty |= !states.equals(data.states) || minions != data.minionCount;
            data.states = states;
            data.minionCount = minions;
        }
        if (!data.dirty) return;
        data.dirty = false;
        Network.sendToTracking(zombie, data);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        ZombieData data = ZombieData.ready(event.getTarget());
        if (data != null && event.getPlayer() instanceof ServerPlayer player) {
            Network.sendTo(player, (Zombie) event.getTarget(), data);
        }
    }

    /** 갑옷과 흡수 체력까지 계산한 뒤의 피해. 때린 좀비가 경험치를 얻는다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntityLiving();
        DamageSource source = event.getSource();
        if (victim.level.isClientSide || event.getAmount() <= 0) return;
        if (!(source.getEntity() instanceof Zombie zombie) || zombie == victim) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !zombie.isAlive()) return;

        float dealt = Math.min(event.getAmount(), victim.getHealth());
        if (Sides.isDirectHit(source, zombie) && !Shots.isRepeating()) {
            data.forEachAbility((ability, lv) -> ability.onHit(zombie, data, victim, dealt, lv));
        }
        // 잔혹함이 있으면 같은 편에게서도 절반을 얻는다.
        boolean ally = Sides.isAlly(victim);
        if (!ally || data.level(KindAbilities.CRUELTY) > 0) Growth.addExperience(zombie, data, ally ? dealt / 2 : dealt);
    }

    /** 최대 체력이 1024를 넘어야 하는 좀비는 넘는 비율만큼 덜 아프다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void scaleDamage(LivingDamageEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null) event.setAmount(event.getAmount() / data.healthScale());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void scaleHeal(LivingHealEvent event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data != null) event.setAmount(event.getAmount() / data.healthScale());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim.level.isClientSide || !(event.getSource().getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !zombie.isAlive() || Sides.isAlly(victim)) return;
        float[] bonus = {0};
        data.forEachAbility((ability, lv) -> {
            bonus[0] += ability.killExperience(victim, lv);
            ability.onKill(zombie, data, victim, lv);
        });
        Growth.addExperience(zombie, data, bonus[0]);
    }

    /** 물에 빠진 좀비가 드라운드로 변해도 등급과 능력을 이어받는다. */
    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Post event) {
        // 변하기 전의 좀비는 이미 없어져서, 붙어 있던 정보를 잠깐 되살려야 읽을 수 있다.
        event.getEntity().reviveCaps();
        ZombieData from = ZombieData.ready(event.getEntity());
        event.getEntity().invalidateCaps();
        if (from == null || !(event.getOutcome() instanceof Zombie to) || !ZombieData.isTarget(to)) return;
        ZombieData data = ZombieData.get(to);
        float ratio = event.getEntityLiving().getHealth() / event.getEntityLiving().getMaxHealth();
        data.load(from.save());
        from.stomach().empty();
        ZombieStats.refresh(to, data);
        to.setHealth(to.getMaxHealth() * ratio);
        Minions.relinkTwin(to, data);
        Minions.relinkSummons(event.getEntity().getUUID(), to);
        KeptZombies.get(to.getServer()).update(to, data);
    }

    @SubscribeEvent
    public static void onDespawn(LivingSpawnEvent.AllowDespawn event) {
        ZombieData data = ZombieData.ready(event.getEntity());
        if (data == null || data.level() < KeptZombies.MIN_LEVEL) return;
        if (KeptZombies.get(event.getEntity().getServer()).isKept(event.getEntity().getUUID())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        Entity entity = event.getEntity();
        if (event.getWorld().isClientSide || !(entity instanceof Zombie)) return;
        // 청크가 꺼진 것뿐이면 순위에 그대로 둔다.
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) {
            KeptZombies.get(entity.getServer()).remove(entity.getUUID());
        }
    }
}
