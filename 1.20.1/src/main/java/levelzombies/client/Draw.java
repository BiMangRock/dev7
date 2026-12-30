package levelzombies.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** 게임의 글자 그리기는 자리를 정수로만 받는다. 가운데에 맞춘 글이 반 칸 어긋나지 않게 소수 자리에도 쓴다. */
public final class Draw {
    private Draw() {
    }

    public static void text(GuiGraphics gui, Font font, Component text, float x, float y, int color) {
        text(gui, font, text.getVisualOrderText(), x, y, color);
    }

    public static void text(GuiGraphics gui, Font font, String text, float x, float y, int color) {
        gui.drawString(font, text, x, y, color, true);
    }

    public static void text(GuiGraphics gui, Font font, FormattedCharSequence text, float x, float y, int color) {
        gui.drawString(font, text, x, y, color, true);
    }
}
