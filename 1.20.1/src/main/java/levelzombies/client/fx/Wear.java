package levelzombies.client.fx;

import levelzombies.client.Quality;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * 좀비의 몸에 두르는 이펙트. 도안과 같은 좌표를 쓴다: 길이는 1/16블록, 발밑이 0, 앞이 +Z다.
 * 바닥의 조각은 세계의 칸에 맞춰 놓아서 좀비가 걸어도 땅과 함께 미끄러지지 않는다.
 */
class Wear extends Strokes {
    interface Drawing {
        void draw(Wear w, double time);
    }

    interface Each {
        void put(int index, double angle);
    }

    interface Tiler {
        void put(Cell cell);
    }

    /** 바닥 한 칸. edge는 갈라진 틈까지의 거리, far는 가운데 0에서 가장자리 1, chance는 칸마다 정해진 아무 값 */
    record Cell(double x, double y, double z, double far, double edge, int id, double chance, double worldX, double worldZ, double wide) {
    }

    static final double PI = Math.PI;
    private static final String GLOW = "bloom_glow";
    static final int[] FIRE = {0xFFF0A8, 0xFFC840, 0xFF9420, 0xF65A14, 0xC22C10};
    private static final String[] GLYPHS = {"01110100011010110001011100010000100", "11111001000111000100010001000111110", "10001010100010001110001000101010001",
            "00100011101010100100011100010011111", "11011010100111000100011101010111011", "01110000100010011111001000100001110"};

    private final Drawing drawing;
    private final Solid.Cloud boxes = new Solid.Cloud();
    private Vec3 base = Vec3.ZERO;
    private double sin;
    private double cos = 1;
    private Twist facing = Twist.NONE;
    private double zoom = 1;
    /** 등급이 오를수록 커지는 능력의 기운 */
    double power = 1;
    /** 두 팔을 앞으로 든 각도(라디안). 팔에 붙는 불길과 핏방울이 따라간다. */
    double arm = 1.4;
    /** 가까워서 모두 그리는가. 아니면 조각의 절반쯤을 뺀다. */
    boolean near = true;

    Wear(double from, double to, Drawing drawing) {
        super(from, to, (strokes, time) -> { });
        this.drawing = drawing;
    }

    /** 몸이 있는 자리(장면의 좌표)와 몸이 보는 각도(도)와 크기 */
    void frame(Vec3 at, double yaw, double size) {
        double turn = PI - Math.toRadians(yaw);
        base = at;
        sin = Math.sin(turn);
        cos = Math.cos(turn);
        facing = Twist.turn(turn);
        zoom = size;
    }

    private Vec3 framed(double x, double y, double z) {
        return new Vec3(base.x + (x * cos + z * sin) * zoom, base.y + y * zoom, base.z + (z * cos - x * sin) * zoom);
    }

    /** 세계의 한 자리가 몸에서 어디인가 */
    Vec3 inside(Vec3 world) {
        // 장면은 돌지 않으므로 앞과 옆만 뒤집혀 있다.
        Vec3 gap = painter.world(base).subtract(world).scale(16 / zoom);
        return new Vec3(gap.x * cos - gap.z * sin, -gap.y, gap.x * sin + gap.z * cos);
    }

    /** 몸에서 잰 자리를 장면의 좌표로 */
    Vec3 scene(Vec3 at) {
        return framed(at.x, at.y, at.z);
    }

    double zoom() {
        return zoom;
    }

    /** 몸에서 잰 자리에서 눈을 보는 회전 */
    Twist toEye(Vec3 at) {
        Vec3 way = inside(painter.camera()).subtract(at);
        return Twist.turn(Math.atan2(way.x, way.z)).then(q(-Math.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z)), 0, 0));
    }

    /** 그 자리의 바닥이 발밑보다 얼마나 높은가. 한 블록 넘게 차이 나면 0으로 본다. */
    double floor(double x, double z) {
        Vec3 world = painter.world(framed(x, 0, z));
        double floor = painter.floorAt(world), gap = (floor - world.y) * 16 / zoom;
        return Double.isNaN(floor) || Math.abs(floor - world.y) > 1.01 ? 0 : gap;
    }

    /** 몸이 보는 쪽에서 잰, 바닥 한 칸의 옆쪽과 앞쪽 거리 */
    double sideOf(Cell cell) {
        return (cell.x - base.x) * cos - (cell.z - base.z) * sin;
    }

    double frontOf(Cell cell) {
        return (cell.x - base.x) * sin + (cell.z - base.z) * cos;
    }

    // ---- 계산 ----

    static double wrap(double value) {
        return value - Math.floor(value);
    }

    static double dice(double i) {
        return dice(i, 0);
    }

    static double dice(double i, double j) {
        double value = Math.sin(i * 127.1 + j * 311.7 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    static double sin(double value) {
        return Math.sin(value);
    }

    static double cos(double value) {
        return Math.cos(value);
    }

    static Twist q(double x, double y, double z) {
        return Twist.of(x, y, z);
    }

    /** 두 색 사이 */
    static int shade(int from, double part, int to) {
        double k = clamp(part);
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) out |= (int) lerp(from >> shift & 255, to >> shift & 255, k) << shift;
        return out;
    }

    private boolean keeps(int index) {
        return Quality.keeps(index) && (near || index % 2 == 0);
    }

    /** 둘레에 고르게 흩어진 count개. 품질과 거리에 따라 몇 개는 건너뛴다. */
    void swirl(int count, Each each) {
        for (int i = 0; i < count; i++) if (keeps(i)) each.put(i, i * 2.39996);
    }

    // ---- 놓기 ----

    private void put(Solid.Kind kind, double x, double y, double z, double wide, double high, double deep, int color, Twist twist) {
        boxes.add(kind, false, base.x + (x * cos + z * sin) * zoom, base.y + y * zoom, base.z + (z * cos - x * sin) * zoom, wide * zoom, high * zoom, deep * zoom,
                twist == Twist.NONE ? facing : facing.then(twist), color);
    }

    /** 주변 밝기를 따르는 상자 */
    void box(double x, double y, double z, double wide, double high, double deep, int color, Twist twist) {
        put(Solid.Kind.SMOOTH, x, y, z, wide, high, deep, color, twist);
    }

    void box(double x, double y, double z, double size, int color, Twist twist) {
        put(Solid.Kind.SMOOTH, x, y, z, size, size, size, color, twist);
    }

    void box(Vec3 at, double wide, double high, double deep, int color, Twist twist) {
        put(Solid.Kind.SMOOTH, at.x, at.y, at.z, wide, high, deep, color, twist);
    }

    /** 밤에도 빛나는 상자 */
    void lit(double x, double y, double z, double wide, double high, double deep, int color, Twist twist) {
        put(Solid.Kind.GLOW, x, y, z, wide, high, deep, color, twist);
    }

    void lit(double x, double y, double z, double size, int color, Twist twist) {
        put(Solid.Kind.GLOW, x, y, z, size, size, size, color, twist);
    }

    void lit(Vec3 at, double wide, double high, double deep, int color, Twist twist) {
        put(Solid.Kind.GLOW, at.x, at.y, at.z, wide, high, deep, color, twist);
    }

    /** 팔 위의 한 자리. side는 1이나 -1, along은 어깨에서 손끝 쪽으로, above는 팔 위쪽으로 떨어진 거리 */
    Vec3 onArm(double side, double along, double above) {
        double c = cos(arm), s = sin(arm);
        return new Vec3(side * 6, 22 - c * along + s * above, s * along + c * above);
    }

    void halo(double x, double y, double z, double size, int color, double alpha) {
        if (alpha > 0.03) light(GLOW, 0, framed(x, y, z), size * zoom * power).tint(color).alpha(alpha * 0.75);
    }

    /** 땅에 붙은 부드러운 빛 */
    void ember(double size, int color, double alpha) {
        if (alpha > 0.03) groundLight(GLOW, 0, framed(0, 0, 0), size * zoom * power).tint(color).alpha(alpha * 0.8);
    }

    /** 흔들리며 끝이 가늘어지는 불길 한 가닥 */
    void tongue(double x, double y, double z, double high, double wide, double t, double seed, int[] colors, double lean) {
        int n = near ? 6 : 4;
        double h = high * power * (0.72 + 0.28 * sin(t * CIRCLE * 1.5 + seed * 2.1)), w = wide * power;
        for (int j = 0; j < n; j++) {
            double u = j / (double) n, k = 1 - u * 0.86, sway = u * u * w * 1.1, side = w * k;
            lit(x + sin(t * CIRCLE * 1.25 - u * 4.8 + seed) * sway, y + u * h, z + cos(t * CIRCLE - u * 4.2 + seed * 1.7) * sway - lean * u * u, side, h / n * 1.25, side,
                    colors[Math.min(colors.length - 1, (int) (u * colors.length))], Twist.turn(seed + u * 1.2));
        }
    }

    /** 빛으로 새긴 글자 한 개. 5칸 x 7칸 */
    void rune(Vec3 at, Twist twist, double size, int index, int color) {
        String glyph = GLYPHS[index % GLYPHS.length];
        for (int i = 0; i < 35; i++) {
            if (glyph.charAt(i) == '1') lit(at.add(twist.at((i % 5 - 2) * size, (3 - i / 5) * size, 0)), size * 0.92, size * 0.92, size * 0.5, color, twist);
        }
    }

    /** 부딪히는 순간의 빛. 가시처럼 뻗었다가 사라진다. */
    void flash(double x, double y, double z, double age, double size, int color) {
        if (age < 0 || age > 0.22) return;
        double k = 1 - age / 0.22;
        halo(x, y, z, size * (2 + age * 5), color, k);
        for (int i = 0; i < 11; i++) {
            Vec3 way = Voxels.ball(i, 11);
            double length = size * (0.35 + 0.3 * dice(i, 3)) * k, wide = size * 0.05 * k + 0.2;
            lit(new Vec3(x, y, z).add(way.scale(size * (0.2 + age * 2.6) + length / 2)), wide, wide, length, i % 2 > 0 ? 0xFFFFFF : color, Twist.along(way));
        }
    }

    /** 턱이 벌어지는 해골. 얼굴은 +Z를 본다. */
    void skull(Vec3 at, double size, Twist twist, double open, int bone, int dark, int eye) {
        double[][] bones = {{0, 2, 0, 9, 7, 9}, {0, 5.8, -0.3, 7, 1.4, 7}, {0, -2.2, 1, 6.4, 2.4, 6.6}, {0, -5 - open * 1.7, 1.2 - open * 0.6, 6.2, 1.7, 5.6}};
        double[][] holes = {{-2.2, 1.4, 4.4, 2.6, 2.6, 0.6}, {2.2, 1.4, 4.4, 2.6, 2.6, 0.6}, {0, -1, 4.5, 1.2, 1.5, 0.6}};
        for (double[] p : bones) box(at.add(twist.at(p[0] * size, p[1] * size, p[2] * size)), p[3] * size, p[4] * size, p[5] * size, bone, twist);
        for (double[] p : holes) box(at.add(twist.at(p[0] * size, p[1] * size, p[2] * size)), p[3] * size, p[4] * size, p[5] * size, dark, twist);
        for (int side = -1; side <= 1; side += 2) lit(at.add(twist.at(side * 2.2 * size, 1.4 * size, 4.9 * size)), 1.4 * size, 1.4 * size, 0.4 * size, eye, twist);
        for (int i = 0; i < 4 && near; i++) box(at.add(twist.at((i - 1.5) * 1.7 * size, -3.8 * size, 3.7 * size)), 1.1 * size, 1.4 * size, size, bone, twist);
    }

    // ---- 바닥 ----

    private static final Map<Long, float[]> CRACKS = new HashMap<>();
    private static final int MOST_CRACKS = 60_000;

    private static double hash(int seed, int x, int z) {
        long h = seed * 668265263L + x * 374761393L + z * 2147483647L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 0xFFFFFF) / (double) 0x1000000;
    }

    /** 세계의 한 자리에서 가까운 두 씨앗까지의 거리의 차이와, 가장 가까운 씨앗의 번호 */
    private static float[] crack(int seed, double gap, double x, double z) {
        int gx = Mth.floor(x / gap), gz = Mth.floor(z / gap);
        double first = 1e9, second = 1e9;
        int id = 0;
        for (int i = gx - 2; i <= gx + 2; i++) {
            for (int j = gz - 2; j <= gz + 2; j++) {
                double dx = (i + 0.5 + (hash(seed, i, j) - 0.5) * 0.85) * gap - x, dz = (j + 0.5 + (hash(seed + 7, i, j) - 0.5) * 0.85) * gap - z, far = Math.sqrt(dx * dx + dz * dz);
                if (far < first) {
                    second = first;
                    first = far;
                    id = (int) (hash(seed + 3, i, j) * 997);
                } else if (far < second) second = far;
            }
        }
        return new float[]{(float) (second - first), id};
    }

    /** 몸 둘레의 땅을 작은 칸으로 나누어 놓는다. gap은 금이 간 조각의 크기 */
    void plot(int seed, double radius, double gap, Tiler tiler) {
        boolean fine = near && Quality.get() != Quality.LOW;
        double wide = fine ? 4 / 3.0 : 8 / 3.0, reach = radius * power * zoom;
        Vec3 foot = painter.world(base);
        int minX = Mth.floor((foot.x * 16 - reach * 1.2) / wide), maxX = Mth.floor((foot.x * 16 + reach * 1.2) / wide);
        int minZ = Mth.floor((foot.z * 16 - reach * 1.2) / wide), maxZ = Mth.floor((foot.z * 16 + reach * 1.2) / wide);
        if (CRACKS.size() > MOST_CRACKS) CRACKS.clear();
        Map<Long, Double> floors = new HashMap<>();
        for (int i = minX; i <= maxX; i++) {
            for (int j = minZ; j <= maxZ; j++) {
                double wx = (i + 0.5) * wide, wz = (j + 0.5) * wide, x = wx - foot.x * 16, z = wz - foot.z * 16, angle = Math.atan2(z, x);
                double rim = reach * (0.84 + 0.1 * sin(angle * 3 + seed) + 0.08 * sin(angle * 5 + seed * 2) + 0.05 * sin(angle * 9)), far = Math.sqrt(x * x + z * z) / rim;
                if (far > 1.1) continue;
                double floor = floors.computeIfAbsent(((long) Mth.floor(wx / 16) << 32) ^ (Mth.floor(wz / 16) & 0xFFFFFFFFL), key -> painter.floorAt(new Vec3(wx / 16, foot.y, wz / 16)));
                if (Double.isNaN(floor) || Math.abs(floor - foot.y) > 1.01) continue;
                float[] crack = CRACKS.computeIfAbsent(((long) seed * 2 + (fine ? 1 : 0)) << 56 ^ (i & 0xFFFFFFFL) << 28 ^ (j & 0xFFFFFFFL), key -> crack(seed, gap, wx, wz));
                tiler.put(new Cell(base.x - x, base.y + (floor - foot.y) * 16, base.z - z, far, crack[0], (int) crack[1], hash(seed + 11, i, j), wx % 4096, wz % 4096, wide));
            }
        }
    }

    void tile(Cell cell, double high, int color) {
        boxes.add(Solid.Kind.SMOOTH, cell.far < 0.8 && high < 0.5, cell.x, cell.y + high / 2, cell.z, cell.wide * 1.01, high, cell.wide * 1.01, Twist.NONE, color);
    }

    void gleam(Cell cell, double high, int color) {
        boxes.add(Solid.Kind.GLOW, true, cell.x, cell.y + high / 2, cell.z, cell.wide * 1.01, high, cell.wide * 1.01, Twist.NONE, color);
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double time) {
        this.painter = painter;
        super.draw(painter, time);
    }

    @Override
    void place(double time) {
        drawing.draw(this, time);
    }

    @Override
    void drawPlaced(Painter painter) {
        boxes.draw(painter);
    }
}
