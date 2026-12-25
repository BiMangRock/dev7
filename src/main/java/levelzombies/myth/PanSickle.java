package levelzombies.myth;

import levelzombies.LevelZombies;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.myth.Potential.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Random;

/** [판의 낫] 가축을 무작위로 부른다. 25레벨이면 부른 동물이 태워 주고 함께 싸운다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class PanSickle extends MythTool {
    private static final String CALLED = "LevelZombiesCalled";
    private static final String FLOCK = "LevelZombiesFlock";
    /** 강화해도 이보다 자주 부를 수 없다. */
    static final int MIN_SECONDS = 120;
    private static final int PIPE_TICKS = 30;
    private static final int FLOCK_TICKS = 1200;

    private static final List<EntityType<? extends Mob>> COMMON = List.of(EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN,
            EntityType.GOAT, EntityType.RABBIT);
    private static final List<EntityType<? extends Mob>> RARE = List.of(EntityType.HORSE, EntityType.DONKEY, EntityType.LLAMA, EntityType.MOOSHROOM,
            EntityType.FOX, EntityType.PANDA, EntityType.CAT, EntityType.WOLF, EntityType.PARROT);

    PanSickle(Properties properties) {
        super(properties);
    }

    @Override
    int seconds() {
        return 300;
    }

    @Override
    int cooldown(ItemStack stack) {
        return Math.max(MIN_SECONDS, (int) ((300 - 5 * (power(stack) - 1)) * shorter(stack)));
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, SKILL_LEVEL, ULTIMATE_LEVEL, MAX_LEVEL};
    }

    static int count(ItemStack stack) {
        return 1 + power(stack) / 5 + Potential.sum(stack, Option.FLOCK);
    }

    static double rareChance(ItemStack stack) {
        return 0.05 + 0.01 * power(stack) + Potential.sum(stack, Option.RARE_ANIMAL) / 100.0;
    }

    static boolean isCalled(Entity entity) {
        return entity != null && entity.getPersistentData().contains(CALLED);
    }

    @Override
    boolean work(Player player, ItemStack stack) {
        Stage.show(Scene.PIPES, player, PIPE_TICKS / 20.0, 0);
        for (int i = 0; i < 5; i++) {
            float pitch = new float[]{1, 1.26F, 1.5F, 1.26F, 2}[i];
            TickEndQueue.add(i * 5, () -> player.level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE, SoundSource.PLAYERS, 1.2F, pitch));
        }
        int count = count(stack);
        double rare = rareChance(stack);
        boolean flock = MythGear.level(stack) >= MAX_LEVEL;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + player.getRandom().nextDouble() * 0.6;
            TickEndQueue.add(PIPE_TICKS + i * 3, () -> {
                if (player.isAlive() && !player.isRemoved()) call(player, angle, rare, flock);
            });
        }
        return true;
    }

    private static void call(Player player, double angle, double rareChance, boolean flock) {
        ServerLevel level = (ServerLevel) player.level;
        Random random = player.getRandom();
        List<EntityType<? extends Mob>> kinds = random.nextDouble() < rareChance ? RARE : COMMON;
        Mob animal = kinds.get(random.nextInt(kinds.size())).create(level);
        Vec3 place = place(player, angle);
        if (animal == null) return;
        animal.moveTo(place.x, place.y, place.z, (float) Math.toDegrees(-angle), 0);
        animal.finalizeSpawn(level, level.getCurrentDifficultyAt(animal.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        animal.setPersistenceRequired();
        animal.setDeltaMovement(Math.sin(angle) * 0.12, 0.42, Math.cos(angle) * 0.12);
        animal.getPersistentData().putBoolean(CALLED, true);
        if (flock) join(animal, player);
        level.addFreshEntity(animal);
        Stage.show(Scene.CALLED, animal);
        level.playSound(null, animal.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1, 0.8F);
    }

    /** 벽 속이나 낭떠러지가 아닌 가까운 자리 */
    private static Vec3 place(Player player, double angle) {
        for (double range = 3; range > 0.5; range -= 0.5) {
            Vec3 place = player.position().add(Math.sin(angle) * range, 0, Math.cos(angle) * range);
            for (int up = 1; up >= -2; up--) {
                BlockPos at = new BlockPos(place).above(up);
                boolean open = player.level.getBlockState(at).getCollisionShape(player.level, at).isEmpty()
                        && player.level.getBlockState(at.above()).getCollisionShape(player.level, at.above()).isEmpty();
                if (open && player.level.getBlockState(at.below()).isFaceSturdy(player.level, at.below(), net.minecraft.core.Direction.UP)) {
                    return new Vec3(place.x, at.getY(), place.z);
                }
            }
        }
        return player.position();
    }

    // ---- 황금 양 떼 ----

    private static void join(Mob animal, Player player) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", player.getUUID());
        tag.putLong("Until", player.level.getGameTime() + FLOCK_TICKS);
        animal.getPersistentData().put(FLOCK, tag);
        if (animal instanceof Sheep sheep) sheep.setColor(DyeColor.YELLOW);
        if (animal instanceof TamableAnimal pet) pet.tame(player);
        if (animal instanceof AbstractHorse horse) {
            horse.tameWithName(player);
            if (horse instanceof Horse) horse.equipSaddle(null);
        }
    }

    /** 1분 동안 주인이 싸우는 상대에게 달려든다. 타고 있는 동안에는 말을 듣는다. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof Mob animal) || animal.level.isClientSide || animal.tickCount % 5 != 0) return;
        CompoundTag tag = animal.getPersistentData().getCompound(FLOCK);
        if (tag.isEmpty()) return;
        long now = animal.level.getGameTime();
        if (now >= tag.getLong("Until")) {
            animal.getPersistentData().remove(FLOCK);
            return;
        }
        Player owner = animal.level.getPlayerByUUID(tag.getUUID("Owner"));
        if (owner == null || animal.isVehicle()) return;
        List<LivingEntity> foes = Foes.around(owner, owner.position(), 12);
        if (foes.isEmpty()) {
            if (animal.distanceToSqr(owner) > 36) animal.getNavigation().moveTo(owner, 1.5);
            return;
        }
        LivingEntity foe = foes.contains(owner.getLastHurtMob()) ? owner.getLastHurtMob() : foes.get(0);
        animal.getNavigation().moveTo(foe, 1.6);
        double reach = animal.getBbWidth() + foe.getBbWidth() + 0.7;
        if (animal.distanceToSqr(foe) > reach * reach || now < tag.getLong("NextHit")) return;
        tag.putLong("NextHit", now + 20);
        animal.swing(InteractionHand.MAIN_HAND);
        foe.setLastHurtByPlayer(owner);
        foe.hurt(DamageSource.mobAttack(animal), 6);
        foe.knockback(0.6, animal.getX() - foe.getX(), animal.getZ() - foe.getZ());
    }
}
