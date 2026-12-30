package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.net.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** 숲의 정령이 땅에서 솟게 하는 뿌리 기둥. 길을 막고, 위에 선 사람을 들어 올린다. 부술 수 있고 4초 뒤에 도로 들어간다. */
public class ChlorisPillar extends Entity {
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(ChlorisPillar.class, EntityDataSerializers.INT);

    /** 고목의 정령이 세운 마른 가지 감옥인가 */
    private static final EntityDataAccessor<Boolean> GRIM = SynchedEntityData.defineId(ChlorisPillar.class, EntityDataSerializers.BOOLEAN);
    /** 부수면 감옥이 모두 무너지는 빛나는 가지인가 */
    private static final EntityDataAccessor<Boolean> KEY = SynchedEntityData.defineId(ChlorisPillar.class, EntityDataSerializers.BOOLEAN);

    public static final int RISE_TICKS = 7;
    private static final int STAND_TICKS = 80;
    public static final int SINK_TICKS = 18;
    private static final float HEALTH = 8;
    private static final float GRIM_HEALTH = 16;
    private static final double GRIM_RANGE = 7;
    private static final float DAMAGE = 3;
    private static final EntityDimensions PILLAR = EntityDimensions.scalable(1, 2.6F);

    private float health = HEALTH;
    private DamageSource source = damageSources().generic();
    private int tree;

    public ChlorisPillar(EntityType<? extends ChlorisPillar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** wait틱 동안 땅이 갈라져 보이다가 솟는다. 설 땅이 없으면 솟지 않는다. 솟을 자리를 돌려준다. */
    @Nullable
    static Vec3 raise(ChlorisSeed tree, Vec3 place, int wait, boolean key) {
        Level level = tree.level();
        HitResult hit = level.clip(new ClipContext(place.add(0, 2, 0), place.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, tree));
        if (hit.getType() == HitResult.Type.MISS) return null;
        Vec3 ground = hit.getLocation();
        if (!level.noCollision(PILLAR.makeBoundingBox(ground).deflate(0.1).move(0, 0.1, 0))) return null;
        ChlorisPillar pillar = ModMobs.CHLORIS_PILLAR.get().create(level);
        if (pillar == null) return null;
        pillar.entityData.set(WAIT, wait);
        pillar.source = tree.damage();
        pillar.tree = tree.getId();
        pillar.entityData.set(GRIM, tree.isGrim());
        pillar.entityData.set(KEY, key);
        if (tree.isGrim() && !key) pillar.health = GRIM_HEALTH;
        pillar.setPos(ground);
        pillar.setYRot(tree.getRandom().nextFloat() * 360);
        level.addFreshEntity(pillar);
        return ground;
    }

    /** 솟기 시작한 뒤의 틱. 음수면 아직 땅만 갈라져 있다. */
    public int age() {
        return tickCount - entityData.get(WAIT);
    }

    public boolean isGrim() {
        return entityData.get(GRIM);
    }

    public boolean isKey() {
        return entityData.get(KEY);
    }

    public static int life() {
        return RISE_TICKS + STAND_TICKS;
    }

    private boolean isUp() {
        return age() >= RISE_TICKS && age() < life();
    }

    @Override
    public void tick() {
        super.tick();
        int age = age();
        if (age == RISE_TICKS || age == life()) refreshDimensions();
        if (level().isClientSide) return;
        if (age < 0 && tickCount % 2 == 0) crumbs(3, 0.1);
        if (age == 1) lift();
        if (isKey() && isUp() && tickCount % 3 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 1.4, getZ(), 2, 0.4, 0.8, 0.4, 0.005);
        if (age == RISE_TICKS) level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().deflate(0.05), other -> other.isAlive() && !(other instanceof Enemy)).forEach(this::standOnTop);
        if (age > life() + SINK_TICKS) discard();
    }

    private void lift() {
        crumbs(16, 0.3);
        level().playSound(null, BlockPos.containing(position()), ModSounds.TREE_RISE, getSoundSource(), 0.7F, 1.2F);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, PILLAR.makeBoundingBox(position()), other -> other.isAlive() && !(other instanceof Enemy))) {
            victim.hurt(source, DAMAGE);
            Vec3 up = new Vec3(0, 0.75, 0);
            if (victim instanceof ServerPlayer player) Network.push(player, up);
            else victim.setDeltaMovement(up);
        }
    }

    /** 기둥 속에 끼인 사람을 꼭대기로 옮긴다. */
    private void standOnTop(LivingEntity victim) {
        Vec3 top = new Vec3(getX(), getY() + PILLAR.height + 0.05, getZ());
        if (!level().noCollision(victim, victim.getBoundingBox().move(top.subtract(victim.position())))) return;
        victim.teleportTo(top.x, top.y, top.z);
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0;
    }

    private void crumbs(int count, double height) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), getX(), getY() + height, getZ(), count, 0.4, height * 0.6, 0.4, 0.05);
    }

    @Override
    public boolean isPickable() {
        return isUp();
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && isUp();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isUp() || source.getEntity() instanceof Enemy || isInvulnerableTo(source)) return false;
        if (level().isClientSide || !isAlive()) return true;
        health -= amount;
        crumbs(12, 1);
        playSound(ModSounds.PETAL_HIT, 1, 0.6F);
        if (health > 0) return true;
        crumbs(50, 1.3);
        if (isKey()) for (ChlorisPillar other : level().getEntitiesOfClass(ChlorisPillar.class, getBoundingBox().inflate(GRIM_RANGE), other -> other != this && other.tree == tree)) {
            other.crumbs(20, 1);
            other.discard();
        }
        discard();
        return true;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isUp() ? PILLAR : super.getDimensions(pose);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(WAIT, 0);
        entityData.define(GRIM, false);
        entityData.define(KEY, false);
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
