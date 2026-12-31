package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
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

    /** 그 자리에서 range블록 안의 살아 있는 레벨업 좀비마다 한 번씩 */
    static void zombies(Level level, Vec3 center, double range, BiConsumer<Zombie, ZombieData> action) {
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, new AABB(center, center).inflate(range))) {
            ZombieData data = ZombieData.ready(zombie);
            if (data != null && zombie.isAlive() && zombie.distanceToSqr(center) <= range * range) action.accept(zombie, data);
        }
    }

    /** 멀어져서 내려갔다가 다시 올라온 좀비는 새 개체이다. 찾지 못하면 그대로 돌려준다. */
    static Zombie again(Zombie zombie) {
        if (!zombie.isRemoved() || zombie.getServer() == null) return zombie;
        for (ServerLevel level : zombie.getServer().getAllLevels()) {
            if (level.getEntity(zombie.getUUID()) instanceof Zombie same) return same;
        }
        return zombie;
    }

    static List<LivingEntity> foes(Zombie zombie, Vec3 center, double range) {
        return zombie.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
                victim -> victim.isAlive() && Sides.isFoe(victim) && victim.distanceToSqr(center) <= range * range);
    }
}
