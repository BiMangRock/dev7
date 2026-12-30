package levelzombies.grove;

import net.minecraft.world.damagesource.DamageTypes;
import levelzombies.Harm;
import levelzombies.growth.TickEndQueue;
import levelzombies.myth.Foes;
import levelzombies.relic.Friend;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 숲의 신수. 체력이 다할 때까지 주인 곁에 있고, 이동하면서 저마다의 기술을 쓴다. 떠나고 돌아오는 일은 {@link Herd}가 맡는다. */
public final class Beast extends Friend {
    /** 지금 하는 동작 */
    public enum Act {
        NONE(0), TAUNT(32), SHOOT(24), HOP(14), BIG_HOP(19), LEAP(15), GLIDE(50), VOLLEY(84), GUARD(32), LEAVE(8), ARRIVE(10);

        public final int ticks;

        Act(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    /** 동작의 번호. 같은 동작을 이어서 해도 달라지게 몇 번째인지를 함께 적는다. */
    private static final EntityDataAccessor<Integer> DOING = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    /** 바라보는 상대의 번호. 없으면 -1 */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    private static final int KINDS = 16;

    /** 주인에게서 이만큼 떨어진 적까지 쫓는다. */
    private static final double GUARD_RANGE = 12;
    public static final int DEATH_TICKS = 32;
    private static final int REGEN_TICKS = 40;
    private static final int CALM_TICKS = 100;

    // 사슴
    static final double TAUNT_RANGE = 8;
    private static final int TAUNT_AT = 23;
    private static final int TAUNT_REST = 130;
    static final int TAUNTED_TICKS = 120;
    // 나비
    private static final int STARS = 9;
    private static final int STAR_EVERY = 12;
    private static final int STAR_FLIGHT = 9;
    private static final int STAR_REST = 80;
    // 토끼
    static final float BIG_HEAL = 6;
    private static final float SMALL_HEAL = 0.5F;
    private static final int BIG_REST = 160;
    private static final int BIG_LANDS = 15;
    // 잉어
    private static final int POND_TICKS = 160;
    private static final int POND_REST = 100;
    // 거북
    static final int DOME_TICKS = 160;
    private static final int DOME_REST = 100;
    private static final double DOME_RANGE = 6;
    // 여우
    private static final int LEAP_REST = 60;
    static final int CHARM_TICKS = 100;
    // 부엉이
    private static final int GLIDE_REST = 100;
    // 공작
    private static final int BEAM_FROM = 16;
    private static final int BEAM_EVERY = 8;
    private static final int BEAMS = 8;
    private static final int VOLLEY_REST = 60;

    /** 동작을 시작한 틱. 화면 쪽에서도 쓴다. */
    private int actStart = -1000;
    /** 기술을 다시 쓸 수 있는 틱 */
    private int ready = 20;
    /** 연못이나 보호막이 끝나는 틱 */
    private int until;
    private int count;
    private int side = 1;
    private LivingEntity aimed;
    private final List<LivingEntity> path = new ArrayList<>();
    /** 무리에서 몇 번째인가. 서로 겹치지 않게 선다. */
    int slot;

    public Beast(EntityType<? extends Beast> type, Level level) {
        super(type, level);
        setMaxUpStep(1.1F);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
        entityData.define(STAGE, 1);
        entityData.define(DOING, 0);
        entityData.define(LOOK, -1);
    }

    void begin(Player owner, BeastKind kind, int stage) {
        setOwner(owner);
        entityData.set(KIND, kind.ordinal());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed);
        refreshDimensions();
        setStage(stage);
        setHealth(getMaxHealth());
    }

    /** 단계가 오르면 늘어난 만큼 체력도 찬다. */
    void setStage(int stage) {
        float before = getMaxHealth();
        entityData.set(STAGE, stage);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind().health * BeastKind.health(stage));
        heal(Math.max(0, getMaxHealth() - before));
    }

    public BeastKind kind() {
        return BeastKind.values()[entityData.get(KIND)];
    }

    public int stage() {
        return entityData.get(STAGE);
    }

    float might() {
        return (float) BeastKind.might(stage());
    }

    // ---- 동작 ----

    public Act doing() {
        Act act = Act.values()[entityData.get(DOING) % KINDS];
        return tickCount - actStart > act.ticks ? Act.NONE : act;
    }

    /** 몇 번째 동작인가. 동작이 바뀐 것을 알아보는 데 쓴다. */
    public int turn() {
        return doing() == Act.NONE ? 0 : entityData.get(DOING);
    }

    public int actStart() {
        return actStart;
    }

    private int actAge() {
        return tickCount - actStart;
    }

    void act(Act act) {
        actStart = tickCount;
        entityData.set(DOING, (entityData.get(DOING) / KINDS + 1) % 1000 * KINDS + act.ordinal());
    }

    /** 바라보는 상대. 없으면 null */
    public Entity watched() {
        int id = entityData.get(LOOK);
        return id < 0 ? null : level().getEntity(id);
    }

    private void watch(Entity target) {
        entityData.set(LOOK, target == null ? -1 : target.getId());
        if (target != null) getLookControl().setLookAt(target, 30, 40);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
        if (DOING.equals(key) && level().isClientSide) actStart = tickCount;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        BeastKind kind = kind();
        return EntityDimensions.scalable(kind.width, kind.height);
    }

    @Override
    public Component getName() {
        return hasCustomName() ? super.getName() : kind().title();
    }

    // ---- 따라다니기 ----

    @Override
    protected double guardRange() {
        return GUARD_RANGE;
    }

    /** 멀어지면 {@link Herd}가 데려온다. */
    @Override
    protected void comeBack(Player player) {
        follow(player, distanceToSqr(player));
    }

    @Override
    protected void leave() {
        discard();
    }

    @Override
    protected void follow(Player player, double far) {
        if (isBusy()) return;
        entityData.set(LOOK, far > 64 || kind() == BeastKind.RABBIT || kind() == BeastKind.KOI ? player.getId() : -1);
        if (kind() == BeastKind.RABBIT || kind() == BeastKind.KOI) tend(player);
        else stay(player, 180 + (slot + 1) / 2 * 48 * (slot % 2 == 0 ? 1 : -1), 3);
    }

    private boolean isBusy() {
        Act act = doing();
        return act == Act.LEAVE || act == Act.ARRIVE;
    }

    /** 주인이 보는 쪽에서 angle만큼 돈 자리에 선다. */
    private void stay(Player player, double angle, double distance) {
        Vec3 place = player.position().add(Vec3.directionFromRotation(0, (float) (player.getYRot() + angle)).scale(distance));
        double gap = position().subtract(place).horizontalDistanceSqr();
        if (gap < 1.5) getNavigation().stop();
        else if (tickCount % 6 == 0) getNavigation().moveTo(place.x, place.y, place.z, gap > 36 ? 1.5 : gap > 9 ? 1.15 : 0.8);
    }

    private void go(Vec3 place, double speed) {
        Player owner = owner();
        // 주인에게서 너무 멀어지지 않는다.
        Vec3 gap = place.subtract(owner.position());
        if (gap.horizontalDistance() > 9) place = owner.position().add(gap.scale(9 / gap.horizontalDistance()));
        getNavigation().moveTo(place.x, place.y, place.z, speed);
    }

    private static Vec3 flat(Vec3 way) {
        Vec3 level = way.multiply(1, 0, 1);
        return level.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : level.normalize();
    }

    // ---- 싸우기 ----

    @Override
    protected void support(Player owner) {
        if (tickCount % REGEN_TICKS == 0 && getTarget() == null && tickCount - getLastHurtByMobTimestamp() > CALM_TICKS && getHealth() < getMaxHealth()) heal(1);
        if (kind() == BeastKind.KOI) pond(owner);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (isBusy()) return;
        Player owner = owner();
        if (owner == null) return;
        switch (kind()) {
            case DEER -> deer(owner, target);
            case BUTTERFLY -> butterfly(owner, target);
            case RABBIT, KOI -> {
                entityData.set(LOOK, owner.getId());
                tend(owner);
            }
            case TURTLE -> turtle(owner, target);
            case FOX -> fox(owner, target);
            case OWL -> owl(owner, target);
            case PEACOCK -> peacock(owner, target);
        }
    }

    /** 주인 둘레의, 이 신수가 볼 수 있는 적. 가까운 순서 */
    private List<LivingEntity> foes(Player owner, double range) {
        List<LivingEntity> found = Foes.around(owner, position().add(0, 1, 0), range);
        found.removeIf(foe -> !isPrey(foe) || !hasLineOfSight(foe));
        return found;
    }

    /** 이 신수의 피해로 때린다. */
    boolean hit(LivingEntity victim) {
        return strike(victim, kind().damage * might());
    }

    /** 앞발을 들어 약 올리고, 둘레의 적을 끌어온 다음 이리저리 뛰어다닌다. */
    private void deer(Player owner, LivingEntity target) {
        watch(target);
        if (doing() == Act.TAUNT) {
            getNavigation().stop();
            if (actAge() == TAUNT_AT) stomp(owner);
            return;
        }
        if (tickCount >= ready && distanceToSqr(target) < TAUNT_RANGE * TAUNT_RANGE) {
            act(Act.TAUNT);
            ready = tickCount + TAUNT_REST;
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.4F);
            GroveCue.TAUNT.show(this, null, 0);
            return;
        }
        if (tickCount % 13 != 0 && !getNavigation().isDone()) return;
        side = -side;
        Vec3 way = flat(target.position().subtract(owner.position()));
        go(owner.position().add(way.scale(4.5 + random.nextDouble() * 2)).add(new Vec3(-way.z, 0, way.x).scale(side * (2.5 + random.nextDouble() * 2.5))), 1.05);
    }

    private void stomp(Player owner) {
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.7F);
        playSound(SoundEvents.BELL_BLOCK, 1, 1.8F);
        int left = 8;
        for (LivingEntity foe : Foes.around(owner, position().add(0, 1, 0), TAUNT_RANGE)) {
            if (left-- <= 0) return;
            if (!isPrey(foe) || !(foe instanceof Mob mob) || Foes.isBoss(foe)) continue;
            Spells.taunt(mob, this, TAUNTED_TICKS);
            Vec3 gap = position().subtract(foe.position()).multiply(1, 0, 1);
            if (gap.length() > 2) push(foe, gap.normalize().scale(Math.min(1.1, gap.length() * 0.16)).add(0, 0.3, 0));
        }
    }

    static void push(LivingEntity foe, Vec3 speed) {
        foe.setDeltaMovement(speed);
        foe.hasImpulse = true;
        foe.hurtMarked = true;
    }

    /** 적 위를 빙빙 돌며 별 씨앗을 하나씩 떨어뜨린다. */
    private void butterfly(Player owner, LivingEntity target) {
        watch(aimed != null && aimed.isAlive() ? aimed : target);
        if (tickCount % 4 == 0) {
            double angle = tickCount * 0.09;
            go(target.position().add(Math.sin(angle) * 2.6, 0, Math.cos(angle) * 2.6), 1);
        }
        if (tickCount < ready || distanceToSqr(target) > 64) return;
        List<LivingEntity> foes = foes(owner, 8);
        if (foes.isEmpty()) return;
        LivingEntity victim = aimed = foes.get(count % Math.min(3, foes.size()));
        if (count % 2 == 0) act(Act.SHOOT);
        ready = tickCount + (++count % STARS == 0 ? STAR_REST : STAR_EVERY);
        playSound(SoundEvents.AMETHYST_BLOCK_HIT, 0.8F, 1.6F);
        GroveCue.STAR.show(this, victim, STAR_FLIGHT / 20.0);
        TickEndQueue.add(STAR_FLIGHT, () -> {
            if (!isRemoved() && victim.isAlive() && isPrey(victim) && hit(victim)) victim.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 1.5F);
        });
    }

    /** 토끼는 주인의 양옆을 뛰어다니고, 잉어는 둘레를 헤엄친다. */
    private void tend(Player owner) {
        getLookControl().setLookAt(owner, 30, 30);
        if (kind() == BeastKind.KOI) {
            double angle = tickCount * 0.085 + slot * 2;
            Vec3 place = owner.position().add(Math.sin(angle) * 2.1, 0, Math.cos(angle) * 2.1);
            boolean calm = tickCount >= until && getTarget() == null;
            if (!calm && tickCount % 3 == 0) getNavigation().moveTo(place.x, place.y, place.z, 1.1);
            else if (calm) stay(owner, 180 + slot * 40, 2.6);
            return;
        }
        Act act = doing();
        if (act == Act.BIG_HOP) {
            if (actAge() == BIG_LANDS) land(owner, true);
            return;
        }
        if (act == Act.HOP) {
            if (actAge() == Act.HOP.ticks - 2) land(owner, false);
            return;
        }
        float missing = owner.getMaxHealth() - owner.getHealth();
        if (!onGround()) return;
        if (tickCount >= ready && missing >= BIG_HEAL / 2) {
            ready = tickCount + BIG_REST;
            hop(owner.position().add(Vec3.directionFromRotation(0, owner.getYRot() + 60).scale(1.3)), 0.62, 14);
            act(Act.BIG_HOP);
            playSound(SoundEvents.RABBIT_JUMP, 1.4F, 0.8F);
            return;
        }
        Vec3 beside = owner.position().add(Vec3.directionFromRotation(0, owner.getYRot() + side * 75).scale(1.7));
        double gap = position().subtract(beside).horizontalDistance();
        if (missing < 1 && gap < 3 && distanceToSqr(owner) < 9 || tickCount % 3 != 0) return;
        side = -side;
        getNavigation().stop();
        hop(beside, gap > 6 ? 0.52 : 0.42, 11);
        act(Act.HOP);
        playSound(SoundEvents.RABBIT_JUMP, 0.8F, 1.1F);
    }

    /** ticks 동안 날아서 그 자리에 닿게 뛴다. */
    private void hop(Vec3 place, double up, int ticks) {
        Vec3 gap = place.subtract(position()).multiply(1, 0, 1);
        double speed = Math.min(1.1, gap.length() / ((1 - Math.pow(0.91, ticks)) / 0.09));
        setYRot((float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
        yBodyRot = getYRot();
        push(this, gap.lengthSqr() < 0.01 ? new Vec3(0, up, 0) : gap.normalize().scale(speed).add(0, up, 0));
    }

    private void land(Player owner, boolean big) {
        GroveCue.LANDED.showAt(this, position(), big ? 1 : 0);
        if (distanceToSqr(owner) > 25) return;
        playSound(SoundEvents.MOSS_PLACE, 1, 1.3F);
        heal(owner, (big ? BIG_HEAL : SMALL_HEAL) * might(), big);
    }

    private void heal(Player owner, float amount, boolean loud) {
        float before = owner.getHealth();
        owner.heal(amount);
        if (owner.getHealth() <= before) return;
        if (loud) level().playSound(null, owner, SoundEvents.AMETHYST_BLOCK_CHIME, owner.getSoundSource(), 1.5F, 1.2F);
        GroveCue.HEALED.show(owner, null, owner.getHealth() - before);
    }

    /** 다친 주인의 발밑에 연못을 만들고 1초마다 낫게 한다. */
    private void pond(Player owner) {
        if (tickCount < until) {
            if ((until - tickCount) % 20 == 0 && distanceToSqr(owner) < 36) heal(owner, might(), false);
            return;
        }
        if (tickCount < ready || owner.getHealth() > owner.getMaxHealth() - 1 || distanceToSqr(owner) > 25) return;
        until = tickCount + POND_TICKS;
        ready = until + POND_REST;
        playSound(SoundEvents.PLAYER_SPLASH, 0.7F, 1.4F);
        GroveCue.POND.show(owner, this, POND_TICKS / 20.0);
    }

    /** 주인 앞에서 걸으며 보호막을 함께 옮긴다. */
    private void turtle(Player owner, LivingEntity target) {
        watch(target);
        Vec3 place = owner.position().add(flat(target.position().subtract(owner.position())).scale(1.9));
        double gap = position().subtract(place).horizontalDistance();
        if (gap < 0.8) getNavigation().stop();
        else if (tickCount % 5 == 0) getNavigation().moveTo(place.x, place.y, place.z, gap > 4 ? 1.7 : 1.1);
        if (tickCount < ready || distanceToSqr(owner) > DOME_RANGE * DOME_RANGE) return;
        act(Act.GUARD);
        until = tickCount + DOME_TICKS;
        ready = until + DOME_REST;
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.7F);
        playSound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        GroveCue.DOME.show(owner, this, DOME_TICKS / 20.0);
    }

    boolean isGuarding(Player owner) {
        return kind() == BeastKind.TURTLE && isAlive() && tickCount < until && distanceToSqr(owner) < DOME_RANGE * DOME_RANGE;
    }

    /** 주인이 맞을 것을 대신 맞고, 가까이서 때린 적은 튕겨 낸다. */
    void guard(Player owner, DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        Vec3 from = direct == null ? position().add(0, 1, 0) : direct.position().add(0, direct.getBbHeight() / 2, 0), middle = owner.position().add(0, 1.2, 0);
        Vec3 way = from.subtract(middle);
        GroveCue.DEFLECT.showFrom(this, middle.add((way.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : way.normalize()).scale(2.2)), from, 0);
        playSound(SoundEvents.SHIELD_BLOCK, 1.2F, 1.3F);
        if (direct instanceof LivingEntity attacker && attacker == source.getEntity() && !Foes.isBoss(attacker)) push(attacker, flat(way).scale(0.95).add(0, 0.42, 0));
        if (source.getEntity() instanceof LivingEntity attacker && isPrey(attacker)) watch(attacker);
        invulnerableTime = 0;
        super.hurt(damageSources().generic(), amount);
        if (!isAlive()) GroveCue.DOME_END.show(owner, this, 0);
    }

    /** 적을 훌쩍 뛰어넘고, 뛰어넘은 적을 홀린다. */
    private void fox(Player owner, LivingEntity target) {
        if (doing() == Act.LEAP) {
            watch(aimed);
            if (actAge() == 7 && aimed != null && aimed.isAlive()) {
                if (Foes.isBoss(aimed) || !(aimed instanceof Mob mob) || !Spells.charm(mob, this, CHARM_TICKS)) hit(aimed);
                else playSound(SoundEvents.FOX_AMBIENT, 1.4F, 1.3F);
            }
            return;
        }
        LivingEntity victim = foes(owner, 8).stream().filter(foe -> !Spells.has(foe, Spell.CHARM)).findFirst().orElse(target);
        watch(victim);
        double gap = victim.position().subtract(position()).horizontalDistance();
        if (tickCount >= ready && gap < 5.5 && onGround()) {
            aimed = victim;
            getNavigation().stop();
            hop(victim.position().add(flat(victim.position().subtract(position())).scale(2.6)), 0.66, 15);
            act(Act.LEAP);
            ready = tickCount + LEAP_REST;
            playSound(SoundEvents.GOAT_LONG_JUMP, 1, 1.5F);
            return;
        }
        if (tickCount % 11 != 0 && !getNavigation().isDone()) return;
        side = -side;
        Vec3 way = flat(position().subtract(victim.position()));
        go(victim.position().add(way.scale(3.6)).add(new Vec3(-way.z, 0, way.x).scale(side * 2.4)), 1.05);
    }

    /** 적 머리 위를 날아 지나가며 씨앗을 떨어뜨린다. */
    private void owl(Player owner, LivingEntity target) {
        if (doing() == Act.GLIDE) {
            path.removeIf(foe -> !foe.isAlive());
            if (path.isEmpty()) {
                entityData.set(DOING, entityData.get(DOING) / KINDS * KINDS);
                return;
            }
            LivingEntity next = path.get(0);
            watch(next);
            Vec3 gap = next.position().subtract(position()).multiply(1, 0, 1);
            if (gap.length() < 1.3) {
                path.remove(0);
                sow(next);
                return;
            }
            Vec3 way = gap.normalize().scale(0.4);
            setDeltaMovement(way.x, getDeltaMovement().y, way.z);
            hasImpulse = true;
            setYRot(Mth.rotLerp(0.4F, getYRot(), (float) Math.toDegrees(Math.atan2(-way.x, way.z))));
            return;
        }
        watch(target);
        if (tickCount >= ready && distanceToSqr(target) < 100) {
            path.clear();
            foes(owner, 9).stream().filter(foe -> !Spells.has(foe, Spell.FLOAT)).limit(3).forEach(path::add);
            if (path.isEmpty()) return;
            getNavigation().stop();
            act(Act.GLIDE);
            ready = tickCount + Act.GLIDE.ticks + GLIDE_REST;
            playSound(SoundEvents.PARROT_FLY, 2, 0.6F);
            return;
        }
        if (tickCount % 10 != 0) return;
        Vec3 way = flat(position().subtract(target.position()));
        go(target.position().add(way.yRot(0.5F * side).scale(5)), 0.9);
    }

    private void sow(LivingEntity foe) {
        playSound(SoundEvents.AZALEA_LEAVES_BREAK, 1.2F, 1.4F);
        if (Foes.isBoss(foe) || !(foe instanceof Mob mob) || !Spells.lift(mob, this)) hit(foe);
    }

    /** 꼬리를 펴고 춤추듯 걸으며 눈마다 빛줄기를 쏜다. */
    private void peacock(Player owner, LivingEntity target) {
        double sway = 25 * Math.sin(tickCount * 0.05);
        Vec3 way = flat(target.position().subtract(owner.position()));
        if (tickCount % 8 == 0) go(owner.position().add(way.yRot((float) Math.toRadians(sway)).scale(2.6)), 0.75);
        if (doing() != Act.VOLLEY) {
            watch(target);
            if (tickCount < ready || distanceToSqr(target) > 144 || !hasLineOfSight(target)) return;
            act(Act.VOLLEY);
            count = 0;
            path.clear();
            foes(owner, 12).stream().limit(2).forEach(path::add);
            path.forEach(foe -> GroveCue.EYED.show(foe, this, Act.VOLLEY.ticks / 20.0));
            ready = tickCount + Act.VOLLEY.ticks + VOLLEY_REST;
            playSound(SoundEvents.AZALEA_LEAVES_PLACE, 2, 0.7F);
            return;
        }
        path.removeIf(foe -> !foe.isAlive() || !isPrey(foe));
        LivingEntity victim = path.isEmpty() ? target : path.get(count / 3 % path.size());
        watch(victim);
        if (count >= BEAMS || actAge() < BEAM_FROM + count * BEAM_EVERY) return;
        count++;
        if (!hasLineOfSight(victim)) return;
        GroveCue.BEAM.show(this, victim, count);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 1.7F);
        hit(victim);
    }

    // ---- 다치고 쓰러지기 ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.CRAMMING)) return false;
        if (isBusy() && !Harm.isAbsolute(source)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide || !dead) return;
        GroveCue.FALL.show(this, null, kind().ordinal());
        if (owner() instanceof ServerPlayer owner) Herd.fell(owner, this);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide) remove(RemovalReason.KILLED);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind()) {
            case DEER -> SoundEvents.GOAT_HURT;
            case BUTTERFLY -> SoundEvents.AMETHYST_BLOCK_HIT;
            case RABBIT -> SoundEvents.RABBIT_HURT;
            case KOI -> SoundEvents.TROPICAL_FISH_HURT;
            case TURTLE -> SoundEvents.TURTLE_HURT;
            case FOX -> SoundEvents.FOX_HURT;
            case OWL, PEACOCK -> SoundEvents.PARROT_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind().isWilt() ? SoundEvents.AZALEA_LEAVES_BREAK : SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
