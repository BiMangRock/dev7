package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.UUID;

/** 하드 메두사의 머리에서 떨어져 나온 뱀. 잡을 때까지 사라지지 않고 메두사를 강하게 한다. */
public class HeadSnake extends Monster {
    public enum Action {
        NONE(0), DROP(52), BITE(22);

        private final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HeadSnake.class, EntityDataSerializers.INT);
    /** 떨어뜨린 메두사의 모습. 색이 그 메두사를 따라간다. */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(HeadSnake.class, EntityDataSerializers.INT);
    /** 알이나 독 웅덩이에서 나온 새끼인가 */
    private static final EntityDataAccessor<Boolean> SMALL = SynchedEntityData.defineId(HeadSnake.class, EntityDataSerializers.BOOLEAN);
    /** 에메랄드 메두사는 여덟 마리씩 떨어뜨려서 한 마리는 약하다. */
    private static final double MANY_HEALTH = 16, MANY_DAMAGE = 3;
    private static final double SMALL_HEALTH = 6, SMALL_DAMAGE = 2;
    private static final int SMALL_LIFE = 500;
    private static final double SMALL_RANGE = 40;
    public static final float SMALL_SIZE = 0.68F;
    private static final int BITE_AT = 9;
    private static final double REACH = 2.4;
    /** 뒤집혀 늘어지는 동작이 끝난 뒤에 사라진다. */
    private static final int DEATH_TICKS = 38;

    @Nullable
    private UUID owner;
    private int actionStart;

    public HeadSnake(EntityType<? extends HeadSnake> type, Level level) {
        super(type, level);
        xpReward = 5;
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0);
        entityData.define(LOOK, 0);
        entityData.define(SMALL, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Medusa.class, SmallSnake.class, HeadSnake.class, StoneSoldier.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    void fallFrom(HardMedusa medusa) {
        serve(medusa);
        if (medusa.form() == MedusaForm.EMERALD) weaken(MANY_HEALTH, MANY_DAMAGE);
        start(Action.DROP);
    }

    private void serve(HardMedusa medusa) {
        owner = medusa.getUUID();
        entityData.set(LOOK, medusa.form().ordinal());
        setTarget(medusa.getTarget());
        setPersistenceRequired();
    }

    private void weaken(double health, double damage) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        setHealth(getMaxHealth());
    }

    /** 알이나 독 웅덩이에서 새끼가 나온다. 메두사의 머리 뱀으로는 세지 않는다. 둘레에 너무 많으면 나오지 않는다. */
    static void hatch(HardMedusa medusa, Vec3 place) {
        if (medusa.level().getEntitiesOfClass(HeadSnake.class, medusa.getBoundingBox().inflate(SMALL_RANGE), snake -> snake.isAlive() && snake.isSmall()).size() >= HardMedusa.MAX_SMALL) return;
        HeadSnake snake = ModMobs.HEAD_SNAKE.get().create(medusa.level());
        if (snake == null) return;
        snake.serve(medusa);
        snake.entityData.set(LOOK, MedusaForm.EMERALD.ordinal());
        snake.entityData.set(SMALL, true);
        snake.weaken(SMALL_HEALTH, SMALL_DAMAGE);
        snake.xpReward = 0;
        snake.refreshDimensions();
        snake.moveTo(place.x, place.y + 0.05, place.z, medusa.getRandom().nextFloat() * 360, 0);
        snake.setDeltaMovement(0, 0.28, 0);
        medusa.level().addFreshEntity(snake);
    }

    public MedusaForm look() {
        return MedusaForm.values()[entityData.get(LOOK)];
    }

    public boolean isSmall() {
        return entityData.get(SMALL);
    }

    /** 허물을 벗을 때 껍질만 남기고 사라진다. */
    void wither() {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState()), getX(), getY(0.5), getZ(), isSmall() ? 6 : 14, 0.3, 0.2, 0.3, 0.05);
        discard();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isSmall() ? super.getDimensions(pose).scale(SMALL_SIZE) : super.getDimensions(pose);
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionStart() {
        return actionStart;
    }

    private void start(Action action) {
        entityData.set(ACTION, action.ordinal());
        actionStart = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && ACTION.equals(key)) actionStart = tickCount;
        if (SMALL.equals(key)) refreshDimensions();
    }

    /** 바닥에 떨어져 꿈틀거리는 동안은 싸우지 못한다. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || action() == Action.DROP;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        // 메두사가 쓰러지면 함께 시든다.
        if (owner != null && tickCount % 20 == 0 && !(((ServerLevel) level()).getEntity(owner) instanceof HardMedusa medusa && medusa.isAlive())) {
            hurt(damageSources().fellOutOfWorld(), Float.MAX_VALUE);
            return;
        }
        if (isSmall() && tickCount > SMALL_LIFE) {
            wither();
            return;
        }
        Action action = action();
        if (action == Action.NONE) return;
        int age = tickCount - actionStart;
        if (action == Action.BITE && age == BITE_AT) bite();
        if (age >= action.ticks) start(Action.NONE);
    }

    private void bite() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || distanceTo(target) > REACH || !hasLineOfSight(target)) return;
        playSound(ModSounds.HEAD_SNAKE_BITE, 1, 1);
        if (super.doHurtTarget(target)) VenomEffect.bite(target, 1);
    }

    /** 바로 다치게 하지 않고, 몸을 젖혔다가 문다. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (action() != Action.NONE) return false;
        start(Action.BITE);
        return true;
    }

    /** 쓰러지면 가까이 있는 뱀들의 동료애가 깨어난다. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead && !isSmall()) SmallSnake.mourn(this);
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime < DEATH_TICKS || level().isClientSide) return;
        level().broadcastEntityEvent(this, (byte) 60);
        remove(RemovalReason.KILLED);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return isSmall() ? 0.45F : 0.7F;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !StatueGarden.isStanding(entity) && super.canCollideWith(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Look", entityData.get(LOOK));
        tag.putBoolean("Small", isSmall());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        entityData.set(LOOK, Math.floorMod(tag.getInt("Look"), MedusaForm.values().length));
        entityData.set(SMALL, tag.getBoolean("Small"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.HEAD_SNAKE_IDLE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.HEAD_SNAKE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.HEAD_SNAKE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }
}
