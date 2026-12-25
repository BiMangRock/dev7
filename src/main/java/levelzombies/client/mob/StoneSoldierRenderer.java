package levelzombies.client.mob;

import levelzombies.mob.StoneSoldier;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

class StoneSoldierRenderer extends FineRenderer<StoneSoldier> {
    private final Map<StoneSoldier.Shape, BoneModel> models = new EnumMap<>(StoneSoldier.Shape.class);

    StoneSoldierRenderer(EntityRendererProvider.Context context) {
        super(context, 0.6F);
        for (StoneSoldier.Shape shape : StoneSoldier.Shape.values()) models.put(shape, new BoneModel(context.getResourceManager(), shape.model));
    }

    @Override
    BoneModel model(StoneSoldier soldier) {
        return models.get(soldier.shape());
    }

    @Override
    String texture(StoneSoldier soldier) {
        return soldier.shape().model;
    }

    @Override
    String glow(StoneSoldier soldier) {
        return soldier.action() == StoneSoldier.Action.STATUE ? null : soldier.shape().model + "_glow";
    }

    @Override
    void animate(StoneSoldier soldier, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float time = (soldier.tickCount - soldier.actionStart() + partial) / 20;
        switch (soldier.action()) {
            case STATUE -> bones.play("statue", 0, false, 1);
            case WAKE -> bones.play("wake", time, false, 1);
            default -> {
                bones.play("idle", age / 20, true, 1);
                bones.play("walk", walk * 0.08F, true, walkAmount);
                if (soldier.deathTime > 0) {
                    if (bones.has("break")) bones.play("break", (soldier.deathTime + partial) / 20, false, 1);
                    return;
                }
                if (soldier.action() == StoneSoldier.Action.ATTACK) bones.play("attack", time, false, Mth.clamp(time * 8, 0, 1));
                BoneModel.Bone head = bones.bone("head");
                head.rotation[0] -= headPitch;
                head.rotation[1] -= headYaw;
            }
        }
    }
}
