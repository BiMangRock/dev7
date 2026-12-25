package levelzombies.mob;

import levelzombies.ability.Sides;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 주머니가 터져 생긴 수면가루 구름. 6초 동안 바람을 따라 흐르고, 벽은 지나가지 못한다. */
public class PollenCloud extends Entity {
    public static final int LIFE_TICKS = 120;
    private static final int RAIN_LIFE_TICKS = 20;
    public static final float RADIUS = 1.6F;
    private static final double HEIGHT = 1.8;
    private static final double WIND_SPEED = 0.012;
    /** 바람의 방향이 한 바퀴 도는 데 걸리는 틱 */
    private static final int WIND_TURN = 6000;
    private static final int EVERY = 5;
    private static final int GAIN = 13;

    @Nullable
    private UUID owner;

    public PollenCloud(EntityType<? extends PollenCloud> type, Level level) {
        super(type, level);
    }

    void setOwner(@Nullable Entity entity) {
        owner = entity == null ? null : entity.getUUID();
    }

    /** 그때의 바람. 같은 월드에서는 어디서나 같은 쪽으로 분다. */
    static Vec3 wind(Level level) {
        float angle = level.getGameTime() % WIND_TURN * Mth.TWO_PI / WIND_TURN;
        return new Vec3(Mth.cos(angle), 0, Mth.sin(angle)).scale(WIND_SPEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) return;
        if (tickCount > (level.isRainingAt(blockPosition()) ? RAIN_LIFE_TICKS : LIFE_TICKS) || isInWater()) {
            discard();
            return;
        }
        move(MoverType.SELF, wind(level).add(0, -0.05, 0));
        if (tickCount % EVERY != 0) return;
        Chloris chloris = owner != null && ((ServerLevel) level).getEntity(owner) instanceof Chloris found ? found : null;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(RADIUS, HEIGHT, RADIUS), this::reaches)) {
            if (Drowsiness.gain(victim, GAIN) && chloris != null) chloris.surround(victim);
        }
    }

    private boolean reaches(LivingEntity victim) {
        if (!victim.isAlive() || victim instanceof Enemy || !Sides.isFoe(victim) || victim.position().subtract(position()).horizontalDistance() > RADIUS) return false;
        return level.clip(new ClipContext(position().add(0, 0.5, 0), victim.position().add(0, 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(RADIUS);
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
