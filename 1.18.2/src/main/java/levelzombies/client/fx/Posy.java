package levelzombies.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import levelzombies.client.Quality;
import levelzombies.client.Sight;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import levelzombies.client.mob.Models;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.asin;
import static java.lang.Math.atan2;
import static java.lang.Math.cos;
import static java.lang.Math.exp;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

/** 색을 입힌 꽃잎, 꽃송이, 네모 조각을 매 순간 수백 개씩 놓는 이펙트. 아기 클로리스의 기술은 모두 이것으로 그린다. */
abstract class Posy extends Garden {
    static final int WHITE = 0xFFFFFF;
    static final int[] ORANGES = {0xFFC860, 0xFF8C30, 0xE85018}, PINKS = {0xFFACCA, 0xF884B0, 0xFFE8F0, 0xDC5490}, GOLDS = {0xFFD848, 0xFFF0A0, 0xFFB820, 0xFFFBE0};
    static final int[] HUES = {0xFC6878, 0xFF9C48, 0xFFD848, 0x70D078, 0x74B8FC, 0xB88CF4}, SPROUTS = {0x8CCC5C, 0xFFACCA, 0xFFE8F0, 0x64AC44};
    /** 무지개 아이의 세 빛깔: 공격, 회복, 보호 */
    static final int[][] THREE = {{0xFC6878, 0xFF9C48, 0xFFC0C4}, {0xFFD848, 0xFFF0A0, 0xFFB820}, {0x70D078, 0xB0F0A8, 0x48B058}};

    private static final ResourceLocation PETALS = MobModels.texture("child_petal");
    /** 이보다 눈에 가까운 조각은 화면을 가리므로 놓지 않는다 (블록) */
    private static final double TOO_NEAR = 0.7;
    /** 상자의 면마다 밝기. 오른쪽, 왼쪽, 위, 아래, 뒤, 앞 */
    private static final double[] SHADES = {0.8, 0.8, 1, 0.52, 0.9, 0.68};

    /** 자리 셋, 회전 셋, 크기 셋을 차례로 담는다. */
    private static final class Heap {
        private static final int STRIDE = 9;
        private double[] values = new double[STRIDE * 128];
        private int[] colors = new int[128];
        private int count;

        private void add(Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
            if (count == colors.length) {
                values = Arrays.copyOf(values, values.length * 2);
                colors = Arrays.copyOf(colors, count * 2);
            }
            int o = count * STRIDE;
            values[o] = at.x;
            values[o + 1] = at.y;
            values[o + 2] = at.z;
            values[o + 3] = tilt;
            values[o + 4] = turn;
            values[o + 5] = lean;
            values[o + 6] = wide;
            values[o + 7] = high;
            values[o + 8] = deep;
            colors[count++] = color;
        }
    }

    private record Actor(String model, String skin, Consumer<BoneModel> pose, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, double gone) {
    }

    private final Heap slabs = new Heap();
    private final Heap petals = new Heap();
    private final Heap blossoms = new Heap();
    private final List<Actor> actors = new ArrayList<>();
    /** 장면이 놓인 자리의 땅 높이. 떠 있는 아이의 장면은 땅이 아래에 있다. */
    double floor;

    Posy(double from, double to) {
        super(from, to, (garden, time) -> {
            Posy posy = (Posy) garden;
            posy.floor = Math.max(-40, posy.painter.floorHeight(Vec3.ZERO));
            posy.paint(time);
        });
    }

    abstract void paint(double time);

    // ---- 계산 ----

    static double lin(double from, double to, double now) {
        return line(from, to, now);
    }

    static Vec3 at(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    static Vec3 up(Vec3 place, double high) {
        return place.add(0, high, 0);
    }

    static int few(int count) {
        return Quality.few(count);
    }

    /** 그쪽을 보는 각도의 앞 방향 */
    static Vec3 front(double yaw) {
        return new Vec3(-sin(yaw), 0, -cos(yaw));
    }

    static int[] join(int[] colors, int... more) {
        int[] all = Arrays.copyOf(colors, colors.length + more.length);
        System.arraycopy(more, 0, all, colors.length, more.length);
        return all;
    }

    /** 보는 사람을 마주 보는 각도 */
    double toEye(Vec3 place) {
        return facing(eye().subtract(place));
    }

    // ---- 조각 놓기 ----

    /** 네모 조각. 크기는 1/16블록이다. */
    void slab(Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        if (min(wide, min(high, deep)) > 0.04) slabs.add(at, tilt, turn, lean, wide, high, deep, color);
    }

    void chip(Vec3 at, double tilt, double turn, double lean, double size, int color) {
        slab(at, tilt, turn, lean, size, size, size, color);
    }

    /** 꽃잎 한 장 */
    void leaf(Vec3 at, double tilt, double turn, double lean, double size, int color) {
        if (size <= 0.03) return;
        double near = size * 0.52 * (0.2 + 0.8 * ramp(10, 50, at.distanceTo(eye())));
        petals.add(at, tilt, turn, lean, near, near, near, color);
    }

    /** 돌면서 흔들리는 꽃송이 */
    void bud(Vec3 at, double size, int color, double spin) {
        bloom(at, 0.5 + 0.5 * sin(spin), spin, 0.3 * cos(spin * 1.3), size, color);
    }

    void bloom(Vec3 at, double tilt, double turn, double lean, double size, int color) {
        if (size <= 0.03) return;
        double near = size * (0.3 + 0.7 * ramp(10, 60, at.distanceTo(eye())));
        blossoms.add(at, tilt, turn, lean, near, near, near, color);
    }

    /** 뼈를 마음대로 움직인 모델. gone만큼 흩어져 사라진다. */
    void actor(String model, String skin, Consumer<BoneModel> pose, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, double gone) {
        if (min(wide, min(high, deep)) < 0.012 || gone >= 1) return;
        actors.add(new Actor(model, skin, pose, at, tilt, turn, lean, wide, high, deep, gone));
    }

    void actor(String model, Consumer<BoneModel> pose, Vec3 at, double tilt, double turn, double size) {
        actor(model, model, pose, at, tilt, turn, 0, size, size, size, 0);
    }

    /** 자세가 정해진 작은 모델 */
    void thing(String model, String clip, double seconds, boolean loop, Vec3 at, double tilt, double turn, double lean, double size) {
        place(model, model, clip, seconds, loop, 24, at, tilt, turn, lean, size, size, size);
    }

    // ---- 그리기 ----

    @Override
    void drawPlaced(Painter painter) {
        super.drawPlaced(painter);
        drawActors(painter);
        drawSlabs(painter);
        drawFlowers(painter);
        RenderSystem.depthMask(false);
    }

    private void drawActors(Painter painter) {
        if (actors.isEmpty()) return;
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Actor actor : actors) {
            BoneModel bones = Models.get(actor.model);
            if (!painter.sees(actor.at, 2 * bones.reach() * max(actor.wide, max(actor.high, actor.deep)))) continue;
            bones.reset();
            actor.pose.accept(bones);
            PoseStack pose = painter.poseAt(actor.at);
            pose.mulPose(Vector3f.YP.rotation((float) actor.turn));
            pose.mulPose(Vector3f.XP.rotation((float) actor.tilt));
            pose.mulPose(Vector3f.ZP.rotation((float) actor.lean));
            pose.scale((float) actor.wide, (float) actor.high, (float) actor.deep);
            if (actor.gone > 0) Models.renderFading(actor.model, (float) actor.gone, pose, buffers, painter.lightAt(actor.at));
            else Models.render(actor.model, actor.skin, pose, buffers, painter.lightAt(actor.at));
            buffers.endBatch();
        }
        actors.clear();
        Painter.setUp();
    }

    /** 장면의 자리를 카메라에서 잰 세계의 자리로 바꾸는 축 셋과 조각마다의 축 */
    private final class Frame {
        private final Vec3 origin, right, high, back;
        private final double light;
        private final double[] axes = new double[9];
        private double x, y, z;

        private Frame(Painter painter, Heap heap) {
            origin = painter.world(Vec3.ZERO).subtract(painter.camera());
            right = painter.turned(new Vec3(1, 0, 0));
            high = painter.turned(new Vec3(0, 1, 0));
            back = painter.turned(new Vec3(0, 0, 1));
            // 꽃은 밤에도 알아볼 만큼은 밝다.
            light = max(0.5, painter.brightness(at(heap.values[0], heap.values[1], heap.values[2])));
        }

        /** 그릴 수 없는 자리면 거짓이다. */
        private boolean take(double[] v, int o, double reach) {
            x = origin.x + right.x * v[o] + back.x * v[o + 2];
            y = origin.y + high.y * v[o + 1];
            z = origin.z + right.z * v[o] + back.z * v[o + 2];
            double size = max(v[o + 6], max(v[o + 7], v[o + 8])) * reach * high.y;
            if (x * x + y * y + z * z < TOO_NEAR * TOO_NEAR && size < 0.8 || !Sight.sees(x, y, z, size)) return false;
            double cx = cos(v[o + 3]), sx = sin(v[o + 3]), cy = cos(v[o + 4]), sy = sin(v[o + 4]), cz = cos(v[o + 5]), sz = sin(v[o + 5]);
            axis(0, v[o + 6], cy * cz + sy * sx * sz, cx * sz, -sy * cz + cy * sx * sz);
            axis(3, v[o + 7], -cy * sz + sy * sx * cz, cx * cz, sy * sz + cy * sx * cz);
            axis(6, v[o + 8], sy * cx, -sx, cy * cx);
            return true;
        }

        private void axis(int i, double size, double ax, double ay, double az) {
            axes[i] = (right.x * ax + back.x * az) * size;
            axes[i + 1] = high.y * ay * size;
            axes[i + 2] = (right.z * ax + back.z * az) * size;
        }

        private float worldX(double a, double b, double c) {
            return (float) (x + axes[0] * a + axes[3] * b + axes[6] * c);
        }

        private float worldY(double a, double b, double c) {
            return (float) (y + axes[1] * a + axes[4] * b + axes[7] * c);
        }

        private float worldZ(double a, double b, double c) {
            return (float) (z + axes[2] * a + axes[5] * b + axes[8] * c);
        }
    }

    private void drawSlabs(Painter painter) {
        if (slabs.count == 0) return;
        painter.beginCubes();
        BufferBuilder buffer = painter.buffer();
        Matrix4f matrix = painter.matrix();
        Frame frame = new Frame(painter, slabs);
        double[] m = frame.axes;
        for (int i = 0; i < slabs.count; i++) {
            if (!frame.take(slabs.values, i * Heap.STRIDE, 0.9)) continue;
            int color = slabs.colors[i];
            for (int face = 0; face < 6; face++) {
                int n = face / 2, u = (n + 1) % 3, v = (n + 2) % 3;
                double sign = face % 2 == 0 ? 0.5 : -0.5, nx = m[n * 3] * sign, ny = m[n * 3 + 1] * sign, nz = m[n * 3 + 2] * sign;
                // 뒤를 보는 면은 그리지 않는다.
                if ((frame.x + nx) * nx + (frame.y + ny) * ny + (frame.z + nz) * nz > 0) continue;
                double shade = SHADES[face] * frame.light;
                int red = (int) ((color >> 16 & 255) * shade), green = (int) ((color >> 8 & 255) * shade), blue = (int) ((color & 255) * shade);
                for (int corner = 0; corner < 4; corner++) {
                    double a = corner == 0 || corner == 3 ? -0.5 : 0.5, b = corner < 2 ? -0.5 : 0.5;
                    buffer.vertex(matrix, (float) (frame.x + nx + m[u * 3] * a + m[v * 3] * b), (float) (frame.y + ny + m[u * 3 + 1] * a + m[v * 3 + 1] * b),
                            (float) (frame.z + nz + m[u * 3 + 2] * a + m[v * 3 + 2] * b)).color(red, green, blue, 255).endVertex();
                }
            }
        }
        slabs.count = 0;
        painter.endCubes();
    }

    /** 그림이 있는 네모 한 장. corners는 왼쪽 위부터 시계 방향으로 x, y, z */
    private record Sheet(double[] corners, double nx, double ny, double nz, float u0, float v0, float u1, float v1, boolean glows) {
        /** pivot을 지나는 가로축으로 기울이고 세로축으로 돌린 판 */
        private static Sheet of(double x, double y, double wide, double high, double z, double pivotY, double pivotZ, double[] tilts, double turn, int u, int v) {
            double[] corners = new double[12];
            double[][] square = {{x, y + high}, {x + wide, y + high}, {x + wide, y}, {x, y}};
            for (int i = 0; i < 4; i++) {
                double px = square[i][0], py = square[i][1], pz = z;
                // 달린 뼈부터 차례로 기울인다.
                for (int j = tilts.length - 1; j >= 0; j--) {
                    double base = j == 0 ? pivotY : 0, k = Math.toRadians(tilts[j]), cy = py - base, cz = pz - pivotZ;
                    py = base + cy * cos(k) - cz * sin(k);
                    pz = pivotZ + cy * sin(k) + cz * cos(k);
                }
                double k = Math.toRadians(turn);
                corners[i * 3] = px * cos(k) + pz * sin(k);
                corners[i * 3 + 1] = py;
                corners[i * 3 + 2] = -px * sin(k) + pz * cos(k);
            }
            return of(corners, u, v, (int) wide, (int) high, false);
        }

        private static Sheet of(double[] c, int u, int v, int wide, int high, boolean glows) {
            Vec3 a = new Vec3(c[3] - c[0], c[4] - c[1], c[5] - c[2]), b = new Vec3(c[9] - c[0], c[10] - c[1], c[11] - c[2]), out = a.cross(b).normalize();
            return new Sheet(c, out.x, out.y, out.z, u / 32F, v / 16F, (u + wide) / 32F, (v + high) / 16F, glows);
        }
    }

    private static final List<Sheet> PETAL = List.of(Sheet.of(-3.5, -4, 7, 4, 0, -4, 0, new double[]{12}, 0, 0, 0), Sheet.of(-3.5, 0, 7, 4, 0, -4, 0, new double[]{12, -34}, 0, 14, 0));
    private static final List<Sheet> BLOSSOM = blossom();

    private static List<Sheet> blossom() {
        List<Sheet> sheets = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            sheets.add(Sheet.of(-2, 0, 4, 4, -0.4, 0, -0.4, new double[]{-62}, 72 * i, 0, 8));
            sheets.add(Sheet.of(-1.5, 0.3, 3, 3, -0.4, 0.3, -0.4, new double[]{-34}, 72 * i + 36, 16, 8));
        }
        double[][] sides = {{-1, 1, 1, 1, 1, 1, 1, 1, -1, -1, 1, -1}, {-1, 1, -1, 1, 1, -1, 1, -1, -1, -1, -1, -1}, {1, 1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1},
                {1, 1, -1, 1, 1, 1, 1, -1, 1, 1, -1, -1}, {-1, 1, 1, -1, 1, -1, -1, -1, -1, -1, -1, 1}};
        for (double[] side : sides) sheets.add(Sheet.of(side, 10, 10, 2, 2, true));
        return List.copyOf(sheets);
    }

    private void drawFlowers(Painter painter) {
        if (petals.count + blossoms.count == 0) return;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PETALS);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        painter.buffer().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        put(painter, petals, PETAL, 5.5);
        put(painter, blossoms, BLOSSOM, 4.5);
        painter.end();
    }

    private void put(Painter painter, Heap heap, List<Sheet> sheets, double reach) {
        if (heap.count == 0) return;
        BufferBuilder buffer = painter.buffer();
        Matrix4f matrix = painter.matrix();
        Frame frame = new Frame(painter, heap);
        double[] m = frame.axes;
        for (int i = 0; i < heap.count; i++) {
            if (!frame.take(heap.values, i * Heap.STRIDE, reach)) continue;
            int color = heap.colors[i];
            double size = heap.values[i * Heap.STRIDE + 7] * frame.high.y;
            for (Sheet sheet : sheets) {
                double high = (m[1] * sheet.nx + m[4] * sheet.ny + m[7] * sheet.nz) / size, shade = sheet.glows ? 1 : frame.light * (0.78 + 0.22 * abs(high));
                int red = (int) ((color >> 16 & 255) * shade), green = (int) ((color >> 8 & 255) * shade), blue = (int) ((color & 255) * shade);
                if (sheet.glows) {
                    red = 255;
                    green = 236;
                    blue = 150;
                }
                double[] c = sheet.corners;
                for (int j = 0; j < 4; j++) {
                    int o = j * 3;
                    buffer.vertex(matrix, frame.worldX(c[o], c[o + 1], c[o + 2]), frame.worldY(c[o], c[o + 1], c[o + 2]), frame.worldZ(c[o], c[o + 1], c[o + 2]))
                            .uv(j == 0 || j == 3 ? sheet.u0 : sheet.u1, j < 2 ? sheet.v0 : sheet.v1).color(red, green, blue, 255).endVertex();
                }
            }
        }
        heap.count = 0;
    }

    // ---- 흩날리는 것 ----

    /** 꽃잎이 터져 날아갔다가 땅에 내려앉는다. */
    void boom(Vec3 c, double age, int count, double power, int[] colors, double seed, double size, double life, double up) {
        if (age < 0 || age > life) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double q = CIRCLE * dice(i, seed), s = power * (0.3 + 0.9 * dice(i, seed + 1)) * (1 - exp(-age * 3.4)), v = power * up * (0.2 + 0.7 * dice(i, seed + 2));
            double y = c.y + v * (1 - exp(-age * 4)) - (10 + 16 * dice(i, seed + 3)) * age * age;
            boolean landed = y < floor + 1;
            leaf(at(c.x + sin(q) * s, max(floor + 1, y), c.z + cos(q) * s), landed ? 1.45 : age * 5 + i, landed ? i : i + age * 3, landed ? 0 : age * 4,
                    size * (0.6 + 0.7 * dice(i, seed + 5)) * (1 - ramp(life - 0.6, life, age)), colors[i % colors.length]);
        }
    }

    void boom(Vec3 c, double age, int count, double power, int[] colors, double seed, double size, double life) {
        boom(c, age, count, power, colors, seed, size, life, 1);
    }

    void boom(Vec3 c, double age, int count, double power, int[] colors, double seed) {
        boom(c, age, count, power, colors, seed, 0.62, 1.5, 1);
    }

    /** 둘레에서 떠오르는 네모난 불씨 */
    void cinders(Vec3 at, double t, double high, int count) {
        for (int i = 0, n = few(count); i < n; i++) {
            double u = wrap(t * (0.4 + 0.3 * dice(i, 61)) + dice(i, 62), 1), q = i * 2.4 + t * 0.8, r = 5 + 7 * dice(i, 63);
            chip(at.add(sin(q) * r, 2 + high * 1.15 * u, cos(q) * r), t * 2 + i, i, 0, (0.9 + 0.5 * dice(i, 64)) * (1 - u), EMBERS[i % 4]);
        }
    }

    private static final int[] EMBERS = {0xFFC860, 0xFF8C30, 0xE85018, 0x4A3430}, DUST = {0xD8CCB8, 0xB8AC98};

    /** 둘레에서 떠오르는 빛 조각 */
    void motes(Vec3 at, double t, double k, int count, double radius, double high, int... colors) {
        if (k < 0.02) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double u = wrap(t * (0.5 + 0.3 * dice(i, 51)) + dice(i, 52), 1), q = i * 2.4 + t * 0.7, w = radius * sqrt(dice(i, 53) + 0.06);
            chip(at.add(sin(q) * w, 1 + high * u, cos(q) * w), t + i, i, t, 1.5 * k * sin(u * PI), colors[i % colors.length]);
        }
    }

    void dust(Vec3 at, double age, int count) {
        if (age < 0 || age > 0.8) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double q = i * 2.4, r = 6 + 16 * (1 - pow(1 - age / 0.8, 2)) * dice(i, 41);
            chip(at.add(sin(q) * r, 2 + 9 * age, cos(q) * r), i, i + age * 3, 0, 2.4 * (1 - age / 0.8), DUST[i % 2]);
        }
    }

    /** 맞은 자리에서 잠깐 번쩍이는 빛 */
    void pop(Vec3 at, double age, double size, int color) {
        if (age < 0 || age >= 0.35) return;
        light(GLOW, 0, at, size).tint(color).alpha(0.6 * (1 - age / 0.35));
        light("bloom_star", min(3, age * 12), at, size * 0.5).alpha(1 - age / 0.35);
    }

    /** 몸에 붙은 불. on이 아니면 그리지 않는다. */
    void burn(boolean on, Vec3 at, double age, double t) {
        if (!on || age < 0 || age > 2) return;
        double k = bump(0, 0.15, 1.4, 2, age);
        for (int i = 0; i < 4; i++) plain("bloom_flame", (t * 12 + i * 3) % 8, at.add(7 * sin(i * 1.7), 8 + 6 * (i % 2), 5 * cos(i * 2.1)), 9 * k).alpha(0.92);
    }

    /** 꽃송이와 꽃잎이 함께 터진다. */
    void burst(Vec3 c, double age, int count, double power, int[] colors, double seed) {
        if (age < 0 || age > 1.3) return;
        double e = 1 - exp(-age * 5);
        for (int i = 0, n = few(count); i < n; i++) {
            double q = i * 2.4 + seed, v = 0.3 + 0.9 * dice(i, seed + 3), s = power * e * (0.35 + 0.65 * dice(i, seed + 1));
            bud(at(c.x + sin(q) * s, max(floor + 1.4, c.y + power * 0.7 * v * e - 26 * age * age), c.z + cos(q) * s),
                    (0.34 + 0.3 * dice(i, seed + 2)) * ramp(0, 0.08, age) * (1 - ramp(0.8, 1.3, age)), colors[i % colors.length], age * 6 + i);
        }
        boom(c, age, count * 2, power * 1.1, colors, seed + 9, 0.55, 1.3);
        pop(c, age, power * 1.7, colors[0]);
    }

    /** 꽃잎이 소용돌이치며 한 점으로 모인다. */
    void gather(Vec3 c, double a, double k, int count, double radius, int... colors) {
        if (k <= 0.02) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double v = wrap(dice(i, 6) + a * 1.5, 1), q = i * 2.4 + a * 4 + v * 3, r = radius * pow(1 - v, 1.4) + 1;
            leaf(c.add(sin(q) * r, (dice(i, 8) - 0.6) * radius * (1 - v), cos(q) * r), a * 8 + i, i, a * 5, 0.62 * k * sin(v * PI), colors[i % colors.length]);
        }
    }

    /** 두 줄기 꽃잎이 몸을 감고 올라간다. k는 올라간 정도, out은 사라지는 정도 */
    void helix(Vec3 at, double a, double k, double out, double radius, double high, int... colors) {
        if (k <= 0 || out >= 1) return;
        int n = 30;
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < n; i++) {
                double v = i / (double) n;
                if (v > k || dice(i, s) < out) continue;
                double q = v * CIRCLE * 1.6 + s * PI + a * 2.6, w = radius * (1 - 0.25 * v);
                int color = colors[(i + s) % colors.length];
                leaf(at.add(sin(q) * w, 1 + high * v + 1.5 * sin(a * 3 + i), cos(q) * w), 0.5, q, a * 2 + i, 0.72 * (1 - 0.4 * v), color);
                if (i % 7 == 3) bud(at.add(sin(q) * w * 1.12, 1 + high * v, cos(q) * w * 1.12), 0.42, color, a * 3 + i);
            }
        }
    }

    /** 꽃송이가 앞서고 두 줄기 꽃잎이 꼬이며 따라간다. u는 0에서 1까지 */
    void comet(Vec3 from, Vec3 to, double u, int[] colors, double high, double side, double size, int count) {
        if (u <= 0 || u > 1.5) return;
        Vec3 gap = to.subtract(from), across = new Vec3(gap.z, 0, -gap.x).normalize();
        java.util.function.DoubleFunction<Vec3> way = v -> mix(from, to, v).add(across.scale(side * sin(v * PI))).add(0, high * sin(v * PI), 0);
        if (u < 1) {
            bud(way.apply(u), size, colors[0], u * 14);
            bud(up(way.apply(max(0, u - 0.05)), 1), size * 0.7, colors[1 % colors.length], -u * 12);
        }
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < count / 2; i++) {
                double v = u - 0.02 - i * 0.032;
                if (v <= 0 || v >= 1) continue;
                double w = 1 + 5.2 * i / count, f = i * 0.85 + s * PI + u * 6;
                leaf(way.apply(v).add(across.scale(w * sin(f))).add(0, w * cos(f), 0), u * 9 + i, i, u * 6, 0.85 * size * (1 - 1.5 * i / count), colors[(i + s) % colors.length]);
            }
        }
    }

    void comet(Vec3 from, Vec3 to, double u, int[] colors, double high, double side, double size) {
        comet(from, to, u, colors, high, side, size, 26);
    }

    void comet(Vec3 from, Vec3 to, double u, int[] colors, double high, double side) {
        comet(from, to, u, colors, high, side, 0.9, 26);
    }

    /** 손에서 목표까지 날아가는 꽃잎 한 무더기 */
    void toss(Vec3 from, Vec3 to, double u, int[] colors, int count, double high, double size) {
        for (int i = 0; i < count; i++) {
            double v = u - i * 0.025;
            if (v <= 0 || v >= 1) continue;
            leaf(mix(from, to, v).add(1.8 * sin(i * 2.4 + u * 9), high * sin(v * PI) + 1.8 * cos(i * 2.4 + u * 9), 1.8 * sin(i * 1.7)), u * 9 + i, i, u * 5, size * (1 - 0.5 * i / count), colors[i % colors.length]);
        }
    }

    /** 두 빛깔 네모가 엇갈려 도는 방울 */
    void orb(Vec3 at, double size, int one, int two, double t) {
        chip(at, t * 3, t * 4, 0, size, one);
        chip(at, t * -2, 1 + t * 3, 0.6, size * 0.92, two);
    }

    /** 둥글게 휘몰아치는 꽃잎 떼 */
    void swarm(Vec3 c, double a, double k, int count, double radius, double high, int[] colors, double size, double fast) {
        if (k <= 0.02) return;
        for (int i = 0, n = few(count); i < n; i++) {
            double h = wrap(dice(i, 6) + a * 0.16 * fast, 1), q = i * 2.4 + a * fast * (2.4 + 1.2 * dice(i, 7)), r = radius * (0.25 + 0.75 * sqrt(dice(i, 8))) * (0.65 + 0.5 * h);
            double w = k * pow(max(0, sin(min(1, h * 1.15) * PI)), 0.4);
            Vec3 p = c.add(sin(q) * r, 1 + high * h, cos(q) * r);
            if (i % 5 > 0) leaf(p, a * 6 + i, q, a * 4, size * 1.15 * w, colors[i % colors.length]);
            else bud(p, size * 0.8 * w, colors[i % colors.length], a * 4 + i);
        }
    }

    // ---- 휘두른 자리 ----

    /** 휘두른 자리에 남는 꽃잎 호 */
    void slash(Vec3 c, double yaw, double age, double radius, int[] colors, double from, double to, double tilt) {
        if (age < 0 || age > 0.5) return;
        int n = 22;
        double g = lin(0, 0.13, age);
        for (int i = 0; i < n; i++) {
            double u = i / (double) (n - 1);
            if (u > g) break;
            double w = 1 - ramp(0.12 + u * 0.1, 0.4 + u * 0.1, age), q = mixed(from, to, u);
            if (w <= 0) continue;
            double d = radius * (1 + 0.1 * sin(i * 3)), x = sin(q) * d, z = cos(q) * d, y = x * sin(tilt);
            slab(c.add(-sin(yaw) * z - cos(yaw) * x * cos(tilt), y, -cos(yaw) * z + sin(yaw) * x * cos(tilt)), 0, yaw - q, tilt, radius * 0.15, 1.3 * w, (2 + 4.4 * sin(u * PI)) * w, colors[i % colors.length]);
            if (i % 3 == 0) leaf(c.add(-sin(yaw) * z * 1.12 - cos(yaw) * x, y + 2 - 14 * age * age, -cos(yaw) * z * 1.12 + sin(yaw) * x), i + age * 8, i, age * 6, 0.55 * w, colors[i / 3 % colors.length]);
        }
    }

    void slash(Vec3 c, double yaw, double age, double radius, int[] colors, double tilt) {
        slash(c, yaw, age, radius, colors, -1.3, 1.3, tilt);
    }

    /** 그 동작을 하는 모델의 한 점이 놓이는 자리. high는 뼈의 축에서 위로 잰 거리 */
    Vec3 tip(String model, String clip, double seconds, Vec3 at, double yaw, double size, String bone, double high) {
        BoneModel bones = Models.get(model);
        bones.reset();
        bones.play(clip, (float) max(0, seconds), false, 1);
        return tip(bones, bone, high, at, yaw, size);
    }

    private static Vec3 tip(BoneModel bones, String bone, double high, Vec3 at, double yaw, double size) {
        BoneModel.Bone part = bones.bone(bone);
        return bones.place(bone, new Vec3(part.pivot(0), part.pivot(1) + high, part.pivot(2))).scale(size).yRot((float) yaw).add(at);
    }

    /** 그 동작을 하는 모델에서, 가만히 있을 때 rest에 있던 점이 놓이는 자리 */
    Vec3 held(String model, String clip, double seconds, Vec3 at, double yaw, double size, String bone, Vec3 rest) {
        BoneModel bones = Models.get(model);
        bones.reset();
        bones.play(clip, (float) max(0, seconds), false, 1);
        return bones.place(bone, rest).scale(size).yRot((float) yaw).add(at);
    }

    /** 조금 전까지 막대의 두 끝이 지나온 자리. 새것부터 */
    private List<Vec3[]> passed(String model, String clip, double seconds, int count, Vec3 at, double yaw, double size, String bone, double low, double high) {
        List<Vec3[]> passed = new ArrayList<>();
        BoneModel bones = Models.get(model);
        for (int i = 0; i <= count && seconds - i * 0.0125 > 0; i++) {
            bones.reset();
            bones.play(clip, (float) (seconds - i * 0.0125), false, 1);
            passed.add(new Vec3[]{tip(bones, bone, low, at, yaw, size), tip(bones, bone, high, at, yaw, size)});
        }
        return passed;
    }

    /** 칼끝이 지나간 자리를 네모 조각으로 남긴다. */
    void trail(String model, String clip, double seconds, Vec3 at, double yaw, double size, double power, String bone, int[] colors) {
        if (power < 0.03) return;
        int count = 15;
        List<Vec3[]> passed = passed(model, clip, seconds, count, at, yaw, size, bone, 6, 29);
        for (int i = 0; i + 1 < passed.size(); i++) {
            Vec3 a = passed.get(i)[1], b = passed.get(i + 1)[1], gap = a.subtract(b);
            double length = gap.length(), old = i / (double) count;
            if (length < 1.1) continue;
            double yawed = atan2(gap.x, gap.z), pitch = -asin(gap.y / length);
            int n = (int) min(9, Math.ceil(length / 1.9));
            for (int j = 0; j < n; j++) {
                double u = (j + 0.5) / n;
                for (int r = 0; r < 5; r++) {
                    if (dice(i * 7 + j, r) > 1.25 - old * 0.9 - r * 0.13) continue;
                    double k = power * (1 - old) * (1 - r * 0.12);
                    int color = r == 0 && old < 0.45 ? 0xFFDCE2 : r == 0 || r == 1 && old < 0.3 ? colors[3] : colors[(int) min(2, r * 0.6 + old * 1.6)];
                    slab(mix(mix(passed.get(i)[0], passed.get(i + 1)[0], u), mix(a, b, u), 1 - r * 0.13), pitch, yawed, 0, 1.7 * k + 0.2, 1.7 * k + 0.2, length / n * 1.15, color);
                }
            }
            if (i % 3 == 1) leaf(up(a, -10 * old * old), i + old * 6, i * 2, old * 5, 0.55 * power * (1 - old * 0.5), colors[i % 4]);
        }
    }

    /** 지팡이나 요술봉이 지나간 자리를 결마다 다른 색 띠로 남긴다. */
    void streak(String model, String clip, double seconds, Vec3 at, double yaw, double size, double power, double low, double high, int... colors) {
        if (power < 0.03) return;
        int count = 20, m = colors.length;
        List<Vec3[]> passed = passed(model, clip, seconds, count, at, yaw, size, "sf", low, high);
        for (int i = 0; i + 1 < passed.size(); i++) {
            Vec3[] now = passed.get(i), before = passed.get(i + 1);
            double old = i / (double) count, k = power * pow(1 - old, 0.8), w = now[0].distanceTo(now[1]) / m;
            for (int r = 0; r < m; r++) {
                double v = (r + 0.5) / m;
                Vec3 p = mix(now[0], now[1], v), q = mix(before[0], before[1], v), gap = p.subtract(q);
                double length = gap.length();
                if (length < 0.5 || dice(i * 5 + Math.floor(seconds * 80), r) > 1.35 - old) continue;
                slab(mix(p, q, 0.5), -asin(gap.y / length), atan2(gap.x, gap.z), 0, w * 0.95 * k + 0.15, w * 0.95 * k + 0.15, length * 1.12, colors[r]);
            }
            if (i % 4 == 2) leaf(up(now[1], -8 * old * old), i + old * 6, i * 2, old * 5, 0.5 * power * (1 - old * 0.5), colors[i % m]);
        }
    }

    // ---- 꽃과 나무 ----

    /** 자라는 해바라기. g는 0이 싹, 1이 활짝 */
    void sunny(Vec3 at, double g, double size, double yaw) {
        if (g > 0.02) place("child_sunbloom", "child_sunbloom", "grow", g, false, 20, at, 0, yaw, 0, size * ramp(0, 0.12, g), size * ramp(0, 0.12, g), size * ramp(0, 0.12, g));
    }

    /** 해바라기가 한 송이씩 차례로 핀다. k는 첫 송이가 돋은 뒤의 초, end는 지는 때 */
    void garden(List<Vec3> places, double[] sizes, double k, double end, double step) {
        for (int i = 0; i < places.size(); i++) {
            Vec3 p = places.get(i);
            double from = step * i, g = ramp(from, from + 0.75, k) * (1 - ramp(end + 0.015 * i, end + 0.45 + 0.015 * i, k)), hop = 1 + 0.12 * bump(from + 0.7, from + 0.8, from + 0.85, from + 1.05, k);
            sunny(p, g, sizes[i % sizes.length] * hop * (0.5 + 0.5 * ramp(40, 90, p.distanceTo(eye()))), toEye(p) + 0.3 * sin(i * 2.3));
            boom(up(p, 3), k - from - 0.1, 5, 10, GOLDS, i, 0.4, 0.8);
        }
    }

    /** 몸 둘레를 도는 나뭇잎 방패 */
    void guard(Vec3 at, double a, double g) {
        if (g <= 0.02) return;
        for (int l = 0; l < 2; l++) {
            for (int i = 0; i < 9; i++) {
                double q = i * CIRCLE / 9 + a * (l > 0 ? -1.1 : 1.3) + l * 0.3, r = 16 + 2 * l;
                leaf(at.add(sin(q) * r, 11 + 13 * l + 3 * sin(i * 2.1 + a * 2), cos(q) * r), 0, q + PI / 2, 0.35 * (l > 0 ? -1 : 1), 1.5 * g, THREE[2][(i + l) % 3]);
                if (i % 3 == 0) bud(at.add(sin(q + 0.3) * r, 18 + 6 * sin(i + a), cos(q + 0.3) * r), 0.5 * g, THREE[2][1], a * 3 + i);
            }
        }
    }

    /** 여섯 빛깔 꽃 줄기가 분수처럼 솟았다가 퍼져 내린다. */
    void fan(Vec3 c, double k, double radius, int... colors) {
        if (k < 0 || k > 1.5) return;
        for (int r = 0; r < 6; r++) {
            for (int j = 0; j < 14; j++) {
                double v = k * 1.25 - j * 0.035, q = r * CIRCLE / 6 + v * 0.9;
                if (v < 0 || v > 1.3) continue;
                double w = min(1, v), size = (1 - j / 18.0) * (1 - ramp(1, 1.3, v));
                Vec3 p = at(c.x + sin(q) * radius * w, max(floor + 1.5, c.y + 42 * v - 62 * v * v), c.z + cos(q) * radius * w);
                int color = colors[r % colors.length];
                if (j % 4 > 0) leaf(p.add(2 * sin(j * 2 + r), 2 * cos(j * 3), 0), k * 8 + j, j, r, 0.9 * size, color);
                else bud(p, (j > 0 ? 0.7 : 1.15) * size, color, k * 9 + j);
            }
        }
        burst(c, k, 18, 30, colors, 5);
    }

    /** 두께 있는 꽃잎 한 장 */
    private void sepal(Vec3 base, double q, double tilt, double wide, double high, double deep, int color, int tipColor, double far, double curl) {
        double o = far + sin(tilt) * high * 0.68, y = cos(tilt) * high * 0.68, e = tilt - curl;
        slab(base.add(around(q, far + sin(tilt) * high * 0.34, cos(tilt) * high * 0.34)), -tilt, -q, 0, wide, high * 0.72, deep, color);
        slab(base.add(around(q, o + sin(e) * high * 0.16, y + cos(e) * high * 0.16)), -e, -q, 0, wide * 0.76, high * 0.38, deep * 1.12, tipColor);
    }

    static final int[] BLACK_ROSE = {0x2C2434, 0xD8389C, 0x443850, 0xFF6CC4, 0x2C2420}, PINK_ROSE = {0x981C74, 0xFF6CC4, 0x443850, 0xFFB8EC, 0x2C2420};

    /** 상자로 만든 겹꽃. open 0은 봉오리, 1은 활짝. stem은 줄기의 높이. 색은 바깥, 끝, 안, 가운데, 줄기 */
    void boxRose(Vec3 at, double z, double open, double yaw, int[] colors, double stem) {
        if (z < 0.06) return;
        if (stem > 0) {
            slab(up(at, stem * z / 2), 0, yaw, 0, 1.8 * z, stem * z, 1.8 * z, colors[4]);
            for (int i = 0; i < 2; i++) sepal(at, yaw + 2.6 * i, 1.05, 3.6 * z, 7 * z, 1.1 * z, colors[4], colors[4], z, -0.16);
        }
        Vec3 c = up(at, stem * z);
        double[][] rings = {{7, 0.16 + 1.24 * open, 9.4, 6.2, 1.8}, {6, 0.06 + 0.84 * open, 8, 5.2, 1.4}, {4, 0.04 + 0.4 * open, 6.4, 4, 0.9}};
        for (int j = 0; j < 3; j++) {
            double[] ring = rings[j];
            for (int i = 0; i < ring[0]; i++) sepal(c, yaw + j * 0.5 + i * CIRCLE / ring[0], ring[1], ring[3] * z, ring[2] * z, 1.3 * z, j == 1 ? colors[2] : colors[0], colors[1], ring[4] * z, 0.8 * (1 - open) - 0.16);
        }
        slab(up(c, 2.6 * z), 0, yaw, 0, 3 * z, 4 * z, 3 * z, colors[3]);
    }

    /** 작은 묘목 */
    void sapling(Vec3 at, double z, double yaw) {
        if (z < 0.05) return;
        slab(up(at, 3 * z), 0, yaw, 0, 1.4 * z, 6 * z, 1.4 * z, 0x7A5438);
        slab(up(at, 6 * z), 0, yaw + 6, 0, 7 * z, 2.6 * z, 7 * z, 0x3C7428);
        slab(up(at, 8.6 * z), 0, yaw + 8.6, 0, 5.4 * z, 2.6 * z, 5.4 * z, 0x5C9C38);
        slab(up(at, 11 * z), 0, yaw + 11, 0, 3.4 * z, 2.6 * z, 3.4 * z, 0x88C454);
    }

    private static final String[] HEART = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
    private static final int[] HEART_COLORS = {0xFF6078, 0xFF2848, 0xF01840, 0xD81038, 0xB00C30, 0x880824};

    /** 네모 하트 */
    void heart(Vec3 at, double s, double yaw) {
        if (s < 0.05) return;
        for (int j = 0; j < 6; j++) {
            for (int i = 0, n; i < 7; i += n) {
                n = 1;
                if (HEART[j].charAt(i) == '0') continue;
                while (i + n < 7 && HEART[j].charAt(i + n) == '1') n++;
                double x = (i + n / 2.0 - 3.5) * s;
                slab(at.add(x * cos(yaw), (2.5 - j) * s, -x * sin(yaw)), 0, yaw, 0, n * s, s, 2.6 * s, HEART_COLORS[j]);
            }
        }
        slab(at.add(-1.5 * s * cos(yaw), 1.5 * s, 1.5 * s), 0, yaw, 0, s, s, 0.4 * s, WHITE);
    }

    /** 막대 모양의 모델을 그쪽으로 눕힌다. */
    void rod(String model, Vec3 at, Vec3 way, double size) {
        Vec3 v = way.normalize();
        place(model, model, null, 0, false, 1, at, Math.acos(net.minecraft.util.Mth.clamp(v.y, -1, 1)), atan2(v.x, v.z), 0, size, size, size);
    }

    void glowing(Vec3 at, double alpha, int color, double size) {
        if (alpha > 0.02) light(GLOW, 0, at, size).tint(color).alpha(alpha);
    }

    /** 맞은 자리에서 싹이 트고 꽃이 핀다. */
    void sprout(Vec3 p, double k, double z, int[] colors, double seed, double life) {
        if (k < 0 || k > life) return;
        double left = 1 - ramp(life - 0.35, life, k), g = ramp(0, 0.3, k) * left * z;
        for (int i = 0; i < 5; i++) {
            double q = i * CIRCLE / 5 + seed;
            slab(p.add(sin(q) * 3.4 * g, -1 + 1.2 * sin(i), cos(q) * 3.4 * g), 0.5, q, 0.3, 2.4 * g, 0.7 * g, 5 * g, i % 2 > 0 ? 0x64AC44 : 0x8CCC5C);
        }
        for (int i = 0; i < 4; i++) {
            double h = ramp(0.12 + 0.06 * i, 0.42 + 0.06 * i, k) * left, q = i * 1.7 + seed, far = i > 0 ? 3.6 : 0;
            bud(p.add(sin(q) * far, 2.6 + 1.4 * (i % 2), cos(q) * far), (i > 0 ? 0.62 : 1) * h * z, colors[1 + i % 2], 0.3 * sin(k * 2 + i));
        }
        burst(p, k, (int) Math.round(9 * z), 20 * z, colors, seed);
    }
}
