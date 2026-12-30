package levelzombies.client;

import net.minecraft.client.gui.GuiGraphics;
import levelzombies.LevelZombies;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 가까이에서 [피의 축제]가 열리면 하늘 끝과 화면이 붉어진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class FeastView {
    private static final double RANGE = 48;
    private static final float CHANGE_PER_TICK = 0.05F;

    private static float strength;

    private FeastView() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        float goal = ClientZombies.isFeastNear(RANGE) ? 1 : 0;
        strength += Math.max(-CHANGE_PER_TICK, Math.min(CHANGE_PER_TICK, goal - strength));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.ComputeFogColor event) {
        if (strength <= 0) return;
        event.setRed(event.getRed() + (0.5F - event.getRed()) * strength);
        event.setGreen(event.getGreen() * (1 - 0.9F * strength));
        event.setBlue(event.getBlue() * (1 - 0.9F * strength));
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Pre event) {
        GuiGraphics gui = event.getGuiGraphics();
        if (strength <= 0 || Minecraft.getInstance().options.hideGui) return;
        gui.fill(0, 0, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), (int) (45 * strength) << 24 | 0xA00010);
    }
}
