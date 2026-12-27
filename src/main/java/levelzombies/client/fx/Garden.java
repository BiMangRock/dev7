package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.client.Quality;
import levelzombies.client.mob.Flora;
import levelzombies.client.mob.MobModels;
import levelzombies.client.mob.Models;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;

/** 그림과 함께 꽃, 가시, 흙 블록을 매 순간 새로 놓는 이펙트. 클로리스의 도안은 모두 이것으로 그린다. */
final class Garden extends Strokes {
    interface Planting {
        void draw(Garden garden, double time);
    }

    static final String GLOW = "bloom_glow";
    static final int PINK = 0xFF3C80, HOT = 0xFF80B0, VENOM = 0xB050FF, EMBER = 0xFF7A20, TEAL = 0x4CE8E0, WARN = 0xFF4030, GOLD = 0xFFD060, PALE = 0xFFD8E8, REST = 0xFFE0A0;
    static final Vec3 NONE = Vec3.ZERO;
    /** 이보다 큰 예고는 꽃 한 송이 대신 둘레를 두른 꽃잎 울타리로 그린다. */
    private static final double BIG_SEAL = 84;
    private static final int PART_FRAMES = 14;

    /** 덩굴 관의 무늬 한 번이 차지하는 길이 */
    private static final double TUBE_REPEAT = 24;

    private record Tube(String skin, List<Vec3> points, double[] wide, double flow, double twist) {
    }

    private record Puff(Vec3 at, double size, double turn, int color) {
    }

    private final List<Consumer<Solid>> soils = new ArrayList<>();
    private final List<Tube> tubes = new ArrayList<>();
    private final List<Puff> puffs = new ArrayList<>();

    Garden(double from, double to, Planting planting) {
        super(from, to, (strokes, time) -> planting.draw((Garden) strokes, time));
    }

    // ---- 계산 ----

    /** a에서 b까지 켜지고 c에서 d까지 꺼진다. */
    static double bump(double a, double b, double c, double d, double now) {
        return ramp(a, b, now) * (1 - ramp(c, d, now));
    }

    static double mixed(double from, double to, double part) {
        return from + (to - from) * part;
    }

    static double line(double from, double to, double now) {
        return clamp((now - from) / (to - from));
    }

    static double wrap(double value, double length) {
        double left = value % length;
        return left < 0 ? left + length : left;
    }

    static Vec3 around(double angle, double far, double high) {
        return new Vec3(Math.sin(angle) * far, high, -Math.cos(angle) * far);
    }

    static Vec3 mix(Vec3 from, Vec3 to, double part) {
        return Bits.mix(from, to, part);
    }

    /** 앞(-Z)이 그쪽을 보게 도는 라디안 */
    static double facing(Vec3 way) {
        return Math.atan2(-way.x, -way.z);
    }

    static Vec3 flat(Vec3 place) {
        return new Vec3(place.x, 0, place.z);
    }

    // ---- 모델 놓기 ----

    /** 그 자리의 땅 높이만큼 올린다. */
    Vec3 land(Vec3 place) {
        return place.add(0, painter.floorHeight(flat(place)), 0);
    }

    Vec3 eye() {
        return painter.cameraAt();
    }

    /** part만큼 자란 꽃. 회전은 라디안이고 세로로 돈 다음 숙이고 옆으로 기운다. */
    void plant(String model, @Nullable String clip, double part, Vec3 at, double tilt, double turn, double lean, double size) {
        plant(model, clip, part, at, tilt, turn, lean, size, size, size);
    }

    void plant(String model, @Nullable String clip, double part, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        place(Flora.name(model), Flora.name(model), clip, clamp(part), false, PART_FRAMES, at, tilt, turn, lean, wide, high, deep);
    }

    /** 시각에 따라 움직이는 도안 모델 */
    void prop(String model, @Nullable String clip, double seconds, boolean loop, Vec3 at, double tilt, double turn, double lean, double size) {
        prop(model, model, clip, seconds, loop, at, tilt, turn, lean, size);
    }

    void prop(String model, String skin, @Nullable String clip, double seconds, boolean loop, Vec3 at, double tilt, double turn, double lean, double size) {
        place(Flora.name(model), Flora.name(skin), clip, seconds, loop, 20, at, tilt, turn, lean, size, size, size);
    }

    /** 이미 게임에 있던 모델도 놓을 수 있다. 이름을 그대로 받는다. */
    void place(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        place(model, skin, clip, seconds, loop, rate, at, tilt, turn, lean, wide, high, deep, Flora.Change.NONE);
    }

    void place(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, Flora.Change change) {
        place(model, skin, clip, seconds, loop, rate, at, tilt, turn, lean, wide, high, deep, change, 0xFFFFFF);
    }

    private void place(String model, String skin, @Nullable String clip, double seconds, boolean loop, int rate, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, Flora.Change change, int tint) {
        if (Math.min(wide, Math.min(high, deep)) < 0.012) return;
        if (!painter.sees(at, 2 * Models.get(model).reach() * Math.max(wide, Math.max(high, deep)))) return;
        PoseStack pose = painter.poseAt(at);
        pose.mulPose(Vector3f.YP.rotation((float) turn));
        pose.mulPose(Vector3f.XP.rotation((float) tilt));
        pose.mulPose(Vector3f.ZP.rotation((float) lean));
        pose.scale((float) wide, (float) high, (float) deep);
        // 땅속에 반쯤 묻힌 뿌리가 검게 보이지 않게 땅 위의 밝기를 쓴다.
        Vec3 lit = new Vec3(at.x, Math.max(at.y, painter.floorHeight(flat(at)) + 1), at.z);
        Flora.put(model, skin, clip, seconds, loop, rate, pose, painter.lightAt(lit), tint, change);
    }

    /** 움직이지 않는 작은 조각 하나에 색을 입혀 놓는다. */
    void piece(String model, String skin, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int tint) {
        place(Flora.name(model), Flora.name(skin), null, 0, false, 1, at, tilt, turn, lean, wide, high, deep, Flora.Change.NONE, tint);
    }

    /** 몇 조각을 빼거나 바꾼 도안 모델 */
    void prop(String model, @Nullable String clip, double seconds, boolean loop, Vec3 at, double tilt, double turn, double lean, double size, Flora.Change change) {
        place(Flora.name(model), Flora.name(model), clip, seconds, loop, 20, at, tilt, turn, lean, size, size, size, change);
    }

    /** 클로리스의 가시 하나. 끝이 아래를 본다. */
    void thorn(Vec3 at, double size) {
        place("chloris_thorn", "chloris_thorn", null, 0, false, 1, at, -Math.PI / 2, 0, 0, size, size, size);
    }

    /** 흙 블록과 조각. 좌표는 블록이고 장면과 같은 쪽을 본다. */
    void soil(Consumer<Solid> drawing) {
        soils.add(drawing);
    }

    /** 땅 블록 하나. 자리는 장면의 길이, 크기는 블록이다. */
    static void block(Solid ground, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep) {
        ground.box(Solid.Kind.TURF, at.x / 16, at.y / 16, at.z / 16, wide, high, deep, 0xFFFFFF, tilt, turn, lean);
    }

    /** 튀어 나온 흙덩이 하나. 크기는 블록이고 grassy면 잔디가 덮여 있다. */
    static void dirt(Solid ground, Vec3 at, double tilt, double turn, double lean, double size, boolean grassy) {
        ground.box(grassy ? Solid.Kind.TURF : Solid.Kind.DIRT, at.x / 16, at.y / 16, at.z / 16, size, size, size, 0xF0F0F0, tilt, turn, lean);
    }

    static void slab(Solid ground, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        ground.box(Solid.Kind.SMOOTH, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, tilt, turn, lean);
    }

    @Override
    void drawPlaced(Painter painter) {
        if (!soils.isEmpty()) {
            Solid solid = painter.solids();
            if (solid.begin(NONE, 0, 32, 1)) {
                solid.dye = java.util.function.IntUnaryOperator.identity();
                soils.forEach(soil -> soil.accept(solid));
                solid.end();
            }
            soils.clear();
        }
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Flora.flush(buffers);
        for (Tube tube : tubes) draw(tube, painter, buffers);
        tubes.clear();
        for (Puff puff : puffs) draw(puff, painter, buffers);
        puffs.clear();
        buffers.endBatch();
        // 모델을 그리면 이펙트용 그리기 상태가 풀린다.
        Painter.setUp();
    }

    // ---- 이어진 관과 안개 ----

    /** 점을 따라 끊기지 않고 이어진 네모난 관. wide는 0에서 1까지의 굵기, flow는 무늬가 흐른 거리, twist는 도는 바퀴 */
    void tube(String skin, List<Vec3> points, DoubleUnaryOperator wide, double flow, double twist) {
        int last = points.size() - 1;
        if (last < 1) return;
        double[] sizes = new double[last + 1];
        for (int i = 0; i <= last; i++) sizes[i] = wide.applyAsDouble(i / (double) last);
        tubes.add(new Tube(skin, points, sizes, flow, twist));
    }

    /** 비치는 안개 덩어리 하나 */
    void puff(Vec3 at, double size, double turn, int color) {
        if (size > 0.2) puffs.add(new Puff(at, size, turn, color));
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, double u, double v, int color, int alpha, int light, Vec3 normal) {
        buffer.vertex(pose.pose(), (float) at.x / 16, (float) at.y / 16, (float) at.z / 16).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .uv((float) u, (float) v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
    }

    private static void draw(Tube tube, Painter painter, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture("tube_" + tube.skin)));
        PoseStack.Pose pose = painter.poseAt(NONE).last();
        List<Vec3> points = tube.points;
        int last = points.size() - 1, light = painter.lightAt(points.get(last / 2));
        Vec3 up = new Vec3(0, 1, 0), side = new Vec3(1, 0, 0);
        Vec3[] old = null;
        double passed = 0;
        for (int i = 0; i <= last; i++) {
            Vec3 at = points.get(i), way = points.get(Math.min(last, i + 1)).subtract(points.get(Math.max(0, i - 1))).normalize(), across = way.cross(up);
            // 앞 마디의 위쪽을 이어받아 관이 꼬이지 않게 한다.
            if (across.length() > 0.05) side = across.normalize();
            up = side.cross(way);
            Vec3[] ring = new Vec3[4], normals = new Vec3[4];
            for (int j = 0; j < 4; j++) {
                double angle = tube.twist * i / last * CIRCLE + j * CIRCLE / 4 + CIRCLE / 8, face = angle + CIRCLE / 8;
                ring[j] = at.add(side.scale(Math.cos(angle) * tube.wide[i] * 1.414)).add(up.scale(Math.sin(angle) * tube.wide[i] * 1.414));
                normals[j] = side.scale(Math.cos(face)).add(up.scale(Math.sin(face)));
            }
            double length = i == 0 ? 0 : at.distanceTo(points.get(i - 1)), v0 = (passed - tube.flow) / TUBE_REPEAT, v1 = (passed + length - tube.flow) / TUBE_REPEAT;
            for (int j = 0; j < 4 && old != null; j++) {
                int next = (j + 1) % 4;
                corner(buffer, pose, old[j], 0, v0, 0xFFFFFF, 255, light, normals[j]);
                corner(buffer, pose, old[next], 1, v0, 0xFFFFFF, 255, light, normals[j]);
                corner(buffer, pose, ring[next], 1, v1, 0xFFFFFF, 255, light, normals[j]);
                corner(buffer, pose, ring[j], 0, v1, 0xFFFFFF, 255, light, normals[j]);
            }
            Flora.drawn += 4;
            passed += length;
            old = ring;
        }
    }

    private static final Vec3[] SIDES = {new Vec3(0, 1, 0), new Vec3(0, -1, 0), new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, 0, 1), new Vec3(0, 0, -1)};

    private static void draw(Puff puff, Painter painter, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentCull(texture("puff")));
        PoseStack.Pose pose = painter.poseAt(NONE).last();
        int light = painter.lightAt(puff.at);
        for (Vec3 out : SIDES) {
            Vec3 a = out.y == 0 ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1), b = out.cross(a);
            for (int i = 0; i < 4; i++) {
                Vec3 at = out.add(b.scale(i == 0 || i == 3 ? -1 : 1)).add(a.scale(i < 2 ? 1 : -1)).multiply(puff.size / 2, puff.size * 0.4, puff.size / 2).yRot((float) puff.turn);
                corner(buffer, pose, puff.at.add(at), i == 0 || i == 3 ? 0 : 1, i < 2 ? 0 : 1, puff.color, 117, light, out);
            }
        }
        Flora.drawn += 6;
    }

    private static ResourceLocation texture(String name) {
        return MobModels.texture(Flora.name(name));
    }

    // ---- 예고와 충격 ----

    /** 그 색에 맞는 꽃잎 모델의 이름 */
    static String tone(int color) {
        int red = color >> 16, green = color >> 8 & 255, blue = color & 255;
        if (green > red) return blue > green * 0.75 ? "teal" : "green";
        if (blue > red * 0.78 && green < red * 0.8) return "venom";
        if (green > red * 0.8) return "gold";
        return green > red * 0.36 && blue < red * 0.45 ? "ember" : "hot";
    }

    void shade(Vec3 at, double size, double alpha) {
        ground(GLOW, 0, at, size).alpha(alpha);
    }

    void glow(Vec3 at, double size, int color, double alpha) {
        if (alpha > 0.01) light(GLOW, 0, at, size).tint(color).alpha(alpha);
    }

    /** 예고: 두꺼운 꽃잎이 바닥에 둘러 피고, 위험이 다가오는 만큼 한 장씩 달아올라 일어선다. 작은 자리는 꽃 한 송이, 넓은 자리는 꽃잎 울타리다. */
    void seal(Vec3 at, double size, double part, int color, double alpha, double turn) {
        if (alpha < 0.03) return;
        double radius = size / 2, grown = Math.min(1, alpha * 1.3);
        boolean big = size > BIG_SEAL;
        String warm = "sp_" + tone(color);
        int count = big ? (int) Math.round(radius * 0.62) : 12;
        double scale = big ? 0.5 : radius * 0.56 / 24;
        groundLight(GLOW, 0, at, size * (big ? 1.1 : 1.5)).tint(color).alpha((big ? 0.22 : 0.42) * alpha);
        for (int i = 0; i < count; i++) {
            double angle = (i + 0.5) * CIRCLE / count + (big ? turn : 0), on = part * count - i, lit = clamp(on), odd = i % 2;
            double pop = on > 0 && on < 1.6 ? Math.sin(on / 1.6 * Math.PI) * 0.3 : 0;
            plant(lit > 0.4 ? warm : "sp_dark", null, 0, land(at.add(around(angle, big ? radius - 9 + 2 * odd : radius * 0.4, 0.7))),
                    -(big ? 1.2 - 0.5 * lit - 0.22 * odd : 1.46 - 0.3 * lit) + 0.5 * (1 - grown), -angle, 0, scale * grown * (1 + pop) * (odd > 0 ? 0.8 : 1));
        }
        if (big) return;
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 6; i++) {
                double angle = (i + row * 0.5) * CIRCLE / 6, on = part * 7 - i;
                plant(on > 0.5 && row > 0 ? warm : "sp_dark", null, 0, land(at.add(around(angle, radius * (0.12 - 0.07 * row), 1.1 + row))),
                        -(1.28 - 0.36 * row - 0.2 * clamp(on)), -angle, 0, scale * (0.78 - 0.24 * row) * grown);
            }
        }
    }

    void shock(Vec3 at, double age, double size, int color) {
        shock(at, age, size, color, 0.6);
    }

    /** 부딪친 자리에서 두꺼운 꽃잎이 고리를 이루며 날아간다. */
    void shock(Vec3 at, double age, double size, int color, double life) {
        if (age < 0 || age > life) return;
        double part = age / life, radius = size / 2 * (0.2 + 0.8 * (1 - Math.pow(1 - part, 2.2))), left = 1 - ramp(0.5, 1, part);
        int count = Mth.clamp((int) Math.round(size / 7), 8, 26);
        groundLight(GLOW, 0, at, size * 1.3 * (0.5 + 0.5 * part)).tint(color).alpha(0.7 * (1 - part));
        String warm = "sp_" + tone(color);
        for (int i = 0; i < count; i++) {
            double angle = i * CIRCLE / count + 1.5 * part + size, high = Math.max(1.5, 2 + (4 + 15 * dice(i, 63)) * Math.sin(part * Math.PI));
            plant(i % 3 == 0 ? "sp_dark" : warm, null, 0, land(flat(at).add(around(angle, radius * (0.82 + 0.34 * dice(i, 61)), high))),
                    1.1 + age * 6 + i, angle + age * 5 + i, age * 4 + i, (0.2 + 0.16 * dice(i, 62)) * left * Math.min(1.25, 0.6 + size / 200));
        }
    }

    /** 땅에 세게 부딪칠 때 땅 블록이 고리를 이루며 솟았다가 가라앉는다. */
    void quake(Vec3 at, double age, double size, int color, double life) {
        if (age < 0 || age > life) return;
        double part = age / life, radius = size / 2 * (0.2 + 0.8 * ramp(-0.2, 1, part)), high = Math.sin(part * Math.PI);
        int count = (int) Math.round(CIRCLE * radius / 17);
        soil(ground -> {
            for (int i = 0; i < count; i++) {
                double angle = i * CIRCLE / count + size, up = high * (0.7 + 0.6 * dice(i, size));
                block(ground, flat(at).add(around(angle, radius, -7.6 + 9 * up)), -0.5 * up, -angle, 0.3 * (dice(i, 7) - 0.5) * up, 0.96, 0.9, 0.96);
            }
        });
        groundLight(GLOW, 0, at, radius * 3).tint(color).alpha(0.5 * (1 - part));
    }

    /** 무늬 있는 꽃잎이 고리를 이루며 바깥으로 날아간다. skins는 꽃잎의 그림 */
    void gust(Vec3 center, double age, double size, String[] skins, double life, int count) {
        if (age < 0 || age > life) return;
        double part = age / life, radius = size / 2 * (0.18 + 0.82 * (1 - Math.pow(1 - part, 2.2)));
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = i * CIRCLE / count + 1.6 * part + size, far = radius * (0.8 + 0.36 * dice(i, 61)), left = (1 - ramp(0.55, 1, part)) * (0.42 + 0.32 * dice(i, 62));
            double high = Math.max(1.5 - center.y, (3 + 15 * dice(i, 63)) * Math.sin(part * Math.PI) - 5 * part);
            prop("petal", "petal_" + skins[i % skins.length], null, 0, false, center.add(around(angle, far, high)), 1.1 + age * 5 + i, angle + age * 4 + i, age * 3 + i, left);
        }
    }

    void gust(Vec3 center, double age, double size, String... skins) {
        gust(center, age, size, skins, 0.9, 26);
    }

    // ---- 꽃과 덩굴 ----

    /** 가시 장미 한 송이. grown은 0에서 1까지 자란 정도 */
    void rose(double grown, Vec3 at, double tilt, double turn, double lean, double size) {
        if (grown > 0) plant("rose_stem", "grow", grown, at, tilt, turn, lean, size * 1.05);
    }

    /** 두 자리를 잇는 덩굴 한 마디 */
    void link(Vec3 from, Vec3 to, double thick, double longer, double roll, boolean hot) {
        Vec3 gap = to.subtract(from);
        double length = gap.length();
        if (length < 0.01 || thick < 0.012) return;
        plant(hot ? "vine_hot" : "vine_dark", null, 0, from, -Math.asin(Mth.clamp(gap.y / length, -1, 1)), Math.atan2(gap.x, gap.z), roll, thick, thick, length / 9.6 * longer);
    }

    /** 가시덩굴. points를 grown만큼 따라 자라고 끝으로 갈수록 가늘다. hot만큼 달아오른 마디가 섞인다. */
    void vine(List<Vec3> points, double grown, double wide, double hot) {
        int count = points.size() - 1;
        for (int i = 0; i < count && i < grown * count; i++) {
            Vec3 from = points.get(i);
            double part = Math.min(1, grown * count - i);
            link(from, mix(from, points.get(i + 1), part), wide * (1 - 0.4 * i / count) / 5, 1.1, i * 1.9, hot > dice(i, 77) * 0.8 + 0.1);
        }
    }

    /** 곡선을 따라가는 뿌리. path는 0에서 1까지의 자리, wide는 굵기, upto까지만 자랐다. */
    void root(DoubleFunction<Vec3> path, int count, DoubleUnaryOperator wide, boolean hot, double upto) {
        Vec3 from = path.apply(0);
        for (int i = 0; i < count; i++) {
            double part = (i + 1) / (double) count;
            if (part > upto + 1e-6) break;
            Vec3 to = path.apply(part);
            double thick = wide.applyAsDouble((i + 0.5) / count) * 1.55;
            if (thick > 0.03) link(from, to, thick, 1.18, i * 1.3, hot);
            from = to;
        }
    }

    // ---- 흩날리는 것 ----

    void petals(Vec3 center, double age, int count, double power, double seed) {
        petals("w_petal", center, age, count, power, seed);
    }

    /** 꽃잎이 터져 흩날리다 땅에 내려앉는다. */
    void petals(String leaf, Vec3 center, double age, int count, double power, double seed) {
        if (age < 0 || age > 1.7) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = CIRCLE * dice(i, seed), far = power * (0.35 + 0.9 * dice(i, seed + 1)) * (1 - Math.pow(1 - clamp(age / 1.5), 2.6));
            double high = Math.max(0.8 - center.y + i % 3 * 0.1, power * 0.9 * dice(i, seed + 2) * Math.sin(Math.min(1, age) * 2.4) - 26 * age * age * dice(i, seed + 3));
            plain(leaf, (age * 11 + i) % 6, center.add(Math.sin(angle + age * 0.9) * far, high, Math.cos(angle + age * 0.9) * far), 8 - i % 3 * 1.4)
                    .turn(age * 4 * (i % 2 == 0 ? -1 : 1) + i).alpha(1 - ramp(1.1, 1.7, age));
        }
    }

    /** 곧게 뻗은 빛 한 줄. wide는 절반의 굵기 */
    void streak(Vec3 from, Vec3 to, double wide, int color, double alpha) {
        Vec3 side = to.subtract(from).cross(from.subtract(eye())).normalize().scale(wide);
        band("w_slash", new Vec3[]{from.add(side), to.add(side)}, new Vec3[]{from.subtract(side), to.subtract(side)}, color, alpha, true);
    }

    /** 맞은 자리에서 튀는 불똥 */
    void sparks(Vec3 center, double age, int count, double power, int color, double seed) {
        if (age < 0 || age > 0.7) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = CIRCLE * dice(i, seed + 5), up = dice(i, seed + 6) * 1.3 - 0.1, far = power * (0.5 + 0.8 * dice(i, seed + 7)) * (1 - Math.pow(1 - age / 0.7, 2));
            Vec3 way = new Vec3(Math.sin(angle) * Math.cos(up), Math.sin(up), Math.cos(angle) * Math.cos(up)), tip = center.add(way.scale(far));
            streak(tip.subtract(way.scale(7 * (1 - age / 0.7) + 1)), tip, 1.5, color, 1 - ramp(0.35, 0.7, age));
        }
    }

    /** 둘레에서 떠오르는 빛 알갱이 */
    void haze(Vec3 at, double radius, int color, double alpha, int count, double time, double rise) {
        for (int i = 0; i < count; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double part = wrap(time * (0.35 + 0.3 * dice(i, 71)) + dice(i, 72), 1), angle = i * 2.4 + time * 0.5, far = radius * Math.sqrt(dice(i, 73));
            light("bloom_mote", i % 4, at.add(Math.sin(angle) * far, 1 + rise * part, Math.cos(angle) * far), 3.4).tint(color).alpha(alpha * Math.sin(part * Math.PI));
        }
    }

    void flash(Vec3 at, double age, double size, int color, double life) {
        if (age < 0 || age >= life) return;
        flare(GLOW, 0, at, size).tint(color).alpha(0.95 * (1 - age / life));
        light("bloom_star", Math.min(3, age * 12), at, size * 0.32).alpha(1 - age / life);
    }

    void flash(Vec3 at, double age, double size, int color) {
        flash(at, age, size, color, 0.4);
    }

    /** 땅에 눕는 부채꼴 띠. 각도는 앞에서 오른쪽으로 돈 라디안이다. */
    void arc(String name, double near, double far, double from, double to, int color, double alpha, boolean glows) {
        int count = Math.max(4, (int) Math.round(Math.abs(to - from) * 9));
        Vec3[] outer = new Vec3[count + 1], inner = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            double angle = Mth.lerp(i / (double) count, from, to);
            outer[i] = land(around(angle, far, 0.7));
            inner[i] = land(around(angle, near, 0.7));
        }
        band(name, outer, inner, color, alpha, glows);
    }

    /** 지친 클로리스의 머리 위를 도는 별과 발밑의 금빛 꽃. age는 지친 뒤의 초 */
    void rest(Vec3 at, double age, double seconds) {
        if (age < 0 || age > seconds) return;
        double left = 1 - ramp(seconds - 0.5, seconds, age);
        for (int i = 0; i < 5; i++) {
            double angle = age * 2.6 + i * CIRCLE / 5;
            light("bloom_star", (age * 6 + i) % 4, at.add(Math.sin(angle) * 13, 48 + 1.5 * Math.sin(age * 4 + i), Math.cos(angle) * 13), 9).tint(0xFFE8A0).alpha(left * ramp(0.2, 0.5, age));
        }
        seal(at, 62, 1, REST, left * ramp(0.1, 0.5, age), 0);
    }

    // ---- 나비 ----

    private static final int[] WILT = {0xFFFFFF, 0xFFE4EE, 0xE8D8E4, 0xFFFFFF};

    /** 작은 시든 나비 한 마리 */
    void flit(Vec3 at, int index, double time, double size, double alpha, int color) {
        if (alpha > 0.02) plain("w_wilt", wrap(time * 13 + index * 0.7, 4), at, size).turn(0.5 * Math.sin(time * 5 + index * 2.1)).tint(color).alpha(alpha);
    }

    void flit(Vec3 at, int index, double time, double size, double alpha) {
        flit(at, index, time, size, alpha, WILT[index & 3]);
    }

    /** 상자로 만든 큰 나비. way 쪽으로 난다. */
    void moth(Vec3 at, Vec3 way, int index, double time, double size, boolean golden) {
        if (size < 0.02) return;
        place(Flora.name("wilt_moth"), Flora.name(golden ? "wilt_gold" : "wilt_moth"), "fly", time + index * 0.11, true, 32, at,
                -0.25 + 0.3 * Math.sin(time * 4 + index), facing(way), 0.25 * Math.sin(time * 3 + index), size, size, size);
    }
}
