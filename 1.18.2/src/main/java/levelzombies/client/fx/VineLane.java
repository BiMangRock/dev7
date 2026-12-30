package levelzombies.client.fx;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/**
 * 돌진할 길을 양옆에서 긋는 가시덩굴 두 줄. 길을 따라 기어 나가 달려들기 직전에 조이고, 클로리스가 지나가면 튕겨 나며 시든다.
 * 길 한가운데에는 가는 쪽으로 가시 화살표가 차례로 돋고, 길가에는 꽃이 핀다.
 */
final class VineLane implements Garden.Planting {
    private static final String THORN = "chloris_quill";
    private static final String DARK = "_dark";
    /** 덩굴이 길 끝까지 기어가는 데 걸리는 초 */
    private static final double CRAWL = 0.46;
    private static final double HALF_WIDE = 9.4;
    /** 지나간 뒤 튕겨 나며 사라지는 초 */
    private static final double WITHER = 0.5;
    /** 막혀서 끝까지 못 가도 이만큼 뒤에는 사라진다. */
    private static final double LONGEST_RUSH = 1.6;
    private static final int CROWN = 6;
    private static final int PETALS = 50;

    private final List<Vec3> path;
    private final double length;
    private final Vec3 way;
    private final Vec3 side;
    private final int links;
    private final double aim;
    private final int color;
    private final String tone;
    final double to;
    private final Supplier<Vec3> runner;
    /** 마디마다 클로리스가 지나간 때 */
    private final double[] passed;

    /** @param aim    달려들기 시작하는 때 (초)
     *  @param color  꽃과 화살표의 색
     *  @param runner 달리는 클로리스의 자리. 돌진이 끊겼으면 null을 준다. */
    VineLane(List<Vec3> path, double aim, int color, Supplier<Vec3> runner) {
        this.path = path;
        this.aim = aim;
        this.color = color;
        tone = Garden.tone(color);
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
    Vec3 ground(double part, double far) {
        double at = Effect.clamp(part) * (path.size() - 1);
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
        double at = passed[(int) Math.round(Effect.clamp(part) * links)];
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

    /** 그 자리를 클로리스가 지나간 정도. 길 전체의 몇 할까지 달렸는가 */
    double run() {
        int far = 0;
        while (far <= links && passed[far] >= 0) far++;
        return Math.min(1, far / (double) links);
    }

    // ---- 그리기 ----

    @Override
    public void draw(Garden garden, double time) {
        watch(time);
        double head = crawled(time), tight = tight(time);
        for (double part = 0.5 / links; part < Math.min(1, head); part += 1.0 / links) garden.shade(ground(part, 0), 30, 0.62 * (1 - ramp(0, 0.3, since(part, time))));
        for (int edge = -1; edge <= 1; edge += 2) {
            for (int i = 0; i < links && i < head * links; i++) {
                double part = i / (double) links, since = since(part, time), left = 1 - ramp(0.15, WITHER, since), age = time - CRAWL * part;
                Vec3 from = vine(edge, part, time), to = vine(edge, Math.min(head, (i + 1) / (double) links), time);
                double thick = (0.78 - 0.24 * part) * Math.min(1, 0.35 + (head - part) * 7) * left * 1.5;
                if (thick > 0.045) garden.link(from, to, thick, 1.15, i * 1.9, tight > 0.5 && i % 3 == 0);
                if (i % 3 == 1) thorn(garden, from, side.scale(edge * 0.9).subtract(way.scale(0.3)), 0.21 * sprung(age - 0.08) * left);
                if (i % 4 == 2) flower(garden, ground(part, edge * 12.5).add(0, -1, 0), age - 0.05, i * 1.7 + edge, 0.28 * edge, left);
                double run = Math.pow(Math.max(0, Math.cos((part - time * 1.7) * 9)), 6);
                garden.glow(from, 9 + 6 * run + 4 * tight, color, (0.4 * run + 0.3 * tight) * left);
                if (i % 2 == 1 && age > 0 && age < 0.4) garden.plain("bloom_dust" + i % 3, 2 + 14 * age, from, 11 + 12 * age).alpha(0.45 * (1 - age / 0.4));
            }
        }
        crown(garden, time);
        for (int i = 0; i < PETALS; i++) {
            double part = (dice(i, 91) + time * (1.1 + 0.5 * dice(i, 92))) % 1.05;
            if (part > Math.min(1, head)) continue;
            Vec3 place = ground(part, 11 * (dice(i, 94) - 0.5)).add(0, 1.4 + 5 * Math.pow(dice(i, 93), 2), 0);
            garden.plain("w_petal", (time * 12 + i) % 6, place, 5.4 * (1 - ramp(0, 0.25, since(part, time)))).turn(time * 7 + i);
        }
        arrows(garden, time);
        garden.seal(ground(1, 0), 44, Garden.line(0.1, aim, time), color, ramp(0.25, 0.5, time) * (1 - ramp(0.1, WITHER, since(1, time))), 0);
    }

    private void flower(Garden garden, Vec3 place, double age, double turn, double lean, double left) {
        if (age <= 0) return;
        switch (tone) {
            case "ember" -> garden.plant("ember_lit", "open", age * 2, place, 0, turn, lean, 0.38 * left);
            case "teal" -> garden.plant("lily_blue", "open", age * 2, place, 0, turn, lean, 0.4 * left);
            default -> garden.rose(age * 2.4, place, 0, turn, lean, 0.36 * left);
        }
    }

    /** 가는 쪽을 가리키는 가시 화살표. 차례로 돋고 앞으로 물결치며 튄다. */
    private void arrows(Garden garden, double time) {
        int marks = Mth.clamp((int) Math.round((length - 40) / 30), 2, 6);
        for (int i = 0; i < marks; i++) {
            double part = (i + 0.8) / (marks + 0.6), size = sprung(time - CRAWL * part - 0.05) * (1 - ramp(0.15, WITHER, since(part, time)));
            double hop = Math.max(0, 1 - Math.abs(Garden.wrap(time * 1.9 - i * 0.17, 1) - 0.5) * 5);
            if (size < 0.03) continue;
            Vec3 place = ground(part, 0);
            garden.place("bloom/arrow_thorn", "bloom/arrow_thorn_" + tone, null, 0, false, 1, place.add(0, 0.3 + 1.2 * hop, 0), 0, Garden.facing(way), 0, 0.62 * size, 0.62 * size * (1 + 0.4 * hop), 0.5 * size);
            garden.groundLight(Garden.GLOW, 0, place, 34 + 12 * hop).tint(color).alpha((0.25 + 0.4 * hop) * Math.min(1, size));
        }
    }

    /** 돌진이 끝날 자리에 안으로 휜 가시가 솟는다. */
    private void crown(Garden garden, double time) {
        double left = 1 - ramp(0.1, WITHER, since(1, time));
        for (int i = 0; i < CROWN; i++) {
            Vec3 out = around(i * CIRCLE / CROWN, 6, 0);
            thorn(garden, ground(1, 0).add(out).add(0, -1.5, 0), out.scale(-0.25 / 6), (0.24 + 0.06 * (i % 2)) * sprung(time - CRAWL - i * 0.015) * left);
        }
    }

    private static void thorn(Garden garden, Vec3 place, Vec3 lean, double size) {
        garden.place(THORN, THORN + DARK, null, 0, false, 1, place, Math.atan(lean.horizontalDistance()), Math.atan2(lean.x, lean.z), 0, size, size, size);
    }
}
