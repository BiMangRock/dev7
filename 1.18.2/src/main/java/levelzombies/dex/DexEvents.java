package levelzombies.dex;

import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import levelzombies.ability.HighAbilities;
import levelzombies.data.ZombieData;
import levelzombies.growth.BossParty;
import levelzombies.myth.God;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythItems;
import levelzombies.net.DexSheet;
import levelzombies.net.Network;
import levelzombies.relic.RelicItems;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/** 만나고 잡은 좀비를 도감에 적고 보상을 준다. 책이 없어도 적힌다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class DexEvents {
    private static final double SIGHT = 16;
    /** 좀비마다 누가 이미 봤는지 적어 둔다. */
    private static final String SEEN = "LevelZombiesSeen";

    private DexEvents() {
    }

    // ---- 만나기 ----

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!player.isSpectator() && !(player instanceof FakePlayer)) look(player);
    }

    /** 가까이에 보이는 좀비를 적는다. */
    public static void look(ServerPlayer player) {
        List<String> fresh = new ArrayList<>();
        for (LivingEntity mob : player.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SIGHT), LivingEntity::isAlive)) {
            String foe = Dex.foe(mob);
            if (foe == null || isHidden(player, mob)) continue;
            ZombieData data = ZombieData.ready(mob);
            int stamp = 1 + foe.hashCode() * 31 + (data == null ? 0 : data.abilities().keySet().hashCode());
            CompoundTag seen = mob.getPersistentData().getCompound(SEEN);
            String who = player.getStringUUID();
            // 볼 것이 바뀌지 않았으면 벽을 확인하지 않고 넘어간다.
            if (seen.getInt(who) == stamp || !player.hasLineOfSight(mob)) continue;
            boolean first = !seen.contains(who);
            seen.putInt(who, stamp);
            mob.getPersistentData().put(SEEN, seen);
            if (DexNotes.meet(player, foe, first)) fresh.add(foe);
            if (data == null) continue;
            for (Ability ability : data.abilities().keySet()) {
                if (Dex.all().containsKey(ability.id) && DexNotes.meet(player, ability.id, first)) fresh.add(ability.id);
            }
        }
        tell(player, fresh);
    }

    private static boolean isHidden(Player player, LivingEntity mob) {
        ZombieData data = ZombieData.ready(mob);
        int lv = data == null || data.revealed ? 0 : data.level(HighAbilities.INVISIBLE);
        return lv > 0 && mob.distanceToSqr(player) > HighAbilities.sightRange(lv) * HighAbilities.sightRange(lv);
    }

    /** 책을 가진 사람에게만 알린다. */
    private static void tell(ServerPlayer player, List<String> fresh) {
        if (fresh.isEmpty() || !DexBook.isCarried(player)) return;
        Component name = Dex.all().get(fresh.get(0)).name();
        player.displayClientMessage((fresh.size() == 1 ? new TranslatableComponent("levelzombies.dex.new", name)
                : new TranslatableComponent("levelzombies.dex.new_more", name, fresh.size() - 1)).withStyle(ChatFormatting.GOLD), true);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    // ---- 잡기 ----

    /** 되살아나는 좀비는 세지 않게 맨 나중에 본다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity mob = event.getEntityLiving();
        if (mob.level.isClientSide || !MythEvents.isKilledByPlayer(mob, event.getSource())) return;
        String foe = Dex.foe(mob);
        if (foe == null) return;
        List<ServerPlayer> hunters = new ArrayList<>(BossParty.counts(mob) ? BossParty.near(mob) : List.of());
        if (mob.getKillCredit() instanceof ServerPlayer player && !(player instanceof FakePlayer) && !hunters.contains(player)) hunters.add(player);
        for (ServerPlayer hunter : hunters) slay(hunter, mob, foe);
    }

    public static void slay(ServerPlayer player, LivingEntity mob, String foe) {
        List<String> fresh = new ArrayList<>();
        if (DexNotes.slay(player, foe)) fresh.add(foe);
        ZombieData data = ZombieData.ready(mob);
        if (data != null) for (Ability ability : data.abilities().keySet()) if (Dex.all().containsKey(ability.id) && DexNotes.slay(player, ability.id)) fresh.add(ability.id);
        tell(player, fresh);
    }

    // ---- 책 ----

    public static void open(ServerPlayer player) {
        Network.dex(player, new DexSheet(DexNotes.all(player), DexNotes.gifts(player)));
    }

    /** goal번째 보상을 받는다. */
    public static boolean claim(ServerPlayer player, int goal) {
        if (!DexNotes.take(player, goal)) return false;
        switch (goal) {
            case 0 -> give(player, new ItemStack(MythItems.ESSENCE.get(), 10));
            case 1 -> give(player, new ItemStack(MythItems.CUBE.get(), 5));
            case 2 -> {
                for (int i = 0; i < 3; i++) give(player, new ItemStack(MythItems.fragment(God.values()[player.getRandom().nextInt(God.values().length)])));
            }
            default -> {
                give(player, new ItemStack(RelicItems.TOKEN.get()));
                player.getServer().getPlayerList().broadcastMessage(new TranslatableComponent("levelzombies.dex.done", player.getDisplayName()).withStyle(ChatFormatting.GOLD), ChatType.SYSTEM, Util.NIL_UUID);
                player.refreshDisplayName();
                player.refreshTabListName();
            }
        }
        player.playNotifySound(goal == 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1);
        open(player);
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    /** 두 사람의 도감을 똑같이 채운다. */
    static void share(ServerPlayer player, ServerPlayer friend) {
        int mine = DexNotes.learn(player, friend), theirs = DexNotes.learn(friend, player);
        for (ServerPlayer one : List.of(player, friend)) {
            int count = one == player ? mine : theirs;
            one.displayClientMessage(mine + theirs == 0 ? new TranslatableComponent("levelzombies.dex.same")
                    : new TranslatableComponent("levelzombies.dex.shared", (one == player ? friend : player).getDisplayName(), count).withStyle(ChatFormatting.GOLD), true);
            one.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        }
    }

    // ---- 칭호 ----

    @SubscribeEvent
    public static void onName(PlayerEvent.NameFormat event) {
        if (event.getEntityLiving() instanceof ServerPlayer player && DexNotes.isMaster(player)) event.setDisplayname(titled(event.getDisplayname()));
    }

    @SubscribeEvent
    public static void onTabName(PlayerEvent.TabListNameFormat event) {
        if (event.getEntityLiving() instanceof ServerPlayer player && DexNotes.isMaster(player)) event.setDisplayName(titled(event.getDisplayName() == null ? player.getName() : event.getDisplayName()));
    }

    private static Component titled(Component name) {
        return new TextComponent("").append(new TextComponent("[").append(new TranslatableComponent("levelzombies.dex.master")).append("] ").withStyle(ChatFormatting.GOLD)).append(name);
    }
}
