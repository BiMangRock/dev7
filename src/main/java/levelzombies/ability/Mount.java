package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.HorseArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Random;
import java.util.UUID;

/** 기마병의 말과, 말이 죽은 뒤의 광포화 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Mount {
    private static final String MOUNT = "LevelZombiesMount";
    private static final UUID MODIFIER = UUID.fromString("a2f4b8de-31c5-4e0b-9f39-61b7e0a4cc15");
    private static final double HORSE_HEALTH = 15;
    private static final double HORSE_SPEED = 0.2;
    private static final int LONELY_TICKS = 200;
    private static final int RAGE_STAGE_TICKS = 100;

    private Mount() {
    }

    public static boolean isMount(Entity entity) {
        return entity instanceof SkeletonHorse && entity.getPersistentData().contains(MOUNT);
    }

    @Nullable
    static SkeletonHorse horseOf(Zombie zombie) {
        return zombie.getVehicle() instanceof SkeletonHorse horse && isMount(horse) && horse.isAlive() ? horse : null;
    }

    /** 기마병이면 매 틱 부른다. */
    public static void onTick(Zombie zombie, ZombieData data) {
        switch (data.horseState()) {
            case ZombieData.HORSE_NONE -> give(zombie, data);
            case ZombieData.HORSE_RIDING -> {
                if (horseOf(zombie) == null) returnToHorse(zombie, data);
            }
            default -> {
                if (data.isRaging()) rage(zombie, data);
            }
        }
    }

    private static void give(Zombie zombie, ZombieData data) {
        SkeletonHorse horse = EntityType.SKELETON_HORSE.create(zombie.level);
        if (horse == null) return;
        zombie.stopRiding();
        horse.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getYRot(), 0);
        horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HORSE_HEALTH);
        horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(HORSE_SPEED);
        horse.getPersistentData().put(MOUNT, new CompoundTag());
        zombie.level.addFreshEntity(horse);
        zombie.startRiding(horse, true);
        data.setHorse(horse.getUUID());
        rollArmor(horse, data.grade(), zombie.getRandom());
        refresh(zombie, data);
        horse.setHealth(horse.getMaxHealth());
    }

    /** 말에서 떨어졌으면 다시 타고, 말이 죽었으면 광포화한다. */
    private static void returnToHorse(Zombie zombie, ZombieData data) {
        Entity horse = data.horse() == null ? null : ((ServerLevel) zombie.level).getEntity(data.horse());
        if (horse instanceof SkeletonHorse alive && alive.isAlive() && !alive.isVehicle()) {
            if (alive.distanceToSqr(zombie) < 256) zombie.startRiding(alive, true);
            return;
        }
        if (horse != null && horse.isAlive()) return;
        zombie.stopRiding();
        data.loseHorse(true);
        zombie.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.2F);
        ZombieStats.refresh(zombie, data);
    }

    // ---- 능력치와 갑옷 ----

    /** [군마]와 갑옷을 말에 적용한다. 현재 체력은 채우지 않는다. */
    public static void refresh(Zombie zombie, ZombieData data) {
        SkeletonHorse horse = horseOf(zombie);
        if (horse == null) return;
        int lv = data.level(KindAbilities.WAR_HORSE);
        set(horse, Attributes.MAX_HEALTH, 5 * lv, Operation.ADDITION);
        set(horse, Attributes.MOVEMENT_SPEED, 0.05 * lv, Operation.MULTIPLY_BASE);
        int armor = horse.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HorseArmorItem item ? item.getProtection() : 0;
        set(horse, Attributes.ARMOR, armor, Operation.ADDITION);
    }

    private static void set(SkeletonHorse horse, Attribute type, double amount, Operation operation) {
        horse.getAttribute(type).removeModifier(MODIFIER);
        if (amount != 0) horse.getAttribute(type).addPermanentModifier(new AttributeModifier(MODIFIER, "levelzombies", amount, operation));
    }

    /** 승급했을 때. 이미 입은 갑옷보다 나빠지지는 않는다. */
    public static void onPromote(Zombie zombie, ZombieData data) {
        SkeletonHorse horse = horseOf(zombie);
        if (horse == null) return;
        rollArmor(horse, data.grade(), zombie.getRandom());
        refresh(zombie, data);
    }

    private static void rollArmor(SkeletonHorse horse, int grade, Random random) {
        if (grade < 3 || random.nextFloat() >= Ability.at(grade - 2, 0.5, 0.6, 0.7)) return;
        ItemStack armor = new ItemStack(grade == 3 ? Items.IRON_HORSE_ARMOR : Items.DIAMOND_HORSE_ARMOR);
        if (grade >= 5) armor.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 1 + random.nextInt(3));
        if (value(armor) <= value(horse.getItemBySlot(EquipmentSlot.CHEST))) return;
        horse.setItemSlot(EquipmentSlot.CHEST, armor);
        horse.setDropChance(EquipmentSlot.CHEST, 0);
    }

    private static int value(ItemStack armor) {
        int protection = armor.getItem() instanceof HorseArmorItem item ? item.getProtection() : 0;
        return protection * 10 + EnchantmentHelper.getItemEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, armor);
    }

    // ---- 부딪힘 ----

    private static final String TRAMPLED = "LevelZombiesTrampled";

    /** 달리는 말에 닿은 적은 1초에 한 번까지 다친다. */
    static void trample(Zombie zombie, ZombieData data, SkeletonHorse horse) {
        double moved = Math.hypot(horse.getX() - horse.xo, horse.getZ() - horse.zo);
        if (moved < 0.12) return;
        long now = zombie.level.getGameTime();
        float damage = (float) Ability.at(data.level(KindAbilities.WAR_HORSE) + 1, 4, 4.5, 5, 6, 7, 8);
        for (LivingEntity victim : zombie.level.getEntitiesOfClass(LivingEntity.class, horse.getBoundingBox().inflate(0.3), Sides::isFoe)) {
            if (now < victim.getPersistentData().getLong(TRAMPLED)) continue;
            victim.getPersistentData().putLong(TRAMPLED, now + 20);
            Sides.strike(zombie, victim, damage, "trample");
            victim.knockback(1, horse.getX() - victim.getX(), horse.getZ() - victim.getZ());
            victim.hurtMarked = true;
        }
    }

    // ---- 광포화 ----

    private static void rage(Zombie zombie, ZombieData data) {
        if (zombie.getTarget() != null && data.addRageTick() % RAGE_STAGE_TICKS == 0) {
            ZombieStats.refresh(zombie, data);
            zombie.playSound(SoundEvents.RAVAGER_ROAR, 0.7F, 1.4F);
        }
        if (zombie.tickCount % 4 != 0) return;
        ((ServerLevel) zombie.level).sendParticles(DustParticleOptions.REDSTONE, zombie.getX(), zombie.getY(0.7), zombie.getZ(),
                Math.min(10, 1 + data.rageStage()), 0.3, 0.5, 0.3, 0);
    }

    /** 주인을 잃은 말은 잠시 뒤 사라진다. 스켈레톤 말은 저절로 사라지지 않아서 계속 쌓이기 때문이다. */
    @SubscribeEvent
    public static void onHorseTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity().level instanceof ServerLevel level) || !isMount(event.getEntity())) return;
        SkeletonHorse horse = (SkeletonHorse) event.getEntity();
        // 게임의 말은 길들지 않으면 탄 몹을 떨어뜨리므로 행동을 모두 지우고 기마병이 직접 몬다.
        if (!horse.goalSelector.getAvailableGoals().isEmpty()) horse.goalSelector.removeAllGoals();
        CompoundTag tag = horse.getPersistentData().getCompound(MOUNT);
        if (horse.isVehicle()) {
            tag.remove("Lonely");
            return;
        }
        int lonely = tag.getInt("Lonely") + 1;
        tag.putInt("Lonely", lonely);
        if (lonely < LONELY_TICKS) return;
        level.sendParticles(ParticleTypes.POOF, horse.getX(), horse.getY(0.5), horse.getZ(), 20, 0.5, 0.5, 0.5, 0.02);
        horse.discard();
    }

    static Vec3 flat(Vec3 vector) {
        return new Vec3(vector.x, 0, vector.z).normalize();
    }
}
