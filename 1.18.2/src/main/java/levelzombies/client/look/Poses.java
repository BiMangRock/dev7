package levelzombies.client.look;

import levelzombies.client.ClientZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.fx.GrimLooks;
import levelzombies.net.ZombieSync;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;

/** 게임의 모습 그대로인 일반 좀비가 스킬을 쓸 때의 팔 자세 */
public final class Poses {
    private static final double BLEND = 0.15;

    private Poses() {
    }

    public static void apply(HumanoidModel<?> model, Entity entity) {
        if (entity instanceof Zombie zombie && Looks.replacesBody(zombie)) {
            ZombieSync info = ClientZombies.get(zombie);
            String body = info == null ? null : Looks.body(info);
            if (body != null) GrimLooks.arms(body, model);
        }
        Acts.Act act = Acts.get(entity);
        if (act == null || act.ready() <= 0) return;
        double age = EffectScreen.now() - act.start(), left = act.ready() + BLEND - age;
        float weight = (float) Mth.clamp(Math.min(age, left) / BLEND, 0, 1);
        if (weight <= 0) return;
        // 힘을 모으는 동안 조금씩 떤다.
        float shake = 0.04F * Mth.sin((float) age * 50);
        switch (act.clip()) {
            // 두 팔을 하늘로
            case "call_ready" -> {
                turn(model.rightArm, -2.7F + shake, 0, 0.35F, weight);
                turn(model.leftArm, -2.7F - shake, 0, -0.35F, weight);
                turn(model.head, -0.35F, model.head.yRot, 0, weight);
            }
            // 두 팔을 앞으로 벌려 잡아당긴다
            case "pull_ready" -> {
                float pull = 0.25F * Mth.sin((float) age * 9);
                turn(model.rightArm, -1.5F + pull, -0.45F, 0, weight);
                turn(model.leftArm, -1.5F + pull, 0.45F, 0, weight);
            }
            // 고개를 숙이고 두 팔을 내뻗은 채 달려든다
            case "rush_ready" -> {
                float swing = 0.24F * Mth.sin((float) age * 10.5F);
                turn(model.rightArm, -1.95F + swing, 0, 0.14F, weight);
                turn(model.leftArm, -1.95F - swing, 0, -0.14F, weight);
                turn(model.head, model.head.xRot + 0.2F * weight, model.head.yRot, swing * 0.3F, weight);
            }
            // 한 팔로 겨눈다
            case "aim_ready" -> {
                turn(model.rightArm, model.head.xRot - Mth.HALF_PI + shake, model.head.yRot, 0, weight);
                turn(model.leftArm, -0.4F, 0, -0.5F, weight);
            }
            default -> {
                return;
            }
        }
        model.hat.copyFrom(model.head);
    }

    private static void turn(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = Mth.lerp(weight, part.xRot, x);
        part.yRot = Mth.lerp(weight, part.yRot, y);
        part.zRot = Mth.lerp(weight, part.zRot, z);
    }
}
