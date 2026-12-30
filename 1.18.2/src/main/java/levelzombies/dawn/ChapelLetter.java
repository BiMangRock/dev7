package levelzombies.dawn;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * 여명의 초대장. 교회 밖을 떠도는 신자를 베면 나온다. 예배당이 열릴 자리가 적혀 있고, 들고 있으면 그 자리에 빛기둥이 보인다.
 * 거기서 펼치면 여명의 종 없이 예배당이 열린다.
 */
public class ChapelLetter extends Item {
    private static final String X = "ChapelX";
    private static final String Z = "ChapelZ";
    private static final int NEAREST = 150;
    private static final int FARTHEST = 300;
    private static final int TRIES = 24;
    /** 적힌 자리에서 이만큼 안이면 열린다. */
    private static final double ARRIVED = 10;

    public ChapelLetter(Properties properties) {
        super(properties);
    }

    /** from에서 걸어갈 만한 곳을 적어 준다. */
    static ItemStack create(ServerLevel level, BlockPos from) {
        ItemStack stack = new ItemStack(DawnItems.INVITATION.get());
        write(level, stack, from);
        return stack;
    }

    /** 바다가 아닌 곳을 고른다. */
    private static void write(ServerLevel level, ItemStack stack, BlockPos from) {
        BlockPos spot = from;
        for (int i = 0; i < TRIES; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = NEAREST + level.random.nextInt(FARTHEST - NEAREST);
            spot = new BlockPos(from.getX() + Math.cos(angle) * far, 64, from.getZ() + Math.sin(angle) * far);
            Biome.BiomeCategory land = Biome.getBiomeCategory(level.getNoiseBiome(spot.getX() >> 2, 16, spot.getZ() >> 2));
            if (level.getWorldBorder().isWithinBounds(spot) && land != Biome.BiomeCategory.OCEAN && land != Biome.BiomeCategory.RIVER) break;
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(X, spot.getX());
        tag.putInt(Z, spot.getZ());
    }

    /** 적힌 자리. 높이는 뜻이 없다. 아직 적히지 않았으면 null */
    @Nullable
    public static BlockPos spot(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return stack.getItem() instanceof ChapelLetter && tag != null && tag.contains(X) ? new BlockPos(tag.getInt(X), 64, tag.getInt(Z)) : null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(stack);
        player.getCooldowns().addCooldown(this, 20);
        if (level.dimension() != Level.OVERWORLD) {
            player.displayClientMessage(new TranslatableComponent("message.levelzombies.chapel.not_here"), true);
            return InteractionResultHolder.consume(stack);
        }
        if (spot(stack) == null) write(world, stack, player.blockPosition());
        BlockPos spot = spot(stack);
        double x = spot.getX() + 0.5 - player.getX(), z = spot.getZ() + 0.5 - player.getZ(), far = Math.sqrt(x * x + z * z);
        if (far > ARRIVED) {
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
            player.displayClientMessage(new TranslatableComponent("message.levelzombies.invitation.where", direction(x, z), (int) far, spot.getX(), spot.getZ()), true);
            return InteractionResultHolder.consume(stack);
        }
        Chapel.Answer answer = Chapel.call(world, player);
        player.displayClientMessage(new TranslatableComponent("message.levelzombies.chapel." + answer.name().toLowerCase(Locale.ROOT)), true);
        if (answer == Chapel.Answer.CALLED && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    /** 북쪽부터 시계 방향으로 여덟 방향 */
    private static Component direction(double x, double z) {
        int turn = Math.floorMod(Math.round((float) (Mth.atan2(x, -z) / Mth.HALF_PI * 2)), 8);
        return new TranslatableComponent("message.levelzombies.invitation.way." + turn);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        BlockPos spot = spot(stack);
        if (spot != null) lines.add(new TranslatableComponent("item.levelzombies.dawn_invitation.spot", spot.getX(), spot.getZ()).withStyle(ChatFormatting.GOLD));
        lines.add(new TranslatableComponent("item.levelzombies.dawn_invitation." + (spot == null ? "blank" : "hint")).withStyle(ChatFormatting.GRAY));
    }
}
