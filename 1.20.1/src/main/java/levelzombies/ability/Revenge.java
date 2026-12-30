package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.LevelZombies;
import levelzombies.growth.TickEndQueue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import net.minecraft.util.RandomSource;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** [삼지창의 복수] 삼지창, 벌, 물약 중 하나로 반격한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Revenge {
    /** 반격으로 나온 것에 붙이는 표시. 반격이 다시 반격을 부르지 않게 한다. */
    private static final String MARK = "LevelZombiesRevenge";
    private static final String OWNER = "LevelZombiesOwner";
    private static final String HARMLESS_STING = "LevelZombiesNoPoison";
    private static final String EXPIRES = "LevelZombiesExpires";
    private static final float TRIDENT_DAMAGE = 5;
    private static final int MAX_BEES = 5;
    private static final int BEE_TICKS = 300;
    private static final List<MobEffect> KINDS = List.of(MobEffects.POISON, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.WITHER);

    private Revenge() {
    }

    public static boolean isRevenge(Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean(MARK);
    }

    static void strike(Zombie zombie, LivingEntity target, int lv) {
        switch (zombie.getRandom().nextInt(3)) {
            case 0 -> throwTridents(zombie, target, lv);
            case 1 -> releaseBees(zombie, target, (int) Ability.at(lv, 1, 1, 2, 2, 3), true);
            default -> throwPotions(zombie, target, (int) Ability.at(lv, 1, 1, 1, 2, 2), lv >= 3 ? 4 : 3);
        }
    }

    public static void throwTridents(Zombie zombie, LivingEntity target, int count) {
        for (int i = 0; i < count; i++) {
            ThrownTrident trident = new ThrownTrident(zombie.level(), zombie, new ItemStack(Items.TRIDENT));
            trident.getPersistentData().putBoolean(MARK, true);
            trident.pickup = AbstractArrow.Pickup.DISALLOWED;
            Vec3 aim = aim(trident, target, 0.2).yRot((float) Math.toRadians(12 * (i - (count - 1) / 2.0)));
            trident.shoot(aim.x, aim.y, aim.z, 1.6F, 2);
            zombie.level().addFreshEntity(trident);
            TickEndQueue.add(100, trident::discard);
        }
        showCounter(zombie, target, 1.6);
        zombie.playSound(ModSounds.TRIDENT_THROW, 1, 1);
    }

    public static void releaseBees(Zombie zombie, LivingEntity target, int count, boolean poisonous) {
        long mine = zombie.level().getEntitiesOfClass(Bee.class, zombie.getBoundingBox().inflate(32), Revenge::isRevenge).stream()
                .filter(bee -> bee.getPersistentData().getUUID(OWNER).equals(zombie.getUUID())).count();
        if (mine < MAX_BEES) zombie.playSound(ModSounds.BEES, 1, 1);
        for (int i = 0; i < Math.min(count, MAX_BEES - mine); i++) {
            Bee bee = EntityType.BEE.create(zombie.level());
            if (bee == null) return;
            bee.moveTo(zombie.getX(), zombie.getEyeY(), zombie.getZ(), zombie.getYRot(), 0);
            bee.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2);
            bee.getPersistentData().putBoolean(MARK, true);
            bee.getPersistentData().putBoolean(HARMLESS_STING, !poisonous);
            bee.getPersistentData().putUUID(OWNER, zombie.getUUID());
            bee.getPersistentData().putLong(EXPIRES, zombie.level().getGameTime() + BEE_TICKS);
            bee.setRemainingPersistentAngerTime(BEE_TICKS);
            bee.setPersistentAngerTarget(target.getUUID());
            bee.setTarget(target);
            zombie.level().addFreshEntity(bee);
        }
        Stage.show(Scene.COUNTER, zombie);
    }

    /** kinds는 독, 감속, 나약함, 위더 중 앞에서부터 몇 가지를 쓰는지 */
    public static void throwPotions(Zombie zombie, LivingEntity target, int count, int kinds) {
        for (int i = 0; i < count; i++) {
            ThrownPotion potion = new ThrownPotion(zombie.level(), zombie);
            ItemStack item = new ItemStack(Items.SPLASH_POTION);
            MobEffectInstance effect = randomEffect(zombie.getRandom(), kinds);
            PotionUtils.setCustomEffects(item, List.of(effect));
            item.getOrCreateTag().putInt("CustomPotionColor", effect.getEffect().getColor());
            potion.setItem(item);
            potion.getPersistentData().putBoolean(MARK, true);
            Vec3 aim = aim(potion, target, 0.2);
            potion.shoot(aim.x, aim.y, aim.z, 0.75F, 4 + 6 * i);
            zombie.level().addFreshEntity(potion);
        }
        zombie.playSound(SoundEvents.WITCH_THROW, 1, 1);
        showCounter(zombie, target, 0.75);
    }

    /** 던진 것이 떨어질 자리. speed는 한 틱에 날아가는 거리 */
    private static void showCounter(Zombie zombie, LivingEntity target, double speed) {
        Stage.show(Scene.COUNTER, zombie, null, zombie.distanceTo(target) / speed / 20, 0, List.of(Motion.floorBelow(target)));
    }

    static MobEffectInstance randomEffect(RandomSource random, int kinds) {
        int[] seconds = {5, 10, 10, 4};
        int pick = random.nextInt(kinds);
        return new MobEffectInstance(KINDS.get(pick), seconds[pick] * 20);
    }

    /** 떨어지는 만큼 조금 위를 겨눈다. */
    private static Vec3 aim(Entity projectile, LivingEntity target, double arc) {
        double x = target.getX() - projectile.getX();
        double z = target.getZ() - projectile.getZ();
        return new Vec3(x, target.getY(0.5) - projectile.getY() + Math.sqrt(x * x + z * z) * arc, z);
    }

    /** 게임의 삼지창은 피해가 8로 고정이라 여기서 바꾼다. 같은 편은 다치지 않는다. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof ThrownTrident trident) || !isRevenge(trident)) return;
        event.setAmount(TRIDENT_DAMAGE);
        if (Sides.isAlly(event.getEntity())) event.setCanceled(true);
    }

    /** 벌의 독은 게임이 난이도에 따라 정하므로, 독침이 아닌 벌의 독은 지우고 독침이면 항상 건다. */
    @SubscribeEvent
    public static void onSting(LivingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof Bee bee) || !isRevenge(bee)) return;
        LivingEntity victim = event.getEntity();
        boolean harmless = bee.getPersistentData().getBoolean(HARMLESS_STING);
        boolean wasPoisoned = victim.hasEffect(MobEffects.POISON);
        TickEndQueue.add(() -> {
            if (!harmless) victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
            else if (!wasPoisoned) victim.removeEffect(MobEffects.POISON);
        });
    }

    @SubscribeEvent
    public static void onLanded(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownTrident trident) || !isRevenge(trident) || trident.level().isClientSide) return;
        Stage.showAt(Scene.TRIDENT_LANDED, trident, event.getRayTraceResult().getLocation(), 0, 0);
    }

    /** 물약이 깨질 때 같은 편을 빼고 효과를 준다. 범위와 세기는 게임의 투척 물약과 같다. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownPotion potion) || !isRevenge(potion)) return;
        event.setCanceled(true);
        if (!(potion.level() instanceof ServerLevel level) || potion.isRemoved()) return;
        MobEffectInstance effect = PotionUtils.getMobEffects(potion.getItem()).get(0);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, potion.getBoundingBox().inflate(4, 2, 4))) {
            double distance = victim.distanceTo(potion);
            if (Sides.isAlly(victim) || !victim.isAffectedByPotions() || distance >= 4) continue;
            int duration = (int) (effect.getDuration() * (1 - distance / 4) + 0.5);
            if (duration > 20) victim.addEffect(new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier()), potion.getOwner());
        }
        Stage.showAt(Scene.POTION, potion, potion.position(), 0, KINDS.indexOf(effect.getEffect()));
        level.levelEvent(2002, potion.blockPosition(), effect.getEffect().getColor());
        potion.discard();
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Bee bee) || !(bee.level() instanceof ServerLevel level) || !isRevenge(bee)) return;
        if (level.getGameTime() < bee.getPersistentData().getLong(EXPIRES)) return;
        Stage.show(Scene.VANISH, bee);
        bee.discard();
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (isRevenge(event.getEntity())) event.setDroppedExperience(0);
    }
}
