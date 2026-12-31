package levelzombies.myth;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import levelzombies.ability.Seals;
import levelzombies.myth.Potential.Option;
import levelzombies.relic.SoulPowers;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;

import java.util.UUID;

/** 적과 싸우며 크는 무기. 게이지가 차면 궁극기를 쓴다. */
public interface MythWeapon extends MythGear {
    int MAX_GAUGE = 100;
    /** 네더라이트 검의 세 배. 별과 잠재능력을 더해도 넘지 않는다. */
    float MAX_DAMAGE = 24;
    UUID HEALTH = UUID.fromString("0d0c2b55-6f0a-4a5e-9a39-6f9f5a1f6d11");
    UUID SPEED = UUID.fromString("0d0c2b55-6f0a-4a5e-9a39-6f9f5a1f6d12");

    static float gauge(ItemStack stack) {
        return MythGear.data(stack).getFloat("Gauge");
    }

    static void setGauge(ItemStack stack, float gauge) {
        MythGear.edit(stack).putFloat("Gauge", Mth.clamp(gauge, 0, MAX_GAUGE));
    }

    /** 궁극기를 배우기 전에는 모으지 않는다. */
    static void addGauge(ItemStack stack, float amount) {
        if (MythGear.level(stack) >= ULTIMATE_LEVEL && gauge(stack) < MAX_GAUGE) setGauge(stack, gauge(stack) + amount * Potential.more(stack, Option.GAUGE));
    }

    /** 시험용. 게이지와 영혼을 가득 채운다. */
    static void fill(ItemStack stack) {
        if (!(stack.getItem() instanceof MythWeapon)) return;
        setGauge(stack, MAX_GAUGE);
        if (stack.getItem() instanceof HadesScythe) HadesScythe.setSouls(stack, HadesScythe.MAX_SOULS);
    }

    static boolean isCharged(ItemStack stack) {
        return MythGear.level(stack) >= ULTIMATE_LEVEL && gauge(stack) >= MAX_GAUGE && !Seals.isSealed(stack);
    }

    /** 준 피해가 경험치다. 10레벨까지 약 2100, 25레벨까지 약 10600 */
    @Override
    default int experienceToNext(int level) {
        return 120 + 28 * (level - 1);
    }

    @Override
    default int[] unlocks() {
        return new int[]{1, SKILL_LEVEL, ULTIMATE_LEVEL, MAX_LEVEL};
    }

    /** 1레벨의 공격력. 네더라이트 검은 8이다. */
    float baseDamage();

    static float damage(ItemStack stack) {
        float plain = ((MythWeapon) stack.getItem()).baseDamage() + 0.2F * (MythGear.level(stack) - 1) + 0.4F * StarForce.stars(stack);
        return Math.min(MAX_DAMAGE, plain * Potential.more(stack, Option.ATTACK));
    }

    /** 스킬의 피해. 별 하나에 3%씩 세진다. */
    static float skillDamage(ItemStack stack, float damage) {
        return damage * (Potential.more(stack, Option.SKILL) + 0.03F * StarForce.stars(stack));
    }

    /** 잠재능력으로 줄어든 쿨타임 */
    static int cooldown(ItemStack stack, int ticks) {
        return (int) (ticks * Math.max(0.5F, 2 - Potential.more(stack, Option.COOLDOWN)));
    }

    static Multimap<Attribute, AttributeModifier> attributes(ItemStack stack, UUID damageId, UUID speedId, double speed) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> found = ImmutableMultimap.builder();
        found.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(damageId, "Weapon modifier", damage(stack) - 1, AttributeModifier.Operation.ADDITION));
        found.put(Attributes.ATTACK_SPEED, new AttributeModifier(speedId, "Weapon modifier", speed - 4, AttributeModifier.Operation.ADDITION));
        int health = Potential.sum(stack, Option.HEALTH), quick = Potential.sum(stack, Option.SPEED);
        // 한 칸이 체력 2다.
        if (health > 0) found.put(Attributes.MAX_HEALTH, new AttributeModifier(HEALTH, "Potential", health * 2, AttributeModifier.Operation.ADDITION));
        if (quick > 0) found.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED, "Potential", quick / 100.0, AttributeModifier.Operation.MULTIPLY_BASE));
        return found.build();
    }

    /** 검과 낫: 우클릭을 톡 누르면 스킬, 1초 누르면 궁극기 */
    abstract class Blade extends MythGear.Base implements MythWeapon {
        private static final int ULTIMATE_TICKS = 20;
        private static final int USE_TICKS = 72000;

        private final float damage;
        private final double speed;

        Blade(Properties properties, float damage, double speed) {
            super(properties);
            this.damage = damage;
            this.speed = speed;
        }

        @Override
        public float baseDamage() {
            return damage;
        }

        /** 쓴 다음 다시 쓸 때까지의 틱 */
        abstract int skill(Player player, ItemStack stack);

        abstract void ultimate(Player player, ItemStack stack);

        boolean canUseSkill(ItemStack stack) {
            return MythGear.level(stack) >= SKILL_LEVEL && !Seals.isSealed(stack);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            // 왼손에 방패가 있으면 웅크리고 우클릭해서 막는다.
            boolean block = hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()
                    && player.getOffhandItem().canPerformAction(ToolActions.SHIELD_BLOCK);
            if (!block && hand == InteractionHand.MAIN_HAND && SoulPowers.ride(player, stack)) return InteractionResultHolder.consume(stack);
            if (block || !canUseSkill(stack) && !isCharged(stack)) return InteractionResultHolder.pass(stack);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
            if (USE_TICKS - left < ULTIMATE_TICKS || !isCharged(stack) || !(user instanceof Player player)) return;
            player.stopUsingItem();
            // 버튼을 떼기 전에 스킬이 이어서 나가지 않게 한다.
            player.getCooldowns().addCooldown(this, 30);
            if (level.isClientSide) return;
            setGauge(stack, 0);
            ultimate(player, stack);
        }

        @Override
        public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
            if (level.isClientSide || !(user instanceof Player player) || !canUseSkill(stack)) return;
            player.getCooldowns().addCooldown(this, cooldown(stack, skill(player, stack)));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return USE_TICKS;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.NONE;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
            return slot == EquipmentSlot.MAINHAND ? attributes(stack, BASE_ATTACK_DAMAGE_UUID, BASE_ATTACK_SPEED_UUID, speed) : ImmutableMultimap.of();
        }

        @Override
        public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
            return !player.isCreative();
        }
    }
}
