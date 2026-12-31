package levelzombies.client.mob;

import levelzombies.mob.StoneSoldier;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

class StoneSoldierRenderer extends FineRenderer<StoneSoldier> {
    /** 걷는 동작 한 번에 나아가는 거리 (블록) */
    private static final float STRIDE = 17.5F / 16;
    private static final double FAR = 26;
    private static final int FAR_BOXES = 70;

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
    int boxes(StoneSoldier soldier) {
        return soldier.shape() == StoneSoldier.Shape.SOLDIER && Detail.crowdStep(soldier, away(soldier), FAR) > 0 ? FAR_BOXES : BoneModel.EVERY;
    }

    @Override
    void animate(StoneSoldier soldier, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float time = (soldier.tickCount - soldier.actionStart() + partial) / 20;
        switch (soldier.action()) {
            case STATUE -> bones.play("statue", 0, false, 1);
            case WAKE -> bones.play("wake", time, false, 1);
            default -> {
                bones.play("idle", age / 20, true, 1);
                boolean fresh = soldier.shape() == StoneSoldier.Shape.SOLDIER;
                bones.play("walk", fresh ? walk / MedusaRenderer.STEPS_PER_BLOCK / STRIDE * bones.length("walk") : walk * 0.08F, true, walkAmount);
                if (soldier.deathTime > 0) {
                    if (bones.has("break")) bones.play("break", (soldier.deathTime + partial) / 20, false, 1);
                    return;
                }
                if (soldier.action() == StoneSoldier.Action.ATTACK) bones.play("attack", time, false, Mth.clamp(time * 8, 0, 1));
                if (soldier.action() == StoneSoldier.Action.THROW) bones.play("throw", time, false, Mth.clamp(Math.min(time * 8, (bones.length("throw") - time) * 6), 0, 1));
                if (fresh) MedusaRenderer.turn(bones.bone("chest"), 0.3F, headYaw, headPitch);
                MedusaRenderer.turn(bones.bone("head"), fresh ? 0.65F : 1, headYaw, headPitch);
                Flinch.Jolt jolt = Flinch.of(soldier, partial);
                Flinch.bend(bones, soldier.action() == StoneSoldier.Action.ATTACK || soldier.action() == StoneSoldier.Action.THROW ? jolt.times(Flinch.BUSY) : jolt);
            }
        }
    }
}
