package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

import java.util.function.BiConsumer;

final class Nearby {
    private Nearby() {
    }

    /** 범위 안에 살아 있는 레벨업 좀비마다 한 번씩. 자신도 들어간다. */
    static void zombies(Zombie center, double range, BiConsumer<Zombie, ZombieData> action) {
        for (Zombie zombie : center.level.getEntitiesOfClass(Zombie.class, center.getBoundingBox().inflate(range))) {
            ZombieData data = ZombieData.ready(zombie);
            if (data != null && zombie.isAlive() && zombie.distanceToSqr(center) <= range * range) action.accept(zombie, data);
        }
    }
}
