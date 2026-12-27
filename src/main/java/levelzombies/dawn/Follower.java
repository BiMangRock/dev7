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
import java.util.ArrayList;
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

    /** 싸우기 전에 도는 길. 가운데에서 잰 자리와 머무는 시간(틱) */
    private static final double[][][] ROUTES = {
            {{-4.4, 4.75, 64}, {-1.5, 2.5, 0}, {4.1, 4.75, 50}, {1.9, 1.9, 0}},
            {{3.9, 0.4, 50}, {4.4, -4.4, 60}, {1.5, -6, 0}, {2.1, -1.9, 0}},
            {{-2.1, 3.25, 0}, {-2.25, -6.5, 20}, {2.25, -6.5, 0}, {2.4, 3.1, 20}},
            {{5.25, 2.5, 60}, {2.9, -3.25, 0}, {5.25, -3.6, 50}},
            {{-7, 4.4, 60}, {-4.5, 1.6, 0}, {-4.75, -3.5, 40}, {-4.4, 1.9, 0}},
            {{0.75, 1.75, 84}, {-1.4, -2.25, 0}, {0.6, -4.6, 70}, {2.9, 0.9, 0}}};
    private static final int HINTS = 3;
    private static final int TALK_TICKS = 80;
    /** 싸움이 시작되면 하늘을 올려다보다가 제자리로 달린다. */
    private static final int LOOK_UP = 22;
    private static final int ENTER_TICKS = 14;
    /** 집결해서 다가오는 걸음. 초당 1.7블록쯤 된다. */
    private static final double MARCH = 0.655;

    @Nullable
    private DawnPriest priest;
    private int step;
    private int strollAt;
    private int hint;
    @Nullable
    private Player listener;
    /** 고해소로 들어가는 길 */
    @Nullable
    private Vec3 shelter;
    private int entering;
    /** 집결하는 동안 갈 자리. 이때는 다치지도 밀리지도 않는다. */
    @Nullable
    private Vec3 march;
    private boolean marching;
    @Nullable
    private Vec3 pushedWay;
    @Nullable
    private LivingEntity pushedBy;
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

    // ---- 싸우기 전 ----

    /** 처음 서 있을 자리 */
    Vec3 route(DawnPriest priest, Kind kind) {
        double[] at = ROUTES[kind.ordinal()][0];
        return priest.on(at[0], at[1]);
    }

    /** 성당 안을 정해진 길로 돌아다닌다. */
    private void stroll() {
        if (listener != null) {
            getNavigation().stop();
            getLookControl().setLookAt(listener, 30, 30);
            if (tickCount > strollAt || listener.distanceToSqr(this) > 64) listener = null;
            return;
        }
        double[][] route = ROUTES[kind().ordinal()];
        double[] at = route[step % route.length];
        Vec3 place = priest.on(at[0], at[1]);
        if (place.subtract(position()).horizontalDistance() > 0.9) {
            if (doing() == Act.PRAY) start(Act.IDLE);
            if (tickCount % 10 == getId() % 10) getNavigation().moveTo(place.x, place.y, place.z, 0.62);
            strollAt = tickCount + (int) at[2];
            return;
        }
        if (kind() == Kind.MARTYR && at[2] > 0) start(Act.PRAY);
        else if (at[2] > 0 && strollAt - tickCount == (int) at[2] / 2) act();
        if (tickCount >= strollAt) step++;
    }

    /** 말을 걸면 저마다 힌트를 한마디씩 넌지시 건넨다. */
    private void talk(Player player) {
        if (listener == player && strollAt - tickCount > TALK_TICKS - 12) return;
        listener = player;
        strollAt = tickCount + TALK_TICKS;
        if (doing() == Act.PRAY) start(Act.IDLE);
        player.sendMessage(new TranslatableComponent("levelzombies.dawn.hint", getDisplayName(), new TranslatableComponent("levelzombies.dawn.hint." + kind().id() + "." + hint++ % HINTS)), net.minecraft.Util.NIL_UUID);
        playSound(ModSounds.DAWN_CANDLE, 0.8F, 0.9F + random.nextFloat() * 0.2F);
    }

    // ---- 교주가 시키는 일 ----

    /** 고해소 안으로 걸어 들어간다. */
    void enter(Vec3 inside) {
        shelter = inside;
        entering = 0;
        noPhysics = true;
        held = null;
        getNavigation().stop();
    }

    /** 집결. null이면 흩어진다. */
    void march(@Nullable Vec3 place) {
        if (!marching && doing() != Act.IDLE) start(Act.IDLE);
        marching = place != null;
        march = place;
        held = null;
    }

    /** 지쳐서 한동안 아무도 돕지 못한다. */
    void tire(int ticks) {
        nextWork = Math.max(nextWork, tickCount + ticks);
        restUntil = Math.max(restUntil, tickCount + ticks);
    }

    /** 누구에게 무슨 힘을 보내는지 보여 준다. number는 0 치유, 1 보호막, 2 빨라지기, 3 효과 지우기 */
    private void share(int number, List<? extends LivingEntity> friends) {
        if (!friends.isEmpty()) priest.send(new Vision(Vision.Kind.BUFF, priest.getId(), getId(), position(), number, friends.stream().map(friend -> new Vec3(friend.getId(), 0, 0)).toList()));
    }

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
        if (shelter != null) {
            setDeltaMovement(Vec3.ZERO);
            Vec3 at = position().add(shelter.subtract(position()).scale(0.25));
            setPos(at.x, at.y, at.z);
            if (++entering > ENTER_TICKS) discard();
            return;
        }
        if (priest.phase() == DawnPriest.Phase.VIGIL || priest.phase() == DawnPriest.Phase.OFFER) return;
        if (doing() == Act.PUSHED && pushedWay != null && tickCount - actStart < 12 && priest.shelter(this, pushedWay, pushedBy)) return;
        int age = tickCount - actStart;
        if (doing() == Act.ACT && age > ACT_TICKS || doing() == Act.PUSHED && age > PUSHED_TICKS) start(Act.IDLE);
        if (doing() == Act.EMBRACE) embrace(age);
        else if (tickCount >= nextWork && doing() != Act.PUSHED && !marching && !priest.praying() && !isWardPraying()) work();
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
                List<LivingEntity> healed = new ArrayList<>(hurt);
                if (near) healed.add(priest);
                share(0, healed);
            }
            case CHOIR -> {
                nextWork = tickCount + 180;
                act();
                playSound(ModSounds.DAWN_CHOIR, 1.2F, 1);
                List<LivingEntity> guarded = new ArrayList<>(friends());
                friends().forEach(follower -> follower.shield(6));
                if (distanceTo(priest) < AROUND + 2) {
                    priest.setAbsorptionAmount(Math.min(24, priest.getAbsorptionAmount() + 8));
                    guarded.add(priest);
                }
                guarded.remove(this);
                share(1, guarded);
            }
            case BELL -> {
                nextWork = tickCount + 140;
                act();
                playSound(ModSounds.DAWN_HANDBELL, 1.2F, 1);
                List<Follower> quick = friends();
                quick.forEach(follower -> follower.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1)));
                quick.remove(this);
                share(2, quick);
            }
            case CONFESSOR -> {
                for (LivingEntity foe : priest.foesAt(position(), 6)) {
                    MobEffectInstance good = foe.getActiveEffects().stream().filter(effect -> effect.getEffect().isBeneficial()).findFirst().orElse(null);
                    if (good == null) continue;
                    act();
                    foe.removeEffect(good.getEffect());
                    share(3, List.of(foe));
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
        if (doing() == Act.PUSHED || !isAlive() || marching || shelter != null || priest != null && !priest.canPushFlock()) return;
        held = null;
        start(Act.PUSHED);
        restUntil = tickCount + PUSHED_TICKS + GIVE_WAY;
        getNavigation().stop();
        Vec3 way = position().subtract(by.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? by.getLookAngle().multiply(1, 0, 1) : way;
        way = way.normalize().scale(PUSH);
        pushedWay = way;
        pushedBy = by;
        if (priest != null && priest.shelter(this, way, by)) return;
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
        if (!level.isClientSide) {
            if (priest != null && priest.phase() == DawnPriest.Phase.VIGIL) talk(player);
            else push(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ---- 베이면 ----

    /** 교주가 거두기 전에는 사라지지 않는다. 구한 수와 어긋나지 않게 한다. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.isBypassInvul() && (marching || shelter != null || priest != null && priest.phase() == DawnPriest.Phase.OFFER)) return false;
        return super.hurt(source, amount);
    }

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
            if (doing() == Act.PUSHED || shelter != null) return;
            if (priest.phase() == DawnPriest.Phase.VIGIL) {
                stroll();
                return;
            }
            if (march != null) {
                getMoveControl().setWantedPosition(march.x, march.y, march.z, MARCH);
                if (target != null) getLookControl().setLookAt(target, 30, 30);
                return;
            }
            if (priest.phase() == DawnPriest.Phase.OPENING && priest.phaseAge() < LOOK_UP) {
                getNavigation().stop();
                if (doing() == Act.PRAY) Follower.this.start(Act.IDLE);
                getLookControl().setLookAt(priest, 30, 60);
                return;
            }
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
            // 밀려난 자리에서 잠시 어쩔 줄 모른다. 그사이에 한 번 더 밀 수 있다.
            if (tickCount < restUntil && priest.phase() != DawnPriest.Phase.OFFER) {
                getNavigation().stop();
                return;
            }
            Vec3 post = priest.postOf(kind());
            double off = post.subtract(position()).horizontalDistance();
            if (off > (kind() == Kind.KNIGHT ? 0.7 : 1.5)) {
                if (tickCount % 5 == 0) getNavigation().moveTo(post.x, post.y, post.z, kind() == Kind.KNIGHT || priest.phase() == DawnPriest.Phase.OPENING || priest.phase() == DawnPriest.Phase.OFFER ? 1.3 : 0.9);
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
