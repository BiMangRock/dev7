package levelzombies.client.fx;

import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import levelzombies.client.Sight;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** 이펙트를 세계에 그린다. 바닥 그림은 블록의 높낮이를 따라 눕는다. */
final class Painter {
    /** 바닥 그림이 오르내리는 높이 */
    private static final double STEP_UP = 1.3;
    private static final int STEP_DOWN = 3;
    private static final int MAX_COLUMNS = 40;
    private static final Sprite SOFT = Sprite.of("soft");
    private static final double NO_FLOOR = Double.NEGATIVE_INFINITY;

    private final Level level;
    private final Matrix4f matrix;
    private final Vec3 camera;
    private final Vec3 cameraRight;
    private final Vec3 cameraUp;
    /** 한 번 그리는 동안만 쓰는 바닥 높이 */
    private final Map<BlockPos, Double> floors;
    private final BufferBuilder buffer = Tesselator.getInstance().getBuilder();
    private final Solid solids = new Solid(this);
    private Spot spot;
    /** 겹친 바닥 그림이 서로 깜빡이지 않게 조금씩 띄운다. */
    private int layer;
    /** 그림에 곱하는 색 */
    private float red = 1;
    private float green = 1;
    private float blue = 1;

    Painter(Level level, Matrix4f matrix, Camera camera, Map<BlockPos, Double> floors) {
        this.level = level;
        this.matrix = matrix;
        this.camera = camera.getPosition();
        this.cameraRight = toVec3(camera.getLeftVector()).scale(-1);
        this.cameraUp = toVec3(camera.getUpVector());
        this.floors = floors;
    }

    private static Vec3 toVec3(Vector3f vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }

    static Map<BlockPos, Double> newFloors() {
        return new HashMap<>();
    }

    Solid solids() {
        return solids;
    }

    Matrix4f matrix() {
        return matrix;
    }

    BufferBuilder buffer() {
        return buffer;
    }

    Vec3 camera() {
        return camera;
    }

    Vec3 world(Vec3 local) {
        return spot.toWorld(local);
    }

    /** 장면의 한 자리에 놓인, 지름 size의 것이 화면에 들어오는가 */
    boolean sees(Vec3 local, double size) {
        Vec3 at = spot.toWorld(local).subtract(camera);
        return Sight.sees(at.x, at.y, at.z, size * unit() * 0.75);
    }

    Vec3 turned(Vec3 way) {
        return spot.turn(way);
    }

    /** 장면의 길이 1이 세계에서 몇 칸인가 */
    double unit() {
        return spot.turn(new Vec3(0, 1, 0)).y;
    }

    void moveTo(Spot spot) {
        this.spot = spot;
    }

    Spot spot() {
        return spot;
    }

    static void setUp() {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** 모델은 앞뒤가 겹쳐 보이지 않게 깊이까지 그린다. 다 그린 뒤에는 setUp을 다시 부른다. */
    static void solid() {
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
    }

    static void cleanUp() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    void begin(Sprite sprite, boolean additive, boolean throughWalls, VertexFormat.Mode mode) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, sprite.texture());
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        if (throughWalls) RenderSystem.disableDepthTest();
        else RenderSystem.enableDepthTest();
        buffer.begin(mode, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    /** 투명도 대신 밝기로 옅어지는 그림. darkens면 빛을 더하지 않고 밝은 만큼 뒤를 어둡게 한다. */
    void beginGlow(Sprite sprite, boolean darkens, boolean throughWalls, VertexFormat.Mode mode) {
        begin(sprite, true, throughWalls, mode);
        if (darkens) RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        else RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
    }

    /** 그림 없이 색만 칠한다. 겹칠수록 밝아진다. */
    void beginColor() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    void color(Vec3 world, int rgb, double alpha) {
        buffer.vertex(matrix, (float) (world.x - camera.x), (float) (world.y - camera.y), (float) (world.z - camera.z))
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * Mth.clamp(alpha, 0, 1))).endVertex();
    }

    /** 카메라 쪽으로 넓은 면을 보이는 선. 자리와 굵기는 장면의 길이다. */
    void line(Vec3 start, Vec3 end, double width, int rgb, double alpha) {
        Vec3 a = spot.toWorld(start), b = spot.toWorld(end);
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(camera)).normalize().scale(width * Spot.UNIT / 2);
        color(a.subtract(side), rgb, alpha);
        color(a.add(side), rgb, alpha);
        color(b.add(side), rgb, alpha);
        color(b.subtract(side), rgb, alpha);
    }

    /** 색칠한 정육면체들. 빛을 더하지 않고 덮어 그린다. */
    void beginCubes() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    void endCubes() {
        end();
        RenderSystem.depthMask(false);
    }

    /** @param turn 비스듬히 돌아간 정도(라디안) */
    void cube(Vec3 local, double size, double turn, int rgb, double light) {
        Vec3 center = spot.toWorld(local).subtract(camera);
        double half = size * spot.turn(new Vec3(0, 1, 0)).y / 2, cos = Math.cos(turn), sin = Math.sin(turn), tilt = Math.cos(turn * 0.7), lean = Math.sin(turn * 0.7);
        Vec3 x = new Vec3(cos, sin * lean, -sin * tilt).scale(half), y = new Vec3(0, tilt, lean).scale(half), z = new Vec3(sin, -cos * lean, cos * tilt).scale(half);
        face(center.add(y), x, z, rgb, light);
        face(center.subtract(y), x, z, rgb, light * 0.6);
        face(center.add(x), y, z, rgb, light * 0.75);
        face(center.subtract(x), y, z, rgb, light * 0.75);
        face(center.add(z), x, y, rgb, light * 0.88);
        face(center.subtract(z), x, y, rgb, light * 0.88);
    }

    private void face(Vec3 center, Vec3 a, Vec3 b, int rgb, double light) {
        int red = (int) ((rgb >> 16 & 255) * light), green = (int) ((rgb >> 8 & 255) * light), blue = (int) ((rgb & 255) * light);
        for (int i = 0; i < 4; i++) {
            Vec3 corner = center.add(i == 0 || i == 3 ? a : a.scale(-1)).add(i < 2 ? b : b.scale(-1));
            buffer.vertex(matrix, (float) corner.x, (float) corner.y, (float) corner.z).color(red, green, blue, 255).endVertex();
        }
    }

    /** 그 자리의 밝기. 0.2에서 1까지 */
    double brightness(Vec3 local) {
        return brightnessAt(spot.toWorld(local));
    }

    double brightnessAt(Vec3 world) {
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(world).above());
        double sky = (light >> 20 & 15) * (level instanceof ClientLevel client ? client.getSkyDarken(1) : 1);
        return 0.2 + 0.8 * Math.max(light >> 4 & 15, sky) / 15;
    }

    /** 그 자리의 바닥 높이. 가까이에 바닥이 없으면 local의 높이 그대로다. */
    double floorHeight(Vec3 local) {
        Vec3 world = spot.toWorld(local);
        double floor = floorAt(Mth.floor(world.x), world.y, Mth.floor(world.z));
        return floor == NO_FLOOR ? local.y : spot.toLocal(new Vec3(world.x, floor, world.z)).y;
    }

    /** 벽에 막히면 막힌 자리에서 끝난다. */
    Vec3 untilWall(Vec3 from, Vec3 to) {
        return spot.toLocal(level.clip(new ClipContext(spot.toWorld(from), spot.toWorld(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getLocation());
    }

    /** 장면의 한 자리에 모델을 그릴 수 있게 옮긴 좌표 */
    PoseStack poseAt(Vec3 local) {
        PoseStack pose = new PoseStack();
        pose.last().pose().set(matrix);
        pose.last().normal().set(new Matrix3f(matrix));
        Vec3 world = spot.toWorld(local), front = spot.turn(new Vec3(0, 0, -1));
        pose.translate(world.x - camera.x, world.y - camera.y, world.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-front.x, -front.z)));
        return pose;
    }

    int lightAt(Vec3 local) {
        return LevelRenderer.getLightColor(level, BlockPos.containing(spot.toWorld(local)).above());
    }

    void end() {
        Tesselator.getInstance().end();
    }

    // ---- 이어 그리기 ----

    /** 아직 내보내지 않고 모으는 판의 그림. 모으는 중이 아니면 null */
    @Nullable
    private Sprite gathered;
    private boolean gatheredOver;

    /** 네모난 판을 그릴 준비를 한다. 바로 앞에서 그린 것과 그림이 같으면 끊지 않고 모아서 한꺼번에 내보낸다. 그리는 차례는 그대로다. */
    void gather(Sprite sprite, boolean throughWalls) {
        if (gathered == sprite && gatheredOver == throughWalls) return;
        flush();
        begin(sprite, false, throughWalls, VertexFormat.Mode.QUADS);
        gathered = sprite;
        gatheredOver = throughWalls;
    }

    /** 모은 것을 내보낸다. gather로 그리지 않는 것을 그리기 전과 다 그린 뒤에 부른다. */
    void flush() {
        if (gathered == null) return;
        gathered = null;
        end();
    }

    private void vertex(double x, double y, double z, double u, double v, double alpha) {
        buffer.vertex(matrix, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z)).uv((float) u, (float) v)
                .color(red, green, blue, (float) alpha).endVertex();
    }

    private void vertex(Vec3 place, double u, double v, double alpha) {
        vertex(place.x, place.y, place.z, u, v, alpha);
    }

    void tint(int rgb, double light) {
        red = (float) ((rgb >> 16 & 255) / 255.0 * light);
        green = (float) ((rgb >> 8 & 255) / 255.0 * light);
        blue = (float) ((rgb & 255) / 255.0 * light);
    }

    // ---- 서 있는 판 ----

    /** 카메라를 보면서 돌아간 판. turn은 라디안 */
    void turned(Sprite sprite, int frame, Vec3 local, double size, double turn, double alpha) {
        double half = size * spot.turn(new Vec3(0, 1, 0)).y / 2, cos = Math.cos(turn), sin = Math.sin(turn);
        plane(sprite, frame, spot.toWorld(local), cameraRight.scale(cos).add(cameraUp.scale(sin)).scale(half),
                cameraUp.scale(cos).subtract(cameraRight.scale(sin)).scale(half * sprite.height() / sprite.width()), alpha);
    }

    /** 장면 안에 놓인 판. right와 up은 가운데에서 가장자리까지 */
    void panel(Sprite sprite, int frame, Vec3 local, Vec3 right, Vec3 up, double alpha) {
        plane(sprite, frame, spot.toWorld(local), spot.turn(right), spot.turn(up), alpha);
    }

    /** 두 가장자리 사이를 채우는 네모 */
    void strip(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u0, double u1, double alpha) {
        vertex(spot.toWorld(a), u0, 0, alpha);
        vertex(spot.toWorld(b), u1, 0, alpha);
        vertex(spot.toWorld(c), u1, 1, alpha);
        vertex(spot.toWorld(d), u0, 1, alpha);
    }

    Vec3 cameraAt() {
        return spot.toLocal(camera);
    }

    /** 카메라를 보는 판 */
    void billboard(Sprite sprite, int frame, Vec3 local, double size, double alpha) {
        double half = size * spot.turn(new Vec3(0, 1, 0)).y / 2;
        plane(sprite, frame, spot.toWorld(local), cameraRight.scale(half), cameraUp.scale(half * sprite.height() / sprite.width()), alpha);
    }

    /** 똑바로 서서 카메라 쪽으로 도는 판 */
    void standing(Sprite sprite, int frame, Vec3 local, double size, double alpha) {
        double half = size * spot.turn(new Vec3(0, 1, 0)).y / 2;
        Vec3 right = cameraRight.multiply(1, 0, 1).normalize().scale(half);
        plane(sprite, frame, spot.toWorld(local), right, new Vec3(0, half * sprite.height() / sprite.width(), 0), alpha);
    }

    /** 장면 안에서 방향이 정해진 판. yaw가 0이면 앞을 본다. */
    void fixed(Sprite sprite, int frame, Vec3 local, double size, double yaw, double alpha) {
        double radians = Math.toRadians(yaw);
        Vec3 right = spot.turn(new Vec3(Math.cos(radians), 0, -Math.sin(radians)).scale(size / 2));
        Vec3 up = spot.turn(new Vec3(0, size / 2 * sprite.height() / sprite.width(), 0));
        plane(sprite, frame, spot.toWorld(local), right, up, alpha);
    }

    private void plane(Sprite sprite, int frame, Vec3 center, Vec3 right, Vec3 up, double alpha) {
        double u0 = (frame + 0.001) / sprite.frames(), u1 = (frame + 0.999) / sprite.frames();
        vertex(center.subtract(right).add(up), u0, 0.001, alpha);
        vertex(center.subtract(right).subtract(up), u0, 0.999, alpha);
        vertex(center.add(right).subtract(up), u1, 0.999, alpha);
        vertex(center.add(right).add(up), u1, 0.001, alpha);
    }

    /** 세 겹으로 엇갈린 빛기둥 */
    void pillar(Vec3 local, double width, double height, double bottom, double top, double alpha) {
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI / 3;
            Vec3 side = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(width / 2);
            Vec3 up = new Vec3(0, height, 0);
            vertex(spot.toWorld(local.subtract(side).add(up)), 0, top, alpha);
            vertex(spot.toWorld(local.subtract(side)), 0, bottom, alpha);
            vertex(spot.toWorld(local.add(side)), 1, bottom, alpha);
            vertex(spot.toWorld(local.add(side).add(up)), 1, top, alpha);
        }
    }

    /** 두 자리를 잇는, 세 겹으로 엇갈린 빛 */
    void ray(Vec3 start, Vec3 gap, double width, double near, double far, double alpha) {
        Vec3 flat = new Vec3(-gap.z, 0, gap.x).normalize();
        Vec3 upright = flat.cross(gap).normalize();
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI / 3;
            Vec3 side = flat.scale(Math.cos(angle)).add(upright.scale(Math.sin(angle))).scale(width / 2);
            vertex(spot.toWorld(start.subtract(side)), 0, near, alpha);
            vertex(spot.toWorld(start.add(side)), 1, near, alpha);
            vertex(spot.toWorld(start.add(side).add(gap)), 1, far, alpha);
            vertex(spot.toWorld(start.subtract(side).add(gap)), 0, far, alpha);
        }
    }

    // ---- 바닥 그림 ----

    /**
     * 바닥에 눕힌 네모. 블록 한 칸씩 잘라서 그 칸의 높이에 놓는다.
     *
     * @param turn 장면의 앞에서 왼쪽으로 돈 각도
     * @param v0   앞쪽 끝과 뒤쪽 끝의 그림 세로 자리
     */
    void ground(Vec3 local, double turn, double width, double length, double u0, double u1, double v0, double v1, double alpha) {
        double radians = Math.toRadians(turn);
        Vec3 right = spot.turn(new Vec3(Math.cos(radians), 0, -Math.sin(radians)));
        Vec3 back = spot.turn(new Vec3(Math.sin(radians), 0, Math.cos(radians)));
        double unit = right.length();
        ground(spot.toWorld(local), right.scale(1 / unit), back.scale(1 / unit), width * unit / 2, length * unit / 2, u0, u1, v0, v1, alpha);
    }

    private void ground(Vec3 center, Vec3 right, Vec3 back, double halfWidth, double halfLength, double u0, double u1, double v0, double v1, double alpha) {
        if (halfWidth < 0.01 || halfLength < 0.01) return;
        double reachX = Math.abs(right.x) * halfWidth + Math.abs(back.x) * halfLength;
        double reachZ = Math.abs(right.z) * halfWidth + Math.abs(back.z) * halfLength;
        int minX = Mth.floor(center.x - reachX), maxX = Mth.floor(center.x + reachX);
        int minZ = Mth.floor(center.z - reachZ), maxZ = Mth.floor(center.z + reachZ);
        if (maxX - minX > MAX_COLUMNS || maxZ - minZ > MAX_COLUMNS) return;
        double lift = 0.012 + 0.0015 * (layer++ % 40);

        double[][] whole = {corner(center, right, back, -halfWidth, -halfLength), corner(center, right, back, -halfWidth, halfLength),
                corner(center, right, back, halfWidth, halfLength), corner(center, right, back, halfWidth, -halfLength)};
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double floor = floorAt(x, center.y, z);
                if (floor == NO_FLOOR) continue;
                double[][] piece = clip(clip(clip(clip(whole, 0, x, 1), 0, x + 1, -1), 1, z, 1), 1, z + 1, -1);
                for (int i = 1; i + 1 < piece.length; i++) {
                    for (double[] point : new double[][]{piece[0], piece[i], piece[i + 1]}) {
                        double dx = point[0] - center.x, dz = point[1] - center.z;
                        double across = (dx * right.x + dz * right.z) / halfWidth / 2 + 0.5;
                        double along = (dx * back.x + dz * back.z) / halfLength / 2 + 0.5;
                        vertex(point[0], floor + lift, point[1], u0 + (u1 - u0) * across, v0 + (v1 - v0) * along, alpha);
                    }
                }
            }
        }
    }

    /** 바닥에 둥글게 번지는 빛. 자리와 길이는 세계의 것이다. */
    void groundLight(Vec3 world, double radius, int rgb, double strength) {
        tint(rgb, strength);
        beginGlow(SOFT, false, false, VertexFormat.Mode.TRIANGLES);
        ground(world, new Vec3(1, 0, 0), new Vec3(0, 0, 1), radius, radius, 0.001, 0.999, 0.001, 0.999, 1);
        end();
        tint(0xFFFFFF, 1);
    }

    private static double[] corner(Vec3 center, Vec3 right, Vec3 back, double across, double along) {
        return new double[]{center.x + right.x * across + back.x * along, center.z + right.z * across + back.z * along};
    }

    /** 다각형에서 한 축이 edge보다 side쪽인 부분만 남긴다. */
    private static double[][] clip(double[][] shape, int axis, double edge, int side) {
        double[][] kept = new double[shape.length + 1][];
        int count = 0;
        for (int i = 0; i < shape.length; i++) {
            double[] from = shape[i], to = shape[(i + 1) % shape.length];
            double before = (from[axis] - edge) * side, after = (to[axis] - edge) * side;
            if (before >= 0) kept[count++] = from;
            if (before * after < 0) {
                double k = before / (before - after);
                kept[count++] = new double[]{from[0] + (to[0] - from[0]) * k, from[1] + (to[1] - from[1]) * k};
            }
        }
        return Arrays.copyOf(kept, count);
    }

    /** 그 자리의 바닥 높이. 바닥이 없으면 NaN */
    double floorAt(Vec3 world) {
        double floor = floorAt(Mth.floor(world.x), world.y, Mth.floor(world.z));
        return floor == NO_FLOOR ? Double.NaN : floor;
    }

    /** 그 자리에 깔린 블록 */
    BlockState groundAt(Vec3 world) {
        return level.getBlockState(BlockPos.containing(world.x, world.y - 0.01, world.z));
    }

    private double floorAt(int x, double y, int z) {
        return floors.computeIfAbsent(new BlockPos(x, Mth.floor(y + 0.01), z), top -> {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int down = -1; down <= STEP_DOWN; down++) {
                pos.set(x, top.getY() - down, z);
                VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
                if (shape.isEmpty()) continue;
                double height = pos.getY() + shape.max(Direction.Axis.Y);
                return height <= y + STEP_UP ? height : NO_FLOOR;
            }
            return NO_FLOOR;
        });
    }
}
