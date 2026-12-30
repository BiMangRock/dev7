package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** 흑요석 메두사의 그림자 분신. 진짜와 똑같이 싸우지만 세 번 맞으면 흩어지고, 보상도 체력바도 없다. */
public class ShadeMedusa extends Medusa {
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(ShadeMedusa.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFE_TICKS = 300;
    static final int HITS = 3;
    private static final int BETWEEN = 8;
    /** 그림자 걸음으로 솟은 뒤 이때까지는 진짜처럼 눈이 빛난다. */
    private static final int LIT_TICKS = 42;
    private static final byte CLAW_EVENT = 71;

    @Nullable
    private UUID owner;
    private int hits;
    private int hitAt = -BETWEEN;
    private int litLeft;
    private final MedusaBeam beam = new MedusaBeam(this);
    final MedusaStep step = new MedusaStep(this);
    /** 화면 쪽에서 할퀴기 시작한 때 */
    public int clawStart = -100;

    public ShadeMedusa(EntityType<? extends ShadeMedusa> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LIT, false);
    }

    /** way 쪽으로 갈라져 나온다. */
    static void split(HardMedusa medusa, Vec3 way) {
        ShadeMedusa shade = ModMobs.SHADE_MEDUSA.get().create(medusa.level());
        if (shade == null) return;
        shade.owner = medusa.getUUID();
        shade.setHealth(shade.getMaxHealth());
        shade.moveTo(medusa.getX(), medusa.getY(), medusa.getZ(), medusa.yBodyRot, 0);
        shade.yBodyRot = shade.yHeadRot = medusa.yBodyRot;
        shade.setDeltaMovement(way.scale(0.9).add(0, 0.12, 0));
        shade.setTarget(medusa.getTarget());
        medusa.level().addFreshEntity(shade);
    }

    boolean isOf(HardMedusa medusa) {
        return isAlive() && !isRemoved() && medusa.getUUID().equals(owner);
    }

    @Nullable
    private HardMedusa real() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof HardMedusa found && found.isAlive() ? found : null;
    }

    public boolean isLit() {
        return entityData.get(LIT);
    }

    /** 뱀의 수가 진짜와 달라 보이지 않게 언제나 같다. */
    @Override
    public int awakeSnakes() {
        return 9;
    }

    @Override
    protected void customServerAiStep() {
        HardMedusa real = real();
        if (real == null || tickCount > LIFE_TICKS && action() == Action.NONE || real.form() != MedusaForm.OBSIDIAN) {
            vanish(false);
            return;
        }
        setTarget(real.getTarget());
        if (isLit() && action() != Action.STEP && --litLeft <= 0) entityData.set(LIT, false);
        super.customServerAiStep();
    }

    @Override
    boolean molts() {
        return false;
    }

    /** 무엇을 할지는 진짜가 셋 가운데 하나씩 골라 시킨다. */
    @Override
    void choose(LivingEntity target) {
    }

    void walkShadow(int spot) {
        litLeft = LIT_TICKS;
        entityData.set(LIT, true);
        step.start(spot);
    }

    @Override
    void act(Action action, int age) {
        if (action == Action.BEAM) beam.tick(age);
        if (action == Action.STEP && step.tick(age)) {
            vanish(true);
            return;
        }
        super.act(action, age);
    }

    /** 가짜의 시선을 반사하면 가짜가 깨진다. */
    @Override
    void reflect(Player player) {
        finishGaze();
        playSound(ModSounds.GAZE_REFLECT, 2, 1);
        vanish(true);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        showClaw();
        return super.doHurtTarget(target);
    }

    @Override
    void showClaw() {
        level().broadcastEntityEvent(this, CLAW_EVENT);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CLAW_EVENT) clawStart = tickCount;
        else super.handleEntityEvent(id);
    }

    /** broken이면 사람이 깨뜨린 것이다. */
    void vanish(boolean broken) {
        if (isRemoved()) return;
        HardMedusa real = real();
        MedusaCue.VANISH.show(this);
        playSound(ModSounds.MIRAGE_VANISH, 1.2F, 0.6F);
        discard();
        if (broken && real != null) real.onShadeBroken();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || !isAlive() || isRemoved()) return false;
        if (Harm.isAbsolute(source)) {
            vanish(false);
            return true;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker instanceof Enemy) return false;
        if (action() == Action.STEP && MedusaStep.isUnder(tickCount - actionStart()) || tickCount - hitAt < BETWEEN) return false;
        hitAt = tickCount;
        level().broadcastEntityEvent(this, (byte) 2);
        playSound(getHurtSound(source), 1, 0.8F);
        if (++hits >= HITS) vanish(true);
        return true;
    }

    /** 체력바는 진짜에게만 있다. */
    @Override
    public void startSeenByPlayer(ServerPlayer player) {
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
