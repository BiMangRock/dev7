package levelzombies.client.mob;

import levelzombies.client.StoneView;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** 맞은 순간 몸이 젖혀졌다가 돌아오는 몸짓. 붉게 물드는 0.5초 동안 이어진다. */
public final class Flinch {
    private static final float TICKS = 10;
    /** 가장 많이 젖혀지는 때 (0~1) */
    private static final float PEAK = 0.16F;
    /** 불에 타는 동안에는 반 초마다 다치므로 작게 움찔한다. */
    private static final float BURNING = 0.35F;
    /** 스킬을 쓰는 동안에는 예고하는 자세가 보이게 작게 움찔한다. */
    public static final float BUSY = 0.4F;

    /** 젖혀진 정도와 비틀리는 쪽. 돌아올 때 반대로 조금 넘어가서 amount가 음수일 때도 있다. */
    public record Jolt(float amount, float side) {
        public static final Jolt NONE = new Jolt(0, 1);

        public Jolt times(float part) {
            return new Jolt(amount * part, side);
        }
    }

    private Flinch() {
    }

    public static Jolt of(LivingEntity entity, float partial) {
        if (entity.hurtTime <= 0 || entity.deathTime > 0 || StoneView.isStill(entity)) return Jolt.NONE;
        // 맞은 틱은 움찔하는 동안 바뀌지 않으므로 이것으로 맞을 때마다 다른 쪽을 고른다.
        int hit = entity.tickCount + entity.hurtTime;
        float side = (hit * 31 + entity.getId() * 17 >> 1 & 1) == 0 ? 1 : -1;
        return new Jolt(curve((TICKS - entity.hurtTime + partial) / TICKS) * (entity.isOnFire() ? BURNING : 1), side);
    }

    /** 확 젖혀지고, 천천히 돌아오면서 한 번 되튄다. */
    static float curve(float time) {
        if (time <= 0 || time >= 1) return 0;
        if (time < PEAK) return Mth.sin(time / PEAK * Mth.HALF_PI);
        float left = (time - PEAK) / (1 - PEAK);
        return (1 - left) * (1 - left) * Mth.cos(left * Mth.PI * 1.35F);
    }

    /** 몸통, 가슴, 머리, 팔꿈치가 있는 사람 모양의 뼈대. 뼈가 없으면 그 부분은 건너뛴다. */
    public static void bend(BoneModel bones, Jolt jolt) {
        float k = jolt.amount, side = jolt.side;
        if (k == 0) return;
        turn(bones, "body", 12 * k, 6 * side * k, 4 * side * k);
        turn(bones, "chest", 18 * k, 18 * side * k, 5 * side * k);
        turn(bones, "head", 28 * k, -12 * side * k, 17 * side * k);
        for (String arm : new String[]{"right_arm", "r_arm"}) turn(bones, arm, -16 * k, 0, (side > 0 ? 30 : 14) * k);
        for (String arm : new String[]{"left_arm", "l_arm"}) turn(bones, arm, -16 * k, 0, (side > 0 ? -14 : -30) * k);
        for (String fore : new String[]{"right_fore", "r_fore", "left_fore", "l_fore"}) turn(bones, fore, 24 * k, 0, 0);
    }

    private static void turn(BoneModel bones, String name, float x, float y, float z) {
        if (!bones.hasBone(name)) return;
        BoneModel.Bone bone = bones.bone(name);
        bone.rotation[0] += x;
        bone.rotation[1] += y;
        bone.rotation[2] += z;
    }

    /** 게임의 좀비 몸. 갑옷과 능력의 몸도 이 자세를 따른다. */
    public static void bend(HumanoidModel<?> model, Jolt jolt) {
        float k = jolt.amount * Mth.DEG_TO_RAD, side = jolt.side;
        if (k == 0) return;
        model.head.zRot += 13 * side * k;
        model.head.xRot -= 24 * k;
        model.head.yRot += 12 * side * k;
        model.body.yRot += 10 * side * k;
        model.rightArm.xRot += 22 * k;
        model.leftArm.xRot += 22 * k;
        model.rightArm.zRot += (side > 0 ? 30 : 12) * k;
        model.leftArm.zRot -= (side > 0 ? 12 : 30) * k;
    }
}
