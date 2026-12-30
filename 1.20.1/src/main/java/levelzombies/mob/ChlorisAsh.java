package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** 각성한 클로리스가 내보내는 것: 등 뒤의 마른 가시, 마른 꽃송이, 채찍이 가른 골, 나비, 불씨, 감싸는 잎, 하얀 꽃, 식물이 남긴 불씨 씨앗과 재 웅덩이 */
public class ChlorisAsh extends Entity {
    public enum Form {
        QUILL(0), BLOSSOM(BLOSSOM_FALL + 14), FURROW(66), FLY(170), SPARK(SPARK_TICKS), LEAVES(0),
        /** 때리면 앞을 가린 재가 걷히는 꽃 */
        WHITE(420),
        /** 숯 수박이 남긴 불씨 씨앗. 밟거나 때리면 터진다. */
        MINE(200),
        /** 재 버섯이 남긴 검은 웅덩이 */
        PUDDLE(100),
        /** 나비 악몽 속의 금빛 진짜 나비. 맞히면 꿈이 깨진다. */
        GOLD(0);

        /** 저절로 사라지기까지. 0이면 따로 정한다. */
        private final int life;

        Form(int life) {
            this.life = life;
        }
    }

    /** 감싸는 잎의 상태: 닫히는 중, 찢어짐, 다 닫힘, 뱉어 냄 */
    public static final int CLOSING = 0;
    public static final int TORN = 1;
    public static final int SHUT = 2;
    public static final int SPAT = 3;
    /** 금빛 나비의 상태: 맴돎, 달아남, 지쳐 쉼 */
    static final int CALMED = 0;
    public static final int FLEEING = 1;
    public static final int RESTING = 2;

    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ChlorisAsh.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHLORIS = SynchedEntityData.defineId(ChlorisAsh.class, EntityDataSerializers.INT);
    /** 가시는 몇 번째인지, 감싸는 잎은 닫히는 데 걸리는 틱 */
    private static final EntityDataAccessor<Integer> NUMBER = SynchedEntityData.defineId(ChlorisAsh.class, EntityDataSerializers.INT);
    /** 가시는 겨누기 시작했는지, 감싸는 잎은 위의 상태 */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(ChlorisAsh.class, EntityDataSerializers.INT);

    /** 가시가 하나씩 돋는 사이, 첫 가시를 겨누는 때, 다음 가시까지의 사이 (틱) */
    public static final int QUILL_SPROUT = 2;
    private static final int QUILL_FROM = 24;
    private static final int QUILL_GAP = 5;
    public static final int QUILL_AIM = 7;
    public static final int QUILL_FLIGHT = 7;
    public static final int QUILL_LANDED = QUILL_AIM + QUILL_FLIGHT;
    public static final int QUILL_GONE = QUILL_LANDED + 30;
    private static final double QUILL_RANGE = 1.2;
    private static final float QUILL_DAMAGE = 4;

    public static final int BLOSSOM_FALL = 22;
    public static final double BLOSSOM_HIGH = 9;
    private static final double BLOSSOM_RANGE = 1.4;
    private static final float BLOSSOM_DAMAGE = 5;

    private static final double FURROW_RANGE = 1;
    private static final float FURROW_DAMAGE = 2;

    private static final double FLY_SPEED = 0.2;
    private static final double FLY_RANGE = 28;
    private static final float FLY_DAMAGE = 2;
    private static final int FLY_WAIT = 12;

    public static final int SPARK_TICKS = 11;
    private static final double SPARK_RANGE = 1.5;
    private static final double SPARK_ARC = 1.1;

    private static final int LEAVES_GONE = 48;

    private static final int MINE_ARMED = 14;
    private static final double MINE_RANGE = 1.8;
    private static final float MINE_DAMAGE = 4;
    private static final double PUDDLE_RANGE = 2.2;
    private static final float PUDDLE_DAMAGE = 1;

    @Nullable
    private UUID owner;
    /** 상태가 바뀐 때. 서버와 화면 쪽이 따로 센다. */
    private int stateAt;
    /** 끝난 자리에 시든 꽃이 피는가 */
    private boolean blooms;
    /** 화면 쪽에서 불씨를 던진 손의 자리 */
    @Nullable
    private Vec3 thrownFrom;
    private Vec3 lerpTo = Vec3.ZERO;
    private int lerpSteps;

    public ChlorisAsh(EntityType<? extends ChlorisAsh> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    // ---- 놓기 ----

    @Nullable
    private static ChlorisAsh create(Entity source, HardChloris chloris, Form form, Vec3 place) {
        return create(source, chloris, form, place, chloris.getRandom().nextFloat() * 360);
    }

    @Nullable
    private static ChlorisAsh create(Entity source, HardChloris chloris, Form form, Vec3 place, float yaw) {
        ChlorisAsh ash = ModMobs.CHLORIS_ASH.get().create(source.level());
        if (ash == null) return null;
        ash.owner = chloris.getUUID();
        ash.entityData.set(FORM, form.ordinal());
        ash.entityData.set(CHLORIS, chloris.getId());
        ash.setPos(place);
        ash.setYRot(yaw);
        ash.refreshDimensions();
        source.level().addFreshEntity(ash);
        return ash;
    }

    static void quill(HardChloris chloris, int index, boolean blooms) {
        ChlorisAsh quill = create(chloris, chloris, Form.QUILL, chloris.position());
        if (quill == null) return;
        quill.entityData.set(NUMBER, index);
        quill.blooms = blooms;
    }

    static void blossom(HardChloris chloris, Vec3 ground, boolean blooms) {
        ChlorisAsh blossom = create(chloris, chloris, Form.BLOSSOM, ground);
        if (blossom == null) return;
        blossom.blooms = blooms;
        ChlorisCue.BLOSSOM.showAt(blossom, ground);
    }

    static void furrow(HardChloris chloris, Vec3 ground) {
        // 골은 채찍이 지나간 쪽으로 길다.
        Vec3 out = ground.subtract(chloris.position());
        ChlorisAsh furrow = create(chloris, chloris, Form.FURROW, ground, (float) Math.toDegrees(Math.atan2(-out.x, out.z)));
        if (furrow != null) ChlorisCue.FURROW.showAt(furrow, ground);
    }

    /** 손에서 하나씩 흩어져 나온다. */
    static void fly(HardChloris chloris, int index) {
        Vec3 out = Vec3.directionFromRotation(-20 - 15 * (index % 3), chloris.yBodyRot - 70 + 20 * index);
        ChlorisAsh fly = create(chloris, chloris, Form.FLY, chloris.position().add(0, 1.8, 0).add(out.scale(0.8)));
        if (fly == null) return;
        fly.entityData.set(NUMBER, index);
        fly.setDeltaMovement(out.scale(0.28));
        fly.playSound(ModSounds.CHLORIS_FLAP, 0.6F, 1.6F);
    }

    static void spark(HardChloris chloris, Vec3 place) {
        create(chloris, chloris, Form.SPARK, place);
    }

    @Nullable
    static ChlorisAsh leaves(HardChloris chloris, int closeTicks) {
        ChlorisAsh leaves = create(chloris, chloris, Form.LEAVES, chloris.position());
        if (leaves == null) return null;
        leaves.entityData.set(NUMBER, closeTicks);
        ChlorisCue.LEAVES.show(leaves);
        leaves.playSound(ModSounds.TREE_RISE, 3, 0.6F);
        return leaves;
    }

    static void white(HardChloris chloris, Vec3 ground) {
        create(chloris, chloris, Form.WHITE, ground);
    }

    static void mine(ChlorisSeed melon, HardChloris chloris, Vec3 ground) {
        create(melon, chloris, Form.MINE, ground);
    }

    static void puddle(ChlorisSeed mushroom, HardChloris chloris, Vec3 ground) {
        ChlorisAsh puddle = create(mushroom, chloris, Form.PUDDLE, ground);
        if (puddle != null) ChlorisCue.ASH_PUDDLE.showAt(puddle, ground);
    }

    /** 꿈속의 나비는 {@link Nightmare}가 옮긴다. */
    @Nullable
    static ChlorisAsh gold(HardChloris chloris, Vec3 place) {
        return create(chloris, chloris, Form.GOLD, place);
    }

    // ---- 상태 ----

    public Form form() {
        return Form.values()[entityData.get(FORM)];
    }

    public int number() {
        return entityData.get(NUMBER);
    }

    public int state() {
        return entityData.get(STATE);
    }

    public float stateAge(float partial) {
        return tickCount - stateAt + partial;
    }

    void setState(int state) {
        entityData.set(STATE, state);
        stateAt = tickCount;
    }

    /** 화면에서 가시가 떠 있을 등과 불씨를 던지는 손의 주인 */
    @Nullable
    public Entity source() {
        return level().getEntity(entityData.get(CHLORIS));
    }

    /** 불씨가 지금 있는 곳. 떨어질 자리에서 잰 블록이다. 아직 던진 손을 모르면 null */
    @Nullable
    public Vec3 sparkPlace(float partial) {
        if (thrownFrom == null) return null;
        double part = Mth.clamp((tickCount + partial) / (SPARK_TICKS - 1), 0, 1);
        return thrownFrom.subtract(position()).scale(1 - part).add(0, part + SPARK_ARC * 4 * part * (1 - part), 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) stateAt = tickCount;
        if (FORM.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (form()) {
            case FLY -> EntityDimensions.scalable(0.7F, 0.6F);
            case WHITE -> EntityDimensions.scalable(0.9F, 1.4F);
            case GOLD -> EntityDimensions.scalable(1, 0.9F);
            default -> super.getDimensions(pose);
        };
    }

    @Nullable
    private HardChloris chloris() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof HardChloris chloris && chloris.isAlive() ? chloris : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (form() == Form.SPARK) trail();
            if (lerpSteps > 0) {
                setPos(position().add(lerpTo.subtract(position()).scale(1.0 / lerpSteps)));
                lerpSteps--;
            }
            return;
        }
        HardChloris chloris = chloris();
        if (chloris == null || form().life > 0 && tickCount >= form().life) {
            if (form() == Form.FLY) crumble();
            discard();
            return;
        }
        switch (form()) {
            case QUILL -> quill(chloris);
            case BLOSSOM -> {
                if (tickCount != BLOSSOM_FALL) return;
                playSound(ModSounds.FLOWER_HIT, 0.9F, 0.7F);
                strike(chloris, BLOSSOM_RANGE, BLOSSOM_DAMAGE);
                chloris.ruin(position(), BLOSSOM_RANGE);
                if (blooms) DeadBloom.grow(chloris, position());
            }
            case FURROW -> {
                if (tickCount >= 6 && tickCount % 2 == 0) prick(chloris, FURROW_RANGE, FURROW_DAMAGE);
            }
            case FLY -> fly(chloris);
            case SPARK -> {
                if (tickCount != SPARK_TICKS - 1) return;
                chloris.ruin(position(), SPARK_RANGE);
                for (LivingEntity victim : under(chloris, SPARK_RANGE)) EmberMark.stick(victim, chloris);
            }
            case LEAVES -> {
                if (state() == TORN || state() == SPAT) {
                    if (tickCount - stateAt >= LEAVES_GONE) discard();
                } else if (chloris.action() != Chloris.Action.WRAP) setState(SPAT);
            }
            case MINE -> {
                if (tickCount % 6 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.35, getZ(), 1, 0.08, 0.05, 0.08, 0);
                if (tickCount >= MINE_ARMED && !under(chloris, 0.8).isEmpty()) blowUp(chloris);
            }
            case GOLD -> {
                if (chloris.action() != Chloris.Action.NIGHTMARE) discard();
            }
            case PUDDLE -> {
                if (tickCount % 2 == 0) prick(chloris, PUDDLE_RANGE, PUDDLE_DAMAGE);
            }
            default -> {
            }
        }
    }

    /** 날아가는 불씨가 불티를 흘린다. */
    private void trail() {
        if (thrownFrom == null && source() != null) thrownFrom = source().position().add(0, 1.9, 0);
        Vec3 place = sparkPlace(0);
        if (place == null) return;
        for (int i = 0; i < 3; i++) {
            level().addParticle(i == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, getX() + place.x + 0.15 * (random.nextDouble() - 0.5), getY() + place.y + 0.15 * (random.nextDouble() - 0.5), getZ() + place.z + 0.15 * (random.nextDouble() - 0.5), 0, 0.01, 0);
        }
    }

    private List<LivingEntity> under(HardChloris chloris, double range) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(range, 0.5, range).expandTowards(0, 1.4, 0),
                victim -> chloris.isFoe(victim) && victim.position().subtract(position()).horizontalDistance() < range);
    }

    private void strike(HardChloris chloris, double range, float damage) {
        for (LivingEntity victim : under(chloris, range)) {
            // 여럿이 한꺼번에 닿아도 하나씩 다친다.
            victim.invulnerableTime = 0;
            victim.hurt(Harm.mob(this, chloris), damage);
        }
    }

    private void prick(HardChloris chloris, double range, float damage) {
        for (LivingEntity victim : under(chloris, range)) {
            if (!chloris.pricks(victim)) continue;
            victim.hurt(Harm.mob(this, chloris), damage);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), chloris);
        }
    }

    // ---- 등 뒤의 마른 가시 ----

    /** 클로리스의 등 뒤에 부채처럼 떠 있는 자리. 발밑에서 잰 블록이다. */
    public static Vec3 quillPlace(float bodyYaw, int index) {
        double angle = Math.toRadians((index - (AshenSkills.QUILL_COUNT - 1) / 2.0) * 20);
        Vec3 back = Vec3.directionFromRotation(0, bodyYaw + 180), side = Vec3.directionFromRotation(0, bodyYaw + 90);
        return side.scale(Math.sin(angle) * 2.9).add(back.scale(0.8)).add(0, 1.9 + Math.cos(angle) * 2.3, 0);
    }

    private void quill(HardChloris chloris) {
        if (state() == 0) {
            if (chloris.action() != Chloris.Action.QUILLS) discard();
            else if (tickCount >= QUILL_FROM + QUILL_GAP * number() && chloris.getTarget() != null) aim(chloris, chloris.getTarget());
            return;
        }
        int age = tickCount - stateAt;
        if (age == QUILL_AIM) playSound(ModSounds.CHLORIS_THROW, 1, 1.6F);
        if (age == QUILL_LANDED) {
            playSound(ModSounds.PATH_FLOWER_BURST, 1, 0.8F);
            strike(chloris, QUILL_RANGE, QUILL_DAMAGE);
        }
        if (age == QUILL_LANDED + 12 && blooms) DeadBloom.grow(chloris, position());
        if (age >= QUILL_GONE) discard();
    }

    /** 겨눈 자리가 정해지면 바닥에 보이고, 조금 뒤 날아간다. */
    private void aim(HardChloris chloris, LivingEntity target) {
        Vec3 ground = chloris.groundBelow(target.position());
        if (ground == null) ground = target.position();
        setPos(ground);
        setState(1);
        ChlorisCue.QUILL.showAt(this, ground);
    }

    // ---- 마른 잎 나비 떼 ----

    /** 가까운 사람을 쫓아가 닿으면 터진다. 서로 뭉치지 않게 저마다 조금씩 흔들린다. */
    private void fly(HardChloris chloris) {
        LivingEntity prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLY_RANGE), chloris::isFoe).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        Vec3 way = getDeltaMovement().scale(0.86);
        if (prey != null && tickCount > FLY_WAIT) {
            Vec3 goal = prey.position().add(0, prey.getBbHeight() * 0.6, 0).subtract(position());
            if (goal.length() < 0.8) {
                prey.invulnerableTime = 0;
                chloris.sicken(prey, Harm.mob(this, chloris), FLY_DAMAGE);
                crumble();
                discard();
                return;
            }
            double sway = tickCount * 0.35 + number() * 1.7, much = Math.min(1, goal.length() / 4) * 0.05;
            way = way.add(goal.normalize().scale(FLY_SPEED * 0.14)).add(Math.sin(sway) * much, Math.cos(sway * 1.3) * much, Math.cos(sway) * much);
        }
        setDeltaMovement(way);
        setPos(position().add(way));
        if (way.horizontalDistance() > 0.01) setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
    }

    private void crumble() {
        ((ServerLevel) level()).sendParticles(ParticleTypes.ASH, getX(), getY() + 0.3, getZ(), 16, 0.2, 0.2, 0.2, 0);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.3, getZ(), 6, 0.15, 0.15, 0.15, 0.03);
        playSound(ModSounds.FLOWER_HIT, 0.6F, 1.5F);
    }

    // ---- 불씨 씨앗 ----

    private void blowUp(HardChloris chloris) {
        if (!isAlive()) return;
        ((ServerLevel) level()).sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 6, 0.2, 0.1, 0.2, 0);
        ChlorisCue.EMBER_BURST.showAt(this, position());
        playSound(ModSounds.POLLEN_BLAST, 1, 1.3F);
        strike(chloris, MINE_RANGE, MINE_DAMAGE);
        discard();
    }

    // ---- 부수기 ----

    @Override
    public boolean isPickable() {
        return form() == Form.FLY || form() == Form.WHITE || form() == Form.MINE || form() == Form.GOLD;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isPickable() || source.getEntity() instanceof Enemy || Harm.isBlast(source) || isInvulnerableTo(source)) return false;
        if (level().isClientSide || !isAlive()) return true;
        switch (form()) {
            case FLY -> {
                crumble();
                discard();
            }
            case MINE -> {
                HardChloris chloris = chloris();
                if (chloris != null) blowUp(chloris);
            }
            case GOLD -> {
                HardChloris chloris = chloris();
                if (chloris != null) Nightmare.wake(chloris, this);
            }
            default -> {
                // 하얀 꽃가루가 눈앞의 재를 씻어 낸다.
                if (source.getEntity() instanceof LivingEntity victim && victim.removeEffect(MobEffects.BLINDNESS)) {
                    level().playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1.5F, 1.2F);
                    ChlorisCue.CLEARED.show(victim);
                }
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LILY_OF_THE_VALLEY.defaultBlockState()), getX(), getY() + 1.1, getZ(), 10, 0.3, 0.2, 0.3, 0.05);
                playSound(ModSounds.PETAL_HIT, 1, 1.4F);
            }
        }
        return true;
    }

    // ---- 화면과 저장 ----

    /** 나비는 부드럽게, 나머지는 바로 옮긴다. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleports) {
        setYRot(yaw);
        if (form() == Form.FLY || form() == Form.GOLD) {
            lerpTo = new Vec3(x, y, z);
            lerpSteps = Mth.clamp(steps, 1, 3);
        } else setPos(x, y, z);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 80 * 80;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FORM, 0);
        entityData.define(CHLORIS, -1);
        entityData.define(NUMBER, 0);
        entityData.define(STATE, 0);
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
