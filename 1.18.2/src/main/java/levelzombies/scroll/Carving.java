package levelzombies.scroll;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.myth.MythItems;
import levelzombies.myth.MythWeapon;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/** 주문서를 바르고, 2초 두근거린 뒤 성공과 실패를 정한다. 실패해도 무기는 그대로고 재가 남는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Carving {
    /** 결과를 기다리는 주문서. 무기에 적어 두므로 옮기거나 떨어뜨려도 잃지 않는다. */
    private static final String WAITING = "BossScrollWaiting";
    private static final String SINCE = "Since";
    public static final int WAIT_TICKS = 40;

    private Carving() {
    }

    /** 새길 수 있는 것: 때리는 무기, 활, 쇠뇌, 삼지창 */
    public static boolean fits(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() > 1 || stack.is(MythItems.BROKEN_WEAPON.get())) return false;
        return stack.getItem() instanceof MythWeapon || stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem
                || stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
    }

    /** 결과를 기다리는 주문서. 없으면 null */
    @Nullable
    public static Rune waiting(ItemStack weapon) {
        return weapon.hasTag() ? Rune.of(weapon.getTag(), WAITING) : null;
    }

    static void begin(Player player, ItemStack weapon, Rune scroll) {
        CompoundTag data = scroll.save(new CompoundTag());
        data.putLong(SINCE, player.level.getGameTime());
        weapon.getOrCreateTag().put(WAITING, data);
        if (player.level.isClientSide) return;
        ScrollCue.CARVE.show(player, ScrollCue.code(scroll));
        sound(player, ModSounds.HEARTBEAT, 1, 1.2F);
        sound(player, ModSounds.ANVIL_CUBE, 0.6F, 1.3F);
    }

    /** 가방, 손에 집은 것 가운데 다 기다린 것의 결과를 낸다. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level.isClientSide) check(event.player);
    }

    public static void check(Player player) {
        Inventory bag = player.getInventory();
        List<ItemStack> done = null;
        for (int i = 0; i <= bag.getContainerSize(); i++) {
            ItemStack stack = i == bag.getContainerSize() ? player.containerMenu.getCarried() : bag.getItem(i);
            if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().contains(WAITING)) continue;
            long age = player.level.getGameTime() - stack.getTag().getCompound(WAITING).getLong(SINCE);
            if (age >= 0 && age < WAIT_TICKS) continue;
            if (done == null) done = new ArrayList<>();
            done.add(stack);
        }
        // 재를 주면 가방이 바뀌므로 다 찾은 뒤에 한다.
        if (done != null) done.forEach(weapon -> finish(player, weapon));
    }

    private static void finish(Player player, ItemStack weapon) {
        Rune scroll = waiting(weapon);
        weapon.getTag().remove(WAITING);
        if (scroll != null) settle(player, weapon, scroll, player.getRandom().nextInt(100) < scroll.chance());
    }

    /** 결과를 무기에 적는다. */
    public static void settle(Player player, ItemStack weapon, Rune scroll, boolean success) {
        if (!success) {
            player.getInventory().placeItemBackInInventory(new ItemStack(ScrollItems.ASH.get()));
            ScrollCue.FAILED.show(player, ScrollCue.code(scroll));
            sound(player, ModSounds.ANVIL_STAR_FAIL, 0.8F, 1);
            sound(player, SoundEvents.FIRECHARGE_USE, 0.5F, 0.8F);
            player.displayClientMessage(new TranslatableComponent("levelzombies.scroll.failed").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Rune old = Rune.in(weapon), made = old == null ? scroll : old.raised(scroll);
        made.put(weapon);
        ScrollCue.CARVED.show(player, ScrollCue.code(scroll));
        sound(player, ModSounds.ANVIL_STAR_SUCCESS, 1, 1);
        player.displayClientMessage(new TranslatableComponent("levelzombies.scroll.success", made.title()), true);
        if (scroll.isSpecial()) announce(player, scroll);
    }

    /** 10%에 성공하면 온 서버에 알리고 하늘에 그 보스의 문양을 띄운다. */
    private static void announce(Player player, Rune scroll) {
        if (player.getServer() == null) return;
        Component text = new TranslatableComponent("levelzombies.scroll.announce", player.getDisplayName(), scroll.kind().title().withStyle(style -> style.withColor(scroll.kind().color)));
        player.getServer().getPlayerList().broadcastMessage(text, ChatType.SYSTEM, Util.NIL_UUID);
        ScrollCue.SIGN.showAll(player, scroll.kind().ordinal());
        sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
    }

    private static void sound(Player player, SoundEvent sound, float volume, float pitch) {
        player.level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** 새긴 힘은 어느 무기에서나 이름 바로 아래에 보인다. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent event) {
        Rune rune = Rune.in(event.getItemStack()), waiting = waiting(event.getItemStack());
        if (rune == null && waiting == null) return;
        List<Component> lines = new ArrayList<>();
        if (rune != null) {
            lines.add(rune.title());
            rune.describe(lines);
        }
        if (waiting != null) lines.add(new TranslatableComponent("levelzombies.scroll.waiting", waiting.kind().title(), waiting.chance()).withStyle(style -> style.withColor(waiting.kind().color)));
        List<Component> all = event.getToolTip();
        if (rune != null && !all.isEmpty()) all.set(0, all.get(0).copy().withStyle(style -> style.withColor(rune.kind().color)));
        all.addAll(Math.min(1, all.size()), lines);
    }
}
