package levelzombies.relic;

import levelzombies.client.myth.GearRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 레벨이 없는 유물과 영혼, 증표. 설명은 언어 파일의 "아이템.hint1, hint2"에 있다. */
public class Relic extends Item {
    private static final int HINTS = 2;

    protected Relic(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= HINTS; i++) lines.add(new TranslatableComponent(getDescriptionId() + ".hint" + i).withStyle(i == 1 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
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
