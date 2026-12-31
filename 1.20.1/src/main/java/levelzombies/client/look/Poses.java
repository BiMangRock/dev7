package levelzombies.client.look;

import levelzombies.client.ClientZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.nemesis.Marks;
import levelzombies.net.NemesisSync;
import levelzombies.client.fx.GrimLooks;
import levelzombies.net.ZombieSync;
import levelzombies.client.mob.Flinch;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;

/** 게임의 모습 그대로인 일반 좀비가 스킬을 쓰거나 맞을 때의 자세 */
public final class Poses {
    private static final double BLEND = 0.15;

    private Poses() {
    }

    /** 숙적은 검을 앞으로 겨누고, 부하는 횃불을 든다. */
    private static void stance(HumanoidModel<?> model, Entity entity) {
        NemesisSync mark = Marks.get(entity);
        if (mark == null || mark.stage() == 0 && !mark.gang()) return;
        float t = (float) (EffectScreen.now() % 3600), swing = model.attackTime > 0 ? Mth.sin(model.attackTime * Mth.PI) : 0;
        if (mark.gang()) {
            turn(model.rightArm, -2.1F + 0.06F * Mth.sin(t * 3 + entity.getId()), 0, 0.15F, 1 - swing);
            return;
        }
        turn(model.rightArm, -0.95F + 0.05F * Mth.sin(t * Mth.PI) - 1.5F * swing, 0.15F, 0.12F, 1);
        turn(model.leftArm, -0.5F - 0.06F * Mth.sin(t * Mth.PI), 0, -0.22F, 1);
    }

    /** age는 게임이 모델에 넘기는, 틱 사이까지 센 나이다. */
    public static void apply(HumanoidModel<?> model, LivingEntity entity, float age) {
        // 게임이 매번 되돌리지 않는 각도
        model.head.zRot = 0;
        float weight = skill(model, entity);
        Flinch.bend(model, Flinch.of(entity, age - entity.tickCount).times(Mth.lerp(weight, 1, Flinch.BUSY)));
        model.hat.copyFrom(model.head);
    }

    /** 스킬의 자세를 취하고, 얼마나 취했는지(0~1) 돌려준다. */
    private static float skill(HumanoidModel<?> model, Entity entity) {
        stance(model, entity);
        if (entity instanceof Zombie zombie && Looks.replacesBody(zombie)) {
            ZombieSync info = ClientZombies.get(zombie);
            String body = info == null ? null : Looks.body(info);
            if (body != null) GrimLooks.arms(body, model);
        }
        Acts.Act act = Acts.get(entity);
        if (act == null || act.ready() <= 0) return 0;
        double age = EffectScreen.now() - act.start(), left = act.ready() + BLEND - age;
        float weight = (float) Mth.clamp(Math.min(age, left) / BLEND, 0, 1);
        if (weight <= 0) return 0;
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
            // 숙적이 붉은 검을 머리 위로 치켜든다
            case "sword_ready" -> {
                turn(model.rightArm, -2.9F + shake, 0, 0.1F, weight);
                turn(model.leftArm, -2.3F - shake, 0, -0.15F, weight);
                turn(model.head, -0.2F, model.head.yRot, 0, weight);
            }
            // 땅에 박힌 검을 뽑으려고 애쓴다
            case "stuck_ready" -> {
                turn(model.rightArm, -0.55F + shake * 2, 0, 0.1F, weight);
                turn(model.leftArm, -0.6F + shake * 2, 0.3F, 0, weight);
                turn(model.head, 0.35F, model.head.yRot, 0, weight);
            }
            // 한 팔로 겨눈다
            case "aim_ready" -> {
                turn(model.rightArm, model.head.xRot - Mth.HALF_PI + shake, model.head.yRot, 0, weight);
                turn(model.leftArm, -0.4F, 0, -0.5F, weight);
            }
            default -> {
                return 0;
            }
        }
        return weight;
    }

    private static void turn(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = Mth.lerp(weight, part.xRot, x);
        part.yRot = Mth.lerp(weight, part.yRot, y);
        part.zRot = Mth.lerp(weight, part.zRot, z);
    }
}
