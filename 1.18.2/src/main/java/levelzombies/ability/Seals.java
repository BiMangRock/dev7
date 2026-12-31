package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.myth.MythGear;
import levelzombies.net.GrimCue;
import levelzombies.net.Hex;
import levelzombies.net.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * [봉인]에 걸린 핫바와 무기. 칸은 10초 동안 잠기고, 그 칸에 있던 무기의 마법부여와 신화 무기의 힘은 그 좀비가 사라질 때까지 나오지 않는다.
 * 마법부여는 아이템 안의 다른 자리로 옮겨 두었다가 되돌린다. 상자에 넣어 둔 무기는 다시 손에 넣을 때 돌아온다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Seals {
    public static final int TICKS = 200;
    private static final String KEY = "LevelZombiesSeal";
    private static final String ENCHANTMENTS = "Enchantments";
    /** 좀비가 있는 곳이 이만큼 내려가 있으면 찾을 수 없는 것으로 보고 푼다. */
    private static final int LOST = 20 * 60 * 5;
    private static final int LOOK = 10;

    private static final class Lock {
        private final UUID zombie;
        private final int slots;
        private long until;

        private Lock(UUID zombie, int slots, long until) {
            this.zombie = zombie;
            this.slots = slots;
            this.until = until;
        }
    }

    /** 무기를 봉인한 채 살아 있는 좀비 */
    private static final class Holder {
        private Zombie zombie;
        private int unseen;

        private Holder(Zombie zombie) {
            this.zombie = zombie;
        }
    }

    // 서버 스레드에서만 쓴다. 저장하지 않으므로 세계를 다시 열면 모두 풀린다.
    private static final Map<UUID, Lock> LOCKS = new HashMap<>();
    private static final Map<UUID, Holder> HOLDERS = new HashMap<>();
    private static final Map<UUID, Hex> SENT = new HashMap<>();

    private Seals() {
    }

    // ---- 걸기 ----

    /** 이미 잠긴 사람에게는 걸지 않는다. */
    static boolean canSeal(Player player) {
        return Sides.isFoe(player) && !LOCKS.containsKey(player.getUUID());
    }

    static void seal(Zombie zombie, Player player, int count) {
        int slots = choose(player, count);
        long until = player.level.getGameTime() + TICKS;
        LOCKS.put(player.getUUID(), new Lock(zombie.getUUID(), slots, until));
        HOLDERS.put(zombie.getUUID(), new Holder(zombie));
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) if ((slots & 1 << slot) != 0) bind(player.getInventory().getItem(slot), zombie.getUUID(), until);
        player.stopUsingItem();
        GrimCue.SEAL.show(player, zombie, TICKS / 20.0, count);
        ModSounds.playRarely(player, SoundEvents.CHAIN_PLACE, 5, 1.5F, 0.7F);
        player.displayClientMessage(new TranslatableComponent("message.levelzombies.sealed").withStyle(ChatFormatting.GOLD), true);
        tell(player);
    }

    /** 들고 있던 칸, 무기가 있는 칸, 무엇이라도 있는 칸의 차례로 고른다. */
    private static int choose(Player player, int count) {
        Inventory bag = player.getInventory();
        List<Integer> order = new ArrayList<>();
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) if (slot != bag.selected) order.add(slot);
        Collections.shuffle(order, new java.util.Random(player.getRandom().nextLong()));
        order.sort(java.util.Comparator.comparingInt(slot -> isWeapon(bag.getItem(slot)) ? 0 : bag.getItem(slot).isEmpty() ? 2 : 1));
        int slots = 1 << bag.selected;
        for (int slot : order.subList(0, Math.min(order.size(), count - 1))) slots |= 1 << slot;
        return slots;
    }

    private static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxStackSize() == 1 && (stack.isDamageableItem() || stack.isEnchanted() || MythGear.is(stack));
    }

    private static void bind(ItemStack stack, UUID zombie, long until) {
        // 이미 다른 좀비에게 묶인 무기는 먼저 풀고 다시 묶는다.
        if (isSealed(stack)) free(stack);
        if (!isWeapon(stack)) return;
        CompoundTag seal = new CompoundTag(), tag = stack.getOrCreateTag();
        seal.putUUID("Zombie", zombie);
        seal.putLong("Until", until);
        if (tag.contains(ENCHANTMENTS, Tag.TAG_LIST)) {
            seal.put(ENCHANTMENTS, tag.get(ENCHANTMENTS));
            tag.remove(ENCHANTMENTS);
        }
        tag.put(KEY, seal);
    }

    // ---- 풀기 ----

    private static void free(ItemStack stack) {
        CompoundTag tag = stack.getTag(), seal = tag.getCompound(KEY);
        tag.remove(KEY);
        ListTag kept = seal.getList(ENCHANTMENTS, Tag.TAG_COMPOUND);
        if (!kept.isEmpty()) tag.put(ENCHANTMENTS, merge(kept, tag.getList(ENCHANTMENTS, Tag.TAG_COMPOUND)));
        if (tag.isEmpty()) stack.setTag(null);
    }

    /** 묶인 동안 새로 붙인 마법부여도 잃지 않는다. 같은 것은 높은 쪽만 남긴다. */
    private static ListTag merge(ListTag kept, ListTag added) {
        ListTag all = kept.copy();
        for (Tag one : added) {
            CompoundTag fresh = (CompoundTag) one;
            CompoundTag same = null;
            for (Tag old : all) if (((CompoundTag) old).getString("id").equals(fresh.getString("id"))) same = (CompoundTag) old;
            if (same == null) all.add(fresh.copy());
            else same.putShort("lvl", (short) Math.max(same.getInt("lvl"), fresh.getInt("lvl")));
        }
        return all;
    }

    /** 그 좀비가 묶은 것을 모두 푼다. */
    private static void release(UUID zombie) {
        if (HOLDERS.remove(zombie) == null) return;
        LOCKS.values().removeIf(lock -> lock.zombie.equals(zombie));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level instanceof ServerLevel) release(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        Entity.RemovalReason reason = event.getEntity().getRemovalReason();
        if (event.getWorld() instanceof ServerLevel && reason != null && reason.shouldDestroy()) release(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HOLDERS.isEmpty()) return;
        for (Holder holder : List.copyOf(HOLDERS.values())) {
            if (holder.zombie.tickCount % 20 == 0 || holder.unseen % 20 == 19) holder.zombie = Nearby.again(holder.zombie);
            holder.unseen = holder.zombie.isRemoved() ? holder.unseen + 1 : 0;
            if (holder.unseen > LOST) release(holder.zombie.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level.isClientSide) return;
        tick(player);
    }

    /** 시험에서는 가짜 플레이어의 틱을 직접 돌린다. */
    public static void tick(Player player) {
        Lock lock = LOCKS.get(player.getUUID());
        if (lock != null && player.level.getGameTime() >= lock.until) LOCKS.remove(player.getUUID());
        if (player.tickCount % LOOK == 0 || lock != null) {
            Inventory bag = player.getInventory();
            boolean freed = false;
            for (int slot = 0; slot < bag.getContainerSize(); slot++) freed |= restore(bag.getItem(slot));
            if (freed) {
                GrimCue.SEAL_BREAK.show(player, null, 0, 0);
                player.level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.2F, 1.2F);
                player.displayClientMessage(new TranslatableComponent("message.levelzombies.unsealed").withStyle(ChatFormatting.GREEN), true);
            }
        }
        tell(player);
    }

    private static boolean restore(ItemStack stack) {
        if (!isSealed(stack) || HOLDERS.containsKey(stack.getTag().getCompound(KEY).getUUID("Zombie"))) return false;
        free(stack);
        return true;
    }

    // ---- 잠긴 동안 ----

    /** 마법부여와 신화 무기의 힘이 나오지 않는가 */
    public static boolean isSealed(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(KEY);
    }

    /** 묶여 있는 마법부여. 설명에 흐리게 적는다. */
    public static ListTag kept(ItemStack stack) {
        return isSealed(stack) ? stack.getTag().getCompound(KEY).getList(ENCHANTMENTS, Tag.TAG_COMPOUND) : new ListTag();
    }

    /** 지금 손에 든 것을 쓸 수 없는가. 잠긴 무기는 다른 칸으로 옮겨도 쓸 수 없다. */
    public static boolean isLocked(Player player) {
        Lock lock = LOCKS.get(player.getUUID());
        if (lock == null) return false;
        ItemStack held = player.getMainHandItem();
        return (lock.slots & 1 << player.getInventory().selected) != 0 || isSealed(held) && held.getTag().getCompound(KEY).getLong("Until") >= lock.until;
    }

    private static boolean refuse(Player player) {
        if (player.level.isClientSide || !isLocked(player)) return false;
        ModSounds.playRarely(player, SoundEvents.CHAIN_HIT, 8, 1, 1.4F);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (refuse(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && refuse(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMob(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && refuse(event.getPlayer())) event.setCanceled(true);
    }

    /** 문을 여는 것은 막지 않고 든 것만 못 쓰게 한다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && refuse(event.getPlayer())) event.setUseItem(Event.Result.DENY);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDig(PlayerInteractEvent.LeftClickBlock event) {
        if (refuse(event.getPlayer())) event.setCanceled(true);
    }

    // ---- 화면 ----

    /** 바뀌었을 때만 알린다. 남은 시간은 화면이 스스로 센다. */
    private static void tell(Player player) {
        if (!(player instanceof ServerPlayer watcher)) return;
        Lock lock = LOCKS.get(player.getUUID());
        int left = lock == null ? 0 : (int) (lock.until - player.level.getGameTime());
        Hex now = new Hex(lock == null ? 0 : lock.slots, left, Dooms.left(player)), old = SENT.get(player.getUUID());
        if (old == null ? now.slots() == 0 && now.doom() == 0
                : old.slots() == now.slots() && old.doom() > 0 == now.doom() > 0 && now.ticks() <= old.ticks() && now.doom() <= old.doom() && player.tickCount % 100 != 0) {
            if (old != null) SENT.put(player.getUUID(), now);
            return;
        }
        if (now.slots() == 0 && now.doom() == 0) SENT.remove(player.getUUID());
        else SENT.put(player.getUUID(), now);
        Network.hex(watcher, now);
    }

    /** 다시 접속했거나 다시 태어났으면 처음부터 알린다. */
    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getPlayer().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LOCKS.clear();
        HOLDERS.clear();
        SENT.clear();
    }

    /** 시험용. 칸의 잠금만 바로 푼다. */
    public static void unlock(Player player) {
        LOCKS.remove(player.getUUID());
    }

    /** 잠긴 핫바 칸마다 한 자리씩 */
    public static int slots(Player player) {
        @Nullable Lock lock = LOCKS.get(player.getUUID());
        return lock == null ? 0 : lock.slots;
    }
}
