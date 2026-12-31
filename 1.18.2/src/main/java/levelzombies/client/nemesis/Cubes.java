package levelzombies.client.nemesis;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.mob.Flora;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** 도안의 색 상자를 그대로 놓는 손. 길이는 1/16블록, 발밑이 0, 앞이 +Z다. */
final class Cubes {
    private static final ResourceLocation WHITE = LevelZombies.id("textures/entity/white.png");
    private static final RenderType SOLID = RenderType.entityCutoutNoCull(WHITE), CLEAR = RenderType.entityTranslucent(WHITE);
    static final double PI = Math.PI, TAU = PI * 2;
    private static final int[][] FACES = {{0, 1, 2, 1}, {0, 1, 2, -1}, {1, 2, 0, 1}, {1, 2, 0, -1}, {2, 0, 1, 1}, {2, 0, 1, -1}};
    private static final double[][] STRAIGHT = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};

    private final float[] m;
    private final float[][] edge = new float[3][3];
    private final MultiBufferSource buffers;
    private final int light;
    /** 창 안에서는 눈이 원점에 있지 않아서 뒷면을 가려낼 수 없다. */
    private final boolean flat;
    /** 가장 긴 변이 이보다 짧은 조각은 멀리서 건너뛴다. */
    private final double least;
    /** 옮겨 놓기 */
    private double dx, dy, dz;

    private Cubes(float[] matrix, MultiBufferSource buffers, int light, double least, boolean flat) {
        m = matrix;
        this.buffers = buffers;
        this.light = light;
        this.least = least;
        this.flat = flat;
    }

    /** pose는 지금 한 칸이 1/16블록이 아니라 한 블록이고, y가 위다. */
    static Cubes at(PoseStack pose, MultiBufferSource buffers, int light, double least, boolean flat) {
        pose.pushPose();
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        Cubes cubes = new Cubes(Flora.store(pose.last().pose()), buffers, light, least, flat);
        pose.popPose();
        return cubes;
    }

    /** 게임 모델의 좌표(y가 아래, 발밑이 24)에서 시작한다. */
    static Cubes on(PoseStack pose, MultiBufferSource buffers, int light, double least) {
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        pose.mulPose(Vector3f.XP.rotationDegrees(180));
        Cubes cubes = at(pose, buffers, light, least, false);
        pose.popPose();
        return cubes;
    }

    Cubes shift(double x, double y, double z) {
        dx = x;
        dy = y;
        dz = z;
        return this;
    }

    // ---- 놓기 ----

    void box(double x, double y, double z, double wide, double high, double deep, int color) {
        put(x, y, z, wide, high, deep, color, 1, false, STRAIGHT);
    }

    void lit(double x, double y, double z, double wide, double high, double deep, int color) {
        put(x, y, z, wide, high, deep, color, 1, true, STRAIGHT);
    }

    void lit(double x, double y, double z, double size, int color) {
        put(x, y, z, size, size, size, color, 1, true, STRAIGHT);
    }

    /** 비치는 빛 */
    void ghost(double x, double y, double z, double wide, double high, double deep, int color, double alpha) {
        put(x, y, z, wide, high, deep, color, alpha, true, STRAIGHT);
    }

    /** 제자리에서 돌린 상자 (라디안) */
    void box(double x, double y, double z, double wide, double high, double deep, int color, double rx, double ry, double rz) {
        put(x, y, z, wide, high, deep, color, 1, false, turned(rx, ry, rz));
    }

    void lit(double x, double y, double z, double wide, double high, double deep, int color, double rx, double ry, double rz) {
        put(x, y, z, wide, high, deep, color, 1, true, turned(rx, ry, rz));
    }

    /** 위아래에 테를 두른 쇠판 */
    void slab(double x, double y, double z, double wide, double high, double deep, int color, int bright, int dark) {
        box(x, y, z, wide, high, deep, color);
        box(x, y + high * 0.42, z, wide + 0.4, high * 0.24, deep + 0.4, bright);
        box(x, y - high * 0.42, z, wide + 0.3, high * 0.22, deep + 0.3, dark);
    }

    private static double[][] turned(double x, double y, double z) {
        double a = Math.cos(x), b = Math.sin(x), c = Math.cos(y), d = Math.sin(y), e = Math.cos(z), f = Math.sin(z);
        return new double[][]{{c * e, a * f + b * e * d, b * f - a * e * d}, {-c * f, a * e - b * f * d, b * e + a * f * d}, {d, -b * c, a * c}};
    }

    private void put(double x, double y, double z, double wide, double high, double deep, int color, double alpha, boolean glow, double[][] axes) {
        if (Math.max(wide, Math.max(high, deep)) < least || wide <= 0 || high <= 0 || deep <= 0) return;
        x += dx;
        y += dy;
        z += dz;
        double[] half = {wide / 2, high / 2, deep / 2};
        float red = (color >> 16 & 255) / 255F, green = (color >> 8 & 255) / 255F, blue = (color & 255) / 255F;
        float cx = (float) (m[0] * x + m[4] * y + m[8] * z + m[12]), cy = (float) (m[1] * x + m[5] * y + m[9] * z + m[13]), cz = (float) (m[2] * x + m[6] * y + m[10] * z + m[14]);
        for (int k = 0; k < 3; k++) {
            double[] axis = axes[k];
            for (int c = 0; c < 3; c++) edge[k][c] = (float) ((m[c] * axis[0] + m[4 + c] * axis[1] + m[8 + c] * axis[2]) * half[k]);
        }
        VertexConsumer buffer = buffers.getBuffer(alpha < 1 ? CLEAR : SOLID);
        int bright = glow ? LightTexture.FULL_BRIGHT : light;
        for (int[] face : FACES) {
            float[] u = edge[face[0]], v = edge[face[1]], n = edge[face[2]];
            int side = face[3];
            float px = cx + n[0] * side, py = cy + n[1] * side, pz = cz + n[2] * side;
            if (!flat && (px * n[0] + py * n[1] + pz * n[2]) * side > 0) continue;
            float size = side / (float) Math.max(1e-6, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]));
            for (int corner = 0; corner < 4; corner++) {
                int a = corner == 0 || corner == 3 ? -1 : 1, b = corner < 2 ? -1 : 1;
                buffer.vertex(px + u[0] * a + v[0] * b, py + u[1] * a + v[1] * b, pz + u[2] * a + v[2] * b, red, green, blue, (float) alpha,
                        0.5F, 0.5F, OverlayTexture.NO_OVERLAY, bright, n[0] * size, n[1] * size, n[2] * size);
            }
        }
    }

    /** 언제나 보는 사람을 향하는 그림 */
    void sign(ResourceLocation texture, double x, double y, double z, double size) {
        float cx = (float) (m[0] * x + m[4] * y + m[8] * z + m[12]), cy = (float) (m[1] * x + m[5] * y + m[9] * z + m[13]), cz = (float) (m[2] * x + m[6] * y + m[10] * z + m[14]);
        float half = (float) (size / 2 * Math.sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]));
        // 게임이 넘겨주는 좌표는 이미 보는 사람을 기준으로 돌아가 있다. 1.20.1도 1.18.2도 같다.
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] c : corners) buffer.vertex(cx + c[0] * half, cy + c[1] * half, cz, 1, 1, 1, 1, c[2], c[3], OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0, 1, 0);
    }

    // ---- 계산 ----

    static double wrap(double value) {
        return value - Math.floor(value);
    }

    static double sin(double value) {
        return Math.sin(value);
    }

    static double cos(double value) {
        return Math.cos(value);
    }

    static double dice(double i, double j) {
        double value = Math.sin(i * 127.1 + j * 311.7 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }
}
