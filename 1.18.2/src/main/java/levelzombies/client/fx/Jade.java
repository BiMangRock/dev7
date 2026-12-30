package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.fx.Solid.Kind;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.IntUnaryOperator;

import static levelzombies.client.fx.Garden.mixed;
import static levelzombies.client.fx.Strokes.ramp;

/**
 * 숲의 신수와 무기가 땅 위에 세우는 입체 물건. 도안의 ground.js와 props.js를 옮긴 것이고 모든 조각은 네모난 상자다.
 * 길이는 1/16블록, 장면의 가운데 바닥이 y=0이다. 모두 보이기만 할 뿐 블록을 놓거나 부수지 않는다.
 */
final class Jade {
    interface Drawing {
        void draw(Jade jade, double time);
    }

    static final int WHITE = 0xFFFFFF, LEAF = 0x1FB3A6;
    /** 옥색: 가운데, 밝은, 흰, 어두운, 가장 어두운 */
    static final int[] J = {0x22C9BA, 0x74F2DF, 0xDCFFF8, 0x12908F, 0x0C5C66};
    static final int[] SPARKS = {0x86FBE8, 0x22C9BA, 0xFFFFFF, 0xDCFFF8};
    static final int[] PALE = {0xFFFFFF, 0xDCFFF8, 0xB8FFF2};
    static final int[] EARTH = {0x6E4F38, 0x7D5B41, 0x5B4030, 0x8A6649};
    static final int[] MIXED = {0x6E4F38, 0x86FBE8, 0x7D5B41, 0x22C9BA, 0x5B4030};
    static final int[] ROSE = {0xFF9CC4, 0xFFFFFF, 0xFFC2D6};
    private static final double TAU = Math.PI * 2;

    final Garden garden;
    /** 장면이 놓인 자리에서 잰 바닥의 높이. 그림은 이만큼 옮겨 상자와 맞춘다. */
    final double base;
    private Solid ground;

    private Jade(Garden garden) {
        this.garden = garden;
        base = garden.land(Vec3.ZERO).y;
    }

    static Garden scene(double seconds, Drawing drawing) {
        return new Garden(0, seconds, (garden, time) -> once(garden, jade -> drawing.draw(jade, time)));
    }

    static void once(Garden garden, Consumer<Jade> drawing) {
        Jade jade = new Jade(garden);
        garden.soil(solid -> {
            jade.ground = solid;
            drawing.accept(jade);
        });
    }

    // ---- 계산 ----

    static double hash(double n) {
        double value = Math.sin(n * 127.1 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    /** 살짝 넘쳤다가 제 크기가 된다. */
    static double pop(double k) {
        return k <= 0 ? 0 : k >= 1 ? 1 : k * (1 + 0.9 * Math.sin(k * Math.PI) * (1 - k));
    }

    static Vec3 at(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    static Vec3 around(double angle, double far, double y) {
        return new Vec3(Math.sin(angle) * far, y, Math.cos(angle) * far);
    }

    /** 높이 솟았다 떨어지는 길 */
    static Vec3 fly(Vec3 from, Vec3 to, double part, double high) {
        return from.add(to.subtract(from).scale(part)).add(0, high * Math.sin(part * Math.PI), 0);
    }

    // ---- 바탕이 되는 조각 ----

    /** yaw는 바깥을 보는 방향, pitch가 +면 바깥쪽이 내려간다. */
    void box(Kind kind, double x, double y, double z, double w, double h, double d, int color, double yaw, double pitch, double roll) {
        ground.box(kind, x / 16, y / 16, z / 16, w / 16, h / 16, d / 16, color, pitch, yaw, roll);
    }

    void slab(double x, double y, double z, double w, double h, double d, int color, double yaw, double pitch, double roll) {
        box(Kind.SMOOTH, x, y, z, w, h, d, color, yaw, pitch, roll);
    }

    /** 어두워도 밝지만 번지지 않는 조각 */
    void glow(double x, double y, double z, double w, double h, double d, int color, double yaw, double pitch, double roll) {
        box(Kind.WATER, x, y, z, w, h, d, color, yaw, pitch, roll);
    }

    /** 이다음에 놓는 것은 모두 그 자리의 땅 높이를 쓴다. 여러 조각으로 된 물건이 턱에서 갈라지지 않는다. */
    void stand(double x, double z) {
        ground.anchor(x / 16, z / 16);
    }

    void free() {
        ground.free();
    }

    /** 공중에 뜬 것을 놓기 전에 부른다. */
    void air() {
        stand(0, 0);
    }

    void bar(Kind kind, Vec3 a, Vec3 b, double w, int color) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 0.05) return;
        Vec3 middle = a.add(way.scale(0.5));
        box(kind, middle.x, middle.y, middle.z, w, w, length + w * 0.35, color, Math.atan2(way.x, way.z), -Math.asin(way.y / length), 0);
    }

    /** 작은 네모 알갱이 */
    void bit(Vec3 at, double size, int color, double turn) {
        glow(at.x, at.y, at.z, size, size, size, color, turn * 1.3, turn, 0);
    }

    /** 사방으로 튀는 알갱이. age는 터진 뒤의 초 */
    void burst(Vec3 at, double age, int count, int[] colors, double speed, int seed, double life, double size) {
        if (age < 0 || age > life) return;
        air();
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double a = hash(i + seed) * TAU, u = speed * (0.4 + 0.6 * hash(i + seed + 50)), w = speed * (0.6 + hash(i + seed + 90)) * 1.1;
            double y = Math.max(size * 0.4, at.y + w * age - 60 * age * age), s = size * (0.7 + 0.6 * hash(i * 3 + seed)) * (1 - age / life);
            bit(at(at.x + Math.sin(a) * u * age, y, at.z + Math.cos(a) * u * age), s, colors[i % colors.length], age * 5 + i);
        }
        free();
    }

    /** 카메라를 보는 작은 픽셀 그림. size가 1이면 그림의 한 점이 1/16블록이다. */
    void icon(String name, Vec3 at, double size, double alpha, double turn) {
        if (size < 0.04 || alpha < 0.02) return;
        garden.plain("g_" + name, 0, at.add(0, base, 0), Sprite.of("g_" + name).width() * size).alpha(alpha).turn(turn).bright();
    }

    void icon(String name, Vec3 at, double size) {
        icon(name, at, size, 1, 0);
    }

    // ---- 땅 위의 고리와 무늬 ----

    /** 두께 있는 고리. shown이 줄면 낮아지며 사라진다. */
    void ring(double x, double z, double r, double shown, double spin, double y) {
        if (shown <= 0.03 || r < 2) return;
        shown = Math.min(1, shown);
        int n = (int) Math.max(9, Math.min(30, Math.round(r * 0.7)));
        double l = TAU * r / n, big = ramp(20, 60, r), h = (1.5 + 2.4 * big) * shown, w = (1.7 + 1.5 * big) * Math.sqrt(shown);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + spin;
            boolean odd = i % 2 == 1;
            double far = r - (odd ? w * 0.9 : 0), high = h * (odd ? 0.65 : 1);
            slab(x + Math.sin(a) * far, y + high / 2 + (odd ? 0.2 : 0.5), z + Math.cos(a) * far, l * (odd ? 0.52 : 0.8), high, w, J[odd ? 0 : i % 4 == 0 ? 1 : 2], a, 0.3 * big, 0);
        }
    }

    void ring(double r, double shown, double spin) {
        ring(0, 0, r, shown, spin, 0.3);
    }

    /** 공중에 뜬 고리. 네모난 조각이 띄엄띄엄 늘어선다. */
    void halo(Vec3 at, double r, double shown, double spin) {
        if (shown <= 0.05) return;
        int n = (int) Math.max(8, Math.min(18, Math.round(r * 0.55)));
        double s = (1 + 1.1 * ramp(8, 40, r)) * Math.sqrt(shown);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + spin;
            glow(at.x + Math.sin(a) * r, at.y, at.z + Math.cos(a) * r, s * 2.2, s, s, J[i % 2 == 0 ? 2 : 1], a, 0, 0);
        }
    }

    /** 겹겹이 도는 조각. 바깥으로 갈수록 높아진다. */
    void orbit(double x, double z, double r0, double r1, double k, double t, int rows, double high) {
        if (k <= 0.03) return;
        for (int q = 0; q < rows; q++) {
            double f = q / (double) Math.max(1, rows - 1), r = mixed(r0, r1, f) * mixed(1.3, 1, k), y = 2 + high * f * f;
            int n = (int) Math.round(5 + r * 0.22);
            for (int i = 0; i < n; i++) {
                double s = hash(i + q * 17), a = (i + 0.35 * s) / n * TAU + t * (2 - 1.1 * f) + q * 1.3;
                box(s > 0.5 ? Kind.WATER : Kind.SMOOTH, x + Math.sin(a) * r, y + 1.4 * Math.sin(a + q), z + Math.cos(a) * r, TAU * r / n * (0.5 + 0.34 * s) * k, (1.5 + 1.1 * s) * k,
                        (2 + 1.4 * hash(i + 9)) * k, J[s > 0.8 ? 3 : (i + q) % 3], a, -0.5 * f - 0.1, 0);
            }
        }
    }

    /** 둘레에서 들리는 땅. 그 자리에 깔린 블록의 그림을 입는다. */
    void rim(double x, double z, double r, double k, double size, double tilt, double up, int seed) {
        int n = (int) Math.max(7, Math.round(TAU * (r + size * 0.5) / (size * 1.04)));
        for (int i = 0; i < n; i++) {
            double s = hash(i + seed), g = ramp(s * 0.35, 0.65 + s * 0.35, k);
            if (g <= 0.02) continue;
            double a = (i + 0.2 * (s - 0.5)) / n * TAU, rr = r + size * (0.42 + 0.12 * g);
            box(Kind.TURF, x + Math.sin(a) * rr, -3.4 + (up + 2 * s) * g + g * (1 - g) * 14, z + Math.cos(a) * rr, size * (0.86 + 0.16 * hash(i + 3)), 7, size, WHITE, a,
                    (tilt + 0.2 * (s - 0.5)) * g, 0.16 * (hash(i + 7) - 0.5) * g);
        }
    }

    /** 한 줄로 갈라진 땅. 틈에서 빛이 새고 양옆 땅이 들린다. */
    void seam(double x, double z, double a, double r0, double r1, double k, double w, double size, int seed) {
        int n = (int) Math.max(1, Math.round((r1 - r0) / (size * 0.82)));
        for (int i = 0; i < n; i++) {
            double g = ramp(i / (double) n * 0.7, i / (double) n * 0.7 + 0.3, k);
            if (g <= 0.02) continue;
            double f = (i + 0.5) / n, r = mixed(r0, r1, f), s = hash(i + seed), th = 1 - 0.55 * f, off = 2.2 * Math.sin(i * 1.9 + seed), long_ = (r1 - r0) / n;
            double px = x + Math.sin(a) * r + Math.cos(a) * off, pz = z + Math.cos(a) * r - Math.sin(a) * off, aa = a + 0.3 * Math.cos(i * 1.9 + seed);
            glow(px, 2 * g * th, pz, w * 0.8 * th * g, 6.4 * g * th, long_ * 1.25, J[i % 2 == 0 ? 1 : 2], aa, 0, 0);
            for (int side = -1; side <= 1; side += 2) {
                double d = (w * 0.55 + size * 0.42) * th * side;
                box(Kind.TURF, px + Math.cos(aa) * d, -2.2 + (3.4 + 1.8 * hash(i * 2 + side + seed)) * g * th + 10 * g * (1 - g), pz - Math.sin(aa) * d, size * 0.8 * th, 6, long_ * 0.94,
                        WHITE, aa, 0.18 * (s - 0.5), -side * 0.5 * g);
            }
        }
    }

    /** 사방으로 갈라진 땅과 떠오른 흙덩이 */
    void rift(double x, double z, double r, double k, double t, boolean deep) {
        if (k <= 0.03) return;
        double inner = r * (deep ? 0.42 : 0.3);
        if (deep) {
            rim(x, z, inner, k, r * 0.34, 0.95, 8, 5);
            for (int i = 0; i < 8; i++) {
                double a = i * TAU / 8 + t * 0.6, far = inner * (i % 2 == 0 ? 0.75 : 0.4);
                glow(x + Math.sin(a) * far, 1 + 0.7 * Math.sin(i * 3 + t * 3), z + Math.cos(a) * far, inner * 0.55 * k, 1.6 * k, inner * 0.4 * k, J[i % 3], a, 0, 0);
            }
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + 0.3 + 0.3 * (hash(i) - 0.5);
            seam(x, z, a, inner + (deep ? r * 0.2 : 0), r * (0.86 + 0.3 * hash(i + 4)), k, r * 0.09, r * 0.2, i * 7);
        }
        for (int i = 0; i < 12; i++) {
            if (!Quality.keeps(i)) continue;
            double a = i * 2.4, s = hash(i + 2), g = ramp(s * 0.3, 0.7 + s * 0.3, k);
            box(Kind.DIRT, x + Math.sin(a) * r * (0.45 + 0.4 * s), 1 + (7 + 9 * s) * g + 1.4 * Math.sin(t * 2 + i), z + Math.cos(a) * r * (0.45 + 0.4 * s), (2.4 + 3 * s) * g, (2 + 2.4 * s) * g,
                    (2.4 + 2 * s) * g, WHITE, a + t * 0.3, t * 0.5 + i, i);
        }
    }

    /** 두 겹의 두꺼운 별 테두리 */
    void star(double x, double z, double r, double shown, double yaw) {
        if (shown <= 0.03 || r < 1) return;
        double[][] rows = {{1, 1.1, 1.6, 3.4}, {0.98, 2.6, 1.6, 2.2}, {0.55, 1.8, 1.6, 1.8}};
        int[] colors = {J[4], WHITE, J[0]};
        for (int q = 0; q < 3; q++) {
            double[] row = rows[q];
            for (int i = 0; i < 10; i++) {
                Vec3 a = corner(i, r * row[0], yaw * (q == 2 ? -1 : 1)), b = corner(i + 1, r * row[0], yaw * (q == 2 ? -1 : 1));
                double dx = b.x - a.x, dz = b.z - a.z;
                slab(x + (a.x + b.x) / 2, row[1] * shown, z + (a.z + b.z) / 2, row[3] * shown, row[2] * shown, Math.hypot(dx, dz) + row[3] * 0.5, colors[q], Math.atan2(dx, dz), 0, 0);
            }
        }
    }

    private static Vec3 corner(int i, double r, double yaw) {
        return around(i / 10.0 * TAU + yaw, r * (i % 2 == 1 ? 0.46 : 1), 0);
    }

    /** 눈 과녁: 겹친 테두리와 바깥으로 뻗은 속눈썹 */
    void eye(double x, double z, double r, double shown, double yaw) {
        if (shown <= 0.03) return;
        double[][] rows = {{1, 16, 2, 3}, {0.7, 11, 3, 2.8}};
        int[][] colors = {{J[4], J[3]}, {J[0], J[1]}};
        for (int q = 0; q < 2; q++) {
            double[] row = rows[q];
            for (int i = 0; i < row[1]; i++) {
                double a = i / row[1] * TAU + yaw * (q == 1 ? -1.4 : 1), far = r * row[0];
                slab(x + Math.sin(a) * far, row[2] / 2 * shown + 0.4, z + Math.cos(a) * far, TAU * far / row[1] * 0.9, row[2] * shown, row[3] * shown, colors[q][i % 2], a, 0.25, 0);
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i / 9.0 * TAU + yaw;
            slab(x + Math.sin(a) * r * 1.2, 2.4 * shown, z + Math.cos(a) * r * 1.2, 2.2 * shown, 1.8 * shown, 6 * shown, i % 2 == 1 ? WHITE : J[1], a, -0.55, 0);
        }
    }

    /** 땅이 튀어 올랐다 내려앉는다. age는 지난 시간 */
    void kick(double x, double z, double r, double age, int seed, double size) {
        if (age < 0 || age > 1) return;
        int n = (int) Math.max(6, Math.round(TAU * r / (size * 1.2)));
        for (int i = 0; i < n; i++) {
            if (!Quality.keeps(i)) continue;
            double s = hash(i + seed), a = (i + s * 0.4) / n * TAU, d = age - s * 0.06, c = Effect.clamp(d / 0.55), y = Math.max(0, 60 * (0.7 + 0.6 * s) * c * (1 - c)), k = 1 - ramp(0.7, 1, age), far = r * (1 + 0.25 * Math.min(1, d * 2));
            box(Kind.TURF, x + Math.sin(a) * far, -2.6 + 3.6 * k + y, z + Math.cos(a) * far, size * (0.7 + 0.4 * s), 5.6, size * 0.85, WHITE, a, 0.5 * k + y * 0.06 * (s - 0.3), (s - 0.5) * y * 0.1);
        }
    }

    // ---- 꽃과 물건 ----

    /** 두 겹으로 벌어지는 꽃잎. el은 마디마다의 기울기, colors는 마디마다의 색 */
    private void petals(double x, double z, double y0, double r0, double length, double wide, int n, double turn, double[] el, int[] colors, int back) {
        int last = el.length;
        double[] shape = {0.62, 0.95, 1, 0.8, 0.42};
        for (int i = 0; i < n; i++) {
            double a = (i + turn) / n * TAU, r = r0, y = y0, l = length / last;
            for (int q = 0; q < last; q++) {
                double e = el[q], m = r + Math.cos(e) * l / 2, h = y + Math.sin(e) * l / 2, w = wide * shape[Math.min(4, Math.round(q * 4F / (last - 1)))];
                slab(x + Math.sin(a) * m, h, z + Math.cos(a) * m, w + 1.6, 1.7, l + 1.4, colors[q % colors.length], a, -e, 0);
                double up = Math.cos(e) * 1.1, out = -Math.sin(e) * 1.1;
                slab(x + Math.sin(a) * (m + out), h + up, z + Math.cos(a) * (m + out), w * 0.62, 1.2, l + 0.5, back, a, -e, 0);
                r += Math.cos(e) * l;
                y += Math.sin(e) * l;
            }
        }
    }

    /** 꽃봉오리. shut이 1이면 오므려 감싸고 0이면 활짝 펴진다. */
    void pod(double x, double z, double r, double high, double k, double shut) {
        if (k <= 0.03) return;
        stand(x, z);
        double s = mixed(0.52, 1, shut);
        double[][] el = {{0.75, 0.5}, {0.55, 1.3}, {0.3, 1.62}, {0.05, 2}, {-0.4, 2.5}};
        double[] outer = new double[5], inner = new double[5];
        for (int i = 0; i < 5; i++) {
            outer[i] = mixed(el[i][0], el[i][1], shut);
            inner[i] = mixed(el[i][0] + 0.3, el[i][1], shut);
        }
        petals(x, z, 0.5, r * 0.34, high * 1.18 * k * s, r * 0.62 * k, 8, 0, outer, new int[]{J[3], J[0], J[1], J[2], J[1]}, WHITE);
        petals(x, z, 1, r * 0.24, high * 1.08 * k * s, r * 0.56 * k, 8, 0.5, inner, new int[]{J[3], J[0], J[0], J[1], J[0]}, J[2]);
        free();
    }

    /** 굽은 줄기. part만큼 자란다. */
    void vine(DoubleFunction<Vec3> way, int n, double w0, double w1, IntUnaryOperator color, double part) {
        Vec3 from = way.apply(0);
        for (int i = 1; i <= n; i++) {
            double g = Math.min(i, n * part);
            if (g <= i - 1) return;
            Vec3 to = way.apply(g / n);
            bar(Kind.SMOOTH, from, to, mixed(w0, w1, i / (double) n), color.applyAsInt(i));
            from = to;
        }
    }

    /** 마른 뿌리가 꼬여 오르며 감싼다. */
    void cage(double x, double z, double r, double high, double k, double shut) {
        if (k <= 0.03) return;
        stand(x, z);
        for (int i = 0; i < 8; i++) {
            double a0 = i / 8.0 * TAU, s = hash(i), h = high * (0.9 + 0.25 * s);
            DoubleFunction<Vec3> way = u -> {
                double far = r * mixed(1 + 0.75 * u * u, 0.98 * Math.sqrt(Math.max(0, 1 - Math.pow(u * 0.97, 3))), shut), a = a0 + u * mixed(0.3, 2.1, shut);
                return at(x + Math.sin(a) * far, h * mixed(Math.sin(u * 1.9) * 0.55, u, shut) + 0.3, z + Math.cos(a) * far);
            };
            vine(way, 7, 4.2, 1.4, q -> q > 5 ? J[1] : q % 3 == 0 ? 0xB9C9C6 : 0xE9F1EE, k);
            Vec3 thorn = way.apply(0.45);
            if (k > 0.45) glow(thorn.x, thorn.y, thorn.z, 1.4, 5.2, 1.4, J[0], a0, 0.9, 0.6);
            box(Kind.DIRT, x + Math.sin(a0) * r * 1.08, 1, z + Math.cos(a0) * r * 1.08, 6 * k, 3.6 * k, 5 * k, WHITE, a0 + s, 0.2, 0.2);
        }
        free();
    }

    /** 네 장 꽃잎과 빛나는 속 */
    void bud(Vec3 at, double s, int color, double turn) {
        if (s < 0.08) return;
        for (int i = 0; i < 4; i++) {
            double b = turn + i * Math.PI / 2;
            slab(at.x + Math.sin(b) * 1.7 * s, at.y + 0.3 * s, at.z + Math.cos(b) * 1.7 * s, 2.1 * s, 1.1 * s, 2.6 * s, color, b, -0.4, 0);
        }
        glow(at.x, at.y + 0.9 * s, at.z, 1.7 * s, 1.4 * s, 1.7 * s, J[0], turn, 0, 0);
    }

    /** 아래로 갈수록 넓어지는 방울 */
    void bell(Vec3 at, double s, double swing) {
        if (s < 0.08) return;
        double[][] rows = {{2.2, 1.4}, {3.6, 1.8}, {4.6, 1.8}, {5.8, 1.2}};
        int[] colors = {J[3], WHITE, J[2], J[0]};
        double h = 0;
        for (int i = 0; i < 4; i++) {
            h += rows[i][1] / 2;
            slab(at.x + Math.sin(swing) * h * s, at.y - Math.cos(swing) * h * s, at.z, rows[i][0] * s, rows[i][1] * s, rows[i][0] * s, colors[i], 0, 0, swing);
            h += rows[i][1] / 2;
        }
        glow(at.x + Math.sin(swing * 1.5) * 6.8 * s, at.y - 6.8 * s, at.z, 1.6 * s, 1.6 * s, 1.6 * s, J[1], 0, 0, 0);
    }

    /** 덩굴 두 줄기가 자라 둥근 문이 되고 꽃과 방울이 달린다. */
    void gate(double x, double z, double wide, double high, double k, double t, double yaw) {
        if (k <= 0.03) return;
        stand(x, z);
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        interface Arch {
            Vec3 at(double u, double off, double twist);
        }
        Arch arch = (u, off, twist) -> {
            double a = u * Math.PI, c = Math.cos(a) * (wide + off * Math.cos(twist)), y = Math.pow(Math.sin(a), 0.72) * (high + off * Math.cos(twist)), d = off * Math.sin(twist);
            return at(x - c * cy + d * sy, y, z + c * sy + d * cy);
        };
        double[][] strands = {{0, 4.4}, {2.9, 2}};
        int[][] colors = {{WHITE, 0xE6F8F4}, {J[3], J[0]}};
        for (int side = 0; side < 2; side++) {
            boolean other = side == 1;
            for (int q = 0; q < 2; q++) {
                double off = strands[q][0];
                int[] tone = colors[q];
                vine(u -> {
                    double v = other ? 1 - u * 0.5 : u * 0.5;
                    return arch.at(v, off, v * 26);
                }, 11, strands[q][1], strands[q][1] * 0.72, i -> tone[i % 2], k);
            }
        }
        for (int i = 0; i < 13; i++) {
            double v = (i + 0.5) / 13, near = Math.min(v, 1 - v) * 2, g = pop(ramp(near * 0.8, near * 0.8 + 0.25, k));
            bud(arch.at(v, 3.4, i * 2.3), (1.15 + 0.6 * hash(i)) * g, i % 3 == 0 ? J[1] : WHITE, i);
        }
        double[][] bells = {{0.5, 1.5, 5}, {0.36, 1.1, 8}, {0.64, 1.1, 8}};
        for (double[] one : bells) {
            double g = pop(ramp(0.75, 1, k));
            Vec3 top = arch.at(one[0], 0, 0), end = top.add(0, -one[2] * g, 0);
            bar(Kind.SMOOTH, top, end, 0.8, J[3]);
            bell(end, one[1] * g, 0.28 * Math.sin(t * 5 + one[0] * 9));
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 5; i++) {
                double a = i * 1.26, r = 5 + 2 * hash(i), g = ramp(0, 0.3, k);
                slab(x + side * wide * cy + Math.sin(a) * r, 1.6 * g, z - side * wide * sy + Math.cos(a) * r, 5 * g, 3.4 * g, 5 * g, i % 2 == 1 ? LEAF : J[3], a, 0, 0);
            }
        }
        free();
    }

    /** 휘어진 줄기에 방울이 달려 흔들린다. a는 휘는 쪽 */
    void bellpost(double x, double z, double s, double k, double a, double t) {
        if (k <= 0.03) return;
        stand(x, z);
        double g = pop(k), h = 25 * s * g, r = 8 * s * g;
        DoubleFunction<Vec3> way = u -> {
            if (u < 0.6) return at(x, h * u / 0.6 * 0.82, z);
            double q = (u - 0.6) / 0.4 * Math.PI, far = r * Math.sin(q / 2);
            return at(x + Math.sin(a) * far, h * 0.82 + h * 0.18 * Math.sin(q * 0.8), z + Math.cos(a) * far);
        };
        vine(way, 6, 2.4 * s, 1.6 * s, i -> i % 2 == 1 ? WHITE : J[2], 1);
        bell(way.apply(1), 0.95 * s * g, 0.42 * Math.sin(t * 11 + x));
        for (int side = -1; side <= 1; side += 2) {
            slab(x + side * 2.6 * s * Math.cos(a), h * (side > 0 ? 0.3 : 0.48), z - side * 2.6 * s * Math.sin(a), 5.4 * s * g, 0.9 * s, 2.4 * s, LEAF, a, 0, side * 0.55);
            slab(x + side * 2 * s, 0.9 * g, z, 3.4 * s * g, 1.8 * g, 4 * s * g, J[3], a, 0, 0);
        }
        free();
    }

    /** 다섯 갈래 별 꽃받침. hit이 있으면 별 씨앗이 꽂혀 있다. */
    void starbed(double x, double z, double r, double k, double yaw, double hit) {
        if (k <= 0.04) return;
        star(x, z, r, k, yaw);
        double g = pop(k);
        double[][] rows = {{0.62, 3, 0.3, 0.5, -0.35}, {0.7, 4.4, 0.24, 0.46, -0.5}, {0.36, 5.2, 0.22, 0.3, -0.75}};
        int[] colors = {J[3], WHITE, J[1]};
        for (int i = 0; i < 5; i++) {
            double a = yaw + i / 5.0 * TAU, b = a + Math.PI / 5;
            for (int q = 0; q < 3; q++) slab(x + Math.sin(a) * r * rows[q][0], rows[q][1] * g, z + Math.cos(a) * r * rows[q][0], r * rows[q][2] * g, 1.8 * g, r * rows[q][3] * g, colors[q], a, rows[q][4], 0);
            slab(x + Math.sin(b) * r * 0.56, 2.4 * g, z + Math.cos(b) * r * 0.56, r * 0.2 * g, 1.6 * g, r * 0.42 * g, LEAF, b, -0.2, 0);
            glow(x + Math.sin(a) * r * 0.97, 9 * g, z + Math.cos(a) * r * 0.97, 2.6 * g, 2.6 * g, 2.6 * g, J[1], a, 0.78, 0.6);
            if (hit <= 0) continue;
            double c = i / 5.0 * TAU + yaw * 0.3, s = r * 0.5 * hit;
            box(i % 2 == 1 ? Kind.WATER : Kind.SMOOTH, x + Math.sin(c) * s, 8 + 9 * hit * (0.7 + 0.5 * hash(i)), z + Math.cos(c) * s, 2.8 * hit, 17 * hit * (0.8 + 0.5 * hash(i)), 2.8 * hit, i % 2 == 1 ? J[1] : WHITE, c, 0.3, 0);
        }
    }

    /** 별 씨앗 */
    void seedStar(Vec3 at, double s, double turn, double yaw) {
        for (int i = 0; i < 5; i++) {
            double a = turn + i / 5.0 * TAU, side = Math.sin(a) * 2.6 * s;
            slab(at.x + side * Math.cos(yaw), at.y + Math.cos(a) * 2.6 * s, at.z - side * Math.sin(yaw), 2.6 * s, 4.6 * s, 2 * s, i % 2 == 1 ? WHITE : J[2], yaw, 0, -a);
        }
        glow(at.x, at.y, at.z, 3 * s, 3 * s, 2.8 * s, J[1], yaw, 0, turn);
    }

    void mushroom(double x, double z, double s, double k, boolean dark) {
        if (k <= 0.04) return;
        stand(x, z);
        double g = pop(k) * s, a = hash(x + z) * 6;
        int[] c = dark ? new int[]{J[3], J[0]} : new int[]{J[0], J[1]};
        slab(x, 4.4 * g, z, 4 * g, 8.8 * g, 4 * g, 0xF2FFFC, a, 0, 0);
        double[][] rows = {{9.4, 14, 2.6, 8.8}, {11.8, 11.6, 2.5, 7.6}};
        for (int q = 0; q < 2; q++) {
            slab(x, rows[q][0] * g, z, rows[q][1] * g, rows[q][2] * g, rows[q][3] * g, c[q], a, 0, 0);
            slab(x, rows[q][0] * g + 0.05, z, rows[q][3] * g, rows[q][2] * g, rows[q][1] * g, c[q], a, 0, 0);
        }
        slab(x, 13.8 * g, z, 7 * g, 1.8 * g, 7 * g, c[1], a, 0, 0);
        for (int i = 0; i < 4; i++) {
            double b = a + i * 1.57 + 0.4;
            slab(x + Math.sin(b) * 5 * g, 12.7 * g, z + Math.cos(b) * 5 * g, 2.4 * g, 2 * g, 2.4 * g, WHITE, b, 0.4, 0);
        }
        free();
    }

    void bush(double x, double z, double s, double k, int seed) {
        if (k <= 0.04) return;
        stand(x, z);
        double g = pop(k) * s;
        int[] colors = {LEAF, J[3], 0x17A093};
        for (int i = 0; i < 8; i++) {
            double a = i * 2.4 + seed, q = hash(i + seed), r = i == 0 ? 0 : 3 + 4 * q, y = i == 0 ? 5.6 : 2.6 + 3.4 * hash(i + seed + 5);
            slab(x + Math.sin(a) * r * g, y * g, z + Math.cos(a) * r * g, (5 + 2 * q) * g, (4.6 + 1.6 * q) * g, (5 + 2 * q) * g, colors[i % 3], a, 0.1, 0.1);
            if (i % 2 == 0) bud(at(x + Math.sin(a) * r * 1.35 * g, (y + 2.6) * g, z + Math.cos(a) * r * 1.35 * g), (0.8 + 0.4 * q) * g, i % 4 == 0 ? WHITE : J[1], a);
        }
        free();
    }

    /** 꽃 한 송이 */
    void flower(double x, double z, double s, boolean pale, double t) {
        if (s <= 0.05) return;
        stand(x, z);
        double q = hash(x * 1.7 + z), sway = 0.12 * Math.sin(t * 2 + x), h = (9 + 4 * q) * s, turn = q * 6, tx = x + sway * h;
        slab(x + sway * h / 2, h / 2, z, 1.1 * s, h, 1.1 * s, J[3], turn, 0, -sway);
        slab(x + 1.6 * s * Math.cos(turn), h * 0.34, z - 1.6 * s * Math.sin(turn), 5 * s, 0.8 * s, 1.8 * s, LEAF, turn, 0, 0.5);
        double l = 4.6 * s;
        for (int i = 0; i < 6; i++) {
            double a = turn + i / 6.0 * TAU;
            slab(tx + Math.sin(a) * l * 0.62, h + 0.9 * s, z + Math.cos(a) * l * 0.62, 3.1 * s, 1.1 * s, l, (i % 2 == 0) == pale ? pale ? J[1] : J[2] : WHITE, a, -0.42, 0);
        }
        glow(tx, h + 1.5 * s, z, 2.6 * s, 1.8 * s, 2.6 * s, J[pale ? 2 : 0], turn, 0, 0);
        free();
    }

    /** 땅에서 솟아 벽이 되는 육각 돌판. a는 바깥쪽, flash는 막아 낸 순간의 빛 */
    void shell(double x, double z, double w, double a, double k, double flash) {
        if (k <= 0.03) return;
        stand(x, z);
        double y = mixed(-w * 0.7, w * 0.5, pop(k));
        double[][] rows = {{0, 1}, {1.4, 0.84}, {2.4, 0.6}, {3.2, 0.34}};
        int[] colors = {J[4], J[0], WHITE, flash > 0.1 ? WHITE : J[1]};
        for (int q = 0; q < 4; q++) {
            double d = rows[q][0], s = rows[q][1];
            for (int i = 0; i < 3; i++) {
                box(q == 3 || flash > 0.4 ? Kind.WATER : Kind.SMOOTH, x + Math.sin(a) * d, y + d * 0.16, z + Math.cos(a) * d, w * s, w * s * 0.577, 3.4 - d * 0.3 + i * 0.04, colors[q], a, -0.16, i * Math.PI / 3);
            }
        }
        for (int side = -1; side <= 1; side += 2) box(Kind.DIRT, x + Math.cos(a) * w * 0.32 * side + Math.sin(a) * 3, 0.8, z - Math.sin(a) * w * 0.32 * side + Math.cos(a) * 3, 5, 3 * k, 4, WHITE, a + side, 0.3, 0);
        free();
    }

    /** 등나무: 기둥 넷이 머리 위에서 만나고 꽃송이가 늘어진다. */
    void wisteria(double r, double high, double k, double t) {
        if (k <= 0.03) return;
        air();
        int[] tones = {WHITE, J[2], 0xB8FFF2, J[1], J[0]};
        for (int i = 0; i < 4; i++) {
            double a = i / 4.0 * TAU + 0.6;
            DoubleFunction<Vec3> way = u -> {
                double v = Math.min(1, u) * Math.PI / 2, far = r * Math.pow(Math.max(0, Math.cos(v)), 0.8);
                return at(Math.sin(a + u * 0.5) * far, high * Math.pow(Math.sin(v), 0.75), Math.cos(a + u * 0.5) * far);
            };
            vine(way, 8, 3.2, 1.9, q -> q % 2 == 1 ? 0xE9F1EE : 0xC3D3D0, k);
            for (int q = 0; q < 4; q++) {
                double u = 0.42 + q * 0.15, g = ramp(u * 0.8, u * 0.8 + 0.25, k), sway = 0.13 * Math.sin(t * 2.4 + i * 2 + q);
                if (g <= 0.03) continue;
                Vec3 p = way.apply(u);
                for (int j = 0; j < 5; j++) {
                    double w = (5 - j * 0.85) * g;
                    box(j == 4 ? Kind.WATER : Kind.SMOOTH, p.x + sway * j * 2.4, p.y - 1.5 - (j + 0.5) * 3.4 * g, p.z + 0.5 * Math.sin(j + q), w, 3 * g, w, tones[j], j * 0.8 + q, 0, 0);
                }
            }
        }
        free();
    }

    /** 가운데를 보는 눈 보석 기둥. a는 보는 쪽 */
    void eyepost(double x, double z, double s, double a, double k) {
        if (k <= 0.03) return;
        stand(x, z);
        double y0 = mixed(-30, 0, pop(k)) * s;
        double[][] foot = {{1.5, 9, 3}, {4, 7, 2}, {10, 3.6, 11}, {16.4, 6, 1.8}};
        int[] footColors = {J[4], WHITE, J[2], J[0]};
        for (int i = 0; i < 4; i++) slab(x, y0 + foot[i][0] * s, z, foot[i][1] * s, foot[i][2] * s, foot[i][1] * s, footColors[i], a, 0, 0);
        double[][] face = {{0, 15, 9, 4}, {0, 10, 13, 4.1}, {0.6, 12.6, 6.6, 4}, {0.6, 8, 10.4, 4.1}, {1.4, 7.4, 7.4, 3.8}, {2.2, 3.6, 5, 3.6}, {2.8, 1.5, 1.5, 3.2}};
        int[] faceColors = {J[4], J[4], WHITE, WHITE, J[0], 0x062A33, WHITE};
        for (int i = 0; i < 7; i++) {
            box(i == 4 || i == 6 ? Kind.WATER : Kind.SMOOTH, x + Math.sin(a) * face[i][0] * s, y0 + 24 * s, z + Math.cos(a) * face[i][0] * s, face[i][1] * s, face[i][2] * s, face[i][3] * s, faceColors[i], a, 0, 0);
        }
        for (int d = -1; d <= 1; d++) slab(x + Math.cos(a) * d * 5.4 * s, y0 + (32 - Math.abs(d) * 1.6) * s, z - Math.sin(a) * d * 5.4 * s, 2 * s, 5.4 * s, 2 * s, J[d == 0 ? 1 : 0], a, 0, -d * 0.4);
        free();
    }

    /** 민들레 솜: 가운데 씨에서 솜털이 사방으로 뻗는다. */
    void puff(Vec3 at, double r, double t) {
        if (r < 0.6) return;
        slab(at.x, at.y, at.z, r * 0.42, r * 0.42, r * 0.42, J[3], t, 0, 0);
        int n = Quality.get() == Quality.LOW ? 16 : 26;
        for (int i = 0; i < n; i++) {
            double c = 1 - 2 * (i + 0.5) / n, a = i * 2.4 + t * 0.4, s = Math.sqrt(1 - c * c);
            Vec3 way = at(s * Math.sin(a), c, s * Math.cos(a)), end = at.add(way.scale(r));
            bar(Kind.SMOOTH, at.add(way.scale(r * 0.2)), end, 0.5, 0xBFEEE8);
            box(i % 4 == 0 ? Kind.WATER : Kind.SMOOTH, end.x, end.y, end.z, r * 0.2, r * 0.2, r * 0.2, i % 4 == 0 ? J[1] : WHITE, a, 0.7, 0.5);
        }
    }

    void reed(double x, double z, double s, double k, double t) {
        if (k <= 0.04) return;
        stand(x, z);
        double g = pop(k) * s, h = 20 * g, sway = 1.6 * Math.sin(t * 2 + x);
        bar(Kind.SMOOTH, at(x, 0, z), at(x + sway, h, z), 1.3 * g, J[3]);
        slab(x + sway, h + 4 * g, z, 4 * g, 8 * g, 4 * g, WHITE, x, 0, 0);
        slab(x + sway, h + 4 * g, z, 7 * g, 4 * g, 7 * g, J[2], x + 0.6, 0, 0);
        free();
    }

    /** 곧 터질 듯 부푸는 씨앗 */
    void bomb(double x, double z, double s, double k, double t) {
        if (k <= 0.04) return;
        stand(x, z);
        double g = pop(k) * s * (1 + 0.06 * Math.sin(t * 14));
        slab(x, 4.6 * g, z, 8.4 * g, 7 * g, 8.4 * g, J[4], 0, 0, 0);
        slab(x, 4.6 * g, z, 7 * g, 8.8 * g, 7 * g, 0x0A4A55, 0, 0, 0);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            glow(x + Math.sin(a) * 4.1 * g, 4.6 * g, z + Math.cos(a) * 4.1 * g, 1.6 * g, 5.6 * g, 0.8 * g, J[1], a, 0, 0);
            slab(x + Math.sin(a + 0.78) * 3 * g, 9.4 * g, z + Math.cos(a + 0.78) * 3 * g, 2.2 * g, 1.4 * g, 4.6 * g, LEAF, a + 0.78, -0.7, 0);
        }
        glow(x, 11.4 * g, z, 1.8 * g, 3 * g, 1.8 * g, WHITE, t * 3, 0, 0);
        free();
    }

    private static final int[][] CLOUDS = {{J[1], 0x9FF7EA, J[2]}, {0xE4F3F1, WHITE, 0xCFE6E4}, {J[4], 0x0A4A55, J[3]}};

    /** 크기가 다른 네모 뭉치. dust는 가루의 번호 */
    void cloud(double x, double y, double z, double s, int dust, int seed) {
        if (s < 0.06) return;
        int[] colors = CLOUDS[dust];
        for (int i = 0; i < 4; i++) {
            double q = hash(i + seed * 5), a = i * 2.1 + seed, far = i == 0 ? 0 : 4.4 * s;
            slab(x + Math.sin(a) * far, y + (i == 0 ? 1 : 2 * q - 1.6) * s, z + Math.cos(a) * far, (i == 0 ? 8 : 5 + 2 * q) * s, (i == 0 ? 6 : 4 + 1.6 * q) * s, (i == 0 ? 8 : 5 + 2 * q) * s, colors[(i + seed) % 3], a, 0, 0);
        }
        if (dust == 2 && seed % 3 == 0) glow(x, y + 4.6 * s, z, 2 * s, 2 * s, 2 * s, J[1], seed, 0, 0);
    }

    /** 연잎과 작은 연꽃 */
    void pad(double x, double z, double r, double yaw, double y) {
        if (r < 0.6) return;
        for (int i = 0; i < 8; i++) {
            double a = yaw + (i + 1) / 9.2 * TAU;
            slab(x + Math.sin(a) * r * 0.55, y + 0.6 + i % 2 * 0.05, z + Math.cos(a) * r * 0.55, r * 0.72, 1.1, r * 0.95, i % 2 == 1 ? LEAF : J[0], a, 0, 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = i / 6.0 * TAU, l = r * 0.55;
            slab(x + Math.sin(a) * l * 0.5, y + 1.8 + l * 0.35, z + Math.cos(a) * l * 0.5, l * 0.55, 0.9, l, i % 2 == 0 ? WHITE : J[2], a, -0.6, 0);
        }
        glow(x, y + 2.6, z, r * 0.22, r * 0.3, r * 0.22, J[1], 0, 0, 0);
    }

    /** 반 블록짜리 네모 물결로 된 연못. 물색은 몇 단계로만 바뀐다. */
    void pond(double r, double k, double t) {
        if (k <= 0.03) return;
        int[] water = {0x33C0B6, 0x33C0B6, 0x5FDED0, 0x5FDED0, 0xC8FFF5};
        double tile = 8, wide = r * k;
        int n = (int) Math.ceil(r / tile);
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                double x = i * tile, z = j * tile, far = Math.hypot(x, z);
                if (far > wide) continue;
                boolean edge = far > wide - tile * 0.95;
                double wave = Math.sin(i * 1.3 + Math.floor(t * 3) * 0.7) + Math.sin(j * 1.7 - Math.floor(t * 3) * 0.5);
                glow(x, edge ? 1.1 : 0.6, z, tile * 0.99, edge ? 2.2 : 1.2, tile * 0.99, edge ? J[2] : water[(int) Math.min(4, Math.max(0, wave * 1.3 + 2))], 0, 0, 0);
            }
        }
    }

    /** 두 점을 잇는 네모난 빛. 마디마다 굵기가 달라 매끈하지 않다. */
    void ray(Vec3 from, Vec3 to, double wide, double t) {
        if (wide < 0.1) return;
        int n = (int) Math.max(4, Math.min(16, from.distanceTo(to) / 9));
        for (int i = 0; i < n; i++) {
            Vec3 a = from.add(to.subtract(from).scale(i / (double) n)), b = from.add(to.subtract(from).scale((i + 0.92) / n));
            bar(Kind.WATER, a, b, wide * (((int) (t * 30) + i) % 3 == 0 ? 1.35 : 0.85), J[(i + (int) (t * 30)) % 2 == 0 ? 1 : 2]);
        }
    }
}
