package levelzombies.dex;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 좀비 도감. 쓰면 펼치고, 도감을 든 친구에게 쓰면 나눠 적는다. */
public final class DexBook extends Item {
    public DexBook(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer reader) DexEvents.open(reader);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player friend) || !isHeld(friend)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer one && friend instanceof ServerPlayer other) DexEvents.share(one, other);
        return InteractionResult.sidedSuccess(player.level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        lines.add(new TranslatableComponent(getDescriptionId() + ".share").withStyle(ChatFormatting.GRAY));
    }

    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof DexBook || player.getOffhandItem().getItem() instanceof DexBook;
    }

    static boolean isCarried(Player player) {
        return player.getOffhandItem().getItem() instanceof DexBook || player.getInventory().items.stream().anyMatch(stack -> stack.getItem() instanceof DexBook);
    }
}
