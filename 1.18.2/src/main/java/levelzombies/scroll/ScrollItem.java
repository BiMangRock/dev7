package levelzombies.scroll;

import levelzombies.client.myth.GearRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.IItemRenderProperties;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/** 보스 주문서. 가방에서 집어 무기에 우클릭하면 새긴다. */
public final class ScrollItem extends Item {
    public final Rune rune;

    ScrollItem(Rune rune, Properties properties) {
        super(properties);
        this.rune = rune;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack carried, Slot slot, ClickAction action, Player player) {
        ItemStack weapon = slot.getItem();
        // 제작 결과처럼 꺼내기만 하는 칸의 것에는 쓰지 않는다.
        if (action != ClickAction.SECONDARY || !Carving.fits(weapon) || !slot.mayPickup(player) || !slot.mayPlace(weapon)) return false;
        if (Carving.waiting(weapon) != null) return true;
        if (Rune.free(weapon) <= 0) {
            if (player.level.isClientSide) player.playSound(SoundEvents.VILLAGER_NO, 0.6F, 1);
            else player.displayClientMessage(new TranslatableComponent("levelzombies.scroll.full").withStyle(ChatFormatting.RED), true);
            return true;
        }
        Carving.begin(player, weapon, rune);
        carried.shrink(1);
        slot.setChanged();
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return new TranslatableComponent("levelzombies.scroll.name", rune.kind().title(), rune.chance()).withStyle(style -> style.withColor(rune.kind().color));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("levelzombies.scroll.chance", rune.chance()).withStyle(ChatFormatting.WHITE));
        rune.describe(lines);
        lines.add(new TranslatableComponent("levelzombies.scroll.how").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(new TranslatableComponent("levelzombies.scroll.safe").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(GearRenderer.PROPERTIES);
    }
}
