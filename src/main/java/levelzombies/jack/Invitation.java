package levelzombies.jack;

import levelzombies.client.mob.JackItemRenderer;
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
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 찢어진 초대장. 밤에 서커스 천막에서 쓰면 다음 공연이 하드 잭의 공연이 된다. 크리에이티브에서는 천막도 부른다. */
public class Invitation extends Item {
    public Invitation(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(stack);
        CircusTent.Answer answer = CircusTent.of(world).invite(world, player);
        player.displayClientMessage(new TranslatableComponent("message.levelzombies.circus." + answer.name().toLowerCase(java.util.Locale.ROOT)), true);
        if (answer == CircusTent.Answer.INVITED && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.torn_invitation.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(JackItemRenderer.PROPERTIES);
    }
}
