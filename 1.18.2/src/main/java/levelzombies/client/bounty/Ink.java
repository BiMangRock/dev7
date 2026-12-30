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
record Ink(PoseStack pose) {
    static Font font() {
        return Minecraft.getInstance().font;
    }

    void box(int x, int y, int wide, int high, int color) {
        if (wide > 0 && high > 0) GuiComponent.fill(pose, x, y, x + wide, y + high, color);
    }

    void outline(int x, int y, int wide, int high, int color) {
        box(x, y, wide, 1, color);
        box(x, y + high - 1, wide, 1, color);
        box(x, y, 1, high, color);
        box(x + wide - 1, y, 1, high, color);
    }

    void write(Component text, float x, float y, int color, boolean shadow) {
        if (shadow) font().drawShadow(pose, text, x, y, color);
        else font().draw(pose, text, x, y, color);
    }

    /** 가운데에 size 크기로 쓴다. most보다 길면 줄인다. */
    void middle(Component text, float x, float y, float size, float most, int color, boolean shadow) {
        float scale = Math.min(size, most / Math.max(1, font().width(text)));
        push(x, y + 4 * (size - scale), scale);
        write(text, -font().width(text) / 2F, 0, color, shadow);
        pop();
    }

    void left(Component text, float x, float y, float size, float most, int color, boolean shadow) {
        float scale = Math.min(size, most / Math.max(1, font().width(text)));
        push(x, y + 4 * (size - scale), scale);
        write(text, 0, 0, color, shadow);
        pop();
    }

    void image(ResourceLocation texture, int x, int y, int wide, int high, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.setShaderTexture(0, texture);
        GuiComponent.blit(pose, x, y, 0, 0, wide, high, wide, high);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** 아이템은 pose의 이동과 크기를 따르지 않으므로 화면 좌표로 준다. */
    void item(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
        RenderSystem.enableBlend();
    }

    void push(double x, double y, float scale) {
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
    }

    void turn(float degrees) {
        pose.mulPose(Vector3f.ZP.rotationDegrees(degrees));
    }

    void forward(int depth) {
        pose.translate(0, 0, depth);
    }

    void pop() {
        pose.popPose();
    }

    /** 이제부터 이 네모 밖은 그리지 않는다. */
    void clip(int x, int y, int wide, int high) {
        Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        RenderSystem.enableScissor((int) (x * scale), (int) (window.getHeight() - (y + high) * scale), (int) Math.max(0, wide * scale), (int) Math.max(0, high * scale));
    }

    void noClip() {
        RenderSystem.disableScissor();
    }
}
