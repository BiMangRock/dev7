package levelzombies.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** 플레이어를 2칸짜리 조각으로 나눈 것. 그 사람이 입은 스킨의 색을 그대로 쓴다. */
final class PlayerShape {
    /** 앞은 +Z이고 발밑이 0이다. arm이면 어깨를 따라 도는 팔의 조각이다. */
    record Bit(double x, double y, double z, int color, boolean arm) {
    }

    /** 몸의 한 부분: 가운데 x, 아래 y, 크기, 그림의 자리, 겉옷 그림의 자리 */
    private record Part(double x, double y, int wide, int high, int deep, int u, int v, int overU, int overV, boolean arm) {
    }

    private static final Part[] PARTS = {
            new Part(0, 24, 8, 8, 8, 0, 0, 32, 0, false), new Part(0, 12, 8, 12, 4, 16, 16, 16, 32, false),
            new Part(-6, 12, 4, 12, 4, 40, 16, 40, 32, true), new Part(6, 12, 4, 12, 4, 32, 48, 48, 48, true),
            new Part(-2, 0, 4, 12, 4, 0, 16, 0, 32, false), new Part(2, 0, 4, 12, 4, 16, 48, 0, 48, false)};
    /** 스킨을 읽을 수 없을 때의 색: 머리, 몸, 팔, 다리 */
    private static final int[] PLAIN = {0xC48A66, 0x20A0A0, 0xC48A66, 0xC48A66, 0x40408C, 0x40408C};

    private PlayerShape() {
    }

    static List<Bit> of(LivingEntity body) {
        try (NativeImage skin = body instanceof AbstractClientPlayer player ? read(player) : null) {
            boolean slim = body instanceof AbstractClientPlayer player && player.getModelName().equals("slim");
            List<Bit> bits = new ArrayList<>();
            for (int i = 0; i < PARTS.length; i++) cut(PARTS[i], skin, slim, PLAIN[i], bits);
            return bits;
        }
    }

    /** 스킨은 그래픽 카드에만 있으므로 되읽는다. 죽을 때 한 번만 한다. */
    private static NativeImage read(AbstractClientPlayer player) {
        RenderSystem.bindTexture(Minecraft.getInstance().getTextureManager().getTexture(player.getSkinTextureLocation()).getId());
        int wide = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH), high = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (wide < 64 || high != wide) return null;
        NativeImage image = new NativeImage(wide, high, false);
        image.downloadTexture(0, false);
        return image;
    }

    private static void cut(Part part, NativeImage skin, boolean slim, int plain, List<Bit> bits) {
        int w = part.wide, h = part.high, d = part.deep, inSkin = part.arm && slim ? 3 : w;
        for (int x = 0; x < w; x += 2) {
            for (int y = 0; y < h; y += 2) {
                for (int z = 0; z < d; z += 2) {
                    boolean front = z + 2 >= d, back = z == 0, right = x == 0, left = x + 2 >= w, top = y + 2 >= h;
                    if (!front && !back && !right && !left && !top && y > 0) continue;
                    // 그림에서의 자리. 앞면은 왼쪽이 그 사람의 오른쪽이다.
                    int u, v = d + h - 2 - y, across = x * inSkin / w;
                    if (front) u = d + across;
                    else if (back) u = d + inSkin + d + inSkin - 1 - across;
                    else if (right) u = z;
                    else if (left) u = d + inSkin + d - 1 - z;
                    else {
                        u = d + across;
                        v = z;
                    }
                    int color = skin == null ? plain : pick(skin, part, u, v);
                    bits.add(new Bit(part.x - w / 2.0 + x + 1, part.y + y + 1, z + 1 - d / 2.0, color, part.arm));
                }
            }
        }
    }

    private static int pick(NativeImage skin, Part part, int u, int v) {
        int scale = skin.getWidth() / 64, over = skin.getPixelRGBA((part.overU + u) * scale, (part.overV + v) * scale);
        int color = (over >>> 24) > 128 ? over : skin.getPixelRGBA((part.u + u) * scale, (part.v + v) * scale);
        return (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255;
    }
}
