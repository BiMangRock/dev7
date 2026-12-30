package levelzombies.client.mob;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import levelzombies.client.Quality;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.Resource;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 꽃과 가시처럼 한꺼번에 수백 송이를 놓는 모델. 동작을 잘게 나눈 자세마다 모양을 한 번만 굳혀 두고 돌려쓴다.
 * 보이지 않는 면, 빛나지 않는 면, 멀어서 점만 한 면은 그리지 않는다. 놓은 것은 모아 두었다가 {@link #flush}에서 그림끼리 묶어 그린다.
 */
public final class Flora {
    /** 도안에서 옮긴 모델이 있는 폴더 */
    private static final String FOLDER = "bloom/";
    /** 면 하나의 값: 꼭짓점 넷의 자리와 그림 자리, 바깥 방향, 가장 긴 변 */
    private static final int CORNER = 5;
    private static final int NORMAL = CORNER * 4;
    private static final int SIZE = NORMAL + 3;
    private static final int STRIDE = SIZE + 1;
    /** 이 각도(라디안)보다 작게 보이는 면은 그리지 않는다. 1080p에서 한 점 반쯤이다. */
    private static final float SMALLEST = 0.002F;
    /** 이보다 먼 것은 그리지 않는다 (블록) */
    private static final double FAR = 72;
    private static final byte GLOWS = 1;
    /** 여섯 면이 모두 막힌 상자의 면. 뒤를 보고 있으면 그리지 않아도 된다. */
    private static final byte CLOSED = 2;

    /** 뜯긴 꽃잎을 빼는 것처럼 뼈를 따로 바꾼 모습. 이름이 같으면 같은 모습이어야 한다. */
    public record Change(String name, Consumer<BoneModel> bones) {
        public static final Change NONE = new Change("", bones -> {
        });

        /** 윤곽을 이루는 상자 count개만 남긴다. 한꺼번에 여럿 서는 모델에 쓴다. */
        public static Change simple(int count) {
            return new Change("~" + count, bones -> BoneModel.simplify(count));
        }

        /** 그 뼈와 거기에 달린 것을 모두 감춘다. */
        public static Change hiding(List<String> hidden) {
            return hidden.isEmpty() ? NONE : new Change("-" + hidden, bones -> hidden.forEach(name -> Arrays.fill(bones.bone(name).scale, 0)));
        }
    }

    private record Key(String model, String skin, String clip, int frame, String change) {
    }

    /** 굳힌 모양. 큰 면이 앞에 있어서 멀수록 뒤를 잘라 낸다. */
    static final class Shape {
        private float[] faces;
        private byte[] flags;
        private int count;
    }

    private record Item(Shape shape, float[] matrix, float[] normal, int light, int tint) {
    }

    /** 굳힌 모양을 이만큼(숫자의 개수)까지만 들고 있다. 넘으면 오래 안 쓴 것부터 버린다. */
    private static final int MOST_KEPT = 24_000_000;
    private static int kept;
    private static final LinkedHashMap<Key, Shape> SHAPES = new LinkedHashMap<>(256, 0.75F, true);
    private static final Map<String, NativeImage> IMAGES = new HashMap<>();
    /** 그림의 자리마다 얼마나 차 있는지. 자세가 달라도 같으므로 한 번만 센다. */
    private static final Map<NativeImage, Map<Long, Integer>> FILLED = new IdentityHashMap<>();
    private static final Map<String, List<Item>> QUEUE = new LinkedHashMap<>();
    /** 지금까지 그린 면의 수. 렉을 잴 때 본다. */
    public static int drawn;

    private static int drawnBefore;
    private static float strain = 1;

    /** 화면을 한 번 그릴 때마다 부른다. 지난번에 너무 많이 그렸으면 작은 면을 더 많이 빼고, 한가해지면 되돌린다. */
    public static void frame() {
        double load = (drawn - drawnBefore) / Quality.get().faces;
        drawnBefore = drawn;
        strain = (float) Math.max(1, Math.min(6, strain * Math.max(0.9, Math.min(1.5, Math.sqrt(load)))));
    }

    private Flora() {
    }

    static void clear() {
        SHAPES.clear();
        kept = 0;
        IMAGES.values().forEach(NativeImage::close);
        IMAGES.clear();
        FILLED.clear();
        QUEUE.clear();
        Baked.clear();
        Costume.clear();
    }

    /** 도안 모델의 이름을 게임의 이름으로 바꾼다. */
    public static String name(String model) {
        return FOLDER + model;
    }

    public static float length(String model, String clip) {
        return Models.get(model).length(clip);
    }

    // ---- 놓기 ----

    public static void put(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, PoseStack pose, int light) {
        put(model, skin, clip, seconds, loop, rate, pose, light, 0xFFFFFF, Change.NONE);
    }

    /** 모으지 않고 바로 그린다. 엔티티를 그리는 곳에서 쓴다. */
    public static void draw(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, PoseStack pose, MultiBufferSource buffers, int light, Change change) {
        put(model, skin, clip, seconds, loop, rate, pose, light, 0xFFFFFF, change);
        flush(buffers);
    }

    /**
     * pose는 Y가 위이고 앞이 -Z인 좌표여야 한다.
     *
     * @param clip 없으면 가만히 있는 모습
     * @param rate 1초를 몇 자세로 나누는가
     */
    public static void put(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, PoseStack pose, int light, int tint, Change change) {
        Matrix4f matrix = pose.last().pose();
        float[] m = store(matrix);
        // store는 세로줄부터 적는다.
        if (m[12] * m[12] + m[13] * m[13] + m[14] * m[14] > FAR * FAR) return;
        float[] n = store(pose.last().normal());
        QUEUE.computeIfAbsent(skin, key -> new ArrayList<>()).add(new Item(shape(model, skin, clip, seconds, loop, rate, change), m, n, light, tint));
    }

    public static float[] store(Matrix4f matrix) {
        float[] into = new float[16];
        matrix.store(FloatBuffer.wrap(into));
        return into;
    }

    public static float[] store(Matrix3f matrix) {
        float[] into = new float[9];
        for (int column = 0; column < 3; column++) {
            com.mojang.math.Vector3f axis = new com.mojang.math.Vector3f(column == 0 ? 1 : 0, column == 1 ? 1 : 0, column == 2 ? 1 : 0);
            axis.transform(matrix);
            into[column * 3] = axis.x();
            into[column * 3 + 1] = axis.y();
            into[column * 3 + 2] = axis.z();
        }
        return into;
    }

    // ---- 그리기 ----

    public static void flush(MultiBufferSource buffers) {
        QUEUE.forEach((skin, items) -> {
            if (items.isEmpty()) return;
            VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(skin)));
            for (Item item : items) draw(item, solid, false);
            VertexConsumer glow = buffers.getBuffer(RenderType.eyes(MobModels.texture(skin + "_glow")));
            for (Item item : items) draw(item, glow, true);
            items.clear();
        });
    }

    private static void draw(Item item, VertexConsumer buffer, boolean glow) {
        draw(item.shape, item.matrix, item.normal, item.light, item.tint, OverlayTexture.NO_OVERLAY, buffer, glow, 0);
    }

    /** 굳힌 모양 하나를 그린다. overlay는 다쳤을 때 덮는 색, lift는 옆면을 밝히는 정도 */
    static void draw(Shape shape, float[] m, float[] n, int around, int tint, int overlay, VertexConsumer buffer, boolean glow, float lift) {
        float[] f = shape.faces;
        float scale = (float) Math.sqrt(Math.max(square(m, 0), Math.max(square(m, 4), square(m, 8))));
        float far = (float) Math.sqrt(m[12] * m[12] + m[13] * m[13] + m[14] * m[14]);
        float smallest = Math.max(0, far - 1.5F) * SMALLEST * strain / (float) Quality.get().reach / Math.max(scale, 1e-4F);
        // 모델 좌표에서 본 눈의 자리. 뒤를 보는 면을 가려낸다.
        float[] eye = eye(m);
        if (eye == null) return;
        int light = glow ? LightTexture.FULL_BRIGHT : around;
        float red = (tint >> 16 & 255) / 255F, green = (tint >> 8 & 255) / 255F, blue = (tint & 255) / 255F;
        for (int i = 0, o = 0; i < shape.count; i++, o += STRIDE) {
            if (f[o + SIZE] < smallest) break;
            byte flags = shape.flags[i];
            if (glow && (flags & GLOWS) == 0) continue;
            float nx = f[o + NORMAL], ny = f[o + NORMAL + 1], nz = f[o + NORMAL + 2];
            boolean back = (f[o] - eye[0]) * nx + (f[o + 1] - eye[1]) * ny + (f[o + 2] - eye[2]) * nz > 0;
            if (back && (flags & CLOSED) != 0) continue;
            float x = n[0] * nx + n[3] * ny + n[6] * nz, y = n[1] * nx + n[4] * ny + n[7] * nz + lift, z = n[2] * nx + n[5] * ny + n[8] * nz;
            // 날개나 꽃잎처럼 얇은 면은 뒤쪽도 어둡지 않다.
            if (lift > 0 && (flags & CLOSED) == 0) {
                x = z = 0;
                y = 1;
            }
            for (int c = o; c < o + NORMAL; c += CORNER) {
                float px = f[c], py = f[c + 1], pz = f[c + 2];
                buffer.vertex(m[0] * px + m[4] * py + m[8] * pz + m[12], m[1] * px + m[5] * py + m[9] * pz + m[13], m[2] * px + m[6] * py + m[10] * pz + m[14],
                        red, green, blue, 1, f[c + 3], f[c + 4], overlay, light, x, y, z);
            }
            drawn++;
        }
    }

    private static float square(float[] m, int at) {
        return m[at] * m[at] + m[at + 1] * m[at + 1] + m[at + 2] * m[at + 2];
    }

    @Nullable
    private static float[] eye(float[] m) {
        float a = m[0], b = m[4], c = m[8], d = m[1], e = m[5], f = m[9], g = m[2], h = m[6], i = m[10];
        float det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (Math.abs(det) < 1e-12F) return null;
        float x = -m[12] / det, y = -m[13] / det, z = -m[14] / det;
        return new float[]{(e * i - f * h) * x + (c * h - b * i) * y + (b * f - c * e) * z,
                (f * g - d * i) * x + (a * i - c * g) * y + (c * d - a * f) * z,
                (d * h - e * g) * x + (b * g - a * h) * y + (a * e - b * d) * z};
    }

    // ---- 굳히기 ----

    private static Shape shape(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, Change change) {
        BoneModel bones = Models.get(model);
        boolean moves = clip != null && bones.has(clip);
        int frame = 0;
        if (moves) {
            double length = bones.length(clip), at = loop ? (seconds % length + length) % length : Math.max(0, Math.min(length, seconds));
            frame = (int) Math.round(at * rate);
            if (loop && frame >= Math.round(length * rate)) frame = 0;
        }
        Key key = new Key(model, skin, moves ? clip + rate : "", frame, change.name);
        Shape shape = SHAPES.get(key);
        if (shape == null) {
            bones.reset();
            if (moves) bones.play(clip, Math.min(frame / (float) rate, bones.length(clip) - 1e-4F), false, 1);
            change.bones.accept(bones);
            shape = freeze(bones, skin);
            BoneModel.simplify(BoneModel.EVERY);
            SHAPES.put(key, shape);
            kept += shape.faces.length;
            for (var old = SHAPES.values().iterator(); kept > MOST_KEPT && SHAPES.size() > 1; old.remove()) kept -= old.next().faces.length;
        }
        return shape;
    }

    /** 그리는 대신 꼭짓점을 받아 적는다. */
    private static final class Recorder implements VertexConsumer {
        private float[] values = new float[STRIDE * 64];
        private int corners;

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            int face = corners / 4 * STRIDE, corner = face + corners % 4 * CORNER;
            if (values.length < face + STRIDE) values = Arrays.copyOf(values, values.length * 2);
            values[corner] = x;
            values[corner + 1] = y;
            values[corner + 2] = z;
            values[corner + 3] = u;
            values[corner + 4] = v;
            values[face + NORMAL] = nx;
            values[face + NORMAL + 1] = ny;
            values[face + NORMAL + 2] = nz;
            corners++;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            throw new UnsupportedOperationException();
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

    private static Shape freeze(BoneModel bones, String skin) {
        Recorder recorder = new Recorder();
        PoseStack pose = new PoseStack();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        bones.render(pose, recorder, 0, 0, 1, 1, 1, 1);
        return freeze(recorder, skin);
    }

    /** drawing이 그린 것을 굳힌다. */
    static Shape freeze(Consumer<VertexConsumer> drawing, String skin) {
        Recorder recorder = new Recorder();
        drawing.accept(recorder);
        return freeze(recorder, skin);
    }

    private static Shape freeze(Recorder recorder, String skin) {
        NativeImage image = image(skin), glow = image(skin + "_glow");
        float[] f = recorder.values;
        int faces = recorder.corners / 4;
        List<Integer> seen = new ArrayList<>();
        byte[] flags = new byte[faces];
        for (int cube = 0; cube < faces; cube += 6) {
            boolean closed = true;
            for (int i = cube; i < cube + 6; i++) {
                int o = i * STRIDE;
                float size = edges(f, o);
                f[o + SIZE] = size;
                boolean flat = size < 0;
                int filled = flat ? 0 : filled(image, f, o);
                closed &= flat || filled == 2;
                if (filled == 0) continue;
                seen.add(i);
                if (filled(glow, f, o) > 0) flags[i] |= GLOWS;
            }
            if (closed) for (int i = cube; i < cube + 6; i++) flags[i] |= CLOSED;
        }
        seen.sort((a, b) -> Float.compare(f[b * STRIDE + SIZE], f[a * STRIDE + SIZE]));
        Shape shape = new Shape();
        shape.count = seen.size();
        shape.faces = new float[shape.count * STRIDE];
        shape.flags = new byte[shape.count];
        for (int i = 0; i < shape.count; i++) {
            System.arraycopy(f, seen.get(i) * STRIDE, shape.faces, i * STRIDE, STRIDE);
            shape.flags[i] = flags[seen.get(i)];
        }
        return shape;
    }

    /** 면의 긴 변. 넓이가 없는 면이면 -1이다. */
    private static float edges(float[] f, int o) {
        float a = length(f, o, o + CORNER), b = length(f, o + CORNER, o + 2 * CORNER);
        return Math.min(a, b) < 1e-4F ? -1 : Math.max(a, b);
    }

    private static float length(float[] f, int a, int b) {
        float x = f[a] - f[b], y = f[a + 1] - f[b + 1], z = f[a + 2] - f[b + 2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    /** 그 면의 그림이 비었으면 0, 뚫린 곳이 있으면 1, 꽉 찼으면 2 */
    private static int filled(NativeImage image, float[] f, int o) {
        float u0 = 1, u1 = 0, v0 = 1, v1 = 0;
        for (int c = o; c < o + NORMAL; c += CORNER) {
            u0 = Math.min(u0, f[c + 3]);
            u1 = Math.max(u1, f[c + 3]);
            v0 = Math.min(v0, f[c + 4]);
            v1 = Math.max(v1, f[c + 4]);
        }
        int x0 = Math.round(u0 * image.getWidth()), x1 = Math.max(x0 + 1, Math.round(u1 * image.getWidth()));
        int y0 = Math.round(v0 * image.getHeight()), y1 = Math.max(y0 + 1, Math.round(v1 * image.getHeight()));
        long place = (long) x0 << 48 | (long) x1 << 32 | (long) y0 << 16 | y1;
        return FILLED.computeIfAbsent(image, key -> new HashMap<>()).computeIfAbsent(place, key -> filled(image, x0, x1, y0, y1));
    }

    private static int filled(NativeImage image, int x0, int x1, int y0, int y1) {
        int full = 0, all = 0;
        for (int y = y0; y < Math.min(y1, image.getHeight()); y++) {
            for (int x = x0; x < Math.min(x1, image.getWidth()); x++) {
                all++;
                if ((image.getPixelRGBA(x, y) >>> 24) > 25) full++;
            }
        }
        return full == 0 ? 0 : full < all ? 1 : 2;
    }

    private static NativeImage image(String skin) {
        return IMAGES.computeIfAbsent(skin, key -> {
            try (Resource file = Minecraft.getInstance().getResourceManager().getResource(MobModels.texture(key))) {
                return NativeImage.read(file.getInputStream());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
}
