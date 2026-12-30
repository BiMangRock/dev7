package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** 클로리스가 떨어뜨린 씨앗. 자고 있다가 깨어나면 2초 뒤에 색깔마다 다른 식물로 자란다. */
public class ChlorisSeed extends Mob implements Enemy {
    public enum Plant {
        VINE(1, 1.1F, 1.4F, 1, 20, 66, 44, 17),
        POISON(1.3F, 1.7F, 1.3F, 1.1F, 24, 64, 48, 17),
        CHARM(0.9F, 2.4F, 0.9F, 1.9F, 24, 60, 76, 47),
        MELON(1, 1, 1, 0.9F, 36, 0, 40, 34),
        TREE(1.4F, 4.4F, 1.1F, 0.65F, 24, 100, 64, 23),
        SUN(0.9F, 2.3F, 0.9F, 2.1F, 24, 80, 56, 20),
        TRAP(1.1F, 1.4F, 1.3F, 1.4F, 20, 80, 56, 26);

        /** 하드의 식물 */
        private final EntityDimensions size;
        /** 이지의 뿌리박힌 식물 */
        private final EntityDimensions rooted;
        /** 이지의 예고 동작과 스킬 동작의 길이. 모델의 동작과 같다. */
        public final int warnTicks;
        public final int actTicks;
        /** 하드의 스킬 동작의 길이와, 예고 몸짓이 끝나고 스킬이 나오는 때. 모델의 동작과 같다. */
        public final int skillTicks;
        public final int strikeAt;

        Plant(float width, float height, float rootedWidth, float rootedHeight, int warnTicks, int actTicks, int skillTicks, int strikeAt) {
            size = EntityDimensions.scalable(width, height);
            rooted = EntityDimensions.scalable(rootedWidth, rootedHeight);
            this.warnTicks = warnTicks;
            this.actTicks = actTicks;
            this.skillTicks = skillTicks;
            this.strikeAt = strikeAt;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** 두 색 씨앗에서 함께 자라는 식물. 나무는 짝이 없다. */
        @Nullable
        public Plant partner() {
            return switch (this) {
                case VINE -> POISON;
                case POISON -> VINE;
                case CHARM -> TRAP;
                case TRAP -> CHARM;
                case SUN -> MELON;
                case MELON -> SUN;
                case TREE -> null;
            };
        }
    }

    /** WILTING은 뿌리박힌 식물이 말라서 바스러지는 동안이다. 아무 일도 하지 않는다. */
    public enum Stage {SLEEP, GROWING, GROWN, WILTING}

    /** 식물이 하는 일: 기다리다가, 예고하고, 스킬을 쓴다. 걷는 식물은 스킬 동작 안에 예고 몸짓이 들어 있다. */
    public enum Mood {IDLE, WARN, ACT}

    private static final EntityDataAccessor<Integer> PLANT = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);
    /** 묶거나 물고 있는 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);

    /** 하드의 식물. 다 자라면 뿌리를 뽑고 걸어 다닌다. */
    private static final EntityDataAccessor<Boolean> ROAMS = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);
    /** 두 색이 섞인 씨앗 */
    private static final EntityDataAccessor<Boolean> MIXED = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);

    /** 시든 클로리스와 뿌리로 이어져 생명력을 빼앗기고 있는가 */
    private static final EntityDataAccessor<Boolean> LINKED = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);
    /** 각성한 클로리스의 식물. 모습도 스킬도 다르다. */
    private static final EntityDataAccessor<Boolean> GRIM = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);

    public static final int GROW_TICKS = 40;
    /** 자란 식물은 20초 뒤에 시든다. */
    private static final int LIFE_TICKS = 400;
    /** 뿌리박힌 식물이 고개를 떨구고 말라 바스러지는 동안 */
    public static final int WILT_AWAY_TICKS = 60;
    public static final int PLUCKED_TICKS = 6;
    private static final int HOLD_TICKS = 60;
    private static final double WAKE_RANGE = 3;
    public static final double VINE_RANGE = 2;
    public static final double POISON_RANGE = 3;
    private static final int POISON_TICKS = 60;
    private static final double CHARM_RANGE = 5;
    public static final int CHARM_TICKS = 40;
    /** 다 자란 뒤 뿌리를 뽑기까지 */
    public static final int UPROOT_TICKS = 24;
    private static final double ROAM_RANGE = 16;
    /** 걷거나 막 자라난 식물은 한 번에 이만큼까지만 있다. */
    public static final int MAX_WALKERS = 8;
    private static final int WALKER_LIFE_TICKS = 560;
    /** 구르는 수박이 아무에게도 못 닿으면 스스로 부풀기 시작하는 때 */
    private static final int ROLLING_TICKS = 110;
    /** 겨눈 자리가 정해지는 때. 그 뒤로 비켜서면 피할 수 있다. */
    private static final int AIM_TICKS = 6;
    private static final double SNATCH_NEAR = 1.4;
    /** 하트가 날아가는 시간과 맞는 범위 */
    public static final int HEART_TICKS = 14;
    private static final double HEART_NEAR = 1.6;
    public static final int CLOUD_TICKS = 80;
    private static final double TREE_REACH = 11;
    private static final double WALL_AWAY = 2.6;
    private static final int WALL_PILLARS = 5;
    private static final double WALL_GAP = 1.45;
    private static final int RING_PILLARS = 11;
    private static final double RING_RADIUS = 2.7;
    private static final int BLEED_TICKS = 40;
    /** 각성한 식물: 재 구름이 앞을 가리는 틱, 시든 꽃밭으로 끌려가는 틱과 빼앗는 생기, 불씨 씨앗의 수, 좁아지는 감옥, 회복을 막는 자국 */
    private static final int ASH_BLIND_TICKS = 45;
    private static final int SAP_TICKS = 60;
    private static final float SAP_HEAL = 2;
    private static final double FIELD_RANGE = 16;
    private static final float GRIM_MELON_DAMAGE = 7;
    private static final int MINES = 6;
    private static final int[] CAGE_THORNS = {30, 50, 70};
    private static final int WILT_TICKS = 160;
    private static final int TRAIL_POINTS = 80;
    /** 다 자라고 이만큼 지난 뒤, 이 안에 온 사람을 알아챈다. 고개는 이만큼까지 돌린다 (도). */
    private static final int NOTICE_TICKS = 16;
    private static final double NOTICE_RANGE = 7;
    private static final float GAZE_LIMIT = 80;
    /** 덩굴 뱀이 좌우로 굽이치는 폭과 빠르기 */
    private static final double WAVE = 0.26;
    private static final double WAVE_TURN = 3.84;
    public static final double MELON_RANGE = 3.5;
    private static final float MELON_DAMAGE = 9;
    private static final double TREE_RANGE = 1.6;
    private static final float TREE_DAMAGE = 3;
    private static final double SUN_RANGE = 24;
    private static final float SUN_HEAL = 2;
    public static final double TRAP_RANGE = 1.7;
    /** 걷는 파리지옥이 물려고 뛰어들어 서는 거리. 여기서 몸을 한 칸 더 내밀어 문다. */
    private static final double POUNCE_AWAY = 2;
    /** 문 것을 놓고 몸을 거두어들이는 시간 */
    private static final int RECOIL_TICKS = 15;
    private static final float TRAP_DAMAGE = 4;
    /** 뿌리박힌 식물이 다 자란 뒤 처음 예고하기까지와, 스킬을 쓴 뒤 다시 예고하기까지 */
    private static final int ROOTED_REST = 24;
    /** 넝쿨과 파리지옥이 덮치는 때 */
    private static final int SNATCH_AT = 3;
    /** 아무도 못 잡았을 때 스킬 동작을 일찍 끝내는 때 */
    private static final int MISS_TICKS = 16;
    /** 해바라기가 한 번 예고하고 네 번 치유하는 양 */
    private static final float ROOTED_SUN_HEAL = 3;
    /** 받침 나무가 사람을 튕겨 올리는 때, 다 솟는 때, 다시 내려가는 때 */
    private static final int TREE_THROW_AT = 4;
    private static final int TREE_TOP_AT = 9;
    private static final int TREE_DOWN_AT = 84;
    private static final EntityDimensions RAISED_TREE = EntityDimensions.scalable(1.1F, 2.8F);

    @Nullable
    private UUID owner;
    /** 단계가 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int stageStart;
    /** 화면 쪽에서 물기 시작한 때와 놓은 때 */
    public int heldAt = -1000;
    public int freedAt = -1000;
    private int holdAge;
    private boolean tossed;
    /** 예고나 스킬이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int moodStart;
    private int rest = ROOTED_REST;
    /** 걷는 식물이 스킬로 노리는 상대와 겨눈 자리 */
    @Nullable
    private LivingEntity prey;
    private Vec3 aim = Vec3.ZERO;
    @Nullable
    private Vec3 cloud;
    private int cloudUntil;
    @Nullable
    private LivingEntity bleeding;
    private int bleedUntil;
    private boolean surrounds;
    /** 시든 무희가 생기를 빨아들이는 상대 */
    @Nullable
    private LivingEntity sapped;
    private int sappedUntil;
    /** 마른 가지 감옥의 가운데와 솟은 때 */
    @Nullable
    private Vec3 cageAt;
    private int cagedSince;
    /** 화면 쪽에서 쳐다보는 상대, 고개를 돌린 각도와 눈을 뜬 정도, 알아챈 때 */
    @Nullable
    private LivingEntity watched;
    private float gaze;
    private float oldGaze;
    private float alert;
    private float oldAlert;
    private int noticedAt = -1000;
    /** 화면 쪽에서 스킬 동작이 일찍 끊긴 때 */
    private int stoppedAt = -1000;
    /** 화면 쪽에서 걸음 동작이 나아간 정도. 한 걸음 주기가 1이다. */
    private float stride;
    private float oldStride;
    /** 화면 쪽에서 덩굴 뱀의 머리가 지나온 자리. 최근 것이 앞이다. */
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private double crawled;

    public ChlorisSeed(EntityType<? extends ChlorisSeed> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    public static boolean canGrowAt(Level level, Vec3 place) {
        BlockPos pos = BlockPos.containing(place);
        return level.getBlockState(pos.below()).is(BlockTags.DIRT) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PLANT, 0);
        entityData.define(STAGE, 0);
        entityData.define(HELD, -1);
        entityData.define(ROAMS, false);
        entityData.define(MIXED, false);
        entityData.define(MOOD, 0);
        entityData.define(LINKED, false);
        entityData.define(GRIM, false);
    }

    public void plant(Chloris chloris, Plant plant, float health) {
        owner = chloris.getUUID();
        entityData.set(PLANT, plant.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
    }

    /** 하드의 씨앗으로 만든다. */
    public void harden(boolean mixed) {
        entityData.set(ROAMS, true);
        entityData.set(MIXED, mixed && plant().partner() != null);
        setMaxUpStep(1);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(roamSpeed());
    }

    public boolean isMixed() {
        return entityData.get(MIXED);
    }

    /** 다 자라면 걸어 다니는 하드의 식물인가 */
    public boolean canRoam() {
        return entityData.get(ROAMS);
    }

    /** 뿌리를 뽑고 걷는 중인가. 무언가를 붙잡고 있으면 멈춘다. */
    public boolean isRoaming() {
        return canRoam() && stage() == Stage.GROWN && tickCount - stageStart > UPROOT_TICKS && mood() == Mood.IDLE && !isHolding();
    }

    public boolean isGrim() {
        return entityData.get(GRIM);
    }

    public boolean isLinked() {
        return entityData.get(LINKED);
    }

    void setLinked(boolean linked) {
        entityData.set(LINKED, linked);
        getNavigation().stop();
    }

    private double roamSpeed() {
        return switch (plant()) {
            case TRAP -> 0.27;
            case MELON -> 0.25;
            case TREE -> 0.12;
            default -> 0.17;
        };
    }

    /** 어디까지 다가가면 멈추는가 */
    private double roamStop() {
        return switch (plant()) {
            case TRAP, MELON -> 0.8;
            case VINE -> 1.6;
            case POISON -> 1.4;
            case TREE -> 6;
            default -> 4;
        };
    }

    /** 해바라기는 클로리스를 따라가고, 나머지는 가까운 상대를 쫓아간다. */
    private void roam(Chloris chloris) {
        if (!isRoaming()) {
            getNavigation().stop();
            return;
        }
        if (tickCount % 5 != 0) return;
        LivingEntity goal = plant() == Plant.SUN ? chloris
                : foes(ROAM_RANGE).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (goal == null || goal.distanceToSqr(this) < roamStop() * roamStop()) getNavigation().stop();
        // 상대가 선 칸까지 가야 스킬이 닿는다.
        else getNavigation().moveTo(getNavigation().createPath(goal, 0), 1);
    }

    /** 그만큼 떨어진 곳에 포물선으로 던진다. 떨어지면 깨어난다. */
    void toss(Vec3 gap) {
        tossed = true;
        // 공중에 떠 있는 16틱 동안 공기 저항 0.91로 가는 거리에 맞춘 속도
        setDeltaMovement(gap.scale(0.115).add(0, 0.6, 0));
        hasImpulse = true;
        setOnGround(false);
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    @Nullable
    private Chloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    public Plant plant() {
        return Plant.values()[entityData.get(PLANT)];
    }

    public Stage stage() {
        return Stage.values()[entityData.get(STAGE)];
    }

    public int stageStart() {
        return stageStart;
    }

    private void setStage(Stage stage) {
        entityData.set(STAGE, stage.ordinal());
        stageStart = tickCount;
    }

    public Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    public int moodStart() {
        return moodStart;
    }

    private void setMood(Mood mood) {
        entityData.set(MOOD, mood.ordinal());
        moodStart = tickCount;
        refreshDimensions();
    }

    /** 받침 나무가 솟아 있는가 */
    public boolean isRaised() {
        int age = tickCount - moodStart;
        return plant() == Plant.TREE && mood() == Mood.ACT && age >= TREE_TOP_AT && age < TREE_DOWN_AT;
    }

    @Nullable
    public LivingEntity held() {
        return level().getEntity(entityData.get(HELD)) instanceof LivingEntity victim ? victim : null;
    }

    public boolean isHolding() {
        return entityData.get(HELD) >= 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide) {
            if (STAGE.equals(key)) stageStart = tickCount;
            if (HELD.equals(key) && isHolding()) heldAt = tickCount;
            else if (HELD.equals(key)) freedAt = tickCount;
            if (MOOD.equals(key)) {
                if (mood() == Mood.IDLE && tickCount - moodStart < plant().actTicks - 2) stoppedAt = tickCount;
                moodStart = tickCount;
            }
        }
        if (STAGE.equals(key) || PLANT.equals(key) || ROAMS.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (stage() != Stage.GROWN) return super.getDimensions(pose);
        return canRoam() ? plant().size : isRaised() ? RAISED_TREE : plant().rooted;
    }

    // ---- 자라기 ----

    /** 깨어나서 2초 뒤에 자란다. */
    public void wake() {
        if (stage() != Stage.SLEEP || canRoam() && isCrowded()) return;
        setStage(Stage.GROWING);
        playSound(ModSounds.SEED_WAKE, 1.2F, 1);
        if (!canRoam()) ChlorisCue.SPROUT.show(this);
    }

    /** 걷는 식물이 이미 많으면 씨앗은 더 자고 있는다. */
    private boolean isCrowded() {
        Chloris chloris = chloris();
        return chloris != null && chloris.seeds().stream().filter(seed -> seed.canRoam() && seed.stage() != Stage.SLEEP).count() >= MAX_WALKERS;
    }

    /** 바로 자란다. */
    public void grow() {
        if (stage() == Stage.GROWN) return;
        // 2초 동안 자랄 때는 SEED_WAKE의 끝에 터져 나오는 소리가 들어 있다.
        if (plant() == Plant.TREE) playSound(ModSounds.TREE_RISE, 1.5F, 1);
        else if (stage() == Stage.SLEEP) playSound(ModSounds.TREE_RISE, 1.2F, 1.4F);
        if (canRoam() && chloris() instanceof HardChloris chloris && chloris.isAshen()) entityData.set(GRIM, true);
        if (stage() == Stage.SLEEP && !canRoam()) ChlorisCue.SPROUT.show(this);
        setStage(Stage.GROWN);
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState()), getX(), getY(), getZ(), 15, 0.4, 0.1, 0.4, 0);
        if (isMixed()) growPartner();
    }

    private void growPartner() {
        entityData.set(MIXED, false);
        Chloris chloris = chloris();
        ChlorisSeed partner = chloris == null || isCrowded() ? null : ModMobs.CHLORIS_SEED.get().create(level());
        if (partner == null) return;
        // 놓을 자리가 없으면 같은 자리에 겹쳐 자란다.
        Vec3 place = position();
        for (int i = 0; i < 8; i++) {
            Vec3 beside = position().add(Vec3.directionFromRotation(0, getYRot() + 45 * i).scale(1.3));
            if (!canGrowAt(level(), beside)) continue;
            place = beside;
            break;
        }
        partner.moveTo(place.x, place.y, place.z, getYRot(), 0);
        partner.plant(chloris, plant().partner(), getMaxHealth());
        partner.harden(false);
        level().addFreshEntity(partner);
        partner.grow();
    }

    /** 잡힌 것이 아니라 스스로 사라진다. 다 자란 뿌리박힌 식물은 말라서 바스러진다. */
    void wither() {
        if (stage() == Stage.WILTING) return;
        release();
        if (stage() == Stage.GROWN && !canRoam()) {
            setMood(Mood.IDLE);
            setStage(Stage.WILTING);
            playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1, 0.6F);
            ChlorisCue.CRUMBLE.show(this);
            return;
        }
        ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 8, 0.3, 0.3, 0.3, 0.02);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        if (plant() == Plant.TREE && mood() == Mood.ACT) refreshDimensions();
        if (level().isClientSide) {
            step();
            watch();
        }
        if (level().isClientSide || !isAlive()) return;
        if (stage() == Stage.WILTING) {
            if (tickCount - stageStart >= WILT_AWAY_TICKS) discard();
            return;
        }
        Chloris chloris = chloris();
        if (chloris == null && tickCount % 20 == 0) {
            wither();
            return;
        }
        if (isLinked()) {
            // 이어진 동안에는 꼼짝하지 않는다.
            if (chloris != null && chloris.action() == Chloris.Action.DRAIN) return;
            setLinked(false);
        }
        int age = tickCount - stageStart;
        if (tossed) {
            if (age < 3 || !onGround()) {
                if (age > 100) wither();
                return;
            }
            tossed = false;
            setDeltaMovement(Vec3.ZERO);
            if (canGrowAt(level(), position())) wake();
            else wither();
            return;
        }
        switch (stage()) {
            case SLEEP -> {
                if (tickCount % 5 == 0 && !foes(WAKE_RANGE).isEmpty()) wake();
            }
            case GROWING -> {
                if (age >= GROW_TICKS) grow();
            }
            case GROWN -> {
                if (age > (canRoam() ? WALKER_LIFE_TICKS : LIFE_TICKS) && mood() == Mood.IDLE) wither();
                else if (chloris != null && canRoam()) actWalking(age, chloris);
                else if (chloris != null) actRooted(chloris);
                if (chloris != null && isAlive() && canRoam()) roam(chloris);
            }
            default -> {
            }
        }
    }

    private List<LivingEntity> foes(double range) {
        Chloris chloris = chloris();
        if (chloris == null) return List.of();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                entity -> chloris.isFoe(entity) && entity.distanceToSqr(this) < range * range);
    }

    DamageSource damage() {
        return Harm.mob(this, chloris());
    }

    // ---- 이지의 뿌리박힌 식물 ----

    /** 상대가 범위에 들어오면 예고하고, 예고가 끝날 때 아직 범위에 있는 상대에게 쓴다. */
    private void actRooted(Chloris chloris) {
        Plant plant = plant();
        int age = tickCount - moodStart;
        switch (mood()) {
            case IDLE -> {
                if (--rest <= 0 && tickCount % 2 == 0 && wants(chloris)) warn();
                if (plant == Plant.MELON && rest == ROOTED_REST - 1) playSound(ModSounds.MELON_FUSE, 1.5F, 1);
            }
            case WARN -> {
                if (age < plant.warnTicks) return;
                if (plant == Plant.MELON) {
                    ChlorisCue.MELON.show(this);
                    explode();
                    return;
                }
                setMood(Mood.ACT);
                ChlorisCue.PLANT_ACT.show(this);
            }
            case ACT -> {
                useSkill(age, chloris);
                boolean missed = (plant == Plant.VINE || plant == Plant.TRAP) && !isHolding() && age >= MISS_TICKS;
                if (missed || age >= plant.actTicks) {
                    release();
                    setMood(Mood.IDLE);
                    rest = ROOTED_REST;
                }
            }
        }
    }

    private void warn() {
        setMood(Mood.WARN);
        playSound(ModSounds.SEED_WAKE, 0.6F, 1.5F);
        ChlorisCue.PLANT_WARN.show(this);
    }

    private boolean wants(Chloris chloris) {
        return switch (plant()) {
            case VINE -> !foes(VINE_RANGE).isEmpty();
            case TRAP -> !foes(TRAP_RANGE).isEmpty();
            case POISON -> !foes(POISON_RANGE).isEmpty();
            case CHARM -> foes(CHARM_RANGE).stream().anyMatch(this::hasLineOfSight);
            case MELON -> true;
            case TREE -> !riders().isEmpty();
            case SUN -> canHeal(chloris);
        };
    }

    private boolean canHeal(Chloris chloris) {
        return chloris.isAwake() && chloris.getHealth() < chloris.getMaxHealth() && chloris.distanceToSqr(this) < SUN_RANGE * SUN_RANGE;
    }

    private void useSkill(int age, Chloris chloris) {
        switch (plant()) {
            case VINE, TRAP -> {
                if (isHolding()) hold(1, 20);
                else if (age == SNATCH_AT) grab(plant() == Plant.VINE ? VINE_RANGE : TRAP_RANGE, plant() == Plant.VINE ? 0 : TRAP_DAMAGE);
            }
            case POISON -> {
                if (age == 1) playSound(ModSounds.POLLEN_BURST, 1, 0.7F);
                if (age % 20 == 4) foes(POISON_RANGE).forEach(victim -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), chloris));
            }
            case CHARM -> {
                if (age == SNATCH_AT) foes(CHARM_RANGE).stream().filter(this::hasLineOfSight).forEach(victim -> charm(victim, chloris));
            }
            case SUN -> {
                if (age % 20 == 5 && canHeal(chloris)) heal(chloris, ROOTED_SUN_HEAL);
            }
            case TREE -> raise(age);
            default -> {
            }
        }
    }

    // ---- 받침 나무 ----

    /** 낮은 받침 위에 선 상대 */
    private List<LivingEntity> riders() {
        return foes(TREE_RANGE).stream().filter(victim -> victim.onGround() && victim.getY() > getY() + 0.4
                && victim.getBoundingBox().intersects(getBoundingBox().inflate(0, 0.2, 0))).toList();
    }

    /** 받침이 솟으며 위에 선 사람을 띄우고, 다 솟으면 꼭대기에 세운다. */
    private void raise(int age) {
        if (age == 1) playSound(ModSounds.TREE_RISE, 1.5F, 1);
        if (age == TREE_THROW_AT) {
            for (LivingEntity victim : riders()) {
                victim.hurt(damage(), TREE_DAMAGE);
                Vec3 up = new Vec3(0, 0.8, 0);
                if (victim instanceof ServerPlayer player) Network.push(player, up);
                else victim.setDeltaMovement(up);
            }
        }
        // 받침 속에 끼인 사람만 꼭대기로 옮긴다.
        if (age == TREE_TOP_AT + 2) level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().deflate(0.1), other -> other != this && other.isAlive() && !(other instanceof Enemy)).forEach(this::standOnTop);
    }

    /** 하늘 꽃의 비가 올 때는 저절로 솟아 비를 막아 준다. */
    void shelter() {
        if (!canRoam() && plant() == Plant.TREE && stage() == Stage.GROWN && mood() == Mood.IDLE) warn();
    }

    private void standOnTop(LivingEntity victim) {
        Vec3 top = new Vec3(getX(), getY() + getBbHeight() + 0.05, getZ());
        if (!level().noCollision(victim, victim.getBoundingBox().move(top.subtract(victim.position())))) return;
        victim.teleportTo(top.x, top.y, top.z);
        // 맞은 힘에 밀려 나무에서 미끄러지지 않게 한다.
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0;
    }

    // ---- 하드의 걷는 식물 ----

    /** 걸음 동작을 실제로 나아간 만큼만 돌린다. 너무 빨리 허우적거리지는 않는다. */
    private void step() {
        oldStride = stride;
        double moved = Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo));
        stride += (float) Math.min(moved / strideLength(), 0.08);
        if (plant() != Plant.VINE || !canRoam()) return;
        if (trail.isEmpty() || moved > 0.01) trail.addFirst(new Vec3(xo, yo, zo));
        crawled += moved;
        if (trail.size() > TRAIL_POINTS) trail.removeLast();
    }

    // ---- 시선 ----

    /** 해바라기는 클로리스를, 나머지는 가까운 상대를 쳐다본다. 뿌리박힌 식물은 다가온 뒤에야 알아챈다. */
    private void watch() {
        oldGaze = gaze;
        oldAlert = alert;
        if (tickCount % 5 == 0) watched = stage() == Stage.GROWN && tickCount - stageStart > NOTICE_TICKS ? inSight() : null;
        boolean sees = watched != null && watched.isAlive() && stage() == Stage.GROWN;
        if (sees && alert <= 0) noticedAt = tickCount;
        alert = Mth.clamp(alert + (sees ? 0.17F : -0.1F), 0, 1);
        if (!sees) return;
        Vec3 gap = watched.position().subtract(position());
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) - yBodyRot);
        gaze += (Mth.clamp(turn, -GAZE_LIMIT, GAZE_LIMIT) - gaze) * 0.35F;
    }

    @Nullable
    private LivingEntity inSight() {
        double range = plant() == Plant.SUN ? SUN_RANGE : canRoam() ? ROAM_RANGE : NOTICE_RANGE;
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), other -> other.isAlive() && !other.isSpectator() && other.distanceToSqr(this) < range * range
                && (plant() == Plant.SUN ? other instanceof Chloris : !(other instanceof Enemy))).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Nullable
    public LivingEntity watched() {
        return watched;
    }

    /** 몸의 앞에서 돌린 고개 (도) */
    public float gaze(float partial) {
        return Mth.lerp(partial, oldGaze, gaze);
    }

    /** 알아채고 눈을 뜬 정도 */
    public float alert(float partial) {
        return Mth.lerp(partial, oldAlert, alert);
    }

    public int noticedAt() {
        return noticedAt;
    }

    public int stoppedAt() {
        return stoppedAt;
    }

    /** 머리에서 길을 따라 far블록 뒤의 자리. 좌우로 물결친 채 땅에 남아 있어서 몸이 머리의 물결을 그대로 지나간다. */
    public Vec3 trail(double far, float partial) {
        Vec3 from = getPosition(partial), way = Vec3.directionFromRotation(0, yBodyRot);
        double left = far, passed = crawled - far;
        for (Vec3 point : trail) {
            Vec3 gap = from.subtract(point).multiply(1, 0, 1);
            double length = gap.length();
            if (length < 0.001) continue;
            way = gap.scale(1 / length);
            if (length >= left) break;
            left -= length;
            from = point;
        }
        double wave = WAVE * Math.sin(passed * WAVE_TURN) * Math.min(1, far * 2);
        return from.subtract(way.scale(left)).add(-way.z * wave, 0, way.x * wave);
    }

    public float stride(float partial) {
        return oldStride + (stride - oldStride) * partial;
    }

    /** 걸음 한 주기에 나아가는 블록 */
    private double strideLength() {
        return switch (plant()) {
            case VINE -> isGrim() ? 3.2 : 1.9;
            case POISON -> 1.1;
            case CHARM -> isGrim() ? 1.7 : 1.45;
            case MELON -> isGrim() ? 2.9 : 1.16;
            case TREE -> isGrim() ? 1.6 : 2.8;
            case SUN -> isGrim() ? 3 : 3.7;
            case TRAP -> isGrim() ? 2.24 : 2.7;
        };
    }

    /** 상대에게 닿으면 멈춰 서서 예고 몸짓을 하고, 겨눈 자리에 스킬을 쓴다. */
    private void actWalking(int age, Chloris chloris) {
        if (cloud != null) spread(chloris);
        if (bleeding != null) bleed();
        if (sapped != null) sap(chloris);
        if (cageAt != null) tighten(chloris);
        if (mood() == Mood.IDLE) {
            if (age <= UPROOT_TICKS || --rest > 0 || tickCount % 2 != 0) return;
            prey = plant() == Plant.SUN ? null : nearest(reach());
            boolean ready = plant() == Plant.SUN ? isGrim() ? canDarken(chloris) : canHeal(chloris) : prey != null || plant() == Plant.MELON && age >= ROLLING_TICKS;
            if (!ready) return;
            getNavigation().stop();
            setMood(Mood.ACT);
            playSound(plant() == Plant.MELON ? ModSounds.MELON_FUSE : ModSounds.SEED_WAKE, 0.8F, plant() == Plant.MELON ? 1.4F : 1.5F);
            if (plant() == Plant.MELON) ChlorisCue.FUSE.show(this);
            return;
        }
        int time = tickCount - moodStart;
        if (time <= strikeAt() - AIM_TICKS) aimAtPrey(chloris);
        if (time == strikeAt() - ChlorisCue.PILLAR_AT && plant() == Plant.TREE) raisePillars();
        if (time == strikeAt()) strike(chloris);
        if (plant() == Plant.CHARM && time == strikeAt() + HEART_TICKS) enchant(chloris);
        if (plant() == Plant.SUN && !isGrim() && time >= strikeAt() && (time - strikeAt()) % 10 == 0 && time < strikeAt() + 30 && canHeal(chloris)) heal(chloris, SUN_HEAL);
        if (isHolding()) hold(1, plant() == Plant.TRAP ? 15 : 20);
        if (!isAlive() || isHolding() || time < plant().skillTicks || plant() == Plant.TRAP && tickCount - freedAt < RECOIL_TICKS) return;
        setMood(Mood.IDLE);
        rest = switch (plant()) {
            case TREE -> 100;
            case SUN -> isGrim() ? 120 : 20;
            // 먼저 뿜은 재가 웅덩이로 가라앉은 뒤에 다시 뿜는다.
            case POISON -> isGrim() ? 50 : 20;
            case CHARM -> 60;
            case VINE, TRAP -> 30;
            default -> 20;
        };
    }

    private int strikeAt() {
        return plant().strikeAt;
    }

    /** 이 안에 들어오면 스킬을 쓰기 시작한다. */
    private double reach() {
        return switch (plant()) {
            case VINE -> 2.8;
            case POISON -> 2.4;
            case CHARM -> 6;
            case MELON -> 1.6;
            case TREE -> TREE_REACH;
            case TRAP -> 2.9;
            case SUN -> SUN_RANGE;
        };
    }

    @Nullable
    private LivingEntity nearest(double range) {
        return foes(range).stream().filter(this::hasLineOfSight).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void aimAtPrey(Chloris chloris) {
        LivingEntity goal = plant() == Plant.SUN ? chloris : prey;
        if (goal == null || !goal.isAlive()) return;
        aim = goal.position();
        Vec3 gap = aim.subtract(position());
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), 20));
    }

    private void strike(Chloris chloris) {
        switch (plant()) {
            case VINE, TRAP -> {
                if (plant() == Plant.TRAP) {
                    // 겨눈 자리로 뛰어든다.
                    Vec3 leap = aim.subtract(position()).multiply(1, 0, 1);
                    double far = Math.max(0, leap.length() - (isGrim() ? 1.1 : POUNCE_AWAY));
                    move(MoverType.SELF, leap.normalize().scale(far));
                }
                Vec3 place = aim;
                boolean caught = snatch(foes(5).stream().filter(victim -> victim.position().distanceToSqr(place) < SNATCH_NEAR * SNATCH_NEAR), plant() == Plant.TRAP ? TRAP_DAMAGE : isGrim() ? 0 : 1);
                if (caught && plant() == Plant.VINE) ChlorisCue.COIL.showAt(this, held().position());
                else if (!caught) ChlorisCue.SNAP.showAt(this, place);
            }
            case POISON -> {
                playSound(ModSounds.POLLEN_BURST, 1, isGrim() ? 0.5F : 0.7F);
                cloud = position();
                cloudUntil = tickCount + CLOUD_TICKS;
                (isGrim() ? ChlorisCue.ASH_CLOUD : ChlorisCue.SPORES).showAt(this, cloud);
            }
            case CHARM -> {
                playSound(ModSounds.CHARM, 1, 1.4F);
                ChlorisCue.HEART.showFrom(this, List.of(aim.add(0, 1, 0)));
            }
            case MELON -> {
                ChlorisCue.MELON.show(this);
                explode();
            }
            case SUN -> {
                if (!isGrim()) ChlorisCue.SUNLIGHT.showFrom(chloris, List.of(position()));
                else if (canDarken(chloris)) {
                    ((HardChloris) chloris).raiseSun();
                    playSound(ModSounds.CHLORIS_SKY, 1.6F, 0.6F);
                    ChlorisCue.ECLIPSE.showFrom(chloris, List.of(position()));
                }
            }
            case TREE -> playSound(ModSounds.TREE_RISE, 1.6F, 0.8F);
        }
    }

    /** 하트가 닿은 자리에 아직 있는 상대를 홀린다. */
    private void enchant(Chloris chloris) {
        Vec3 place = aim;
        foes(CHARM_RANGE + 3).stream().filter(victim -> victim.position().distanceToSqr(place) < HEART_NEAR * HEART_NEAR).forEach(victim -> charm(victim, chloris));
    }

    /** 뿜어낸 독 홀씨는 식물이 떠난 뒤에도 그 자리에 남는다. */
    private void spread(Chloris chloris) {
        if (tickCount > cloudUntil) {
            // 재가 가라앉으면 검은 웅덩이가 된다.
            if (isGrim() && chloris instanceof HardChloris hard) ChlorisAsh.puddle(this, hard, cloud);
            cloud = null;
            return;
        }
        if (tickCount % 10 != 0) return;
        level().getEntitiesOfClass(LivingEntity.class, new AABB(cloud, cloud).inflate(POISON_RANGE, 2, POISON_RANGE), chloris::isFoe).stream()
                .filter(victim -> victim.position().subtract(cloud).horizontalDistance() < POISON_RANGE)
                .forEach(victim -> victim.addEffect(isGrim() ? new MobEffectInstance(MobEffects.BLINDNESS, ASH_BLIND_TICKS) : new MobEffectInstance(MobEffects.POISON, POISON_TICKS), chloris));
    }

    // ---- 각성한 식물 ----

    /** 검은 해를 하나 더 띄울 수 있는가 */
    private boolean canDarken(Chloris chloris) {
        return chloris instanceof HardChloris hard && hard.isAwake() && hard.suns() < HardChloris.MAX_SUNS && hard.distanceToSqr(this) < SUN_RANGE * SUN_RANGE;
    }

    /** 홀린 상대는 가까운 시든 꽃으로 걸어가며 생기를 빼앗긴다. */
    private void sap(Chloris chloris) {
        if (!sapped.isAlive() || tickCount > sappedUntil) {
            sapped = null;
            return;
        }
        if ((sappedUntil - tickCount) % 15 != 0) return;
        sapped.invulnerableTime = 0;
        if (((HardChloris) chloris).sicken(sapped, damage(), 1)) chloris.heal(SAP_HEAL);
    }

    /** 감옥 안쪽으로 가시가 자라며 점점 더 아프게 찌른다. */
    private void tighten(Chloris chloris) {
        int age = tickCount - cagedSince;
        boolean stands = !level().getEntitiesOfClass(ChlorisPillar.class, new AABB(cageAt, cageAt).inflate(RING_RADIUS + 1), ChlorisPillar::isKey).isEmpty();
        if (age > CAGE_THORNS[CAGE_THORNS.length - 1] || age > CAGE_THORNS[0] / 2 && !stands) {
            cageAt = null;
            return;
        }
        for (int i = 0; i < CAGE_THORNS.length; i++) {
            if (age != CAGE_THORNS[i]) continue;
            level().playSound(null, BlockPos.containing(cageAt), ModSounds.PATH_FLOWER_BURST, getSoundSource(), 1, 0.6F + 0.1F * i);
            ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, cageAt.x, cageAt.y + 1, cageAt.z, 24, RING_RADIUS / 2, 0.6, RING_RADIUS / 2, 0.1);
            for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(cageAt, cageAt).inflate(RING_RADIUS, 2, RING_RADIUS), chloris::isFoe)) {
                if (victim.position().subtract(cageAt).horizontalDistance() < RING_RADIUS - 0.3) victim.hurt(damage(), 1 + i);
            }
        }
    }

    /** 가지들이 둘레에 솟아 가둔다. 하나는 빛나고, 그것을 부수면 모두 무너진다. */
    private void raiseCage() {
        List<Vec3> risen = new ArrayList<>();
        int key = random.nextInt(RING_PILLARS);
        for (int i = 0; i < RING_PILLARS; i++) {
            Vec3 ground = ChlorisPillar.raise(this, aim.add(Vec3.directionFromRotation(0, 360F * i / RING_PILLARS).scale(RING_RADIUS)), ChlorisCue.PILLAR_AT + i / 2, i == key);
            if (ground != null) risen.add(ground);
        }
        if (risen.isEmpty()) return;
        ChlorisCue.PILLARS.showFrom(this, risen);
        cageAt = aim;
        cagedSince = tickCount;
    }

    private void scatterMines(HardChloris chloris) {
        for (int i = 0; i < MINES; i++) {
            Vec3 ground = chloris.groundBelow(position().add(Vec3.directionFromRotation(0, getYRot() + 360F * i / MINES).scale(1.6 + 1.6 * random.nextDouble())).add(0, 1, 0));
            if (ground != null) ChlorisAsh.mine(this, chloris, ground);
        }
    }

    private void bleed() {
        if (!bleeding.isAlive() || tickCount > bleedUntil) bleeding = null;
        else if ((bleedUntil - tickCount) % 20 == 0) bleeding.hurt(damage(), 1);
    }

    /** 한 번은 상대의 뒤를 막는 담을, 다음에는 둘레를 두르는 울타리를 세운다. 발밑에서 솟는 기둥은 사람을 들어 올린다. */
    private void raisePillars() {
        if (isGrim()) {
            raiseCage();
            return;
        }
        Vec3 way = aim.subtract(position()).multiply(1, 0, 1).normalize();
        List<Vec3> places = new ArrayList<>(List.of(aim));
        if (surrounds) {
            for (int i = 0; i < RING_PILLARS; i++) places.add(aim.add(Vec3.directionFromRotation(0, 360F * i / RING_PILLARS).scale(RING_RADIUS)));
        } else {
            // 가운데부터 양옆으로 번갈아 솟는다.
            for (int i = 0; i < WALL_PILLARS; i++) {
                double side = (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * WALL_GAP;
                places.add(aim.add(way.scale(WALL_AWAY)).add(-way.z * side, 0, way.x * side));
            }
        }
        List<Vec3> risen = new ArrayList<>();
        for (Vec3 place : places) {
            Vec3 ground = ChlorisPillar.raise(this, place, ChlorisCue.PILLAR_AT + risen.size(), false);
            if (ground != null) risen.add(ground);
        }
        if (!risen.isEmpty()) ChlorisCue.PILLARS.showFrom(this, risen);
        surrounds = !surrounds;
    }

    // ---- 잡기와 터지기 ----

    /** 가까운 상대 하나를 잡는다. 다른 것에 막 묶였던 상대는 잡지 못한다. */
    private void grab(double range, float damage) {
        snatch(foes(range).stream(), damage);
    }

    private boolean snatch(Stream<LivingEntity> victims, float damage) {
        LivingEntity victim = victims.filter(other -> other.getBbWidth() < 1.6F && CrowdControl.claimBind(other))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (victim == null) return false;
        holdAge = 0;
        entityData.set(HELD, victim.getId());
        playSound(plant() == Plant.TRAP ? ModSounds.TRAP_BITE : ModSounds.VINE_GRAB, 1.5F, 1);
        if (damage > 0) victim.hurt(damage(), damage);
        return true;
    }

    private void hold(float damage, int every) {
        LivingEntity victim = held();
        if (victim == null || !victim.isAlive() || ++holdAge > HOLD_TICKS || victim.isPassenger() || victim.distanceToSqr(this) > 16) {
            release();
            return;
        }
        if (victim instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        // 가시덩굴 뱀은 조일수록 더 아프다.
        if (holdAge % every == 0) victim.hurt(damage(), isGrim() && plant() == Plant.VINE ? holdAge / every : damage);
    }

    private void release() {
        if (!isHolding()) return;
        if (canRoam() && plant() == Plant.TRAP) {
            if (isGrim() && held() != null) WiltMark.leave(held(), WILT_TICKS);
            // 물렸던 자리에서는 놓여난 뒤에도 잠깐 피가 난다.
            bleeding = held();
            bleedUntil = tickCount + BLEED_TICKS;
        }
        entityData.set(HELD, -1);
        freedAt = tickCount;
    }

    private void charm(LivingEntity victim, Chloris chloris) {
        if (!CrowdControl.claimBind(victim)) return;
        level().playSound(null, victim.blockPosition(), ModSounds.CHARM, getSoundSource(), 1, 1.2F);
        ChlorisCue.CHARMED.show(victim);
        Entity goal = chloris;
        if (isGrim() && chloris instanceof HardChloris hard) {
            sapped = victim;
            sappedUntil = tickCount + SAP_TICKS;
            goal = DeadBloom.of(hard).stream().filter(bloom -> bloom.distanceToSqr(victim) < FIELD_RANGE * FIELD_RANGE).min(Comparator.comparingDouble(victim::distanceToSqr)).map(Entity.class::cast).orElse(chloris);
        }
        int ticks = isGrim() ? SAP_TICKS : CHARM_TICKS;
        if (victim instanceof ServerPlayer player) Network.charm(player, goal, ticks);
        else if (victim instanceof Mob mob) mob.getNavigation().moveTo(goal, 1);
    }

    private void explode() {
        playSound(ModSounds.MELON_BURST, 2, 1);
        if (chloris() != null) chloris().ruin(position(), MELON_RANGE);
        ServerLevel world = (ServerLevel) level();
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MELON.defaultBlockState()), getX(), getY() + 0.5, getZ(), 60, 0.6, 0.5, 0.6, 0.2);
        for (LivingEntity victim : foes(MELON_RANGE)) {
            Vec3 gap = victim.position().subtract(position()).multiply(1, 0, 1);
            if (!victim.hurt(damage(), (isGrim() ? GRIM_MELON_DAMAGE : MELON_DAMAGE) * (float) (1 - 0.5 * gap.length() / MELON_RANGE))) continue;
            Vec3 way = gap.normalize().scale(0.6).add(0, 0.35, 0);
            if (victim instanceof ServerPlayer player) Network.push(player, way);
            else victim.setDeltaMovement(way);
        }
        if (isGrim() && chloris() instanceof HardChloris chloris) scatterMines(chloris);
        discard();
    }

    private void heal(Chloris chloris, float amount) {
        chloris.heal(amount);
        playSound(ModSounds.SUNFLOWER_HEAL, 0.8F, 1);
        // 뿌리박힌 해바라기는 햇살 덩굴이 이어 준다.
        if (canRoam()) flowTo(chloris);
    }

    /** 생명력이 클로리스에게 흘러가는 빛줄기 */
    void flowTo(Chloris chloris) {
        Vec3 from = position().add(0, getBbHeight() * 0.8, 0);
        Vec3 gap = chloris.position().add(0, 1.2, 0).subtract(from);
        for (int i = 0; i <= 12; i++) {
            Vec3 place = from.add(gap.scale(i / 12.0));
            ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, place.x, place.y, place.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    // ---- 부수기 ----

    /** 죽으면 클로리스가 화내는가. 자라기 전의 씨앗, 나를 휘감은 넝쿨, 뿌리 착취로 이어진 식물, 아무도 때리지 않은 것은 세지 않는다. */
    private boolean angers(DamageSource source) {
        if (stage() != Stage.GROWN || isLinked() || plant() == Plant.VINE && isHolding() || chloris() == null) return false;
        return source.getEntity() != null && !(source.getEntity() instanceof Enemy) || getKillCredit() != null && !(getKillCredit() instanceof Enemy);
    }

    /** 넝쿨은 가위나 검으로 한 번에 끊긴다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Enemy) return false;
        if (stage() == Stage.WILTING) return false;
        if (plant() == Plant.VINE && stage() == Stage.GROWN && source.getDirectEntity() instanceof LivingEntity attacker) {
            ItemStack tool = attacker.getMainHandItem();
            if (tool.getItem() instanceof SwordItem || tool.getItem() instanceof ShearsItem) amount = Math.max(amount, getMaxHealth());
        }
        return super.hurt(source, amount);
    }

    /** 뽑힌 뿌리박힌 식물은 바로 흩어진다. */
    @Override
    protected void tickDeath() {
        if (canRoam()) super.tickDeath();
        else if (++deathTime >= PLUCKED_TICKS && !level().isClientSide) remove(RemovalReason.KILLED);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) {
            if (angers(source)) chloris().rage.grieve(position());
            release();
            if (!canRoam() && stage() == Stage.GROWN) ChlorisCue.PLUCKED.show(this);
            if (isGrim() && plant() == Plant.SUN && chloris() instanceof HardChloris chloris) chloris.dropSuns();
            // 터지기 전에 캔 수박은 먹을 수 있다.
            if (plant() == Plant.MELON && stage() == Stage.GROWN) spawnAtLocation(new ItemStack(Items.MELON_SLICE, 3 + random.nextInt(3)));
        }
        super.die(source);
    }

    // ---- 제자리에 박힌 몸 ----

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    /** 뿌리박힌 받침 나무는 밟고 올라설 수 있고 길을 막는다. */
    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && stage() == Stage.GROWN && plant() == Plant.TREE && !canRoam();
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.levelzombies.chloris_seed." + (isGrim() ? "grim_" : "") + plant().id());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Plant", plant().ordinal());
        tag.putInt("Stage", stage().ordinal());
        tag.putBoolean("Roams", canRoam());
        tag.putBoolean("Mixed", isMixed());
        tag.putBoolean("Grim", isGrim());
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PLANT, Math.floorMod(tag.getInt("Plant"), Plant.values().length));
        setStage(Stage.values()[Math.floorMod(tag.getInt("Stage"), Stage.values().length)]);
        if (tag.getBoolean("Roams")) harden(tag.getBoolean("Mixed"));
        entityData.set(GRIM, tag.getBoolean("Grim"));
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // 이어진 뿌리는 클로리스까지 뻗는다.
        return super.getBoundingBoxForCulling().inflate(isLinked() ? 24 : 1.5);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AZALEA_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AZALEA_BREAK;
    }
}
