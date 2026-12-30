package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;

/** 머리 위에 뜨는 글, 남은 시간 막대, 말풍선. pose는 몹의 발밑에 놓여 있고 Y가 위다. */
final class Caption {
    static final int WHITE = 0xFFFFFFFF;
    static final int YELLOW = 0xFFFFF0C4;
    static final int RED = 0xFFFFAA9C;
    static final int GREEN = 0xFFB8FF9C;
    /** 말풍선의 바탕: 주민은 하양, 신자는 빛깔 */
    static final int PAPER = 0xFFFFFFFF;
    static final int LIGHT = 0xFFFFF0BC;

    private static final ResourceLocation BLANK = LevelZombies.id("textures/effect/dawn_white.png");
    private static final float SCALE = 0.025F;
    private static final int INK = 0xFF23202C;
    private static final int BAR = 28;

    private Caption() {
    }

    private static void face(PoseStack pose, double up) {
        pose.translate(0, up, 0);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-SCALE, -SCALE, SCALE);
    }

    /** left는 막대가 남은 정도(0~1). 음수면 막대가 없다. */
    static void write(PoseStack pose, MultiBufferSource buffers, double up, String key, int color, float left) {
        Font font = Minecraft.getInstance().font;
        Component text = new TranslatableComponent(key);
        pose.pushPose();
        face(pose, up);
        Matrix4f matrix = pose.last().pose();
        int background = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255) << 24;
        font.drawInBatch(text, -font.width(text) / 2F, 0, color, false, matrix, buffers, false, background, LightTexture.FULL_BRIGHT);
        if (left >= 0) {
            box(matrix, buffers, -BAR - 1, 11, BAR + 1, 17, 0, 0xFFFFF4DC);
            box(matrix, buffers, -BAR, 12, BAR, 16, -0.05F, 0xFF141420);
            box(matrix, buffers, -BAR, 12, -BAR + 2 * BAR * left, 16, -0.1F, 0xFFFF5A4C);
        }
        pose.popPose();
    }

    /** 꼬리가 달린 말풍선 */
    static void say(PoseStack pose, MultiBufferSource buffers, double up, String key, int paper) {
        Font font = Minecraft.getInstance().font;
        Component text = new TranslatableComponent(key);
        float half = font.width(text) / 2F;
        pose.pushPose();
        face(pose, up);
        Matrix4f matrix = pose.last().pose();
        box(matrix, buffers, -half - 4, -3, half + 4, 11, 0, paper);
        box(matrix, buffers, -half - 3, -4, half + 3, 12, 0, paper);
        for (int i = 0; i < 3; i++) box(matrix, buffers, i - 3, 12 + i, 3 - i, 13 + i, 0, paper);
        pose.translate(0, 0, -0.1);
        font.drawInBatch(text, -half, 0, INK, false, pose.last().pose(), buffers, false, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void box(Matrix4f matrix, MultiBufferSource buffers, float x1, float y1, float x2, float y2, float z, int color) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.text(BLANK));
        int a = color >>> 24, r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        buffer.vertex(matrix, x1, y2, z).color(r, g, b, a).uv(0, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x2, y2, z).color(r, g, b, a).uv(1, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x2, y1, z).color(r, g, b, a).uv(1, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x1, y1, z).color(r, g, b, a).uv(0, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
