package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** [제물 소환]의 주민. 겁에 질려 비틀거리며 달아나고, 갈고리에 걸리면 엎어진 채 끌려간다. */
public final class OfferingRenderer extends FineRenderer<Villager> {
    /** 주민 모델에서 제물에게는 없는 것 */
    private static final List<String> HIDDEN = List.of("face_ok", "face_doll", "face_pray", "face_sleep", "face_joy", "cowl", "mantle", "right_arm_wh", "right_fore_wh",
            "left_arm_wh", "left_fore_wh", "blossom", "vines", "right_arm_vine", "right_fore_vine", "right_leg_vine", "right_shin_vine", "left_arm_vine", "left_fore_vine",
            "left_leg_vine", "left_shin_vine", "straw");
    /** 게임이 한 블록마다 세는 걸음 넷에, 한 바퀴에 13픽셀씩 나아간다. */
    private static final float CYCLES_PER_STEP = 4 / 13F;
    /** 갈고리에 걸려 엎어져 있는 시간(초)과 넘어지는 시간 */
    private static final double DOWN = 1.85;
    private static final double FALL = 0.3;
    private static final float FLAT = -84;

    /** 갈고리에 걸린 시각과 그때 보던 쪽. 끌려가는 동안 게임이 몸을 끌려가는 쪽으로 돌려 버리므로 적어 둔다. */
    private record Caught(double from, float yaw) {
    }

    private static final Map<Integer, Caught> CAUGHT = new HashMap<>();

    private final BoneModel bones;

    public OfferingRenderer(EntityRendererProvider.Context context) {
        super(context, 0.4F);
        bones = new BoneModel(context.getResourceManager(), "captive_villager");
    }

    /** wait초 뒤에 갈고리에 걸린다. */
    public static void hooked(LivingEntity offering, double wait) {
        CAUGHT.values().removeIf(old -> EffectScreen.now() - old.from > DOWN);
        CAUGHT.put(offering.getId(), new Caught(EffectScreen.now() + wait, offering.yBodyRot));
    }

    /** 엎어진 정도, 0에서 1 */
    private static float fallen(Villager villager) {
        Caught caught = CAUGHT.get(villager.getId());
        if (caught == null) return 0;
        double age = EffectScreen.now() - caught.from;
        return (float) Mth.clamp(Math.min(age / FALL, (DOWN - age) / FALL), 0, 1);
    }

    @Override
    BoneModel model(Villager villager) {
        return bones;
    }

    @Override
    String texture(Villager villager) {
        return "captive_villager";
    }

    @Override
    String glow(Villager villager) {
        return null;
    }

    @Override
    protected void setupRotations(Villager villager, PoseStack pose, float age, float yaw, float partial) {
        float fallen = fallen(villager);
        super.setupRotations(villager, pose, age, fallen > 0 ? Mth.rotLerp(Math.min(1, fallen * 3), yaw, CAUGHT.get(villager.getId()).yaw) : yaw, partial);
        if (fallen <= 0) return;
        pose.translate(0, 0.16 * fallen, 0.6 * fallen);
        pose.mulPose(Vector3f.XP.rotationDegrees(FLAT * fallen));
    }

    @Override
    protected float getFlipDegrees(Villager villager) {
        return 90;
    }

    @Override
    void animate(Villager villager, BoneModel model, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float fallen = fallen(villager);
        model.play("fear_a", age / 20, true, 1);
        model.play("flee", walk * CYCLES_PER_STEP % 1 * model.length("flee"), true, walkAmount * (1 - fallen));
        if (fallen > 0) model.play("drag", age / 20, true, fallen);
        for (String name : HIDDEN) model.bone(name).scale[0] = 0;
    }
}
