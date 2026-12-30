package levelzombies.client.fx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Vector4f;
import levelzombies.LevelZombies;
import levelzombies.ability.BodySize;
import levelzombies.client.Quality;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntUnaryOperator;

/**
 * 도안 모델, 출렁이는 겉면, 흙덩이, 빛을 매 순간 새로 놓는 이펙트. 스킬 바닥의 도안은 모두 이것으로 그린다.
 * 멀어서 점만 한 면, 뒤를 보는 면, 화면 밖에 있는 것은 그리지 않는다. 한꺼번에 너무 많이 나오면 작은 면부터 뺀다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
class Sculptor extends Strokes {
    interface Scene {
        void draw(Sculptor stage, double time);
    }

    /** 겉면의 한 점. foam은 거품이 앉는 정도, shade는 밝기, u와 v는 물결이 흐르는 자리 */
    record Point(double x, double y, double z, double foam, double shade, double u, double v) {
    }

    interface Surface {
        /** around는 둘레(0~1), out은 안팎(0~1) */
        Point at(double around, double out);
    }

    /** 흐르는 것의 빛깔. 마지막 색이 거품이다. */
    enum Liquid {
        STYX(0x062A32, 0x0C5058, 0x178880, 0x3CC8B0, 0x90F0DC, 0xF0FFFA),
        // 여기부터는 네모 칸으로 그린다.
        STORM(0x04243C, 0x0C4468, 0x187098, 0x38A4C8, 0x8CDCF0, 0xF4FEFF), WATER(0x083C50, 0x126880, 0x24A0B4, 0x5CD0D8, 0xB0F4F0, 0xFFFFFF),
        GORE(0x200206, 0x4C0410, 0x840A1C, 0xB81428, 0xE84450, 0xFFC0B8), LAVA(0x3A0A04, 0x8C1C04, 0xE04808, 0xFF8C18, 0xFFD048, 0xFFFBE0),
        VENOM(0x142C04, 0x2C5408, 0x549014, 0x8CCC28, 0xC8F45C, 0xFBFFD8), WINE(0x30041A, 0x5C0A28, 0x8A1238, 0xB41E4C, 0xDC4870, 0xFFD8E0),
        GOLD(0x6C3C04, 0xA86810, 0xE0A028, 0xFFCC50, 0xFFE898, 0xFFFCE8), ABYSS(0x04100F, 0x0A2E2C, 0x14605A, 0x28A898, 0x7CF0DC, 0xF0FFFC),
        WIND(0x5C90A8, 0x88B8C8, 0xB4DCE4, 0xD8F2F4, 0xF4FDFF, 0xFFFFFF);

        private final int[] hues;
        private ResourceLocation texture;

        Liquid(int... hues) {
            this.hues = hues;
        }
    }

    /** 웅덩이 한 칸의 높이와 밝기 */
    record Level(double high, double shade) {
    }

    interface Basin {
        /** 빈 칸이면 null */
        Level at(double x, double z);
    }

    private record Item(float[] faces, float[] matrix, int tint) {
    }

    /** 네모 칸으로 그린 겉면. 면마다 꼭짓점 넷이다. */
    private record Cells(Liquid liquid, float[] corners, int quads) {
    }

    private record Sheet(Liquid liquid, int wide, int high, float[] corners) {
    }

    static final String GLOW = "bloom_glow";
    static final Vec3 O = Vec3.ZERO;
    static final double FLAT = -Math.PI / 2;
    /** 이보다 먼 것은 그리지 않는다 (블록) */
    private static final double FAR = 64;
    /** 이 각도(라디안)보다 작게 보이는 면은 그리지 않는다. 1080p에서 세 점쯤이다. */
    private static final float SMALLEST = 0.0032F;
    /** 구덩이가 나는 땅에서 이만큼 띄운다 (블록) */
    private static final double PIT_LIFT = 0.08;
    private static final float SUN_X = -0.464F, SUN_Y = 0.801F, SUN_Z = 0.38F;

    /** 피 웅덩이의 그림. 마크의 물과 용암처럼 1/16블록 점으로 된 그림을 끊어 넘긴다. */
    private static final int[] BLOOD = {0x43060F, 0x560914, 0x680C19, 0x7B1020, 0x93182A, 0xC24652};
    private static final int BLOOD_WIDE = 64, BLOOD_FRAMES = 24;
    private static final ResourceLocation[] bloods = new ResourceLocation[BLOOD_FRAMES];

    private static ShaderInstance shader;
    private static float coarse = 1;
    /** 이번 화면에 그린 면의 수 */
    private static int drawn;
    private static float[] frustum = {1, 1};

    private final Map<Sculpture, List<Item>> items = new LinkedHashMap<>();
    private final Map<Sculpture, List<Item>> sunken = new LinkedHashMap<>();
    private final List<Sheet> sheets = new ArrayList<>();
    private final List<Cells> cells = new ArrayList<>();
    /** 이번 화면의 웅덩이. 면마다 꼭짓점 넷이고, 배열은 다음 화면에서 다시 쓴다. */
    private float[] blocks = {};
    private int pond, pondFrame;
    private final List<Consumer<Solid>> soils = new ArrayList<>();
    private final List<Consumer<Solid>> airs = new ArrayList<>();
    private double zoom = 1;
    private LivingEntity rider;
    private Vec3 axisX, axisY, axisZ;
    private float light;
    private Vec3 pit;
    private double pitWide;

    Sculptor(double from, double to, Scene scene) {
        super(from, to, (strokes, time) -> scene.draw((Sculptor) strokes, time));
    }

    /** 도안을 이만큼 키워서 놓는다. */
    Sculptor zoom(double times) {
        zoom = times;
        return this;
    }

    /** 장면의 자리 대신 그 몹의 몸을 따라다니고, 몸이 향한 쪽을 앞으로 삼는다. */
    Sculptor on(LivingEntity body) {
        rider = body;
        return this;
    }

    @SubscribeEvent
    public static void onRegister(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceManager(), LevelZombies.id("sculpture"), DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
    }

    /** 화면을 그리기 시작할 때마다 부른다. 지난 화면에 그린 양에 맞춰 얼마나 성기게 그릴지 정한다. */
    static void startFrame() {
        double most = Quality.get().faces;
        if (drawn > most) coarse = Math.min(8, coarse * 1.2F);
        else if (drawn < most * 0.55) coarse = Math.max(1, coarse * 0.97F);
        drawn = 0;
        float[] m = new float[16];
        RenderSystem.getProjectionMatrix().store(FloatBuffer.wrap(m));
        frustum = new float[]{m[0], m[5]};
    }

    static int drawn() {
        return drawn;
    }

    // ---- 계산 ----

    static double lin(double from, double to, double now) {
        return clamp((now - from) / (to - from));
    }

    static double wrap(double value, double length) {
        double left = value % length;
        return left < 0 ? left + length : left;
    }

    static double bump(double a, double b, double c, double d, double now) {
        return ramp(a, b, now) * (1 - ramp(c, d, now));
    }

    /** 살짝 넘쳤다가 돌아온다. */
    static double pop(double from, double to, double now) {
        double k = lin(from, to, now) - 1;
        return k <= -1 ? 0 : 1 + 2.4 * k * k * k + 1.4 * k * k;
    }

    static double ease(double from, double to, double now) {
        return 1 - Math.pow(1 - lin(from, to, now), 3);
    }

    static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }

    static Vec3 mix(Vec3 from, Vec3 to, double part) {
        return from.add(to.subtract(from).scale(part));
    }

    /** 앞(-Z)에서 오른쪽으로 돈 자리 */
    static Vec3 around(double angle, double far, double high) {
        return new Vec3(Math.sin(angle) * far, high, -Math.cos(angle) * far);
    }

    /** 앞이 그쪽을 보게 도는 라디안 */
    static double facing(Vec3 way) {
        return Math.atan2(-way.x, -way.z);
    }

    static int blend(int a, int b, double part) {
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) mixed |= (int) Math.round(mix(a >> shift & 255, b >> shift & 255, part)) << shift;
        return mixed;
    }

    Vec3 eye() {
        return painter.cameraAt();
    }

    double face(Vec3 place) {
        Vec3 eye = eye();
        return Math.atan2(eye.x - place.x, eye.z - place.z);
    }

    /** 그 자리의 땅 높이만큼 올린다. */
    Vec3 land(Vec3 place) {
        return place.add(0, painter.floorHeight(new Vec3(place.x, 0, place.z)), 0);
    }

    // ---- 놓기 ----

    /** 세로로 돈 다음 앞뒤로 숙이고 옆으로 기운다. part는 동작이 간 정도 */
    void put(String name, String clip, double part, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        if (Math.min(Math.abs(wide), Math.min(Math.abs(high), Math.abs(deep))) < 0.015) return;
        Sculpture model = Sculpture.get(name);
        put(model, model.frozen(clip, part), at, tilt, turn, lean, wide, high, deep);
    }

    void put(String name, Vec3 at, double tilt, double turn, double lean, double size) {
        put(name, "", 0, at, tilt, turn, lean, size, size, size);
    }

    /** 땅에 서 있는 것 */
    void up(String name, Vec3 at, double turn, double size) {
        put(name, "", 0, at, 0, turn, 0, size, size, size);
    }

    /** 수평으로 눕혀 돌리는 것 */
    void lay(String name, Vec3 at, double spin, double tilt, double lean, double size, double thick) {
        put(name, "", 0, at, FLAT + tilt, lean, spin, size, size, size * thick);
    }

    /** 뼈를 매 순간 움직이는 것 */
    void actor(String name, Consumer<Sculpture.Pose> pose, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        if (Math.min(Math.abs(wide), high) < 0.015) return;
        Sculpture model = Sculpture.get(name);
        put(model, model.posed(pose), at, tilt, turn, lean, wide, high, deep);
    }

    private void put(Sculpture model, float[] faces, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        double cx = Math.cos(tilt), sx = Math.sin(tilt), cy = Math.cos(turn), sy = Math.sin(turn), cz = Math.cos(lean), sz = Math.sin(lean);
        Vec3 origin = painter.world(at).subtract(painter.camera());
        float[] m = new float[12];
        column(m, 0, (cy * cz + sy * sx * sz) * wide, cx * sz * wide, (-sy * cz + cy * sx * sz) * wide);
        column(m, 1, (-cy * sz + sy * sx * cz) * high, cx * cz * high, (sy * sz + cy * sx * cz) * high);
        column(m, 2, sy * cx * deep, -sx * deep, cy * cx * deep);
        m[3] = (float) origin.x;
        m[7] = (float) origin.y;
        m[11] = (float) origin.z;
        if (isOff(origin, model.reach() * Math.max(Math.abs(wide), Math.max(high, deep)) * axisY.y)) return;
        Item item = new Item(faces, m, 0xFFFFFF);
        items.computeIfAbsent(model, key -> new ArrayList<>()).add(item);
        if (pit != null) sunken.computeIfAbsent(model, key -> new ArrayList<>()).add(item);
    }

    private void column(float[] m, int column, double x, double y, double z) {
        m[column] = (float) (axisX.x * x + axisY.x * y + axisZ.x * z);
        m[column + 4] = (float) (axisX.y * x + axisY.y * y + axisZ.y * z);
        m[column + 8] = (float) (axisX.z * x + axisY.z * y + axisZ.z * z);
    }

    /** 카메라에서 본 자리가 화면 밖이거나 너무 먼가 */
    private boolean isOff(Vec3 at, double reach) {
        if (at.lengthSqr() > FAR * FAR) return true;
        Vector4f seen = new Vector4f((float) at.x, (float) at.y, (float) at.z, 1);
        seen.transform(painter.matrix());
        double deep = -seen.z(), more = reach * 1.5 + 0.2;
        if (deep < -more) return true;
        return Math.abs(seen.x()) * frustum[0] - deep > more * (1 + frustum[0]) || Math.abs(seen.y()) * frustum[1] - deep > more * (1 + frustum[1]);
    }

    /** 흙 블록과 조각을 놓는다. */
    void soil(Consumer<Solid> drawing) {
        soils.add(drawing);
    }

    /** 땅의 높낮이를 따르지 않는 상자들을 놓는다. 몸에 붙거나 떠 있는 것에 쓴다. */
    void air(Consumer<Solid> drawing) {
        airs.add(drawing);
    }

    /** 땅 블록 하나. size는 블록으로 잰 크기 */
    static void block(Solid ground, Vec3 at, double tilt, double turn, double lean, double size, int tint) {
        ground.box(Solid.Kind.TURF, at.x / 16, at.y / 16, at.z / 16, size, size, size, tint, tilt, turn, lean);
    }

    /** 땅에 둥근 구멍을 내고, close를 부를 때까지 놓는 것은 구멍 안으로도 보이게 한다. 울퉁불퉁한 땅이면 거짓이고 구멍을 내지 않는다. */
    boolean open(double wide) {
        Vec3 center = painter.world(O);
        double floor = painter.floorAt(center);
        if (Double.isNaN(floor) || Math.abs(floor - center.y) > 0.6) return false;
        double far = wide * axisY.y;
        for (int i = 0; i < 12; i++) {
            Vec3 edge = around(i * CIRCLE / 8, far * (i < 8 ? 0.9 : 0.45), 0);
            if (Math.abs(painter.floorAt(center.add(edge)) - floor) > 0.13 || Double.isNaN(painter.floorAt(center.add(edge)))) return false;
        }
        pit = new Vec3(center.x, floor + PIT_LIFT, center.z).subtract(painter.camera());
        pitWide = far;
        return true;
    }

    // ---- 출렁이는 겉면 ----

    /** 높낮이가 그대로 도형이 되는 겉면 */
    void sheet(Liquid liquid, int wide, int high, Surface surface) {
        int row = wide + 1, count = row * (high + 1);
        double[] places = new double[count * 3];
        Point[] points = new Point[count];
        for (int j = 0, k = 0; j <= high; j++) {
            for (int i = 0; i <= wide; i++, k++) {
                Point point = points[k] = surface.at(i / (double) wide, j / (double) high);
                Vec3 at = painter.world(new Vec3(point.x, point.y, point.z)).subtract(painter.camera());
                places[k * 3] = at.x;
                places[k * 3 + 1] = at.y;
                places[k * 3 + 2] = at.z;
            }
        }
        float[] corners = new float[count * 9];
        for (int j = 0, k = 0; j <= high; j++) {
            for (int i = 0; i <= wide; i++, k++) {
                int a = (j * row + (i > 0 ? i - 1 : wide - 1)) * 3, b = (j * row + (i < wide ? i + 1 : 1)) * 3, c = (Math.max(0, j - 1) * row + i) * 3, d = (Math.min(high, j + 1) * row + i) * 3;
                double ax = places[b] - places[a], ay = places[b + 1] - places[a + 1], az = places[b + 2] - places[a + 2], bx = places[d] - places[c], by = places[d + 1] - places[c + 1], bz = places[d + 2] - places[c + 2];
                double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, length = Math.max(1e-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
                int o = k * 9;
                // 보는 쪽을 향한 면의 밝기로 칠한다.
                if (nx * places[k * 3] + ny * places[k * 3 + 1] + nz * places[k * 3 + 2] > 0) length = -length;
                for (int axis = 0; axis < 3; axis++) corners[o + axis] = (float) places[k * 3 + axis];
                corners[o + 3] = (float) points[k].u;
                corners[o + 4] = (float) points[k].v;
                corners[o + 5] = light * shade((float) (nx / length), (float) (ny / length), (float) (nz / length));
                corners[o + 6] = (float) clamp(points[k].shade / 1.3);
                corners[o + 7] = (float) clamp(points[k].foam);
            }
        }
        sheets.add(new Sheet(liquid, wide, high, corners));
    }

    /** 네모 칸의 면을 하나씩 모은다. */
    final class Quads {
        private final Vec3 center = painter.world(O).subtract(painter.camera());
        private float[] corners = new float[36 * 256];
        private int count;

        /** 꼭짓점 넷의 자리(셋씩)와 그림 자리(둘씩). 방향은 바깥쪽 */
        void add(double[] at, double[] uv, Vec3 out, double foam, double bright) {
            if (corners.length < (count + 1) * 36) corners = java.util.Arrays.copyOf(corners, corners.length * 2);
            Vec3 way = axisX.scale(out.x).add(axisY.scale(out.y)).add(axisZ.scale(out.z)).normalize();
            float lit = light * shade((float) way.x, (float) way.y, (float) way.z);
            for (int i = 0; i < 4; i++) {
                int o = (count * 4 + i) * 9;
                double x = at[i * 3], y = at[i * 3 + 1], z = at[i * 3 + 2];
                corners[o] = (float) (center.x + axisX.x * x + axisY.x * y + axisZ.x * z);
                corners[o + 1] = (float) (center.y + axisX.y * x + axisY.y * y + axisZ.y * z);
                corners[o + 2] = (float) (center.z + axisX.z * x + axisY.z * y + axisZ.z * z);
                corners[o + 3] = (float) (uv[i * 2] / BLOOD_WIDE);
                corners[o + 4] = (float) (uv[i * 2 + 1] / BLOOD_WIDE);
                corners[o + 5] = lit;
                corners[o + 6] = (float) clamp(bright / 1.3);
                corners[o + 7] = (float) clamp(foam);
            }
            count++;
        }

        void pour(Liquid liquid) {
            if (count > 0) cells.add(new Cells(liquid, corners, count));
        }
    }

    /** 네모 칸마다 높이가 계단지는 피 웅덩이. 한 변이 cells칸이고 한 칸은 size(1/16블록)이다. 한 장면에 하나만 쓴다. */
    void pond(int cells, double size, double time, Basin basin) {
        Level[] levels = new Level[cells * cells];
        int quads = 0;
        for (int j = 0; j < cells; j++) {
            for (int i = 0; i < cells; i++) levels[j * cells + i] = basin.at((i + 0.5 - cells / 2.0) * size, (j + 0.5 - cells / 2.0) * size);
        }
        if (blocks.length < cells * cells * 5 * 36) blocks = new float[cells * cells * 5 * 36];
        Vec3 center = painter.world(O).subtract(painter.camera());
        double drift = Math.floor(time * 3), half = cells / 2.0;
        for (int j = 0; j < cells; j++) {
            for (int i = 0; i < cells; i++) {
                Level level = levels[j * cells + i];
                if (level == null) continue;
                double x = (i - half) * size, z = (j - half) * size, high = level.high, bright = shade(0, 1, 0) * level.shade;
                block(center, quads * 4, x, high, z, x + drift, z, bright);
                block(center, quads * 4 + 1, x, high, z + size, x + drift, z + size, bright);
                block(center, quads * 4 + 2, x + size, high, z + size, x + size + drift, z + size, bright);
                block(center, quads * 4 + 3, x + size, high, z, x + size + drift, z, bright);
                quads++;
                for (int side = 0; side < 4; side++) {
                    int dx = side == 0 ? 1 : side == 1 ? -1 : 0, dz = side == 2 ? 1 : side == 3 ? -1 : 0, u = i + dx, v = j + dz;
                    Level next = u < 0 || v < 0 || u >= cells || v >= cells ? null : levels[v * cells + u];
                    double low = next == null ? 0 : next.high;
                    if (low >= high) continue;
                    double ax = dx > 0 ? x + size : x, az = dz > 0 ? z + size : z, bx = dx == 0 ? x + size : ax, bz = dz == 0 ? z + size : az, along = (dx != 0 ? z : x) + drift;
                    double dim = shade(dx, 0, dz) * level.shade * 0.82;
                    block(center, quads * 4, ax, high, az, along, high, dim);
                    block(center, quads * 4 + 1, ax, low, az, along, low, dim);
                    block(center, quads * 4 + 2, bx, low, bz, along + size, low, dim);
                    block(center, quads * 4 + 3, bx, high, bz, along + size, high, dim);
                    quads++;
                }
            }
        }
        pond = quads;
        pondFrame = (int) (time * 7) % BLOOD_FRAMES;
    }

    private void block(Vec3 center, int index, double x, double y, double z, double u, double v, double bright) {
        int o = index * 9;
        blocks[o] = (float) (center.x + axisX.x * x + axisY.x * y + axisZ.x * z);
        blocks[o + 1] = (float) (center.y + axisX.y * x + axisY.y * y + axisZ.y * z);
        blocks[o + 2] = (float) (center.z + axisX.z * x + axisY.z * y + axisZ.z * z);
        blocks[o + 3] = (float) (u / BLOOD_WIDE);
        blocks[o + 4] = (float) (v / BLOOD_WIDE);
        blocks[o + 5] = (float) (light * bright);
        blocks[o + 6] = 1 / 1.3F;
    }

    /** 모든 쪽으로 이어지고 되풀이되는 부드러운 잡음 */
    private static double noise(double x, double y, double w, int cells, int turns, int seed) {
        double u = x / BLOOD_WIDE * cells, v = y / BLOOD_WIDE * cells, t = w * turns;
        int i = (int) u, j = (int) v, k = (int) t;
        double a = u - i, b = v - j, c = t - k, sum = 0;
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        c = c * c * (3 - 2 * c);
        for (int q = 0; q < 8; q++) {
            double weight = ((q & 1) > 0 ? a : 1 - a) * ((q & 2) > 0 ? b : 1 - b) * ((q & 4) > 0 ? c : 1 - c);
            sum += weight * dice((i + (q & 1)) % cells * 131 + (j + (q >> 1 & 1)) % cells * 17 + (k + (q >> 2)) % turns * 977, seed);
        }
        return sum;
    }

    /** 피 그림을 모두 만들어 둔다. 처음 쓰는 순간에 화면이 멈칫하지 않게 한다. */
    static void paintBlood() {
        for (int i = 0; i < BLOOD_FRAMES; i++) blood(i);
        for (Liquid liquid : Liquid.values()) if (liquid != Liquid.STYX) patches(liquid);
    }

    private static ResourceLocation blood(int frame) {
        if (bloods[frame] != null) return bloods[frame];
        NativeImage image = new NativeImage(BLOOD_WIDE, BLOOD_WIDE, false);
        double w = frame / (double) BLOOD_FRAMES;
        for (int y = 0; y < BLOOD_WIDE; y++) {
            for (int x = 0; x < BLOOD_WIDE; x++) {
                double tone = noise(x, y, w, 5, 2, 5) * 0.7 + noise(x, y, w, 11, 3, 6) * 0.25 + dice(x + y * BLOOD_WIDE, 8) * 0.05;
                int step = tone < 0.33 ? 0 : tone < 0.45 ? 1 : tone < 0.57 ? 2 : tone < 0.68 ? 3 : 4;
                if (step > 2 && Math.abs(noise(x, y, w, 6, 2, 7) - 0.5) < 0.016 && dice((x >> 1) * 3 + y * 71, 9) > 0.5) step = 5;
                int hue = BLOOD[step];
                image.setPixelRGBA(x, y, 255 << 24 | (hue & 255) << 16 | hue & 0xFF00 | hue >> 16 & 255);
            }
        }
        return bloods[frame] = Minecraft.getInstance().getTextureManager().register("levelzombies_blood", new DynamicTexture(image));
    }

    /** 덩어리진 단계 색. 투명도 자리에는 거품이 앉을 차례를 적는다. */
    private static ResourceLocation patches(Liquid liquid) {
        if (liquid.texture != null) return liquid.texture;
        NativeImage image = new NativeImage(BLOOD_WIDE, BLOOD_WIDE, false);
        for (int y = 0; y < BLOOD_WIDE; y++) {
            for (int x = 0; x < BLOOD_WIDE; x++) {
                double tone = 0.68 * noise(x, y, 0, 5, 1, 1) + 0.27 * noise(x, y, 0, 10, 1, 2) + 0.05 * dice(x, y);
                int step = tone < 0.3 ? 0 : tone < 0.43 ? 1 : tone < 0.58 ? 2 : tone < 0.7 ? 3 : 4, hue = blend(liquid.hues[step], liquid.hues[2], 0.35);
                if (step > 2 && dice(x, y + 77) > 0.985) hue = blend(hue, liquid.hues[5], 0.45);
                int foam = (int) (255 * clamp(0.75 * noise(x, y, 0, 10, 1, 6) + 0.25 * dice(x / 2, y / 2 + 155)));
                image.setPixelRGBA(x, y, foam << 24 | (hue & 255) << 16 | hue & 0xFF00 | hue >> 16 & 255);
            }
        }
        return liquid.texture = Minecraft.getInstance().getTextureManager().register("levelzombies_cells", new DynamicTexture(image));
    }

    private static double grain(int x, int y, int size, int seed) {
        int cells = 128 / size, left = x / size, top = y / size;
        double u = x / (double) size - left, v = y / (double) size - top;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double a = dice(left, top + seed * 31), b = dice((left + 1) % cells, top + seed * 31), c = dice(left, (top + 1) % cells + seed * 31), d = dice((left + 1) % cells, (top + 1) % cells + seed * 31);
        return mix(mix(a, b, u), mix(c, d, u), v);
    }

    /** 흐르는 결을 단계 색으로 칠한 그림. 투명도 자리에는 거품이 앉을 차례를 적는다. */
    private static ResourceLocation texture(Liquid liquid) {
        if (liquid.texture != null) return liquid.texture;
        NativeImage image = new NativeImage(128, 128, false);
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                double flow = 0.5 + 0.5 * Math.sin((y + grain(x, y, 32, 1) * 14) * CIRCLE / 16 + x * CIRCLE / 64);
                int hue = liquid.hues[Mth.clamp((int) Math.floor(flow * 2.6 + grain(x, y, 8, 2) * 2.2 - 0.3 + (x + y) % 2 * 0.3), 0, 4)];
                int foam = (int) (255 * clamp(0.55 * grain(x, y, 4, 3) + 0.35 * grain(x, y, 8, 4) + 0.1 * dice(x, y)));
                image.setPixelRGBA(x, y, foam << 24 | (hue & 255) << 16 | hue & 0xFF00 | hue >> 16 & 255);
            }
        }
        return liquid.texture = Minecraft.getInstance().getTextureManager().register("levelzombies_liquid", new DynamicTexture(image));
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double time) {
        if (shader == null || rider != null && rider.isRemoved()) return;
        Spot before = painter.spot(), own = before;
        if (rider != null) {
            float part = Minecraft.getInstance().getFrameTime();
            own = new Spot(SceneView.position(rider, part), Mth.rotLerp(part, rider.yBodyRotO, rider.yBodyRot), BodySize.scale(rider));
        }
        painter.moveTo(zoom == 1 ? own : own.zoomed(zoom));
        axisX = painter.turned(new Vec3(1, 0, 0));
        axisY = painter.turned(new Vec3(0, 1, 0));
        axisZ = painter.turned(new Vec3(0, 0, 1));
        light = (float) Math.max(0.45, painter.brightnessAt(painter.world(O)));
        pit = null;
        if (painter.world(O).distanceToSqr(painter.camera()) < FAR * FAR) super.draw(painter, time);
        painter.moveTo(before);
    }

    @Override
    void drawPlaced(Painter painter) {
        for (List<Consumer<Solid>> drawings : List.of(soils, airs)) {
            if (drawings.isEmpty()) continue;
            Solid solid = painter.solids();
            if (solid.begin(O, 0, 32, 1)) {
                if (drawings == airs) solid.level(painter.world(O).y);
                solid.dye = IntUnaryOperator.identity();
                drawings.forEach(drawing -> drawing.accept(solid));
                solid.end();
            }
            drawings.clear();
        }
        RenderSystem.setShader(() -> shader);
        Painter.solid();
        RenderSystem.enableDepthTest();
        var stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.mulPoseMatrix(painter.matrix());
        RenderSystem.applyModelViewMatrix();
        if (pit != null) {
            Vector4f center = new Vector4f((float) pit.x, (float) pit.y, (float) pit.z, 1), top = new Vector4f(0, 1, 0, 0);
            center.transform(painter.matrix());
            top.transform(painter.matrix());
            shader.safeGetUniform("PitWide").set((float) pitWide);
            shader.safeGetUniform("PitCenter").set(center.x(), center.y(), center.z());
            shader.safeGetUniform("PitUp").set(top.x(), top.y(), top.z());
            drawAll(painter, sunken);
            shader.safeGetUniform("PitWide").set(0F);
        }
        drawAll(painter, items);
        items.keySet().forEach(Sculpture::rewind);
        items.clear();
        sunken.clear();
        sheets.clear();
        cells.clear();
        pond = 0;
        stack.popPose();
        RenderSystem.applyModelViewMatrix();
        Painter.setUp();
    }

    private void drawAll(Painter painter, Map<Sculpture, List<Item>> placed) {
        BufferBuilder buffer = painter.buffer();
        for (Sheet sheet : sheets) {
            int foam = sheet.liquid.hues[5];
            shader.safeGetUniform("Foam").set((foam >> 16 & 255) / 255F, (foam >> 8 & 255) / 255F, (foam & 255) / 255F, 1F);
            RenderSystem.setShaderTexture(0, texture(sheet.liquid));
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int row = sheet.wide + 1;
            for (int j = 0; j < sheet.high; j++) {
                for (int i = 0; i < sheet.wide; i++) {
                    int a = j * row + i;
                    corner(buffer, sheet.corners, a);
                    corner(buffer, sheet.corners, a + 1);
                    corner(buffer, sheet.corners, a + row + 1);
                    corner(buffer, sheet.corners, a + row);
                }
            }
            drawn += sheet.wide * sheet.high;
            painter.end();
        }
        for (Cells sheet : cells) {
            int foam = sheet.liquid.hues[5];
            shader.safeGetUniform("Foam").set((foam >> 16 & 255) / 255F, (foam >> 8 & 255) / 255F, (foam & 255) / 255F, 1F);
            RenderSystem.setShaderTexture(0, patches(sheet.liquid));
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < sheet.quads * 4; i++) corner(buffer, sheet.corners, i);
            drawn += sheet.quads;
            painter.end();
        }
        if (pond > 0) {
            shader.safeGetUniform("Foam").set(0F, 0F, 0F, 1F);
            RenderSystem.setShaderTexture(0, blood(pondFrame));
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < pond * 4; i++) corner(buffer, blocks, i);
            drawn += pond;
            painter.end();
        }
        shader.safeGetUniform("Foam").set(0F, 0F, 0F, 0F);
        placed.forEach((model, list) -> {
            RenderSystem.setShaderTexture(0, model.texture);
            RenderSystem.setShaderTexture(1, model.glow);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (Item item : list) draw(item, buffer);
            painter.end();
        });
    }

    private static void corner(BufferBuilder buffer, float[] c, int index) {
        int o = index * 9;
        buffer.vertex(c[o], c[o + 1], c[o + 2]).uv(c[o + 3], c[o + 4]).color(c[o + 5], c[o + 6], 0, c[o + 7]).endVertex();
    }

    private void draw(Item item, BufferBuilder buffer) {
        float[] m = item.matrix, f = item.faces;
        // 모델 좌표에서 본 눈의 자리. 뒤를 보는 면을 가려낸다.
        float a = m[0], b = m[1], c = m[2], d = m[4], e = m[5], g = m[6], h = m[8], i = m[9], j = m[10];
        float ca = e * j - g * i, cb = c * i - b * j, cc = b * g - c * e, cd = g * h - d * j, ce = a * j - c * h, cf = c * d - a * g, cg = d * i - e * h, ch = b * h - a * i, ci = a * e - b * d;
        float det = a * ca + b * cd + c * cg;
        if (Math.abs(det) < 1e-14F) return;
        float x = -m[3] / det, y = -m[7] / det, z = -m[11] / det;
        float ex = ca * x + cb * y + cc * z, ey = cd * x + ce * y + cf * z, ez = cg * x + ch * y + ci * z;
        float scale = (float) Math.sqrt(Math.max(a * a + d * d + h * h, Math.max(b * b + e * e + i * i, c * c + g * g + j * j)));
        float far = (float) Math.sqrt(m[3] * m[3] + m[7] * m[7] + m[11] * m[11]);
        float smallest = Math.max(0, far - 2) * SMALLEST * coarse / scale;
        float sign = Math.signum(det), glow = 0.42F + 0.45F * (1 - light);
        for (int o = 0; o < f.length; o += Sculpture.STRIDE) {
            float size = f[o + Sculpture.SIZE];
            if (size < smallest) {
                if (size == 0) continue;
                break;
            }
            float nx = f[o + Sculpture.NORMAL], ny = f[o + Sculpture.NORMAL + 1], nz = f[o + Sculpture.NORMAL + 2];
            if ((f[o] - ex) * nx + (f[o + 1] - ey) * ny + (f[o + 2] - ez) * nz >= 0) continue;
            // 찌그러뜨려도 맞는 바깥 방향은 뒤집은 행렬로 구한다.
            float wx = (ca * nx + cd * ny + cg * nz) * sign, wy = (cb * nx + ce * ny + ch * nz) * sign, wz = (cc * nx + cf * ny + ci * nz) * sign;
            float length = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
            float shade = light * shade(wx / length, wy / length, wz / length);
            for (int k = o; k < o + Sculpture.NORMAL; k += Sculpture.CORNER) {
                float px = f[k], py = f[k + 1], pz = f[k + 2];
                buffer.vertex(a * px + b * py + c * pz + m[3], d * px + e * py + g * pz + m[7], h * px + i * py + j * pz + m[11])
                        .uv(f[k + 3], f[k + 4]).color(shade, shade, shade, glow).endVertex();
            }
            drawn++;
        }
    }

    private static float shade(float x, float y, float z) {
        return Math.min(1, 0.54F + 0.17F * y + 0.42F * Math.max(0, x * SUN_X + y * SUN_Y + z * SUN_Z));
    }

    // ---- 빛과 조각 ----

    void glow(Vec3 at, double size, int color, double alpha) {
        if (alpha > 0.01) (size > 80 ? flare(GLOW, 0, at, size) : light(GLOW, 0, at, size)).tint(color).alpha(alpha);
    }

    /** 둘레의 땅을 물들이는 빛 */
    void pool(double size, int color, double alpha) {
        pool(O, size, color, alpha);
    }

    void pool(Vec3 at, double size, int color, double alpha) {
        if (alpha > 0.01 && size > 1) groundLight(GLOW, 0, at, size).tint(color).alpha(alpha);
    }

    /** 떠 있는 것 아래의 그늘 */
    void shadow(Vec3 at, double size, double alpha) {
        if (alpha > 0.02 && size > 1) ground(GLOW, 0, at, size).alpha(alpha);
    }

    void flash(Vec3 at, double age, double size, int color, double life) {
        if (age < 0 || age >= life) return;
        flare(GLOW, 0, at, size).tint(color).alpha(0.8 * (1 - age / life));
        light("bloom_star", Math.min(3, age * 12), at, size * 0.3).alpha(1 - age / life);
    }

    /** 바깥으로 밀려나는, 물결치는 빛의 고리 */
    void wave(double high, double age, double size, int color, double life) {
        if (age < 0 || age >= life) return;
        double part = age / life, far = size * 0.46 * ease(-0.2, life, age), left = 1 - ramp(0.45, 1, part), rise = Math.sin(part * Math.PI);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= 56; i++) {
            double angle = i % 56 * CIRCLE / 56;
            points.add(around(angle, far + 1.2 * Math.sin(angle * 9 + size), high + 3 + 5 * rise * (0.75 + 0.25 * Math.sin(angle * 8 + part * 9 + size))));
        }
        ribbon("bloom_streak", points, k -> 9 * left + 3, color, 0.4 * left, true);
        ribbon("bloom_beam", points, k -> 2 * left + 0.5, blend(color, 0xFFFFFF, 0.3), 0.8 * left, true);
        for (int i = 0; i < 26; i++) {
            double angle = i * CIRCLE / 26 + dice(i, 4);
            streak(around(angle, far - 3, high + 1), around(angle, far + 5, high + 5 + 13 * dice(i, 5) * rise), 2.6, color, left);
        }
    }

    /** 곧게 뻗은 빛 한 줄 */
    void streak(Vec3 from, Vec3 to, double wide, int color, double alpha) {
        ribbon("sculpt_slash", List.of(from, to), k -> wide, color, alpha, true);
    }

    /** 떠오르는 빛 알갱이 */
    void motes(double high, double radius, int color, double alpha, int count, double time, double rise, double size) {
        motes(new Vec3(0, high, 0), radius, color, alpha, count, time, rise, size);
    }

    void motes(Vec3 at, double radius, int color, double alpha, int count, double time, double rise, double size) {
        if (alpha < 0.02) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double part = wrap(time * (0.3 + 0.3 * dice(i, 71)) + dice(i, 72), 1), angle = i * 2.4 + time * 0.4, far = radius * Math.sqrt(dice(i, 73));
            light("bloom_mote", i % 4, at.add(Math.sin(angle) * far, 1 + rise * part, Math.cos(angle) * far), size).tint(color).alpha(alpha * Math.sin(part * Math.PI));
        }
    }

    /** 먼지 */
    void puffs(double age, double radius, int count, int color, double size, double life) {
        puffs(O, age, radius, count, color, size, life);
    }

    void puffs(Vec3 at, double age, double radius, int count, int color, double size, double life) {
        if (age < 0 || age > life) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double angle = i * CIRCLE / count + dice(i, 41), far = radius * ease(0, life, age) * (0.7 + 0.5 * dice(i, 42));
            plain("bloom_dust" + i % 3, 1 + age / life * 8.9, at.add(around(angle, far, 5 + 10 * age * dice(i, 43))), size).tint(color).alpha(0.75);
        }
    }

    /** 튀었다가 떨어져 구르는 흙덩이 */
    void clods(Vec3 at, double age, double radius, int count, int seed) {
        if (age < 0 || age > 1.5) return;
        soil(ground -> {
            for (int i = 0; i < count; i++) {
                if (!Quality.keeps(i)) continue;
                double angle = dice(i, seed + 1) * CIRCLE, speed = radius * (0.5 + 0.9 * dice(i, seed + 2)), size = (0.12 + 0.2 * dice(i, seed + 3)) * (1 - ramp(1, 1.5, age)), up = 50 + 70 * dice(i, seed + 4);
                double high = Math.max(size * 7, up * age - 150 * age * age), flown = high > size * 7 + 0.1 ? age : up / 150;
                block(ground, at.add(Math.sin(angle) * speed * flown * 1.6, high, Math.cos(angle) * speed * flown * 1.6), flown * 9 + i, i, flown * 7, size, 0xFFFFFF);
            }
        });
    }

    /** 사방으로 튀는 불똥 */
    void shards(Vec3 at, double age, int count, double speed, int color, double wide, int seed, double life) {
        if (age < 0 || age > life) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = CIRCLE * dice(i, seed + 5), up = dice(i, seed + 6) * 1.3 - 0.1, far = speed * (0.4 + 0.8 * dice(i, seed + 7)) * (1 - Math.pow(1 - age / life, 2));
            Vec3 way = new Vec3(Math.sin(angle) * Math.cos(up), Math.sin(up), Math.cos(angle) * Math.cos(up)), tip = at.add(way.scale(far));
            streak(tip.subtract(way.scale(9 * (1 - age / life) + 1)), tip, wide, color, 1 - ramp(0.4, life, age));
        }
    }

    /** 두 자리를 잇는 전기 */
    List<Vec3> bolt(Vec3 from, Vec3 to, double seed, double wide, int color, double alpha, int count) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= count; i++) {
            double part = i / (double) count, shake = ((1 - Math.abs(part * 2 - 1)) * 16 + 2) * 1.6;
            Vec3 at = mix(from, to, part);
            points.add(i == 0 || i == count ? at : at.add((dice(i, seed) - 0.5) * shake, 0, (dice(i, seed + 1) - 0.5) * shake));
        }
        ribbon("bloom_streak", points, k -> wide * 3.4, color, 0.55 * alpha, true);
        ribbon("bloom_beam", points, k -> wide, 0xFFFBE0, alpha, true);
        return points;
    }

    /** 날카롭게 꺾이며 두 자리를 잇는 길. far는 곧은 길에서 벗어나는 정도 */
    static List<Vec3> jag(Vec3 from, Vec3 to, double seed, int count, double far) {
        Vec3 way = to.subtract(from).normalize(), side = Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(way.z, 0, -way.x).normalize(), over = way.cross(side);
        double turn = dice(seed, 91) * CIRCLE;
        List<Vec3> points = new ArrayList<>();
        points.add(from);
        for (int i = 1; i < count; i++) {
            double part = (i + (dice(i, seed + 0.1) - 0.5) * 0.8) / count, angle = turn + 2.2 * (dice(i, seed + 0.3) - 0.5);
            double out = far * ((i % 2 > 0 ? 1 : -1) * (0.35 + 0.75 * dice(i, seed + 0.2)) + 1.1 * Math.sin(part * 5 + seed)) * Math.min(1, 5 * Math.min(part, 1 - part));
            points.add(mix(from, to, part).add(side.scale(Math.cos(angle) * out)).add(over.scale(Math.sin(angle) * out)));
        }
        points.add(to);
        return points;
    }

    /** 길을 따라 곧은 마디를 이은 번개. 꺾인 자리마다 날이 선다. wide는 길의 어디쯤(0~1)인지 받아 굵기를 준다. */
    void volts(List<Vec3> points, DoubleUnaryOperator wide, double halo) {
        int count = points.size() - 1;
        for (int i = 0; i < count; i++) {
            Vec3 at = points.get(i), way = points.get(i + 1).subtract(at);
            double length = way.length(), size = wide.applyAsDouble((i + 0.5) / count);
            if (size < 0.15 || length < 0.1) continue;
            put("volt", "", 0, at, Math.acos(Mth.clamp(way.y / length, -1, 1)), Math.atan2(way.x, way.z), 0, size / 6, (length + size * 0.3) / 8, size / 6);
        }
        ribbon("bloom_streak", points, part -> wide.applyAsDouble(part) * 3 + 5, 0xFFB020, halo, true);
    }
}
