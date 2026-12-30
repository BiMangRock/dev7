package levelzombies.dawn;

import levelzombies.Shuffle;
import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.ability.Sides;
import levelzombies.growth.Deeds;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostages;
import levelzombies.mob.Drowsiness;
import levelzombies.net.Network;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import levelzombies.reward.Spoils;
import levelzombies.scroll.ScrollDrops;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 보스 여명 교단의 교주. 죄 없는 신이 죄인인 플레이어를 심판한다.
 * 체력이 다하면 가면을 벗고 얼굴 없는 빛의 거신으로 일어난다. 스킬은 정해진 순서 없이 그때그때 하나를 고른다.
 */
public class DawnPriest extends Monster {
    public enum Phase {
        /** 싸우기 전. 신도들이 성당을 돌아다니고 교주는 아직 보이지 않는다. */
        VIGIL,
        /** 하늘에서 내려온다. */
        OPENING,
        /** 1페이즈: 계율 */
        LAW,
        /** 가면을 벗는다. */
        RISING,
        /** 2페이즈: 정화 */
        PURGE,
        /** 마지막 제물 */
        OFFER,
        /** 최종 단계: 구한 수에 따라 다른 여명 */
        LAST,
        /** 하늘로 돌아간다. */
        ENDING
    }

    public enum Skill {
        HUBRIS, TOTEM, VOW, BLOOD, SOULS, SPEARS,
        GLASS, BLIND, MIRRORS, PRISMS, GENESIS,
        /** 집결 (1페이즈) */
        GATHER,
        /** 최종 단계 */
        LAST_GLASS, LAST_MIRRORS, LAST_GENESIS, LAST_BLIND, PRISMFALL, LAST_PRISMS;

        private Rite of(DawnPriest boss) {
            return switch (this) {
                case HUBRIS -> new LawRites.Hubris(boss);
                case TOTEM -> new LawRites.Totem(boss);
                case VOW -> new LawRites.Vow(boss);
                case BLOOD -> new LawRites.Blood(boss);
                case SOULS -> new LawRites.Souls(boss);
                case SPEARS -> new LawRites.Spears(boss);
                case GLASS -> new PurgeRites.Glass(boss, false);
                case BLIND -> new PurgeRites.Blind(boss, false);
                case MIRRORS -> new Mirrors(boss, boss.isEnraged() ? Mirrors.Mode.REVENGE : Mirrors.Mode.PURGE);
                case PRISMS -> new PurgeRites.Prisms(boss, false);
                case GENESIS -> new PurgeRites.Genesis(boss, false);
                case GATHER -> new LawRites.Gather(boss);
                case LAST_GLASS -> new PurgeRites.Glass(boss, true);
                case LAST_MIRRORS -> new Mirrors(boss, boss.isEnraged() ? Mirrors.Mode.REVENGE : Mirrors.Mode.LAST);
                case LAST_GENESIS -> new PurgeRites.Genesis(boss, true);
                case LAST_BLIND -> new PurgeRites.Blind(boss, true);
                case PRISMFALL -> new LastRites.PrismFall(boss);
                case LAST_PRISMS -> new PurgeRites.Prisms(boss, true);
            };
        }

        boolean isLaw() {
            return ordinal() <= SPEARS.ordinal() || this == GATHER;
        }

        boolean isLast() {
            return ordinal() >= LAST_GLASS.ordinal();
        }

        public boolean isGenesis() {
            return this == GENESIS || this == LAST_GENESIS;
        }

        /** 이 스킬 동안에는 신도가 상대를 붙들러 가지 않는다. */
        boolean calmsFlock() {
            return this == GENESIS || this == SOULS || this == GATHER || this == HUBRIS || this == BLIND;
        }
    }

    /** 지금 흘러야 하는 곡 */
    public enum Tune {NONE, OPEN, LAW, UNMASK, PURGE, GENESIS, END}

    /** 몸짓의 번호에 256의 배수를 더해, 같은 몸짓을 다시 해도 처음부터 하게 한다. */
    private static final EntityDataAccessor<Integer> GESTURE = SynchedEntityData.defineId(DawnPriest.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TITAN = SynchedEntityData.defineId(DawnPriest.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> OPEN_EYES = SynchedEntityData.defineId(DawnPriest.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TUNE = SynchedEntityData.defineId(DawnPriest.class, EntityDataSerializers.INT);

    /**
     * 화면이 알아야 할 상태를 한 수에 모았다. 아래 세 자리는 구한 수, 그 위 여섯 자리는 신이 물려받은 신도의 힘이다.
     */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(DawnPriest.class, EntityDataSerializers.INT);
    private static final int SAVED_BITS = 7;
    private static final int HEIR_SHIFT = 3;
    private static final int LAST_BIT = 1 << 9;
    private static final int HIDDEN_BIT = 1 << 10;
    private static final int RAGE_BIT = 1 << 11;

    /** 최종 단계에서 신이 떠 있는 높이 */
    static final double FLY = 5.2;
    /** 체력이 이만큼 남으면 마지막 제물을 바친다. */
    public static final float LAST_AT = 0.1F;
    /** 최종 단계에서 받는 피해에 곱하는 수. 남은 체력이 적어도 패턴을 다 볼 수 있게 한다. */
    private static final float LAST_HURT = 0.4F;
    private static final double AIRBORNE = 2.5;
    private static final float HASTE = 1.25F;
    private static final float CANDLE_HEAL = 0.3F;
    private static final int CHOIR_EVERY = 400;
    private static final float CHOIR_SHIELD = 10;
    private static final int CONFESS_EVERY = 160;
    private static final int GEYSER_EVERY = 52;
    private static final double GEYSER = 1.5;
    private static final double GEYSER_WIDE = 1.94;
    private static final float GEYSER_SHARE = 0.1F;
    /** 광폭해진 신이 다시 거울을 세울 때까지 */
    private static final int RAGE_TICKS = 160;
    private static final int RAGE_EVERY = 10;
    private static final double RAGE_RADIUS = 1.06;
    private static final float RAGE_SHARE = 0.08F;
    /** 방패가 없어 못 막는 사람도 있으므로 이만큼 거울을 세우면 스스로 가라앉는다. */
    private static final int RAGE_MIRRORS = 2;
    private static final int BLEED_TICKS = 110;
    private static final float BLEED_SHARE = 0.01F;
    /** 오만의 무게에 내려놓은 방어구가 돌아올 때까지의 패턴 수 */
    private static final int BARE_RITES = 2;
    private static final List<Skill> LAST_ORDER = List.of(Skill.LAST_GLASS, Skill.LAST_MIRRORS, Skill.LAST_GENESIS, Skill.LAST_BLIND, Skill.PRISMFALL, Skill.LAST_PRISMS, Skill.LAST_GENESIS);
    /** 아무도 못 구했으면 천지개벽은 마지막에 한 번뿐이다. */
    private static final List<Skill> LAST_ORDER_ALONE = List.of(Skill.LAST_GLASS, Skill.LAST_MIRRORS, Skill.LAST_BLIND, Skill.PRISMFALL, Skill.LAST_PRISMS, Skill.LAST_GENESIS);

    /** 무대의 반지름 */
    public static final double STAGE = 14;
    public static final int MOST_SIN = 6;
    /** 이보다 멀리서 쏘면 심판경이 되돌린다. */
    public static final double ECHO_RANGE = 15;
    public static final int ENDING_TICKS = 200;
    private static final double LAW_HEALTH = 420;
    private static final double PURGE_HEALTH = 620;
    private static final int XP = 400;
    private static final int REST = 22;
    private static final float PRISMS_AT = 0.55F;
    private static final float GENESIS_AT = 0.25F;
    private static final int GENESIS_AGAIN = 1800;
    private static final int TOTEM_AGAIN = 600;
    private static final int BLOOD_AGAIN = 500;
    private static final float SIN_DAMAGE = 0.1F;
    private static final float GUARDED = 0.35F;
    private static final int EMPOWERED_TICKS = 200;
    private static final float EMPOWERED_DAMAGE = 1.3F;
    private static final double GIVE_UP = 48;
    private static final int SHOVE_TICKS = 11;
    private static final double GLIDE = 2.4;
    private static final EntityDimensions TITAN_SIZE = EntityDimensions.scalable(2.2F, 5.6F);

    final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    /** 몸짓이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int gestureStart;
    private Phase phase = Phase.OPENING;
    private int phaseStart;
    @Nullable
    private Rite rite;
    @Nullable
    private Skill now;
    /** 하던 일이 시작된 뒤 흐른 틱. 종지기의 힘을 삼키면 빨리 흐른다. */
    private int riteClock;
    private int rest = REST;
    /** 이보다 아래로는 체력이 내려가지 않는다. 다음 모습으로 넘어가지 않고 죽는 일을 막는다. */
    private float floor = 1;
    private boolean prismsDone;
    private int genesisAt;
    private int totemAt;
    private int bloodAt;
    private int empoweredUntil;
    private int lastStep;
    private int rageAt;
    private int rageMirrors;
    /** 거울 밖으로 나가 벌을 부른 사람 */
    @Nullable
    private LivingEntity strayed;
    /** 이번 패턴에서 성기사의 힘이 아직 남아 있는가 */
    private boolean warded;
    private int bare;
    private Line wakeLine = Line.OPEN;

    /** 밀려나는 중인 상대 */
    private record Shove(LivingEntity foe, Vec3 step, int until) {
    }

    /** 출혈: 쌓인 수와 멎는 때 */
    private record Wound(int stacks, int until) {
    }

    private final List<Shove> shoves = new ArrayList<>();
    private final Map<LivingEntity, Wound> wounds = new WeakHashMap<>();

    private final List<Skill> bag = new ArrayList<>();
    @Nullable
    private Skill last;
    @Nullable
    private Skill next;

    private Vec3 stage = Vec3.ZERO;
    private boolean inChapel;
    /** 떠 있을 자리. 스프링처럼 부드럽게 따라간다. */
    private Vec3 goal = Vec3.ZERO;
    private double pull = GLIDE;
    private Vec3 speed = Vec3.ZERO;

    private final Map<LivingEntity, Integer> sins = new WeakHashMap<>();
    private final Map<LivingEntity, Vec3> places = new HashMap<>();
    private final Map<LivingEntity, Vec3> speeds = new HashMap<>();
    private final Congregation flock = new Congregation(this);
    private final List<Judgement> judgements = new ArrayList<>();
    /** 한 번이라도 함께 싸운 사람. 저마다 보상을 받는다. */
    private final Set<UUID> fighters = new LinkedHashSet<>();
    private final List<Judgement> fresh = new ArrayList<>();

    public DawnPriest(EntityType<? extends DawnPriest> type, Level level) {
        super(type, level);
        xpReward = XP;
        setNoGravity(true);
        noPhysics = true;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, LAW_HEALTH).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(GESTURE, 0);
        entityData.define(TITAN, false);
        entityData.define(OPEN_EYES, false);
        entityData.define(TUNE, 0);
        entityData.define(STATE, 0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 모습 ----

    public Gesture gesture() {
        return Gesture.values()[entityData.get(GESTURE) & 255];
    }

    public int gestureStart() {
        return gestureStart;
    }

    /** 다른 몸짓을 하고 있을 때만 시작한다. */
    void keep(Gesture gesture) {
        if (gesture() != gesture) start(gesture);
    }

    void start(Gesture gesture) {
        entityData.set(GESTURE, (entityData.get(GESTURE) & ~255) + 256 | gesture.ordinal());
        gestureStart = tickCount;
    }

    public boolean isTitan() {
        return entityData.get(TITAN);
    }

    public Tune tune() {
        return Tune.values()[entityData.get(TUNE)];
    }

    void play(Tune tune) {
        entityData.set(TUNE, tune.ordinal());
    }

    void openEyes(boolean open) {
        entityData.set(OPEN_EYES, open);
    }

    /** 눈 감은 가면, 눈 뜬 가면, 금이 간 가면 */
    public String mask() {
        if (isTitan()) return isLast() ? "dawn_titan_" + saved() : "dawn_titan";
        return entityData.get(OPEN_EYES) ? "dawn_priest_open" : getHealth() < getMaxHealth() * 0.55F ? "dawn_priest_crack" : "dawn_priest_calm";
    }

    public Phase phase() {
        return phase;
    }

    @Nullable
    public Skill skill() {
        return now;
    }

    /** 지금 하는 스킬이 시작된 지 몇 틱인가 */
    public int riteAge() {
        return riteClock;
    }

    int phaseAge() {
        return tickCount - phaseStart;
    }

    // ---- 구한 수와 물려받은 힘 ----

    private boolean flag(int bit) {
        return (entityData.get(STATE) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        entityData.set(STATE, on ? entityData.get(STATE) | bit : entityData.get(STATE) & ~bit);
    }

    /** 고해소에 넣어 구한 신도의 수. 0에서 6까지. 쓰러질 때도 그대로다. */
    public int saved() {
        return entityData.get(STATE) & SAVED_BITS;
    }

    void savedOne() {
        entityData.set(STATE, entityData.get(STATE) & ~SAVED_BITS | flock.count(Congregation.Fate.SAVED));
    }

    /** 시험용 */
    public void setSaved(int count) {
        flock.setSaved(count);
        refreshState();
    }

    private void refreshState() {
        savedOne();
        for (Follower.Kind kind : Follower.Kind.values()) flag(1 << HEIR_SHIFT + kind.ordinal(), isLast() && flock.fate(kind) == Congregation.Fate.OFFERED);
    }

    /** 제물이 된 신도의 힘을 물려받았는가 */
    public boolean inherits(Follower.Kind kind) {
        return flag(1 << HEIR_SHIFT + kind.ordinal());
    }

    /** 신도 하나를 삼켰다. */
    void inherit(Follower.Kind kind) {
        flock.sacrifice(kind);
        flag(1 << HEIR_SHIFT + kind.ordinal(), true);
    }

    Congregation flock() {
        return flock;
    }

    /** 최종 단계의 모습인가 */
    public boolean isLast() {
        return flag(LAST_BIT);
    }

    /** 아직 내려오지 않아 보이지 않는가 */
    public boolean isHidden() {
        return flag(HIDDEN_BIT);
    }

    public boolean isEnraged() {
        return flag(RAGE_BIT);
    }

    /** 패턴이 흐르는 빠르기 */
    public float pace() {
        return isLast() && inherits(Follower.Kind.BELL) ? HASTE : 1;
    }

    boolean isAirborne() {
        return getY() > stage.y + AIRBORNE;
    }

    /** 빛기둥에 곱하는 넓이 */
    double breadth() {
        return isLast() && inherits(Follower.Kind.MARTYR) ? GEYSER_WIDE / GEYSER : 1;
    }

    /** 신도를 밀 수 있는 때인가 */
    boolean canPushFlock() {
        return phase == Phase.OPENING || phase == Phase.LAW || phase == Phase.PURGE;
    }

    /** 내려놓은 방어구를 아직 맡고 있는가 */
    boolean keepsVestments() {
        return bare > 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GESTURE.equals(key) && level().isClientSide) gestureStart = tickCount;
        if (TITAN.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isTitan() ? TITAN_SIZE : super.getDimensions(pose);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.85F;
    }

    /** 몸은 늘 바라보는 쪽을 향한다. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = yHeadRot = getYRot();
            }
        };
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        descend(position(), false);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    /** 무대의 가운데 위에서 내려오며 시작한다. */
    void descend(Vec3 center, boolean inChapel) {
        stage = center;
        this.inChapel = inChapel;
        if (level() instanceof ServerLevel world) Hostages.kneel(this, inChapel ? Chapel.of(world) : null);
        if (inChapel) {
            Vec3 above = home().add(0, 14, 0);
            moveTo(above.x, above.y, above.z, 180, 0);
            goal = above;
            hide(true);
            enter(Phase.VIGIL);
        } else open();
    }

    private void hide(boolean hidden) {
        flag(HIDDEN_BIT, hidden);
        bossBar.setVisible(!hidden);
    }

    /** 유물이 깨졌거나 신도가 베였다. 신이 내려온다. */
    void wake(Line line) {
        if (phase != Phase.VIGIL) return;
        hide(false);
        wakeLine = line;
        open();
    }

    private void open() {
        Vec3 stand = home();
        moveTo(stand.x, stand.y + 14, stand.z, 180, 0);
        yBodyRot = yHeadRot = 180;
        goal = stand;
        pull = 1.25;
        enter(Phase.OPENING);
        start(Gesture.JUDGING);
        play(Tune.OPEN);
    }

    // ---- 무대 ----

    public Vec3 stage() {
        return stage;
    }

    boolean inChapel() {
        return inChapel;
    }

    /** 해 창 앞. 예배당이 아니면 무대의 가운데다. */
    private Vec3 home() {
        return inChapel ? stage.add(0, 0, 2.5) : stage;
    }

    /** 무대 가운데에서 잰 자리. 바닥의 높이를 따른다. */
    public Vec3 on(double x, double z) {
        return ground(stage.add(x, 0, z));
    }

    /** 가까운 위아래의 바닥. 없으면 무대의 높이 */
    Vec3 ground(Vec3 place) {
        BlockPos column = BlockPos.containing(place.x, stage.y, place.z);
        for (int up : new int[]{0, 1, -1, 2, -2, 3, -3, -4}) {
            BlockPos under = column.above(up - 1);
            if (level().getBlockState(under).getCollisionShape(level(), under).isEmpty() || !level().getBlockState(under.above()).getCollisionShape(level(), under.above()).isEmpty()) continue;
            return new Vec3(place.x, under.getY() + level().getBlockState(under).getCollisionShape(level(), under).max(Direction.Axis.Y), place.z);
        }
        return new Vec3(place.x, stage.y, place.z);
    }

    /** 무대 가운데에서 x, z만큼 떨어진 곳에 up만큼 떠서 머문다. */
    void hover(double x, double up, double z, double pull) {
        goal = on(x, z).add(0, up, 0);
        this.pull = pull;
    }

    void hover(double x, double up, double z) {
        hover(x, up, z, GLIDE);
    }

    /** 목표 자리로 멈칫하지 않고 미끄러진다. */
    private void glide() {
        Vec3 force = goal.subtract(position()).scale(pull * pull).subtract(speed.scale(2 * pull));
        speed = speed.add(force.scale(0.05));
        Vec3 to = position().add(speed.scale(0.05));
        setPos(to.x, to.y, to.z);
        setDeltaMovement(Vec3.ZERO);
    }

    private void turnTo(@Nullable LivingEntity target) {
        if (target == null) return;
        Vec3 gap = target.position().subtract(position());
        if (gap.horizontalDistanceSqr() < 0.3) return;
        float want = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), off = Mth.wrapDegrees(want - getYRot());
        setYRot(getYRot() + Mth.clamp(off * 0.3F, -13, 13));
        yBodyRot = yHeadRot = getYRot();
        double down = getEyeY() - target.getEyeY();
        setXRot(getXRot() + (float) (Mth.clamp(Math.toDegrees(Math.atan2(down, gap.horizontalDistance())), -30, 40) - getXRot()) * 0.2F);
    }

    // ---- 매 틱 ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stage == Vec3.ZERO) stage = goal = position();
        // 예배당이 치워진 사이에 저장되어 있던 교주
        if (inChapel && tickCount % 20 == 0 && phase != Phase.ENDING && !Chapel.of((ServerLevel) level()).hosts(this)) {
            leave();
            return;
        }
        remember();
        bossBar.setProgress(Mth.clamp(getHealth() / (isLast() ? lastHealth() : getMaxHealth()), 0, 1));
        LivingEntity target = getTarget();
        if (phase != Phase.ENDING) turnTo(target);
        glide();
        judgements.addAll(fresh);
        fresh.clear();
        judgements.removeIf(judgement -> judgement.isOver(this));
        shoves.removeIf(this::shoveOn);
        if (tickCount % 20 == 0) bleed();
        if (tickCount % 20 == 7) checkVestments();
        if (tickCount % 20 == 3 && phase != Phase.VIGIL) for (LivingEntity foe : foes()) if (foe instanceof ServerPlayer) fighters.add(foe.getUUID());
        flock.tick();
        if (gesture() == Gesture.JUDGE && tickCount - gestureStart > 21) start(Gesture.JUDGING);
        switch (phase) {
            case OPENING -> open(tickCount - phaseStart);
            case LAW, PURGE -> fight(target);
            case LAST -> {
                useHeirs();
                fight(target);
            }
            case RISING -> rise(tickCount - phaseStart);
            case OFFER -> offer();
            default -> {
            }
        }
        if (tickCount % 90 == 0 && phase != Phase.ENDING && phase != Phase.VIGIL) playSound(ModSounds.DAWN_IDLE, 0.9F, isTitan() ? 0.8F : 1);
    }

    private void enter(Phase phase) {
        this.phase = phase;
        phaseStart = tickCount;
        bag.clear();
        next = null;
    }

    private void open(int age) {
        if (age == 1) {
            show(Kind.OPEN, home(), 0);
            playSound(ModSounds.DAWN_DESCEND, 3, 1);
        }
        if (wakeLine != Line.OPEN && age == 14) say(wakeLine);
        if (age == (wakeLine == Line.OPEN ? 48 : 116)) say(Line.OPEN);
        if (age >= 68 && age < 68 + 3 * Congregation.BOOTHS && (age - 68) % 3 == 0) flock.unlock((age - 68) / 3);
        if (age == 90) foes().forEach(foe -> tell(foe, "booths"));
        if (age == 100) keep(Gesture.IDLE);
        if (age < 168) return;
        enter(Phase.LAW);
        play(Tune.LAW);
        rest = 12;
    }

    private void fight(@Nullable LivingEntity target) {
        if (rite != null) {
            if (runRite()) return;
            finishRite();
        }
        if (phase == Phase.LAW && getHealth() <= floor + 0.01F) {
            enter(Phase.RISING);
            return;
        }
        if (phase == Phase.PURGE && prismsDone && genesisAt > 0 && getHealth() <= floor + 0.01F) {
            calmDown();
            enter(Phase.OFFER);
            return;
        }
        keep(speed.lengthSqr() > 1.2 ? Gesture.GLIDE : Gesture.IDLE);
        if (target == null || !target.isAlive() || target.position().distanceTo(stage) > GIVE_UP) {
            hover(home().x - stage.x, isLast() ? FLY : 0, home().z - stage.z);
            return;
        }
        if (isEnraged()) {
            rage(target);
            return;
        }
        if (tickCount % 20 == 0) wander(target);
        if (--rest > 0 || Drowsiness.isAsleep(target)) return;
        begin(next != null ? next : choose());
    }

    /** 쉬는 동안에는 상대를 마주 보며 천천히 옆으로 흐른다. */
    private void wander(LivingEntity target) {
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.1 ? new Vec3(0, 0, 1) : away.normalize();
        Vec3 want = target.position().add(away.yRot(tickCount / 100 % 2 == 0 ? 0.5F : -0.5F).scale(isTitan() ? 5.5 : 4)).subtract(stage).multiply(1, 0, 1);
        if (want.length() > STAGE - 7) want = want.normalize().scale(STAGE - 7);
        hover(want.x, isLast() ? FLY : 0, want.z, 1.6);
    }

    // ---- 스킬 고르기 ----

    /** 바로 앞에 쓴 스킬은 이어서 나오지 않는다. */
    private Skill choose() {
        if (phase == Phase.LAST) {
            List<Skill> order = saved() == 0 ? LAST_ORDER_ALONE : LAST_ORDER;
            return order.get(lastStep++ % order.size());
        }
        if (phase == Phase.PURGE && !prismsDone && getHealth() <= floor + 0.01F) return Skill.PRISMS;
        if (phase == Phase.PURGE && prismsDone && (genesisAt == 0 ? getHealth() <= floor + 0.01F : tickCount > genesisAt)) return Skill.GENESIS;
        if (phase == Phase.LAW && tickCount > totemAt && foes().stream().anyMatch(Burden::holdsTotem)) return Skill.TOTEM;
        if (bag.isEmpty()) {
            bag.addAll(phase == Phase.LAW ? List.of(Skill.HUBRIS, Skill.VOW, Skill.SOULS, Skill.SPEARS, Skill.GATHER) : List.of(Skill.GLASS, Skill.BLIND, Skill.MIRRORS, Skill.SPEARS, Skill.VOW));
            Shuffle.of(bag, random);
            if (bag.get(0) == last) Collections.swap(bag, 0, bag.size() - 1);
        }
        Skill skill = bag.remove(0);
        // 모일 신도가 없으면 창을 던진다.
        return skill == Skill.GATHER && flock.all().size() < 2 ? Skill.SPEARS : skill;
    }

    public boolean canUse(Skill skill) {
        return phase == Phase.LAW && skill.isLaw() || phase == Phase.PURGE && !skill.isLast() && (!skill.isLaw() || skill == Skill.SPEARS || skill == Skill.VOW) || phase == Phase.LAST && skill.isLast();
    }

    /** 다음 스킬을 정해 둔다. */
    public void useNext(Skill skill) {
        next = skill;
        rest = Math.min(rest, 2);
    }

    void begin(Skill skill) {
        last = now = skill;
        next = null;
        rite = skill.of(this);
        riteClock = 0;
        warded = isLast() && inherits(Follower.Kind.KNIGHT);
        if (skill == Skill.TOTEM) totemAt = tickCount + TOTEM_AGAIN;
        if (skill == Skill.BLOOD) bloodAt = tickCount + BLOOD_AGAIN;
        if (skill == Skill.GENESIS) genesisAt = tickCount + GENESIS_AGAIN;
        if (skill == Skill.PRISMS) prismsDone = true;
        setFloor();
        rite.tick(0);
    }

    /** 한 틱만큼 나아간다. 종지기의 힘을 삼켰으면 네 틱에 한 번 더 나아간다. 끝났으면 false */
    private boolean runRite() {
        for (int i = pace() > 1 && tickCount % 4 == 0 ? 2 : 1; i > 0; i--) {
            riteClock++;
            if (rite == null || rite.isOver(riteClock)) return false;
            rite.tick(riteClock);
        }
        return true;
    }

    private void finishRite() {
        if (rite == null) return;
        rite.end();
        // 오만의 무게가 끝난 뒤의 두 패턴 동안은 맡아 둔다.
        if (now != Skill.HUBRIS && bare > 0 && --bare == 0) returnVestments();
        rite = null;
        now = null;
        openEyes(false);
        rest = isLast() ? REST - 6 : REST;
        setFloor();
    }

    /** 스킬이 끝까지 가지 못하고 끊겼다. */
    private void breakRite() {
        if (rite == null) return;
        show(Kind.STOP, position(), 0);
        finishRite();
    }

    // ---- 가면을 벗는다 ----

    private void rise(int age) {
        hover(home().x - stage.x, age < 88 ? 0 : age < 200 ? 1.4 : 0, home().z - stage.z, 2);
        if (age == 1) {
            show(Kind.RISE, home(), 0);
            play(Tune.UNMASK);
            keep(Gesture.FALLEN);
            flock.pray(300);
        }
        if (age == 48) {
            start(Gesture.UNMASK);
            playSound(ModSounds.DAWN_MASK_CRACK, 3, 1);
        }
        if (age == 90) playSound(ModSounds.DAWN_UNMASK, 4, 1);
        if (age == 144) {
            entityData.set(TITAN, true);
            start(Gesture.COCOON);
            bossBar.setName(getDisplayName());
            bossBar.setColor(BossEvent.BossBarColor.WHITE);
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(PURGE_HEALTH);
        }
        if (age == 168) {
            start(Gesture.GENESIS);
            say(Line.TITAN);
            playSound(ModSounds.DAWN_TITAN, 4, 1);
        }
        if (age >= 168) heal(getMaxHealth() / 60);
        if (age == 208) keep(Gesture.IDLE);
        if (age < 250) return;
        enter(Phase.PURGE);
        setHealth(getMaxHealth());
        setFloor();
        play(Tune.PURGE);
        rest = 14;
    }

    // ---- 마지막 제물과 최종 단계 ----

    private void offer() {
        if (rite == null) {
            rite = new LastRites.Offer(this);
            riteClock = -1;
        }
        if (runRite()) return;
        rite.end();
        rite = null;
        enter(Phase.LAST);
        lastStep = 0;
        rest = 16;
        setFloor();
    }

    /** 날개를 펴며 붉은 여명이 된다. 많이 구했으면 하얀 여명이다. */
    void dawn() {
        flag(LAST_BIT, true);
        refreshState();
        bossBar.setName(getDisplayName());
        bossBar.setColor(saved() < 3 ? BossEvent.BossBarColor.RED : saved() < 6 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
        play(Tune.PURGE);
    }

    /** 시험용. 가면을 벗고 마지막 제물부터 한다. */
    public void skipToLast() {
        breakRite();
        calmDown();
        hide(false);
        flag(LAST_BIT, false);
        entityData.set(TITAN, true);
        bossBar.setName(getDisplayName());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(PURGE_HEALTH);
        prismsDone = true;
        genesisAt = tickCount + GENESIS_AGAIN;
        enter(Phase.OFFER);
        floor = 0;
        super.setHealth(lastHealth());
        setFloor();
        goal = home();
        play(Tune.PURGE);
    }

    private float lastHealth() {
        return getMaxHealth() * LAST_AT;
    }

    private void useHeirs() {
        if (inherits(Follower.Kind.CANDLE) && tickCount % 20 == 0 && getHealth() < lastHealth()) heal(Math.min(CANDLE_HEAL, lastHealth() - getHealth()));
        if (inherits(Follower.Kind.CHOIR) && tickCount % CHOIR_EVERY == 0) {
            setAbsorptionAmount(CHOIR_SHIELD);
            playSound(ModSounds.DAWN_CHOIR, 2, 0.8F);
        }
        if (inherits(Follower.Kind.CONFESSOR) && tickCount % CONFESS_EVERY == 0) {
            for (LivingEntity foe : foes()) {
                foe.getActiveEffects().stream().filter(effect -> effect.getEffect().isBeneficial()).findFirst().ifPresent(good -> {
                    foe.removeEffect(good.getEffect());
                    send(new Vision(Kind.BUFF, getId(), getId(), position(), 3, List.of(new Vec3(foe.getId(), 0, 0))));
                });
            }
        }
        // 신도가 사라진 자리마다 돌아가며 빛기둥이 솟는다.
        if (tickCount % GEYSER_EVERY != 0 || rite != null && !rite.letsGeysers()) return;
        List<Vec3> spots = new ArrayList<>();
        for (Follower.Kind kind : Follower.Kind.values()) if (inherits(kind)) spots.add(LastRites.Offer.spot(this, kind));
        if (!spots.isEmpty()) judge(new Judgement.Spot(this, spots.get(tickCount / GEYSER_EVERY % spots.size()), GEYSER * breadth(), GEYSER_SHARE));
    }

    /** 스킬과 따로 흘러가는 벌을 더한다. 다음 틱부터 흐른다. */
    void judge(Judgement judgement) {
        fresh.add(judgement);
    }

    // ---- 광폭 ----

    /** 거울 밖으로 나갔다. 다음 거울에서 파란 빛을 받아칠 때까지 다치지 않고 쫓아온다. */
    void enrage(LivingEntity who) {
        if (!isEnraged()) rageMirrors = 0;
        flag(RAGE_BIT, true);
        strayed = who;
        rageAt = tickCount + RAGE_TICKS;
        show(Kind.RAGE, position(), 0);
        playSound(ModSounds.DAWN_TITAN, 4, 0.8F);
        foes().forEach(foe -> tell(foe, "rage"));
    }

    void calmDown() {
        flag(RAGE_BIT, false);
        strayed = null;
    }

    /** 다시 세운 거울에서도 받아치지 못했다. */
    void stayEnraged() {
        if (++rageMirrors >= RAGE_MIRRORS) calmDown();
        else rageAt = tickCount + RAGE_TICKS;
    }

    private void rage(LivingEntity target) {
        LivingEntity prey = strayed != null && strayed.isAlive() && foes().contains(strayed) ? strayed : target;
        hover(0, isLast() ? FLY : 3.4, 2);
        if (tickCount % RAGE_EVERY == 0) judge(new Judgement.Spot(this, ground(prey.position()), RAGE_RADIUS * breadth(), RAGE_SHARE));
        if (tickCount >= rageAt) begin(isLast() ? Skill.LAST_MIRRORS : Skill.MIRRORS);
    }

    // ---- 밀쳐내기 ----

    /** 날개로 blocks만큼 밀어낸다. 무대 밖으로는 떨어뜨리지 않는다. */
    void shove(LivingEntity foe, Vec3 way, double blocks) {
        Vec3 flat = way.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, -1);
        flat = flat.normalize();
        Vec3 from = foe.position().subtract(stage).multiply(1, 0, 1);
        while (blocks > 0.5 && from.add(flat.scale(blocks)).length() > STAGE - 1.5) blocks -= 0.5;
        if (blocks <= 0.5) return;
        shoves.removeIf(shove -> shove.foe == foe);
        shoves.add(new Shove(foe, flat.scale(blocks / SHOVE_TICKS), tickCount + SHOVE_TICKS));
    }

    private boolean shoveOn(Shove shove) {
        if (tickCount >= shove.until || !shove.foe.isAlive()) return true;
        shove.foe.setDeltaMovement(shove.step.x, Math.min(0.1, shove.foe.getDeltaMovement().y), shove.step.z);
        shove.foe.hurtMarked = true;
        return false;
    }

    // ---- 출혈 ----

    /** 프리즘을 돌린 손이 베인다. 많이 구할수록 덜 쌓인다. */
    void prismTurned(LivingEntity by) {
        int most = Mercy.BLEEDING[saved()];
        if (most == 0 || !isFoe(by)) return;
        Wound old = wounds.get(by);
        int stacks = Math.min(most, old == null || tickCount >= old.until ? 1 : old.stacks + 1);
        wounds.put(by, new Wound(stacks, tickCount + BLEED_TICKS));
        send(new Vision(Kind.BLEED, getId(), by.getId(), by.position(), stacks, List.of()));
    }

    /** 출혈만으로는 쓰러지지 않는다. */
    private void bleed() {
        wounds.entrySet().removeIf(entry -> tickCount >= entry.getValue().until || !entry.getKey().isAlive());
        wounds.forEach((foe, wound) -> drain(foe, foe.getMaxHealth() * BLEED_SHARE * wound.stacks));
    }

    /** 조금씩 새는 생명. 마지막 한 칸은 남긴다. */
    void drain(LivingEntity foe, float amount) {
        if (foe instanceof Player player && (player.isCreative() || player.isSpectator()) || foe.getHealth() <= 1) return;
        foe.setHealth(Math.max(1, foe.getHealth() - amount));
        level().broadcastEntityEvent(foe, (byte) 2);
    }

    // ---- 내려놓은 방어구 ----

    /** 오만의 무게가 방어구를 맡았다. */
    void keepVestments() {
        bare = BARE_RITES;
    }

    /** 이 보스가 사라지지 않았어도 멀리 간 사람은 Vestments가 스스로 돌려준다. */
    private void checkVestments() {
        if (bare > 0 && phase != Phase.LAW) {
            bare = 0;
            returnVestments();
        }
    }

    private void returnVestments() {
        if (level().isClientSide) return;
        for (Player player : level().players()) {
            if (player instanceof ServerPlayer one && one.distanceToSqr(this) < 80 * 80 && Vestments.giveBack(one)) tell(one, "vestments");
        }
    }

    static void tell(LivingEntity foe, String key) {
        if (foe instanceof Player player) player.displayClientMessage(Component.translatable("message.levelzombies.dawn." + key), true);
    }

    // ---- 체력 ----

    private void setFloor() {
        floor = switch (phase) {
            case VIGIL, OPENING, LAW, RISING -> 1;
            case PURGE -> !prismsDone ? getMaxHealth() * PRISMS_AT : genesisAt == 0 ? getMaxHealth() * GENESIS_AT : lastHealth();
            case OFFER -> lastHealth();
            case LAST, ENDING -> 0;
        };
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(Math.max(health, floor));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || phase == Phase.ENDING) return false;
        if (Harm.isAbsolute(source)) {
            floor = 0;
            return super.hurt(source, amount);
        }
        if (phase == Phase.VIGIL || phase == Phase.OPENING || phase == Phase.RISING || phase == Phase.OFFER) return false;
        boolean flies = isLast() && isAirborne();
        if (!flies && rite != null && rite.guards(source)) return false;
        if (source.getDirectEntity() instanceof Projectile arrow && source.getEntity() instanceof LivingEntity shooter && isFoe(shooter)
                && (flies || shooter.position().subtract(position()).horizontalDistance() >= ECHO_RANGE)) {
            arrow.discard();
            judgements.add(new Judgement.Echo(this, shooter, amount, flies ? 5 : 3));
            return false;
        }
        if (isEnraged() || flies && rite != null && rite.guards(source)) return false;
        if (warded && source.getSourcePosition() != null) {
            warded = false;
            playSound(ModSounds.DAWN_KNIGHT, 3, 0.9F);
            show(Kind.CUT, source.getSourcePosition(), 0);
            return false;
        }
        if (isLast()) amount *= LAST_HURT;
        Follower knight = flock.guarding(source.getSourcePosition());
        if (knight != null) {
            amount *= GUARDED;
            knight.act();
            ModSounds.playRarely(knight, ModSounds.DAWN_KNIGHT, 12, 1.2F, 1);
        }
        boolean hurt = super.hurt(source, rite == null ? amount : amount * rite.weakness());
        if (hurt && rite != null) rite.struck(source);
        if (hurt && source.getSourcePosition() != null) show(Kind.CUT, source.getSourcePosition(), 0);
        return hurt;
    }

    /** 자기 빛에 다친다. 보호막이 깨지거나 광선을 되받아쳤을 때다. */
    void burnSelf(float share) {
        setHealth(Math.max(1, getHealth() - (isLast() ? lastHealth() : getMaxHealth()) * share));
        hurtTime = hurtDuration = 10;
        level().broadcastEntityEvent(this, (byte) 2);
        playSound(ModSounds.DAWN_HURT, 3, 0.8F);
    }

    // ---- 상대 ----

    boolean isFoe(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof Enemy) && (Sides.isFoe(entity) || entity == getTarget());
    }

    /** 무대 위의 모든 상대 */
    List<LivingEntity> foes() {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(stage, stage).inflate(STAGE + 10, 16, STAGE + 10), this::isFoe);
    }

    /** 그 자리에서 옆으로 range 안, 위아래로 3블록 안에 있는 상대 */
    List<LivingEntity> foesAt(Vec3 place, double range) {
        List<LivingEntity> found = foes();
        found.removeIf(foe -> foe.position().subtract(place).horizontalDistance() > range + foe.getBbWidth() / 2 || Math.abs(foe.getY() - place.y) > 3);
        return found;
    }

    /** 아무나 하나. 아무도 없으면 null */
    @Nullable
    LivingEntity anyFoe() {
        List<LivingEntity> foes = foes();
        return foes.isEmpty() ? null : foes.contains(getTarget()) && random.nextInt(foes.size() + 1) == 0 ? getTarget() : foes.get(random.nextInt(foes.size()));
    }

    /** 플레이어의 빠르기는 서버가 모르므로 자리의 변화로 잰다. */
    private void remember() {
        List<LivingEntity> foes = foes();
        places.keySet().retainAll(foes);
        speeds.keySet().retainAll(foes);
        for (LivingEntity foe : foes) {
            Vec3 before = places.put(foe, foe.position()), moved = before == null ? Vec3.ZERO : foe.position().subtract(before);
            speeds.merge(foe, moved, (old, fresh) -> old.scale(0.6).add(fresh.scale(0.4)));
        }
    }

    /** ticks 뒤에 있을 자리. 곧장 달린다고 치고 바닥에 놓는다. */
    Vec3 ahead(LivingEntity foe, double ticks) {
        Vec3 move = speeds.getOrDefault(foe, Vec3.ZERO).multiply(1, 0, 1);
        if (move.length() > 0.45) move = move.normalize().scale(0.45);
        return foe.position().add(move.scale(ticks));
    }

    /** 신의 빛은 모두 여기를 지난다. 죄가 쌓일수록 뜨겁다. from이 null이면 하늘에서 떨어져 막을 수 없다. */
    boolean strike(LivingEntity victim, float amount, @Nullable Vec3 from) {
        victim.invulnerableTime = 0;
        return victim.hurt(new Light(this, from, false), amount * (1 + SIN_DAMAGE * sin(victim)) * (isEmpowered() ? EMPOWERED_DAMAGE : 1));
    }

    /** 방패로 그쪽을 막고 있는가 */
    static boolean blocks(LivingEntity foe, Vec3 from) {
        Vec3 way = from.subtract(foe.position()).multiply(1, 0, 1).normalize();
        return foe.isBlocking() && foe.getLookAngle().multiply(1, 0, 1).normalize().dot(way) > 0.2;
    }

    /** 가장 큰 체력의 몫만큼 다친다. 갑옷도 마법도 막지 못한다. from을 방패로 막고 있으면 다치지 않는다. */
    boolean scorch(LivingEntity victim, float share, @Nullable Vec3 from) {
        if (from != null && blocks(victim, from)) {
            victim.level().broadcastEntityEvent(victim, (byte) 29);
            return false;
        }
        victim.invulnerableTime = 0;
        return victim.hurt(new Light(this, from, true), victim.getMaxHealth() * share * (1 + SIN_DAMAGE * sin(victim)) * (isEmpowered() ? EMPOWERED_DAMAGE : 1));
    }

    /** 상인의 기도가 끝까지 닿았다. 잠깐 동안 신의 빛이 더 뜨거워진다. */
    public void empower() {
        empoweredUntil = tickCount + EMPOWERED_TICKS;
        show(Kind.EMPOWERED, position(), 0);
        playSound(ModSounds.DAWN_CHOIR, 4, 0.7F);
    }

    public boolean isEmpowered() {
        return tickCount < empoweredUntil;
    }

    // ---- 죄악 ----

    public int sin(LivingEntity who) {
        return sins.getOrDefault(who, 0);
    }

    /** 신도를 벤 자에게 낙인이 찍히고 심판의 빛이 내린다. */
    void sinned(LivingEntity who, int count) {
        int sin = Math.min(MOST_SIN, sin(who) + count);
        sins.put(who, sin);
        send(new Vision(Kind.SIN, getId(), who.getId(), who.position(), sin, List.of()));
        ModSounds.playAt(level(), who.position(), ModSounds.DAWN_BRAND, 1.5F, 1 - 0.04F * sin);
        if (phase != Phase.VIGIL) say(Line.BLOOD);
        judge(new Judgement.Pillar(this, who, sin));
        if (phase == Phase.LAW && tickCount > bloodAt) useNext(Skill.BLOOD);
    }

    // ---- 신도 ----

    boolean praying() {
        return phase == Phase.OFFER || flock.isPraying();
    }

    /** 잡힌 상인의 곁을 지키는 신도. 없으면 null */
    @Nullable
    public Follower guardOf(Hostage hostage) {
        return phase == Phase.VIGIL ? null : flock.guardOf(hostage);
    }

    /** 이 신도가 지키는 상인. 없으면 null */
    @Nullable
    Hostage wardOf(Follower follower) {
        return flock.wardOf(follower.kind());
    }

    Vec3 postOf(Follower.Kind kind) {
        return phase == Phase.OFFER ? LastRites.Offer.spot(this, kind) : flock.post(kind);
    }

    void pray(int ticks) {
        flock.pray(ticks);
    }

    void followerPushed(Follower follower, LivingEntity by) {
        flock.freeWard(follower, by);
    }

    void followerKilled(Follower follower, @Nullable LivingEntity killer) {
        flock.killed(follower, killer);
        if (killer != null && phase == Phase.VIGIL && isFoe(killer)) wake(Line.SLAY);
    }

    boolean shelter(Follower follower, Vec3 way, @Nullable LivingEntity by) {
        return flock.shelter(follower, way, by);
    }

    /** 원 안에서 무기를 바닥에 꽂는다. 천지개벽이 아니면 false */
    boolean plant(LivingEntity foe) {
        return rite instanceof PurgeRites.Genesis genesis && genesis.plant(foe);
    }

    // ---- 알리기 ----

    void send(Vision vision) {
        Network.vision(this, vision);
    }

    void show(Kind kind, Vec3 origin, float number) {
        send(Vision.at(kind, getId(), origin, number));
    }

    void show(Kind kind, LivingEntity subject) {
        send(new Vision(kind, getId(), subject.getId(), subject.position(), 0, List.of()));
    }

    void say(Line line) {
        show(Kind.SAY, position(), line.ordinal());
    }

    // ---- 결말 ----

    /** 쓰러지지 않고 빛이 되어 하늘로 돌아간다. */
    @Override
    public void die(DamageSource source) {
        if (level().isClientSide || phase == Phase.ENDING) return;
        breakRite();
        judgements.clear();
        shoves.clear();
        wounds.clear();
        returnVestments();
        super.die(source);
        enter(Phase.ENDING);
        play(Tune.END);
        bossBar.setProgress(0);
        flock.leave();
        Hostages.release(this);
        say(Line.END);
        show(Kind.END, position(), 0);
        start(Gesture.TIRED);
        playSound(ModSounds.DAWN_ASCEND, 4, 1);
        speed = Vec3.ZERO;
    }

    @Override
    protected void tickDeath() {
        if (level().isClientSide) return;
        int age = tickCount - phaseStart;
        if (age == 60) start(Gesture.BLESSING);
        double k = Mth.clamp((age - 50) / 150.0, 0, 1);
        setPos(getX(), getY() + 0.28 * k, getZ());
        if (age < ENDING_TICKS) return;
        Vec3 place = ground(new Vec3(getX(), stage.y, getZ()));
        ItemEntity shard = new ItemEntity(level(), place.x, place.y + 1.2, place.z, new ItemStack(DawnItems.SHARD.get()));
        shard.setUnlimitedLifetime();
        shard.setNoGravity(true);
        shard.setDeltaMovement(Vec3.ZERO);
        level().addFreshEntity(shard);
        Spoils.drop((ServerLevel) level(), place, saved(), fighters);
        ScrollDrops.dawn(level(), place, saved());
        Deeds.awardNear((ServerLevel) level(), place, "dawn_priest");
        ModSounds.playAt(level(), place, ModSounds.DAWN_SHARD, 2, 1);
        if (inChapel) Chapel.of((ServerLevel) level()).finish();
        remove(RemovalReason.KILLED);
    }

    /** 모두 쓰러졌거나 떠났다. */
    void leave() {
        breakRite();
        flock.leave();
        play(Tune.NONE);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            for (LivingEntity who : sins.keySet()) if (who instanceof ServerPlayer player) Network.vision(player, new Vision(Kind.SIN, -1, player.getId(), player.position(), 0, List.of()));
            sins.clear();
            if (rite != null) rite.end();
            rite = null;
            returnVestments();
            flock.leave();
            if (reason == RemovalReason.DISCARDED) Hostages.clear(this);
        }
        super.remove(reason);
    }

    // ---- 보스 ----

    @Override
    protected Component getTypeName() {
        if (isLast()) return Component.translatable("entity.levelzombies.dawn_priest.dawn_" + saved());
        return isTitan() ? Component.translatable("entity.levelzombies.dawn_priest.titan") : super.getTypeName();
    }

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
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isHidden() && super.isPickable();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isHidden() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** 날개와 해 고리가 몸보다 크다. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(isTitan() ? 5 : 3);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Phase", phase.name());
        tag.putBoolean("InChapel", inChapel);
        tag.putInt("LastStep", lastStep);
        flock.save(tag);
        tag.putBoolean("PrismsDone", prismsDone);
        tag.putBoolean("GenesisDone", genesisAt > 0);
        tag.putDouble("StageX", stage.x);
        tag.putDouble("StageY", stage.y);
        tag.putDouble("StageZ", stage.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // 저장해 둔 체력이 막히지 않게 바닥은 나중에 다시 정한다.
        floor = 0;
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            // 넘어가던 중에 저장했으면 그 장면부터 다시 한다.
            enter(Phase.valueOf(tag.getString("Phase")));
            inChapel = tag.getBoolean("InChapel");
            prismsDone = tag.getBoolean("PrismsDone");
            genesisAt = tag.getBoolean("GenesisDone") ? GENESIS_AGAIN / 2 : 0;
            stage = new Vec3(tag.getDouble("StageX"), tag.getDouble("StageY"), tag.getDouble("StageZ"));
            goal = position();
            flock.load(tag);
            lastStep = tag.getInt("LastStep");
            entityData.set(TITAN, phase == Phase.PURGE || phase == Phase.OFFER || phase == Phase.LAST);
            flag(LAST_BIT, phase == Phase.LAST);
            refreshState();
            hide(phase == Phase.VIGIL);
            play(phase == Phase.PURGE || phase == Phase.OFFER || phase == Phase.LAST ? Tune.PURGE : phase == Phase.LAW ? Tune.LAW : Tune.NONE);
        }
        setFloor();
        if (phase == Phase.LAST && getHealth() > lastHealth()) setHealth(lastHealth());
        bossBar.setName(getDisplayName());
    }

    // ---- 소리 ----

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DAWN_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }
}
