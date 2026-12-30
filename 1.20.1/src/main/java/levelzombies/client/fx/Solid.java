package levelzombies.client.fx;

import levelzombies.client.Sight;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.client.mob.Flora;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import java.util.function.IntUnaryOperator;

/**
 * 바닥 그림 대신 블록 상자로 세우는 도안을 그리는 도구. 도안은 시각만 보고 매 순간 모두 새로 놓는다.
 * 길이는 도안의 한 칸이고, 바닥의 윗면이 y=0, 앞이 -Z다. 상자는 놓인 칸의 땅 높이를 따라 오르내린다.
 */
final class Solid {
    /** 상자의 겉모습. 돌은 거칠고, 매끈한 것은 결이 옅고, 빛나는 것은 어두워도 밝다. 물은 빛이 번지지 않는다. */
    enum Kind { STONE, SMOOTH, GLOW, BEAM, TURF, DIRT, WATER }

    /** 땅에 난 구멍. shape는 셰이더의 모양 번호, open은 벌어진 정도 */
    record Pit(int shape, double x, double z, double wide, double length, double open) {
        static final int ROUND = 1, RIFT = 2, SQUARE = 3;
    }

    /** 블록 한 면의 그림 */
    private record Skin(TextureAtlasSprite sprite, int tint) {
    }

    private static final class Boxes {
        private static final int STRIDE = 16;
        private float[] shape = new float[STRIDE * 64];
        private int[] paint = new int[128];
        private int count;

        private void clear() {
            count = 0;
        }
    }

    static final double TAU = Math.PI * 2;
    /** 한 화면에 놓는 상자의 수. 넘으면 남은 것은 납작한 그림으로 그린다. */
    private static final int BUDGET = 6000;
    /** 이보다 멀면 납작한 그림으로 그린다. */
    private static final double FAR = 48;
    private static final Vec3 SUN = new Vec3(-0.464, 0.801, 0.38);
    private static final double[] GLOW_SHADE = {1, 0.5, 0.8, 0.74, 0.88, 0.68};
    private static final int[] TURF_SHADES = {0xF0F0F0, 0xDCDCDC, 0xFFFFFF};

    private final Painter painter;
    private final Boxes boxes = new Boxes();
    private final Boxes beams = new Boxes();
    private final Boxes chunks = new Boxes();
    private final Boxes inside = new Boxes();
    private final Map<BlockState, Skin[][]> skins = new HashMap<>();
    private int used;

    private Vec3 center;
    private Vec3 right;
    private Vec3 back;
    /** 도안 한 칸이 세계에서 몇 칸인가 */
    private double unit;
    private double light;
    private BlockState turf;
    private BlockState soil;
    private boolean anchored;
    /** 땅에서 떨어져 있어서 바닥의 그늘이 지지 않는가 */
    private boolean hovering;
    private double anchor;
    private Pit pit;
    /** 돌이 아닌 것의 빛깔을 바꾸는 방법 */
    IntUnaryOperator dye = IntUnaryOperator.identity();
    /** 도안 칸으로 잰 반지름 */
    double radius;

    Solid(Painter painter) {
        this.painter = painter;
    }

    /**
     * 도안을 놓을 자리를 잡는다. 그릴 수 없으면 거짓이다.
     *
     * @param size   장면 길이로 잰 지름
     * @param native_ 도안이 그려진 반지름. 0이면 크기를 바꾸지 않는다.
     */
    boolean begin(Vec3 local, double turn, double size, double native_) {
        if (SolidShader.get() == null || used > BUDGET) return false;
        center = painter.world(local);
        if (center.distanceToSqr(painter.camera()) > FAR * FAR) return false;
        double floor = painter.floorAt(center);
        if (Double.isNaN(floor)) return false;
        center = new Vec3(center.x, floor, center.z);
        double radians = Math.toRadians(turn), cos = Math.cos(radians), sin = Math.sin(radians);
        right = painter.turned(new Vec3(cos, 0, -sin)).normalize();
        back = painter.turned(new Vec3(sin, 0, cos)).normalize();
        double blocks = size / 2 * painter.unit();
        unit = native_ > 0 ? blocks / native_ : 1;
        radius = blocks / unit;
        if (unit < 0.02) return false;
        light = painter.brightnessAt(center);
        turf = painter.groundAt(center);
        soil = turf.is(Blocks.GRASS_BLOCK) || turf.is(Blocks.PODZOL) || turf.is(Blocks.MYCELIUM) || turf.is(Blocks.DIRT_PATH) || turf.is(Blocks.FARMLAND)
                ? Blocks.DIRT.defaultBlockState() : turf;
        boxes.clear();
        beams.clear();
        chunks.clear();
        anchored = false;
        hovering = false;
        pit = null;
        return true;
    }

    /** 공중에 놓을 상자를 모아 두는 곳. 길이는 장면의 것이다. */
    static final class Batch {
        private record Box(Kind kind, Vec3 at, double wide, double high, double deep, int color, double tilt, double turn, double lean) {
        }

        private final List<Box> boxes = new ArrayList<>();

        void add(Kind kind, Vec3 at, double wide, double high, double deep, int color, double tilt, double turn, double lean) {
            if (Math.min(wide, Math.min(high, deep)) > 0.02) boxes.add(new Box(kind, at, wide, high, deep, color, tilt, turn, lean));
        }

        void draw(Painter painter) {
            Solid solid = painter.solids();
            if (!boxes.isEmpty() && solid.hover()) {
                for (Box box : boxes) solid.box(box.kind, box.at.x, box.at.y, box.at.z, box.wide, box.high, box.deep, box.color, box.tilt, box.turn, box.lean);
                solid.end();
            }
            boxes.clear();
        }
    }

    /**
     * 몸에 두른 이펙트의 상자를 모아 두는 곳. 좀비마다 매 순간 수백 개를 새로 놓으므로 물체를 만들지 않고 숫자로만 적는다.
     * 공격을 알리는 도안이 쓸 상자의 수는 줄이지 않는다.
     */
    static final class Cloud {
        private static final int STRIDE = 15;
        private float[] shape = new float[STRIDE * 128];
        private int[] paint = new int[256];
        private int count;

        /** top이면 윗면만 그린다. */
        void add(Kind kind, boolean top, double x, double y, double z, double wide, double high, double deep, Twist twist, int color) {
            if (Math.min(wide, Math.min(high, deep)) <= 0.02) return;
            if (shape.length < (count + 1) * STRIDE) {
                shape = Arrays.copyOf(shape, shape.length * 2);
                paint = Arrays.copyOf(paint, paint.length * 2);
            }
            int i = count * STRIDE;
            shape[i] = (float) x;
            shape[i + 1] = (float) y;
            shape[i + 2] = (float) z;
            for (int k = 0; k < 9; k++) shape[i + 3 + k] = (float) twist.m[k];
            shape[i + 12] = (float) wide;
            shape[i + 13] = (float) high;
            shape[i + 14] = (float) deep;
            paint[count * 2] = color;
            paint[count * 2 + 1] = kind.ordinal() + (top ? TOP_ONLY : 0);
            count++;
        }

        void draw(Painter painter) {
            Solid solid = painter.solids();
            if (count > 0 && solid.hover()) {
                int before = solid.used;
                for (int i = 0; i < count; i++) solid.box(this, i);
                solid.worn = true;
                solid.end();
                solid.worn = false;
                solid.used = before;
            }
            count = 0;
        }
    }

    private static final int TOP_ONLY = 100;
    /** 두른 이펙트에서 눈까지의 거리에 견주어 이보다 작은 상자는 그리지 않는다. */
    private static final double TINY = 0.004;
    /** 이보다 멀면 두른 이펙트의 상자마다 번지는 빛을 한 겹만 그린다 (블록) */
    private static final double HALO = 9;
    /** 지금 그리는 것이 몸에 두른 이펙트인가 */
    private boolean worn;

    private void box(Cloud cloud, int index) {
        float[] c = cloud.shape;
        int k = index * Cloud.STRIDE;
        double x = c[k] * unit, y = c[k + 1] * unit, z = c[k + 2] * unit, wide = c[k + 12] * unit, high = c[k + 13] * unit, deep = c[k + 14] * unit;
        double ax = center.x + right.x * x + back.x * z - painter.camera().x, ay = center.y + y - painter.camera().y, az = center.z + right.z * x + back.z * z - painter.camera().z;
        double far = ax * ax + ay * ay + az * az, large = Math.max(wide, Math.max(high, deep));
        if (far < 1.5 && Math.max(wide, deep) < 0.6 || large * large < far * TINY * TINY) return;
        if (boxes.shape.length < (boxes.count + 1) * Boxes.STRIDE) {
            boxes.shape = Arrays.copyOf(boxes.shape, boxes.shape.length * 2);
            boxes.paint = Arrays.copyOf(boxes.paint, boxes.paint.length * 2);
        }
        float[] s = boxes.shape;
        int i = boxes.count * Boxes.STRIDE;
        s[i] = (float) ax;
        s[i + 1] = (float) ay;
        s[i + 2] = (float) az;
        for (int a = 0; a < 9; a += 3) axis(s, i + 3 + a, c[k + 3 + a], c[k + 4 + a], c[k + 5 + a]);
        s[i + 12] = (float) (wide / 2);
        s[i + 13] = (float) (high / 2);
        s[i + 14] = (float) (deep / 2);
        s[i + 15] = 4;
        boxes.paint[boxes.count * 2] = cloud.paint[index * 2];
        boxes.paint[boxes.count * 2 + 1] = cloud.paint[index * 2 + 1];
        boxes.count++;
    }

    /** 땅이 없어도 되는, 장면의 가운데에 뜬 도안을 시작한다. 한 칸이 장면의 길이 1이다. */
    private boolean hover() {
        if (SolidShader.get() == null || used > BUDGET) return false;
        center = painter.world(Vec3.ZERO);
        if (center.distanceToSqr(painter.camera()) > FAR * FAR) return false;
        right = painter.turned(new Vec3(1, 0, 0)).normalize();
        back = painter.turned(new Vec3(0, 0, 1)).normalize();
        unit = painter.unit();
        light = painter.brightnessAt(center);
        turf = soil = Blocks.DIRT.defaultBlockState();
        boxes.clear();
        beams.clear();
        chunks.clear();
        pit = null;
        dye = IntUnaryOperator.identity();
        anchor = 0;
        anchored = true;
        hovering = true;
        return true;
    }

    // ---- 계산 ----

    static double lin(double from, double to, double t) {
        return Mth.clamp((t - from) / (to - from), 0, 1);
    }

    static double smooth(double from, double to, double t) {
        double k = lin(from, to, t);
        return k * k * (3 - 2 * k);
    }

    /** a에서 b까지 켜지고 c에서 d까지 꺼진다. */
    static double window(double a, double b, double c, double d, double t) {
        return smooth(a, b, t) * (1 - smooth(c, d, t));
    }

    static double out(double k) {
        return 1 - Math.pow(1 - Mth.clamp(k, 0, 1), 3);
    }

    /** 살짝 넘쳤다가 돌아온다. */
    static double spring(double k) {
        k = Mth.clamp(k, 0, 1);
        return 1 + 2.2 * Math.pow(k - 1, 3) + 1.2 * Math.pow(k - 1, 2);
    }

    static double mix(double from, double to, double k) {
        return from + (to - from) * k;
    }

    static double dice(double seed) {
        return Effect.random(seed);
    }

    static double bump(double far, double wide) {
        return Math.exp(-far * far / (wide * wide));
    }

    // ---- 상자 ----

    /** 여러 상자로 된 물체가 턱에서 갈라지지 않게 한 자리의 땅 높이를 함께 쓴다. */
    void anchor(double x, double z) {
        anchored = false;
        anchor = rise(x, z);
        anchored = true;
    }

    void free() {
        anchored = false;
    }

    /** 땅의 높낮이와 상관없이 세계의 이 높이를 y=0으로 삼는다. 몸이나 공중에 떠 있는 것에 쓴다. */
    void level(double high) {
        anchor = high - center.y;
        anchored = true;
    }

    /** 가운데보다 그 칸의 땅이 얼마나 높은가 (세계의 칸) */
    private double rise(double x, double z) {
        if (pit != null) return 0;
        if (anchored) return anchor;
        double floor = painter.floorAt(center.add(right.scale(x * unit)).add(back.scale(z * unit)));
        return Double.isNaN(floor) ? 0 : floor - center.y;
    }

    void box(Kind kind, double x, double y, double z, double sx, double sy, double sz, int color) {
        box(kind, x, y, z, sx, sy, sz, color, 0, 0, 0);
    }

    /** x, y, z는 가운데. ry로 돌린 다음 rx로 기울이고 rz로 비튼다. */
    void box(Kind kind, double x, double y, double z, double sx, double sy, double sz, int color, double rx, double ry, double rz) {
        if (sx * unit < 0.012 || sy * unit < 0.004 || sz * unit < 0.012) return;
        Boxes list = pit != null ? inside : switch (kind) {
            case BEAM -> beams;
            case TURF, DIRT -> chunks;
            default -> boxes;
        };
        if (list.shape.length < (list.count + 1) * Boxes.STRIDE) {
            list.shape = Arrays.copyOf(list.shape, list.shape.length * 2);
            list.paint = Arrays.copyOf(list.paint, list.paint.length * 2);
        }
        double cy = Math.cos(ry), sy_ = Math.sin(ry), cx = Math.cos(rx), sx_ = Math.sin(rx), cz = Math.cos(rz), sz_ = Math.sin(rz);
        Vec3 at = center.add(right.scale(x * unit)).add(back.scale(z * unit)).add(0, y * unit + rise(x, z), 0).subtract(painter.camera());
        // 눈앞을 스치는 작은 조각은 화면을 가리므로 놓지 않는다.
        if (kind != Kind.BEAM && at.lengthSqr() < 2.2 && Math.max(sx, sz) * unit < 0.6) return;
        if (pit == null && !Sight.sees(at.x, at.y, at.z, (sx + sy + sz) * unit / 2)) return;
        float[] s = list.shape;
        int i = list.count * Boxes.STRIDE;
        s[i] = (float) at.x;
        s[i + 1] = (float) at.y;
        s[i + 2] = (float) at.z;
        axis(s, i + 3, cy * cz + sy_ * sx_ * sz_, cx * sz_, -sy_ * cz + cy * sx_ * sz_);
        axis(s, i + 6, -cy * sz_ + sy_ * sx_ * cz, cx * cz, sy_ * sz_ + cy * sx_ * cz);
        axis(s, i + 9, sy_ * cx, -sx_, cy * cx);
        s[i + 12] = (float) (sx * unit / 2);
        s[i + 13] = (float) (sy * unit / 2);
        s[i + 14] = (float) (sz * unit / 2);
        s[i + 15] = (float) (hovering ? 4 : y * unit);
        list.paint[list.count * 2] = kind == Kind.GLOW || kind == Kind.SMOOTH || kind == Kind.BEAM ? dye.applyAsInt(color) : color;
        list.paint[list.count * 2 + 1] = kind.ordinal();
        list.count++;
        used++;
    }

    private void axis(float[] s, int i, double x, double y, double z) {
        s[i] = (float) (right.x * x + back.x * z);
        s[i + 1] = (float) y;
        s[i + 2] = (float) (right.z * x + back.z * z);
    }

    /** 두 점을 잇는 막대 */
    void bar(Kind kind, double x1, double y1, double z1, double x2, double y2, double z2, double wide, double high, int color) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1e-4) return;
        box(kind, (x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2, wide, high, length, color, -Math.asin(dy / length), Math.atan2(dx, dz), 0);
    }

    // ---- 여럿이 모인 모양 ----

    /** 고리를 이루어 도는 도막들 */
    void orbit(Kind kind, double far, int count, double y, int[] colors, double turn, double high, double wide, double fill, double lean) {
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count + turn;
            box(kind, Math.sin(a) * far, y, Math.cos(a) * far, TAU * far / count * fill * (0.75 + 0.5 * dice(i + count)), high, wide, colors[i % colors.length], lean, a, 0);
        }
    }

    /** 차례로 솟는 돌 테두리. filled만큼 밝은 색이 차오른다. */
    void border(double far, int count, double high, double shown, double filled, int bright, int dark) {
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count;
            box(Kind.GLOW, Math.sin(a) * far, high * 0.35, Math.cos(a) * far, TAU * far / count * 0.86, high * lin(i * 0.6 / count, i * 0.6 / count + 0.2, shown), 0.36,
                    i < filled * count ? bright : dark, 0.2, a, 0);
        }
    }

    /** 사방으로 튀어 땅에 떨어지는 조각. t는 터진 뒤의 시간 */
    void burst(Kind kind, double t, double x, double y, double z, int count, int[] colors, double speed, double up, double size, double life, int seed) {
        burst(kind, t, x, y, z, count, colors, speed, up, size, life, seed, 9);
    }

    void burst(Kind kind, double t, double x, double y, double z, int count, int[] colors, double speed, double up, double size, double life, int seed, double gravity) {
        if (t < 0 || t > life) return;
        for (int i = 0; i < count; i++) {
            double a = dice(i + seed) * TAU, v = speed * (0.3 + 0.8 * dice(i * 2 + seed)), s = size * (0.5 + 0.9 * dice(i * 5 + seed)) * (1 - lin(life * 0.65, life, t));
            double h = y + up * (0.45 + 0.75 * dice(i * 3 + seed)) * t - gravity * t * t;
            boolean landed = h < s / 2;
            double far = v * (landed ? t * 0.8 : t) + 0.3;
            box(kind, x + Math.sin(a) * far, landed ? s / 2 : h, z + Math.cos(a) * far, s, s, s, colors[i % colors.length], landed ? 0 : t * 7 + i, i, landed ? 0 : t * 5);
        }
    }

    /** 떠오르는 불티 */
    void rise(double t, int count, double far, int[] colors, double high, double size, double shown, double x, double y, double z) {
        for (int i = 0; i < count; i++) {
            double p = (t / 1.6 + dice(i + 40)) % 1, a = dice(i) * TAU + p * 0.5, r = far * Math.sqrt(dice(i + 9)), s = size * shown * Math.sin(p * Math.PI) * (0.6 + dice(i + 3));
            box(Kind.GLOW, x + Math.sin(a) * r, y + p * high, z + Math.cos(a) * r, s, s, s, colors[i % colors.length], p * 5, i, 0);
        }
    }

    /** 땅을 때렸을 때 바깥으로 밀려나는 먼지 */
    void dust(double t, double x, double z, double far, int color, int seed, int count) {
        double p = t / 1.15;
        if (p <= 0 || p >= 1) return;
        for (int i = 0; i < count; i++) {
            double a = (i + dice(i + seed)) / count * TAU, r = far * out(p) * (0.72 + 0.4 * dice(i * 3 + seed));
            double s = (0.4 + 0.55 * dice(i * 5 + seed)) * Math.sin(Math.sqrt(p) * Math.PI) * Math.min(1, far / 4);
            box(Kind.STONE, x + Math.sin(a) * r, s * 0.4 + p * 0.8 * dice(i + seed), z + Math.cos(a) * r, s, s * 0.8, s, scale(color, 0.85 + 0.3 * dice(i + 2)), p * 2 + i, i + p, 0);
        }
    }

    /** 둘레의 땅이 바깥으로 기울며 들린다. */
    void rim(double k, double far, int count, double lean, double lift, double x, double z) {
        if (k < 0.02) return;
        double wide = TAU * (far + 0.7) / count * 0.93;
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count, h = Mth.clamp(k * 1.35 - dice(i + count) * 0.35, 0, 1), j = (dice(i * 3 + count) - 0.5) * 0.3, r = far + 0.55;
            box(Kind.TURF, x + Math.sin(a) * r, -0.5 + (lift + j) * h, z + Math.cos(a) * r, wide, 0.95, 1.1, TURF_SHADES[i % 3], (lean + j) * h, a, j * h);
        }
    }

    /** 땅에서 하늘로 치솟는 빛 */
    void shaft(double x, double z, double far, double high, int color, double k, double turn) {
        for (int i = 0; i < 3; i++) {
            double wide = far * 2 * k * (1 - i * 0.27);
            box(Kind.BEAM, x, high / 2, z, wide, high, wide, color, 0, turn + i * 0.5, 0);
        }
    }

    /** 입을 벌린 뱀 머리. yaw 쪽을 보고 pitch만큼 든다. */
    void snakeHead(double x, double y, double z, double yaw, double pitch, double size, int skin, int bright, double open) {
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch), o = open / 2;
        double[][] parts = {{0.1, 0.05, 0, 0.7, 0.78, 0.84, 0, 0}, {0.62, 0.2 + o * 0.2, 0, 0.95, 0.34, 0.98, 0, o * 0.4}, {1.12, 0.24 + o * 0.4, 0, 0.5, 0.26, 0.7, 1, o * 0.4},
                {0.3, 0.42 + o * 0.15, 0, 0.7, 0.14, 0.5, 1, o * 0.4}, {0.62, -0.22 - o * 0.55, 0, 1.15, 0.2, 0.74, 2, -o}, {0.6, -0.06 - o * 0.5, 0, 1, 0.12, 0.56, 3, -o},
                {1.4, -0.12 - o * 0.4, 0, 0.5, 0.05, 0.08, 4, -o}, {0.72, 0.3 + o * 0.2, 0.5, 0.24, 0.2, 0.06, 5, o * 0.4}, {0.72, 0.3 + o * 0.2, -0.5, 0.24, 0.2, 0.06, 5, o * 0.4},
                {0.74, 0.3 + o * 0.2, 0.53, 0.07, 0.2, 0.06, 6, o * 0.4}, {0.74, 0.3 + o * 0.2, -0.53, 0.07, 0.2, 0.06, 6, o * 0.4},
                {1.16, -0.02 + o * 0.35, 0.26, 0.1, 0.34, 0.1, 7, o * 0.4}, {1.16, -0.02 + o * 0.35, -0.26, 0.1, 0.34, 0.1, 7, o * 0.4}};
        int[] colors = {skin, bright, 0xD8E0A0, 0xA83848, 0xE8405C, 0xFFE040, 0x1A1408, 0xFFFBE8};
        for (double[] p : parts) {
            double f = p[0] * cp - p[1] * sp, u = p[0] * sp + p[1] * cp;
            box(p[6] == 5 ? Kind.GLOW : Kind.SMOOTH, x + (f * cy + p[2] * sy) * size, y + u * size, z + (-f * sy + p[2] * cy) * size,
                    p[3] * size, p[4] * size, p[5] * size, colors[(int) p[6]], 0, yaw, pitch + p[7]);
        }
    }

    static int scale(int color, double k) {
        return (int) Math.min(255, (color >> 16 & 255) * k) << 16 | (int) Math.min(255, (color >> 8 & 255) * k) << 8 | (int) Math.min(255, (color & 255) * k);
    }

    // ---- 바닥의 빛 ----

    /** 둘레의 땅을 물들이는 빛 */
    void glow(int color, double far, double strength) {
        if (strength > 0.02) painter.groundLight(center, far * unit, color, Math.min(0.8, strength));
    }

    // ---- 구덩이 ----

    /** 땅이 평평하면 구멍을 내고 그 안을 그린다. 울퉁불퉁한 땅에는 내지 않는다. */
    boolean pit(Pit hole, Runnable drawing) {
        if (hole.open < 0.03 || !isFlat(hole)) return false;
        inside.clear();
        pit = hole;
        drawing.run();
        pit = null;
        Vec3 at = center.add(right.scale(hole.x * unit)).add(back.scale(hole.z * unit)).add(0, 0.08, 0).subtract(painter.camera());
        SolidShader.openPit(painter.matrix(), hole, at, right, back, unit);
        drawBoxes(inside);
        SolidShader.closePit();
        return true;
    }

    private boolean isFlat(Pit hole) {
        double far = hole.shape == Pit.ROUND ? hole.wide * 0.8 : hole.wide * 0.6;
        int even = 0;
        for (int i = 0; i < 9; i++) {
            double a = i * TAU / 8, r = i == 8 ? 0 : far;
            double z = hole.shape == Pit.ROUND ? r : Math.min(r, hole.shape == Pit.RIFT ? 1 : hole.length * 0.8);
            double floor = painter.floorAt(center.add(right.scale((hole.x + Math.sin(a) * r) * unit)).add(back.scale((hole.z + Math.cos(a) * z) * unit)));
            if (Math.abs(floor - center.y) < 0.13) even++;
        }
        return even >= 8;
    }

    // ---- 그리기 ----

    void end() {
        drawBoxes(boxes);
        drawChunks();
        drawLight();
        Painter.setUp();
    }

    private void drawBoxes(Boxes list) {
        if (list.count == 0) return;
        RenderSystem.setShader(SolidShader::get);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        BufferBuilder buffer = painter.buffer();
        float[] m = Flora.store(painter.matrix());
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        for (int i = 0; i < list.count; i++) {
            int color = list.paint[i * 2], kind = list.paint[i * 2 + 1];
            boolean top = kind >= TOP_ONLY;
            if (top) kind -= TOP_ONLY;
            if (kind == Kind.WATER.ordinal()) kind = 2;
            else if (kind >= Kind.BEAM.ordinal()) {
                // 구덩이 안의 흙
                color = multiply(soil.getMapColor(Minecraft.getInstance().level, BlockPos.containing(center).below()).col, color);
                kind = 0;
            }
            float[] s = list.shape;
            int o = i * Boxes.STRIDE;
            for (int face = 0; face < (top ? 1 : 6); face++) {
                if (isHidden(s, o, face)) continue;
                double shade = kind == 2 ? GLOW_SHADE[face] : light * shade(s, o, face);
                float red = tone(color >> 16, shade) / 255F, green = tone(color >> 8, shade) / 255F, blue = tone(color, shade) / 255F;
                int u = U[face], v = V[face], n = face / 2 == 0 ? 1 : face / 2 == 1 ? 0 : 2;
                float sign = (face & 1) == 0 ? 1 : -1, hu = s[o + 12 + u], hv = s[o + 12 + v], hn = s[o + 12 + n] * sign;
                int overlay = (int) Math.min(32000, hu * 1024) | (int) Math.min(32000, hv * 1024) << 16;
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 0 || corner == 3 ? -hu : hu, b = corner < 2 ? -hv : hv;
                    float y = s[o + 3 + n * 3 + 1] * hn + s[o + 3 + u * 3 + 1] * a + s[o + 3 + v * 3 + 1] * b;
                    float px = s[o] + s[o + 3 + n * 3] * hn + s[o + 3 + u * 3] * a + s[o + 3 + v * 3] * b, py = s[o + 1] + y, pz = s[o + 2] + s[o + 5 + n * 3] * hn + s[o + 5 + u * 3] * a + s[o + 5 + v * 3] * b;
                    // 하나씩 적는 것보다 한꺼번에 적는 것이 몇 배 빠르다.
                    buffer.vertex(m[0] * px + m[4] * py + m[8] * pz + m[12], m[1] * px + m[5] * py + m[9] * pz + m[13], m[2] * px + m[6] * py + m[10] * pz + m[14],
                            red, green, blue, 1, a, b, overlay, kind | face / 2 << 2 | (int) Mth.clamp((s[o + 15] + y) * 1024, -32000, 32000) << 16, 0, 1, 0);
                }
            }
        }
        painter.end();
    }

    /** 면마다 가로와 세로가 되는 축. 위, 아래, 오른쪽, 왼쪽, 뒤, 앞 순서 */
    private static final int[] U = {0, 0, 2, 2, 0, 0};
    private static final int[] V = {2, 2, 1, 1, 1, 1};

    private static boolean isHidden(float[] s, int o, int face) {
        int n = o + 3 + (face / 2 == 0 ? 1 : face / 2 == 1 ? 0 : 2) * 3;
        double sign = (face & 1) == 0 ? 1 : -1, half = s[o + 12 + (n - o - 3) / 3];
        return (s[o] * s[n] + s[o + 1] * s[n + 1] + s[o + 2] * s[n + 2]) * sign + half > 0;
    }

    private static double shade(float[] s, int o, int face) {
        int n = o + 3 + (face / 2 == 0 ? 1 : face / 2 == 1 ? 0 : 2) * 3;
        double sign = (face & 1) == 0 ? 1 : -1;
        double sun = (s[n] * SUN.x + s[n + 1] * SUN.y + s[n + 2] * SUN.z) * sign;
        return 0.5 + 0.17 * s[n + 1] * sign + 0.42 * Math.max(0, sun);
    }

    private static int tone(int channel, double shade) {
        return (int) Math.min(255, (channel & 255) * shade);
    }

    private static int multiply(int a, int b) {
        return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
    }

    /** 뜯겨 나온 땅. 그 자리에 깔린 블록의 그림을 입는다. */
    private void drawChunks() {
        if (chunks.count == 0) return;
        Skin[][] top = skins.computeIfAbsent(turf, this::skin), under = skins.computeIfAbsent(soil, this::skin);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        BufferBuilder buffer = painter.buffer();
        Matrix4f matrix = painter.matrix();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] s = chunks.shape;
        for (int i = 0; i < chunks.count; i++) {
            int o = i * Boxes.STRIDE;
            Skin[][] skin = chunks.paint[i * 2 + 1] == Kind.DIRT.ordinal() ? under : top;
            for (int face = 0; face < 6; face++) {
                if (isHidden(s, o, face)) continue;
                double shade = light * shade(s, o, face);
                int u = U[face], v = V[face], n = face / 2 == 0 ? 1 : face / 2 == 1 ? 0 : 2;
                float sign = (face & 1) == 0 ? 1 : -1, hu = s[o + 12 + u], hv = s[o + 12 + v], hn = s[o + 12 + n] * sign;
                for (Skin layer : skin[face]) {
                    int color = multiply(layer.tint, chunks.paint[i * 2]);
                    int red = tone(color >> 16, shade), green = tone(color >> 8, shade), blue = tone(color, shade);
                    double wide = Math.min(16, hu * 32), high = Math.min(16, hv * 32);
                    for (int corner = 0; corner < 4; corner++) {
                        float a = corner == 0 || corner == 3 ? -hu : hu, b = corner < 2 ? -hv : hv;
                        buffer.vertex(matrix, s[o] + s[o + 3 + n * 3] * hn + s[o + 3 + u * 3] * a + s[o + 3 + v * 3] * b,
                                        s[o + 1] + s[o + 4 + n * 3] * hn + s[o + 4 + u * 3] * a + s[o + 4 + v * 3] * b,
                                        s[o + 2] + s[o + 5 + n * 3] * hn + s[o + 5 + u * 3] * a + s[o + 5 + v * 3] * b)
                                .uv(layer.sprite.getU(a < 0 ? 0 : wide), layer.sprite.getV(b > 0 ? 0 : high)).color(red, green, blue, 255).endVertex();
                    }
                }
            }
        }
        painter.end();
    }

    private Skin[][] skin(BlockState state) {
        Minecraft game = Minecraft.getInstance();
        var model = game.getBlockRenderer().getBlockModel(state);
        Direction[] sides = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
        Skin[][] all = new Skin[6][];
        for (int i = 0; i < 6; i++) {
            List<Skin> layers = new ArrayList<>();
            for (BakedQuad quad : model.getQuads(state, sides[i], RandomSource.create(42), ModelData.EMPTY, null)) {
                int tint = quad.isTinted() ? game.getBlockColors().getColor(state, game.level, BlockPos.containing(center), quad.getTintIndex()) : 0xFFFFFF;
                layers.add(new Skin(quad.getSprite(), tint & 0xFFFFFF));
            }
            if (layers.isEmpty()) layers.add(new Skin(model.getParticleIcon(ModelData.EMPTY), 0xFFFFFF));
            all[i] = layers.toArray(Skin[]::new);
        }
        return all;
    }

    /** 빛기둥과, 빛나는 상자 둘레로 번지는 빛 */
    private void drawLight() {
        painter.beginColor();
        for (int i = 0; i < beams.count; i++) shell(beams, i, 0, 0.17);
        for (int i = 0; i < boxes.count; i++) {
            if (boxes.paint[i * 2 + 1] != Kind.GLOW.ordinal()) continue;
            int o = i * Boxes.STRIDE;
            float[] s = boxes.shape;
            if (!worn || s[o] * s[o] + s[o + 1] * s[o + 1] + s[o + 2] * s[o + 2] < HALO * HALO) shell(boxes, i, 0.05, 0.1);
            shell(boxes, i, 0.13, 0.06);
        }
        painter.end();
    }

    private void shell(Boxes list, int i, double more, double alpha) {
        float[] s = list.shape;
        int o = i * Boxes.STRIDE, color = list.paint[i * 2];
        BufferBuilder buffer = painter.buffer();
        // 작은 조각은 빛도 작게 번진다.
        float extra = (float) Math.min(more, 0.5 * Math.min(s[o + 12], Math.min(s[o + 13], s[o + 14])) + more * 0.4);
        for (int face = 0; face < 6; face++) {
            if (more > 0 && isHidden(s, o, face)) continue;
            int u = U[face], v = V[face], n = face / 2 == 0 ? 1 : face / 2 == 1 ? 0 : 2;
            float sign = (face & 1) == 0 ? 1 : -1, hu = s[o + 12 + u] + extra, hv = s[o + 12 + v] + extra, hn = (s[o + 12 + n] + extra) * sign;
            for (int corner = 0; corner < 4; corner++) {
                float a = corner == 0 || corner == 3 ? -hu : hu, b = corner < 2 ? -hv : hv;
                buffer.vertex(painter.matrix(), s[o] + s[o + 3 + n * 3] * hn + s[o + 3 + u * 3] * a + s[o + 3 + v * 3] * b,
                                s[o + 1] + s[o + 4 + n * 3] * hn + s[o + 4 + u * 3] * a + s[o + 4 + v * 3] * b,
                                s[o + 2] + s[o + 5 + n * 3] * hn + s[o + 5 + u * 3] * a + s[o + 5 + v * 3] * b)
                        .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (alpha * 255)).endVertex();
            }
        }
    }
}
