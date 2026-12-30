package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.myth.MythEvents;
import levelzombies.myth.MythItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 결백의 파편. 간직해도 되고, 깨뜨리면 신화의 정수와 큐브가 된다. 깨뜨리는 순간 몸의 상처와 나쁜 효과가 씻긴다. */
public class InnocenceShard extends Item {
    private static final int ESSENCE = 24;
    private static final int ESSENCE_MORE = 9;
    private static final int CUBES = 4;

    public InnocenceShard(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // 실수로 깨지 않게 웅크려야 한다.
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(stack);
        stack.shrink(1);
        player.setHealth(player.getMaxHealth());
        player.getActiveEffects().stream().map(effect -> effect.getEffect()).filter(effect -> !effect.isBeneficial()).toList().forEach(player::removeEffect);
        give(player, MythItems.ESSENCE.get(), ESSENCE + player.getRandom().nextInt(ESSENCE_MORE));
        give(player, MythItems.CUBE.get(), CUBES);
        world.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.7), player.getZ(), 50, 0.3, 0.5, 0.3, 0.12);
        world.playSound(null, player, ModSounds.DAWN_SHARD, SoundSource.PLAYERS, 1.5F, 1.1F);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    private static void give(Player player, Item item, int count) {
        for (int left = MythEvents.amount(item, count, player.getRandom()); left > 0; left -= item.getMaxStackSize()) {
            ItemStack stack = new ItemStack(item, Math.min(left, item.getMaxStackSize()));
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.innocence_shard.hint").withStyle(ChatFormatting.GRAY));
    }
}
