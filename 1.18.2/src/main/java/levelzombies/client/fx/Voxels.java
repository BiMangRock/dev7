package levelzombies.client.fx;

import levelzombies.client.Quality;
import net.minecraft.world.phys.Vec3;

/**
 * 공중에 떠 있는 작은 상자로 그리는 이펙트. 날아가는 것의 꼬리, 터지는 조각, 몸에 붙는 불길에 쓴다.
 * 길이는 1/16블록이다. frame으로 자리, 도는 각도, 크기를 정하면 그다음에 놓는 것이 모두 따른다.
 */
class Voxels extends Strokes {
    interface Scene {
        void draw(Voxels v, double time);
    }

    private static final String GLOW = "bloom_glow";

    private final Scene scene;
    private final Solid.Batch boxes = new Solid.Batch();
    private Vec3 base = Vec3.ZERO;
    private double sin;
    private double cos = 1;
    private double angle;
    private double zoom = 1;

    Voxels(double from, double to, Scene scene) {
        super(from, to, (strokes, time) -> { });
        this.scene = scene;
    }

    /** 앞으로 놓는 것의 가운데와, 세로축으로 도는 라디안과, 크기 */
    void frame(Vec3 at, double turn, double size) {
        base = at;
        angle = turn;
        sin = Math.sin(turn);
        cos = Math.cos(turn);
        zoom = size;
    }

    private Vec3 framed(Vec3 at) {
        return base.add((at.x * cos + at.z * sin) * zoom, at.y * zoom, (at.z * cos - at.x * sin) * zoom);
    }

    /** 보는 사람 쪽으로 +Z를 돌리는 라디안 */
    double toViewer() {
        Vec3 eye = painter.cameraAt();
        return Math.atan2(eye.x, eye.z);
    }

    // ---- 계산 ----

    static double wrap(double value) {
        return value - Math.floor(value);
    }

    /** 앞에서 셋 가운데 하나씩, 세로로 돈 다음 숙이고 비튼 방향 */
    static Vec3 turned(double x, double y, double z, double tilt, double turn, double lean) {
        double cy = Math.cos(turn), sy = Math.sin(turn), cx = Math.cos(tilt), sx = Math.sin(tilt), cz = Math.cos(lean), sz = Math.sin(lean);
        return new Vec3((cy * cz + sy * sx * sz) * x + (sy * sx * cz - cy * sz) * y + sy * cx * z, cx * sz * x + cx * cz * y - sx * z,
                (cy * sx * sz - sy * cz) * x + (sy * sz + cy * sx * cz) * y + cy * cx * z);
    }

    /** 공처럼 고르게 퍼진 방향 */
    static Vec3 ball(int index, int count) {
        double y = 1 - 2 * (index + 0.5) / count, r = Math.sqrt(1 - y * y), a = index * 2.39996;
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    // ---- 놓기 ----

    /** 주변 밝기를 따르는 상자. tilt로 숙이고 turn으로 돌리고 lean으로 비튼다. */
    void box(Vec3 at, double wide, double high, double deep, int color, double tilt, double turn, double lean) {
        boxes.add(Solid.Kind.SMOOTH, framed(at), wide * zoom, high * zoom, deep * zoom, color, tilt, turn + angle, lean);
    }

    void box(Vec3 at, double size, int color, double spin) {
        box(at, size, size, size, color, spin, spin * 0.8 + 1, spin * 0.6);
    }

    /** 밤에도 빛나는 상자 */
    void lit(Vec3 at, double wide, double high, double deep, int color, double tilt, double turn, double lean) {
        boxes.add(Solid.Kind.GLOW, framed(at), wide * zoom, high * zoom, deep * zoom, color, tilt, turn + angle, lean);
    }

    void lit(Vec3 at, double size, int color, double spin) {
        lit(at, size, size, size, color, spin, spin * 0.8 + 1, spin * 0.6);
    }

    /** 두 자리를 잇는 빛나는 막대 */
    void rod(Vec3 from, Vec3 to, double wide, int color) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.05) return;
        lit(from.add(to).scale(0.5), wide, wide, length + wide * 0.4, color, -Math.asin(way.y / length), Math.atan2(way.x, way.z), 0);
    }

    /** 부드러운 빛무리 */
    void halo(Vec3 at, double size, int color, double alpha) {
        if (alpha > 0.02) light(GLOW, 0, framed(at), size * zoom).tint(color).alpha(alpha);
    }

    /** 부딪히는 순간의 빛. 가시처럼 뻗었다가 사라진다. */
    void flash(Vec3 at, double age, double size, int color) {
        if (age < 0 || age > 0.22) return;
        double k = 1 - age / 0.22;
        halo(at, size * (2 + age * 5), color, 0.8 * k);
        for (int i = 0; i < 11; i++) {
            Vec3 way = ball(i, 11);
            double length = size * (0.35 + 0.3 * dice(i, 3)) * k, from = size * (0.2 + age * 2.6);
            rod(at.add(way.scale(from)), at.add(way.scale(from + length)), size * 0.05 * k + 0.2, i % 2 > 0 ? 0xFFFFFF : color);
        }
    }

    /** 바닥에 놓여 번지는 네모 고리 */
    void ring(Vec3 at, double far, int count, double size, int color) {
        int shown = Math.max(12, Quality.few(count));
        for (int i = 0; i < shown; i++) {
            double a = i * CIRCLE / shown;
            lit(at.add(Math.sin(a) * far, 0, Math.cos(a) * far), Math.min(size * 1.8, CIRCLE * far / shown * 0.8), size * 0.5, size, color, 0, a, 0);
        }
    }

    /** 턱이 벌어지는 해골. 얼굴은 +Z를 본다. open은 0에서 1까지 */
    void skull(Vec3 at, double size, double tilt, double turn, double lean, double open, int bone, int dark, int eye) {
        if (size < 0.05) return;
        double[][] parts = {{0, 2, 0, 9, 7, 9}, {0, 5.8, -0.3, 7, 1.4, 7}, {0, -2.2, 1, 6.4, 2.4, 6.6}, {-2.7, -4.4, -0.6, 1, 3.4, 2}, {2.7, -4.4, -0.6, 1, 3.4, 2}};
        for (double[] p : parts) part(at, size, tilt, turn, lean, p, bone, false);
        for (int side = -1; side <= 1; side += 2) {
            part(at, size, tilt, turn, lean, new double[]{side * 2.2, 1.4, 4.4, 2.6, 2.6, 0.6}, dark, false);
            part(at, size, tilt, turn, lean, new double[]{side * 2.2, 1.4, 4.9, 1.4, 1.4, 0.4}, eye, true);
        }
        part(at, size, tilt, turn, lean, new double[]{0, -1, 4.5, 1.2, 1.5, 0.6}, dark, false);
        double jaw = -5 - open * 1.7, back = open * 0.6;
        part(at, size, tilt, turn, lean, new double[]{0, jaw, 1.2 - back, 6.2, 1.7, 5.6}, bone, false);
        for (int i = 0; i < 4; i++) {
            part(at, size, tilt, turn, lean, new double[]{(i - 1.5) * 1.7, -3.8, 3.7, 1.1, 1.4, 1}, bone, false);
            part(at, size, tilt, turn, lean, new double[]{(i - 1.5) * 1.6, jaw + 1.2, 3.4 - back, 1, 1.1, 1}, bone, false);
        }
    }

    private void part(Vec3 at, double size, double tilt, double turn, double lean, double[] p, int color, boolean bright) {
        Vec3 place = at.add(turned(p[0], p[1], p[2], tilt, turn, lean).scale(size));
        if (bright) lit(place, p[3] * size, p[4] * size, p[5] * size, color, tilt, turn, lean);
        else box(place, p[3] * size, p[4] * size, p[5] * size, color, tilt, turn, lean);
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double time) {
        this.painter = painter;
        frame(Vec3.ZERO, 0, 1);
        super.draw(painter, time);
    }

    /** 상자를 먼저 놓고, 그림은 Strokes가 그 위에 그린다. */
    @Override
    void place(double time) {
        scene.draw(this, time);
    }

    @Override
    void drawPlaced(Painter painter) {
        boxes.draw(painter);
    }

    static double ease(double from, double to, double now) {
        return 1 - Math.pow(1 - clamp((now - from) / (to - from)), 3);
    }

    /** 0에서 켜져 끝에서 꺼진다. */
    static double hump(double part) {
        return Math.sin(clamp(part) * Math.PI);
    }
}
