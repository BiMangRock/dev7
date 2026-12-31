package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 게임의 좀비 몸을 대신하는 모델. 팔다리와 머리는 게임의 뼈를 따라가고, 거기 달린 독샘이나 망토는 스스로 움직인다.
 * 좀비는 한꺼번에 많이 나오므로 조각을 미리 굳혀 두고, 멀거나 많으면 윤곽을 이루는 조각만 남긴다.
 */
public final class Costume {
    private static final List<String> BODY = List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");
    /** 멀어지는 단계마다 남기는 상자의 수 */
    private static final int[] BOXES = {BoneModel.EVERY, 84, 26};
    /** 간단해지는 거리 (블록) */
    public static final double[] AWAY = {9, 18};
    /** 모든 단계의 상자를 그린다. */
    public static final int WHOLE = Integer.MAX_VALUE;
    /** 크기가 게임의 상태를 따르는 뼈의 이름 앞부분: 적응의 판, 사망 선고의 모래와 낫 */
    private static final String[] LIVELY = {"pl", "sand", "scythe"};
    private static final float LIFT = 0.25F;
    private static final Map<String, Costume> ALL = new HashMap<>();

    private record Lump(String root, BoneModel.Bone bone, Flora.Shape shape) {
    }

    private record Placed(Flora.Shape shape, float[] matrix, float[] normal) {
    }

    private final String name;
    private final BoneModel bones;
    @SuppressWarnings("unchecked")
    private final List<Lump>[] lumps = new List[BOXES.length];
    private final RenderType skin;
    private final RenderType glow;

    private Costume(String name, boolean extras, int stage) {
        this.name = name;
        // 드라운드와 주민 좀비는 제 몸 위에 장식만 걸친다.
        bones = new BoneModel(Minecraft.getInstance().getResourceManager(), name, box -> !extras || !BODY.contains(box), stage);
        skin = RenderType.entityCutoutNoCull(MobModels.texture(name));
        glow = RenderType.eyes(MobModels.texture(name + "_glow"));
    }

    /** extras면 몸은 빼고 달린 장식만 */
    public static Costume of(String name, boolean extras) {
        return of(name, extras, WHOLE);
    }

    /** stage보다 높은 단계에서야 돋는 상자는 뺀다. */
    public static Costume of(String name, boolean extras, int stage) {
        return ALL.computeIfAbsent((extras ? name + "+" : name) + (stage == WHOLE ? "" : ":" + stage), key -> new Costume(name, extras, stage));
    }

    private static boolean isLively(String bone) {
        for (String start : LIVELY) if (bone.startsWith(start)) return true;
        return false;
    }

    static void clear() {
        ALL.clear();
    }

    /** 가까이에서만 장식이 움직이므로, 먼 모습은 팔다리마다 한 덩어리로 굳힌다. */
    private List<Lump> bake(int step) {
        List<Lump> made = new ArrayList<>();
        Set<BoneModel.Bone> moving = step == 0 ? bones.moving(Costume::isLively) : bones.roots();
        bones.keepingPose(() -> {
            for (BoneModel.Bone bone : moving) {
                BoneModel.Bone root = bone;
                while (root.parent != null) root = root.parent;
                String part = bones.nameOf(root);
                made.add(new Lump(part, bone, Flora.freeze(buffer -> bones.renderStill(bone, moving, BOXES[step], buffer), name)));
            }
        });
        return made;
    }

    /** attach는 뼈 이름을 받아 pose를 게임의 그 뼈로 옮긴다. act는 늘 하는 동작 위에 덮는 자세다. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int step, double time, Consumer<String> attach, Consumer<BoneModel> act) {
        if (lumps[step] == null) lumps[step] = bake(step);
        bones.reset();
        if (step == 0 && bones.has("loop")) bones.play("loop", (float) (time % 3600), true, 1);
        if (step == 0) act.accept(bones);
        List<Placed> placed = new ArrayList<>(lumps[step].size());
        for (String part : BODY) {
            pose.pushPose();
            attach.accept(part);
            pose.translate(0, 1.5, 0);
            for (Lump lump : lumps[step]) {
                if (!lump.root.equals(part)) continue;
                pose.pushPose();
                lump.bone.follow(pose);
                placed.add(new Placed(lump.shape, Flora.store(pose.last().pose()), Flora.store(pose.last().normal())));
                pose.popPose();
            }
            pose.popPose();
        }
        VertexConsumer solid = buffers.getBuffer(skin);
        for (Placed one : placed) Flora.draw(one.shape, one.matrix, one.normal, light, 0xFFFFFF, overlay, solid, false, LIFT);
        VertexConsumer lit = buffers.getBuffer(glow);
        for (Placed one : placed) Flora.draw(one.shape, one.matrix, one.normal, LightTexture.FULL_BRIGHT, 0xFFFFFF, OverlayTexture.NO_OVERLAY, lit, true, 0);
    }
}
