package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.grove.RootHammer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 조각이 수백 개인데 움직이는 뼈는 몇 안 되는 모델. 함께 움직이는 조각을 뼈마다 한 덩어리로 굳혀 두고, 보이지 않는 면은 아예 뺀다.
 * 멀리서 쓸 간단한 모양도 함께 굳힌다.
 */
public final class Baked {
    /** 멀어지는 단계마다 남기는 상자의 수 */
    private static final int[] BOXES = {BoneModel.EVERY, 170, 64};
    /** 간단해지는 거리 (블록) */
    public static final double[] AWAY = {16, 32};
    /** 하얀 도자기의 옆면이 잿빛으로 죽지 않게 빛을 위에서 더 받는다. */
    private static final float LIFT = 0.45F;
    private static final Map<String, Baked> ALL = new HashMap<>();

    private record Lump(BoneModel.Bone bone, Flora.Shape[] shapes) {
    }

    private record Placed(Flora.Shape shape, float[] matrix, float[] normal) {
    }

    private final String name;
    final BoneModel bones;
    private final Set<BoneModel.Bone> moving;
    private final boolean[] baked = new boolean[BOXES.length];
    private final List<Lump> lumps = new ArrayList<>();

    private Baked(String name) {
        this.name = name;
        bones = Models.get(name);
        // 망치의 lv2~lv5처럼 통째로 감추는 뼈도 따로 굳힌다.
        moving = bones.moving(bone -> bone.matches("lv\\d"));
        for (BoneModel.Bone bone : moving) lumps.add(new Lump(bone, new Flora.Shape[BOXES.length]));
    }

    /** 그 단계의 모양을 처음 그릴 때 굳힌다. 한꺼번에 굳히면 신수를 처음 부를 때 화면이 멈칫한다. */
    private void bake(int step) {
        bones.keepingPose(() -> {
            for (Lump lump : lumps) lump.shapes[step] = Flora.freeze(buffer -> bones.renderStill(lump.bone, moving, BOXES[step], buffer), name);
        });
        baked[step] = true;
    }

    public static Baked get(String name) {
        return ALL.computeIfAbsent(name, Baked::new);
    }

    /** 망치의 갈래는 그 단계부터 보인다. */
    public static void showStage(BoneModel hammer, int stage) {
        for (int i = 2; i <= RootHammer.STAGES; i++) {
            if (i > stage) hammer.hide("lv" + i);
        }
    }

    static void clear() {
        ALL.clear();
    }

    /** 뼈의 지금 자세대로 그린다. pose는 Y가 위이고 앞이 -Z인 좌표여야 한다. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int step) {
        if (!baked[step]) bake(step);
        pose.pushPose();
        pose.scale(-1, -1, 1);
        List<Placed> placed = new ArrayList<>();
        for (Lump lump : lumps) {
            if (lump.bone.isHidden()) continue;
            pose.pushPose();
            lump.bone.follow(pose);
            placed.add(new Placed(lump.shapes[step], Flora.store(pose.last().pose()), Flora.store(pose.last().normal())));
            pose.popPose();
        }
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(name)));
        for (Placed one : placed) Flora.draw(one.shape, one.matrix, one.normal, light, 0xFFFFFF, overlay, solid, false, LIFT);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(MobModels.texture(name + "_glow")));
        for (Placed one : placed) Flora.draw(one.shape, one.matrix, one.normal, LightTexture.FULL_BRIGHT, 0xFFFFFF, OverlayTexture.NO_OVERLAY, glow, true, 0);
        pose.popPose();
    }
}
