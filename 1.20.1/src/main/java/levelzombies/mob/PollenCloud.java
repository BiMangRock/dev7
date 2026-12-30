package levelzombies.mob;

import levelzombies.Harm;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 주머니가 터져 생긴 꽃가루 구름. 주인이 셀수록 넓다. 6초 동안 바람을 따라 흐르고, 벽은 지나가지 못한다. 물에서는 수면에 떠 있다. */
public class PollenCloud extends Entity {
    private static final EntityDataAccessor<Integer> POWDER = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(PollenCloud.class, EntityDataSerializers.FLOAT);
    private static final int LIFE_TICKS = 120;
    private static final int RAIN_LIFE_TICKS = 20;
    /** 이지의 가루와, 환각이 터뜨리는 작은 가루 */
    public static final float SMALL = 1.6F;
    /** 하드와 시든 클로리스 */
    public static final float WIDE = 2.5F;
    /** 각성한 클로리스 */
    public static final float WIDEST = 4.5F;
    private static final double HEIGHT = 1.8;
    private static final double WIND_SPEED = 0.012;
    /** 바람의 방향이 한 바퀴 도는 데 걸리는 틱 */
    private static final int WIND_TURN = 6000;
    /** 이보다 깊이 잠기면 떠오르지 못하고 씻겨 없어진다. 구름에 물을 부었을 때다. */
    private static final double FLOAT_DEPTH = 0.5;
    private static final double ABOVE_WATER = 0.05;
    private static final int EVERY = 5;
    private static final int GAIN = 13;
    /** 불씨가루는 구름보다 이만큼 더 멀리까지 터진다. */
    private static final double BLAST_REACH = 1;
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
        release(level, place, powder, owner, LIFE_TICKS, radiusOf(owner));
    }

    private static float radiusOf(@Nullable Entity owner) {
        if (!(owner instanceof HardChloris chloris)) return SMALL;
        return chloris.isAshen() ? WIDEST : WIDE;
    }

    static void release(Level level, Vec3 place, Powder powder, @Nullable Entity owner, int life, float radius) {
        PollenCloud cloud = ModMobs.POLLEN_CLOUD.get().create(level);
        if (cloud == null) return;
        cloud.setPos(place.x, Math.max(place.y, waterSurface(level, place)), place.z);
        cloud.owner = owner == null ? null : owner.getUUID();
        cloud.entityData.set(POWDER, powder.ordinal());
        cloud.entityData.set(LIFE, life);
        cloud.entityData.set(RADIUS, radius);
        level.addFreshEntity(cloud);
    }

    /** 그 자리가 물속이면 구름이 뜰 높이, 아니면 아주 낮은 값 */
    private static double waterSurface(Level level, Vec3 place) {
        double surface = Double.NEGATIVE_INFINITY;
        BlockPos.MutableBlockPos pos = BlockPos.containing(place).mutable();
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

    public float radius() {
        return entityData.get(RADIUS);
    }

    private double blastRange() {
        return radius() + BLAST_REACH;
    }

    /** 그때의 바람. 같은 월드에서는 어디서나 같은 쪽으로 분다. */
    static Vec3 wind(Level level) {
        float angle = level.getGameTime() % WIND_TURN * Mth.TWO_PI / WIND_TURN;
        return new Vec3(Mth.cos(angle), 0, Mth.sin(angle)).scale(WIND_SPEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > (level().isRainingAt(blockPosition()) ? RAIN_LIFE_TICKS : life())) {
            discard();
            return;
        }
        move(MoverType.SELF, wind(level()).add(0, -0.05, 0));
        double surface = waterSurface(level(), position());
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
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, body(), this::reaches)) {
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
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    private AABB body() {
        return new AABB(position(), position()).inflate(radius(), HEIGHT, radius());
    }

    // ---- 불씨가루 ----

    /** 가루 속에 불타는 것이나 불붙은 화살, 불이나 용암이 있는가 */
    private boolean isLit() {
        AABB body = body();
        for (Entity entity : level().getEntities(this, body.inflate(4), Entity::isOnFire)) {
            // 빠른 화살은 한 틱에 구름을 지나가 버리므로 지나온 길을 본다.
            Vec3 now = entity.position().add(0, entity.getBbHeight() / 2, 0), before = now.subtract(entity.getDeltaMovement());
            if ((body.intersects(entity.getBoundingBox()) || body.clip(before, now).isPresent()) && passes(before, now, entity.getBbWidth() / 2)) return true;
        }
        return BlockPos.betweenClosedStream(body).anyMatch(pos -> {
            BlockState state = level().getBlockState(pos);
            return (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(state))
                    && Vec3.atCenterOf(pos).subtract(position()).horizontalDistance() < radius() + 0.5;
        });
    }

    /** 그 길이 둥근 구름을 지나가는가 */
    private boolean passes(Vec3 from, Vec3 to, double width) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1), gap = position().subtract(from).multiply(1, 0, 1);
        double part = way.lengthSqr() < 1.0E-6 ? 0 : Mth.clamp(gap.dot(way) / way.lengthSqr(), 0, 1);
        return gap.subtract(way.scale(part)).length() < radius() + width;
    }

    /** 땅은 부수지 않고, 옆의 불씨가루까지 이어서 터진다. */
    private void explode() {
        discard();
        playSound(ModSounds.POLLEN_BLAST, 2, 1);
        ServerLevel world = (ServerLevel) level();
        world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.8, getZ(), Math.round(3 * radius()), radius() / 2, 0.6, radius() / 2, 0);
        world.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.8, getZ(), Math.round(30 * radius()), radius() * 0.4, 0.6, radius() * 0.4, 0.12);
        Chloris chloris = chloris();
        double range = blastRange();
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, body().inflate(BLAST_REACH))) {
            double distance = victim.position().subtract(position()).horizontalDistance();
            if (distance > range) continue;
            DamageSource blast = damageSources().explosion(null);
            if (victim == chloris) {
                if (chloris.hurt(blast, BACKFIRE_DAMAGE)) chloris.dustItself();
            } else if (Sides.isFoe(victim) && !(victim instanceof Enemy)) {
                victim.hurt(chloris == null ? blast : Harm.blast(chloris), BLAST_DAMAGE * (float) (1 - 0.5 * distance / range));
            }
        }
        for (PollenCloud other : level().getEntitiesOfClass(PollenCloud.class, body().inflate(range), other -> other != this && other.isAlive() && other.powder() == Powder.EMBER)) {
            other.explode();
        }
    }

    private boolean reaches(LivingEntity victim) {
        if (!victim.isAlive() || victim instanceof Enemy || !Sides.isFoe(victim) || victim.position().subtract(position()).horizontalDistance() > radius()) return false;
        // 넓은 구름은 한 칸 턱쯤은 넘어간다.
        double high = radius() > SMALL ? 1.3 : 0.5;
        return level().clip(new ClipContext(position().add(0, high, 0), victim.position().add(0, high, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(POWDER, 0);
        entityData.define(LIFE, LIFE_TICKS);
        entityData.define(RADIUS, SMALL);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(radius() + 0.5);
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
