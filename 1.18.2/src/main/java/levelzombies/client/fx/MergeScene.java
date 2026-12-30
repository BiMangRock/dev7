package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.Quality;
import levelzombies.client.fx.Solid.Kind;
import levelzombies.client.mob.Merge;
import levelzombies.client.mob.Models;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.Mutant;
import levelzombies.lord.Rise;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.mob.Wobble.TAU;
import static levelzombies.client.mob.Wobble.around;
import static levelzombies.client.mob.Wobble.bump;
import static levelzombies.client.mob.Wobble.dice;
import static levelzombies.client.mob.Wobble.drift;
import static levelzombies.client.mob.Wobble.lin;
import static levelzombies.client.mob.Wobble.mix;
import static levelzombies.client.mob.Wobble.ramp;

/**
 * 좀비들이 모여 망자의 군주로 합쳐지는 장면. 길이는 1/16블록, 시간은 모이기 시작한 뒤의 초다.
 * 모이는 좀비는 진짜 몹을 그 자리에서 옮겨 그리므로, 보이는 곳 가까이를 때리면 맞는다. 바닥은 실제로 파이지 않는다.
 */
final class MergeScene extends Effect {
    private static final double GATHER = Merge.GATHER;
    /** 다 모였는데도 괴물이 나타나지 않으면 실패한 것으로 본다. */
    private static final double PATIENCE = 0.35;
    /** 실패한 더미와 손이 사라지고 떠 있던 좀비가 떨어지는 시간 */
    private static final double BREAK = 0.5;
    private static final double END = GATHER + 3;
    private static final double NEVER = 1e6;

    private static final int[] SOIL = {0xFFFFFF, 0xE6DCD2, 0xD0C4B8};
    private static final int[] BONE = {0xF4F1E4, 0xD2CDB8, 0xC4BCA4};
    private static final int[] GORE = {0x742A3C, 0x9A4250, 0x4E1A2C, 0x5F8A4E};
    private static final int[] RAGS = {0x176A70, 0x6F2136, 0x69452F, 0x34337A};
    private static final int[] CRUST = {0x6E675E, 0x8C8478, 0x742A3C, 0x9A4250, 0x4E1A2C, 0x5F8A4E};
    private static final int[] DUST = {0x8A7670, 0x9C8880, 0x746260};
    /** 무덤의 가운데가 들썩이는 때 */
    private static final double[] THUMPS = {2.42, 2.62, 2.78, 2.9};

    /** 모이는 좀비마다 기억하는 것 */
    private static final class Member {
        private final int id;
        private final int index;
        /** 가운데에서 본 쪽. 가운데에 거의 다 오면 더 바꾸지 않는다. */
        private double angle;
        private boolean seen;

        private Member(int id, int index) {
            this.id = id;
            this.index = index;
        }
    }

    /** 진짜 좀비를 옮겨 그리는 자리와 기울기(라디안). hidden이면 그리지 않는다. */
    private record Look(Vec3 at, double yaw, double pitch, double roll, boolean hidden) {
        private static Look hide() {
            return new Look(Vec3.ZERO, 0, 0, 0, true);
        }
    }

    /** 지금 장면에 모이고 있는 좀비들 */
    private static final Map<Integer, MergeScene> GATHERING = new HashMap<>();

    private final SceneView view;
    private final double start = EffectScreen.now();
    private final Rise rise;
    /** 부르는 네크로맨서. 없으면 -1 */
    private final int owner;
    private final Vec3 origin;
    private final Member[] members;
    /** 모인 수로 정한 모습. 나타나면 진짜 모습으로 바뀐다. */
    private Form form;
    @Nullable
    private DeadLord lord;
    /** 실패한 시각 */
    private double broken = NEVER;

    private Painter painter;
    private Solid solid;
    /** 나타난 뒤의 시각. 나타나기 전에는 0보다 작다. */
    private double k;

    MergeScene(SceneView view, Show show) {
        this.view = view;
        rise = Rise.values()[Math.max(0, Math.min(Rise.values().length - 1, Math.round(show.number())))];
        owner = show.target();
        origin = show.origin();
        List<Vec3> ids = show.places();
        members = new Member[ids.size()];
        GATHERING.values().removeIf(scene -> scene.time() > scene.to);
        for (int i = 0; i < members.length; i++) {
            members[i] = new Member((int) ids.get(i).x, i);
            GATHERING.put(members[i].id, this);
        }
        form = Form.values()[Math.max(0, Math.min(Form.values().length, members.length / Form.STEP) - 1)];
        to = END;
    }

    /** 부르던 네크로맨서가 끊기거나 죽으면 실패로 끝난다. */
    static void stop(int source) {
        for (MergeScene scene : List.copyOf(GATHERING.values())) if (scene.owner == source) scene.fail(scene.time());
    }

    static void clear() {
        GATHERING.clear();
    }

    private double time() {
        return EffectScreen.now() - start;
    }

    private void fail(double t) {
        if (lord != null || broken < t || t > GATHER + 1) return;
        broken = t;
        to = t + 1.4;
    }

    /** 이 장면이 어디까지 왔는지 살핀다. */
    private void watch(double t) {
        if (lord == null && t > GATHER - 0.4) {
            List<DeadLord> found = Minecraft.getInstance().level.getEntitiesOfClass(DeadLord.class, AABB.ofSize(origin, 8, 8, 8), one -> one.rise() == rise && one.tickCount < 30);
            if (!found.isEmpty()) {
                lord = found.get(0);
                form = lord.form();
            }
        }
        if (lord == null && t < GATHER && owner >= 0) {
            Entity caster = Minecraft.getInstance().level.getEntity(owner);
            if (caster == null || !caster.isAlive()) fail(t);
        }
        if (lord == null && t > GATHER + PATIENCE) fail(t);
        k = lord == null ? Math.min(t - GATHER, -0.001) : lord.isRemoved() ? t - GATHER : (lord.tickCount + Minecraft.getInstance().getFrameTime()) / 20;
    }

    /** 실패한 뒤 무너진 정도 (0~1) */
    private double fallen(double t) {
        return ramp(broken, broken + BREAK, t);
    }

    // ---- 모이는 좀비 ----

    @Nullable
    private Vec3 place(Member member, @Nullable Entity zombie) {
        if (zombie == null || !zombie.isAlive()) return null;
        Vec3 at = view.local(SceneView.position(zombie, Minecraft.getInstance().getFrameTime()));
        if (!member.seen || Math.hypot(at.x, at.z) > 9 && !isLifted(member)) member.angle = Math.atan2(at.x, -at.z);
        member.seen = true;
        return at;
    }

    private boolean isLifted(Member member) {
        return rise == Rise.STORM && time() > liftedAt(member);
    }

    @Nullable
    private Look look(Member member, Entity zombie, double t) {
        Vec3 at = place(member, zombie);
        if (at == null) return null;
        Look look = switch (rise) {
            case HEAP -> climbing(member, at, t);
            case GRAVE -> dragged(member, at, t);
            case STORM -> floating(member, at, t);
        };
        if (t < broken || look == null) return look;
        // 실패하면 하던 자세에서 제자리로 떨어진다.
        double left = 1 - fallen(t);
        if (look.hidden) return left > 0.6 && rise != Rise.STORM ? look : new Look(new Vec3(0, rise == Rise.GRAVE ? -50 * left : 0, 0), 0, 0, 0, false);
        return new Look(look.at.scale(left), look.yaw, look.pitch * left, look.roll * left, false);
    }

    /** 더미로 달려들어 서로 밟고 기어오르다가 파묻힌다. */
    private Look climbing(Member m, Vec3 at, double t) {
        double now = Math.min(t, broken), late = m.index / (double) members.length, radius = Merge.heapRadius(form), high = Merge.heapHeight(form), foot = radius * (0.55 + 0.45 * late);
        double r = Math.hypot(at.x, at.z), up = lin(0, foot * 0.8, foot + 3 - r) * ramp(0.5, 1, now), yaw = -m.angle + Math.PI, sunk = ramp(2.35, 2.95, now);
        if (sunk >= 1) return Look.hide();
        if (up <= 0) {
            // 몇은 고꾸라졌다가 네발로 기어간다.
            double trip = dice(m.index, 94) < 0.34 ? bump(0.42, 0.5, 0.68, 0.8, lin(0.2, 1.6, now)) : 0;
            return new Look(new Vec3(0, 1.5 * trip, 0), yaw, -0.28 * ramp(0, 0.4, now) - 1.05 * trip, 0.16 * Math.sin(t * 11 + m.index), false);
        }
        double lift = mix(0.12, 0.86, late) * (0.7 + 0.3 * dice(m.index, 95)), g = lift * (1 - (1 - up) * (1 - up));
        double w = m.angle + (dice(m.index, 96) - 0.5) * 1.1 * up, far = (foot * (1 - g * 0.78) + 3) * (1 - 0.6 * sunk), y = high * Math.sin(g * Math.PI / 2) * 0.8 - 20 * sunk;
        double slope = mix(-0.28, -1.12, Math.min(1, up * 1.4)) + 0.35 * g, jolt = 1.1 * drift(m.index + 60, t * 8) * (1 - sunk);
        return new Look(around(w, far, y).add(jolt, 0, jolt).subtract(at.x, 0, at.z), yaw, slope, 0.5 * (dice(m.index, 97) - 0.5) + 0.12 * Math.sin(t * 9 + m.index), false);
    }

    private double grabbed(Member m) {
        return Rise.grabbedAt(m.index, members.length);
    }

    /** 뼈 손에 붙잡혀 버둥거리다가 땅속으로 끌려간다. */
    private Look dragged(Member m, Vec3 at, double t) {
        double a = Math.min(t, broken) - grabbed(m), grip = ramp(0.2, 0.34, a), pull = ramp(0.62, 1.02, a);
        if (a > 1.05) return Look.hide();
        double wobble = grip * (1 - pull) * Math.sin(t * 22 + m.index) * 0.09, yaw = -m.angle + Math.PI;
        return new Look(new Vec3(0, 7 * bump(0.32, 0.46, 0.54, 0.72, a) - 58 * pull * pull, 0), yaw, 0.35 * bump(0.3, 0.5, 0.6, 0.9, a) + wobble, wobble * 2, false);
    }

    private double liftedAt(Member m) {
        return 0.55 + 0.75 * dice(m.index, 203) * (members.length > 3 ? 1 : 0.6);
    }

    /** 회오리에 떠올라 몇 바퀴 돈다. 뜯기기 시작하면 진짜 몸 대신 조각을 그린다. */
    private Look floating(Member m, Vec3 at, double t) {
        double now = Math.min(t, broken), lifted = liftedAt(m), a = now - lifted, up = ramp(0, 0.95, a);
        double lean = 0.42 * ramp(0.2, lifted, now) * (1 - up);
        if (a <= 0) return new Look(Vec3.ZERO, -m.angle + Math.PI, lean, 0, false);
        if (a > 0.85) return Look.hide();
        return new Look(floatingAt(m, at, now).subtract(at), -m.angle + Math.PI, lean + up * 1.9 * Math.sin(a * 2.4 + m.index), up * Math.sin(a * 3 + m.index * 2), false);
    }

    private Vec3 floatingAt(Member m, Vec3 at, double t) {
        double a = t - liftedAt(m), up = ramp(0, 0.95, a), r = Math.hypot(at.x, at.z);
        return around(m.angle + 1.5 * a * a, mix(r, 24 + form.most(), up), at.y + (Merge.stormHeight(form) * 0.3 + 18 * dice(m.index, 205)) * up + 2 * Math.sin(t * 4 + m.index) * up);
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double t) {
        this.painter = painter;
        watch(t);
        solid = painter.solids();
        // 길이의 단위는 블록이다.
        if (!solid.begin(Vec3.ZERO, 0, 32, 0)) solid = null;
        switch (rise) {
            case HEAP -> heap(t);
            case GRAVE -> grave(t);
            case STORM -> storm(t);
        }
        if (lord != null && lord.mutant() != Mutant.NONE) wrong();
        if (solid != null) solid.end();
    }

    private interface Drawing {
        void draw(PoseStack pose, MultiBufferSource buffers, int light);
    }

    private void model(Vec3 at, double yaw, double pitch, double roll, double wide, double high, Drawing drawing) {
        PoseStack pose = painter.poseAt(at);
        pose.mulPose(Vector3f.YP.rotation((float) yaw));
        pose.mulPose(Vector3f.XP.rotation((float) pitch));
        pose.mulPose(Vector3f.ZP.rotation((float) roll));
        pose.scale((float) wide, (float) high, (float) wide);
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        drawing.draw(pose, buffers, painter.lightAt(new Vec3(at.x, Math.max(0, at.y), at.z)));
        buffers.endBatch();
        Painter.setUp();
    }

    private void box(Kind kind, Vec3 at, double pitch, double yaw, double roll, double wide, double high, double deep, int color) {
        solid.box(kind, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, pitch, yaw, roll);
    }

    /** 사방으로 튀는 조각 */
    private void burst(Kind kind, Vec3 from, double a, int count, int[] colors, double far, double life, double size, double up, int seed) {
        if (solid == null || a <= 0 || a >= life) return;
        double p = a / life;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double q = TAU * dice(i, seed + 1), r = far * (0.3 + 0.7 * dice(i, seed + 2)) * (1 - (1 - p) * (1 - p)), z = size * (0.5 + 0.8 * dice(i, seed + 4)) * (1 - p * p);
            double y = Math.max(z * 0.4, from.y + up * (0.4 + 1.2 * dice(i, seed + 3)) * a * 2.2 - 95 * a * a);
            box(kind, new Vec3(from.x + Math.sin(q) * r, y, from.z + Math.cos(q) * r), a * 7 + i, q, a * 5, z, z * (0.6 + 0.8 * dice(i, seed + 5)), z, colors[i % colors.length]);
        }
    }

    /** 뭉게뭉게 밀려나는 먼지 */
    private void dust(Vec3 from, double a, int count, double far, double life, int seed) {
        if (solid == null || a <= 0 || a >= life) return;
        double p = a / life;
        count = (int) (count * 1.6);
        for (int i = 0; i < count; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double q = i * TAU / count + 0.5 * dice(i, seed), r = far * (0.4 + 0.65 * dice(i, seed + 1)) * (1 - Math.pow(1 - p, 2.4)), size = dice(i, seed + 2);
            double z = (1.8 + 3.2 * size * size) * Math.sin(Math.PI * Math.min(1, 0.25 + p * 0.75));
            if (z > 0.4) box(Kind.STONE, new Vec3(from.x + Math.sin(q) * r, z * 0.4 + 5 * p * dice(i, seed + 3), from.z + Math.cos(q) * r), 0, q + a, 0, z, z * 0.8, z, DUST[i % 3]);
        }
    }

    /** 울부짖음에 밀려나는 먼지 */
    private void roar(double a, double far) {
        dust(Vec3.ZERO, a, 34, far * 1.9, 0.9, 60);
        dust(Vec3.ZERO, a - 0.28, 26, far * 1.7, 0.9, 70);
    }

    /** 돌연변이가 태어나면 보랏빛 조각이 섞여 튄다. */
    private void wrong() {
        for (int i = 0; i < 3; i++) burst(Kind.GLOW, new Vec3(0, 10 + 14 * i, 0), k - 0.3 - i * 0.35, 16, Solids.colors("purple"), 46, 0.8, 2.6, 26, 300 + i * 9);
    }

    // ---- 1. 시체 더미 ----

    private void heap(double t) {
        double now = Math.min(t, broken), radius = Merge.heapRadius(form), high = Merge.heapHeight(form), size = Merge.heapSize(form), broke = fallen(t);
        double full = lin(0.75, 2.35, now), hard = ramp(2.4, 2.85, now), cut = Math.max(ramp(0.56, 0.98, k), ramp(broken + 0.15, broken + 1, t));
        double shake = 0.9 * bump(-0.32, -0.1, 0.4, 0.6, k) * Math.sin(t * 70);
        if (now > 0.75 && cut < 1) {
            double hump = 1 + 0.05 * Math.sin(t * 9) * (1 - hard) * full + 0.09 * bump(-0.12, 0, 0.02, 0.2, k);
            double wide = size * hump * (1 + 0.35 * broke), tall = size * (2 - hump) * (1 + 0.12 * bump(-0.08, 0.02, 0.1, 0.3, k)) * (1 - 0.6 * broke);
            Merge.heap(Models.get(Merge.heapModel(form)), form, t, full, hard, ramp(0.3, 0.58, k));
            model(new Vec3(shake, 0, 0), 0, 0, 0, wide, tall, (pose, buffers, light) -> Merge.drawHeap(form, hard, cut, pose, buffers, light));
        }
        for (Member m : members) {
            // 더미에 매달리는 순간 흙과 천 조각이 튄다.
            double at = mix(0.8, 2.1, m.index / (double) members.length);
            if (now - at < 0.5) burst(Kind.SMOOTH, around(m.angle, radius * 0.7, 8 + high * 0.3), now - at, 5, m.index % 2 == 0 ? GORE : RAGS, 16, 0.5, 1.9, 10, m.index * 5);
        }
        if (now < 2.5) dust(Vec3.ZERO, 0.25 + 0.6 * (now * 1.4 % 1), 12, radius * 1.8 * full + 6, 1, (int) (now * 1.4) * 9);
        // 세 번에 걸쳐 금이 가고 터진다.
        double chunk = radius > 24 ? 4 : 3;
        burst(Kind.STONE, new Vec3(radius * 0.4, high * 0.8, 0), k, 26, CRUST, radius * 1.5, 0.9, chunk, 26, 0);
        burst(Kind.STONE, new Vec3(-radius * 0.4, high * 0.8, 0), k - 0.32, 26, CRUST, radius * 2, 0.9, chunk, 26, 40);
        burst(Kind.STONE, new Vec3(0, high * 0.8, 0), k - 0.56, 56, CRUST, radius * 2.5, 0.9, chunk, 26, 80);
        burst(Kind.STONE, new Vec3(0, high * 0.4, 0), t - broken, 40, CRUST, radius * 1.6, 0.9, chunk, 12, 120);
        dust(Vec3.ZERO, k - 0.58, 34, radius * 3, 1.1, 60);
        dust(Vec3.ZERO, t - broken - 0.1, 26, radius * 2.4, 1, 65);
        roar(k - 1.5, radius + 18);
    }

    // ---- 2. 무덤에서 끌려가기 ----

    private void grave(double t) {
        double wild = new double[]{30, 36, 44, 54}[form.ordinal()], now = Math.min(t, broken), broke = fallen(t);
        for (Member m : members) {
            Entity zombie = Minecraft.getInstance().level.getEntity(m.id);
            Vec3 at = place(m, zombie);
            if (at != null) graves.put(m.id, at);
            else if (now < grabbed(m) || now < GATHER && now < grabbed(m) + 1) continue; // 붙잡히기 전에 죽었다.
            else at = graves.get(m.id);
            if (at != null) hand(m, new Vec3(at.x, at.y, at.z), t, now, broke);
        }
        if (solid == null) return;
        middle(t, now, wild * 0.85, broke);
        if (k < 0) return;
        burst(Kind.DIRT, new Vec3(0, 2, 0), k, 90, SOIL, wild * 2, 1.25, Math.min(5.5, wild / 9), 46, 5);
        burst(Kind.SMOOTH, new Vec3(0, 2, 0), k, 24, BONE, wild * 1.7, 1.2, 3, 50, 6);
        dust(Vec3.ZERO, k, 40, wild * 2.3, 1.2, 7);
        clods(wild);
        roar(k - 1.55, wild + 8);
    }

    /** 끌려간 자리. 좀비가 사라진 뒤에도 흙더미가 남는다. */
    private final Map<Integer, Vec3> graves = new HashMap<>();

    private void hand(Member m, Vec3 at, double t, double now, double broke) {
        int i = m.index;
        double a = now - grabbed(m), grip = ramp(0.2, 0.34, a) * (1 - broke), pull = ramp(0.62, 1.02, a), out = 1 - Math.pow(1 - lin(0, 0.2, a), 3), yaw = -m.angle + Math.PI;
        double y = mix(-38, 5, out * (1 - broke)) + 7 * bump(0.32, 0.46, 0.54, 0.72, a) - 58 * pull * pull, wobble = grip * (1 - pull) * Math.sin(t * 22 + i) * 0.09;
        if (a > 0 && a < 1.1 && broke < 1) {
            Merge.hand(Models.get("bonehand"), t, out, grip);
            model(new Vec3(at.x + Math.sin(yaw) * 5.4, at.y + y, at.z + Math.cos(yaw) * 5.4), yaw + wobble, -0.12 * (1 - grip) + wobble, wobble, 1.12, 1.12,
                    (pose, buffers, light) -> Models.render("bonehand", pose, buffers, light));
        }
        if (solid == null) return;
        burst(Kind.DIRT, at.add(0, 1, 0), a, 18, SOIL, 24, 0.75, 3, 28, i * 7);
        burst(Kind.DIRT, at.add(0, 1, 0), a - 0.72, 14, SOIL, 18, 0.7, 2.6, 20, i * 7 + 3);
        dust(at, a, 7, 20, 0.8, i);
        dust(at, a - 0.75, 9, 24, 0.9, i + 4);
        double left = ramp(0.8, 1.05, a) * (1 - ramp(0.2, 0.7, k)) * (1 - broke);
        for (int j = 0; j < 9 && left > 0.03; j++) {
            double w = j * 2.4, far = 8.5 * Math.sqrt(dice(j, i)), high = (2 + 2.4 * dice(j, i + 9)) * left;
            box(Kind.DIRT, at.add(Math.sin(w) * far, high * 0.3, Math.cos(w) * far), 0.4 * dice(j, 3), w, 0.4 * dice(j, 4), 5 + 3 * dice(j, 5), high, 5 + 2 * dice(j, 6), SOIL[j % 3]);
        }
    }

    /** 잠깐 조용하다가 가운데 땅이 안에서부터 들썩인다. */
    private void middle(double t, double now, double far, double broke) {
        double thump = 0;
        for (int i = 0; i < THUMPS.length; i++) {
            thump = Math.max(thump, bump(0, 0.04, 0.05, 0.15, now - THUMPS[i]) * (0.4 + 0.2 * i));
            dust(Vec3.ZERO, now - THUMPS[i], 9 + 4 * i, far * 1.3, 0.5, i * 5);
        }
        double flat = Math.max(ramp(-0.02, 0.25, k), broke), heal = (1 - ramp(1.9, 2.7, k)) * (1 - ramp(broken + 0.4, broken + 1.2, t));
        if (now < 2.38 || heal < 0.02) return;
        for (int i = 0; i < 70; i++) {
            double u = Math.sqrt((i + 0.5) / 70), w = i * 2.4, r = far * u, g = ramp(2.4 + 0.5 * u, 2.6 + 0.45 * u, now), wide = (6 + 7 * dice(i, 230)) * g * (1 + 0.5 * flat);
            if (g < 0.03) continue;
            double high = (3 + 3 * dice(i, 231)) * g, y = ((9 * (1 - u * u) * ramp(2.4, 3, now) + 9 * thump * (1 - u * 0.7)) * (1 - flat) - 2.5 * (1 - heal)) * g, tilt = (0.5 + 1.2 * thump) * g;
            box(i % 4 == 0 ? Kind.TURF : Kind.DIRT, new Vec3(Math.sin(w) * r, y - high * 0.3, Math.cos(w) * r), (dice(i, 232) - 0.5) * tilt, w + dice(i, 233), (dice(i, 234) - 0.5) * tilt,
                    wide, Math.max(0.5, high + y * 0.5), wide * 0.8, SOIL[i % 3]);
        }
    }

    /** 터져 나온 큰 흙덩이가 포물선을 그리며 떨어져 구른다. */
    private void clods(double wild) {
        double g = 1 - ramp(1.7, 2.3, k);
        for (int j = 0; j < 16 && g > 0; j++) {
            double w = j * TAU / 16 + dice(j, 1), life = 0.5 + 0.5 * dice(j, 2), u = Math.min(1, k / life), r = wild * (0.6 + (0.75 + 0.7 * dice(j, 3)) * u);
            double s = (7 + 6 * dice(j, 4)) * Math.min(1, Math.pow(wild / 46, 1.3)) * g;
            box(j % 5 == 0 ? Kind.TURF : Kind.DIRT, new Vec3(Math.sin(w) * r, s * 0.12 + 160 * life * u * (1 - u), Math.cos(w) * r), u * (4 + 4 * dice(j, 5)), w, u * 3, s, s, s * 0.85, SOIL[j % 3]);
        }
    }

    // ---- 3. 뼈와 살의 폭풍 ----

    private void storm(double t) {
        double now = Math.min(t, broken), broke = fallen(t), high = Merge.stormHeight(form);
        for (Member m : members) {
            Entity zombie = Minecraft.getInstance().level.getEntity(m.id);
            Vec3 at = place(m, zombie);
            double a = now - liftedAt(m), gone = Math.max(ramp(2.55 + 0.35 * dice(m.index, 204), 3.05, now), broke);
            if (at == null || a < 0.85 || gone >= 1) continue;
            int i = m.index;
            double up = ramp(0, 0.95, a), tear = lin(0.85, 1.75, a);
            Vec3 spot = floatingAt(m, at, now);
            String name = "zom" + i % 4;
            Merge.torn(Models.get(name), t, i * 31, spot, Merge.turn(up * 1.9 * Math.sin(a * 2.4 + i), -m.angle + Math.PI, up * Math.sin(a * 3 + i * 2)), tear,
                    limb -> Merge.whirl(form, i * 6 + (int) limb, now, 1), t * 5 + i);
            model(Vec3.ZERO, 0, 0, 0, 1, 1, (pose, buffers, light) -> Merge.drawTorn(name, ramp(0.25, 0.8, tear), gone, pose, buffers, light));
            burst(Kind.SMOOTH, spot.add(0, 14, 0), a - 0.85, 18, GORE, 30, 0.7, 2.4, 14, i * 9);
        }
        if (solid == null) return;
        scraps(t, now, broke);
        double wind = ramp(0.1, 1.2, now) * (1 - ramp(0.55, 1.05, k)) * (1 - broke), n = form.most(), tight = mix(1, 0.62, ramp(2, 3.1, now));
        for (int i = 0; i < 64 && wind > 0.03; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double u = (t * (0.55 + 0.3 * dice(i, 220)) + dice(i, 221)) % 1, w = i * 2.4 + Merge.spun(now) * 1.7 - u * 2.2;
            double r = (20 + n * 2 + 26 * u * u + 16 * Math.pow(1 - u, 3)) * tight, z = (2 + 3.4 * dice(i, 222)) * Math.sin(u * Math.PI) * wind;
            if (z > 0.4) box(Kind.STONE, around(w, r, 2 + high * 1.1 * u), 0, w, 0, z, z * 0.8, z, DUST[i % 3]);
        }
        for (int i = 0; i < 5; i++) burst(Kind.SMOOTH, new Vec3(0, high * (0.18 + 0.2 * i), 0), k - 0.78 - i * 0.13, 9, GORE, 24 + n, 0.6, 2.4, 10, i * 17);
        roar(k - 1.7, new double[]{36, 42, 50, 60}[form.ordinal()]);
    }

    /** 휘도는 뼛조각, 살점, 옷 조각 */
    private void scraps(double t, double now, double broke) {
        int count = 70 + form.most() * 14;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double born = 0.5 + 1.7 * dice(i, 210), fade = 0.75 * dice(i, 211), g = ramp(born, born + 0.4, now) * (1 - ramp(0.1 + fade, 0.35 + fade, k)) * (1 - broke);
            if (g < 0.04) continue;
            Vec3 p = Merge.whirl(form, i + 300, now, 0.85 + 0.5 * dice(i, 212));
            double home = ramp(0, 0.9, k), kind = dice(i, 213), size = 2 + 5 * dice(i, 214) * dice(i, 214), pitch = t * 3 + i, yaw = Merge.spun(now) * 1.4 + i, roll = t * 2 + i * 2;
            p = mix(p, new Vec3(p.x * 0.25, p.y * 0.9, p.z * 0.25), home).add(0, -p.y * broke, 0);
            if (kind < 0.42) box(Kind.SMOOTH, p, pitch, yaw, roll, 1.1 * g, (size + 1.6) * g, 1.1 * g, BONE[i % 3]);
            else if (kind < 0.8) box(Kind.SMOOTH, p, pitch, yaw, roll, size * 0.5 * g, size * 0.75 * g, 0.9 * g, GORE[i % 4]);
            else box(Kind.SMOOTH, p, pitch, yaw, roll, size * 0.9 * g, size * 0.6 * g, 0.35 * g, RAGS[i % 4]);
        }
    }

    // ---- 진짜 좀비를 옮겨 그리기 ----

    /** 왕좌로 뛰어오르는 데 걸리는 틱 */
    private static final float LEAP_TICKS = 12;

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
    static final class Hook {
        /** 옮긴 채로 그리고 있는 몹 */
        @Nullable
        private static LivingEntity moved;

        private Hook() {
        }

        // 몸을 키우는 것보다 먼저 옮기고, 키운 것을 되돌린 다음에 되돌린다.
        @SubscribeEvent(priority = EventPriority.LOW)
        public static void before(RenderLivingEvent.Pre<?, ?> event) {
            LivingEntity entity = event.getEntity();
            Look look = entity.getVehicle() instanceof DeadLord lord ? leap(lord, entity, event.getPartialTick()) : lookOf(entity);
            if (look == null) return;
            if (look.hidden) {
                event.setCanceled(true);
                return;
            }
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(look.at.x / 16, look.at.y / 16, look.at.z / 16);
            pose.mulPose(Vector3f.YP.rotation((float) look.yaw));
            pose.mulPose(Vector3f.XP.rotation((float) look.pitch));
            pose.mulPose(Vector3f.ZP.rotation((float) look.roll));
            pose.mulPose(Vector3f.YP.rotation((float) -look.yaw));
            moved = entity;
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public static void after(RenderLivingEvent.Post<?, ?> event) {
            if (moved != event.getEntity()) return;
            moved = null;
            event.getPoseStack().popPose();
        }

        @Nullable
        private static Look lookOf(LivingEntity entity) {
            if (GATHERING.isEmpty()) return null;
            // 말은 탄 좀비와 함께 움직인다.
            Entity rider = entity.getFirstPassenger();
            MergeScene scene = GATHERING.get(entity.getId());
            Entity body = entity;
            if (scene == null && rider != null) {
                scene = GATHERING.get(rider.getId());
                body = rider;
            }
            if (scene == null) return null;
            double t = scene.time();
            // 합쳐지지 못하고 남은 좀비는 원래대로 보인다.
            if (t > scene.to || scene.lord != null && scene.k > 0.2) return null;
            for (Member member : scene.members) if (member.id == body.getId()) return scene.look(member, body, t);
            return null;
        }

        /** 네크로맨서가 서 있던 자리에서 왕좌로 뛰어오른다. */
        @Nullable
        private static Look leap(DeadLord lord, LivingEntity rider, float partial) {
            float age = lord.sinceSeated(partial) / LEAP_TICKS;
            if (lord.seatedFrom() == null || age >= 1) return null;
            Vec3 gap = lord.seatedFrom().subtract(rider.getPosition(partial)).scale(16 * (1 - age));
            return new Look(gap.add(0, 24 * Math.sin(age * Math.PI), 0), 0, 0, 0, false);
        }
    }
}
