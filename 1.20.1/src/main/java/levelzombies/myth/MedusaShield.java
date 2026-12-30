package levelzombies.myth;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.growth.TickEndQueue;
import levelzombies.mob.Petrify;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** [메두사의 방패] 막을 때마다 때린 적이 굳는다. 석화의 시선, 뱀의 정원 */
public final class MedusaShield extends ShieldItem implements MythWeapon {
    /** 이만큼 막으면 돌이 된다. */
    private static final int BLOCKS = 3;
    private static final int COUNT_TICKS = 200;
    private static final String COUNT = "LevelZombiesBlocked";
    private static final int GAZE_AFTER = 40;
    private static final int GAZE_TICKS = 66;
    private static final int GAZE_COOLDOWN = 160;
    private static final double GAZE_RANGE = 7;
    private static final double GAZE_ANGLE = 35;
    private static final double GARDEN_RANGE = 7;
    /** 뱀이 기어가는 시간과 묶인 적이 돌이 되는 시간 */
    private static final int BIND_AFTER = 22;
    private static final int STONE_AFTER = 45;

    MedusaShield(Properties properties) {
        super(properties);
    }

    @Override
    public float baseDamage() {
        return 5;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND ? MythWeapon.attributes(stack, BASE_ATTACK_DAMAGE_UUID, BASE_ATTACK_SPEED_UUID, 1.4) : ImmutableMultimap.of();
    }

    /** 방패가 막은 피해로도 큰다. */
    static void onBlock(Player player, ItemStack stack, @Nullable LivingEntity attacker, float blocked) {
        MythGear.addExperience(player, stack, Math.min(20, blocked) * 2);
        MythWeapon.addGauge(stack, Math.min(20, blocked) * 1.5F);
        if (attacker == null || !Foes.isFoe(player, attacker) || Foes.isBoss(attacker)) return;
        var data = attacker.getPersistentData();
        long now = player.level().getGameTime();
        int count = now - data.getLong(COUNT + "At") > COUNT_TICKS ? 1 : data.getInt(COUNT) + 1;
        data.putInt(COUNT, count % BLOCKS);
        data.putLong(COUNT + "At", now);
        Petrify.gain(attacker, count >= BLOCKS ? 100 : 100F * count / BLOCKS + 2 - Petrify.amount(attacker));
        Stage.show(Scene.BLOCKED, player, attacker, 0, count, List.of());
        player.level().playSound(null, player.blockPosition(), ModSounds.MEDUSA_SHIELD_BLOCK, SoundSource.PLAYERS, 1, 1);
    }

    // ---- 석화의 시선 ----

    /** 눈이 떠 있는가. 모습도 이것을 보고 정한다. */
    public static boolean isGazing(ItemStack stack, Level level) {
        return level.getGameTime() < MythGear.data(stack).getLong("GazeUntil");
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (level.isClientSide || !(user instanceof Player player) || MythGear.level(stack) < SKILL_LEVEL) return;
        long now = level.getGameTime();
        int held = getUseDuration(stack) - left;
        if (isGazing(stack, level)) {
            float speed = 1.6F + 0.25F * MythGear.rank(stack);
            for (LivingEntity foe : Foes.inFront(player, GAZE_RANGE, GAZE_ANGLE)) {
                if (Foes.isBoss(foe) || !player.hasLineOfSight(foe)) continue;
                boolean before = Petrify.isStatue(foe);
                Petrify.gain(foe, speed);
                if (!before && Petrify.isStatue(foe)) MythGear.addExperience(player, stack, 15);
            }
        } else if (held >= GAZE_AFTER && now >= MythGear.data(stack).getLong("GazeReady")) {
            MythGear.edit(stack).putLong("GazeUntil", now + GAZE_TICKS);
            MythGear.edit(stack).putLong("GazeReady", now + GAZE_TICKS + MythWeapon.cooldown(stack, GAZE_COOLDOWN));
            Stage.show(Scene.GAZE, player, GAZE_TICKS / 20.0, GAZE_RANGE);
            level.playSound(null, player.blockPosition(), ModSounds.MEDUSA_SHIELD_GAZE, SoundSource.PLAYERS, 1, 1);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (!level.isClientSide && isGazing(stack, level)) closeEye(user, stack);
    }

    private static void closeEye(LivingEntity user, ItemStack stack) {
        MythGear.edit(stack).putLong("GazeUntil", 0);
        Stage.show(Scene.STOP, user);
    }

    // ---- 뱀의 정원 ----

    /** 막으면서 좌클릭했을 때 */
    public static void garden(Player player) {
        ItemStack stack = player.getUseItem();
        if (!(stack.getItem() instanceof MedusaShield) || !MythWeapon.isCharged(stack)) return;
        MythWeapon.setGauge(stack, 0);
        int count = 5 + 2 * (MythGear.rank(stack) - 4);
        List<LivingEntity> foes = Foes.around(player, player.position(), GARDEN_RANGE);
        List<LivingEntity> bound = List.copyOf(foes.subList(0, Math.min(count, foes.size())));
        List<Vec3> places = bound.stream().map(LivingEntity::position).toList();
        Vec3 ahead = player.position().add(Vec3.directionFromRotation(0, player.getYRot()));
        Stage.showFrom(Scene.GARDEN, player, player.position(), ahead, STONE_AFTER / 20.0, GARDEN_RANGE, places);
        player.level().playSound(null, player.blockPosition(), ModSounds.MEDUSA_SHIELD_GARDEN, SoundSource.PLAYERS, 1.5F, 1);
        // 뱀이 닿기 전에 달아나지 못하게 처음부터 묶는다.
        for (LivingEntity foe : bound) if (!Foes.isBoss(foe)) CrowdControl.hold(foe, STONE_AFTER + 5);
        float damage = 4 + 2 * MythGear.rank(stack);
        for (LivingEntity foe : bound) {
            TickEndQueue.add(BIND_AFTER, () -> {
                if (foe.isAlive()) MythDamage.strike(player, stack, foe, damage, true);
            });
            TickEndQueue.add(STONE_AFTER, () -> {
                if (!foe.isAlive() || Foes.isBoss(foe)) return;
                Petrify.gain(foe, 100);
                MythDamage.strike(player, stack, foe, damage, true);
            });
        }
    }

    // ---- 함께 쓰는 것 ----

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        MythGear.describe(stack, lines);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return MythGear.isSwapped(from, to, slotChanged);
    }

    @Override
    public boolean canContinueUsing(ItemStack from, ItemStack to) {
        return from.getItem() == to.getItem();
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return false;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        MythGear.look(consumer);
    }

    static boolean isHeldBy(LivingEntity entity) {
        return !MythGear.held(entity, MythItems.MEDUSA_SHIELD.get()).isEmpty();
    }

    /** 뱀독과 석화가 다가왔을 때 */
    static void showImmune(LivingEntity entity) {
        long now = entity.level().getGameTime();
        if (now < entity.getPersistentData().getLong("LevelZombiesDodge")) return;
        entity.getPersistentData().putLong("LevelZombiesDodge", now + 60);
        Stage.show(Scene.SHIELD_IMMUNE, entity);
        entity.level().playSound(null, entity.blockPosition(), ModSounds.SHIELD_IMMUNE, SoundSource.PLAYERS, 0.8F, 1);
    }

    /** 석화를 막았으면 true */
    public static boolean blocksPetrify(LivingEntity entity) {
        if (!isHeldBy(entity)) return false;
        showImmune(entity);
        return true;
    }
}
