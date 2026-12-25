package levelzombies.myth;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 생활용 신화 도구. 쓸 때마다 크고, 레벨이 오르면 하는 일이 커진다. */
abstract class MythTool extends MythGear.Base {
    private static final String READY = "Ready";

    MythTool(Properties properties) {
        super(properties);
    }

    /** 1레벨에서 다시 쓸 때까지의 초. 한 번 쓸 때 얻는 경험치이기도 해서, 자주 못 쓰는 도구도 똑같이 큰다. */
    abstract int seconds();

    /** 지금 레벨에서 다시 쓸 때까지의 초 */
    int cooldown(ItemStack stack) {
        return seconds();
    }

    /** 할 일이 없었으면 false. 그때는 다시 바로 쓸 수 있다. */
    abstract boolean work(Player player, ItemStack stack);

    /** 도구를 쓴 시간이 경험치다. 10레벨까지 약 30분, 25레벨까지 약 2시간 반 어치 */
    @Override
    public int experienceToNext(int level) {
        return 105 + 24 * (level - 1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isResting(player, stack)) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) run(player, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** 다시 접속하면 게임이 쿨타임을 잊으므로 아이템에도 적어 두고 되살린다. */
    final boolean isResting(Player player, ItemStack stack) {
        long left = MythGear.data(stack).getLong(READY) - player.level.getGameTime();
        if (left <= 0 || left > cooldown(stack) * 20L || player.isCreative()) return false;
        player.getCooldowns().addCooldown(this, (int) left);
        return true;
    }

    final void run(Player player, ItemStack stack) {
        if (!work(player, stack)) return;
        int ticks = player.isCreative() ? 20 : cooldown(stack) * 20;
        MythGear.edit(stack).putLong(READY, player.level.getGameTime() + ticks);
        player.getCooldowns().addCooldown(this, ticks);
        MythGear.addExperience(player, stack, seconds());
    }
}
