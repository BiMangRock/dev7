package levelzombies.client.fx;

import levelzombies.client.mob.WrapLeaves;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.client.fx.Garden.EMBER;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wilts.HUSK;
import static levelzombies.client.fx.Wilts.LEAFY;
import static levelzombies.client.fx.Wilts.RED;
import static levelzombies.client.fx.Wilts.SUN;

/** 감싸는 잎의 땅과 빛. 하늘에 남은 틈이 남은 시간이고, 꽃잎을 뜯을 때마다 잎에 난 구멍으로 빛줄기가 든다. 잎은 {@link WrapLeaves}가 그린다. */
final class LeafScenes {
    private static final double SECONDS = 32;
    private static final double DAZED = Chloris.Action.DAZED.ticks / 20.0;
    private static final double SWALLOW = ChlorisCue.LEAF_SWALLOW / 20.0;
    private static final Wilts.Scatter CRUMBS = new Wilts.Scatter(HUSK, 0.8, 1.8, 1);
    private static final Wilts.Scatter FLAKES = new Wilts.Scatter(HUSK, 1, 3, 0.2);
    private static final Wilts.Scatter TORN = new Wilts.Scatter(LEAFY, 0.8, 2.6, 1);
    private static final Wilts.Scatter[] SHREDS = {new Wilts.Scatter(LEAFY, 1.25, 3.6, 0.5), new Wilts.Scatter(HUSK, 1.25, 3.6, 0.5)};
    /** 생기를 빼앗긴 사람을 찾는 거리 (블록) */
    private static final double DRAINED = 24;

    private final ChlorisScenes scene;
    private final ChlorisAsh ash;
    private final Vec3 middle;
    /** 잎이 찢기거나 뱉어 낸 뒤의 초를 세기 시작한 때 */
    private double over = -1;
    private boolean torn;
    private final List<Vec3> drained = new ArrayList<>();

    LeafScenes(ChlorisScenes scene, ChlorisAsh ash) {
        this.scene = scene;
        this.ash = ash;
        middle = ash.position();
    }

    void fill() {
        scene.garden(SECONDS, this::draw);
    }

    /** 잎의 가운데에서 잰 세상의 방향을 장면의 자리로 바꾼다. */
    private Vec3 at(Vec3 away) {
        return scene.view.local(middle.add(away.scale(1 / 16.0)));
    }

    private void draw(Garden garden, double time) {
        float partial = Minecraft.getInstance().getFrameTime();
        boolean finished = ash.state() == ChlorisAsh.TORN || ash.state() == ChlorisAsh.SPAT;
        if (over < 0 && (finished || !ash.isAlive())) {
            over = time;
            torn = ash.state() == ChlorisAsh.TORN;
            if (ash.state() == ChlorisAsh.SPAT) for (Player player : ash.level().players()) if (!player.isSpectator() && player.distanceToSqr(middle) < DRAINED * DRAINED) drained.add(player.position());
        }
        double age = over < 0 ? -1 : time - over, close = WrapLeaves.closed(ash, partial);
        rise(garden, time);
        if (!finished && over >= 0) return;
        dark(garden, close, age);
        if (ash.source() instanceof Chloris chloris) holes(garden, chloris, partial, time, age);
        if (age < 0) closing(garden, partial, time, close);
        else if (torn) tear(garden, time, age);
        else spit(garden, age);
    }

    /** 잎이 솟는 자리마다 흙이 튄다. */
    private void rise(Garden garden, double time) {
        for (int i = 0; i < WrapLeaves.LEAVES && time < 3; i++) {
            Vec3 place = at(around(WrapLeaves.angle(i), WrapLeaves.AWAY, 0));
            double age = time - 0.2 - i * 0.07;
            garden.quake(place, age, 60, Wilts.WARM, 0.8);
            Wilts.smoke(garden, place, age / 1.5, 34, 26, 7, 0xB89880, 0.6, i);
            CRUMBS.draw(garden, place.add(0, 6, 0), age, 10, 40, i * 7);
        }
    }

    /** 잎 안에서는 닫힐수록 어두워지고, 구멍이 날 때마다 조금 밝아진다. */
    private void dark(Garden garden, double close, double age) {
        double inside = 1 - ramp(WrapLeaves.AWAY - 10, WrapLeaves.AWAY + 30, Garden.flat(garden.eye()).length());
        int lit = ash.source() instanceof Chloris chloris ? WrapLeaves.torn(chloris).size() : 0;
        double dark = age >= 0 ? 0.3 * (1 - ramp(0, 0.5, age)) : ash.state() == ChlorisAsh.SHUT ? 0.7 : 0.46 * ramp(0.05, 0.9, close) - 0.04 * lit;
        if (dark * inside > 0.01) SkyView.hold((float) (dark * inside), 0x080304);
    }

    /** 뜯긴 꽃잎마다 잎에 구멍이 나고 빛줄기가 든다. */
    private void holes(Garden garden, Chloris chloris, float partial, double time, double age) {
        if (age > 0.9 || age >= 0 && !torn) return;
        List<Integer> gone = WrapLeaves.torn(chloris);
        double mends = ash.state() == ChlorisAsh.SHUT ? 0 : torn ? 1 : 1 - ramp(ash.number() - 24, ash.number() - 4, ash.tickCount + partial - ChlorisCue.LEAF_RISE);
        for (int i = 0; i < gone.size(); i++) {
            double since = scene.sinceTorn(chloris, gone.get(i));
            int leaf = WrapLeaves.holeLeaf(i);
            Vec3 hole = at(WrapLeaves.hole(ash, leaf, partial)), place = at(WrapLeaves.petalWay(chloris, gone.get(i)).scale(21).add(0, 28, 0));
            double left = mends * ramp(0.05, 0.3, since) * (1 - ramp(0, 0.5, age));
            Wilts.shaft(garden, hole, at(around(WrapLeaves.angle(leaf) + Math.PI + (i % 2 == 0 ? -0.7 : 0.7), 30, 0.5)), 9, 19, SUN, left * (0.85 + 0.1 * Math.sin(time * 3 + i)), time, i);
            garden.flash(hole, since - 0.05, 150, SUN, 0.5);
            FLAKES.draw(garden, hole, since - 0.05, 14, 34, i * 13 + 3);
            garden.sparks(place, since, 26, 46, SUN, i + 9);
            garden.flash(place, since, 110, 0xFFD890);
            TORN.draw(garden, place, since, 22, 60, i * 11);
        }
    }

    private void closing(Garden garden, float partial, double time, double close) {
        double shown = ramp(1.2, 2.2, time), left = 1 - close, squeeze = WrapLeaves.squeeze(ash, partial);
        boolean shut = ash.state() == ChlorisAsh.SHUT;
        // 하늘에 남은 틈: 남은 시간만큼의 빛
        if (!shut) Wilts.shaft(garden, at(new Vec3(0, 190, 0)), at(NONE), 8 + 60 * left, 14 + 70 * left, 0xFFB890, 0.5 * shown * left, time, 40);
        garden.light(GLOW, 0, at(new Vec3(0, 26, 0)), 76).tint(RED).alpha(0.36 * ramp(0.6, 1.5, time));
        // 잎의 붉은 맥이 닫힐수록 빠르게 두근거린다.
        double beat = Math.pow(Math.max(0, Math.sin(time * (3 + 3 * close))), 6) * close, red = shut ? 0.45 + 0.4 * squeeze : 0.14 * close + 0.3 * beat;
        for (int i = 0; i < WrapLeaves.LEAVES; i++) garden.light(GLOW, 0, at(around(WrapLeaves.angle(i), shut ? 60 : 74 - 20 * close, 60)), 110).tint(0xD83018).alpha(red);
        for (int i = 0; i < 40; i++) {
            double part = wrap(time * 0.2 + dice(i, 1), 1);
            Wilts.petal(garden, i, at(around(i * 2.4 + part, (84 - 40 * close) * Math.sqrt(dice(i, 2)), 130 * (1 - part))), time * 2 + i, i, time + i, 0.5 * ramp(1.4, 2.4, time) * Math.sin(part * Math.PI), HUSK[i % 4]);
        }
        if (!shut) return;
        // 삼킨 봉오리 속으로 불티가 빨려 든다.
        garden.light(GLOW, 0, at(new Vec3(0, 80, 0)), 330 * (1 + 0.15 * squeeze)).tint(RED).alpha(0.25 + 0.4 * squeeze);
        double age = ash.stateAge(partial) / 20;
        for (int i = 0; i < 40; i++) {
            double part = wrap(time * 1.1 + dice(i, 5), 1);
            garden.light("bloom_mote", i % 4, at(around(i * 2.4, 190 * (1 - part) + 60, 10 + 150 * dice(i, 6))), 4).tint(i % 2 == 0 ? 0xFF5030 : EMBER).alpha(Math.sin(part * Math.PI) * ramp(0, 0.2, age) * (1 - ramp(SWALLOW - 0.1, SWALLOW + 0.1, age)));
        }
    }

    /** 다 뜯었을 때: 잎이 갈가리 찢기고 햇빛이 쏟아진다. */
    private void tear(Garden garden, double time, double age) {
        garden.flash(at(new Vec3(0, 110, 0)), age, 420, 0xFFC888, 0.5);
        garden.flash(at(new Vec3(0, 30, 0)), age, 130, 0xFFD890, 0.4);
        for (int i = 0; i < WrapLeaves.LEAVES; i++) {
            double angle = WrapLeaves.angle(i) + 0.39;
            Wilts.shaft(garden, at(around(angle, 150, 190)), at(around(angle, 26, 0)), 8, 24, SUN, 0.4 * bump(-0.05, 0.1, 0.5, 1.5, age), time, i);
            SHREDS[i % 2].draw(garden, at(around(WrapLeaves.angle(i), 78, 90)), age - 0.1, 26, 90, i * 17);
        }
        if (ash.source() instanceof Chloris chloris && chloris.isAlive() && chloris.action() == Chloris.Action.DAZED)
            garden.rest(scene.view.local(chloris.getPosition(Minecraft.getInstance().getFrameTime())), age, DAZED);
    }

    /** 못 뜯었을 때: 삼킨 사람을 뱉어 내고, 빼앗은 생기가 클로리스에게 모인다. */
    private void spit(Garden garden, double age) {
        Vec3 center = at(NONE);
        garden.quake(center, age, 260, EMBER, 0.9);
        garden.flash(center.add(0, 60, 0), age, 460, 0xFFA860, 0.6);
        Wilts.smoke(garden, center, age / 1.6, 130, 44, 26, 0x8C6C60, 0.7, 0);
        for (int i = 0; i < WrapLeaves.LEAVES; i++) SHREDS[i % 2].draw(garden, at(around(WrapLeaves.angle(i), 60, 70)), age, 24, 100, i * 19);
        double drawn = ramp(0.7, 1.1, age) * (1 - ramp(2.4, 2.9, age));
        if (drawn <= 0) return;
        Vec3 heart = center.add(0, 34, 0);
        for (Vec3 victim : drained) {
            Vec3 from = scene.view.local(victim).add(0, 24, 0);
            for (int i = 0; i < 3; i++) {
                List<Vec3> points = new ArrayList<>();
                for (int j = 0; j <= 20; j++) points.add(stream(from, heart, j / 20.0, i));
                garden.ribbon("w_slash", points, part -> 5 * Math.sin(part * Math.PI) + 1.5, i == 0 ? 0xFFE090 : EMBER, 0.6 * drawn, true);
            }
            for (int i = 0; i < 40; i++) {
                double part = wrap(age * 0.8 + dice(i, 12), 1);
                garden.light("bloom_mote", i % 4, stream(from, heart, part, i % 3), 5).tint(i % 3 == 0 ? 0xFFF0B0 : 0xFFB050).alpha(drawn * Math.sin(part * Math.PI));
            }
        }
        garden.light(GLOW, 0, heart, 130).tint(0xFFB050).alpha(0.6 * drawn);
    }

    private static Vec3 stream(Vec3 from, Vec3 to, double part, int strand) {
        double wide = 13 * Math.sin(part * Math.PI), angle = part * 9 + strand * CIRCLE / 3;
        return mix(from, to, part).add(Math.sin(angle) * wide, 36 * Math.sin(part * Math.PI), Math.cos(angle) * wide);
    }
}
