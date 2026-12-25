package levelzombies.client.myth;

import levelzombies.client.fx.EffectScreen;
import levelzombies.myth.MythWeapon;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** 스킬을 쓰는 플레이어의 팔 동작 */
public final class Poses {
    /** 각도는 도. 큰 손의 X, Z와 반대 손의 X */
    public enum Act {
        /** 검을 하늘로 치켜든다. */
        RAISE(-120, 8, 20),
        /** 낫이나 지팡이를 땅에 짚는다. */
        PLANT(-42, 0, -36),
        /** 앞으로 뻗는다. */
        THRUST(-90, 0, 15),
        /** 피리를 분다. */
        PIPE(-105, -25, -95);

        private final float main;
        private final float roll;
        private final float other;

        Act(float main, float roll, float other) {
            this.main = main;
            this.roll = roll;
            this.other = other;
        }
    }

    private record Doing(Act act, double from, double to) {
    }

    private static final double BLEND = 0.18;
    private static final Map<Integer, Doing> DOING = new HashMap<>();

    private Poses() {
    }

    public static void play(int entity, Act act, double delay, double seconds) {
        double now = EffectScreen.now();
        DOING.put(entity, new Doing(act, now + delay, now + delay + seconds));
    }

    public static void clear() {
        DOING.clear();
    }

    public static void apply(HumanoidModel<?> model, LivingEntity entity) {
        Doing doing = DOING.get(entity.getId());
        double now = EffectScreen.now();
        if (doing != null && now < doing.to) {
            if (now >= doing.from) bend(model, entity, doing.act, (float) Mth.clamp(Math.min(now - doing.from, doing.to - now) / BLEND, 0, 1));
            return;
        }
        if (doing != null) DOING.remove(entity.getId());
        // 우클릭을 누르고 있는 동안 힘을 모은다.
        if (entity.isUsingItem() && entity.getUseItem().getItem() instanceof MythWeapon.Blade) {
            bend(model, entity, Act.RAISE, Mth.clamp(entity.getTicksUsingItem() / 6F, 0, 1) * 0.6F);
        }
    }

    private static void bend(HumanoidModel<?> model, LivingEntity entity, Act act, float weight) {
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
        int side = right ? 1 : -1;
        main.xRot = Mth.lerp(weight, main.xRot, act.main * Mth.DEG_TO_RAD);
        main.yRot = Mth.lerp(weight, main.yRot, 0);
        main.zRot = Mth.lerp(weight, main.zRot, side * act.roll * Mth.DEG_TO_RAD);
        other.xRot = Mth.lerp(weight, other.xRot, act.other * Mth.DEG_TO_RAD);
    }
}
