package levelzombies.client.bounty;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.bounty.WantedBoard;
import levelzombies.bounty.WantedBoardEntity;
import levelzombies.client.mob.Models;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

/** 지붕과 등불이 달린 현상수배 게시판 */
final class BoardRenderer implements BlockEntityRenderer<WantedBoardEntity> {
    static final String MODEL = "bounty_board";
    private static final float SCALE = 0.42F;

    @Override
    public void render(WantedBoardEntity board, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (board.getLevel() == null) return;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - board.getBlockState().getValue(WantedBoard.FACING).toYRot()));
        pose.scale(SCALE, SCALE, SCALE);
        Models.get(MODEL).reset();
        Models.render(MODEL, pose, buffers, LevelRenderer.getLightColor(board.getLevel(), board.getBlockPos().above()));
        pose.popPose();
    }
}
