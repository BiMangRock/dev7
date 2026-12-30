package levelzombies.scroll;

import levelzombies.ModSounds;
import levelzombies.client.myth.GearRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundSource;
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

/** 주문서의 재와 클로리스가 남긴 꽃. 설명은 언어 파일의 "아이템.hint1, hint2"에 있다. */
public class Keepsake extends Item {
    private static final int HINTS = 2;

    Keepsake(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= HINTS; i++) lines.add(new TranslatableComponent(getDescriptionId() + ".hint" + i).withStyle(i == 1 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(GearRenderer.PROPERTIES);
    }

    /** 핏빛 꽃. 개화 주문서에 우클릭하면 핏빛 개화 주문서가 된다. 실패하지 않는다. */
    static final class BloodFlower extends Keepsake {
        BloodFlower(Properties properties) {
            super(properties);
        }

        @Override
        public boolean overrideStackedOnOther(ItemStack carried, Slot slot, ClickAction action, Player player) {
            ItemStack scroll = slot.getItem();
            if (action != ClickAction.SECONDARY || !(scroll.getItem() instanceof ScrollItem item) || item.rune.kind() != Engraving.BLOOM || !slot.mayPickup(player) || !slot.mayPlace(scroll)) return false;
            ItemStack made = new ItemStack(ScrollItems.scroll(Engraving.BLOOD, item.rune.chance()));
            // 꽃은 한 송이씩만 들 수 있어서 만든 것을 손에 들려 준다.
            scroll.shrink(1);
            slot.setChanged();
            player.containerMenu.setCarried(made);
            if (!player.level.isClientSide) {
                player.level.playSound(null, player.blockPosition(), ModSounds.CHLORIS_BLOOM, SoundSource.PLAYERS, 0.8F, 1.3F);
                ScrollCue.BLEND.show(player, 0);
            }
            return true;
        }
    }
}
