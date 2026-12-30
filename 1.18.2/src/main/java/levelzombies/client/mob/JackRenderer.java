package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.jack.HardJack;
import levelzombies.jack.Jack;
import levelzombies.jack.Jack.Action;
import levelzombies.jack.Jack.Skin;
import levelzombies.jack.JackProp;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/** 이지 잭, 하드 잭, 분신, 거대 잭. 동작이 바뀌면 앞 자세에서 새 자세로 잠깐 섞어 이어 간다. */
class JackRenderer extends FineRenderer<Jack> {
    private static final float BLEND = 0.26F;
    private static final float GIANT = 2.8F;
    private static final float BALL = 2.19F;
    /** 거대 잭이 나오는 상자. 설치하는 상자보다 이만큼 크다. */
    private static final float BOX = 4.4F;
    private static final float LID = -112;
    private static final float DROP_HEIGHT = 16;

    /** 마지막으로 그린 자세와, 동작이 바뀐 순간의 자세 */
    private static final class Memory {
        private Action action = Action.NONE;
        private float changed = -100;
        private Skin skin;
        private float[] last;
        private float[] from;
    }

    private final BoneModel jack;
    private final BoneModel hard;
    private final BoneModel giant;
    private final Map<Jack, Memory> memories = new WeakHashMap<>();

    JackRenderer(EntityRendererProvider.Context context) {
        super(context, 0.6F);
        jack = new BoneModel(context.getResourceManager(), "jack");
        hard = new BoneModel(context.getResourceManager(), "jack_hard");
        giant = new BoneModel(context.getResourceManager(), "jack_giant");
    }

    @Override
    BoneModel model(Jack entity) {
        return entity.skin() == Skin.GIANT ? giant : entity.skin() == Skin.HARD ? hard : jack;
    }

    @Override
    String texture(Jack entity) {
        return entity.skin().texture;
    }

    @Override
    String glow(Jack entity) {
        return entity.skin().texture + "_glow";
    }

    @Override
    protected void scale(Jack entity, PoseStack pose, float partial) {
        super.scale(entity, pose, partial);
        float size = entity.isGiant() ? GIANT : entity.skin() == Skin.HARD ? HardJack.SIZE : entity.isGrown() ? Jack.GROWN_SIZE : 1;
        pose.scale(size, size, size);
    }

    // ---- 자세 ----

    @Override
    void animate(Jack entity, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Action action = entity.action();
        float time = (entity.tickCount - entity.actionStart() + partial) / 20;
        if (entity.deathTime > 0) {
            bones.play(entity.isGiant() ? "idle" : "tired", (entity.deathTime + partial) / 20, false, 1);
        } else {
            // 광폭화한 잭은 가만히 있지 못한다.
            boolean mad = entity.skin() == Skin.MAD;
            bones.play(mad ? "mad" : "idle", age / 20, true, 1);
            if (!entity.isGiant() && action != Action.BALL) bones.play("walk", walk * 0.09F, true, walkAmount);
            if (!action.clip.isEmpty()) bones.play(action.clip, time, action.loops, 1);
        }
        Memory memory = memories.computeIfAbsent(entity, key -> new Memory());
        float now = entity.tickCount + partial;
        if (memory.skin != entity.skin()) {
            // 모델이 바뀌면 이어 붙일 자세가 없다.
            if (memory.skin == null || memory.last == null || memory.last.length != bones.bones().size() * 9) memory.last = memory.from = null;
            memory.skin = entity.skin();
        }
        if (memory.action != action) {
            memory.action = action;
            memory.changed = now;
            memory.from = memory.last == null || action == Action.APPEAR || action == Action.POP ? null : memory.last.clone();
        }
        float part = (now - memory.changed) / 20 / BLEND;
        if (memory.from != null && part < 1 && part >= 0) bones.pullBack(memory.from, 1 - part * part * (3 - 2 * part));
        memory.last = bones.save(memory.last);
        if (entity.isGiant() || action == Action.SPIN || action == Action.TIRED || action == Action.VANISH || action == Action.APPEAR) return;
        BoneModel.Bone head = bones.bone("head");
        head.rotation[0] -= headPitch * 0.6F;
        head.rotation[1] -= headYaw * 0.7F;
    }

    // ---- 그리기 ----

    @Override
    public void render(Jack entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Action action = entity.action();
        float age = entity.tickCount - entity.actionStart() + partial;
        if (action == Action.BOX_DROP || action == Action.BOX_SHAKE || entity.isGiant()) box(entity, action, age, partial, pose, buffers, light);
        if (action.isHidden()) return;
        pose.pushPose();
        if (action == Action.BALL) {
            pose.pushPose();
            pose.translate(0, BALL / 2, 0);
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)));
            pose.mulPose(Vector3f.XP.rotationDegrees(-age * 38));
            pose.translate(0, -BALL / 2, 0);
            PropModels.draw("jack_ball", "jack_ball", pose, buffers, light);
            pose.popPose();
            pose.translate(0, BALL - 0.05, 0);
        }
        super.render(entity, yaw, partial, pose, buffers, light);
        if (action == Action.CARDS && age < 22) fan(entity, age, pose, buffers, light, partial);
        pose.popPose();
        if (action == Action.JUGGLE) juggle(entity, age, partial, pose, buffers, light);
    }

    /** 커다란 깜짝 상자. 떨어지고, 덜컹거리고, 뚜껑이 열린다. */
    private static void box(Jack entity, Action action, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel bones = Models.get("jack_trickbox");
        bones.reset();
        bones.play("still", 0, false, 1);
        float open = entity.isGiant() ? action == Action.POP ? Mth.clamp(age / 3, 0, 1) : 1 : 0;
        bones.bone("lid").rotation[0] = LID * open;
        bones.bone("crank").rotation[0] = open < 1 ? age * 14 : 0;
        pose.pushPose();
        if (action == Action.BOX_DROP) {
            float part = Mth.clamp(age / Action.BOX_DROP.ticks, 0, 1);
            pose.translate(0, DROP_HEIGHT * (1 - part * part), 0);
        }
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)));
        if (action == Action.BOX_SHAKE) pose.mulPose(Vector3f.ZP.rotationDegrees(Mth.sin(age * 2.6F) * age * 0.05F));
        pose.scale(0.5F * BOX, 0.5F * BOX, 0.5F * BOX);
        PropModels.draw("jack_trickbox", "jack_trickbox_gift", pose, buffers, light);
        pose.popPose();
    }

    /** 머리 앞에서 도는 포션 다섯 개. 던질 색이 미리 보인다. */
    private static void juggle(Jack entity, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)));
        float grown = Math.min(1, age / 5);
        for (int i = 0; i < Jack.POTIONS; i++) {
            float turn = (age / 24 + (float) i / Jack.POTIONS) % 1, up = Mth.sin(turn * Mth.PI);
            pose.pushPose();
            pose.translate(Mth.cos(turn * Mth.PI) * 0.75, 1.35 + up * 1.7, -0.75);
            pose.mulPose(Vector3f.ZP.rotationDegrees(age * 16 + i * 72));
            pose.scale(0.7F * grown, 0.7F * grown, 0.7F * grown);
            pose.translate(0, -0.55, 0);
            BoneModel bones = Models.get("jack_potion");
            bones.reset();
            PropModels.draw("jack_potion", entity.juggled(i).texture(), pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** 던지기 전에 손에서 펼쳐지는 카드 */
    private static void fan(Jack entity, float age, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        float spread = Mth.clamp((age - 6) / 6, 0, 1);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)));
        pose.translate(0.1, 1.15, -0.65);
        for (int i = 0; i < 7; i++) {
            pose.pushPose();
            pose.translate(0, 0, -i * 0.012);
            pose.mulPose(Vector3f.ZP.rotationDegrees((i - 3) * 14 * spread));
            pose.scale(0.42F, 0.42F, 0.42F);
            BoneModel bones = Models.get("jack_card");
            bones.reset();
            PropModels.draw("jack_card", i % 2 == 0 ? "jack_card_heart" : "jack_card_spade", pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** 거울 속에 비친 하드 잭. 납작하게 눌러 유리면에 그린다. */
    static void reflection(BoneModel bones, float seconds, PoseStack pose, MultiBufferSource buffers) {
        bones.reset();
        bones.play("idle", seconds, true, 1);
        pose.pushPose();
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.translate(0, -1.5, 0);
        bones.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture("jack_hard"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.8F, 0.8F, 0.95F, 1);
        pose.popPose();
    }

    /** 모델 하나에 그림이 여럿인 소품을 그린다. 지금 자세 그대로 빛나는 부분까지 그린다. */
    static final class PropModels {
        private PropModels() {
        }

        static void draw(String model, String texture, PoseStack pose, MultiBufferSource buffers, int light) {
            BoneModel bones = Models.get(model);
            pose.pushPose();
            pose.scale(-1, -1, 1);
            pose.translate(0, -1.5, 0);
            bones.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(texture))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            bones.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(texture + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            pose.popPose();
        }
    }
}
