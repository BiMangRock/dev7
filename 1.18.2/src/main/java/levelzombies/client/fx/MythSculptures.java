package levelzombies.client.fx;

import levelzombies.client.Lift;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.client.fx.Sculptor.O;
import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.bump;
import static levelzombies.client.fx.Sculptor.ease;
import static levelzombies.client.fx.Sculptor.facing;
import static levelzombies.client.fx.Sculptor.lin;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.pop;
import static levelzombies.client.fx.Sculptor.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.clamp;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 신화 능력의 입체 도안: 제우스의 독수리와 벼락, 하데스의 저승 강, 크로노스의 시계, 아프로디테의 조개 */
final class MythSculptures {
    private MythSculptures() {
    }

    // ---- 제우스 ----

    private static final int FEATHERS = 13;
    /** 독수리가 들어오는 쪽 */
    private static final double ENTRY = 4.19;
    /** 깃털이 박힌 고리의 반지름 */
    private static final double RING = 56;
    /** 첫 깃털을 떨어뜨리는 때와, 깃털 사이의 시간 */
    private static final double FIRST = 0.06, GAP = 0.042, FALL = 0.2;
    private static final double SKY = 172;

    /** 독수리가 한 바퀴 돌며 범위의 둘레에 깃털을 꽂고 날아간다. end에 벼락이 친다. */
    static Effect zeusFeathers(double reach, double end) {
        return new Sculptor(0, end + 2.7, (stage, t) -> feathers(stage, t, end)).zoom(reach / RING);
    }

    private static void feathers(Sculptor stage, double t, double end) {
        double hit = t - end, turned = FIRST + FEATHERS * GAP, charge = hit < 0 ? ramp(turned, end, t) : 0;
        storm(stage, t, ramp(0, 0.35, t) * (1 - ramp(end + 1.3, end + 2.1, t)), 0.3 + 0.9 * charge + 0.5 * bump(0, 0.05, 0.3, 0.8, hit));
        Vec3[] tips = new Vec3[FEATHERS];
        for (int i = 0; i < FEATHERS; i++) {
            double dropped = FIRST + i * GAP, fall = lin(dropped, dropped + FALL, t), wait = 0.4 * dice(i, 3), left = fall > 0 ? 1 - ramp(end + 1.7 + wait, end + 2.2 + wait, t) : 0;
            if (left < 0.02) continue;
            double angle = ENTRY + i * CIRCLE / FEATHERS + (dice(i, 1) - 0.5) * 0.12, landed = t - dropped - FALL, tilt = dice(i, 3) - 0.5;
            Vec3 foot = stage.land(around(angle, 53 + 6 * dice(i, 2), 1.5)), at = foot.add(0, 84 * (1 - fall * fall), 0);
            double jolt = (fall < 1 ? 0 : 0.12 * Math.sin(t * 30) * Math.exp(-landed * 6)) + (hit > 0 ? 0.2 * Math.sin(hit * 34) * Math.exp(-hit * 4) : 0) + 0.03 * charge * Math.sin(t * 60 + i);
            stage.put("gfeather", at, 0.1 + 0.22 * tilt + jolt, -angle + Math.PI + (1 - fall) * 5 + tilt, 0.9 * (dice(i, 7) - 0.5), (0.5 + 0.18 * dice(i, 3)) * left);
            if (fall < 1) {
                for (int j = 0; j < 2; j++) stage.light("bloom_mote", j, at.add(0, 26 + 9 * j, 0), 4).tint(0xFFE080).alpha(0.8);
                continue;
            }
            tips[i] = foot.add(0, 31, 0);
            stage.clods(foot, landed, 12, 5, i);
            stage.shards(foot.add(0, 3, 0), landed, 6, 12, 0xFFE080, 1.6, i, 0.4);
            stage.glow(foot.add(0, 6, 0), 24, 0xFFC840, 0.35 * left);
            stage.glow(tips[i], 26, 0xFFF0A0, 0.8 * charge);
        }
        if (charge > 0) gather(stage, t, charge, tips);
        eagle(stage, t, turned);
        stage.motes(0, 48, 0xFFE08C, hit > 0 ? 1 - ramp(1, 2, hit) : 0.4, 24, t, 64, 3.6);
    }

    /** 깃털끼리 이어지다가 가운데로 모이는 전기 */
    private static void gather(Sculptor stage, double t, double charge, Vec3[] tips) {
        double beat = Math.floor(t * 16);
        Vec3 middle = new Vec3(0, 40, 0);
        for (int i = 0; i < FEATHERS; i++) {
            Vec3 tip = tips[i], next = tips[(i + 1) % FEATHERS];
            if (tip != null && next != null && dice(beat, i) > 0.25) stage.bolt(tip, next, beat + i * 5, 1.4, 0xFFD050, 0.9 * charge, 5);
            if (tip != null && charge > 0.5 && dice(beat, i + 20) > 0.6) stage.bolt(tip, middle, beat + i * 7, 1.2, 0xFFD050, 0.8 * charge, 7);
        }
        stage.glow(middle, 60 * charge, 0xFFE070, charge);
    }

    private static void eagle(Sculptor stage, double t, double turned) {
        double speed = CIRCLE / FEATHERS / GAP, show = ramp(-0.05, 0.03, t) * (1 - ramp(turned + 0.42, turned + 0.62, t));
        if (show < 0.02) return;
        Vec3 way = new Vec3(Math.cos(ENTRY), 0, Math.sin(ENTRY)), gate = around(ENTRY, RING, 0), at, front;
        double high = 104 + 4 * Math.sin(t * 5), pitch, bank, age;
        if (t < FIRST) {
            age = FIRST - t;
            at = gate.add(way.scale(-speed * RING * age)).add(0, high + 600 * age * age, 0);
            front = way;
            pitch = -0.45 * age * 5;
            bank = 0.5;
        } else if (t < turned) {
            double angle = ENTRY + (t - FIRST) * speed;
            at = around(angle, RING, high);
            front = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            pitch = 0.05;
            bank = 0.62;
        } else {
            age = t - turned;
            at = gate.add(way.scale(speed * RING * age * 0.8)).add(0, high + 170 * age * age, 0);
            front = way;
            pitch = 0.4 * ramp(0, 0.25, age);
            bank = 0.62 * (1 - ramp(0, 0.18, age));
        }
        double beat = 26 * Math.sin(t * 16), cry = -26 * bump(turned - 0.05, turned + 0.05, turned + 0.2, turned + 0.3, t);
        double size = 0.56 * show;
        stage.actor("eagle", bones -> {
            bones.play("open", 1);
            for (int side = -1; side <= 1; side += 2) {
                String name = side > 0 ? "r" : "l";
                bones.turn("flap_" + name, 2, side * beat);
                bones.turn("wrist_" + name, 0, -beat * 0.4);
                bones.turn("leg_" + name, 0, -62);
                for (int i = 0; i < 4; i++) bones.turn("toe" + name + i + "b", 0, -10);
            }
            bones.turn("bolt", 0, -62);
            bones.turn("neck", 0, -6);
            bones.turn("neck", 1, t > FIRST && t < turned ? -14 : 0);
            bones.turn("jaw", 0, cry);
            bones.scale("head", 1.42);
            bones.scale("neck", 1.12);
        }, at, pitch, facing(front), bank, size, size, size);
        stage.glow(at, 130, 0xFFC040, 0.16 * show);
        // 지나간 자리에 남는 금빛 줄기
        for (int side = -1; side <= 1; side += 2) {
            List<Vec3> trail = new ArrayList<>();
            for (int i = 0; i <= 8; i++) {
                double past = t - i * 0.022;
                if (past < FIRST) break;
                double angle = ENTRY + (Math.min(past, turned) - FIRST) * speed, gone = Math.max(0, past - turned);
                trail.add(around(angle, RING + side * 34, high + side * -20).add(way.scale(speed * RING * gone * 0.8)).add(0, 170 * gone * gone, 0));
            }
            if (trail.size() > 2) stage.ribbon("bloom_streak", trail, k -> 9 * (1 - k), 0xFFC840, 0.5 * show, true);
        }
    }

    private static void storm(Sculptor stage, double t, double k, double gold) {
        for (int i = 0; i < 34 && k > 0.02; i++) {
            double part = i / 34.0, far = 10 + 66 * part, angle = i % 3 * CIRCLE / 3 + part * 3.4 + t * 0.35;
            Vec3 at = new Vec3(Math.sin(angle) * far * 1.15, SKY + 5 * dice(i, 8) + 9 * part, Math.cos(angle) * far);
            stage.put("storm" + i % 3, at, -0.15, stage.face(at) + (dice(i, 9) - 0.5) * 0.5, 0, k * (0.72 + 0.5 * dice(i, 10)));
        }
        stage.glow(new Vec3(0, SKY - 4, 0), 110, 0xFFD060, gold * k);
    }

    /** 벼락이 세 번 이어 치고, 굵은 번개 가지가 땅을 뚫고 솟는다. */
    static Effect zeusStrike(double reach) {
        return new Sculptor(0, 2.6, MythSculptures::strike).zoom(reach / RING);
    }

    private static final double[][] BOLTS = {{0, 0, 0, 1}, {0.3, 14, -10, 0.86}, {0.55, -13, 9, 0.9}};

    private static void strike(Sculptor stage, double t) {
        for (int i = 0; i < 3; i++) {
            double[] bolt = BOLTS[i];
            double age = t - bolt[0], left = 1 - ramp(0.26, 0.42, age);
            Vec3 foot = stage.land(new Vec3(bolt[1], 0, bolt[2]));
            if (age < 0 || age > 1.5) continue;
            stage.clods(foot, age, 30, 12, 20 + i);
            if (age > 0.42) continue;
            if (age < 0.07 || (int) (age * 26) % 3 > 0) levin(stage, new Vec3(bolt[1] * 0.4, SKY - 6, bolt[2] * 0.4), foot, i * 40 + Math.floor(age * 13), 6.8 * bolt[3], left);
            stage.flash(foot.add(0, 8, 0), age, (i > 0 ? 130 : 60) * bolt[3], 0xFFD870, 0.3);
            stage.glow(foot.add(0, 66, 0), 110, 0xFFB030, 0.3 * left);
        }
        leapers(stage, t);
        stage.flash(new Vec3(0, 14, 0), t, 320, 0xFFE890, 0.5);
        stage.wave(1, t, 150, 0xFFE070, 0.8);
        stage.wave(1, t - 0.12, 220, 0xFFB030, 0.9);
        stage.clods(O, t, 46, 30, 3);
        stage.puffs(t, 54, 16, 0xFFFFFF, 32, 1.3);
        stage.shards(new Vec3(0, 10, 0), t, 46, 74, 0xFFE070, 2.8, 2, 0.9);
        double left = 1 - ramp(1.5, 2.3, t);
        stage.pool(150, 0xFFB830, 0.35 * left);
        for (int i = 0; i < 4 && t > 0.8; i++) {
            double seed = Math.floor(t * 13) + i * 7, angle = dice(seed, 2) * CIRCLE;
            if (dice(seed, 1) > 0.4) stage.bolt(new Vec3(Math.sin(angle) * 5, 24 * dice(seed, 3) + 6, Math.cos(angle) * 5), around(angle + dice(seed, 4) - 0.5, 44 * (0.5 + 0.5 * dice(seed, 5)), 1), seed, 1.1, 0xFFD050, 0.85 * left, 6);
        }
    }

    /** 하늘에서 내리치는 벼락 한 줄기. 가지가 아래로 갈라지고, 가지에서 잔가지가 또 갈라진다. */
    private static void levin(Sculptor stage, Vec3 from, Vec3 to, double seed, double wide, double size) {
        List<Vec3> trunk = Sculptor.jag(from, to, seed, 19, 8);
        stage.volts(trunk, part -> wide * (1 - 0.5 * part) * size, 0.5);
        for (int i = 0; i < 7; i++) {
            Vec3 joint = trunk.get(2 + i * 2);
            double angle = seed * 2 + i * 2.4, length = (50 - 3 * i) * (0.7 + 0.6 * dice(i, seed));
            List<Vec3> branch = Sculptor.jag(joint, joint.add(Math.sin(angle) * length * 0.75, -length * 0.8, Math.cos(angle) * length * 0.75), seed + i + 1, 5, length * 0.13);
            stage.volts(branch, part -> (wide * 0.5 * (1 - part) + 0.5) * size, 0.3);
            if (i % 2 > 0) continue;
            Vec3 fork = branch.get(2);
            double turn = angle + (dice(i, seed + 4) > 0.5 ? 1 : -1);
            List<Vec3> twig = Sculptor.jag(fork, fork.add(Math.sin(turn) * length * 0.4, -length * 0.32, Math.cos(turn) * length * 0.4), seed + i + 20, 3, length * 0.08);
            stage.volts(twig, part -> (wide * 0.28 * (1 - part) + 0.4) * size, 0.2);
        }
    }

    /** 벼락이 떨어진 자리에서 깃털 쪽으로 세 차례 튀어 나가는 전기. 솟았다가 땅에 꽂힌다. */
    private static void leapers(Sculptor stage, double t) {
        for (int i = 0; i < 27; i++) {
            int way = i / 3, turn = i % 3;
            double age = t - 0.02 - turn * 0.34 - 0.16 * dice(way, turn + 60), life = 0.3 - 0.04 * turn;
            if (age < 0 || age > life || turn > 0 && dice(way, turn + 61) < 0.25 * turn) continue;
            double seed = way * 7 + turn * 31 + Math.floor(age * 16), angle = way * CIRCLE / 9 + 0.5 * (dice(way, turn + 62) - 0.5), far = RING * (0.75 + 0.3 * dice(way, turn + 63));
            double high = (26 + 26 * dice(way, turn + 64)) * (1 - 0.25 * turn), gone = ramp(0, 0.09, age), size = (1 - ramp(0.5 * life, life, age)) * (1 - 0.2 * turn);
            Vec3 top = around(angle + 0.12, far * 0.45, high), foot = stage.land(around(angle, far, 0));
            List<Vec3> points = new ArrayList<>(Sculptor.jag(stage.land(around(angle, 4, 1)), top, seed, 4, 5));
            points.addAll(Sculptor.jag(top, foot, seed + 3, 4, 5).subList(1, 5));
            stage.volts(points.subList(0, 2 + (int) (gone * (points.size() - 2) + 0.001)), part -> (3.6 * (1 - 0.7 * part) + 0.5) * size, 0.4 * size);
            if (gone > 0.5) {
                Vec3 fork = points.get(2 + way % 3);
                Vec3 tip = fork.add(around(angle + (way % 2 > 0 ? 0.9 : -0.9), 15, 9 - 12 * dice(way, seed)));
                stage.volts(Sculptor.jag(fork, tip, seed + 9, 3, 3), part -> (1.7 * (1 - part) + 0.4) * size, 0.2 * size);
            }
            if (gone < 1) continue;
            stage.flash(foot, age - 0.09, 46, 0xFFD870, 0.2);
            stage.shards(foot, age - 0.09, 5, 16, 0xFFE080, 1.8, way + turn * 9, 0.3);
        }
    }

    // ---- 하데스 ----

    /** 강의 반지름 */
    private static final double RIVER = 50;
    private static final double RIVER_ZOOM = 0.8;

    /** 쓰러진 몹이 나룻배에 실려 저승의 강으로 빨려 들어간다. */
    static Effect hadesDown(double end) {
        return new Sculptor(0, end + 0.12, (stage, t) -> {
            double open = pop(0, 0.55, t), sink = sink(end, t);
            river(stage, open, t, sink, 0);
            souls(stage, pop(0.2, 0.8, t) * (1 - ramp(end - 0.1, end + 0.1, t)), t, sink, 0);
            Boat boat = down(end, t);
            if (t < end) ferry(stage, boat, pop(0.02, 0.4, t));
            for (int i = 0; i < 16; i++) {
                double age = t - end + 0.22 - 0.1 * dice(i, 3), high = 70 * age - 150 * age * age;
                if (age > 0 && high > -8) drop(stage, new Vec3(Math.sin(i * 2.4) * 40 * age, high, Math.cos(i * 2.4) * 40 * age), i, 0.2 + 0.24 * dice(i, 5));
            }
            stage.motes(0, 46, 0x70FFE0, open * (1 - ramp(end - 0.2, end, t)), 20, t, 60, 3.6);
        }).zoom(RIVER_ZOOM);
    }

    /** 배가 물기둥을 타고 솟구치고, 강이 닫힌다. down은 빨려 들어간 시간 */
    static Effect hadesUp(double down) {
        return new Sculptor(0, 2.7, (stage, t) -> {
            double open = 1 - ramp(1.7, 2.5, t), sink = 1 - ramp(0, 1, t), flow = down + t;
            river(stage, open, flow, sink, t);
            souls(stage, pop(0.3, 0.8, t) * (1 - ramp(1.6, 2.1, t)), flow, 1 - ease(0.2, 1, t) + ramp(1.5, 2.1, t), t);
            Boat boat = up(t);
            if (boat.at.y > -46) ferry(stage, boat, 1);
            spout(stage, t);
            stage.wave(4, t, 180, 0x60F0D8, 0.8);
            stage.wave(4, t - 0.7, 150, 0x60F0D8, 0.8);
            stage.flash(new Vec3(0, 20, 0), t, 180, 0x40E8C8, 0.45);
            stage.motes(0, 46, 0x70FFE0, open, 20, flow, 60, 3.6);
        }).zoom(RIVER_ZOOM);
    }

    private record Boat(Vec3 at, double turn, double pitch) {
    }

    private static double sink(double end, double t) {
        return ramp(end * 0.45, end, t);
    }

    /** 가운데에서 떠올라 가장자리까지 나갔다가, 물살을 타고 돌며 가운데로 빨려 든다. */
    private static Boat down(double end, double t) {
        double sink = sink(end, t), out = 0.56 * ramp(0.05, 0.6, t) * (1 - 0.95 * ramp(0.3, 1, sink)), angle = 0.5 + t * 1.1 + 7 * sink * sink;
        double high = Math.max(-1, wet(out, angle, t * 3.2 + sink * 6, 0.8)) + 2 - 40 * Math.pow(ramp(0.6, 1, sink), 2) - 10 * (1 - ease(0, 0.4, t));
        return new Boat(around(angle, RIVER * out, high + 1.2 * Math.sin(t * 4)), facing(new Vec3(Math.cos(angle), 0, Math.sin(angle))) + 0.5 * sink, 0.1 * Math.sin(t * 3) - 0.6 * ramp(0.5, 0.95, sink));
    }

    private static Boat up(double t) {
        double leap = lin(0, 0.7, t), sunk = ramp(0.95, 1.7, t);
        double high = leap < 1 ? -20 + 58 * Math.sin(leap * Math.PI * 0.62) - 29 * ramp(0.6, 1, leap) : 3 + 3 * Math.sin((t - 0.7) * 9) * Math.exp(-(t - 0.7) * 3);
        return new Boat(new Vec3(0, high - 50 * sunk * sunk, 0), Math.PI + 0.7 - sunk * 3, 0.7 * (1 - ramp(0.35, 1, leap)) + 0.12 * Math.sin(t * 8) * Math.exp(-t * 1.5));
    }

    /** 몹을 배에 태운다. 배에서 내리면 제자리로 돌아온다. */
    static void ride(LivingEntity body, SceneView view, double end) {
        Lift.put(body.getId(), end + 0.3, t -> move(view, down(end, Math.min(t, end)), 5, ramp(0, 0.25, t), body, true));
    }

    static void leap(LivingEntity body, SceneView view) {
        Lift.put(body.getId(), 1.1, t -> move(view, up(t), 4, 1 - ramp(0.8, 1.05, t), body, false));
    }

    private static Lift.Move move(SceneView view, Boat boat, double seat, double part, LivingEntity body, boolean lying) {
        double yaw = Mth.rotLerp(Minecraft.getInstance().getFrameTime(), body.yBodyRotO, body.yBodyRot);
        Vec3 at = boat.at.add(0, seat, 0);
        double turn = lying ? view.turnOf(boat.turn) - Math.PI / 2 - Math.toRadians(yaw) : 0;
        // 누운 몸은 발에서 머리 쪽으로 뻗어 있으므로, 몸의 가운데가 배의 가운데에 오게 당긴다.
        if (lying) at = at.add(around(-boat.turn, -21, 0));
        return new Lift.Move(view.wayOf(at.scale(part * RIVER_ZOOM)), Mth.wrapDegrees(Math.toDegrees(turn)) * Math.PI / 180 * part);
    }

    private static void ferry(Sculptor stage, Boat boat, double size) {
        stage.put("boat", boat.at, boat.pitch, boat.turn, 0, 0.8 * size);
        stage.glow(boat.at.add(Math.sin(boat.turn) * 30, 20, Math.cos(boat.turn) * 30), 40, 0x60FFE0, 0.6 * size);
    }

    /** 돌며 말려 들어가는 물마루 세 줄기 가운데 어디인가 */
    private static double crest(double out, double angle, double flow) {
        return Math.pow(0.5 + 0.5 * Math.sin(angle * 3 + 7.5 * out - flow), 2.2);
    }

    /** 가운데로 깊어지는 물의 높이. out은 0(가운데)에서 1(가장자리)까지 */
    private static double wet(double out, double angle, double flow, double deep) {
        double edge = ramp(0.9, 1, out);
        return mix(-(12 + 30 * deep) * Math.pow(1 - out, 2.5) + 6 * Math.exp(-Math.pow((out - 0.8) / 0.2, 2)) + crest(out, angle, flow) * 8.5 * ramp(0.12, 0.7, out)
                + 0.8 * Math.sin(angle * 11 + flow * 2.3 + out * 9), -3, edge * edge);
    }

    private static double shore(double angle, double flow, double t) {
        return RIVER - 1 + 5 * crest(0.9, angle, flow) + 1.6 * Math.sin(angle * 7 + t);
    }

    private static void river(Sculptor stage, double k, double t, double sink, double seconds) {
        if (k < 0.03) return;
        // 땅이 울퉁불퉁하면 구멍을 내지 않고 그 위로 흐르는 물만 그린다.
        boolean pit = stage.open(43 * k);
        double flow = t * 3.2 + sink * 6, deep = pit ? 0.75 + 0.35 * sink : -0.4;
        stage.sheet(Sculptor.Liquid.STYX, 96, 24, (part, out) -> {
            double angle = part * CIRCLE, crest = crest(out, angle, flow), far = shore(angle, flow, t) * k * out, high = wet(out, angle, flow, deep) * k + (pit ? 0 : 3 * (1 - out));
            double foam = Math.min(0.6, 0.46 * ramp(0.62, 1, crest) * ramp(0.2, 0.6, out) + 0.3 * bump(0.8, 0.87, 0.9, 0.95, out) + 0.5 * ramp(0.16, 0.02, out));
            double shade = mix(0.5, 1.02, ramp(0, 0.55, out)) * (0.8 + 0.3 * crest) * (1 - 0.5 * ramp(0.84, 0.97, out));
            return new Sculptor.Point(Math.sin(angle) * far, high, -Math.cos(angle) * far, foam, shade, part * 2 + out * 1.1 - flow * 0.055, out * 0.8 + t * 0.22);
        });
        if (pit) stage.glow(new Vec3(0, -4, 0), 60 * k, 0x20F0C8, 0.4);
        stage.pool(170 * k, 0x20D0B0, 0.3);
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 6; i++) {
                double out = 0.9 - i * 0.062, angle = (flow - 7.5 * out + Math.PI / 2 + j * CIRCLE) / 3, size = (0.62 - i * 0.065) * k * (0.9 + 0.16 * Math.sin(t * 6 + i * 2 + j));
                stage.put(i > 2 ? "curl1" : "curl0", "", 0, around(angle, shore(angle, flow, t) * k * out, wet(out, angle, flow, deep) * k - 1), 0.12, -angle + 0.22, 0, size, size, size * 0.8);
            }
        }
        for (int i = 0; i < 30; i++) {
            double part = wrap(t * 1.1 + dice(i, 6), 1), out = 0.55 + 0.4 * dice(i, 7), angle = (flow - 7.5 * out + Math.PI / 2 + i % 3 * CIRCLE) / 3 - part * 0.5;
            drop(stage, around(angle, shore(angle, flow, t) * k * out + 9 * part, 9 + 34 * part * (1 - part) * (0.5 + dice(i, 8))), i, (0.1 + 0.16 * dice(i, 9)) * Math.sin(part * Math.PI) * k);
        }
    }

    private static void drop(Sculptor stage, Vec3 at, int index, double size) {
        stage.up(index % 2 > 0 ? "drop1" : "drop0", at, stage.face(at), size);
    }

    /** 물에 허리까지 잠겨 떠내려가는 넋과, 물 위로 떠오른 넋 */
    private static void souls(Sculptor stage, double k, double t, double sink, double seconds) {
        if (k < 0.03) return;
        for (int i = 0; i < 9; i++) {
            double wide = dice(i, 2), flow = t * 3.2 + sink * 6, angle = i * CIRCLE / 9;
            boolean flies = i % 3 == 0;
            angle += flow / 3 * (flies ? 0.7 : 1);
            double out = mix(flies ? 0.8 : 0.56 + 0.2 * wide, 0.2, clamp(sink)), high = flies ? 30 + 14 * dice(i, 1) + 4 * Math.sin(t * 2 + i) - 40 * sink : wet(out, angle, flow, 0.8) + 9 + 3 * Math.sin(t * 3 + i * 2);
            Vec3 at = around(angle, RIVER * out, high);
            double size = 0.56 * k * (0.62 + 0.3 * wide);
            stage.put("soul", "swim", wrap(t * 1.3 + dice(i, 1), 1), at, flies ? 0.4 : 1.05, facing(new Vec3(Math.cos(angle), 0, Math.sin(angle))) + (flies ? 0 : 0.35 * Math.sin(t * 2 + i)), 0.2 * Math.sin(t * 2.6 + i), size, size, size);
            stage.glow(at, 34, 0x60FFE0, 0.24 * k);
            for (int j = 0; j < 3 && !flies; j++) stage.up("drop0", around(angle + (j - 1) * 0.1, RIVER * out + 3 * (j - 1), high - 7), j, 0.3 * k * (0.62 + 0.3 * wide));
        }
    }

    /** 솟구치는 물기둥. 위에서 꽃처럼 벌어진다. */
    private static void spout(Sculptor stage, double t) {
        double high = 60 * ease(0, 0.3, t) * (1 - ramp(0.5, 1.1, t)), left = 1 - ramp(0.7, 1.1, t);
        if (high > 2) {
            stage.sheet(Sculptor.Liquid.STYX, 48, 16, (part, up) -> {
                double angle = part * CIRCLE, far = (13 + 3 * Math.sin(angle * 3 + up * 7 - t * 12) + 1.4 * Math.sin(angle * 7 + t * 9)) * (0.55 + 0.45 * left) * (1 + 0.5 * Math.pow(1 - up, 5) + 1.5 * Math.pow(up, 4));
                double at = high * (up - 0.22 * Math.pow(up, 6)) + 5 * up * up * Math.sin(angle * 5 + t * 6);
                return new Sculptor.Point(Math.sin(angle) * far, at - 8, -Math.cos(angle) * far, Math.min(0.52, 0.28 + 0.3 * up * up), 0.75 + 0.35 * up, part * 2, up * 0.9 - t * 1.6);
            });
        }
        for (int i = 0; i < 46; i++) {
            double speed = 22 + 44 * dice(i, 11), age = t - 0.08 - dice(i, 12) * 0.3, up = 20 + (110 + 70 * dice(i, 13)) * age - 190 * age * age;
            if (age > 0 && up > 0) drop(stage, new Vec3(Math.sin(i * 2.4) * speed * age * 1.5, up, Math.cos(i * 2.4) * speed * age * 1.5), i, (0.2 + 0.32 * dice(i, 14)) * (1 - ramp(0.8, 1.3, age)));
        }
        double curl = bump(0.05, 0.3, 0.6, 1.1, t);
        for (int i = 0; i < 14 && curl > 0.02; i++) {
            double angle = i * CIRCLE / 14;
            stage.put(i % 2 > 0 ? "curl1" : "curl0", around(angle, 26 + 26 * ease(0, 0.9, t), 4), -0.3, -angle + Math.PI / 2, 0, 0.75 * curl);
        }
    }

    // ---- 크로노스 ----

    /** 시계판의 반지름 */
    private static final double DIAL = 96;
    /** 자리, 도는 방향, 크기, 맞물려 도는 빠르기, 이가 어긋난 정도 */
    private static final String[] GEARS = {"gear_l", "gear_m", "gear_s", "gear_i", "gear_s", "gear_m", "gear_l", "gear_s"};
    private static final double[][] GEAR = {{-74, 23, -58, 0.62, 0.82, 1, 0}, {-39, 38, -72, 0.5, 0.82, -1.5, 0.12}, {-100, 44, -39, 0.72, 0.82, -2.4, 0}, {82, 17, -34, -0.92, 0.8, 1, 0},
            {67, 40, -58, -0.92, 0.85, -2, 0}, {58, 9, 66, -2.35, 0.72, 1.3, 0}, {-84, 5, 42, 2.2, 0.56, -1, 0}, {-60, 13, 68, 2.5, 0.8, 2.3, 0}};
    private static final double[][] ROCKS = {{-96, -8, 0.62}, {-64, 62, 0.5}, {30, 90, 0.66}, {92, 22, 0.56}, {50, -84, 0.72}, {-22, -96, 0.6}, {88, 48, 0.4}, {-30, 88, 0.42}, {-98, 18, 0.4}, {18, -98, 0.44}};

    /** 시계판의 끝이 시간이 느려지는 범위다. 앞에서 조립되고, 끝날 때 거꾸로 돌며 흩어진다. */
    static Effect clock(double reach, double end) {
        return new Sculptor(0, end + 0.35, (stage, now) -> clock(stage, now, end)).zoom(reach / DIAL);
    }

    private static void clock(Sculptor stage, double now, double end) {
        double t = now * 1.55, close = end - 0.75, out = ramp(close, end + 0.15, now), slow = t < 1.7 ? t * 1.2 : 2.04 + (now - 1.7 / 1.55) * 0.45, turn = slow - out * out * 5, left = 1 - ramp(close + 0.05, end + 0.2, now);
        stage.pool(230, 0x8050FF, 0.5 * pop(0.2, 1.2, t) * left);
        double rise = out * 30;
        dial(stage, "dial_out", 3 + drop(0, 60, t) + rise, turn * 0.12, pop(0, 0.8, t) * left, 0, turn);
        dial(stage, "dial_mid", 8 + 1.2 * Math.sin(turn * 1.4) + drop(0.25, 80, t) + rise * 1.4, -turn * 0.3, pop(0.25, 1, t) * left * 1.02, 0.03, turn);
        dial(stage, "dial_in", 13 + 1.4 * Math.sin(turn * 1.4 + 1) + drop(0.5, 100, t) + rise * 1.8, turn * 0.5, pop(0.5, 1.2, t) * left * 0.86, 0.06, turn);
        stage.lay("hand_hour", new Vec3(0, 18 + drop(0.8, 70, t) + rise * 2, 0), -turn * 0.22 - 0.9, 0, 0, pop(0.8, 1.4, t) * left, 1);
        stage.lay("hand_min", new Vec3(0, 21.5 + drop(1, 90, t) + rise * 2.2, 0), -turn * 1.3 + 0.4, 0, 0, pop(1, 1.6, t) * left, 1);
        for (int i = 0; i < GEARS.length; i++) {
            double[] gear = GEAR[i];
            double grown = pop(0.35 + i * 0.09, 1.1 + i * 0.09, t) * left;
            stage.put(GEARS[i], stage.land(new Vec3(gear[0], 0, gear[2])).add(0, gear[1] - 46 * (1 - Math.min(1, grown)), 0), i > 4 ? -0.75 : -0.12, gear[3], turn * gear[5] * 0.9 + gear[6], gear[4] * grown);
        }
        for (int i = 0; i < ROCKS.length; i++) {
            stage.up(i % 2 > 0 ? "ame_b" : "ame_a", stage.land(new Vec3(ROCKS[i][0], 0, ROCKS[i][1])), i * 1.9, ROCKS[i][2] * 1.05 * pop(0.7 + i * 0.07, 1.3 + i * 0.07, t) * left);
        }
        for (int i = 0; i < 12; i++) {
            double grown = pop(0.7 + i * 0.06, 1.2 + i * 0.06, t) * left;
            Vec3 at = around(i * CIRCLE / 12 - turn * 0.12, 77, 18 + 2.5 * Math.sin(turn * 3 + i));
            stage.up("num" + ((i + 11) % 12 + 1), at, stage.face(at), 0.62 * grown);
            if (grown > 0.5) stage.glow(at, 22, 0xA070FF, 0.22 * grown);
        }
        double hung = pop(1, 1.6, t) * left;
        Vec3 glass = new Vec3(0, 84 + 2 * Math.sin(turn * 2), 0);
        stage.put("glass", "run", lin(0.9, close, now), glass, 0.08 * Math.sin(turn * 1.6), turn * 0.8, 0.1, 0.62 * hung, 0.62 * hung, 0.62 * hung);
        stage.glow(glass.add(0, 14, 0), 66, 0xFFC860, 0.38 * hung);
        // 멈춘 모래알. 시간이 흐를 때만 떨어진다.
        double lit = 0.9 * pop(1, 1.7, t) * left;
        for (int i = 0; i < 70 && lit > 0.02; i++) {
            double far = 84 * Math.sqrt(dice(i, 2));
            stage.light("bloom_mote", i % 4, around(dice(i, 1) * CIRCLE, far, 3 + wrap(dice(i, 3) * 60 - turn * 7, 60)), 2.4 + 1.6 * dice(i, 4)).tint(i % 3 > 0 ? 0xFFD070 : 0xC090FF).alpha(lit);
        }
        stage.wave(1, now - 1, 230, 0xB890FF, 1);
        stage.wave(1, now - close, 230, 0xB890FF, 0.9);
    }

    /** 위에서 내려앉는 높이 */
    private static double drop(double from, double high, double t) {
        return high * Math.pow(1 - lin(from, from + 0.7, t), 3);
    }

    private static void dial(Sculptor stage, String name, double high, double spin, double size, double tilt, double turn) {
        stage.lay(name, new Vec3(0, high, 0), spin, tilt * Math.sin(turn * 0.8), tilt * Math.cos(turn * 0.8), size, 2);
    }

    /** 시간을 멈춰 죽음을 넘긴 순간. 작은 시계가 거꾸로 돈다. */
    static Effect rewind() {
        return new Sculptor(0, 2.3, (stage, t) -> {
            double size = pop(0, 0.35, t) * (1 - ramp(1.8, 2.25, t)), turn = -t * 2.6;
            dial(stage, "dial_out", 3, turn * 0.3, size, 0, turn);
            dial(stage, "dial_mid", 9, -turn * 0.6, size, 0.04, turn);
            dial(stage, "dial_in", 15, turn, size * 0.86, 0.08, turn);
            stage.lay("hand_hour", new Vec3(0, 21, 0), -turn * 0.5, 0, 0, size, 1);
            stage.lay("hand_min", new Vec3(0, 25, 0), -turn * 2.4, 0, 0, size, 1);
            stage.pool(230, 0x8050FF, 0.5 * size);
            stage.wave(1, t - 0.05, 230, 0xB890FF, 0.9);
            stage.motes(0, 84, 0xFFD070, size, 40, -t, 50, 4);
        }).zoom(0.42);
    }

    // ---- 아프로디테 ----

    /** 거품 물결이 닿는 반지름 */
    private static final double SEA = 100;

    /** 조개가 떠올라 열린다. 물결은 매혹되는 순간의 장면이 그린다. */
    static Effect shell(double reach, double end) {
        return new Sculptor(0, end + 3, (stage, now) -> {
            double t = now * 1.8 / end, after = now - end, out = ramp(2.1, 2.8, after), grown = pop(0.1, 0.9, t) * (1 - out), opened = ease(0.8, 1.7, t) * (1 - ramp(1.7, 2.3, after)), high = mix(-34, 0, ease(0.1, 0.9, t));
            stage.pool(210, 0xFF90B8, 0.5 * grown);
            Vec3 hinge = stage.land(new Vec3(0, 5 + high, -13));
            stage.put("shell", "open", opened, hinge, mix(1.32, -0.2, opened), 0, 0, 0.62 * grown, 0.62 * grown, -0.62 * grown);
            stage.put("shell", "open", 1, hinge, 1.42, 0, 0, 0.58 * grown, 0.58 * grown, 0.58 * grown);
            // 범위의 끝을 두른 거품이 매혹되는 때까지 안에서 밖으로 차오른다.
            foam(stage, 3, mix(34, SEA - 6, ease(0.2, 1.7, t)), 0.6 + 0.25 * Math.sin(t * 2), pop(0.1, 0.6, t) * (1 - ramp(0.2, 0.7, after)), now, 0.8);
            for (int i = 0; i < 9; i++) {
                double size = (0.5 + 0.4 * dice(i, 4)) * pop(1.1 + i * 0.06, 1.6 + i * 0.06, t) * (1 - out);
                stage.up("pearl", stage.land(around(i * 0.7 + 2.4, 30 + 26 * dice(i, 3), 4 + 9 * Math.abs(Math.sin(now * 2.4 + i)) * bump(1.1, 1.5, 2.4, 3.4, t))), i, size);
            }
            for (int i = 0; i < 34; i++) {
                double part = wrap(now * 0.22 + dice(i, 11), 1), angle = i * 2.4 + part * 2, far = 88 * Math.sqrt(dice(i, 12));
                stage.plain("bloom_petal", (now * 9 + i) % 6, around(angle, far, 74 * (1 - part)), 5).tint(0xFFD0E0).turn(now * 2 + i).alpha(Math.sin(part * Math.PI) * grown);
            }
            stage.motes(0, 60, 0xFFD8EC, grown, 34, now, 56, 4);
            stage.glow(new Vec3(0, 24, -6), 120, 0xFFB0D0, 0.3 * opened * grown);
        }).zoom(reach / SEA);
    }

    /** 매혹의 물결이 퍼지고 하트가 떠오른다. */
    static Effect charm(double reach) {
        return new Sculptor(0, 3, (stage, t) -> {
            double out = ramp(2.2, 2.9, t);
            for (int i = 0; i < 3; i++) {
                double age = t - i * 0.32;
                if (age > 0) foam(stage, i, mix(26, SEA - 4 - i * 3, ease(0, 1.1, age)), bump(0, 0.4, 1, 1.6, age), bump(0, 0.2, 1.2, 1.8, age), t, 1);
            }
            for (int i = 0; i < 10; i++) {
                double size = pop(0, 0.5, t - i * 0.04) * (1 - out), angle = i * CIRCLE / 10 + t * 0.35;
                Vec3 at = around(angle, mix(8, 54 + 26 * dice(i, 6), ease(0, 1.1, t - i * 0.04)), 30 + 24 * dice(i, 7) + 4 * Math.sin(t * 2.4 + i));
                double wide = (0.5 + 0.22 * dice(i, 8)) * size;
                stage.put("heart", "flap", wrap(t * 2.2 + i * 0.21, 1), at, 0, stage.face(at) + 0.5 * Math.sin(t + i), 0, wide, wide, wide);
                if (size > 0.4) stage.glow(at, 34, 0xFF80B0, 0.22 * size);
            }
            stage.flash(new Vec3(0, 26, 0), t, 230, 0xFFC0DC, 0.45);
            stage.wave(1, t, 240, 0xFF90C0, 1.1);
            stage.shards(new Vec3(0, 24, 0), t, 30, 70, 0xFFD0E4, 2.4, 3, 1);
        }).zoom(reach / SEA);
    }

    /** 가장자리가 고르지 않은 거품 한 겹. high는 솟은 정도 */
    private static void foam(Sculptor stage, int row, double far, double high, double k, double t, double size) {
        if (k < 0.02) return;
        int count = (int) Math.round(CIRCLE * far / 6.5);
        for (int i = 0; i < count; i++) {
            double angle = i * CIRCLE / count + row * 0.4, odd = dice(i, row), up = high * (11 + 9 * dice(i, row + 5)) * (0.7 + 0.5 * Math.sin(angle * 7 - t * 2));
            Vec3 at = stage.land(around(angle, far + 5 * Math.sin(angle * 5 + row) + 4 * (odd - 0.5), -5 + Math.max(1, up)));
            stage.put("foam" + i % 3, at, -0.2, stage.face(at) + odd - 0.5, 0, (0.42 + 0.4 * odd) * k * size);
            if (i % 2 == 0) continue;
            Vec3 low = stage.land(around(angle, far + 7 + 7 * odd, 1.5));
            stage.up("foam0", low, stage.face(low), (0.16 + 0.16 * odd) * k * (0.6 + high) * size);
        }
    }
}
