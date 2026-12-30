package levelzombies.client.dawn;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.fx.FloorArt;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/**
 * 신의 빛을 그리는 붓. 길이는 1/16블록이고 자리는 at으로 정한 기준점에서 잰다. Y가 위다.
 * 같은 종류끼리 모았다가 한꺼번에 그린다. 세기는 겹쳐서 밝아지는 정도다.
 */
final class Brush {
    static final int WHITE = 0xFFFFFF;
    static final int PALE = 0xFFFBE0;
    static final int CREAM = 0xFFE48C;
    static final int GOLD = 0xFFC850;
    static final int[] LIGHT = {PALE, CREAM, GOLD, WHITE};
    static final int[] SOUL = {0xFFFFFF, 0xCFE8FF, 0x8CC8FF};
    static final int[] GLASS = {0xFF6A5C, 0xFFB43C, 0xFFE45C, 0x58C878, 0x48A8F0, 0x8C74F0, 0xF078B4};

    /** 구한 수마다의 여명의 빛깔: 검붉은 여명에서 하얀 여명까지 */
    static final int[] DYES = {0xB4202C, 0xDC3438, 0xF45C38, 0xFF9440, 0xFFC04C, 0xFFDC84, 0xFFF4D0};
    /** 최종 단계의 색유리 */
    static final int[] RUBY = {0xFF2448, 0xFF7A30, 0xFFD040, 0xFF4CA8, 0xA448FF, 0x3A58F0};

    /** 새벽하늘까지의 거리. 보이는 거리 안이어야 하늘과 구름 앞에 그려진다. */
    private static final double SKY_FAR = 1900;
    private static final int SIDES = 12;

    /** 그림 하나와 겹치는 방식. 적힌 차례로 그린다. */
    private enum Layer {
        SKIES("white", false, false), SHADES("white", false, false), BITS("white", false, true), FEATHERS("feather", false, true), PANES("pane", false, false), SHARDS("white", false, false),
        SEALS("seal", true, false), GLOWS("soft", true, false), BEAMS("streak", true, false), FACES("white", true, false);

        private final ResourceLocation texture;
        private final boolean additive;
        private final boolean solid;
        private final BufferBuilder buffer = new BufferBuilder(4096);

        Layer(String texture, boolean additive, boolean solid) {
            this.texture = LevelZombies.id("textures/effect/dawn_" + texture + ".png");
            this.additive = additive;
            this.solid = solid;
        }
    }

    private final PoseStack pose;
    private final Matrix4f matrix;
    private final Vec3 camera;
    private final Vec3 right;
    private final Vec3 up;
    final double clock;
    /** 바닥에 세우는 블록 */
    private final FloorArt floor;
    private Vec3 base = Vec3.ZERO;
    private int seals;
    /** 최종 단계의 빛깔. 구한 수(0~6)이고, 물들이지 않으면 -1 */
    private int tone = -1;
    private final Map<Integer, Integer> toned = new HashMap<>();

    Brush(PoseStack pose, Camera camera, double clock) {
        this.pose = pose;
        this.matrix = pose.last().pose();
        this.camera = camera.getPosition();
        this.right = toVec3(camera.getLeftVector()).scale(-1);
        this.up = toVec3(camera.getUpVector());
        this.clock = clock;
        floor = new FloorArt(matrix, camera);
        floor.dye(this::toned);
        for (Layer layer : Layer.values()) layer.buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static Vec3 toVec3(Vector3f vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }

    void at(Vec3 base) {
        this.base = base;
    }

    /** 이제부터 칠하는 금빛을 구한 수에 맞는 여명의 빛깔로 물들인다. -1이면 본디 빛깔 */
    void tone(int saved) {
        if (tone != saved) toned.clear();
        tone = saved;
    }

    private int toned(int color) {
        return tone < 0 ? color : toned.computeIfAbsent(color, this::dye);
    }

    /** 노란빛과 흰빛만 물들인다. 푸른 원처럼 뜻이 있는 색은 그대로 둔다. */
    private int dye(int color) {
        float[] hsb = Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        boolean warm = hsb[0] < 0.18F && hsb[1] > 0.02F;
        if (!warm) return color;
        double keep = lin(0.12, 0.02, hsb[1]);
        return blend(DYES[tone], color, Math.max(keep, 0.35 * hsb[2] * (1 - hsb[1])));
    }

    static int blend(int a, int b, double k) {
        int red = (int) mix(a >> 16 & 255, b >> 16 & 255, k), green = (int) mix(a >> 8 & 255, b >> 8 & 255, k), blue = (int) mix(a & 255, b & 255, k);
        return red << 16 | green << 8 | blue;
    }

    /** 세계의 자리를 기준점에서 잰 길이로 바꾼다. */
    Vec3 local(Vec3 world) {
        return world.subtract(base).scale(16);
    }

    /** 모은 것을 모두 그린다. */
    void finish() {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        for (Layer layer : Layer.values()) {
            layer.buffer.end();
            RenderSystem.setShaderTexture(0, layer.texture);
            RenderSystem.depthMask(layer.solid);
            if (layer.additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            else RenderSystem.defaultBlendFunc();
            BufferUploader.end(layer.buffer);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ---- 계산 ----

    static double clamp(double value) {
        return Mth.clamp(value, 0, 1);
    }

    /** a에서 0, b에서 1이 되는 부드러운 값 */
    static double ramp(double a, double b, double x) {
        double k = clamp((x - a) / (b - a));
        return k * k * (3 - 2 * k);
    }

    static double lin(double a, double b, double x) {
        return clamp((x - a) / (b - a));
    }

    static double mix(double a, double b, double k) {
        return a + (b - a) * k;
    }

    /** a에서 b까지 부풀었다 꺼지는 값 */
    static double swell(double a, double b, double x) {
        return Math.sin(Math.PI * lin(a, b, x));
    }

    /** 늘 같은 값이 나오는 무작위 수 */
    static double hash(double seed) {
        double value = Math.sin(seed * 127.1 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    // ---- 점 ----

    private void vertex(Layer layer, Vec3 place, double u, double v, int color, double alpha) {
        if (layer != Layer.SHARDS && layer != Layer.PANES && layer != Layer.SKIES && layer != Layer.SHADES) color = toned(color);
        layer.buffer.vertex(matrix, (float) (base.x + place.x / 16 - camera.x), (float) (base.y + place.y / 16 - camera.y), (float) (base.z + place.z / 16 - camera.z))
                .uv((float) u, (float) v).color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (255 * clamp(alpha))).endVertex();
    }

    /** 가운데와 두 방향의 절반 길이로 정한 네모. 세기가 1을 넘으면 겹쳐 칠한다. */
    private void quad(Layer layer, Vec3 center, Vec3 x, Vec3 y, int color, double strength) {
        for (double left = strength; left > 0.004; left -= 1) {
            vertex(layer, center.subtract(x).add(y), 0, 0, color, left);
            vertex(layer, center.subtract(x).subtract(y), 0, 1, color, left);
            vertex(layer, center.add(x).subtract(y), 1, 1, color, left);
            vertex(layer, center.add(x).add(y), 1, 0, color, left);
        }
    }

    /** X, Y, Z 차례로 겹친 회전 */
    private static Vec3 turn(Vec3 v, double rx, double ry, double rz) {
        double c = Math.cos(rz), s = Math.sin(rz);
        v = new Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z);
        c = Math.cos(ry);
        s = Math.sin(ry);
        v = new Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c);
        c = Math.cos(rx);
        s = Math.sin(rx);
        return new Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c);
    }

    // ---- 붓질 ----

    /** 색칠한 작은 정육면체 */
    void bit(double x, double y, double z, double size, int color, double turn) {
        Vec3 center = new Vec3(x, y, z);
        size *= apart(center);
        if (size <= 0.03) return;
        Vec3[] axes = {turn(new Vec3(size / 2, 0, 0), turn, turn * 0.7, 0), turn(new Vec3(0, size / 2, 0), turn, turn * 0.7, 0), turn(new Vec3(0, 0, size / 2), turn, turn * 0.7, 0)};
        for (int i = 0; i < 3; i++) {
            Vec3 out = axes[i], a = axes[(i + 1) % 3], b = axes[(i + 2) % 3];
            // 카메라에서 보이는 쪽만 칠한다.
            Vec3 view = base.add(center.scale(1 / 16.0)).subtract(camera);
            if (out.dot(view) > 0) out = out.scale(-1);
            double light = i == 1 ? 1 : i == 0 ? 0.86 : 0.93;
            quad(Layer.BITS, center.add(out), a, b, shade(color, light), 1);
        }
    }

    private static int shade(int color, double light) {
        return (int) ((color >> 16 & 255) * light) << 16 | (int) ((color >> 8 & 255) * light) << 8 | (int) ((color & 255) * light);
    }

    void bit(Vec3 place, double size, int color, double turn) {
        bit(place.x, place.y, place.z, size, color, turn);
    }

    /** 코앞의 빛이 화면을 덮지 않게 줄이는 정도. near보다 가까우면 0, 그 세 배보다 멀면 1 */
    private double faded(Vec3 place, double near, boolean flat) {
        Vec3 gap = base.add(place.scale(1 / 16.0)).subtract(camera).scale(16);
        return ramp(near, near * 3 + 8, flat ? gap.horizontalDistance() : gap.length());
    }

    /** 눈앞을 스치는 조각은 작게 그린다. */
    private double apart(Vec3 place) {
        return ramp(14, 52, base.add(place.scale(1 / 16.0)).distanceTo(camera) * 16);
    }

    /** 카메라를 보는 둥근 빛 */
    void glow(Vec3 place, double size, int color, double strength) {
        strength *= faded(place, size * 0.12, false);
        if (strength <= 0.01 || size <= 0) return;
        quad(Layer.GLOWS, place, right.scale(size / 2), up.scale(size / 2), color, strength * mix(0.9, 0.3, lin(60, 300, size)));
    }

    void glow(double x, double y, double z, double size, int color, double strength) {
        glow(new Vec3(x, y, z), size, color, strength);
    }

    /** 눕힌 해 문양 */
    void sigil(double x, double z, double radius, int color, double strength, double spin, double y) {
        seal(new Vec3(x, y + 0.02 * (seals++ % 40), z), radius, -Math.PI / 2, 0, spin, color, strength);
    }

    void sigil(double x, double z, double radius, int color, double strength, double spin) {
        sigil(x, z, radius, color, strength, spin, 0.5);
    }

    /** 바닥에 맞춰지는 블록 도안. age는 나타난 뒤, left는 사라지기까지의 시간이다. 멀어서 세우지 못했으면 거짓 */
    boolean solid(String name, Vec3 place, double radius, double age, double left) {
        return floor.disc(name, world(place), radius / 16, age, left, age * 0.5);
    }

    /** 두 자리를 잇는 블록 길 */
    boolean road(Vec3 from, Vec3 to, double half, double age, double left) {
        return floor.road("lane_dawn", world(from), world(to), half / 16, age, left);
    }

    private Vec3 world(Vec3 place) {
        return base.add(place.scale(1 / 16.0));
    }

    /** 아무 방향으로나 기운 해 문양 */
    void seal(Vec3 place, double radius, double rx, double ry, double rz, int color, double strength) {
        if (strength <= 0.01 || radius < 0.3) return;
        quad(Layer.SEALS, place, turn(new Vec3(radius, 0, 0), rx, ry, rz), turn(new Vec3(0, radius, 0), rx, ry, rz), color, strength);
    }

    /** 하늘로 솟은 둥근 빛기둥 */
    void beam(double x, double z, double radius, double height, int color, double strength, double y, double spin) {
        strength *= mix(0.12, 1, faded(new Vec3(x, y, z), radius + 14, true));
        if (strength <= 0.01 || radius <= 0.05) return;
        strength *= mix(0.62, 0.2, lin(8, 40, radius));
        for (int i = 0; i < SIDES; i++) {
            double a = spin + i * Mth.TWO_PI / SIDES, b = spin + (i + 1) * Mth.TWO_PI / SIDES;
            Vec3 one = new Vec3(x + Math.sin(a) * radius, y, z + Math.cos(a) * radius), two = new Vec3(x + Math.sin(b) * radius, y, z + Math.cos(b) * radius), tall = new Vec3(0, height, 0);
            double u = (double) i / SIDES, v = (i + 1.0) / SIDES;
            vertex(Layer.BEAMS, one.add(tall), u, 0, color, strength);
            vertex(Layer.BEAMS, one, u, 0.98, color, strength);
            vertex(Layer.BEAMS, two, v, 0.98, color, strength);
            vertex(Layer.BEAMS, two.add(tall), v, 0, color, strength);
        }
    }

    void beam(double x, double z, double radius, double height, int color, double strength) {
        beam(x, z, radius, height, color, strength, 0, clock * 0.4);
    }

    /** 두 자리를 잇는 빛줄기. 늘 카메라 쪽으로 넓은 면을 보인다. */
    void ray(Vec3 from, Vec3 to, double width, int color, double strength) {
        if (strength <= 0.01 || width <= 0) return;
        Vec3 middle = base.add(from.add(to).scale(0.5 / 16)).subtract(camera), side = to.subtract(from).cross(middle).normalize().scale(width);
        for (double left = strength; left > 0.004; left -= 1) {
            vertex(Layer.GLOWS, from.subtract(side), 0, 0.5, color, left);
            vertex(Layer.GLOWS, from.add(side), 1, 0.5, color, left);
            vertex(Layer.GLOWS, to.add(side), 1, 0.5, color, left);
            vertex(Layer.GLOWS, to.subtract(side), 0, 0.5, color, left);
        }
    }

    /** 속이 하얀 세 겹 광선 */
    void laser(Vec3 from, Vec3 to, double width, double strength) {
        ray(from, to, width * 2.2, GOLD, 0.5 * strength);
        ray(from, to, width * 1.2, CREAM, 0.8 * strength);
        ray(from, to, width * 0.6, WHITE, 1.4 * strength);
    }

    /** 땅을 가로지르는 빛의 길. angle은 라디안 */
    void lane(double x, double z, double angle, double width, double height, double length, int color, double strength) {
        if (strength <= 0.01 || width <= 0) return;
        Vec3 along = new Vec3(Math.sin(angle), 0, Math.cos(angle)).scale(length / 2), across = new Vec3(Math.cos(angle), 0, -Math.sin(angle)).scale(width / 2);
        Vec3 center = new Vec3(x, 0.6 + 0.02 * (seals++ % 40), z), tall = new Vec3(0, height / 2, 0);
        quad(Layer.FACES, center, across, along, color, strength);
        if (height < 1) return;
        quad(Layer.FACES, center.add(tall).add(across), along, tall, color, strength * 0.7);
        quad(Layer.FACES, center.add(tall).subtract(across), along, tall, color, strength * 0.7);
    }

    /** 흩날리는 깃털 */
    void plume(double x, double y, double z, double size, double rx, double ry, double rz) {
        plume(x, y, z, size, rx, ry, rz, WHITE);
    }

    void plume(double x, double y, double z, double size, double rx, double ry, double rz, int color) {
        size *= apart(new Vec3(x, y, z));
        if (size <= 0.02) return;
        quad(Layer.FEATHERS, new Vec3(x, y, z), turn(new Vec3(2.2 * size, 0, 0), rx, ry, rz), turn(new Vec3(0, 6.5 * size, 0), rx, ry, rz), color, 1);
    }

    /** 사방으로 튀는 조각들. u는 터진 뒤의 시간 */
    void burst(double x, double y, double z, double u, int[] colors, double size, int count, double life, double bit, double seed) {
        if (u <= 0 || u >= life) return;
        double k = u / life, far = size * (1 - Math.pow(1 - k, 2.6));
        for (int i = 0; i < count; i++) {
            double a = hash(i + seed) * 6.283, e = hash(i * 3 + seed) * 1.5 - 0.15;
            bit(x + Math.sin(a) * Math.cos(e) * far, Math.max(0.8, y + Math.sin(e) * far - 20 * k * k * hash(i)), z + Math.cos(a) * Math.cos(e) * far, bit * (1 - k * k), colors[i % colors.length], u * 7 + i);
        }
    }

    /** 바닥에 번지는 조각의 고리 */
    void ring(double x, double z, double u, double radius, int[] colors, int count, double life, double bit) {
        if (u <= 0 || u >= life) return;
        double k = u / life, far = radius * (1 - (1 - k) * (1 - k));
        for (int i = 0; i < count; i++) {
            double a = (double) i / count * 6.283;
            bit(x + Math.sin(a) * far, 1.5 + 5 * hash(i) * Math.sin(k * Math.PI), z + Math.cos(a) * far, bit * (1 - k), colors[i % colors.length], u * 6 + i);
        }
    }

    /** 천천히 내려오는 깃털들 */
    void falling(double x, double z, double u, int count, double radius, double height, double seed, double life) {
        if (u <= 0 || u >= life) return;
        for (int i = 0; i < count; i++) {
            double a = hash(i + seed) * 6.283, far = radius * Math.sqrt(hash(i * 5 + seed)), q = u * (0.8 + 0.5 * hash(i * 3));
            double y = height * (0.5 + 0.5 * hash(i * 7 + seed)) + 14 * Math.min(1, u * 3) - q * 17;
            if (y < 0.8) continue;
            plume(x + Math.sin(a) * far + Math.sin(u * 2 + i) * 5, y, z + Math.cos(a) * far + Math.cos(u * 1.7 + i) * 5, ramp(0, 0.2, u) * (1 - ramp(life - 0.5, life, u)),
                    0.9 + Math.sin(u * 2 + i) * 0.6, i + u, Math.sin(u * 2.4 + i) * 0.9);
        }
    }

    /** 색유리 한 칸 */
    void pane(double x, double z, double size, int color, double alpha) {
        if (floor.pane(world(new Vec3(x, 0, z)), size / 16, shade(color, Math.min(1, alpha)))) return;
        quad(Layer.PANES, new Vec3(x, 0.7, z), new Vec3(size / 2, 0, 0), new Vec3(0, 0, -size / 2), color, Math.min(1, alpha));
    }

    /** 꽃잎 여섯 장의 둥근 색유리 장판 */
    void rose(double x, double z, double radius, double spin, double alpha) {
        if (radius < 0.5 || alpha <= 0.02) return;
        int steps = 48;
        double y = 0.9 + 0.02 * (seals++ % 40), inner = radius * 0.3;
        Vec3 middle = new Vec3(x, y, z);
        for (int i = 0; i < steps; i++) {
            double a = spin + i * Mth.TWO_PI / steps, b = spin + (i + 1) * Mth.TWO_PI / steps;
            int petal = i * 6 / steps, light = i % 4 < 2 ? 0 : 1;
            double from = radius * (0.8 + 0.2 * Math.abs(Math.sin(3 * (a - spin)))), to = radius * (0.8 + 0.2 * Math.abs(Math.sin(3 * (b - spin))));
            Vec3 one = middle.add(Math.sin(a) * inner, 0, Math.cos(a) * inner), two = middle.add(Math.sin(b) * inner, 0, Math.cos(b) * inner);
            Vec3 far = middle.add(Math.sin(a) * from, 0, Math.cos(a) * from), farther = middle.add(Math.sin(b) * to, 0, Math.cos(b) * to);
            flat(middle, one, two, middle, shade(RUBY[(petal + 3) % 6], 0.95), 0.7 * alpha);
            flat(one, far, farther, two, shade(RUBY[petal], light == 0 ? 0.85 : 1), 0.62 * alpha);
            ray(far, farther, Math.max(0.8, radius * 0.012), CREAM, alpha);
            if (i % (steps / 6) == 0) ray(middle, far, Math.max(0.7, radius * 0.01), GOLD, 0.9 * alpha);
        }
    }

    private void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, double alpha) {
        vertex(Layer.SHARDS, a, 0, 0, color, alpha);
        vertex(Layer.SHARDS, b, 0, 1, color, alpha);
        vertex(Layer.SHARDS, c, 1, 1, color, alpha);
        vertex(Layer.SHARDS, d, 1, 0, color, alpha);
    }

    /** 앞쪽으로 휘두른 바람. way는 앞을 보는 각도(라디안), half는 한쪽으로 벌어진 정도 */
    void sweep(Vec3 center, double way, double radius, double half, double width, int color, double strength) {
        Vec3 before = null;
        for (int i = 0; i <= 18; i++) {
            double k = i / 18.0, a = way + mix(-half, half, k);
            Vec3 at = center.add(Math.sin(a) * radius, 0, Math.cos(a) * radius);
            if (before != null) ray(before, at, width * Math.sqrt(Math.sin(Math.PI * k)) + 0.1, color, strength);
            before = at;
        }
    }

    /** 뾰족한 끝이 아래로 향한 유리 조각 */
    void shard(double x, double y, double z, double radius, double height, int color, double alpha) {
        Vec3 tip = new Vec3(x, y, z);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2, b = a + Math.PI / 2;
            Vec3 one = new Vec3(x + Math.sin(a) * radius, y + height, z + Math.cos(a) * radius), two = new Vec3(x + Math.sin(b) * radius, y + height, z + Math.cos(b) * radius);
            int tone = shade(color, 0.78 + 0.07 * i);
            vertex(Layer.SHARDS, one, 0, 0, tone, alpha);
            vertex(Layer.SHARDS, tip, 0, 1, tone, alpha);
            vertex(Layer.SHARDS, tip, 1, 1, tone, alpha);
            vertex(Layer.SHARDS, two, 1, 0, tone, alpha);
            ray(one, tip, 1, WHITE, 0.6 * alpha);
        }
    }

    /** 바닥에 드리운 그늘 한 조각. from에서 to까지 길쭉하고 끝으로 갈수록 가늘어진다. */
    void shadow(Vec3 from, Vec3 to, double wide, double narrow, double alpha) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x), lift = new Vec3(0, 0.02 * (seals++ % 40), 0);
        from = from.add(lift);
        to = to.add(lift);
        vertex(Layer.SHADES, from.subtract(side.scale(wide)), 0, 0, 0x140C18, alpha);
        vertex(Layer.SHADES, from.add(side.scale(wide)), 1, 0, 0x140C18, alpha);
        vertex(Layer.SHADES, to.add(side.scale(narrow)), 1, 1, 0x140C18, alpha);
        vertex(Layer.SHADES, to.subtract(side.scale(narrow)), 0, 1, 0x140C18, alpha);
    }

    /** 끝이 뾰족한 아치 모양의 바닥 예고. 앞으로 뻗은 길이 전체를 두른다. */
    void arch(Vec3 from, Vec3 to, double half, int color, double strength) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1), along = way.normalize(), side = new Vec3(-along.z, 0, along.x);
        double length = way.length(), neck = Math.max(length * 0.6, length - half * 2.4);
        Vec3 low = new Vec3(from.x, 0.7 + 0.02 * (seals++ % 40), from.z), shoulder = low.add(along.scale(neck)), tip = low.add(along.scale(length));
        quad(Layer.FACES, low.add(along.scale(neck / 2)), side.scale(half), along.scale(neck / 2), color, 0.3 * strength);
        vertex(Layer.FACES, shoulder.subtract(side.scale(half)), 0, 0, color, 0.3 * strength);
        vertex(Layer.FACES, shoulder.add(side.scale(half)), 0, 1, color, 0.3 * strength);
        vertex(Layer.FACES, tip, 1, 1, color, 0.3 * strength);
        vertex(Layer.FACES, tip, 1, 0, color, 0.3 * strength);
        for (int i = -1; i <= 1; i += 2) {
            ray(low.add(side.scale(half * i)), shoulder.add(side.scale(half * i)), 1.6, color, strength);
            ray(shoulder.add(side.scale(half * i)), tip, 1.6, color, strength);
        }
    }

    /** 세 가닥이 꼬이고 끝이 창끝처럼 뾰족한 빛줄기 */
    void braid(Vec3 from, Vec3 to, double width, int color, double strength) {
        if (strength <= 0.01) return;
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 1) return;
        way = way.normalize();
        Vec3 side = new Vec3(-way.z, 0, way.x);
        side = side.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 high = side.cross(way);
        int steps = 12;
        for (int strand = 0; strand < 3; strand++) {
            Vec3 before = null;
            for (int i = 0; i <= steps; i++) {
                double k = (double) i / steps, a = k * length * 0.05 + strand * 2.094 - clock * 14, r = width * Math.sin(Math.min(1, (1 - k) * 4) * Math.PI / 2);
                Vec3 at = from.add(way.scale(k * length)).add(side.scale(Math.cos(a) * r)).add(high.scale(Math.sin(a) * r));
                if (before != null) ray(before, at, width * 0.7, color, 0.9 * strength);
                before = at;
            }
        }
        ray(from, to, width * 0.9, WHITE, 1.3 * strength);
        glow(to, width * 9, color, strength);
    }

    // ---- 보석 프리즘 ----

    /** 아래 꼭짓점에서 잰 반지름과 높이 */
    private static final double[][] GEM = {{0, 0}, {5.6, 20}, {10, 42}, {11, 50}, {6.6, 59}, {2.4, 64}};
    private static final int GEM_SIDES = 6;

    /** 금테를 두른 색유리 보석. 뾰족한 끝이 아래다. */
    void gem(Vec3 tip, double size, double spin, double alpha) {
        if (size <= 0.02) return;
        for (int row = 1; row < GEM.length; row++) {
            for (int i = 0; i < GEM_SIDES; i++) {
                Vec3 a = onGem(tip, row - 1, i, size, spin), b = onGem(tip, row - 1, i + 1, size, spin), c = onGem(tip, row, i + 1, size, spin), d = onGem(tip, row, i, size, spin);
                int color = shade(RUBY[(row * 2 + i) % RUBY.length], 0.78 + 0.22 * Math.abs(Math.sin(spin + i * 1.05 + row)));
                vertex(Layer.SHARDS, d, 0, 0, color, 0.85 * alpha);
                vertex(Layer.SHARDS, a, 0, 1, color, 0.85 * alpha);
                vertex(Layer.SHARDS, b, 1, 1, color, 0.85 * alpha);
                vertex(Layer.SHARDS, c, 1, 0, color, 0.85 * alpha);
                ray(a, d, 0.7 * size, GOLD, 0.9 * alpha);
                if (row > 1) ray(a, b, 0.6 * size, CREAM, 0.7 * alpha);
            }
        }
    }

    private static Vec3 onGem(Vec3 tip, int row, int side, double size, double spin) {
        double a = spin + side * Mth.TWO_PI / GEM_SIDES;
        return tip.add(Math.sin(a) * GEM[row][0] * size, GEM[row][1] * size, Math.cos(a) * GEM[row][0] * size);
    }

    /** 카메라를 보는 작은 그림. x는 칠하고 o는 하얗게 둔다. */
    void icon(Vec3 middle, String[] rows, int color, double size, double strength) {
        if (strength <= 0.02) return;
        double half = rows.length / 2.0;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char mark = rows[y].charAt(x);
                if (mark == '.') continue;
                Vec3 at = middle.add(right.scale((x + 0.5 - half) * size)).add(up.scale((half - y - 0.5) * size));
                quad(Layer.SHARDS, at, right.scale(size / 2), up.scale(size / 2), mark == 'o' ? WHITE : color, Math.min(1, strength));
            }
        }
        glow(middle, size * 18, color, 0.5 * strength);
    }

    /** 하늘을 덮는 새벽. 카메라를 둘러싸므로 어디서 보아도 같은 하늘이다. */
    void sky(int low, int middle, int high, double strength) {
        if (strength <= 0.01) return;
        Vec3 center = camera.subtract(base).scale(16);
        int[] rows = {low, middle, high, high};
        double[] tilts = {-0.25, 0.04, 0.5, 1.571};
        double[] alphas = {0.35, 0.85, 0.6, 0.5};
        int columns = 24;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < columns; j++) {
                double a = j * Mth.TWO_PI / columns, b = (j + 1) * Mth.TWO_PI / columns;
                vertex(Layer.SKIES, onBall(center, SKY_FAR, tilts[i], a), 0, 0, rows[i], alphas[i] * strength);
                vertex(Layer.SKIES, onBall(center, SKY_FAR, tilts[i], b), 1, 0, rows[i], alphas[i] * strength);
                vertex(Layer.SKIES, onBall(center, SKY_FAR, tilts[i + 1], b), 1, 1, rows[i + 1], alphas[i + 1] * strength);
                vertex(Layer.SKIES, onBall(center, SKY_FAR, tilts[i + 1], a), 0, 1, rows[i + 1], alphas[i + 1] * strength);
            }
        }
    }

    /** 비치는 둥근 막 */
    void dome(Vec3 center, double radius, int color, double strength) {
        if (strength <= 0.01 || radius <= 0) return;
        int rows = 8, columns = 16;
        for (int i = 0; i < rows; i++) {
            double low = Math.PI * i / rows - Math.PI / 2, high = Math.PI * (i + 1) / rows - Math.PI / 2;
            for (int j = 0; j < columns; j++) {
                double a = clock * 0.3 + j * Mth.TWO_PI / columns, b = clock * 0.3 + (j + 1) * Mth.TWO_PI / columns;
                double face = strength * (0.13 + 0.09 * ((i + j) % 2));
                vertex(Layer.FACES, onBall(center, radius, low, a), 0, 0, color, face);
                vertex(Layer.FACES, onBall(center, radius, low, b), 1, 0, color, face);
                vertex(Layer.FACES, onBall(center, radius, high, b), 1, 1, color, face);
                vertex(Layer.FACES, onBall(center, radius, high, a), 0, 1, color, face);
                if (i > 0) ray(onBall(center, radius, low, a), onBall(center, radius, low, b), radius * 0.012, color, strength * 0.7);
            }
        }
    }

    private static Vec3 onBall(Vec3 center, double radius, double tilt, double angle) {
        return center.add(Math.sin(angle) * Math.cos(tilt) * radius, Math.sin(tilt) * radius, Math.cos(angle) * Math.cos(tilt) * radius);
    }

    // ---- 모델 ----

    /** 지금 자세로 모델을 그린다. yaw와 pitch는 도 단위다. 앞이 -Z다. */
    void model(String name, Vec3 place, double yaw, double pitch, double size) {
        model(name, name, place, yaw, pitch, size);
    }

    /** skin은 입힐 그림의 이름 */
    void model(String name, String skin, Vec3 place, double yaw, double pitch, double size) {
        if (size <= 0.02) return;
        MultiBufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(base.x + place.x / 16 - camera.x, base.y + place.y / 16 - camera.y, base.z + place.z / 16 - camera.z);
        pose.mulPose(Vector3f.YP.rotationDegrees((float) yaw));
        pose.mulPose(Vector3f.XP.rotationDegrees((float) pitch));
        pose.scale((float) size, (float) size, (float) size);
        Models.render(name, skin, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** 떠서 도는 아이템 */
    void item(ItemStack stack, Vec3 place, double yaw, double size) {
        if (stack.isEmpty() || size <= 0.02) return;
        MultiBufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(base.x + place.x / 16 - camera.x, base.y + place.y / 16 - camera.y, base.z + place.z / 16 - camera.z);
        pose.mulPose(Vector3f.YP.rotationDegrees((float) yaw));
        pose.scale((float) size, (float) size, (float) size);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemTransforms.TransformType.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, 0);
        pose.popPose();
    }

    /** 움직이기 전의 자세로 되돌린 모델 */
    static BoneModel still(String name) {
        BoneModel bones = Models.get(name);
        bones.reset();
        return bones;
    }

    /** 앞(-Z)이 way 쪽을 보게 그린다. */
    void pointed(String name, Vec3 place, Vec3 way, double size) {
        model(name, place, Math.toDegrees(Math.atan2(-way.x, -way.z)), Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), size);
    }
}
