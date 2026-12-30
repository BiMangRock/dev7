package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.BossEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** 보스마다 테두리와 채우는 무늬가 다른 체력바. 체력이 줄면 테두리도 함께 바뀐다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class BossBars {
    /** 도안의 너비와, 체력이 차는 칸의 자리와 크기 */
    private static final int WIDE = 232, LEFT = 30, LENGTH = 172, HIGH = 9;
    /** 게임이 정해 준 높이에서 체력 칸까지 내려오는 만큼. 이름과 위쪽 장식이 겹치지 않는다. */
    private static final int DROP = 13;
    /** 다음 체력바까지의 간격 */
    private static final int STEP = 48;
    private static final int ICON = 26;

    private enum Boss {
        MEDUSA("medusa_shield", 0x8FE07A), CHLORIS("flower_mercy", 0xFFB0D8), JACK("jack_mask", 0xFFD84A), LORD("dead_crown", 0xD0A8FF), DAWN("dawn_wings_5", 0xFFE27A);

        private final ResourceLocation icon;
        private final int color;

        Boss(String icon, int color) {
            this.icon = LevelZombies.id("textures/item/" + icon + ".png");
            this.color = color;
        }
    }

    /** 이름의 번역 열쇠로 알아낸 보스. 보스가 아닌 것도 null로 적어 둔다. */
    private static final Map<String, Boss> KNOWN = new HashMap<>();

    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    /** 도안의 왼쪽 위가 화면에 놓이는 자리 */
    private static int originX;
    private static int originY;

    private BossBars() {
    }

    // ---- 어느 보스인가 ----

    private static Boss bossOf(Component name) {
        if (!(name.getContents() instanceof TranslatableContents text)) return null;
        return KNOWN.computeIfAbsent(text.getKey(), BossBars::bossOf);
    }

    private static Boss bossOf(String key) {
        if (key.startsWith("levelzombies.lord.") || key.contains(".dead_lord")) return Boss.LORD;
        if (!key.startsWith("entity.levelzombies.")) return null;
        String id = key.substring("entity.levelzombies.".length());
        return id.startsWith("medusa") ? Boss.MEDUSA : id.startsWith("chloris") ? Boss.CHLORIS : id.startsWith("jack") ? Boss.JACK : id.startsWith("dawn_priest") ? Boss.DAWN : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        BossEvent bar = event.getBossEvent();
        Boss boss = bossOf(bar.getName());
        if (boss == null) return;
        event.setCanceled(true);
        event.setIncrement(STEP);
        Minecraft game = Minecraft.getInstance();
        int middle = event.getWindow().getGuiScaledWidth() / 2;
        // 여명의 교주는 구한 사람의 수가 색으로 보인다.
        int color = boss != Boss.DAWN ? boss.color : bar.getColor() == BossEvent.BossBarColor.RED ? 0xFF7A6A : bar.getColor() == BossEvent.BossBarColor.WHITE ? 0xFFFFFF : boss.color;
        Draw.text(event.getGuiGraphics(), game.font, bar.getName(), middle - game.font.width(bar.getName()) / 2F, event.getY() - 9, color);
        Gauge gauge = Gauge.of(bar.getId().hashCode(), bar.getProgress());
        draw(event.getGuiGraphics().pose(), boss, middle - WIDE / 2, event.getY() + DROP, bar.getProgress(), gauge.trail(), gauge.flashes());
    }

    // ---- 그리기 ----

    private static void draw(PoseStack pose, Boss boss, int x, int y, double health, double trail, boolean flash) {
        double t = EffectScreen.now() % 3600;
        originX = x;
        originY = y;
        matrix = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        p(LEFT - 1, -1, LENGTH + 2, HIGH + 2, 0x140E1E);
        p(LEFT, 0, LENGTH, HIGH, 0x2A2438);
        p(LEFT, 0, (int) (LENGTH * trail), HIGH, 0xFFF0D0);
        int filled = health > 0 ? Math.max(1, (int) (LENGTH * health)) : 0;
        for (int row = 0; row < HIGH; row++) {
            // 색이 같은 칸은 이어서 한 번에 그린다.
            int from = 0, color = filled > 0 ? fill(boss, 0, row, t) : 0;
            for (int i = 1; i <= filled; i++) {
                int next = i < filled ? fill(boss, i, row, t) : -1;
                if (next == color) continue;
                p(LEFT + from, row, i - from, 1, color);
                from = i;
                color = next;
            }
        }
        if (filled > 0 && filled < LENGTH) p(LEFT + filled - 1, 0, 1, HIGH, 0xFFFFFF);
        if (flash) quad(LEFT, 0, LENGTH, HIGH, 0xFFFFFF, 190);
        switch (boss) {
            case MEDUSA -> medusa(t, health);
            case CHLORIS -> chloris(t, health);
            case JACK -> jack(t, health);
            case LORD -> lord(t, health);
            case DAWN -> dawn(t, health);
        }
        Tesselator.getInstance().end();

        int size = ICON + (flash ? 3 : 0);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, boss.icon);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        icon(LEFT - size / 2 - 5, 4 - size / 2, size, false);
        icon(WIDE - LEFT + size / 2 + 5 - size, 4 - size / 2, size, true);
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    private static void icon(int x, int y, int size, boolean mirrored) {
        float left = originX + x, top = originY + y, u = mirrored ? 1 : 0;
        buffer.vertex(matrix, left, top + size, 0).uv(u, 1).endVertex();
        buffer.vertex(matrix, left + size, top + size, 0).uv(1 - u, 1).endVertex();
        buffer.vertex(matrix, left + size, top, 0).uv(1 - u, 0).endVertex();
        buffer.vertex(matrix, left, top, 0).uv(u, 0).endVertex();
    }

    /** y는 체력 칸의 윗줄에서 잰다. */
    private static void p(double x, double y, int wide, int high, int color) {
        quad((int) Math.floor(x), (int) Math.floor(y), wide, high, color, 255);
    }

    private static void quad(int x, int y, int wide, int high, int color, int alpha) {
        if (wide <= 0 || high <= 0) return;
        float left = originX + x, top = originY + y, right = left + wide, low = top + high;
        int red = color >> 16 & 255, green = color >> 8 & 255, blue = color & 255;
        buffer.vertex(matrix, left, low, 0).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, right, low, 0).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, right, top, 0).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, left, top, 0).color(red, green, blue, alpha).endVertex();
    }

    private static double wrap(double value, double length) {
        return ((value % length) + length) % length;
    }

    private static double dice(double i, double j) {
        double value = Math.sin(i * 127.1 + j * 311.7 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    // ---- 채우는 무늬 ----

    private static final int[][] GLASS = {{0xFFE27A, 0xFFB84A}, {0xC89AFF, 0xFF9AC0}, {0x8ADCFF, 0xFFE27A}};

    private static int fill(Boss boss, int x, int y, double t) {
        switch (boss) {
            case MEDUSA -> {
                // 엇갈려 겹친 비늘
                int u = (x + (y >> 2) % 2 * 3) % 6, v = y % 4;
                return v == 3 || (u == 0 || u == 5) && v > 1 ? 0x14532D : v == 0 ? 0x7BE27A : u == 2 && v == 1 ? 0xC8FFB0 : 0x2F9E4A;
            }
            case CHLORIS -> {
                // 흘러가는 꽃잎
                double u = wrap(x - t * 9, 11), d = Math.abs(u - 5) + Math.abs(y - 4 + Math.sin(Math.floor((x - t * 9) / 11) * 2) * 1.5);
                return d < 1.2 ? 0xFFF0A0 : d < 3 ? 0xFFD6EA : y < 2 ? 0xFF9FCB : y > 6 ? 0xB03070 : 0xEF5F9F;
            }
            case JACK -> {
                // 광대 옷의 마름모
                double u = wrap(x + t * 6, 12) - 6, d = Math.abs(u) * 0.75 + Math.abs(y - 4);
                return d < 4.2 ? y < 3 ? 0xFF7A66 : 0xE83A38 : y < 3 ? 0x6A8CFF : 0x2F55D8;
            }
            case LORD -> {
                // 일렁이는 영혼의 불
                double v = Math.sin(x * 0.13 - t * 2 + y * 0.6) + Math.sin(x * 0.31 + t * 3.1 - y * 0.4);
                return v > 1.1 ? 0xD8B4FF : v > 0.2 ? 0x9A5CE8 : v > -0.8 ? 0x6A30B8 : 0x411A7C;
            }
            default -> {
                // 빛이 훑고 지나가는 색유리
                int u = x % 14;
                if (u == 0 || y == (u < 7 ? 4 : 6) && u % 7 > 0 || u == 7 && y < 5) return 0x5A3A12;
                if (wrap(x - t * 46 - y, 120) < 10) return 0xFFFFFF;
                return GLASS[x / 14 % 3][y > (u < 7 ? 4 : 6) || u > 7 ? 1 : 0];
            }
        }
    }

    // ---- 테두리 ----

    /** 돌 테두리에 굳은 뱀 넷. 체력이 줄 때마다 하나씩 깨어나 기어 다닌다. */
    private static void medusa(double t, double health) {
        for (int x = LEFT - 3; x < LEFT + LENGTH + 3; x += 4) {
            for (int y : new int[]{-3, -2, HIGH + 1, HIGH + 2}) {
                double k = dice(x >> 2, y);
                p(x, y, Math.min(4, LEFT + LENGTH + 3 - x), 1, k < 0.3 ? 0x5D635C : k < 0.7 ? 0x767D72 : 0x8F968A);
            }
        }
        int awake = 1 + (int) ((1 - health) * 3.9);
        for (int s = 0; s < 4; s++) {
            boolean on = s < awake, top = s % 2 == 0;
            int length = on ? 58 : 30;
            double head = wrap(s * 47 + (on ? t * 11 : 0), LENGTH + length) - 4;
            for (int i = 0; i < length; i++) {
                int x = (int) Math.floor(LEFT + head - i);
                if (x < LEFT - 4 || x > LEFT + LENGTH + 3) continue;
                long y = (top ? -5 : HIGH + 4) + Math.round(1.8 * Math.sin((head - i) * 0.28));
                p(x, y, 1, 3, on ? i % 6 < 2 ? 0xC8F060 : i % 2 > 0 ? 0x3FAE4E : 0x2C8A40 : i % 6 < 2 ? 0x9AA094 : 0x6D746A);
                p(x, y + 2, 1, 1, on ? 0x1C5A2C : 0x4D534B);
                if (i >= 5) continue;
                p(x, y - 1, 1, 4, on ? 0x57C860 : 0x8A9184);
                if (i == 2) p(x, y, 1, 1, on ? 0xFFE04A : 0x3A3E38);
            }
            int tongue = (int) Math.floor(LEFT + head) + 1;
            if (on && wrap(t * 2 + s * 0.4, 1) < 0.35 && tongue < LEFT + LENGTH + 3) p(tongue, (top ? -4 : HIGH + 5) + Math.round(1.8 * Math.sin(head * 0.28)), 3, 1, 0xFF4A5A);
        }
    }

    /** 꽃 덩굴. 체력이 줄어든 쪽부터 말라 꽃잎을 떨군다. */
    private static void chloris(double t, double health) {
        for (int x = LEFT - 4; x < LEFT + LENGTH + 4; x++) {
            boolean dead = (x - LEFT) / (double) LENGTH > health;
            for (int s = 0; s < 2; s++) {
                long y = (s > 0 ? HIGH + 2 : -3) + Math.round(1.3 * Math.sin(x * 0.2 + s * 2));
                p(x, y, 1, 2, dead ? x % 5 > 0 ? 0x6B5638 : 0x54432C : x % 5 > 0 ? 0x3F9A3C : 0x2A7430);
                if (x % 13 != 6) continue;
                p(x - 1, y + (s > 0 ? 2 : -2), 3, 2, dead ? 0x85693E : 0x6CC84C);
                p(x, y + (s > 0 ? 3 : -3), 2, 1, dead ? 0x85693E : 0x8FE05C);
            }
        }
        int[] petals = {0xFF7AB8, 0xFFD24A, 0xF4F0FF};
        for (int i = 0; i < 9; i++) {
            int x = LEFT + 6 + i * 20, y = i % 2 > 0 ? HIGH + 4 : -5, c = petals[i % 3];
            if ((i * 20 + 6) / (double) LENGTH < health) {
                p(x - 3, y - 1, 7, 3, c);
                p(x - 1, y - 3, 3, 7, c);
                p(x - 2, y - 2, 5, 5, c);
                p(x - 1, y - 1, 3, 3, i % 3 == 1 ? 0xC0601C : 0xFFE680);
            } else {
                p(x - 1, y, 3, 3, 0x7A4A3A);
                p(x, y + 3, 1, 2, 0x5A3A2A);
                double a = wrap(t * 0.5 + i * 0.3, 1);
                p(x + Math.sin(a * 8) * 3, y + a * 16, 2, 1, 0xC88A9A);
            }
        }
    }

    /** 서커스 천막과 차례로 켜지는 전구. 체력이 얼마 안 남으면 두 배로 빨리 깜빡인다. */
    private static void jack(double t, double health) {
        p(LEFT - 3, -3, LENGTH + 6, 2, 0xFFCF3A);
        p(LEFT - 3, -1, LENGTH + 6, 1, 0xA86A10);
        p(LEFT - 3, HIGH + 1, LENGTH + 6, 2, 0xFFCF3A);
        p(LEFT - 3, HIGH + 3, LENGTH + 6, 1, 0xA86A10);
        for (int i = 0; i < 22; i++) {
            int x = LEFT - 2 + i * 8, c = i % 2 > 0 ? 0xF6EFE4 : 0xD82C34;
            p(x, -10, 8, 6, c);
            p(x + 1, -4, 6, 2, c);
            p(x + 2, -2, 4, 1, c);
            p(x, -11, 8, 1, i % 2 > 0 ? 0xFFFFFF : 0xFF6A60);
        }
        for (int i = 0; i < 23; i++) {
            boolean on = (i + (int) (t * (health < 0.35 ? 14 : 7))) % 3 == 0;
            double x = LEFT - 2 + i * 7.8;
            p(x, HIGH + 5, 3, 3, on ? 0xFFF6B0 : 0x8A5A18);
            if (!on) continue;
            p(x - 1, HIGH + 6, 5, 1, 0xFFD84A);
            p(x + 1, HIGH + 4, 1, 5, 0xFFD84A);
        }
    }

    /** 등뼈로 된 테두리와, 체력만큼 눈이 켜진 해골들 */
    private static void lord(double t, double health) {
        for (int i = 0; i < 22; i++) {
            double x = LEFT - 3 + i * 8.1;
            boolean gone = i * 8 / (double) LENGTH > health;
            for (int s = 0; s < 2; s++) {
                int y = s > 0 ? HIGH + 1 : -4;
                p(x, y, 6, 3, gone ? 0x9D967F : 0xD2CDB8);
                p(x, y + 2, 6, 1, gone ? 0x6A644F : 0x9D967F);
                p(x + 6, y + 1, 2, 1, 0x5A5444);
            }
            if (i % 3 != 1) continue;
            if (gone) p(x + 2 + i % 2, -5, 2, 1, 0x9D967F);
            else for (int j = 0; j < 4; j++) p(x + 2 - (j > 2 ? 1 : 0), -5 - j, 2, 1, j > 2 ? 0xF4F1E4 : 0xD2CDB8);
        }
        for (int i = 0; i < 12; i++) {
            boolean on = i / 12.0 < health - 0.01;
            double x = LEFT + 4 + i * 14.6, y = HIGH + 6 + (on ? Math.round(Math.sin(t * 5 + i)) : 1);
            int eye = on ? 0xB060FF : 0x241E30;
            p(x, y, 7, 5, on ? 0xE4DFCD : 0x4A4458);
            p(x + 1, y + 5, 5, 2, on ? 0xD2CDB8 : 0x3A3448);
            p(x + 1, y + 1, 2, 2, eye);
            p(x + 4, y + 1, 2, 2, eye);
            p(x + 3, y + 5, 1, 2, 0x241E30);
        }
    }

    /** 금 테두리와 햇살. 아래의 촛불이 체력이 준 만큼 꺼져 연기가 난다. */
    private static void dawn(double t, double health) {
        for (int y : new int[]{-4, HIGH}) {
            p(LEFT - 4, y, LENGTH + 8, 1, 0xFFF4B8);
            p(LEFT - 4, y + 1, LENGTH + 8, 2, 0xF0B83A);
            p(LEFT - 4, y + 3, LENGTH + 8, 1, 0x8A5A14);
        }
        for (int i = 0; i < 15; i++) {
            int x = LEFT + 2 + i * 12, length = 3 + (int) Math.floor(2.5 + 2.4 * Math.sin(t * 3 + i * 1.1)), all = length + (i == 7 ? 3 : 0);
            for (int j = 0; j < all; j++) p(x + (j < length / 2.0 ? 0 : 1), -5 - j, j < length / 2.0 ? 3 : 1, 1, j > length - 2 ? 0xFFFFFF : 0xFFE88A);
        }
        for (int i = 0; i < 9; i++) {
            double x = LEFT + 8 + i * 19.5;
            int y = HIGH + 5;
            p(x, y + 3, 3, 5, 0xF4EAD0);
            p(x - 1, y + 8, 5, 1, 0xC89028);
            if (i / 9.0 < health - 0.01) {
                int f = wrap(t * 6 + i * 0.7, 2) > 1 ? 1 : 0;
                p(x + 1, y - f, 1, 3 + f, 0xFFB030);
                p(x + 1, y + 1, 1, 1, 0xFFFBD0);
            } else p(x + 1, y + 1 - wrap(t * 4 + i, 5), 1, 1, 0x9A94A0);
        }
    }
}
