package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.BlockPos;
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
        maxUpStep = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0);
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
        owner = medusa.getUUID();
        setTarget(medusa.getTarget());
        setPersistenceRequired();
        start(Action.DROP);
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
        if (level.isClientSide && ACTION.equals(key)) actionStart = tickCount;
    }

    /** 바닥에 떨어져 꿈틀거리는 동안은 싸우지 못한다. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || action() == Action.DROP;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || !isAlive()) return;
        // 메두사가 쓰러지면 함께 시든다.
        if (owner != null && tickCount % 20 == 0 && !(((ServerLevel) level).getEntity(owner) instanceof HardMedusa medusa && medusa.isAlive())) {
            hurt(DamageSource.OUT_OF_WORLD, Float.MAX_VALUE);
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
        if (!level.isClientSide && !dead) SmallSnake.mourn(this);
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime < DEATH_TICKS || level.isClientSide) return;
        level.broadcastEntityEvent(this, (byte) 60);
        remove(RemovalReason.KILLED);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.7F;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !StatueGarden.isStanding(entity) && super.canCollideWith(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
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
