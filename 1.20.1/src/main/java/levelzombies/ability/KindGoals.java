package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;

/** 종류마다 다른 싸움 방식 */
public final class KindGoals {
    private static final int GOAL_PRIORITY = 2;

    private KindGoals() {
    }

    /** 월드에 나오거나 불러올 때마다 한 번 */
    public static void install(Zombie zombie, ZombieData data) {
        if (data.kind().isSpecial() || data.kind() == Kind.GAMBLER) SpecialGoals.install(zombie, data);
        if (data.kind().isPassive()) removeMelee(zombie);
        Goal goal = switch (data.kind()) {
            case TRIDENT, STORM_TRIDENT -> new ThrowGoal(zombie, data);
            case HORSEMAN -> new RiderGoal(zombie, data);
            case KILLER -> {
                zombie.goalSelector.addGoal(1, new SlashGoal(zombie, data));
                zombie.goalSelector.addGoal(1, new HookGoal(zombie, data));
                yield null;
            }
            case FISHER -> {
                zombie.goalSelector.addGoal(1, new Fishing.CastGoal(zombie, data));
                yield null;
            }
            case TREASURE -> {
                calm(zombie);
                yield new Treasure.FleeGoal(zombie, data);
            }
            default -> null;
        };
        if (goal == null) return;
        removeMelee(zombie);
        zombie.goalSelector.addGoal(GOAL_PRIORITY, goal);
    }

    /** 아무도 노리지 않게 한다. */
    private static void calm(Zombie zombie) {
        List<Goal> targets = zombie.targetSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).toList();
        targets.forEach(zombie.targetSelector::removeGoal);
    }

    private static void removeMelee(Zombie zombie) {
        List<Goal> melee = zombie.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(old -> old instanceof MeleeAttackGoal).toList();
        melee.forEach(zombie.goalSelector::removeGoal);
    }

    private abstract static class FightGoal extends Goal {
        final Zombie zombie;
        final ZombieData data;

        FightGoal(Zombie zombie, ZombieData data) {
            this.zombie = zombie;
            this.data = data;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return zombie.getTarget() != null && zombie.getTarget().isAlive() && data.fallenUntil() == 0 && !Minions.isGathered(zombie, data);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            zombie.setAggressive(true);
        }

        @Override
        public void stop() {
            zombie.setAggressive(false);
            zombie.getNavigation().stop();
        }

        boolean isHeld() {
            return CrowdControl.isStunned(zombie) || Minions.isGathered(zombie, data);
        }
    }

    /** 살인자가 가끔 크게 휘두르는 칼. 앞에 있던 적이 모두 맞고, 비키면 맞지 않는다. */
    private static class SlashGoal extends FightGoal {
        private static final int INTERVAL = 80;
        private static final int WIND_UP = 16;
        private static final int LENGTH = 24;
        private static final double START_RANGE = 3;
        private static final double RANGE = 3.5;

        private long next;
        private int age;
        private Vec3 direction = Vec3.ZERO;

        SlashGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public boolean canUse() {
            return super.canUse() && (data.slashNow || zombie.level().getGameTime() >= next) && canSwing() && zombie.onGround()
                    && zombie.distanceToSqr(zombie.getTarget()) < START_RANGE * START_RANGE && zombie.getSensing().hasLineOfSight(zombie.getTarget());
        }

        private boolean canSwing() {
            return data.casting == null && data.fallenUntil() == 0 && !isHeld();
        }

        @Override
        public boolean canContinueToUse() {
            return age < LENGTH && canSwing();
        }

        @Override
        public void start() {
            super.start();
            age = 0;
            data.slashNow = false;
            next = zombie.level().getGameTime() + INTERVAL;
            zombie.getNavigation().stop();
            direction = Mount.flat(zombie.getTarget().position().subtract(zombie.position()));
            Stage.show(Scene.SLASH_READY, zombie, zombie.getTarget(), WIND_UP / 20.0, 0, List.of());
            zombie.playSound(ModSounds.WARN_SLASH, 1, 1);
        }

        @Override
        public void stop() {
            super.stop();
            if (age < WIND_UP) Stage.show(Scene.STOP, zombie);
        }

        @Override
        public void tick() {
            Vec3 look = zombie.getEyePosition().add(direction.scale(4));
            zombie.getLookControl().setLookAt(look.x, look.y, look.z, 60, 60);
            zombie.yBodyRot = Stage.yawTo(Vec3.ZERO, direction);
            if (++age != WIND_UP) return;
            LivingEntity shown = null;
            for (LivingEntity foe : Nearby.foes(zombie, zombie.position(), RANGE)) {
                Vec3 gap = Mount.flat(foe.position().subtract(zombie.position()));
                if (gap.dot(direction) < 0.6) continue;
                zombie.doHurtTarget(foe);
                shown = foe;
            }
            Stage.show(Scene.SLASH, zombie, shown, 0, 0, List.of(zombie.position().add(direction)));
            zombie.playSound(ModSounds.SLASH, 1, 1);
        }
    }

    /** 달아나는 자기 제물에게 던지는 갈고리. 맞으면 발밑까지 끌어와 베고, 빗나가면 직접 뛰어간다. */
    private static class HookGoal extends FightGoal {
        private static final int INTERVAL = 100;
        /** 갈고리가 손을 떠나고, 닿고, 당기기 시작하고, 다 끌려오는 때(틱) */
        private static final int THROW = 20;
        private static final int LAND = 23;
        private static final int PULL = 27;
        private static final int ARRIVE = 37;
        private static final int LENGTH = 40;
        /** 끌려온 제물이 베일 때까지 엎어져 있는 시간 */
        private static final int DOWN = 20;
        private static final double NEAR = 2.8;
        private static final double FAR = 9.5;
        /** 멀수록 빗나가기 쉽다. */
        private static final double CHANCE = 0.9;
        private static final double CHANCE_PER_BLOCK = 0.04;
        private static final double FEET = 1.4;

        private long next;
        private int age;
        private boolean hit;
        private LivingEntity prey;

        HookGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public boolean canUse() {
            LivingEntity target = zombie.getTarget();
            return super.canUse() && zombie.level().getGameTime() >= next && isFree() && zombie.onGround() && Offerings.isOf(target, zombie)
                    && target.tickCount > 12 && isBetween(zombie.distanceTo(target)) && zombie.getSensing().hasLineOfSight(target);
        }

        private boolean isFree() {
            return data.casting == null && data.fallenUntil() == 0 && !isHeld();
        }

        private static boolean isBetween(double distance) {
            return distance > NEAR && distance < FAR;
        }

        @Override
        public boolean canContinueToUse() {
            return age < (hit || age < THROW ? LENGTH : LAND + 8) && isFree() && prey.isAlive();
        }

        @Override
        public void start() {
            super.start();
            age = 0;
            hit = false;
            prey = zombie.getTarget();
            next = zombie.level().getGameTime() + INTERVAL;
            zombie.getNavigation().stop();
            Stage.show(Scene.HOOK_READY, zombie, prey, THROW / 20.0, 0, List.of());
            zombie.playSound(SoundEvents.CHAIN_HIT, 1, 0.7F);
        }

        @Override
        public void stop() {
            super.stop();
            if (age < THROW) Stage.show(Scene.STOP, zombie);
            else if (hit && age >= ARRIVE) data.slashNow = true;
        }

        @Override
        public void tick() {
            zombie.getLookControl().setLookAt(prey, 60, 60);
            Vec3 way = Mount.flat(prey.position().subtract(zombie.position()));
            zombie.yBodyRot = Stage.yawTo(Vec3.ZERO, way);
            age++;
            if (age == THROW) {
                double distance = zombie.distanceTo(prey);
                hit = distance < FAR + 2 && zombie.hasLineOfSight(prey) && zombie.getRandom().nextFloat() < CHANCE - CHANCE_PER_BLOCK * distance;
                Vec3 spot = hit ? prey.position() : prey.position().add(way.yRot(Mth.HALF_PI * (zombie.getRandom().nextBoolean() ? 1 : -1)).scale(0.9));
                Stage.show(Scene.HOOK, zombie, prey, 0, hit ? 1 : 0, List.of(spot));
                zombie.playSound(SoundEvents.CHAIN_PLACE, 1.5F, 0.6F);
            }
            if (!hit) return;
            if (age == LAND) {
                Offerings.knockDown(prey, LENGTH - LAND + DOWN);
                prey.playSound(SoundEvents.CHAIN_FALL, 1.5F, 0.8F);
            }
            if (age < PULL || age >= ARRIVE) return;
            if (age == PULL) prey.playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.6F);
            Vec3 left = zombie.position().add(way.scale(FEET)).subtract(prey.position());
            prey.move(MoverType.SELF, left.multiply(1, 0, 1).scale(1.0 / (ARRIVE - age)));
        }
    }

    /** 사거리 안으로 다가가 멈춰 서서 던진다. 떨어질 자리는 던질 자세를 잡을 때 정한다. */
    private static class ThrowGoal extends FightGoal {
        private int wait = 20;
        /** 0이면 던질 자세가 아니다. */
        private int aiming;
        private Vec3 place = Vec3.ZERO;

        ThrowGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public void tick() {
            LivingEntity target = zombie.getTarget();
            if (isHeld()) cancel();
            if (target == null || isHeld()) return;
            if (wait > 0) wait--;
            if (aiming > 0) {
                zombie.getLookControl().setLookAt(place.x, place.y + 1, place.z, 30, 30);
                if (--aiming == 0) Archery.throwAt(zombie, data, place);
                return;
            }
            double range = Archery.tridentRange(data);
            boolean sees = zombie.getSensing().hasLineOfSight(target);
            zombie.getLookControl().setLookAt(target, 30, 30);
            if (!sees || zombie.distanceToSqr(target) > range * range * 0.8) {
                if (zombie.tickCount % 5 == 0) zombie.getNavigation().moveTo(target, 1);
            } else {
                zombie.getNavigation().stop();
            }
            if (wait > 0 || !sees || zombie.distanceToSqr(target) > range * range) return;
            wait = Archery.throwInterval(data);
            aiming = Archery.throwWindUp(data);
            place = Motion.floorBelow(target);
            zombie.getNavigation().stop();
            Archery.warnThrow(zombie, data, place, aiming);
        }

        private void cancel() {
            if (aiming > 0) Stage.show(Scene.STOP, zombie);
            aiming = 0;
        }

        @Override
        public void stop() {
            super.stop();
            cancel();
        }
    }

    /** 둘레를 돌며 연사하고, 말이 있으면 가끔 돌진한다. 말이 죽으면 걸어 다니며 쏜다. */
    private static class RiderGoal extends FightGoal {
        private static final int SHOOT_INTERVAL = 60;
        private static final int DRAW_TICKS = 12;
        private static final int RISE_TICKS = 30;
        private static final int CHARGE_INTERVAL = 160;
        private static final int WARNING_TICKS = 20;
        private static final int MAX_CHARGE_TICKS = 30;
        private static final double CHARGE_LENGTH = 12;
        private static final double CHARGE_SPEED = 0.65;
        private static final double RADIUS = 11;

        private int shootWait = 30;
        /** 활을 당기고 있는가 */
        private boolean drawing;
        private int chargeWait = CHARGE_INTERVAL;
        /** 0이면 돌진하지 않는 중. 신호부터 센 시간 */
        private int charging;
        private Vec3 direction = Vec3.ZERO;
        private Vec3 chargeStart = Vec3.ZERO;
        private boolean clockwise;
        private Vec3 lastTarget;
        private Vec3 targetSpeed = Vec3.ZERO;
        private boolean wasRiding = true;
        /** 말에서 떨어져 일어나는 데 남은 시간 */
        private int rising;

        RiderGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public void stop() {
            super.stop();
            if (charging > 0 || drawing) Stage.show(Scene.STOP, zombie);
            charging = 0;
            drawing = false;
            lastTarget = null;
        }

        @Override
        public void tick() {
            LivingEntity target = zombie.getTarget();
            if (target == null) return;
            // 플레이어의 속도는 서버에 전해지지 않아서 움직인 거리로 잰다.
            if (lastTarget != null) targetSpeed = targetSpeed.scale(0.8).add(target.position().subtract(lastTarget).scale(0.2));
            lastTarget = target.position();

            SkeletonHorse horse = Mount.horseOf(zombie);
            if (horse != null && !isHeld()) Mount.trample(zombie, data, horse);
            if (horse == null && wasRiding) {
                // 말이 죽으면 땅에 떨어졌다가 일어나 크게 울부짖고, 그 뒤부터 쏜다.
                rising = RISE_TICKS;
                shootWait = RISE_TICKS;
                charging = 0;
                drawing = false;
            }
            wasRiding = horse != null;
            if (isHeld()) {
                if (drawing) Stage.show(Scene.STOP, zombie);
                drawing = false;
                return;
            }
            if (zombie.level().getGameTime() < data.chargeUntil) {
                runWithGhosts(horse);
                return;
            }
            if (charging > 0 && horse != null) {
                charge(horse);
                return;
            }
            if (rising > 0) {
                rising--;
                zombie.getNavigation().stop();
                return;
            }
            circle(target);
            zombie.getLookControl().setLookAt(target, 60, 60);
            boolean sees = zombie.getSensing().hasLineOfSight(target);
            if (shootWait > 0) shootWait--;
            if (chargeWait > 0) chargeWait--;
            if (horse != null && chargeWait == 0 && sees && shootWait > 20 && canCharge(horse, target)) {
                charging = 1;
                direction = Mount.flat(target.position().subtract(horse.position()));
                horse.getNavigation().stop();
                horse.makeMad();
                zombie.playSound(ModSounds.WARN_CHARGE_B, 2, 1);
                Stage.show(Scene.CHARGE_READY, zombie, null, WARNING_TICKS / 20.0, 0, List.of(zombie.position().add(direction.scale(CHARGE_LENGTH))));
                return;
            }
            if (!drawing && shootWait <= DRAW_TICKS && sees) {
                drawing = true;
                shootWait = DRAW_TICKS;
                zombie.playSound(ModSounds.WARN_VOLLEY, 1.2F, 1);
                Stage.show(Scene.VOLLEY_READY, zombie, target, DRAW_TICKS / 20.0, 0, List.of(target.position()));
            }
            if (shootWait == 0 && drawing) {
                shootWait = SHOOT_INTERVAL;
                drawing = false;
                Stage.show(Scene.VOLLEY, zombie, target, 0, 0, List.of());
                Archery.shootVolley(zombie, data, target, targetSpeed);
            }
        }

        private void circle(LivingEntity target) {
            if (zombie.tickCount % 10 != 0) return;
            Vec3 gap = zombie.position().subtract(target.position()).multiply(1, 0, 1);
            if (gap.lengthSqr() < 0.01) gap = new Vec3(1, 0, 0);
            Vec3 next = target.position().add(gap.normalize().scale(RADIUS).yRot((float) Math.toRadians(clockwise ? 40 : -40)));
            boolean found = zombie.getNavigation().moveTo(next.x, next.y, next.z, zombie.isPassenger() ? 1.3 : 1);
            if (!found || zombie.getNavigation().isStuck()) clockwise = !clockwise;
        }

        private boolean canCharge(SkeletonHorse horse, LivingEntity target) {
            double distance = horse.distanceTo(target);
            if (distance > CHARGE_LENGTH + 4 || distance < 3 || Math.abs(horse.getY() - target.getY()) > 2) return false;
            Vec3 from = horse.position().add(0, 0.6, 0);
            Vec3 to = target.position().add(0, 0.6, 0);
            return zombie.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie))
                    .getType() == HitResult.Type.MISS;
        }

        /** [유령 기마대] 말이 없으면 그 자리에서 나팔만 분다. */
        private void runWithGhosts(@Nullable SkeletonHorse horse) {
            charging = 0;
            drawing = false;
            zombie.getNavigation().stop();
            if (horse == null) return;
            face(horse, data.chargeDirection);
            horse.setStanding(zombie.level().getGameTime() < data.chargeFrom);
            if (zombie.level().getGameTime() < data.chargeFrom) return;
            if (zombie.level().getGameTime() == data.chargeFrom) Stage.show(Scene.CHARGE, zombie, (data.chargeUntil - data.chargeFrom) / 20.0, 0);
            horse.setDeltaMovement(data.chargeDirection.x * GhostHorse.SPEED, horse.getDeltaMovement().y, data.chargeDirection.z * GhostHorse.SPEED);
        }

        private void face(SkeletonHorse horse, Vec3 toward) {
            float yaw = (float) Math.toDegrees(Math.atan2(-toward.x, toward.z));
            horse.setYRot(yaw);
            horse.yBodyRot = yaw;
            horse.yHeadRot = yaw;
        }

        private void charge(SkeletonHorse horse) {
            charging++;
            face(horse, direction);
            if (charging <= WARNING_TICKS) {
                chargeStart = horse.position();
                if (charging == WARNING_TICKS) Stage.show(Scene.CHARGE, zombie, MAX_CHARGE_TICKS / 20.0, 0);
                return;
            }
            horse.setStanding(false);
            horse.setDeltaMovement(direction.x * CHARGE_SPEED, horse.getDeltaMovement().y, direction.z * CHARGE_SPEED);
            boolean over = charging > WARNING_TICKS + MAX_CHARGE_TICKS || horse.horizontalCollision && charging > WARNING_TICKS + 3
                    || horse.position().distanceToSqr(chargeStart) > CHARGE_LENGTH * CHARGE_LENGTH;
            if (!over) return;
            charging = 0;
            chargeWait = CHARGE_INTERVAL;
        }
    }
}
