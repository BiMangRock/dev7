package levelzombies.client.mob;

import levelzombies.client.look.Grips;
import levelzombies.mob.Medusa;
import levelzombies.mob.Medusa.Action;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

/** 메두사. 체력이 줄수록 머리의 뱀이 더 많이 고개를 든다. */
class MedusaRenderer extends FineRenderer<Medusa> {
    /** 걷는 동작 한 번에 나아가는 거리 (블록) */
    private static final float STRIDE = 37 / 16F;
    /** 게임이 세는 걸음은 한 블록에 넷이다. */
    static final float STEPS_PER_BLOCK = 4;
    /** 이보다 멀면 윤곽만 그린다. */
    private static final double FAR = 28;
    private static final int FAR_BOXES = 150;

    private final BoneModel bones;

    MedusaRenderer(EntityRendererProvider.Context context) {
        super(context, 0.6F);
        bones = new BoneModel(context.getResourceManager(), "medusa");
        bones.light(context.getResourceManager(), MobModels.texture("medusa_glow"));
    }

    @Override
    BoneModel model(Medusa medusa) {
        return bones;
    }

    @Override
    String texture(Medusa medusa) {
        return "medusa";
    }

    @Override
    String glow(Medusa medusa) {
        return "medusa_glow";
    }

    @Override
    boolean isLitOnly(Medusa medusa) {
        return true;
    }

    @Override
    int boxes(Medusa medusa) {
        return Detail.step(medusa, away(medusa), FAR) > 0 ? FAR_BOXES : BoneModel.EVERY;
    }

    @Override
    void animate(Medusa medusa, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Action action = medusa.action();
        // 굳으면 동작이 멈춘다.
        float seconds = action == Action.STONED ? medusa.actionStart() / 20F : age / 20;
        String snakes = "snakes_" + medusa.awakeSnakes();
        String clip = action.clip.equals("bite") ? "bite_" + medusa.awakeSnakes() : action.clip;
        float time = (medusa.tickCount - medusa.actionStart() + partial) / 20;
        bones.play("idle", seconds, true, 1);
        bones.play(snakes, seconds, true, 1);
        float cast = 0;
        if (!clip.isEmpty() && action != Action.STONED) {
            // 시선은 준비 자세에서 그대로 이어지므로 섞지 않는다.
            float length = bones.length(clip), into = action == Action.GAZE ? 1 : time * 8, out = action == Action.GAZE_READY ? 1 : (length - time) * 6;
            cast = Mth.clamp(Math.min(into, out), 0, 1);
        }
        if (action != Action.STONED) bones.play("walk", walk / STEPS_PER_BLOCK / STRIDE * bones.length("walk"), true, walkAmount * (1 - cast));
        if (cast > 0) bones.play(clip, time, false, cast);
        if (action == Action.STONED || action == Action.MOLT) return;
        look(bones, headYaw, headPitch, 1 - 0.7F * cast);
        Grips.fill(medusa.getId(), bones);
    }

    /** 가슴과 목과 머리가 나누어 돈다. */
    static void look(BoneModel bones, float yaw, float pitch, float weight) {
        turn(bones.bone("chest"), 0.22F * weight, yaw, pitch);
        turn(bones.bone("neck"), 0.23F * weight, yaw, pitch);
        turn(bones.bone("head"), 0.55F * weight, yaw, pitch);
    }

    static void turn(BoneModel.Bone bone, float share, float yaw, float pitch) {
        bone.rotation[0] -= pitch * share;
        bone.rotation[1] -= yaw * share;
    }
}
