package levelzombies.ability;

import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** 특수 좀비 4종의 움직임. 무엇을 시전할지는 SpecialAbilities가 정한다. */
public final class SpecialGoals {
    private static final int FLEE_TICKS = 60;

    private SpecialGoals() {
    }

    static void install(Zombie zombie, ZombieData data) {
        zombie.goalSelector.addGoal(0, new CastGoal(zombie, data));
        if (!data.kind().isPassive()) return;
        zombie.goalSelector.addGoal(1, new PatientGoal(zombie, data));
        zombie.goalSelector.addGoal(2, new SupportGoal(zombie, data));
    }

    /** 힐러는 맞으면 도망간다. */
    static void onHurt(Zombie zombie, ZombieData data, DamageSource source) {
        if (data.kind() != Kind.HEALER || source.getEntity() == null) return;
        data.fleeUntil = zombie.level().getGameTime() + FLEE_TICKS;
        data.fleeFrom = source.getEntity().position();
    }

    private abstract static class MoveGoal extends Goal {
        final Zombie zombie;
        final ZombieData data;

        MoveGoal(Zombie zombie, ZombieData data) {
            this.zombie = zombie;
            this.data = data;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            zombie.getNavigation().stop();
        }

        boolean isTurn(int ticks) {
            return zombie.tickCount % ticks == 0;
        }
    }

    /** 시전하는 동안 팔을 들고 멈춰 선다. */
    private static class CastGoal extends MoveGoal {
        CastGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public boolean canUse() {
            return data.casting != null;
        }

        @Override
        public void start() {
            zombie.getNavigation().stop();
            zombie.setAggressive(true);
        }

        @Override
        public void stop() {
            zombie.setAggressive(false);
        }

        @Override
        public void tick() {
            Entity look = data.castTarget != null ? data.castTarget : zombie.getTarget();
            if (look != null && look != zombie) zombie.getLookControl().setLookAt(look, 30, 30);
        }
    }

    /** 치유할 좀비에게 다가간다. */
    private static class PatientGoal extends MoveGoal {
        PatientGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        @Override
        public boolean canUse() {
            return data.patient != null && data.patient.isAlive();
        }

        @Override
        public void tick() {
            if (data.patient == null) return;
            zombie.getLookControl().setLookAt(data.patient, 30, 30);
            if (isTurn(5)) zombie.getNavigation().moveTo(data.patient, 1.1);
        }
    }

    /** 표적에게서 떨어져 싸우는 무리를 따라다닌다. */
    private static class SupportGoal extends MoveGoal {
        private static final double SAFE_DISTANCE = 8;
        private static final double MAX_DISTANCE = 16;
        private static final double PACK_RANGE = 24;
        private static final double PACK_DISTANCE = 6;

        SupportGoal(Zombie zombie, ZombieData data) {
            super(zombie, data);
        }

        private boolean isFleeing() {
            return zombie.level().getGameTime() < data.fleeUntil;
        }

        @Override
        public boolean canUse() {
            return zombie.getTarget() != null || isFleeing();
        }

        @Override
        public void tick() {
            LivingEntity target = zombie.getTarget();
            if (target != null) zombie.getLookControl().setLookAt(target, 30, 30);
            if (!isTurn(10)) return;
            if (isFleeing()) {
                runFrom(data.fleeFrom, 1.3);
                return;
            }
            if (target == null) return;
            double distance = zombie.distanceTo(target);
            if (distance < SAFE_DISTANCE) {
                runFrom(target.position(), 1.1);
                return;
            }
            Zombie friend = nearestFighter();
            if (friend != null && zombie.distanceTo(friend) > PACK_DISTANCE && friend.distanceTo(target) > SAFE_DISTANCE - 3) {
                zombie.getNavigation().moveTo(friend, 1);
            } else if (distance > MAX_DISTANCE || !zombie.hasLineOfSight(target)) {
                zombie.getNavigation().moveTo(target, 1);
            } else {
                zombie.getNavigation().stop();
            }
        }

        private void runFrom(Vec3 danger, double speed) {
            if (!zombie.getNavigation().isDone()) return;
            Vec3 place = DefaultRandomPos.getPosAway(zombie, 12, 5, danger);
            if (place != null) zombie.getNavigation().moveTo(place.x, place.y, place.z, speed);
        }

        private Zombie nearestFighter() {
            Zombie[] nearest = {null};
            Nearby.zombies(zombie, PACK_RANGE, (other, otherData) -> {
                if (other == zombie || otherData.kind().isPassive()) return;
                if (nearest[0] == null || other.distanceToSqr(zombie) < nearest[0].distanceToSqr(zombie)) nearest[0] = other;
            });
            return nearest[0];
        }
    }
}
