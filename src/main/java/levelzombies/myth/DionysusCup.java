package levelzombies.myth;

import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.myth.Potential.Option;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** [디오니소스의 잔] 마시면 무작위로 좋은 효과를 받고, 주변 동물과 주민이 춤춘다. */
public final class DionysusCup extends MythTool {
    private static final int DRINK_TICKS = 32;
    private static final int DANCE_TICKS = 90;
    private static final List<MobEffect> GOOD = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION, MobEffects.LUCK,
            MobEffects.JUMP, MobEffects.DAMAGE_RESISTANCE, MobEffects.DIG_SPEED, MobEffects.FIRE_RESISTANCE, MobEffects.ABSORPTION);

    DionysusCup(Properties properties) {
        super(properties);
    }

    @Override
    int seconds() {
        return 90;
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, SKILL_LEVEL, ULTIMATE_LEVEL, MAX_LEVEL};
    }

    /** 한 번에 받는 효과의 수. 1에서 4까지 */
    static int count(ItemStack stack) {
        return Math.min(4, 1 + MythGear.level(stack) / 8);
    }

    /** 효과의 가장 높은 단계. 0이 1단계 */
    static int strongest(ItemStack stack) {
        return Math.min(2, MythGear.level(stack) / 10);
    }

    static int duration(ItemStack stack) {
        return (int) ((30 + 150 * (power(stack) - 1) / (MAX_LEVEL - 1)) * Potential.more(stack, Option.LASTING));
    }

    static double range(ItemStack stack) {
        return 6 + power(stack) / 4.0 + Potential.sum(stack, Option.RANGE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (isResting(player, player.getItemInHand(hand))) return InteractionResultHolder.fail(player.getItemInHand(hand));
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide && user instanceof Player player) run(player, stack);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return DRINK_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    boolean work(Player player, ItemStack stack) {
        List<MobEffect> effects = new ArrayList<>(GOOD);
        Collections.shuffle(effects, player.getRandom());
        List<MobEffectInstance> drawn = new ArrayList<>();
        for (MobEffect effect : effects.subList(0, count(stack))) {
            // 같은 효과가 더 세질 수 없는 것은 1단계로 둔다.
            int amplifier = effect == MobEffects.FIRE_RESISTANCE ? 0 : player.getRandom().nextInt(strongest(stack) + 1);
            drawn.add(new MobEffectInstance(effect, duration(stack) * 20, amplifier));
        }
        double range = range(stack);
        drawn.forEach(effect -> player.addEffect(new MobEffectInstance(effect)));
        // [대축제] 함께 있는 친구도 받는다.
        if (MythGear.level(stack) >= MAX_LEVEL) {
            for (Player friend : player.level.players()) {
                if (friend == player || !friend.isAlive() || friend.distanceToSqr(player) > range * range) continue;
                drawn.forEach(effect -> friend.addEffect(new MobEffectInstance(effect)));
                Stage.show(Scene.WINE_FRIEND, friend);
            }
        }
        Stage.show(Scene.WINE, player, DANCE_TICKS / 20.0, range);
        dance(player, range);
        return true;
    }

    private static void dance(Player player, double range) {
        List<Mob> dancers = player.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range),
                mob -> (mob instanceof Animal || mob instanceof AbstractVillager) && mob.isAlive() && !mob.isVehicle() && !mob.isNoAi());
        for (int tick = 0; tick < DANCE_TICKS; tick += 5) {
            int beat = tick / 5;
            TickEndQueue.add(tick, () -> {
                for (int i = 0; i < dancers.size(); i++) step(dancers.get(i), beat + i);
            });
        }
        float[] tune = {1, 1.19F, 1.5F, 1.19F, 1.33F, 1.68F, 2, 1.68F};
        for (int i = 0; i < DANCE_TICKS / 5; i++) {
            float pitch = tune[i % tune.length];
            TickEndQueue.add(i * 5, () -> player.level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_HARP, SoundSource.PLAYERS, 0.8F, pitch));
        }
    }

    /** 통통 뛰며 몸을 좌우로 돌린다. */
    private static void step(Mob mob, int beat) {
        if (!mob.isAlive()) return;
        mob.getNavigation().stop();
        if (mob.isOnGround()) mob.setDeltaMovement(0, 0.28, 0);
        float yaw = mob.getYRot() + (beat % 4 < 2 ? 40 : -40);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }
}
