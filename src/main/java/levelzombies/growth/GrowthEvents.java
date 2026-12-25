package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.data.KeptZombies;
import levelzombies.data.ZombieData;
import levelzombies.data.ZombieDataProvider;
import levelzombies.net.Network;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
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
        if (zombie.tickCount % 20 == 0) {
            data.abilities().forEach((ability, lv) -> ability.onSecond(zombie, lv));
        }
        if (data.dirty) {
            data.dirty = false;
            Network.sendToTracking(zombie, data);
        }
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

        if (isDirectHit(source, zombie)) {
            data.abilities().forEach((ability, lv) -> ability.onHit(zombie, victim, event.getAmount(), lv));
        }
        if (!isSameSide(victim)) {
            Growth.addExperience(zombie, data, Math.min(event.getAmount(), victim.getHealth()));
        }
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
        if (data == null || isSameSide(victim)) return;
        float bonus = 0;
        for (var entry : data.abilities().entrySet()) {
            bonus += entry.getKey().killExperience(victim, entry.getValue());
        }
        Growth.addExperience(zombie, data, bonus);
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
        ZombieStats.refresh(to, data);
        to.setHealth(to.getMaxHealth() * ratio);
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

    private static boolean isSameSide(LivingEntity victim) {
        return victim instanceof Enemy;
    }

    private static boolean isDirectHit(DamageSource source, Zombie zombie) {
        if (source.isExplosion() || source.isMagic()) return false;
        Entity direct = source.getDirectEntity();
        return direct == zombie && !"thorns".equals(source.getMsgId()) || direct instanceof Projectile;
    }
}
