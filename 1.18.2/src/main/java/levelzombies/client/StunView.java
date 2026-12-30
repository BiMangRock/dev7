package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.net.Network;
import levelzombies.net.Stun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 돌처럼 굳은 동안 조작을 막고 화면 가장자리를 회색으로 덮는다. 둘러보기는 된다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class StunView {
    private static final int BANDS = 12;

    private static int ticksLeft;
    private static int lastKeys;

    private StunView() {
    }

    public static void start(Stun message) {
        ticksLeft = message.ticks();
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.stopUsingItem();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ticksLeft > 0 && !Minecraft.getInstance().isPaused()) ticksLeft--;
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        // 누르고 있기만 해서는 안 되고 새로 누를 때마다 센다.
        Input input = event.getInput();
        int keys = (input.up ? 1 : 0) | (input.down ? 2 : 0) | (input.left ? 4 : 0) | (input.right ? 8 : 0) | (input.jumping ? 16 : 0);
        boolean pressed = (keys & ~lastKeys) != 0;
        lastKeys = keys;
        if (ticksLeft <= 0) return;
        if (pressed) Network.struggle();
        event.getInput().leftImpulse = 0;
        event.getInput().forwardImpulse = 0;
        event.getInput().jumping = false;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.ClickInputEvent event) {
        if (ticksLeft <= 0 || event.isPickBlock()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (ticksLeft <= 0 || event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        int band = Math.max(1, height / 4 / BANDS);
        // 안쪽으로 갈수록 옅은 테두리를 겹쳐 그린다.
        for (int i = 0; i < BANDS; i++) {
            int color = 160 * (BANDS - i) / BANDS << 24 | 0x808080;
            int near = i * band, far = near + band;
            GuiComponent.fill(event.getMatrixStack(), near, near, width - near, far, color);
            GuiComponent.fill(event.getMatrixStack(), near, height - far, width - near, height - near, color);
            GuiComponent.fill(event.getMatrixStack(), near, far, far, height - far, color);
            GuiComponent.fill(event.getMatrixStack(), width - far, far, width - near, height - far, color);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        ticksLeft = 0;
    }
}
