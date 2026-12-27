package levelzombies.client.fx;

import com.google.gson.Gson;
import levelzombies.LevelZombies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 도안 페이지에서 옮긴 모델 하나. 상자와, 그림의 윤곽을 따라 두께를 준 조각으로 되어 있다.
 * 자세마다 꼭짓점을 미리 옮겨 두고 돌려쓴다. 좌표는 앞이 -Z, 위가 +Y이고 길이는 1/16블록이다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
final class Sculpture {
    /** 면 하나의 값: 꼭짓점 넷의 자리와 그림 자리, 바깥 방향, 크기 */
    static final int CORNER = 5, NORMAL = CORNER * 4, SIZE = NORMAL + 3, STRIDE = SIZE + 1;
    /** 동작 하나를 이만큼의 자세로 나눈다. */
    private static final int FRAMES = 14;
    private static final String FOLDER = "sculptures";
    private static final float RADIANS = (float) (Math.PI / 180);
    private static final Map<String, Sculpture> ALL = new HashMap<>();

    // 파일의 모양. 도안 페이지의 것 그대로다.
    private static final class Data {
        private int tw, th;
        private Object[][] groups;
        private Object[][] cubes;
        private Object[][] sprites;
        private float[][] plates;
        private Map<String, ClipData> anim;
    }

    private static final class ClipData {
        private float length;
        private Map<String, TrackData> tracks;
    }

    private static final class TrackData {
        private float[][] rotation;
        private float[][] position;
        private float[][] scale;
    }

    /** 뼈들의 지금 자세. 회전은 도(°) */
    static final class Pose {
        private final Sculpture model;
        private final float[] turn, move, size;

        private Pose(Sculpture model) {
            this.model = model;
            turn = new float[model.parents.length * 3];
            move = new float[model.parents.length * 3];
            size = new float[model.parents.length * 3];
        }

        private void reset() {
            Arrays.fill(turn, 0);
            Arrays.fill(move, 0);
            Arrays.fill(size, 1);
        }

        void play(String clip, double time) {
            ClipData data = model.clips.get(clip);
            if (data == null) return;
            float at = (float) Mth.clamp(time, 0, data.length);
            data.tracks.forEach((name, track) -> {
                Integer bone = model.names.get(name);
                if (bone == null) return;
                for (int axis = 0; axis < 3; axis++) {
                    if (track.rotation != null) turn[bone * 3 + axis] += value(track.rotation, axis, at);
                    if (track.position != null) move[bone * 3 + axis] += value(track.position, axis, at);
                    if (track.scale != null) size[bone * 3 + axis] *= value(track.scale, axis, at);
                }
            });
        }

        /** 축은 0이 앞뒤, 1이 세로, 2가 옆 */
        void turn(String bone, int axis, double degrees) {
            turn[model.names.get(bone) * 3 + axis] += degrees;
        }

        /** 뼈를 이 자리에 놓고 이만큼 돌린다. */
        void place(String bone, Vec3 at, double tilt, double turn) {
            int index = model.names.get(bone) * 3;
            move[index] = (float) at.x;
            move[index + 1] = (float) at.y;
            move[index + 2] = (float) at.z;
            this.turn[index] = (float) Math.toDegrees(tilt);
            this.turn[index + 1] = (float) Math.toDegrees(turn);
        }

        /** 길이는 그대로 두고 굵기만 바꾼다. */
        void thin(String bone, double wide) {
            int index = model.names.get(bone) * 3;
            size[index] = size[index + 1] = (float) wide;
        }

        void scale(String bone, double scale) {
            Arrays.fill(size, model.names.get(bone) * 3, model.names.get(bone) * 3 + 3, (float) scale);
        }
    }

    final ResourceLocation texture;
    final ResourceLocation glow;
    private final int[] parents;
    private final float[] pivots;
    private final float[] rests;
    private final Map<String, Integer> names = new HashMap<>();
    private final Map<String, ClipData> clips;
    /** 가만히 있는 자세의 면들. 큰 면이 앞에 있다. */
    private final float[] rest;
    private final int[] bones;
    private final Map<String, float[]> baked = new HashMap<>();
    private final Pose pose;
    /** 매 순간 자세가 바뀌는 것이 돌려쓰는 자리. 한 장면에 같은 모델이 여럿일 수 있다. */
    private final List<float[]> spare = new ArrayList<>();
    private int spent;
    /** 가운데에서 가장 먼 꼭짓점까지 */
    private final double reach;

    private Sculpture(String name, Data data) {
        texture = LevelZombies.id("textures/sculpture/" + name + ".png");
        glow = LevelZombies.id("textures/sculpture/" + name + "_glow.png");
        clips = data.anim;
        int count = data.groups.length;
        parents = new int[count];
        pivots = new float[count * 3];
        rests = new float[count * 3];
        for (int i = 0; i < count; i++) {
            Object[] group = data.groups[i];
            names.put((String) group[0], i);
            parents[i] = ((Number) group[1]).intValue();
            System.arraycopy(floats(group[2]), 0, pivots, i * 3, 3);
            System.arraycopy(floats(group[3]), 0, rests, i * 3, 3);
        }
        Faces faces = new Faces(data.tw, data.th);
        for (Object[] cube : data.cubes) faces.cube(((Number) cube[0]).intValue(), floats(cube[1]), floats(cube[2]), ((Number) cube[3]).floatValue(), floats(cube[4]));
        if (data.plates != null) for (float[] plate : data.plates) faces.plate(plate, data.sprites[(int) plate[1]]);
        Integer[] order = new Integer[faces.count];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Float.compare(faces.values[b * STRIDE + SIZE], faces.values[a * STRIDE + SIZE]));
        rest = new float[faces.count * STRIDE];
        bones = new int[faces.count];
        for (int i = 0; i < order.length; i++) {
            System.arraycopy(faces.values, order[i] * STRIDE, rest, i * STRIDE, STRIDE);
            bones[i] = faces.bones[order[i]];
        }
        pose = new Pose(this);
        float far = 0;
        for (int o = 0; o < rest.length; o += STRIDE) {
            for (int c = o; c < o + NORMAL; c += CORNER) far = Math.max(far, rest[c] * rest[c] + rest[c + 1] * rest[c + 1] + rest[c + 2] * rest[c + 2]);
        }
        reach = Math.sqrt(far);
    }

    double reach() {
        return reach;
    }

    // ---- 읽기 ----

    @SubscribeEvent
    public static void onRegister(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) Sculpture::load);
    }

    private static void load(ResourceManager resources) {
        ALL.clear();
        Gson gson = new Gson();
        for (ResourceLocation file : resources.listResources(FOLDER, path -> path.endsWith(".json"))) {
            if (!file.getNamespace().equals(LevelZombies.ID)) continue;
            String name = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - 5);
            try (Resource resource = resources.getResource(file); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                ALL.put(name, new Sculpture(name, gson.fromJson(reader, Data.class)));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        // 처음 쓰는 순간에 그림을 읽느라 화면이 멈칫하지 않게 미리 읽어 둔다.
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        for (Sculpture model : ALL.values()) {
            textures.getTexture(model.texture);
            textures.getTexture(model.glow);
        }
        Sculptor.paintBlood();
    }

    static Sculpture get(String name) {
        Sculpture model = ALL.get(name);
        if (model == null) throw new IllegalArgumentException("없는 도안 모델: " + name);
        return model;
    }

    private static float[] floats(Object list) {
        List<?> values = (List<?>) list;
        float[] out = new float[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = ((Number) values.get(i)).floatValue();
        return out;
    }

    private static final class Faces {
        /** 그림의 이웃한 점이 비치지 않게 안으로 줄이는 폭 */
        private static final float EDGE = 0.02F;
        private final int wide, high;
        private float[] values = new float[STRIDE * 64];
        private int[] bones = new int[64];
        private int count;

        private Faces(int wide, int high) {
            this.wide = wide;
            this.high = high;
        }

        /** 왼쪽 위, 오른쪽 위, 오른쪽 아래, 왼쪽 아래 순서로 받는다. */
        private void add(int bone, float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, float left, float top, float right, float bottom) {
            float size = Math.max(length(a, b), length(b, c));
            if (Math.min(length(a, b), length(b, c)) < 1e-4F) return;
            if (values.length < (count + 1) * STRIDE) {
                values = Arrays.copyOf(values, values.length * 2);
                bones = Arrays.copyOf(bones, bones.length * 2);
            }
            float ex = EDGE * Math.signum(right - left), ey = EDGE * Math.signum(bottom - top);
            float[] u = {left + ex, right - ex, right - ex, left + ex}, v = {top + ey, top + ey, bottom - ey, bottom - ey};
            float[][] corners = {a, b, c, d};
            int o = count * STRIDE;
            for (int i = 0; i < 4; i++) {
                System.arraycopy(corners[i], 0, values, o + i * CORNER, 3);
                values[o + i * CORNER + 3] = u[i] / wide;
                values[o + i * CORNER + 4] = v[i] / high;
            }
            values[o + NORMAL] = nx;
            values[o + NORMAL + 1] = ny;
            values[o + NORMAL + 2] = nz;
            values[o + SIZE] = size;
            bones[count++] = bone;
        }

        private static float length(float[] a, float[] b) {
            return (float) Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
        }

        private static float[] p(float x, float y, float z) {
            return new float[]{x, y, z};
        }

        private void cube(int bone, float[] at, float[] size, float grow, float[] uv) {
            float w = size[0], h = size[1], d = size[2], u = uv[0], v = uv[1];
            float x0 = at[0] - grow, y0 = at[1] - grow, z0 = at[2] - grow, x1 = at[0] + w + grow, y1 = at[1] + h + grow, z1 = at[2] + d + grow;
            if (d > 0 && h > 0) {
                add(bone, p(x1, y1, z1), p(x1, y1, z0), p(x1, y0, z0), p(x1, y0, z1), 1, 0, 0, u, v + d, u + d, v + d + h);
                add(bone, p(x0, y1, z0), p(x0, y1, z1), p(x0, y0, z1), p(x0, y0, z0), -1, 0, 0, u + d + w, v + d, u + 2 * d + w, v + d + h);
            }
            if (w > 0 && d > 0) {
                add(bone, p(x0, y1, z0), p(x1, y1, z0), p(x1, y1, z1), p(x0, y1, z1), 0, 1, 0, u + d + w, v + d, u + d, v);
                add(bone, p(x0, y0, z1), p(x1, y0, z1), p(x1, y0, z0), p(x0, y0, z0), 0, -1, 0, u + d + 2 * w, v, u + d + w, v + d);
            }
            if (w > 0 && h > 0) {
                add(bone, p(x0, y1, z1), p(x1, y1, z1), p(x1, y0, z1), p(x0, y0, z1), 0, 0, 1, u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h);
                add(bone, p(x1, y1, z0), p(x0, y1, z0), p(x0, y0, z0), p(x1, y0, z0), 0, 0, -1, u + d, v + d, u + d + w, v + d + h);
            }
        }

        /** plate는 [뼈, 그림, 가운데 x, 아래 y, 가운데 z, 두께, 점 하나의 크기]. 그림은 [u, v, 가로, 세로, 윤곽]이고 윤곽은 [쪽, 줄, 시작, 길이]를 이어 붙인 것 */
        private void plate(float[] plate, Object[] sprite) {
            int bone = (int) plate[0];
            float u = ((Number) sprite[0]).floatValue(), v = ((Number) sprite[1]).floatValue(), w = ((Number) sprite[2]).floatValue(), h = ((Number) sprite[3]).floatValue(), k = plate[6];
            float x0 = plate[2] - w * k / 2, x1 = x0 + w * k, y0 = plate[3], y1 = y0 + h * k, z0 = plate[4] - plate[5] / 2, z1 = plate[4] + plate[5] / 2;
            add(bone, p(x0, y1, z1), p(x1, y1, z1), p(x1, y0, z1), p(x0, y0, z1), 0, 0, 1, u, v, u + w, v + h);
            add(bone, p(x1, y1, z0), p(x0, y1, z0), p(x0, y0, z0), p(x1, y0, z0), 0, 0, -1, u + w, v, u, v + h);
            float[] edges = floats(sprite[4]);
            for (int i = 0; i < edges.length; i += 4) {
                int side = (int) edges[i];
                float row = edges[i + 1], start = edges[i + 2], length = edges[i + 3];
                if (side < 2) {
                    float y = y1 - (row + side) * k, a = x0 + start * k, b = a + length * k;
                    add(bone, p(a, y, z0), p(b, y, z0), p(b, y, z1), p(a, y, z1), 0, side == 1 ? -1 : 1, 0, u + start, v + row + 0.3F, u + start + length, v + row + 0.7F);
                } else {
                    float x = x0 + (row + side - 2) * k, a = y1 - start * k, b = a - length * k;
                    add(bone, p(x, a, z0), p(x, a, z1), p(x, b, z1), p(x, b, z0), side == 2 ? -1 : 1, 0, 0, u + row + 0.3F, v + start, u + row + 0.7F, v + start + length);
                }
            }
        }
    }

    /** 키 사이를 부드럽게 잇는다. 한 바퀴씩 도는 것과 잘게 나눈 것은 곧게 잇는다. */
    private static float value(float[][] keys, int axis, float time) {
        if (keys.length == 1) return keys[0][axis + 1];
        int i = 0;
        while (i < keys.length - 2 && time > keys[i + 1][0]) i++;
        float[] a = keys[i], b = keys[i + 1];
        float k = b[0] > a[0] ? Mth.clamp((time - a[0]) / (b[0] - a[0]), 0, 1) : 1;
        if (keys.length <= 24 && Math.abs(b[2] - a[2]) <= 200 && Math.abs(b[3] - a[3]) <= 200) k = k * k * (3 - 2 * k);
        return a[axis + 1] + (b[axis + 1] - a[axis + 1]) * k;
    }

    // ---- 자세 ----

    /** 동작의 part(0~1)만큼 간 모습 */
    float[] frozen(String clip, double part) {
        ClipData data = clips.get(clip);
        int frame = data == null ? 0 : (int) Math.round(Mth.clamp(part, 0, 1) * FRAMES);
        return baked.computeIfAbsent(data == null ? "" : clip + frame, key -> {
            pose.reset();
            if (data != null) pose.play(clip, data.length * frame / FRAMES);
            return bake(new float[rest.length]);
        });
    }

    float[] posed(Consumer<Pose> change) {
        pose.reset();
        change.accept(pose);
        if (spent == spare.size()) spare.add(new float[rest.length]);
        return bake(spare.get(spent++));
    }

    void rewind() {
        spent = 0;
    }

    private float[] bake(float[] into) {
        float[][] places = new float[parents.length][];
        for (int i = 0; i < parents.length; i++) {
            float[] own = bone(i);
            places[i] = parents[i] < 0 ? own : multiply(places[parents[i]], own);
        }
        for (int i = 0, o = 0; i < bones.length; i++, o += STRIDE) {
            float[] m = places[bones[i]];
            for (int c = o; c < o + NORMAL; c += CORNER) {
                float x = rest[c], y = rest[c + 1], z = rest[c + 2];
                into[c] = m[0] * x + m[1] * y + m[2] * z + m[3];
                into[c + 1] = m[4] * x + m[5] * y + m[6] * z + m[7];
                into[c + 2] = m[8] * x + m[9] * y + m[10] * z + m[11];
                into[c + 3] = rest[c + 3];
                into[c + 4] = rest[c + 4];
            }
            // 바깥 방향은 두 변에서 다시 구한다. 납작하게 눌린 뼈에서도 맞다.
            int n = o + NORMAL;
            float nx = m[0] * rest[n] + m[1] * rest[n + 1] + m[2] * rest[n + 2], ny = m[4] * rest[n] + m[5] * rest[n + 1] + m[6] * rest[n + 2], nz = m[8] * rest[n] + m[9] * rest[n + 1] + m[10] * rest[n + 2];
            float ax = into[o + CORNER] - into[o], ay = into[o + CORNER + 1] - into[o + 1], az = into[o + CORNER + 2] - into[o + 2];
            float bx = into[o + 3 * CORNER] - into[o], by = into[o + 3 * CORNER + 1] - into[o + 1], bz = into[o + 3 * CORNER + 2] - into[o + 2];
            float cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx, length = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (cx * nx + cy * ny + cz * nz < 0) length = -length;
            boolean gone = Math.abs(length) < 1e-7F;
            into[n] = gone ? 0 : cx / length;
            into[n + 1] = gone ? 0 : cy / length;
            into[n + 2] = gone ? 0 : cz / length;
            into[o + SIZE] = gone ? 0 : rest[o + SIZE];
        }
        return into;
    }

    /** 돌고 커지는 자리는 뼈의 가운데다. 옆, 세로, 앞뒤 순서로 돈다. */
    private float[] bone(int i) {
        int o = i * 3;
        float rx = (rests[o] + pose.turn[o]) * RADIANS, ry = (rests[o + 1] + pose.turn[o + 1]) * RADIANS, rz = (rests[o + 2] + pose.turn[o + 2]) * RADIANS;
        float cx = Mth.cos(rx), sx = Mth.sin(rx), cy = Mth.cos(ry), sy = Mth.sin(ry), cz = Mth.cos(rz), sz = Mth.sin(rz);
        float a = pose.size[o], b = pose.size[o + 1], c = pose.size[o + 2];
        float[] m = {cy * cz * a, (sx * sy * cz - cx * sz) * b, (cx * sy * cz + sx * sz) * c, 0,
                cy * sz * a, (sx * sy * sz + cx * cz) * b, (cx * sy * sz - sx * cz) * c, 0,
                -sy * a, sx * cy * b, cx * cy * c, 0};
        for (int row = 0; row < 3; row++) {
            m[row * 4 + 3] = pivots[o + row] + pose.move[o + row] - m[row * 4] * pivots[o] - m[row * 4 + 1] * pivots[o + 1] - m[row * 4 + 2] * pivots[o + 2];
        }
        return m;
    }

    private static float[] multiply(float[] a, float[] b) {
        float[] m = new float[12];
        for (int row = 0; row < 12; row += 4) {
            for (int column = 0; column < 4; column++) {
                m[row + column] = a[row] * b[column] + a[row + 1] * b[column + 4] + a[row + 2] * b[column + 8] + (column == 3 ? a[row + 3] : 0);
            }
        }
        return m;
    }
}
