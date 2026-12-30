package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Matrix4f;

import java.nio.FloatBuffer;

/** 지금 화면에 들어오는 곳. 화면 밖의 이펙트를 그리지 않는 데 쓴다. */
public final class Sight {
    /** 걸을 때 화면이 흔들려도 가장자리가 잘리지 않게 넉넉히 본다. */
    private static final float SPARE = 0.6F;
    private static final float[] VIEW = new float[16];
    private static float wide = 100;
    private static float high = 100;
    private static float wideSlope = 100;
    private static float highSlope = 100;

    private Sight() {
    }

    /** 세계를 그리는 동안 부른다. view는 카메라에서 잰 자리를 화면 쪽으로 돌리는 행렬이다. */
    public static void look(Matrix4f view) {
        view.store(FloatBuffer.wrap(VIEW));
        float[] lens = new float[16];
        RenderSystem.getProjectionMatrix().store(FloatBuffer.wrap(lens));
        // 달릴 때의 흔들림이 섞여 있어도 되게 크기만 본다.
        wide = 1 / (float) Math.sqrt(lens[0] * lens[0] + lens[4] * lens[4]);
        high = 1 / (float) Math.sqrt(lens[1] * lens[1] + lens[5] * lens[5]);
        wideSlope = (float) Math.sqrt(1 + wide * wide);
        highSlope = (float) Math.sqrt(1 + high * high);
    }

    /** 카메라에서 잰 자리(블록)에 놓인 반지름 radius의 것이 보이는가 */
    public static boolean sees(double x, double y, double z, double radius) {
        float a = (float) x, b = (float) y, c = (float) z;
        return seesTurned(VIEW[0] * a + VIEW[4] * b + VIEW[8] * c, VIEW[1] * a + VIEW[5] * b + VIEW[9] * c, VIEW[2] * a + VIEW[6] * b + VIEW[10] * c, (float) radius);
    }

    /** 이미 화면 쪽으로 돌린 자리 */
    public static boolean seesTurned(float x, float y, float z, float radius) {
        float far = radius + SPARE, depth = -z;
        return depth > -far && Math.abs(x) < Math.max(0, depth) * wide + far * wideSlope && Math.abs(y) < Math.max(0, depth) * high + far * highSlope;
    }
}
