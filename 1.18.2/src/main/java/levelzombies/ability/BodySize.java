package levelzombies.ability;

import levelzombies.data.ZombieData;
import levelzombies.lord.DeadLord;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * 커진 몸의 크기. 보이는 크기와 맞는 범위에만 쓰고,
 * 걷기와 벽에 부딪히는 크기는 바꾸지 않아서 문을 지나갈 수 있다.
 */
public final class BodySize {
    /** 가장 크게 커진 몸(거대한 1.5 x 티탄 1.3)과 망자의 군주가 원래 상자보다 커지는 길이보다 큰 값 */
    public static final double MAX_GROWTH = 4.2;

    private BodySize() {
    }

    public static float scale(Entity entity) {
        ZombieData data = ZombieData.get(entity);
        return data == null ? 1 : data.bodyScale();
    }

    /** 맞는 상자가 원래보다 큰가 */
    public static boolean isGrown(Entity entity) {
        return entity instanceof DeadLord || scale(entity) > 1;
    }

    /** 공격에 맞는 상자. 발을 기준으로 커진다. */
    public static AABB hitBox(Entity entity) {
        if (entity instanceof DeadLord lord) return lord.hitBox();
        AABB box = entity.getBoundingBox();
        float scale = scale(entity);
        if (scale == 1) return box;
        double side = box.getXsize() * (scale - 1) / 2;
        return new AABB(box.minX - side, box.minY, box.minZ - side,
                box.maxX + side, box.minY + box.getYsize() * scale, box.maxZ + side);
    }
}
