package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** 감싸는 잎. 잎 여덟 장이 여섯 번 덜컥거리며 닫히고, 꽃잎이 뜯길 때마다 잎에 구멍이 난다. 길이는 1/16블록이다. */
public final class WrapLeaves {
    public static final int LEAVES = 8;
    /** 잎이 서 있는 거리 */
    public static final double AWAY = 97;
    private static final String LEAF = Flora.name("wrap_leaf");
    private static final String GUARD = Flora.name("bud_guard");
    private static final String CRACK = Flora.name("bud_guard_crack");
    private static final double DEEP = 215;
    private static final int JOLTS = 6;
    private static final int JOINTS = 9;
    /** 마디마다 열렸을 때와 닫혔을 때 숙인 각도 */
    private static final float[] OPEN = {-30, -2, -3, -4, -5, -6, -7, -8, -9};
    private static final float[] SHUT = {-4, 8, 12, 14, 15, 15, 14, 13, 12};
    /** 뜯긴 순서대로 구멍이 나는 잎과, 떨어져 나가는 조각 */
    private static final int[] HOLES = {7, 0, 6, 1, 2, 5, 3, 4};
    private static final String[] PIECES = {"w6s1", "w6s2", "w5s1", "w7s1"};
    /** 모델에 있는 보호막 꽃잎의 수 */
    private static final int MODEL_PETALS = 5;
    private static final float GUARD_SIZE = 0.62F;

    private WrapLeaves() {
    }

    public static double angle(int leaf) {
        return leaf * Math.PI / 4 + 0.39;
    }

    private static float ramp(double from, double to, double now) {
        return (float) ChlorisCue.ease(from, to, now);
    }

    /** 닫힌 정도 0~1 */
    public static float closed(ChlorisAsh ash, float partial) {
        float age = ash.stateAge(partial) / 20;
        if (ash.state() == ChlorisAsh.SHUT) return 1;
        if (ash.state() == ChlorisAsh.SPAT) return 1 - ramp(0, 0.45, age);
        boolean torn = ash.state() == ChlorisAsh.TORN;
        float whole = Mth.clamp((ash.tickCount + partial - (torn ? ash.stateAge(partial) : 0) - ChlorisCue.LEAF_RISE) / Math.max(1, ash.number()), 0, 1);
        float steps = whole * JOLTS, step = (float) Math.floor(steps), part = steps - step;
        float jolt = whole > 0 && whole < 1 ? 0.012F * (float) (Math.exp(-part * 7) * Math.sin(part * 50)) : 0;
        float close = 0.95F * Math.min(1, (step + (step < JOLTS ? 0.55F * ramp(0, 0.3, part) + 0.45F * part : 0)) / JOLTS) + jolt;
        return Mth.clamp(torn ? close * (1 - ramp(0, 0.55, age)) : close, 0, 1);
    }

    /** 삼킨 봉오리가 심장처럼 오므라드는 정도 */
    public static float squeeze(ChlorisAsh ash, float partial) {
        return ash.state() == ChlorisAsh.SHUT ? (float) Math.pow(Math.max(0, Math.sin(ash.stateAge(partial) / ChlorisCue.LEAF_SWALLOW * Math.PI * 3)), 2) : 0;
    }

    /** 뜯긴 순서대로 늘어놓은 꽃잎의 번호 */
    public static List<Integer> torn(Chloris chloris) {
        return IntStream.range(0, chloris.petals()).filter(chloris::isTorn).boxed().sorted(Comparator.comparingInt(chloris::tornAt)).toList();
    }

    public static int holeLeaf(int order) {
        return HOLES[order % HOLES.length];
    }

    /** 그 잎에 난 구멍의 자리. 잎의 가운데 땅에서 잰 세상의 방향이다. */
    public static Vec3 hole(ChlorisAsh ash, int leaf, float partial) {
        BoneModel model = pose(ash, leaf, partial);
        Vec3 place = model.place(PIECES[0]);
        double angle = angle(leaf), cos = Math.cos(angle), sin = Math.sin(angle);
        return foot(ash, leaf, partial).add(place.x * cos - place.z * sin, place.y, place.x * sin + place.z * cos);
    }

    private static float risen(ChlorisAsh ash, int leaf, float partial) {
        return ramp(0.2 + leaf * 0.07, 1.6 + leaf * 0.05, (ash.tickCount + partial) / 20);
    }

    private static Vec3 foot(ChlorisAsh ash, int leaf, float partial) {
        double angle = angle(leaf), away = AWAY + leaf % 2 * 2;
        return new Vec3(Math.sin(angle) * away, -DEEP * (1 - risen(ash, leaf, partial)), -Math.cos(angle) * away);
    }

    private static BoneModel pose(ChlorisAsh ash, int leaf, float partial) {
        float close = closed(ash, partial), up = risen(ash, leaf, partial), time = (ash.tickCount + partial) / 20, over = ash.stateAge(partial) / 20;
        boolean torn = ash.state() == ChlorisAsh.TORN, spat = ash.state() == ChlorisAsh.SPAT;
        BoneModel model = Models.get(LEAF);
        model.reset();
        float cut = torn ? ramp(0.15 + 0.08 * leaf, 1.5 + 0.08 * leaf, over) : spat ? ramp(0.6 + 0.06 * leaf, 1.9 + 0.06 * leaf, over) : 0, thrown = 1 - (float) Math.exp(-over * 3);
        for (int i = 0; i < JOINTS; i++) {
            BoneModel.Bone bone = model.bone("w" + i);
            float bent = Mth.lerp(ramp(0, 1, Mth.clamp(close * 1.18 - 0.02 * i, 0, 1)), OPEN[i], SHUT[i]);
            bone.rotation[0] = bent + (1 - up) * 9 + 0.9F * Mth.sin(time * 2.2F + leaf * 1.7F - i * 0.5F) * (1 - 0.6F * close);
            bone.rotation[2] = 1.1F * Mth.sin(time * 1.3F + leaf * 2 - i * 0.4F) * (1 - close);
            if (torn) bone.rotation[0] -= i == 0 ? 34 * thrown : i > 1 ? 7 * thrown * Mth.sin(over * 9 - i * 0.8F + leaf) : 0;
            if (spat && i > 0) bone.rotation[0] -= 9 * (float) Math.exp(-over * 2) * Mth.sin(over * 12 - i * 0.7F) + 3 * ramp(0, 0.5, over);
            // 끝에서부터 바스러져 없어진다.
            float left = Mth.clamp((1 - cut) * (JOINTS + 1) - i, 0, 1);
            if (left < 1) java.util.Arrays.fill(bone.scale, Math.max(0.001F, left));
        }
        if (ash.source() instanceof Chloris chloris && !spat) {
            List<Integer> gone = torn(chloris);
            float mends = ash.state() == ChlorisAsh.SHUT ? 0 : 1 - ramp(ChlorisCue.LEAF_RISE + ash.number() - 20, ChlorisCue.LEAF_RISE + ash.number(), torn ? 0 : ash.tickCount + partial);
            for (int i = 0; i < gone.size(); i++) {
                if (holeLeaf(i) != leaf) continue;
                float since = (chloris.tickCount - chloris.tornAt(gone.get(i)) + partial) / 20, size = Math.max(0.001F, 1 - mends * ramp(0.05 * i, 0.22, since));
                for (int j = 0; j < 3 + i % 2; j++) java.util.Arrays.fill(model.bone(PIECES[j]).scale, size);
            }
        }
        return model;
    }

    static void draw(ChlorisAsh ash, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float squeeze = squeeze(ash, partial);
        int bright = Math.max(light, LightTexture.pack(5, 5));
        for (int i = 0; i < LEAVES; i++) {
            if (risen(ash, i, partial) <= 0) continue;
            pose(ash, i, partial);
            Vec3 foot = foot(ash, i, partial);
            float size = 1 + 0.04F * (i % 2);
            pose.pushPose();
            pose.translate(foot.x / 16, foot.y / 16, foot.z / 16);
            pose.mulPose(Vector3f.YP.rotation((float) -angle(i)));
            pose.scale(size * (1 - 0.1F * squeeze), size * (1 - 0.13F * squeeze), size * (1 - 0.1F * squeeze));
            Models.render(LEAF, pose, buffers, bright);
            pose.popPose();
        }
        if (ash.source() instanceof Chloris chloris) guard(ash, chloris, partial, pose, buffers, bright);
    }

    /** 클로리스를 감싼 꽃잎 보호막. 뜯긴 꽃잎은 갈라진 채 뒤집히며 날아간다. */
    private static void guard(ChlorisAsh ash, Chloris chloris, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean holds = ash.state() == ChlorisAsh.CLOSING || ash.state() == ChlorisAsh.SHUT;
        float time = (ash.tickCount + partial) / 20, grown = ramp(0.6, 1.5, time) * (holds ? 1 : 1 - ramp(0, 0.35, ash.stateAge(partial) / 20));
        float hit = Math.max(0, chloris.hurtTime - partial) / 10;
        int count = chloris.petals();
        for (int i = 0; i < count; i++) {
            float off = chloris.isTorn(i) ? (chloris.tickCount - chloris.tornAt(i) + partial) / 20 : -1, size = off < 0 ? grown : 1 - ramp(0.45, 0.9, off);
            if (size < 0.02F) continue;
            int drawn = i % MODEL_PETALS;
            BoneModel model = Models.get(GUARD);
            model.reset();
            model.hide(name -> name.matches("p\\d_0") && !name.equals("p" + drawn + "_0"));
            BoneModel.Bone petal = model.bone("p" + drawn + "_0");
            petal.rotation[0] += -30 * (1 - grown) + 1.5F * Mth.sin(time * 2 + i) - 5 * hit * Math.abs(Mth.sin(time * 30));
            for (int j = 1; j < 4; j++) model.bone("p" + drawn + "_" + j).rotation[0] += 1.4F * Mth.sin(time * 2 + i - j);
            if (off >= 0) {
                double angle = drawn * Math.toRadians(360.0 / MODEL_PETALS), far = 90 * off;
                petal.position[0] -= (float) (Math.sin(angle) * far);
                petal.position[2] -= (float) (Math.cos(angle) * far);
                petal.position[1] += 60 * off - 110 * off * off;
                petal.rotation[0] -= 260 * off;
                petal.rotation[2] += 120 * off;
            }
            java.util.Arrays.fill(petal.scale, size);
            pose.pushPose();
            // 꽃잎이 다섯 장보다 많으면 둘레에 고르게 다시 벌려 놓는다.
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - chloris.yBodyRot - chloris.petalAngle(i) - 360F * drawn / MODEL_PETALS));
            pose.scale(GUARD_SIZE, GUARD_SIZE, GUARD_SIZE);
            Models.render(GUARD, off >= 0 || hit > 0.4F ? CRACK : GUARD, pose, buffers, light);
            pose.popPose();
        }
    }

    /** 그 꽃잎이 있는 쪽. 세상의 방향이다. */
    public static Vec3 petalWay(Chloris chloris, int petal) {
        return Vec3.directionFromRotation(0, chloris.yBodyRot + chloris.petalAngle(petal));
    }
}
