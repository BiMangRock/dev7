package levelzombies;

import levelzombies.mixin.WalkAccess;
import net.minecraft.world.entity.LivingEntity;

/** 걷는 동작의 자리와 빠르기를 정한다. */
public final class Walks {
    private Walks() {
    }

    public static void set(LivingEntity entity, float speedOld, float speed, float position) {
        WalkAccess walk = (WalkAccess) entity.walkAnimation;
        walk.levelzombies$setSpeedOld(speedOld);
        walk.levelzombies$setSpeed(speed);
        walk.levelzombies$setPosition(position);
    }

    public static void copy(LivingEntity from, LivingEntity to) {
        set(to, from.walkAnimation.speed(0), from.walkAnimation.speed(), from.walkAnimation.position());
    }
}
