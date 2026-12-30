package levelzombies.reward;

import levelzombies.Harm;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.dawn.Follower.Kind;
import levelzombies.myth.MythGear;
import levelzombies.net.Vision;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 여명의 유물이 맞고 때리고 드나들 때 하는 일 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Boons {
    private static final float MOST_EXPERIENCE = 100;

    private Boons() {
    }

    // ---- 키 ----

    /** 첫째 키: 변신했으면 날갯짓, 아니면 날개로 밀쳐내기 */
    public static void push(ServerPlayer player) {
        RedHeart.Form form = Deeds.of(player, RedHeart.Form.class);
        if (form != null) form.beat();
        else DawnWings.gust(player);
    }

    /** 둘째 키: 프리즘 단두대 또는 내려찍기 */
    public static void strike(ServerPlayer player) {
        RedHeart.Form form = Deeds.of(player, RedHeart.Form.class);
        if (form != null) form.rain();
        else DawnWings.slam(player);
    }

    /** 셋째 키: 프리즘 장판 */
    public static void floor(ServerPlayer player) {
        RedHeart.Form form = Deeds.of(player, RedHeart.Form.class);
        if (form != null) form.floor();
    }

    /** 변신해 있는가 */
    public static boolean isRisen(Player player) {
        RedHeart.Form form = Deeds.of(player, RedHeart.Form.class);
        return form != null && form.isAwake();
    }

    // ---- 신도의 도움 ----

    /** 성기사가 먼저 막고, 없으면 순교자가 대신 맞는다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().getEntity() == null || event.getSource().getEntity() == player || Harm.isAbsolute(event.getSource())) return;
        // 방패나 무적으로 이미 막은 공격까지 세지는 않는다.
        if (event.getAmount() <= 0 || player.invulnerableTime > 10 || player.getAbilities().invulnerable || player.isDamageSourceBlocked(event.getSource())) return;
        for (Kind kind : new Kind[]{Kind.KNIGHT, Kind.MARTYR}) {
            Acolyte one = Acolyte.of(player, kind);
            if (one == null || !one.guard(player)) continue;
            event.setCanceled(true);
            return;
        }
    }

    @SubscribeEvent
    public static void onPotion(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getEffectInstance().getEffect().isBeneficial()) return;
        Acolyte one = Acolyte.of(player, Kind.CONFESSOR);
        if (one != null && one.purifies()) event.setResult(Event.Result.DENY);
    }

    // ---- 싸움 ----

    /** 천지개벽을 준비하다 세게 맞으면 끊긴다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CrackedSword.Rapture rapture = Deeds.of(player, CrackedSword.Rapture.class);
        if (rapture != null) rapture.struck(event.getAmount());
    }

    /** 촛대는 가지고 있기만 해도 적을 잡으면 자란다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!(stack.getItem() instanceof SixCandles)) continue;
            MythGear.addExperience(player, stack, Math.min(MOST_EXPERIENCE, victim.getMaxHealth() / 2));
            return;
        }
    }

    // ---- 드나들기 ----

    /** 나가기 전에 변신과 신도의 힘을 거둔다. 아직 저장하기 전이다. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Acolyte.all(player).forEach(Entity::discard);
        Deeds.drop(deed -> deed.isBound() && deed.player == player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Rest.showAll(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Rest.showAll(player);
    }

    /** 다른 차원으로 가면 원래 모습으로 돌아온다. */
    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Deeds.drop(deed -> deed.isBound() && deed.player == player);
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        RedHeart.Form form = event.getTarget() instanceof Player target ? Deeds.of(target, RedHeart.Form.class) : null;
        if (form != null && event.getEntity() instanceof ServerPlayer watcher) form.tell(watcher);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) Spoils.handOver(player);
    }

    // ---- 부수기 ----

    /** 겹친 유물 하나를 여신의 조각으로 부순다. 강화하지 않았고, 같은 것이 하나 더 있을 때만 된다. */
    public static boolean canBreak(Player player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return false;
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof DawnRelic) || DawnRelic.level(stack) > 0) return false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (i != slot && DawnRelic.isSame(stack, player.getInventory().getItem(i))) return true;
        return false;
    }

    public static void crush(ServerPlayer player, int slot) {
        if (!canBreak(player, slot)) return;
        player.getInventory().setItem(slot, ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(new ItemStack(Rewards.SHARD.get(), Powers.BROKEN));
        player.level().playSound(null, player, ModSounds.DAWN_MIRROR_BREAK, SoundSource.PLAYERS, 1, 1.2F);
        Deed.show(player, Vision.Kind.SHATTERED, player.position().add(0, 1, 0), 1);
    }
}
