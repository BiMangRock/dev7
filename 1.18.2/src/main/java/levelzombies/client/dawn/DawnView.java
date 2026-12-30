package levelzombies.client.dawn;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.reward.RewardView;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Line;
import levelzombies.net.Vision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.List;

/** 여명 교단과 싸우는 화면: 대사 자막, 쌓인 죄악, 눈부심, 무거워진 몸 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class DawnView {
    private static final float FADE = 10;
    private static final int LINE_WIDTH = 300;
    private static final int LINE_UP = 74;
    private static final int SIN_TOP = 30;
    private static final int SIN_GAP = 13;
    private static final float BELL_TICKS = 26;
    private static final int EDGE = 14;
    /** 눈부심이 시작되는 각도와 사라지는 각도의 코사인 */
    private static final double STARING = 0.82;
    private static final double AWAY = 0.45;

    private static int clock;
    private static int heavyUntil;
    private static float pace = 1;
    private static int boundUntil;
    private static int sin;
    private static int sinAt;
    @Nullable
    private static Line line;
    private static int lineAt;
    /** 돌아서도 되는 종이 울린 때 */
    private static int bellAt = -100;
    private static float glare;
    private static float glareBefore;

    private DawnView() {
    }

    public static void receive(Vision vision) {
        if (Minecraft.getInstance().level == null) return;
        switch (vision.kind()) {
            case WEIGHED -> {
                heavyUntil = clock + (int) vision.number();
                pace = vision.places().isEmpty() ? 1 : (float) vision.places().get(0).x;
            }
            case BOUND -> boundUntil = clock + (int) vision.number();
            case SIN -> {
                if (vision.subject() != Minecraft.getInstance().player.getId()) return;
                sin = (int) vision.number();
                sinAt = clock;
            }
            case BELL -> {
                bellAt = clock;
                DawnScreen.receive(vision);
            }
            case SAY -> {
                line = Line.values()[Mth.clamp((int) vision.number(), 0, Line.values().length - 1)];
                lineAt = clock;
            }
            case REST -> RewardView.rest(vision);
            default -> {
                RewardView.receive(vision);
                DawnScreen.receive(vision);
            }
        }
    }

    // ---- 매 틱 ----

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused() || player == null) return;
        clock++;
        glareBefore = glare;
        glare += (blinding(player) - glare) * 0.2F;
        if (!player.isAlive()) {
            sin = 0;
            heavyUntil = boundUntil = clock;
        }
        if (clock < boundUntil) player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        DawnMusic.tick(player);
    }

    /** 빛나는 신을 똑바로 볼수록 화면이 하얘진다. */
    private static float blinding(LocalPlayer player) {
        double glare = DawnScreen.glare();
        if (glare <= 0) return 0;
        double most = 0;
        for (DawnPriest boss : player.level.getEntitiesOfClass(DawnPriest.class, player.getBoundingBox().inflate(48))) {
            Vec3 gap = boss.position().add(0, boss.getBbHeight() * 0.6, 0).subtract(player.getEyePosition()).normalize();
            most = Math.max(most, Brush.ramp(AWAY, STARING, player.getLookAngle().dot(gap)));
        }
        return (float) (most * glare);
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!(event.getPlayer() instanceof LocalPlayer player)) return;
        boolean bound = clock < boundUntil;
        if (!bound && clock >= heavyUntil) return;
        float left = bound ? 0 : pace;
        event.getInput().leftImpulse *= left;
        event.getInput().forwardImpulse *= left;
        event.getInput().jumping = false;
        player.setSprinting(false);
    }

    // ---- 화면 ----

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || game.player == null) return;
        PoseStack pose = event.getMatrixStack();
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        float now = clock + event.getPartialTicks(), white = Mth.lerp(event.getPartialTicks(), glareBefore, glare);
        if (white > 0.01F) GuiComponent.fill(pose, 0, 0, width, height, (int) (white * 235) << 24 | 0xFFFDF2);
        float bell = 1 - (now - bellAt) / BELL_TICKS;
        if (bell > 0 && bell <= 1) edge(pose, width, height, bell);
        if (game.options.hideGui) return;
        if (sin > 0) sins(pose, width, now);
        if (line != null) say(pose, width, height, now - lineAt);
        RenderSystem.enableBlend();
    }

    /** 화면 가장자리가 금빛으로 번쩍인다. */
    private static void edge(PoseStack pose, int width, int height, float strength) {
        for (int i = 0; i < EDGE; i++) {
            int color = (int) (strength * 200 * (EDGE - i) / EDGE) << 24 | 0xFFC850;
            GuiComponent.fill(pose, i, i, width - i, i + 1, color);
            GuiComponent.fill(pose, i, height - i - 1, width - i, height - i, color);
            GuiComponent.fill(pose, i, i + 1, i + 1, height - i - 1, color);
            GuiComponent.fill(pose, width - i - 1, i + 1, width - i, height - i - 1, color);
        }
    }

    /** 화면 위에 켜지는 죄악의 불 여섯 */
    private static void sins(PoseStack pose, int width, float now) {
        int left = (width - SIN_GAP * (DawnPriest.MOST_SIN - 1)) / 2;
        for (int i = 0; i < DawnPriest.MOST_SIN; i++) {
            boolean lit = i < sin;
            float fresh = i == sin - 1 ? Mth.clamp(1 - (now - sinAt) / 12, 0, 1) : 0;
            pose.pushPose();
            pose.translate(left + SIN_GAP * i, SIN_TOP, 0);
            pose.mulPose(Vector3f.ZP.rotationDegrees(45));
            float size = 1 + fresh;
            pose.scale(size, size, 1);
            GuiComponent.fill(pose, -4, -4, 4, 4, 0xD0201408);
            GuiComponent.fill(pose, -3, -3, 3, 3, lit ? 0xFFFFC850 : 0xFF5A4C38);
            if (lit) GuiComponent.fill(pose, -1, -1, 1, 1, 0xFFFFFBE0);
            pose.popPose();
        }
    }

    /** 신의 목소리. 큰 소리로 외치는 말은 화면 가운데 아래에 크게 나온다. */
    private static void say(PoseStack pose, int width, int height, float age) {
        if (age > line.ticks) {
            line = null;
            return;
        }
        float alpha = Math.min(Mth.clamp(age / FADE, 0, 1), Mth.clamp((line.ticks - age) / FADE, 0, 1));
        // 투명도가 너무 낮으면 게임이 불투명하게 그린다.
        if (alpha < 0.05F) return;
        Minecraft game = Minecraft.getInstance();
        TranslatableComponent text = new TranslatableComponent(line.key());
        if (line.isShout()) {
            float size = Math.min(3, (width - 20F) / game.font.width(text));
            pose.pushPose();
            pose.translate(width / 2.0, height * 0.64, 0);
            pose.scale(size, size, 1);
            int color = line.ordinal() >= Line.DAWN_0.ordinal() ? Brush.blend(Brush.DYES[line.ordinal() - Line.DAWN_0.ordinal()], 0xFFFFFF, 0.25) : 0xFFE9A8;
            game.font.drawShadow(pose, text, -game.font.width(text) / 2F, -4, (int) (alpha * 255) << 24 | color);
            pose.popPose();
            if (line.ordinal() >= Line.DAWN_0.ordinal()) {
                TranslatableComponent under = new TranslatableComponent(line.key() + ".sub");
                game.font.drawShadow(pose, under, (width - game.font.width(under)) / 2F, height * 0.64F + 20, (int) (alpha * 255) << 24 | 0xFFF4D2);
            }
            return;
        }
        List<FormattedCharSequence> rows = game.font.split(text, Math.min(LINE_WIDTH, width - 24));
        int wide = rows.stream().mapToInt(game.font::width).max().orElse(0), tall = rows.size() * 11;
        int top = height - LINE_UP - tall;
        GuiComponent.fill(pose, (width - wide) / 2 - 6, top - 5, (width + wide) / 2 + 6, top + tall + 3, (int) (alpha * 150) << 24 | 0x1A1408);
        for (int i = 0; i < rows.size(); i++) {
            game.font.drawShadow(pose, rows.get(i), (width - game.font.width(rows.get(i))) / 2F, top + i * 11, (int) (alpha * 255) << 24 | 0xFFF4D2);
        }
    }

    // ---- 정리 ----

    private static void clear() {
        DawnScreen.clear();
        RewardView.clear();
        heavyUntil = boundUntil = clock;
        glare = glareBefore = 0;
    }

    @SubscribeEvent
    public static void onUnload(WorldEvent.Unload event) {
        if (event.getWorld().isClientSide()) clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        clear();
        DawnMusic.clear();
        line = null;
        sin = 0;
    }
}
