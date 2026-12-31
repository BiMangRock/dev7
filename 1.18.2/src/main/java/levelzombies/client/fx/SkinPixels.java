package levelzombies.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;

/** 그래픽 카드에 올라간 스킨을 되읽는다. 느리므로 한 번 읽은 것은 부른 쪽에서 간직한다. */
public final class SkinPixels {
    private SkinPixels() {
    }

    /** 다 쓰면 닫아야 한다. 옛 모양의 스킨이면 null */
    @Nullable
    static NativeImage read(ResourceLocation skin) {
        RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(skin).getId());
        int wide = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH), high = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (wide < 64 || high != wide) return null;
        NativeImage image = new NativeImage(wide, high, false);
        image.downloadTexture(0, false);
        return image;
    }

    /** 얼굴 8x8칸의 색. 머리에 겹쳐 쓴 것까지 */
    @Nullable
    public static int[] face(ResourceLocation skin) {
        try (NativeImage image = read(skin)) {
            if (image == null) return null;
            int[] face = new int[64];
            int scale = image.getWidth() / 64;
            for (int i = 0; i < 64; i++) {
                int over = image.getPixelRGBA((40 + i % 8) * scale, (8 + i / 8) * scale), color = over >>> 24 > 128 ? over : image.getPixelRGBA((8 + i % 8) * scale, (8 + i / 8) * scale);
                face[i] = (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255;
            }
            return face;
        }
    }
}
