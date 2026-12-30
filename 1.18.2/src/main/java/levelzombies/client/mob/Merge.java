package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.BoneModel.Bone;
import levelzombies.client.mob.Frame.Turn;
import levelzombies.lord.Form;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleFunction;

import static levelzombies.client.mob.Wobble.around;
import static levelzombies.client.mob.Wobble.dice;
import static levelzombies.client.mob.Wobble.drift;
import static levelzombies.client.mob.Wobble.jerk;
import static levelzombies.client.mob.Wobble.mix;
import static levelzombies.client.mob.Wobble.ramp;
import static levelzombies.client.mob.Wobble.spring;

/** 합쳐지는 장면에만 나오는 것들의 크기와 자세: 시체 더미, 뼈 손, 뜯기는 좀비. 길이는 1/16블록, 시간은 초다. */
public final class Merge {
    /** 모이는 시간 */
    public static final double GATHER = 3;
    /** 더미와 땅에 묻혀 있는 깊이. 삼두 좀비, 시체 거미, 뼈 거인, 망자의 왕 순서 */
    static final double[] HEAP_DEPTH = {30, 13, 58, 46};
    static final double[] GRAVE_DEPTH = {50, 27, 80, 62};
    /** 더미 모델에 곱하는 크기와 회오리의 높이 */
    private static final double[] HEAP_SIZE = {0.95, 1.25, 1.02, 1.2};
    private static final double[] STORM_HEIGHT = {64, 67, 92, 85};

    private Merge() {
    }

    // ---- 크기 ----

    private static boolean isBig(Form form) {
        return form.most() > 6;
    }

    public static String heapModel(Form form) {
        return isBig(form) ? "mound_l" : "mound_s";
    }

    public static double heapSize(Form form) {
        return HEAP_SIZE[form.ordinal()];
    }

    public static double heapRadius(Form form) {
        return (isBig(form) ? 27 : 15) * heapSize(form);
    }

    public static double heapHeight(Form form) {
        return (isBig(form) ? 40 : 22) * heapSize(form);
    }

    public static double stormHeight(Form form) {
        return STORM_HEIGHT[form.ordinal()];
    }

    /** 회오리가 돈 각도 */
    public static double spun(double t) {
        double k = Math.min(t, 6);
        return 1.1 * t + 0.575 * k * k - 0.06 * k * k * k;
    }

    /** 회오리에 실린 조각이 t초에 있는 자리 */
    public static Vec3 whirl(Form form, int seed, double t, double wide) {
        int n = form.most();
        double u = dice(seed, 201), tight = mix(1, 0.62, ramp(2, 3.1, t)), turn = seed * 2.4 + spun(t) * (1.25 - 0.3 * u) * 1.5;
        double far = (15 + n * 1.5 + (18 + n * 1.6) * u) * wide * tight * (0.8 + 0.2 * Math.sin(t * 2 + seed));
        return around(turn, far, 7 + stormHeight(form) * (0.08 + 0.95 * dice(seed, 202)) + 6 * Math.sin(t * 2.3 + seed));
    }

    // ---- 자세 ----

    private static final Map<BoneModel, Bone> NONE = new HashMap<>();

    /** 모델에 없는 뼈면 움직여도 보이지 않는 뼈를 준다. */
    private static Bone b(BoneModel model, String name) {
        Bone bone = model.bone(name);
        return bone == null ? NONE.computeIfAbsent(model, key -> BoneModel.emptyBone()) : bone;
    }

    private static void size(Bone bone, double size) {
        bone.scale[0] = bone.scale[1] = bone.scale[2] = (float) Math.max(0.001, size);
    }

    private static void curl(BoneModel model, String hand, double t, double seed, double base) {
        for (int j = 0; j < 3; j++) b(model, hand + "_g" + j).rotation[0] += base + 24 * Math.sin(t * 3.1 + seed - j * 0.8) + 14 * jerk(seed + j, t, 0.8, 0.12);
    }

    /** 뒤엉킨 더미. full만큼 쌓였고, hard만큼 굳었고, 속은 empty만큼 비었다. */
    public static void heap(BoneModel model, Form form, double t, double full, double hard, double empty) {
        model.reset();
        int count = isBig(form) ? 22 : 11;
        double alive = 1 - hard;
        for (int j = 0; j < count; j++) {
            String name = "h" + j;
            Bone h = b(model, name), arm = b(model, name + "_a");
            size(h, spring((full * (count + 1.5) - j) / 3));
            h.rotation[0] += 11 * jerk(j, t, 0.7, 0.16) * alive;
            h.rotation[1] += 12 * drift(j + 40, t * 2) * alive;
            h.rotation[2] += 10 * drift(j + 80, t * 2.4) * alive;
            arm.rotation[0] += 38 * jerk(j + 7, t, 0.6, 0.16) * alive;
            arm.rotation[2] += 30 * drift(j + 9, t * 2.6) * alive;
            b(model, name + "_a_f").rotation[0] += 34 * Math.abs(drift(j + 10, t * 3)) * alive;
            b(model, name + "_l").rotation[0] += 34 * Math.sin(t * 7 + j * 2) * alive;
            curl(model, name + "_a_h", alive > 0 ? t : 0, j, 20);
            if (model.bone(name + "_head") == null) continue;
            b(model, name + "_head").rotation[1] += 24 * jerk(j + 12, t, 0.8, 0.15) * alive;
            Bone jaw = b(model, name + "_head_jaw");
            LordLife.talk(jaw, b(model, name + "_head_lid"), t, j + 13, 0.85 * alive, 1, 0);
            jaw.rotation[0] -= 24 * hard;
        }
        for (int j = 0; j < 3; j++) size(b(model, "core" + j), ramp(0.3 + 0.15 * j, 0.95, full) * (1 - empty));
    }

    /** 땅에서 솟은 손. rise만큼 나왔고 grip만큼 움켜쥐었다. */
    public static void hand(BoneModel model, double t, double rise, double grip) {
        model.reset();
        b(model, "palm").rotation[0] = (float) (26 * (1 - grip) * rise - 6 * grip);
        for (int j = 0; j < 4; j++) {
            double c = Wobble.clamp(grip * 1.25 - j * 0.06);
            b(model, "f" + j + "_0").rotation[0] = (float) (mix(24, -62, c) + 5 * drift(j, t * 7));
            b(model, "f" + j + "_1").rotation[0] = (float) mix(-14, -58, c);
            b(model, "f" + j + "_2").rotation[0] = (float) mix(-10, -36, c);
        }
        b(model, "t_0").rotation[0] = (float) mix(20, -74, grip);
        b(model, "t_1").rotation[0] = (float) mix(-8, -48, grip);
        b(model, "t_2").rotation[0] = (float) (-20 * grip);
    }

    private static final String[] LIMBS = {"body", "head", "arm_r", "arm_l", "leg_r", "leg_l"};

    /**
     * 회오리에 뜯기는 좀비. 팔다리가 차례로 떨어져 저마다 다른 자리로 날아간다.
     *
     * @param at    온전할 때 발밑의 자리
     * @param turn  온전할 때의 기울기
     * @param tear  뜯긴 정도 (0~1)
     * @param orbit 조각마다 날아가는 자리
     * @param spin  조각이 돈 각도
     */
    public static void torn(BoneModel model, double t, int seed, Vec3 at, Turn turn, double tear, DoubleFunction<Vec3> orbit, double spin) {
        model.reset();
        for (int e = -1; e <= 1; e += 2) {
            String side = e > 0 ? "_r" : "_l";
            int s = seed + (e > 0 ? 3 : 7);
            Bone arm = b(model, "arm" + side), leg = b(model, "leg" + side);
            arm.rotation[0] = (float) (84 + 60 + 70 * Math.sin(t * 15 + s));
            arm.rotation[2] = (float) (e * 46 + 10 * jerk(s + 1, t, 0.9, 0.2));
            b(model, "arm" + side + "_f").rotation[0] = (float) (32 + 20 * Math.abs(drift(s + 2, t * 2)));
            curl(model, "arm" + side + "_h", t, s, 0);
            leg.rotation[0] = (float) (50 * Math.sin(t * 13 + e * 1.6));
            b(model, "leg" + side + "_f").rotation[0] = (float) (-40 * Math.abs(Math.sin(t * 9 + e)));
        }
        LordLife.talk(b(model, "head_jaw"), b(model, "head_lid"), t, seed + 11, 1, 1, 0);
        model.solve();
        Frame whole = Frame.at(at, turn, 1, Vec3.ZERO);
        Map<Bone, Frame> out = new HashMap<>();
        for (int i = 0; i < LIMBS.length; i++) {
            Bone bone = b(model, LIMBS[i]);
            Frame now = whole.then(bone.frame);
            Vec3 p = now.spot(bone.pivot(0), bone.pivot(1), bone.pivot(2)), axis = new Vec3(dice(i, 4) - 0.5, dice(i, 5) + 0.2, dice(i, 6) - 0.5);
            double u = ramp(0.12 * i, 0.12 * i + 0.4, tear);
            out.put(bone, Frame.at(mix(p, orbit.apply(i), u), Turn.about(axis, spin * u), 1, p).then(now));
        }
        out.forEach((bone, frame) -> bone.place = frame);
    }

    /** YXZ 순서로 돌리는 회전 (라디안) */
    public static Turn turn(double x, double y, double z) {
        return Turn.about(0, 1, 0, y).then(Turn.about(1, 0, 0, x)).then(Turn.about(0, 0, 1, z));
    }

    // ---- 그리기 ---- pose는 Y가 위이고 앞이 -Z인 좌표여야 한다

    /** 굳은 만큼 말라붙은 빛깔을 덮고, cut만큼 흩어진 더미 */
    public static void drawHeap(Form form, double hard, double cut, PoseStack pose, MultiBufferSource buffers, int light) {
        Models.renderAging(heapModel(form), (float) hard, (float) cut, pose, buffers, light);
    }

    /** 살이 bare만큼 벗겨지고 cut만큼 흩어진 좀비 */
    public static void drawTorn(String name, double bare, double cut, PoseStack pose, MultiBufferSource buffers, int light) {
        Models.renderBaring(name, (float) bare, (float) cut, pose, buffers, light);
    }
}
