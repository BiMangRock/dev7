package levelzombies.client.fx;

import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Flora;
import levelzombies.client.mob.Models;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.HardChloris;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.GOLD;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.PINK;
import static levelzombies.client.fx.Garden.WARN;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.line;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 꽃의 여신은 작약, 시든 클로리스는 가시 장미로 된 드레스를 두른다. 길이는 1/16블록, 앞은 -Z다. */
final class GownScenes {
    private static final double SECONDS = 9.6;
    /** 둘레에 피는 꽃의 거리와, 클로리스가 이만큼 움직이면 지고 다시 피는 거리 */
    private static final double BED = 49;
    private static final double LEFT_BEHIND = 26;
    private static final double RIDE = ChlorisCue.RIDE / 20.0;
    private static final double HEM = 31;
    /** 돌아가는 화살이 1초에 가는 거리 */
    private static final double BACK = 350;

    private final ChlorisScenes scene;
    private final boolean thorny;
    private final int color;
    private final int second;
    private final int lamp;
    private final String leaf;
    private final String mark;
    private final String[] waves;

    GownScenes(ChlorisScenes scene) {
        this.scene = scene;
        thorny = scene.withered;
        color = thorny ? PINK : 0xFF70A8;
        second = thorny ? 0xFFA0C8 : GOLD;
        lamp = thorny ? 0xFF4C98 : 0xFFE080;
        leaf = thorny ? "w_petal" : "w_rose";
        mark = thorny ? "arrow_thorn_hot" : "arrow_petal";
        waves = thorny ? new String[]{"black"} : new String[]{"peony", "peony", "gold"};
    }

    void fill(ChlorisCue cue) {
        if (scene.source != null) scene.view.follow(scene.source.getId());
        switch (cue) {
            case GOWN -> worn();
            case TWIRL -> twirl();
            default -> caught();
        }
    }

    // ---- 두르고 있는 동안 ----

    /** 둘레의 한 자리에 핀 꽃. 클로리스가 떠나면 지고, 새 자리에 다시 핀다. */
    private static final class Bed {
        private Vec3 at;
        private double born;
        private double leaving = -1;
    }

    /** 꽃잎이 감기며 드레스가 뒤집혀 피고, 둘레의 꽃과 치맛단의 봉오리가 1초에 한 송이씩 져서 남은 시간을 알린다. */
    private void worn() {
        Bed[] beds = new Bed[ChlorisCue.GOWN_BUDS];
        double[] over = {-1};
        scene.garden(SECONDS, (garden, time) -> {
            if (!(scene.chloris instanceof HardChloris chloris)) return;
            if (over[0] < 0 && time > 0.3 && !(chloris.isAlive() && chloris.isGowned())) over[0] = time;
            double off = over[0] < 0 ? -1 : time - over[0], on = ramp(0.3, 1, time) * (1 - ramp(0, 0.4, off));
            if (time < 1.5) {
                for (int i = 0; i < 90; i++) {
                    double part = line(0, 0.75, time - i * 0.005);
                    if (part <= 0 || part >= 1) continue;
                    double angle = i * 2.4 + part * 6.5;
                    garden.plain(leaf, (time * 11 + i) % 6, around(angle, 78 * Math.pow(1 - part, 1.3) + 8, 1.5 + 34 * part * part * (0.4 + 0.6 * dice(i, 3))), 8).turn(angle + time * 3).alpha(Math.min(1, Math.min(part * 6, (1 - part) * 6)));
                }
            }
            garden.shade(NONE, 80, 0.5 * on);
            garden.groundLight(GLOW, 0, NONE, 130).tint(color).alpha(0.3 * on);
            garden.gust(new Vec3(0, 14, 0), time - 0.55, 130, waves);
            garden.flash(new Vec3(0, 22, 0), time - 0.52, 110, color);
            garden.petals(leaf, new Vec3(0, 16, 0), time - 0.55, 40, 52, 3);
            float twirled = (chloris.tickCount - chloris.twirlStart() + Minecraft.getInstance().getFrameTime()) / 20;
            for (int i = 0; i < beds.length; i++) bed(garden, beds, i, time, off, twirled);
            if (off < 0 && time > 1.1) lamps(garden, chloris, time, twirled);
            for (int i = 0; i < 26 && on > 0.02; i++) {
                double part = wrap(time * (0.22 + 0.1 * dice(i, 4)) + dice(i, 5), 1), angle = i * 2.4 + part * 2.2;
                garden.plain(leaf, (time * 8 + i) % 6, around(angle, 24 + 20 * part, 20 * (1 - part) + 1), 5.6).turn(part * 8 + i).alpha(on * Math.min(1, Math.min(part * 6, (1 - part) * 4)));
            }
            garden.petals(leaf, new Vec3(0, 18, 0), off, 80, 60, 9);
            garden.gust(new Vec3(0, 12, 0), off, 130, waves);
        });
    }

    private void bed(Garden garden, Bed[] beds, int index, double time, double off, double twirled) {
        double angle = index * CIRCLE / beds.length + 0.39;
        Vec3 wanted = scene.chloris.getPosition(Minecraft.getInstance().getFrameTime()).add(world(around(angle, BED, 0)));
        Bed bed = beds[index];
        if (bed == null || bed.leaving >= 0 && time - bed.leaving > 0.3) {
            boolean first = bed == null;
            bed = beds[index] = new Bed();
            bed.at = wanted;
            bed.born = first ? 0.35 + index * 0.07 : time;
        }
        if (bed.leaving < 0 && bed.at.distanceTo(wanted) * 16 > LEFT_BEHIND) bed.leaving = time;
        double grown = ramp(bed.born, bed.born + 0.65, time) * (1 - ramp(0.1 + index * 0.03, 0.6, off));
        if (bed.leaving >= 0) grown *= 1 - ramp(0, 0.3, time - bed.leaving);
        if (grown < 0.03) return;
        // 튕길 때는 바람에 바깥으로 눕는다.
        double wind = bump(0.05, 0.3, 0.8, 1.4, twirled), open = 1 - ramp(0, 0.4, time - 1 - index), size = grown * (1 + 0.12 * Math.sin(grown * Math.PI));
        Vec3 at = garden.land(Garden.flat(scene.view.local(bed.at)));
        if (thorny) {
            List<Vec3> stem = new ArrayList<>();
            for (int i = 0; i <= 7; i++) {
                double part = i / 7.0;
                stem.add(at.add(around(angle + 0.22 * Math.sin(part * 4 + angle * 3), 12 * Math.sin(part * 2.6) - 7 * part + 20 * wind * part * part + 1.2 * part * Math.sin(time * 2 + angle), 25 * part * (1 - 0.35 * wind * part))));
            }
            garden.vine(stem, size, 3.6, 0);
            if (size > 0.75) garden.plant("rose_dark", "open", open, stem.get(7), 0.35 - 0.7 * wind, -angle, 0, 0.5 * ramp(0.75, 1, size) * (0.8 + 0.2 * open));
        } else garden.plant("peony", "open", open, at.add(around(angle, 5 * wind, 0)), -0.5 * wind - 0.04 * Math.sin(time * 2 + angle), -angle, 0, 0.56 * size * (0.8 + 0.2 * open));
    }

    /** 장면 안의 방향과 길이를 월드의 것으로 바꾼다. */
    private Vec3 world(Vec3 local) {
        double yaw = Math.toRadians(scene.show.yaw()), x = -Math.sin(yaw), z = Math.cos(yaw);
        return new Vec3((-z * local.x - x * local.z) / 16, local.y / 16, (x * local.x - z * local.z) / 16);
    }

    /** 남은 봉오리에는 불이 켜져 있고, 질 때 꽃잎을 떨군다. */
    private void lamps(Garden garden, HardChloris chloris, double time, double twirled) {
        BoneModel gown = Models.get(Flora.name(thorny ? "gown_thorn" : "gown_peony"));
        boolean spins = twirled >= 0 && twirled < ChlorisCue.TWIRL_TICKS / 20.0;
        gown.reset();
        if (spins) gown.play("twirl", (float) twirled, false, 1);
        else gown.play("idle", (float) time, true, 1);
        // 드레스는 몸이 보는 쪽으로 돌아가 있다.
        double turn = Math.toRadians(Mth.wrapDegrees(Mth.rotLerp(Minecraft.getInstance().getFrameTime(), chloris.yBodyRotO, chloris.yBodyRot) - scene.show.yaw())) - (spins ? -ChlorisCue.twirlTurn(twirled) : 0);
        int spent = ChlorisCue.gownSpent(time);
        for (int i = Math.max(0, spent - 1); i < ChlorisCue.GOWN_BUDS; i++) {
            Vec3 place = gown.place("t" + i).scale(0.5).add(0, spins ? ChlorisCue.twirlRise(twirled) / 2 : 0, 0);
            Vec3 at = new Vec3(place.x * Math.cos(turn) - place.z * Math.sin(turn), place.y, place.x * Math.sin(turn) + place.z * Math.cos(turn));
            if (i >= spent) garden.glow(at, 15 + 3 * Math.sin(time * 6 + i), lamp, 0.6);
            double out = time - 1 - i;
            if (out <= 0 || out >= 0.5) continue;
            garden.light("bloom_star", Math.min(3, out * 9), at, 17).tint(lamp).alpha(1 - out / 0.5);
            for (int j = 0; j < 5; j++) garden.plain(leaf, (time * 9 + j) % 6, at.add(18 * Math.sin(j * 1.3) * out, 3 - 20 * out * out + 8 * out, 18 * Math.cos(j * 1.3) * out), 5).alpha(1 - out / 0.5);
        }
    }

    // ---- 튕겨 내기 ----

    /** 치마가 활짝 펴져 돌며 바람 줄기와 꽃잎이 사방으로 뿌려진다. */
    private void twirl() {
        scene.garden(2, (garden, time) -> {
            double swift = ramp(0.1, 0.3, time) * (1 - ramp(0.9, 1.3, time)), high = 18 + 5 * Math.sin(Math.PI * ramp(0.12, 1.15, time));
            for (int s = 0; s < 8 && swift > 0.02; s++) {
                List<Vec3> points = new ArrayList<>();
                double from = -6.5 * ramp(0.12, 1.1, time) + s * CIRCLE / 8;
                for (int i = 0; i <= 10; i++) {
                    double angle = from + (10 - i) * 0.075;
                    points.add(around(angle, 33 + (10 - i) * 0.8, high + 1.5 * Math.sin(angle * 4)));
                }
                garden.ribbon("w_slash", points, part -> 0.6 + 4.6 * part, s % 2 == 0 ? second : color, 0.85 * swift, true);
            }
            double age = time - 0.22;
            if (age <= 0) return;
            garden.groundLight("w_burst", Math.min(6.9, age * 9), new Vec3(0, high, 0), 170 * (0.5 + 0.5 * ramp(0, 0.7, age))).tint(color).alpha(1 - ramp(0.35, 0.75, age));
            garden.gust(new Vec3(0, high - 4, 0), age, 200, waves, 1, 40);
            garden.petals(leaf, new Vec3(0, high, 0), age, 54, 74, 1);
        });
    }

    private static Vec3 riding(double part) {
        double now = Effect.clamp(part);
        return around(-CIRCLE * now, HEM - 3 * now, 19 + 3 * now + 5 * Math.sin(Math.PI * now));
    }

    /** 날아온 것이 치맛자락을 한 바퀴 타고 돌아가고, 돌아갈 길이 바닥에 먼저 보인다. 앞은 날아온 쪽이다. */
    private void caught() {
        Vec3 hit = new Vec3(0, 19, -27);
        double seed = dice(scene.show.origin().x, scene.show.origin().z) * 9;
        scene.garden(1.6, (garden, time) -> {
            garden.flash(hit, time, 66, second);
            garden.light("w_burst", Math.min(6, time * 14), hit, 46).tint(color).alpha(1 - ramp(0.2, 0.5, time));
            garden.sparks(hit, time, 16, 30, second, seed);
            double part = time / RIDE, reached = Math.min(1, part), left = 1 - ramp(0.45, 0.9, time);
            if (time < 1) {
                List<Vec3> points = new ArrayList<>();
                for (int i = 0; i <= 26; i++) points.add(riding(reached * i / 26));
                garden.ribbon("w_slash", points, along -> 1.5 + 6 * along, second, left, true);
                garden.ribbon("w_vine", points, along -> 9, color, left, true).repeat(5 * reached, 0);
                if (part < 1) {
                    garden.glow(riding(part), 40, second, 0.9);
                    garden.plain(leaf, 0, riding(part), 12).turn(time * 18);
                }
            }
            for (int i = 0; i < 4; i++) {
                double far = 66 + 21 * i, born = 0.02 + i * 0.05, pass = RIDE + (far - 20) / BACK;
                double size = ramp(born, born + 0.1, time) * (1 + 0.35 * bump(born + 0.05, born + 0.1, born + 0.1, born + 0.22, time)) * (1 - ramp(pass + 0.06, pass + 0.3, time));
                if (size < 0.02) continue;
                double run = Math.max(0, 1 - Math.abs(wrap(time * 3.2 - i * 0.16, 1) - 0.5) * 5), cut = time - pass;
                Vec3 at = garden.land(new Vec3(0, 0, -far));
                garden.place(Flora.name(thorny ? "arrow_thorn" : mark), Flora.name(mark), null, 0, false, 1, at.add(0, 1.5 * run, 0), 0, 0, 0, 0.76 * size, 0.76 * size * (1 + 0.5 * run), 0.6 * Math.min(1, size));
                garden.groundLight(GLOW, 0, Garden.flat(at), 44 + 16 * run).tint(WARN).alpha((0.35 + 0.4 * run) * Math.min(1, size));
                for (int j = 0; j < 4 && cut > 0 && cut < 0.4; j++) garden.plain(leaf, j, at.add(30 * Math.sin(j * 1.7 + i) * cut, 5 + 34 * cut - 70 * cut * cut, 30 * Math.cos(j * 1.7 + i) * cut), 6).turn(j + cut * 9).alpha(1 - cut / 0.4);
            }
            tail(garden, time - RIDE);
        });
    }

    /** 돌아가는 것이 끌고 가는 꼬리 셋 */
    private void tail(Garden garden, double age) {
        if (age < 0 || age > 0.6) return;
        double flown = age * BACK, left = 1 - ramp(0.4, 0.6, age);
        for (int s = 0; s < 3; s++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double far = flown - (12 - i) * 4, angle = far * 0.22 + s * CIRCLE / 3;
                if (far > 0) points.add(new Vec3(5 * Math.sin(angle), 22 + 5 * Math.cos(angle), -21 - far));
            }
            if (points.size() > 1) garden.ribbon("w_slash", points, part -> 3.4 * part, s == 0 ? second : color, 0.9 * left, true);
        }
        garden.glow(new Vec3(0, 22, -21 - flown), 34, color, 0.8 * left);
        garden.plain(leaf, 0, new Vec3(0, 22, -21 - flown), 13).turn(age * 20).alpha(left);
    }
}
