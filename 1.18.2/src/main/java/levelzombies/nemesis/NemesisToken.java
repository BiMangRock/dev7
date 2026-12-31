package levelzombies.nemesis;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Sides;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.scroll.Carving;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/** 복수의 증표. 가방에서 집어 무기에 우클릭하면 숙적이 배운 힘이 새겨진다. 무기 하나에 하나만 새긴다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class NemesisToken extends Item {
    /** 무기에 새긴 표시와 증표에 담긴 것 */
    private static final String KEY = "LevelZombiesNemesis";
    private static final float REFLECT = 0.2F, DEFLECT = 0.25F, WARD = 0.6F;

    NemesisToken(Properties properties) {
        super(properties);
    }

    public static ItemStack of(int alias, List<Lesson> lessons) {
        ItemStack stack = new ItemStack(NemesisItems.TOKEN.get());
        CompoundTag tag = stack.getOrCreateTagElement(KEY);
        tag.putInt("Foe", alias);
        tag.putInt("Powers", Lesson.pack(lessons.isEmpty() ? List.of(Lesson.THORNS) : lessons));
        return stack;
    }

    /** 담긴 힘. 명령어로 꺼낸 빈 증표에는 가시가 담겨 있다고 본다. */
    public static List<Lesson> powers(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(KEY);
        if (tag != null) return Lesson.unpack(tag.getInt("Powers"));
        return stack.getItem() instanceof NemesisToken ? List.of(Lesson.THORNS) : List.of();
    }

    /** 무기에 새긴다. */
    public static void carve(ItemStack weapon, ItemStack token) {
        CompoundTag tag = token.getTagElement(KEY);
        CompoundTag mark = tag == null ? new CompoundTag() : tag.copy();
        if (tag == null) mark.putInt("Powers", Lesson.pack(powers(token)));
        weapon.addTagElement(KEY, mark);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack carried, Slot slot, ClickAction action, Player player) {
        ItemStack weapon = slot.getItem();
        if (action != ClickAction.SECONDARY || !Carving.fits(weapon) || !slot.mayPickup(player) || !slot.mayPlace(weapon)) return false;
        if (powers(weapon).containsAll(powers(carried))) {
            if (player.level.isClientSide) player.playSound(SoundEvents.VILLAGER_NO, 0.6F, 1);
            return true;
        }
        carve(weapon, carried);
        carried.shrink(1);
        slot.setChanged();
        player.playSound(ModSounds.ANVIL_CUBE, 0.7F, 0.8F);
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(KEY);
        return tag == null || !tag.contains("Foe") ? super.getName(stack) : new TranslatableComponent("levelzombies.nemesis.token", new TranslatableComponent("levelzombies.bounty.name." + tag.getInt("Foe")));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        for (Lesson lesson : powers(stack)) lines.add(lesson.power().copy().withStyle(ChatFormatting.RED));
        lines.add(new TranslatableComponent("levelzombies.nemesis.token.how").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ---- 새긴 무기 ----

    /** 새긴 무기는 이름 바로 아래에 힘이 적힌다. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        CompoundTag tag = stack.getItem() instanceof NemesisToken ? null : stack.getTagElement(KEY);
        if (tag == null) return;
        List<Component> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        lines.add(at++, new TranslatableComponent("levelzombies.nemesis.token", new TranslatableComponent("levelzombies.bounty.name." + tag.getInt("Foe"))).withStyle(ChatFormatting.GOLD));
        for (Lesson lesson : powers(stack)) lines.add(at++, new TextComponent(" ").append(lesson.power()).withStyle(ChatFormatting.RED));
    }

    /** 어느 손에든 새긴 무기를 들고 있으면 힘이 나온다. */
    static boolean has(Player player, Lesson lesson) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) if (!(stack.getItem() instanceof NemesisToken) && powers(stack).contains(lesson)) return true;
        return false;
    }

    /** 가끔 화살을 튕겨 낸다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level.isClientSide || !event.getSource().isProjectile()) return;
        if (player.isInvulnerableTo(event.getSource()) || !has(player, Lesson.ARROW) || player.getRandom().nextFloat() >= DEFLECT) return;
        event.setCanceled(true);
        player.level.playSound(null, player, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.3F);
        flash(player);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level.isClientSide || event.getAmount() <= 0) return;
        DamageSource source = event.getSource();
        if (NemesisEvents.wayOf(source) == Lesson.MAGIC && has(player, Lesson.MAGIC)) {
            event.setAmount(event.getAmount() * WARD);
            flash(player);
        }
        if (Sides.isThorns(source) || !(source.getDirectEntity() instanceof LivingEntity foe) || foe == player || foe != source.getEntity() || !has(player, Lesson.THORNS)) return;
        foe.hurt(DamageSource.thorns(player), event.getAmount() * REFLECT);
        flash(player);
    }

    private static void flash(Player player) {
        Stage.show(Scene.NEMESIS, player, 0, Moment.POWER.ordinal());
    }
}
