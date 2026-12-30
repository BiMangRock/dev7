package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.mob.MedusaForm;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.clamp;
import static levelzombies.client.fx.Sculptor.dice;
import static levelzombies.client.fx.Sculptor.ease;
import static levelzombies.client.fx.Sculptor.facing;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.ramp;
import static levelzombies.client.fx.Sculptor.wrap;

/** 메두사의 장면에 나오는 조각들: 튀는 파편, 밀려난 흙, 그림자, 독 웅덩이, 광선. 길이는 1/16블록 */
final class MedusaShapes {
    /** 메두사마다 다른 빛깔 */
    enum Hue {
        GREEN(0x70FF50, new int[]{0x58D048, 0xA8F068, 0x2C9C3C}, new int[]{0x1C7020, 0x58A848}, new int[]{0xC8FF90, 0x70F050, 0x38C040}),
        VIOLET(0xA868FF, new int[]{0x9C60F4, 0xD8B8FF, 0x5C28B0}, new int[]{0x442088, 0x8C60D8}, new int[]{0xE8D4FF, 0xB07CFF, 0x7C3CDC}),
        JADE(0x60FFC4, new int[]{0x40D8A0, 0xC0FFE4, 0x1C8C64}, new int[]{0x14694C, 0x58B898}, new int[]{0xD8FFF0, 0x60F0B8, 0x28B484}),
        GOLD(0xFFC840, new int[]{0xFFC030, 0xFFF0A0, 0xC87018}, new int[]{0x7C5010, 0xB89040}, new int[]{0xFFF4B0, 0xFFC838, 0xE88C1C});

        final int eye;
        final int[] main, ray, bit;

        Hue(int eye, int[] main, int[] ray, int[] bit) {
            this.eye = eye;
            this.main = main;
            this.ray = ray;
            this.bit = bit;
        }

        static Hue of(MedusaForm form) {
            return switch (form) {
                case OBSIDIAN -> VIOLET;
                case EMERALD -> JADE;
                case MARBLE -> GOLD;
            };
        }
    }

    /** 시각마다의 자리 */
    interface Track {
        Vec3 at(double time);
    }

    static final Vec3 NONE = Vec3.ZERO;
    static final int[] DARK = {0x100C1C, 0x241C3C, 0x3C2C60, 0x060410};
    static final int[] GREY = {0xE8E6DE, 0xF6F4EE, 0xC4C2BC, 0xDCCFA8};
    static final int[] PAPER = {0xD8C8A8, 0xB8A480, 0x988460, 0xF0E4CC};
    static final int[] EARTH = {0x5C4030, 0x6C4C38, 0x7C5A42, 0x5A4434};
    static final int[] SHELL = {0xC8E8C0, 0x74A884, 0x15603E, 0x4C8064};
    /** 흙 블록의 그림에 곱하는 색 */
    private static final int[] SOIL = {0xFFFFFF, 0xE4E0DC, 0xCCC8C4, 0xF4F0E8, 0xD8D4D0};
    private static final int[] VENOM = {0x0C5038, 0x127048, 0x1C9458, 0x38BC68, 0x78E880, 0xCCFFA8};

    private MedusaShapes() {
    }

    // ---- 상자 ----

    private static void slab(Solid solid, Solid.Kind kind, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        solid.box(kind, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, tilt, turn, lean);
    }

    /** 빛나는 조각 */
    static void glow(Solid solid, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        slab(solid, Solid.Kind.GLOW, at, tilt, turn, lean, wide, high, deep, color);
    }

    /** 빛나지 않는 조각 */
    static void solid(Solid solid, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        slab(solid, Solid.Kind.SMOOTH, at, tilt, turn, lean, wide, high, deep, color);
    }

    /** 밝은 색이면 빛나고 어두운 색이면 빛나지 않는다. */
    static void dark(Solid solid, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        boolean bright = (color >> 16 & 255) + (color >> 8 & 255) + (color & 255) > 330;
        slab(solid, bright ? Solid.Kind.GLOW : Solid.Kind.SMOOTH, at, tilt, turn, lean, wide, high, deep, color);
    }

    static void dirt(Solid solid, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        slab(solid, Solid.Kind.SMOOTH, at, tilt, turn, lean, wide, high, deep, color);
    }

    /** 그 자리 땅의 흙으로 된 덩어리 */
    static void soilBox(Solid solid, Vec3 at, double size, int a, int b) {
        slab(solid, Solid.Kind.DIRT, at, 0, dice(a, b + 2) * 0.6, 0, size, size, size, SOIL[Math.floorMod(a + b, 5)]);
    }

    /** at을 가운데로 way 쪽으로 누운 빛줄기 */
    static void ray(Solid solid, Vec3 at, Vec3 way, double wide, double length, int color) {
        slab(solid, Solid.Kind.BEAM, at, Math.atan2(way.y, way.horizontalDistance()), facing(way), 0, wide, wide, length, color);
    }

    // ---- 파편과 흙 ----

    /** 사방으로 튀었다가 떨어지는 조각. low부터 tall만큼 위까지에서 나온다. */
    static void shards(Solid solid, Vec3 at, double age, int count, double spread, int[] colors, int seed, double low, double tall, double up, double size, boolean lit) {
        if (age < 0 || age > 1.2) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double turn = i * 2.4 + seed, far = spread * (0.4 + 1.2 * dice(i, seed)) * age * 1.6;
            double high = low + tall * dice(i, seed + 1) + (26 + 30 * dice(i, seed + 2)) * up * age - 110 * age * age, wide = size * (0.5 + dice(i, seed + 3)) * (1 - ramp(0.6, 1.2, age));
            Vec3 place = at.add(Math.sin(turn) * far, Math.max(wide / 2, high), Math.cos(turn) * far);
            int color = colors[i % colors.length];
            if (lit) dark(solid, place, age * 8 + i, turn, age * 6, wide * (0.3 + 0.3 * dice(i, 41)), wide * (0.8 + dice(i, 42)), wide * 0.7, color);
            else solid(solid, place, age * 8 + i, turn, age * 6, wide * (0.5 + 0.4 * dice(i, 41)), wide * (0.8 + dice(i, 42)), wide * 0.7, color);
        }
    }

    /** 둥글게 밀려난 흙. 가운데에서 far만큼 떨어진 테두리가 가장 높고, 바깥으로 갈수록 낮고 성겨진다. */
    static void heap(Solid ground, Vec3 at, double k, int seed, double far) {
        if (k < 0.03) return;
        double wide = 6 + far * 0.2, high = 3 + far * 0.13, cell = far > 16 ? 3.2 : 2.5;
        int n = (int) Math.ceil((far + wide + 2) / cell);
        k = Math.min(1, k);
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                double x = (i + 0.5) * cell, z = (j + 0.5) * cell, off = Math.hypot(x, z) + 3 * (dice(Math.floor(x / 5), Math.floor(z / 5) + seed) - 0.5) - far;
                double d = off < 0 ? -off / (wide * 0.8) : off / wide, r1 = dice(i + 31, j + seed * 7);
                if (d > 1 || r1 < d * d * 1.05 - 0.08) continue;
                double tall = Math.max(0.7, Math.round(high * Math.pow(1 - d, 1.25) * (0.55 + 0.75 * dice(j + 57, i + seed * 3)) * 2) / 2.0) * k;
                slab(ground, Solid.Kind.DIRT, at.add(x, tall / 2 - 0.1, z), 0, 0, 0, cell, tall, cell, SOIL[(int) (r1 * 97) % 5]);
            }
        }
    }

    /** 땅이 부풀며 사방으로 가는 금 */
    static void fissures(Solid ground, Vec3 at, double k, double left) {
        int n = 6;
        for (int i = 0; i < 9; i++) {
            double turn = i * Sculptor.CIRCLE / 9 + 0.3;
            for (int j = 0; j < n * clamp(k * 1.4); j++) {
                double angle = turn + 0.5 * (dice(i, j) - 0.5);
                dark(ground, at.add(around(angle, 12 + j * 6, 0.35)), 0, -angle + 0.6 * (dice(j, i) - 0.5), 0, 1.7 * (1 - j / (double) n * 0.6) * left, 0.7, 7.4, 0x3C2A1C);
            }
        }
    }

    // ---- 그림자와 독 ----

    /** 계단진 그림자. 바닥에서 조금 솟아 꿈틀댄다. */
    static void shade(Solid ground, Vec3 at, double far, double time, double k) {
        if (k < 0.03) return;
        int n = (int) Math.ceil(far / 4) + 1;
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                if (!isShaded(i, j, far * k, time)) continue;
                double high = 1 + 0.9 * (0.5 + 0.5 * Math.sin(time * 7 + i * 1.7 + j * 2.3));
                boolean edge = !isShaded(i - 1, j, far * k, time) || !isShaded(i + 1, j, far * k, time) || !isShaded(i, j - 1, far * k, time) || !isShaded(i, j + 1, far * k, time);
                dark(ground, at.add(i * 4 + 2, high / 2, j * 4 + 2), 0, 0, 0, 4, edge ? 0.8 : high, 4, edge ? 0x2C1C4C : DARK[(i * 3 + j + 40) % 2 * 3]);
            }
        }
        for (int i = 0; i < 16; i++) {
            double u = wrap(time * 1.2 + dice(i, 1), 1), turn = i * 2.4, size = 2.2 * (1 - u) * k, off = far * 0.8 * dice(i, 2);
            dark(ground, at.add(Math.sin(turn) * off, 1 + 14 * u, Math.cos(turn) * off), 0, turn, 0, size * 0.6, size * 1.8, size * 0.6, i % 4 > 0 ? DARK[i % 4] : Hue.VIOLET.main[2]);
        }
    }

    private static boolean isShaded(int i, int j, double far, double time) {
        return Math.hypot((i + 0.5) * 4, (j + 0.5) * 4) + 6 * (dice(i + 40, j) - 0.5) + 1.5 * Math.sin(time * 6 + i * 2 + j) < far;
    }

    /** 하늘에서 떨어지는 송곳니 모양의 독 */
    static void fang(Solid ground, Vec3 at, double size) {
        double[][] parts = {{0, 1.2, 5}, {4.5, 2.6, 5}, {9, 3.8, 6}, {14, 2.4, 6}, {19, 1.2, 6}};
        int[] colors = {0xF4FFE0, 0xB0FF90, 0x50E890, 0x24A868, 0x187C50};
        for (int i = 0; i < parts.length; i++) glow(ground, at.add(0, (parts[i][0] + parts[i][2] / 2) * size, 0), 0, 0.5, 0, parts[i][1] * size, parts[i][2] * size, parts[i][1] * size, colors[i]);
    }

    /** 계단진 픽셀 독 웅덩이. 가장자리는 낮고 어둡고, 안쪽은 솟아 출렁인다. */
    static void venom(Solid ground, Vec3 at, double far, double k, double time, int seed) {
        if (k <= 0.02) return;
        int step = (int) Math.floor(time * 5), n = (int) Math.ceil(far / 4) + 1;
        double wide = far * k;
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                if (!isWet(i, j, wide, seed)) continue;
                boolean rim = !isWet(i - 1, j, wide, seed) || !isWet(i + 1, j, wide, seed) || !isWet(i, j - 1, wide, seed) || !isWet(i, j + 1, wide, seed);
                double high = rim ? 0.9 : 1.8;
                for (int q = 0; q < 4; q++) {
                    int x = i * 4 + q % 2 * 2 + 1, z = j * 4 + (q >> 1) * 2 + 1;
                    double v = Math.sin(x * 0.55 + step * 0.35 + seed) + Math.sin(z * 0.6 - step * 0.3) + 1.3 * (dice(x, z + seed) - 0.5);
                    int tone = rim ? v > 0.9 ? 1 : 0 : v > 1.75 ? 5 : v > 1.1 ? 4 : v > 0.1 ? 3 : v > -0.9 ? 2 : 1;
                    slab(ground, Solid.Kind.WATER, at.add(x, high / 2, z), 0, 0, 0, 2, high, 2, VENOM[tone]);
                }
            }
        }
        // 거품이 부풀었다가 터진다.
        for (int i = 0; i < 7; i++) {
            double turns = time * 0.9 + dice(i, seed), u = wrap(turns, 1), round = Math.floor(turns), turn = dice(i, round + seed) * Sculptor.CIRCLE, off = far * 0.75 * k * dice(i + 9, round);
            Vec3 place = at.add(Math.sin(turn) * off, 1.6, Math.cos(turn) * off);
            if (u < 0.7) {
                double size = Math.round(4.5 * u / 0.7 + 0.5);
                slab(ground, Solid.Kind.WATER, place.add(0, size / 2 - 0.4, 0), 0, 0, 0, size, size, size, 0x58DC7C);
                slab(ground, Solid.Kind.WATER, place.add(-size * 0.2, size - 0.2, size * 0.2), 0, 0, 0, size * 0.4, 0.6, size * 0.4, 0xE0FFC8);
            } else for (int side = 0; side < 4; side++) {
                double v = (u - 0.7) / 0.3, size = 1.4 * (1 - v), angle = side * Math.PI / 2;
                slab(ground, Solid.Kind.WATER, place.add(Math.cos(angle) * 6 * v, 4 + 7 * v - 11 * v * v, Math.sin(angle) * 6 * v), 0, 0, 0, size, size, size, 0xA8FF98);
            }
        }
    }

    private static boolean isWet(int i, int j, double wide, int seed) {
        return Math.hypot((i + 0.5) * 4, (j + 0.5) * 4) + 5 * (dice(i + 50, j + seed * 13) - 0.5) < wide;
    }

    // ---- 광선 ----

    /** 픽셀 조각이 빠르게 흘러가는 광선 한 줄기 */
    static void line(Solid air, Vec3 from, Vec3 to, double k, double time, int seed) {
        Vec3 gap = to.subtract(from), way = gap.normalize();
        double length = gap.length();
        int n = (int) Math.ceil(length / 5);
        double tilt = Math.atan2(way.y, way.horizontalDistance()), turn = facing(way);
        for (int j = 0; j < n; j++) {
            int v = (int) Math.floor(j - time * 34), step = Math.floorMod(v, 4);
            double wide = (1.35 + 0.5 * dice(v, seed) + (Math.floorMod(v, 5) == 0 ? 0.5 : 0)) * k;
            glow(air, from.add(way.scale((j + 0.5) * length / n)), tilt, turn, 0, wide, wide, length / n + 0.1, step == 0 ? Hue.VIOLET.main[0] : step == 2 ? Hue.VIOLET.main[1] : 0xFDF6FF);
        }
        Vec3 middle = from.add(gap.scale(0.5));
        ray(air, middle, way, 4.2 * k, length, Hue.VIOLET.ray[1]);
        ray(air, middle, way, 8.5 * k, length, Hue.VIOLET.ray[0]);
    }

    /** 광선이 지나간 자리. 가운데는 녹아 빛나다 식고, 둘레의 흙은 파여 밀려나고, 바깥으로 갈수록 성기게 그을린다. */
    static final class Scorch {
        private static final double CELL = 2, STEP = 0.012, HOLD = 2.8;
        private static final int REACH = 6;
        private static final double WIDE = 11;

        private record Cell(int x, int z, double far, double time) {
        }

        private record Crack(Vec3 at, double turn, double time) {
        }

        private final Track track;
        private final double from, to;
        private final Map<Long, Cell> cells = new HashMap<>();
        private final List<Crack> cracks = new ArrayList<>();
        /** 여기까지는 이미 새겼다. */
        private double carved, run, next = 7;
        private Vec3 last;

        Scorch(Track track, double from, double to) {
            this.track = track;
            this.from = from;
            this.to = to;
            carved = from;
        }

        private void carve(double until) {
            if (last == null) last = track.at(from);
            for (; carved <= until; carved += STEP) {
                Vec3 at = track.at(carved), gap = at.subtract(last);
                run += gap.length();
                last = at;
                if (run > next) {
                    next += 9 + 8 * dice(Math.floor(next), 3);
                    cracks.add(new Crack(at, Math.atan2(gap.x, gap.z) + (cracks.size() % 2 > 0 ? 1 : -1) * (0.8 + 0.7 * dice(cracks.size(), 4)), carved));
                }
                int x = (int) Math.floor(at.x / CELL), z = (int) Math.floor(at.z / CELL);
                for (int i = x - REACH; i <= x + REACH; i++) {
                    for (int j = z - REACH; j <= z + REACH; j++) {
                        double far = Math.hypot((i + 0.5) * CELL - at.x, (j + 0.5) * CELL - at.z);
                        if (far > WIDE) continue;
                        long key = i * 100000L + j;
                        Cell old = cells.get(key);
                        if (old == null || far < old.far || carved - old.time > 0.5 && far < old.far + 3) cells.put(key, new Cell(i, j, far, carved));
                    }
                }
            }
        }

        /** end는 광선이 끊긴 때 */
        void draw(Sculptor stage, double now, double end) {
            double until = Math.min(end, to);
            if (now < from) return;
            carve(until);
            stage.soil(ground -> {
                for (Cell cell : cells.values()) cell(ground, cell, now);
                for (int i = 0; i < cracks.size(); i++) crack(ground, cracks.get(i), i, now);
                embers(ground, now, until);
            });
        }

        private static double heat(double age) {
            return 1 - ramp(0.1, 2.1, age);
        }

        private static int color(double heat) {
            return heat > 0.8 ? 0xFFF4FF : heat > 0.55 ? 0xE0B0FF : heat > 0.3 ? 0xA050F0 : heat > 0.12 ? 0x6424B0 : 0x38185C;
        }

        private static void cell(Solid ground, Cell cell, double now) {
            double age = now - cell.time, k = 1 - ramp(HOLD, HOLD + 1.6, age + 0.6 * dice(cell.x, cell.z));
            if (k < 0.04) return;
            double n = dice(cell.x, cell.z), m = dice(Math.floorDiv(cell.x, 3), Math.floorDiv(cell.z, 3) + 9), off = cell.far + 2.6 * (m - 0.5) + 1.4 * (n - 0.5), heat = heat(age + 0.5 * n);
            Vec3 at = new Vec3((cell.x + 0.5) * CELL, 0, (cell.z + 0.5) * CELL);
            if (off < 1.5) {
                solid(ground, at.add(0, 0.2, 0), 0, 0, 0, CELL, 0.5 * k, CELL, 0x342C34);
                if (heat > 0.05 && (heat > 0.5 || n < heat * 1.7)) glow(ground, at.add(0, 0.5, 0), 0, 0, 0, CELL, 0.4 + 0.5 * heat, CELL, color(heat * (0.75 + 0.4 * dice(cell.x + 3, cell.z))));
            } else if (off < 3.8) {
                solid(ground, at.add(0, 0.3, 0), 0, 0, 0, CELL, (0.6 + 0.5 * Math.floor(n * 2)) * k, CELL, new int[]{0x302424, 0x3C2C26, 0x281E1E}[(int) (m * 3)]);
            } else if (off < 6.2) {
                double high = (1 + 2.4 * m * (1 - Math.abs(off - 4.8) / 1.6)) * k * ramp(0, 0.12, age);
                if (n > 0.16) slab(ground, Solid.Kind.DIRT, at.add(0, Math.max(0.3, high) / 2, 0), 0, 0, 0, CELL, Math.max(0.5, high), CELL, new int[]{0xB0A098, 0x90847C, 0xC8B8AC, 0x786C68}[(int) (dice(cell.x, cell.z + 7) * 4)]);
            } else if (n > 0.3 + (off - 6.2) * 0.16) solid(ground, at.add(0, 0.12, 0), 0, 0, 0, CELL, 0.4 * k, CELL, off < 7.6 ? 0x383424 : 0x4C5028);
        }

        /** 옆으로 갈라져 나간 가는 금 */
        private static void crack(Solid ground, Crack crack, int index, double now) {
            double age = now - crack.time, k = 1 - ramp(HOLD - 1.4, HOLD + 0.2, age), heat = heat(age * 0.85), turn = crack.turn, length = 4 + Math.floor(5 * dice(index, 6));
            Vec3 at = crack.at;
            for (int j = 0; j < length * ramp(0, 0.16, age); j++) {
                turn += 1.1 * (dice(j, index) - 0.5);
                double wide = (1.5 - j * 0.13) * k;
                at = at.add(Math.sin(turn) * 2.6, 0, Math.cos(turn) * 2.6);
                solid(ground, new Vec3(at.x, 0.3, at.z), 0, turn, 0, wide + 0.9 * k, 0.7, 3, 0x2C2024);
                if (heat > 0.08) glow(ground, new Vec3(at.x, 0.62, at.z), 0, turn, 0, wide * 0.8, 0.35, 2.9, color(heat * (1 - j * 0.07)));
            }
        }

        /** 갓 지나간 곳의 보랏빛 불꽃과 튀는 불씨 */
        private void embers(Solid ground, double now, double until) {
            for (int i = 0; i < 90; i++) {
                if (!Quality.keeps(i)) continue;
                double born = mix(from, to, (i + dice(i, 1)) / 90), age = now - born;
                if (age < 0 || age > 2.4 || born > until) continue;
                Vec3 at = track.at(born).add(6 * (dice(i, 2) - 0.5), 0, 6 * (dice(i, 3) - 0.5));
                double fire = ramp(0, 0.08, age) * (1 - ramp(0.25, 0.95, age)) * (0.6 + 0.4 * Math.sin(now * 26 + i * 2)), high = (4 + 7 * dice(i, 4)) * fire;
                if (fire > 0.05) {
                    glow(ground, new Vec3(at.x, high / 2, at.z), 0, i, 0.12 * Math.sin(now * 13 + i), 1.9 * fire, high, 1.9 * fire, Hue.VIOLET.main[0]);
                    glow(ground, new Vec3(at.x, high * 0.32, at.z), 0, i, 0, 1.2 * fire, high * 0.7, 2.2 * fire, 0xF4E0FF);
                }
                double u = age * (1.1 + 0.6 * dice(i, 5)), size = 1.3 * (1 - u);
                if (u < 1) glow(ground, new Vec3(at.x + 16 * u * (dice(i, 6) - 0.5), 5 + 34 * u * dice(i, 7) - 16 * u * u, at.z + 16 * u * (dice(i, 8) - 0.5)), u * 7, i, u * 5, size, size, size, Hue.VIOLET.bit[i % 3]);
            }
        }
    }

    // ---- 금빛과 대리석 ----

    /** 금빛 조각이 줄지어 땅을 스치며 흘러간다. */
    static void stream(Solid ground, Vec3 from, Vec3 to, double age, double takes, int count, double arch) {
        if (age < 0 || age > takes + 0.6) return;
        Vec3 side = new Vec3(to.z - from.z, 0, from.x - to.x).normalize();
        for (int i = 0; i < count; i++) {
            double u = (age - 0.6 * i / count) / takes;
            if (u <= 0 || u >= 1 || !Quality.keeps(i)) continue;
            double size = 2.4 * Math.sqrt(Math.sin(u * Math.PI)) * (0.4 + 0.8 * dice(i, 2)), sway = 5 * Math.sin(u * 9 + i) * Math.sin(u * Math.PI);
            Vec3 at = from.add(to.subtract(from).scale(u * u * (3 - 2 * u))).add(side.scale(sway)).add(0, 2 + arch * Math.sin(u * Math.PI) + 4 * dice(i, 3), 0);
            glow(ground, at, age * 7 + i, i, age * 5, size, size * 0.7, size * 0.8, Hue.GOLD.bit[i % 3]);
        }
    }

    /** 기둥 둘레로 피어오르는 금빛 */
    static void rising(Solid ground, Vec3 at, double k, double time, int seed) {
        if (k < 0.02) return;
        for (int i = 0; i < 32; i++) {
            if (!Quality.keeps(i)) continue;
            double u = wrap(time * 1.3 + dice(i, seed), 1), turn = i * 2.4 + time, size = 2.2 * Math.sin(u * Math.PI) * k;
            glow(ground, at.add(Math.sin(turn) * 11, 58 * u, Math.cos(turn) * 11), time * 4, turn, 0, size * 0.6, size * 1.5, size * 0.6, Hue.GOLD.bit[i % 3]);
        }
    }

    /** 손에서 피어오르는 금빛 */
    static void sparks(Solid air, Vec3 at, int count, double far, double high, double size, double time) {
        for (int i = 0; i < count; i++) {
            double u = wrap(time * 1.4 + dice(i, 1), 1), turn = i * 2.4 + time * 4, wide = size * (1 - u), off = far * (1 - u * 0.5);
            glow(air, at.add(Math.sin(turn) * off, high * u, Math.cos(turn) * off), time * 5, turn, 0, wide * 0.7, wide * 1.4, wide * 0.7, Hue.GOLD.bit[i % 3]);
        }
    }

    /** 몸이 위에서부터 돌가루가 되어 흘러내려 발치에 쌓인다. */
    static void fall(Solid ground, double age) {
        if (age < 0 || age > 3) return;
        for (int i = 0; i < 150; i++) {
            if (!Quality.keeps(i)) continue;
            double from = 40 * dice(i, 1), late = age - 0.9 * (1 - from / 40) - 0.1 * dice(i, 2), turn = i * 2.4, size = (1.2 + 2.4 * dice(i, 3)) * (1 - ramp(1.3, 2.2, age));
            if (late < 0) continue;
            double high = Math.max(size * 0.4, from - 70 * late * late), far = 4 + 10 * dice(i, 4) + 14 * ease(0, 0.8, late) * dice(i, 5);
            boolean flying = high > size;
            Vec3 at = new Vec3(Math.sin(turn) * far, high, Math.cos(turn) * far);
            solid(ground, at, flying ? late * 6 + i : 0, turn, flying ? late * 4 : 0, size * 1.3, size * 0.8, size, i % 6 > 0 ? GREY[i % 4] : Hue.GOLD.main[i % 3]);
        }
    }

    /** 돌기둥이 무너진 잔해 */
    static void ruin(Solid ground, Vec3 at, double age, int seed) {
        if (age < 0 || age > 1.6) return;
        for (int i = 0; i < 110; i++) {
            if (!Quality.keeps(i)) continue;
            double turn = i * 2.4 + seed, from = 4 + 54 * dice(i, seed + 5), late = Math.max(0, age - 0.1 * (1 - from / 60)), speed = 12 + 26 * dice(i, seed + 6);
            double size = (1.8 + 3.4 * Math.pow(dice(i, seed + 7), 2)) * (1 - ramp(1.1, 1.6, age)), high = Math.max(size / 2, from + 12 * late - 120 * late * late), far = 4 + speed * Math.min(late, 0.7);
            boolean flying = high > size / 2;
            solid(ground, at.add(Math.sin(turn) * far, high, Math.cos(turn) * far), flying ? late * 6 + i : 0, turn, flying ? late * 5 : 0, size * 1.5, size * (0.6 + 0.7 * dice(i, 44)), size, GREY[i % 4]);
            if (i % 3 > 0) continue;
            double bit = 1.6 * (1 - age / 1.6), off = speed * 1.3 * late;
            glow(ground, at.add(Math.sin(turn + 1) * off, Math.max(1, from + 20 * late - 110 * late * late), Math.cos(turn + 1) * off), late * 9, i, 0, bit, bit, bit, Hue.GOLD.main[i % 3]);
        }
    }
}
