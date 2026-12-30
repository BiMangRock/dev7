package levelzombies.client.look;

import levelzombies.client.mob.BoneModel;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** 장면이 특수 좀비의 손이나 눈의 지금 자리를 알아내는 곳. 몸을 그릴 때 자세를 재어 두면 그 뒤에 그리는 이펙트가 쓴다. */
public final class Grips {
    private record Point(String bone, Vec3 rest) {
    }

    private static final Map<Integer, Map<Point, Vec3>> PLACES = new HashMap<>();

    private Grips() {
    }

    /**
     * 몸이 향한 쪽이 앞(-Z)이고 발밑이 0인 모델 좌표다. 아직 그린 적이 없으면 otherwise
     *
     * @param rest 가만히 선 모델에서의 자리
     */
    public static Vec3 of(int entity, String bone, Vec3 rest, Vec3 otherwise) {
        Map<Point, Vec3> places = PLACES.computeIfAbsent(entity, id -> new HashMap<>());
        Vec3 now = places.putIfAbsent(new Point(bone, rest), otherwise);
        return now == null ? otherwise : now;
    }

    /** 방금 그린 자세에서 물어본 자리를 잰다. */
    public static void fill(int entity, BoneModel bones) {
        Map<Point, Vec3> places = PLACES.get(entity);
        if (places != null) places.replaceAll((point, old) -> bones.hasBone(point.bone) ? bones.place(point.bone, point.rest) : old);
    }

    static void forget(int entity) {
        PLACES.remove(entity);
    }

    static void clear() {
        PLACES.clear();
    }
}
