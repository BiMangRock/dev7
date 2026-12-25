package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** 메두사 하드. 눈을 감아 방패를 속이고, 체력이 줄 때마다 머리의 뱀이 진짜 몹으로 떨어져 나온다. */
public class HardMedusa extends Medusa {
    /** 머리에 붙어 있는 뱀. 한 마리가 한 비트다. */
    private static final EntityDataAccessor<Integer> HAIR = SynchedEntityData.defineId(HardMedusa.class, EntityDataSerializers.INT);
    public static final int HEADS = 12;
    private static final int ALL_HAIR = (1 << HEADS) - 1;
    /** 떨어지는 동작이 뽑는 뱀이 2번이라서 거기부터 뽑는다. */
    private static final int[] SHED_ORDER = {2, 3, 0, 5, 4, 1, 7, 6, 9, 8, 11, 10};
    /** 최대 체력의 이만큼이 줄 때마다 뱀 세 마리 */
    private static final float SHED_STEP = 0.15F;
    private static final int SHED_COUNT = 3;
    private static final int SHED_AT = 15;
    private static final int MAX_SNAKES = 12;
    private static final int REGROW_TICKS = 400;
    private static final int GROWING_TICKS = 40;
    private static final float BALD_DAMAGE = 2;
    private static final float SPEED_PER_SNAKE = 0.025F;
    private static final UUID SPEED_ID = UUID.fromString("5c0c7a0e-6b0f-4d0e-9d4e-2f1f6f0f1c12");
    private static final float SHUT_CHANCE = 0.4F;
    /** 눈이 감겨 있는 동안. 고개 숙인 뱀을 볼 시간을 준 뒤부터 센다. */
    private static final int SHUT_START = 24;
    private static final int SHUT_END = 66;
    private static final byte CLAW_EVENT = 71;

    private final int[] regrow = new int[HEADS];
    private int shed;
    private int living;
    /** 살아 있는 머리 뱀이 있었다. 모두 잡으면 머리가 빈다. */
    private boolean hadSnakes;
    private boolean feinted;
    /** 화면 쪽에서 할퀴기 시작한 때와 뱀이 새로 난 때 */
    public int clawStart = -100;
    private final int[] grownAt = new int[HEADS];
    private int shownHair = ALL_HAIR;

    public HardMedusa(EntityType<? extends HardMedusa> type, Level level) {
        super(type, level);
        xpReward = 300;
        bossBar.setColor(BossEvent.BossBarColor.RED);
        Arrays.fill(grownAt, -GROWING_TICKS);
    }

    public static AttributeSupplier.Builder attributes() {
        return Medusa.attributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 10).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 40).add(ForgeMod.SWIM_SPEED.get(), 3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HAIR, ALL_HAIR);
    }

    // ---- 나타나기 ----

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType type,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        start(Action.RISE);
        return super.finalizeSpawn(world, difficulty, type, group, tag);
    }

    /** 불러낸 메두사는 멀어져도 사라지지 않는다. */
    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    // ---- 머리의 뱀 ----

    private boolean hasHair(int index) {
        return (entityData.get(HAIR) >> index & 1) == 1;
    }

    private void setHair(int index, boolean there) {
        int bit = 1 << index;
        entityData.set(HAIR, there ? entityData.get(HAIR) | bit : entityData.get(HAIR) & ~bit);
        if (!there) regrow[index] = REGROW_TICKS;
    }

    public int hairCount() {
        return Integer.bitCount(entityData.get(HAIR));
    }

    /** 화면에 그릴 뱀의 크기. 새로 난 뱀은 조금씩 자란다. */
    public float hairSize(int index, float partial) {
        return hasHair(index) ? Mth.clamp((tickCount - grownAt[index] + partial) / GROWING_TICKS, 0, 1) : 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!level.isClientSide || !HAIR.equals(key) || grownAt == null) return;
        for (int i = 0; i < HEADS; i++) if (hasHair(i) && (shownHair >> i & 1) == 0) grownAt[i] = tickCount;
        shownHair = entityData.get(HAIR);
    }

    @Override
    public int awakeSnakes() {
        int count = hairCount();
        return count >= 9 ? 9 : count >= 4 ? 6 : 3;
    }

    /** 떨어져 나와 살아 있는 뱀들 */
    public List<HeadSnake> headSnakes() {
        return level.getEntitiesOfClass(HeadSnake.class, getBoundingBox().inflate(64), snake -> snake.isAlive() && getUUID().equals(snake.owner()));
    }

    @Override
    protected void customServerAiStep() {
        Action action = action();
        if (action != Action.BALD) {
            for (int i = 0; i < HEADS; i++) if (!hasHair(i) && --regrow[i] <= 0) setHair(i, true);
        }
        if (tickCount % 5 == 0) countSnakes();
        // 막 불러온 월드에서는 뱀이 아직 안 보일 수 있다.
        if (hadSnakes && living == 0 && tickCount > 40 && canGoBald(action)) goBald();
        else if (action == Action.NONE && shed < shedsDue()) startShed();
        super.customServerAiStep();
    }

    private void countSnakes() {
        living = headSnakes().size();
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SPEED_ID);
        if (living > 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, "levelzombies.head_snakes", SPEED_PER_SNAKE * living, Operation.MULTIPLY_BASE));
    }

    private int shedsDue() {
        return (int) ((1 - getHealth() / getMaxHealth()) / SHED_STEP + 0.001F);
    }

    private void startShed() {
        shed++;
        if (living >= MAX_SNAKES || hairCount() == 0) return;
        start(Action.SHED);
    }

    private void shedSnakes() {
        int left = Math.min(SHED_COUNT, MAX_SNAKES - living);
        int turn = 0;
        for (int index : SHED_ORDER) {
            if (left == 0) break;
            if (!hasHair(index)) continue;
            HeadSnake snake = ModMobs.HEAD_SNAKE.get().create(level);
            if (snake == null) return;
            left--;
            setHair(index, false);
            Vec3 way = facing().yRot((float) Math.toRadians(new int[]{0, 50, -50}[turn++]));
            Vec3 place = position().add(way.scale(1.6));
            if (!level.noCollision(snake.getType().getAABB(place.x, place.y, place.z))) place = position();
            float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            snake.moveTo(place.x, place.y, place.z, yaw, 0);
            snake.yBodyRot = snake.yHeadRot = yaw;
            snake.fallFrom(this);
            level.addFreshEntity(snake);
            living++;
            hadSnakes = true;
        }
    }

    // ---- 비어 버린 머리 ----

    /** 이 동작들은 끊지 않고 끝난 다음에 머리가 빈다. */
    private static boolean canGoBald(Action action) {
        return action != Action.RISE && action != Action.MOLT && action != Action.SHED && action != Action.STONED && action != Action.BALD;
    }

    private void goBald() {
        hadSnakes = false;
        shielded.clear();
        entityData.set(HAIR, 0);
        start(Action.BALD);
    }

    @Override
    Action next(Action action) {
        if (action == Action.BALD) entityData.set(HAIR, ALL_HAIR);
        return action == Action.SHUT ? Action.GAZE_READY : super.next(action);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (action() == Action.RISE && !source.isBypassInvul()) return false;
        return super.hurt(source, action() == Action.BALD ? amount * BALD_DAMAGE : amount);
    }

    // ---- 동작 ----

    @Override
    public void start(Action action) {
        super.start(action);
        switch (action) {
            case RISE -> playSound(ModSounds.MEDUSA_RISE, 2, 1);
            // 진짜 시선의 경고음과 달라서 귀로도 속임수를 알 수 있다.
            case SHUT -> playSound(ModSounds.MEDUSA_SHUT, 2, 1);
            case SHED -> playSound(ModSounds.MEDUSA_SHED, 2, 1);
            case BALD -> playSound(ModSounds.MEDUSA_BALD, 2, 1);
            default -> {
            }
        }
    }

    @Override
    void act(Action action, int age) {
        switch (action) {
            case RISE -> rise(age);
            case SHUT -> {
                if (age >= SHUT_START && age < SHUT_END) foolShields();
            }
            case SHED -> {
                if (age == SHED_AT) shedSnakes();
            }
            default -> {
            }
        }
        super.act(action, age);
    }

    private void rise(int age) {
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        if (age > 44) return;
        boolean wet = isInWater();
        ((ServerLevel) level).sendParticles(wet ? ParticleTypes.SPLASH : new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                getX(), getY() + (wet ? 0.8 : 0.1), getZ(), 12, 0.9, 0.1, 0.9, 0.1);
    }

    /** 눈을 뜰 때가 있고 감을 때가 있다. 두 번 이어서 속이지는 않는다. */
    @Override
    void startGaze() {
        feinted = !feinted && random.nextFloat() < SHUT_CHANCE;
        if (feinted) start(Action.SHUT);
        else super.startGaze();
    }

    /** 감은 눈은 반사되지 않는다. 이때 든 방패는 헛되이 굳고, 곧 진짜 시선이 온다. */
    private void foolShields() {
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(GAZE_RANGE))) {
            if (!player.isSpectator() && isInGaze(player) && isShielding(player)) shielded.add(player);
        }
        if (!shielded.isEmpty()) finishGaze();
    }

    /** 돌이 된 모습은 텍스처를 통째로 바꿔서 보여 준다. */
    @Override
    void showStone(int percent) {
    }

    /** 살아 있는 뱀 넷마다 독이 한 겹씩 더 쌓인다. 돌이 된 몸은 물지 못한다. */
    @Override
    int biteStacks() {
        return 1 + living / 4;
    }

    @Override
    void bite() {
        if (getTarget() != null && !Petrify.isStatue(getTarget())) super.bite();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level.broadcastEntityEvent(this, CLAW_EVENT);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CLAW_EVENT) clawStart = tickCount;
        else super.handleEntityEvent(id);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Hair", entityData.get(HAIR));
        tag.putIntArray("Regrow", regrow);
        tag.putInt("Shed", shed);
        tag.putBoolean("HadSnakes", hadSnakes);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("Hair")) return;
        entityData.set(HAIR, tag.getInt("Hair"));
        int[] saved = tag.getIntArray("Regrow");
        System.arraycopy(saved, 0, regrow, 0, Math.min(saved.length, HEADS));
        shed = tag.getInt("Shed");
        hadSnakes = tag.getBoolean("HadSnakes");
    }
}
