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
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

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

    private static final int SIDES = 12;

    /** 그림 하나와 겹치는 방식. 적힌 차례로 그린다. */
    private enum Layer {
        BITS("white", false, true), FEATHERS("feather", false, true), PANES("pane", false, false), SHARDS("white", false, false),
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
    private Vec3 base = Vec3.ZERO;
    private int seals;

    Brush(PoseStack pose, Camera camera, double clock) {
        this.pose = pose;
        this.matrix = pose.last().pose();
        this.camera = camera.getPosition();
        this.right = toVec3(camera.getLeftVector()).scale(-1);
        this.up = toVec3(camera.getUpVector());
        this.clock = clock;
        for (Layer layer : Layer.values()) layer.buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static Vec3 toVec3(Vector3f vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }

    void at(Vec3 base) {
        this.base = base;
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
        size *= apart(new Vec3(x, y, z));
        if (size <= 0.02) return;
        quad(Layer.FEATHERS, new Vec3(x, y, z), turn(new Vec3(2.2 * size, 0, 0), rx, ry, rz), turn(new Vec3(0, 6.5 * size, 0), rx, ry, rz), WHITE, 1);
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
        quad(Layer.PANES, new Vec3(x, 0.7, z), new Vec3(size / 2, 0, 0), new Vec3(0, 0, -size / 2), color, Math.min(1, alpha));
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
        if (size <= 0.02) return;
        MultiBufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(base.x + place.x / 16 - camera.x, base.y + place.y / 16 - camera.y, base.z + place.z / 16 - camera.z);
        pose.mulPose(Vector3f.YP.rotationDegrees((float) yaw));
        pose.mulPose(Vector3f.XP.rotationDegrees((float) pitch));
        pose.scale((float) size, (float) size, (float) size);
        Models.render(name, pose, buffers, LightTexture.FULL_BRIGHT);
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
