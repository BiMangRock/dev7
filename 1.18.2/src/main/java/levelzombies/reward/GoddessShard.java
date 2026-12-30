package levelzombies.reward;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 여신의 조각. 여명이 남긴 깨진 프리즘으로, 신들의 모루에서 여명의 유물을 강화한다. */
final class GoddessShard extends Item {
    GoddessShard(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
