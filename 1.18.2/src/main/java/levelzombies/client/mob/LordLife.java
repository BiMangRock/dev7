package levelzombies.client.mob;

import levelzombies.client.mob.BoneModel.Bone;
import levelzombies.client.mob.Frame.Turn;
import levelzombies.lord.Form;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.regex.Pattern;

import static levelzombies.client.mob.Wobble.TAU;
import static levelzombies.client.mob.Wobble.bump;
import static levelzombies.client.mob.Wobble.clamp;
import static levelzombies.client.mob.Wobble.dice;
import static levelzombies.client.mob.Wobble.drift;
import static levelzombies.client.mob.Wobble.fits;
import static levelzombies.client.mob.Wobble.jerk;
import static levelzombies.client.mob.Wobble.lin;
import static levelzombies.client.mob.Wobble.mix;
import static levelzombies.client.mob.Wobble.ramp;
import static levelzombies.client.mob.Wobble.spring;
import static levelzombies.client.mob.Wobble.wrap;

/**
 * 망자의 군주의 살아 있는 움직임. 정해 둔 동작을 되풀이하지 않고 머리, 팔, 손가락, 다리가 저마다 움직인다.
 * 길이는 1/16블록, 앞은 -Z, 각도는 도, 시간은 초다. 스킬의 동작 위에 겹쳐진다.
 */
final class LordLife {
    /**
     * 모습마다의 몸.
     *
     * @param step  발 한 바퀴에 나아가는 거리
     * @param hit   기본 공격이 맞는 때. 이때 입을 벌린다.
     * @param heads 머리마다 {이름, 딴 데를 보는 정도, 비틀린 각도}. 첫째는 상대를 놓치지 않는다.
     */
    private record Body(int size, double step, double hit, String root, int legs, boolean necks, Object[][] heads, String[][] arms, String[] corpses) {
    }

    private static final Body[] BODIES = {
            new Body(3, 27, 0.9, "root", 2, true, new Object[][]{{"head", 1.0, 0}, {"head_r", 0.2, 0}, {"head_l", 0.2, 0}},
                    new String[][]{{"right_arm", "right_fore", "right_hand"}, {"left_arm", "left_fore", "left_hand"}}, new String[0]),
            new Body(6, 34, 1, "body", 8, false, new Object[][]{{"head", 1.0, 180}, {"head_r", 0.25, 0}, {"head_l", 0.25, 0}, {"rider1_head", 0.4, 0}, {"rider2_head", 0.1, 0}},
                    new String[][]{{"claw_r", null, "chand_r"}, {"claw_l", null, "chand_l"}}, new String[]{"rider1", "rider2"}),
            new Body(9, 46, 1.2, "root", 2, false, new Object[][]{{"head", 1.0, 0}, {"c1_head", 0.4, 0}, {"c2_head", 0.4, 0}, {"c3_head", 0.1, 0}, {"c4_head", 0.1, 0}},
                    new String[][]{{"right_arm", "right_fore", null}, {"left_arm", "left_fore", null}}, new String[]{"c1", "c2", "c3", "c4"}),
            new Body(12, 28, 1, "body", 6, true, new Object[][]{{"head", 1.0, 0}, {"head_r", 0.2, 0}, {"head_l", 0.2, 0}, {"rest_head_r", 0.5, 0}, {"rest_head_l", 0.5, 0},
                    {"c1_head", 0.1, 0}, {"c2_head", 0.1, 0}, {"bf0", 0.5, 0}, {"bf1", 0.5, 0}, {"bf2", 0.4, 0}, {"bf3", 0.4, 0}},
                    new String[][]{{"right_arm", "right_fore", null}, {"left_arm", "left_fore", null}}, new String[]{"c1", "c2"}),
    };
    private static final double RAD = Math.PI / 180;
    private static final Pattern LEG = Pattern.compile("leg.*|.*_leg|.*_shin|.*_foot");
    private static final Pattern PARTS = Pattern.compile("[pq]_.*|core.*");
    private static final Vec3 AHEAD = new Vec3(0, 24, -80);

    /** 한순간의 몸짓. 정하지 않은 것은 하지 않는다. */
    static final class Mood {
        /** 걸은 거리와, 서 있기(0)에서 걷기(1)까지의 정도 */
        double walked;
        double walking;
        /** 스킬의 동작과 그 시각, 얼마나 섞는지. 발도 동작을 따르면 kicks */
        @Nullable
        String clip;
        double clipTime;
        boolean clipLoops;
        double acting;
        boolean kicks;
        boolean bites;
        /** 모두가 울부짖는 정도와 버둥거리는 정도 */
        double scream;
        double wild;
        /** 좀비가 떨어져 나간 뒤의 시각. 없으면 음수 */
        double flinch = -1;
        double flinchSide = 1;
        /** 한 대 맞아 움찔한 정도와 기우는 쪽 */
        double jolt;
        double joltSide = 1;
        /** 몇 초 전에 상대가 있던 자리 */
        DoubleFunction<Vec3> look = ago -> AHEAD;
        /** 작아진 몸이 부풀어 오르는 시각 */
        double growing = Double.NaN;
        /** 땅이나 더미에서 기어 나오는 시각, 묻힌 깊이, 팔이 뚫고 나오는 높이 */
        double climbing = Double.NaN;
        double deep;
        double base;
        /** 회오리의 조각이 붙는 시각과, 붙기 전의 자리 */
        double gathering = Double.NaN;
        @Nullable
        DoubleFunction<Vec3> orbit;
        /** 무너지는 시각 */
        double falling = Double.NaN;
    }

    private final BoneModel model;
    private final Form form;
    private final Body body;
    /** 이름은 있지만 이 모습에는 없는 뼈. 움직여도 아무 일도 없다. */
    private final Bone none = BoneModel.emptyBone();
    /** 몸통에 붙은, 셋부터 커지는 부품 */
    private final List<Bone> badges = new ArrayList<>();
    private final Map<Bone, Integer> seeds = new HashMap<>();
    private double t;

    LordLife(BoneModel model, Form form) {
        this.model = model;
        this.form = form;
        body = BODIES[form.ordinal()];
        List<Bone> trunk = new ArrayList<>();
        for (String name : new String[]{"body", "back", "abdomen", "chest"}) trunk.add(b(name));
        model.bones().forEach((name, bone) -> {
            seeds.put(bone, seed(name));
            if (name.startsWith("p_") && !name.endsWith("_jaw") && !name.endsWith("_lid") && bone.parent != null && trunk.contains(bone.parent)) badges.add(bone);
        });
    }

    private Bone b(String name) {
        Bone bone = model.bone(name);
        return bone == null ? none : bone;
    }

    private static int seed(String name) {
        int h = 7;
        for (int i = 0; i < name.length(); i++) h = (h * 31 + name.charAt(i)) % 997;
        return h;
    }

    private boolean is(Form other) {
        return form == other;
    }

    private Bone trunk() {
        return b(is(Form.GIANT) ? "hips" : "body");
    }

    // ---- 머리와 팔 ----

    /** 머리를 그쪽으로 돌린다. 목이 허락하는 만큼만 */
    private void face(Bone b, Vec3 to, double most, double roll) {
        Turn rest = Turn.degrees(b.rest(0), b.rest(1), b.rest(2)), want = Turn.facing(to.subtract(b.socket()));
        if (roll != 0) want = want.then(Turn.about(0, 0, 1, roll * RAD));
        want = b.base().turn().back().then(want);
        double gap = rest.angleTo(want);
        b.turn = rest.toward(want, Math.min(1, most * RAD / Math.max(gap, 1e-4))).then(Turn.degrees(b.rotation[0], b.rotation[1], b.rotation[2]));
    }

    /** 아래로 늘어진 팔을 그쪽으로 뻗는다. */
    private void reach(Bone b, Vec3 to, double weight, double most) {
        Turn base = b.base().turn(), rest = Turn.degrees(b.rest(0), b.rest(1), b.rest(2)), want = base.back().then(pointing(base.then(rest), b.socket(), to));
        double gap = rest.angleTo(want);
        b.turn = rest.toward(want, weight * Math.min(1, most * RAD / Math.max(gap, 1e-4))).then(Turn.degrees(b.rotation[0], b.rotation[1], b.rotation[2]));
    }

    /** 지금 자세의 팔을 그 자리로 weight만큼 뻗는다. */
    private void grab(Bone b, Vec3 to, double weight) {
        if (weight <= 0) return;
        Turn base = b.base().turn(), rest = b.angles();
        b.turn = rest.toward(base.back().then(pointing(base.then(rest), b.socket(), to)), weight);
    }

    /** now로 돌아간 팔의 아래쪽이 to를 가리키는 회전 */
    private static Turn pointing(Turn now, Vec3 from, Vec3 to) {
        return Turn.between(now.turn(new Vec3(0, -1, 0)), to.subtract(from).normalize()).then(now);
    }

    /** 손가락이 차례로 오므라든다. */
    private void curl(String hand, double seed, double base, double open) {
        for (int j = 0; j < 3; j++) {
            Bone b = b(hand + "_g" + j);
            b.rotation[0] += mix(base + 24 * Math.sin(t * 3.1 + seed - j * 0.8) + 14 * jerk(seed + j, t, 0.8, 0.12), -18, open);
            b.rotation[2] += (j - 1) * 10 * open;
        }
    }

    /** 턱과 눈꺼풀 */
    private void talk(String head, double seed, double scream, double weight, double open) {
        talk(b(head + "_jaw"), b(head + "_lid"), t, seed, scream, weight, open);
    }

    static void talk(Bone jaw, Bone lid, double t, double seed, double scream, double weight, double open) {
        double groan = fits(seed + 1, t, 2.3 + dice(seed, 2), 0.9, 0.5), chat = fits(seed + 2, t, 3.1, 0.7, 0.4);
        double wide = Math.max(Math.max(2 + 3 * Math.abs(drift(seed + 3, t * 1.4)), 27 * groan), 13 * chat * Math.abs(Math.sin(t * 21)));
        jaw.rotation[0] -= weight * Math.max(Math.max(wide, 38 * scream * (0.86 + 0.14 * Math.sin(t * 31 + seed))), 40 * open);
        double blink = wrap(t + dice(seed, 5) * 5, 2.4 + 1.6 * dice(seed, 6));
        lid.scale[1] *= Math.max(0.001, scream > 0.4 ? 0 : blink < 0.16 ? 1 - Math.abs(blink / 0.08 - 1) : fits(seed + 7, t, 3.7, 1, 0.4) * 0.45);
    }

    // ---- 다리 ----

    /** 한 발의 자리. 앞뒤와 옆으로 옮긴 거리, 든 정도, 한 바퀴의 어디쯤인지 */
    private record Foot(int row, int side, double dx, double dz, double up, double phase, double planted) {
    }

    /** 발이 디딘 자리에 붙어 있도록 관절의 각도를 거꾸로 구한다. drop은 몸이 묻힌 깊이, high는 발마다 들린 높이 */
    private void feet(double walked, double walking, double drop, Map<String, Double> high, double keep) {
        boolean crawls = body.legs > 2;
        int rows = crawls ? body.legs / 2 : 1;
        for (int i = 0; i < rows; i++) {
            for (int s = 1; s >= -1; s -= 2) {
                int seed = i * 2 + (s > 0 ? 1 : 0) + 1;
                double planted = crawls ? 0.68 : 0.6, off = crawls ? i * (rows == 4 ? 0.27 : 0.34) + (s > 0 ? 0.5 : 0) : s > 0 ? 0 : 0.5;
                double p = wrap(walked / body.step + off, 1), stride = body.step * planted, dz, up = 0;
                if (p < planted) {
                    dz = mix(-stride / 2, stride / 2, p / planted);
                } else {
                    double k = (p - planted) / (1 - planted);
                    dz = mix(stride / 2, -stride / 2, k * k * (3 - 2 * k));
                    up = Math.sin(Math.PI * Math.pow(k, 0.8));
                }
                // 가만히 서 있을 때는 가끔 한 발씩 옮겨 딛는다.
                double every = 2.6 + seed * 0.31, u = t / every + dice(seed, 3) * 9, a = (u - Math.floor(u)) * every;
                double dx = crawls ? jerk(seed, t, every, 0.24) * 3 * (1 - walking) : 0, step = crawls && a < 0.24 ? Math.sin(a / 0.24 * Math.PI) * 0.45 : 0;
                double still = crawls ? 0 : s < 0 ? 2 : -2;
                Foot foot = new Foot(i, s, dx, mix(still, dz, walking), mix(step, up, walking), p, planted);
                if (crawls) crawl(foot, high, keep);
                else stride(foot, walking, drop, keep);
            }
        }
    }

    private void crawl(Foot q, Map<String, Double> high, double keep) {
        String name = "leg" + q.row + (q.side > 0 ? "r" : "l");
        Bone h = b(name + "_h"), u = b(name + "_u"), l = b(name + "_l");
        int s = q.side;
        double thigh = h.pivot(1) - l.pivot(1), restU = u.rest(2) * s * RAD, restL = restU + l.rest(2) * s * RAD, shin = (h.pivot(1) - thigh * Math.cos(restU)) / Math.cos(restL);
        double far = thigh * Math.sin(restU) + shin * Math.sin(restL), yaw = h.rest(1) * RAD;
        Vec3 foot = new Vec3(h.pivot(0) + s * Math.cos(yaw) * far + q.dx * s, q.up * (is(Form.SPIDER) ? 9 : 8) + high.getOrDefault(name, 0.0), h.pivot(2) - s * Math.sin(yaw) * far + q.dz);
        Vec3 v = b(body.root).frame.back().spot(foot.x, foot.y, foot.z).subtract(h.pivot(0), h.pivot(1), h.pivot(2));
        double r = Math.hypot(v.x, v.z), gap = Math.max(Math.abs(thigh - shin) + 0.2, Math.min(thigh + shin - 0.05, Math.hypot(r, v.y)));
        double turn = s > 0 ? Math.atan2(-v.z, v.x) : Math.atan2(v.z, -v.x), bend = Math.acos(Math.max(-1, Math.min(1, (thigh * thigh + gap * gap - shin * shin) / (2 * thigh * gap))));
        double upper = Math.atan2(r, -v.y) + bend, lower = Math.atan2(r - thigh * Math.sin(upper), -v.y - thigh * Math.cos(upper));
        settle(h, 1, turn / RAD - h.rest(1), keep);
        settle(u, 2, s * upper / RAD - u.rest(2), keep);
        settle(l, 2, s * (lower - upper) / RAD - l.rest(2), keep);
        for (int j = 0; j < 3; j++) b(name + "_hand_g" + j).rotation[0] = (float) (14 - 50 * q.up + 12 * drift(q.row * 7 + s + j, t * 2));
    }

    private void stride(Foot q, double walking, double drop, double keep) {
        String s = q.side > 0 ? "right" : "left";
        Bone a = b(s + "_leg"), k = b(s + "_shin"), c = b(s + "_foot");
        double thigh = a.pivot(1) - k.pivot(1), shin = k.pivot(1) - c.pivot(1), high = is(Form.GIANT) ? 8 : q.side < 0 ? 2.25 : 5;
        Vec3 v = a.base().back().spot(a.pivot(0), c.pivot(1) + q.up * high - drop, a.pivot(2) + q.dz).subtract(a.pivot(0), a.pivot(1), a.pivot(2));
        double f = -v.z, d = -v.y, gap = Math.max(2, Math.min(thigh + shin - 0.02, Math.hypot(f, d)));
        double bend = Math.acos(Math.max(-1, Math.min(1, (thigh * thigh + gap * gap - shin * shin) / (2 * thigh * gap))));
        double upper = Math.atan2(f, d) + bend, lower = Math.atan2(f - thigh * Math.sin(upper), d - thigh * Math.cos(upper)), p = q.phase, e = q.planted;
        double pitch = p > e - 0.12 && p < e + 0.25 ? -26 * Math.sin(lin(e - 0.12, e + 0.25, p) * Math.PI) : p > 0.9 ? 12 * lin(0.9, 1, p) : p < 0.06 ? 12 * (1 - p / 0.06) : 0;
        settle(a, 0, upper / RAD - a.rest(0), keep);
        settle(k, 0, (lower - upper) / RAD - k.rest(0), keep);
        settle(c, 0, -lower / RAD - c.rest(0) + pitch * walking, keep);
    }

    /** 스킬의 동작이 정한 각도를 keep만큼 남긴다. */
    private static void settle(Bone bone, int axis, double angle, double keep) {
        bone.rotation[axis] = (float) mix(angle, bone.rotation[axis], keep);
    }

    // ---- 살아 있는 몸 ----

    void pose(double time, Mood m) {
        t = time;
        model.play("idle", (float) t, true, 1, name -> PARTS.matcher(name).matches());
        double act = m.clip == null ? 0 : m.acting, calm = 1 - 0.75 * act, w = m.walking, wild = 1 + m.wild, scream = m.scream;
        boolean spider = is(Form.SPIDER), three = is(Form.THREE), giant = is(Form.GIANT), king = is(Form.KING);
        if (act > 0) model.play(m.clip, (float) m.clipTime, m.clipLoops, (float) act, name -> m.kicks || !LEG.matcher(name).matches() || spider && name.startsWith("leg0"));
        double shed = m.flinch > 0 && m.flinch < 1.4 ? Math.exp(-3.6 * m.flinch) * Math.sin(m.flinch * 13) : 0;
        double kick = shed + m.jolt, tilt = shed * m.flinchSide + m.jolt * m.joltSide;
        double ph = m.walked / body.step, step = Math.sin(ph * TAU * 2), sway = Math.sin(ph * TAU) * w;
        Bone trunk = trunk();
        if (three) {
            b("root").position[1] += mix(-0.7 - 0.35 * Math.sin(t * 1.9), -2.6 + 1.1 * step, w) - 1.5 * scream;
            b("root").position[0] += 1.4 * Math.sin(ph * TAU + 0.2) * w;
            trunk.rotation[0] += mix(2 * drift(1, t * 0.8), -9 + 5 * Math.sin(ph * TAU * 2 + 0.6), w) * calm - 9 * kick;
            trunk.rotation[1] += mix(5 * drift(3, t * 0.5), 9 * sway, w) * calm;
            trunk.rotation[2] += mix(2.4 * drift(2, t * 0.7), 7 * Math.sin(ph * TAU + 0.3), w) * calm + 13 * tilt;
        } else if (giant) {
            stomp(m, act, calm, kick, tilt, sway);
        } else {
            double k = spider ? 1 : 0.8;
            trunk.position[0] += mix(2 * drift(5, t * 0.6), 0.8 * sway, w) * calm;
            trunk.position[1] += mix(-1.4 - 1.1 * Math.sin(t * 1.7) + drift(8, t) * 0.7, -1 + 0.8 * step, w) * calm;
            trunk.position[2] += 1.6 * drift(6, t * 0.5) * (1 - w) * calm;
            trunk.rotation[0] += mix(2.4 * drift(1, t * 0.7), 1.6 * Math.sin(ph * TAU * 2 + 1), w) * k * calm - 6 * kick;
            trunk.rotation[1] += mix(5 * drift(3, t * 0.5), 4 * sway, w) * k * calm;
            trunk.rotation[2] += mix(2.4 * drift(2, t * 0.6), 2 * Math.sin(ph * TAU + 1), w) * k * calm + 8 * tilt;
            if (spider) belly(w, ph, tilt, calm);
            else crown(w, sway, scream, calm);
        }
        double lag = Math.sin((ph - 0.1) * TAU * 2) * w;
        arms(act, calm, w, ph, kick, scream);
        if (three) spareArm(w, ph, kick, wild, scream);
        if (king) fan(calm, lag, scream);
        for (int c = 0; c < body.corpses.length; c++) {
            Bone q = b(body.corpses[c]);
            int s = 200 + c * 13;
            q.rotation[0] += 9 * drift(s, t * 1.1) + 7 * jerk(s + 1, t, 1.7, 0.25) * wild + 6 * lag;
            q.rotation[1] += 10 * jerk(s + 3, t, 2.1, 0.4);
            q.rotation[2] += 9 * drift(s + 2, t * 0.9) + 5 * kick;
        }
        pressedFaces(scream);
        rags(w, sway, kick);
        model.solve();
        feet(m.walked, w, 0, Map.of(), m.kicks ? act : 0);
        if (act > 0 && spider && !m.kicks) {
            // 앞다리로 내리찍는 동안에는 앞다리만 동작을 따른다.
            for (String side : new String[]{"r", "l"}) {
                for (String joint : new String[]{"_u", "_h"}) model.play(m.clip, (float) m.clipTime, m.clipLoops, (float) act, name -> name.equals("leg0" + side + joint));
                b("leg0" + side + "_l").rotation[2] *= 1 - act;
            }
        }
        if (body.necks) necks(lag, tilt, calm * (king ? 0.7 : 1), scream);
        model.solve();
        heads(m, act, scream);
        Vec3 near = m.look.apply(0);
        double close = Math.max(0.35, Math.min(1, 1.5 - near.length() / 150));
        for (int i = 0; i < 6; i++) grope("gr" + i, 500 + i * 11, close, 74, wild, kick, scream, m);
        for (int c = 0; c < body.corpses.length; c++) {
            grope(body.corpses[c] + "_r", 580 + c * 23, close * (c < 2 ? 1 : 0.5), 100, wild, kick, scream, m);
            grope(body.corpses[c] + "_l", 590 + c * 23, close * (c < 2 ? 0.9 : 0.5), 100, wild, kick, scream, m);
        }
        if (!Double.isNaN(m.growing)) grow(m.growing);
        if (!Double.isNaN(m.climbing)) climb(m.climbing, m.deep, m.base);
        if (!Double.isNaN(m.gathering)) gather(m.gathering, m.orbit);
        if (!Double.isNaN(m.falling)) fall(m.falling);
    }

    /** 뼈 거인은 발을 디딜 때마다 온몸이 덜컹한다. */
    private void stomp(Mood m, double act, double calm, double kick, double tilt, double sway) {
        double w = m.walking, ph = m.walked / body.step, thud = (Math.exp(-wrap(ph, 1) * 14) + Math.exp(-wrap(ph + 0.5, 1) * 14)) * w;
        Bone hips = b("hips"), spine = b("spine"), chest = b("chest");
        hips.position[0] += 2 * Math.sin(ph * TAU + 0.3) * w;
        hips.position[1] += mix(-1 - 0.7 * Math.sin(t * 1.5), -4.4 + 1.6 * Math.sin(ph * TAU * 2 - 1.2) - 2.2 * thud, w) * (1 - act);
        hips.rotation[2] += mix(1.2 * drift(2, t * 0.6), 4 * Math.sin(ph * TAU + 0.3), w) * calm + 7 * tilt;
        spine.rotation[0] += mix(2 * drift(1, t * 0.6), -7 - 5 * thud, w) * calm - 6 * kick;
        spine.rotation[1] += mix(4 * drift(3, t * 0.45), 9 * sway, w) * calm;
        chest.rotation[0] += mix(1.8 * Math.sin(t * 1.5 + 1), -4 * thud, w) * calm + 12 * m.scream;
        chest.rotation[2] += mix(1.6 * drift(4, t * 0.7), -4 * sway, w) * calm;
        b("head_jaw").rotation[0] -= 30 * m.scream + 8 * Math.abs(drift(9, t * 1.2)) + (thud > 0.3 ? 10 * thud : 0);
    }

    private void belly(double w, double ph, double tilt, double calm) {
        Bone a = b("abdomen"), neck = b("neck");
        double breath = Math.sin(t * 3.4);
        a.rotation[0] += mix(4 * drift(11, t * 0.9), 5 * Math.sin(ph * TAU * 2 + 2), w);
        a.rotation[1] += mix(7 * drift(12, t * 0.6), 7 * Math.sin(ph * TAU + 2), w) + 14 * tilt;
        a.rotation[2] += 4 * drift(13, t * 0.7);
        a.scale[0] *= 1 + 0.03 * breath;
        a.scale[1] *= 1 + 0.04 * breath;
        neck.rotation[0] += 8 * jerk(15, t, 1.1, 0.2) * calm;
        neck.rotation[1] += 10 * jerk(14, t, 1.3, 0.2) * calm;
        for (int i = 0; i < 3; i++) for (int e = -1; e <= 1; e += 2) b("rib" + i + e).rotation[2] -= e * (5 + 6 * Math.sin(t * 3.4 - i * 0.9));
    }

    private void crown(double w, double sway, double scream, double calm) {
        b("back").rotation[2] += mix(1.2 * drift(16, t * 0.6), -2 * sway, w);
        b("crown").rotation[0] += 4 * drift(18, t * 0.8) + 10 * scream;
        b("crown").rotation[1] += 16 * jerk(17, t, 2.4, 0.5) * calm;
        b("crown_jaw").rotation[0] -= 26 * scream + 7 * Math.abs(drift(19, t * 1.3));
    }

    private void arms(double act, double calm, double w, double ph, double kick, double scream) {
        boolean king = is(Form.KING);
        for (int i = 0; i < 2; i++) {
            String[] arm = body.arms[i];
            Bone upper = b(arm[0]);
            int e = i == 0 ? 1 : -1, s = 30 + i * 9;
            if (is(Form.SPIDER)) {
                upper.rotation[0] += (26 * jerk(s, t, 0.8, 0.14) + 14 * drift(s + 1, t * 2)) * calm;
                upper.rotation[2] += 16 * jerk(s + 2, t, 0.9, 0.16) * calm;
            } else {
                Bone fore = b(arm[1]);
                double side = i == 0 ? Math.PI : 0, swing = Math.sin(ph * TAU + side - 0.35);
                upper.rotation[0] += mix(7 * drift(s, t * 0.8), king ? 12 * swing : 20 * swing + 6, w) * calm + 24 * Math.abs(kick);
                upper.rotation[2] += e * (3 * w + 6 * drift(s + 1, t * 0.7) + 30 * scream) * calm;
                fore.rotation[0] += mix(12 * drift(s + 2, t * 0.9) + 6, 10 + 12 * Math.sin(ph * TAU + side - 1), w) * calm;
                fore.rotation[2] += 6 * drift(s + 3, t * 0.8) * calm;
            }
            if (arm[2] != null) curl(arm[2], s, mix(16, 40, act), scream);
            if (body.size <= 6) continue;
            for (int j = 0; j < 3; j++) {
                String fist = arm[1].replace("fore", "fist") + "_h" + j;
                talk(fist, s + j, scream, 1, 0);
                b(fist).rotation[0] += 6 * drift(s + j + 5, t * 2);
                b(fist).rotation[2] += 7 * jerk(s + j + 4, t, 0.9, 0.15);
            }
        }
    }

    /** 삼두 좀비의 가슴에서 자란 셋째 팔과 덜렁거리는 팔 */
    private void spareArm(double w, double ph, double kick, double wild, double scream) {
        Bone arm = b("third_arm"), fore = b("third_fore"), spare = b("spare");
        arm.rotation[0] += 24 * jerk(60, t, 1.5, 0.3) * wild;
        arm.rotation[2] += 18 * drift(61, t);
        fore.rotation[0] += 30 * jerk(62, t, 0.9, 0.2);
        fore.rotation[2] += 16 * drift(63, t * 1.3);
        curl("third_hand", 64, 24, scream);
        spare.rotation[0] += mix(9 * drift(65, t), 24 * Math.sin(ph * TAU - 0.7), w) - 30 * kick;
        spare.rotation[2] += 8 * drift(66, t * 1.2);
    }

    /** 왕좌 뒤의 여덟 팔이 물결친다. */
    private void fan(double calm, double lag, double scream) {
        for (int i = 0; i < 8; i++) {
            Bone upper = b("fan" + i), fore = b("fan" + i + "_f");
            upper.rotation[0] += 9 * drift(80 + i, t * 0.9) + 6 * lag;
            upper.rotation[2] += 6 * Math.sin(t * 1.5 - (i < 4 ? i : 7 - i) * 0.75) + 7 * jerk(70 + i, t, 1.6, 0.3) * calm;
            fore.rotation[0] += 26 + 16 * Math.sin(t * 1.5 - i * 0.75 - 0.8) + 14 * jerk(90 + i, t, 1.1, 0.2) - 34 * scream;
            fore.rotation[2] += 14 * drift(100 + i, t * 1.1);
            curl("fan" + i + "_h", 110 + i, 26, scream);
        }
    }

    /** 살을 밀고 나오는 얼굴: 천천히 불거졌다가 도로 끌려 들어간다. */
    private void pressedFaces(double scream) {
        for (int i = 0; i < 4; i++) {
            Bone b = b("pf" + i);
            if (b == none) continue;
            double u = wrap(t / (4.2 + i * 0.7) + dice(i, 9), 1), out = ramp(0.05, 0.42, u) * (1 - ramp(0.8, 0.92, u));
            Vec3 in = Turn.degrees(b.rest(0), b.rest(1), b.rest(2)).turn(new Vec3(0, 0, 8.6 * (1 - Math.max(out, scream * 0.8))));
            b.position[0] += in.x;
            b.position[1] += in.y;
            b.position[2] += in.z;
            b.rotation[0] += 6 * drift(235 + i, t * 3) * out;
            b.rotation[2] += 9 * jerk(230 + i, t, 0.7, 0.12) * out;
            talk("pf" + i, 240 + i, Math.max(scream, 0.8 * out), 1, 0);
        }
    }

    /** 너덜거리는 천과 끊어진 실: 걸으면 뒤로 끌리고 몸이 흔들리면 늦게 따라온다. */
    private void rags(double w, double sway, double kick) {
        for (String kind : new String[]{"rg", "th"}) {
            for (int i = 0; i < 6; i++) {
                for (int j = 0; j < 4; j++) {
                    Bone b = b(kind + i + "_" + j);
                    if (b == none) break;
                    double wave = mix(Math.sin(t * 2.1 - j * 0.9 + i * 2.1), Math.sin(t * 6 - j * 0.9 + i * 2.1), w);
                    b.rotation[0] += (b.rest(1) != 0 ? 0 : -9 * w + (6 + 5 * w) * wave) + 12 * kick;
                    b.rotation[2] += (kind.equals("th") ? 15 : 5) * Math.sin(t * 2.7 - j + i) + 5 * sway;
                }
            }
        }
    }

    /** 목은 노리는 쪽으로 늘어났다 줄어든다. */
    private void necks(double lag, double tilt, double k, double scream) {
        for (int i = 0; i < 3; i++) {
            int s = 300 + i * 11;
            double lunge = fits(s, t, 2.7 + i * 0.5, 0.5, 0.45) * k;
            for (int j = 0; j < 3; j++) {
                Bone b = b(body.heads[i][0] + "_n" + j);
                b.rotation[0] += (6 * drift(s + j, t * 1.3) - (j == 0 ? 5 * lag + 15 * lunge : 0)) * k;
                b.rotation[1] += 6 * jerk(s + j + 7, t, 1.4, 0.25) * k;
                b.rotation[2] += (8 * drift(s + j + 4, t * 1.1) + 4 * tilt) * k;
                if (j > 0) b.position[1] += 1.1 + 1.1 * drift(s + 9, t * 0.8) + 3.4 * lunge + 2 * scream;
            }
        }
    }

    /** 가운데 머리는 상대를 놓치지 않고, 나머지는 늦게 따라 보다가 가끔 딴 곳이나 옆 머리를 노려본다. */
    private void heads(Mood m, double act, double scream) {
        boolean giant = is(Form.GIANT);
        for (int i = 0; i < body.heads.length; i++) {
            String name = (String) body.heads[i][0];
            Bone b = b(name);
            if (b == none) continue;
            int s = 400 + i * 17;
            double every = 1.5 + dice(i, 6), u = t / every + dice(i, 8) * 7, turn = Math.floor(u);
            Vec3 to = m.look.apply(i == 0 ? 0 : 0.12 + 0.2 * dice(i, 4));
            // 달려드는 동안에도 눈은 상대에게 붙어 있다.
            if (i < 3) for (int j = 0; j < 3; j++) b.rotation[j] *= 1 - act;
            b.rotation[0] += 3 * drift(s, t * 2.4) + 16 * scream;
            b.rotation[1] += 3 * drift(s + 6, t * 2);
            b.rotation[2] += (i == 0 && giant ? 3 : 9) * jerk(s + 5, t, 1.2, 0.18) + 7 * scream * Math.sin(t * 26 + i * 2);
            double most = act > 0 && i < 3 ? 120 : i > 6 ? 34 : giant && i == 0 ? 50 : i > 2 ? 60 : 78;
            face(b, mix(glance(i, turn - 1, s, to), glance(i, turn, s, to), ramp(0, 0.26 / every, u - turn)), most, ((Number) body.heads[i][2]).doubleValue());
            if (i == 0 && giant) continue;
            talk(name, s, scream, is(Form.THREE) && act > 0 ? 1.2 : 1, m.bites && m.clipTime > body.hit - 0.32 && m.clipTime < body.hit ? act : 0);
        }
    }

    private Vec3 glance(int head, double turn, int seed, Vec3 to) {
        double stray = head == 0 ? 0 : ((Number) body.heads[head][1]).doubleValue() + 0.1;
        if (dice(turn, seed) > stray) return to;
        if (body.necks && head < 3 && dice(turn, seed + 1) < 0.6) return b((String) body.heads[0][0]).socket();
        return to.add(140 * (dice(turn, seed + 2) - 0.5), 50 * (dice(turn, seed + 3) - 0.4), 0);
    }

    /** 몸에서 뻗은 팔이 상대 쪽으로 허우적거린다. */
    private void grope(String name, int seed, double weight, double most, double wild, double kick, double scream, Mood m) {
        Bone b = b(name), fore = b(name + "_f");
        if (b == none) return;
        double k = weight * (0.55 + 0.45 * jerk(seed, t, 1.5, 0.4));
        b.rotation[0] += 10 * drift(seed + 1, t * 1.7) * wild;
        b.rotation[2] += 12 * jerk(seed + 2, t, 0.8, 0.16) * wild + 18 * kick;
        reach(b, m.look.apply(0.2), clamp(k + scream * 0.3), most);
        fore.rotation[0] += 26 * (1 - k) + 18 * jerk(seed + 3, t, 0.7, 0.14) * wild;
        fore.rotation[2] += 10 * drift(seed + 4, t * 1.6);
        curl(name + "_h", seed + 5, k > 0.6 ? 6 : 34, scream);
    }

    // ---- 작아진 몸이 부풀어 오르기 ----

    /** 차례로 튀어나오는 뼈들과 그 시각 */
    private record Bud(double at, String... bones) {
    }

    private static Bud bud(double at, String... bones) {
        return new Bud(at, bones);
    }

    private static final Bud[][] BUDS = {
            {bud(0.1, "right_leg"), bud(0.2, "left_leg"), bud(0.34, "right_arm"), bud(0.46, "left_arm"), bud(0.56, "third_arm", "spare"), bud(0.62, "gr0", "gr1", "gr2"),
                    bud(0.68, "head_l_n0"), bud(0.8, "head_r_n0"), bud(0.94, "head_n0")},
            {bud(0.1, "leg0r_h", "leg3l_h"), bud(0.19, "leg0l_h", "leg3r_h"), bud(0.28, "leg1r_h", "leg2l_h"), bud(0.37, "leg1l_h", "leg2r_h"), bud(0.48, "ribs"), bud(0.56, "rider1"),
                    bud(0.66, "rider2"), bud(0.7, "gr0", "gr1", "gr2", "gr3"), bud(0.76, "head_r"), bud(0.84, "head_l"), bud(0.96, "neck")},
            {bud(0.08, "right_leg"), bud(0.18, "left_leg"), bud(0.34, "c4", "c3"), bud(0.42, "right_arm"), bud(0.54, "left_arm"), bud(0.62, "c1"), bud(0.7, "c2"),
                    bud(0.74, "gr0", "gr1", "gr2", "gr3", "gr4"), bud(0.94, "head")},
            {bud(0.08, "leg0r_h", "leg1l_h", "leg2r_h"), bud(0.2, "leg0l_h", "leg1r_h", "leg2l_h"), bud(0.3, "back"), bud(0.38, "right_arm"), bud(0.48, "left_arm"), bud(0.5, "c1", "c2"),
                    bud(0.56, "fan0", "fan7"), bud(0.62, "fan1", "fan6"), bud(0.68, "fan2", "fan5"), bud(0.74, "fan3", "fan4"), bud(0.7, "gr0", "gr1", "gr2", "gr3", "gr4", "gr5"),
                    bud(0.78, "head_l_n0"), bud(0.86, "head_r_n0"), bud(0.94, "head_n0"), bud(1.02, "crown")},
    };

    private static void swell(Bone b, double size) {
        for (int i = 0; i < 3; i++) b.scale[i] *= size;
    }

    private void grow(double k) {
        for (Bud bud : BUDS[form.ordinal()]) {
            double size = spring((k - bud.at) / 0.3);
            for (String name : bud.bones) {
                Bone b = b(name);
                swell(b, size);
                b.scale[1] *= 1 + 0.35 * bump(0, 0.1, 0.16, 0.4, k - bud.at);
                if (!name.endsWith("_n0")) continue;
                for (int j = 1; j <= 2; j++) b(name.replace("n0", "n" + j)).position[1] += 4.6 * bump(0, 0.12, 0.2, 0.55, k - bud.at);
            }
        }
        for (Bone badge : badges) swell(badge, spring((k - 0.55 - 0.4 * dice(seeds.get(badge), 1)) / 0.3));
        // 몸통은 납작한 덩어리에서 부풀어 일어선다.
        double full = spring(k / 0.42 + 0.1), wide = 1 + 0.5 * (1 - Math.min(1, full));
        Bone c = is(Form.GIANT) ? b("spine") : b("body");
        double least = is(Form.GIANT) ? 0 : 0.3;
        c.scale[0] *= Math.max(least, full) * wide;
        c.scale[1] *= Math.max(least * 0.7, full);
        c.scale[2] *= Math.max(least, full) * wide;
        if (is(Form.GIANT)) c.rotation[0] -= 62 * (1 - ramp(0.3, 1.05, k));
        if (is(Form.THREE)) c.rotation[0] -= 34 * (1 - ramp(0.25, 1, k));
        double low = new double[]{8, 6, 17, 9}[form.ordinal()];
        b(body.root).position[1] -= low * (1 - ramp(0.1, 0.75, k)) - 2.4 * bump(0.6, 0.85, 0.95, 1.3, k);
        model.solve();
        if (body.legs > 2 || k < 1.4) feet(0, 0, 0, Map.of(), 0);
    }

    // ---- 기어 나오기 ----

    /** 두 번에 걸쳐 온몸을 끌어 올린 정도 */
    private static double heave(double k) {
        return 0.46 * ramp(0.6, 0.9, k) + 0.54 * ramp(0.98, 1.34, k) - 0.04 * bump(0.85, 0.92, 0.94, 1.02, k);
    }

    /** 팔이 먼저 뚫고 나와 땅을 짚고, 온몸을 끌어 올린다. */
    private void climb(double k, double deep, double base) {
        double down = deep * (1 - heave(k));
        b(body.root).position[1] -= down;
        if (body.legs == 2) b(is(Form.GIANT) ? "spine" : "body").rotation[0] -= 26 * bump(0.45, 0.75, 1.1, 1.45, k);
        for (Bone badge : badges) swell(badge, spring((k - 1 - 0.35 * dice(seeds.get(badge), 1)) / 0.3));
        Map<String, Double> high = new HashMap<>();
        if (is(Form.KING)) {
            swell(b("back"), spring((k - 0.82) / 0.28));
            swell(b("crown"), spring((k - 1.12) / 0.28));
            for (int i = 0; i < 8; i++) swell(b("fan" + i), spring((k - 1 - 0.05 * Math.abs(i - 3.5)) / 0.28));
            for (int i = 0; i < 6; i++) swell(b("leg" + i / 2 + (i % 2 == 0 ? "r" : "l") + "_h"), spring((k - 0.78 - 0.06 * i) / 0.28));
        }
        if (is(Form.SPIDER)) {
            String[] legs = {"leg0r", "leg0l", "leg1l", "leg1r", "leg2r", "leg2l", "leg3l", "leg3r"};
            double[] out = {0, 0.2, 0.36, 0.44, 0.54, 0.6, 0.7, 0.76};
            for (int i = 0; i < legs.length; i++) {
                swell(b(legs[i] + "_h"), spring((k - out[i]) / 0.28));
                high.put(legs[i], (i < 2 ? 46 : 22) * (1 - ramp(out[i] + 0.16, out[i] + 0.34, k)));
            }
        }
        model.solve();
        feet(0, 0, body.legs == 2 ? down : 0, high, 0);
        model.solve();
        if (is(Form.SPIDER)) return;
        double wide = is(Form.KING) ? 40 : is(Form.GIANT) ? 32 : 24;
        for (int i = 0; i < 2; i++) {
            Bone b = b(body.arms[i][0]), fore = b(body.arms[i][1]);
            int s = i == 0 ? 1 : -1;
            double from = i == 0 ? -0.02 : 0.3, hit = i == 0 ? 0.5 : 0.64, slam = ramp(hit, hit + 0.13, k), w = ramp(from - 0.02, from + 0.06, k) * (1 - ramp(1.15, 1.55, k));
            if (k < from) {
                b.scale[0] = b.scale[1] = b.scale[2] = 0.001F;
                continue;
            }
            b.scale[1] *= spring((k - from) / 0.22);
            swell(b, 1 + 0.28 * (1 - slam) * w);
            b.position[1] += Math.max(0, base - b.socket().y) * (1 - slam) * ramp(from, from + 0.16, k);
            model.solve();
            grab(b, mix(b.socket().add(s * 6, 60, -14), new Vec3(s * wide, -3, -wide * 0.55), slam), w);
            fore.rotation[0] = (float) mix(fore.rotation[0], -fore.rest(0) + 16 * Math.sin(k * 9 + i) + 44 * slam * ramp(0.5, 1.2, k), w);
            fore.rotation[2] = (float) mix(fore.rotation[2], -fore.rest(2), w);
            if (body.arms[i][2] != null) curl(body.arms[i][2], i, slam > 0.5 ? 46 : -14, 1 - slam);
        }
    }

    // ---- 조각에서 다시 붙기 ----

    private static final String[][] PIECES = {
            {"body", "right_leg", "left_leg", "right_arm", "left_arm", "third_arm", "spare", "head_l_n0", "head_r_n0", "head_n0"},
            {"body", "abdomen", "leg0r_h", "leg3l_h", "leg1l_h", "leg2r_h", "leg0l_h", "leg3r_h", "leg1r_h", "leg2l_h", "ribs", "rider1", "rider2", "head_r", "head_l", "neck"},
            {"hips", "right_leg", "left_leg", "spine", "right_shin", "left_shin", "chest", "right_arm", "left_arm", "c3", "c4", "right_fore", "left_fore", "c1", "c2", "head"},
            {"body", "leg0r_h", "leg1l_h", "leg2r_h", "leg0l_h", "leg1r_h", "leg2l_h", "back", "right_arm", "left_arm", "fan0", "fan7", "fan1", "fan6", "fan2", "fan5", "fan3", "fan4",
                    "c1", "c2", "head_l_n0", "head_r_n0", "head_n0", "crown"},
    };

    /** 회오리 속의 조각이 제자리로 날아와 박힌다. */
    private void gather(double k, DoubleFunction<Vec3> orbit) {
        model.solve();
        if (body.legs > 2) {
            feet(0, 0, 0, Map.of(), 0);
            model.solve();
        }
        String[] list = PIECES[form.ordinal()];
        Map<Bone, Frame> out = new HashMap<>();
        for (int i = 0; i < list.length; i++) {
            Bone b = b(list[i]);
            double u = (k + 0.5 - i / (list.length - 1.0)) / 0.52;
            if (b == none || u >= 1) continue;
            Vec3 home = b.spot(), axis = new Vec3(dice(i, 1) - 0.5, 1, dice(i, 2) - 0.5);
            double e = u <= 0 ? 0 : u * u * (3 - 2 * u);
            out.put(b, Frame.at(mix(orbit.apply(i), home, e), Turn.about(axis, (1 - e) * (5 + 4 * dice(i, 3))), Math.max(0.001, ramp(0, 0.3, u)), home).then(b.frame));
        }
        out.forEach((bone, frame) -> bone.place = frame);
    }

    // ---- 무너지기 ----

    /** 팔다리와 머리가 마디마다 떨어져 나와 굴러 눕는다. */
    private void fall(double k) {
        model.solve();
        Map<Bone, Frame> out = new HashMap<>();
        int i = -1;
        for (Bud bud : BUDS[form.ordinal()]) {
            for (String name : bud.bones) {
                if (name.startsWith("gr") || name.equals("back")) continue;
                i++;
                Bone b = b(name);
                double a = k - 0.05 - 0.3 * dice(i, 71);
                if (b == none || a < 0) continue;
                Vec3 p = b.spot(), away = new Vec3(p.x, 0, p.z).add(0.1, 0, 0.1).normalize();
                double pull = 190, up = 24 * dice(i, 73), rest = 4, y = p.y + up * a - pull * a * a / 2, land = (up + Math.sqrt(up * up + 2 * pull * Math.max(0, p.y - rest))) / pull;
                double h = y > rest ? y : rest + Math.abs(Math.sin((a - land) * 15)) * 3 * Math.exp(-6 * (a - land));
                double far = (26 + 30 * dice(i, 72)) * Math.min(a, land + 0.25 * (1 - Math.exp(-5 * Math.max(0, a - land))));
                boolean upright = name.endsWith("_n0") || name.startsWith("head") || name.equals("crown") || name.equals("neck") || name.matches("c\\d|rider\\d");
                Turn lie = Turn.NONE.toward(Turn.between(b.frame.turn().turn(new Vec3(0, upright ? 1 : -1, 0)), new Vec3(away.x, 0.04, away.z).normalize()), ramp(0, 1, a / (land + 0.08)));
                out.put(b, Frame.at(new Vec3(p.x + away.x * far, h, p.z + away.z * far), lie, 1, p).then(b.frame));
            }
        }
        out.forEach((bone, frame) -> bone.place = frame);
        Bone c = trunk();
        double z = ramp(0.1, 0.55, k);
        b(body.root).position[1] -= (c.pivot(1) - 5) * z * z;
        c.scale[0] *= mix(1, 1.25, z);
        c.scale[1] *= mix(1, 0.4, z);
        c.scale[2] *= mix(1, 1.25, z);
    }
}
