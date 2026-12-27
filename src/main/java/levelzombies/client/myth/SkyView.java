package levelzombies.client.myth;

import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 궁극기를 쓰는 동안 하늘과 화면이 어두워진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class SkyView {
    private static final double FADE = 0.8;

    private static double from;
    private static double until;
    private static float strength;
    private static int color;
    /** 매 순간 정해 주는 어둠. 더 정해 주지 않으면 걷힌다. */
    private static double heldAt = -FADE;
    private static float held;
    private static int heldColor;

    private SkyView() {
    }

    public static void darken(double seconds, float amount, int tint) {
        from = EffectScreen.now();
        until = from + seconds;
        strength = amount;
        color = tint;
    }

    /** 이번 순간의 어둠을 정한다. 장면이 살아 있는 동안 계속 부른다. */
    public static void hold(float amount, int tint) {
        heldAt = EffectScreen.now();
        held = amount;
        heldColor = tint;
    }

    /** 어두워진 하늘을 지금부터 걷는다. */
    public static void lift() {
        double now = EffectScreen.now();
        if (now < until) until = now + FADE * Math.min(1, Math.min(now - from, until - now) / FADE);
    }

    public static void flash() {
        if (Minecraft.getInstance().level != null) Minecraft.getInstance().level.setSkyFlashTime(2);
    }

    static void clear() {
        until = 0;
        held = 0;
    }

    private static float amount() {
        return Math.max(darkened(), heldNow());
    }

    private static int tint() {
        return heldNow() > darkened() ? heldColor : color;
    }

    private static float heldNow() {
        return held * (float) Math.max(0, 1 - (EffectScreen.now() - heldAt) / FADE);
    }

    private static float darkened() {
        double now = EffectScreen.now();
        if (now >= until) return 0;
        return strength * (float) Math.max(0, Math.min(1, Math.min(now - from, until - now) / FADE));
    }

    @SubscribeEvent
    public static void onFog(EntityViewRenderEvent.FogColors event) {
        float dark = Math.min(1, amount() * 2.2F);
        if (dark <= 0) return;
        int color = tint();
        event.setRed(mix(event.getRed(), color >> 16 & 255, dark));
        event.setGreen(mix(event.getGreen(), color >> 8 & 255, dark));
        event.setBlue(mix(event.getBlue(), color & 255, dark));
    }

    private static float mix(float now, int wanted, float dark) {
        return now + (wanted / 255F - now) * dark;
    }

    /** 화면에 나오는 다른 것보다 먼저 칠해서 글자는 어두워지지 않게 한다. */
    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        float dark = amount();
        if (dark <= 0 || event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        GuiComponent.fill(event.getMatrixStack(), 0, 0, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), (int) (dark * 255) << 24 | tint());
    }
}
