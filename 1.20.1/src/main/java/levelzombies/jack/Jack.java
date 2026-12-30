package levelzombies.jack;

import levelzombies.Shuffle;
import levelzombies.Harm;
import org.joml.Vector3f;
import levelzombies.ModSounds;
import levelzombies.ability.Sides;
import levelzombies.mob.Drowsiness;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/**
 * 보스 미친 광대 잭(이지). 정해진 순서 없이 스킬 하나를 골라 쓰고, 모두 한 번씩 쓴 뒤에 다시 섞는다.
 * 체력이 절반이 되면 빨강 잭과 파랑 잭으로 갈라져 동시에 공격하고, 5분의 1이 남으면 합쳐져 광폭화한다.
 */
public class Jack extends Monster {
    /** 지금 하고 있는 동작. ticks가 지나면 다음 동작으로 넘어간다. */
    public enum Action {
        NONE(0, "", false),
        BOW(60, "bow", false),
        LAUGH(32, "laugh", false),
        /** 가까이 온 상대를 때린다. */
        SLAP(18, "throw", false),
        /** 포션 다섯 개를 돌린다. 이때 화살에 맞으면 뒤집어쓴다. */
        JUGGLE(48, "juggle", true),
        THROW(18, "throw", false),
        CARDS(40, "cards", false),
        BOX(18, "throw", false),
        VANISH(20, "vanish", false),
        /** 사라져서 보이지 않는다. */
        HIDDEN(0, "", false),
        APPEAR(22, "appear", false),
        HAT(32, "hat", false),
        ROULETTE(100, "cheer", true),
        WIND(32, "wind", false),
        SPIN(88, "spin", true),
        /** 태엽이 풀려 주저앉는다. 크게 다친다. */
        TIRED(60, "tired", false),
        HURT(12, "hurt", false),
        SPLIT(48, "split", false),
        MAD(40, "mad", true),

        // ---- 하드 ----
        HOOP(225, "cheer", true),
        BALL_READY(26, "wind", false),
        BALL(50, "cheer", true),
        /** 거울 속에 숨는다. */
        MIRRORS(320, "", false),
        PULL(28, "pull", false),
        /** 분신 셋에게 맡기고 숨는다. */
        CLONES(420, "", false),
        CROWD(50, "cheer", true),
        /** 검정 잭이 상대가 방금 쓴 공격을 따라 한다. */
        COPY(26, "throw", false),
        /** 쓰러진 척한다. */
        FAKE_DEATH(70, "tired", false),
        BOX_DROP(24, "", false),
        BOX_SHAKE(50, "", false),
        POP(52, "pop", false),
        SLAM(48, "slam", false),
        LUNGE(100, "lunge", false);

        public final int ticks;
        public final String clip;
        public final boolean loops;

        Action(int ticks, String clip, boolean loops) {
            this.ticks = ticks;
            this.clip = clip;
            this.loops = loops;
        }

        public boolean isHidden() {
            return this == HIDDEN || this == MIRRORS || this == CLONES || this == BOX_DROP || this == BOX_SHAKE;
        }

        /** 이야기가 진행되는 동안에는 다치지 않는다. */
        boolean isSafe() {
            return isHidden() || this == BOW || this == SPLIT || this == MAD || this == FAKE_DEATH || this == POP;
        }

        private boolean turnsToTarget() {
            return this == SLAP || this == JUGGLE || this == THROW || this == CARDS || this == HAT || this == APPEAR || this == BOW || this == PULL
                    || this == COPY || this == CROWD || this == LAUGH || this == BOX;
        }
    }

    public enum Tint {RED, BLUE}

    public enum Skin {
        RED("jack_red", Tint.RED), BLUE("jack_blue", Tint.BLUE),
        /** 빨강 잭과 파랑 잭 */
        LAUGH("jack_laugh", Tint.RED), WEEP("jack_weep", Tint.BLUE),
        MAD("jack_mad", null), BLACK("jack_black", null), HARD("jack_hard", null), GIANT("jack_giant", null);

        public final String texture;
        @Nullable
        public final Tint tint;

        Skin(String texture, @Nullable Tint tint) {
            this.texture = texture;
            this.tint = tint;
        }
    }

    enum Skill {JUGGLE, CARDS, BOX, VANISH, HAT, ROULETTE, RAIN, HOOP, BALL, MIRRORS, PUPPET, CLONES, CROWD, COPY}

    public enum Phase {WHOLE, SPLIT, MAD}

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Jack.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Jack.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GROWN = SynchedEntityData.defineId(Jack.class, EntityDataSerializers.BOOLEAN);
    /** 돌리고 있는 포션 다섯 개. 하나에 세 비트씩 쓴다. */
    private static final EntityDataAccessor<Integer> JUGGLED = SynchedEntityData.defineId(Jack.class, EntityDataSerializers.INT);

    /** 무대의 반지름. 천막 안의 낮은 울타리와 같다. */
    public static final double STAGE = 9;
    public static final int POTIONS = 5;
    public static final float GROWN_SIZE = 1.2F;

    private static final double MAX_HEALTH = 260;
    private static final float ATTACK = 6;
    private static final int XP = 120;
    private static final float SPLIT_AT = 0.5F;
    private static final float MAD_AT = 0.2F;
    private static final int COLOR_TICKS = 160;
    private static final float SAME_COLOR = 1.5F;
    private static final float OTHER_COLOR = 0.5F;
    private static final float TIRED_DAMAGE = 1.5F;
    private static final int REST = 26;
    private static final int MAD_REST = 12;
    private static final double SLAP_RANGE = 2.8;
    /** 다음 스킬의 자리가 이보다 멀면 걷지 않고 사라졌다가 나타난다. */
    private static final double WALK_RANGE = 4.5;
    private static final int[] THROW_AT = {6, 10, 14, 7, 11, 15};
    private static final int CARDS_AT = 22;
    private static final int CARD_COUNT = 7;
    private static final float CARD_GAP = 13;
    private static final int HAT_AT = 16;
    private static final int ROULETTE_AT = 62;
    private static final int BELL_TICKS = 20;
    private static final int AMBUSH_AT = 9;
    private static final float BACKFIRE_DAMAGE = 14;
    private static final int BOMB_RAIN_TICKS = 100;
    private static final int MUSIC_TICKS = 168;
    private static final float MAD_SPEED = 1.3F;
    private static final double GIVE_UP = 48;

    final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    /** 동작이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int actionStart;
    private Phase phase = Phase.WHOLE;
    /** 이보다 아래로는 체력이 내려가지 않는다. 다음 모습으로 넘어가지 않고 죽는 일을 막는다. */
    private float floor;
    /** 파랑 잭의 남은 체력. 몸의 체력에 들어 있다. */
    private float blueLeft;
    @Nullable
    private JackClone blue;

    private final List<Skill> bag = new ArrayList<>();
    @Nullable
    private Skill last;
    /** 자리를 옮긴 다음에 쓸 스킬 */
    @Nullable
    private Skill pending;
    @Nullable
    private Vec3 walkTo;
    private int walkUntil;
    int rest = 20;
    private int slapCooldown;
    private int colorAt = COLOR_TICKS;
    private int nextMusic;
    private int bombsUntil;
    private Vec3 reappear = Vec3.ZERO;
    private boolean ambush;
    private int hiddenTicks;
    private float cardYaw;

    private Vec3 stage = Vec3.ZERO;
    private boolean inTent;

    public Jack(EntityType<? extends Jack> type, Level level) {
        super(type, level);
        xpReward = XP;
        setMaxUpStep(1);
        setPersistenceRequired();
        setFloor(floorOf(phase));
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, ATTACK)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 36);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, Action.NONE.ordinal());
        entityData.define(SKIN, Skin.RED.ordinal());
        entityData.define(GROWN, false);
        entityData.define(JUGGLED, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShowGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 모습 ----

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionStart() {
        return actionStart;
    }

    public Skin skin() {
        return Skin.values()[entityData.get(SKIN)];
    }

    void setSkin(Skin skin) {
        entityData.set(SKIN, skin.ordinal());
        bossBar.setColor(skin.tint == Tint.BLUE ? BossEvent.BossBarColor.BLUE : skin == Skin.MAD ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
    }

    public boolean isGrown() {
        return entityData.get(GROWN);
    }

    void grow() {
        entityData.set(GROWN, true);
    }

    public boolean isGiant() {
        return skin() == Skin.GIANT;
    }

    public Phase phase() {
        return phase;
    }

    public JackProp.Potion juggled(int index) {
        return JackProp.Potion.values()[entityData.get(JUGGLED) >> index * 3 & 7];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key) && level().isClientSide) actionStart = tickCount;
        if (SKIN.equals(key) || GROWN.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions size = super.getDimensions(pose);
        return isGrown() ? size.scale(GROWN_SIZE) : size;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.82F;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        start(Action.BOW);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    // ---- 무대 ----

    /** 천막 안에서 싸운다. 스킬의 자리를 이 가운데를 기준으로 잡는다. */
    public void enterTent(Vec3 center) {
        stage = center;
        inTent = true;
    }

    /** 천막이 없으면 싸우는 자리를 따라 무대도 옮겨 간다. */
    Vec3 stage() {
        if (!inTent && stage.distanceToSqr(position()) > STAGE * STAGE) stage = position();
        return stage;
    }

    /** 무대 안의 서 있을 수 있는 자리. 없으면 지금 자리 */
    Vec3 standAt(Vec3 wanted) {
        Vec3 center = stage();
        Vec3 out = wanted.subtract(center).multiply(1, 0, 1);
        double limit = STAGE - 1;
        if (out.length() > limit) wanted = center.add(out.normalize().scale(limit));
        EntityDimensions size = getDimensions(Pose.STANDING);
        BlockPos column = BlockPos.containing(wanted.x, center.y, wanted.z);
        for (int up : new int[]{0, 1, -1, 2, -2, 3, -3, -4}) {
            BlockPos feet = column.above(up);
            if (level().getBlockState(feet.below()).getCollisionShape(level(), feet.below()).isEmpty()) continue;
            Vec3 place = new Vec3(wanted.x, feet.getY() + level().getBlockState(feet).getCollisionShape(level(), feet).max(Direction.Axis.Y), wanted.z);
            if (Double.isInfinite(place.y)) place = new Vec3(wanted.x, feet.getY(), wanted.z);
            if (level().noCollision(this, size.makeBoundingBox(place))) return place;
        }
        return position();
    }

    // ---- 동작 ----

    public void start(Action action) {
        entityData.set(ACTION, action.ordinal());
        actionStart = tickCount;
        SoundEvent sound = soundOf(action);
        if (sound != null) playSound(sound, 2, isGrown() ? 0.85F : 1);
    }

    @Nullable
    private static SoundEvent soundOf(Action action) {
        return switch (action) {
            case BOW, LAUGH -> ModSounds.JACK_LAUGH;
            case SLAP, THROW, BOX, COPY -> ModSounds.JACK_THROW;
            case VANISH -> ModSounds.JACK_VANISH;
            case HAT -> ModSounds.JACK_HAT;
            case ROULETTE -> ModSounds.JACK_ROULETTE;
            case WIND -> ModSounds.JACK_WIND;
            case SPIN -> ModSounds.JACK_SPIN;
            case TIRED -> ModSounds.JACK_TIRED;
            case SPLIT -> ModSounds.JACK_SPLIT;
            case MAD -> ModSounds.JACK_MAD;
            case BALL_READY -> ModSounds.JACK_DRUMROLL;
            case BALL -> ModSounds.JACK_BALL;
            case PULL -> ModSounds.JACK_STRING;
            case FAKE_DEATH -> ModSounds.JACK_DEATH;
            case POP -> ModSounds.JACK_GIANT;
            default -> null;
        };
    }

    boolean isMain() {
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stage == Vec3.ZERO) stage = position();
        LivingEntity target = getTarget();
        if (isMain()) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            if (target != null && !(this instanceof HardJack hard && hard.isQuiet())) playMusic();
        }
        slapCooldown--;
        changeColor();
        if (phase == Phase.SPLIT) keepBlue();
        if (bombsUntil > tickCount && tickCount % 7 == 0) dropBomb();
        Action action = action();
        if (action != Action.NONE) {
            act(action, tickCount - actionStart);
            return;
        }
        if (nextPhase()) return;
        if (target != null && target.isAlive() && distanceToSqr(target) < GIVE_UP * GIVE_UP) choose(target);
    }

    private void playMusic() {
        if (tickCount < nextMusic) return;
        float speed = phase == Phase.MAD ? MAD_SPEED : 1;
        nextMusic = tickCount + (int) (MUSIC_TICKS / speed);
        playSound(ModSounds.JACK_MUSIC, 1.6F, speed);
    }

    /** 혼자 있는 동안 모자 색이 계속 바뀐다. */
    private void changeColor() {
        if (skin() != Skin.RED && skin() != Skin.BLUE || !isMain() || tickCount < colorAt) return;
        colorAt = tickCount + COLOR_TICKS;
        setSkin(skin() == Skin.RED ? Skin.BLUE : Skin.RED);
        playSound(ModSounds.JACK_COLOR, 1.5F, 1);
        dust(position().add(0, getBbHeight(), 0), skin() == Skin.RED ? 0xFF4030 : 0x3F94EE, 16, 0.4);
    }

    // ---- 스킬 고르기 ----

    List<Skill> skills() {
        if (phase == Phase.SPLIT && !isGrown()) return List.of(Skill.JUGGLE, Skill.CARDS);
        if (phase == Phase.SPLIT) return List.of(Skill.JUGGLE, Skill.CARDS, Skill.BOX, Skill.VANISH);
        return List.of(Skill.JUGGLE, Skill.CARDS, Skill.BOX, Skill.VANISH, Skill.HAT, Skill.ROULETTE, Skill.RAIN);
    }

    int restTicks() {
        return phase == Phase.MAD ? MAD_REST : REST;
    }

    /** 섞어 둔 것에서 하나를 뽑는다. 바로 앞에 쓴 스킬은 이어서 나오지 않는다. */
    private Skill draw() {
        List<Skill> now = skills();
        bag.retainAll(now);
        if (bag.isEmpty()) {
            bag.addAll(now);
            Shuffle.of(bag, random);
            if (bag.size() > 1 && bag.get(0) == last) Collections.swap(bag, 0, bag.size() - 1);
        }
        return bag.remove(0);
    }

    /** 거대 잭만 쓴다. */
    void chooseAsGiant(LivingEntity target) {
    }

    private void choose(LivingEntity target) {
        if (isGiant()) {
            chooseAsGiant(target);
            return;
        }
        if (pending != null) {
            boolean arrived = walkTo == null || position().multiply(1, 0, 1).distanceToSqr(walkTo.multiply(1, 0, 1)) < 1;
            if (!arrived && tickCount < walkUntil) return;
            Skill skill = pending;
            pending = null;
            walkTo = null;
            begin(skill);
            return;
        }
        if (slapCooldown <= 0 && distanceTo(target) < SLAP_RANGE && rest > 6) {
            slapCooldown = 40;
            start(Action.SLAP);
            return;
        }
        // 잠든 상대는 깨우지 않는다.
        if (--rest > 0 || Drowsiness.isAsleep(target)) return;
        Skill skill = draw();
        last = skill;
        Vec3 place = placeFor(skill, target);
        if (place == null) begin(skill);
        else goTo(place, skill);
    }

    /** 스킬을 쓸 자리. 지금 자리에서 써도 되면 null */
    @Nullable
    Vec3 placeFor(Skill skill, LivingEntity target) {
        return null;
    }

    /** 가까우면 걸어가고, 멀면 연기로 사라졌다가 그 자리에 나타난다. */
    private void goTo(Vec3 place, Skill skill) {
        pending = skill;
        if (distanceToSqr(place) < WALK_RANGE * WALK_RANGE) {
            walkTo = place;
            walkUntil = tickCount + 50;
        } else vanish(place, false, 8);
    }

    void begin(Skill skill) {
        rest = restTicks();
        switch (skill) {
            case JUGGLE -> {
                int kinds = 0;
                for (int i = 0; i < POTIONS; i++) kinds |= randomPotion().ordinal() << i * 3;
                entityData.set(JUGGLED, kinds);
                start(Action.JUGGLE);
            }
            case CARDS -> start(Action.CARDS);
            case BOX -> start(Action.BOX);
            case VANISH -> vanish(null, true, BELL_TICKS);
            case HAT -> start(Action.HAT);
            case ROULETTE -> {
                start(Action.ROULETTE);
                Vec3 side = facing().yRot(Mth.HALF_PI).scale(2.4);
                JackProp.roulette(this, position().add(side), yBodyRot, JackProp.Prize.draw(random));
            }
            case RAIN -> start(Action.WIND);
            default -> throw new IllegalStateException("이지 잭이 모르는 스킬: " + skill);
        }
    }

    JackProp.Potion randomPotion() {
        return JackProp.Potion.values()[random.nextInt(JackProp.Potion.values().length)];
    }

    /** 스킬이 끝난 뒤에 이어지는 동작 */
    Action after(Action action) {
        return switch (action) {
            case JUGGLE -> Action.THROW;
            case WIND -> Action.SPIN;
            case SPIN -> Action.TIRED;
            case VANISH -> Action.HIDDEN;
            default -> Action.NONE;
        };
    }

    void act(Action action, int age) {
        LivingEntity target = getTarget();
        switch (action) {
            case SLAP -> {
                if (age == 7 && target != null && distanceTo(target) < SLAP_RANGE + 0.4) strike(target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), this);
            }
            case THROW -> {
                int count = phase == Phase.MAD ? 6 : 3;
                for (int i = 0; i < count; i++) if (age == THROW_AT[i]) throwPotion(juggled(i % POTIONS), target, i);
            }
            case CARDS -> cards(age);
            case BOX -> {
                if (age == 7) hideBoxes();
            }
            case HIDDEN -> hidden(age);
            case APPEAR -> {
                if (ambush && age == AMBUSH_AT) {
                    for (LivingEntity victim : foes(position(), 2.6)) strike(victim, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) + 2, this);
                }
            }
            case HAT -> {
                if (age == HAT_AT && target != null) JackProp.hat(this, target, random.nextBoolean() ? Tint.RED : Tint.BLUE);
            }
            case ROULETTE -> {
                if (age == ROULETTE_AT) JackProp.prizeOf(this).ifPresent(this::award);
            }
            case WIND -> {
                if (age % 3 == 0) ring(level(), position().add(0, 0.1, 0), 1.5 + age * 0.05, 0xFF3020);
            }
            case SPIN -> spin(age);
            case SPLIT -> {
                if (age == 44) splitInTwo();
            }
            default -> {
            }
        }
        if (action() != action || action.ticks == 0 || age < action.ticks) return;
        start(after(action));
    }

    // ---- 포션 ----

    private void throwPotion(JackProp.Potion kind, @Nullable LivingEntity target, int index) {
        if (target == null) return;
        Vec3 goal = target.position().add(target.getDeltaMovement().multiply(4, 0, 4));
        Vec3 off = Vec3.directionFromRotation(0, 360F / 3 * index + yBodyRot).scale(index == 0 ? 0 : 1.7);
        JackProp.potion(this, kind, goal.add(off), 16, false);
        playSound(ModSounds.JACK_THROW, 1.5F, 1.1F);
    }

    /** 저글링하던 포션이 화살에 맞아 머리 위에서 깨진다. */
    private void backfire() {
        for (int i = 0; i < POTIONS; i++) level().levelEvent(2002, blockPosition().above(2), juggled(i).color);
        start(Action.TIRED);
        super.hurt(damageSources().magic(), BACKFIRE_DAMAGE);
    }

    /** 태엽이 풀리며 쉬지 않고 던진다. 넷 중 하나는 앞쪽에 떨어진다. */
    private void spin(int age) {
        LivingEntity target = getTarget();
        if (age % 2 != 0 || age > 84 || target == null) return;
        for (int i = 0; i < (phase == Phase.MAD ? 2 : 1); i++) {
            boolean near = age / 2 % 4 == 3;
            Vec3 gap = target.position().subtract(position()).multiply(1, 0, 1);
            Vec3 goal = near ? position().add(gap.scale(0.5)) : target.position();
            goal = goal.add((random.nextDouble() - 0.5) * 2.4, 0, (random.nextDouble() - 0.5) * 2.4);
            JackProp.potion(this, randomPotion(), goal, 14, leavesPuddles());
        }
    }

    boolean leavesPuddles() {
        return false;
    }

    // ---- 카드 ----

    private void cards(int age) {
        LivingEntity target = getTarget();
        if (age <= 10 && target != null) cardYaw = yawTo(target.position());
        if (age >= 10 && age < CARDS_AT && age % 3 == 0) {
            for (int i = 0; i < CARD_COUNT; i++) path(position(), cardYaw + (i - CARD_COUNT / 2) * CARD_GAP, 1, 12, 0xFFD040);
        }
        if (age != CARDS_AT) return;
        playSound(ModSounds.JACK_CARD, 2, 1);
        int joker = random.nextInt(CARD_COUNT);
        for (int i = 0; i < CARD_COUNT; i++) {
            JackProp.card(this, position().add(0, 1.1, 0), Vec3.directionFromRotation(0, cardYaw + (i - CARD_COUNT / 2) * CARD_GAP), i == joker);
        }
    }

    // ---- 깜짝 상자 ----

    /** 셋을 숨긴다. 하나는 보물이 든 진짜다. */
    private void hideBoxes() {
        List<TrickBox> old = boxes();
        for (int i = 0; i < old.size() - 3; i++) old.get(i).vanish();
        int real = old.stream().anyMatch(TrickBox::hasTreasure) ? -1 : random.nextInt(3);
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < 3; i++) {
            Vec3 place = standAt(stage().add(Vec3.directionFromRotation(0, turn + 120 * i + random.nextInt(50)).scale(3 + random.nextDouble() * 4.5)));
            TrickBox.hide(this, place, i == real);
        }
    }

    List<TrickBox> boxes() {
        return level().getEntitiesOfClass(TrickBox.class, new AABB(stage(), stage()).inflate(24), box -> box.isAlive() && box.isHiddenBy(this));
    }

    // ---- 사라지기 ----

    /** place가 없으면 사라진 다음 표적의 등 뒤를 고른다. ticks는 방울 소리가 나고 나타날 때까지의 시간 */
    void vanish(@Nullable Vec3 place, boolean ambush, int ticks) {
        reappear = place;
        this.ambush = ambush;
        hiddenTicks = ticks;
        start(Action.VANISH);
        puff(level(), position().add(0, 1, 0), 40);
    }

    private void hidden(int age) {
        if (age == 1) {
            LivingEntity target = getTarget();
            if (reappear == null) {
                Vec3 behind = target == null ? position() : target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(1.9));
                reappear = standAt(behind);
            }
            if (ambush) ModSounds.playAt(level(), reappear, ModSounds.JACK_BELL, 2, 1);
        }
        if (ambush && age % 4 == 0) ring(level(), reappear.add(0, 0.1, 0), 0.8, 0xB070FF);
        if (age < hiddenTicks) return;
        teleportTo(reappear.x, reappear.y, reappear.z);
        LivingEntity target = getTarget();
        if (target != null) face(target.position());
        puff(level(), position().add(0, 1, 0), 40);
        start(Action.APPEAR);
        playSound(ModSounds.JACK_VANISH, 1.5F, 1.3F);
    }

    // ---- 룰렛 ----

    private void award(JackProp.Prize prize) {
        for (Player player : level().getEntitiesOfClass(Player.class, new AABB(stage(), stage()).inflate(24), player -> !player.isSpectator())) {
            player.displayClientMessage(Component.translatable("message.levelzombies.jack.prize_" + prize.name().toLowerCase(Locale.ROOT)), true);
        }
        switch (prize) {
            case BOMBS -> bombsUntil = tickCount + BOMB_RAIN_TICKS;
            case HEAL -> {
                heal(getMaxHealth() * 0.05F);
                heart(this);
                for (LivingEntity one : foes(position(), 24)) {
                    one.heal(8);
                    heart(one);
                }
            }
            case CHICKEN -> foes(position(), 24).forEach(one -> {
                if (one instanceof ServerPlayer player) Tricks.chicken(player);
            });
            case GIFT -> {
                LivingEntity target = getTarget() == null ? this : getTarget();
                JackProp.gift(this, standAt(target.position().add(facing().scale(-2))));
            }
        }
    }

    private static void heart(LivingEntity entity) {
        ((ServerLevel) entity.level()).sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY(0.8), entity.getZ(), 7, 0.4, 0.4, 0.4, 0);
    }

    private void dropBomb() {
        LivingEntity target = getTarget();
        boolean aimed = target != null && random.nextInt(3) == 0;
        Vec3 place = aimed ? target.position() : stage().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(random.nextDouble() * STAGE));
        JackProp.bomb(this, new Vec3(place.x, aimed ? place.y : stage().y, place.z));
    }

    // ---- 체력에 따라 달라지는 모습 ----

    float floorOf(Phase phase) {
        return switch (phase) {
            case WHOLE -> getMaxHealth() * SPLIT_AT;
            case SPLIT -> getMaxHealth() * MAD_AT + blueLeft;
            case MAD -> 0;
        };
    }

    void setFloor(float floor) {
        this.floor = floor;
    }

    void enter(Phase phase) {
        this.phase = phase;
        bag.clear();
        setFloor(floorOf(phase));
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(Math.max(health, floor));
    }

    /** 넘어갈 때가 되었으면 넘어간다. */
    boolean nextPhase() {
        if (phase == Phase.WHOLE && getHealth() <= floor + 0.01F) {
            start(Action.SPLIT);
            return true;
        }
        if (phase == Phase.SPLIT && getHealth() <= floor + 0.01F) {
            if (blueLeft > 0) becomeBlue();
            else goMad();
            return true;
        }
        return false;
    }

    private void splitInTwo() {
        blueLeft = getMaxHealth() * (SPLIT_AT - MAD_AT) / 2;
        setSkin(Skin.LAUGH);
        enter(Phase.SPLIT);
        puff(level(), position().add(0, 1, 0), 60);
        keepBlue();
    }

    /** 파랑 잭이 없으면(다시 불러온 월드) 새로 세운다. */
    private void keepBlue() {
        if (blueLeft <= 0 || blue != null && !blue.isRemoved()) return;
        Vec3 side = facing().yRot(Mth.HALF_PI).scale(1.8);
        blue = JackClone.stand(this, Skin.WEEP, standAt(position().add(side)), blueLeft);
    }

    /** 파랑 잭이 다치면 막대도 함께 준다. */
    void blueHurt(float left) {
        float lost = blueLeft - left;
        blueLeft = left;
        setFloor(floorOf(phase));
        super.setHealth(Math.max(1, getHealth() - lost));
        if (left > 0) return;
        blue = null;
        // 남은 쪽이 커지고 힘을 모두 가져간다.
        if (getHealth() > floor + 0.01F) growAlone();
    }

    private void growAlone() {
        grow();
        bag.clear();
        playSound(ModSounds.JACK_LAUGH, 2, 0.8F);
        puff(level(), position().add(0, 1, 0), 40);
    }

    /** 빨강이 먼저 쓰러지면 파랑의 자리로 옮겨 가서 파랑으로 싸운다. */
    private void becomeBlue() {
        puff(level(), position().add(0, 1, 0), 60);
        if (blue != null) {
            teleportTo(blue.getX(), blue.getY(), blue.getZ());
            yBodyRot = blue.yBodyRot;
            setYRot(blue.getYRot());
            blue.discard();
            blue = null;
        }
        blueLeft = 0;
        setFloor(floorOf(phase));
        setSkin(Skin.WEEP);
        growAlone();
    }

    private void goMad() {
        entityData.set(GROWN, false);
        setSkin(Skin.MAD);
        enter(Phase.MAD);
        nextMusic = 0;
        start(Action.MAD);
        puff(level(), position().add(0, 1, 0), 60);
    }

    // ---- 다치기와 때리기 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return false;
        if (Harm.isAbsolute(source)) {
            floor = 0;
            return super.hurt(source, amount);
        }
        Action action = action();
        if (action.isSafe()) return false;
        if (action == Action.JUGGLE && source.getDirectEntity() instanceof Projectile) {
            backfire();
            return true;
        }
        return super.hurt(source, action == Action.TIRED ? amount * TIRED_DAMAGE : amount);
    }

    float power() {
        return isGrown() ? 1.3F : phase == Phase.MAD ? 1.2F : 1;
    }

    /** 잭의 공격은 모두 여기를 지난다. 모자 색이 같으면 크게, 다르면 조금 다친다. */
    boolean strike(LivingEntity victim, float amount, Entity direct) {
        Tint mine = skin().tint, worn = Tricks.hat(victim);
        float color = mine == null || worn == null ? 1 : mine == worn ? SAME_COLOR : OTHER_COLOR;
        victim.invulnerableTime = 0;
        boolean hurt = victim.hurt(direct == this ? damageSources().mobAttack(this) : Harm.mob(direct, this), amount * power() * color);
        if (hurt && mine != null && mine == worn) dust(victim.position().add(0, 1.4, 0), mine == Tint.RED ? 0xFF4030 : 0x3F94EE, 14, 0.4);
        if (hurt) onStrike(victim);
        return hurt;
    }

    void onStrike(LivingEntity victim) {
    }

    boolean isFoe(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof Enemy) && (Sides.isFoe(entity) || entity == getTarget());
    }

    List<LivingEntity> foes(Vec3 place, double range) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(range),
                entity -> isFoe(entity) && entity.position().add(0, entity.getBbHeight() / 2, 0).distanceToSqr(place) < (range + 0.5) * (range + 0.5));
    }

    static void push(LivingEntity victim, Vec3 way) {
        if (victim instanceof ServerPlayer player) Network.push(player, way);
        else victim.setDeltaMovement(way);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide || !isMain()) return;
        clearStage();
        puff(level(), position().add(0, 1, 0), 80);
        if (inTent) CircusTent.of((ServerLevel) level()).finish((ServerLevel) level());
    }

    /** 이기면 큰 웃음과 함께 사라진다. */
    void leave() {
        clearStage();
        playSound(ModSounds.JACK_LAUGH, 3, 1);
        puff(level(), position().add(0, 1, 0), 80);
        discard();
    }

    void clearStage() {
        bombsUntil = 0;
        boxes().forEach(TrickBox::vanish);
        AABB around = new AABB(stage(), stage()).inflate(32);
        level().getEntitiesOfClass(JackProp.class, around, prop -> prop.owner() == this && prop.type() != JackProp.Type.GIFT).forEach(JackProp::vanish);
        level().getEntitiesOfClass(JackClone.class, around, clone -> clone.master() == this).forEach(JackClone::vanish);
    }

    // ---- 도우미 ----

    Vec3 facing() {
        return Vec3.directionFromRotation(0, yBodyRot);
    }

    float yawTo(Vec3 place) {
        Vec3 gap = place.subtract(position());
        return (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
    }

    void face(Vec3 place) {
        setYRot(yawTo(place));
        yBodyRot = yHeadRot = getYRot();
    }

    static void puff(Level level, Vec3 place, int count) {
        ServerLevel server = (ServerLevel) level;
        server.sendParticles(ParticleTypes.LARGE_SMOKE, place.x, place.y, place.z, count / 2, 0.4, 0.7, 0.4, 0.03);
        server.sendParticles(ParticleTypes.WITCH, place.x, place.y, place.z, count, 0.5, 0.8, 0.5, 0.1);
    }

    static DustParticleOptions dye(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F), size);
    }

    void dust(Vec3 place, int color, int count, double spread) {
        ((ServerLevel) level()).sendParticles(dye(color, 1.3F), place.x, place.y, place.z, count, spread, spread, spread, 0);
    }

    /** 바닥에 그리는 둥근 예고 */
    static void ring(Level level, Vec3 place, double radius, int color) {
        int count = (int) Math.max(8, radius * 11);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            ((ServerLevel) level).sendParticles(dye(color, 1.2F), place.x + Math.cos(angle) * radius, place.y, place.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    /** 바닥에 그리는 곧은 예고 */
    void path(Vec3 from, float yaw, double start, double end, int color) {
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        for (double at = start; at < end; at += 0.7) {
            ((ServerLevel) level()).sendParticles(dye(color, 0.9F), from.x + way.x * at, from.y + 0.12, from.z + way.z * at, 1, 0, 0, 0, 0);
        }
    }

    // ---- 보스 ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isMain()) bossBar.addPlayer(player);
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
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !action().isHidden() && super.isPushable();
    }

    @Override
    public boolean isPickable() {
        return !action().isHidden() && super.isPickable();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !action().isHidden() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** 용수철 모자가 몸보다 높다. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Phase", phase.name());
        tag.putString("Skin", skin().name());
        tag.putBoolean("Grown", isGrown());
        tag.putFloat("BlueLeft", blueLeft);
        tag.putBoolean("InTent", inTent);
        tag.putDouble("StageX", stage.x);
        tag.putDouble("StageY", stage.y);
        tag.putDouble("StageZ", stage.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // 저장해 둔 체력이 막히지 않게 바닥은 나중에 다시 정한다.
        setFloor(0);
        super.readAdditionalSaveData(tag);
        if (hasCustomName()) bossBar.setName(getDisplayName());
        if (!tag.contains("Phase")) {
            setFloor(floorOf(phase));
            return;
        }
        phase = Phase.valueOf(tag.getString("Phase"));
        setSkin(Skin.valueOf(tag.getString("Skin")));
        entityData.set(GROWN, tag.getBoolean("Grown"));
        blueLeft = tag.getFloat("BlueLeft");
        inTent = tag.getBoolean("InTent");
        stage = new Vec3(tag.getDouble("StageX"), tag.getDouble("StageY"), tag.getDouble("StageZ"));
        setFloor(floorOf(phase));
    }

    // ---- 소리 ----

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return action().isHidden() ? null : ModSounds.JACK_IDLE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.JACK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.JACK_DEATH;
    }

    /** 스킬을 쓰는 동안 멈춰 서서 표적 쪽으로 돌고, 아니면 다가가거나 스킬을 쓸 자리로 걸어간다. */
    private class ShowGoal extends Goal {
        private ShowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return action() != Action.NONE || getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            Action action = action();
            if (action == Action.NONE) {
                if (target != null) getLookControl().setLookAt(target, 30, 30);
                if (tickCount % 5 != 0) return;
                if (walkTo != null) getNavigation().moveTo(walkTo.x, walkTo.y, walkTo.z, 1.25);
                else if (target != null && !isGiant() && distanceTo(target) > 2.4) getNavigation().moveTo(target, 1);
                else getNavigation().stop();
                return;
            }
            getNavigation().stop();
            if (target != null && action.turnsToTarget()) setYRot(Mth.approachDegrees(getYRot(), action == Action.CARDS ? cardYaw : yawTo(target.position()), 14));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    boolean canUse(Skill skill) {
        return skills().contains(skill) && !isGiant();
    }

    /** 다음 스킬을 정해 둔다. */
    void useNext(Skill skill) {
        pending = skill;
        walkTo = null;
    }

    /** 시험에서 쓴다. */
    public void useNext(String skill) {
        useNext(Skill.valueOf(skill));
    }
}
