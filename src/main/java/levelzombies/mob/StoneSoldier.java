package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.hostage.Hostages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** 돌 병사. 하드 메두사에게 석화된 상대가 일어난 것이고, 정원에서는 석상인 척 서 있다가 캐는 순간 눈을 뜬다. */
public class StoneSoldier extends Monster {
    public enum Shape {
        SOLDIER("stone_soldier", 0.8F, 2.1F, 40, 7, 0.25, 60, 28, 13),
        GOLEM("stone_golem", 1.5F, 2.6F, 80, 12, 0.2, 60, 36, 20),
        BOAR("stone_boar", 1.1F, 1.2F, 30, 6, 0.3, 52, 32, 19);

        public final String model;
        private final EntityDimensions size;
        private final double health;
        private final double damage;
        private final double speed;
        private final int wakeTicks;
        private final int attackTicks;
        private final int hitAt;

        Shape(String model, float width, float height, double health, double damage, double speed, int wakeTicks, int attackTicks, int hitAt) {
            this.model = model;
            size = EntityDimensions.scalable(width, height);
            this.health = health;
            this.damage = damage;
            this.speed = speed;
            this.wakeTicks = wakeTicks;
            this.attackTicks = attackTicks;
            this.hitAt = hitAt;
        }

        private static Shape of(LivingEntity victim) {
            if (victim instanceof Animal) return BOAR;
            return victim.getBbWidth() > 1.2F ? GOLEM : SOLDIER;
        }
    }

    public enum Action {
        STATUE, WAKE, NONE, ATTACK
    }

    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(StoneSoldier.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(StoneSoldier.class, EntityDataSerializers.INT);
    /** 메두사 둘레에서 희생자가 일어날 수 있는 수. 넘으면 그냥 석상으로 남는다. */
    private static final int MAX_RISEN = 6;
    private static final int DEATH_TICKS = 50;

    private int actionStart;
    /** 이 병사가 된 주민의 원래 모습 */
    @Nullable
    private CompoundTag kept;

    public StoneSoldier(EntityType<? extends StoneSoldier> type, Level level) {
        super(type, level);
        xpReward = 10;
        maxUpStep = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHAPE, 0);
        entityData.define(ACTION, Action.NONE.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SwingGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 태어나기 ----

    /** 죽은 자리에서 돌 병사로 일어난다. 이미 많으면 false */
    static boolean raise(LivingEntity victim, HardMedusa medusa) {
        if (victim.level.getEntitiesOfClass(StoneSoldier.class, medusa.getBoundingBox().inflate(48), StoneSoldier::isAwake).size() >= MAX_RISEN) return false;
        StoneSoldier soldier = create(victim.level, Shape.of(victim), Action.NONE);
        if (soldier == null) return false;
        soldier.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.yBodyRot, 0);
        soldier.yBodyRot = soldier.yHeadRot = victim.yBodyRot;
        soldier.start(Action.WAKE);
        victim.level.addFreshEntity(soldier);
        soldier.dust(40);
        if (victim instanceof Mob) TickEndQueue.add(victim::discard);
        return true;
    }

    /** 늦게까지 구하지 못한 석상이 껍질을 깨고 일어난다. kept가 있으면 부서질 때 그 주민이 풀려난다. */
    public static void hatch(LivingEntity statue, @Nullable LivingEntity target, @Nullable CompoundTag kept) {
        StoneSoldier soldier = create(statue.level, Shape.SOLDIER, Action.NONE);
        if (soldier == null) return;
        soldier.moveTo(statue.getX(), statue.getY(), statue.getZ(), statue.yBodyRot, 0);
        soldier.yBodyRot = soldier.yHeadRot = statue.yBodyRot;
        soldier.start(Action.WAKE);
        soldier.setTarget(target);
        soldier.kept = kept;
        if (kept != null) soldier.setPersistenceRequired();
        statue.level.addFreshEntity(soldier);
    }

    /** 정원에 석상인 척 서 있는 것 */
    static StoneSoldier sleeping(Level level) {
        StoneSoldier soldier = create(level, Shape.SOLDIER, Action.STATUE);
        if (soldier != null) soldier.setPersistenceRequired();
        return soldier;
    }

    private static StoneSoldier create(Level level, Shape shape, Action action) {
        StoneSoldier soldier = ModMobs.STONE_SOLDIER.get().create(level);
        if (soldier == null) return null;
        soldier.setShape(shape);
        soldier.setHealth(soldier.getMaxHealth());
        soldier.start(action);
        return soldier;
    }

    public Shape shape() {
        return Shape.values()[entityData.get(SHAPE)];
    }

    public void setShape(Shape shape) {
        entityData.set(SHAPE, shape.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(shape.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(shape.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(shape.speed);
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return entityData == null ? super.getDimensions(pose) : shape().size;
    }

    @Override
    protected Component getTypeName() {
        return shape() == Shape.SOLDIER ? super.getTypeName() : new TranslatableComponent("entity.levelzombies." + shape().model);
    }

    // ---- 동작 ----

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionStart() {
        return actionStart;
    }

    public boolean isAwake() {
        return isAlive() && action() != Action.STATUE;
    }

    private void start(Action action) {
        entityData.set(ACTION, action.ordinal());
        actionStart = tickCount;
        if (action == Action.WAKE) playSound(ModSounds.STONE_WAKE, 1.2F, 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHAPE.equals(key)) refreshDimensions();
        if (level.isClientSide && ACTION.equals(key)) actionStart = tickCount;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || action() == Action.STATUE || action() == Action.WAKE;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || !isAlive()) return;
        int age = tickCount - actionStart;
        switch (action()) {
            case WAKE -> {
                if (age % 15 == 0) dust(12);
                if (age >= shape().wakeTicks) start(Action.NONE);
            }
            case ATTACK -> {
                if (age == shape().hitAt) strike();
                if (age >= shape().attackTicks) start(Action.NONE);
            }
            default -> {
            }
        }
    }

    private double reach() {
        return 1.6 + getBbWidth();
    }

    private void strike() {
        LivingEntity target = getTarget();
        playSound(ModSounds.STONE_SWING, 1, 1);
        if (target != null && target.isAlive() && distanceTo(target) <= reach() + 0.6 && hasLineOfSight(target)) doHurtTarget(target);
    }

    /** 석상인 척할 때는 다치지 않고 눈을 뜬다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (action() != Action.STATUE || source.isBypassInvul()) return super.hurt(source, amount);
        if (level.isClientSide || !(source.getEntity() instanceof LivingEntity attacker)) return false;
        start(Action.WAKE);
        setTarget(attacker);
        setLastHurtByMob(attacker);
        dust(25);
        return false;
    }

    private void dust(int count) {
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                getX(), getY(0.5), getZ(), count, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime < (shape() == Shape.SOLDIER ? DEATH_TICKS : 2) || level.isClientSide) return;
        dust(60);
        if (kept != null) Hostages.restore((ServerLevel) level, kept, position());
        kept = null;
        remove(RemovalReason.KILLED);
    }

    // ---- 석상인 척 ----

    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && action() == Action.STATUE;
    }

    @Override
    public boolean isPushable() {
        return action() != Action.STATUE && super.isPushable();
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !StatueGarden.isStanding(entity) && super.canCollideWith(entity);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Shape", shape().name());
        tag.putBoolean("Sleeping", action() == Action.STATUE);
        if (kept != null) tag.put("Kept", kept);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Shape shape : Shape.values()) if (shape.name().equals(tag.getString("Shape"))) entityData.set(SHAPE, shape.ordinal());
        refreshDimensions();
        kept = tag.contains("Kept") ? tag.getCompound("Kept") : null;
        if (tag.getBoolean("Sleeping")) start(Action.STATUE);
    }

    // ---- 소리 ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STONE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.STONE_STEP, 0.6F, 0.6F);
    }

    /** 가까워지면 무기를 들어 올렸다가 내려친다. 휘두르는 동안은 멈춰 선다. */
    private class SwingGoal extends MeleeAttackGoal {
        private SwingGoal() {
            super(StoneSoldier.this, 1, true);
        }

        @Override
        public void tick() {
            if (action() != Action.ATTACK) {
                super.tick();
                return;
            }
            getNavigation().stop();
            if (getTarget() != null && tickCount - actionStart < shape().hitAt) getLookControl().setLookAt(getTarget(), 30, 30);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
            if (action() == Action.NONE && distanceSquared <= reach() * reach()) StoneSoldier.this.start(Action.ATTACK);
        }
    }
}
