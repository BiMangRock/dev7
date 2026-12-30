package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.mob.ModMobs;
import levelzombies.net.Vision;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** 따라오는 빛과 돌리는 프리즘 기둥. 교주가 사라지면 함께 사라지고 월드에 저장되지 않는다. */
public class DawnProp extends Entity {
    public enum Type {
        /** 낙인을 따라오는 빛 */
        ORB(EntityDimensions.fixed(0.5F, 0.5F)),
        /** 때리면 45도씩 도는 기둥 */
        PRISM(EntityDimensions.fixed(1.5F, 3.3F)),
        /** 신도가 숨는 고해소 */
        BOOTH(EntityDimensions.fixed(2.5F, 5.4F)),
        /** 신의 심장이 든 유물. 깨면 싸움이 시작된다. */
        RELIC(EntityDimensions.fixed(1.5F, 3.5F));

        private final EntityDimensions size;

        Type(EntityDimensions size) {
            this.size = size;
        }
    }

    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(DawnProp.class, EntityDataSerializers.INT);
    /** 프리즘이 맞는 방향까지 더 돌려야 하는 횟수 */
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(DawnProp.class, EntityDataSerializers.INT);
    /** 프리즘이 맞았을 때 바라보는 방향 */
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(DawnProp.class, EntityDataSerializers.FLOAT);

    /** 고해소의 문: 쇠사슬로 잠겼다, 비어 있다, 누가 들어가 닫혔다 */
    public static final int LOCKED = 0;
    public static final int OPEN = 1;
    public static final int SHUT = 2;
    /** 유물이 깨지기까지 때려야 하는 횟수 */
    public static final int RELIC_HITS = 3;
    public static final int ORB_LIFE = 72;
    private static final double ORB_TURN = 0.125;
    private static final float ORB_DAMAGE = 5;
    private static final int TURN_TICKS = 6;

    @Nullable
    private DawnPriest owner;
    @Nullable
    private LivingEntity prey;
    private Vec3 way = Vec3.ZERO;
    private int turnedAt = -TURN_TICKS;
    private int steps;
    private double toX;
    private double toY;
    private double toZ;
    /** 화면에서 부드럽게 따라 도는 방향 */
    private float shown = Float.NaN;
    private float shownBefore;
    private int changedAt = -100;

    public DawnProp(EntityType<? extends DawnProp> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    private static DawnProp place(DawnPriest owner, Type type, Vec3 place) {
        DawnProp prop = new DawnProp(ModMobs.DAWN_PROP.get(), owner.level());
        prop.owner = owner;
        prop.entityData.set(TYPE, type.ordinal());
        prop.moveTo(place.x, place.y, place.z, 0, 0);
        return prop;
    }

    static void orb(DawnPriest owner, LivingEntity prey, Vec3 from, Vec3 way) {
        DawnProp orb = place(owner, Type.ORB, from);
        orb.prey = prey;
        orb.way = way.normalize();
        owner.level().addFreshEntity(orb);
    }

    /** left번 때리면 aim(도) 쪽을 보는 프리즘 */
    static DawnProp prism(DawnPriest owner, Vec3 place, float aim, int left) {
        DawnProp prism = place(owner, Type.PRISM, place);
        prism.entityData.set(AIM, aim);
        prism.entityData.set(LEFT, left);
        owner.level().addFreshEntity(prism);
        return prism;
    }

    static DawnProp booth(DawnPriest owner, Vec3 place, float turn) {
        DawnProp booth = place(owner, Type.BOOTH, place);
        booth.entityData.set(AIM, turn);
        owner.level().addFreshEntity(booth);
        return booth;
    }

    static DawnProp relic(DawnPriest owner, Vec3 place) {
        DawnProp relic = place(owner, Type.RELIC, place);
        relic.entityData.set(LEFT, RELIC_HITS);
        owner.level().addFreshEntity(relic);
        return relic;
    }

    // ---- 상태 ----

    public Type type() {
        return Type.values()[entityData.get(TYPE)];
    }

    public int left() {
        return entityData.get(LEFT);
    }

    void setLeft(int left) {
        entityData.set(LEFT, left);
    }

    /** 고해소가 놓인 방향(도) */
    public float aim() {
        return entityData.get(AIM);
    }

    /** 상태가 바뀐 지 몇 틱인가. 화면 쪽에서 센다. */
    public int changedFor() {
        return tickCount - changedAt;
    }

    /** 지금 바라보는 방향(도). 위에서 보아 -Z가 0이고 때릴 때마다 45씩 는다. */
    public float facing() {
        return entityData.get(AIM) - 45 * left();
    }

    /** 화면에 보이는 방향. 때리면 스르륵 돌아간다. */
    public float turned(float partial) {
        return Float.isNaN(shown) ? facing() : Mth.lerp(partial, shownBefore, shown);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(TYPE, 0);
        entityData.define(LEFT, 0);
        entityData.define(AIM, 0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TYPE.equals(key)) refreshDimensions();
        if (LEFT.equals(key) && tickCount > 2) changedAt = tickCount;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return type().size;
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (Float.isNaN(shown)) shown = facing();
            shownBefore = shown;
            shown += (facing() - shown) * 0.4F;
            if (steps > 0) {
                setPos(getX() + (toX - getX()) / steps, getY() + (toY - getY()) / steps, getZ() + (toZ - getZ()) / steps);
                steps--;
            }
            return;
        }
        if (owner == null || owner.isRemoved() || !owner.isAlive()) discard();
        else if (type() == Type.ORB) seek();
    }

    /** 돌 수 있는 만큼만 돌며 따라간다. 죄가 많을수록 빠르다. */
    private void seek() {
        if (prey == null || !prey.isAlive() || tickCount > ORB_LIFE) {
            discard();
            return;
        }
        Vec3 want = prey.position().add(0, prey.getBbHeight() * 0.5, 0).subtract(position());
        double off = Mth.wrapDegrees(Math.toDegrees(Math.atan2(want.x, want.z) - Math.atan2(way.x, way.z))) * Mth.DEG_TO_RAD;
        way = way.yRot((float) Mth.clamp(off, -ORB_TURN, ORB_TURN));
        double pace = 0.23 + 0.04 * owner.sin(prey);
        setPos(getX() + way.x * pace, getY() + want.y * 0.1, getZ() + way.z * pace);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.15), owner::isFoe)) {
            owner.strike(victim, ORB_DAMAGE, position().subtract(way));
            ModSounds.playAt(level(), position(), ModSounds.DAWN_ORB_HIT, 1.2F, 1);
            discard();
            return;
        }
    }

    // ---- 맞기 ----

    @Override
    public boolean isPickable() {
        return type() != Type.ORB && !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return type() != Type.ORB && !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (type() == Type.RELIC) return crack(source);
        if (level().isClientSide || isRemoved() || type() != Type.PRISM || source.getEntity() == null || source.getEntity() instanceof Enemy) return false;
        if (left() <= 0 || tickCount - turnedAt < TURN_TICKS) return false;
        turnedAt = tickCount;
        entityData.set(LEFT, left() - 1);
        playSound(ModSounds.DAWN_PRISM_TURN, 2, left() == 0 ? 1.25F : 1);
        if (owner != null && source.getEntity() instanceof LivingEntity by) owner.prismTurned(by);
        return true;
    }

    private boolean crack(DamageSource source) {
        if (level().isClientSide || isRemoved() || owner == null || !(source.getEntity() instanceof LivingEntity by) || by instanceof Enemy || tickCount - turnedAt < TURN_TICKS) return false;
        turnedAt = tickCount;
        entityData.set(LEFT, left() - 1);
        playSound(ModSounds.DAWN_MASK_CRACK, 1.5F, 1.5F - 0.2F * left());
        if (left() > 0) return true;
        owner.show(Vision.Kind.RELIC, position(), 0);
        playSound(ModSounds.DAWN_MIRROR_BREAK, 3, 0.8F);
        discard();
        owner.wake(Line.DARE);
        return true;
    }

    // ---- 게임의 규칙 ----

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        toX = x;
        toY = y;
        toZ = z;
        steps = 2;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(type() == Type.BOOTH ? 3 : 2);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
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
