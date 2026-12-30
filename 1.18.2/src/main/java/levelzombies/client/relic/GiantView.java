package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.relic.JackMask;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** [앙코르] 쓰러진 척하는 모습과, 상자에서 튀어나온 거대 잭이 된 플레이어 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
final class GiantView {
    private static final String BODY = "relic_jackg";
    private static final String BOX = "relic_trickbox";
    private static final float SIZE = 0.62F;
    private static final int GIANT_TICKS = 200;
    /** 상자에서 솟는 시간과 다시 들어가는 시간(틱) */
    private static final float RISE = 10;
    private static final float SINK = 12;

    private static boolean fallen;

    private GiantView() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRender(RenderPlayerEvent.Pre event) {
        Player player = event.getPlayer();
        int left = JackMask.giantLeft(player);
        fallen = false;
        if (left == 0) return;
        PoseStack pose = event.getPoseStack();
        float yaw = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
        if (left > GIANT_TICKS) {
            // 뒤로 벌러덩 눕는다.
            float down = Math.min(1, (JackMask.FAKE_TICKS + GIANT_TICKS - left + event.getPartialTick()) / 7);
            pose.pushPose();
            pose.mulPose(Vector3f.YP.rotationDegrees(-yaw));
            pose.translate(0, 0.15 * down, 0);
            pose.mulPose(Vector3f.XP.rotationDegrees(-88 * down));
            pose.mulPose(Vector3f.YP.rotationDegrees(yaw));
            fallen = true;
            return;
        }
        event.setCanceled(true);
        float age = GIANT_TICKS - left + event.getPartialTick();
        float size = SIZE * Math.min(1, age / RISE) * Math.min(1, left / SINK);
        if (size <= 0.02F) return;
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - yaw));
        pose.scale(size, size, size);
        BoneModel box = Models.get(BOX);
        box.reset();
        box.play("still", (float) EffectScreen.now(), true, 1);
        Models.render(BOX, pose, event.getMultiBufferSource(), event.getPackedLight());
        BoneModel body = Models.get(BODY);
        body.reset();
        float seconds = age / 20;
        body.play("idle", seconds, true, 1);
        if (seconds < body.length("pop")) body.play("pop", seconds, false, Math.min(1, (body.length("pop") - seconds) * 5));
        else body.play("slam", (seconds - body.length("pop")) * 1.4F, true, 1);
        Models.render(BODY, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    @SubscribeEvent
    public static void onRendered(RenderPlayerEvent.Post event) {
        if (fallen) event.getPoseStack().popPose();
        fallen = false;
    }
}
