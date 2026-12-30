package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** 클로리스가 느린 포물선으로 던지는 꽃가루 주머니. 떨어지거나 물에 닿거나, 날아오는 동안 맞으면 터져서 구름이 된다. */
public class PollenPouch extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> POWDER = SynchedEntityData.defineId(PollenPouch.class, EntityDataSerializers.INT);
    private static final int FLY_TICKS = 30;
    private static final float GRAVITY = 0.04F;
    /** 주인 바로 위에서 터뜨리면 주인이 자기 가루를 뒤집어쓴다. */
    private static final double BACKFIRE_RANGE = 3;

    public PollenPouch(EntityType<? extends PollenPouch> type, Level level) {
        super(type, level);
    }

    /** 30틱 뒤에 그 자리에 떨어지게 던진다. */
    void throwAt(Entity thrower, Vec3 place, Powder powder) {
        entityData.set(POWDER, powder.ordinal());
        setOwner(thrower);
        setPos(thrower.getX(), thrower.getEyeY(), thrower.getZ());
        Vec3 gap = place.subtract(position());
        // 공기 저항 0.99로 느려지는 만큼 조금 더 세게 던진다.
        setDeltaMovement(gap.x / FLY_TICKS * 1.15, gap.y / FLY_TICKS * 1.15 + GRAVITY * FLY_TICKS / 2, gap.z / FLY_TICKS * 1.15);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(POWDER, 0);
    }

    public Powder powder() {
        return Powder.values()[entityData.get(POWDER)];
    }

    @Override
    protected float getGravity() {
        return GRAVITY;
    }

    /** 물속으로 가라앉지 않고 수면에서 터진다. 물속에서 던진 것은 올라가는 동안 터지지 않는다. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive() && getDeltaMovement().y < 0 && level().getFluidState(blockPosition()).is(FluidTags.WATER)) burst();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Enemy) && super.canHitEntity(entity);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide || !isAlive()) return;
        // 직접 맞으면 가루가 맞은 상대를 감싼다.
        if (hit instanceof EntityHitResult struck) setPos(struck.getEntity().position());
        burst();
    }

    /** 화살로 맞힐 수 있다. */
    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || source.getEntity() instanceof Enemy) return false;
        if (level().isClientSide || !isAlive()) return true;
        burst();
        if (getOwner() instanceof Chloris chloris && chloris.isAlive() && chloris.getEyePosition().distanceTo(position()) < BACKFIRE_RANGE) chloris.dustItself();
        return true;
    }

    private void burst() {
        playSound(ModSounds.POLLEN_BURST, 1.5F, 1);
        PollenCloud.release(level(), position(), powder(), getOwner());
        discard();
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
