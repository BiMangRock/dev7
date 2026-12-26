package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.Sides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 주머니가 터져 생긴 꽃가루 구름. 6초 동안 바람을 따라 흐르고, 벽은 지나가지 못한다. 물에서는 수면에 떠 있다. */
public class PollenCloud extends Entity {
    private static final EntityDataAccessor<Integer> POWDER = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.INT);
    private static final int LIFE_TICKS = 120;
    private static final int RAIN_LIFE_TICKS = 20;
    public static final float RADIUS = 1.6F;
    private static final double HEIGHT = 1.8;
    private static final double WIND_SPEED = 0.012;
    /** 바람의 방향이 한 바퀴 도는 데 걸리는 틱 */
    private static final int WIND_TURN = 6000;
    /** 이보다 깊이 잠기면 떠오르지 못하고 씻겨 없어진다. 구름에 물을 부었을 때다. */
    private static final double FLOAT_DEPTH = 0.5;
    private static final double ABOVE_WATER = 0.05;
    private static final int EVERY = 5;
    private static final int GAIN = 13;
    private static final double BLAST_RANGE = 3.5;
    private static final float BLAST_DAMAGE = 10;
    /** 클로리스도 자기 불씨에 다친다. */
    private static final float BACKFIRE_DAMAGE = 30;

    @Nullable
    private UUID owner;
    private boolean split;

    public PollenCloud(EntityType<? extends PollenCloud> type, Level level) {
        super(type, level);
    }

    public static void release(Level level, Vec3 place, Powder powder, @Nullable Entity owner) {
        release(level, place, powder, owner, LIFE_TICKS);
    }

    static void release(Level level, Vec3 place, Powder powder, @Nullable Entity owner, int life) {
        PollenCloud cloud = ModMobs.POLLEN_CLOUD.get().create(level);
        if (cloud == null) return;
        cloud.setPos(place.x, Math.max(place.y, waterSurface(level, place)), place.z);
        cloud.owner = owner == null ? null : owner.getUUID();
        cloud.entityData.set(POWDER, powder.ordinal());
        cloud.entityData.set(LIFE, life);
        level.addFreshEntity(cloud);
    }

    /** 그 자리가 물속이면 구름이 뜰 높이, 아니면 아주 낮은 값 */
    private static double waterSurface(Level level, Vec3 place) {
        double surface = Double.NEGATIVE_INFINITY;
        BlockPos.MutableBlockPos pos = new BlockPos(place).mutable();
        for (FluidState fluid = level.getFluidState(pos); fluid.is(FluidTags.WATER); fluid = level.getFluidState(pos.move(Direction.UP))) {
            surface = pos.getY() + fluid.getHeight(level, pos) + ABOVE_WATER;
        }
        return surface;
    }

    public Powder powder() {
        return Powder.values()[entityData.get(POWDER)];
    }

    public int life() {
        return entityData.get(LIFE);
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
        if (tickCount > (level.isRainingAt(blockPosition()) ? RAIN_LIFE_TICKS : life())) {
            discard();
            return;
        }
        move(MoverType.SELF, wind(level).add(0, -0.05, 0));
        double surface = waterSurface(level, position());
        if (surface - getY() > FLOAT_DEPTH) {
            discard();
            return;
        }
        if (surface > getY()) setPos(getX(), surface, getZ());
        if (powder() == Powder.EMBER) {
            if (isLit()) explode();
            return;
        }
        if (tickCount % EVERY != 0) return;
        Chloris chloris = chloris();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, body(), this::reaches)) {
            switch (powder()) {
                case SLEEP -> {
                    if (Drowsiness.gain(victim, GAIN) && chloris != null) chloris.surround(victim);
                }
                case TICKLE -> Sneezing.gain(victim);
                default -> {
                    if (!split && chloris instanceof HardChloris hard) hard.split(victim);
                    split = true;
                }
            }
        }
    }

    @Nullable
    private Chloris chloris() {
        return owner != null && ((ServerLevel) level).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    private AABB body() {
        return new AABB(position(), position()).inflate(RADIUS, HEIGHT, RADIUS);
    }

    // ---- 불씨가루 ----

    /** 가루 속에 불타는 것이나 불붙은 화살, 불이나 용암이 있는가 */
    private boolean isLit() {
        AABB body = body();
        for (Entity entity : level.getEntities(this, body.inflate(4), Entity::isOnFire)) {
            // 빠른 화살은 한 틱에 구름을 지나가 버리므로 지나온 길을 본다.
            Vec3 now = entity.position().add(0, entity.getBbHeight() / 2, 0);
            if (body.intersects(entity.getBoundingBox()) || body.clip(now.subtract(entity.getDeltaMovement()), now).isPresent()) return true;
        }
        return level.getBlockStates(body).anyMatch(state -> state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(state));
    }

    /** 땅은 부수지 않고, 옆의 불씨가루까지 이어서 터진다. */
    private void explode() {
        discard();
        playSound(ModSounds.POLLEN_BLAST, 2, 1);
        ServerLevel world = (ServerLevel) level;
        world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.8, getZ(), 6, 1.2, 0.6, 1.2, 0);
        world.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.8, getZ(), 60, 1, 0.6, 1, 0.12);
        Chloris chloris = chloris();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, body().inflate(BLAST_RANGE - RADIUS))) {
            double distance = victim.position().subtract(position()).horizontalDistance();
            if (distance > BLAST_RANGE) continue;
            DamageSource blast = DamageSource.explosion((LivingEntity) null);
            if (victim == chloris) {
                if (chloris.hurt(blast, BACKFIRE_DAMAGE)) chloris.dustItself();
            } else if (Sides.isFoe(victim) && !(victim instanceof Enemy)) {
                victim.hurt(chloris == null ? blast : DamageSource.explosion(chloris), BLAST_DAMAGE * (float) (1 - 0.5 * distance / BLAST_RANGE));
            }
        }
        for (PollenCloud other : level.getEntitiesOfClass(PollenCloud.class, body().inflate(BLAST_RANGE), other -> other != this && other.isAlive() && other.powder() == Powder.EMBER)) {
            other.explode();
        }
    }

    private boolean reaches(LivingEntity victim) {
        if (!victim.isAlive() || victim instanceof Enemy || !Sides.isFoe(victim) || victim.position().subtract(position()).horizontalDistance() > RADIUS) return false;
        return level.clip(new ClipContext(position().add(0, 0.5, 0), victim.position().add(0, 0.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(POWDER, 0);
        entityData.define(LIFE, LIFE_TICKS);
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
