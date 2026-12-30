package levelzombies.client.fx;

import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisBriar;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisMirage;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.HardChloris;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;

import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.ChlorisScenes.blend;
import static levelzombies.client.fx.Garden.EMBER;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.HOT;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.PINK;
import static levelzombies.client.fx.Garden.TEAL;
import static levelzombies.client.fx.Garden.VENOM;
import static levelzombies.client.fx.Garden.WARN;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.flat;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 시든 클로리스의 장면. 길이는 1/16블록, 앞은 -Z다. */
final class ChlorisWitheredScenes {
    private static final int THORN = 0xFF4A88;
    /** 광폭화한 동안 돌진할 길의 색 */
    private static final int SILVER = 0x90B8F0;
    /** 돌진한 길에 덩굴이 남아 있는 초 */
    private static final double TRACE = 6.5;
    private static final double REST_SECONDS = 3.2;

    /** 포자 돌풍의 가루. places와 같은 순서다. */
    private enum Spore {
        MIRAGE("bloom_mirage", 0xB868FF, "pod_mirage", 2),
        EMBERS("bloom_ember", 0xFF8838, "pod_ember", 1),
        TICKLE("bloom_tickle", 0xFFDC60, "pod_tickle", 0);

        private final String dust;
        private final int color;
        private final String pod;
        private final int icon;

        Spore(String dust, int color, String pod, int icon) {
            this.dust = dust;
            this.color = color;
            this.pod = pod;
            this.icon = icon;
        }
    }

    private final ChlorisScenes scene;
    private final SceneView view;
    private final List<Vec3> places;

    ChlorisWitheredScenes(ChlorisScenes scene) {
        this.scene = scene;
        view = scene.view;
        places = scene.places;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case LINE -> line();
            case RUSH -> rush();
            case REST -> rest();
            case FLIGHT -> flight();
            case RINGED -> ringed();
            case PRICKLE -> prickle();
            case CAGE -> cage();
            case GLOOM -> gloom();
            case VENOM -> venom();
            case SPIKE -> spike();
            case LEECH -> leech();
            case GUST -> gust();
            case SCRATCH -> scratch();
            case BLAZE -> blaze();
            case HALL -> hall();
            case MOTHS -> moths();
            default -> new ChlorisAshenScenes(scene).fill(cue);
        }
    }

    private boolean isIn(Chloris.Action action) {
        return scene.chloris != null && scene.chloris.isAlive() && scene.chloris.action() == action;
    }

    private void follow() {
        if (scene.source != null) view.follow(scene.source.getId());
    }

    private static float partial() {
        return Minecraft.getInstance().getFrameTime();
    }

    private Vec3 body() {
        return scene.chloris.getPosition(partial());
    }

    /** 동작이 끝난 때부터 seconds 동안 옅어지는 값 */
    private final class Fade {
        private final Chloris.Action action;
        private final double seconds;
        private double over = -1;

        private Fade(Chloris.Action action, double seconds) {
            this.action = action;
            this.seconds = seconds;
        }

        private double at(double time) {
            // 동작은 장면보다 조금 늦게 전해질 수 있다.
            if (over < 0 && time > 0.3 && !isIn(action)) over = time;
            return over < 0 ? 1 : 1 - ramp(0, seconds, time - over);
        }
    }

    // ---- 돌진 ----

    /** 가시덩굴 두 줄이 달려들 길의 양옆으로 기어 나가고, 길을 조이는 순간 달려든다. 지나간 길에는 장미 덩굴이나 꼬리가 남는다. */
    private void line() {
        boolean burns = isIn(Chloris.Action.BURN), dances = isIn(Chloris.Action.DANCE), fake = scene.chloris instanceof ChlorisMirage;
        double aim = (burns ? ChlorisCue.BURN_AT - 1 : ChlorisCue.CHARGE_AIM) / 20.0;
        int color = burns ? EMBER : fake ? TEAL : scene.chloris != null && scene.chloris.isRaging() ? SILVER : PINK;
        VineLane lane = new VineLane(places, aim, color, () -> !isIn(Chloris.Action.CHARGE) && !isIn(Chloris.Action.DANCE) && !isIn(Chloris.Action.BURN) ? null : view.local(body()));
        scene.garden(lane.to, lane);
        Vec3 end = lane.ground(1, 0);
        double[] arrived = {-1};
        if (burns) {
            cracks(lane, aim);
            return;
        }
        scene.garden(aim + (dances ? 2.4 : TRACE), (garden, time) -> {
            double run = time < aim ? 0 : lane.run();
            if (run <= 0) return;
            if (run >= 1 && arrived[0] < 0) arrived[0] = time;
            if (dances) {
                tails(garden, lane, time, run, color, arrived[0] < 0 ? 1 : 1 - ramp(0.1, 1, time - arrived[0]));
                return;
            }
            // 지나온 길의 장미 덩굴. 지치기 시작할 때 세 줄이 함께 달아오른다.
            double tired = scene.chloris.action() == Chloris.Action.STAGGER ? (scene.chloris.tickCount - scene.chloris.actionStart() + partial()) / 20 : -1;
            double close = tired < 0 ? 0 : 1 - ramp(0.3, 1.1, tired), left = 1 - ramp(aim + TRACE - 1, aim + TRACE, time);
            List<Vec3> vine = new ArrayList<>();
            for (int i = 0; i <= 14; i++) vine.add(lane.ground(run * i / 14, 5 * Math.sin(i * 1.3 + places.get(1).x)).add(0, 1.8 + 1.4 * Math.sin(i * 2.1), 0));
            garden.vine(vine, 1, (4.4 + 2 * close) * left, 0.25 + 0.75 * close);
            if (arrived[0] < 0) return;
            garden.shock(end, time - arrived[0], 110, PINK, 0.5);
            garden.petals(end.add(0, 12, 0), time - arrived[0] + 0.06, 24, 46, end.x);
        });
    }

    /** 무도회에서 달려든 자리에 남는 물결 꼬리 셋 */
    private void tails(Garden garden, VineLane lane, double time, double run, int color, double alpha) {
        if (alpha < 0.02) return;
        for (int s = -1; s <= 1; s++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= 16; i++) {
                double part = run * i / 16;
                points.add(lane.ground(part, s * (8 * Math.sin(part * 9 + s) + 9)).add(0, 24 + 9 * Math.sin(part * 7 + s * 2 + time * 2), 0));
            }
            garden.ribbon("w_slash", points, part -> 2 + 8 * part, s == 0 ? blend(color, 0xFFFFFF, 0.4) : color, 0.85 * alpha, true);
        }
    }

    /** 불타는 돌진의 길은 속에서부터 달아오른다. */
    private void cracks(VineLane lane, double aim) {
        scene.garden(aim + 3.9, (garden, time) -> {
            double heat = ramp(0.05, aim, time);
            for (int i = 0; i < 12; i++) {
                double part = (i + 0.5) / 12, open = ramp(part * 0.5, part * 0.5 + 0.3, time) * (1 - ramp(2.6, 3.8, time - aim));
                Vec3 place = lane.ground(part, 0);
                garden.ground("bloom_crack", Math.min(4.9, 6 * open), place, 26).turn(i * 2.1).tint(0xFFA040).alpha(open);
                garden.groundLight(GLOW, 0, place, 36).tint(0xFF5010).alpha(open * (0.25 + 0.5 * heat));
            }
        });
    }

    /** 몸이 꽃잎 창으로 변한다. 겨눌 때는 꽃잎이 모여들고 달릴 때는 소용돌이 꼬리를 끈다. */
    private void rush() {
        follow();
        double aim = ChlorisCue.CHARGE_AIM / 20.0, leg = ChlorisCue.CHARGE_LEG / 20.0, run = 0.5;
        Fade fade = new Fade(Chloris.Action.CHARGE, 0.2);
        scene.garden(30, (garden, time) -> {
            double left = fade.at(time);
            if (left < 0.02) return;
            double now = (scene.chloris.tickCount - scene.chloris.actionStart() + partial()) / 20 % leg;
            double rush = bump(aim - 0.06, aim + 0.04, aim + run - 0.02, aim + run + 0.2, now) * left, wind = bump(0.05, 0.4, aim - 0.08, aim + 0.02, now) * left;
            double size = Math.max(rush, 0.55 * wind);
            if (size < 0.03) return;
            Vec3 way = forward(), middle = way.scale(16 * rush).add(0, 20, 0);
            garden.place("bloom/thorn_lance", "bloom/thorn_lance", "idle", time * (1 + rush), true, 32, middle, 0, Garden.facing(way), 0, 0.42 * size + 0.06, 0.42 * size + 0.06, 0.62 * size);
            if (rush <= 0.2) {
                for (int i = 0; i < 26; i++) {
                    double part = wrap(time * 1.6 + i / 26.0, 1), angle = i * 2.4 + part * 5, far = 44 * (1 - part);
                    garden.plain("w_petal", (time * 12 + i) % 6, middle.add(Math.sin(angle) * far, (dice(i, 2) - 0.5) * 40 * (1 - part), Math.cos(angle) * far), 7).turn(angle).alpha(wind * Math.min(1, part * 4));
                }
                return;
            }
            Vec3 tip = middle.add(way.scale(34)), side = new Vec3(-way.z, 0, way.x);
            for (int s = 0; s < 5; s++) {
                List<Vec3> points = new ArrayList<>();
                for (int i = 0; i <= 12; i++) {
                    double part = i / 12.0, angle = s * CIRCLE / 5 + time * 16 - (1 - part) * 3.4, far = 4 + 20 * Math.pow(1 - part, 0.6);
                    points.add(tip.add(way.scale(-78 * (1 - part))).add(side.scale(Math.sin(angle) * far)).add(0, Math.cos(angle) * far, 0));
                }
                garden.ribbon("w_slash", points, part -> 2 + 7 * part, s % 2 == 0 ? PINK : HOT, 0.85 * rush, true);
            }
            garden.glow(tip, 60, PINK, 0.7 * rush);
            garden.light("bloom_star", 2, tip, 26).tint(0xFFD0E0).alpha(rush);
        });
    }

    /** 몸이 향하는 쪽 */
    private Vec3 forward() {
        Chloris chloris = scene.chloris;
        Vec3 here = body(), there = here.add(Vec3.directionFromRotation(0, Mth.rotLerp(partial(), chloris.yBodyRotO, chloris.yBodyRot)));
        return flat(view.local(there).subtract(view.local(here))).normalize();
    }

    private void rest() {
        follow();
        double[] over = {-1};
        scene.garden(REST_SECONDS + 1, (garden, time) -> {
            if (over[0] < 0 && time > 0.3 && !isIn(Chloris.Action.STAGGER)) over[0] = time;
            double left = over[0] < 0 ? 1 : 1 - ramp(0, 0.3, time - over[0]);
            if (left < 0.05) return;
            garden.rest(NONE, time, REST_SECONDS);
            garden.petals(new Vec3(0, 26, 0), time, 46, 40, 5);
            for (int i = 0; i < 18; i++) {
                double part = wrap(time * 0.4 + dice(i, 3), 1);
                garden.plain("w_petal", (part * 14 + i) % 6, new Vec3(22 * (dice(i, 8) - 0.5) + 5 * Math.sin(part * 7 + i), 44 * (1 - part) + 1, 22 * (dice(i, 9) - 0.5)), 6.5)
                        .turn(part * 6 + i).alpha(left * (1 - ramp(REST_SECONDS - 0.3, REST_SECONDS, time)) * Math.min(1, part * 5));
            }
        });
    }

    // ---- 가시 비행 ----

    /** 도는 동안 날개 끝에서 붉은 꼬리가 끌리고 꽃잎이 뿌려진다. */
    private void flight() {
        follow();
        List<Vec3> past = new ArrayList<>();
        Fade fade = new Fade(Chloris.Action.CIRCLE, 0.5);
        double from = ChlorisCue.CIRCLE_FROM / 20.0, to = ChlorisCue.CIRCLE_TO / 20.0;
        scene.garden(to + 1, (garden, time) -> {
            double left = fade.at(time) * (1 - ramp(to, to + 0.5, time));
            if (scene.chloris == null || left < 0.02 || time < from) return;
            // 1초에 40번만 자리를 적는다.
            int count = (int) ((time - from) * 40);
            while (past.size() <= count) past.add(body());
            int last = past.size() - 1;
            for (int s = 0; s < 3 && last > 2; s++) {
                List<Vec3> points = new ArrayList<>();
                for (int i = Math.max(0, last - 28); i <= last; i += i == last ? 1 : Math.min(2, last - i)) {
                    Vec3 here = view.local(past.get(i)), way = flat(view.local(past.get(Math.min(last, i + 1))).subtract(view.local(past.get(Math.max(0, i - 1))))).normalize();
                    points.add(s == 2 ? here.add(0, 14, 0) : here.add(new Vec3(-way.z, 0, way.x).scale(s == 0 ? 24 : -24)).add(0, s == 0 ? 32 : 48, 0));
                }
                boolean shade = s == 2;
                garden.ribbon("w_slash", points, part -> (shade ? 20 : 6) * part, shade ? 0x3A1040 : PINK, left * (shade ? 0.75 : 0.9), !shade);
            }
            for (int i = 0; i < 70; i++) {
                double age = wrap(time * 0.8 + i / 70.0, 1) / 0.8;
                int born = (int) ((time - age - from) * 40);
                if (born < 0 || born > last) continue;
                Vec3 place = view.local(past.get(born)).add(26 * (dice(i, 6) - 0.5) + 4 * Math.sin(age * 6 + i), 26 * dice(i, 4) - 46 * age * (0.5 + 0.5 * dice(i, 5)), 26 * (dice(i, 7) - 0.5));
                garden.plain("w_petal", (age * 12 + i) % 6, place, 7.4 - i % 3).turn(age * 5 + i).alpha(left * (1 - ramp(0.9, 1.25, age)));
            }
        });
    }

    /** 울타리가 닫히는 순간 가시마다 달아오르고 가운데로 꽃잎이 몰아친다. */
    private void ringed() {
        scene.garden(1, (garden, time) -> {
            garden.shock(NONE, time, 210, PINK, 0.7);
            for (Vec3 place : places) garden.glow(place.add(0, 9, 0), 52, PINK, 0.7 * bump(0, 0.1, 0.25, 0.9, time));
        });
    }

    // ---- 가시 ----

    /** 가시 하나가 창처럼 떨어져 박히며 장미가 솟고, 다시 땅이 달아오르며 큰 가시덩굴이 자란다. */
    private void prickle() {
        boolean grows = scene.source instanceof ChlorisBriar briar && briar.grows();
        double landed = 0.3, cracked = ChlorisBriar.CRACK_AT / 20.0, grown = ChlorisBriar.REGROW_AT / 20.0, seed = dice(scene.show.origin().x, scene.show.origin().z) * 9;
        scene.garden(grows ? grown + 1.8 : landed + 1.8, (garden, time) -> {
            if (scene.source != null && !scene.source.isAlive() && time < cracked) return;
            if (time < landed) {
                double part = time / landed, high = 48 * (1 - part * part) + 2;
                Vec3 place = new Vec3(0, high, 0);
                garden.thorn(place, 0.85);
                garden.streak(place.add(0, 34, 0), place, 4, HOT, 0.9);
                for (int i = 0; i < 5; i++) {
                    double angle = i * CIRCLE / 5 + seed;
                    garden.plant("st_hot", null, 0, around(angle, 3, 0.6), -1.35, -angle, 0, 0.42 * part);
                }
                return;
            }
            garden.shade(NONE, 34, 0.5);
            garden.shock(NONE, time - landed, 40, PINK, 0.4);
            garden.petals(new Vec3(0, 3, 0), time - landed, 7, 16, seed);
            if (time < 0.8) garden.erupt(NONE, time - landed, 6, THORN);
            if (!grows || time < cracked) return;
            double open = ramp(cracked, grown, time), gone = 1 - ramp(grown, grown + 0.5, time), age = time - grown;
            garden.seal(NONE, 46, open, PINK, open * gone, 0);
            garden.erupt(NONE, age, 15, THORN);
            garden.shock(NONE, age, 74, HOT);
            garden.petals(new Vec3(0, 8, 0), age, 14, 30, seed + 3);
        });
    }

    // ---- 뿌리 감옥 ----

    /** 굵은 뿌리 셋이 클로리스에게서 흙을 밀며 달려오고, 발밑의 꽃이 다 달아오르면 감옥이 솟는다. */
    private void cage() {
        double risen = ChlorisBriar.CAGE_AT / 20.0, crawl = 0.42;
        Vec3 from = places.isEmpty() ? new Vec3(0, 0, -60) : places.get(0), way = flat(from.scale(-1)).normalize(), foot = from.add(way.scale(12)), side = new Vec3(-way.z, 0, way.x);
        ChlorisBriar cage = scene.source instanceof ChlorisBriar briar ? briar : null;
        double[] over = {-1};
        int[] hits = {0};
        double[] hitAt = new double[ChlorisBriar.CAGE_HITS];
        scene.garden(12, (garden, time) -> {
            double age = time - risen;
            if (over[0] < 0 && time > 0.3 && (cage == null || cage.isOver() || !cage.isAlive())) over[0] = time;
            if (cage != null) while (hits[0] < Math.min(hitAt.length, cage.hits())) hitAt[hits[0]++] = time;
            garden.erupt(foot, time, 14, THORN);
            garden.shock(foot, time, 96, PINK);
            if (time < 1.4) for (int s = -1; s <= 1; s++) crawl(garden, foot, side, s, time, crawl);
            if (over[0] >= 0 && age < 0) return;
            double warn = bump(0.05, 0.25, risen, risen + 0.15, time);
            garden.seal(NONE, 70, Garden.line(0.1, risen, time), blend(PINK, WARN, Garden.line(0.3, risen, time)), warn, 0);
            if (time > 0.2 && age < 0.15) teeth(garden, time, age);
            if (age < 0) return;
            double out = over[0] < 0 ? -1 : time - over[0];
            garden.shade(NONE, 66, 0.7 * (1 - ramp(0, 0.6, out)));
            garden.erupt(NONE, age, 20, 0xFF5CA0);
            garden.shock(NONE, age, 130, HOT);
            garden.petals(new Vec3(0, 36, 0), age - 0.2, 26, 34, 3);
            garden.glow(new Vec3(0, 22, 0), 74, PINK, 0.3 * (1 - ramp(0, 0.3, out)));
            for (int i = 0; i < hitAt.length; i++) {
                // 감옥은 자기 방향대로 서 있다.
                double angle = (cage == null ? 0 : Math.toRadians(cage.getYRot())) + i * CIRCLE / 3, since = i < hits[0] ? time - hitAt[i] : -1;
                Vec3 bud = new Vec3(-Math.sin(angle) * 14.5, 21, -Math.cos(angle) * 14.5);
                if (since < 0 && out < 0) garden.glow(bud, 20 + 4 * Math.sin(time * 12), HOT, ramp(0.6, 0.8, age));
                garden.sparks(bud, since, 20, 26, HOT, i);
                if (since >= 0 && since < 0.5) garden.light("w_burst", Math.min(6, since * 14), bud, 40).tint(HOT).alpha(1 - ramp(0.2, 0.5, since));
            }
            garden.petals(new Vec3(0, 26, 0), out, 50, 52, 8);
            garden.shock(NONE, out, 120, 0xFFE0C0);
        });
    }

    private static void crawl(Garden garden, Vec3 foot, Vec3 side, int s, double time, double crawl) {
        DoubleFunction<Vec3> path = part -> garden.land(flat(mix(foot, NONE, part)).add(side.scale(s * 20 * Math.sin(part * Math.PI) + 5 * Math.sin(part * 14 + s))));
        garden.root(part -> path.apply(part).add(0, 5.5 * bump(0, 0.1, 0.2, 0.75, time * 2.6 - part) - 2.4, 0), 24, part -> 0.62 * (1 - 0.3 * part), false, Garden.line(0, crawl, time));
        garden.soil(ground -> {
            for (int i = 0; i < 14; i += 2) {
                double age = time - i / 14.0 * crawl, up = bump(0, 0.1, 0.3, 0.85, age);
                if (up > 0.02) Garden.block(ground, path.apply(i / 14.0).add(0, -6 + 5.5 * up, 0), 0.7 * up * (dice(i, s + 9) - 0.3), i * 1.3 + s, 0.7 * up * (dice(i, s + 4) - 0.5), 0.36, 0.6, 0.36);
            }
        });
        for (int i = 0; i < 14; i++) {
            double age = time - i / 14.0 * crawl;
            if (age < 0 || age > 0.5) continue;
            Vec3 place = path.apply(i / 14.0);
            garden.plain("bloom_dust" + i % 3, 2 + 12 * age, place.add(0, 5, 0), 16).alpha(0.6 * (1 - age * 2));
            double high = 1 + 44 * age - 130 * age * age;
            if (high > 0) garden.plain("bloom_chunk", i % 4, place.add(6 * age * (i % 5 - 2), high, 5 * s), 3.4).turn(age * 12);
        }
    }

    /** 솟기 직전에 둘레의 땅이 들썩이며 가시 끝이 올라온다. */
    private static void teeth(Garden garden, double time, double age) {
        double part = Garden.line(0.3, 1, time) * (1 - ramp(0, 0.1, age));
        for (int i = 0; i < 6; i++) {
            double angle = i * CIRCLE / 6 + Math.PI / 6;
            garden.light("bloom_mote", i % 4, around(angle, 12.5, 1 + 3 * part), 7 * part).tint(HOT);
            garden.plant("spikes", "grow", 0.55 * part, around(angle, 13, 0), 0, angle, 0, 0.3 * Math.min(1, part * 3));
        }
        if (age < 0) garden.soil(ground -> {
            for (int i = 0; i < 6; i++) {
                double angle = i * CIRCLE / 6 + Math.PI / 6;
                Garden.block(ground, around(angle, 15, -8 + 3.4 * part + 0.5 * Math.sin(time * 40 + i) * part), -0.35 * part, -angle, 0, 0.75, 0.8, 0.6);
            }
        });
    }

    // ---- 검은 하늘 꽃 ----

    /** 꽃 밑이 곧 떨어지는 범위다. 꽃잎 울타리가 두르고 보랏빛이 내려온다. */
    private void gloom() {
        double range = (scene.source instanceof ChlorisBriar flower ? flower.wide() : ChlorisBriar.SKY_RANGE) * 16, wide = range * 2 + 12, high = ChlorisBriar.SKY_ABOVE * 16;
        double[] over = {-1};
        scene.garden(6.4, (garden, time) -> {
            if (over[0] < 0 && time > 0.3 && !(scene.source instanceof ChlorisBriar flower && flower.isAlive() && !flower.isOver())) over[0] = time;
            double open = ramp(0.1, 0.9, time) * (1 - ramp(5.3, 6.2, time)) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.3, time - over[0]));
            if (open < 0.02) return;
            Vec3 sky = new Vec3(0, high, 0);
            garden.glow(sky.add(0, -14, 0), 230, VENOM, 0.6 * open);
            garden.glow(sky.add(0, -20, 0), 90, 0xE0A0FF, 0.8 * open * (0.8 + 0.2 * Math.sin(time * 6)));
            garden.seal(NONE, wide, 0.001, 0xA050E0, 0.75 * open, -time * 0.06);
            garden.groundLight(GLOW, 0, NONE, wide * 1.1).tint(0x6020A0).alpha(0.5 * open);
            for (int i = 0; i < 12; i++) {
                double angle = i * CIRCLE / 12 + time * 0.05, half = 0.14, reach = range * 0.96;
                garden.band("bloom_beam", new Vec3[]{sky.add(around(angle - half, 20, -14)), around(angle - half, reach, 1)}, new Vec3[]{sky.add(around(angle + half, 20, -14)), around(angle + half, reach, 1)},
                        0x9048E0, 0.42 * open * (0.55 + 0.45 * Math.sin(time * 1.3 + i * 2.1)), true);
            }
            for (int i = 0; i < 60; i++) {
                double part = wrap(time * (0.16 + 0.1 * dice(i, 4)) + dice(i, 5), 1), angle = i * 2.4 + part * 3, far = range * 0.96 * Math.sqrt(dice(i, 6));
                garden.plain("w_petal", (time * 7 + i) % 6, new Vec3(Math.sin(angle) * far, (high - 10) * (1 - part) + 1, Math.cos(angle) * far), 7).turn(time * 2 + i).alpha(open * Math.min(1, part * 6));
            }
        });
    }

    private static double fallen(double time) {
        double part = Effect.clamp(time * 20 / ChlorisBriar.FALL_TICKS);
        return (ChlorisBriar.SKY_ABOVE - 1) * 16 * (1 - part * part);
    }

    /** 둥근 보랏빛 꽃이 다 달아오르면 독 방울이 떨어져 튄다. */
    private void venom() {
        double landed = ChlorisBriar.FALL_TICKS / 20.0, seed = dice(scene.show.origin().x, scene.show.origin().z) * 9;
        scene.garden(landed + 2.2, (garden, time) -> {
            double part = Effect.clamp(time / landed), high = fallen(time), age = time - landed;
            if (age < 0) {
                garden.shade(NONE, 40, 0.6 * part);
                garden.seal(NONE, 38, part, VENOM, ramp(0, 0.25, part), 0);
                garden.plain("w_drip", 0, new Vec3(0, high + 16, 0), 11).bright();
                garden.glow(new Vec3(0, high + 4, 0), 34, VENOM, 0.8);
                return;
            }
            garden.ground("bloom_puddle", age < 0.25 ? age * 14 : 4 + (int) (age * 3) % 2, NONE, 36).turn(seed).alpha(1 - ramp(1.4, 2.2, age));
            garden.groundLight(GLOW, 0, NONE, 46).tint(VENOM).alpha(0.5 * (1 - ramp(0.6, 2, age)));
            if (age < 0.55) garden.plain("bloom_splash", age / 0.55 * 6.9, new Vec3(0, 12, 0), 42);
            garden.shock(NONE, age, 62, 0xC880FF);
            for (int i = 0; i < 3; i++) {
                double rise = wrap(age * 0.8 + i / 3.0, 1);
                garden.plain("bloom_venom" + i, 2 + 7 * rise, new Vec3(5 * Math.sin(i * 2 + seed), 4 + 18 * rise, 5 * Math.cos(i * 2 + seed)), 15).alpha(0.7 * (1 - ramp(1.2, 2, age)));
            }
        });
    }

    /** 뾰족한 분홍 가시 자리가 다 달아오르면 가시가 꽂힌다. */
    private void spike() {
        double landed = ChlorisBriar.FALL_TICKS / 20.0, seed = dice(scene.show.origin().x, scene.show.origin().z) * 9;
        scene.garden(landed + 1.7, (garden, time) -> {
            double part = Effect.clamp(time / landed), high = fallen(time), age = time - landed;
            if (age < 0) {
                garden.shade(NONE, 40, 0.6 * part);
                for (int i = 0; i < 6; i++) {
                    double angle = i * CIRCLE / 6 + seed;
                    garden.plant(part > (i + 1) / 7.0 ? "st_hot" : "st_dark", null, 0, around(angle, 4, 0.7), -1.42 + 0.3 * part, -angle, 0, 0.62 * ramp(0, 0.25, part));
                }
                garden.groundLight(GLOW, 0, NONE, 46).tint(PINK).alpha(0.5 * part);
                garden.streak(new Vec3(0, high + 56, 0), new Vec3(0, high, 0), 4.4, HOT, 0.95);
                return;
            }
            garden.erupt(NONE, age, 11, THORN);
            garden.shock(NONE, age, 56, HOT);
            garden.petals(new Vec3(0, 4, 0), age, 8, 20, seed);
        });
    }

    // ---- 뿌리 착취 ----

    /** 등 뒤의 심장 꽃은 빨아들일수록 커지고 줄이 끊기면 작아진다. */
    private void leech() {
        follow();
        double begins = 0.7;
        Fade fade = new Fade(Chloris.Action.DRAIN, 0.25);
        Map<ChlorisSeed, Vec3> linked = new HashMap<>();
        Map<Vec3, Double> cut = new HashMap<>();
        double[] state = {0.3, 0, -1};
        scene.garden(12, (garden, time) -> {
            if (scene.chloris == null) return;
            double alive = fade.at(time), shown = ramp(0.2, 0.9, time);
            if (alive < 1 && state[2] < 0) state[2] = time;
            if (alive > 0.98) watch(linked, cut, time, state);
            int count = linked.size();
            state[0] = Mth.clamp(state[0] + (time - state[1]) * 0.05 * count * (time > begins ? 1 : 0), 0.2, 0.74);
            state[1] = time;
            double back = Garden.facing(forward()), size = state[0] * ramp(0.3, 0.9, time) * alive;
            Vec3 heart = new Vec3(Math.sin(back) * 15, 43, Math.cos(back) * 15);
            veins(garden, time, shown, alive);
            if (size > 0.02) heart(garden, heart, back, time, size, alive, count);
            int index = 0;
            for (Vec3 plant : linked.values()) {
                Vec3 from = view.local(plant);
                cord(garden, from, heart, time, shown, index++);
            }
            cut.forEach((plant, at) -> snapped(garden, view.local(plant), heart, time - at));
            if (state[2] < 0 || scene.chloris.action() != Chloris.Action.STAGGER) return;
            double age = time - state[2];
            garden.glow(heart, 170, 0xFF2060, 1 - ramp(0, 0.5, age));
            garden.shock(NONE, age, 190, HOT, 0.7);
            garden.petals(heart, age, 80, 64, 2);
            garden.sparks(heart, age, 34, 52, 0xFFC0D0, 9);
        });
    }

    /** 이어진 식물의 자리를 적어 두고, 죽어서 끊긴 때를 센다. */
    private void watch(Map<ChlorisSeed, Vec3> linked, Map<Vec3, Double> cut, double time, double[] state) {
        for (ChlorisSeed seed : scene.chloris.level().getEntitiesOfClass(ChlorisSeed.class, scene.chloris.getBoundingBox().inflate(26), other -> other.isAlive() && other.isLinked())) linked.put(seed, seed.getPosition(partial()));
        linked.entrySet().removeIf(entry -> {
            if (entry.getKey().isAlive() && entry.getKey().isLinked()) return false;
            cut.put(entry.getValue(), time);
            state[0] -= 0.1;
            return true;
        });
    }

    private static void veins(Garden garden, double time, double shown, double alive) {
        garden.shade(NONE, 120, 0.6 * shown * alive);
        for (int i = 0; i < 7; i++) {
            List<Vec3> vine = new ArrayList<>();
            for (int j = 0; j <= 8; j++) vine.add(garden.land(around(i * CIRCLE / 7 + 0.3 + 0.16 * Math.sin(j * 1.2 + i), 10 + 4.5 * j, 1.2 + 3 * Math.abs(Math.sin(j * 1.5 + i)) * (1 - j / 8.0))));
            garden.vine(vine, shown * alive, 4.6 * alive, 0.4 + 0.5 * Math.pow(Math.max(0, Math.sin(time * 7.8)), 4));
            garden.rose(1.9 * (shown - 0.4) * alive, vine.get(8), 0.2, i, 0, 0.4 * alive);
        }
    }

    private static void heart(Garden garden, Vec3 heart, double back, double time, double size, double alive, int links) {
        double beat = wrap(time, 0.8);
        garden.prop("heart_bloom", "idle", time, true, heart, 0.25, back + Math.PI, 0, size);
        garden.glow(heart, 150 * size + 22 * (1 - ramp(0, 0.3, beat)), 0xFF2060, 0.75 * alive);
        garden.light("bloom_ring", beat * 12, heart, 100 * size * ramp(-0.1, 0.6, beat)).tint(HOT).alpha(0.8 * alive * (1 - ramp(0.2, 0.6, beat)));
        if (links > 0 && time > 1) garden.groundLight("bloom_ring", beat * 9, NONE, 90 * ramp(0, 0.8, beat)).tint(HOT).alpha(0.8 * (1 - ramp(0.3, 0.8, beat)));
    }

    private static DoubleFunction<Vec3> cord(Vec3 plant, Vec3 heart, double time, int strand) {
        Vec3 gap = heart.subtract(plant);
        return part -> {
            double bow = Math.sin(part * Math.PI), turn = part * 8 + strand * 2.1 - time * 1.4;
            return plant.add(gap.x * part + 3.6 * bow * Math.cos(turn), 5 + (gap.y - 5) * part + 9 * bow + 3.6 * bow * Math.sin(turn), gap.z * part);
        };
    }

    /** 식물에서 심장까지 꼬인 뿌리 세 줄기. 생명력 덩어리가 부풀며 흘러간다. */
    private static void cord(Garden garden, Vec3 plant, Vec3 heart, double time, double shown, int index) {
        int joints = Mth.clamp((int) (heart.distanceTo(plant) / 5), 12, 33);
        for (int s = 0; s < 3; s++) {
            boolean main = s == 0;
            garden.root(cord(plant, heart, time, s), joints, part -> (main ? 0.46 : 0.3) * (1 + (main ? 1.7 : 0.5) * Math.pow(Math.max(0, Math.sin(part * 8 - time * 6)), 10)), main, ramp(0, 0.7, time));
        }
        for (int i = 0; i < 3; i++) {
            double part = wrap((time * 6 - Math.PI / 2 + CIRCLE * i + Math.PI) / 8, CIRCLE * 3 / 8);
            if (part > 1 || time < 0.8) continue;
            Vec3 lump = cord(plant, heart, time, 0).apply(part);
            garden.glow(lump, 34, 0xFF3060, 0.95 * shown);
            garden.light("bloom_star", 1, lump, 14).tint(0xFFC0D0).alpha(shown);
        }
        garden.seal(plant, 52, 0.5 + 0.5 * Math.sin(time * 5 + index), 0x90FF70, shown, 0);
        garden.haze(plant, 14, 0x9CFF80, shown, 10, time + index, 26);
        for (int i = 0; i < 5; i++) {
            double part = wrap(time * 0.5 + i / 5.0, 1);
            garden.plain("bloom_leaf", (time * 9 + i) % 6, cord(plant, heart, time, 1).apply(part).add(0, 4, 0), 5).turn(time * 5 + i).alpha(Math.sin(part * Math.PI));
        }
    }

    /** 끊긴 줄이 심장 쪽으로 채찍처럼 말려 든다. */
    private static void snapped(Garden garden, Vec3 plant, Vec3 heart, double age) {
        if (age > 1.8) return;
        double gone = ramp(0, 0.55, age);
        if (age < 0.9) garden.root(part -> cord(plant, heart, 0, 0).apply(Mth.lerp(part, gone, 1)).add(0, 24 * Math.sin(part * 9 + age * 16) * (1 - part) * bump(0, 0.15, 0.4, 0.9, age) - 20 * (1 - part) * age, 0),
                21, part -> 0.44 * (1 - ramp(0.5, 0.9, age)), true, 1);
        garden.sparks(plant.add(0, 12, 0), age, 22, 34, HOT, plant.x);
        garden.shock(plant, age, 90, HOT);
        garden.petals(plant.add(0, 12, 0), age, 18, 34, plant.z);
    }

    // ---- 포자 돌풍 ----

    /** 가루마다 다른 꽃이 먼저 돋고 바닥에 그림이 떠서 어느 쪽이 무엇인지 알려 준 뒤, 키 큰 가루 벽이 밀려 나간다. */
    private void gust() {
        double begun = ChlorisCue.GUST_AT / 20.0, lasts = ChlorisCue.GUST_TICKS / 20.0, range = ChlorisCue.GUST_RANGE * 16;
        scene.garden(begun + lasts + 1.5, (garden, time) -> {
            double age = time - begun, reach = age < 0 ? 0 : ChlorisCue.gustReach(age) * 16;
            double live = ramp(0, 0.3, age) * (1 - ramp(lasts, lasts + 0.7, age)), warned = ramp(0.05, 0.4, time) * (1 - ramp(lasts, lasts + 0.5, age));
            garden.shade(NONE, 150, 0.5 * warned);
            for (Spore spore : Spore.values()) {
                Vec3 place = places.get(spore.ordinal());
                third(garden, spore, Math.atan2(place.x, -place.z), time, age, reach, range, lasts, live, warned);
            }
            if (live > 0.02) skirt(garden, time, reach, live);
        });
    }

    private static void third(Garden garden, Spore spore, double middle, double time, double age, double reach, double range, double lasts, double live, double warned) {
        double from = middle - CIRCLE / 6 + 0.03, to = middle + CIRCLE / 6 - 0.03;
        int color = spore.color, index = spore.ordinal();
        garden.arc("bloom_beam", range - 9, range + 1, from, to, color, 0.9 * warned, false);
        for (double edge : new double[]{from, to}) garden.arc("bloom_beam", 14, range, edge - 0.008, edge + 0.008, color, 0.8 * warned, false);
        if (reach > 12) garden.arc("bloom_waft", 12, reach, from, to, color, 0.34 * live, false);
        garden.ground("w_icon", spore.icon, around(middle, 66, 0), 42 * ramp(0.15, 0.5, time)).tint(blend(color, 0xFFFFFF, 0.2)).alpha(0.92 * warned).turn(middle);
        // 가루를 뿜는 꽃
        double gone = 1 - ramp(lasts + 0.1, lasts + 0.7, age), puff = 1 + 0.14 * Math.pow(Math.max(0, Math.sin(time * 9 + index)), 3) * live;
        Vec3 pod = garden.land(around(middle, 25, 0));
        if (time > 0.08) garden.prop(spore.pod, time < 1.1 ? "grow" : "idle", time < 1.1 ? (time - 0.08) * 1.5 : time, time >= 1.1, pod, 0, -middle, 0, 0.72 * gone * puff);
        garden.glow(pod.add(0, 28, 0), 50, color, 0.75 * warned * gone);
        garden.shock(pod, time - 0.3, 60, color);
        garden.shock(pod, age, 90, color);
        if (reach > 0 && live > 0.01) {
            int count = 11;
            for (int i = 0; i < count; i++) {
                for (int row = 0; row < 2; row++) {
                    double angle = Mth.lerp((i + 0.5 * row) / (count - 0.5), from + 0.05, to - 0.05), far = reach - 3 + 4 * Math.sin(i * 2.3 + time * 3);
                    garden.plain(spore.dust + (i + row) % 3, 1 + 2 * Math.abs(Math.sin(i + time * 1.6)) + 4 * ramp(lasts - 0.4, lasts + 0.7, age), garden.land(around(angle, far - 3 * row, 0)).add(0, 9 + 15 * row, 0), 31 - 6 * row)
                            .turn(Math.sin(time * 1.4 + i) * 0.5 + i).alpha(live);
                }
            }
            garden.arc("bloom_beam", reach - 7, reach + 4, from, to, color, live, true);
            for (int i = 0; i < 26; i++) {
                double part = dice(i, 5 + index), near = Math.sqrt(wrap(part + age * 0.2, 1)), angle = middle + (dice(i, 11 + index) - 0.5) * CIRCLE / 3.3, rise = wrap(time * 0.6 + part, 1);
                garden.plain(spore.dust + i % 3, 4 + 3 * dice(i, 3), around(angle, reach * near, 6 + 9 * dice(i, 17)), 22).turn(time + i).alpha(live * 0.6 * near);
                garden.light("bloom_mote", i % 4, around(angle, reach * near, 3 + 30 * rise), 4.5).tint(color).alpha(live * Math.sin(rise * Math.PI));
            }
            garden.plain("w_icon", spore.icon, around(middle, Math.max(34, reach - 4), 42 + 1.5 * Math.sin(time * 4 + index)), 19).tint(blend(color, 0xFFFFFF, 0.35)).alpha(live).bright();
        }
    }

    /** 도는 꽃잎 치마. 몸이 바람의 한가운데라는 것을 보여 준다. */
    private static void skirt(Garden garden, double time, double reach, double live) {
        for (int s = 0; s < 6; s++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 12; i >= 0; i--) {
                double part = i / 12.0, angle = s * CIRCLE / 6 - time * 11 + (1 - part) * 2.3;
                points.add(around(-angle, 9 + (22 + 10 * live) * (1 - part), 22 - 12 * (1 - part) + 3 * Math.sin(time * 8 + s + part * 5)));
            }
            garden.ribbon("w_slash", points, part -> 3 + 13 * part, s % 2 == 0 ? PINK : 0x3A1444, 0.85 * live, s % 2 == 0);
        }
        for (int i = 0; i < 44; i++) {
            double part = wrap(time * 0.7 + i / 44.0, 1), angle = i * 2.4 - time * 5 * (1 - part * 0.4);
            garden.plain("w_petal", (time * 14 + i) % 6, around(-angle, 14 + (reach - 14) * part, 14 + 22 * dice(i, 3) * Math.sin(part * Math.PI)), 7.6).turn(angle).alpha(live * Math.min(1, (1 - part) * 4));
        }
    }

    // ---- 불타는 돌진 ----

    /** 등 뒤의 가시 바퀴에 불이 하나씩 붙어 다 타면 달려들고, 달릴 때는 불꽃 꼬리를 끄는 별똥별이 된다. */
    private void scratch() {
        follow();
        double aim = (ChlorisCue.BURN_AT - 2) / 20.0;
        Fade fade = new Fade(Chloris.Action.BURN, 0.35);
        scene.garden(3.2, (garden, time) -> {
            double shown = fade.at(time);
            if (shown < 0.01) return;
            Vec3 way = forward(), side = new Vec3(-way.z, 0, way.x);
            double heat = ramp(0.05, aim - 0.05, time), run = ramp(aim - 0.04, aim + 0.06, time) * shown, size = 0.62 * ramp(0.05, 0.4, time) * shown * (1 + 0.12 * run);
            wheel(garden, new Vec3(0, 27, 0).subtract(way.scale(8 + 10 * run)), way, side, time, heat, run, size, shown);
            for (int i = 0; i < 34; i++) {
                double turn = time * (2.4 + dice(i, 7)) + dice(i, 8), part = turn % 1, off = (dice(i, 9 + (int) turn) - 0.5) * 34 * (0.4 + part);
                Vec3 from = side.scale(off).subtract(way.scale(8 + 48 * part)).add(0, 1 + 60 * part * (1 - part) * dice(i, 10), 0);
                garden.streak(from.add(way.scale(6)).add(0, -4 * (1 - 2 * part), 0), from, 1.4, i % 3 == 0 ? 0xFFF0B0 : 0xFFA038, (1 - part * part) * ramp(0, 0.2, time) * shown);
            }
            if (run > 0.02) meteor(garden, way, side, time, time - aim, run);
        });
    }

    private static void wheel(Garden garden, Vec3 middle, Vec3 way, Vec3 side, double time, double heat, double run, double size, double shown) {
        if (size < 0.02) return;
        garden.prop("ember_wheel", "idle", time * (0.4 + heat * 1.2 + run * 2), true, middle, 0, Garden.facing(way), 0, size);
        double radius = 23 * size / 0.62;
        for (int i = 0; i < 12; i++) {
            double lit = ramp(0.06 * i + 0.1, 0.06 * i + 0.18, time) * shown, angle = i * CIRCLE / 12 - time * 1.4;
            if (lit < 0.01) continue;
            Vec3 place = middle.add(side.scale(Math.sin(angle) * radius)).add(0, Math.cos(angle) * radius, 0);
            garden.plain("bloom_flame", wrap(time * 12 + i, 8), place.add(0, 4, 0), 11 * lit * (1 - 0.75 * run)).turn(-angle * 0.3).bright();
            garden.glow(place, 22 * lit, 0xFF8020, 0.7);
        }
        garden.glow(middle, 96 * size + 60 * run, EMBER, 0.65);
    }

    private static void meteor(Garden garden, Vec3 way, Vec3 side, double time, double age, double run) {
        int[] colors = {0xFF4008, 0xFF8018, 0xFFD050};
        Vec3 tip = way.scale(30).add(0, 22, 0);
        for (int s = 0; s < 9; s++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= 10; i++) {
                double part = i / 10.0, long_ = 108 * (1 - part) * Math.min(1, age * 4 + 0.3), far = 23 * Math.sin(Math.min(1, (1 - part) * 2.2) * Math.PI / 2) * (1 + 0.25 * (1 - part));
                double angle = s * CIRCLE / 9 + time * 5 + (1 - part) * 1.2;
                Vec3 place = tip.subtract(way.scale(long_)).add(side.scale(Math.sin(angle) * far));
                points.add(new Vec3(place.x, Math.max(1, tip.y + Math.cos(angle) * far + 5 * Math.sin(time * 26 + s * 2 + part * 8) * (1 - part)), place.z));
            }
            garden.ribbon("w_slash", points, part -> 6 + 46 * part * (1.18 - part), colors[s % 3], 0.95 * run, s % 3 == 2);
        }
        garden.glow(tip, 110, 0xFF9030, 0.8 * run);
        garden.light("bloom_star", 2, tip, 44).tint(0xFFF0B0).alpha(run);
        for (int i = 0; i < 14; i++) flame(garden, time + i * 0.11, side.scale(13 * Math.sin(i * 2.4)).subtract(way.scale(i * 5 - 6)), 15 * (1 - i / 20.0), run);
    }

    /** 땅에서 타오르는 불꽃. 카메라 쪽으로 서 있다. */
    static void flame(Strokes strokes, double time, Vec3 ground, double size, double alpha) {
        Vec3 place = ground.add(0, size * 0.95, 0);
        strokes.plain("bloom_flame", (time * 12) % 8, place, 1).lay(strokes.across(place).scale(size * 0.62), new Vec3(0, size, 0)).alpha(alpha).bright();
    }

    /** 지나간 자리에 남은 불. 길가에 탄 장미가 피고 연기를 올리며 3초 동안 탄다. */
    private void blaze() {
        double lasts = 3, seed = dice(scene.show.origin().x, scene.show.origin().z) * 8;
        scene.garden(lasts + 0.2, (garden, time) -> {
            double lit = ramp(0, 0.2, time) * (1 - ramp(lasts - 0.7, lasts, time)), big = 1.12 + 1.1 * (1 - ramp(0.05, 0.5, time)), rose = 1 - ramp(2.4, 3, time);
            garden.ground("bloom_scorch", 0, NONE, 34 * ramp(-0.05, 0.3, time)).turn(seed).alpha(0.75 * (1 - ramp(lasts - 0.3, lasts + 0.2, time)));
            garden.glow(new Vec3(0, 5, 0), 44 * big, EMBER, 0.4 * lit * (0.85 + 0.15 * Math.sin(time * 21 + seed)));
            for (int i = 0; i < 5; i++) {
                double far = i == 0 ? 0 : 9;
                flame(garden, time + dice(i, seed), around(seed + i * CIRCLE / 4, far, 0), (i == 0 ? 11 : 7.5) * big * lit * (0.85 + 0.2 * Math.sin(time * 9 + i * 2 + seed)), lit);
            }
            for (int side = -1; side <= 1; side += 2) {
                double angle = seed + side * Math.PI / 2;
                garden.plant("ember_lit", "open", time * 2, garden.land(around(angle, 13, 0)).add(0, -1, 0), 0.25, -angle, 0, 0.4 * rose);
            }
            for (int i = 0; i < 3; i++) {
                double part = (time * 1.1 + dice(i, seed)) % 1;
                garden.light("bloom_mote", 2, new Vec3(10 * (dice(i, seed + 3) - 0.5) + 3 * Math.sin(part * 8 + i), 5 + 24 * part, 10 * (dice(i, seed + 5) - 0.5)), 2.6).tint(0xFF9C34).alpha(lit * (1 - part));
            }
            double part = (time * 0.7 + seed) % 1;
            garden.plain("bloom_smoke" + (int) seed % 3, 3 + part * 6.9, new Vec3(0, 14 + 22 * part, 0), 19).alpha(0.45 * lit * ramp(0, 0.2, part));
        });
    }

    // ---- 환각 무도회 ----

    /** 바닥이 꽃 무도회장이 되고, 진짜 둘레에는 붉은 꽃잎이, 가짜 둘레에는 청록 나비가 떠오른다. */
    private void hall() {
        double lasts = Chloris.Action.DANCE.ticks / 20.0 + 1.4;
        scene.garden(lasts, (garden, time) -> {
            double on = ramp(0, 0.5, time) * (1 - ramp(lasts - 0.8, lasts, time));
            garden.shade(NONE, 260, 0.55 * on);
            garden.seal(NONE, 220 * ramp(-0.2, 0.5, time), 0.5 + 0.5 * Math.sin(time * 2), 0xC070E0, 0.85 * on, time * 0.22);
            garden.seal(NONE, 80, 1, HOT, 0.8 * on, 0);
            garden.groundLight(GLOW, 0, NONE, 210).tint(0x8030A0).alpha(0.35 * on);
            int[] colors = {0xC070E0, 0xFF70B0, TEAL};
            for (int s = 0; s < 3; s++) {
                List<Vec3> points = new ArrayList<>();
                for (int i = 0; i <= 18; i++) {
                    double angle = s * CIRCLE / 3 + time * 1.1 - (1 - i / 18.0) * 1.7;
                    points.add(around(angle, 100 + 4 * Math.sin(i * 0.8 + time * 3), 9 + 6 * Math.sin(angle * 3 + time * 2)));
                }
                garden.ribbon("w_slash", points, part -> 2 + 7 * part, colors[s], 0.7 * on, true);
            }
            if (!(scene.chloris instanceof HardChloris real)) return;
            dancer(garden, real, time, on, false);
            for (ChlorisMirage fake : real.level().getEntitiesOfClass(ChlorisMirage.class, real.getBoundingBox().inflate(24), HardChloris::isAlive)) dancer(garden, fake, time, on, true);
        });
    }

    private void dancer(Garden garden, HardChloris dancer, double time, double on, boolean fake) {
        Vec3 here = view.local(dancer.getPosition(partial()));
        int color = fake ? TEAL : PINK;
        garden.groundLight("bloom_ring", 5, here, 42).tint(color).alpha(0.8 * on);
        for (int i = 0; i < 12; i++) {
            double part = wrap(time * 0.8 + i / 12.0, 1), angle = i * 2.4 + part * 5;
            garden.plain(fake ? "w_moth" : "w_petal", fake ? (int) (time * 12 + i) % 4 : (time * 12 + i) % 6, here.add(Math.sin(angle) * 19, 4 + 44 * part, Math.cos(angle) * 19), fake ? 8 : 7)
                    .turn(fake ? Math.sin(angle) * 0.4 : angle).alpha(on * Math.sin(part * Math.PI));
        }
        if (dancer.action() != Chloris.Action.WHIP) return;
        // 함께 휘두르는 채찍. 가짜의 것은 청록이다.
        double age = (dancer.tickCount - dancer.actionStart() + partial()) / 20 - 0.72, part = ramp(-0.2, 0.2, age);
        if (age < -0.25 || age > 0.7) return;
        Vec3 ahead = view.local(dancer.getPosition(partial()).add(Vec3.directionFromRotation(0, dancer.yBodyRot))).subtract(here);
        double facing = Math.atan2(ahead.x, -ahead.z);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= 14; i++) points.add(here.add(around(facing + 1.9 - 3.4 * part * i / 14, 46, 18 - 6 * i / 14.0)));
        garden.ribbon("w_slash", points, along -> 3 + 20 * along * part, color, 1 - ramp(0.2, 0.6, age), true);
        garden.shock(here.add(around(facing, 42, 0)), age - 0.12, 74, color);
    }

    /** 가짜를 때리면 청록 나비로 흩어진다. */
    private void moths() {
        scene.garden(1.9, (garden, time) -> {
            for (int i = 0; i < 8; i++) {
                garden.plain("bloom_mirage" + i % 3, 1 + 7 * Effect.clamp(time / 1.6), new Vec3(12 * Math.sin(i * 2.1), 12 + 8 * Math.cos(i * 3), 12 * Math.cos(i * 2.1)), 26 + 10 * time).turn(i + time).alpha(1 - ramp(1, 1.7, time));
            }
            garden.glow(new Vec3(0, 24, 0), 120, TEAL, 1 - ramp(0, 0.5, time));
            garden.shock(NONE, time, 130, TEAL);
            for (int i = 0; i < 70; i++) {
                double angle = dice(i, 1) * CIRCLE, high = 6 + 40 * dice(i, 2), far = 6 + 58 * dice(i, 3) * (1 - Math.pow(1 - Effect.clamp(time / 1.7), 2));
                garden.plain("w_moth", (int) (time * 16 + i) % 4, new Vec3(Math.sin(angle + time) * far, high + 34 * time * dice(i, 4) + 2 * Math.sin(time * 9 + i), Math.cos(angle + time) * far), 9.5 - i % 3)
                        .turn(0.4 * Math.sin(time * 5 + i)).alpha(1 - ramp(1.1, 1.8, time)).bright();
            }
        });
    }
}
