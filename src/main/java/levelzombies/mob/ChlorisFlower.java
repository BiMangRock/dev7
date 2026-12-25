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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** 나는 클로리스가 피우는 꽃: 날아가는 꽃, 꽃길에 피었다 터지는 꽃, 빛을 쏟는 하늘 꽃 */
public class ChlorisFlower extends Entity {
    public enum Form {SHOT, PATH, SKY}

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ChlorisFlower.class, EntityDataSerializers.INT);

    private static final float SHOT_DAMAGE = 5;
    private static final double SHOT_SPEED = 0.7;
    private static final int SHOT_LIFE = 60;
    /** 이때까지만 상대를 따라 휜다. 그다음에는 곧게 날아가서 피할 수 있다. */
    private static final int SHOT_FOLLOWS = 12;
    public static final int PATH_FUSE = 20;
    private static final float PATH_DAMAGE = 6;
    private static final double PATH_RANGE = 1.9;
    public static final double SKY_ABOVE = 14;
    public static final float SKY_RANGE = 9;
    public static final int RAIN_FROM = 100;
    public static final int RAIN_TO = 154;
    public static final int SKY_LIFE = 184;
    private static final float RAIN_DAMAGE = 4;
    /** 씨앗에서 자란 나무 밑도 비를 막아 준다. */
    private static final double TREE_SHELTER = 1.8;

    @Nullable
    private UUID owner;
    @Nullable
    private LivingEntity target;
    private int fuse = PATH_FUSE;

    public ChlorisFlower(EntityType<? extends ChlorisFlower> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Nullable
    private static ChlorisFlower create(Chloris chloris, Form form, Vec3 place) {
        ChlorisFlower flower = ModMobs.CHLORIS_FLOWER.get().create(chloris.level);
        if (flower == null) return null;
        flower.owner = chloris.getUUID();
        flower.entityData.set(FORM, form.ordinal());
        flower.setPos(place);
        return flower;
    }

    static void shoot(Chloris chloris, Vec3 from, LivingEntity target) {
        ChlorisFlower flower = create(chloris, Form.SHOT, from);
        if (flower == null) return;
        flower.target = target;
        flower.setDeltaMovement(0, 0.25, 0);
        chloris.level.addFreshEntity(flower);
    }

    /** 앞에서부터 차례로 터지도록 순서만큼 늦춘다. */
    static void plant(Chloris chloris, Vec3 place, int order) {
        ChlorisFlower flower = create(chloris, Form.PATH, place);
        if (flower == null) return;
        flower.fuse = PATH_FUSE + order;
        chloris.level.addFreshEntity(flower);
        flower.playSound(SoundEvents.FLOWERING_AZALEA_PLACE, 0.8F, 1.2F);
    }

    static void openSky(Chloris chloris, Vec3 ground) {
        ChlorisFlower flower = create(chloris, Form.SKY, ground.add(0, SKY_ABOVE, 0));
        if (flower != null) chloris.level.addFreshEntity(flower);
    }

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    @Nullable
    private Chloris chloris() {
        return owner != null && ((ServerLevel) level).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) return;
        Chloris chloris = chloris();
        if (chloris == null) {
            pop();
            return;
        }
        switch (form()) {
            case SHOT -> fly(chloris);
            case PATH -> {
                if (tickCount >= fuse) explode(chloris);
            }
            case SKY -> shine(chloris);
        }
    }

    private void fly(Chloris chloris) {
        if (tickCount > SHOT_LIFE) {
            pop();
            return;
        }
        if (tickCount > 5 && tickCount <= SHOT_FOLLOWS && target != null && target.isAlive()) {
            setDeltaMovement(target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position()).normalize().scale(SHOT_SPEED));
        }
        HitResult hit = ProjectileUtil.getHitResult(this, entity -> entity instanceof LivingEntity living && chloris.isFoe(living));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (hit instanceof net.minecraft.world.phys.EntityHitResult struck) struck.getEntity().hurt(damage(chloris), SHOT_DAMAGE);
        setPos(hit.getLocation());
        pop();
    }

    private DamageSource damage(Chloris chloris) {
        return DamageSource.indirectMobAttack(this, chloris);
    }

    private void explode(Chloris chloris) {
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1, 1.3F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(PATH_RANGE), chloris::isFoe)) {
            if (victim.distanceToSqr(this) < PATH_RANGE * PATH_RANGE) victim.hurt(damage(chloris), PATH_DAMAGE);
        }
        pop();
    }

    private void shine(Chloris chloris) {
        ServerLevel world = (ServerLevel) level;
        Vec3 ground = position().subtract(0, SKY_ABOVE, 0);
        if (tickCount < RAIN_TO && tickCount % 4 == 0) {
            // 빛이 쏟아질 자리의 테두리
            for (int i = 0; i < 24; i++) {
                float angle = i * Mth.TWO_PI / 24 + tickCount * 0.02F;
                world.sendParticles(ParticleTypes.END_ROD, ground.x + Mth.cos(angle) * SKY_RANGE, ground.y + 0.3, ground.z + Mth.sin(angle) * SKY_RANGE, 1, 0, 0.1, 0, 0);
            }
        }
        if (tickCount == RAIN_FROM - 30) level.playSound(null, new BlockPos(ground), ModSounds.CHARM_WIDE, getSoundSource(), 3, 1.6F);
        if (tickCount >= SKY_LIFE) discard();
        if (tickCount < RAIN_FROM || tickCount > RAIN_TO || (tickCount - RAIN_FROM) % 10 != 0) return;
        level.playSound(null, new BlockPos(ground), SoundEvents.AMETHYST_CLUSTER_BREAK, getSoundSource(), 3, 1.5F);
        AABB area = new AABB(ground, ground).inflate(SKY_RANGE, 0, SKY_RANGE).expandTowards(0, SKY_ABOVE, 0).expandTowards(0, -SKY_ABOVE, 0);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area, chloris::isFoe)) {
            if (victim.position().subtract(ground).horizontalDistance() < SKY_RANGE && !isSheltered(victim)) victim.hurt(damage(chloris), RAIN_DAMAGE);
        }
    }

    private static boolean isSheltered(LivingEntity victim) {
        BlockPos pos = victim.blockPosition();
        if (victim.level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > victim.getEyeY()) return true;
        return !victim.level.getEntitiesOfClass(ChlorisSeed.class, victim.getBoundingBox().inflate(TREE_SHELTER, 0.5, TREE_SHELTER),
                seed -> seed.plant() == ChlorisSeed.Plant.TREE && seed.stage() == ChlorisSeed.Stage.GROWN && victim.getY() < seed.getY() + 1).isEmpty();
    }

    private void pop() {
        ((ServerLevel) level).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_TULIP.defaultBlockState()), getX(), getY() + 0.3, getZ(), 20, 0.4, 0.3, 0.4, 0.1);
        if (form() == Form.SHOT) playSound(SoundEvents.FLOWERING_AZALEA_BREAK, 1, 1.5F);
        discard();
    }

    /** 날아오는 꽃은 때리거나 쏘아서 떨어뜨릴 수 있다. */
    @Override
    public boolean isPickable() {
        return form() == Form.SHOT;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (form() != Form.SHOT || source.getEntity() instanceof Enemy || isInvulnerableTo(source)) return false;
        if (!level.isClientSide && isAlive()) pop();
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return form() == Form.SKY ? getBoundingBox().inflate(SKY_RANGE, SKY_ABOVE, SKY_RANGE) : super.getBoundingBoxForCulling();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 80 * 80;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FORM, 0);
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
