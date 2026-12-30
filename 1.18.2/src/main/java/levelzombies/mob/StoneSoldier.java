package levelzombies.mob;

import levelzombies.ModSounds;
import java.util.EnumSet;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.util.Mth;
import levelzombies.ability.Motion;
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
        STATUE, WAKE, NONE, ATTACK,
        /** 창을 메고 던진다. */
        THROW
    }

    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(StoneSoldier.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(StoneSoldier.class, EntityDataSerializers.INT);
    /** 메두사 둘레에서 희생자가 일어날 수 있는 수. 넘으면 그냥 석상으로 남는다. */
    private static final int MAX_RISEN = 6;
    private static final int DEATH_TICKS = 50;

    // ---- 창 던지기 ----
    /** 겨눈 자리를 정하는 때와 창이 손을 떠나는 때 */
    private static final int AIM_AT = 13, THROW_AT = 19, THROW_TICKS = 56;
    private static final int THROW_COOLDOWN = 160;
    private static final double THROW_FROM = 5, THROW_TO = 12;
    /** 여럿이 있으면 한 명씩 던진다. */
    private static final double TURN_RANGE = 20;
    private static final double HAND_HIGH = 1.8, HAND_OUT = 1.3;

    private int actionStart;
    private int throwCooldown = 60;
    private Vec3 aim = Vec3.ZERO;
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
        goalSelector.addGoal(1, new ThrowGoal());
        goalSelector.addGoal(2, new SwingGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 태어나기 ----

    /** 둘레에 most명까지 깨어 있게 할 때 더 깨울 수 있는 수 */
    static int room(HardMedusa medusa, int most) {
        return Math.max(0, most - medusa.level.getEntitiesOfClass(StoneSoldier.class, medusa.getBoundingBox().inflate(48), StoneSoldier::isAwake).size());
    }

    /** 대리석 메두사가 부르면 기둥 속에서 걸어 나온다. 기둥은 그대로 남는다. */
    static void arise(HardMedusa medusa, StonePillar pillar) {
        StoneSoldier soldier = create(medusa.level, Shape.SOLDIER, Action.NONE);
        if (soldier == null) return;
        LivingEntity target = medusa.getTarget();
        Vec3 way = (target == null ? medusa.position() : target.position()).subtract(pillar.position()).multiply(1, 0, 1).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        Vec3 place = Motion.findFloor(soldier, pillar.getX() + way.x, pillar.getZ() + way.z);
        soldier.moveTo(pillar.getX() + way.x, place == null ? pillar.getY() : place.y, pillar.getZ() + way.z, yaw, 0);
        soldier.yBodyRot = soldier.yHeadRot = yaw;
        soldier.start(Action.WAKE);
        soldier.setTarget(target);
        medusa.level.addFreshEntity(soldier);
        soldier.dust(30);
    }

    /** 죽은 자리에서 돌 병사로 일어난다. 이미 많으면 false */
    static boolean raise(LivingEntity victim, HardMedusa medusa) {
        if (room(medusa, medusa.form() == MedusaForm.MARBLE ? HardMedusa.MARBLE_SOLDIERS : MAX_RISEN) == 0) return false;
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
        throwCooldown--;
        switch (action()) {
            case WAKE -> {
                if (age % 15 == 0) dust(12);
                if (age >= shape().wakeTicks) start(Action.NONE);
            }
            case ATTACK -> {
                if (age == shape().hitAt) strike();
                if (age >= shape().attackTicks) start(Action.NONE);
            }
            case THROW -> {
                if (age == AIM_AT) takeAim();
                if (age == THROW_AT) release();
                if (age >= THROW_TICKS) start(Action.NONE);
            }
            default -> {
            }
        }
    }

    /** 창을 던질 만한 때인가. 멧돼지와 골렘은 창이 없다. */
    private boolean canThrow(LivingEntity target) {
        if (shape() != Shape.SOLDIER || action() != Action.NONE || throwCooldown > 0) return false;
        double far = distanceTo(target);
        if (far < THROW_FROM || far > THROW_TO || !hasLineOfSight(target)) return false;
        if (StatueGarden.hides(level, getEyePosition(), target.getEyePosition())) return false;
        return level.getEntitiesOfClass(StoneSoldier.class, getBoundingBox().inflate(TURN_RANGE), other -> other != this && other.action() == Action.THROW && other.tickCount - other.actionStart <= THROW_AT + 10).isEmpty();
    }

    /** 손을 떠나기 0.3초 전의 자리를 겨눈다. 그 뒤에 옆으로 비키면 빗나간다. */
    private void takeAim() {
        LivingEntity target = getTarget();
        aim = target == null ? getEyePosition().add(Vec3.directionFromRotation(0, yBodyRot).scale(8)) : target.position().add(0, target.getBbHeight() * 0.6, 0);
    }

    private void release() {
        playSound(SoundEvents.TRIDENT_THROW, 1.2F, 0.7F);
        StoneSpear.launch(this, position().add(aim.subtract(position()).multiply(1, 0, 1).normalize().scale(HAND_OUT)).add(0, HAND_HIGH, 0), aim);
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

    /** 멀리 있는 상대에게 멈춰 서서 창을 던진다. */
    private class ThrowGoal extends Goal {
        private ThrowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && canThrow(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return action() == Action.THROW;
        }

        @Override
        public void start() {
            getNavigation().stop();
            throwCooldown = THROW_COOLDOWN;
            StoneSoldier.this.start(Action.THROW);
            playSound(ModSounds.STONE_SWING, 0.8F, 0.7F);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            int age = tickCount - actionStart;
            Vec3 toward = age < AIM_AT && getTarget() != null ? getTarget().position() : age <= THROW_AT ? aim : null;
            if (toward == null) return;
            Vec3 gap = toward.subtract(position());
            float yaw = Mth.rotLerp(0.35F, getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
    }

    /** 시험에서 재사용 시간을 기다리지 않게 한다. */
    public void readyThrow() {
        throwCooldown = 0;
    }
}
