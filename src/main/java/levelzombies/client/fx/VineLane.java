package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.Models;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 돌진할 길을 양옆에서 긋는 가시덩굴 두 줄. 길을 따라 기어 나가 달려들기 직전에 조이고, 클로리스가 지나가면 튕겨 나며 시든다. */
final class VineLane extends Effect {
    private static final String LINK = "chloris_root_link";
    private static final String THORN = "chloris_quill";
    private static final String DARK = "_dark";
    private static final double LINK_LENGTH = 16.6;
    /** 덩굴이 길 끝까지 기어가는 데 걸리는 초 */
    private static final double CRAWL = 0.46;
    private static final double HALF_WIDE = 9.4;
    /** 지나간 뒤 튕겨 나며 사라지는 초 */
    private static final double WITHER = 0.5;
    /** 막혀서 끝까지 못 가도 이만큼 뒤에는 사라진다. */
    private static final double LONGEST_RUSH = 1.6;
    private static final int CROWN = 6;
    private static final int[] PETALS = {0x9050B0, 0xC83C78, 0x603070, 0xE868A0};

    private final List<Vec3> path;
    private final double length;
    private final Vec3 way;
    private final Vec3 side;
    private final int links;
    private final double aim;
    private final Supplier<Vec3> runner;
    /** 마디마다 클로리스가 지나간 때 */
    private final double[] passed;

    /** @param aim    달려들기 시작하는 때 (초)
     *  @param runner 달리는 클로리스의 자리. 돌진이 끊겼으면 null을 준다. */
    VineLane(List<Vec3> path, double aim, Supplier<Vec3> runner) {
        this.path = path;
        this.aim = aim;
        this.runner = runner;
        Vec3 gap = path.get(path.size() - 1).subtract(path.get(0)).multiply(1, 0, 1);
        length = gap.length();
        way = gap.normalize();
        side = new Vec3(-way.z, 0, way.x);
        links = Mth.clamp((int) Math.round(length / 8), 4, 30);
        passed = new double[links + 1];
        Arrays.fill(passed, -1);
        to = aim + LONGEST_RUSH + WITHER;
    }

    // ---- 모양 ----

    /** 길을 따라 part만큼 가서 옆으로 far만큼 벗어난 땅 */
    private Vec3 ground(double part, double far) {
        double at = clamp(part) * (path.size() - 1);
        int i = Math.min(path.size() - 2, (int) at);
        Vec3 flat = Bits.mix(path.get(i), path.get(i + 1), at - i).add(side.scale(far));
        return new Vec3(flat.x, Math.max(height(at - 0.5), height(at + 0.5)), flat.z);
    }

    /** 턱에서 땅속으로 들어가지 않게, 두 칸 가운데 높은 쪽 높이로 본다. */
    private double height(double at) {
        double inside = Mth.clamp(at, 0, path.size() - 1);
        return Math.max(path.get((int) inside).y, path.get((int) Math.ceil(inside)).y);
    }

    private static double crawled(double time) {
        return 1.02 * Math.min(1, time / CRAWL);
    }

    private double tight(double time) {
        return ramp(aim - 0.16, aim - 0.02, time);
    }

    /** 클로리스가 그곳을 지나간 뒤의 초. 아직이면 0보다 작다. */
    private double since(double part, double time) {
        double at = passed[(int) Math.round(clamp(part) * links)];
        return at < 0 ? -1 : time - at;
    }

    private void watch(double time) {
        if (time < aim) return;
        Vec3 now = runner.get();
        double along = now == null ? 0 : now.subtract(path.get(0)).dot(way) / length;
        boolean over = now == null || time > aim + LONGEST_RUSH;
        for (int i = 0; i <= links; i++) {
            // 돌진은 줄의 끝보다 조금 앞에서 멈춘다.
            double part = i / (double) links;
            if (passed[i] < 0 && (over || along > 0.02 && along + 0.03 + 0.09 * part >= part)) passed[i] = time;
        }
    }

    /** 덩굴 한 줄의 part 자리. 기어가는 머리는 뱀처럼 쳐들고, 지나간 자리는 바깥으로 튕긴다. */
    private Vec3 vine(int edge, double part, double time) {
        double at = part * length, head = crawled(time), since = since(part, time);
        double wave = Math.sin(at * 0.17 - edge * 1.1 + Math.min(time, aim) * 5 * (1 - part * 0.5));
        double raised = head < 1 ? ramp(0.18, 0, head - part) : 0, lash = ramp(0, 0.12, since) * (1 - ramp(0.12, WITHER, since));
        double ends = Math.min(1, (1 - part) * 6 + 0.12) * Math.min(1, 0.45 + part * 7);
        double far = edge * ((HALF_WIDE + 2 * wave) * (1 - 0.3 * tight(time)) * ends + 7 * lash);
        return ground(part, far).add(0, 1.9 + 1.1 * Math.sin(at * 0.23 + edge * 2) + 7 * raised + 13 * lash, 0);
    }

    /** 튀어나오듯 자라 살짝 줄어드는 크기 */
    private static double sprung(double age) {
        return age <= 0 ? 0 : age < 0.1 ? 1.35 * Math.sin(age * 19) : 1 + 0.28 * Math.exp((0.1 - age) * 16);
    }

    // ---- 그리기 ----

    @Override
    void draw(Painter painter, double time) {
        watch(time);
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Models.get(LINK).reset();
        Models.get(THORN).reset();
        double head = crawled(time);
        for (int edge = -1; edge <= 1; edge += 2) {
            for (int i = 0; i < links && i < head * links; i++) {
                double part = i / (double) links, left = 1 - ramp(0.15, WITHER, since(part, time));
                Vec3 from = vine(edge, part, time), to = vine(edge, Math.min(head, (i + 1) / (double) links), time), gap = to.subtract(from);
                double thick = (0.78 - 0.24 * part) * Math.min(1, 0.35 + (head - part) * 7) * left;
                if (gap.length() < 0.3 || thick < 0.03) continue;
                PoseStack pose = painter.poseAt(Bits.mix(from, to, 0.5));
                pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(gap.x, gap.z)));
                pose.mulPose(Vector3f.XP.rotation((float) -Math.asin(gap.y / gap.length())));
                pose.mulPose(Vector3f.ZP.rotation(i * 0.9F));
                pose.scale((float) thick, (float) thick, (float) (gap.length() / LINK_LENGTH));
                Models.render(LINK, LINK + DARK, pose, buffers, painter.lightAt(from));
                if (i % 3 == 1) thorn(painter, buffers, from, side.scale(edge * 0.9).subtract(way.scale(0.3)), 0.21 * sprung(time - CRAWL * part - 0.08) * left);
            }
        }
        crown(painter, buffers, time);
        buffers.endBatch();
        // 모델을 그리면 이펙트용 그리기 상태가 풀린다.
        Painter.setUp();
    }

    /** 돌진이 끝날 자리에 안으로 휜 가시가 솟는다. */
    private void crown(Painter painter, MultiBufferSource buffers, double time) {
        double left = 1 - ramp(0.1, WITHER, since(1, time));
        for (int i = 0; i < CROWN; i++) {
            Vec3 out = around(i * CIRCLE / CROWN, 6, 0);
            thorn(painter, buffers, ground(1, 0).add(out).add(0, -1.5, 0), out.scale(-0.25 / 6), (0.24 + 0.06 * (i % 2)) * sprung(time - CRAWL - i * 0.015) * left);
        }
    }

    private static void thorn(Painter painter, MultiBufferSource buffers, Vec3 place, Vec3 lean, double size) {
        if (size < 0.01) return;
        PoseStack pose = painter.poseAt(place);
        pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(lean.x, lean.z)));
        pose.mulPose(Vector3f.XP.rotation((float) Math.atan(lean.horizontalDistance())));
        pose.scale((float) size, (float) size, (float) size);
        Models.render(THORN, THORN + DARK, pose, buffers, painter.lightAt(place));
    }

    /** 덩굴 밑의 그늘과 땅의 금. 덩굴보다 먼저 그린다. */
    void shade(Strokes strokes, double time) {
        double head = crawled(time);
        for (double part = 0.5 / links; part < Math.min(1, head); part += 1.0 / links) {
            double left = 1 - ramp(0, 0.3, since(part, time));
            strokes.ground("bloom_glow", 0, ground(part, 0), 30).alpha(0.62 * left);
            for (int edge = -1; edge <= 1; edge += 2) strokes.ground("bloom_glow", 0, ground(part, vine(edge, part, time).subtract(ground(part, 0)).dot(side)), 17).alpha(0.55 * left);
        }
        double age = time - CRAWL, left = 1 - ramp(0.1, WITHER, since(1, time));
        if (age > 0) strokes.ground("bloom_crack", Math.min(4.9, age * 24), ground(1, 0), 30).alpha(left);
    }

    /** 길을 따라 쓸려 가는 꽃잎, 마디를 타고 흐르는 빛, 튀는 흙 */
    void sweep(Strokes strokes, double time) {
        double head = crawled(time), tight = tight(time);
        for (int edge = -1; edge <= 1; edge += 2) {
            for (int i = 0; i < links && i < head * links; i++) {
                double part = i / (double) links, left = 1 - ramp(0.15, WITHER, since(part, time)), run = Math.pow(Math.max(0, Math.cos((part - time * 1.7) * 9)), 6);
                Vec3 place = vine(edge, part, time);
                strokes.light("bloom_glow", 0, place, 9 + 6 * run + 4 * tight).tint(0xFF3C80).alpha((0.4 * run + 0.3 * tight) * left);
                double age = time - CRAWL * part;
                if (i % 2 == 0 || age > 0.4) continue;
                strokes.plain("bloom_dust" + i % 3, 2 + 14 * age, place, 11 + 12 * age).alpha(0.45 * (1 - age / 0.4));
                double high = 1 + 40 * age * (0.5 + dice(i, edge)) - 120 * age * age;
                if (high > 0.2) strokes.plain("bloom_chunk", i % 4, ground(part, edge * (HALF_WIDE + 22 * age)).add(0, high, 0), 2.6).turn(age * 11 + i);
            }
        }
        for (int i = 0; i < 70; i++) {
            double part = (dice(i, 91) + time * (1.1 + 0.5 * dice(i, 92))) % 1.05;
            if (part > Math.min(1, head)) continue;
            double left = (1 - ramp(0, 0.25, since(part, time))) * Math.min(1, Math.min(part, 1.05 - part) * 9), size = (1.9 + 0.9 * dice(i, 95)) * left;
            Vec3 place = ground(part, 11 * (dice(i, 94) - 0.5) * (1 - 0.25 * tight)).add(0, 1.4 + 5 * Math.pow(dice(i, 93), 2) * (1 + 0.5 * Math.sin(time * 9 + i)), 0);
            // 카메라를 보지 않고 데굴데굴 구르며 날린다.
            double spin = time * 7 + i, tip = Math.sin(time * 8 + i * 2) * 0.9;
            Vec3 along = way.scale(Math.cos(spin)).add(side.scale(Math.sin(spin))), across = new Vec3(-along.z * Math.cos(tip), Math.sin(tip), along.x * Math.cos(tip));
            if (size > 0.05) strokes.plain("bloom_petal", 0, place, 1).lay(across.scale(size), along.scale(size * 1.3)).tint(PETALS[i % PETALS.length]);
        }
        double left = 1 - ramp(0.1, WITHER, since(1, time)), age = time - CRAWL;
        strokes.light("bloom_glow", 0, ground(1, 0).add(0, 5, 0), 30).tint(0xFF2C78).alpha(0.3 * ramp(0, 0.15, age) * left);
        strokes.erupt(ground(1, 0), age, 7, 0xFF4C90);
    }
}
