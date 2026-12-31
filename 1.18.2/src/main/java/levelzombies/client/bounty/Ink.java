package levelzombies.client.bounty;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** 창과 화면 위에 그리는 손. 게임 버전마다 다른 것은 모두 여기에 둔다. */
public record Ink(PoseStack pose) {
    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public void box(int x, int y, int wide, int high, int color) {
        if (wide > 0 && high > 0) GuiComponent.fill(pose, x, y, x + wide, y + high, color);
    }

    public void outline(int x, int y, int wide, int high, int color) {
        box(x, y, wide, 1, color);
        box(x, y + high - 1, wide, 1, color);
        box(x, y, 1, high, color);
        box(x + wide - 1, y, 1, high, color);
    }

    public void write(Component text, float x, float y, int color, boolean shadow) {
        if (shadow) font().drawShadow(pose, text, x, y, color);
        else font().draw(pose, text, x, y, color);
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
        for (int i = 0; i < lines.size(); i++) font().draw(pose, lines.get(i), x, y + i * 10, color);
        return lines.size() * 10;
    }

    /** 모양만 남기고 한 가지 색으로 어둡게 그린다. */
    public void shade(ResourceLocation texture, int x, int y, int wide, int high, float bright) {
        paint(texture, x, y, wide, high, bright, bright * 0.85F, bright * 0.7F, 1);
    }

    public void image(ResourceLocation texture, int x, int y, int wide, int high, float alpha) {
        paint(texture, x, y, wide, high, 1, 1, 1, alpha);
    }

    private void paint(ResourceLocation texture, int x, int y, int wide, int high, float red, float green, float blue, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(red, green, blue, alpha);
        RenderSystem.setShaderTexture(0, texture);
        GuiComponent.blit(pose, x, y, 0, 0, wide, high, wide, high);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** 아이템은 pose의 이동과 크기를 따르지 않으므로 화면 좌표로 준다. */
    public void item(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
        RenderSystem.enableBlend();
    }

    public void push(double x, double y, float scale) {
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
    }

    public void turn(float degrees) {
        pose.mulPose(Vector3f.ZP.rotationDegrees(degrees));
    }

    public void forward(int depth) {
        pose.translate(0, 0, depth);
    }

    public void pop() {
        pose.popPose();
    }

    /** 이제부터 이 네모 밖은 그리지 않는다. */
    public void clip(int x, int y, int wide, int high) {
        Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        RenderSystem.enableScissor((int) (x * scale), (int) (window.getHeight() - (y + high) * scale), (int) Math.max(0, wide * scale), (int) Math.max(0, high * scale));
    }

    public void noClip() {
        RenderSystem.disableScissor();
    }
}
