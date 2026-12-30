package levelzombies.relic;

import levelzombies.ModSounds;
import levelzombies.mob.Petrify;
import levelzombies.myth.Foes;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** [메두사의 눈] 우클릭을 누르고 있으면 앞의 적이 돌이 된다. 돌이 된 적을 깨면 전리품이 두 배로 나온다. */
public final class MedusaEye extends Relic {
    private static final int MOST_TICKS = 120;
    private static final int COOLDOWN = 100;
    private static final double RANGE = 10;
    private static final double ANGLE = 38;
    private static final float SPEED = 5;
    /** 눈으로 굳힌 적은 깰 시간이 넉넉하게 오래 굳어 있는다. */
    private static final int STONE_TICKS = 120;
    static final String STONED = "LevelZombiesEyeStone";

    MedusaEye(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            RelicCue.GAZE.show(player, null, MOST_TICKS / 20.0, List.of());
            Crown.sound(player, ModSounds.MEDUSA_SHIELD_GAZE, 1, 1);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (level.isClientSide || !(user instanceof Player player)) return;
        for (LivingEntity foe : Foes.inFront(player, RANGE, ANGLE)) {
            if (Foes.isBoss(foe) || Petrify.isStatue(foe) || !player.hasLineOfSight(foe)) continue;
            Petrify.gain(foe, SPEED);
            if (!Petrify.isStatue(foe)) continue;
            Petrify.harden(foe, STONE_TICKS);
            foe.getPersistentData().putLong(STONED, level.getGameTime() + STONE_TICKS);
        }
    }

    /** 이 눈으로 굳어 있는 적인가 */
    static boolean isStoned(LivingEntity entity) {
        return Petrify.isStatue(entity) && entity.level().getGameTime() <= entity.getPersistentData().getLong(STONED);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        rest(user);
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        rest(user);
    }

    private void rest(LivingEntity user) {
        if (user instanceof Player player) player.getCooldowns().addCooldown(this, COOLDOWN);
        if (!user.level().isClientSide) Stage.show(Scene.STOP, user);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return MOST_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }
}
