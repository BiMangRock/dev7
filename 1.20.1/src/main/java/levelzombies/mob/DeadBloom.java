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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** 각성한 클로리스의 스킬이 남긴 시든 꽃. 저절로 사라지지 않아서 때려 부숴야 한다. 시든 만개에서는 서서히 벌어지다가 터진다. */
public class DeadBloom extends Entity {
    /** 주인의 엔티티 번호 */
    private static final EntityDataAccessor<Integer> CHLORIS = SynchedEntityData.defineId(DeadBloom.class, EntityDataSerializers.INT);
    /** 시든 만개에서 벌어지는 데 걸리는 틱. 0이면 가만히 피어 있다. */
    private static final EntityDataAccessor<Integer> OPENING = SynchedEntityData.defineId(DeadBloom.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WILTING = SynchedEntityData.defineId(DeadBloom.class, EntityDataSerializers.BOOLEAN);

    public static final int MOST = 16;
    public static final float SIZE = 0.54F;
    public static final int GROW_TICKS = 44;
    public static final int WILT_TICKS = 58;
    private static final float HEALTH = 12;
    private static final double GAP = 1.3;
    private static final int TRIES = 8;
    private static final byte HIT = 60;

    @Nullable
    private UUID owner;
    private float health = HEALTH;
    /** 화면 쪽에서 붉게 번쩍이는 동안 줄어든다. */
    public int hurtTime;
    /** 뿌리가 이어지기 시작한 때와 시들기 시작한 때. 서버와 화면 쪽이 따로 센다. */
    private int rootedAt;
    private int wiltedAt;

    public DeadBloom(EntityType<? extends DeadBloom> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** 그 자리에 한 송이를 피운다. 이미 많거나 만개하는 중이면 피지 않는다. */
    public static void grow(HardChloris chloris, Vec3 place) {
        List<DeadBloom> old = of(chloris);
        if (!chloris.isAlive() || chloris.action() == Chloris.Action.FULL_BLOOM || old.size() >= MOST) return;
        Vec3 ground = room(chloris, place, old);
        if (ground == null) return;
        DeadBloom bloom = ModMobs.DEAD_BLOOM.get().create(chloris.level());
        if (bloom == null) return;
        bloom.owner = chloris.getUUID();
        bloom.entityData.set(CHLORIS, chloris.getId());
        bloom.setPos(ground);
        bloom.setYRot(chloris.getRandom().nextFloat() * 360);
        chloris.level().addFreshEntity(bloom);
        ChlorisCue.DEAD_BLOOM.showAt(bloom, ground);
        bloom.playSound(ModSounds.PATH_FLOWER, 1, 0.6F);
    }

    /** 그 자리에 이미 피어 있으면 곁의 빈자리를 찾는다. */
    @Nullable
    private static Vec3 room(HardChloris chloris, Vec3 place, List<DeadBloom> old) {
        for (int i = 0; i < TRIES; i++) {
            Vec3 aside = i == 0 ? Vec3.ZERO : Vec3.directionFromRotation(0, chloris.getRandom().nextFloat() * 360).scale(GAP * (1 + 0.2 * i));
            Vec3 ground = chloris.groundBelow(place.add(aside).add(0, 1, 0));
            if (ground != null && old.stream().noneMatch(bloom -> bloom.distanceToSqr(ground) < GAP * GAP)) return ground;
        }
        return null;
    }

    public static List<DeadBloom> of(HardChloris chloris) {
        return chloris.level().getEntitiesOfClass(DeadBloom.class, chloris.getBoundingBox().inflate(48), bloom -> bloom.isAlive() && !bloom.isWilting() && chloris.getUUID().equals(bloom.owner));
    }

    @Nullable
    private HardChloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof HardChloris chloris && chloris.isAlive() ? chloris : null;
    }

    /** 화면에서 뿌리를 이을 클로리스 */
    @Nullable
    public Entity rootedTo() {
        return openTicks() > 0 ? level().getEntity(entityData.get(CHLORIS)) : null;
    }

    /** 다 피어서 곁의 사람을 해치는가 */
    boolean isOpen() {
        return tickCount >= GROW_TICKS - 10;
    }

    public int openTicks() {
        return entityData.get(OPENING);
    }

    public boolean isWilting() {
        return entityData.get(WILTING);
    }

    /** 뿌리가 이어진 뒤의 틱 */
    public float rootedAge(float partial) {
        return tickCount - rootedAt + partial;
    }

    public float wiltedAge(float partial) {
        return tickCount - wiltedAt + partial;
    }

    /** 벌어진 정도 0~1 */
    public float opened(float partial) {
        return openTicks() == 0 ? 0 : net.minecraft.util.Mth.clamp((rootedAge(partial) - ChlorisCue.ROOT_TICKS) / openTicks(), 0, 1);
    }

    void root(int ticks) {
        entityData.set(OPENING, ticks);
        rootedAt = tickCount;
        ChlorisCue.OPENING.showAt(this, position());
    }

    void burst() {
        ChlorisCue.BLAST.showAt(this, position());
        playSound(ModSounds.MELON_BURST, 2, 0.8F + 0.3F * random.nextFloat());
        discard();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (OPENING.equals(key)) rootedAt = tickCount;
        if (WILTING.equals(key)) wiltedAt = tickCount;
    }

    @Override
    public void tick() {
        super.tick();
        if (hurtTime > 0) hurtTime--;
        if (level().isClientSide) return;
        if (isWilting()) {
            if (tickCount - wiltedAt >= WILT_TICKS) discard();
            return;
        }
        HardChloris chloris = tickCount % 10 == 0 ? chloris() : null;
        if (tickCount % 10 != 0) return;
        if (chloris == null) {
            entityData.set(WILTING, true);
            wiltedAt = tickCount;
        } else if (openTicks() > 0 && chloris.action() != Chloris.Action.FULL_BLOOM) entityData.set(OPENING, 0);
    }

    @Override
    public boolean isPickable() {
        return !isWilting();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isPickable() || source.getEntity() instanceof Enemy || isInvulnerableTo(source)) return false;
        if (level().isClientSide || !isAlive()) return true;
        health -= amount;
        level().broadcastEntityEvent(this, HIT);
        playSound(ModSounds.PETAL_HIT, 1, 0.7F);
        petals(health > 0 ? 8 : 30);
        if (health > 0) return true;
        level().playSound(null, BlockPos.containing(position()), ModSounds.CHLORIS_PETAL_TEAR, getSoundSource(), 1.4F, 0.7F);
        ChlorisCue.BROKEN.showAt(this, position());
        discard();
        return true;
    }

    private void petals(int count) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), getX(), getY() + 0.9, getZ(), count, 0.35, 0.4, 0.35, 0.05);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == HIT) hurtTime = 10;
        else super.handleEntityEvent(event);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(openTicks() > 0 ? 24 : 1.5);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(CHLORIS, -1);
        entityData.define(OPENING, 0);
        entityData.define(WILTING, false);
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
