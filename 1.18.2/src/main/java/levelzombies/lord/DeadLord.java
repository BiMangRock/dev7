package levelzombies.lord;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.ability.Motion;
import levelzombies.ability.Mount;
import levelzombies.ability.Sides;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** 여러 좀비가 뭉친 괴물. 체력이 깎일 때마다 좀비가 한 마리씩 떨어져 나오고, 남은 수가 모습을 정한다. */
public class DeadLord extends Monster {
    /** 몸에 뭉쳐 있는 좀비 한 마리. 떨어져 나올 때 그대로 되돌린다. */
    record Member(Kind kind, CompoundTag tag) {
    }

    private static final EntityDataAccessor<String> CREW = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MUTANT = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);
    /** 지금 쓰는 스킬의 번호 + 1. 0이면 쓰고 있지 않다. */
    private static final EntityDataAccessor<Integer> SKILL = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RAGE = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HANGING = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.BOOLEAN);

    /** 어떤 장면으로 일어섰는가. Rise의 번호 + 1이고, 태어난 직후에만 0이 아니다. */
    private static final EntityDataAccessor<Integer> RISE = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);
    /** 노려보는 상대의 번호. 없으면 -1 */
    private static final EntityDataAccessor<Integer> AIM = SynchedEntityData.defineId(DeadLord.class, EntityDataSerializers.INT);

    /** [폭주]가 터지는 횟수 */
    static final int BURST_RAGE = 5;
    private static final double MEMBER_HEALTH_MIN = 18;
    private static final double MEMBER_HEALTH_MAX = 80;
    private static final int REJOIN_TICKS = 48;
    private static final double REJOIN_RANGE = 12;
    private static final int LOST_OWNER_TICKS = 200;
    /** 습격하려고 매달릴 때 발에서 몸의 자리까지 */
    public static final double HANG_DEPTH = 1.5;
    private static final double SEAT_HEIGHT = 18.5 / 16;
    private static final double MAX_CEILING = 12;
    private static final int DIZZY_TICKS = 20;
    private static final float DIZZY_DAMAGE = 1.5F;

    private final ServerBossEvent bossBar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Member> members = new ArrayList<>();
    /** 떨어져 나온 좀비들. 힐러가 섞여 있으면 다시 붙인다. */
    private final List<UUID> loose = new ArrayList<>();
    final LordSkills skills = new LordSkills(this);
    @Nullable
    private UUID owner;
    /** 좀비 한 마리 몫의 체력 */
    private float share = 20;
    private int born = Form.STEP;
    float power = 10;
    private int ownerGone;
    private int breather = 30;
    int dizzy;
    /** 마지막으로 다친 시각 */
    int hurtAt = -100;
    /** 모두 흩어지며 끝나는 중인가 */
    private boolean ending;
    private float flip;
    private float flipBefore;
    private float climb;
    private float climbBefore;
    /** 스킬이 시작된 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int skillStart;
    private Mix mix = new Mix(List.of(), 0, 0);
    private Form form = Form.THREE;
    /** 이 틱까지는 일어서느라 움직이지 않는다. */
    private int standUntil;

    // 화면에서만 쓰는 것
    @Nullable
    private Rise rise;
    @Nullable
    private Mix shedMix;
    private int shedAt = -1000;
    @Nullable
    private Form shrunkFrom;
    private Mix shrunkMix = mix;
    private int shrunkAt = -1000;
    @Nullable
    private Vec3 seatedFrom;
    private int seatedAt;

    public DeadLord(EntityType<? extends DeadLord> type, Level level) {
        super(type, level);
        maxUpStep = 1.25F;
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CREW, "aaa");
        entityData.define(FORM, 0);
        entityData.define(MUTANT, 0);
        entityData.define(SKILL, 0);
        entityData.define(RAGE, 0);
        entityData.define(HANGING, false);
        entityData.define(CLIMBING, false);
        entityData.define(RISE, 0);
        entityData.define(AIM, -1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StillGoal());
        goalSelector.addGoal(2, new ChaseGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Enemy.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---- 태어나기 ----

    /** 이 장면으로 일어선다. 월드에 넣기 전에 부른다. */
    void riseUp(Rise rise) {
        entityData.set(RISE, rise.ordinal() + 1);
        standUntil = Rise.STAND_TICKS;
    }

    private boolean isRising() {
        return tickCount < standUntil;
    }

    /** 월드에 넣기 전에 부른다. total은 갈라지기 전에 모인 수 */
    void assemble(List<Member> crew, int total, Mutant mutant, @Nullable UUID owner, double health, double power) {
        this.owner = owner;
        entityData.set(MUTANT, mutant.ordinal());
        members.addAll(crew);
        born = crew.size();
        share = (float) Math.min(1000.0 / born, Math.max(MEMBER_HEALTH_MIN, Math.min(MEMBER_HEALTH_MAX, health)));
        this.power = (float) power;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(share * born);
        setHealth(getMaxHealth());
        sortMembers();
        form = Form.whenMerged(total);
        reshape();
    }

    private void sortMembers() {
        int[] counts = new int[Kind.values().length];
        for (Member member : members) counts[member.kind.ordinal()]++;
        // 뒤에서부터 떨어진다. 일반 좀비가 먼저, 그다음 적게 섞인 종류다.
        members.sort(Comparator.comparing((Member member) -> member.kind == Kind.NORMAL)
                .thenComparingInt(member -> -counts[member.kind.ordinal()]).thenComparing(Member::kind));
        StringBuilder crew = new StringBuilder();
        for (Member member : members) crew.append(Mix.letter(member.kind));
        entityData.set(CREW, crew.toString());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CREW.equals(key) || MUTANT.equals(key)) {
            Mix before = mix;
            mix = Mix.read(entityData.get(CREW), each());
            if (level.isClientSide && tickCount > 1 && mix.total() < before.total()) {
                shedMix = before;
                shedAt = tickCount;
            }
        } else if (FORM.equals(key)) {
            Form before = form;
            form = Form.values()[entityData.get(FORM)];
            refreshDimensions();
            if (level.isClientSide && tickCount > 1 && form.ordinal() < before.ordinal()) {
                shrunkFrom = before;
                shrunkMix = shedMix == null ? mix : shedMix;
                shrunkAt = tickCount;
            }
        } else if (RISE.equals(key)) {
            if (level.isClientSide && entityData.get(RISE) > 0) rise = Rise.values()[entityData.get(RISE) - 1];
        } else if (SKILL.equals(key)) {
            skillStart = tickCount;
        }
    }

    /** 갈라진 [거울]은 한 마리를 둘로 친다. */
    private int each() {
        return mutant() == Mutant.MIRROR ? 2 : 1;
    }

    /** 지금 수에 맞는 모습으로 바꾼다. */
    private void reshape() {
        if (mix.total() > 0) form = Form.whenShed(Math.min(mix.total(), form.most()));
        entityData.set(FORM, form.ordinal());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(form.speed * (1 + 0.1 * rage()));
        refreshDimensions();
        bossBar.setName(getDisplayName());
        bossBar.setOverlay(born == 12 ? BossEvent.BossBarOverlay.NOTCHED_12 : born == 6 ? BossEvent.BossBarOverlay.NOTCHED_6 : BossEvent.BossBarOverlay.PROGRESS);
    }

    // ---- 모습 ----

    public Form form() {
        return form;
    }

    /** 태어날 때의 수 */
    public int born() {
        return born;
    }

    /** 이 괴물을 만든 네크로맨서. 이미 없으면 null */
    @Nullable
    public Zombie maker() {
        return owner();
    }

    public Mix mix() {
        return mix;
    }

    public Mutant mutant() {
        return Mutant.values()[entityData.get(MUTANT)];
    }

    public int rage() {
        return entityData.get(RAGE);
    }

    /** [뒤집힌] 돌연변이가 천장에 붙어 있는가 */
    public boolean isHanging() {
        return entityData.get(HANGING);
    }

    @Nullable
    public Skill skill() {
        int id = entityData.get(SKILL);
        return id == 0 ? null : Skill.values()[id - 1];
    }

    /** 화면에서만 쓰는 몸이 스킬의 동작을 하게 한다. */
    public void pretend(@Nullable Skill skill) {
        entityData.set(SKILL, skill == null ? 0 : skill.ordinal() + 1);
        skillStart = tickCount;
    }

    /** 스킬이 시작된 뒤의 틱 */
    public int skillAge() {
        return tickCount - skillStart;
    }

    /** [시체 파도]로 몸이 무너져 있는 동안 */
    public boolean isScattered() {
        return skill() == Skill.WAVE && skillAge() >= LordSkills.WAVE_OUT && skillAge() < LordSkills.WAVE_BACK;
    }

    public float size() {
        return (mutant() == Mutant.MIRROR ? 0.8F : 1) * (1 + 0.13F * rage());
    }

    @Override
    public Component getName() {
        if (hasCustomName()) return super.getName();
        Component name = new TranslatableComponent("levelzombies.lord." + (form == null ? Form.THREE : form).id());
        return mutant() == Mutant.NONE ? name : new TranslatableComponent("levelzombies.lord.mutant." + mutant().id(), name);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return form == null ? super.getDimensions(pose) : form.body;
    }

    public AABB hitBox() {
        double half = form.hitWidth * size() / 2;
        return new AABB(getX() - half, getY(), getZ() - half, getX() + half, getY() + form.hitHeight * size(), getZ() + half);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return hitBox().inflate(3);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isScattered() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- 화면에서 보는 것 ----

    /** 일어서는 장면. 장면 없이 나타났으면 null */
    @Nullable
    public Rise rise() {
        return rise;
    }

    /** 노려보는 상대. 없거나 보이지 않으면 null */
    @Nullable
    public Entity aim() {
        return entityData.get(AIM) < 0 ? null : level.getEntity(entityData.get(AIM));
    }

    /** 좀비가 떨어져 나간 뒤의 틱 */
    public float sinceShed(float partial) {
        return tickCount + partial - shedAt;
    }

    /** 한 단계 작아진 뒤의 틱 */
    public float sinceShrunk(float partial) {
        return tickCount + partial - shrunkAt;
    }

    /** 작아지기 전의 모습과 섞여 있던 좀비 */
    @Nullable
    public Form shrunkFrom() {
        return shrunkFrom;
    }

    public Mix shrunkMix() {
        return shrunkMix;
    }

    /** 왕좌로 뛰어오르기 시작한 자리와 그 뒤의 틱 */
    @Nullable
    public Vec3 seatedFrom() {
        return seatedFrom;
    }

    public float sinceSeated(float partial) {
        return tickCount + partial - seatedAt;
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        if (!level.isClientSide || rise == null || tickCount < 2) return;
        seatedFrom = rider.position();
        seatedAt = tickCount;
    }

    // ---- 왕좌 ----

    @Override
    public void positionRider(Entity rider) {
        if (!hasPassenger(rider)) return;
        double height = isHanging() ? form.hitHeight - SEAT_HEIGHT - rider.getBbHeight() : SEAT_HEIGHT;
        Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(-1 / 16.0);
        rider.setPos(getX() + back.x, getY() + height, getZ() + back.z);
    }

    @Override
    public boolean canBeControlledByRider() {
        return false;
    }

    @Override
    public boolean shouldRiderFaceForward(Player player) {
        return true;
    }

    @Nullable
    Zombie owner() {
        return owner != null && level instanceof ServerLevel server && server.getEntity(owner) instanceof Zombie zombie && zombie.isAlive() ? zombie : null;
    }

    @Nullable
    UUID ownerId() {
        return owner;
    }

    void seat() {
        Zombie king = owner();
        if (form == Form.KING && king != null && king.getVehicle() == null) king.startRiding(this, true);
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide) return;
        flipBefore = flip;
        climbBefore = climb;
        flip = Mth.approach(flip, isHanging() || isAmbushing() ? 1 : 0, 0.2F);
        climb = Mth.approach(climb, entityData.get(CLIMBING) ? 1 : 0, 0.15F);
    }

    /** [천장 습격]으로 매달려 있는 동안 */
    public boolean isAmbushing() {
        return skill() == Skill.AMBUSH && skillAge() < LordSkills.AMBUSH_DROP;
    }

    /** 화면에서 거꾸로 뒤집힌 정도. 0에서 1까지 */
    public float flip(float partial) {
        return Mth.lerp(partial, flipBefore, flip);
    }

    /** 화면에서 벽에 붙어 선 정도. 0에서 1까지 */
    public float climb(float partial) {
        return Mth.lerp(partial, climbBefore, climb);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (!checkOwner()) return;
        LivingEntity foe = getTarget();
        entityData.set(AIM, foe == null || !foe.isAlive() ? -1 : foe.getId());
        if (tickCount == 5) entityData.set(RISE, 0);
        if (isRising()) {
            if (foe != null) turnTo(Stage.yawTo(position(), foe.position()));
            breather--;
            // 다 일어서면 싸우기 전에 왕부터 앉힌다.
            if (tickCount == standUntil - 1) seat();
            return;
        }
        if (dizzy > 0) dizzy--;
        Skill skill = skill();
        if (skill != null) {
            int age = skillAge();
            skills.tick(skill, age);
            if (age >= skill.ticks()) stopSkill();
        } else if (dizzy == 0) {
            breather--;
            LivingEntity target = getTarget();
            if (breather <= 0 && target != null && target.isAlive() && canStart()) {
                Skill next = skills.choose(distanceTo(target), getHealth() / getMaxHealth());
                if (next != null) start(next, target);
            }
            if (form == Form.KING && tickCount % 20 == 0) seat();
        }
        hang();
        if (tickCount % REJOIN_TICKS == 0 && mix.count(Kind.HEALER) > 0) rejoin();
        entityData.set(CLIMBING, form == Form.SPIDER && horizontalCollision && skill() == null && !isHanging());
    }

    private boolean canStart() {
        return isHanging() || onGround || isInWater() || onClimbable();
    }

    /** 부른 네크로맨서가 죽으면 10초 뒤 흩어진다. */
    private boolean checkOwner() {
        if (owner == null || owner() != null) {
            ownerGone = 0;
            return true;
        }
        if (++ownerGone < LOST_OWNER_TICKS) return true;
        ending = true;
        members.clear();
        kill();
        return false;
    }

    void start(Skill skill, LivingEntity target) {
        if (isHanging()) dropDown();
        getNavigation().stop();
        entityData.set(SKILL, skill.ordinal() + 1);
        skillStart = tickCount;
        skills.begin(skill, target);
    }

    /** 하던 스킬을 멈추고 이 스킬을 쓴다. 이 모습이 쓸 수 없는 스킬이면 false */
    public boolean cast(Skill skill, LivingEntity target) {
        if (!skill.fits(form)) return false;
        stopSkill();
        start(skill, target);
        return true;
    }

    void stopSkill() {
        Skill skill = skill();
        if (skill == null) return;
        skills.end(skill);
        entityData.set(SKILL, 0);
        skillStart = tickCount;
        breather = (int) ((form == Form.SPIDER ? 14 : 22) * (1 - 0.12 * rage())) + random.nextInt(14);
    }

    /** 이 틱 동안은 새 스킬을 쓰지 않는다. */
    public void breathe(int ticks) {
        breather = ticks;
    }

    void makeDizzy() {
        dizzy = DIZZY_TICKS;
    }

    // ---- 천장과 벽 ----

    /** 머리 위 천장까지의 높이. 없으면 음수 */
    double ceiling(double x, double y, double z) {
        Vec3 from = new Vec3(x, y + 0.5, z);
        HitResult hit = level.clip(new ClipContext(from, from.add(0, MAX_CEILING, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? -1 : hit.getLocation().y - y;
    }

    /** [뒤집힌]: 공격하지 않는 동안 천장에, 천장이 없으면 영혼 실에 매달려 표적을 따라간다. */
    private void hang() {
        if (mutant() != Mutant.FLIPPED || isScattered()) return;
        if (skill() != null || dizzy > 0) {
            if (isHanging()) dropDown();
            return;
        }
        LivingEntity target = getTarget();
        if (!isHanging() && (target == null || !onGround || breather > 12)) return;
        Vec3 floor = level.clip(new ClipContext(position().add(0, 0.2, 0), position().add(0, -MAX_CEILING * 2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getLocation();
        double room = ceiling(getX(), floor.y, getZ());
        double top = room < 0 ? form.hitHeight + 3 : room;
        if (target == null || top < form.hitHeight + 1.2) {
            if (isHanging()) dropDown();
            return;
        }
        entityData.set(HANGING, true);
        setNoGravity(true);
        getNavigation().stop();
        Vec3 gap = target.position().subtract(position()).multiply(1, 0, 1);
        Vec3 step = gap.length() < 1.5 ? Vec3.ZERO : gap.normalize().scale(form.speed * 0.6);
        double rise = Math.max(-0.4, Math.min(0.4, floor.y + top - form.hitHeight - getY()));
        setDeltaMovement(Vec3.ZERO);
        move(MoverType.SELF, step.add(0, rise, 0));
        turnTo(Stage.yawTo(position(), target.position()));
    }

    private void dropDown() {
        entityData.set(HANGING, false);
        setNoGravity(false);
        setDeltaMovement(0, -0.8, 0);
    }

    @Override
    public boolean onClimbable() {
        return entityData.get(CLIMBING) || super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    void turnTo(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    // ---- 때리기 ----

    boolean isFoe(LivingEntity entity) {
        return entity.isAlive() && entity != this && !(entity instanceof Enemy) && (Sides.isFoe(entity) || entity == getTarget());
    }

    List<LivingEntity> foes(Vec3 center, double range) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range, range + 1, range), entity -> {
            double x = entity.getX() - center.x, z = entity.getZ() - center.z, reach = range + entity.getBbWidth() / 2;
            return isFoe(entity) && x * x + z * z <= reach * reach && entity.getY() < center.y + range + 1 && entity.getY(1) > center.y - range;
        });
    }

    /** 벽 너머는 때리지 않는다. */
    boolean canReach(LivingEntity victim) {
        Vec3 from = position().add(0, form.body.height * 0.6, 0);
        return level.clip(new ClipContext(from, victim.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS
                || level.clip(new ClipContext(from, victim.position().add(0, 0.3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    boolean strike(LivingEntity victim, double factor) {
        victim.invulnerableTime = 0;
        double damage = power * form.strength * factor * (mutant() == Mutant.MIRROR ? 0.6 : 1) * (1 + 0.1 * rage());
        return victim.hurt(new EntityDamageSource("levelzombies.lord", this), (float) damage);
    }

    static void fling(LivingEntity victim, Vec3 speed) {
        if (victim instanceof ServerPlayer player) Network.push(player, speed);
        else victim.setDeltaMovement(victim.getDeltaMovement().add(speed));
        victim.hasImpulse = true;
    }

    void sound(SoundEvent sound, double volume, double pitch) {
        playSound(sound, (float) volume, (float) pitch);
    }

    // ---- 다치고 흩어지기 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level.isClientSide || isScattered() && !source.isBypassInvul()) return false;
        if (source == DamageSource.IN_WALL || source == DamageSource.CACTUS || source == DamageSource.SWEET_BERRY_BUSH) return false;
        return super.hurt(source, dizzy > 0 ? amount * DIZZY_DAMAGE : amount);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        hurtAt = tickCount;
        if (getHealth() <= 0 || ending) return;
        if (mutant() == Mutant.RAMPAGE) {
            int rage = Math.min(BURST_RAGE - 1, (int) ((1 - getHealth() / getMaxHealth()) * BURST_RAGE));
            if (rage <= rage()) return;
            entityData.set(RAGE, rage);
            sound(ModSounds.LORD_RAGE, 2, 0.9 + 0.1 * rage);
            reshape();
            return;
        }
        while (members.size() > 1 && getHealth() <= share * (members.size() - 1)) shed();
    }

    /** 좀비 한 마리가 떨어져 나온다. */
    private void shed() {
        Form before = form;
        release(members.remove(members.size() - 1));
        sortMembers();
        reshape();
        if (form == before) {
            sound(ModSounds.LORD_SHED, 1.2, 1);
            Stage.show(Scene.LORD, this, 0, LordCue.SHED.number());
            return;
        }
        // 무너져 작아지면 쓰던 스킬도 끊긴다.
        stopSkill();
        Stage.show(Scene.STOP, this);
        if (before == Form.KING) ejectPassengers();
        Stage.show(Scene.LORD, this, 0, LordCue.SHRINK.number());
        sound(ModSounds.LORD_SHRINK, 2, 1);
    }

    private void release(Member member) {
        if (!(EntityType.create(member.tag.copy(), level).orElse(null) instanceof Zombie zombie)) return;
        Vec3 place = Motion.findFloor(this, getX() + (random.nextDouble() - 0.5) * 4, getZ() + (random.nextDouble() - 0.5) * 4);
        if (place == null) place = position();
        zombie.moveTo(getX(), getY(0.5), getZ(), random.nextFloat() * 360, 0);
        zombie.setUUID(UUID.randomUUID());
        Vec3 toward = place.subtract(position()).multiply(0.14, 0, 0.14);
        zombie.setDeltaMovement(toward.x, 0.35, toward.z);
        zombie.fallDistance = -8;
        ZombieData data = ZombieData.get(zombie);
        if (data != null) {
            data.forgetHorse();
            ZombieStats.refresh(zombie, data);
        }
        zombie.setHealth(zombie.getMaxHealth() / 2);
        if (!level.addFreshEntity(zombie)) return;
        zombie.setTarget(getTarget());
        loose.add(zombie.getUUID());
    }

    /** 힐러가 섞여 있으면 떨어진 좀비를 하나씩 다시 붙인다. 이미 작아진 단계는 되돌리지 못한다. */
    private void rejoin() {
        if (mix.total() + each() > form.most() || members.size() >= born || mutant() == Mutant.RAMPAGE) return;
        for (UUID id : List.copyOf(loose)) {
            if (!(((ServerLevel) level).getEntity(id) instanceof Zombie zombie) || !zombie.isAlive()) {
                loose.remove(id);
                continue;
            }
            if (zombie.distanceToSqr(this) > REJOIN_RANGE * REJOIN_RANGE) continue;
            Stage.show(Scene.LORD, this, null, 0, LordCue.REJOIN.number(), List.of(zombie.position()));
            members.add(pack(zombie));
            loose.remove(id);
            zombie.ejectPassengers();
            zombie.discard();
            sortMembers();
            reshape();
            // 여럿이 싸워 체력이 늘었으면 돌아온 한 마리의 몫도 그만큼 크다.
            float worth = getMaxHealth() / born;
            setHealth(Math.min(worth * members.size(), getHealth() + worth));
            sound(ModSounds.LORD_REJOIN, 1.2, 1);
            return;
        }
    }

    static Member pack(Zombie zombie) {
        CompoundTag tag = new CompoundTag();
        Entity horse = zombie.getVehicle();
        zombie.stopRiding();
        if (horse != null && Mount.isMount(horse)) horse.discard();
        zombie.saveAsPassenger(tag);
        tag.remove(Entity.UUID_TAG);
        tag.remove("Leash");
        ZombieData data = ZombieData.get(zombie);
        // 떨어져 나올 때 저장한 몸이 그대로 나온다.
        if (data != null) data.stomach().empty();
        Kind kind = data == null || data.kind() == Kind.NECROMANCER || data.kind() == Kind.FISHER ? Kind.NORMAL : data.kind().inCrew();
        return new Member(kind, tag);
    }

    @Override
    public void die(DamageSource source) {
        if (level.isClientSide || dead) {
            super.die(source);
            return;
        }
        boolean burst = mutant() == Mutant.RAMPAGE && !ending;
        ending = true;
        skills.end(skill());
        ejectPassengers();
        for (Member member : members) release(member);
        members.clear();
        Stage.show(Scene.LORD, this, 0, (burst ? LordCue.BURST : LordCue.END).number());
        if (burst) {
            sound(ModSounds.LORD_BURST, 3, 1);
            for (LivingEntity foe : foes(position(), 5)) {
                if (!strike(foe, 1.8)) continue;
                fling(foe, foe.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.5, 0));
            }
        }
        super.die(source);
    }

    /** 쓰러지는 모습 없이 그 자리에서 흩어진다. */
    @Override
    protected void tickDeath() {
        if (!level.isClientSide) remove(RemovalReason.KILLED);
    }

    @Override
    protected int getExperienceReward(Player player) {
        return (mutant() == Mutant.NONE ? 5 : mutant() == Mutant.MIRROR ? 10 : 15) * born;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        // 돌연변이만 물건을 떨어뜨린다. 다시 합칠 수 있는 보통의 합체로 보석을 캐지 못하게 한다.
        if (mutant() == Mutant.NONE || !byPlayer) return;
        drop(Items.DIAMOND, 1 + random.nextInt(1 + born / 4 + looting));
        if (random.nextInt(100) < 10 + 2 * born + 5 * looting) drop(Items.NETHERITE_SCRAP, 1);
    }

    private void drop(Item item, int count) {
        ItemEntity dropped = spawnAtLocation(new ItemStack(item, count));
        if (dropped != null) dropped.setExtendedLifetime();
    }

    // ---- 게임의 규칙 ----

    int crewSize() {
        return members.size();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || owner != null;
    }

    /** 보스다. 신화 무기도 돌로 만들거나 묶지 못한다. */
    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.LORD_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.LORD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.LORD_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return new float[]{1.1F, 1.2F, 0.95F, 0.85F}[form.ordinal()] + random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(form == Form.SPIDER ? ModSounds.LORD_SPIDER_STEP : ModSounds.LORD_STEP, form == Form.THREE ? 0.3F : 0.6F, form == Form.THREE ? 1.3F : 1);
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (Member member : members) {
            CompoundTag one = new CompoundTag();
            one.putString("Kind", member.kind.id());
            one.put("Zombie", member.tag);
            list.add(one);
        }
        tag.put("Crew", list);
        ListTag gone = new ListTag();
        for (UUID id : loose) gone.add(NbtUtils.createUUID(id));
        tag.put("Loose", gone);
        tag.putString("Form", form.id());
        tag.putString("Mutant", mutant().id());
        tag.putInt("Rage", rage());
        tag.putInt("Born", born);
        tag.putFloat("Share", share);
        tag.putFloat("Power", power);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(false);
        if (!tag.contains("Crew")) return;
        members.clear();
        for (Tag each : tag.getList("Crew", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) each;
            members.add(new Member(Kind.byId(one.getString("Kind")), one.getCompound("Zombie")));
        }
        loose.clear();
        for (Tag id : tag.getList("Loose", Tag.TAG_INT_ARRAY)) loose.add(NbtUtils.loadUUID(id));
        entityData.set(MUTANT, Mutant.byId(tag.getString("Mutant")).ordinal());
        entityData.set(RAGE, tag.getInt("Rage"));
        born = Math.max(1, tag.getInt("Born"));
        share = tag.getFloat("Share");
        power = tag.getFloat("Power");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        for (Form each : Form.values()) if (each.id().equals(tag.getString("Form"))) form = each;
        sortMembers();
        reshape();
    }

    // ---- 움직임 ----

    private final class StillGoal extends Goal {
        private StillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            Skill skill = skill();
            return isRising() || dizzy > 0 || isHanging() || skill != null && !skill.walks();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    private final class ChaseGoal extends Goal {
        private int again;

        private ChaseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            if (distanceTo(target) < form.hitWidth / 2 + 1) {
                getNavigation().stop();
            } else if (--again <= 0) {
                again = 8;
                getNavigation().moveTo(target, 1);
            }
            // 길이 끊긴 높은 곳은 벽을 타고 곧장 오른다.
            if (form == Form.SPIDER && getNavigation().isDone() && target.getY() > getY() + 1) {
                getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
