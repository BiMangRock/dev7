package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.mob.Chloris.Action;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 시든 클로리스만 쓰는 스킬. 큰 스킬은 겹치지 않고, 하나가 끝나면 조금 쉰다. */
final class WitheredSkills {
    private static final List<Action> ALL = List.of(Action.DRAIN, Action.CIRCLE, Action.CHARGE, Action.CAGE, Action.GLOOM, Action.GUST, Action.BURN, Action.DANCE);
    private static final List<Action> ALOFT = List.of(Action.CIRCLE, Action.GLOOM);
    private static final List<Action> BELOW = List.of(Action.CHARGE, Action.BURN);
    /** 큰 스킬 사이에 쉬는 틱 */
    private static final int REST = 50;
    /** 이보다 많이 남았으면 뿌리 감옥과 검은 하늘 꽃을, 적으면 포자 돌풍과 불타는 돌진과 환각 무도회를 쓴다. */
    private static final float HALF = 0.5F;

    private static final double CIRCLE_AWAY = 5;
    private static final double CIRCLE_HIGH = 3;
    private static final double CIRCLE_SPEED = 0.6;
    private static final double CIRCLE_GAP = 1.7;
    private static final double CHARGE_GAP = 2;

    private static final double RUSH_PAST = 4;
    private static final double RUSH_SPEED = 0.9;
    /** 이 안에 상대에게 닿게 빨라진다. */
    private static final int RUSH_TICKS = 10;
    private static final double RUSH_WIDTH = 0.8;
    static final float RUSH_DAMAGE = 7;
    private static final double RUSH_RANGE = 16;
    private static final double FIRE_GAP = 1.4;

    private static final int CAGE_TICKS = 40;
    private static final double SKY_REACH = 16;

    private static final int LINKS = 7;
    private static final int LINKS_LEAST = 3;
    private static final double LINK_RANGE = 24;
    /** 줄 하나가 0.5초마다 옮기는 생명력. 나무는 두 배다. */
    private static final float LINK_HEAL = 0.75F;
    private static final float HEAL_MOST = 60;
    private static final int SPIT_EVERY = 14;

    private static final double GUST_BAND = 1.1;

    private final HardChloris chloris;
    private final Map<Action, Integer> readyAt = new EnumMap<>(Action.class);
    private int restUntil;
    private boolean busy;

    /** 도는 가운데와 처음 각도 */
    private Vec3 middle = Vec3.ZERO;
    private double angle;
    private Vec3 lastThorn = Vec3.ZERO;
    private int thorns;

    private Vec3 rushEnd = Vec3.ZERO;
    private double rushSpeed;
    private boolean rushing;
    private final Set<LivingEntity> touched = new HashSet<>();
    /** 환각 무도회에서 몇 번째로 달려드는가 */
    int turn;

    private List<ChlorisSeed> links = List.of();
    private float healed;
    /** 포자 돌풍에서 간질, 불씨, 환각의 가운데 방향 (도) */
    private float gustYaw;

    WitheredSkills(HardChloris chloris) {
        this.chloris = chloris;
    }

    private static int cooldown(Action action) {
        return switch (action) {
            case CIRCLE -> 440;
            case CHARGE -> 400;
            case CAGE -> 280;
            case GLOOM -> 600;
            case DRAIN -> 500;
            case GUST -> 360;
            case BURN -> 320;
            default -> 80;
        };
    }

    /** 막 시들었을 때는 하나씩 차례로 보여 준다. */
    void begin() {
        restUntil = now() + 40;
        readyAt.put(Action.CHARGE, now() + 160);
        readyAt.put(Action.GLOOM, now() + 260);
        readyAt.put(Action.DRAIN, now() + 200);
    }

    void ready() {
        readyAt.clear();
        restUntil = 0;
    }

    private int now() {
        return chloris.tickCount;
    }

    /** 큰 스킬이 끝난 때부터 쉬는 시간을 센다. */
    void tick() {
        boolean now = ALL.contains(chloris.action());
        if (busy && !now) restUntil = now() + chloris.rage.pace(REST);
        busy = now;
    }

    // ---- 고르기 ----

    boolean choose(LivingEntity target) {
        if (now() < restUntil || Drowsiness.isAsleep(target)) return false;
        List<Action> choices = new ArrayList<>();
        for (Action action : ALL) if (now() >= readyAt.getOrDefault(action, 0) && isFit(action, target)) choices.add(action);
        if (choices.isEmpty()) return false;
        // 환각이 있는 동안에는 함께 추는 것이 먼저다.
        Action chosen = choices.contains(Action.DANCE) ? Action.DANCE : choices.get(chloris.getRandom().nextInt(choices.size()));
        spend(chosen);
        chloris.use(chosen, target);
        return true;
    }

    private void spend(Action action) {
        readyAt.put(action, now() + chloris.duration(action) + chloris.rage.pace(cooldown(action)));
    }

    /** 광폭화한 동안 날면서 쓰는 스킬과 내려오며 쓰는 스킬. 남은 체력을 가리지 않는다. */
    boolean chooseRaging(LivingEntity target, boolean aloft) {
        List<Action> choices = (aloft ? ALOFT : BELOW).stream().filter(action -> now() >= readyAt.getOrDefault(action, 0) && isFit(action, target)).toList();
        if (choices.isEmpty()) return false;
        Action chosen = choices.get(chloris.getRandom().nextInt(choices.size()));
        spend(chosen);
        // 연속 돌진은 겨누면서 스스로 내려온다.
        if (aloft || chosen == Action.CHARGE) chloris.use(chosen, target);
        else chloris.rage.plunge(chosen, target);
        return true;
    }

    private boolean isFit(Action action, LivingEntity target) {
        double distance = chloris.distanceTo(target);
        boolean raging = chloris.isRaging(), strong = raging || chloris.getHealth() > chloris.getMaxHealth() * HALF, weak = raging || !strong, mirages = !chloris.mirages().isEmpty();
        if (action == Action.DANCE) return weak && mirages && canRushAt(target, distance);
        // 환각은 큰 스킬을 따라 할 수 없어서, 있는 동안에는 쓰지 않는다. 드레스를 두른 채로는 달리거나 돌지 않는다.
        if (mirages || chloris.isGowned() && action != Action.CAGE && action != Action.GLOOM) return false;
        if (action == Action.DRAIN) return chloris.getHealth() < chloris.getMaxHealth() * 0.9F && linkable().size() >= LINKS_LEAST;
        if (!chloris.hasLineOfSight(target)) return false;
        return switch (action) {
            case CIRCLE -> distance < 12;
            case CHARGE -> canRushAt(target, distance);
            case CAGE -> strong && distance < 14 && target.isOnGround();
            case GLOOM -> strong && distance < SKY_REACH && chloris.level.canSeeSky(target.blockPosition().above());
            case GUST -> weak && distance < 5.5;
            case BURN -> weak && canRushAt(target, distance);
            default -> false;
        };
    }

    /** 묶였거나 재채기하는 사람에게는 돌진을 시작하지 않는다. */
    private boolean canRushAt(LivingEntity target, double distance) {
        return distance > 2.5 && distance < RUSH_RANGE && !CrowdControl.isStunned(target) && Sneezing.left(target) == 0 && !Sneezing.isBusy(target)
                && chloris.level.getEntitiesOfClass(ChlorisSeed.class, target.getBoundingBox().inflate(4), seed -> seed.held() == target).isEmpty()
                && chloris.level.getEntitiesOfClass(ChlorisBriar.class, target.getBoundingBox().inflate(2), cage -> cage.held() == target).isEmpty();
    }

    /** 스킬을 막 시작했을 때 정해 두는 것 */
    void prepare(Action action, LivingEntity target) {
        thorns = 0;
        lastThorn = Vec3.ZERO;
        rushing = false;
        switch (action) {
            case CIRCLE -> {
                middle = target.position();
                Vec3 gap = chloris.position().subtract(middle);
                angle = Math.atan2(gap.z, gap.x);
                ChlorisCue.FLIGHT.show(chloris);
            }
            case CHARGE -> ChlorisCue.RUSH.show(chloris);
            case DRAIN -> {
                healed = 0;
                links = linkable();
                links.forEach(seed -> seed.setLinked(true));
                ChlorisCue.LEECH.show(chloris);
                Vec3 ground = chloris.distanceTo(target) < LINK_RANGE ? chloris.groundBelow(target.position()) : null;
                if (ground != null) ChlorisBriar.cage(chloris, ground, CAGE_TICKS / 2);
            }
            case DANCE -> {
                List<HardChloris> dancers = new ArrayList<>(chloris.mirages());
                dancers.add(chloris);
                Collections.shuffle(dancers, chloris.getRandom());
                for (int i = 0; i < dancers.size(); i++) dancers.get(i).withered.turn = i;
                Vec3 sum = dancers.stream().map(Entity::position).reduce(Vec3.ZERO, Vec3::add);
                ChlorisCue.HALL.showAt(chloris, sum.scale(1.0 / dancers.size()));
            }
            case GUST -> {
                gustYaw = chloris.yBodyRot;
                List<Vec3> ways = new ArrayList<>();
                for (int i = 2; i >= 0; i--) ways.add(chloris.position().add(Vec3.directionFromRotation(0, gustYaw + 120 * i).scale(ChlorisCue.GUST_RANGE)));
                ChlorisCue.GUST.showFrom(chloris, ways);
            }
            default -> {
            }
        }
    }

    // ---- 하기 ----

    void act(Action action, int age) {
        switch (action) {
            case CIRCLE -> circle(age);
            case CHARGE -> {
                int leg = age / ChlorisCue.CHARGE_LEG, time = age % ChlorisCue.CHARGE_LEG;
                if (leg < chloris.temper().charges) charge(age == 1 ? 0 : time, leg);
                else chloris.start(Action.STAGGER);
            }
            case CAGE -> {
                if (age == ChlorisCue.SLAM_AT) stomp();
            }
            case GLOOM -> {
                if (age == ChlorisCue.GLOOM_AT && chloris.getTarget() != null) {
                    Vec3 ground = chloris.groundBelow(chloris.getTarget().position());
                    if (ground != null) ChlorisBriar.openSky(chloris, ground);
                }
            }
            case DRAIN -> drain(age);
            case GUST -> gust(age);
            case BURN -> burn(age);
            case DANCE -> dance(age);
            default -> {
            }
        }
    }

    /** 상대가 있던 자리를 낮게 한 바퀴 돌며 가시를 떨어뜨린다. */
    private void circle(int age) {
        if (age == ChlorisCue.CIRCLE_TO) close();
        if (age < ChlorisCue.CIRCLE_FROM || age >= ChlorisCue.CIRCLE_TO) return;
        if (age == ChlorisCue.CIRCLE_FROM) ChlorisCue.SCATTER.show(chloris);
        double now = angle + Math.PI * 2.1 * (age - ChlorisCue.CIRCLE_FROM) / (ChlorisCue.CIRCLE_TO - ChlorisCue.CIRCLE_FROM);
        Vec3 goal = middle.add(Math.cos(now) * CIRCLE_AWAY, CIRCLE_HIGH + (chloris.horizontalCollision ? 4 : 0), Math.sin(now) * CIRCLE_AWAY);
        Vec3 gap = goal.subtract(chloris.position()).scale(0.5);
        chloris.setDeltaMovement(gap.length() > CIRCLE_SPEED ? gap.normalize().scale(CIRCLE_SPEED) : gap);
        if (age % 12 == 0) chloris.playSound(ModSounds.CHLORIS_FLAP, 1.2F, 0.8F);
        if (chloris.position().subtract(middle).horizontalDistance() > CIRCLE_AWAY - 1.5) leaveThorn(CIRCLE_GAP);
    }

    /** 울타리가 닫히는 순간을 알린다. */
    private void close() {
        Vec3 ground = chloris.groundBelow(middle.add(0, 1, 0));
        List<Vec3> thorns = ChlorisBriar.of(chloris, ChlorisBriar.Form.PATCH).stream().map(Entity::position).toList();
        if (ground != null && !thorns.isEmpty()) ChlorisCue.RINGED.showAt(chloris, ground, thorns);
    }

    /** 지난번 가시에서 그만큼 떨어졌으면 발밑에 하나 더 남긴다. 하나 걸러 하나가 크게 자란다. */
    void leaveThorn(double gap) {
        Vec3 ground = chloris.groundBelow(chloris.position());
        if (ground == null || ground.subtract(lastThorn).horizontalDistance() < gap) return;
        lastThorn = ground;
        ChlorisBriar.prickle(chloris, ground, thorns++ % 2 == 0);
    }

    private void charge(int time, int leg) {
        if (time == 0) aim(0.8F + 0.1F * leg);
        else if (time < ChlorisCue.CHARGE_AIM) wait(rushEnd);
        else if (rush(RUSH_DAMAGE)) leaveThorn(CHARGE_GAP);
    }

    /** 달려들 줄을 정하고 바닥에 보여 준다. 벽이 있으면 그 앞까지만 간다. */
    private void aim(float pitch) {
        LivingEntity target = chloris.getTarget();
        Vec3 from = chloris.position(), gap = (target == null ? Vec3.directionFromRotation(0, chloris.getYRot()) : target.position().subtract(from)).multiply(1, 0, 1);
        double length = Mth.clamp(gap.length() + RUSH_PAST, chloris.temper().rushLeast, chloris.temper().rushMost);
        Vec3 way = gap.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, chloris.getYRot()) : gap.normalize();
        HitResult wall = chloris.level.clip(new ClipContext(from.add(0, 1.3, 0), from.add(way.scale(length + 0.6)).add(0, 1.3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, chloris));
        if (wall.getType() != HitResult.Type.MISS) length = Math.max(0.5, wall.getLocation().subtract(from).horizontalDistance() - 0.6);
        rushEnd = from.add(way.scale(length));
        rushSpeed = Math.max(RUSH_SPEED, length / RUSH_TICKS);
        rushing = false;
        touched.clear();
        wait(rushEnd);
        List<Vec3> path = new ArrayList<>();
        for (double at = 0; at <= length; at += 1) {
            Vec3 ground = chloris.groundBelow(from.add(way.scale(at)).add(0, 1, 0));
            if (ground != null) path.add(ground);
        }
        if (path.size() > 1) ChlorisCue.LINE.showFrom(chloris, path);
        chloris.playSound(ModSounds.CHLORIS_THROW, 1.4F, pitch);
    }

    private void wait(Vec3 toward) {
        face(toward.subtract(chloris.position()));
        chloris.setDeltaMovement(0, hover(), 0);
    }

    private void face(Vec3 way) {
        chloris.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        chloris.yBodyRot = chloris.yHeadRot = chloris.getYRot();
    }

    /** 땅에서 조금 뜬 높이로 맞추는 세로 속도 */
    private double hover() {
        Vec3 ground = chloris.groundBelow(chloris.position());
        return ground == null ? -0.2 : Mth.clamp(ground.y + 0.35 - chloris.getY(), -0.5, 0.5);
    }

    /** 정해 둔 곳까지 곧게 달린다. 아직 달리고 있으면 true */
    private boolean rush(float damage) {
        Vec3 left = rushEnd.subtract(chloris.position()).multiply(1, 0, 1);
        if (left.length() < 0.5) {
            chloris.setDeltaMovement(0, hover(), 0);
            return false;
        }
        if (!rushing) {
            rushing = true;
            chloris.playSound(ModSounds.CHLORIS_DASH, 1.8F, 0.9F);
        }
        Vec3 way = left.normalize(), step = way.scale(Math.min(rushSpeed, left.length()));
        face(way);
        chloris.setDeltaMovement(step.x, chloris.horizontalCollision ? 0.6 : hover(), step.z);
        chloris.ruin(chloris.position(), RUSH_WIDTH);
        for (LivingEntity victim : chloris.level.getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(RUSH_WIDTH, 0.4, RUSH_WIDTH), chloris::isFoe)) {
            if (touched.add(victim)) chloris.trample(victim, damage, way);
        }
        return true;
    }

    // ---- 뿌리 감옥 ----

    private void stomp() {
        chloris.playSound(ModSounds.CHLORIS_STOMP, 1.6F, 1);
        LivingEntity target = chloris.getTarget();
        Vec3 ground = target == null ? null : chloris.groundBelow(target.position());
        if (ground != null) ChlorisBriar.cage(chloris, ground, CAGE_TICKS);
    }

    // ---- 뿌리 착취 ----

    /** 이을 수 있는 식물. 다 자란 것과 가까운 것부터 고른다. */
    private List<ChlorisSeed> linkable() {
        return chloris.seeds().stream().filter(seed -> seed.distanceToSqr(chloris) < LINK_RANGE * LINK_RANGE)
                .sorted(Comparator.<ChlorisSeed>comparingInt(seed -> -seed.stage().ordinal()).thenComparingDouble(chloris::distanceToSqr)).limit(LINKS).toList();
    }

    private void drain(int age) {
        links = links.stream().filter(LivingEntity::isAlive).toList();
        if (links.isEmpty()) {
            chloris.start(Action.STAGGER);
            return;
        }
        if (age < ChlorisCue.LEECH_AT) return;
        if (age % 10 == 0) {
            float drawn = 0;
            for (ChlorisSeed seed : links) drawn += seed.plant() == ChlorisSeed.Plant.TREE ? 2 * LINK_HEAL : LINK_HEAL;
            drawn = Math.min(drawn, HEAL_MOST - healed);
            healed += drawn;
            chloris.heal(drawn);
            if (age % 20 == 0) chloris.playSound(ModSounds.SUNFLOWER_HEAL, 1, 0.6F);
            if (healed >= HEAL_MOST) chloris.start(Action.NONE);
        }
        LivingEntity target = chloris.getTarget();
        if (age % SPIT_EVERY == 0 && target != null && chloris.hasLineOfSight(target) && links.stream().anyMatch(seed -> seed.plant() == ChlorisSeed.Plant.POISON)) {
            ChlorisFlower.spit(chloris, target);
        }
    }

    // ---- 포자 돌풍 ----

    /** 돌면서 세 가지 가루를 사방으로 밀어낸다. 닿은 쪽의 가루에만 걸린다. */
    private void gust(int age) {
        int blown = age - ChlorisCue.GUST_AT;
        if (blown < 0 || blown > ChlorisCue.GUST_TICKS) return;
        if (blown == 0) touched.clear();
        if (blown % 12 == 0) chloris.playSound(ModSounds.CHLORIS_SPIN, 1.4F, 0.8F);
        double reach = ChlorisCue.gustReach(blown / 20.0);
        for (LivingEntity victim : chloris.level.getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(ChlorisCue.GUST_RANGE, 1, ChlorisCue.GUST_RANGE), chloris::isFoe)) {
            Vec3 gap = victim.position().subtract(chloris.position());
            if (Math.abs(gap.horizontalDistance() - reach) > GUST_BAND || touched.contains(victim) || !chloris.hasLineOfSight(victim)) continue;
            touched.add(victim);
            switch (thirdAt(gap)) {
                case 0 -> Sneezing.gain(victim);
                case 2 -> chloris.split(victim);
                default -> {
                    if (victim.isOnFire()) victim.hurt(DamageSource.explosion(chloris), RUSH_DAMAGE);
                }
            }
        }
        // 불씨 쪽에는 가루가 남아서, 뒤이은 불타는 돌진에 터진다.
        if (blown != ChlorisCue.GUST_TICKS) return;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 place = chloris.groundBelow(chloris.position().add(Vec3.directionFromRotation(0, gustYaw + 120 + 28 * side).scale(5)).add(0, 1, 0));
            if (place != null) PollenCloud.release(chloris.level, place, Powder.EMBER, chloris);
        }
    }

    /** 0은 간질, 1은 불씨, 2는 환각 */
    private int thirdAt(Vec3 gap) {
        float yaw = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)) - gustYaw;
        return Mth.positiveModulo(Math.round(yaw / 120), 3);
    }

    // ---- 불타는 돌진 ----

    private void burn(int age) {
        if (age == 1) aim(0.7F);
        if (age < ChlorisCue.BURN_AT) {
            face(rushEnd.subtract(chloris.position()));
            if (age == 2) ChlorisCue.SCRATCH.show(chloris);
            if (age % 6 == 2) chloris.playSound(net.minecraft.sounds.SoundEvents.FLINTANDSTEEL_USE, 1.6F, 0.6F);
        } else if (rush(RUSH_DAMAGE)) {
            Vec3 ground = chloris.groundBelow(chloris.position());
            if (ground == null || ground.subtract(lastThorn).horizontalDistance() < FIRE_GAP) return;
            lastThorn = ground;
            ChlorisBriar.burn(chloris, ground);
        } else {
            chloris.start(Action.NONE);
        }
    }

    // ---- 환각 무도회 ----

    /** 셋이 차례로 달려든다. */
    private void dance(int age) {
        int time = age - 1 - turn * ChlorisCue.DANCE_GAP;
        if (time < 0) chloris.setDeltaMovement(0, hover(), 0);
        else if (time == 0) aim(1.1F);
        else if (time < ChlorisCue.CHARGE_AIM) wait(rushEnd);
        else rush(RUSH_DAMAGE);
        // 셋이 함께 채찍을 휘두르며 끝난다.
        if (age == Action.DANCE.ticks - 1 && !(chloris instanceof ChlorisMirage)) chloris.start(Action.WHIP);
        if (age % 3 == 0) ((ServerLevel) chloris.level).sendParticles(ParticleTypes.WITCH, chloris.getX(), chloris.getY(0.5), chloris.getZ(), 2, 0.5, 0.8, 0.5, 0);
    }
}
