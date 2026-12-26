package levelzombies.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;

import java.util.ArrayList;
import java.util.List;

/** 발밑에서 잰 높이가 low와 high 사이인 부분만 잘라서 그린다. 네모마다 경계에서 반듯하게 자른다. */
final class CutConsumer implements VertexConsumer {
    /** 자리 셋, 색 넷, 무늬 둘, 높이 */
    private static final int SIZE = 10;

    private final VertexConsumer inner;
    private final Matrix4f toModel;
    private final float feet;
    private final float low;
    private final float high;
    private final float[][] corners = new float[4][];
    private int count;

    /**
     * @param toModel 그려지는 좌표를 모델의 좌표로 되돌리는 행렬. 모델의 좌표는 Y가 아래로 갈수록 크다.
     * @param feet    모델의 좌표에서 발밑의 Y
     */
    CutConsumer(VertexConsumer inner, Matrix4f toModel, float feet, float low, float high) {
        this.inner = inner;
        this.toModel = toModel;
        this.feet = feet;
        this.low = low;
        this.high = high;
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        Vector4f place = new Vector4f(x, y, z, 1);
        place.transform(toModel);
        corners[count++] = new float[]{x, y, z, red, green, blue, alpha, u, v, feet - place.y()};
        if (count < 4) return;
        count = 0;
        float[][] shape = cut(cut(corners.clone(), high, false), low, true);
        // 모서리가 넷보다 많으면 네모 여럿으로 나눈다.
        for (int i = 1; i + 1 < shape.length; i += 2) {
            put(shape[0], overlay, light, nx, ny, nz);
            put(shape[i], overlay, light, nx, ny, nz);
            put(shape[i + 1], overlay, light, nx, ny, nz);
            put(shape[Math.min(i + 2, shape.length - 1)], overlay, light, nx, ny, nz);
        }
    }

    private static float[][] cut(float[][] shape, float line, boolean above) {
        List<float[]> kept = new ArrayList<>(shape.length + 1);
        for (int i = 0; i < shape.length; i++) {
            float[] a = shape[i], b = shape[(i + 1) % shape.length];
            boolean in = above ? a[SIZE - 1] >= line : a[SIZE - 1] <= line;
            boolean next = above ? b[SIZE - 1] >= line : b[SIZE - 1] <= line;
            if (in) kept.add(a);
            if (in == next) continue;
            float k = (line - a[SIZE - 1]) / (b[SIZE - 1] - a[SIZE - 1]);
            float[] middle = new float[SIZE];
            for (int j = 0; j < SIZE; j++) middle[j] = a[j] + (b[j] - a[j]) * k;
            kept.add(middle);
        }
        return kept.toArray(new float[0][]);
    }

    private void put(float[] at, int overlay, int light, float nx, float ny, float nz) {
        inner.vertex(at[0], at[1], at[2], at[3], at[4], at[5], at[6], at[7], at[8], overlay, light, nx, ny, nz);
    }

    // ---- 모델은 위의 한 가지로만 그린다 ----

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
    }

    @Override
    public void unsetDefaultColor() {
    }
}
