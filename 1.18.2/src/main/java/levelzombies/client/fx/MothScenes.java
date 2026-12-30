package levelzombies.client.fx;

import levelzombies.client.mob.Models;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.HardChloris;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import static levelzombies.client.fx.ChlorisScenes.blend;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.GOLD;
import static levelzombies.client.fx.Garden.HOT;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.PALE;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 몸이 나비 떼로 흩어지고 뭉치는 장면: 각성하는 순간, 나비 이동, 쓰러질 때. 길이는 1/16블록, 앞은 -Z다. */
final class MothScenes {
    private static final int EMBER = 0xFF8A38;
    private static final String[] FRESH = {"lily_pink", "daisy_white", "daisy_gold", "cup_violet"};
    /** 몸에서 나비가 나오는 자리의 수 */
    private static final int BODY = 170;

    private final ChlorisScenes scene;
    private final List<Vec3> places;

    MothScenes(ChlorisScenes scene) {
        this.scene = scene;
        places = scene.places;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case REBIRTH -> rebirth();
            case SHIFT -> shift();
            default -> last();
        }
    }

    /** 그 모델의 몸 곳곳. turn은 장면의 앞에서 몸이 돈 라디안 */
    private static List<Vec3> body(String model, double turn) {
        double cos = Math.cos(turn), sin = Math.sin(turn);
        return Models.get(model).points(BODY).stream().map(place -> new Vec3((place.x * cos - place.z * sin) / 2, place.y / 2, (place.x * sin + place.z * cos) / 2)).toList();
    }

    /** 장면이 시작될 때 몸이 보는 쪽. 장면의 앞에서 오른쪽으로 돈 라디안이다. */
    private double facing() {
        return scene.chloris == null ? 0 : Math.toRadians(Mth.wrapDegrees(scene.chloris.yBodyRot - scene.show.yaw()));
    }

    /** 들꽃 한 송이 */
    static void wild(Garden garden, String kind, Vec3 at, double size, double turn, double open) {
        garden.plant(kind, "open", open, at, 0, turn, 0, 0.3 * size);
    }

    // ---- 각성하는 순간 ----

    /** 머리부터 나비로 흩어져 하늘의 한 점에 모이고, 떨어지며 각성한 몸이 된다. 둘레의 마른 꽃이 차례로 불씨를 켠다. */
    private void rebirth() {
        double ash = ChlorisCue.ASHES / 20.0, open = ChlorisCue.HUSK_OPEN / 20.0, born = ChlorisCue.REBORN / 20.0;
        List<Vec3> from = body("chloris_withered", 0), to = body("chloris_ashen", 0);
        Vec3 top = new Vec3(0, 100, 0);
        SkyView.darken(born + 0.6, 0.3F, 0x1A0A10);
        scene.garden(8, (garden, time) -> {
            crumbs(garden, time);
            for (int i = 0; i < 14; i++) emberFlower(garden, time, i, ash, born);
            double drop = ramp(open, open + 0.42, time), beat = 1 + 0.13 * Math.pow(Math.max(0, Math.sin((time - 2) * 6.5)), 4) * ramp(2, 2.6, time);
            Vec3 ball = top.add(0, -72 * drop, 0);
            for (int i = 0; i < 260 && time < born; i++) {
                double part = (time - 0.35 - 1.25 * (1 - dice(i, 2)) - 0.1 * dice(i, 3)) / 1.35;
                if (part <= 0) continue;
                Vec3 source = from.get(i % BODY);
                double angle = i * 2.4 + time * (2.6 + dice(i, 4)), high = dice(i, 5) * 2 - 1, radius = 23 * beat * (1 - 0.6 * drop) * (1 - ramp(open + 0.25, born, time)), wide = Math.sqrt(1 - high * high) * radius, alpha = 1;
                Vec3 at;
                if (part < 1) {
                    double eased = part * part * (3 - 2 * part), far = Mth.lerp(eased, (8 + 30 * Math.sin(eased * Math.PI)) * Math.min(1, part * 3), wide);
                    at = new Vec3(source.x * (1 - eased) + Math.sin(angle) * far, Mth.lerp(eased, source.y, ball.y + high * radius), source.z * (1 - eased) - Math.cos(angle) * far);
                    alpha = Math.min(1, part * 8);
                } else at = ball.add(Math.sin(angle) * wide, high * radius, -Math.cos(angle) * wide);
                if (time > open + 0.3) {
                    double joined = ramp(open + 0.3, born, time);
                    at = mix(at, to.get(i % BODY), joined);
                    alpha = 1 - ramp(0.7, 1, joined);
                }
                if (i % 13 == 0) garden.moth(at, new Vec3(Math.cos(angle), 0, Math.sin(angle)), i, time, 0.7 * alpha, false);
                else garden.flit(at, i, time, 9 + 4 * dice(i, 9), alpha, blend(0xD8C0EC, 0xFFE4D0, ramp(1.5, 3.4, time)));
            }
            double lit = ramp(1.6, 2.8, time) * (1 - ramp(born, born + 0.3, time));
            garden.glow(ball, 120 * beat, EMBER, 0.75 * lit);
            garden.glow(ball, 46 * beat, 0xFFE8C0, lit);
            double drawn = ramp(ash, ash + 0.6, time) * (1 - ramp(open, born, time));
            for (int i = 0; i < 70 && drawn > 0.02; i++) {
                double part = wrap(time * (0.45 + 0.2 * dice(i, 11)) + dice(i, 12), 1);
                garden.light("bloom_mote", 0, around(CIRCLE * dice(i, 13) + part * 1.6, 105 * Math.pow(1 - part, 1.2) + 2, 1.4 + 88 * part * part), 3.6).tint(i % 3 == 0 ? 0xFFE090 : 0xFF8C30).alpha(drawn * Math.min(1, part * 5));
            }
            for (int i = 0; i < 6 && time > open && time < born; i++) {
                double angle = i * CIRCLE / 6;
                garden.ribbon("w_slash", List.of(top.add(around(angle, 10, 0)), ball.add(around(angle + 0.6, 9, 18)), ball.add(around(angle + 1.2, 6, 0))), part -> 2 + 6 * part, i % 2 == 0 ? PALE : EMBER, 0.8 * drop, true);
            }
            awake(garden, time, time - born);
        });
    }

    /** 바스러지는 꽃잎과 떠오르는 재 조각 */
    private static void crumbs(Garden garden, double time) {
        for (int i = 0; i < 60; i++) {
            double part = (time - 0.2 - i * 0.018) / 1.4;
            if (part <= 0 || part >= 1) continue;
            double angle = i * 2.4 + part * 2;
            garden.plain("bloom_dry_leaf", (time * 9 + i) % 6, around(angle, 7 + 30 * part, 4 + 38 * dice(i, 2) * (1 - part) + 22 * part * (1 - part)), 5).turn(time * 3 + i).alpha(1 - part);
            if (i % 4 == 0) garden.plain("bloom_smoke" + i % 3, 1 + 7 * part, around(angle, 24 * part, 8 + 10 * part), 18 + 12 * part).alpha(0.55 * (1 - part));
        }
        if (time < 0.3 || time > 3.3) return;
        garden.soil(ground -> {
            for (int i = 0; i < 46; i++) {
                double part = (time - 0.3 - 0.9 * dice(i, 41)) / 2.1;
                if (part <= 0 || part >= 1) continue;
                double size = (1.6 + 3 * dice(i, 43)) * (1 - part * part);
                Vec3 at = around(i * 2.4 + part * 4, 6 + 26 * Math.sin(part * Math.PI) * (0.5 + 0.7 * dice(i, 42)), 6 + 30 * dice(i, 44) * (1 - part) + 88 * part * part);
                Garden.slab(ground, at, time * 2 + i, i, time + i, size, size, size, i % 5 == 0 ? 0xFF9040 : i % 3 == 0 ? 0x6C6068 : i % 3 == 1 ? 0x8C7C80 : 0x4C4048);
            }
        });
    }

    private static void emberFlower(Garden garden, double time, int index, double ash, double born) {
        double angle = index * CIRCLE / 14, first = ash + index * 0.15, lit = ramp(first, first + 0.3, time), grown = ramp(0.4 + index * 0.03, 1.1 + index * 0.03, time) * (1 - ramp(7, 7.8, time));
        if (grown < 0.02) return;
        Vec3 at = garden.land(around(angle, 72 + 10 * (index % 2), 0));
        garden.plant(lit > 0.5 ? "ember_lit" : "ember_ash", "open", 0.06 + 0.84 * lit + 0.1 * ramp(born, born + 0.3, time), at,
                -0.35 * bump(born, born + 0.12, born + 0.3, born + 0.9, time) + 0.03 * Math.sin(time * 2 + index), -angle, 0, 0.6 * grown * (1 + 0.12 * bump(first + 0.1, first + 0.2, first + 0.25, first + 0.5, time)));
        garden.glow(at.add(0, 13, 0), 34 * grown, EMBER, 0.65 * lit);
        for (int j = 0; j < 5 && lit > 0.3; j++) {
            double part = wrap(time * (0.7 + 0.3 * dice(j, index)) + dice(index, j + 9), 1);
            garden.light("bloom_mote", j % 4, at.add(5 * Math.sin(j * 2.4 + part * 4), 11 + 22 * part, 5 * Math.cos(j * 2.4 + part * 4)), 3.2 * (1 - part) + 0.8).tint(j % 2 == 0 ? 0xFF6020 : 0xFFB040).alpha(lit * grown * Math.sin(part * Math.PI));
        }
    }

    /** 몸이 뭉치는 순간 땅이 들썩이고 나비가 사방으로 날아간다. */
    private static void awake(Garden garden, double time, double age) {
        garden.flash(new Vec3(0, 34, 0), age + 0.05, 300, 0xFFD0A0, 0.7);
        garden.quake(NONE, age, 210, EMBER, 0.75);
        garden.gust(new Vec3(0, 18, 0), age, 260, new String[]{"ember"}, 1.2, 44);
        garden.petals("w_petal", new Vec3(0, 30, 0), age, 80, 105, 4);
        for (int i = 0; i < 150 && age > 0; i++) {
            double part = age / (1.5 + 1.4 * dice(i, 31));
            if (part >= 1) continue;
            double angle = i * 2.4 + part * 2.4;
            Vec3 at = around(angle, 14 + 130 * (1 - Math.pow(1 - part, 2.4)) * (0.35 + 0.65 * dice(i, 32)), 30 + 66 * part * (dice(i, 33) - 0.15));
            if (i % 12 == 0) garden.moth(at, new Vec3(Math.sin(angle), 0, -Math.cos(angle)), i, time, 0.75 * (1 - part * part), false);
            else garden.flit(at, i, time, 10, 1 - part * part);
        }
        garden.glow(new Vec3(0, 34, 0), 130, EMBER, 0.4 * bump(0, 0.35, 1.2, 2, age));
    }

    // ---- 나비 이동 ----

    /** 맞는 순간 나비로 흩어지고, 옮겨 갈 자리에 핀 나비 꽃으로 모여들어 다시 몸이 된다. */
    private void shift() {
        double moved = ChlorisCue.SHIFT_MOVE / 20.0, back = ChlorisCue.SHIFT_BACK / 20.0;
        Vec3 to = places.get(0), middle = new Vec3(0, 26, 0), goal = to.add(0, 26, 0);
        List<Vec3> body = body("chloris_ashen", facing());
        scene.garden(3.4, (garden, time) -> {
            garden.flash(middle, time, 130, PALE);
            garden.light("w_burst", Math.min(6.9, time * 12), middle, 100).tint(HOT).alpha(1 - ramp(0.25, 0.6, time));
            garden.gust(middle, time, 120, "wilt");
            for (int i = 0; i < BODY; i++) {
                double part = (time - 0.02 - 0.34 * dice(i, 11)) / (0.72 + 0.22 * dice(i, 12));
                if (part > 0 && part < 1) travel(garden, body.get(i), to.add(body.get(i)), i, part, time);
            }
            astray(garden, to, middle, time);
            garden.glow(goal, 90 * ramp(0.6, back, time), PALE, 0.6 * bump(0.25, 0.5, back + 0.1, back + 0.5, time));
            mothFlower(garden, garden.land(Garden.flat(to)), time + 0.15);
            double age = time - back;
            garden.flash(goal, age, 110, PALE);
            garden.gust(to.add(0, 14, 0), age, 130, "wilt");
            for (int i = 0; i < 40 && age > 0 && age < 1.1; i++) {
                double part = age / 1.1;
                garden.flit(goal.add(around(i * 2.4 + part * 2, 12 + 60 * (1 - Math.pow(1 - part, 2)) * (0.4 + 0.6 * dice(i, 21)), 24 * part * (dice(i, 22) - 0.2))), i, time, 8 * (1 - 0.5 * part), 1 - part);
            }
            for (int i = 0; i < 5 && age > 0.15 && age < 1; i++) garden.light("bloom_star", (time * 6 + i) % 4, to.add(around(time * 2.6 + i * CIRCLE / 5, 13, 50)), 9).tint(0xFFE8A0).alpha(1);
        });
    }

    /** 몸의 한 자리에서 옮겨 갈 몸의 같은 자리로 날아가는 나비. 아홉 마리에 하나는 크고 꼬리를 끈다. */
    private static void travel(Garden garden, Vec3 from, Vec3 to, int index, double part, double time) {
        DoubleFunction<Vec3> way = now -> {
            double eased = now * now * (3 - 2 * now), bow = Math.sin(now * Math.PI), angle = index * 2.4 + now * 7;
            Vec3 place = mix(from, to, eased);
            return new Vec3(place.x + Math.sin(angle) * 22 * bow * (0.3 + dice(index, 3)), Math.max(1.5, place.y + 30 * bow * (0.35 + 0.9 * dice(index, 4)) + 3 * Math.sin(time * 9 + index)), place.z + Math.cos(angle) * 22 * bow * (0.3 + dice(index, 6)));
        };
        Vec3 at = way.apply(part);
        double alpha = Math.min(1, Math.min(part * 9, (1 - part) * 9));
        if (index % 9 > 0) {
            garden.flit(at, index, time, 7.5 + 4 * dice(index, 9), alpha);
            return;
        }
        garden.moth(at, way.apply(Math.min(1, part + 0.04)).subtract(way.apply(Math.max(0, part - 0.04))), index, time, (0.5 + 0.28 * dice(index, 8)) * alpha, false);
        List<Vec3> tail = new ArrayList<>();
        for (int i = 0; i <= 7; i++) tail.add(way.apply(Math.max(0, part - 0.02 * (7 - i))));
        garden.ribbon("w_slash", tail, along -> 2.6 * along, PALE, 0.5 * alpha, true);
    }

    /** 다른 쪽으로 흩어지는 작은 무리는 재가 된다. */
    private static void astray(Garden garden, Vec3 to, Vec3 middle, double time) {
        for (int flock = 0; flock < 4; flock++) {
            double angle = Garden.facing(to.scale(-1)) + (flock - 1.5) * 0.85;
            for (int i = 0; i < 9; i++) {
                double part = (time - 0.1 - 0.15 * dice(i, flock)) / 0.95;
                if (part <= 0 || part >= 1) continue;
                double far = 62 * (1 - Math.pow(1 - part, 2));
                Vec3 at = middle.add(-Math.sin(angle) * far + 12 * (dice(i, flock + 3) - 0.5) + 4 * Math.sin(time * 8 + i), 26 * part * (dice(i, flock + 5) - 0.1), -Math.cos(angle) * far + 12 * (dice(i, flock + 6) - 0.5));
                garden.flit(at, i, time, 7.5 * (1 - 0.5 * part), Math.min(1, (1 - part) * 1.2), part > 0.5 ? 0x806870 : 0xFFFFFF);
            }
        }
    }

    /** 옮겨 갈 자리에 돋는 날개 무늬 봉오리. 한 겹씩 열렸다가 꽃잎이 나비가 되어 떠난다. */
    private static void mothFlower(Garden garden, Vec3 at, double age) {
        if (age > 3.2) return;
        garden.prop("moth_flower", "life", age, false, at, 0, 0.3, 0, 0.56);
        garden.glow(at.add(0, 12, 0), 70 * ramp(0.6, 1.3, age), HOT, 0.4 * bump(0.5, 1.2, 2.2, 2.8, age));
        garden.groundLight(GLOW, 0, at, 150).tint(HOT).alpha(0.35 * bump(0.2, 1.1, 2.2, 2.9, age));
        for (int i = 0; i < 26 && age > 1.05 && age < 1.9; i++) {
            double part = (age - 1.05 - 0.15 * dice(i, 3)) / 0.65;
            if (part > 0 && part < 1) garden.light("bloom_mote", i % 4, at.add(around(i * 2.4, 8 + 38 * part * dice(i, 4), 10 + 34 * part * dice(i, 5) + 6 * part)), 4.5 * (1 - part)).tint(i % 2 == 0 ? 0xFFA8CC : 0xFFE090);
        }
        for (int i = 0; i < 17; i++) {
            double part = (age - 2.2 - 0.5 * dice(i, 6)) / 1.1;
            if (part <= 0 || part >= 1) continue;
            double angle = 0.3 - i * CIRCLE / 6 - (i > 5 ? 0.5 : 0);
            Vec3 place = at.add(around(angle + part, (i < 6 ? 30 : 18) + 26 * part, 7 + 58 * part * part + 14 * part));
            if (i % 2 == 1) garden.flit(place, i, age, 12, Math.min(1, Math.min(part * 6, (1 - part) * 3)));
            else garden.moth(place, new Vec3(Math.sin(angle), 0, -Math.cos(angle)), i, age, 0.85 * Math.min(1, Math.min(part * 5, (1 - part) * 3)), false);
        }
    }

    // ---- 쓰러질 때 ----

    /** 머리부터 나비가 되어 하늘로 올라가고, 시들었던 땅에 꽃밭이 돌아온다. 마지막 금빛 나비가 보상을 가져다준다. */
    private void last() {
        double fall = ChlorisCue.LAST_FALL, day = ChlorisCue.LAST_DAY, sits = ChlorisCue.LAST_SIT;
        List<Vec3> body = body("chloris_ashen", facing());
        Vec3[] hand = {places.isEmpty() ? new Vec3(0, 20, -40) : places.get(0).add(0, 20, 0)};
        scene.garden(sits + 3.4, (garden, time) -> {
            garden.sparks(new Vec3(0, 28, -6), time, 26, 40, 0xFFE0A0, 3);
            garden.flash(new Vec3(0, 28, -4), time, 90, 0xFFE8C8);
            garden.petals("w_petal", new Vec3(0, 24, 0), time, 50, 50, 2);
            garden.flare(Garden.GLOW, 0, new Vec3(0, 26, 0), 130).tint(0xFFE0B0).alpha(0.5 * bump(0.8, 1.8, day, day + 0.6, time));
            for (int i = 0; i < 230; i++) {
                Vec3 from = body.get(i % BODY);
                double part = (time - fall - 0.1 - 1.45 * (1 - Effect.clamp(from.y / 44)) - 0.3 * dice(i, 2)) / (2.6 + 1.2 * dice(i, 3));
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 + part * 5, far = 54 * part * (0.3 + 0.7 * dice(i, 4)), alpha = Math.min(1, Math.min(part * 9, (1 - part) * 4));
                Vec3 at = new Vec3(from.x * (1 - part) + Math.sin(angle) * far, from.y + 125 * part * part * (0.6 + 0.5 * dice(i, 5)) + 10 * part, from.z * (1 - part) + Math.cos(angle) * far);
                if (i % 11 == 0) garden.moth(at, new Vec3(Math.cos(angle), 0.4, -Math.sin(angle)), i, time, 0.72 * alpha, false);
                else garden.flit(at, i, time, 9.5, alpha, blend(0xFFFFFF, 0xFFC8DC, ramp(day - 0.4, day + 0.8, time)));
            }
            meadow(garden, time, time - day, 1 - ramp(sits + 2.2, sits + 3.3, time));
            Player player = Minecraft.getInstance().level.getNearestPlayer(scene.show.origin().x, scene.show.origin().y, scene.show.origin().z, HardChloris.GIFT_RANGE, false);
            if (player != null && time < sits) {
                float partial = Minecraft.getInstance().getFrameTime();
                Vec3 front = Vec3.directionFromRotation(0, player.getViewYRot(partial));
                hand[0] = scene.view.local(player.getPosition(partial).add(front.scale(0.7)).add(0, 1.15, 0));
            }
            golden(garden, time, hand[0], sits);
        });
    }

    /** 가운데에서부터 꽃밭이 번진다. */
    private void meadow(Garden garden, double time, double age, double left) {
        garden.flash(new Vec3(0, 22, 0), age + 0.1, 420, 0xFFF4D8, 0.8);
        garden.gust(new Vec3(0, 10, 0), age, 380, new String[]{"peony"}, 1.3, 46);
        garden.gust(new Vec3(0, 10, 0), age - 0.22, 300, new String[]{"gold"}, 1.3, 46);
        garden.gust(new Vec3(0, 10, 0), age - 0.44, 220, new String[]{"dream", "peony"}, 1.3, 46);
        if (age < 0) return;
        double reach = 250 * ramp(-0.05, 1.5, age);
        for (int i = 0; i < 210; i++) {
            double angle = i * 2.4, far = 14 + 225 * Math.sqrt(dice(i, 41)), part = Effect.clamp((reach - far) / 20);
            if (part <= 0) continue;
            wild(garden, FRESH[i % 4], garden.land(around(angle, far, 0)), (1.15 + 0.6 * dice(i, 42)) * (part < 1 ? 1.25 * part : 1) * left, 0.25 * Math.sin(time * 1.2 + i) + 1.8 * (dice(i, 43) - 0.5), part);
        }
        for (int i = 0; i < 60; i++) {
            double part = wrap(time * (0.1 + 0.08 * dice(i, 4)) + dice(i, 5), 1);
            garden.plain("w_rose", (time * 6 + i) % 6, around(i * 2.4 + part * 2, 130 * Math.sqrt(dice(i, 6)), 100 * (1 - part)), 6).turn(time * 2 + i).alpha(left * ramp(0, 0.8, age) * Math.min(1, part * 6));
        }
    }

    /** 하늘에서 맴돌며 내려와 손에 앉았다가 떠나는 금빛 나비 */
    private static void golden(Garden garden, double time, Vec3 hand, double sits) {
        double from = sits - 2.9, shown = ramp(from, from + 0.5, time), after = time - sits, up = after - 1.6;
        if (shown <= 0 || up > 1.6) return;
        DoubleFunction<Vec3> way = now -> {
            double part = ramp(from + 0.1, sits, now), angle = (1 - part) * 9, far = 44 * (1 - part);
            return mix(new Vec3(0, 96, 0), hand, part).add(Math.sin(angle) * far, 8 * Math.sin(now * 3) * (1 - part), Math.cos(angle) * far);
        };
        Vec3 at = up > 0 ? hand.add(6 * Math.sin(up * 5), 44 * up * up + 4 * up, -14 * up) : way.apply(time);
        boolean rests = after > 0 && up < 0;
        garden.moth(at, after > 0 ? hand.scale(-1) : way.apply(time + 0.05).subtract(at), 0, rests ? 0.17 * (0.5 + 0.5 * Math.sin(time * 2.2)) : time, 0.72 * shown, true);
        garden.glow(at, 36, GOLD, 0.85 * shown);
        garden.light("bloom_star", wrap(time * 5, 4), at, 15).tint(0xFFF0B0).alpha(0.8 * shown);
        for (int i = 0; i < 22 && after < 0; i++) garden.light("bloom_mote", i % 4, way.apply(time - i / 22.0 * 0.9), 4.4 * (1 - i / 22.0)).tint(0xFFE890).alpha((1 - i / 22.0) * shown);
        garden.flash(hand, after, 60, GOLD, 0.5);
        garden.sparks(hand, after, 18, 26, 0xFFE890, 8);
    }
}
