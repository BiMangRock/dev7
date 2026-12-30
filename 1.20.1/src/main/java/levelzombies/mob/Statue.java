package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** 메두사가 죽인 상대의 석상과, 메두사가 벗어 놓은 껍질. 10초 뒤 부서진다. */
public class Statue extends Mob {
    private static final EntityDataAccessor<String> SHAPE = SynchedEntityData.defineId(Statue.class, EntityDataSerializers.STRING);
    private static final int LIFE_TICKS = 200;

    private int age;

    public Statue(EntityType<? extends Statue> type, Level level) {
        super(type, level);
        setNoAi(true);
        setSilent(false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SHAPE, "minecraft:zombie");
    }

    /** 죽은 자리에 석상을 남긴다. 몹의 몸은 전리품을 떨어뜨린 뒤 바로 치운다. */
    static void leave(LivingEntity victim) {
        create(victim);
        if (victim instanceof Mob) TickEndQueue.add(victim::discard);
    }

    static void shell(Medusa medusa) {
        create(medusa);
    }

    private static void create(LivingEntity model) {
        Statue statue = ModMobs.STATUE.get().create(model.level());
        if (statue == null) return;
        statue.entityData.set(SHAPE, EntityType.getKey(model.getType()).toString());
        statue.moveTo(model.getX(), model.getY(), model.getZ(), model.yBodyRot, 0);
        statue.yBodyRot = model.yBodyRot;
        statue.yHeadRot = model.yBodyRot;
        statue.refreshDimensions();
        model.level().addFreshEntity(statue);
        statue.dust(30);
    }

    public EntityType<?> shape() {
        return EntityType.byString(entityData.get(SHAPE)).orElse(EntityType.ZOMBIE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SHAPE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return entityData == null ? super.getDimensions(pose) : shape().getDimensions();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && ++age >= LIFE_TICKS) crumble();
    }

    private void dust(int count) {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                getX(), getY(0.5), getZ(), count, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
    }

    private void crumble() {
        playSound(ModSounds.PETRIFY_SHATTER, 0.8F, 0.9F);
        dust(60);
        Stage.show(Scene.SHATTER, this);
        discard();
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) crumble();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STONE_HIT;
    }
}
