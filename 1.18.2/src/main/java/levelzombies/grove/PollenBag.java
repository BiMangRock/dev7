package levelzombies.grove;

import levelzombies.reward.DawnRelic;
import levelzombies.reward.Rest;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 던지면 구름이 퍼지는 주머니. 없어지지 않는다. 웅크리고 쓰면 가루를 바꾼다. */
public final class PollenBag extends DawnRelic {
    private static final String CHOSEN = "Dust";
    private static final int REST = 160;

    PollenBag(Properties properties) {
        super(properties);
    }

    public static Dust chosen(ItemStack stack) {
        return Dust.values()[stack.hasTag() ? Math.floorMod(stack.getTag().getInt(CHOSEN), Dust.values().length) : 0];
    }

    /** 단계가 없다. */
    @Override
    public int most() {
        return 0;
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        return List.of(new Stat("wide", "blocks", JadeCloud.WIDE), new Stat("stay", "seconds", JadeCloud.TICKS / 20.0));
    }

    @Override
    public String model(ItemStack stack) {
        return "grove/pouch_" + chosen(stack).id();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(new TranslatableComponent("levelzombies.dust.chosen", chosen(stack).title()).withStyle(ChatFormatting.AQUA));
        lines.add(chosen(stack).about().copy().withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (player.isShiftKeyDown()) {
            stack.getOrCreateTag().putInt(CHOSEN, (chosen(stack).ordinal() + 1) % Dust.values().length);
            player.displayClientMessage(new TranslatableComponent("levelzombies.beast.pick", chosen(stack).title(), chosen(stack).about()).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, player, SoundEvents.AZALEA_LEAVES_HIT, SoundSource.PLAYERS, 1, 1.3F);
            return InteractionResultHolder.consume(stack);
        }
        if (Rest.POLLEN_BAG.left(player) > 0 && !player.isCreative()) return InteractionResultHolder.fail(stack);
        JadePouch pouch = Grove.JADE_POUCH.get().create(level);
        pouch.toss(player, chosen(stack));
        level.addFreshEntity(pouch);
        level.playSound(null, player, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1, 0.7F);
        if (!player.isCreative()) Rest.POLLEN_BAG.start(server, REST);
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }
}
