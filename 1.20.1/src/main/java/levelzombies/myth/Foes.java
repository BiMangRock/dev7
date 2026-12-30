package levelzombies.myth;

import levelzombies.mob.Chloris;
import levelzombies.mob.Medusa;
import levelzombies.relic.Friend;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** 신화 무기의 스킬이 노리는 상대. 다른 플레이어와 가축은 다치지 않는다. */
public final class Foes {
    private Foes() {
    }

    public static boolean isFoe(Player player, Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity instanceof Revenant || entity instanceof Friend) return false;
        return entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() == player && !mob.isAlliedTo(player);
    }

    /** 가까운 순서로 */
    public static List<LivingEntity> around(Player player, Vec3 center, double range) {
        List<LivingEntity> found = player.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(range),
                entity -> isFoe(player, entity) && middle(entity).distanceToSqr(center) <= range * range);
        found.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)));
        return found;
    }

    /** 바라보는 쪽의 부채꼴. halfAngle은 한쪽 각도 */
    public static List<LivingEntity> inFront(Player player, double range, double halfAngle) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        double limit = Math.cos(Math.toRadians(halfAngle));
        List<LivingEntity> found = around(player, player.position().add(0, player.getBbHeight() / 2, 0), range);
        found.removeIf(foe -> {
            Vec3 gap = foe.position().subtract(player.position()).multiply(1, 0, 1);
            return gap.lengthSqr() > 0.4 && gap.normalize().dot(look) < limit;
        });
        return found;
    }

    public static Vec3 middle(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() / 2, 0);
    }

    /** 오래 묶거나 돌로 만들 수 없는 상대 */
    public static boolean isBoss(LivingEntity entity) {
        return entity instanceof Medusa || entity instanceof Chloris || !entity.canChangeDimensions();
    }
}
