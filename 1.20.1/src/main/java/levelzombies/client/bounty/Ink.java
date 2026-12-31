package levelzombies.client.bounty;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** 창과 화면 위에 그리는 손. 게임 버전마다 다른 것은 모두 여기에 둔다. */
public record Ink(GuiGraphics gui) {
    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public void box(int x, int y, int wide, int high, int color) {
        if (wide > 0 && high > 0) gui.fill(x, y, x + wide, y + high, color);
    }

    public void outline(int x, int y, int wide, int high, int color) {
        box(x, y, wide, 1, color);
        box(x, y + high - 1, wide, 1, color);
        box(x, y, 1, high, color);
        box(x + wide - 1, y, 1, high, color);
    }

    public void write(Component text, float x, float y, int color, boolean shadow) {
        gui.drawString(font(), text.getVisualOrderText(), x, y, color, shadow);
    }

    /** 가운데에 size 크기로 쓴다. most보다 길면 줄인다. */
    public void middle(Component text, float x, float y, float size, float most, int color, boolean shadow) {
        float scale = Math.min(size, most / Math.max(1, font().width(text)));
        push(x, y + 4 * (size - scale), scale);
        write(text, -font().width(text) / 2F, 0, color, shadow);
        pop();
    }

    public void left(Component text, float x, float y, float size, float most, int color, boolean shadow) {
        float scale = Math.min(size, most / Math.max(1, font().width(text)));
        push(x, y + 4 * (size - scale), scale);
        write(text, 0, 0, color, shadow);
        pop();
    }

    /** 폭에 맞춰 줄을 바꿔 쓰고, 쓴 높이를 돌려준다. */
    public int wrap(Component text, int x, int y, int most, int color) {
        var lines = font().split(text, most);
        for (int i = 0; i < lines.size(); i++) gui.drawString(font(), lines.get(i), x, y + i * 10, color, false);
        return lines.size() * 10;
    }

    /** 모양만 남기고 한 가지 색으로 어둡게 그린다. */
    public void shade(ResourceLocation texture, int x, int y, int wide, int high, float bright) {
        RenderSystem.enableBlend();
        gui.setColor(bright, bright * 0.85F, bright * 0.7F, 1);
        gui.blit(texture, x, y, 0, 0, wide, high, wide, high);
        gui.setColor(1, 1, 1, 1);
    }

    public void image(ResourceLocation texture, int x, int y, int wide, int high, float alpha) {
        RenderSystem.enableBlend();
        gui.setColor(1, 1, 1, alpha);
        gui.blit(texture, x, y, 0, 0, wide, high, wide, high);
        gui.setColor(1, 1, 1, 1);
    }

    /** 아이템 그림 */
    public void item(ItemStack stack, int x, int y) {
        gui.renderItem(stack, x, y);
        RenderSystem.enableBlend();
    }

    public void push(double x, double y, float scale) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1);
    }

    public void turn(float degrees) {
        gui.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    public void forward(int depth) {
        gui.pose().translate(0, 0, depth);
    }

    public void pop() {
        gui.pose().popPose();
    }

    /** 이제부터 이 네모 밖은 그리지 않는다. */
    public void clip(int x, int y, int wide, int high) {
        gui.enableScissor(x, y, x + Math.max(0, wide), y + Math.max(0, high));
    }

    public void noClip() {
        gui.disableScissor();
    }
}
