package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.client.Quality;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/** 색을 입힌 그림 여러 장으로 그리는 이펙트. 매 순간 시각만 보고 모두 새로 놓고, 같은 그림끼리 모아 한 번에 그린다. */
class Strokes extends Effect {
    static final double CIRCLE = Math.PI * 2;
    private static final double KEEP = 0.6;
    /** 부드럽게 번지는 빛. 투명도 대신 밝기로 옅어지는 그림이다. */
    private static final String GLOW = "bloom_glow";

    interface Drawing {
        void draw(Strokes strokes, double time);
    }

    /** 그림 한 장 */
    static final class Stroke {
        private final Vec3 place;
        private final double size;
        private final int frame;
        private int tint = 0xFFFFFF;
        private double alpha = 1;
        private double turn;
        private boolean bright;
        private Vec3 right;
        private Vec3 up;

        private Stroke(Vec3 place, double size, int frame) {
            this.place = place;
            this.size = size;
            this.frame = frame;
        }

        Stroke tint(int rgb) {
            tint = rgb;
            return this;
        }

        Stroke alpha(double alpha) {
            this.alpha = alpha;
            return this;
        }

        /** 밤에도 어두워지지 않는다. */
        Stroke bright() {
            bright = true;
            return this;
        }

        /** 라디안 */
        Stroke turn(double turn) {
            this.turn = turn;
            return this;
        }

        /** 카메라를 보지 않고 장면 안에 정해진 쪽으로 놓인다. */
        Stroke lay(Vec3 right, Vec3 up) {
            this.right = right;
            this.up = up;
            return this;
        }
    }

    private enum Kind {
        GROUND, GROUND_LIGHT, PLAIN, LIGHT,
        /** 크게 번쩍이는 빛. 땅에 반듯하게 잘리지 않게 무엇보다 위에 그린다. */
        FLASH
    }

    /** 두 가장자리를 잇는 띠. 다른 그림과 함께 모아 두었다가 바닥 그림 다음에 그린다. */
    static final class Band {
        private final Vec3[] outer;
        private final Vec3[] inner;
        private final int tint;
        private final double alpha;
        private double repeats;
        private double flow;

        private Band(Vec3[] outer, Vec3[] inner, int tint, double alpha) {
            this.outer = outer;
            this.inner = inner;
            this.tint = tint;
            this.alpha = clamp(alpha);
        }

        /** 그림을 마디마다 되풀이하고 flow만큼 밀어 흐르게 한다. */
        Band repeat(double times, double flow) {
            repeats = times;
            this.flow = flow;
            return this;
        }
    }

    private record Ribbon(String sprite, boolean glows) {
    }

    private record Batch(Kind kind, Sprite sprite) {
    }

    private final Drawing drawing;
    private final Map<Batch, List<Stroke>> batches = new LinkedHashMap<>();
    private final Map<Ribbon, List<Band>> bands = new LinkedHashMap<>();
    Painter painter;

    Strokes(double from, double to, Drawing drawing) {
        this.from = from;
        this.to = to;
        this.drawing = drawing;
    }

    /** 천천히 시작해 천천히 멈추는 값 */
    static double ramp(double from, double to, double now) {
        double k = clamp((now - from) / (to - from));
        return k * k * (3 - 2 * k);
    }

    static double dice(double a, double b) {
        double value = Math.sin(a * 127.1 + b * 311.7 + 17.3) * 43758.5453;
        return value - Math.floor(value);
    }

    // ---- 놓기 ----

    private Stroke put(Kind kind, String name, double frame, Vec3 place, double size) {
        Sprite sprite = Sprite.of(name);
        Stroke stroke = new Stroke(place, size, (int) Math.max(0, Math.min(sprite.frames() - 1, frame)));
        if (size > 0.05) batches.computeIfAbsent(new Batch(kind, sprite), key -> new ArrayList<>()).add(stroke);
        return stroke;
    }

    /** 주변 밝기를 따르는 그림 */
    Stroke plain(String name, double frame, Vec3 place, double size) {
        return put(Kind.PLAIN, name, frame, place, size);
    }

    /** 뒤에 빛을 더하는 그림 */
    Stroke light(String name, double frame, Vec3 place, double size) {
        return put(Kind.LIGHT, name, frame, place, size);
    }

    /** 땅에 잘리지 않고 번쩍이는 큰 빛 */
    Stroke flare(String name, double frame, Vec3 place, double size) {
        return put(Kind.FLASH, name, frame, place, size);
    }

    /** 땅의 높낮이를 따라 눕는 그림 */
    Stroke ground(String name, double frame, Vec3 place, double size) {
        return put(Kind.GROUND, name, frame, place, size);
    }

    Stroke groundLight(String name, double frame, Vec3 place, double size) {
        return put(Kind.GROUND_LIGHT, name, frame, place, size);
    }

    /** 두 가장자리를 잇는 띠. 바로 그린다. */
    void band(String name, Vec3[] outer, Vec3[] inner, int rgb, double alpha) {
        Sprite sprite = Sprite.of(name);
        painter.tint(rgb, 1);
        painter.begin(sprite, false, false, VertexFormat.Mode.QUADS);
        int count = outer.length - 1;
        for (int i = 0; i < count; i++) painter.strip(outer[i], outer[i + 1], inner[i + 1], inner[i], i / (double) count, (i + 1) / (double) count, alpha);
        painter.end();
        painter.tint(0xFFFFFF, 1);
    }

    Band band(String name, Vec3[] outer, Vec3[] inner, int rgb, double alpha, boolean glows) {
        Band band = new Band(outer, inner, rgb, alpha);
        if (band.alpha > 0.01 && outer.length > 1) bands.computeIfAbsent(new Ribbon(name, glows), key -> new ArrayList<>()).add(band);
        return band;
    }

    /** 점을 잇는 띠. 카메라를 보고, wide가 처음(0)부터 끝(1)까지의 굵기를 정한다. */
    Band ribbon(String name, List<Vec3> points, DoubleUnaryOperator wide, int rgb, double alpha, boolean glows) {
        int last = points.size() - 1;
        Vec3[] outer = new Vec3[last + 1], inner = new Vec3[last + 1];
        Vec3 eye = painter.cameraAt();
        for (int i = 0; i <= last; i++) {
            Vec3 way = points.get(Math.min(last, i + 1)).subtract(points.get(Math.max(0, i - 1)));
            Vec3 side = way.cross(points.get(i).subtract(eye)).normalize().scale(wide.applyAsDouble(last == 0 ? 0 : i / (double) last) / 2);
            outer[i] = points.get(i).add(side);
            inner[i] = points.get(i).subtract(side);
        }
        return band(name, outer, inner, rgb, alpha, glows);
    }

    // ---- 자주 쓰는 모양 ----

    /** 꽃잎이 소용돌이치며 터진다. age는 터진 뒤의 초 */
    void bloom(Vec3 center, double age, double size, int rgb, int petals, String leaf, boolean flash) {
        if (age < 0 || age > 1.5) return;
        if (flash) {
            light(GLOW, 0, center, size * 2.8).tint(rgb).alpha(0.8 * (1 - ramp(0, 0.5, age)));
            groundLight("bloom_ring", age * 11, center, size * 2.8 * ramp(-0.15, 0.7, age)).tint(rgb).alpha(1 - ramp(0.3, 0.75, age));
            for (int i = 0; i < 10; i++) {
                double angle = CIRCLE * dice(i, 103), far = size * ramp(-0.1, 0.7, age) * (0.6 + 0.6 * dice(i, 104));
                light("bloom_star", (age * 9 + i) % 4, center.add(Math.sin(angle) * far, size * dice(i, 105), Math.cos(angle) * far), 7).tint(0xFFF4C8).alpha(1 - ramp(0.4, 0.9, age));
            }
        }
        for (int i = 0; i < petals; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = CIRCLE * i / petals * 3 + age * (3.2 - 1.6 * age);
            double far = size * (0.35 + 0.9 * dice(i, 100)) * (1 - Math.pow(1 - clamp(age / 1.1), 2.4));
            double high = size * (0.3 + 1.2 * dice(i, 101)) * Math.sin(clamp(age / 1.5) * 2.6) * 1.1;
            plain(leaf, (age * 13 + i) % 6, center.add(Math.sin(angle) * far, high, Math.cos(angle) * far), 5.2 - i % 3).turn(age * 5 + i).alpha(1 - ramp(1, 1.5, age));
        }
    }

    /** 땅에서 솟을 때의 흙덩이와 먼지 */
    void erupt(Vec3 place, double age, double size, int rgb) {
        if (age < 0 || age > 1.3) return;
        for (int i = 0; i < 9; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = CIRCLE * dice(i, 110), speed = size * (1 + 1.6 * dice(i, 111)), high = 1 + speed * (2.6 + dice(i, 112)) * age - 78 * age * age;
            if (high > 0) plain("bloom_chunk", i % 4, place.add(Math.sin(angle) * speed * age * 1.4, high, Math.cos(angle) * speed * age * 1.4), 3.2 - i % 3 * 0.6).turn(age * 11 + i);
        }
        double part = age / 1.2, far = size * 0.8 * ramp(-0.1, 0.5, age);
        for (int i = 0; i < 7 && part < 1; i++) {
            double angle = CIRCLE * i / 7;
            plain("bloom_dust" + i % 3, 2 + part * 7.9, place.add(Math.sin(angle) * far, 3 + 6 * part, Math.cos(angle) * far), size * 1.5).alpha(0.6);
        }
        groundLight("bloom_ring", age * 14, place, size * 2.6 * ramp(-0.1, 0.5, age)).tint(rgb).alpha(1 - ramp(0.15, 0.5, age));
        light(GLOW, 0, place.add(0, 5, 0), size * 2.8).tint(rgb).alpha(0.8 * (1 - ramp(0, 0.35, age)));
    }

    /** 둘레를 돌며 떠오르는 꽃잎 */
    void whirl(Vec3 center, double time, int count, double radius, double height, int[] colors, double alpha) {
        if (alpha < 0.02) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double part = (time * 0.8 + i / (double) count) % 1, angle = i * 2.4 + part * 5, far = radius * (1 - 0.5 * part);
            plain("bloom_petal", (time * 9 + i) % 6, center.add(Math.sin(angle) * far, height * part, Math.cos(angle) * far), 4.6 - i % 3)
                    .turn(angle).tint(colors[i % colors.length]).alpha(alpha * Math.sin(part * Math.PI));
        }
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double time) {
        this.painter = painter;
        batches.clear();
        bands.clear();
        place(time);
        drawPlaced(painter);
        Vec3 eye = painter.cameraAt();
        for (Kind kind : Kind.values()) {
            if (kind == Kind.PLAIN) bands.forEach(this::draw);
            batches.forEach((batch, strokes) -> {
                if (batch.kind == kind) draw(batch, strokes, eye);
            });
        }
        painter.tint(0xFFFFFF, 1);
    }

    /** 이번 순간의 것을 모두 놓는다. */
    void place(double time) {
        drawing.draw(this, time);
    }

    /** 그림보다 먼저 그려야 하는 것을 그린다. */
    void drawPlaced(Painter painter) {
    }

    private void draw(Ribbon ribbon, List<Band> list) {
        Sprite sprite = Sprite.of(ribbon.sprite);
        if (ribbon.glows) draw(sprite, list, false, 0.35);
        draw(sprite, list, ribbon.glows, 1);
        painter.tint(0xFFFFFF, 1);
    }

    private void draw(Sprite sprite, List<Band> list, boolean glows, double fade) {
        painter.begin(sprite, glows, false, VertexFormat.Mode.QUADS);
        for (Band band : list) {
            painter.tint(fade < 1 ? 0 : band.tint, 1);
            int count = band.outer.length - 1;
            for (int i = 0; i < count; i++) {
                double near = i / (double) count, step = 1.0 / count;
                if (band.repeats > 0) {
                    step *= band.repeats;
                    near = (near * band.repeats + band.flow) % 1;
                    if (near < 0) near++;
                }
                painter.strip(band.outer[i], band.outer[i + 1], band.inner[i + 1], band.inner[i], near, Math.min(1, near + step), band.alpha * fade);
            }
        }
        painter.end();
    }

    /** 보는 사람에게 오른쪽인 수평 방향 */
    Vec3 across(Vec3 place) {
        Vec3 gap = place.subtract(painter.cameraAt());
        return new Vec3(-gap.z, 0, gap.x).normalize();
    }

    private void draw(Batch batch, List<Stroke> strokes, Vec3 eye) {
        boolean flat = batch.kind == Kind.GROUND || batch.kind == Kind.GROUND_LIGHT, over = batch.kind == Kind.FLASH, glows = over || batch.kind == Kind.LIGHT || batch.kind == Kind.GROUND_LIGHT;
        Sprite sprite = batch.sprite;
        // 멀리 있는 것부터 그려야 반투명한 그림이 바르게 겹친다.
        if (batch.kind == Kind.PLAIN) strokes.sort(Comparator.comparingDouble(stroke -> -stroke.place.distanceToSqr(eye)));
        // 밝은 하늘 앞에서도 하얗게 타지 않게, 빛을 더하기 전에 뒤를 조금 어둡게 한다.
        if (glows) draw(sprite, strokes, flat, false, over, KEEP);
        draw(sprite, strokes, flat, glows, over, 1);
    }

    /** @param fade 1보다 작으면 색 없이 그만큼 어둡게만 칠한다. */
    private void draw(Sprite sprite, List<Stroke> strokes, boolean flat, boolean glows, boolean over, double fade) {
        VertexFormat.Mode mode = flat ? VertexFormat.Mode.TRIANGLES : VertexFormat.Mode.QUADS;
        boolean soft = sprite == Sprite.of(GLOW);
        if (soft) painter.beginGlow(sprite, !glows, over, mode);
        else painter.begin(sprite, glows, over, mode);
        for (Stroke stroke : strokes) {
            double alpha = clamp(stroke.alpha) * fade;
            if (alpha < 0.01 || !painter.sees(stroke.place, stroke.right != null ? 2 * (stroke.right.length() + stroke.up.length()) : stroke.size)) continue;
            if (soft) {
                painter.tint(glows ? stroke.tint : 0xFFFFFF, alpha);
                alpha = 1;
            } else painter.tint(stroke.tint, fade < 1 ? 0 : flat || glows || stroke.bright ? 1 : painter.brightness(stroke.place));
            if (flat) {
                painter.ground(stroke.place, Math.toDegrees(stroke.turn), stroke.size, stroke.size * sprite.height() / sprite.width(),
                        (stroke.frame + 0.001) / sprite.frames(), (stroke.frame + 0.999) / sprite.frames(), 0.001, 0.999, alpha);
            } else if (stroke.right != null) painter.panel(sprite, stroke.frame, stroke.place, stroke.right, stroke.up, alpha);
            else painter.turned(sprite, stroke.frame, stroke.place, stroke.size, stroke.turn, alpha);
        }
        painter.end();
    }
}
