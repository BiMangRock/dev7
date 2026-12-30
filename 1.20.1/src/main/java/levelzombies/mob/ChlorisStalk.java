package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 멀리 달아난 상대 곁에 떨어지는 두 색 씨앗. 줄기가 자라 꽃이 열리고 클로리스가 나온다. 줄기를 꺾으면 떨어져 비틀거린다. */
public class ChlorisStalk extends Entity {
    /** 씨앗을 던진 자리 */
    private static final EntityDataAccessor<BlockPos> THROWN_FROM = SynchedEntityData.defineId(ChlorisStalk.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Boolean> WITHERED = SynchedEntityData.defineId(ChlorisStalk.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ASHEN = SynchedEntityData.defineId(ChlorisStalk.class, EntityDataSerializers.BOOLEAN);

    /** 줄기의 나이로 센 때 (틱): 땅에 떨어지고, 다 자라고, 꽃이 열리고, 땅속으로 들어간다. */
    public static final int LANDED = ChlorisCue.LANDED - ChlorisCue.THROWN;
    public static final int GROWN = ChlorisCue.GROWN - ChlorisCue.THROWN;
    public static final int OPEN = ChlorisCue.OPEN - ChlorisCue.THROWN;
    public static final int GONE = ChlorisCue.LOWERED - ChlorisCue.THROWN;

    private static final float HEALTH = 15;
    private static final EntityDimensions STALK = EntityDimensions.scalable(0.9F, (float) ChlorisCue.STALK_HEIGHT);
    private static final byte HIT = 60;

    @Nullable
    private UUID owner;
    private float health = HEALTH;
    /** 화면 쪽에서 붉게 번쩍이는 동안 줄어든다. */
    public int hurtTime;

    public ChlorisStalk(EntityType<? extends ChlorisStalk> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void grow(Chloris chloris, Vec3 place) {
        ChlorisStalk stalk = ModMobs.CHLORIS_STALK.get().create(chloris.level());
        if (stalk == null) return;
        stalk.owner = chloris.getUUID();
        stalk.entityData.set(THROWN_FROM, BlockPos.containing(chloris.position().add(0, 2, 0)));
        stalk.entityData.set(WITHERED, chloris.isWithered());
        stalk.entityData.set(ASHEN, chloris.isAshen());
        stalk.setPos(place);
        stalk.setYRot(chloris.getRandom().nextFloat() * 360);
        chloris.level().addFreshEntity(stalk);
    }

    public Vec3 thrownFrom() {
        return Vec3.atCenterOf(entityData.get(THROWN_FROM));
    }

    public boolean isWithered() {
        return entityData.get(WITHERED);
    }

    public boolean isAshen() {
        return entityData.get(ASHEN);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount == LANDED) refreshDimensions();
        if (hurtTime > 0) hurtTime--;
        if (level().isClientSide) return;
        Chloris chloris = chloris();
        if (chloris == null || chloris.action() != Chloris.Action.WARP || tickCount > GONE) {
            discard();
            return;
        }
        if (tickCount == LANDED) playSound(ModSounds.SEED_DROP, 1.6F, 0.8F);
        else if (tickCount == LANDED + 8) playSound(ModSounds.TREE_RISE, 2, 1.1F);
        if (tickCount > LANDED && tickCount < GROWN && tickCount % 4 == 0) crumbs(6, 0.2);
    }

    @Nullable
    private Chloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    private void crumbs(int count, double height) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), getX(), getY() + height, getZ(), count, 0.4, height * 0.6, 0.4, 0.05);
    }

    @Override
    public boolean isPickable() {
        return tickCount >= LANDED;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isPickable() || source.getEntity() instanceof Enemy || isInvulnerableTo(source)) return false;
        if (level().isClientSide || !isAlive()) return true;
        health -= amount;
        level().broadcastEntityEvent(this, HIT);
        playSound(ModSounds.PETAL_HIT, 1, 0.8F);
        crumbs(10, 1);
        if (health > 0) return true;
        crumbs(50, 1.5);
        playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.6F, 0.7F);
        Chloris chloris = chloris();
        if (chloris != null) chloris.fallFromStalk();
        discard();
        return true;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == HIT) hurtTime = 10;
        else super.handleEntityEvent(event);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return tickCount >= LANDED ? STALK : super.getDimensions(pose);
    }

    /** 씨앗이 날아오는 길까지 */
    @Override
    public AABB getBoundingBoxForCulling() {
        return tickCount < LANDED ? new AABB(position(), thrownFrom()).inflate(12) : getBoundingBox().inflate(3);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(THROWN_FROM, BlockPos.ZERO);
        entityData.define(WITHERED, false);
        entityData.define(ASHEN, false);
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
