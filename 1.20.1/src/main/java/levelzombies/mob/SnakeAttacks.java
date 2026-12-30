package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.ability.Sides;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 뱀의 공격 규칙. 서버에서만 움직인다. 때리는 순간은 화면의 동작과 같은 틱에 맞춘다. */
final class SnakeAttacks {
    /** 단계마다 제자리 물기가 닿는 틱, 끝나는 틱, 닿는 거리 */
    private static final int[] BITE_HIT = {9, 12, 15, 15};
    private static final int[] BITE_END = {24, 34, 40, 40};
    private static final double[] BITE_REACH = {1.1, 1.9, 2.7, 3.5};
    private static final int[] CHASE_HIT = {13, 14, 15, 15};
    private static final int[] CHASE_END = {28, 27, 33, 33};

    private static final int POUNCE_LAND = 25;
    private static final double POUNCE_HEIGHT = 1.75;

    private static final int COIL_CHASE = 36;
    private static final double COIL_GRAB = 1.6;
    private static final float COIL_BREAK = 8;
    private static final String FREE_UNTIL = "LevelZombiesSnakeFree";
    private static final int FREE_TICKS = 160;

    private static final int[] CASTS = {10, 29, 48};
    private static final double FANG_GAP = 1.56;
    private static final double FANG_RADIUS = 0.75;
    static final double ORBIT = 4.5;

    private static final double SWEEP_REACH = 9;
    /** 발이 이보다 높으면 꼬리를 뛰어넘은 것이다. */
    private static final double SWEEP_HEIGHT = 0.7;

    private static final int ROCK_BITE = 15;
    private static final int ROCK_MARK = 28;
    private static final int[] ROCK_COUNT = {1, 2, 3, 5};
    /** 갈라진 바위가 떨어지는 자리. 앞으로, 옆으로 */
    private static final double[][] ROCK_SPOTS = {{0, 0}, {3.25, 0}, {0.25, -3.1}, {3.5, -3.05}, {0.45, 5.9}};

    private static final int DIG_LEAST = 26;
    private static final double DIG_SPEED = 0.5;
    private static final double DEEP = 1.94;
    private static final double BURST_RADIUS = 1.9;

    /** 상대가 이만큼 숨어 있으면 벽을 들이받는다. */
    private static final int RAM_UNSEEN = 40;
    private static final int RAM_REST = 60;
    /** 달려들기 시작하는 틱 */
    static final int RAM_RUSH = 23;
    /** 벽을 만난 데서부터 부수는 깊이, 가운데에서 옆으로 부수는 너비, 높이 */
    private static final double RAM_DEEP = 2.5;
    private static final double RAM_SIDE = 1.3;
    private static final int RAM_HIGH = 3;
    private static final double RAM_REACH = 5;
    /** 이보다 단단한 블록(흑요석 등)은 부수지 못한다. */
    private static final float RAM_HARDEST = 5;

    private static final int[] DRIP_TICKS = {32, 20, 14, 10};
    private static final double DRIP_RADIUS = 1.1;
    private static final double DRIP_HEIGHT = 10;
    /** 상대가 이만큼 오래 숨어 있으면 종유석도 멈춘다. */
    private static final int DRIP_UNSEEN = 60;
    private static final int DRIP_STUN = 20;
    /** 한 번 기절하면 4초 동안은 종유석에 맞아도 기절하지 않는다. */
    private static final int DRIP_IMMUNE = 80;

    private enum Kind {FANG, ROCK, STALACTITE}

    /** 예고한 자리에 at 틱에 떨어지는 공격 */
    private record Blow(Kind kind, long at, Vec3 place, double radius, float damage) {
    }

    private final SmallSnake snake;
    private final List<Blow> blows = new ArrayList<>();
    private final Set<LivingEntity> struck = new HashSet<>();
    private int rest = 10;
    private int pounceRest;
    private int coilRest = 40;
    private int sprayRest = 20;
    private int sweepRest;
    private int throwRest = 40;
    private int digRest = 100;
    private int ramRest;
    private int dripRest = 40;
    private int drips;
    private int unseen;
    private float coilHurt;
    private Vec3 leapFrom = Vec3.ZERO;
    private Vec3 leapTo = Vec3.ZERO;
    /** 땅속으로 지나온 자리 가운데 마지막으로 몸이 나올 수 있던 땅 */
    private Vec3 safe = Vec3.ZERO;
    private List<Vec3> spots = List.of();
    /** 들이받아 부술 블록 */
    private List<BlockPos> wall = List.of();
    /** 상대가 가고 있는 빠르기. 앞질러 노릴 때 쓴다. */
    @Nullable
    private LivingEntity followed;
    private Vec3 lastSeen = Vec3.ZERO;
    private Vec3 pace = Vec3.ZERO;

    SnakeAttacks(SmallSnake snake) {
        this.snake = snake;
    }

    // ---- 상대 ----

    /** 넓은 공격이 다치게 하는 상대. 몬스터는 지금 싸우고 있는 그 상대만 다친다. */
    private boolean canStrike(LivingEntity entity) {
        if (entity == snake || !entity.isAlive() || SmallSnake.isKin(entity)) return false;
        return entity == snake.getTarget() || Sides.isFoe(entity);
    }

    private List<LivingEntity> victims(AABB area) {
        return snake.level().getEntitiesOfClass(LivingEntity.class, area, this::canStrike);
    }

    private boolean strike(LivingEntity victim, float damage, int venom) {
        if (!victim.hurt(snake.damageSources().mobAttack(snake), damage)) return false;
        if (venom > 0) VenomEffect.bite(victim, venom);
        return true;
    }

    /** 몸과 몸 사이의 거리 */
    double gap(LivingEntity target) {
        return snake.position().subtract(target.position()).horizontalDistance() - (snake.getBbWidth() + target.getBbWidth()) / 2;
    }

    private Vec3 predict(LivingEntity target, int ticks, double most) {
        Vec3 lead = pace.scale(ticks);
        return target.position().add(lead.length() > most ? lead.normalize().scale(most) : lead);
    }

    private void watch(@Nullable LivingEntity target) {
        if (target == null) {
            followed = null;
            return;
        }
        Vec3 step = target.position().subtract(lastSeen).multiply(1, 0, 1);
        // 순간이동한 것은 빠르기로 치지 않는다.
        pace = target != followed || step.length() > 1.2 ? Vec3.ZERO : pace.scale(0.7).add(step.scale(0.3));
        followed = target;
        lastSeen = target.position();
    }

    /** 그 자리의 땅. 위아래로 조금까지 찾고, 없으면 null */
    @Nullable
    private Vec3 ground(double x, double z, double y) {
        for (double up : new double[]{2.6, 1.1}) {
            Vec3 from = new Vec3(x, y + up, z);
            HitResult hit = snake.level().clip(new ClipContext(from, from.add(0, -up - 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, snake));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getLocation().y < from.y - 0.05) return hit.getLocation();
        }
        return null;
    }

    /** 두 자리 사이를 막는 블록이 없는가 */
    private boolean isClear(Vec3 from, Vec3 to) {
        return snake.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, snake)).getType() == HitResult.Type.MISS;
    }

    /** 뱉거나 던진 것이 떨어질 자리. 벽에 가려진 자리면 그 벽 앞에 떨어진다. */
    private Vec3 landing(Vec3 spot, double y) {
        Vec3 floor = ground(spot.x, spot.z, y);
        Vec3 place = floor == null ? spot : floor;
        Vec3 eye = snake.getEyePosition(), aim = place.add(0, 1, 0);
        HitResult wall = snake.level().clip(new ClipContext(eye, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, snake));
        if (wall.getType() == HitResult.Type.MISS) return place;
        Vec3 front = wall.getLocation().subtract(aim.subtract(eye).normalize().scale(0.4));
        floor = ground(front.x, front.z, front.y - 1);
        return floor == null ? front : floor;
    }

    // ---- 고르기 ----

    /** 가만히 있을 때 다음 동작을 고른다. */
    void choose(LivingEntity target) {
        if (rest > 0 || snake.move() != SnakeMove.NONE || CrowdControl.isStunned(snake)) return;
        double distance = snake.distanceTo(target);
        double gap = gap(target);
        boolean seen = snake.getSensing().hasLineOfSight(target);
        boolean level = Math.abs(target.getY() - snake.getY()) < 2.5;
        SnakeStage stage = snake.stage();
        switch (stage) {
            case BABY -> chooseBite(target, gap, seen && level, 0);
            case VIPER -> {
                if (seen && pounceRest <= 0 && distance > 3 && distance < 6.5 && snake.onGround()) {
                    pounceRest = 90;
                    begin(SnakeMove.POUNCE, target);
                } else chooseBite(target, gap, seen && level, 1);
            }
            case COBRA -> {
                if (seen && level && coilRest <= 0 && distance > 1.8 && distance < 4.5 && canCoil(target)) {
                    coilRest = 200;
                    startCoil(target);
                } else if (seen && sprayRest <= 0 && distance > 3.2 && distance < 10) {
                    sprayRest = 170;
                    begin(SnakeMove.SPRAY, target);
                } else chooseBite(target, gap, seen && level, 2);
            }
            case GIANT -> {
                if (ramRest <= 0 && (unseen > RAM_UNSEEN || seen) && isBlocked() && startRam(target)) return;
                if (seen && sweepRest <= 0 && distance < 7 && level) {
                    sweepRest = 110;
                    begin(SnakeMove.SWEEP, target);
                    snake.playSound(ModSounds.WARN_SLASH, 2, 0.7F);
                    Stage.show(Scene.SERPENT, snake, 0, SnakeCue.SWEEP.ordinal());
                } else if (seen && throwRest <= 0 && distance > 6 && distance < 20) {
                    throwRest = 150;
                    begin(SnakeMove.THROW, target);
                } else if (digRest <= 0 && distance > 3 && distance < 22 && target.onGround()) {
                    // 집 안이나 낮은 굴에는 솟구칠 자리가 없다.
                    Leap leap = findLeap(target.position(), Stage.yawTo(snake.position(), target.position()));
                    digRest = leap == null ? 20 : 220;
                    if (leap != null) startDig(target);
                }
            }
        }
    }

    /** 가까이 멈춰 있으면 제자리에서, 달아나고 있으면 달리면서 문다. */
    private void chooseBite(LivingEntity target, double gap, boolean clear, int stage) {
        if (!clear) return;
        if (gap < BITE_REACH[stage] && pace.length() < 0.08) begin(SnakeMove.BITE, target);
        else if (gap < BITE_REACH[stage] * 1.5) begin(SnakeMove.CHASE_BITE, target);
    }

    private void begin(SnakeMove move, LivingEntity target) {
        float yaw = Stage.yawTo(snake.position(), target.position());
        struck.clear();
        snake.start(move, target.position(), yaw);
    }

    private void end() {
        clearCracks();
        snake.start(SnakeMove.NONE);
        rest = Math.max(8, 18 + 4 * snake.stage().ordinal() - 6 * snake.rage());
    }

    // ---- 틱 ----

    /** 몸을 옮기는 동작은 이번 틱의 움직임을 직접 정한다. */
    void beforeTick() {
        if (!snake.isAlive()) return;
        int age = snake.moveAge();
        switch (snake.move()) {
            case POUNCE -> {
                if (age < SnakeMove.POUNCE.ready || age > POUNCE_LAND) return;
                if (age == SnakeMove.POUNCE.ready) aimPounce();
                double k = (age - SnakeMove.POUNCE.ready + 1) / (double) (POUNCE_LAND - SnakeMove.POUNCE.ready + 1);
                go(leapFrom.lerp(leapTo, k).add(0, POUNCE_HEIGHT * 4 * k * (1 - k), 0));
            }
            case CHASE_BITE -> {
                LivingEntity target = snake.getTarget();
                int left = CHASE_HIT[snake.stage().ordinal()] - age;
                if (target == null || left < 0 || left > 3 || gap(target) < 0.4) return;
                Vec3 toward = target.position().subtract(snake.position()).multiply(1, 0, 1).normalize().scale(0.34);
                snake.setDeltaMovement(toward.x, snake.getDeltaMovement().y, toward.z);
            }
            case COIL -> {
                if (snake.isCoiled()) return;
                Vec3 place = snake.coilCentre.add(SnakeCue.spiral(age / 20.0).yRot((float) Math.toRadians(snake.moveYaw())));
                Vec3 way = place.subtract(snake.position()).multiply(1, 0, 1);
                if (way.length() > 0.8) way = way.normalize().scale(0.8);
                snake.setDeltaMovement(way.x, snake.getDeltaMovement().y, way.z);
            }
            case RAM -> {
                if (age > SnakeMove.RAM.ready) return;
                // 긴 목이 벽에 묻히지 않게 물러났다가 달려든다.
                double pace = age < 15 ? -0.28 : age < RAM_RUSH ? 0 : 0.9;
                Vec3 rush = Vec3.directionFromRotation(0, snake.moveYaw()).scale(pace);
                snake.setDeltaMovement(rush.x, snake.getDeltaMovement().y, rush.z);
            }
            case BURST -> {
                double along = Math.min(SnakeCue.WHOLE, (age - SnakeMove.BURST.ready) * SnakeCue.RUSH - SnakeCue.FRONT);
                Vec3 place = SnakeCue.leap(leapFrom, snake.moveYaw(), Math.max(-SnakeCue.FRONT, along))
                        .add(0, (leapTo.y - leapFrom.y) * Mth.clamp(along / SnakeCue.WHOLE, 0, 1), 0);
                if (age < SnakeMove.BURST.ready) place = snake.position().lerp(place, 0.35);
                snake.setDeltaMovement(place.subtract(snake.position()));
            }
            default -> {
            }
        }
    }

    private void go(Vec3 place) {
        snake.setNoGravity(true);
        snake.setDeltaMovement(place.subtract(snake.position()));
        snake.hasImpulse = true;
    }

    void tick() {
        settle();
        rest--;
        pounceRest--;
        coilRest--;
        sprayRest--;
        sweepRest--;
        throwRest--;
        digRest--;
        ramRest--;
        LivingEntity target = snake.getTarget();
        if (target != null && (!target.isAlive() || target.isRemoved())) target = null;
        watch(target);
        unseen = target == null || snake.getSensing().hasLineOfSight(target) ? 0 : unseen + 1;
        drip(target);
        SnakeMove move = snake.move();
        if (move == SnakeMove.NONE) return;
        if (CrowdControl.isStunned(snake) || Petrify.isStatue(snake)) {
            letGo();
            surface();
            end();
            return;
        }
        int age = snake.moveAge();
        switch (move) {
            case BITE -> bite(target, age, BITE_HIT, BITE_END);
            case CHASE_BITE -> bite(target, age, CHASE_HIT, CHASE_END);
            case POUNCE -> pounce(age);
            case COIL -> coil(target, age);
            case SPRAY -> spray(target, age);
            case SWEEP -> sweep(age);
            case THROW -> hurl(target, age);
            case DIG -> dig(target, age);
            case BURST -> burst(age);
            case RAM -> ram(age);
            default -> {
            }
        }
        if (snake.move() == move && age >= move.ticks) {
            letGo();
            surface();
            end();
        }
    }

    // ---- 물기 ----

    private void bite(@Nullable LivingEntity target, int age, int[] hits, int[] ends) {
        int stage = snake.stage().ordinal();
        if (age == hits[stage] - 3) snake.playSound(ModSounds.SNAKE_BITE, 0.6F + 0.3F * stage, 1.4F - 0.25F * stage);
        if (age == hits[stage] && target != null && gap(target) < BITE_REACH[stage] + 0.6 && Math.abs(target.getY() - snake.getY()) < 2.5 && isAhead(target)
                && snake.hasLineOfSight(target)) {
            strike(target, damage(), stage == 0 ? 1 : 1 + stage / 2);
        }
        if (age >= ends[stage]) end();
    }

    /** 무는 순간 옆이나 뒤로 비켰으면 맞지 않는다. */
    private boolean isAhead(LivingEntity target) {
        Vec3 way = target.position().subtract(snake.position()).multiply(1, 0, 1);
        return gap(target) < 0.3 || way.normalize().dot(Vec3.directionFromRotation(0, snake.getYRot())) > 0.5;
    }

    private float damage() {
        return snake.stage().damage;
    }

    private void aimPounce() {
        LivingEntity target = snake.getTarget();
        leapFrom = snake.position();
        Vec3 aim = target == null ? snake.movePlace() : predict(target, POUNCE_LAND - SnakeMove.POUNCE.ready, 3);
        Vec3 way = aim.subtract(leapFrom);
        double flat = way.horizontalDistance();
        if (flat > 7) way = way.scale(7 / flat);
        leapTo = leapFrom.add(way.x, Mth.clamp(way.y, -3, 1.5), way.z);
        float yaw = Stage.yawTo(leapFrom, leapTo);
        snake.setYRot(yaw);
        snake.playSound(ModSounds.LEAP, 0.8F, 1.3F);
    }

    private void pounce(int age) {
        if (age == POUNCE_LAND) {
            snake.playSound(ModSounds.SNAKE_BITE, 1, 1.1F);
            for (LivingEntity victim : victims(snake.getBoundingBox().inflate(1.1, 0.6, 1.1))) {
                if (strike(victim, damage() + 1, 2)) break;
            }
        }
        if (age > POUNCE_LAND) snake.setNoGravity(false);
        if (age == POUNCE_LAND + 1) snake.setDeltaMovement(snake.getDeltaMovement().scale(0.2));
    }

    // ---- 감기 ----

    private boolean canCoil(LivingEntity victim) {
        // 큰 몹은 감지 못한다.
        if (victim.getBbWidth() >= 1.6F || victim.isPassenger() || snake.level().getGameTime() < victim.getPersistentData().getLong(FREE_UNTIL)) return false;
        return snake.level().getEntitiesOfClass(SmallSnake.class, victim.getBoundingBox().inflate(8), other -> other != snake && other.move() == SnakeMove.COIL).isEmpty();
    }

    private void startCoil(LivingEntity target) {
        Vec3 out = snake.position().subtract(target.position());
        Vec3 first = SnakeCue.spiral(0);
        float turn = (float) Math.toDegrees(Math.atan2(out.x, out.z) - Math.atan2(first.x, first.z));
        Vec3 centre = snake.position().subtract(first.yRot((float) Math.toRadians(turn)));
        coilHurt = 0;
        snake.start(SnakeMove.COIL, centre, turn);
        snake.playSound(ModSounds.WARN_PULL, 1.5F, 1.1F);
        Stage.show(Scene.SERPENT, snake, target, SnakeMove.COIL.ready / 20.0, SnakeCue.COIL.ordinal(), List.of(centre));
    }

    private void coil(@Nullable LivingEntity target, int age) {
        LivingEntity held = snake.coiled();
        if (held == null) {
            if (snake.isCoiled() || age > SnakeMove.COIL.ready || target == null) {
                letGo();
                end();
                return;
            }
            if (age < SnakeMove.COIL.ready) return;
            // 바람 고리가 다 좁혀진 순간 안에 있으면 감긴다.
            boolean inside = target.position().subtract(snake.coilCentre).horizontalDistance() < COIL_GRAB && Math.abs(target.getY() - snake.getY()) < 1.6;
            if (!inside || !canCoil(target) || snake.position().subtract(snake.coilCentre).horizontalDistance() > 2.5) {
                end();
                return;
            }
            snake.setCoiled(target);
            target.stopUsingItem();
            snake.playSound(ModSounds.COIL, 1.5F, 0.8F);
            return;
        }
        if (!held.isAlive() || held.isPassenger() || held.distanceToSqr(snake) > 9 || coilHurt >= COIL_BREAK) {
            letGo();
            end();
            return;
        }
        snake.getNavigation().stop();
        snake.setPos(held.position());
        snake.setDeltaMovement(Vec3.ZERO);
        if (held instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        if (age == 56 || age == 68 || age == 80) strike(held, 2, 0);
        if (age == 92) {
            snake.playSound(ModSounds.SNAKE_BITE, 1, 0.9F);
            strike(held, damage(), 2);
        }
    }

    /** 맞을수록 감은 힘이 풀린다. */
    void onHurt(float amount) {
        if (snake.isCoiled()) coilHurt += amount;
    }

    void letGo() {
        if (!snake.isCoiled()) return;
        LivingEntity victim = snake.coiled();
        if (victim != null) victim.getPersistentData().putLong(FREE_UNTIL, snake.level().getGameTime() + FREE_TICKS);
        snake.setCoiled(null);
        squeezeOut();
    }

    /** 벽에 붙은 상대를 감고 있었으면 굵은 몸이 벽에 끼인다. 바로 옆의 빈자리로 비킨다. */
    private void squeezeOut() {
        AABB body = snake.getBoundingBox().deflate(0.01);
        if (snake.level().noCollision(snake, body)) return;
        for (double far = 0.1; far <= 1.2; far += 0.1) {
            for (int turn = 0; turn < 360; turn += 45) {
                Vec3 step = Vec3.directionFromRotation(0, turn).scale(far);
                if (!snake.level().noCollision(snake, body.move(step))) continue;
                snake.setPos(snake.position().add(step));
                return;
            }
        }
    }

    // ---- 독니 뿌리기 ----

    private void spray(@Nullable LivingEntity target, int age) {
        for (int cast : CASTS) {
            if (age != cast || target == null) continue;
            int count = snake.rage() + 1;
            int wait = (int) Math.round(SnakeCue.FANG_LAND * 20);
            Vec3 aim = predict(target, wait / 2, 2);
            Vec3 side = aim.subtract(snake.position()).multiply(1, 0, 1).normalize().yRot(Mth.HALF_PI);
            List<Vec3> places = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Vec3 spot = aim.add(side.scale((i - (count - 1) / 2.0) * FANG_GAP));
                places.add(landing(spot, target.getY()));
            }
            for (Vec3 place : places) blows.add(new Blow(Kind.FANG, now() + wait, place, FANG_RADIUS, damage() - 1));
            Stage.show(Scene.SERPENT, snake, target, SnakeCue.FANG_LAND, SnakeCue.FANGS.ordinal(), places);
            snake.playSound(ModSounds.SNAKE_IDLE, 1.6F, 0.7F);
        }
    }

    // ---- 꼬리 쓸기 ----

    private void sweep(int age) {
        double now = SnakeCue.SWEEP_FROM + age / 20.0;
        if (now < 1.6) return;
        if (age == 13) snake.playSound(ModSounds.STONE_SWING, 2, 0.7F);
        for (LivingEntity victim : victims(snake.getBoundingBox().inflate(SWEEP_REACH, 1.5, SWEEP_REACH))) {
            Vec3 way = victim.position().subtract(snake.position());
            double distance = way.horizontalDistance();
            if (struck.contains(victim) || distance > SWEEP_REACH || victim.getY() - snake.getY() > SWEEP_HEIGHT || way.y < -1.5) continue;
            double along = Math.min(1, distance / SWEEP_REACH);
            double angle = Stage.yawTo(snake.position(), victim.position());
            // 꼬리는 끝으로 갈수록 늦게 따라온다. 지난 틱과 이번 틱 사이에 지나갔는지 본다.
            double from = snake.moveYaw() + 180 + SnakeCue.sweep(now - 0.05 - 0.13 * along);
            double to = snake.moveYaw() + 180 + SnakeCue.sweep(now - 0.13 * along);
            double half = Math.toDegrees(Math.atan2(victim.getBbWidth() / 2 + 0.5, Math.max(1, distance)));
            double ahead = Mth.wrapDegrees(angle - from);
            if (to - from < 1 || ahead < -half || ahead > to - from + half) continue;
            // 벽 뒤에 있으면 꼬리가 닿지 않는다.
            if (!isClear(snake.position().add(0, 0.8, 0), victim.position().add(0, victim.getBbHeight() / 2, 0))) continue;
            struck.add(victim);
            if (!strike(victim, damage(), 0)) continue;
            Vec3 push = way.multiply(1, 0, 1).normalize().scale(0.7);
            fling(victim, new Vec3(push.x, 0.55, push.z));
        }
    }

    private static void fling(LivingEntity victim, Vec3 speed) {
        double held = victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        victim.setDeltaMovement(speed.scale(1 - Mth.clamp(held, 0, 1)));
        victim.hurtMarked = true;
    }

    // ---- 바위 던지기 ----

    private void hurl(@Nullable LivingEntity target, int age) {
        if (age == ROCK_BITE) {
            snake.playSound(ModSounds.STONE_BREAK, 1.8F, 0.6F);
            Stage.show(Scene.SERPENT, snake, 0, SnakeCue.ROCK.ordinal());
        }
        if (age == ROCK_MARK && target != null) {
            int count = ROCK_COUNT[snake.rage()];
            Vec3 aim = predict(target, (int) (SnakeCue.ROCK_LAND * 20), 7);
            Vec3 forward = aim.subtract(snake.position()).multiply(1, 0, 1).normalize();
            Vec3 side = forward.yRot(-Mth.HALF_PI);
            spots = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Vec3 spot = aim.add(forward.scale(ROCK_SPOTS[i][0])).add(side.scale(ROCK_SPOTS[i][1]));
                spots.add(landing(spot, target.getY()));
            }
            double radius = count == 1 ? 1.5 : 1.2;
            for (Vec3 spot : spots) blows.add(new Blow(Kind.ROCK, now() + (int) (SnakeCue.ROCK_LAND * 20), spot, radius, damage() + 2));
            Stage.show(Scene.SERPENT, snake, target, SnakeCue.ROCK_LAND, SnakeCue.ROCKS.ordinal(), spots);
        }
        if (age == ROCK_MARK + (int) (SnakeCue.ROCK_OUT * 20)) snake.playSound(ModSounds.WARN_THROW, 2, 0.8F);
    }

    // ---- 벽 부수기 ----

    /** 상대에게 갈 길이 없고, 갈 수 있는 데까지는 다 갔는가 */
    private boolean isBlocked() {
        Path path = snake.getNavigation().getPath();
        if (path == null || path.getEndNode() == null) return true;
        return !path.canReach() && Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()).subtract(snake.position()).horizontalDistance() < 2;
    }

    private boolean startRam(LivingEntity target) {
        if (!ForgeEventFactory.getMobGriefingEvent(snake.level(), snake)) return false;
        Vec3 way = target.position().subtract(snake.position());
        double far = way.horizontalDistance();
        if (far < 0.5 || Math.abs(way.y) > far + 3) return false;
        Vec3 forward = way.multiply(1, 0, 1).normalize();
        // 벽까지의 거리. 허리와 무릎 높이로 재서 창문 아래의 벽도 찾는다.
        double near = Double.MAX_VALUE;
        for (double high : new double[]{0.6, 1.6}) {
            Vec3 from = snake.position().add(0, high, 0);
            HitResult hit = snake.level().clip(new ClipContext(from, from.add(way.normalize().scale(Math.min(RAM_REACH, way.length()))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, snake));
            if (hit.getType() == HitResult.Type.BLOCK) near = Math.min(near, hit.getLocation().subtract(from).horizontalDistance());
        }
        if (near > RAM_REACH) return false;
        double slope = Mth.clamp(way.y / far, -1, 1);
        double deep = near + RAM_DEEP;
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(snake.position().add(-deep - 1, -deep, -deep - 1)), BlockPos.containing(snake.position().add(deep + 1, deep + RAM_HIGH, deep + 1)))) {
            Vec3 gap = Vec3.atBottomCenterOf(pos).subtract(snake.position()).multiply(1, 0, 1);
            double along = gap.dot(forward);
            if (along < 0 || along > deep || gap.subtract(forward.scale(along)).length() > RAM_SIDE) continue;
            int floor = Mth.floor(snake.getY() + 0.01 + slope * along);
            if (pos.getY() < floor || pos.getY() >= floor + RAM_HIGH || !isBreakable(pos)) continue;
            found.add(pos.immutable());
        }
        if (found.isEmpty()) return false;
        ramRest = RAM_REST;
        begin(SnakeMove.RAM, target);
        wall = found;
        snake.setYRot(snake.moveYaw());
        snake.playSound(ModSounds.WARN_SLASH, 2, 0.5F);
        crack(1);
        return true;
    }

    /** 상자나 화로처럼 물건이 든 블록과 아주 단단한 블록은 부수지 않는다. */
    private boolean isBreakable(BlockPos pos) {
        BlockState block = snake.level().getBlockState(pos);
        if (block.isAir() || block.hasBlockEntity() || block.is(BlockTags.WITHER_IMMUNE) || block.getCollisionShape(snake.level(), pos).isEmpty()) return false;
        float hard = block.getDestroySpeed(snake.level(), pos);
        return hard >= 0 && hard <= RAM_HARDEST;
    }

    /** 부서질 자리에 금이 가서 미리 알려 준다. */
    private void crack(int much) {
        for (int i = 0; i < wall.size(); i++) snake.level().destroyBlockProgress(-1 - snake.getId() * 256 - i, wall.get(i), much);
    }

    void clearCracks() {
        crack(-1);
        wall = List.of();
    }

    private void ram(int age) {
        if (age < SnakeMove.RAM.ready) {
            if (age % 5 == 0) crack(1 + age * 8 / SnakeMove.RAM.ready);
            return;
        }
        if (age > SnakeMove.RAM.ready) return;
        crack(-1);
        snake.playSound(ModSounds.LORD_SLAM, 2, 0.8F);
        double far = 0;
        for (BlockPos pos : wall) {
            far = Math.max(far, Vec3.atCenterOf(pos).subtract(snake.position()).horizontalDistance());
            // 준비하는 동안 바뀌었을 수 있다.
            if (isBreakable(pos) && ForgeEventFactory.onEntityDestroyBlock(snake, pos, snake.level().getBlockState(pos))) snake.level().destroyBlock(pos, true, snake);
        }
        Vec3 forward = Vec3.directionFromRotation(0, snake.moveYaw());
        for (LivingEntity victim : victims(snake.getBoundingBox().inflate(far + 1, 1, far + 1))) {
            Vec3 way = victim.position().subtract(snake.position()).multiply(1, 0, 1);
            double along = way.dot(forward);
            if (along < 0 || along > far + 0.8 || way.subtract(forward.scale(along)).length() > RAM_SIDE + 0.3) continue;
            if (strike(victim, damage(), 0)) fling(victim, forward.scale(0.6).add(0, 0.35, 0));
        }
    }

    // ---- 땅속 추격과 솟구치기 ----

    private void startDig(LivingEntity target) {
        struck.clear();
        snake.start(SnakeMove.DIG);
        snake.setNoGravity(true);
        snake.noPhysics = true;
        leapFrom = snake.position();
        safe = leapFrom;
        snake.playSound(ModSounds.STONE_BREAK, 2, 0.5F);
        Stage.show(Scene.SERPENT, snake, target, SnakeMove.DIG.ready / 20.0, SnakeCue.DIG.ordinal(), List.of(leapFrom.add(Vec3.directionFromRotation(0, snake.getYRot()).scale(SnakeCue.HOLE))));
    }

    private void dig(@Nullable LivingEntity target, int age) {
        snake.setDeltaMovement(Vec3.ZERO);
        if (age <= SnakeMove.DIG.ready) {
            snake.setPos(leapFrom.x, leapFrom.y - DEEP * age / SnakeMove.DIG.ready, leapFrom.z);
            return;
        }
        if (target == null) {
            surface();
            end();
            return;
        }
        Vec3 aim = predict(target, 10, 3);
        Vec3 way = aim.subtract(snake.position()).multiply(1, 0, 1);
        double left = way.length() - SnakeCue.FRONT;
        if (age >= DIG_LEAST && left < DIG_SPEED || age >= SnakeMove.DIG.ticks - 1) {
            startBurst(way.length() > SnakeCue.FRONT + 2 ? snake.position().add(way.normalize().scale(SnakeCue.FRONT)) : aim, target);
            return;
        }
        Vec3 step = Math.abs(left) < 0.05 ? Vec3.ZERO : way.normalize().scale(Mth.clamp(left, -DIG_SPEED, DIG_SPEED));
        Vec3 next = snake.position().add(step);
        Vec3 floor = ground(next.x, next.z, snake.getY() + DEEP);
        // 물이나 낭떠러지를 만나면 거기서 나온다.
        if (floor == null) {
            surface();
            end();
            return;
        }
        snake.setPos(next.x, snake.getY() + Mth.clamp(floor.y - DEEP - snake.getY(), -0.6, 0.6), next.z);
        if (fits(floor)) safe = floor;
        if (way.lengthSqr() > 0.01) snake.setYRot(Stage.yawTo(Vec3.ZERO, way));
        if (age % 3 == 0) dirt(floor, 8, 0.6);
    }

    /** 솟구치는 길. from에서 튀어나와 yaw 쪽으로 넘어가 to에 엎드린다. */
    private record Leap(Vec3 from, Vec3 to, float yaw) {
    }

    /** 벽이나 지붕에 걸리지 않고 솟구칠 수 있는 길. 앞쪽부터 돌려 보고, 없으면 null */
    @Nullable
    private Leap findLeap(Vec3 aim, float forward) {
        Vec3 hole = ground(aim.x, aim.z, aim.y);
        if (hole == null) return null;
        for (int turn : new int[]{0, 35, -35, 70, -70, 110, -110, 180}) {
            Vec3 far = hole.add(Vec3.directionFromRotation(0, forward + turn).scale(SnakeCue.WHOLE));
            Vec3 out = ground(far.x, far.z, hole.y);
            if (out != null && fits(out) && isOpen(hole, out, forward + turn)) return new Leap(hole, out, forward + turn);
        }
        return null;
    }

    private boolean fits(Vec3 floor) {
        return snake.level().noCollision(snake.getDimensions(snake.getPose()).makeBoundingBox(floor.add(0, 0.05, 0)));
    }

    /** 땅 위로 나온 동안 지나는 길이 비어 있는가. 땅에 닿을 만큼 낮은 곳은 뚫고 지나가도 된다. */
    private boolean isOpen(Vec3 hole, Vec3 out, float yaw) {
        double rise = out.y - hole.y;
        for (double along = 0; along <= SnakeCue.SPAN; along += 0.8) {
            Vec3 place = SnakeCue.leap(hole, yaw, along).add(0, rise * along / SnakeCue.WHOLE, 0);
            if (place.y - hole.y < 1.5) continue;
            if (!snake.level().noCollision(new AABB(place, place).inflate(0.5, 0.4, 0.5))) return false;
        }
        return true;
    }

    private void startBurst(Vec3 aim, LivingEntity target) {
        Leap leap = findLeap(new Vec3(aim.x, target.getY(), aim.z), Stage.yawTo(snake.position(), aim));
        if (leap == null) {
            surface();
            end();
            return;
        }
        leapFrom = leap.from;
        leapTo = leap.to;
        safe = leap.to;
        struck.clear();
        snake.setYRot(leap.yaw);
        snake.start(SnakeMove.BURST, leap.from, leap.yaw, leap.to.y - leap.from.y);
        snake.playSound(ModSounds.STONE_WAKE, 2, 0.7F);
        Stage.showFrom(Scene.SERPENT, snake, leap.from, leap.to, SnakeMove.BURST.ready / 20.0, SnakeCue.BURST.ordinal(),
                List.of(leap.from, leap.from.add(Vec3.directionFromRotation(0, leap.yaw).scale(SnakeCue.SPAN))));
    }

    private void burst(int age) {
        if (age == SnakeMove.BURST.ready) {
            ModSounds.playAt(snake.level(), leapFrom, ModSounds.LORD_SLAM, 2, 0.9F);
            dirt(leapFrom, 60, 1.2);
            for (LivingEntity victim : victims(new AABB(leapFrom, leapFrom).inflate(BURST_RADIUS + 0.5, 3, BURST_RADIUS + 0.5))) {
                if (victim.position().subtract(leapFrom).horizontalDistance() > BURST_RADIUS || victim.getY() - leapFrom.y > 2.5) continue;
                if (!isClear(leapFrom.add(0, 0.6, 0), victim.position().add(0, victim.getBbHeight() / 2, 0))) continue;
                if (strike(victim, damage() + 3, 1)) fling(victim, new Vec3(0, 0.95, 0));
            }
        }
        if (age >= SnakeMove.BURST.ready + (SnakeCue.WHOLE + SnakeCue.FRONT) / SnakeCue.RUSH) {
            surface();
            end();
        }
    }

    /** 땅속이나 공중에서 하던 동작을 그만두고 땅 위로 나온다. */
    void surface() {
        if (snake.noPhysics) {
            Vec3 floor = ground(snake.getX(), snake.getZ(), snake.getY() + (snake.isBuried() ? DEEP : 0));
            if (floor == null || !fits(floor)) floor = safe;
            snake.setPos(floor);
            snake.setDeltaMovement(Vec3.ZERO);
        }
        snake.noPhysics = false;
        snake.setNoGravity(false);
    }

    private void dirt(Vec3 place, int count, double spread) {
        BlockState block = snake.level().getBlockState(BlockPos.containing(place.add(0, -0.1, 0)));
        if (block.isAir()) return;
        ((ServerLevel) snake.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), place.x, place.y + 0.1, place.z, count, spread, 0.1, spread, 0.15);
    }

    // ---- 종유석 ----

    /** 거대 뱀이 싸우는 동안에는 다른 공격과 상관없이 종유석이 계속 떨어진다. */
    private void drip(@Nullable LivingEntity target) {
        if (snake.stage() != SnakeStage.GIANT || target == null || --dripRest > 0 || snake.distanceToSqr(target) > 28 * 28 || unseen > DRIP_UNSEEN) return;
        dripRest = DRIP_TICKS[snake.rage()];
        // 하나는 지금 있는 자리에, 하나는 옆에, 하나는 가는 길 앞에 떨어진다.
        double angle = snake.getRandom().nextDouble() * Math.PI * 2;
        Vec3 spot = switch (drips++ % 3) {
            case 0 -> target.position();
            case 1 -> target.position().add(Math.cos(angle) * 2.8, 0, Math.sin(angle) * 2.8);
            default -> predict(target, (int) (SnakeCue.WARN * 20), 6).add(Math.cos(angle) * 0.8, 0, Math.sin(angle) * 0.8);
        };
        drop(spot, target.getY());
    }

    void drop(Vec3 spot, double y) {
        Vec3 floor = ground(spot.x, spot.z, y);
        if (floor == null) return;
        Vec3 up = floor.add(0, 0.2, 0);
        HitResult roof = snake.level().clip(new ClipContext(up, up.add(0, DRIP_HEIGHT, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, snake));
        blows.add(new Blow(Kind.STALACTITE, now() + (int) (SnakeCue.WARN * 20), floor, DRIP_RADIUS, 5));
        Stage.showAt(Scene.SERPENT, snake, floor, roof.getLocation().y - floor.y, SnakeCue.STALACTITE.ordinal());
    }

    private long now() {
        return snake.level().getGameTime();
    }

    /** 이미 예고한 공격을 제때 떨어뜨린다. */
    void settle() {
        long now = now();
        for (Blow blow : List.copyOf(blows)) {
            if (now < blow.at) continue;
            blows.remove(blow);
            land(blow);
        }
    }

    private void land(Blow blow) {
        switch (blow.kind) {
            case FANG -> ModSounds.playAt(snake.level(), blow.place, ModSounds.SNAKE_BITE, 0.6F, 1.5F);
            case ROCK -> ModSounds.playAt(snake.level(), blow.place, ModSounds.STONE_BREAK, 2, 0.7F);
            case STALACTITE -> ModSounds.playAt(snake.level(), blow.place, ModSounds.PETRIFY_SHATTER, 1.2F, 0.9F);
        }
        for (LivingEntity victim : victims(new AABB(blow.place, blow.place).inflate(blow.radius + 1, 2.5, blow.radius + 1))) {
            double reach = blow.radius + victim.getBbWidth() / 2 - 0.15;
            if (victim.position().subtract(blow.place).horizontalDistance() > reach || victim.getY() - blow.place.y > 2 || victim.getY() - blow.place.y < -1) continue;
            if (blow.kind != Kind.FANG) victim.invulnerableTime = 0;
            if (!strike(victim, blow.damage, blow.kind == Kind.FANG ? 1 : 0)) continue;
            if (blow.kind == Kind.ROCK) fling(victim, new Vec3(0, 0.5, 0));
            if (blow.kind == Kind.STALACTITE) CrowdControl.stun(victim, DRIP_STUN, DRIP_IMMUNE);
        }
    }

    // ---- 시험 ----

    /** 시험에서 재사용 시간을 기다리지 않게 한다. */
    void ready() {
        rest = pounceRest = coilRest = sprayRest = sweepRest = throwRest = digRest = 0;
    }

    /** 시험에서 정한 동작을 바로 시작한다. */
    void force(SnakeMove move, LivingEntity target) {
        if (move == SnakeMove.COIL) startCoil(target);
        else if (move == SnakeMove.DIG) startDig(target);
        else begin(move, target);
    }
}
