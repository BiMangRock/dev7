package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

/** 장면이 놓인 자리. 장면 안의 길이는 1/16블록이고 앞이 -Z, 오른쪽이 +X다. */
final class Spot {
    static final double UNIT = 1 / 16.0;

    private Vec3 origin;
    private double forwardX;
    private double forwardZ;
    private final double scale;

    Spot(Vec3 origin, float yaw, double scale) {
        this.origin = origin;
        this.scale = scale * UNIT;
        turnTo(yaw);
    }

    private Spot(Spot other, double zoom) {
        origin = other.origin;
        forwardX = other.forwardX;
        forwardZ = other.forwardZ;
        scale = other.scale * zoom;
    }

    /** 자리와 방향은 같고 길이만 zoom배인 자리 */
    Spot zoomed(double zoom) {
        return new Spot(this, zoom);
    }

    void turnTo(float yaw) {
        double radians = Math.toRadians(yaw);
        forwardX = -Math.sin(radians);
        forwardZ = Math.cos(radians);
    }

    void moveTo(Vec3 place) {
        origin = place;
    }

    Vec3 toWorld(Vec3 local) {
        return origin.add(turn(local));
    }

    /** 방향과 크기만 바꾼다. */
    Vec3 turn(Vec3 local) {
        return new Vec3((-forwardZ * local.x - forwardX * local.z) * scale, local.y * scale, (forwardX * local.x - forwardZ * local.z) * scale);
    }

    Vec3 toLocal(Vec3 world) {
        Vec3 gap = world.subtract(origin).scale(1 / scale);
        return new Vec3(-forwardZ * gap.x + forwardX * gap.z, gap.y, -forwardX * gap.x - forwardZ * gap.z);
    }
}
