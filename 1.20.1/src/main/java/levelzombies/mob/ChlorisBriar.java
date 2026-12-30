package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** 하드 클로리스가 땅에 남기는 것: 자라나는 가시, 뿌리 감옥, 검은 하늘 꽃과 거기서 떨어지는 것, 가시밭, 불타는 길 */
public class ChlorisBriar extends Entity {
    public enum Form {
        /** 날거나 돌진한 자리에 남는 가시 */
        PATCH(240),
        CAGE(0),
        /** 검은 하늘 꽃 밑의 가시밭 */
        BED(120),
        /** 하늘에서 떨어지는 독 방울과 가시 */
        VENOM(FALL_TICKS), SPIKE(FALL_TICKS),
        SKY(RAIN_TO + 24),
        FIRE(60);

        /** 저절로 사라지기까지. 0이면 따로 정한다. */
        private final int life;

        Form(int life) {
            this.life = life;
        }
    }

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.INT);
    /** 큰 가시로 다시 자라는가 */
    private static final EntityDataAccessor<Boolean> GROWS = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.BOOLEAN);
    /** 시들어 무너지는 중인가 */
    private static final EntityDataAccessor<Boolean> OVER = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.BOOLEAN);
    /** 가둔 상대의 엔티티 번호, 없으면 -1 */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.INT);
    /** 바로 앞에 떨어져 덩굴로 이어진 가시, 없으면 -1 */
    private static final EntityDataAccessor<Integer> BEFORE = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.INT);
    /** 감옥이 맞은 횟수 */
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.INT);
    /** 검은 하늘 꽃의 반지름 (블록) */
    private static final EntityDataAccessor<Float> WIDE = SynchedEntityData.defineId(ChlorisBriar.class, EntityDataSerializers.FLOAT);

    /** 땅이 갈라지기 시작하는 때, 큰 가시가 솟기 시작하는 때, 다 자란 때 */
    public static final int CRACK_AT = 30;
    public static final int REGROW_AT = CRACK_AT + 20;
    private static final int GROWN_AT = REGROW_AT + 10;
    public static final int MAX_PATCHES = 24;
    private static final int PRICK_FROM = 8;
    /** 이 안에 이만큼 가까이 떨어진 가시끼리 덩굴로 이어진다. */
    private static final int LINK_TICKS = 30;
    private static final double LINK_RANGE = 3.5;
    private static final float SMALL_DAMAGE = 2;
    private static final float GROWN_DAMAGE = 3;
    private static final double SMALL_RANGE = 0.8;
    private static final double GROWN_RANGE = 1.25;

    public static final int CAGE_AT = 20;
    private static final double CAGE_RANGE = 1.2;
    private static final float CAGE_DAMAGE = 2;
    public static final int CAGE_HITS = 3;
    /** 아무도 못 가둔 감옥이 서 있는 시간 */
    private static final int EMPTY_TICKS = 16;

    public static final int FALL_TICKS = 16;
    public static final int RAIN_FROM = 24;
    public static final int RAIN_TO = 104;
    public static final double SKY_ABOVE = 9;
    public static final double SKY_RANGE = 7;
    private static final double LAND_RANGE = 1.2;
    private static final float VENOM_DAMAGE = 3;
    static final int VENOM_TICKS = 60;
    private static final float SPIKE_DAMAGE = 5;
    private static final double BED_RANGE = 1.4;
    private static final double BED_GAP = 2.2;
    private static final int MAX_BEDS = 12;
    private static final float BED_DAMAGE = 1;

    private static final double FIRE_RANGE = 1.1;
    private static final float FIRE_DAMAGE = 2;
    private static final float BURNT_PLANT = 8;

    @Nullable
    private UUID owner;
    /** 무너지기 시작한 tickCount. 서버와 화면 쪽이 따로 센다. */
    private int overAt = -1;
    private int holdTicks;
    private int holdUntil;

    public ChlorisBriar(EntityType<? extends ChlorisBriar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    // ---- 놓기 ----

    @Nullable
    private static ChlorisBriar create(HardChloris chloris, Form form, Vec3 place) {
        ChlorisBriar briar = ModMobs.CHLORIS_BRIAR.get().create(chloris.level());
        if (briar == null) return null;
        briar.owner = chloris.getUUID();
        briar.entityData.set(FORM, form.ordinal());
        briar.setPos(place);
        briar.setYRot(chloris.getRandom().nextFloat() * 360);
        briar.refreshDimensions();
        return briar;
    }

    /** 가시 한 무더기. 너무 많으면 가장 오래된 것부터 시든다. */
    static void prickle(HardChloris chloris, Vec3 ground, boolean grows) {
        List<ChlorisBriar> old = of(chloris, Form.PATCH);
        if (old.size() >= MAX_PATCHES) old.stream().max(Comparator.comparingInt(patch -> patch.tickCount)).ifPresent(ChlorisBriar::finish);
        ChlorisBriar patch = create(chloris, Form.PATCH, ground);
        if (patch == null) return;
        patch.entityData.set(GROWS, grows);
        old.stream().filter(before -> before.tickCount < LINK_TICKS && before.distanceToSqr(ground) < LINK_RANGE * LINK_RANGE)
                .min(Comparator.comparingInt(before -> before.tickCount)).ifPresent(before -> patch.entityData.set(BEFORE, before.getId()));
        chloris.level().addFreshEntity(patch);
        ChlorisCue.PRICKLE.showAt(patch, ground);
        patch.playSound(ModSounds.PATH_FLOWER, 0.7F, 0.7F + 0.2F * chloris.getRandom().nextFloat());
    }

    static void cage(HardChloris chloris, Vec3 ground, int holdTicks) {
        ChlorisBriar cage = create(chloris, Form.CAGE, ground);
        if (cage == null) return;
        cage.holdTicks = holdTicks;
        chloris.level().addFreshEntity(cage);
        ChlorisCue.CAGE.showAt(cage, ground, List.of(chloris.position()));
        cage.playSound(ModSounds.CHLORIS_STOMP, 1.2F, 1.5F);
    }

    static void openSky(HardChloris chloris, Vec3 ground) {
        ChlorisBriar flower = create(chloris, Form.SKY, ground.add(0, SKY_ABOVE, 0));
        if (flower == null) return;
        flower.entityData.set(WIDE, (float) chloris.temper().skyRange);
        chloris.level().addFreshEntity(flower);
        ChlorisCue.GLOOM.showAt(flower, ground);
    }

    static void burn(HardChloris chloris, Vec3 ground) {
        ChlorisBriar fire = create(chloris, Form.FIRE, ground);
        if (fire == null) return;
        chloris.level().addFreshEntity(fire);
        ChlorisCue.BLAZE.showAt(fire, ground);
    }

    /** 그 클로리스가 놓은, 아직 무너지지 않은 것 */
    static List<ChlorisBriar> of(HardChloris chloris, Form form) {
        return chloris.level().getEntitiesOfClass(ChlorisBriar.class, chloris.getBoundingBox().inflate(48),
                briar -> briar.isAlive() && !briar.isOver() && briar.form() == form && chloris.getUUID().equals(briar.owner));
    }

    // ---- 상태 ----

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    public boolean grows() {
        return entityData.get(GROWS);
    }

    public boolean isOver() {
        return entityData.get(OVER);
    }

    /** 무너지기 시작한 뒤의 틱. 아직이면 -1 */
    public float overAge(float partial) {
        return isOver() ? tickCount - overAt + partial : -1;
    }

    @Nullable
    public ChlorisBriar before() {
        return entityData.get(BEFORE) >= 0 && level().getEntity(entityData.get(BEFORE)) instanceof ChlorisBriar before && !before.isOver() ? before : null;
    }

    public float wide() {
        return entityData.get(WIDE);
    }

    public int hits() {
        return entityData.get(HITS);
    }

    private boolean isGrown() {
        return grows() && tickCount >= GROWN_AT;
    }

    @Nullable
    public LivingEntity held() {
        return entityData.get(HELD) >= 0 && level().getEntity(entityData.get(HELD)) instanceof LivingEntity victim ? victim : null;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (OVER.equals(key) && isOver()) overAt = tickCount;
        if (FORM.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (form()) {
            case PATCH -> isGrown() ? EntityDimensions.scalable(1.7F, 1.2F) : EntityDimensions.scalable(1, 0.7F);
            case CAGE -> EntityDimensions.scalable(1.8F, 2);
            default -> super.getDimensions(pose);
        };
    }

    @Nullable
    private HardChloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof HardChloris chloris && chloris.isAlive() ? chloris : null;
    }

    /** 시들어 무너진다. */
    private void finish() {
        if (isOver()) return;
        entityData.set(HELD, -1);
        entityData.set(OVER, true);
        overAt = tickCount;
    }

    /** 무너지는 데 걸리는 틱 */
    private int overTicks() {
        return form() == Form.PATCH ? 28 : 12;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount == GROWN_AT && grows()) refreshDimensions();
        if (level().isClientSide) return;
        HardChloris chloris = chloris();
        if (chloris == null) finish();
        if (isOver()) {
            if (tickCount - overAt >= overTicks()) discard();
            return;
        }
        switch (form()) {
            case PATCH -> {
                if (tickCount == REGROW_AT && grows()) playSound(ModSounds.PATH_FLOWER_BURST, 0.9F, 0.6F);
                if (tickCount >= PRICK_FROM && tickCount % 2 == 0) prick(chloris, isGrown() ? GROWN_RANGE : SMALL_RANGE, isGrown() ? GROWN_DAMAGE : SMALL_DAMAGE);
            }
            case BED -> {
                if (tickCount >= PRICK_FROM && tickCount % 2 == 0) prick(chloris, BED_RANGE, BED_DAMAGE);
            }
            case CAGE -> cage(chloris);
            case SKY -> rain(chloris);
            case FIRE -> burn();
            case VENOM, SPIKE -> {
                if (tickCount >= FALL_TICKS) landOn(chloris);
            }
        }
        if (form().life > 0 && tickCount >= form().life) finish();
    }

    private List<LivingEntity> under(HardChloris chloris, double range) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(range, 0.4, range).expandTowards(0, 0.8, 0),
                victim -> chloris.isFoe(victim) && victim.position().subtract(position()).horizontalDistance() < range);
    }

    /** 닿으면 1초에 한 번 다치고 느려진다. */
    private void prick(HardChloris chloris, double range, float damage) {
        for (LivingEntity victim : under(chloris, range)) {
            if (!chloris.pricks(victim)) continue;
            victim.hurt(damage(chloris), damage);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), chloris);
            CrowdControl.markSlowed(victim, 30);
        }
    }

    private DamageSource damage(HardChloris chloris) {
        return Harm.mob(this, chloris);
    }

    // ---- 뿌리 감옥 ----

    private void cage(HardChloris chloris) {
        if (tickCount < CAGE_AT) return;
        LivingEntity victim = held();
        if (tickCount == CAGE_AT) {
            playSound(ModSounds.CHLORIS_BURST, 1.2F, 0.7F);
            holdUntil = CAGE_AT + EMPTY_TICKS;
            victim = under(chloris, CAGE_RANGE).stream().filter(other -> other.getBbWidth() < 1.6F && CrowdControl.claimBind(other)).findFirst().orElse(null);
            if (victim == null) return;
            entityData.set(HELD, victim.getId());
            holdUntil = CAGE_AT + holdTicks;
            victim.hurt(damage(chloris), CAGE_DAMAGE);
        }
        if (tickCount >= holdUntil) {
            finish();
            return;
        }
        if (victim == null) return;
        if (!victim.isAlive() || victim.distanceToSqr(this) > 6) finish();
        else if (victim instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
    }

    // ---- 검은 하늘 꽃 ----

    private void rain(HardChloris chloris) {
        if (tickCount == 1) playSound(ModSounds.SKY_FLOWER_WARN, 3, 0.7F);
        if (tickCount < RAIN_FROM - FALL_TICKS || tickCount > RAIN_TO - FALL_TICKS) return;
        if (tickCount % 4 == 0) drop(chloris, Form.VENOM);
        if (tickCount % 5 == 0) drop(chloris, Form.SPIKE);
    }

    /** 셋 중 하나는 상대의 곁을 노린다. 지붕이 있으면 지붕 위에 떨어진다. */
    private void drop(HardChloris chloris, Form form) {
        LivingEntity target = chloris.getTarget();
        boolean aims = random.nextInt(3) == 0 && target != null && target.position().subtract(position()).horizontalDistance() < wide() + 2;
        Vec3 middle = aims ? target.position() : position();
        Vec3 place = middle.add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale((aims ? 1.2 : wide()) * Math.sqrt(random.nextFloat())));
        double top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(place.x), Mth.floor(place.z));
        if (top > getY() - 2 || top < getY() - 2.5 * SKY_ABOVE) return;
        Vec3 ground = new Vec3(place.x, top, place.z);
        if (ChlorisFlower.isUnderTree(level(), new AABB(ground, ground).inflate(0.3))) return;
        ChlorisBriar falling = create(chloris, form, ground);
        if (falling == null) return;
        level().addFreshEntity(falling);
        (form == Form.VENOM ? ChlorisCue.VENOM : ChlorisCue.SPIKE).showAt(falling, ground);
    }

    private void landOn(HardChloris chloris) {
        boolean venom = form() == Form.VENOM;
        playSound(venom ? ModSounds.FLOWER_HIT : ModSounds.PATH_FLOWER_BURST, 0.7F, venom ? 0.7F : 1.4F);
        chloris.ruin(position(), LAND_RANGE);
        for (LivingEntity victim : under(chloris, LAND_RANGE)) {
            if (!victim.hurt(damage(chloris), venom ? VENOM_DAMAGE : SPIKE_DAMAGE) || !venom) continue;
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TICKS), chloris);
        }
        List<ChlorisBriar> beds = of(chloris, Form.BED);
        if (beds.size() < MAX_BEDS && beds.stream().allMatch(bed -> bed.distanceToSqr(this) > BED_GAP * BED_GAP)) {
            ChlorisBriar bed = create(chloris, Form.BED, position());
            if (bed != null) level().addFreshEntity(bed);
        }
        discard();
    }

    // ---- 불타는 길 ----

    /** 자기 식물도 태운다. 땅의 블록은 태우지 않는다. */
    private void burn() {
        if (tickCount % 10 != 1) return;
        HardChloris chloris = chloris();
        for (LivingEntity victim : under(chloris, FIRE_RANGE)) {
            if (victim.isInWaterRainOrBubble()) continue;
            victim.hurt(victim.damageSources().inFire(), FIRE_DAMAGE);
            victim.setSecondsOnFire(2);
        }
        for (ChlorisSeed seed : chloris.seeds()) if (seed.distanceToSqr(this) < FIRE_RANGE * FIRE_RANGE * 2) seed.hurt(seed.damageSources().inFire(), BURNT_PLANT);
        if (tickCount % 20 == 1) playSound(net.minecraft.sounds.SoundEvents.FIRE_AMBIENT, 0.7F, 1);
    }

    /** 불타는 길에 닿은 불씨가루가 터진다. */
    @Override
    public boolean isOnFire() {
        return form() == Form.FIRE && !isOver();
    }

    /** 불꽃은 장면으로 따로 그린다. */
    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    // ---- 부수기 ----

    @Override
    public boolean isPickable() {
        return !isOver() && (form() == Form.PATCH || form() == Form.CAGE && tickCount >= CAGE_AT);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isPickable() || source.getEntity() instanceof Enemy || Harm.isBlast(source) || isInvulnerableTo(source)) return false;
        if (level().isClientSide || !isAlive()) return true;
        splinters(form() == Form.PATCH ? 16 : 24);
        playSound(ModSounds.PETAL_HIT, 1, 0.6F);
        if (form() == Form.PATCH) discard();
        else {
            entityData.set(HITS, hits() + 1);
            if (hits() >= CAGE_HITS) finish();
        }
        return true;
    }

    private void splinters(int count) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_WOOD.defaultBlockState()), getX(), getY() + 0.4, getZ(), count, 0.5, 0.4, 0.5, 0.05);
    }

    // ---- 화면과 저장 ----

    @Override
    public AABB getBoundingBoxForCulling() {
        return form() == Form.VENOM || form() == Form.SPIKE ? getBoundingBox().expandTowards(0, SKY_ABOVE, 0) : getBoundingBox().inflate(form() == Form.SKY ? 4 : 1.5);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FORM, 0);
        entityData.define(GROWS, false);
        entityData.define(OVER, false);
        entityData.define(HELD, -1);
        entityData.define(BEFORE, -1);
        entityData.define(HITS, 0);
        entityData.define(WIDE, (float) SKY_RANGE);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
