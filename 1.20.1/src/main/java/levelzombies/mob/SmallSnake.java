package levelzombies.mob;

import net.minecraft.world.damagesource.DamageTypes;
import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.entity.PartEntity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * 메두사가 풀어 놓는 뱀. 오래 살아남을수록 새끼 뱀, 독사, 코브라, 거대 뱀으로 자란다.
 * 동료가 쓰러지면 빨라지고, 체력이 줄거나 동료를 잃을수록 광폭해져 공격의 수가 는다.
 */
public class SmallSnake extends Monster {
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    /** 이 단계에서 자란 정도, 0에서 100 */
    private static final EntityDataAccessor<Integer> GROWN = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RAGE = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOND = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    /** 감고 있는 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> COILED = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    /** 노려보는 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> WATCHED = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.INT);
    /** 지금 하는 동작과 시작한 때, 동작이 벌어지는 자리와 방향 */
    private static final EntityDataAccessor<CompoundTag> MOVE = SynchedEntityData.defineId(SmallSnake.class, EntityDataSerializers.COMPOUND_TAG);

    /** 거대 뱀은 이 안에 한 마리만 있을 수 있다. */
    private static final double GIANT_RANGE = 64;
    private static final double BOND_RANGE = 20;
    private static final int BOND_TICKS = 200;
    private static final int MAX_BOND = 3;
    private static final double SPEED_PER_BOND = 0.2;
    /** 동료애가 쌓인 수마다 뛰는 높이 1, 1.5, 2, 2.5블록 */
    private static final float[] HOPS = {0.42F, 0.5F, 0.57F, 0.63F};
    private static final UUID SPEED_ID = UUID.fromString("0e5d5e0a-9d0b-4f1b-8a51-1f0e5d2d7c33");
    /** 뱀은 물에서도 잘 헤엄친다. */
    private static final double SWIM = 3;
    /** 떨어져도 다치지 않아서 이만큼 높은 곳에서도 따라 내려온다. */
    private static final int BOLD_FALL = 16;
    /** 숨은 상대를 이만큼은 잊지 않고 찾아다닌다. */
    private static final int MEMORY_TICKS = 300;
    private static final int DEATH_TICKS = 30;

    @Nullable
    private UUID owner;
    private int age;
    private int bondLeft;
    final SnakeAttacks attacks = new SnakeAttacks(this);
    public final Trail trail = new Trail();
    private final SnakePart[] parts = {new SnakePart(this), new SnakePart(this), new SnakePart(this), new SnakePart(this)};
    /** 동작이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int moveStart;
    /** 휘감기 소용돌이의 가운데 */
    public Vec3 coilCentre = Vec3.ZERO;

    // ---- 화면 쪽에서만 쓴다 ----
    /** 몸이 향한 쪽. 갑자기 꺾이지 않게 천천히 따라간다. */
    public float heading;
    public float headingOld;
    /** 기어가는 정도. 멈추면 0, 달리면 1 */
    public float going;
    public float goingOld;
    /** 상대를 노려보는 정도, 0에서 1 */
    public float staring;
    /** 화면에 그린 입의 자리. 문 바위가 여기를 따라간다. */
    public Vec3 mouth = Vec3.ZERO;
    /** 막 자라난 때 */
    public int grownAt = -100;

    public SmallSnake(EntityType<? extends SmallSnake> type, Level level) {
        super(type, level);
        xpReward = 0;
        setMaxUpStep(1);
        setPathfindingMalus(BlockPathTypes.WATER, 0);
        // 부품까지 차례로 이어진 번호를 써야 화면에서 때린 부품을 서버가 알아본다.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        heading = headingOld = getYRot();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, SnakeStage.BABY.health).add(Attributes.ATTACK_DAMAGE, SnakeStage.BABY.damage)
                .add(Attributes.MOVEMENT_SPEED, SnakeStage.BABY.speed).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.KNOCKBACK_RESISTANCE, 0)
                .add(ForgeMod.SWIM_SPEED.get(), SWIM);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STAGE, 0);
        entityData.define(GROWN, 0);
        entityData.define(RAGE, 0);
        entityData.define(BOND, 0);
        entityData.define(COILED, -1);
        entityData.define(WATCHED, -1);
        entityData.define(MOVE, new CompoundTag());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SnakeGoal(this));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.7));
        // 메두사와 그 부하만 빼고, 누가 때리든 그 상대와 싸운다.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Medusa.class, SmallSnake.class, HeadSnake.class, StoneSoldier.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true).setUnseenMemoryTicks(MEMORY_TICKS));
    }

    /** 메두사와 한편인가 */
    static boolean isKin(@Nullable Entity entity) {
        return entity instanceof Medusa || entity instanceof SmallSnake || entity instanceof HeadSnake || entity instanceof StoneSoldier || entity instanceof StonePillar || entity instanceof SnakeEgg
                || entity instanceof GardenStatue || entity instanceof Statue || entity instanceof OldStatue;
    }

    void setOwner(Medusa medusa) {
        owner = medusa.getUUID();
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    // ---- 자라기 ----

    public SnakeStage stage() {
        return SnakeStage.values()[entityData.get(STAGE)];
    }

    /** 다 자란 크기를 1로 친 지금 크기 */
    public float size() {
        return stage().scale(entityData.get(GROWN) / 100F);
    }

    /** 그 나이로 만든다. 거대 뱀은 가까이에 이미 있으면 코브라에서 멈춘다. */
    public void setAge(int age) {
        this.age = age;
        SnakeStage stage = SnakeStage.of(age);
        if (stage == SnakeStage.GIANT && stage() != stage && hasGiantNear()) {
            stage = SnakeStage.COBRA;
            this.age = SnakeStage.GIANT.age - 1;
        }
        entityData.set(GROWN, (int) (stage.progress(this.age) * 100));
        if (stage != stage()) become(stage);
    }

    private boolean hasRoom(SnakeStage stage) {
        return level().noCollision(this, stage.size.makeBoundingBox(position()).deflate(0.01));
    }

    @Override
    public int getMaxFallDistance() {
        return getTarget() == null ? super.getMaxFallDistance() : BOLD_FALL;
    }

    private boolean hasGiantNear() {
        return !level().getEntitiesOfClass(SmallSnake.class, getBoundingBox().inflate(GIANT_RANGE),
                snake -> snake != this && snake.isAlive() && snake.stage() == SnakeStage.GIANT).isEmpty();
    }

    /** 새 단계의 힘을 갖고, 늘어난 만큼 체력을 채운다. */
    private void become(SnakeStage stage) {
        boolean older = stage.ordinal() > entityData.get(STAGE);
        entityData.set(STAGE, stage.ordinal());
        float before = getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(stage.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stage.damage);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(stage.speed);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(stage.ordinal() * 0.33);
        setHealth(Math.min(getMaxHealth(), getHealth() + Math.max(0, getMaxHealth() - before)));
        xpReward = stage.experience;
        refreshDimensions();
        if (!older || level().isClientSide || tickCount == 0) return;
        Stage.show(Scene.SERPENT, this, 0, SnakeCue.GROW.ordinal());
        playSound(ModSounds.MEDUSA_MOLT, 0.8F + 0.3F * stage.ordinal(), 1.5F - 0.25F * stage.ordinal());
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return stage().size;
    }

    // ---- 동료애와 광폭화 ----

    public int bond() {
        return entityData.get(BOND);
    }

    /** 0에서 3. 한 번에 쏘는 독니와 바위, 떨어지는 종유석의 수를 정한다. */
    public int rage() {
        return entityData.get(RAGE);
    }

    /** 뱀이 쓰러지면 가까이 있는 뱀들이 빨라지고 높이 뛴다. */
    static void mourn(LivingEntity dead) {
        for (SmallSnake snake : dead.level().getEntitiesOfClass(SmallSnake.class, dead.getBoundingBox().inflate(BOND_RANGE), snake -> snake != dead && snake.isAlive())) {
            snake.bondLeft = BOND_TICKS;
            snake.setBond(Math.min(MAX_BOND, snake.bond() + 1));
            Stage.show(Scene.SERPENT, snake, dead, 0, SnakeCue.BOND.ordinal(), List.of(dead.position()));
        }
    }

    private void setBond(int count) {
        entityData.set(BOND, count);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SPEED_ID);
        if (count > 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "levelzombies.snake_bond", SPEED_PER_BOND * count, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    private void updateRage() {
        float left = getHealth() / getMaxHealth();
        int hurt = left > 0.75F ? 0 : left > 0.5F ? 1 : left > 0.25F ? 2 : 3;
        int rage = stage().ordinal() < SnakeStage.COBRA.ordinal() ? 0 : Math.max(hurt, bond());
        if (rage != rage()) entityData.set(RAGE, rage);
    }

    /** 동료애가 쌓일수록 높이 뛴다. */
    @Override
    protected float getJumpPower() {
        return HOPS[bond()] * getBlockJumpFactor();
    }

    // ---- 동작 ----

    public SnakeMove move() {
        return SnakeMove.values()[entityData.get(MOVE).getInt("Move")];
    }

    /** 동작이 시작되고 흐른 틱 */
    public int moveAge() {
        return tickCount - moveStart;
    }

    /** 동작이 벌어지는 자리 */
    public Vec3 movePlace() {
        CompoundTag tag = entityData.get(MOVE);
        return new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
    }

    /** 동작의 방향. 뜻은 동작마다 다르다. */
    public float moveYaw() {
        return entityData.get(MOVE).getFloat("Yaw");
    }

    void start(SnakeMove move) {
        start(move, position(), getYRot());
    }

    /** 솟구치는 길의 끝이 처음보다 높은 정도 */
    public double moveRise() {
        return entityData.get(MOVE).getDouble("Rise");
    }

    void start(SnakeMove move, Vec3 place, float yaw) {
        start(move, place, yaw, 0);
    }

    void start(SnakeMove move, Vec3 place, float yaw, double rise) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Move", move.ordinal());
        tag.putLong("At", level().getGameTime());
        tag.putDouble("X", place.x);
        tag.putDouble("Y", place.y);
        tag.putDouble("Z", place.z);
        tag.putFloat("Yaw", yaw);
        tag.putDouble("Rise", rise);
        entityData.set(MOVE, tag);
        moveStart = tickCount;
        coilCentre = place;
    }

    /** 땅속에 있는 동안은 보이지도 맞지도 않는다. */
    public boolean isBuried() {
        return switch (move()) {
            case DIG -> moveAge() >= SnakeMove.DIG.ready;
            case BURST -> moveAge() < SnakeMove.BURST.ready;
            default -> false;
        };
    }

    /** 몸이 다 땅속에 들어가 보이지 않는가 */
    public boolean isHidden() {
        return move() == SnakeMove.DIG && moveAge() > 18 || move() == SnakeMove.BURST && moveAge() < 10;
    }

    @Nullable
    public LivingEntity coiled() {
        return level().getEntity(entityData.get(COILED)) instanceof LivingEntity victim ? victim : null;
    }

    public boolean isCoiled() {
        return entityData.get(COILED) >= 0;
    }

    void setCoiled(@Nullable LivingEntity victim) {
        entityData.set(COILED, victim == null ? -1 : victim.getId());
    }

    /** 노려보는 상대 */
    @Nullable
    public Entity watched() {
        int id = entityData.get(WATCHED);
        return id < 0 ? null : level().getEntity(id);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STAGE.equals(key)) {
            refreshDimensions();
            if (level().isClientSide && tickCount > 1) grownAt = tickCount;
        }
        if (level().isClientSide && MOVE.equals(key)) {
            long gone = level().getGameTime() - entityData.get(MOVE).getLong("At");
            // 멀리서 다가와 뒤늦게 본 것이면 하던 동작의 가운데부터 이어 간다.
            moveStart = tickCount - (gone > 10 && gone < 200 ? (int) gone : 0);
            coilCentre = movePlace();
        }
    }

    // ---- 틱 ----

    @Override
    public void tick() {
        if (!level().isClientSide) attacks.beforeTick();
        super.tick();
        // 솟구칠 때는 몸이 아니라 길이 움직임을 정한다.
        if (level().isClientSide) {
            LivingEntity victim = isCoiled() ? coiled() : null;
            // 감긴 사람이 움직이거나 밀려도 떨어져 보이지 않게 한다.
            if (victim != null) setPos(victim.position());
            follow();
            glow();
        } else if (isAlive()) live();
        if (move() == SnakeMove.RAM && moveAge() < SnakeAttacks.RAM_RUSH) trail.retreat(position());
        trail.add(position(), Vec3.directionFromRotation(0, level().isClientSide ? heading : getYRot()));
        placeParts();
        if (move() == SnakeMove.COIL) {
            LivingEntity victim = isCoiled() ? coiled() : watched() instanceof LivingEntity prey ? prey : null;
            if (victim != null) coilCentre = isCoiled() ? victim.position() : moveAge() < 36 ? SnakeCue.drift(coilCentre, victim.position()) : coilCentre;
        }
    }

    private void live() {
        if (owner != null && tickCount % 20 == 0 && ((ServerLevel) level()).getEntity(owner) == null) {
            spawnAnim();
            discard();
            return;
        }
        // 좁은 굴에서는 몸이 벽에 끼이지 않게, 넓은 곳에 나올 때까지 자라지 않는다.
        SnakeStage next = SnakeStage.of(age + 1);
        if (move() == SnakeMove.NONE && (next.ordinal() <= stage().ordinal() || hasRoom(next))) setAge(age + 1);
        if (bondLeft > 0 && --bondLeft == 0) setBond(0);
        if (tickCount % 5 == 0) updateRage();
        LivingEntity target = getTarget();
        int watched = target != null && target.isAlive() ? target.getId() : -1;
        if (watched != entityData.get(WATCHED)) entityData.set(WATCHED, watched);
        attacks.tick();
    }

    private void follow() {
        headingOld = heading;
        heading += Mth.clamp(Mth.wrapDegrees(getYRot() - heading) * 0.3F, -14, 14);
        double moved = Math.hypot(getX() - xo, getZ() - zo);
        goingOld = going;
        going += (Mth.clamp((float) moved * 9, 0, 1) - going) * 0.25F;
    }

    /** 광폭해지면 불씨가, 동료애가 쌓이면 초록 빛이 몸에서 피어오른다. */
    private void glow() {
        if (isHidden() || isInvisible()) return;
        double wide = getBbWidth() * 0.6;
        double[] way = new double[1];
        for (int i = 0; i < rage() + bond(); i++) {
            if (random.nextInt(4) > 0) continue;
            Vec3 place = trail.behind(position(), random.nextDouble() * (stage().ordinal() * 2 + 1), way);
            level().addParticle(i < rage() ? ParticleTypes.SMALL_FLAME : ParticleTypes.COMPOSTER, place.x + (random.nextDouble() - 0.5) * wide,
                    place.y + 0.2 + random.nextDouble() * wide, place.z + (random.nextDouble() - 0.5) * wide, 0, 0.03, 0);
        }
    }

    /** 큰 뱀은 머리와 꼬리도 맞는다. */
    private void placeParts() {
        SnakeStage stage = stage();
        boolean big = stage.ordinal() >= SnakeStage.COBRA.ordinal() && !isBuried();
        boolean giant = stage == SnakeStage.GIANT;
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        parts[0].place(big ? position().add(forward.scale(giant ? 2.4 : 0.9)).add(0, giant ? 2.5 : 1.3, 0) : position(), big ? giant ? 1.6F : 0.9F : 0, giant ? 1.6F : 0.9F);
        double[] way = new double[1];
        for (int i = 1; i < parts.length; i++) {
            parts[i].place(big ? trail.behind(position(), (giant ? 2.4 : 1.2) * i, way) : position(), big ? giant ? 1.4F : 0.8F : 0, giant ? 1 : 0.6F);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isCoiled();
    }

    /** 몸통은 머리와 따로 놀지 않는다. */
    @Override
    protected float tickHeadTurn(float yaw, float walked) {
        yBodyRot = getYRot();
        return walked;
    }

    // ---- 다치고 죽기 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isBuried() && !Harm.isAbsolute(source)) return false;
        if (!level().isClientSide && isKin(source.getEntity())) return false;
        boolean hurt = super.hurt(source, amount);
        if (!hurt || level().isClientSide) return hurt;
        attacks.onHurt(amount);
        // 플레이어를 쫓던 중이라도 방금 때린 쪽과 싸운다.
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && canAttack(attacker)) setTarget(attacker);
        return true;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !dead) {
            attacks.letGo();
            attacks.surface();
            attacks.clearCracks();
            start(SnakeMove.NONE);
            mourn(this);
        }
        super.die(source);
    }

    /** 이미 떨어지고 있던 종유석이 끝까지 떨어지고, 큰 몸이 천천히 쓰러진다. */
    @Override
    protected void tickDeath() {
        if (!level().isClientSide) attacks.settle();
        if (++deathTime < DEATH_TICKS || level().isClientSide) return;
        level().broadcastEntityEvent(this, (byte) 60);
        remove(RemovalReason.KILLED);
    }

    @Override
    public boolean isPushable() {
        return !isCoiled() && !isBuried() && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!isCoiled() && !isBuried() && !isKin(entity)) super.doPush(entity);
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !StatueGarden.isStanding(entity) && super.canCollideWith(entity);
    }

    @Override
    public boolean causeFallDamage(float distance, float amount, DamageSource source) {
        return false;
    }

    /** 땅속을 지나는 동안 벽에 끼인 것으로 치지 않는다. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(DamageTypes.IN_WALL);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    /** 머리의 높이. 고개를 들고 다니는 코브라와 거대 뱀은 작은 풀 너머도 본다. */
    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return Math.max(0.25F, size.height * 0.8F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        int stage = entityData.get(STAGE);
        return super.getBoundingBoxForCulling().inflate(stage == 3 ? 14 : stage == 2 ? 6 : 3);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SnakeAge", age);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // 체력보다 먼저 자라야 큰 뱀의 체력이 깎이지 않는다.
        if (tag.contains("SnakeAge")) {
            age = tag.getInt("SnakeAge");
            SnakeStage stage = SnakeStage.of(age);
            entityData.set(GROWN, (int) (stage.progress(age) * 100));
            become(stage);
        }
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        // 땅속에 있다가 저장되었을 수 있다.
        setNoGravity(false);
    }

    /** 시험에서 정한 공격을 바로 시작한다. */
    public void force(SnakeMove move, LivingEntity target) {
        setTarget(target);
        attacks.ready();
        attacks.force(move, target);
    }

    /** 시험에서 그 자리에 종유석을 떨어뜨린다. */
    public void dropStalactite(Vec3 place) {
        attacks.drop(place, place.y);
    }

    // ---- 소리: 클수록 낮고 크다 ----

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (1.15F - 0.2F * entityData.get(STAGE));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SNAKE_IDLE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F + 0.3F * entityData.get(STAGE);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SNAKE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SNAKE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
    }
}
