package levelzombies.client.fx;

import levelzombies.LevelZombies;
import levelzombies.client.Quality;
import levelzombies.net.ShotLook;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Voxels.wrap;

/** 좀비의 화살과 던진 삼지창이 지나온 길을 따라 그리는 꼬리. 모두 한 번에 모아 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ShotTrails {
    /** 기억하는 길의 틱 수. 꼬리보다 길어야 한다. */
    private static final int STEPS = 5;
    /** 서버는 200틱 뒤에 치운다. 그 전에 사라졌으면 무언가를 맞힌 것이다. */
    private static final int OLD = 190;
    /** 멈춘 뒤 꼬리가 다 사라질 때까지의 초 */
    private static final double FADE = 0.2;
    /** 한꺼번에 이보다 많이 날면 꼬리를 성기게 그린다. */
    private static final int CROWD = 10;
    private static final int STILL = 20;
    private static final int MAX_MARKS = 256;

    private static final Map<Integer, Shot> SHOTS = new HashMap<>();
    /** 몹보다 먼저 도착한 알림 */
    private static final Map<Integer, ShotLook> MARKS = new LinkedHashMap<>();
    private static final Voxels EFFECT = new Voxels(0, Double.MAX_VALUE, ShotTrails::drawAll);

    private static final class Shot {
        private final AbstractArrow arrow;
        private ShotLook look;
        /** 틱마다 있던 자리. 가장 새 것이 앞이다. */
        private final List<Vec3> path = new ArrayList<>();
        private Vec3 way;
        private double endedAt = -1;
        /** 벽도 없는데 멈춰 있던 틱 */
        private int still;

        private Shot(AbstractArrow arrow, ShotLook look) {
            this.arrow = arrow;
            this.look = look;
            way = arrow.getDeltaMovement().normalize();
            path.add(arrow.position());
        }
    }

    private ShotTrails() {
    }

    /** 이 화살의 겉모습. 처음 보는 것이면 꼬리를 달기 시작한다. */
    public static ShotLook follow(AbstractArrow arrow, ShotLook usual) {
        Shot shot = SHOTS.get(arrow.getId());
        if (shot == null || shot.arrow != arrow) {
            // 이미 박혀 있던 것에는 꼬리를 달지 않는다.
            if (arrow.isRemoved() || arrow.getDeltaMovement().lengthSqr() < 0.01) return usual;
            shot = new Shot(arrow, usual);
            SHOTS.put(arrow.getId(), shot);
        }
        ShotLook marked = MARKS.remove(arrow.getId());
        if (marked != null) shot.look = marked;
        return shot.look;
    }

    static void mark(int entity, ShotLook look) {
        if (MARKS.size() >= MAX_MARKS) MARKS.remove(MARKS.keySet().iterator().next());
        MARKS.put(entity, look);
    }

    /** 박힌 뒤 부르르 떨리는 각도(라디안) */
    public static float shiver(AbstractArrow arrow) {
        Shot shot = SHOTS.get(arrow.getId());
        if (shot == null || shot.endedAt < 0) return 0;
        double age = EffectScreen.now() - shot.endedAt;
        return (float) (0.17 * Math.sin(age * 62) * Math.exp(-age * 5.5));
    }

    public static boolean isFlying(AbstractArrow arrow) {
        Shot shot = SHOTS.get(arrow.getId());
        return shot != null && shot.endedAt < 0;
    }

    static void clear() {
        SHOTS.clear();
        MARKS.clear();
    }

    /** 맞았는지는 서버가 정한다. 화면에서 먼저 튕기면 같은 편을 지나가는 화살이 뒤로 꺾여 보인다. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide && event.getRayTraceResult() instanceof EntityHitResult && event.getProjectile() instanceof AbstractArrow arrow && isFlying(arrow)) {
            event.setCanceled(true);
        }
    }

    // ---- 움직임 ----

    static void onTick() {
        double now = EffectScreen.now();
        SHOTS.values().removeIf(shot -> {
            // 박힌 화살은 떨림이 멎을 때까지 기억한다.
            if (shot.endedAt >= 0) return now - shot.endedAt > 1.2;
            follow(shot, now);
            return false;
        });
    }

    private static void follow(Shot shot, double now) {
        AbstractArrow arrow = shot.arrow;
        Vec3 at = arrow.position(), last = shot.path.get(0), moved = at.subtract(last);
        if (arrow.isRemoved()) {
            shot.endedAt = now;
            if (arrow.tickCount < OLD) hitBody(shot, now);
            return;
        }
        if (moved.lengthSqr() < 0.01) {
            // 갓 나왔거나 화면이 잠깐 밀린 화살은 공중에서도 한두 틱 멈춰 있다. 앞에 벽이 있어야 박힌 것이다.
            BlockHitResult wall = wallAhead(shot);
            boolean found = wall.getType() != HitResult.Type.MISS;
            if (!found && shot.still++ < STILL) return;
            shot.endedAt = now;
            if (found) hitWall(shot, wall, now);
            return;
        }
        shot.still = 0;
        shot.way = moved.normalize();
        shot.path.add(0, at);
        if (shot.path.size() > STEPS) shot.path.remove(shot.path.size() - 1);
    }

    private static BlockHitResult wallAhead(Shot shot) {
        Vec3 at = shot.path.get(0);
        return shot.arrow.level().clip(new ClipContext(at.subtract(shot.way.scale(0.4)), at.add(shot.way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot.arrow));
    }

    /** 삼지창은 떨어질 때의 장면이 따로 있다. */
    private static void hitWall(Shot shot, BlockHitResult wall, double now) {
        if (shot.look.isTrident()) return;
        BlockPos block = wall.getBlockPos();
        int color = shot.arrow.level().getBlockState(block).getMapColor(shot.arrow.level(), block).col;
        burst(shot, wall.getLocation(), Vec3.atLowerCornerOf(wall.getDirection().getNormal()), color, now);
    }

    /** 서버가 치운 자리는 맞은 몸을 조금 지난 곳이므로, 지나온 길에서 맞은 몸을 찾는다. */
    private static void hitBody(Shot shot, double now) {
        if (shot.look.isTrident()) return;
        Vec3 to = shot.path.get(0).add(shot.way.scale(2)), from = shot.path.get(shot.path.size() - 1);
        Vec3 best = null;
        double most = Double.MAX_VALUE;
        for (LivingEntity body : shot.arrow.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1), body -> body != shot.arrow.getOwner())) {
            AABB box = body.getBoundingBox().inflate(0.3);
            Vec3 touch = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (touch == null) continue;
            // 같은 편인 좀비는 지나쳤을 때가 많다.
            double far = touch.distanceToSqr(from) + (body instanceof Zombie ? 1000 : 0);
            if (far < most) {
                most = far;
                best = touch;
            }
        }
        if (best == null) return;
        shot.path.add(0, best);
        burst(shot, best, shot.way.scale(-1), -1, now);
    }

    /** block이 음수면 몸에 맞은 것이다. */
    private static void burst(Shot shot, Vec3 at, Vec3 out, int block, double now) {
        // 벽에 딱 붙은 자리는 벽 속으로 쳐서 어둡게 그려진다.
        at = at.add(out.scale(0.06));
        EffectScreen.add(new SceneView(new Spot(at, 180, 1), at, shot.arrow.getId(), false, now).weigh(SceneView.Weight.DECOR).add(VoxelScenes.struck(out, shot.look, block)));
    }

    // ---- 그리기 ----

    static boolean isEmpty() {
        return SHOTS.isEmpty();
    }

    /** 가운데를 카메라에 두고 모두 함께 그린다. */
    static void draw(Painter painter, double now) {
        painter.moveTo(new Spot(painter.camera(), 180, 1));
        EFFECT.draw(painter, now);
    }

    private static void drawAll(Voxels v, double now) {
        double full = SHOTS.size() <= CROWD ? 1 : Math.sqrt(CROWD / (double) SHOTS.size());
        for (Shot shot : SHOTS.values()) {
            double shown = shot.endedAt < 0 ? 1 : 1 - (now - shot.endedAt) / FADE;
            if (shown <= 0) continue;
            Road road = new Road(shot, v.painter.camera());
            Tail tail = new Tail(v, road, now + shot.arrow.getId() * 0.37, shot.arrow.getId(), shown, full);
            switch (shot.look) {
                case ARROW -> tail.arrow();
                case FINISHER -> tail.finisher();
                case WATER -> tail.water();
                case STORM -> tail.storm();
                default -> tail.sparks(shot.look);
            }
        }
    }

    /** 지나온 길. back은 화살의 자리에서 뒤로 간 거리(1/16블록)이고, 음수면 앞이다. */
    private static final class Road {
        private final List<Vec3> points = new ArrayList<>();
        private final Vec3 way;
        private double length;

        private Road(Shot shot, Vec3 camera) {
            boolean flying = shot.endedAt < 0;
            Vec3 head = flying ? SceneView.position(shot.arrow, Minecraft.getInstance().getFrameTime()) : shot.path.get(0);
            points.add(head.subtract(camera).scale(16));
            // 지금 보이는 자리는 가장 새 자리와 그 앞자리 사이다.
            for (int i = 1; i < shot.path.size(); i++) points.add(shot.path.get(i).subtract(camera).scale(16));
            for (int i = 1; i < points.size(); i++) length += points.get(i).distanceTo(points.get(i - 1));
            way = shot.way;
        }

        private Vec3 at(double back) {
            if (back <= 0) return points.get(0).subtract(way.scale(back));
            for (int i = 1; i < points.size(); i++) {
                double step = points.get(i).distanceTo(points.get(i - 1));
                if (back <= step && step > 0) return points.get(i - 1).add(points.get(i).subtract(points.get(i - 1)).scale(back / step));
                back -= step;
            }
            return points.get(points.size() - 1);
        }
    }

    /** 꼬리 하나를 놓는다. 거리는 1/16블록, 각도는 라디안이다. */
    private static final class Tail {
        private static final int[] EMBERS = {0xFF8A66, 0xFF4030, 0xC41C2C};
        private static final int[] WATERS = {0xEAFFFF, 0x7CE8F2, 0x32B8DC, 0x2382BD};
        private static final int[] CLOUDS = {0x343A5C, 0x454D76, 0x5A648F, 0x2A2E4A};

        private final Voxels v;
        private final Road road;
        private final double t;
        private final int seed;
        private final double shown;
        private final double full;
        private final Vec3 side;
        private final Vec3 up;
        private final double tilt;
        private final double turn;

        private Tail(Voxels v, Road road, double t, int seed, double shown, double full) {
            this.v = v;
            this.road = road;
            this.t = t;
            this.seed = seed;
            this.shown = shown;
            this.full = full;
            Vec3 way = road.way;
            Vec3 flat = new Vec3(way.z, 0, -way.x);
            side = flat.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : flat.normalize();
            up = way.cross(side);
            tilt = -Math.asin(Mth.clamp(way.y, -1, 1));
            turn = Math.atan2(way.x, way.z);
        }

        private int few(int count) {
            return Math.max(4, (int) (Quality.few(count) * full));
        }

        /** 갓 나온 화살의 꼬리가 쏜 좀비의 뒤까지 뻗지 않게 지나온 만큼만 그린다. */
        private double reach(double length, double start) {
            return Math.max(0, Math.min(length, road.length - start)) * shown;
        }

        private Vec3 off(double back, double angle, double far) {
            return road.at(back).add(side.scale(Math.cos(angle) * far)).add(up.scale(Math.sin(angle) * far));
        }

        private Vec3 loose(int index, double far) {
            return new Vec3(dice(index, seed) - 0.5, dice(index, seed + 3) - 0.5, dice(index, seed + 7) - 0.5).scale(far);
        }

        private void along(Vec3 at, double wide, double length, int color, double roll) {
            v.lit(at, wide, wide, length, color, tilt, turn, roll);
        }

        private void coil(double start, double length, double phase, int[] colors) {
            int count = few(34);
            for (int i = 0; i < count; i++) {
                double k = i / (double) count, w = phase + k * 1.6 * CIRCLE;
                along(off(start + k * length, w, 1.6 + 2.8 * k), 1.35 * (1 - k) + 0.35, length / count * 1.25, colors[Math.min(colors.length - 1, (int) (k * colors.length))], w);
            }
        }

        private void arrow() {
            double start = 11, length = reach(64, start);
            v.halo(road.at(-5), 13, 0xFF5540, 0.4 * shown);
            if (length < 2) return;
            int count = few(16);
            for (int i = 0; i < count; i++) {
                double k = i / (double) count;
                along(road.at(start + k * length * 0.8), 1.1 * (1 - k) + 0.15, length * 0.8 / count * 1.1, k < 0.25 ? 0xFFA080 : 0xFF3A2C, 0);
            }
            coil(start, length, t * 14, EMBERS);
            coil(start, length, t * 14 + Math.PI, EMBERS);
            count = few(18);
            for (int i = 0; i < count; i++) {
                double a = wrap(t * 1.5 + dice(i, seed));
                v.lit(road.at(start + a * length * 1.2).add(loose(i, 7 * (1 + a))).add(0, -a * a * 9, 0), 1.5 * (1 - a), dice(i, 5) > 0.5 ? 0xFFB050 : 0xFF5030, t * 4 + i);
            }
        }

        /** 뒤로 뻗는 번개. 1초에 14번 다시 꺾인다. */
        private void arc(double from, double length, int key, double wild, int steps, double wide, int color) {
            Vec3 last = road.at(from);
            for (int i = 1; i <= steps; i++) {
                double k = i / (double) steps;
                Vec3 next = off(from + k * length, dice(i, key) * CIRCLE, i == steps ? 0 : wild * (0.3 + 0.7 * dice(i, key + 0.5)) / 2);
                v.rod(last, next, wide, color);
                last = next;
            }
        }

        private void finisher() {
            int f = (int) (t * 14);
            v.halo(road.at(-6), 26, 0xFFC020, 0.6 * shown);
            along(road.at(3), 1.7 * shown, 17, 0xFFD840, t * 18);
            along(road.at(-6.5), 2.3 * shown, 4, 0xFFF2A0, t * 18);
            double length = reach(72, 0);
            if (length < 4) return;
            arc(-4, length + 4, f, 11, 9, 0.7, 0xFFF4B0);
            arc(0, length * 0.75, f + 50, 17, 9, 0.5, 0xFFC828);
            arc(0, length * 0.85, f + 90, 15, 9, 0.4, 0x9FD8FF);
            for (int i = 0; i < few(4); i++) {
                double back = 8 + dice(f, i + 9) * length * 0.6, angle = dice(f, i) * CIRCLE;
                v.rod(road.at(back), off(back + 4, angle, 8), 0.5, 0xFFE060);
                v.rod(off(back + 4, angle, 8), off(back + 9, angle + 0.5, 13), 0.4, 0xFFE060);
            }
            for (int j = 0; j < 2; j++) {
                double k = wrap(t * 2 + j * 0.5);
                int count = few(14);
                for (int i = 0; i < count && k * 40 < length; i++) along(off(k * 40 - 6, i * CIRCLE / count + f, 3 + k * 9), 1.5 * (1 - k), 0.9, 0xFFD23C, i);
            }
        }

        private void sparks(ShotLook look) {
            int pale = VoxelScenes.pale(look), deep = VoxelScenes.deep(look);
            v.lit(road.at(-6.5), 2.4 * shown, pale, t * 9);
            v.halo(road.at(-5), 14, deep, 0.5 * shown);
            double length = reach(64, 0);
            if (length < 2) return;
            int count = few(30), beat = (int) (t * 16);
            for (int i = 0; i < count; i++) {
                double k = i / (double) count, flicker = dice(i, beat + seed);
                v.lit(road.at(k * length).add(loose(i, 7 * k)).add(0, -7 * k * k, 0), (2.5 * (1 - k) + 0.4) * (0.6 + 0.6 * flicker), flicker > 0.72 ? 0xFFFFFF : k < 0.3 ? pale : deep, i);
            }
        }

        private void water() {
            double start = -8, length = reach(84, 0);
            int count = few(20);
            for (int i = 0; i < count; i++) {
                double a = i * CIRCLE / count + t * 2.7, part = wrap(t * 2.6 + dice(i, 1) * 0.3);
                v.box(off(-14 + part * 22, a, 5 + part * 8), 2.1 * (1 - part) * shown, i % 3 > 0 ? 0xAAF4F8 : 0xFFFFFF, a);
            }
            if (length < 2) return;
            count = few(42);
            for (int j = 0; j < 3; j++) {
                for (int i = 0; i < count; i++) {
                    double k = i / (double) count, w = t * 9 + j * CIRCLE / 3 + k * 9, size = (3.3 * (1 - k) + 0.5) * (1 + 0.25 * Math.sin(i * 1.7 + t * 20));
                    Vec3 at = off(start + k * length, w, 3.4 + 5.6 * k + 0.8 * Math.sin(k * 14 - t * 12));
                    int color = WATERS[Math.min(3, (int) (k * 4 + 0.4 * dice(i, j)))];
                    if (i % 4 == 0) along(at, size * 0.8, length / count * 1.4, color, w);
                    else v.box(at, size, size * 0.8, length / count * 1.4, color, tilt, turn, w);
                }
            }
            count = few(26);
            for (int i = 0; i < count; i++) {
                double a = wrap(t * 1.3 + dice(i, 2));
                v.box(road.at(8 + a * length * 0.8).add(loose(i, 20)).add(0, -a * a * 30, 0), 2.3 * (1 - a * 0.8), i % 4 > 0 ? 0x4CC8E6 : 0xE8FFFF, i + a * 6);
            }
        }

        private void storm() {
            int f = (int) (t * 13);
            v.halo(road.at(-12), 22, 0xFFE040, 0.45 * shown);
            double length = reach(84, 0);
            if (length < 6) return;
            int count = few(40);
            for (int i = 0; i < count; i++) {
                double a = wrap(t * 1.1 + i / (double) count), size = (2 + 3.6 * Math.min(1, a * 2.2)) * (1 - a * a * a) * (0.7 + 0.5 * dice(i, 3)) * shown;
                Vec3 at = off(20 + a * Math.max(0, length - 20), i * 2.4, (3 + 8 * a) * (0.5 + 0.6 * dice(i, 2)));
                if (dice(f, i) > 0.94) v.lit(at, size, 0xFFF0A0, i);
                else v.box(at, size, size * 0.8, size * 1.3, CLOUDS[i % 4], 0, i, 0);
            }
            for (int i = 0; i < 3; i++) arc(-12, length * 0.8 + 12, f + i * 31, 12, 9, 0.55, i == 1 ? 0xFFF6C0 : 0xFFD030);
            if (f % 3 == 0) {
                Vec3 from = road.at(length * 0.4), last = from;
                for (int i = 1; i < 6; i++) {
                    Vec3 next = from.add((dice(f, i) - 0.5) * 12, -i * 5, (dice(f, i + 9) - 0.5) * 12);
                    v.rod(last, next, 0.8, 0xFFF0A0);
                    last = next;
                }
            }
            count = few(16);
            for (int i = 0; i < count; i++) {
                double a = wrap(t * 2 + dice(i, 6));
                v.lit(road.at(a * length).add(loose(i, 26 * a)), 1.5 * (1 - a), i % 3 > 0 ? 0xFFE050 : 0x9FD8FF, i);
            }
        }
    }
}
