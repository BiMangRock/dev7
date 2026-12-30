package levelzombies.child;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisMirage;
import levelzombies.myth.Foes;
import levelzombies.myth.MythEvents;
import levelzombies.relic.Friend;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 아이가 듣는 것: 좀비가 쓰러짐, 주인이 때리고 맞고 막고 쏘는 일, 들어오고 나가기 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ChildEvents {
    private static final double SHADE_RANGE = 6;
    private static final float SHADED = 0.5F;
    private static final float COAL_DAMAGE = 5;
    /** 끝까지 당긴 활만 보고 배운다. */
    private static final int FULL_DRAW = 20;

    private ChildEvents() {
    }

    // ---- 기록 ----

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && !(player instanceof FakePlayer)) Children.tick(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        Children.close(event.getEntity());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        event.getServer().getPlayerList().getPlayers().forEach(Children::save);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        Children.clear();
    }

    // ---- 새싹 ----

    /** 쉬운 클로리스는 꽃 새싹을, 어려운 클로리스는 불꽃 새싹을 남긴다. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Chloris) || victim instanceof ChlorisMirage) return;
        if (!MythEvents.isKilledByPlayer(event.getSource()) && (!(victim.getKillCredit() instanceof Player player) || player instanceof FakePlayer)) return;
        boolean hard = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getPath().equals("chloris_hard");
        ItemEntity item = new ItemEntity(victim.level(), victim.getX(), victim.getY(0.5), victim.getZ(), new ItemStack((hard ? ChildItems.SPROUT_FIRE : ChildItems.SPROUT_FLOWER).get()));
        item.setDefaultPickUpDelay();
        item.setUnlimitedLifetime();
        event.getDrops().add(item);
    }

    // ---- 싸움 ----

    /** 되살아나는 능력까지 모두 끝난 뒤에 센다. 소환된 졸개와 가짜는 세지 않는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.isCanceled() || victim.level().isClientSide) return;
        ZombieData data = ZombieData.ready(victim);
        if (data == null || data.isMinion() || data.decoy() > 0) return;
        Entity killer = event.getSource().getEntity();
        Player owner = killer instanceof Friend friend ? friend.owner() : killer instanceof Player player ? player : victim.getKillCredit() instanceof Player player ? player : null;
        if (owner instanceof ServerPlayer && !(owner instanceof FakePlayer)) Children.addKill(owner, killer instanceof Child child && !child.isGhost());
    }

    /** 잎 방패와 숯불 갑옷 */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof LivingEntity enemy) || Harm.isAbsolute(event.getSource()) || event.getAmount() <= 0) return;
        Child child = Children.of(player);
        if (child == null || enemy == player || !Foes.isFoe(player, enemy) || player.invulnerableTime > 10 || child.distanceToSqr(player) > 144) return;
        if (child.tickCount < child.coalUntil) burn(child, enemy);
        if (child.tickCount >= child.blockUntil) return;
        child.block(enemy);
        event.setCanceled(true);
    }

    static void burn(Child child, LivingEntity enemy) {
        child.strikeFlare(enemy, COAL_DAMAGE * child.strength());
        enemy.setSecondsOnFire(3);
    }

    /** 큰 나무 그늘 */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        Player owner = victim instanceof Friend friend ? friend.owner() : victim instanceof Player player ? player : null;
        if (victim.level().isClientSide || owner == null || Harm.isAbsolute(event.getSource())) return;
        Child child = Children.of(owner);
        if (child == null || child.tickCount >= child.shadeUntil || child.shade == null || victim.position().distanceToSqr(child.shade) > SHADE_RANGE * SHADE_RANGE) return;
        event.setAmount(event.getAmount() * SHADED);
        child.score();
    }

    /** 주인이 때린 적을 기억한다. 아이가 숨어 있을 때 싸우면 지켜 준 것이다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof ServerPlayer player) || !Foes.isFoe(player, victim)) return;
        Child child = Children.of(player);
        if (child == null) return;
        child.ownerHit = victim.getId();
        child.ownerHitAt = child.tickCount;
        child.noticeGuard();
        Secrets.checkTogether(player, child, victim, child.childHit, child.childHitAt);
    }

    // ---- 보고 배우기 ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShoot(ArrowLooseEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.hasAmmo() && event.getCharge() >= FULL_DRAW) Care.show(player, Act.ARROW);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlock(ShieldBlockEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getBlockedDamage() > 0) Care.show(player, Act.GUARD);
    }

    @SubscribeEvent
    public static void onSleep(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level) level.players().stream().filter(LivingEntity::isSleeping).forEach(Secrets::slept);
    }
}
