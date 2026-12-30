package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;

final class Nearby {
    private Nearby() {
    }

    /** 범위 안에 살아 있는 레벨업 좀비마다 한 번씩. 자신도 들어간다. */
    static void zombies(Entity center, double range, BiConsumer<Zombie, ZombieData> action) {
        for (Zombie zombie : center.level().getEntitiesOfClass(Zombie.class, center.getBoundingBox().inflate(range))) {
            ZombieData data = ZombieData.ready(zombie);
            if (data != null && zombie.isAlive() && zombie.distanceToSqr(center) <= range * range) action.accept(zombie, data);
        }
    }

    static List<LivingEntity> foes(Zombie zombie, Vec3 center, double range) {
        return zombie.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
                victim -> victim.isAlive() && Sides.isFoe(victim) && victim.distanceToSqr(center) <= range * range);
    }
}
