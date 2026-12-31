package levelzombies.bounty;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.myth.MythItems;
import levelzombies.myth.Revenant;
import levelzombies.net.BountyNews;
import levelzombies.net.Network;
import levelzombies.relic.Friend;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;

/** 좀비가 수배되고, 현상금이 오르고, 잡히는 일 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class BountyEvents {
    /** 처음 수배됐을 때 알림을 듣는 거리 */
    private static final double NEAR = 64;
    /** 전설의 체력바가 보이는 거리 */
    private static final double BAR = 48;

    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private BountyEvents() {
    }

    // ---- 수배 ----

    /** 소환수, 분신, 쌍둥이의 짝은 수배되지 않는다. 짝이라도 짐을 빼앗으면 수배된다. */
    private static boolean isWanted(ZombieData data) {
        return !data.isMinion() && data.decoy() == 0 && (!data.isRewardless() || data.bounty.rank() != Rank.NONE || isRobber(data));
    }

    /** 뱃속에 누군가의 짐이 있는가 */
    private static boolean isRobber(ZombieData data) {
        return !data.stomach().isEmpty();
    }

    /** 1초마다 부른다. 이름표를 단 좀비는 현상금이 멈춘다. */
    public static void onSecond(Zombie zombie, ZombieData data) {
        if (!isWanted(data)) return;
        Bounty bounty = data.bounty;
        if (!zombie.hasCustomName()) {
            int before = bounty.amount();
            bounty.addSecond();
            Rank rank = Rank.of(data.level());
            if (rank.ordinal() > bounty.rank().ordinal()) {
                bounty.raise(rank, zombie.getRandom());
                announce(zombie, data);
            }
            if (bounty.amount() != before) data.dirty = true;
        }
        // 짐을 빼앗은 좀비는 레벨이 낮아도, 이름표를 달았어도 수배한다.
        if (bounty.rank() == Rank.NONE && isRobber(data)) {
            bounty.raise(Rank.WANTED, zombie.getRandom());
            data.dirty = true;
            announce(zombie, data);
        }
        if (bounty.rank() == Rank.NONE) return;
        BountyBoard board = BountyBoard.get(zombie.getServer());
        board.put(notice(zombie, data));
        if (!isRobber(data)) {
            board.forget(zombie.getUUID());
            return;
        }
        data.stomach().victims().forEach((id, victim) -> {
            if (victim.robbed() && board.rob(id, zombie.getUUID())) Guide.chase(zombie.getServer(), id);
        });
    }

    /** 끄고 있던 안내도 또 빼앗기면 다시 켠다. */
    public static void onSwallow(Zombie zombie, Player player) {
        BountyBoard.get(zombie.getServer()).forget(player.getUUID(), zombie.getUUID());
    }

    private static Notice notice(Zombie zombie, ZombieData data) {
        return new Notice(zombie.getUUID(), data.bounty.badge(data.kind()), data.kind(), data.grade(), data.level(), zombie.level.dimension().location(), zombie.blockPosition(),
                zombie.getServer().overworld().getGameTime(), isRobber(data), "", 0);
    }

    private static void announce(Zombie zombie, ZombieData data) {
        Badge badge = data.bounty.badge(data.kind());
        Component text = new TranslatableComponent(badge.rank().key() + ".news", badge.alias().copy().withStyle(ChatFormatting.GOLD), data.level(), badge.amount());
        for (ServerPlayer player : zombie.getServer().getPlayerList().getPlayers()) {
            boolean near = player.level == zombie.level && player.distanceToSqr(zombie) <= NEAR * NEAR;
            if (badge.rank() == Rank.WANTED && !near) continue;
            player.displayClientMessage(text, false);
            Network.news(player, new BountyNews(badge, data.kind(), data.grade(), data.level()));
        }
    }

    // ---- 저지른 일 ----

    /** 되살아난 것이 아니라 정말로 죽었을 때만 센다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (event.getEntity().level.isClientSide || !(event.getSource().getEntity() instanceof Zombie zombie)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null || !isWanted(data) || zombie.hasCustomName()) return;
        if (event.getEntity() instanceof AbstractVillager) data.bounty.addVillager();
        else if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) data.bounty.addPlayer(player.getUUID());
        else return;
        data.dirty = true;
    }

    // ---- 잡기 ----

    /** 저승문의 좀비와 왕관의 부하가 한 일은 주인이 한 일이다. */
    @Nullable
    public static Player hunter(@Nullable Entity entity) {
        if (entity instanceof Player player) return player instanceof FakePlayer ? null : player;
        if (entity instanceof Revenant revenant) return revenant.owner();
        return entity instanceof Friend friend ? friend.owner() : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHit(LivingDamageEvent event) {
        if (event.getEntity().level.isClientSide || event.getAmount() <= 0) return;
        ZombieData data = ZombieData.ready(event.getEntity());
        Player player = data == null ? null : hunter(event.getSource().getEntity());
        if (player != null) data.bounty.hit(player.getUUID(), event.getEntity().level.getGameTime());
    }

    /** 마지막은 불이나 독이어도 된다. 함께 때린 사람은 저마다 받는다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || !(zombie.level instanceof ServerLevel level)) return;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return;
        closeBar(zombie.getUUID());
        if (data.bounty.rank() == Rank.NONE || !isWanted(data)) return;
        long now = level.getGameTime();
        List<ServerPlayer> hunters = new ArrayList<>();
        for (UUID id : data.bounty.hunters(now)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null) hunters.add(player);
        }
        BountyBoard board = BountyBoard.get(level.getServer());
        if (hunters.isEmpty()) {
            board.remove(zombie.getUUID());
            return;
        }
        ServerPlayer last = hunter(event.getSource().getEntity()) instanceof ServerPlayer player && hunters.contains(player) ? player : hunters.get(0);
        Badge badge = data.bounty.badge(data.kind());
        board.put(notice(zombie, data));
        board.stamp(zombie.getUUID(), last.getGameProfile().getName(), level.getServer().overworld().getGameTime());
        Guide.onCaught(level.getServer(), zombie.getUUID());
        if (badge.rank().ordinal() >= Rank.OUTLAW.ordinal()) {
            Component text = new TranslatableComponent("levelzombies.bounty.caught_news", last.getDisplayName(), badge.alias().copy().withStyle(ChatFormatting.GOLD));
            level.getServer().getPlayerList().getPlayers().forEach(player -> player.displayClientMessage(text, false));
        }
        Payouts.start(level, zombie.position().add(0, zombie.getBbHeight() * 0.5, 0), badge, data.kind(), hunters, player -> data.bounty.hasKilled(player.getUUID()));
    }

    /** 나를 죽인 좀비를 잡으면 큐브를 하나 더 받는다. */
    static ItemStack revenge() {
        return new ItemStack(MythItems.CUBE.get());
    }

    // ---- 전설의 체력바 ----

    /** 자주 불러도 된다. */
    public static void updateBar(Zombie zombie, ZombieData data) {
        if (data.bounty.rank() != Rank.LEGEND || !isWanted(data)) return;
        ServerBossEvent bar = BARS.computeIfAbsent(zombie.getUUID(), id -> new ServerBossEvent(zombie.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10));
        bar.setProgress(Math.max(0, Math.min(1, zombie.getHealth() / zombie.getMaxHealth())));
        if (zombie.tickCount % 20 != 0) return;
        bar.setName(new TranslatableComponent("levelzombies.bounty.legend_bar", data.bounty.badge(data.kind()).alias()).withStyle(ChatFormatting.GOLD));
        Set<ServerPlayer> shown = Set.copyOf(bar.getPlayers());
        for (ServerPlayer player : ((ServerLevel) zombie.level).players()) {
            boolean near = player.isAlive() && player.distanceToSqr(zombie) <= BAR * BAR;
            if (near && !shown.contains(player)) bar.addPlayer(player);
        }
        for (ServerPlayer player : shown) {
            if (!player.isAlive() || player.level != zombie.level || player.distanceToSqr(zombie) > BAR * BAR) bar.removePlayer(player);
        }
    }

    private static void closeBar(UUID zombie) {
        ServerBossEvent bar = BARS.remove(zombie);
        if (bar != null) bar.removeAllPlayers();
    }

    // ---- 떠나기 ----

    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Post event) {
        if (!(event.getEntity() instanceof Zombie) || event.getEntity().level.isClientSide) return;
        BountyBoard.get(event.getEntity().getServer()).move(event.getEntity().getUUID(), event.getOutcome().getUUID());
        Guide.move(event.getEntity().getUUID(), event.getOutcome().getUUID());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        if (event.getWorld().isClientSide || !(event.getEntity() instanceof Zombie zombie)) return;
        closeBar(zombie.getUUID());
        Entity.RemovalReason reason = zombie.getRemovalReason();
        if (reason == null || !reason.shouldDestroy()) return;
        BountyBoard board = BountyBoard.get(zombie.getServer());
        Notice notice = board.find(zombie.getUUID());
        if (notice == null || notice.isCaught()) return;
        board.remove(zombie.getUUID());
        Guide.onLost(zombie.getServer(), zombie.getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BARS.clear();
        Guide.clear();
    }

}
