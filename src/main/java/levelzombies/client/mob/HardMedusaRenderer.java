package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.Medusa.Action;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

class HardMedusaRenderer extends FineRenderer<HardMedusa> {
    private final BoneModel bones;

    HardMedusaRenderer(EntityRendererProvider.Context context) {
        super(context, 0.9F);
        bones = new BoneModel(context.getResourceManager(), "medusa_hard");
    }

    @Override
    BoneModel model(HardMedusa medusa) {
        return bones;
    }

    @Override
    String texture(HardMedusa medusa) {
        return medusa.action() == Action.STONED ? "medusa_hard_stone" : "medusa_hard";
    }

    @Override
    String glow(HardMedusa medusa) {
        return medusa.action() == Action.STONED ? null : "medusa_hard_glow";
    }

    @Override
    void animate(HardMedusa medusa, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Action action = medusa.action();
        float time = (medusa.tickCount - medusa.actionStart() + partial) / 20;
        bones.play("idle", age / 20, true, 1);
        bones.play("walk", walk * 0.07F, true, walkAmount);
        float claw = (medusa.tickCount - medusa.clawStart + partial) / 20;
        if (claw < bones.length("claw")) bones.play("claw", claw, false, Mth.clamp(claw * 8, 0, 1));
        float weight = Mth.clamp(time * 6, 0, 1);
        switch (action) {
            case GAZE_READY -> bones.play("gaze", time, false, weight);
            // 준비 2초에서 그대로 이어진다.
            case GAZE -> bones.play("gaze", 2 + time, false, 1);
            case SHUT -> bones.play("shut", time, false, weight);
            case STONED -> bones.play("stone", 0, false, 1);
            case BITE -> bones.play("bite", time, false, weight);
            case SHED -> bones.play("shed", time, false, weight);
            case BALD, MOLT -> bones.play("bald", time, true, weight);
            case RELEASE -> bones.play("release", time, false, weight);
            case RISE -> bones.play("rise", time, false, 1);
            default -> {
            }
        }
        // 떨어져 나간 뱀은 크기를 0으로 해서 숨기면 그루터기가 드러난다.
        for (int i = 0; i < HardMedusa.HEADS; i++) {
            float size = medusa.hairSize(i, partial);
            float[] scale = bones.bone("h" + i).scale;
            scale[0] = scale[1] = scale[2] = size;
        }
        if (action == Action.STONED || action == Action.BALD || action == Action.MOLT || action == Action.RISE) return;
        BoneModel.Bone head = bones.bone("head");
        head.rotation[0] -= headPitch;
        head.rotation[1] -= headYaw;
    }

    @Override
    public void render(HardMedusa medusa, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(medusa, yaw, partial, pose, buffers, light);
        MedusaRenderer.gaze(medusa, partial, pose, buffers, 2.1F);
    }
}
