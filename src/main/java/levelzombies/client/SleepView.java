package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.net.Drowsy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 수면가루가 쌓이면 화면 위아래가 눈꺼풀처럼 감기고, 잠든 동안에는 움직이지 못한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class SleepView {
    private static final int COLOR = 0xFF0B1030;
    private static final int COLUMNS = 64;
    /** 졸음이 가득 차기 직전에 감긴 정도. 잠들면 완전히 감긴다. */
    private static final float DROWSY_SHUT = 0.8F;

    private static int amount;
    private static int asleepTicks;
    private static float shut;
    private static float oldShut;

    private SleepView() {
    }

    public static void receive(Drowsy message) {
        amount = message.amount();
        asleepTicks = message.asleepTicks();
        if (asleepTicks > 0 && Minecraft.getInstance().player != null) Minecraft.getInstance().player.stopUsingItem();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
        oldShut = shut;
        if (asleepTicks > 0) asleepTicks--;
        shut += ((asleepTicks > 0 ? 1 : amount / 100F * DROWSY_SHUT) - shut) * 0.25F;
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (asleepTicks <= 0) return;
        event.getInput().leftImpulse = 0;
        event.getInput().forwardImpulse = 0;
        event.getInput().jumping = false;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.ClickInputEvent event) {
        if (asleepTicks <= 0 || event.isPickBlock()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        float now = Mth.lerp(event.getPartialTicks(), oldShut, shut);
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || now < 0.02F) return;
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        for (int i = 0; i < COLUMNS; i++) {
            // 가운데가 가장 늦게 감기는 타원 모양
            float side = (i - (COLUMNS - 1) / 2F) / 40;
            int open = Math.round(height * 0.675F * (1 - now) * Mth.sqrt(1 - side * side));
            int lid = Math.max(0, height / 2 - open);
            int left = width * i / COLUMNS;
            int right = width * (i + 1) / COLUMNS;
            GuiComponent.fill(event.getMatrixStack(), left, 0, right, lid, COLOR);
            GuiComponent.fill(event.getMatrixStack(), left, height - lid, right, height, COLOR);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        amount = 0;
        asleepTicks = 0;
        shut = 0;
    }
}
