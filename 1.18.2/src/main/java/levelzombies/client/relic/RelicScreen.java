package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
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

    void panel(PoseStack pose) {
        renderBackground(pose);
        box(pose, -3, -3, wide + 6, high + 6, EDGE);
        box(pose, -2, -2, wide + 4, high + 4, 0xFF9C600C);
        box(pose, -2, -2, wide + 4, 1, BRIGHT);
        box(pose, 0, 0, wide, high, BACK);
        box(pose, 0, 0, wide, 18, 0xFF3A2C58);
        middle(pose, title, wide / 2, 5, 0xFFFFE07A);
    }

    void cell(PoseStack pose, Area area, int edge) {
        box(pose, area.x, area.y, area.wide, area.high, EDGE);
        box(pose, area.x + 1, area.y + 1, area.wide - 2, area.high - 2, CELL);
        if (edge != 0) outline(pose, area, edge);
    }

    void button(PoseStack pose, Area area, Component text, boolean ready, int mouseX, int mouseY) {
        boolean over = ready && isOver(mouseX, mouseY, area);
        box(pose, area.x, area.y, area.wide, area.high, EDGE);
        box(pose, area.x + 1, area.y + 1, area.wide - 2, area.high - 2, !ready ? 0xFF2C2338 : over ? 0xFF7A52B8 : 0xFF573A8C);
        if (ready) box(pose, area.x + 1, area.y + 1, area.wide - 2, 1, 0xFFB48CF0);
        fitted(pose, text, area.x + area.wide / 2, area.y + (area.high - 8) / 2, area.wide - 6, ready ? 0xFFFFFF : 0x6E6680);
    }

    void write(PoseStack pose, Component text, int x, int y, int color) {
        font.drawShadow(pose, text, left + x, top + y, color);
    }

    void middle(PoseStack pose, Component text, int x, int y, int color) {
        font.drawShadow(pose, text, left + x - font.width(text) / 2F, top + y, color);
    }

    /** 가운데에 쓴다. 칸보다 길면 줄인다. */
    void fitted(PoseStack pose, Component text, int x, int y, int most, int color) {
        float scale = Math.min(1, most / (float) font.width(text));
        pose.pushPose();
        pose.translate(left + x, top + y + 4 * (1 - scale), 0);
        pose.scale(scale, scale, 1);
        font.drawShadow(pose, text, -font.width(text) / 2F, 0, color);
        pose.popPose();
    }

    void box(PoseStack pose, int x, int y, int wide, int high, int color) {
        if (wide > 0) fill(pose, left + x, top + y, left + x + wide, top + y + high, color);
    }

    void bar(PoseStack pose, int x, int y, int wide, float share, int color) {
        box(pose, x - 1, y - 1, wide + 2, 5, EDGE);
        box(pose, x, y, Math.round(wide * Math.min(1, share)), 3, color);
    }

    void outline(PoseStack pose, Area area, int color) {
        box(pose, area.x, area.y, area.wide, 1, color);
        box(pose, area.x, area.y + area.high - 1, area.wide, 1, color);
        box(pose, area.x, area.y, 1, area.high, color);
        box(pose, area.x + area.wide - 1, area.y, 1, area.high, color);
    }

    boolean isOver(double mouseX, double mouseY, Area area) {
        return mouseX >= left + area.x && mouseX < left + area.x + area.wide && mouseY >= top + area.y && mouseY < top + area.y + area.high;
    }

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }
}
