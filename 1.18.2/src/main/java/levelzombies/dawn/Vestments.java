package levelzombies.dawn;

import levelzombies.LevelZombies;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * 천칭 앞에 내려놓은 방어구. 땅에 두지 않고 사람의 데이터에 적어 두어 잃어버리지 않는다.
 * 죽거나, 나가거나, 보스가 사라지거나, 서버가 꺼졌다 켜져도 돌아온다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Vestments {
    /** 받침대의 차례와 같다. */
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String KEY = "levelzombies.dawn_vestments";
    private static final int CHECK = 20;

    private Vestments() {
    }

    private static ListTag kept(ServerPlayer player) {
        return player.getPersistentData().getCompound(KEY).getList("Items", Tag.TAG_COMPOUND);
    }

    public static boolean isKept(ServerPlayer player) {
        return !kept(player).isEmpty();
    }

    /** 입고 있던 것을 맡긴다. 빈자리면 false */
    public static boolean take(DawnPriest boss, ServerPlayer player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty()) return false;
        CompoundTag entry = new CompoundTag(), all = new CompoundTag();
        entry.putString("Slot", slot.getName());
        entry.put("Item", stack.save(new CompoundTag()));
        ListTag items = kept(player);
        items.add(entry);
        all.put("Items", items);
        all.putUUID("Boss", boss.getUUID());
        // 적어 둔 다음에 벗긴다. 도중에 멈춰도 사라지지 않는다.
        player.getPersistentData().put(KEY, all);
        player.setItemSlot(slot, ItemStack.EMPTY);
        return true;
    }

    /** 맡긴 것을 모두 돌려준다. 그사이 다른 것을 입었으면 가방에 넣고, 가방이 차면 발밑에 둔다. */
    public static boolean giveBack(ServerPlayer player) {
        ListTag items = kept(player);
        if (items.isEmpty()) return false;
        player.getPersistentData().remove(KEY);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            ItemStack stack = ItemStack.of(entry.getCompound("Item"));
            EquipmentSlot slot = EquipmentSlot.byName(entry.getString("Slot"));
            if (stack.isEmpty()) continue;
            if (player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, stack);
            else if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
        return true;
    }

    /** 쓰러진 자리에 다른 짐과 함께 남도록, 짐이 떨어지기 전에 돌려준다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof ServerPlayer player) giveBack(player);
    }

    /** 나간 사람을 저장하기 전이다. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) giveBack(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) giveBack(player);
    }

    /** 맡아 둔 보스가 곁에 없으면 돌려준다. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % CHECK != 0 || !player.isAlive() || !isKept(player)) return;
        if (!isHeld(player)) giveBack(player);
    }

    private static boolean isHeld(ServerPlayer player) {
        CompoundTag all = player.getPersistentData().getCompound(KEY);
        UUID boss = all.hasUUID("Boss") ? all.getUUID("Boss") : null;
        return boss != null && ((ServerLevel) player.level).getEntity(boss) instanceof DawnPriest priest && priest.isAlive() && priest.keepsVestments() && priest.distanceToSqr(player) < 64 * 64;
    }
}
