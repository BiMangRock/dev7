package levelzombies.lord;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.ability.Boost;
import levelzombies.ability.Minions;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.mob.ModMobs;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;

/** 망자의 군주가 세우거나 내보내는, 부술 수 있는 것 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class LordProp extends Entity {
    public enum Type {
        /** 기어가서 붙잡는 손 */
        HAND(1, 140, 0.6F, 0.6F, Blocks.NETHER_WART_BLOCK),
        /** 열리면 좀비가 나온다. */
        COCOON(12, 52, 1.1F, 1.7F, Blocks.BONE_BLOCK),
        ROD(10, 60, 0.6F, 2.5F, Blocks.BONE_BLOCK),
        BANNER(18, 200, 0.7F, 3, Blocks.DARK_OAK_PLANKS),
        /** 둘레에서 죽은 좀비를 일으킨다. */
        REVIVAL_BANNER(18, 200, 0.7F, 3, Blocks.DARK_OAK_PLANKS),
        /** 박힌 뼈 삼지창. 벽처럼 막는다. */
        SPEAR(30, 120, 0.9F, 2.6F, Blocks.BONE_BLOCK),
        SKULL(8, 100, 1.1F, 1.1F, Blocks.BONE_BLOCK),
        /** 거인에게 날아가 체력이 되는 뼈 */
        BONE(1, 60, 0.6F, 0.6F, Blocks.BONE_BLOCK);

        private final float health;
        private final int life;
        private final EntityDimensions size;
        private final Block dust;

        Type(float health, int life, float width, float height, Block dust) {
            this.health = health;
            this.life = life;
            this.size = EntityDimensions.fixed(width, height);
            this.dust = dust;
        }
    }

    /** 깃발의 힘이 닿는 거리 */
    public static final double BANNER_RANGE = 3.6;
    private static final int REVIVE_TICKS = 40;
    private static final int SHOT_TICKS = 11;
    private static final byte SHOOT_EVENT = 60;

    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(LordProp.class, EntityDataSerializers.INT);

    @Nullable
    private DeadLord lord;
    @Nullable
    private LivingEntity prey;
    private Vec3 goal = Vec3.ZERO;
    private float health = 1;
    /** 화면에서 해골이 불을 쏜 시각 */
    private int shotAt = -100;
    private int steps;
    private double toX;
    private double toY;
    private double toZ;

    public LordProp(EntityType<? extends LordProp> type, Level level) {
        super(type, level);
        maxUpStep = 1.1F;
    }

    static LordProp place(DeadLord lord, Type type, Vec3 place, float yaw) {
        LordProp prop = new LordProp(ModMobs.LORD_PROP.get(), lord.level);
        prop.lord = lord;
        prop.health = type.health;
        prop.entityData.set(TYPE, type.ordinal());
        prop.moveTo(place.x, place.y, place.z, yaw, 0);
        prop.setNoGravity(type != Type.HAND);
        lord.level.addFreshEntity(prop);
        return prop;
    }

    void chase(@Nullable LivingEntity prey) {
        this.prey = prey;
    }

    void hover(Vec3 goal) {
        this.goal = goal;
    }

    public Type type() {
        return Type.values()[entityData.get(TYPE)];
    }

    /** 불을 쏜 뒤 지난 틱 */
    public int sinceShot() {
        return tickCount - shotAt;
    }

    public int life() {
        return type().life;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(TYPE, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TYPE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return type().size;
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            if (steps > 0) {
                setPos(getX() + (toX - getX()) / steps, getY() + (toY - getY()) / steps, getZ() + (toZ - getZ()) / steps);
                steps--;
            }
            return;
        }
        if (lord == null || lord.isRemoved() || tickCount > type().life + 40) {
            discard();
            return;
        }
        switch (type()) {
            case HAND -> crawl();
            case COCOON -> {
                if (tickCount == type().life) hatch();
            }
            case BANNER -> {
                if (tickCount % 10 == 0) cheer();
            }
            case SKULL -> setPos(position().add(goal.subtract(position()).scale(0.2)));
            case BONE -> gather();
            default -> { }
        }
        if (tickCount >= type().life && type() != Type.COCOON) finish();
    }

    private void crawl() {
        if (prey == null || !prey.isAlive()) prey = lord.getTarget();
        Vec3 speed = new Vec3(0, onGround ? -0.08 : Math.max(-0.6, getDeltaMovement().y - 0.06), 0);
        if (prey != null) {
            Vec3 gap = prey.position().subtract(position()).multiply(1, 0, 1);
            if (gap.length() > 0.3) speed = speed.add(gap.normalize().scale(0.2));
            setYRot(Stage.yawTo(position(), prey.position()));
            if (gap.length() < 0.8 && Math.abs(prey.getY() - getY()) < 1.5) {
                if (lord.strike(prey, 0.25)) prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                shatter();
                return;
            }
        }
        setDeltaMovement(speed);
        move(MoverType.SELF, speed);
    }

    private void cheer() {
        long until = level.getGameTime() + 25;
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(BANNER_RANGE), Zombie::isAlive)) {
            ZombieData data = ZombieData.ready(zombie);
            if (data == null || zombie.distanceToSqr(this) > BANNER_RANGE * BANNER_RANGE) continue;
            boolean stronger = data.boost(Boost.CRY, 4, until, lord.getUUID());
            if (data.boost(Boost.RUSH, 1, until, lord.getUUID()) | stronger) ZombieStats.refresh(zombie, data);
        }
    }

    private void gather() {
        Vec3 heart = lord.position().add(0, 3, 0), gap = heart.subtract(position());
        if (tickCount < 10) return;
        double speed = 0.12 + (tickCount - 10) * 0.025;
        if (gap.length() <= speed + 0.4) {
            lord.heal(lord.getMaxHealth() * 0.012F);
            discard();
            return;
        }
        setPos(position().add(gap.normalize().scale(speed)));
    }

    /** 고치가 열리면 새 좀비가 나온다. */
    private void hatch() {
        Zombie owner = lord.owner();
        ZombieData data = ZombieData.ready(owner);
        if (data != null) Minions.raise(owner, data, position());
        else Growth.summon((ServerLevel) level, position(), getYRot(), 0, 1, Kind.NORMAL, MobSpawnType.MOB_SUMMONED);
        ModSounds.playAt(level, position(), ModSounds.RESURRECT, 1, 0.8F);
        shatter();
    }

    void shoot(Vec3 place) {
        level.broadcastEntityEvent(this, SHOOT_EVENT);
        Vec3 from = position().add(0, 0.4, 0);
        Stage.showFrom(Scene.LORD, lord, from, place, SHOT_TICKS / 20.0, LordCue.SHOT.number(), List.of(place));
        playSound(SoundEvents.GHAST_SHOOT, 1.5F, 0.7F);
        TickEndQueue.add(SHOT_TICKS, () -> {
            if (lord == null || lord.isRemoved()) return;
            ModSounds.playAt(lord.level, place, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.2F);
            for (LivingEntity foe : lord.foes(place, 1.3)) lord.strike(foe, 0.7);
        });
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SHOOT_EVENT) shotAt = tickCount;
        else super.handleEntityEvent(id);
    }

    // ---- 부서지기 ----

    /** 스킬이 끝나면 조용히 사라진다. */
    void finish() {
        if (!isRemoved()) shatter();
    }

    private void shatter() {
        if (level instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, type().dust.defaultBlockState()), getX(), getY(0.5), getZ(),
                    24, getBbWidth() / 3, getBbHeight() / 3, getBbWidth() / 3, 0.05);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return type() == Type.SPEAR && !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level.isClientSide || isRemoved() || source.getEntity() instanceof Enemy || source.getEntity() == null && !source.isBypassInvul()) return false;
        health -= amount;
        playSound(SoundEvents.BONE_BLOCK_HIT, 1, 0.8F);
        if (health > 0) return true;
        playSound(SoundEvents.BONE_BLOCK_BREAK, 1.5F, 0.7F);
        shatter();
        return true;
    }

    /** [되살리는 깃발] 원 안에서 죽은 좀비는 2초 뒤 한 번 일어난다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie dead) || dead.level.isClientSide || event.getSource().isBypassInvul()) return;
        ZombieData data = ZombieData.ready(dead);
        if (data == null || data.isResurrected() || data.decoy() > 0) return;
        for (LordProp prop : dead.level.getEntitiesOfClass(LordProp.class, dead.getBoundingBox().inflate(BANNER_RANGE))) {
            if (prop.type() != Type.REVIVAL_BANNER || prop.distanceToSqr(dead) > BANNER_RANGE * BANNER_RANGE) continue;
            CompoundTag tag = dead.saveWithoutId(new CompoundTag());
            for (String gone : new String[]{Entity.UUID_TAG, "Leash", "DeathTime", "Fire"}) tag.remove(gone);
            Vec3 place = dead.position();
            EntityType<?> type = dead.getType();
            TickEndQueue.add(REVIVE_TICKS, () -> {
                if (!prop.isRemoved()) prop.revive(type, tag, place);
            });
            return;
        }
    }

    private void revive(EntityType<?> type, CompoundTag tag, Vec3 place) {
        if (!(type.create(level) instanceof Zombie zombie)) return;
        zombie.load(tag);
        zombie.moveTo(place.x, place.y, place.z, zombie.getYRot(), 0);
        zombie.setDeltaMovement(Vec3.ZERO);
        ZombieData data = ZombieData.get(zombie);
        data.setResurrected();
        data.forgetHorse();
        ZombieStats.refresh(zombie, data);
        zombie.setHealth(zombie.getMaxHealth() / 2);
        level.addFreshEntity(zombie);
        zombie.setTarget(lord == null ? null : lord.getTarget());
        zombie.playSound(ModSounds.RESURRECT, 1, 1);
    }

    // ---- 게임의 규칙 ----

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        toX = x;
        toY = y;
        toZ = z;
        steps = 3;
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
