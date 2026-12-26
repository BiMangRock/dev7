package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.hostage.Hostage;
import levelzombies.net.Vision;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/**
 * 여명 교단의 신도. 이미 죄를 씻은 영혼이라 미워하지 않고, 울면서 죄인을 끌어안아 붙든다.
 * 오른쪽 클릭으로 밀쳐내면 죄가 되지 않는다. 베면 죄악이 쌓인다.
 */
public class Follower extends Monster {
    public enum Kind {
        /** 촛불지기: 주변의 상처를 낫게 한다. */
        CANDLE,
        /** 성가대: 보호막을 둘러 준다. */
        CHOIR,
        /** 성기사: 교주 앞을 막아선다. */
        KNIGHT,
        /** 종지기: 신도들의 걸음을 빠르게 한다. */
        BELL,
        /** 고해 사제: 좋은 효과를 씻어 낸다. */
        CONFESSOR,
        /** 순교자: 베면 다른 신도가 낫고 죄가 두 배로 쌓인다. */
        MARTYR;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** 모델의 동작 이름과 같다. */
    public enum Act {
        IDLE, PRAY, ACT, EMBRACE, PUSHED, FLOAT;

        public String clip() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.INT);

    /** 베인 영혼이 하늘로 올라가는 시간 */
    public static final int ASCEND_TICKS = 88;
    private static final int PUSHED_TICKS = 32;
    private static final int GIVE_WAY = 70;
    private static final int EMBRACE_TICKS = 70;
    private static final int ACT_TICKS = 34;
    private static final double REACH = 1.5;
    private static final double HOLD = 0.3;
    private static final double AROUND = 8;
    private static final double PUSH = 0.62;

    @Nullable
    private DawnPriest priest;
    private boolean chasing;
    private int actStart;
    private int restUntil;
    private int nextWork;
    private int ascending;
    @Nullable
    private LivingEntity held;

    public Follower(EntityType<? extends Follower> type, Level level) {
        super(type, level);
        xpReward = 0;
        nextWork = 60 + random.nextInt(60);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 32);
    }

    void join(@Nullable DawnPriest priest, Kind kind) {
        this.priest = priest;
        entityData.set(KIND, kind.ordinal());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
        entityData.define(ACT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ServeGoal());
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public Act doing() {
        return Act.values()[entityData.get(ACT)];
    }

    public int actStart() {
        return actStart;
    }

    void start(Act act) {
        if (act == doing()) return;
        entityData.set(ACT, act.ordinal());
        actStart = tickCount;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key) && level.isClientSide) actStart = tickCount;
    }

    // ---- 교주가 시키는 일 ----

    void chase(boolean chasing) {
        this.chasing = chasing;
    }

    boolean canGuard() {
        return doing() != Act.PUSHED && tickCount >= restUntil;
    }

    /** 상인의 곁에서 함께 기도할 수 있는가 */
    public boolean isCalm() {
        return doing() != Act.PUSHED && doing() != Act.EMBRACE && doing() != Act.FLOAT;
    }

    /** 지키는 상인이 기도하고 있는가 */
    private boolean isWardPraying() {
        Hostage ward = priest == null ? null : priest.wardOf(this);
        return ward != null && ward.state() == Hostage.State.PRAYING;
    }

    /** 맡은 일의 몸짓을 한다. */
    void act() {
        if (doing() == Act.IDLE || doing() == Act.PRAY) start(Act.ACT);
    }

    /** 순교자의 빛이 모두 낫게 한다. */
    void bless() {
        setHealth(getMaxHealth());
        glint(ParticleTypes.HEART, 4);
    }

    private void glint(net.minecraft.core.particles.ParticleOptions kind, int count) {
        ((ServerLevel) level).sendParticles(kind, getX(), getY(0.8), getZ(), count, 0.35, 0.4, 0.35, 0.02);
    }

    // ---- 매 틱 ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (priest == null || priest.isRemoved()) {
            vanish();
            return;
        }
        int age = tickCount - actStart;
        if (doing() == Act.ACT && age > ACT_TICKS || doing() == Act.PUSHED && age > PUSHED_TICKS) start(Act.IDLE);
        if (doing() == Act.EMBRACE) embrace(age);
        else if (tickCount >= nextWork && doing() != Act.PUSHED && !priest.praying() && !isWardPraying()) work();
    }

    private List<Follower> friends() {
        return level.getEntitiesOfClass(Follower.class, getBoundingBox().inflate(AROUND), follower -> follower.isAlive() && follower.priest == priest);
    }

    private void work() {
        nextWork = tickCount + 90;
        switch (kind()) {
            case CANDLE -> {
                List<Follower> hurt = friends();
                hurt.removeIf(follower -> follower.getHealth() >= follower.getMaxHealth());
                boolean near = priest.phase() == DawnPriest.Phase.LAW && priest.getHealth() < priest.getMaxHealth() && distanceTo(priest) < AROUND + 2;
                if (hurt.isEmpty() && !near) return;
                act();
                playSound(ModSounds.DAWN_CANDLE, 1, 1);
                hurt.forEach(follower -> {
                    follower.heal(6);
                    follower.glint(ParticleTypes.HEART, 2);
                });
                if (near) priest.heal(4);
            }
            case CHOIR -> {
                nextWork = tickCount + 180;
                act();
                playSound(ModSounds.DAWN_CHOIR, 1.2F, 1);
                friends().forEach(follower -> follower.shield(6));
                if (distanceTo(priest) < AROUND + 2) priest.setAbsorptionAmount(Math.min(24, priest.getAbsorptionAmount() + 8));
            }
            case BELL -> {
                nextWork = tickCount + 140;
                act();
                playSound(ModSounds.DAWN_HANDBELL, 1.2F, 1);
                friends().forEach(follower -> follower.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1)));
            }
            case CONFESSOR -> {
                for (LivingEntity foe : priest.foesAt(position(), 6)) {
                    MobEffectInstance good = foe.getActiveEffects().stream().filter(effect -> effect.getEffect().isBeneficial()).findFirst().orElse(null);
                    if (good == null) continue;
                    act();
                    foe.removeEffect(good.getEffect());
                    playSound(ModSounds.DAWN_CONFESS, 1.2F, 1);
                    ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD, foe.getX(), foe.getY(0.6), foe.getZ(), 16, 0.4, 0.6, 0.4, 0.05);
                    return;
                }
                nextWork = tickCount + 20;
            }
            default -> {
            }
        }
    }

    private void shield(float amount) {
        setAbsorptionAmount(Math.max(getAbsorptionAmount(), amount));
        glint(ParticleTypes.END_ROD, 5);
    }

    // ---- 끌어안기와 밀쳐내기 ----

    private void embrace(int age) {
        if (held == null || !held.isAlive() || age > EMBRACE_TICKS || distanceTo(held) > REACH + 1.2) {
            letGo();
            return;
        }
        if (age % 6 == 0) Burden.weigh(held, HOLD, 10);
        if (age % 10 == 0) ((ServerLevel) level).sendParticles(ParticleTypes.FALLING_WATER, getX(), getEyeY() - 0.1, getZ(), 2, 0.15, 0, 0.15, 0);
        if (age % 40 == 5 && held instanceof Player player) player.displayClientMessage(new TranslatableComponent("message.levelzombies.dawn.push"), true);
    }

    private void letGo() {
        held = null;
        restUntil = tickCount + GIVE_WAY;
        start(Act.IDLE);
    }

    private void hold(LivingEntity victim) {
        held = victim;
        getNavigation().stop();
        start(Act.EMBRACE);
        if (random.nextInt(3) == 0) priest.say(Line.FLOCK);
    }

    /** 밀쳐내면 물러설 뿐 죄가 되지 않는다. */
    void push(LivingEntity by) {
        if (doing() == Act.PUSHED || !isAlive()) return;
        held = null;
        start(Act.PUSHED);
        restUntil = tickCount + PUSHED_TICKS + GIVE_WAY;
        getNavigation().stop();
        Vec3 way = position().subtract(by.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? by.getLookAngle().multiply(1, 0, 1) : way;
        way = way.normalize().scale(PUSH);
        setDeltaMovement(way.x, 0.22, way.z);
        hasImpulse = true;
        playSound(ModSounds.DAWN_FOLLOWER_PUSH, 1, 0.95F + random.nextFloat() * 0.1F);
        if (priest == null) return;
        priest.show(Vision.Kind.PUSHED, position().add(0, 1.1, 0), 0);
        priest.followerPushed(this, by);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) return InteractionResult.PASS;
        if (!level.isClientSide) push(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ---- 베이면 ----

    @Override
    public void die(DamageSource source) {
        if (level.isClientSide || ascending > 0) return;
        super.die(source);
        ascending = 1;
        start(Act.FLOAT);
        playSound(kind() == Kind.MARTYR ? ModSounds.DAWN_MARTYR : ModSounds.DAWN_FOLLOWER_ASCEND, 2, 1);
        LivingEntity killer = source.getEntity() instanceof LivingEntity living ? living : getKillCredit();
        if (priest != null && !priest.isRemoved()) priest.followerKilled(this, killer);
    }

    /** 피를 흘리며 쓰러지지 않고, 하얀 영혼이 되어 올라간다. */
    @Override
    protected void tickDeath() {
        if (level.isClientSide) return;
        ascending++;
        noPhysics = true;
        setNoGravity(true);
        double k = Mth.clamp((ascending - 10) / (double) ASCEND_TICKS, 0, 1);
        setPos(getX(), getY() + 0.3 * k, getZ());
        if (ascending > ASCEND_TICKS) remove(RemovalReason.KILLED);
    }

    void vanish() {
        if (isRemoved()) return;
        glint(ParticleTypes.END_ROD, 24);
        discard();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return true;
    }

    @Override
    protected Component getTypeName() {
        return new TranslatableComponent("entity.levelzombies.dawn_follower." + kind().id());
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.DAWN_CANDLE;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    /** 부르면 가서 붙들고, 아니면 제자리에서 기도한다. */
    private class ServeGoal extends Goal {
        private ServeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return priest != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = priest.getTarget();
            if (doing() == Act.PUSHED) return;
            if (doing() == Act.EMBRACE) {
                if (held != null) getLookControl().setLookAt(held, 30, 30);
                return;
            }
            boolean praying = priest.praying() || isWardPraying();
            if (chasing && !praying && target != null && target.isAlive() && tickCount >= restUntil) {
                getLookControl().setLookAt(target, 30, 30);
                if (distanceTo(target) < REACH && Math.abs(target.getY() - getY()) < 1.2) hold(target);
                else if (tickCount % 5 == 0) getNavigation().moveTo(target, 1.05);
                return;
            }
            Vec3 post = priest.postOf(kind());
            double off = post.subtract(position()).horizontalDistance();
            if (off > (kind() == Kind.KNIGHT ? 0.7 : 1.5)) {
                if (tickCount % 5 == 0) getNavigation().moveTo(post.x, post.y, post.z, kind() == Kind.KNIGHT ? 1.3 : 0.9);
                if (doing() == Act.PRAY) Follower.this.start(Act.IDLE);
                return;
            }
            getNavigation().stop();
            if (praying) {
                getLookControl().setLookAt(priest, 30, 30);
                Follower.this.start(Act.PRAY);
            } else {
                if (doing() == Act.PRAY) Follower.this.start(Act.IDLE);
                if (target != null) getLookControl().setLookAt(target, 30, 30);
            }
        }
    }
}
