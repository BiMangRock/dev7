package levelzombies.client.mob;

import net.minecraft.world.phys.Vec3;

/** 뼈의 방향을 나타내는 사원수. 좌표는 Y가 위, 앞이 -Z다. */
public record Turn(double x, double y, double z, double w) {
    static final Turn NONE = new Turn(0, 0, 0, 1);

    private static Turn about(int axis, double angle) {
        double sin = Math.sin(angle / 2);
        return new Turn(axis == 0 ? sin : 0, axis == 1 ? sin : 0, axis == 2 ? sin : 0, Math.cos(angle / 2));
    }

    /** 길이가 1인 축 둘레로 angle(라디안)만큼 돈다. */
    public static Turn around(Vec3 axis, double angle) {
        double sin = Math.sin(angle / 2);
        return new Turn(axis.x * sin, axis.y * sin, axis.z * sin, Math.cos(angle / 2));
    }

    /** 뼈의 기울기(도)를 그리는 순서대로 합친다. */
    static Turn bone(double x, double y, double z) {
        return about(2, Math.toRadians(z)).then(about(1, Math.toRadians(y))).then(about(0, Math.toRadians(x)));
    }

    /** 옆으로 yaw, 위로 pitch만큼 본다(도). 기울어지지 않는다. */
    static Turn look(double yaw, double pitch) {
        return about(1, Math.toRadians(yaw)).then(about(0, Math.toRadians(pitch)));
    }

    /** from을 to 쪽으로 돌리는 가장 짧은 회전. 둘 다 길이가 1이다. */
    static Turn between(Vec3 from, Vec3 to) {
        double dot = from.dot(to);
        if (dot < -0.9999) return about(1, Math.PI);
        Vec3 axis = from.cross(to);
        return new Turn(axis.x, axis.y, axis.z, 1 + dot).unit();
    }

    /** 이 방향에서 다시 next만큼 돈다. */
    public Turn then(Turn next) {
        return new Turn(w * next.x + x * next.w + y * next.z - z * next.y, w * next.y - x * next.z + y * next.w + z * next.x,
                w * next.z + x * next.y - y * next.x + z * next.w, w * next.w - x * next.x - y * next.y - z * next.z);
    }

    Turn back() {
        return new Turn(-x, -y, -z, w);
    }

    private Turn unit() {
        double length = Math.sqrt(x * x + y * y + z * z + w * w);
        return new Turn(x / length, y / length, z / length, w / length);
    }

    /** 두 방향 사이의 각도(라디안) */
    double gap(Turn other) {
        return 2 * Math.acos(Math.min(1, Math.abs(x * other.x + y * other.y + z * other.z + w * other.w)));
    }

    Turn toward(Turn other, double part) {
        double dot = x * other.x + y * other.y + z * other.z + w * other.w;
        double sign = dot < 0 ? -1 : 1;
        double angle = Math.acos(Math.min(1, Math.abs(dot)));
        double sin = Math.sin(angle);
        double a = sin < 1.0E-5 ? 1 - part : Math.sin((1 - part) * angle) / sin;
        double b = (sin < 1.0E-5 ? part : Math.sin(part * angle) / sin) * sign;
        return new Turn(x * a + other.x * b, y * a + other.y * b, z * a + other.z * b, w * a + other.w * b).unit();
    }

    Vec3 apply(Vec3 way) {
        Turn turned = then(new Turn(way.x, way.y, way.z, 0)).then(back());
        return new Vec3(turned.x, turned.y, turned.z);
    }

    /** 뼈에 적을 기울기(도) */
    public void write(BoneModel.Bone bone) {
        double side = Math.max(-1, Math.min(1, 2 * (w * y - x * z)));
        bone.rotation[0] = (float) Math.toDegrees(Math.atan2(2 * (y * z + w * x), 1 - 2 * (x * x + y * y))) - bone.rest(0);
        bone.rotation[1] = (float) Math.toDegrees(Math.asin(side)) - bone.rest(1);
        bone.rotation[2] = (float) Math.toDegrees(Math.atan2(2 * (x * y + w * z), 1 - 2 * (y * y + z * z))) - bone.rest(2);
    }

    static Turn read(BoneModel.Bone bone) {
        return bone(bone.rest(0) + bone.rotation[0], bone.rest(1) + bone.rotation[1], bone.rest(2) + bone.rotation[2]);
    }
}
