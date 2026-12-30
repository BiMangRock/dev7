package levelzombies.grove;

import levelzombies.myth.Foes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** 던져진 꽃가루 주머니. 떨어지거나 적에게 닿으면 구름이 된다. */
public final class JadePouch extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> DUST = SynchedEntityData.defineId(JadePouch.class, EntityDataSerializers.INT);

    public JadePouch(EntityType<? extends JadePouch> type, Level level) {
        super(type, level);
    }

    void toss(Player player, Dust dust) {
        setOwner(player);
        entityData.set(DUST, dust.ordinal());
        setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        shootFromRotation(player, player.getXRot(), player.getYRot(), -12, 0.85F, 0);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DUST, 0);
    }

    public Dust dust() {
        return Dust.values()[entityData.get(DUST)];
    }

    @Override
    protected float getGravity() {
        return 0.05F;
    }

    /** 내 편은 그냥 지나간다. */
    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && getOwner() instanceof Player player && Foes.isFoe(player, entity);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide || !isAlive()) return;
        if (getOwner() instanceof net.minecraft.server.level.ServerPlayer player) JadeCloud.open(player, hit.getLocation(), dust(), this);
        playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1.6F, 0.8F);
        discard();
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
