package levelzombies.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.myth.GodsAnvil;
import levelzombies.myth.GodsAnvilEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

/** [신들의 모루]. 일이 없으면 구슬만 돌고, 일하는 동안 망치가 움직인다. */
final class AnvilRenderer implements BlockEntityRenderer<GodsAnvilEntity> {
    private static final String MODEL = "gods_anvil";
    /** 망치질 동작은 장면이 시작되고 이만큼 뒤에 시작해야 2.2초에 내려친다. */
    private static final double CRAFT_DELAY = 0.6;

    @Override
    public void render(GodsAnvilEntity anvil, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BoneModel model = Models.get(MODEL);
        model.reset();
        double age = (anvil.getLevel().getGameTime() - anvil.startedAt() + partial) / 20;
        boolean once = anvil.work() == GodsAnvilEntity.Work.CRAFT || anvil.work() == GodsAnvilEntity.Work.REPAIR || anvil.work() == GodsAnvilEntity.Work.DAWN
                || anvil.work() == GodsAnvilEntity.Work.SCROLL;
        if (once && age >= CRAFT_DELAY) model.play("once", (float) (age - CRAFT_DELAY), false, 1);
        else if (anvil.work() == GodsAnvilEntity.Work.STAR) model.play("strike", (float) age, false, 1);
        else model.play("idle", (float) (EffectScreen.now() % 3600), true, 1);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - anvil.getBlockState().getValue(GodsAnvil.FACING).toYRot()));
        // 블록이 꽉 찬 모양이라 안쪽은 어둡다. 위의 밝기를 쓴다.
        Models.render(MODEL, pose, buffers, LevelRenderer.getLightColor(anvil.getLevel(), anvil.getBlockPos().above()));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(GodsAnvilEntity anvil) {
        return true;
    }
}
