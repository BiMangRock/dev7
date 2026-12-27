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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 신수를 부르는 지팡이. 단계만큼 여러 마리를 부르고, 모자란 수만 다시 부른다. 웅크리고 쓰면 부를 신수를 바꾼다. */
public final class BeastStaff extends DawnRelic {
    private static final String CHOSEN = "Beast";
    /** 시든 지팡이를 쓸 때 드는 내 체력 */
    static final float PRICE = 2;

    private final boolean wilt;

    BeastStaff(boolean wilt, Properties properties) {
        super(properties);
        this.wilt = wilt;
    }

    public boolean isWilt() {
        return wilt;
    }

    public static int stage(ItemStack stack) {
        return Math.min(BeastKind.STAGES, level(stack) + 1);
    }

    public BeastKind chosen(ItemStack stack) {
        List<BeastKind> kinds = BeastKind.of(wilt);
        return kinds.get(stack.hasTag() ? Math.floorMod(stack.getTag().getInt(CHOSEN), kinds.size()) : 0);
    }

    @Override
    public int most() {
        return BeastKind.STAGES - 1;
    }

    @Override
    public long cost(int level) {
        return level + 1;
    }

    @Override
    public List<Stat> stats(ItemStack stack, int level) {
        int stage = Math.min(BeastKind.STAGES, level + 1);
        return List.of(new Stat("beasts", "heads", stage), new Stat("beast_health", "percent", 100 * BeastKind.health(stage)), new Stat("beast_might", "percent", 100 * BeastKind.might(stage)));
    }

    @Override
    public String model(ItemStack stack) {
        return wilt ? "grove/staff_wilt" : "grove/staff_spring";
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        BeastKind kind = chosen(stack);
        lines.add(new TranslatableComponent("levelzombies.beast.chosen", kind.title()).withStyle(ChatFormatting.AQUA));
        lines.add(kind.about().copy().withStyle(ChatFormatting.DARK_AQUA));
    }

    private static void tell(Player player, String key, Object... with) {
        player.displayClientMessage(new TranslatableComponent("levelzombies.beast." + key, with), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.consume(stack);
        if (player.isShiftKeyDown()) {
            stack.getOrCreateTag().putInt(CHOSEN, (chosen(stack).ordinal() + 1) % 4);
            BeastKind kind = chosen(stack);
            player.displayClientMessage(new TranslatableComponent("levelzombies.beast.pick", kind.title(), kind.about()).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1 + 0.15F * (kind.ordinal() % 4));
            return InteractionResultHolder.consume(stack);
        }
        if ((wilt ? Rest.WILT_STAFF : Rest.SPRING_STAFF).left(player) > 0 && !player.isCreative()) return InteractionResultHolder.fail(stack);
        if (Herd.count(player, wilt) >= stage(stack)) {
            // 단계를 올린 지팡이라면 이미 나온 신수도 강해진다.
            Herd.call(server, chosen(stack), stage(stack));
            tell(player, "full", stage(stack));
            return InteractionResultHolder.fail(stack);
        }
        if (wilt && !player.isCreative()) {
            if (player.getHealth() <= PRICE) {
                tell(player, "weak");
                return InteractionResultHolder.fail(stack);
            }
            player.setHealth(player.getHealth() - PRICE);
        }
        Herd.call(server, chosen(stack), stage(stack));
        level.playSound(null, player, wilt ? SoundEvents.SOUL_ESCAPE : SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, wilt ? 2 : 1, wilt ? 0.8F : 1.7F);
        player.swing(hand, true);
        return InteractionResultHolder.consume(stack);
    }

    /** 웅크리고 내 신수에게 쓰면 돌려보낸다. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.isShiftKeyDown() || !(target instanceof Beast beast) || !beast.isOwnedBy(player) || beast.kind().isWilt() != wilt) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            Herd.sendHome(server, beast);
            tell(player, "home", beast.kind().title());
        }
        return InteractionResult.sidedSuccess(player.level.isClientSide);
    }
}
