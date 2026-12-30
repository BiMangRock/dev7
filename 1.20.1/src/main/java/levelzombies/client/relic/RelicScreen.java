package levelzombies.client.relic;

import levelzombies.client.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** 왕관 창과 증표 창이 함께 쓰는 그리기. 자리는 모두 창의 왼쪽 위에서 잰다. */
abstract class RelicScreen extends Screen {
    /** 누르는 자리 */
    record Area(int x, int y, int wide, int high) {
    }

    static final int GOLD = 0xFFE8A92C;
    static final int BRIGHT = 0xFFFFE07A;
    static final int PLAIN = 0xD8D2E6;
    static final int DIM = 0x8F86A4;
    private static final int EDGE = 0xFF140E1E;
    private static final int BACK = 0xF0241A34;
    private static final int CELL = 0xFF33264A;

    private final int wide;
    private final int high;
    int left;
    int top;

    RelicScreen(Component title, int wide, int high) {
        super(title);
        this.wide = wide;
        this.high = high;
    }

    @Override
    protected void init() {
        left = (width - wide) / 2;
        top = (height - high) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    void panel(GuiGraphics gui) {
        renderBackground(gui);
        box(gui, -3, -3, wide + 6, high + 6, EDGE);
        box(gui, -2, -2, wide + 4, high + 4, 0xFF9C600C);
        box(gui, -2, -2, wide + 4, 1, BRIGHT);
        box(gui, 0, 0, wide, high, BACK);
        box(gui, 0, 0, wide, 18, 0xFF3A2C58);
        middle(gui, title, wide / 2, 5, 0xFFFFE07A);
    }

    void cell(GuiGraphics gui, Area area, int edge) {
        box(gui, area.x, area.y, area.wide, area.high, EDGE);
        box(gui, area.x + 1, area.y + 1, area.wide - 2, area.high - 2, CELL);
        if (edge != 0) outline(gui, area, edge);
    }

    void button(GuiGraphics gui, Area area, Component text, boolean ready, int mouseX, int mouseY) {
        boolean over = ready && isOver(mouseX, mouseY, area);
        box(gui, area.x, area.y, area.wide, area.high, EDGE);
        box(gui, area.x + 1, area.y + 1, area.wide - 2, area.high - 2, !ready ? 0xFF2C2338 : over ? 0xFF7A52B8 : 0xFF573A8C);
        if (ready) box(gui, area.x + 1, area.y + 1, area.wide - 2, 1, 0xFFB48CF0);
        fitted(gui, text, area.x + area.wide / 2, area.y + (area.high - 8) / 2, area.wide - 6, ready ? 0xFFFFFF : 0x6E6680);
    }

    void write(GuiGraphics gui, Component text, int x, int y, int color) {
        gui.drawString(font, text, left + x, top + y, color);
    }

    void middle(GuiGraphics gui, Component text, int x, int y, int color) {
        Draw.text(gui, font, text, left + x - font.width(text) / 2F, top + y, color);
    }

    /** 가운데에 쓴다. 칸보다 길면 줄인다. */
    void fitted(GuiGraphics gui, Component text, int x, int y, int most, int color) {
        float scale = Math.min(1, most / (float) font.width(text));
        gui.pose().pushPose();
        gui.pose().translate(left + x, top + y + 4 * (1 - scale), 0);
        gui.pose().scale(scale, scale, 1);
        Draw.text(gui, font, text, -font.width(text) / 2F, 0, color);
        gui.pose().popPose();
    }

    void box(GuiGraphics gui, int x, int y, int wide, int high, int color) {
        if (wide > 0) gui.fill(left + x, top + y, left + x + wide, top + y + high, color);
    }

    void bar(GuiGraphics gui, int x, int y, int wide, float share, int color) {
        box(gui, x - 1, y - 1, wide + 2, 5, EDGE);
        box(gui, x, y, Math.round(wide * Math.min(1, share)), 3, color);
    }

    void outline(GuiGraphics gui, Area area, int color) {
        box(gui, area.x, area.y, area.wide, 1, color);
        box(gui, area.x, area.y + area.high - 1, area.wide, 1, color);
        box(gui, area.x, area.y, 1, area.high, color);
        box(gui, area.x + area.wide - 1, area.y, 1, area.high, color);
    }

    boolean isOver(double mouseX, double mouseY, Area area) {
        return mouseX >= left + area.x && mouseX < left + area.x + area.wide && mouseY >= top + area.y && mouseY < top + area.y + area.high;
    }

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
}
