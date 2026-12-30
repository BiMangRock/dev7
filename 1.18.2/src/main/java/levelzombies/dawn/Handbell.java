package levelzombies.dawn;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** 여명의 종. 울리면 가까이 있는 사람들이 구름 위의 예배당으로 불려 간다. 한 번 쓰면 사라진다. */
public class Handbell extends Item {
    public Handbell(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(stack);
        Chapel.Answer answer = Chapel.call(world, player);
        player.displayClientMessage(new TranslatableComponent("message.levelzombies.chapel." + answer.name().toLowerCase(Locale.ROOT)), true);
        player.getCooldowns().addCooldown(this, 40);
        if (answer == Chapel.Answer.CALLED && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.dawn_handbell.hint").withStyle(ChatFormatting.GRAY));
    }
}
