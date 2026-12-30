package levelzombies.mob;

import levelzombies.Harm;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 하드 메두사가 땅에 두는 것. 사람이 세 번 때리면 깨지고, 주인이 없으면 스스로 무너진다. */
abstract class MedusaProp extends Entity {
    static final int HITS = 3;
    /** 이보다 서둘러 때린 것은 세지 않는다. */
    private static final int BETWEEN = 8;
    /** 막 불러온 월드에서는 주인이 아직 안 보일 수 있다. */
    private static final int ALONE_TICKS = 60;

    @Nullable
    UUID owner;
    private int hits;
    private int hitAt = -BETWEEN;
    private int alone;

    MedusaProp(EntityType<?> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Nullable
    HardMedusa medusa() {
        return owner != null && level() instanceof ServerLevel world && world.getEntity(owner) instanceof HardMedusa found && found.isAlive() ? found : null;
    }

    public boolean isOf(Medusa medusa) {
        return isAlive() && medusa.getUUID().equals(owner);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        alone = medusa() == null ? alone + 1 : 0;
        if (alone > ALONE_TICKS) crumble();
    }

    /** 저절로 무너진다. */
    void crumble() {
        discard();
    }

    /** 사람에게 맞아서 깨졌다. */
    abstract void shatter();

    void onHit(int hits) {
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    /** 사람의 편만 깰 수 있다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || !isAlive()) return false;
        if (Harm.isAbsolute(source)) {
            if (!level().isClientSide) discard();
            return true;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker instanceof Enemy) return false;
        if (level().isClientSide) return true;
        if (tickCount - hitAt < BETWEEN) return false;
        hitAt = tickCount;
        if (++hits < HITS) onHit(hits);
        else shatter();
        return true;
    }

    int hits() {
        return hits;
    }

    void crumbs(Block block, int count, double wide, double high) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), getX(), getY(0.5), getZ(), count, wide, high, wide, 0.05);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        hits = tag.getInt("Hits");
        onHit(hits);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Hits", hits);
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
