package levelzombies.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** 메두사가 풀어 놓는 작은 뱀. 물고 나서 발에 감겨 3초 동안 못 움직이게 한다. 한두 대면 죽고, 죽으면 바로 풀린다. */
public class SmallSnake extends Monster {
    /** 감고 있는 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> COILED = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    private static final int COIL_TICKS = 60;
    private static final int BITE_TICKS = 25;
    /** 한 번 풀려나면 이만큼은 다른 뱀도 감지 못한다. */
    private static final int FREE_TICKS = 100;
    /** 메두사가 풀어 놓은 뱀이 사라지기까지 */
    private static final int LIFE_TICKS = 400;
    private static final String FREE_UNTIL = "LevelZombiesUncoiledUntil";
    private static final byte BITE_EVENT = 70;

    @Nullable
    private UUID owner;
    private int life = -1;
    private int coilAge;
    /** 화면 쪽에서 무는 동작이 시작된 때와 감기 시작한 때 */
    public int biteStart = -100;
    public int coilStart;

    public SmallSnake(EntityType<? extends SmallSnake> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COILED, -1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    void setOwner(Medusa medusa) {
        owner = medusa.getUUID();
        life = LIFE_TICKS;
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    @Nullable
    public LivingEntity coiled() {
        return level.getEntity(entityData.get(COILED)) instanceof LivingEntity victim ? victim : null;
    }

    public boolean isCoiled() {
        return entityData.get(COILED) >= 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level.isClientSide && COILED.equals(key)) coilStart = tickCount;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BITE_EVENT) biteStart = tickCount;
        else super.handleEntityEvent(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            // 감긴 사람이 움직이거나 밀려도 발에서 떨어져 보이지 않게 한다.
            LivingEntity victim = isCoiled() ? coiled() : null;
            if (victim != null) setPos(victim.position());
            return;
        }
        if (life > 0 && --life == 0 || owner != null && tickCount % 20 == 0 && ((ServerLevel) level).getEntity(owner) == null) {
            spawnAnim();
            discard();
            return;
        }
        if (isCoiled()) hold();
    }

    private void hold() {
        LivingEntity victim = coiled();
        if (victim == null || !victim.isAlive() || ++coilAge > COIL_TICKS || victim.isPassenger() || victim.distanceToSqr(this) > 9) {
            uncoil();
            return;
        }
        getNavigation().stop();
        setPos(victim.position());
        setDeltaMovement(Vec3.ZERO);
        if (victim instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        if (coilAge % BITE_TICKS == 0) bite(victim);
    }

    private void uncoil() {
        LivingEntity victim = coiled();
        if (victim != null) victim.getPersistentData().putLong(FREE_UNTIL, level.getGameTime() + FREE_TICKS);
        entityData.set(COILED, -1);
        Stage.show(Scene.STOP, this);
    }

    private boolean bite(LivingEntity victim) {
        level.broadcastEntityEvent(this, BITE_EVENT);
        playSound(SoundEvents.FOX_BITE, 0.5F, 1.6F);
        if (!victim.hurt(DamageSource.mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) return false;
        VenomEffect.bite(victim, 1);
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isCoiled() || !(target instanceof LivingEntity victim) || !bite(victim)) return false;
        boolean free = level.getGameTime() < victim.getPersistentData().getLong(FREE_UNTIL);
        boolean taken = !level.getEntitiesOfClass(SmallSnake.class, victim.getBoundingBox().inflate(3), snake -> snake.coiled() == victim).isEmpty();
        // 큰 몹의 발은 감지 못한다.
        if (!free && !taken && victim.getBbWidth() < 1.6F) {
            coilAge = 0;
            entityData.set(COILED, victim.getId());
            Stage.show(Scene.COILED, this, COIL_TICKS / 20.0, 0);
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        if (!level.isClientSide && isCoiled()) uncoil();
        super.die(source);
    }

    @Override
    public boolean isPushable() {
        return !isCoiled() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!isCoiled()) super.doPush(entity);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.25F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Life", life);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Life")) life = tag.getInt("Life");
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CAT_HISS;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }
}
