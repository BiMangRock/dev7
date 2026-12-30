package levelzombies.client.fx;

import levelzombies.client.fx.Solid.Kind;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static levelzombies.client.fx.Solid.TAU;
import static levelzombies.client.fx.Solid.dice;
import static levelzombies.client.fx.Solid.lin;
import static levelzombies.client.fx.Solid.out;

/** 바닥 그림의 이름마다 블록으로 세울 도안을 찾는다. 도안이 없거나 멀거나 너무 많으면 납작한 그림을 그대로 그린다. */
final class Solids {
    interface Design {
        void draw(Solid g, Span s);
    }

    /** 길을 따라 놓는 도안. 시작이 (0, 0)이고 앞이 -Z다. shown은 지금까지 뻗은 길이 */
    interface Road {
        void draw(Solid g, Span s, double half, double length, double shown);
    }

    /** radius는 도안이 그려진 반지름(칸). 0이면 크기에 맞춰 개수를 늘린다. flat이면 납작한 그림도 함께 그린다. */
    private record Plan(double radius, boolean flat, Design design) {
    }

    /** 번지는 고리는 이보다 클 때만 블록 물결로 바꾼다. 맞을 때마다 나오는 작은 고리는 그대로 둔다. */
    private static final double BIG_RING = 100;
    /** 끝나는 때가 정해지지 않은 것은 몸을 따라다니는 문양이다. */
    private static final double ENDLESS = 1000;

    private static final Map<String, Plan> PLANS = new HashMap<>();
    private static final Map<String, Road> ROADS = new HashMap<>();
    private static final Map<String, int[]> COLORS = new HashMap<>();

    static {
        color("red", 0xE2263A, 0xFF6A5C, 0xA30F24);
        color("gold", 0xFFD24A, 0xFFB01C, 0xFFF0A8);
        color("yellow", 0xFFE45C, 0xFFC81C, 0xFFFBD0);
        color("cyan", 0x7CECFF, 0x2BB4E0, 0xD8FBFF);
        color("teal", 0x4CE0D4, 0x1FA8A4, 0xDCFFF8);
        color("purple", 0xB98CFF, 0x7A3FE0, 0xE2CCFF);
        color("pink", 0xFF8CC4, 0xF0569C, 0xFFF0F8);
        color("green", 0x8EE04A, 0x4CAE2C, 0xD4FF8C);
        color("lime", 0xA4E84C, 0x5CB03C, 0xE8FF9C);
        color("leaf", 0x6CC04C, 0x3C8A30, 0xC8F08C);
        color("wheat", 0xF0C850, 0xC8902C, 0xFFF0A8);
        color("wine", 0xB43CCC, 0x8A2498, 0xF0A8FF);
        color("fire", 0xFF8A1C, 0xFF5418, 0xFFF2A0);
        color("blue", 0x8AD4FF, 0x4AA8E8, 0xF2FCFF);
        color("white", 0xFFFFFF, 0xD8E0E8, 0xFFFFFF);
        color("stone", 0x9CA29C, 0x767B7A, 0xC8CCC0);
        color("venom", 0xB4E838, 0x6CB024, 0xE8FF9C);
        color("shade", 0xE0C060, 0x6C6A62, 0xFFE8A0);
        SkillFloors.register();
        MythFloors.register();
        BossFloors.register();
    }

    private Solids() {
    }

    private static void color(String name, int... colors) {
        COLORS.put(name, colors);
    }

    static int[] colors(String name) {
        return COLORS.get(name);
    }

    static void plan(String name, double radius, Design design) {
        PLANS.put(name, new Plan(radius, false, design));
    }

    /** 납작한 그림 위에 블록을 더 얹는다. */
    static void over(String name, double radius, Design design) {
        PLANS.put(name, new Plan(radius, true, design));
    }

    static void road(String name, Road road) {
        ROADS.put(name, road);
    }

    /** @return 납작한 그림을 그리지 않아도 되는가 */
    static boolean draw(Painter painter, String name, Effect.Decal decal, Vec3 place, double turn, double spin, double grow, double scale, double time) {
        if (name == null || decal.to - decal.from > ENDLESS) return false;
        Solid g = painter.solids();
        Span span = new Span(time - decal.from, decal.to - time, Math.toRadians(spin) * (time - decal.from), grow == 0);
        if (Statue.has(name)) {
            // 오므라드는 고리는 입체 도안에 이미 들어 있다.
            if (scale >= 0 && Statue.isNear(painter, painter.world(place))) return true;
            if (scale < 0 && Statue.stand(painter, name, place, turn, decal.size, span)) return true;
        }
        if (name.startsWith("bracket_")) return g.begin(place, turn, decal.size, 0) && brackets(g, colors(name.substring(8)), Math.max(1, scale));
        if (name.startsWith("ring_")) {
            if (decal.size < BIG_RING || !g.begin(place, turn, decal.size, 0)) return false;
            wave(g, span, name.substring(5));
            return true;
        }
        Plan plan = PLANS.get(name);
        if (plan == null || !g.begin(place, turn, decal.size, plan.radius)) return false;
        // 크기가 정해진 대로 변하는 것은 오므라들거나 벌어지는 고리다.
        if (scale >= 0) closing(g, span, name, scale);
        else plan.design.draw(g, span);
        g.end();
        return !plan.flat;
    }

    static boolean lane(Painter painter, String name, Effect.Lane lane, Vec3 start, double turn, double length, double shown, double time) {
        if (!ROADS.containsKey(name) || lane.to - lane.from > ENDLESS) return false;
        if (Statue.lead(painter, name, start, turn, lane.size, length, new Span(time - lane.from, lane.to - time, 0, false))) return true;
        return road(painter, name, start, turn, lane.size, length * painter.unit(), shown * painter.unit(), new Span(time - lane.from, lane.to - time, 0, false));
    }

    static boolean disc(Painter painter, String name, Vec3 place, double size, Span span) {
        if (Statue.has(name) && Statue.stand(painter, name, place, 0, size, span)) return true;
        // 멀리서는 박혀 있는 해를 그리지 않고, 떨어진 자국만 잠깐 보인다.
        if (name.endsWith("sun")) span = new Span(span.age(), span.left() - BossFigures.BURIED + 1.5, span.spin(), false);
        if (span.left() <= 0) return true;
        Plan plan = PLANS.get(name);
        Solid g = painter.solids();
        if (!g.begin(place, 0, size, plan.radius)) return false;
        plan.design.draw(g, span);
        g.end();
        return true;
    }

    static boolean road(Painter painter, String name, Vec3 start, double turn, double wide, double length, double shown, Span span) {
        if (Statue.lead(painter, name, start, turn, wide, length / painter.unit(), span)) return true;
        Solid g = painter.solids();
        if (!g.begin(start, turn, wide, 0)) return false;
        ROADS.get(name).draw(g, span, g.radius, length, shown);
        g.end();
        return true;
    }

    // ---- 함께 쓰는 모양 ----

    /** 맞는 순간에 맞춰 조여 오는 네 조각 */
    private static boolean brackets(Solid g, int[] colors, double scale) {
        double far = g.radius * scale + 0.25;
        for (int i = 0; i < 4; i++) {
            double a = i * TAU / 4 + TAU / 8;
            g.box(Kind.GLOW, Math.sin(a) * far, 0.3, Math.cos(a) * far, 0.42, 0.42, 0.8, colors[0], 0, a, 0);
        }
        g.end();
        return true;
    }

    private static void closing(Solid g, Span s, String name, double scale) {
        double far = g.radius * scale, k = s.gone(0.2);
        int[] colors = colors(name.contains("pull") ? "purple" : name.contains("charm") ? "pink" : name.contains("venom") ? "venom" : name.contains("shade") ? "shade" : "stone");
        if (name.startsWith("mark_") || name.equals("crack")) {
            fill(g, far, k, colors);
            return;
        }
        if (far > 0.2) g.orbit(Kind.GLOW, far, count(far, 0.7), 0.3, colors, s.spin(), 0.3 * k, 0.28 * k, 0.7, 0);
    }

    /** 안쪽부터 차오르는 납작한 돌 */
    private static void fill(Solid g, double far, double k, int[] colors) {
        for (double r = 0.35; r < far; r += 0.62) {
            int count = Math.max(4, count(r, 0.62));
            for (int i = 0; i < count; i++) {
                double a = i * TAU / count + r, deep = 0.1 + 0.12 * dice(i + r * 7);
                g.box(Kind.STONE, Math.sin(a) * r, deep * k / 2, Math.cos(a) * r, 0.56, deep * k, 0.56, Solid.scale(colors[1], 0.7 + 0.3 * dice(i * 3 + r)), 0, a, 0);
            }
        }
    }

    /** 둘레를 wide마다 하나씩 채우는 개수 */
    static int count(double far, double wide) {
        return Math.max(3, Math.min(72, (int) Math.round(TAU * far / wide)));
    }

    /** 크기에 맞춰 솟는 돌 테두리 */
    static void border(Solid g, double far, double shown, double filled, int bright, int dark) {
        g.border(far, count(far, 1.05), 0.44, shown, filled, bright, dark);
    }

    /** 바깥으로 밀려나는 블록 물결 */
    private static void wave(Solid g, Span s, String name) {
        double p = s.age() / s.life(), far = g.radius * (0.3 + 0.7 * p), k = Math.min(1, p * 8) * Math.sqrt(1 - p);
        int[] colors = colors(name);
        if (name.equals("teal")) MythFloors.surge(g, s, far, k);
        else if (name.equals("dust") || name.equals("stone")) ripple(g, far, k, name.equals("dust") ? null : colors);
        else {
            int count = count(far, 0.95);
            double high = Math.min(0.75, 0.3 + g.radius * 0.05);
            g.orbit(Kind.GLOW, far, count, high * 0.35 * k, colors, 0.1, high * k, 0.4 * k, 0.85, -0.3);
            if (far > 1.6) g.orbit(Kind.GLOW, far - 0.55, count, high * 0.18 * k, new int[]{colors[1]}, 0.25, high * 0.5 * k, 0.34 * k, 0.7, -0.2);
        }
        g.end();
    }

    /** 땅이 들썩이며 지나간다. colors가 없으면 깔려 있는 블록이 튄다. */
    static void ripple(Solid g, double far, double k, int[] colors) {
        for (int row = 0; row < 2; row++) {
            double r = far - row * 0.9;
            if (r < 0.7) continue;
            int count = count(r, 0.95);
            for (int i = 0; i < count; i++) {
                double a = i * TAU / count + row * 0.2, high = (row == 0 ? 0.62 : 0.3) * k * (0.6 + 0.8 * dice(i * 3 + row));
                g.box(colors == null ? Kind.TURF : Kind.STONE, Math.sin(a) * r, high - 0.4, Math.cos(a) * r, 0.9, 0.86, 0.9, colors == null ? 0xF0F0F0 : colors[i % colors.length],
                        -0.4 * high, a, (dice(i) - 0.5) * 0.4 * k);
            }
        }
    }

    /** 그 자리에 깔린 흙과 돌이 튄다. */
    static void debris(Solid g, double t, double x, double z, int count, double speed, double up, double size, double life, int seed) {
        g.burst(Kind.DIRT, t, x, 0.2, z, count * 2 / 3, new int[]{0xFFFFFF, 0xD8D0C8}, speed, up, size, life, seed);
        g.burst(Kind.TURF, t, x, 0.2, z, count / 3, new int[]{0xFFFFFF}, speed * 0.9, up * 1.1, size, life, seed + 500);
    }

    /** 구덩이 한 칸의 모습. deep은 깊이, lit은 틈으로 새는 빛(없으면 0) */
    interface Hollow {
        double deep(double x, double z, double r);
    }

    /** 둥글게 파인 구덩이의 안쪽. 가장자리 밖의 칸은 벽이 된다. */
    static boolean crater(Solid g, double x, double z, double radius, double open, Kind kind, int[] colors, int lit, Hollow hollow) {
        if (radius * open < 0.15) return false;
        double cell = Math.max(0.5, radius / 3.4), wide = lit == 0 ? cell : cell * 0.88;
        int far = (int) Math.ceil(radius / cell) + 1;
        return g.pit(new Solid.Pit(Solid.Pit.ROUND, x, z, radius * Math.min(1, open), 0, open), () -> {
            for (int i = -far; i <= far; i++) {
                for (int j = -far; j <= far; j++) {
                    double px = i * cell, pz = j * cell, r = Math.hypot(px, pz);
                    if (r > radius + cell * 1.5) continue;
                    boolean wall = r > radius + cell * 0.2;
                    double top = wall ? 0.05 : -hollow.deep(px, pz, r), low = -5;
                    g.box(wall ? Kind.DIRT : kind, x + px, (top + low) / 2, z + pz, wall ? cell * 1.01 : wide, top - low, wall ? cell * 1.01 : wide,
                            wall ? 0xE8E0D8 : colors[(int) (dice(i * 7 + j * 13) * colors.length)]);
                    if (!wall && lit != 0) g.box(Kind.GLOW, x + px, top - 0.2 - 0.05, z + pz, cell, 0.1, cell, lit);
                }
            }
        });
    }

    /** 바깥으로 달려가는 고리가 꺼지기까지 */
    static double fading(double t, double life) {
        return t < 0 || t > life ? 0 : Math.min(1, t * 9) * (1 - lin(life * 0.5, life, t));
    }

    static double spread(double t, double life) {
        return out(t / life);
    }
}
