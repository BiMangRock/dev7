package levelzombies.child;

import net.minecraft.world.damagesource.DamageTypes;
import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.child.ChildCue.Look;
import levelzombies.myth.Foes;
import levelzombies.relic.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 꽃을 먹고 자라는 아기 클로리스. 자란 정도와 배운 것은 주인의 {@link ChildData}에 있고, 세계에는 저장하지 않는다. */
public final class Child extends Friend {
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MEALS = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT);
    /** 동작의 번호와, 같은 동작을 거듭해도 바뀌는 차례 */
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(Child.class, EntityDataSerializers.INT);
    private static final int HIDING = 1, WAITING = 2, BLAZING = 4, GHOST = 8;
    private static final int ACT_STEP = 256;

    /** 체력이 이보다 적으면 주인 뒤로 숨고, 이만큼 나으면 다시 나온다. */
    private static final float SCARED = 0.2F;
    private static final float CALM = 0.5F;
    private static final int LEAVE_AT = 82;
    private static final int GONE_AT = 110;
    private static final double SHOT_RANGE = 11;
    private static final int BLAZE_TICKS = 400;
    private static final int BLAZE_REST = 1800;
    private static final int GHOST_TICKS = 300;

    private record Task(int tick, Runnable work) {
    }

    /** 주인에게서 읽지 않고 스스로 지니는 정보. 떠난 친구만 갖는다. */
    @Nullable
    private ChildData own;
    private final List<Task> plan = new ArrayList<>();
    private final Map<Act, Integer> ready = new EnumMap<>(Act.class);
    /** 불꽃 새싹에게 맞은 적에 쌓인 불씨 */
    final Map<LivingEntity, Integer> embers = new WeakHashMap<>();
    private int busyUntil;
    private int restUntil;
    @Nullable
    private Vec3 aim;
    private int scoreLeft;
    private int foughtAt = -1000;
    private int blazeReady;
    private int blazeUntil;
    private boolean guardedNow;
    /** 이 틱까지 주인이나 아이가 맞는 공격 하나를 대신 막는다. */
    int blockUntil;
    /** 이 틱까지 큰 나무 그늘 안의 편이 덜 다친다. */
    int shadeUntil;
    @Nullable
    Vec3 shade;
    /** 이 틱까지 때린 적이 불탄다. */
    int coalUntil;
    /** 주인이 마지막으로 때린 적과 그 틱. 아이가 때린 것도 따로 적는다. */
    int ownerHit = -1, ownerHitAt = -100, childHit = -1, childHitAt = -100;

    // ---- 화면 쪽에서만 쓴다 ----

    public int actAt = -1000;
    public int hidAt;

    public Child(EntityType<? extends Child> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 2).add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LOOK, 0);
        entityData.define(MEALS, 0);
        entityData.define(ACT, 0);
        entityData.define(MOOD, 0);
    }

    // ---- 모습 ----

    public Look look() {
        return Look.of(entityData.get(LOOK));
    }

    Look look(Act act) {
        ChildData data = data();
        return data == null ? look() : new Look(data.form(), data.age(), data.fire, data.age() == Age.ADULT ? data.rank() : 0, Math.min(3, data.level(act)), data.path(act), act);
    }

    public int meals() {
        return entityData.get(MEALS);
    }

    public Act act() {
        return Act.of(entityData.get(ACT) % ACT_STEP);
    }

    private boolean is(int mood) {
        return (entityData.get(MOOD) & mood) != 0;
    }

    private void set(int mood, boolean on) {
        entityData.set(MOOD, on ? entityData.get(MOOD) | mood : entityData.get(MOOD) & ~mood);
    }

    public boolean isHiding() {
        return is(HIDING);
    }

    public boolean isWaiting() {
        return is(WAITING);
    }

    public boolean isBlazing() {
        return is(BLAZING);
    }

    public boolean isGhost() {
        return is(GHOST);
    }

    /** 떠 있을 때의 높이. 0이면 걷는다. */
    public boolean flies() {
        return look().age() == Age.ADULT;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return look().age().size;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LOOK.equals(key)) refreshDimensions();
        if (ACT.equals(key)) actAt = tickCount;
        if (MOOD.equals(key) && !isHiding()) hidAt = tickCount;
    }

    @Override
    protected Component getTypeName() {
        Look look = look();
        if (!look.age().isAtLeast(Age.CHILD)) return look.age() == Age.BABY ? Component.translatable("levelzombies.child.age.baby") : Component.translatable(look.fire() ? "item.levelzombies.sprout_fire" : "item.levelzombies.sprout_flower");
        return look.age() == Age.ADULT ? look.form().title() : Component.translatable("levelzombies.child.young", look.age().title(), look.form().title());
    }

    // ---- 주인의 기록과 잇기 ----

    @Nullable
    ChildData data() {
        if (own != null) return own;
        Player owner = owner();
        ChildData data = owner == null || level().isClientSide ? null : Children.data(owner);
        return data != null && data.hasChild() ? data : null;
    }

    /** 기록대로 모습과 힘을 맞춘다. */
    void refresh(boolean fresh) {
        ChildData data = data();
        if (data == null) return;
        Look now = look(Act.NONE);
        boolean wasFlying = flies() && !fresh;
        entityData.set(LOOK, now.code());
        entityData.set(MEALS, Math.min(9, data.meals));
        set(WAITING, data.waiting != null);
        refreshDimensions();
        if (flies() != wasFlying || fresh) {
            moveControl = flies() ? new FlyingMoveControl(this, 20, true) : new MoveControl(this);
            navigation = flies() ? new FlyingPathNavigation(this, level()) : new GroundPathNavigation(this, level());
            setNoGravity(flies());
        }
        float before = getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(data.maxHealth());
        getAttribute(Attributes.ARMOR).setBaseValue(now.age().ordinal() * 1.5 + (now.form() == Form.TREE ? 6 : 0));
        if (fresh) {
            setHealth(data.health > 0 ? Math.min(data.health, getMaxHealth()) : getMaxHealth());
            setCustomName(data.name.isEmpty() ? null : Component.literal(data.name));
        } else if (getMaxHealth() > before) heal(getMaxHealth() - before);
        else if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    /** 떠난 아이를 15초 동안 곁에 세운다. */
    static void callGhost(Child child, Player owner, Form form) {
        Child ghost = ChildItems.CHILD.get().create(child.level());
        if (ghost == null) return;
        ghost.own = new ChildData().begin(false);
        ghost.own.kills = Age.ADULT.kills;
        ghost.own.form = form;
        ghost.own.points[form.ordinal()] = ChildData.RANKS[2];
        ghost.own.slots.addAll(List.of(Act.ATTACK, Act.SKILLED, Act.EXPERT, Act.MASTER));
        ghost.setOwner(owner);
        ghost.set(GHOST, true);
        Vec3 side = Vec3.directionFromRotation(0, child.yBodyRot + 90).scale(1.6);
        ghost.moveTo(child.getX() + side.x, child.getY(), child.getZ() + side.z, child.yBodyRot, 0);
        ghost.refresh(true);
        child.level().addFreshEntity(ghost);
        ghost.after(GHOST_TICKS / 20.0, () -> {
            ChildCue.FAREWELL.show(ghost);
            ghost.discard();
        });
        ghost.busyUntil = 30;
    }

    // ---- 때를 맞춰 할 일 ----

    void after(double seconds, Runnable work) {
        plan.add(new Task(tickCount + (int) Math.round(seconds * 20), work));
    }

    private void runPlan() {
        for (Task task : List.copyOf(plan)) {
            if (task.tick > tickCount) continue;
            plan.remove(task);
            if (isAlive()) task.work.run();
        }
    }

    boolean isBusy() {
        return tickCount < busyUntil;
    }

    /** 동작 하나를 시작한다. 그동안은 다른 일을 하지 않는다. */
    void play(Act act, @Nullable Vec3 toward) {
        Form form = look().form();
        entityData.set(ACT, act.ordinal() + ACT_STEP * (entityData.get(ACT) / ACT_STEP % 1000 + 1));
        busyUntil = tickCount + (int) (act.length(form) * 20);
        restUntil = busyUntil + 10;
        aim = toward;
        scoreLeft = 1;
        getNavigation().stop();
    }

    /** 하던 일을 그만두고 새 일을 받을 수 있게 한다. */
    void interrupt() {
        plan.clear();
        busyUntil = restUntil = 0;
    }

    /** 화난 여신은 적을 쓰러뜨려야 솜씨가 는다. */
    void killed() {
        if (own == null) Children.addPoints(this, 1);
    }

    boolean isFighting() {
        return getTarget() != null || tickCount - foughtAt < 100;
    }

    /** 모든 기술을 바로 쓸 수 있게 한다. */
    void rested() {
        ready.clear();
        blazeReady = 0;
    }

    boolean isReady(Act act) {
        return tickCount >= ready.getOrDefault(act, 0);
    }

    void rest(Act act, double seconds) {
        ready.put(act, tickCount + (int) (seconds * 20));
    }

    void aimAt(Vec3 place) {
        aim = place;
    }

    /** 솜씨 점수 1점. 기술 한 번에 정해진 만큼만 오른다. */
    void score() {
        if (scoreLeft <= 0 || own != null) return;
        scoreLeft--;
        Children.addPoints(this, 1);
    }

    void allowScore(int count) {
        scoreLeft = count;
    }

    // ---- 싸움 ----

    /** 삐뚤어진 아이는 주인이 가리킨 적을 못 본 척한다. 다른 적이 없으면 마지못해 싸운다. */
    @Override
    public boolean isPrey(LivingEntity entity) {
        if (isHiding() || isWaiting() || !super.isPrey(entity)) return false;
        Player owner = owner();
        if (look().form() != Form.WITHER || !look().age().isAtLeast(Age.CHILD) || owner == null || entity != owner.getLastHurtMob()) return true;
        return Foes.around(owner, position(), 12).size() <= 1;
    }

    List<LivingEntity> foes(Vec3 center, double range) {
        Player owner = owner();
        if (owner == null) return List.of();
        List<LivingEntity> foes = Foes.around(owner, center, range);
        foes.removeIf(foe -> !super.isPrey(foe));
        return foes;
    }

    boolean hit(LivingEntity victim, double damage) {
        if (!victim.isAlive() || !strike(victim, (float) damage)) return false;
        foughtAt = tickCount;
        childHit = victim.getId();
        childHitAt = tickCount;
        Player owner = owner();
        if (owner != null && own == null) Secrets.checkTogether(owner, this, victim, ownerHit, ownerHitAt);
        ChildData data = data();
        if (data != null && data.fire) Fights.kindle(this, victim);
        return true;
    }

    /** 불씨가 터지는 피해. 불씨를 다시 쌓지는 않는다. */
    void strikeFlare(LivingEntity victim, double damage) {
        strike(victim, (float) damage);
    }

    /** 가까이 붙어 싸우는 모습인가. 어린이까지는 멀리서 날리기만 한다. */
    private boolean isBrawler() {
        Look look = look();
        return look.age().isAtLeast(Age.TEEN) && look.form() != Form.YELLOW && look.form() != Form.RAINBOW;
    }

    @Override
    protected void fight(LivingEntity target) {
        foughtAt = tickCount;
        Player owner = owner();
        ChildData data = data();
        if (owner == null || data == null || isBusy()) return;
        double far = distanceTo(target);
        boolean brawler = isBrawler();
        double reach = brawler ? 3.2 + target.getBbWidth() / 2 : SHOT_RANGE;
        // 어릴 때는 주인 곁을 떠나지 않는다.
        if (!look().age().isAtLeast(Age.TEEN)) {
            if (tickCount % 10 == 0) {
                if (distanceToSqr(owner) > 9) getNavigation().moveTo(owner, 1.2);
                else getNavigation().stop();
            }
        } else if (far > (brawler ? reach - 0.6 : 7) || !hasLineOfSight(target)) {
            if (tickCount % 5 == 0) getNavigation().moveTo(target, 1.3);
        } else getNavigation().stop();
        getLookControl().setLookAt(target, 30, 30);
        if (tickCount < restUntil || !hasLineOfSight(target)) return;
        Act act = Fights.choose(this, data, target, far, far <= reach);
        if (act != null) Fights.begin(this, act, target);
        if (data.fire && data.age() == Age.ADULT && data.rank() >= 3 && tickCount >= blazeReady) blaze();
    }

    /** 불꽃 개화: 20초 동안 머리와 날개가 타오르고 모든 기술이 커진다. */
    private void blaze() {
        blazeUntil = tickCount + BLAZE_TICKS;
        blazeReady = tickCount + BLAZE_REST;
        set(BLAZING, true);
        ChildCue.FLAME_BLOOM.show(this);
        say(ModSounds.CHLORIS_RISE, 1.5F);
    }

    double strength() {
        ChildData data = data();
        return data == null ? 1 : data.power() * (isBlazing() ? 1.3 : 1);
    }

    @Override
    protected void support(Player owner) {
        ChildData data = data();
        if (data == null || isBusy() || tickCount < restUntil || tickCount % 5 != 0) return;
        Fights.care(this, data, owner);
    }

    // ---- 매 틱 ----

    @Override
    protected void customServerAiStep() {
        Player owner = owner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || data() == null) {
            leave();
            return;
        }
        if (tickCount % 20 == 0) refresh(false);
        runPlan();
        if (isRemoved() || !isAlive()) return;
        if (is(BLAZING) && tickCount > blazeUntil) set(BLAZING, false);
        mend();
        watchDanger(owner);
        if (isBusy()) {
            getNavigation().stop();
            if (aim != null) face(aim);
            return;
        }
        if (isHiding()) {
            hideBehind(owner);
            return;
        }
        if (isWaiting()) {
            getNavigation().stop();
            setTarget(null);
            getLookControl().setLookAt(owner, 10, 20);
        } else super.customServerAiStep();
        // 싸우다 높이 떠오른 채로 멈춰 있지 않게 천천히 내려온다.
        if (flies() && getNavigation().isDone() && level().noCollision(this, getBoundingBox().move(0, -0.4, 0))) setDeltaMovement(getDeltaMovement().add(0, -0.02, 0));
    }

    private void face(Vec3 place) {
        Vec3 gap = place.subtract(position());
        if (gap.horizontalDistanceSqr() < 0.05) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), 30));
        yBodyRot = yHeadRot = getYRot();
    }

    /** 싸우지 않으면 천천히 낫고, 배부르면 더 빨리 낫는다. */
    private void mend() {
        ChildData data = data();
        if (getHealth() >= getMaxHealth() || tickCount - foughtAt < 100 && !isHiding()) return;
        boolean fed = level().getGameTime() - data.fedAt < 6000;
        if (tickCount % (fed ? 20 : 60) == 0) heal(Math.max(1, getMaxHealth() * 0.025F));
    }

    private void watchDanger(Player owner) {
        float left = getHealth() / getMaxHealth();
        if (!isHiding() && left <= SCARED && own == null) {
            set(HIDING, true);
            setTarget(null);
            plan.clear();
            busyUntil = 0;
            guardedNow = false;
            data().feared = true;
            say(ModSounds.CHLORIS_HURT, 1.7F);
        } else if (isHiding() && left >= CALM) {
            set(HIDING, false);
            // 숨어 있는 동안 주인이 대신 싸워 주었으면 지켜 준 것이다.
            if (guardedNow) Secrets.guarded(owner, this);
        }
    }

    /** 숨어 있는 동안 주인이 적과 싸웠다. */
    void noticeGuard() {
        if (isHiding()) guardedNow = true;
    }

    /** 적과 주인을 잇는 선의 뒤쪽에 웅크린다. 아이를 노리던 적은 주인을 본다. */
    private void hideBehind(Player owner) {
        LivingEntity near = foes(position(), 14).stream().findFirst().orElse(null);
        if (tickCount % 10 == 0) {
            for (LivingEntity foe : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16), mob -> mob.getTarget() == this)) {
                if (!owner.getAbilities().invulnerable) ((Mob) foe).setTarget(owner);
            }
        }
        Vec3 way = near == null ? Vec3.directionFromRotation(0, owner.getYRot() + 180) : owner.position().subtract(near.position()).multiply(1, 0, 1).normalize();
        Vec3 place = owner.position().add(way.scale(1.3));
        if (distanceToSqr(owner) > 26 * 26) Children.bringBack(owner, this);
        else if (position().subtract(place).horizontalDistanceSqr() > 0.8) {
            if (tickCount % 5 == 0) getNavigation().moveTo(place.x, place.y, place.z, 1.6);
        } else getNavigation().stop();
        getLookControl().setLookAt(owner, 30, 30);
    }

    /** 주인이 없으면 모습만 감춘다. 기록은 주인에게 있어서 곧 다시 나타난다. */
    @Override
    protected void leave() {
        discard();
    }

    // ---- 다치고 떠나기 ----

    /** 적에게 맞을 때만 다친다. 불, 낙사, 다른 플레이어, 주인의 실수로는 다치지 않는다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        if (Harm.isVoid(source)) {
            if (owner() != null) Children.bringBack(owner(), this);
            return false;
        }
        Player owner = owner();
        if (own != null || owner == null || !(source.getEntity() instanceof LivingEntity enemy) || enemy instanceof Player || !isEnemy(owner, enemy)) return false;
        if (tickCount < blockUntil && amount > 0) {
            block(enemy);
            return false;
        }
        foughtAt = tickCount;
        boolean hurt = super.hurt(source, amount);
        if (hurt && data() != null) data().health = getHealth();
        return hurt;
    }

    private static boolean isEnemy(Player owner, LivingEntity entity) {
        return Foes.isFoe(owner, entity) || entity instanceof Mob mob && mob.getTarget() instanceof Child;
    }

    /** 방패가 공격 하나를 대신 받고 사라진다. */
    void block(LivingEntity enemy) {
        blockUntil = 0;
        ChildCue.BLOCKED.show(this, enemy.position());
        say(ModSounds.CHLORIS_GUARD, 1.4F);
        if (look().form() == Form.TREE || look().form() == Form.RAINBOW) {
            allowScore(1);
            score();
        }
        enemy.knockback(0.8, getX() - enemy.getX(), getZ() - enemy.getZ());
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) && !(source.getEntity() instanceof LivingEntity) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    /** 용서의 꽃을 지니고 있으면 딱 한 번 다시 일어난다. */
    @Override
    public void die(DamageSource source) {
        Player owner = owner();
        ChildData data = data();
        if (level().isClientSide || owner == null || data == null || own != null) {
            super.die(source);
            return;
        }
        if (data.mercy) {
            data.mercy = false;
            setHealth(getMaxHealth());
            data.health = getHealth();
            invulnerableTime = 60;
            set(HIDING, false);
            for (LivingEntity foe : foes(position(), 5)) foe.knockback(1.6, getX() - foe.getX(), getZ() - foe.getZ());
            play(Act.CHEER, owner.position());
            ChildCue.MERCY.show(this, owner.position());
            say(ModSounds.CHLORIS_BLOOM, 1.2F);
            tell(owner, Component.translatable("levelzombies.child.mercy_used", getDisplayName()));
            data.write(owner);
            return;
        }
        Component name = getDisplayName();
        plan.clear();
        set(HIDING, false);
        yBodyRot = yHeadRot = (float) Math.toDegrees(Math.atan2(getX() - owner.getX(), owner.getZ() - getZ()));
        ChildCue.LEAVING.show(this, owner.position());
        // 기록은 바로 끝낸다. 꽃은 다 흩어진 뒤에 놓고, 그 전에 꺼지면 주인이 다시 왔을 때 준다.
        Children.farewell(owner, this);
        super.die(source);
        say(ModSounds.CHLORIS_DEATH, 1.6F);
        tell(owner, Component.translatable("levelzombies.child.gone", name));
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) return;
        if (deathTime == LEAVE_AT && owner() != null) Children.dropFlower(owner(), position());
        if (deathTime >= GONE_AT) remove(RemovalReason.KILLED);
    }

    static void tell(Player owner, Component text) {
        if (owner instanceof ServerPlayer player && player.connection != null) player.displayClientMessage(text, false);
    }

    void say(SoundEvent sound, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, getSoundSource(), 0.7F, pitch);
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public float getVoicePitch() {
        return 1.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
    }

    @Override
    protected void doPush(Entity entity) {
        if (!isOwnedBy(entity)) super.doPush(entity);
    }

    // ---- 손대기 ----

    /** 먹이나 주문서를 들고 있으면 주고, 웅크린 채면 창을 연다. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean opens = player.isSecondaryUseActive();
        if (!isOwnedBy(player) || isGhost() || !isAlive() || hand != InteractionHand.MAIN_HAND || !opens && !Care.takes(held)) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (opens) Children.openSheet(player);
        else Care.give(player, this, held);
        return InteractionResult.CONSUME;
    }
}
