package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.ability.Sides;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostages;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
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
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 보스 꽃의 여신 클로리스. 이 클래스는 이지이고 하드는 {@link HardChloris}다. 걸어간 자리에 씨앗을 떨어뜨리고, 멀리서 쏘면 꽃봉오리로 막고, 붙으면 덩굴로 휩쓴다.
 * 꽃 숲에서는 체력이 절반 아래로 내려가면 날아올라 도는 꽃, 꽃길 돌진, 하늘 꽃을 쓴다.
 */
public class Chloris extends Monster {
    /** 지금 하고 있는 동작. ticks가 지나면 저절로 끝난다. 0이면 다른 일이 생길 때까지 이어진다. */
    public enum Action {
        NONE(0, ""),
        /** 큰 꽃인 척한다. */
        DISGUISE(0, "disguise"),
        BLOOM(68, "bloom"),
        HIDE(68, "hide"),
        RAISE(88, "raise"),
        THROW(36, "throw"),
        /** 꽃가루 주머니를 던진다. */
        POWDER(36, "throw"),
        /** 꽃잎 다섯 장이 몸을 감싼다. */
        GUARD(100, "guard"),
        /** 못 뜯은 꽃봉오리가 확 피면서 밀쳐 낸다. */
        BURST(30, "guard"),
        /** 꽃잎이 다 뜯겨 비틀거린다. */
        STAGGER(74, "guard_break"),
        WHIP(43, "lash"),
        /** 꽃잎 베기. 큰 꽃잎을 좌우로 휘두르고 크게 돈다. */
        CUT(66, "cut"),
        /** 뿌리 내려찍기. 갈라진 땅에서 꽃이 솟는다. */
        SLAM(60, "slam"),
        /** 날개를 펴고 떠오른다. */
        TAKEOFF(60, ""),
        /** 도는 꽃을 모두 잃고 내려앉아 쉰다. */
        TIRED(100, "guard_break"),
        /** 높은 곳의 상대를 쫓아 떠오른다. */
        SOAR(36, ""),
        /** 떠서 꽃잎 다섯 장을 부채로 펼쳐 날린다. */
        VOLLEY(36, ""),
        /** 줄기가 꺾이거나 공중에서 많이 맞아 떨어진다. */
        DIZZY(40, "guard_break"),
        /** 씨앗을 던지고, 거기서 자란 줄기의 꽃에서 나온다. */
        WARP(ChlorisCue.LOWERED, "throw"),
        /** 꽃길 돌진 */
        DASH(48, ""),
        /** 하늘 꽃을 피운다. */
        SKY(200, ""),
        /** 하드: 체력이 다한 몸이 꽃으로 오그라들었다가 검게 시든 채 다시 피어난다. */
        RISE(128, ""),
        /** 시든 클로리스: 식물과 뿌리로 이어져 생명력을 빨아들인다. */
        DRAIN(ChlorisCue.LEECH_AT + 160, "drain"),
        /** 시든 클로리스: 낮게 떠서 상대의 둘레를 돌며 가시를 떨어뜨린다. */
        CIRCLE(ChlorisCue.CIRCLE_TO + 18, ""),
        /** 시든 클로리스: 세 번에서 다섯 번 이어서 달려들고 지쳐 앉는다. */
        CHARGE(3 * ChlorisCue.CHARGE_LEG + 1, ""),
        /** 시든 클로리스: 상대의 발밑에 뿌리 감옥을 세운다. */
        CAGE(52, "slam"),
        /** 시든 클로리스: 검은 하늘 꽃을 피운다. */
        GLOOM(ChlorisCue.GLOOM_AT + ChlorisBriar.RAIN_TO, "raise"),
        /** 시든 클로리스: 돌면서 세 가지 가루를 사방으로 퍼뜨린다. */
        GUST(ChlorisCue.GUST_AT + ChlorisCue.GUST_TICKS + 14, ""),
        /** 시든 클로리스: 불꽃을 튀기며 달려들어 길을 태운다. */
        BURN(48, ""),
        /** 시든 클로리스: 환각과 함께 차례로 달려든다. */
        DANCE(ChlorisCue.CHARGE_AIM + 2 * ChlorisCue.DANCE_GAP + 14, ""),
        /** 하드: 재로 무너진 자리의 새싹에서 바싹 마른 채 다시 피어난다. */
        REBIRTH(120, ""),
        /** 각성: 등 뒤의 마른 가시를 하나씩 날린다. */
        QUILLS(88, "raise"),
        /** 각성: 마른 꽃비 */
        DROUGHT(92, "raise"),
        /** 각성: 마른 덩굴 채찍으로 땅을 휩쓴다. */
        SCOURGE(43, "lash"),
        /** 각성: 마른 잎 나비 떼를 흩어 보낸다. */
        FLOCK(36, "throw"),
        /** 각성: 빠르게 옮겨 다니며 불씨를 던진다. */
        EMBERS(0, ""),
        /** 각성: 거대한 잎이 둘레를 감싸 닫힌다. 그 안에서 꽃잎 보호막을 두르고 있다. */
        WRAP(0, "guard"),
        /** 보호막을 두른 꽃잎이 다시 열린다. */
        UNFOLD(30, "guard"),
        /** 각성: 시든 꽃을 모두 터뜨리는 시든 만개 */
        FULL_BLOOM(0, "raise"),
        /** 감싸는 잎이나 시든 만개가 깨져 기절한다. */
        DAZED(80, "guard_break"),
        /** 각성: 나비로 흩어져 옮겨 간다. 다시 나타난 뒤 1초는 빈틈이다. */
        SHIFT(ChlorisCue.SHIFT_BACK + ChlorisCue.SHIFT_OPEN, ""),
        /** 각성: 나비 악몽. 꿈이 깨지거나 다 꿀 때까지 */
        NIGHTMARE(0, ""),
        /** 꿈이 깨져 쓰러진다. */
        FALLEN(60, "guard_break"),
        /** 고개를 숙이고 떨다가 “살인자!!!”를 외치며 광폭화한다. */
        MURDER(88, ""),
        /** 광폭화: 노려보다가 땅으로 내리꽂고, 거기서 다음 스킬을 쓴다. */
        DIVE(0, "");

        public final int ticks;
        public final String clip;

        Action(int ticks, String clip) {
            this.ticks = ticks;
            this.clip = clip;
        }

        private boolean turnsToTarget() {
            return switch (this) {
                // 꽃봉오리는 뜯던 꽃잎이 돌아가지 않게, 비틀거릴 때는 틈을 주려고 돌지 않는다.
                case DISGUISE, HIDE, GUARD, STAGGER, TIRED, DIZZY, DASH, CHARGE, BURN, DANCE, GUST, REBIRTH, EMBERS, WRAP, UNFOLD, DAZED, SHIFT, NIGHTMARE, FALLEN, MURDER, DIVE -> false;
                default -> true;
            };
        }
    }

    /** 화난 정도. 단계가 오를수록 뜯을 꽃잎과 그 시간, 하늘 꽃의 범위, 돌진의 횟수와 길이가 커진다. */
    public enum Temper {
        CALM(5, 3, 7, 6, 15, ChlorisCue.LEAF_CLOSE, ChlorisCue.LEAF_CLOSE_ALONE),
        ANGRY(6, 4, 8.75, 7, 18, 220, 320),
        RAGING(8, 5, 10.5, 8, 21, 280, 420);

        public final int petals;
        public final int charges;
        final double skyRange;
        final double rushLeast;
        final double rushMost;
        /** 감싸는 잎이 닫히기까지의 틱. 여럿일 때와 혼자일 때 */
        final int leafClose;
        final int leafCloseAlone;

        Temper(int petals, int charges, double skyRange, double rushLeast, double rushMost, int leafClose, int leafCloseAlone) {
            this.petals = petals;
            this.charges = charges;
            this.skyRange = skyRange;
            this.rushLeast = rushLeast;
            this.rushMost = rushMost;
            this.leafClose = leafClose;
            this.leafCloseAlone = leafCloseAlone;
        }
    }

    /** 식물이 죽거나 화가 바뀔 때 머리 위에 뜨는 말 */
    public enum Line {
        CHILD, STOP, HEAR, MURDERER, RETURNED;

        public static final int TICKS = 56;

        public String key() {
            return "levelzombies.chloris.say." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** 깨어난 땅에 따라 세기와 보상이 달라진다. */
    public enum Soil {
        /** 꽃 숲. 강하고, 날아오르고, 두 배로 준다. */
        LUSH(1.3F, 1, 2),
        PLAIN(1, 1, 1),
        /** 추운 곳과 사막. 꽃잎이 시들어 약하고 절반만 준다. */
        BARREN(0.7F, 0.7F, 0.5F);

        private final float health;
        private final float power;
        public final float reward;

        Soil(float health, float power, float reward) {
            this.health = health;
            this.power = power;
            this.reward = reward;
        }

        static Soil at(Level level, BlockPos pos) {
            Holder<Biome> biome = level.getBiome(pos);
            if (biome.is(Biomes.FLOWER_FOREST)) return LUSH;
            return biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS) || biome.value().coldEnoughToSnow(pos) ? BARREN : PLAIN;
        }
    }

    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);
    /** 뜯긴 꽃잎. 한 장이 비트 하나다. */
    private static final EntityDataAccessor<Integer> TORN = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> SOIL = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.BOOLEAN);
    /** 둘레를 도는 꽃. 한 송이가 비트 하나다. */
    private static final EntityDataAccessor<Integer> FLOWERS = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> TEMPER = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);
    /** 지금 두른 꽃잎의 수. 두르는 동안에는 화난 정도가 바뀌어도 그대로다. */
    private static final EntityDataAccessor<Integer> GUARDING = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);
    /** 마지막으로 한 말. 같은 말을 이어서 해도 알 수 있게 말한 횟수를 함께 담는다. */
    private static final EntityDataAccessor<Integer> SAID = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.INT);
    /** 마지막으로 죽은 식물이 있던 쪽 (도) */
    private static final EntityDataAccessor<Float> MOURNED = SynchedEntityData.defineId(Chloris.class, EntityDataSerializers.FLOAT);

    /** 가장 많이 두르는 꽃잎의 수와, 꽃잎 한 장마다 웅크리고 있는 틱 */
    public static final int MAX_PETALS = 8;
    public static final int PETAL_TICKS = 20;
    public static final int MAX_SEEDS = 12;
    private static final float PETAL_HEALTH = 8;

    /** 몸이 고개를 따라 한 틱에 도는 각도 */
    private static final float BODY_TURN = 24;
    private static final double WAKE_RANGE = 5;
    private static final int SLEEP_AFTER = 600;
    private static final float SLEEP_HEAL = 0.1F;
    private static final int DROP_TICKS = 40;
    private static final double SEED_RANGE = 32;
    private static final double RAISE_RANGE = 12;
    private static final int RAISE_AT = 20;
    private static final int RAISE_COOLDOWN = 500;
    private static final int RAISE_SEEDS = 3;
    private static final int GUARD_COOLDOWN = 400;
    private static final double BURST_RANGE = 5;
    private static final float BURST_DAMAGE = 4;
    private static final int THROW_AT = 16;
    private static final int THROW_COOLDOWN = 200;
    private static final int POWDER_COOLDOWN = 320;
    private static final double POWDER_RANGE = 16;
    static final double WHIP_RANGE = 4.6;
    /** 채찍이 휩쓰는 부채꼴의 절반 각도 */
    private static final double WHIP_COS = Math.cos(Math.toRadians(75));
    static final int WHIP_AT = 18;
    private static final int WHIP_COOLDOWN = 50;
    /** 몸을 돌려 겨누기를 멈추는 때 */
    private static final int WHIP_FIXED = WHIP_AT - 6;
    private static final int SLAM_FIXED = ChlorisCue.SLAM_AT - 4;
    private static final double CUT_RANGE = 3.4;
    private static final float[] CUT_DAMAGE = {4, 4, 5};
    /** 처음 두 번이 휩쓰는 부채꼴의 절반 각도 */
    private static final double CUT_COS = Math.cos(Math.toRadians(100));
    private static final int CUT_COOLDOWN = 140;
    private static final int SLAM_COOLDOWN = 180;
    private static final double SLAM_LENGTH = 8;
    private static final int SLAM_FLOWERS = 6;
    private static final double SLAM_FROM = 1.8;
    private static final double SLAM_WIDTH = 1.1;
    private static final float SLAM_DAMAGE = 6;
    private static final double SLAM_WAKE = 1.5;

    /** 멀리 달아나거나 높은 곳에 있는 상대를 쫓기 시작하는 때 */
    private static final int CHASE_AFTER = 60;
    /** 놓친 상대를 기억하는 시간과 거리 */
    private static final int REMEMBER_TICKS = 400;
    private static final double REMEMBER_RANGE = 96;
    private static final double WARP_FAR = 20;
    private static final int WARP_COOLDOWN = 240;
    private static final int WARP_RETRY = 20;
    private static final float WARP_DAMAGE = 4;
    private static final double HIGH = 4;
    private static final double LOW = 2;
    private static final int LAND_AFTER = 20;
    private static final int SOAR_LIFT_AT = 18;
    private static final double SOAR_AWAY = 7;
    private static final float SOAR_FALL_DAMAGE = 25;
    private static final int VOLLEY_COOLDOWN = 36;
    private static final int VOLLEY_AIM = 18;
    private static final int VOLLEY_GAP = 2;
    private static final double VOLLEY_RANGE = 28;

    /** 주민을 부르는 꽃을 피울지 살피는 간격과 한 번 피운 뒤 쉬는 시간 */
    private static final int LURE_CHECK = 40;
    private static final int LURE_COOLDOWN = 300;
    private static final int LURE_FIRST = 100;

    private static final double MAX_HEALTH = 240;
    private static final double ATTACK = 7;
    private static final int XP = 100;
    public static final int MAX_FLOWERS = 6;
    private static final int ALL_FLOWERS = (1 << MAX_FLOWERS) - 1;
    /** 도는 꽃 한 송이가 막아 주는 피해 */
    private static final float FLOWER_SHIELD = 0.1F;
    private static final int FLOWER_EVERY = 25;
    private static final int FLOWER_REGROW = 200;
    private static final double FLOWER_RANGE = 24;
    private static final int LIFT_AT = 26;
    private static final double HOVER_HEIGHT = 4.5;
    private static final double HOVER_AWAY = 6;
    private static final int DASH_AT = 16;
    private static final int DASH_COOLDOWN = 170;
    private static final double DASH_RANGE = 18;
    private static final double DASH_PAST = 7;
    private static final double DASH_CLIMB = 5;
    private static final double DASH_SPEED = 1;
    private static final float DASH_DAMAGE = 6;
    private static final double DASH_WIDTH = 1.3;
    private static final double DASH_FLOWER_GAP = 1.6;
    private static final int SKY_AT = 24;
    private static final int SKY_COOLDOWN = 700;
    private static final double SKY_HEIGHT = 8;

    final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
    private final float[] petals = new float[MAX_PETALS];
    /** 동작이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int actionStart;
    /** 화면 쪽에서 꽃잎이 뜯긴 때 */
    private final int[] tornAt = new int[MAX_PETALS];
    private int raiseCooldown = 200;
    private int guardCooldown;
    private int throwCooldown = 100;
    private int powderCooldown = 160;
    private int whipCooldown;
    private int cutCooldown;
    private int slamCooldown = 100;
    /** 갈라진 땅에서 꽃이 솟을 자리 */
    private List<Vec3> cracks = List.of();
    private final Set<LivingEntity> launched = new HashSet<>();

    /** 쫓고 있는 상대. 멀어져서 표적에서 빠져도 한동안 기억한다. */
    @Nullable
    private LivingEntity prey;
    private int preyLost;
    private int farTicks;
    private int highTicks;
    private int lowTicks;
    private int warpCooldown;
    private int volleyCooldown;
    @Nullable
    private Vec3 landing;
    /** 꽃 숲의 비행이 아니라 높은 곳의 상대를 쫓아 떠 있는가 */
    private boolean soaring;
    private float hurtInAir;
    /** 화살에 맞아서 다음에 꽃봉오리로 막으려 한다. */
    private boolean shot;
    private int lonely;
    private int lureCooldown = LURE_FIRST;
    private Vec3 lastDrop = Vec3.ZERO;
    final Rage rage = new Rage(this);
    /** 바로 전에 하던 동작 */
    private Action before = Action.NONE;
    /** 화면 쪽에서 마지막으로 말한 때와 식물이 죽은 때, 화난 정도가 바뀐 때 */
    private int saidAt = -1000;
    private int mournedAt = -1000;
    private int temperAt = -1000;

    private boolean settled;
    private int flowerCooldown;
    private int flowersBackAt;
    private int dashCooldown = 60;
    private int skyCooldown = 200;
    private float hoverAngle;
    private int climbing;
    private Vec3 dashEnd = Vec3.ZERO;
    private Vec3 lastPath = Vec3.ZERO;
    private int pathFlowers;
    private final Set<LivingEntity> trampled = new HashSet<>();
    /** 화면 쪽에서 날개가 펴진 정도와 돌진하며 앞으로 숙인 정도 (0~1). 하나는 지난 틱의 값 */
    private float spread;
    private float oldSpread;
    private float lean;
    private float oldLean;

    public Chloris(EntityType<? extends Chloris> type, Level level) {
        super(type, level);
        xpReward = XP;
        setMaxUpStep(1);
        bossBar.setVisible(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, ATTACK)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, Action.DISGUISE.ordinal());
        entityData.define(TORN, 0);
        entityData.define(SOIL, Soil.PLAIN.ordinal());
        entityData.define(FLYING, false);
        entityData.define(FLOWERS, 0);
        entityData.define(TEMPER, 0);
        entityData.define(GUARDING, Temper.CALM.petals);
        entityData.define(SAID, -1);
        entityData.define(MOURNED, 0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StillGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true) {
            /** 다가가기만 한다. 때리는 것은 choose에서 고른다. */
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distance) {
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    /** 몸이 늘 고개를 따라 돌아서, 걷거나 서서 싸울 때도 상대를 마주 본다. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = Mth.approachDegrees(yBodyRot, yHeadRot, BODY_TURN);
            }
        };
    }

    @Override
    public int getMaxHeadXRot() {
        return 60;
    }

    // ---- 동작 ----

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionStart() {
        return actionStart;
    }

    /** 광폭화한 동안에는 기절하는 대신 바로 다음 공격으로 넘어간다. */
    public void start(Action wanted) {
        Action action = isRaging() && Rage.isStun(wanted) ? Action.NONE : wanted;
        before = action();
        if (action == Action.GUARD || action == Action.WRAP) entityData.set(GUARDING, temper().petals);
        entityData.set(ACTION, action.ordinal());
        actionStart = tickCount;
        if (action == Action.GUARD || action == Action.WRAP) {
            Arrays.fill(petals, petalHealth() * soil().power);
            entityData.set(TORN, 0);
        }
        if (!level().isClientSide) {
            if (action == Action.GUARD) ChlorisCue.GUARD.show(this);
            else if (action == Action.CUT) ChlorisCue.CUT.show(this);
        }
        SoundEvent sound = soundOf(action);
        if (sound != null) playSound(sound, 2, 1);
        bossBar.setVisible(isAwake());
    }

    /** 동작과 함께 시작하는 소리. 준비 동작의 소리는 때리는 순간까지 이어진다. */
    @Nullable
    private static SoundEvent soundOf(Action action) {
        return switch (action) {
            case BLOOM -> ModSounds.CHLORIS_BLOOM;
            case HIDE -> ModSounds.CHLORIS_HIDE;
            case RAISE, FULL_BLOOM -> ModSounds.CHLORIS_RAISE;
            case THROW, POWDER, VOLLEY, WARP, QUILLS, FLOCK -> ModSounds.CHLORIS_THROW;
            case GUARD, WRAP -> ModSounds.CHLORIS_GUARD;
            case STAGGER, TIRED, DIZZY, DAZED, FALLEN -> ModSounds.CHLORIS_STAGGER;
            case WHIP, SCOURGE -> ModSounds.CHLORIS_WHIP;
            case TAKEOFF, SOAR, CIRCLE -> ModSounds.CHLORIS_TAKEOFF;
            case GLOOM, DROUGHT, NIGHTMARE -> ModSounds.CHLORIS_SKY;
            case DASH -> ModSounds.CHLORIS_DASH;
            case RISE, REBIRTH -> ModSounds.CHLORIS_RISE;
            case DRAIN -> ModSounds.CHLORIS_DRAIN;
            default -> null;
        };
    }

    /** 꽃인 척하거나 꽃으로 돌아가는 중이 아닌가 */
    public boolean isAwake() {
        return action() != Action.DISGUISE && action() != Action.HIDE;
    }

    /** 이 동작이 저절로 끝나는 틱. 화날수록 웅크리는 시간과 돌진 횟수가 늘고, 화난 채 돌진한 뒤에는 더 오래 지친다. */
    public int duration(Action action) {
        return switch (action) {
            case GUARD -> petals() * PETAL_TICKS;
            case CHARGE -> temper().charges * ChlorisCue.CHARGE_LEG + 1;
            case STAGGER -> action.ticks + (temper() == Temper.ANGRY && before == Action.CHARGE ? 20 : 0);
            default -> action.ticks;
        };
    }

    /** 뜯어야 할 꽃잎의 수 */
    public int petals() {
        return entityData.get(GUARDING);
    }

    // ---- 화 ----

    public Temper temper() {
        return Temper.values()[entityData.get(TEMPER)];
    }

    void setTemper(Temper temper) {
        entityData.set(TEMPER, temper.ordinal());
    }

    public boolean isRaging() {
        return temper() == Temper.RAGING;
    }

    /** 광폭화한 것을 꽃을 심어 잠재웠고, 그 뒤로 다시 광폭화하지 않았는가 */
    public boolean wasCalmed() {
        return !isRaging() && rage.isCalmed();
    }

    /** 화면 쪽에서 화난 정도가 바뀐 때 */
    public int temperAt() {
        return temperAt;
    }

    void say(Line line) {
        entityData.set(SAID, line.ordinal() + Line.values().length * (entityData.get(SAID) / Line.values().length + 1));
    }

    /** 머리 위에 떠 있는 말. 다 사라졌으면 null */
    @Nullable
    public Line said() {
        return entityData.get(SAID) < 0 || tickCount - saidAt >= Line.TICKS ? null : Line.values()[entityData.get(SAID) % Line.values().length];
    }

    public int saidAt() {
        return saidAt;
    }

    /** 죽은 식물 쪽으로 몸을 움찔한다. */
    void mourn(Vec3 place) {
        Vec3 gap = place.subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
        // 같은 쪽에서 또 죽어도 화면에 전해지게 조금 다르게 적는다.
        entityData.set(MOURNED, yaw == entityData.get(MOURNED) ? yaw + 0.01F : yaw);
    }

    public int mournedAt() {
        return mournedAt;
    }

    public float mourned() {
        return entityData.get(MOURNED);
    }

    /** 공격이 닿은 자리에 막 심은 꽃이 있으면 뽑힌다. */
    void ruin(Vec3 place, double range) {
        rage.ruin(place, range);
    }

    /** 하던 비행과 겉옷을 거두고 땅에 선다. */
    void settleDown() {
        land();
        setDeltaMovement(Vec3.ZERO);
    }

    /** 광폭화한 채 다시 떠오른다. */
    void riseUp() {
        soaring = false;
        entityData.set(FLYING, true);
        playSound(ModSounds.CHLORIS_FLAP, 2, 0.8F);
    }

    void turnTo(Vec3 way) {
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        yBodyRot = yHeadRot = getYRot();
    }

    /** 날면서 쓰는 공격 */
    boolean attackAloft(LivingEntity target) {
        double distance = distanceTo(target);
        List<Runnable> choices = new ArrayList<>();
        if (volleyCooldown <= 0 && distance < VOLLEY_RANGE) choices.add(() -> volley(target));
        if (throwCooldown <= 0 && seeds().size() < maxSeeds()) choices.add(() -> {
            throwCooldown = THROW_COOLDOWN;
            start(Action.THROW);
        });
        if (powderCooldown <= 0 && distance < POWDER_RANGE) choices.add(() -> {
            powderCooldown = POWDER_COOLDOWN;
            start(Action.POWDER);
        });
        if (choices.isEmpty()) return false;
        choices.get(random.nextInt(choices.size())).run();
        return true;
    }

    /** 내려오며 쓰는 공격 */
    boolean attackBelow(LivingEntity target) {
        if (guardCooldown <= 0 && canGuard() && getHealth() < getMaxHealth() * 0.7F) {
            guardCooldown = GUARD_COOLDOWN;
            rage.plunge(Action.GUARD, target);
        } else if (!isWithered() && dashCooldown <= 0 && random.nextBoolean() && distanceTo(target) < DASH_RANGE) {
            beginDash(target);
        } else {
            rage.plunge(Action.SLAM, target);
        }
        return true;
    }

    private void beginDash(LivingEntity target) {
        dashCooldown = DASH_COOLDOWN;
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        dashEnd = target.position().add(way.scale(DASH_PAST)).add(0, 0.3, 0);
        start(Action.DASH);
    }

    /** 고른 스킬을 상대에게 쓴다. */
    public void use(Action action, LivingEntity target) {
        start(action);
    }

    public boolean isTorn(int petal) {
        return (entityData.get(TORN) & 1 << petal) != 0;
    }

    public int tornAt(int petal) {
        return tornAt[petal];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (level().isClientSide && TORN.equals(key)) {
            for (int i = 0; i < MAX_PETALS; i++) {
                if (!isTorn(i)) tornAt[i] = Integer.MAX_VALUE;
                else if (tornAt[i] == Integer.MAX_VALUE) tornAt[i] = tickCount;
            }
        }
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && tickCount > 0) {
            if (SAID.equals(key)) saidAt = tickCount;
            if (MOURNED.equals(key)) mournedAt = tickCount;
            if (TEMPER.equals(key)) temperAt = tickCount;
        }
        if (!ACTION.equals(key)) return;
        if (level().isClientSide) actionStart = tickCount;
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return action() == Action.DISGUISE ? EntityDimensions.scalable(1.4F, 1.2F) : super.getDimensions(pose);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.75F;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!settled) settle(Soil.at(level(), blockPosition()));
        bossBar.setProgress(getHealth() / getMaxHealth());
        int steps = rage.hurry();
        raiseCooldown -= steps;
        guardCooldown -= steps;
        throwCooldown -= steps;
        powderCooldown -= steps;
        whipCooldown -= steps;
        cutCooldown -= steps;
        slamCooldown -= steps;
        warpCooldown -= steps;
        volleyCooldown -= steps;
        flowerCooldown -= steps;
        dashCooldown -= steps;
        skyCooldown -= steps;
        if (--lureCooldown <= 0) lure();
        Action action = action();
        if (action == Action.DISGUISE) {
            heal(SLEEP_HEAL);
            if (isSomeoneNear()) wakeUp();
            return;
        }
        if (isAwake()) {
            dropWhileWalking();
            lonely = getTarget() != null || isSomeoneNear() ? 0 : lonely + 1;
        }
        LivingEntity target = getTarget();
        if (isAwake()) follow(target);
        setNoGravity(isAirborne() || isOnStalk());
        if (isFlying()) fly(target);
        if (rage.tick(lonely)) return;
        if (action != Action.NONE) act(action, tickCount - actionStart);
        else if (lonely > SLEEP_AFTER) hide();
        else if (chase()) return;
        else if (isRaging()) rage.choose(target);
        else if (soaring) chooseSoaring(target);
        else if (isFlying()) chooseInAir(target);
        else if (canFly() && getHealth() < getMaxHealth() / 2) takeOff();
        else if (target != null && target.isAlive()) choose(target);
    }

    void act(Action action, int age) {
        switch (action) {
            case BLOOM -> {
                if (age == 22) burstOfPetals(30);
            }
            case RAISE -> {
                if (age == RAISE_AT) wakeAllSeeds();
            }
            case THROW -> {
                if (age == THROW_AT) throwSeeds();
            }
            case POWDER -> {
                if (age == THROW_AT) throwPowder();
            }
            case GUARD -> {
                if (isBare()) start(Action.STAGGER);
            }
            case BURST -> {
                if (age == 3) burst();
            }
            case WHIP -> {
                if (age == WHIP_AT) whip();
            }
            case CUT -> {
                for (int i = 0; i < ChlorisCue.CUT_AT.length; i++) if (age == ChlorisCue.CUT_AT[i]) cut(i);
            }
            case SLAM -> {
                if (age == ChlorisCue.SLAM_AT) slam();
                int flower = age - ChlorisCue.ERUPT_AT;
                if (flower >= 0 && flower % ChlorisCue.ERUPT_GAP == 0 && flower / ChlorisCue.ERUPT_GAP < cracks.size()) erupt(cracks.get(flower / ChlorisCue.ERUPT_GAP));
            }
            case SOAR -> {
                if (age == SOAR_LIFT_AT) ChlorisCue.SCATTER.show(this);
            }
            case VOLLEY -> {
                if (age == 1 && getTarget() != null) for (int i = 0; i < fan(); i++) ChlorisFlower.fan(this, getTarget(), i, fan(), VOLLEY_AIM + VOLLEY_GAP * i);
                if (age == VOLLEY_AIM) playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.5F, 1.3F);
            }
            case WARP -> warp(age);
            case TAKEOFF -> {
                if (age == LIFT_AT) {
                    burstOfPetals(60);
                    entityData.set(FLOWERS, ALL_FLOWERS);
                }
            }
            case DASH -> dash(age);
            case SKY -> {
                if (age == SKY_AT) openSkyFlower();
            }
            case MURDER -> rage.murder(age);
            case DIVE -> rage.dive(age);
            default -> {
            }
        }
        if (action() != action || action.ticks == 0 || age < duration(action)) return;
        start(action == Action.GUARD ? Action.BURST : action == Action.HIDE ? Action.DISGUISE : Action.NONE);
    }

    /** 한 번에 날리는 꽃잎의 수 */
    private int fan() {
        return isRaging() ? ChlorisFlower.WIDE_FAN : ChlorisFlower.FAN;
    }

    /** 꽃봉오리로 웅크릴 수 있는가 */
    boolean canGuard() {
        return true;
    }

    /** 만개를 쓰는가 */
    boolean canRaise() {
        return true;
    }

    /** 평소의 채찍을 쓰는가 */
    boolean canWhip() {
        return true;
    }

    private int allTorn() {
        return (1 << petals()) - 1;
    }

    /** 두르고 있던 꽃잎이 다 뜯겼는가 */
    boolean isBare() {
        return entityData.get(TORN) == allTorn();
    }

    void choose(LivingEntity target) {
        double distance = distanceTo(target);
        // 잠든 상대는 깨우지 않고 씨앗으로 둘러싼 채 기다린다.
        if (!hasLineOfSight(target) || Drowsiness.isAsleep(target)) return;
        if (guardCooldown <= 0 && canGuard() && (shot || getHealth() < getMaxHealth() * 0.7F && distance < 12)) {
            shot = false;
            guardCooldown = GUARD_COOLDOWN;
            start(Action.GUARD);
        } else if (raiseCooldown <= 0 && canRaise() && sleepingSeeds(RAISE_RANGE).size() >= RAISE_SEEDS) {
            raiseCooldown = RAISE_COOLDOWN;
            start(Action.RAISE);
        } else if (cutCooldown <= 0 && distance < CUT_RANGE) {
            cutCooldown = CUT_COOLDOWN;
            start(Action.CUT);
        } else if (slamCooldown <= 0 && onGround() && distance < SLAM_LENGTH - 1 && Math.abs(target.getY() - getY()) < 2) {
            slamCooldown = SLAM_COOLDOWN;
            start(Action.SLAM);
        } else if (powderCooldown <= 0 && distance > 4 && distance < POWDER_RANGE) {
            powderCooldown = POWDER_COOLDOWN;
            start(Action.POWDER);
        } else if (whipCooldown <= 0 && canWhip() && distance < WHIP_RANGE - 0.6) {
            whipCooldown = WHIP_COOLDOWN;
            start(Action.WHIP);
        } else if (throwCooldown <= 0 && distance > 7) {
            throwCooldown = THROW_COOLDOWN;
            start(Action.THROW);
        }
    }

    // ---- 꽃인 척하기 ----

    private boolean isSomeoneNear() {
        return !level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(WAKE_RANGE), player -> player.isAlive() && !player.isSpectator()
                && player.distanceToSqr(this) < WAKE_RANGE * WAKE_RANGE).isEmpty();
    }

    /** 마주친 주민은 때리지 않는다. 예쁜 꽃을 피워 두고 다가오기를 기다린다. 꽃인 척할 때도 하고, 싸울 때는 하지 않는다. */
    private void lure() {
        lureCooldown = LURE_CHECK;
        if (isAirborne() || getTarget() != null || !Hostages.lure(this)) return;
        lureCooldown = LURE_COOLDOWN;
        playSound(ModSounds.CHLORIS_THROW, 1, 1.3F);
        if (action() == Action.NONE) start(Action.THROW);
    }

    /** 가까이 가거나, 때리거나, 옆의 꽃을 꺾으면 피어난다. */
    public void wakeUp() {
        if (action() != Action.DISGUISE) return;
        lonely = 0;
        start(Action.BLOOM);
    }

    private void hide() {
        rage.reset();
        land();
        start(Action.HIDE);
        seeds().forEach(ChlorisSeed::wither);
    }

    void burstOfPetals(int count) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_TULIP.defaultBlockState()),
                getX(), getY(0.5), getZ(), count, 0.8, 0.8, 0.8, 0.1);
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.5), getZ(), count / 2, 1, 0.8, 1, 0);
    }

    // ---- 씨앗 ----

    /** 자기가 떨어뜨린 씨앗과 식물들. 말라 가는 것은 세지 않는다. */
    public List<ChlorisSeed> seeds() {
        return level().getEntitiesOfClass(ChlorisSeed.class, getBoundingBox().inflate(SEED_RANGE), seed -> seed.isAlive() && seed.stage() != ChlorisSeed.Stage.WILTING && getUUID().equals(seed.owner()));
    }

    private List<ChlorisSeed> sleepingSeeds(double range) {
        return seeds().stream().filter(seed -> seed.stage() == ChlorisSeed.Stage.SLEEP && seed.distanceToSqr(this) < range * range).toList();
    }

    private void dropWhileWalking() {
        if (tickCount % DROP_TICKS != 0 || !onGround() && !isAirborne() || position().distanceToSqr(lastDrop) < 1) return;
        Vec3 place = isAirborne() ? groundBelow(position()) : position();
        if (place == null || dropSeed(place) == null) return;
        lastDrop = position();
        // 꽃 숲에서는 두 배로 떨어진다.
        if (soil() == Soil.LUSH) dropSeed(place.add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(1.8)));
    }

    /** 흙이나 풀 위에만 떨어지고, 이미 많으면 더 떨어지지 않는다. */
    @Nullable
    public ChlorisSeed dropSeed(Vec3 place) {
        List<ChlorisSeed> old = seeds();
        if (old.size() >= maxSeeds() || !ChlorisSeed.canGrowAt(level(), place)
                || old.stream().anyMatch(seed -> seed.position().distanceToSqr(place) < 1)) return null;
        ChlorisSeed seed = ModMobs.CHLORIS_SEED.get().create(level());
        if (seed == null) return null;
        // 모자란 종류부터 골라 한 가지만 몰리지 않게 한다.
        int start = random.nextInt(ChlorisSeed.Plant.values().length);
        ChlorisSeed.Plant plant = Arrays.stream(ChlorisSeed.Plant.values())
                .min(Comparator.<ChlorisSeed.Plant>comparingLong(type -> old.stream().filter(other -> other.plant() == type).count())
                        .thenComparingInt(type -> Math.floorMod(type.ordinal() - start, ChlorisSeed.Plant.values().length))).orElseThrow();
        seed.moveTo(place.x, place.y, place.z, random.nextFloat() * 360, 0);
        seed.plant(this, plant, 20 + 20 * (1 - getHealth() / getMaxHealth()));
        prepare(seed);
        level().addFreshEntity(seed);
        playSound(ModSounds.SEED_DROP, 0.8F, 1);
        return seed;
    }

    /** 막 떨어진 씨앗에 손을 댈 기회 */
    void prepare(ChlorisSeed seed) {
    }

    /** 만개. 범위 안의 자는 씨앗을 한꺼번에 깨운다. */
    void wakeAllSeeds() {
        playSound(ModSounds.CHARM_WIDE, 2, 0.8F);
        burstOfPetals(40);
        sleepingSeeds(RAISE_RANGE).forEach(ChlorisSeed::wake);
    }

    /** 멀리 있는 상대의 발밑으로 씨앗 둘을 던진다. */
    private void throwSeeds() {
        LivingEntity target = getTarget();
        if (target == null) return;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 ground = isAirborne() ? groundBelow(position()) : position();
            ChlorisSeed seed = ground == null ? null : dropSeed(ground);
            if (seed == null) return;
            seed.setPos(position());
            Vec3 gap = target.position().subtract(position()).multiply(1, 0, 1);
            seed.toss(gap.add(gap.normalize().yRot(Mth.HALF_PI * side).scale(1.3)));
        }
    }

    // ---- 꽃가루 ----

    private void throwPowder() {
        PollenPouch pouch = getTarget() == null ? null : ModMobs.POLLEN_POUCH.get().create(level());
        if (pouch == null) return;
        pouch.throwAt(this, getTarget().position(), pickPowder());
        level().addFreshEntity(pouch);
    }

    Powder pickPowder() {
        return Powder.SLEEP;
    }

    /** 자기 위에서 터진 가루를 뒤집어쓰고 비틀거린다. */
    void dustItself() {
        if (action() == Action.NONE || action() == Action.POWDER) start(Action.STAGGER);
    }

    /** 잠든 상대의 둘레에 씨앗을 심는다. */
    void surround(LivingEntity victim) {
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < 3; i++) dropSeed(victim.position().add(Vec3.directionFromRotation(0, turn + 120 * i).scale(2.2)));
    }

    // ---- 뿌리 내려찍기 ----

    /** 땅이 앞으로 길게 갈라진다. 틈에 닿은 씨앗은 깨어난다. */
    private void slam() {
        playSound(ModSounds.CHLORIS_STOMP, 1.6F, 1);
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
        List<Vec3> places = new ArrayList<>();
        Vec3 last = position();
        for (int i = 0; i < SLAM_FLOWERS; i++) {
            Vec3 flat = position().add(way.scale(SLAM_FROM + (SLAM_LENGTH - SLAM_FROM) * i / (SLAM_FLOWERS - 1)));
            Vec3 from = new Vec3(flat.x, last.y + 1.2, flat.z);
            // 벽이나 낭떠러지를 만나면 거기서 끝난다.
            if (level().clip(new ClipContext(last.add(0, 1.2, 0), from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) break;
            Vec3 ground = groundBelow(from);
            if (ground == null || ground.y < last.y - 2) break;
            places.add(ground);
            last = ground;
        }
        cracks = places;
        launched.clear();
        if (places.isEmpty()) return;
        ChlorisCue.SLAM.showFrom(this, places);
        for (ChlorisSeed seed : seeds()) if (places.stream().anyMatch(place -> place.distanceToSqr(seed.position()) < SLAM_WAKE * SLAM_WAKE)) seed.wake();
    }

    private void erupt(Vec3 place) {
        ruin(place, SLAM_WIDTH);
        level().playSound(null, BlockPos.containing(place), ModSounds.PATH_FLOWER_BURST, getSoundSource(), 1, 0.8F + 0.05F * cracks.indexOf(place));
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(SLAM_WIDTH, 0, SLAM_WIDTH).expandTowards(0, 1.8, 0), this::isFoe)) {
            if (launched.add(victim) && victim.hurt(damageSources().mobAttack(this), SLAM_DAMAGE)) toss(victim, new Vec3(0, 0.75, 0));
        }
    }

    // ---- 추격 ----

    /** 상대가 멀어지거나 높은 곳에 있는 시간을 잰다. */
    private void follow(@Nullable LivingEntity target) {
        if (target != null) {
            prey = target;
            preyLost = 0;
        }
        if (prey == null || !prey.isAlive() || prey.level() != level() || ++preyLost > REMEMBER_TICKS || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(prey) || distanceToSqr(prey) > REMEMBER_RANGE * REMEMBER_RANGE) {
            prey = null;
            farTicks = highTicks = 0;
            return;
        }
        farTicks = distanceToSqr(prey) > WARP_FAR * WARP_FAR ? farTicks + 1 : 0;
        if (isFlying() || prey.getY() - getY() <= HIGH) {
            highTicks = 0;
        } else if (onGround() && tickCount % 10 == 0) {
            Path path = getNavigation().createPath(prey, 1);
            highTicks = path != null && path.canReach() ? 0 : highTicks + 10;
        }
    }

    /** 멀고 높으면 씨앗이 먼저다. */
    private boolean chase() {
        if (prey == null) return false;
        if (farTicks >= CHASE_AFTER && warpCooldown <= 0) {
            landing = landingBeside(prey);
            warpCooldown = landing == null ? WARP_RETRY : WARP_COOLDOWN;
            if (landing != null) {
                farTicks = 0;
                setTarget(prey);
                if (soaring) land();
                start(Action.WARP);
                return true;
            }
        }
        if (highTicks < CHASE_AFTER || isFlying()) return false;
        highTicks = lowTicks = 0;
        hurtInAir = 0;
        soaring = true;
        entityData.set(FLYING, true);
        start(Action.SOAR);
        return true;
    }

    /** 상대에게서 서너 블록 떨어진, 줄기가 다 자랄 수 있는 단단한 땅 */
    @Nullable
    private Vec3 landingBeside(LivingEntity target) {
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < 16; i++) {
            Vec3 place = groundBelow(target.position().add(Vec3.directionFromRotation(0, turn + 45 * i).scale(i < 8 ? 3.5 : 2.6)).add(0, 1, 0));
            if (place == null || !level().getFluidState(BlockPos.containing(place)).isEmpty()) continue;
            AABB body = getDimensions(Pose.STANDING).makeBoundingBox(place).expandTowards(0, ChlorisCue.STALK_HEIGHT, 0);
            if (level().noCollision(this, body.move(0, 0.05, 0))) return place;
        }
        return null;
    }

    private void warp(int age) {
        if (landing == null) {
            start(Action.NONE);
            return;
        }
        if (age == ChlorisCue.THROWN) {
            ChlorisStalk.grow(this, landing);
            ChlorisCue.LANDING.showAt(this, landing);
        }
        if (age < ChlorisCue.GONE) return;
        if (age == ChlorisCue.GONE) ChlorisCue.SCATTER.show(this);
        double low = Mth.clamp((age - ChlorisCue.OPEN) / (double) (ChlorisCue.LOWERED - ChlorisCue.OPEN), 0, 1);
        setPos(landing.add(0, ChlorisCue.STALK_HEIGHT * (1 - low * low * (3 - 2 * low)), 0));
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        if (age == ChlorisCue.GROWN) playSound(ModSounds.CHLORIS_BLOOM, 2, 1.1F);
        if (age != ChlorisCue.OPEN) return;
        ChlorisCue.OPENED.showAt(this, landing);
        playSound(ModSounds.CHLORIS_BURST, 1.6F, 1.1F);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(landing, landing).inflate(ChlorisCue.OPEN_RANGE, 0.5, ChlorisCue.OPEN_RANGE).expandTowards(0, 2, 0), this::isFoe)) {
            if (victim.position().subtract(landing).horizontalDistance() > ChlorisCue.OPEN_RANGE) continue;
            victim.hurt(damageSources().mobAttack(this), WARP_DAMAGE);
            push(victim, 0.9, 0.4);
        }
    }

    /** 줄기가 꺾이면 떨어져 비틀거린다. */
    void fallFromStalk() {
        if (!isOnStalk()) return;
        ChlorisCue.SCATTER.show(this);
        start(Action.DIZZY);
    }

    /** 몸이 꽃잎으로 흩어진 뒤 줄기 위에 있는가 */
    public boolean isOnStalk() {
        return action() == Action.WARP && tickCount - actionStart >= ChlorisCue.GONE;
    }

    /** 아직 꽃 속에 있어 보이지 않는가 */
    public boolean isHidden() {
        return isOnStalk() && tickCount - actionStart < ChlorisCue.GROWN;
    }

    private void chooseSoaring(@Nullable LivingEntity target) {
        if (canFly() && getHealth() < getMaxHealth() / 2) {
            // 꽃 숲의 비행으로 이어진다.
            soaring = false;
            entityData.set(FLOWERS, ALL_FLOWERS);
            playSound(ModSounds.CHLORIS_FLOWERS, 1.5F, 1);
            return;
        }
        Vec3 ground = groundBelow(position());
        lowTicks = target == null || ground != null && target.getY() - ground.y <= LOW ? lowTicks + 1 : 0;
        if (lowTicks >= LAND_AFTER) land();
        else if (target != null) volley(target);
    }

    private boolean volley(LivingEntity target) {
        if (volleyCooldown > 0 || distanceTo(target) > VOLLEY_RANGE || !hasLineOfSight(target) || Drowsiness.isAsleep(target)) return false;
        volleyCooldown = VOLLEY_COOLDOWN;
        start(Action.VOLLEY);
        return true;
    }

    // ---- 꽃봉오리 ----

    /** 못 뜯으면 확 피면서 밀쳐 내고 씨앗 셋을 뿌린다. */
    void burst() {
        playSound(ModSounds.CHLORIS_BURST, 2, 1);
        ChlorisCue.BURST.show(this);
        ruin(position(), BURST_RANGE);
        for (LivingEntity victim : foes(BURST_RANGE)) {
            victim.hurt(damageSources().mobAttack(this), BURST_DAMAGE);
            push(victim, 1.1, 0.45);
        }
        scatterSeeds();
    }

    void scatterSeeds() {
        for (int i = 0; i < 3; i++) dropSeed(position().add(Vec3.directionFromRotation(0, yBodyRot + 60 + 120 * i).scale(2.5)));
    }

    /** 못 뜯었을 때 다치는 범위 */
    public double burstRange() {
        return BURST_RANGE;
    }

    /** 때린 쪽의 꽃잎부터 뜯긴다. 남은 힘은 옆 꽃잎으로 이어진다. */
    private void tear(Vec3 from, float amount) {
        Vec3 gap = from.subtract(position());
        float side = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) - yBodyRot;
        int torn = entityData.get(TORN);
        while (amount > 0 && torn != allTorn()) {
            int best = -1;
            float nearest = 360;
            for (int i = 0; i < petals(); i++) {
                float away = Mth.degreesDifferenceAbs(side, petalAngle(i));
                if ((torn & 1 << i) != 0 || away >= nearest) continue;
                best = i;
                nearest = away;
            }
            float used = Math.min(amount, petals[best]);
            petals[best] -= used;
            amount -= used;
            if (petals[best] > 0) continue;
            torn |= 1 << best;
            playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.5F, 0.8F + 0.1F * Integer.bitCount(torn));
        }
        entityData.set(TORN, torn);
        playSound(ModSounds.PETAL_HIT, 1.2F, 1);
    }

    /** 몸이 보는 쪽에서 잰 꽃잎의 방향. 모델의 꽃잎 자리와 같다. */
    public float petalAngle(int petal) {
        return -(360F / petals() * petal + 36);
    }

    // ---- 땅에 따른 세기 ----

    public Soil soil() {
        return Soil.values()[entityData.get(SOIL)];
    }

    /** 뿌리내린 땅에 맞춰 세기를 정한다. 남은 체력의 비율은 그대로다. */
    public void settle(Soil soil) {
        settled = true;
        entityData.set(SOIL, soil.ordinal());
        float left = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(baseHealth() * soil.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(baseAttack() * soil.power);
        setHealth(getMaxHealth() * left);
        xpReward = Math.round(baseXp() * soil.reward);
    }

    double baseHealth() {
        return MAX_HEALTH;
    }

    double baseAttack() {
        return ATTACK;
    }

    int baseXp() {
        return XP;
    }

    float petalHealth() {
        return PETAL_HEALTH;
    }

    /** 검게 시들어 다시 일어난 모습인가. 하드에만 있다. */
    public boolean isWithered() {
        return false;
    }

    /** 잿불의 클로리스로 각성했는가. 하드에만 있다. */
    public boolean isAshen() {
        return false;
    }

    public int maxSeeds() {
        return soil() == Soil.LUSH ? MAX_SEEDS * 2 : MAX_SEEDS;
    }

    // ---- 꽃 숲의 비행 ----

    public boolean isFlying() {
        return entityData.get(FLYING);
    }

    /** 지금 땅에서 떠 있는가. 지치거나 비틀거리면 내려앉는다. */
    public boolean isAirborne() {
        Action action = action();
        if (isRaging()) return isFlying() && !Rage.isGrounded(action);
        return isFlying() && action != Action.TIRED && action != Action.STAGGER && action != Action.DIZZY && action != Action.WARP
                && (!isTakingOff() || tickCount - actionStart >= (action == Action.SOAR ? SOAR_LIFT_AT : LIFT_AT));
    }

    public boolean isTakingOff() {
        return action() == Action.TAKEOFF || action() == Action.SOAR;
    }

    public int flowers() {
        return Integer.bitCount(entityData.get(FLOWERS));
    }

    public boolean hasFlower(int index) {
        return (entityData.get(FLOWERS) & 1 << index) != 0;
    }

    boolean canFly() {
        return soil() == Soil.LUSH;
    }

    private void takeOff() {
        entityData.set(FLYING, true);
        start(Action.TAKEOFF);
    }

    void land() {
        entityData.set(FLYING, false);
        entityData.set(FLOWERS, 0);
        soaring = false;
        setNoGravity(false);
    }

    /** 하는 일에 맞는 자리로 부드럽게 움직인다. */
    private void fly(@Nullable LivingEntity target) {
        if (!isAirborne() || action() == Action.DIVE || action() == Action.DASH && tickCount - actionStart > DASH_AT) return;
        Vec3 ground = groundBelow(position());
        double base = target != null ? target.getY() : ground != null ? ground.y : getY() - HOVER_HEIGHT;
        Vec3 goal = new Vec3(getX(), base + HOVER_HEIGHT, getZ());
        if (action() == Action.DASH) {
            goal = new Vec3(getX(), dashEnd.y, getZ());
        } else if (action() == Action.SKY) {
            goal = goal.add(0, SKY_HEIGHT - HOVER_HEIGHT, 0);
        } else if (target != null) {
            hoverAngle += 0.6F;
            goal = target.position().add(Vec3.directionFromRotation(0, hoverAngle).scale(soaring ? SOAR_AWAY : HOVER_AWAY)).add(0, soaring ? 0.3 : HOVER_HEIGHT, 0);
        }
        // 나무에 막히면 넘어간다.
        if (horizontalCollision) climbing = 20;
        if (climbing-- > 0) goal = goal.add(0, 5, 0);
        Vec3 way = goal.subtract(position()).scale(0.15);
        if (way.length() > 0.45) way = way.normalize().scale(0.45);
        setDeltaMovement(getDeltaMovement().scale(0.8).add(way.scale(0.2)));
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide || !isAirborne()) {
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        fallDistance = 0;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    void chooseInAir(@Nullable LivingEntity target) {
        if (flowers() == 0) {
            if (flowersBackAt == 0) {
                // 꽃을 다 잃었다.
                flowersBackAt = tickCount + FLOWER_REGROW;
                start(Action.TIRED);
                return;
            }
            if (tickCount >= flowersBackAt) {
                flowersBackAt = 0;
                entityData.set(FLOWERS, ALL_FLOWERS);
                playSound(ModSounds.CHLORIS_FLOWERS, 1.5F, 1);
                burstOfPetals(30);
            }
        }
        if (target == null || !target.isAlive() || !hasLineOfSight(target) || Drowsiness.isAsleep(target)) return;
        double distance = distanceTo(target);
        if (skyCooldown <= 0 && distance < DASH_RANGE && level().canSeeSky(target.blockPosition().above())) {
            skyCooldown = SKY_COOLDOWN;
            start(Action.SKY);
            playSound(ModSounds.CHLORIS_SKY, 3, 1);
        } else if (dashCooldown <= 0 && distance < DASH_RANGE) {
            beginDash(target);
        } else if (powderCooldown <= 0 && distance < POWDER_RANGE) {
            powderCooldown = POWDER_COOLDOWN;
            start(Action.POWDER);
        } else if (raiseCooldown <= 0 && sleepingSeeds(RAISE_RANGE).size() >= RAISE_SEEDS) {
            raiseCooldown = RAISE_COOLDOWN;
            start(Action.RAISE);
        } else if (target.getY() - floorHeight() > HIGH && volley(target)) {
            // 높은 곳의 상대에게는 꽃잎도 날린다.
            return;
        } else if (flowerCooldown <= 0 && flowers() > 0 && distance < FLOWER_RANGE) {
            flowerCooldown = FLOWER_EVERY;
            Vec3 from = loseFlower();
            ChlorisFlower.shoot(this, from, target);
        }
    }

    /** 도는 꽃이 있는 자리. 화면에 그리는 자리와 같은 식을 쓴다. */
    public Vec3 flowerPlace(int index, float time) {
        float angle = time * 0.075F + index * Mth.TWO_PI / MAX_FLOWERS;
        return new Vec3(Mth.sin(angle) * 2.25, 1.6 + Mth.sin(angle * 2) * 0.2, Mth.cos(angle) * 2.25);
    }

    /** 한 송이를 떼어 내고 그 자리를 돌려준다. */
    private Vec3 loseFlower() {
        int index = Integer.numberOfTrailingZeros(entityData.get(FLOWERS));
        entityData.set(FLOWERS, entityData.get(FLOWERS) & ~(1 << index));
        Vec3 place = position().add(flowerPlace(index, tickCount));
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_TULIP.defaultBlockState()), place.x, place.y, place.z, 10, 0.2, 0.2, 0.2, 0.05);
        playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.2F, 1.2F);
        return place;
    }

    /** 낮게 내려온 뒤 상대가 있던 자리를 지나간다. 지나간 자리마다 꽃이 핀다. */
    private void dash(int age) {
        ServerLevel world = (ServerLevel) level();
        Vec3 left = dashEnd.subtract(position());
        Vec3 way = left.multiply(1, 0, 1).normalize();
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        if (age <= DASH_AT) {
            // 지나갈 길을 미리 보여 준다.
            for (double at = 1; at < left.horizontalDistance(); at += 0.8) {
                world.sendParticles(ParticleTypes.END_ROD, getX() + way.x * at, dashEnd.y + 0.1, getZ() + way.z * at, 1, 0.2, 0.05, 0.2, 0);
            }
            if (age == DASH_AT) {
                trampled.clear();
                pathFlowers = 0;
                lastPath = Vec3.ZERO;
            }
            return;
        }
        // 높은 벽에 막히면 끝없이 타고 오르지 않고 그만둔다.
        if (left.horizontalDistance() < 0.8 || left.y < -DASH_CLIMB) {
            start(Action.NONE);
            return;
        }
        ruin(position(), DASH_WIDTH);
        double speed = Math.min(DASH_SPEED, left.horizontalDistance());
        setDeltaMovement(way.x * speed, horizontalCollision ? 0.6 : Mth.clamp(left.y, -0.5, 0.5), way.z * speed);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(DASH_WIDTH, 0.3, DASH_WIDTH), this::isFoe)) {
            if (trampled.add(victim) && victim.hurt(damageSources().mobAttack(this), DASH_DAMAGE)) push(victim, 0.7, 0.35);
        }
        Vec3 ground = groundBelow(position());
        if (ground != null && ground.distanceToSqr(lastPath) > DASH_FLOWER_GAP * DASH_FLOWER_GAP) {
            lastPath = ground;
            ChlorisFlower.plant(this, ground, pathFlowers++);
        }
    }

    private void openSkyFlower() {
        Vec3 place = getTarget() == null ? groundBelow(position()) : getTarget().position();
        if (place != null) ChlorisFlower.openSky(this, place);
    }

    /** 발밑 땅의 높이. 까마득히 멀면 지금 높이에서 16 아래로 친다. */
    private double floorHeight() {
        Vec3 ground = groundBelow(position());
        return ground == null ? getY() - 16 : ground.y;
    }

    @Nullable
    Vec3 groundBelow(Vec3 from) {
        HitResult hit = level().clip(new ClipContext(from.add(0, 0.5, 0), from.add(0, -16, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        oldSpread = spread;
        oldLean = lean;
        spread += ((spreadsWings() ? 1 : isFlying() ? 0.55F : 0) - spread) * 0.12F;
        lean += ((isDiving() ? 1 : 0) - lean) * 0.25F;
    }

    boolean spreadsWings() {
        return isAirborne() || isTakingOff();
    }

    /** 몸을 앞으로 숙이고 돌진하는가 */
    boolean isDiving() {
        return action() == Action.DASH || action() == Action.DIVE && tickCount - actionStart >= ChlorisCue.DIVE_AT;
    }

    public float spread(float partial) {
        return Mth.lerp(partial, oldSpread, spread);
    }

    public float lean(float partial) {
        return Mth.lerp(partial, oldLean, lean);
    }

    /** 옮겨 선 자리에서 바로 상대를 마주 본다. */
    void faceTo(LivingEntity target) {
        Vec3 gap = target.position().subtract(position());
        setYRot((float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
        yBodyRot = yHeadRot = getYRot();
    }

    // ---- 근접 공격 ----

    private List<LivingEntity> foes(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), entity -> isFoe(entity)
                && entity.distanceToSqr(this) < range * range && hasLineOfSight(entity));
    }

    boolean isFoe(LivingEntity entity) {
        return entity.isAlive() && !(entity instanceof Enemy) && (Sides.isFoe(entity) || entity == getTarget());
    }

    /** 앞을 넓게 휩쓴다. */
    private void whip() {
        Vec3 facing = Vec3.directionFromRotation(0, yBodyRot);
        for (LivingEntity victim : foes(WHIP_RANGE)) {
            Vec3 gap = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (gap.dot(facing) >= WHIP_COS && victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) push(victim, 0.4, 0.2);
        }
    }

    /** 처음 두 번은 앞을 좌우로 베고, 마지막은 돌면서 둘레를 모두 벤다. */
    private void cut(int turn) {
        boolean last = turn == CUT_DAMAGE.length - 1;
        playSound(ModSounds.CHLORIS_WHIP, 1.6F, last ? 0.8F : 1.1F);
        if (last) playSound(ModSounds.CHLORIS_SPIN, 1.6F, 1);
        Vec3 facing = Vec3.directionFromRotation(0, yBodyRot);
        if (last) ruin(position(), CUT_RANGE);
        for (LivingEntity victim : foes(CUT_RANGE)) {
            Vec3 gap = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (!last && gap.dot(facing) < CUT_COS) continue;
            victim.invulnerableTime = 0;
            if (victim.hurt(damageSources().mobAttack(this), CUT_DAMAGE[turn])) push(victim, last ? 0.9 : 0.25, last ? 0.35 : 0.1);
        }
    }

    private void push(LivingEntity victim, double speed, double up) {
        toss(victim, victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(speed).add(0, up, 0));
    }

    static void toss(LivingEntity victim, Vec3 way) {
        if (victim instanceof ServerPlayer player) Network.push(player, way);
        else victim.setDeltaMovement(way);
    }

    /** 날아온 것을 튕겨 냈으면 true */
    boolean deflect(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || Harm.isAbsolute(source)) return super.hurt(source, amount);
        Action action = action();
        if (action == Action.BLOOM || action == Action.HIDE || action == Action.TAKEOFF || action == Action.RISE || action == Action.REBIRTH || action == Action.MURDER || isHidden()) return false;
        if (deflect(source, amount)) return false;
        if (action == Action.GUARD || action == Action.WRAP) {
            Entity direct = source.getDirectEntity();
            if (direct instanceof Projectile) playSound(ModSounds.BUD_DEFLECT, 1.2F, 1);
            else if (direct instanceof LivingEntity && !(direct instanceof Enemy) && !Harm.isMagic(source)) tear(direct.position(), amount);
            return false;
        }
        int flowers = flowers();
        float before = getHealth();
        boolean hurt = super.hurt(source, amount * (1 - FLOWER_SHIELD * flowers));
        if (hurt && soaring && isAirborne() && isAlive()) {
            hurtInAir += before - getHealth();
            if (hurtInAir >= SOAR_FALL_DAMAGE) {
                hurtInAir = 0;
                start(Action.DIZZY);
            }
        }
        if (hurt && flowers > 0 && source.getEntity() != null) loseFlower();
        if (hurt && source.getDirectEntity() instanceof Projectile) shot = true;
        if (hurt && isAlive()) wakeUp();
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) return;
        burstOfPetals(80);
        seeds().forEach(ChlorisSeed::wither);
        Hostages.release(this);
    }

    // ---- 꽃봉오리에 갇힌 사람들 ----

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        Hostages.plant(this);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    /** 싸우지 않고 사라질 때는 갇힌 사람도 함께 보낸다. */
    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED && !level().isClientSide) Hostages.clear(this);
        super.remove(reason);
    }

    /** 꽃봉오리 사이에 걸려서 멈추지 않게 한다. */
    @Override
    public boolean canCollideWith(Entity entity) {
        return !(entity instanceof Hostage) && super.canCollideWith(entity);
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
    public boolean isPushable() {
        return isAwake() && !isOnStalk() && super.isPushable();
    }

    @Override
    public boolean isPickable() {
        return !isHidden() && super.isPickable();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", isAwake());
        if (settled) tag.putString("Soil", soil().name());
        rage.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        start(tag.getBoolean("Awake") ? Action.NONE : Action.DISGUISE);
        // 체력은 이미 저장된 값으로 돌아와 있으므로 땅만 기억해 낸다.
        for (Soil soil : Soil.values()) {
            if (!soil.name().equals(tag.getString("Soil"))) continue;
            entityData.set(SOIL, soil.ordinal());
            settled = true;
            xpReward = Math.round(baseXp() * soil.reward);
        }
        rage.load(tag);
        setNoGravity(false);
        if (hasCustomName()) bossBar.setName(getDisplayName());
    }

    /** 뿌리와 채찍은 몸보다 훨씬 넓다. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(4);
    }

    // ---- 소리 ----

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAwake() ? ModSounds.CHLORIS_IDLE : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.CHLORIS_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.CHLORIS_DEATH;
    }

    /** 스킬을 쓰는 동안 멈춰 서서 표적 쪽으로 돈다. */
    private class StillGoal extends Goal {
        private StillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return action() != Action.NONE || isFlying();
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
            // 채찍과 뿌리는 내리치기 전까지만 따라 돌아서 옆으로 피할 수 있다.
            int fixed = action == Action.WHIP ? WHIP_FIXED : action == Action.SLAM ? SLAM_FIXED : Integer.MAX_VALUE;
            boolean aims = target != null && action.turnsToTarget() && tickCount - actionStart < fixed;
            if (aims) {
                Vec3 gap = target.position().subtract(position());
                setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), fixed < Integer.MAX_VALUE ? 12 : 24));
                // 날 때는 고개를 숙여 아래에 있는 상대를 본다.
                getLookControl().setLookAt(target, 20, getMaxHeadXRot());
            } else {
                yHeadRot = getYRot();
            }
            yBodyRot = getYRot();
        }
    }

    /** 시험에서 재사용 시간을 기다리지 않게 한다. */
    public void readyAll() {
        dashCooldown = skyCooldown = flowerCooldown = 0;
        raiseCooldown = guardCooldown = throwCooldown = powderCooldown = whipCooldown = cutCooldown = slamCooldown = warpCooldown = volleyCooldown = 0;
    }
}
