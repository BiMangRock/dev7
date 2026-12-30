package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;

/** 어떤 높이의 위나 아래만 그린다. 발끝부터 돌이 되는 몸을 색과 돌 그림으로 나누어 그릴 때 쓴다. */
final class Waterline implements VertexConsumer {
    private static final int SIZE = 5;

    private final VertexConsumer target;
    private final Vector4f foot;
    private final Vector4f up;
    private final float line;
    private final boolean above;
    private float[][] corners = new float[4][];
    private int count;

    /** pose는 발밑에 놓여 있고 Y가 위다. line은 발밑에서 잰 높이(블록) */
    Waterline(VertexConsumer target, PoseStack pose, float line, boolean above) {
        this.target = target;
        Matrix4f matrix = pose.last().pose();
        foot = new Vector4f(0, 0, 0, 1);
        foot.transform(matrix);
        up = new Vector4f(0, 1, 0, 0);
        up.transform(matrix);
        this.line = line;
        this.above = above;
    }

    /** 선에서 떨어진 거리. 그릴 쪽이 양수다. */
    private float side(float[] corner) {
        float high = (corner[0] - foot.x()) * up.x() + (corner[1] - foot.y()) * up.y() + (corner[2] - foot.z()) * up.z() - line;
        return above ? high : -high;
    }

    /** 네 꼭짓점이 모이면 선에서 잘라 남은 쪽만 넘긴다. */
    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        corners[count++] = new float[]{x, y, z, u, v};
        if (count < 4) return;
        count = 0;
        float[][] kept = new float[8][];
        int left = 0;
        for (int i = 0; i < 4; i++) {
            float[] from = corners[i], to = corners[(i + 1) % 4];
            float a = side(from), b = side(to);
            if (a >= 0) kept[left++] = from;
            if (a >= 0 == b >= 0) continue;
            float[] cut = new float[SIZE];
            for (int j = 0; j < SIZE; j++) cut[j] = from[j] + (to[j] - from[j]) * a / (a - b);
            kept[left++] = cut;
        }
        for (int i = 1; i + 1 < left; i += 2) {
            for (float[] corner : new float[][]{kept[0], kept[i], kept[i + 1], kept[Math.min(i + 2, left - 1)]}) {
                target.vertex(corner[0], corner[1], corner[2], red, green, blue, alpha, corner[3], corner[4], overlay, light, nx, ny, nz);
            }
        }
    }

    // 모델은 위의 방법으로만 그린다. 나머지는 그대로 넘긴다.

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        target.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        target.color(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        target.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        target.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        target.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        target.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        target.endVertex();
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        target.defaultColor(red, green, blue, alpha);
    }

    @Override
    public void unsetDefaultColor() {
        target.unsetDefaultColor();
    }
}
