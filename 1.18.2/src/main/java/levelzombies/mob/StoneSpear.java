package levelzombies.mob;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.IndirectEntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** 돌 병사가 던진 창. 방패로 막을 수 있고, 땅에 꽂히면 곧 부서진다. 주울 수 없다. */
public class StoneSpear extends Entity {
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(StoneSpear.class, EntityDataSerializers.BOOLEAN);
    static final double SPEED = 1.1;
    private static final double GRAVITY = 0.03;
    private static final float DAMAGE = 6;
    private static final int LIFE_TICKS = 60;
    /** 꽂힌 뒤 부서지기 시작할 때까지와 다 사라질 때까지 */
    public static final int STUCK_TICKS = 34, CRUMBLE_TICKS = 10;

    @Nullable
    private StoneSoldier thrower;
    /** 꽂힌 때 */
    public int stuckAt = -1;

    public StoneSpear(EntityType<? extends StoneSpear> type, Level level) {
        super(type, level);
    }

    /** from에서 aim을 지나게 던진다. */
    static void launch(StoneSoldier soldier, Vec3 from, Vec3 aim) {
        StoneSpear spear = ModMobs.STONE_SPEAR.get().create(soldier.level);
        if (spear == null) return;
        spear.thrower = soldier;
        Vec3 gap = aim.subtract(from);
        double ticks = Math.max(1, gap.length() / SPEED);
        spear.setPos(from);
        spear.setDeltaMovement(gap.scale(1 / ticks).add(0, GRAVITY * ticks / 2, 0));
        spear.point();
        spear.xRotO = spear.getXRot();
        spear.yRotO = spear.getYRot();
        soldier.level.addFreshEntity(spear);
    }

    private void point() {
        Vec3 way = getDeltaMovement();
        if (way.lengthSqr() < 1.0E-4) return;
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(STUCK, false);
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STUCK.equals(key) && isStuck()) stuckAt = tickCount;
    }

    @Override
    public void tick() {
        super.tick();
        if (isStuck()) {
            if (!level.isClientSide && tickCount - stuckAt == STUCK_TICKS) {
                ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), getX(), getY() + 0.4, getZ(), 14, 0.15, 0.4, 0.15, 0.05);
                playSound(SoundEvents.CALCITE_BREAK, 0.8F, 1);
            }
            if (!level.isClientSide && tickCount - stuckAt >= STUCK_TICKS + CRUMBLE_TICKS) discard();
            return;
        }
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (!level.isClientSide) {
            if (tickCount > LIFE_TICKS) {
                discard();
                return;
            }
            HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
            LivingEntity hit = firstHit(from, to);
            if (hit != null) {
                strike(hit);
                return;
            }
            if (wall.getType() != HitResult.Type.MISS) {
                setPos(to);
                setDeltaMovement(Vec3.ZERO);
                entityData.set(STUCK, true);
                playSound(SoundEvents.TRIDENT_HIT_GROUND, 1, 0.8F);
                return;
            }
        }
        setPos(to);
        point();
        setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
    }

    @Nullable
    private LivingEntity firstHit(Vec3 from, Vec3 to) {
        LivingEntity first = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(to.subtract(from)).inflate(1), other -> other.isAlive() && !other.isSpectator() && !(other instanceof Enemy) && !SmallSnake.isKin(other))) {
            var touch = victim.getBoundingBox().inflate(0.25).clip(from, to);
            if (touch.isEmpty() && !victim.getBoundingBox().inflate(0.25).contains(from)) continue;
            double far = touch.map(from::distanceToSqr).orElse(0D);
            if (far >= best) continue;
            best = far;
            first = victim;
        }
        return first;
    }

    private void strike(LivingEntity victim) {
        DamageSource source = thrower == null ? DamageSource.GENERIC : new IndirectEntityDamageSource("mob", this, thrower).setProjectile();
        victim.hurt(source, DAMAGE);
        playSound(SoundEvents.TRIDENT_HIT, 1, 0.9F);
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), getX(), getY(), getZ(), 14, 0.2, 0.2, 0.2, 0.05);
        discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        setPos(x, y, z);
        setRot(yaw, pitch);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
