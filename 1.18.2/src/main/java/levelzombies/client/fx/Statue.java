package levelzombies.client.fx;

import levelzombies.client.Quality;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 스킬 바닥에 서는 입체 도안 하나. 바닥 그림의 이름으로 찾아 그리고(Solids), 장면에서 바로 부르기도 한다.
 * 가까이에서만 그리고, 멀면 거짓을 돌려주어 Solids의 간단한 블록 도안이 대신 선다.
 */
final class Statue extends Sculptor {
    interface Figure {
        /** time은 나타난 뒤의 초 */
        void draw(Statue g, double time);
    }

    /** natural은 도안이 그려진 반지름(1/16블록). smallest와 biggest는 범위에 맞춰 줄이고 키우는 한계 */
    private record Plan(double natural, double smallest, double biggest, Statue statue) {
    }

    /** 이보다 멀면 간단한 도안으로 바꾼다 (블록). 효과 품질에 따라 줄어든다. */
    private static final double NEAR = 44;
    private static final Map<String, Plan> DISCS = new HashMap<>();
    private static final Map<String, Plan> ROADS = new HashMap<>();

    static {
        SkillFigures.register();
        MythFigures.register();
        BossFigures.register();
    }

    /** 사라지기까지, 처음부터 끝까지의 초 */
    double left, life;
    /** 범위의 반지름과, 길이면 길이 (도안의 길이) */
    double far, length;
    /** 커지는 모습 없이 바로 나타나는가 */
    boolean instant;
    /** 바닥 그림의 이름으로 찾아 그리는 것. 때는 그 그림이 정한다. */
    private final boolean planned;
    private Spot fixed;

    private Statue(double from, double to, boolean planned, Figure figure) {
        super(from, to, (stage, time) -> figure.draw((Statue) stage, time - from));
        this.planned = planned;
    }

    static void disc(String name, double natural, double smallest, double biggest, Figure figure) {
        DISCS.put(name, new Plan(natural, smallest, biggest, new Statue(0, 1, true, figure)));
    }

    /** 길의 도안은 시작이 (0, 0)이고 앞이 -Z다. natural은 폭의 절반 */
    static void road(String name, double natural, double smallest, double biggest, Figure figure) {
        ROADS.put(name, new Plan(natural, smallest, biggest, new Statue(0, 1, true, figure)));
    }

    /** 장면에 바로 세우는 도안. size배로 키운다. */
    static Statue of(double from, double to, double size, Figure figure) {
        Statue statue = new Statue(from, to, false, figure);
        statue.zoom(size);
        return statue;
    }

    /** 몹이 움직여도 그 자리에 남는다. */
    Statue fixed(Vec3 world, float yaw, double scale) {
        fixed = new Spot(world, yaw, scale);
        return this;
    }

    static boolean has(String name) {
        return DISCS.containsKey(name);
    }

    static boolean isNear(Painter painter, Vec3 world) {
        double near = NEAR * Quality.get().reach;
        return painter.camera().distanceToSqr(world) < near * near;
    }

    /** turn은 도(°), size는 지름 */
    static boolean stand(Painter painter, String name, Vec3 place, double turn, double size, Span span) {
        return stand(painter, DISCS.get(name), place, turn, size, 0, span);
    }

    static boolean lead(Painter painter, String name, Vec3 start, double turn, double wide, double length, Span span) {
        return stand(painter, ROADS.get(name), start, turn, wide, length, span);
    }

    private static boolean stand(Painter painter, Plan plan, Vec3 place, double turn, double size, double length, Span span) {
        if (plan == null) return false;
        Vec3 world = painter.world(place);
        if (!isNear(painter, world)) return false;
        double floor = painter.floorAt(world), unit = painter.unit();
        if (Double.isNaN(floor)) return false;
        double grown = Math.max(plan.smallest, Math.min(plan.biggest, size / 2 / plan.natural));
        Vec3 radians = around(-Math.toRadians(turn), 1, 0), front = painter.turned(radians);
        Spot before = painter.spot();
        painter.moveTo(new Spot(new Vec3(world.x, floor, world.z), (float) Math.toDegrees(Math.atan2(-front.x, front.z)), unit / Spot.UNIT * grown));
        Statue statue = plan.statue;
        statue.left = span.left();
        statue.life = span.life();
        statue.far = size / 2 / grown;
        statue.length = length / grown;
        statue.instant = span.instant();
        statue.draw(painter, span.age());
        painter.moveTo(before);
        return true;
    }

    @Override
    void draw(Painter painter, double time) {
        Spot before = painter.spot();
        if (!planned) {
            left = to - time;
            life = to - from;
        }
        if (fixed != null) painter.moveTo(fixed);
        super.draw(painter, time);
        painter.moveTo(before);
    }

    // ---- 때 ----

    /** 끝나기 seconds초 앞서부터 1에서 0으로 */
    double stay(double seconds) {
        return ramp(0, Math.min(seconds, life * 0.3), left);
    }

    /** 바로 나타나는 것은 이미 다 자랐다. */
    double grown(double time) {
        return instant ? time + 2.5 : time;
    }

    /** 위에서 떨어져 t0에 닿는다. */
    static double down(double high, double t0, double time) {
        double fall = lin(t0 - 0.32, t0, time);
        return high * (1 - fall * fall);
    }

    /** 박힌 뒤의 떨림 */
    static double thud(double age, double most) {
        return age > 0 ? most * Math.sin(age * 32) * Math.exp(-age * 6) : 0;
    }

    static double thud(double age) {
        return thud(age, 0.12);
    }

    // ---- 놓기 ----

    static Vec3 at(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** 그 자리의 땅에서 high만큼 위 */
    Vec3 foot(double x, double high, double z) {
        return land(new Vec3(x, high, z));
    }

    void put(String name, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        put(name, "", 0, at, tilt, turn, lean, wide, high, deep);
    }

    void play(String name, String clip, double part, Vec3 at, double tilt, double turn, double lean, double size) {
        put(name, clip, part, at, tilt, turn, lean, size, size, size);
    }

    /** 타오르는 불꽃. kind는 rflame, gflame, pflame */
    void burn(String kind, Vec3 at, double time, double size, int color, int index) {
        if (size < 0.03) return;
        put(kind + (int) wrap(time * 9 + index * 1.3, 4), at, 0, index, 0, size, size * (1.1 + 0.14 * Math.sin(time * 9 + index)), size);
        glow(at.add(0, 10 * size, 0), 60 * size, color, 0.4);
    }

    /** 흙덩이 하나. 크기는 블록 */
    void clay(Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int tint) {
        if (wide < 0.02) return;
        soil(ground -> ground.box(Solid.Kind.TURF, at.x / 16, at.y / 16, at.z / 16, wide, high, deep, tint, tilt, turn, lean));
    }

    void clay(Vec3 at, double tilt, double turn, double lean, double size, int tint) {
        clay(at, tilt, turn, lean, size, size, size, tint);
    }

    /** 색을 칠한 상자. 크기는 1/16블록 */
    void slab(Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        if (Math.min(wide, deep) < 0.2) return;
        soil(ground -> ground.box(Solid.Kind.SMOOTH, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, tilt, turn, lean));
    }

    /** 네모난 불씨가 튀었다가 떨어진다. */
    void sparks(Vec3 at, double age, int count, double radius, double size, int seed) {
        if (age < 0 || age > 1.7) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double a = dice(i, seed) * CIRCLE, v = radius * (0.4 + dice(i, seed + 1)) * age * 1.4, h = (65 + 95 * dice(i, seed + 2)) * age - 140 * age * age;
            if (at.y + h > 0) put("sunbit", at.add(Math.sin(a) * v, h, Math.cos(a) * v), age * 6 + i, i, age * 4, size * (0.4 + dice(i, seed + 3)) * (1 - ramp(1.1, 1.7, age)));
        }
    }

    /** 바깥으로 번지는 네모 고리 */
    void square(Vec3 at, double age, double size, int color, double life) {
        if (age < 0 || age > life) return;
        double r = size * ease(0, life, age), left = 1 - age / life, y = 2 + 4 * left;
        Vec3[] q = {at.add(-r, y, -r), at.add(r, y, -r), at.add(r, y, r), at.add(-r, y, r)};
        for (int i = 0; i < 4; i++) ribbon("bloom_beam", List.of(q[i], q[(i + 1) % 4]), k -> 5 * left + 1, color, 0.8 * left, true);
    }

    /** 땅에 박힐 때 튀는 흙과 먼지 */
    void drive(Vec3 at, double age, double size, int seed) {
        clods(at, age, size, 7, seed);
        puffs(at, age, size * 0.9, 5, 0xD8D0C0, size * 1.1, 0.7);
    }

    void wave(Vec3 at, double age, double size, int color, double life) {
        if (at.x == 0 && at.z == 0) wave(at.y, age, size, color, life);
        else square(at, age, size * 0.46, color, life);
    }

    void curve(List<Vec3> points, java.util.function.DoubleUnaryOperator wide, int color, double alpha) {
        ribbon("bloom_streak", points, wide, color, alpha, true);
    }

    void smoke(int index, double part, Vec3 at, double size, int color, double alpha) {
        if (Quality.keepsHaze(index) && part > 0 && part < 1) plain("bloom_smoke" + index % 3, part * 9, at, size).tint(color).alpha(alpha);
    }

    // ---- 네모 칸으로 된 물 ----

    private static final double FINE = 2, WIDE = 4;

    /** 겉면을 네모 칸에 옮겨 계단진 웅덩이로 그린다. 높낮이는 반 칸씩 진다. fine이면 칸이 절반이다. */
    void cells(Liquid liquid, boolean fine, int wide, int high, Surface surface) {
        cells(liquid, fine, wide, high, 0, surface);
    }

    /** 앞(-Z)을 보고 서 있는 물낯. back은 뒷면의 자리 */
    void upright(Liquid liquid, double back, int wide, int high, Surface surface) {
        cells(liquid, true, wide, high, back, surface);
    }

    private void cells(Liquid liquid, boolean fine, int wide, int high, double back, Surface surface) {
        double c = fine ? FINE : WIDE, half = c / 2;
        boolean standing = back != 0;
        double[][] points = new double[(wide + 1) * (high + 1)][];
        double low = 1e9, right = -1e9, front = 1e9, rear = -1e9, drift = Math.floor(surface.at(0, 0).v() * 40);
        for (int j = 0, k = 0; j <= high; j++) {
            for (int i = 0; i <= wide; i++, k++) {
                Point p = surface.at(i / (double) wide, j / (double) high);
                double[] q = points[k] = standing ? new double[]{p.x(), -p.z(), p.y(), p.foam(), p.shade()} : new double[]{p.x(), p.y(), p.z(), p.foam(), p.shade()};
                low = Math.min(low, q[0]);
                right = Math.max(right, q[0]);
                front = Math.min(front, q[2]);
                rear = Math.max(rear, q[2]);
            }
        }
        int x0 = (int) Math.floor(low / c) - 1, z0 = (int) Math.floor(front / c) - 1, nx = (int) Math.ceil(right / c) - x0 + 2, nz = (int) Math.ceil(rear / c) - z0 + 2;
        if (nx <= 0 || nz <= 0 || nx * (long) nz > 40000) return;
        float[] heights = new float[nx * nz], foams = new float[nx * nz], shades = new float[nx * nz];
        Arrays.fill(heights, Float.NaN);
        for (int j = 0; j < high; j++) {
            for (int i = 0; i < wide; i++) {
                int a = j * (wide + 1) + i, b = a + wide + 1;
                fill(points[a], points[b], points[a + 1], c, x0, z0, nx, heights, foams, shades);
                fill(points[a + 1], points[b], points[b + 1], c, x0, z0, nx, heights, foams, shades);
            }
        }
        Quads quads = new Quads();
        for (int z = 1; z < nz - 1; z++) {
            for (int x = 1; x < nx - 1; x++) {
                int k = z * nx + x;
                double h = heights[k];
                if (Double.isNaN(h)) continue;
                double X = (x + x0) * c, Z = (z + z0) * c, lit = shades[k] * (0.8 + 0.035 * Math.max(0, Math.min(9, h - 1)));
                quad(quads, standing, new double[]{X, h, Z, X + c, h, Z, X + c, h, Z + c, X, h, Z + c}, new double[]{X, Z + drift, X + c, Z + drift, X + c, Z + c + drift, X, Z + c + drift}, 0, 1, 0, foams[k], lit);
                for (int side = 0; side < 4; side++) {
                    int dx = side == 0 ? 1 : side == 1 ? -1 : 0, dz = side == 2 ? 1 : side == 3 ? -1 : 0;
                    double next = heights[k + dx + dz * nx], bottom = Double.isNaN(next) ? Math.min(standing ? -back : -1, h - 1) : next;
                    if (bottom >= h) continue;
                    double px = dx > 0 ? X + c : X, pz = dz > 0 ? Z + c : Z, qx = dz != 0 ? px + c : px, qz = dx != 0 ? pz + c : pz, s = dx != 0 ? pz : px;
                    quad(quads, standing, new double[]{px, h, pz, qx, h, qz, qx, bottom, qz, px, bottom, pz}, new double[]{s, h, s + c, h, s + c, bottom, s, bottom}, dx, 0, dz, foams[k] * 0.5, lit * 0.82);
                }
            }
        }
        quads.pour(liquid);
    }

    private static void quad(Quads quads, boolean standing, double[] at, double[] uv, double nx, double ny, double nz, double foam, double lit) {
        if (standing) {
            for (int i = 0; i < 12; i += 3) {
                double y = at[i + 1];
                at[i + 1] = at[i + 2];
                at[i + 2] = -y;
            }
            quads.add(at, uv, new Vec3(nx, nz, -ny), foam, lit);
        } else quads.add(at, uv, new Vec3(nx, ny, nz), foam, lit);
    }

    /** 세모에 덮이는 칸에 높이, 거품, 밝기를 적는다. 겹치면 높은 쪽이 남는다. */
    private static void fill(double[] a, double[] b, double[] d, double c, int x0, int z0, int nx, float[] heights, float[] foams, float[] shades) {
        int left = (int) Math.ceil(Math.min(a[0], Math.min(b[0], d[0])) / c - 0.5), right = (int) Math.floor(Math.max(a[0], Math.max(b[0], d[0])) / c - 0.5);
        int front = (int) Math.ceil(Math.min(a[2], Math.min(b[2], d[2])) / c - 0.5), rear = (int) Math.floor(Math.max(a[2], Math.max(b[2], d[2])) / c - 0.5);
        double area = (b[2] - d[2]) * (a[0] - d[0]) + (d[0] - b[0]) * (a[2] - d[2]);
        if (Math.abs(area) < 1e-6) return;
        for (int z = front; z <= rear; z++) {
            for (int x = left; x <= right; x++) {
                double X = (x + 0.5) * c, Z = (z + 0.5) * c, u = ((b[2] - d[2]) * (X - d[0]) + (d[0] - b[0]) * (Z - d[2])) / area, v = ((d[2] - a[2]) * (X - d[0]) + (a[0] - d[0]) * (Z - d[2])) / area, w = 1 - u - v;
                if (u < -1e-4 || v < -1e-4 || w < -1e-4) continue;
                float h = (float) (Math.round((a[1] * u + b[1] * v + d[1] * w) / (c / 2)) * (c / 2));
                int k = (z - z0) * nx + x - x0;
                if (heights[k] >= h) continue;
                heights[k] = h;
                foams[k] = (float) (a[3] * u + b[3] * v + d[3] * w);
                shades[k] = (float) (a[4] * u + b[4] * v + d[4] * w);
            }
        }
    }

    /** 층층이 쌓은 네모 판으로 된 물기둥이나 회오리. 높이는 surface의 y를 따른다. */
    void tower(Liquid liquid, int wide, int high, Surface surface) {
        Quads quads = new Quads();
        Point first = surface.at(0, 0);
        double flow = Math.floor(first.v() * 64), spin = Math.floor(first.u() * 64);
        for (int j = 0; j < high; j++) {
            double v = (j + 0.5) / high;
            for (int i = 0; i < wide; i++) {
                Point m = surface.at((i + 0.5) / wide, v), a = surface.at(i / (double) wide, v), b = surface.at((i + 1) / (double) wide, v);
                double low = Math.round(surface.at((i + 0.5) / wide, j / (double) high).y() / 2) * 2, top = Math.round(surface.at((i + 0.5) / wide, (j + 1) / (double) high).y() / 2) * 2;
                if (top <= low) continue;
                double w = Math.hypot(b.x() - a.x(), b.z() - a.z()), u = Math.round(i * w) + spin;
                Vec3 out = new Vec3(b.z() - a.z(), 0, a.x() - b.x()).normalize();
                if (out.x * m.x() + out.z * m.z() < 0) out = out.scale(-1);
                quads.add(new double[]{a.x(), top, a.z(), b.x(), top, b.z(), b.x(), low, b.z(), a.x(), low, a.z()}, new double[]{u, top + flow, u + w, top + flow, u + w, low + flow, u, low + flow}, out, m.foam(), m.shade());
                if (j == high - 1) continue;
                Point c = surface.at(i / (double) wide, (j + 1.5) / high), d = surface.at((i + 1) / (double) wide, (j + 1.5) / high);
                double deep = Math.hypot(c.x() - a.x(), c.z() - a.z());
                quads.add(new double[]{a.x(), top, a.z(), b.x(), top, b.z(), d.x(), top, d.z(), c.x(), top, c.z()}, new double[]{u, 0, u + w, 0, u + w, deep, u, deep}, new Vec3(0, 1, 0), m.foam(), m.shade() * 1.1);
            }
        }
        quads.pour(liquid);
    }

    /** 가장자리가 울퉁불퉁한 웅덩이 */
    void puddle(Liquid liquid, Vec3 at, double radius, double shown, double time, double rise) {
        if (shown < 0.03) return;
        cells(liquid, radius < 50, 60, 10, (u, v) -> {
            double a = u * CIRCLE, r = radius * shown * v * (1 + 0.12 * Math.sin(a * 3 + 1) + 0.07 * Math.sin(a * 5 + 2) + 0.04 * Math.sin(a * 9 + time * 1.5));
            return new Point(at.x + Math.sin(a) * r, at.y + (rise + rise * 0.4 * Math.sin(a * 2 + v * 9 - time * 2.4)) * ramp(1, 0.8, v) * shown + 0.5, at.z - Math.cos(a) * r,
                    0.08 + 0.3 * bump(0.86, 0.93, 0.96, 1, v), 0.72 + 0.35 * v, u, v - time * 0.05);
        });
    }
}
