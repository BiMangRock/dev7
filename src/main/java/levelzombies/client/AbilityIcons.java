package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import levelzombies.ability.Tier;
import levelzombies.net.ZombieSync;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/** 능력마다 하나씩 있는 16x16 그림. 테두리 색이 단계를 나타낸다. */
final class AbilityIcons {
    static final int SIZE = 16;
    /** 테두리와 사이 간격까지 더한 한 칸 */
    static final int CELL = SIZE + 4;

    private AbilityIcons() {
    }

    private static ResourceLocation texture(Ability ability) {
        return LevelZombies.id("textures/ability/" + ability.id + ".png");
    }

    private static int border(Tier tier) {
        return switch (tier) {
            case BASIC -> 0xFF63686F;
            case LOW -> 0xFF9AA3AD;
            case MID -> 0xFF4A90E2;
            case HIGH -> 0xFFA45EE5;
            case MYTHIC -> 0xFFF0B429;
            case SPECIAL, CROSS -> 0xFF3FB37F;
            case EVOLVED -> 0xFFE5484D;
        };
    }

    /** 테두리를 두른 그림과 오른쪽 아래의 레벨 */
    static void draw(PoseStack pose, Font font, Map.Entry<Ability, Integer> entry, boolean nightly, int x, int y) {
        Ability ability = entry.getKey();
        GuiComponent.fill(pose, x, y, x + SIZE + 2, y + SIZE + 2, border(ability.tier));
        GuiComponent.fill(pose, x + 1, y + 1, x + SIZE + 1, y + SIZE + 1, 0xFF34373D);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, texture(ability));
        RenderSystem.enableBlend();
        GuiComponent.blit(pose, x + 1, y + 1, 0, 0, SIZE, SIZE, SIZE, SIZE);
        // 레벨이 하나뿐인 능력은 숫자가 뜻이 없다.
        if (ability.maxLevel > 1 || entry.getValue() > 1) {
            String level = String.valueOf(entry.getValue());
            font.drawShadow(pose, level, x + SIZE + 3 - font.width(level), y + SIZE - 5, 0xFFFFFF);
        }
        // 밤에만 더해진 레벨
        if (nightly) font.drawShadow(pose, "☽", x, y - 1, 0xC0A0FF);
    }

    /** 머리 위에 띄우는 신화와 상위 스킬. x축 가운데에 맞춘다. */
    static void drawAbove(PoseStack pose, MultiBufferSource buffers, ZombieSync info) {
        List<Ability> shown = ZombieText.sorted(info).stream().map(Map.Entry::getKey)
                .filter(ability -> ability.tier == Tier.MYTHIC || ability.tier == Tier.EVOLVED).toList();
        Matrix4f matrix = pose.last().pose();
        float x = -shown.size() * (SIZE + 1) / 2F;
        for (Ability ability : shown) {
            VertexConsumer buffer = buffers.getBuffer(RenderType.text(texture(ability)));
            vertex(buffer, matrix, x, -2, 0, 1);
            vertex(buffer, matrix, x + SIZE, -2, 1, 1);
            vertex(buffer, matrix, x + SIZE, -2 - SIZE, 1, 0);
            vertex(buffer, matrix, x, -2 - SIZE, 0, 0);
            x += SIZE + 1;
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float u, float v) {
        buffer.vertex(matrix, x, y, 0).color(255, 255, 255, 255).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
