package levelzombies.myth;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 언어 파일의 "아이템.hint"를 설명으로 보여 주는 아이템 */
public class HintItem extends Item {
    public HintItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
