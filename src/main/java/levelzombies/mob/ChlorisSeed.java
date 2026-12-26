package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** 클로리스가 떨어뜨린 씨앗. 자고 있다가 깨어나면 2초 뒤에 색깔마다 다른 식물로 자란다. */
public class ChlorisSeed extends Mob implements Enemy {
    public enum Plant {
        VINE(1.4F, 0.8F, 1.4F, 1, 20, 66),
        POISON(1, 1.2F, 1.3F, 1.1F, 24, 64),
        CHARM(0.8F, 1.8F, 0.9F, 1.9F, 24, 60),
        MELON(1, 1, 1, 0.9F, 36, 0),
        TREE(1, 2.7F, 1.1F, 0.65F, 24, 100),
        SUN(0.8F, 2.2F, 0.9F, 2.1F, 24, 80),
        TRAP(1.2F, 1.4F, 1.3F, 1.4F, 20, 80);

        /** 하드의 식물 */
        private final EntityDimensions size;
        /** 이지의 뿌리박힌 식물 */
        private final EntityDimensions rooted;
        /** 이지의 예고 동작과 스킬 동작의 길이. 모델의 동작과 같다. */
        public final int warnTicks;
        public final int actTicks;

        Plant(float width, float height, float rootedWidth, float rootedHeight, int warnTicks, int actTicks) {
            size = EntityDimensions.scalable(width, height);
            rooted = EntityDimensions.scalable(rootedWidth, rootedHeight);
            this.warnTicks = warnTicks;
            this.actTicks = actTicks;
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

    public enum Stage {SLEEP, GROWING, GROWN}

    /** 뿌리박힌 식물이 하는 일: 기다리다가, 예고하고, 스킬을 쓴다. */
    public enum Mood {IDLE, WARN, ACT}

    private static final EntityDataAccessor<Integer> PLANT = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);
    /** 묶거나 물고 있는 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);

    /** 하드의 식물. 다 자라면 뿌리를 뽑고 걸어 다닌다. */
    private static final EntityDataAccessor<Boolean> ROAMS = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);
    /** 두 색이 섞인 씨앗 */
    private static final EntityDataAccessor<Boolean> MIXED = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ChlorisSeed.class, EntityDataSerializers.INT);

    public static final int GROW_TICKS = 40;
    /** 자란 식물은 20초 뒤에 시든다. */
    private static final int LIFE_TICKS = 400;
    private static final int HOLD_TICKS = 60;
    private static final double WAKE_RANGE = 3;
    private static final double VINE_RANGE = 2;
    private static final double POISON_RANGE = 3;
    private static final int POISON_TICKS = 60;
    private static final double CHARM_RANGE = 5;
    private static final int CHARM_TICKS = 40;
    private static final int MELON_FUSE = 60;
    private static final int ROLLING_MELON_FUSE = 110;
    /** 다 자란 뒤 뿌리를 뽑기까지 */
    public static final int UPROOT_TICKS = 24;
    private static final double ROAM_RANGE = 16;
    private static final double MELON_RANGE = 3.5;
    private static final float MELON_DAMAGE = 9;
    private static final double TREE_RANGE = 1.6;
    private static final float TREE_DAMAGE = 3;
    private static final double SUN_RANGE = 24;
    private static final float SUN_HEAL = 2;
    private static final double TRAP_RANGE = 1.7;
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
    private static final ParticleOptions POISON_CLOUD = new DustParticleOptions(new com.mojang.math.Vector3f(0.6F, 0.3F, 0.75F), 1.6F);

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

    public ChlorisSeed(EntityType<? extends ChlorisSeed> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    public static boolean canGrowAt(Level level, Vec3 place) {
        BlockPos pos = new BlockPos(place);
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
        maxUpStep = 1;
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
        return canRoam() && stage() == Stage.GROWN && tickCount - stageStart > UPROOT_TICKS && !isHolding();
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
            case VINE -> 1.2;
            case POISON -> 1.6;
            case TREE -> 2.5;
            default -> 3.5;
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
        else getNavigation().moveTo(goal, 1);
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
        return owner != null && ((ServerLevel) level).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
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
        return level.getEntity(entityData.get(HELD)) instanceof LivingEntity victim ? victim : null;
    }

    public boolean isHolding() {
        return entityData.get(HELD) >= 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level.isClientSide) {
            if (STAGE.equals(key)) stageStart = tickCount;
            if (HELD.equals(key) && isHolding()) heldAt = tickCount;
            else if (HELD.equals(key)) freedAt = tickCount;
            if (MOOD.equals(key)) moodStart = tickCount;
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
        if (stage() != Stage.SLEEP) return;
        setStage(Stage.GROWING);
        playSound(ModSounds.SEED_WAKE, 1.2F, 1);
    }

    /** 바로 자란다. */
    public void grow() {
        if (stage() == Stage.GROWN) return;
        // 2초 동안 자랄 때는 SEED_WAKE의 끝에 터져 나오는 소리가 들어 있다.
        if (plant() == Plant.TREE) playSound(ModSounds.TREE_RISE, 1.5F, 1);
        else if (stage() == Stage.SLEEP) playSound(ModSounds.TREE_RISE, 1.2F, 1.4F);
        setStage(Stage.GROWN);
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState()), getX(), getY(), getZ(), 15, 0.4, 0.1, 0.4, 0);
        if (plant() == Plant.TREE && canRoam()) lift();
        if (isMixed()) growPartner();
    }

    private void growPartner() {
        entityData.set(MIXED, false);
        Chloris chloris = chloris();
        ChlorisSeed partner = chloris == null ? null : ModMobs.CHLORIS_SEED.get().create(level);
        if (partner == null) return;
        // 놓을 자리가 없으면 같은 자리에 겹쳐 자란다.
        Vec3 place = position();
        for (int i = 0; i < 8; i++) {
            Vec3 beside = position().add(Vec3.directionFromRotation(0, getYRot() + 45 * i).scale(1.3));
            if (!canGrowAt(level, beside)) continue;
            place = beside;
            break;
        }
        partner.moveTo(place.x, place.y, place.z, getYRot(), 0);
        partner.plant(chloris, plant().partner(), getMaxHealth());
        partner.harden(false);
        level.addFreshEntity(partner);
        partner.grow();
    }

    /** 잡힌 것이 아니라 스스로 사라진다. */
    void wither() {
        release();
        ((ServerLevel) level).sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 8, 0.3, 0.3, 0.3, 0.02);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        if (plant() == Plant.TREE && mood() == Mood.ACT) refreshDimensions();
        if (level.isClientSide || !isAlive()) return;
        Chloris chloris = chloris();
        if (chloris == null && tickCount % 20 == 0) {
            wither();
            return;
        }
        int age = tickCount - stageStart;
        if (tossed) {
            if (age < 3 || !onGround) {
                if (age > 100) wither();
                return;
            }
            tossed = false;
            setDeltaMovement(Vec3.ZERO);
            if (canGrowAt(level, position())) wake();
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
                if (age > LIFE_TICKS && (canRoam() || mood() == Mood.IDLE)) wither();
                else if (canRoam()) act(age, chloris);
                else if (chloris != null) actRooted(chloris);
                if (chloris != null && isAlive() && canRoam()) roam(chloris);
            }
        }
    }

    private List<LivingEntity> foes(double range) {
        Chloris chloris = chloris();
        if (chloris == null) return List.of();
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                entity -> chloris.isFoe(entity) && entity.distanceToSqr(this) < range * range);
    }

    private DamageSource damage() {
        return DamageSource.indirectMobAttack(this, chloris());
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
                if (age % 3 == 0) ((ServerLevel) level).sendParticles(POISON_CLOUD, getX(), getY() + 0.6, getZ(), 14, POISON_RANGE / 2, 0.4, POISON_RANGE / 2, 0);
                if (age % 20 == 4) foes(POISON_RANGE).forEach(victim -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), chloris));
            }
            case CHARM -> {
                if (age % 6 == 0) ((ServerLevel) level).sendParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 2, 0.6, 0.3, 0.6, 0);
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
        return foes(TREE_RANGE).stream().filter(victim -> victim.isOnGround() && victim.getY() > getY() + 0.4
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
        if (age == TREE_TOP_AT + 2) level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().deflate(0.1), other -> other != this && other.isAlive() && !(other instanceof Enemy)).forEach(this::standOnTop);
    }

    /** 하늘 꽃의 비가 올 때는 저절로 솟아 비를 막아 준다. */
    void shelter() {
        if (!canRoam() && plant() == Plant.TREE && stage() == Stage.GROWN && mood() == Mood.IDLE) warn();
    }

    private void standOnTop(LivingEntity victim) {
        Vec3 top = new Vec3(getX(), getY() + getBbHeight() + 0.05, getZ());
        if (!level.noCollision(victim, victim.getBoundingBox().move(top.subtract(victim.position())))) return;
        victim.teleportTo(top.x, top.y, top.z);
        // 맞은 힘에 밀려 나무에서 미끄러지지 않게 한다.
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0;
    }

    // ---- 식물마다 하는 일 ----

    private void act(int age, @Nullable Chloris chloris) {
        if (chloris == null) return;
        switch (plant()) {
            case VINE -> {
                if (isHolding()) hold(1, 20);
                else if (age % 5 == 0) grab(VINE_RANGE, 0);
            }
            case TRAP -> {
                if (isHolding()) hold(1, 20);
                else if (age % 5 == 0 && holdAge-- <= 0) grab(TRAP_RANGE, TRAP_DAMAGE);
            }
            case POISON -> {
                if (age % 4 == 0) ((ServerLevel) level).sendParticles(POISON_CLOUD, getX(), getY() + 0.6, getZ(), 10, POISON_RANGE / 2, 0.4, POISON_RANGE / 2, 0);
                if (age % 20 == 10) foes(POISON_RANGE).forEach(victim -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS), chloris));
            }
            case CHARM -> {
                if (age % 10 == 0) ((ServerLevel) level).sendParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 2, 0.5, 0.3, 0.5, 0);
                if (age % 10 == 5) foes(CHARM_RANGE).stream().filter(this::hasLineOfSight).forEach(victim -> charm(victim, chloris));
            }
            case MELON -> {
                if (age == 1) playSound(ModSounds.MELON_FUSE, 1.5F, 1);
                boolean touching = isRoaming() && !foes(1.3).isEmpty();
                if (touching || age >= (canRoam() ? ROLLING_MELON_FUSE : MELON_FUSE)) explode();
            }
            case SUN -> {
                if (age % 20 == 0 && canHeal(chloris)) heal(chloris, SUN_HEAL);
            }
            default -> {
            }
        }
    }

    /** 가까운 상대 하나를 잡는다. 다른 것에 막 묶였던 상대는 잡지 못한다. */
    private void grab(double range, float damage) {
        foes(range).stream().filter(victim -> victim.getBbWidth() < 1.6F && CrowdControl.claimBind(victim))
                .min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(victim -> {
                    holdAge = 0;
                    entityData.set(HELD, victim.getId());
                    playSound(plant() == Plant.TRAP ? ModSounds.TRAP_BITE : ModSounds.VINE_GRAB, 1.5F, 1);
                    if (damage > 0) victim.hurt(damage(), damage);
                });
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
        if (holdAge % every == 0) victim.hurt(damage(), damage);
    }

    private void release() {
        if (!isHolding()) return;
        entityData.set(HELD, -1);
        // 파리지옥이 다시 입을 벌리기까지. 5틱에 하나씩 줄어든다.
        holdAge = 8;
    }

    private void charm(LivingEntity victim, Chloris chloris) {
        if (!CrowdControl.claimBind(victim)) return;
        level.playSound(null, victim.blockPosition(), ModSounds.CHARM, getSoundSource(), 1, 1.2F);
        if (victim instanceof ServerPlayer player) Network.charm(player, chloris, CHARM_TICKS);
        else if (victim instanceof Mob mob) mob.getNavigation().moveTo(chloris, 1);
    }

    private void explode() {
        playSound(ModSounds.MELON_BURST, 2, 1);
        ServerLevel world = (ServerLevel) level;
        world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 3, 0.6, 0.3, 0.6, 0);
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MELON.defaultBlockState()), getX(), getY() + 0.5, getZ(), 60, 0.6, 0.5, 0.6, 0.2);
        for (LivingEntity victim : foes(MELON_RANGE)) {
            Vec3 gap = victim.position().subtract(position()).multiply(1, 0, 1);
            if (!victim.hurt(damage(), MELON_DAMAGE * (float) (1 - 0.5 * gap.length() / MELON_RANGE))) continue;
            Vec3 way = gap.normalize().scale(0.6).add(0, 0.35, 0);
            if (victim instanceof ServerPlayer player) Network.push(player, way);
            else victim.setDeltaMovement(way);
        }
        discard();
    }

    /** 나무가 솟으면서 둘레에 선 사람을 꼭대기로 들어 올린다. */
    private void lift() {
        for (LivingEntity victim : foes(TREE_RANGE)) {
            victim.hurt(damage(), TREE_DAMAGE);
            if (victim.getBbWidth() <= 1.2F) standOnTop(victim);
        }
    }

    private void heal(Chloris chloris, float amount) {
        chloris.heal(amount);
        playSound(ModSounds.SUNFLOWER_HEAL, 0.8F, 1);
        flowTo(chloris);
    }

    /** 생명력이 클로리스에게 흘러가는 빛줄기 */
    void flowTo(Chloris chloris) {
        Vec3 from = position().add(0, getBbHeight() * 0.8, 0);
        Vec3 gap = chloris.position().add(0, 1.2, 0).subtract(from);
        for (int i = 0; i <= 12; i++) {
            Vec3 place = from.add(gap.scale(i / 12.0));
            ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, place.x, place.y, place.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    // ---- 부수기 ----

    /** 넝쿨은 가위나 검으로 한 번에 끊긴다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level.isClientSide && source.getEntity() instanceof Enemy) return false;
        if (plant() == Plant.VINE && stage() == Stage.GROWN && source.getDirectEntity() instanceof LivingEntity attacker) {
            ItemStack tool = attacker.getMainHandItem();
            if (tool.getItem() instanceof SwordItem || tool.getItem() instanceof ShearsItem) amount = Math.max(amount, getMaxHealth());
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (!level.isClientSide) {
            release();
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

    /** 다 자란 나무는 밟고 올라설 수 있고 길을 막는다. */
    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && stage() == Stage.GROWN && plant() == Plant.TREE;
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
        return new TranslatableComponent("entity.levelzombies.chloris_seed." + plant().id());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Plant", plant().ordinal());
        tag.putInt("Stage", stage().ordinal());
        tag.putBoolean("Roams", canRoam());
        tag.putBoolean("Mixed", isMixed());
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PLANT, Math.floorMod(tag.getInt("Plant"), Plant.values().length));
        setStage(Stage.values()[Math.floorMod(tag.getInt("Stage"), Stage.values().length)]);
        if (tag.getBoolean("Roams")) harden(tag.getBoolean("Mixed"));
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.5);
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
