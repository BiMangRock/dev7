package levelzombies.mob;

import levelzombies.Harm;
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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

/** 나는 클로리스가 피우는 꽃: 날아가는 꽃, 꽃길에 피었다 터지는 꽃, 빛을 쏟는 하늘 꽃, 부채로 펼쳐 날리는 꽃잎, 시든 클로리스가 뱉는 독 */
public class ChlorisFlower extends Entity {
    public enum Form {SHOT, PATH, SKY, PETAL, VENOM}

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ChlorisFlower.class, EntityDataSerializers.INT);
    /** 꽃잎이 부채에서 몇 번째인지와 날아가는 때. 부채 순서 + SLOT × (꽃잎의 수 + SLOT × 틱) */
    /** 각성한 클로리스의 바싹 마른 꽃잎인가 */
    private static final EntityDataAccessor<Boolean> DRY = SynchedEntityData.defineId(ChlorisFlower.class, EntityDataSerializers.BOOLEAN);
    /** 광폭화해서 던지는 가시 돋은 꽃잎인가. 1은 붉은 것, 2는 남색 */
    private static final EntityDataAccessor<Integer> BLADE = SynchedEntityData.defineId(ChlorisFlower.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PETAL = SynchedEntityData.defineId(ChlorisFlower.class, EntityDataSerializers.INT);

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
    /** 받침 나무가 비가 오기 전에 미리 솟는 시간 */
    private static final int TREE_WARNING = 34;
    /** 씨앗에서 자란 나무 밑도 비를 막아 준다. */
    private static final double TREE_SHELTER = 1.8;

    /** 부채로 펼치는 꽃잎의 수. 광폭화하면 늘어난다. */
    static final int FAN = 5;
    static final int WIDE_FAN = 7;
    /** 꽃잎의 순서와 수를 한 숫자에 담는 자릿수 */
    private static final int SLOT = 8;
    private static final float PETAL_DAMAGE = 3;
    private static final double PETAL_SPEED = 0.85;
    private static final int PETAL_LIFE = 40;

    @Nullable
    private UUID owner;
    @Nullable
    private LivingEntity target;
    private int fuse = PATH_FUSE;
    private float petalDamage = PETAL_DAMAGE;

    public ChlorisFlower(EntityType<? extends ChlorisFlower> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Nullable
    private static ChlorisFlower create(Chloris chloris, Form form, Vec3 place) {
        ChlorisFlower flower = ModMobs.CHLORIS_FLOWER.get().create(chloris.level());
        if (flower == null) return null;
        flower.owner = chloris.getUUID();
        flower.entityData.set(DRY, chloris.isAshen());
        flower.entityData.set(FORM, form.ordinal());
        flower.setPos(place);
        return flower;
    }

    static void shoot(Chloris chloris, Vec3 from, LivingEntity target) {
        ChlorisFlower flower = create(chloris, Form.SHOT, from);
        if (flower == null) return;
        flower.target = target;
        flower.setDeltaMovement(0, 0.25, 0);
        chloris.level().addFreshEntity(flower);
    }

    /** 앞에서부터 차례로 터지도록 순서만큼 늦춘다. */
    static void plant(Chloris chloris, Vec3 place, int order) {
        ChlorisFlower flower = create(chloris, Form.PATH, place);
        if (flower == null) return;
        flower.fuse = PATH_FUSE + order;
        chloris.level().addFreshEntity(flower);
        flower.playSound(ModSounds.PATH_FLOWER, 0.8F, 1 + 0.03F * order);
    }

    static void openSky(Chloris chloris, Vec3 ground) {
        ChlorisFlower flower = create(chloris, Form.SKY, ground.add(0, SKY_ABOVE, 0));
        if (flower != null) chloris.level().addFreshEntity(flower);
    }

    /** 클로리스의 앞에 부채로 펼쳐 두었다가 delay틱 뒤에 날린다. */
    static void fan(Chloris chloris, LivingEntity target, int order, int count, int delay) {
        ChlorisFlower flower = create(chloris, Form.PETAL, chloris.position());
        if (flower == null) return;
        flower.target = target;
        flower.entityData.set(PETAL, order + SLOT * (count + SLOT * delay));
        if (chloris.isRaging()) flower.entityData.set(BLADE, chloris.isWithered() ? 2 : 1);
        flower.hold(chloris);
        chloris.level().addFreshEntity(flower);
    }

    /** 드레스가 튕겨 낸 것을 꽃잎 한 장으로 돌려보낸다. */
    static void sendBack(Chloris chloris, Vec3 from, LivingEntity shooter, float damage) {
        ChlorisFlower flower = create(chloris, Form.PETAL, from);
        if (flower == null) return;
        flower.petalDamage = damage;
        flower.entityData.set(PETAL, FAN / 2 + SLOT * FAN);
        flower.setDeltaMovement(shooter.position().add(0, shooter.getBbHeight() * 0.6, 0).subtract(from).normalize().scale(PETAL_SPEED));
        chloris.level().addFreshEntity(flower);
    }

    /** 시든 클로리스가 뱉는 독 방울. 곧게 날아가서 피할 수 있다. */
    static void spit(Chloris chloris, LivingEntity target) {
        Vec3 from = chloris.position().add(0, 1.7, 0);
        ChlorisFlower venom = create(chloris, Form.VENOM, from);
        if (venom == null) return;
        venom.setDeltaMovement(target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from).normalize().scale(SHOT_SPEED));
        chloris.level().addFreshEntity(venom);
        venom.playSound(ModSounds.CHLORIS_THROW, 0.8F, 1.6F);
    }

    public boolean isDry() {
        return entityData.get(DRY);
    }

    /** 부채의 가운데에서 기운 정도 (라디안) */
    public float fanAngle() {
        return (entityData.get(PETAL) % SLOT - (entityData.get(PETAL) / SLOT % SLOT - 1) / 2F) * 0.5F;
    }

    public int blade() {
        return entityData.get(BLADE);
    }

    public int launchAt() {
        return entityData.get(PETAL) / (SLOT * SLOT);
    }

    private void hold(Chloris chloris) {
        Vec3 aim = target.position().subtract(chloris.position()).multiply(1, 0, 1);
        Vec3 way = aim.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, chloris.getYRot()) : aim.normalize();
        float angle = fanAngle();
        setPos(chloris.position().add(way.scale(0.56)).add(-way.z * Mth.sin(angle) * 1.56, 1.7 + Mth.cos(angle) * 1.56, way.x * Mth.sin(angle) * 1.56));
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
    }

    private void launch(Chloris chloris) {
        if (tickCount <= launchAt()) {
            if (chloris.action() != Chloris.Action.VOLLEY || target == null || !target.isAlive()) pop();
            else hold(chloris);
            if (tickCount == launchAt() && target != null) {
                setDeltaMovement(target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(position()).normalize().scale(PETAL_SPEED));
                playSound(ModSounds.CHLORIS_WHIP, 0.6F, 1.6F);
            }
        } else if (tickCount > launchAt() + PETAL_LIFE) pop();
        else strike(chloris, petalDamage);
    }

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    @Nullable
    private Chloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof Chloris chloris && chloris.isAlive() ? chloris : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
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
            case PETAL -> launch(chloris);
            case VENOM -> {
                if (tickCount > SHOT_LIFE) pop();
                else strike(chloris, PETAL_DAMAGE);
            }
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
        strike(chloris, SHOT_DAMAGE);
    }

    /** 상대나 벽에 닿을 때까지 곧게 나아간다. */
    private void strike(Chloris chloris, float damage) {
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, entity -> entity instanceof LivingEntity living && chloris.isFoe(living));
        if (hit.getType() == HitResult.Type.MISS) {
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (hit instanceof net.minecraft.world.phys.EntityHitResult struck) {
            // 꽃잎은 잇따라 날아오므로 한 장씩 따로 맞는다.
            if (form() == Form.PETAL) struck.getEntity().invulnerableTime = 0;
            if (struck.getEntity().hurt(damage(chloris), damage) && form() == Form.VENOM && struck.getEntity() instanceof LivingEntity victim) {
                victim.addEffect(new MobEffectInstance(MobEffects.POISON, ChlorisBriar.VENOM_TICKS), chloris);
            }
        }
        setPos(hit.getLocation());
        chloris.ruin(position(), 0.8);
        pop();
    }

    private DamageSource damage(Chloris chloris) {
        return Harm.mob(this, chloris);
    }

    private void explode(Chloris chloris) {
        playSound(ModSounds.PATH_FLOWER_BURST, 1, 1);
        chloris.ruin(position(), PATH_RANGE);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(PATH_RANGE), chloris::isFoe)) {
            if (victim.distanceToSqr(this) < PATH_RANGE * PATH_RANGE) victim.hurt(damage(chloris), PATH_DAMAGE);
        }
        pop();
    }

    private void shine(Chloris chloris) {
        ServerLevel world = (ServerLevel) level();
        Vec3 ground = position().subtract(0, SKY_ABOVE, 0);
        if (tickCount < RAIN_TO && tickCount % 4 == 0) {
            // 빛이 쏟아질 자리의 테두리
            for (int i = 0; i < 24; i++) {
                float angle = i * Mth.TWO_PI / 24 + tickCount * 0.02F;
                world.sendParticles(ParticleTypes.END_ROD, ground.x + Mth.cos(angle) * SKY_RANGE, ground.y + 0.3, ground.z + Mth.sin(angle) * SKY_RANGE, 1, 0, 0.1, 0, 0);
            }
        }
        if (tickCount == RAIN_FROM - 30) level().playSound(null, BlockPos.containing(ground), ModSounds.SKY_FLOWER_WARN, getSoundSource(), 3, 1);
        if (tickCount == RAIN_FROM - TREE_WARNING) chloris.seeds().forEach(ChlorisSeed::shelter);
        if (tickCount >= SKY_LIFE) discard();
        if (tickCount < RAIN_FROM || tickCount > RAIN_TO || (tickCount - RAIN_FROM) % 10 != 0) return;
        level().playSound(null, BlockPos.containing(ground), ModSounds.PETAL_RAIN, getSoundSource(), 2, 1);
        AABB area = new AABB(ground, ground).inflate(SKY_RANGE, 0, SKY_RANGE).expandTowards(0, SKY_ABOVE, 0).expandTowards(0, -SKY_ABOVE, 0);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, area, chloris::isFoe)) {
            if (victim.position().subtract(ground).horizontalDistance() < SKY_RANGE && !isSheltered(victim)) victim.hurt(damage(chloris), RAIN_DAMAGE);
        }
    }

    private static boolean isSheltered(LivingEntity victim) {
        BlockPos pos = victim.blockPosition();
        if (victim.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > victim.getEyeY()) return true;
        return isUnderTree(victim.level(), victim.getBoundingBox());
    }

    static boolean isUnderTree(Level level, AABB body) {
        return !level.getEntitiesOfClass(ChlorisSeed.class, body.inflate(TREE_SHELTER, 0.5, TREE_SHELTER),
                seed -> seed.plant() == ChlorisSeed.Plant.TREE && seed.stage() == ChlorisSeed.Stage.GROWN && (seed.canRoam() || seed.isRaised()) && body.minY < seed.getY() + 1).isEmpty();
    }

    private void pop() {
        ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_TULIP.defaultBlockState()), getX(), getY() + 0.3, getZ(), 20, 0.4, 0.3, 0.4, 0.1);
        if (isInFlight()) playSound(ModSounds.FLOWER_HIT, 1, 1);
        discard();
    }

    /** 날아오는 꽃은 때리거나 쏘아서 떨어뜨릴 수 있다. */
    @Override
    public boolean isPickable() {
        return isInFlight();
    }

    private boolean isInFlight() {
        return form() == Form.SHOT || form() == Form.PETAL || form() == Form.VENOM;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isInFlight() || source.getEntity() instanceof Enemy || isInvulnerableTo(source)) return false;
        if (!level().isClientSide && isAlive()) pop();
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
        entityData.define(PETAL, 0);
        entityData.define(BLADE, 0);
        entityData.define(DRY, false);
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
