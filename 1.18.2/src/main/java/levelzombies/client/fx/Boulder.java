package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 돌로 변한 땅에서 뜯어낸 바위. 크기가 다른 돌 상자 넷이 겹쳐 울퉁불퉁하다. */
final class Boulder extends Effect {
    /** 가로, 세로, 깊이와 가운데에서 비켜난 자리. 32칸이 1블록 */
    private static final double[][] BOXES = {{30, 22, 26, 0, 0, 0}, {22, 31, 20, 1, 0, -1}, {20, 18, 33, -2, 1, 1}, {35, 12, 16, 1, -2, 2}};
    private static final BlockState[] STONES = {Blocks.COBBLESTONE.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState()};

    private final Place place;
    private final Place turn;

    Boulder(double from, double to, Place place, Place turn, double size) {
        this.from = from;
        this.to = to;
        this.place = place;
        this.turn = turn;
        this.size = size;
    }

    @Override
    void draw(Painter painter, double time) {
        Vec3 at = place.at(time);
        Vec3 angle = turn.at(time);
        PoseStack pose = painter.poseAt(at);
        pose.mulPose(Vector3f.YP.rotationDegrees((float) angle.y));
        pose.mulPose(Vector3f.XP.rotationDegrees((float) angle.x));
        pose.mulPose(Vector3f.ZP.rotationDegrees((float) angle.z));
        pose.scale((float) size, (float) size, (float) size);
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int light = painter.lightAt(at);
        for (int i = 0; i < BOXES.length; i++) {
            double[] box = BOXES[i];
            pose.pushPose();
            pose.translate(box[3] / 32, box[4] / 32, box[5] / 32);
            pose.scale((float) box[0] / 32, (float) box[1] / 32, (float) box[2] / 32);
            pose.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(STONES[i], pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
        Painter.setUp();
    }
}
