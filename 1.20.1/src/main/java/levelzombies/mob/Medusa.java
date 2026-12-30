package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.data.StoneLand;
import levelzombies.ModSounds;
import levelzombies.ability.Motion;
import levelzombies.ability.Sides;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostages;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** 신화 몹 메두사. 등급과 레벨이 없고, 체력이 줄수록 머리의 뱀이 더 많이 깨어난다. */
public class Medusa extends Monster {
    /** 지금 하고 있는 동작. ticks가 지나면 저절로 끝난다. */
    public enum Action {
        NONE(0, ""),
        /** 뱀이 모두 고개를 들고 눈이 빛난다. */
        GAZE_READY(40, "gaze_ready"),
        GAZE(58, "gaze"),
        RELEASE(44, "release"),
        BITE(14, "bite"),
        MOLT(38, "molt"),
        /** 방패에 반사된 자기 시선에 굳었다. */
        STONED(60, ""),
        // ---- 여기부터는 하드만 쓴다. ----
        /** 늪에서 솟아오른다. */
        RISE(80, ""),
        /** 눈을 감아 방패를 속인다. 끝나면 진짜 시선이 온다. */
        SHUT(80, ""),
        /** 머리의 뱀을 뽑아 던진다. */
        SHED(48, ""),
        /** 뱀을 모두 잃고 머리를 감싸 쥔다. */
        BALD(100, ""),
        /** 마주친 주민을 바라보아 돌로 만든다. 아무도 다치지 않는다. */
        STARE(Hostage.State.SEIZED.ticks, "gaze"),
        /** 허물을 벗고 다음 모습이 된다. */
        SLOUGH(108, "slough"),
        /** 가짜 둘이 갈라져 나온다. */
        SPLIT(48, "split"),
        /** 그림자로 녹아들었다가 다른 곳에서 솟는다. */
        STEP(MedusaCue.STEP_TICKS, ""),
        /** 눈에서 쏜 광선으로 땅을 훑는다. */
        BEAM(80, "beam"),
        /** 가짜를 모두 잃고 가슴을 움켜쥔다. */
        DAZE(60, "daze"),
        /** 등 뒤를 노리다 막혀 비틀거린다. */
        FOILED(40, "daze"),
        EGGS(44, "release"),
        RAIN(64, "rain"),
        /** 머리 뱀이 거대한 뱀이 되어 땅속에서 솟는다. 돌아올 때까지 머리가 비어 있다. */
        GIANT(MedusaCue.GIANT_GONE + 14, "release"),
        GARDEN(52, "raise"),
        /** 일어나라 */
        ARISE(72, "arise"),
        /** 돌가루로 무너졌다가 기둥에서 다시 나온다. */
        REVIVE(MedusaCue.REVIVE_TICKS, ""),
        /** 돌아갈 기둥이 없어 비틀거린다. */
        DENIED(90, "");

        public final int ticks;
        public final String clip;

        Action(int ticks, String clip) {
            this.ticks = ticks;
            this.clip = clip;
        }

        /** 움직임을 멈추는 동작인가. 무는 것은 걸으면서도 한다. */
        private boolean isStill() {
            return this != NONE && this != BITE;
        }
    }

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Medusa.class, EntityDataSerializers.INT);

    public static final double GAZE_RANGE = 14;
    /** 시선이 닿는 부채꼴의 절반 각도 */
    private static final double GAZE_COS = Math.cos(Math.toRadians(32));
    /** 플레이어가 메두사 쪽을 보고 있다고 치는 각도. 화면에 메두사가 보이는 정도다. */
    private static final double LOOK_COS = Math.cos(Math.toRadians(42));
    private static final int GAZE_START = 3;
    private static final int GAZE_END = 43;
    private static final int GAZE_COOLDOWN = 240;
    private static final float GAZE_PER_TICK = 3;
    private static final float MONSTER_PER_TICK = 9;
    private static final int REFLECT_COOLDOWN = 300;
    private static final int SHIELD_STONE_TICKS = 100;
    private static final int SHIELD_WEAR = 20;
    private static final float HIT_PETRIFY = 20;
    private static final int RELEASE_AT = 20;
    private static final int RELEASE_COOLDOWN = 320;
    private static final int SNAKES = 3;
    /** 뱀은 스스로 사라지지 않고 자라므로 한꺼번에 이만큼까지만 풀어 놓는다. */
    private static final int MOST_SNAKES = 6;
    private static final int BITE_AT = 3;
    private static final float BITE_DAMAGE = 2;
    private static final int MOLT_AT = 14;
    private static final int MOLT_END = 30;
    private static final double MOLT_DISTANCE = 8;
    private static final double MEET_RANGE = 16;
    private static final double STARE_RANGE = 7;
    private static final int MEET_COOLDOWN = 160;

    final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    /** 동작이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int actionStart;
    int gazeCooldown = 60;
    private int releaseCooldown = 120;
    private int biteCooldown;
    private long reflectReadyAt;
    private int meetCooldown;
    /** 돌로 만들고 있는 주민의 자리 */
    private Vec3 staredAt = Vec3.ZERO;
    private boolean molted;
    private Vec3 moltFrom = Vec3.ZERO;
    private Vec3 moltTo = Vec3.ZERO;
    /** 이번 시선을 방패로 막아 낸 플레이어 */
    final Set<Player> shielded = new HashSet<>();

    public Medusa(EntityType<? extends Medusa> type, Level level) {
        super(type, level);
        xpReward = 100;
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StillGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(4, new MeetGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 동작 ----

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionStart() {
        return actionStart;
    }

    public void start(Action action) {
        entityData.set(ACTION, action.ordinal());
        actionStart = tickCount;
        if (action == Action.GAZE_READY) playSound(ModSounds.WARN_GAZE, 2, 1);
        else if (action == Action.GAZE) playSound(ModSounds.GAZE, 2, 1);
        else if (action == Action.MOLT) playSound(ModSounds.MEDUSA_MOLT, 2, 1);
        if (action == Action.GAZE_READY || action == Action.SHUT) MedusaCue.GAZE_READY.show(this);
        else if (action == Action.GAZE) MedusaCue.GAZE.show(this);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && ACTION.equals(key)) actionStart = tickCount;
    }

    /** 깨어난 뱀의 수. 체력이 70%와 40% 아래로 내려갈 때마다 셋씩 깨어난다. */
    public int awakeSnakes() {
        float left = getHealth() / getMaxHealth();
        return left > 0.7F ? 3 : left > 0.4F ? 6 : 9;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        gazeCooldown--;
        releaseCooldown--;
        biteCooldown--;
        meetCooldown--;
        Action action = action();
        int age = tickCount - actionStart;
        if (action != Action.NONE) act(action, age);
        else if (molts() && !molted && getHealth() <= getMaxHealth() * 0.3F) startMolt();
        else if (getTarget() != null && getTarget().isAlive()) choose(getTarget());
    }

    void act(Action action, int age) {
        switch (action) {
            case GAZE -> {
                if (age >= GAZE_START && age < GAZE_END) {
                    double step = GAZE_RANGE / (GAZE_END - GAZE_START);
                    StoneLand.get((ServerLevel) level()).sweep((ServerLevel) level(), this, facing(), (age - GAZE_START) * step, (age - GAZE_START + 1) * step, GAZE_COS);
                    gaze();
                }
                if (action() == Action.GAZE && age == GAZE_END) finishGaze();
            }
            case RELEASE -> {
                if (age == RELEASE_AT) releaseSnakes();
            }
            case BITE -> {
                if (age == BITE_AT) bite();
            }
            case MOLT -> molt(age);
            case STONED -> {
                setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
                if (age % 4 == 0) showStone(100 - 3 * Math.max(0, age - 36));
            }
            default -> {
            }
        }
        if (action() != action || age < ticks(action)) return;
        if (action == Action.STONED) showStone(0);
        start(next(action));
    }

    /** 동작이 이어지는 시간 */
    int ticks(Action action) {
        return action.ticks;
    }

    Action next(Action action) {
        return action == Action.GAZE_READY ? Action.GAZE : Action.NONE;
    }

    /** 자기 시선에 굳은 정도를 화면에 알린다. */
    void showStone(int percent) {
        Network.petrify(this, percent);
    }

    void startGaze() {
        start(Action.GAZE_READY);
    }

    /** 지금 할 동작을 고른다. */
    void choose(LivingEntity target) {
        double distance = distanceTo(target);
        if (canGaze(target)) {
            beginGaze();
        } else if (releaseCooldown <= 0 && distance <= 16 && snakes().size() < MOST_SNAKES && getSensing().hasLineOfSight(target)) {
            releaseCooldown = RELEASE_COOLDOWN;
            start(Action.RELEASE);
            Stage.show(Scene.SERPENTS, this, null, RELEASE_AT / 20.0, 0, snakePlaces());
        } else if (biteCooldown <= 0 && distance <= biteRange()) {
            biteCooldown = awakeSnakes() == 3 ? 40 : 28;
            start(Action.BITE);
        }
    }

    // ---- 석화의 시선 ----

    boolean canGaze(LivingEntity target) {
        return gazeCooldown <= 0 && distanceTo(target) <= GAZE_RANGE - 2 && getSensing().hasLineOfSight(target);
    }

    void beginGaze() {
        gazeCooldown = GAZE_COOLDOWN;
        shielded.clear();
        startGaze();
    }

    /** 시선이 한 틱에 굳히는 정도 */
    float gazePower() {
        return GAZE_PER_TICK;
    }

    private void gaze() {
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(GAZE_RANGE), LongStone::canFreeze)) {
            // 눈길이 스친 몬스터는 어디를 보고 있든 굳는다.
            if (isInGaze(victim)) Petrify.gain(victim, MONSTER_PER_TICK, this);
        }
        for (AbstractVillager villager : level().getEntitiesOfClass(AbstractVillager.class, getBoundingBox().inflate(GAZE_RANGE))) if (isInGaze(villager)) Hostages.petrify(this, villager);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(GAZE_RANGE), this::canPetrify)) {
            if (!isInGaze(victim)) continue;
            if (victim instanceof Player player && isShielding(player)) {
                shielded.add(player);
                if (level().getGameTime() >= reflectReadyAt) {
                    reflect(player);
                    return;
                }
                Petrify.gain(player, gazePower() / 2, this);
            } else if (victim.getViewVector(1).dot(getEyePosition().subtract(victim.getEyePosition()).normalize()) > LOOK_COS) {
                Petrify.gain(victim, gazePower(), this);
            }
        }
    }

    /** 시선이 닿는 곳에 있는가. 벽이나 석상 뒤에 있으면 닿지 않는다. */
    boolean isInGaze(LivingEntity victim) {
        Vec3 gap = victim.getEyePosition().subtract(getEyePosition());
        return gap.length() <= GAZE_RANGE && flat(gap).dot(facing()) >= GAZE_COS && hasLineOfSight(victim)
                && !StatueGarden.hides(level(), getEyePosition(), victim.getEyePosition());
    }

    /** 방패를 들고 메두사를 향하고 있는가 */
    boolean isShielding(Player player) {
        return player.isBlocking() && flat(player.getViewVector(1)).dot(flat(getEyePosition().subtract(player.getEyePosition()))) > 0;
    }

    /** 주민은 다치지 않고 석상이 되어 구해 줄 사람을 기다린다. */
    boolean canPetrify(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof AbstractVillager villager && Hostages.canTake(villager)) && !(entity instanceof Enemy) && (Sides.isFoe(entity) || entity instanceof Animal || entity == getTarget());
    }

    Vec3 facing() {
        return Vec3.directionFromRotation(0, yBodyRot);
    }

    static Vec3 flat(Vec3 vector) {
        return vector.multiply(1, 0, 1).normalize();
    }

    void reflect(Player player) {
        reflectReadyAt = level().getGameTime() + REFLECT_COOLDOWN;
        finishGaze();
        start(Action.STONED);
        Stage.show(Scene.REFLECT, this, player, 0, 0, List.of());
        playSound(ModSounds.GAZE_REFLECT, 2, 1);
    }

    /** 막아 낸 방패는 닳고 5초 동안 돌처럼 굳어 쓸 수 없다. */
    void finishGaze() {
        for (Player player : shielded) {
            ItemStack shield = player.isBlocking() ? player.getUseItem() : findShield(player);
            player.stopUsingItem();
            if (shield.isEmpty()) continue;
            player.getCooldowns().addCooldown(shield.getItem(), SHIELD_STONE_TICKS);
            shield.hurtAndBreak(SHIELD_WEAR, player, broken -> broken.playSound(SoundEvents.SHIELD_BREAK, 1, 1));
            level().playSound(null, player.blockPosition(), ModSounds.SHIELD_STONE, SoundSource.PLAYERS, 1, 1);
        }
        shielded.clear();
    }

    private static ItemStack findShield(Player player) {
        for (ItemStack stack : player.getHandSlots()) {
            if (stack.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)) return stack;
        }
        return ItemStack.EMPTY;
    }

    // ---- 독사의 포옹 ----

    private double biteRange() {
        return awakeSnakes() == 3 ? 3 : 4.2;
    }

    void bite() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || distanceTo(target) > biteRange() + 0.5 || !hasLineOfSight(target)) return;
        playSound(ModSounds.SNAKE_BITE, 1, 0.8F);
        // 방금 할퀸 상대도 물 수 있어야 한다.
        target.invulnerableTime = 0;
        if (target.hurt(damageSources().mobAttack(this), BITE_DAMAGE)) VenomEffect.bite(target, biteStacks());
    }

    int biteStacks() {
        return awakeSnakes() == 9 ? 2 : 1;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity victim) Petrify.gain(victim, HIT_PETRIFY, this);
        return hit;
    }

    /** 눈빛 광선에 다칠 수 있는가 */
    boolean canBurn(LivingEntity entity) {
        return MedusaBeam.isPerson(entity) && canPetrify(entity);
    }

    /** 스킬로 할퀸다. */
    void strike(LivingEntity target) {
        target.invulnerableTime = 0;
        super.doHurtTarget(target);
        Petrify.gain(target, HIT_PETRIFY, this);
    }

    /** 할퀴는 동작을 보여 준다. */
    void showClaw() {
    }

    // ---- 뱀 풀기 ----

    private List<Vec3> snakePlaces() {
        return IntStream.range(0, SNAKES).mapToObj(i -> position().add(facing().yRot((float) Math.toRadians(35 * (i - 1))).scale(1.2))).toList();
    }

    private void releaseSnakes() {
        playSound(ModSounds.MEDUSA_RELEASE, 1.5F, 1);
        int room = MOST_SNAKES - snakes().size();
        for (int i = 0; i < Math.min(SNAKES, room); i++) {
            SmallSnake snake = ModMobs.SNAKE.get().create(level());
            if (snake == null) return;
            Vec3 place = snakePlaces().get(i);
            snake.moveTo(place.x, getY() + 0.3, place.z, yBodyRot, 0);
            snake.setOwner(this);
            snake.setTarget(getTarget());
            snake.setDeltaMovement(facing().yRot((float) Math.toRadians(35 * (i - 1))).scale(0.5).add(0, 0.25, 0));
            level().addFreshEntity(snake);
        }
    }

    // ---- 허물벗기 ----

    /** 체력이 30%가 되면 허물을 벗고 물러나는가 */
    boolean molts() {
        return true;
    }

    private void startMolt() {
        molted = true;
        start(Action.MOLT);
    }

    private void molt(int age) {
        if (age == MOLT_AT) {
            moltFrom = position();
            moltTo = findBack();
            Statue.shell(this);
            Stage.show(Scene.MOLT, this, null, (MOLT_END - MOLT_AT) / 20.0, 0, List.of(moltTo));
            clearFire();
            removeAllEffects();
        }
        if (age < MOLT_AT || age > MOLT_END) return;
        Vec3 place = moltFrom.lerp(moltTo, (age - MOLT_AT) / (double) (MOLT_END - MOLT_AT));
        setPos(place.x, place.y, place.z);
        setDeltaMovement(Vec3.ZERO);
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY(), getZ(), 4, 0.4, 0, 0.4, 0);
        if (age == MOLT_END) gazeCooldown = Math.min(gazeCooldown, 20);
    }

    /** 벽에 막히지 않고 물러날 수 있는 가장 먼 자리 */
    private Vec3 findBack() {
        Vec3 away = getTarget() == null ? facing().scale(-1) : flat(position().subtract(getTarget().position()));
        for (int turn : new int[]{0, 30, -30, 60, -60}) {
            for (double distance = MOLT_DISTANCE; distance >= 3; distance--) {
                Vec3 way = away.yRot((float) Math.toRadians(turn)).scale(distance);
                Vec3 place = Motion.findFloor(this, getX() + way.x, getZ() + way.z);
                if (place == null) continue;
                HitResult wall = level().clip(new ClipContext(position().add(0, 1, 0), place.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (wall.getType() == HitResult.Type.MISS) return place;
            }
        }
        return position();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (action() == Action.MOLT && !Harm.isAbsolute(source)) return false;
        return super.hurt(source, amount);
    }

    /** 스킬을 쓰는 동안 한 틱에 몸을 돌리는 각도 */
    float turnSpeed(Action action) {
        return action == Action.GAZE ? 1.5F : 12;
    }

    /** 상대를 쳐다보지 못하는 동작인가 */
    public boolean isLimp(Action action) {
        return switch (action) {
            case STONED, MOLT, SLOUGH, DAZE, FOILED, REVIVE, DENIED, BALD -> true;
            default -> false;
        };
    }

    // ---- 석상 정원 ----

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        StatueGarden.plant(this);
        Hostages.plant(this);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) Hostages.release(this);
    }

    /** 싸우지 않고 사라질 때는 정원도 함께 사라진다. 잡으면 남아서 천천히 둘러볼 수 있다. */
    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED && level() instanceof ServerLevel) {
            StatueGarden.clear(this);
            Hostages.clear(this);
        }
        // 잡았든 사라졌든 돌이 된 땅과 나무는 되돌아온다.
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) StoneLand.get(server).release(server, getUUID(), position());
        super.remove(reason);
    }

    /** 석상 사이에 걸려서 멈추지 않게 한다. */
    @Override
    public boolean canCollideWith(Entity entity) {
        return !StatueGarden.isStanding(entity) && super.canCollideWith(entity);
    }

    // ---- 보스 ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return distanceSquared > 96 * 96;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Molted", molted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        molted = tag.getBoolean("Molted");
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        Action action = action();
        return action == Action.GAZE || action == Action.GAZE_READY ? super.getBoundingBoxForCulling().inflate(GAZE_RANGE) : super.getBoundingBoxForCulling().inflate(1.5);
    }

    // ---- 소리 ----

    /** 뱀이 많이 깨어날수록 자주, 크게 쉭쉭거린다. */
    @Override
    public int getAmbientSoundInterval() {
        return 960 / awakeSnakes();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F + 0.1F * awakeSnakes();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.MEDUSA_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.MEDUSA_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.MEDUSA_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.WET_GRASS_STEP, 0.3F, 0.7F);
    }

    /** 싸우지 않을 때 만난 주민은 때리지 않는다. 다가가서 눈을 마주쳐 돌로 만든다. */
    private class MeetGoal extends Goal {
        @Nullable
        private AbstractVillager met;

        private MeetGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (meetCooldown > 0 || getTarget() != null || action() != Action.NONE || !Hostages.hasRoom(Medusa.this)) return false;
            meetCooldown = 20;
            met = Hostages.meet(Medusa.this, MEET_RANGE);
            return met != null;
        }

        @Override
        public boolean canContinueToUse() {
            return met != null && met.isAlive() && getTarget() == null && action() == Action.NONE && distanceTo(met) < MEET_RANGE + 6;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            // 이어 갈지는 두 틱에 한 번만 살피므로, 막 마주친 다음에도 한 번 더 불린다.
            if (met == null) return;
            getLookControl().setLookAt(met, 30, 30);
            if (distanceTo(met) > STARE_RANGE || !hasLineOfSight(met)) {
                if (tickCount % 10 == 0) getNavigation().moveTo(met, 0.9);
                return;
            }
            staredAt = met.position();
            if (Hostages.petrify(Medusa.this, met) != null) Medusa.this.start(Action.STARE);
            met = null;
            meetCooldown = MEET_COOLDOWN;
        }

        @Override
        public void stop() {
            met = null;
            getNavigation().stop();
        }
    }

    /** 스킬을 쓰는 동안 멈춰 서서 표적 쪽으로 천천히 돈다. */
    private class StillGoal extends Goal {
        private StillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return action().isStill();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            Action action = action();
            if (target == null && action != Action.STARE || isLimp(action)) return;
            Vec3 gap = (action == Action.STARE ? staredAt : target.position()).subtract(position());
            float wanted = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
            float yaw = rotlerp(getYRot(), wanted, turnSpeed(action));
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }

        private float rotlerp(float from, float to, float most) {
            float gap = net.minecraft.util.Mth.wrapDegrees(to - from);
            return from + net.minecraft.util.Mth.clamp(gap, -most, most);
        }
    }

    /** 시험에서 재사용 시간을 기다리지 않게 한다. */
    public void readyGaze() {
        gazeCooldown = 0;
    }

    /** 자기가 풀어 놓은 뱀들 */
    public List<SmallSnake> snakes() {
        return level().getEntitiesOfClass(SmallSnake.class, getBoundingBox().inflate(48), snake -> snake.isAlive() && getUUID().equals(snake.owner()));
    }
}
