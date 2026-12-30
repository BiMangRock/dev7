package levelzombies.lord;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** 스킬을 시작한 자리와 방향. 길이는 블록이고 화면에 그리는 장면과 같은 자리를 가리킨다. */
record Frame(Vec3 origin, float yaw) {
    Vec3 front() {
        return Vec3.directionFromRotation(0, yaw);
    }

    /** 앞을 볼 때 오른쪽으로 right, 앞으로 front만큼 간 자리 */
    Vec3 at(double right, double front) {
        double sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        return origin.add(-cos * right - sin * front, 0, -sin * right + cos * front);
    }

    double right(Vec3 place) {
        Vec3 gap = place.subtract(origin);
        return -Math.cos(Math.toRadians(yaw)) * gap.x - Math.sin(Math.toRadians(yaw)) * gap.z;
    }

    double front(Vec3 place) {
        Vec3 gap = place.subtract(origin);
        return -Math.sin(Math.toRadians(yaw)) * gap.x + Math.cos(Math.toRadians(yaw)) * gap.z;
    }

    /** 0에서 1로 천천히 시작해 천천히 멈춘다. */
    static double ramp(double from, double to, double time) {
        double k = Mth.clamp((time - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }
}
