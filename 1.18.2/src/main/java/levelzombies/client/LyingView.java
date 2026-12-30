package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** 졸음 가루에 잠든 몹을 옆으로 눕혀 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class LyingView {
    private static final float FALL = 0.35F, RISE = 0.25F;

    private record Nap(double from, double to) {
    }

    private static final Map<Integer, Nap> NAPS = new HashMap<>();

    private LyingView() {
    }

    public static void lay(int entity, double seconds) {
        double now = EffectScreen.now();
        NAPS.values().removeIf(nap -> now > nap.to + RISE);
        NAPS.put(entity, new Nap(now, now + seconds));
    }

    /** 맞아서 깼다. */
    public static void rise(int entity) {
        double now = EffectScreen.now();
        NAPS.computeIfPresent(entity, (id, nap) -> new Nap(nap.from, Math.min(nap.to, now)));
    }

    public static boolean isLying(int entity) {
        Nap nap = NAPS.get(entity);
        return nap != null && EffectScreen.now() < nap.to;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity mob = event.getEntity();
        Nap nap = NAPS.isEmpty() ? null : NAPS.get(mob.getId());
        if (nap == null || !mob.isAlive()) return;
        double now = EffectScreen.now();
        float down = Mth.clamp((float) (now - nap.from) / FALL, 0, 1), up = Mth.clamp((float) (now - nap.to) / RISE, 0, 1), part = down * down * (1 - up);
        if (part <= 0) return;
        PoseStack pose = event.getPoseStack();
        float yaw = Mth.rotLerp(event.getPartialTick(), mob.yBodyRotO, mob.yBodyRot);
        pose.translate(0, mob.getBbWidth() * 0.3 * part, 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(-yaw));
        pose.mulPose(Vector3f.ZP.rotationDegrees(88 * part));
        // 누운 몸의 가운데가 원래 자리에 오게 한다.
        pose.translate(0, -mob.getBbHeight() * 0.5 * part, 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        NAPS.clear();
    }
}
