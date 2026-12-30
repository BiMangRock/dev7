package levelzombies.mob;

import levelzombies.net.Stage;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** 상대를 쫓아가며 공격을 고른다. */
class SnakeGoal extends Goal {
    private final SmallSnake snake;
    private int repath;
    private int side = 1;

    SnakeGoal(SmallSnake snake) {
        this.snake = snake;
        // JUMP를 넣으면 물에서 뜨는 목표에 밀려서 헤엄치는 동안 쫓지 못한다.
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return snake.move() != SnakeMove.NONE || snake.getTarget() != null && snake.getTarget().isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        snake.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = snake.getTarget();
        SnakeMove move = snake.move();
        if (move.still || target == null || !target.isAlive()) {
            snake.getNavigation().stop();
            if (target != null) face(target, move);
            return;
        }
        if (move == SnakeMove.SPRAY) {
            circle(target, 1);
            return;
        }
        double near = switch (snake.stage()) {
            case BABY -> 0.5;
            case VIPER -> 0.9;
            case COBRA -> 1.6;
            case GIANT -> 3.4;
        };
        if (move == SnakeMove.CHASE_BITE) near = 0.3;
        double gap = snake.attacks.gap(target);
        // 모퉁이 너머나 높은 곳에 멈추지 않고, 마주 볼 수 있는 자리까지 다가간다.
        boolean facing = snake.getSensing().hasLineOfSight(target) && Math.abs(target.getY() - snake.getY()) < 2.5;
        if (move == SnakeMove.CHASE_BITE && gap > near && gap < 4 && snake.getSensing().hasLineOfSight(target)) {
            // 바로 앞에서는 길을 찾지 않고 곧장 덤벼야 몸이 옆으로 틀어지지 않는다.
            snake.getNavigation().stop();
            snake.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.15);
        } else if (gap > near || !facing) {
            // 공중에서 길을 다시 찾으면 가던 길까지 잊어버려서 물가를 못 넘는다.
            if (--repath <= 0 && (snake.isOnGround() || snake.isInWater())) {
                repath = 6;
                snake.getNavigation().moveTo(target, move == SnakeMove.CHASE_BITE ? 1.15 : 1);
            }
            // 물가에서는 길 찾기가 땅으로 이어 주지 못할 때가 있다. 상대 쪽으로 곧장 헤엄쳐 뭍으로 올라간다.
            if (snake.getNavigation().isDone() && !snake.isOnGround()) snake.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1);
        } else {
            snake.getNavigation().stop();
            repath = 0;
            turn(target, 12);
        }
        // 막히면 동료애만큼 높이 뛰어넘는다.
        if (snake.horizontalCollision && snake.isOnGround() && snake.bond() > 0) snake.getJumpControl().jump();
        snake.attacks.choose(target);
    }

    /** 준비하는 동안에는 상대를 따라 돌고, 때리기 직전부터는 방향을 바꾸지 않는다. */
    private void face(LivingEntity target, SnakeMove move) {
        int age = snake.moveAge();
        switch (move) {
            case BITE -> {
                if (age < 7) turn(target, 14);
            }
            case POUNCE -> {
                if (age < SnakeMove.POUNCE.ready) turn(target, 14);
            }
            case THROW -> {
                if (age < 45) turn(target, 7);
            }
            default -> {
            }
        }
    }

    private void turn(LivingEntity target, float most) {
        float gap = Mth.wrapDegrees(Stage.yawTo(snake.position(), target.position()) - snake.getYRot());
        snake.setYRot(snake.getYRot() + Mth.clamp(gap, -most, most));
    }

    /** 상대 둘레를 미끄러지듯 돈다. */
    private void circle(LivingEntity target, double speed) {
        if (snake.horizontalCollision) side = -side;
        Vec3 out = snake.position().subtract(target.position()).multiply(1, 0, 1);
        Vec3 next = target.position().add(out.normalize().yRot(0.5F * side).scale(SnakeAttacks.ORBIT));
        snake.getNavigation().stop();
        snake.getMoveControl().setWantedPosition(next.x, snake.getY(), next.z, speed);
    }
}
