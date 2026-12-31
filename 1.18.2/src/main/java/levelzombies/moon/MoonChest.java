package levelzombies.moon;

import levelzombies.dex.DexItems;
import levelzombies.myth.God;
import levelzombies.myth.MythItems;
import levelzombies.relic.RelicItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.Random;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** 붉은 달을 버틴 사람이 받는 상자. 많이 잡을수록, 대장까지 잡으면 더 많이 들어 있다. */
public final class MoonChest extends Item {
    private static final String SLAIN = "Slain", CAPTAIN = "Captain";

    public MoonChest(Properties properties) {
        super(properties);
    }

    public static ItemStack of(int slain, boolean captain) {
        ItemStack chest = new ItemStack(DexItems.CHEST.get());
        chest.getOrCreateTag().putInt(SLAIN, slain);
        chest.getOrCreateTag().putBoolean(CAPTAIN, captain);
        return chest;
    }

    /** 정수, 큐브, 신화 조각, 낮은 확률로 보스 증표 */
    public static List<ItemStack> loot(int slain, boolean captain, Random random) {
        List<ItemStack> loot = new ArrayList<>();
        loot.add(new ItemStack(MythItems.ESSENCE.get(), 8 + Math.min(24, slain / 2)));
        loot.add(new ItemStack(MythItems.CUBE.get(), captain ? 4 : 2));
        for (int i = 0; i < (captain ? 3 : 1); i++) loot.add(new ItemStack(MythItems.fragment(God.values()[random.nextInt(God.values().length)])));
        if (random.nextFloat() < (captain ? 0.3F : 0.1F)) loot.add(new ItemStack(RelicItems.TOKEN.get()));
        return loot;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack chest = player.getItemInHand(hand);
        if (level instanceof ServerLevel world) {
            List<ItemStack> loot = loot(chest.hasTag() ? chest.getTag().getInt(SLAIN) : 0, chest.hasTag() && chest.getTag().getBoolean(CAPTAIN), player.getRandom());
            chest.shrink(1);
            for (ItemStack stack : loot) ItemHandlerHelper.giveItemToPlayer(player, stack);
            world.playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1, 0.9F);
            world.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
            world.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.7), player.getZ(), 16, 0.5, 0.4, 0.5, 0.03);
        }
        return InteractionResultHolder.sidedSuccess(chest, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        if (!stack.hasTag()) return;
        lines.add(new TranslatableComponent(getDescriptionId() + ".slain", stack.getTag().getInt(SLAIN)).withStyle(ChatFormatting.RED));
        if (stack.getTag().getBoolean(CAPTAIN)) lines.add(new TranslatableComponent(getDescriptionId() + ".captain").withStyle(ChatFormatting.GOLD));
    }
}
