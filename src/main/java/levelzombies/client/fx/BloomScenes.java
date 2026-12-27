package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Flora;
import levelzombies.client.mob.Models;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.DeadBloom;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntToDoubleFunction;
import java.util.regex.Pattern;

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
import static levelzombies.client.fx.Wilts.WARM;

/**
 * 시든 만개. 하늘에 거꾸로 핀 거대한 시든 꽃이 시간을 알려 준다. 벌어진 꽃잎은 지나간 시간이고 켜진 등불은 남은 꽃의 수다.
 * 꽃 자체는 DeadBloomRenderer가 그리고, 여기서는 뿌리, 빛, 폭발을 그린다. 길이는 1/16블록, 앞은 -Z다.
 */
final class BloomScenes {
    private static final double BREATH = ChlorisCue.BREATH_AT / 20.0, ROOTS = ChlorisCue.ROOTS_AT / 20.0, OPEN = ROOTS + ChlorisCue.ROOT_TICKS / 20.0;
    private static final double SWELL = ChlorisCue.SWELL_TICKS / 20.0, DAZED = Chloris.Action.DAZED.ticks / 20.0;
    /** 하늘의 꽃이 떠 있는 자리 */
    private static final Vec3 SKY = new Vec3(0, 232, -30);
    private static final double SKY_SIZE = 0.58, SKY_TILT = Math.PI - 0.62;
    private static final int PETALS = 8, LAMPS = 10;
    /** 하늘의 꽃을 이루는 조각들의 뼈 */
    private static final Pattern TOPS = Pattern.compile("cup|coret|l\\d|[ocdnh]\\d_0");
    /** 시든 꽃은 부수기 전까지 남으므로 아주 길게 잡아 두고, 꽃이 사라지면 그리지 않는다. */
    private static final double FOREVER = 1200;
    private static final int[] ASHES = {0xC09080, 0x906860, 0xE0A888}, CLOUDS = {0x7C5450, 0x5C4048, 0xA06850};
    private static final Wilts.Scatter HUSKS = new Wilts.Scatter(HUSK, 0.9, 2.6, 0.2);
    private static final Wilts.Scatter SHED = new Wilts.Scatter(LEAFY, 1.1, 2.6, 0.1);
    private static final Wilts.Scatter FALLEN = new Wilts.Scatter(LEAFY, 1.7, 4.4, 0.15);
    private static final Wilts.Scatter CUT = new Wilts.Scatter(LEAFY, 0.9, 2.6, 1);
    private static final Wilts.Scatter BURST = new Wilts.Scatter(LEAFY, 1.35, 4.4, 1);
    /** 터질 범위를 두르는 꽃잎: 바깥 끝, 장수, 크기 */
    private static final double[][] ZONES = {{30, 7, 0.86}, {47, 12, 1}, {ChlorisCue.BLAST_RANGE * 16, 19, 1.12}};

    private final ChlorisScenes scene;
    /** 다 부수지 못해 폭발한 때와, 다 부숴 끊어진 때 */
    private double snapped = -1;
    private double ended = -1;
    private double open;
    /** 하늘의 꽃에 남은 등불과 꺼진 때 */
    private final double[] lampOut = new double[LAMPS];
    private int lamps = -1;

    BloomScenes(ChlorisScenes scene) {
        this.scene = scene;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case ASH_BREATH -> scene.garden(30, this::sky);
            case DEAD_BLOOM -> scene.garden(FOREVER, this::resting);
            case OPENING -> scene.garden(30, this::opening);
            case BLAST -> scene.garden(4.6, (garden, time) -> blast(garden, time, seed()));
            case BROKEN -> scene.garden(2.6, (garden, time) -> broken(garden, time, seed()));
            default -> cleared();
        }
    }

    private static float partial() {
        return Minecraft.getInstance().getFrameTime();
    }

    /** 자리마다 다른 값 */
    private double seed() {
        return dice(scene.show.origin().x, scene.show.origin().z) * 40;
    }

    /** 만개를 시작한 뒤로 갈수록 빨라지는 두근거림의 횟수 */
    private static double beats(double time) {
        double age = Math.max(0, time - OPEN);
        return (0.85 * age + 0.055 * age * age) * 1.15;
    }

    // ---- 하늘 ----

    private void sky(Garden garden, double time) {
        if (!(scene.source instanceof Chloris chloris)) return;
        Vec3 here = scene.view.local(chloris.getPosition(partial()));
        List<DeadBloom> blooms = chloris.level.getEntitiesOfClass(DeadBloom.class, chloris.getBoundingBox().inflate(48), bloom -> bloom.isAlive() && bloom.rootedTo() == chloris);
        for (DeadBloom bloom : blooms) open = Math.max(open, bloom.openTicks() / 20.0);
        double boom = OPEN + (open > 0 ? open : 8);
        boolean on = chloris.isAlive() && chloris.action() == Chloris.Action.FULL_BLOOM;
        if (ended < 0 && time > 0.5 && !on) {
            ended = time;
            if (chloris.isAlive() && chloris.action() == Chloris.Action.DAZED) snapped = time;
        }
        // 도중에 그만두면 하늘의 꽃도 걷힌다.
        double kept = ended >= 0 && snapped < 0 && ended < boom ? 1 - ramp(0, 0.6, time - ended) : 1;
        breath(garden, here, time);
        whites(garden, chloris, time);
        if (kept <= 0) return;
        double cut = snapped < 0 ? -1 : time - snapped, last = snapped < 0 ? boom + 3.1 : snapped + 0.5, beating = time > OPEN && time < boom && cut < 0 ? 1 : 0;
        double beat = beating * Wilts.thump(beats(time) - 0.1), dark = ramp(ROOTS, OPEN + 1, time) * (1 - ramp(last, last + 2, time)) * kept;
        if (dark > 0.02) SkyView.hold((float) (0.3 * dark), 0x2C0C10);
        count(blooms.size(), time);
        double up = ramp(2.4, 4.1, time) * (cut < 0 ? 1 - ramp(boom + 2, boom + 2.4, time) : 1) * kept, shed = cut < 0 ? ramp(boom + 0.55, boom + 2.3, time) : 0;
        double wilt = cut < 0 ? 0 : ramp(0.15, 1.1, cut), fall = cut < 0 ? 0 : ramp(0.9, 2.5, cut);
        clouds(garden, here, time, ramp(1.8, 3.4, time) * (1 - ramp(last - 1.2, last + 1, time)) * kept, shed);
        double grown = ramp(2.2, 3.5, time), gone = cut < 0 ? ramp(boom + 0.9, boom + 2, time) : ramp(0.1, 1.1, cut);
        pillar(garden, here, time, grown * kept, part -> cut >= 0 && cut < 0.35 ? 1 : beating * Wilts.thump(beats(time) - part * 0.35), gone);
        double each = (boom - OPEN) / PETALS;
        IntToDoubleFunction petal = i -> ramp(OPEN + i * each + 0.15, OPEN + i * each + 0.8, cut < 0 ? time : snapped);
        heaven(garden, here, time, up, petal, beat, wilt, fall, shed);
        for (int i = 0; i < PETALS && cut < 0; i++) {
            double age = time - OPEN - i * each - 0.2;
            Vec3 place = here.add(SKY).add(100 * Math.sin(i * CIRCLE / 8), -30, 100 * Math.cos(i * CIRCLE / 8));
            if (age > 0 && age < 0.7) garden.flare(GLOW, 0, here.add(SKY).add(0, -20, 0), 420 * ramp(-0.2, 0.5, age)).tint(EMBER).alpha(0.4 * (1 - age / 0.7));
            SHED.draw(garden, place, age, 10, 40, i * 5 + 300);
        }
        if (cut >= 0) snap(garden, here, time, cut, chloris);
        else storm(garden, here, time - boom - 0.8, ended < 0 || ended >= boom - 0.1);
    }

    /** 남은 꽃의 수에 맞춰 등불을 끈다. */
    private void count(int left, double time) {
        if (time < ROOTS + 0.3) return;
        int lit = Math.min(LAMPS, left);
        if (lamps < 0) {
            lamps = lit;
            Arrays.fill(lampOut, lit, LAMPS, 0);
            Arrays.fill(lampOut, 0, lit, FOREVER);
        }
        while (lamps > lit) lampOut[--lamps] = time;
    }

    private double lamp(int index, double time) {
        return lamps < 0 ? 0 : ramp(OPEN - 0.5, OPEN + 0.1, time) * (1 - ramp(0.1, 0.35, time - lampOut[index]));
    }

    /** 손바닥에서 불어 낸 재가 벽처럼 밀려온다. */
    private void breath(Garden garden, Vec3 here, double time) {
        double age = time - BREATH;
        for (int i = 0; i < 30 && age > -0.7 && age < 0; i++) {
            double part = wrap(time * 1.6 + i / 30.0, 1), angle = i * 2.4 + time * 3;
            garden.light("bloom_mote", i % 4, here.add(44 * (1 - part) * Math.sin(angle), 32 + 34 * (1 - part) * Math.cos(angle), -12 * part), 4).tint(EMBER).alpha(part);
        }
        if (age <= 0 || age > 2.8) return;
        double reach = 190 * (1 - Math.pow(1 - Math.min(1, age / 1.1), 2)), left = 1 - ramp(1.6, 2.7, age);
        for (int i = 0; i < 110; i++) {
            double angle = i * 2.4 + age * 0.4, far = i < 60 ? reach * (0.86 + 0.2 * dice(i, 3)) : reach * Math.sqrt(dice(i, 4)), high = 8 + (i < 60 ? 52 : 34) * dice(i, 5) * ramp(0, 0.5, age);
            garden.plain("bloom_smoke" + i % 3, 1 + 1.2 * age, here.add(Math.sin(angle) * far, high, Math.cos(angle) * far), 58 + 20 * dice(i, 6)).turn(i + age * 0.4).tint(ASHES[i % 3]).alpha(0.8 * left);
            if (i % 3 == 0) garden.light("bloom_mote", i % 4, here.add(Math.sin(angle + 0.1) * far, high * 1.3, Math.cos(angle + 0.1) * far), 5).tint(i % 2 == 0 ? 0xFF5A28 : EMBER).alpha(left * (0.6 + 0.4 * Math.sin(time * 9 + i)));
        }
        HUSKS.draw(garden, here.add(0, 26, -10), age, 40, 170, 5);
    }

    /** 어둠 속에서 하얀 꽃만 빛난다. */
    private void whites(Garden garden, Chloris chloris, double time) {
        for (ChlorisAsh ash : chloris.level.getEntitiesOfClass(ChlorisAsh.class, chloris.getBoundingBox().inflate(32), ash -> ash.isAlive() && ash.form() == ChlorisAsh.Form.WHITE)) {
            Vec3 at = scene.view.local(ash.position());
            double grown = ramp(0.1, 0.7, (ash.tickCount + partial()) / 20.0);
            garden.light(GLOW, 0, at.add(0, 18, 0), 40 + 5 * Math.sin(time * 4 + ash.getId())).tint(0xE0E8FF).alpha(0.55 * grown);
            garden.groundLight(GLOW, 0, at, 130).tint(0xC0D4FF).alpha(0.5 * grown);
            for (int i = 0; i < 8; i++) {
                double part = wrap(time * 0.4 + i / 8.0, 1);
                garden.light("bloom_mote", i % 4, at.add(around(i * 2.4 + time, 12, 10 + 36 * part)), 3.4).alpha(grown * Math.sin(part * Math.PI));
            }
        }
    }

    private static void clouds(Garden garden, Vec3 here, double time, double alpha, double open) {
        for (int i = 0; i < 46 && alpha > 0.02; i++) {
            if (!Quality.keepsHaze(i)) continue;
            double angle = i * 2.4 + time * (0.12 + 0.1 * dice(i, 3)), far = (40 + 260 * Math.sqrt(dice(i, 4))) * (1 + 0.4 * open);
            Vec3 at = here.add(SKY).add(Math.sin(angle) * far, 0, Math.cos(angle) * far);
            garden.plain("bloom_smoke" + i % 3, 1.5 + 2 * dice(i, 5), at.add(0, 62 + 34 * dice(i, 6), 0), 150).turn(angle).tint(CLOUDS[i % 3]).alpha(0.62 * alpha);
            if (i % 3 == 0) garden.light("bloom_mote", i % 4, at.add(0, 20 + 50 * dice(i, 7), 0), 6).tint(EMBER).alpha(alpha * (0.5 + 0.5 * Math.sin(time * 4 + i)));
        }
    }

    /** 클로리스에게서 하늘의 꽃까지 꼬여 오르는 가시 줄기 셋. 갈수록 가늘고 군데군데 작은 시든 꽃이 핀다. */
    private static void pillar(Garden garden, Vec3 here, double time, double upto, DoubleUnaryOperator beat, double gone) {
        if (upto <= 0 || gone >= 1) return;
        for (int strand = 0; strand < 4; strand++) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= 22 * upto; i++) points.add(here.add(spiral(strand, i / 22.0, time)));
            if (points.size() > 2) garden.ribbon("w_slash", points, part -> 5, strand % 2 == 0 ? 0xFFD080 : EMBER, 0.55 * (1 - gone), true);
            for (int i = 0; i < 14; i++) {
                double part = wrap(time * 0.5 + i / 14.0 + strand * 0.07, 1);
                if (part < upto) garden.light("bloom_mote", i % 4, here.add(spiral(strand, part, time)), 5).tint(0xFFD080).alpha((1 - gone) * Math.sin(part * Math.PI));
            }
        }
        for (int strand = 0; strand < 3; strand++) {
            double from = strand * CIRCLE / 3;
            DoubleFunction<Vec3> climb = part -> {
                double angle = from + part * 5.2 + time * 0.12, far = (6 + 15 * Math.sin(part * Math.PI) + 26 * gone * part) * (1 - 0.55 * part * (1 - gone));
                return here.add(Math.sin(angle) * far, 38 + part * (SKY.y - 76) - 40 * gone * part, Math.cos(angle) * far + (SKY.z + 14) * part);
            };
            Wilts.root(garden, climb, 16, part -> 0.72 * (1 - 0.84 * part) * (1 - gone), Math.min(upto, 1 - gone * 0.85), beat);
            for (int i = 0; i < 2; i++) {
                double part = 0.32 + 0.3 * i, grown = ramp(part, part + 0.12, upto) * (1 - ramp(0, 0.6, gone));
                garden.prop("wilt_rose", beat.applyAsDouble(part) > 0.3 ? "wilt_rose_hot" : "wilt_rose_warm", "open", 0.85, false, climb.apply(part), 1.1, Math.PI - (from + part * 5.2 + time * 0.12), 0, 0.3 * (1 - 0.3 * part) * grown);
            }
        }
    }

    private static Vec3 spiral(int strand, double part, double time) {
        double angle = strand * CIRCLE / 4 + part * 6 - time * 1.4, far = 5 + 15 * Math.sin(part * Math.PI) * (1 - 0.3 * part);
        return new Vec3(Math.sin(angle) * far, 40 + part * (SKY.y - 60), Math.cos(angle) * far + SKY.z * part);
    }

    /** 값을 몇 단계로 끊는다. 같은 자세는 굳혀 둔 모양을 돌려쓴다. */
    private static double step(double value, int steps) {
        return Math.round(value * steps) / (double) steps;
    }

    /**
     * 하늘의 시든 꽃. petal은 바깥 꽃잎이 벌어진 정도, wilt는 시든 정도, fall은 떨어진 정도, shed는 폭발한 뒤 꽃잎이 흩어진 정도다.
     * 상자가 1500개라서 자세를 매 순간 새로 만들지 않고, 흔들림은 통째로 준다.
     */
    private void heaven(Garden garden, Vec3 here, double time, double shown, IntToDoubleFunction petal, double beat, double wilt, double fall, double shed) {
        if (shown < 0.01 || fall >= 1) return;
        double[] opened = new double[PETALS];
        double sum = 0;
        for (int i = 0; i < PETALS; i++) sum += opened[i] = step(petal.applyAsDouble(i), 6);
        double all = step(sum / PETALS, 8), dry = step(wilt, 8), lost = step(shed, 14);
        Vec3 at = here.add(SKY).add(0, 130 * (1 - shown) - 260 * fall * fall, 0);
        double tilt = SKY_TILT + 0.05 * Math.sin(time * 0.8) + 0.5 * fall, size = SKY_SIZE * (1 + 0.03 * beat) * (1 - 0.35 * fall) * (1 - ramp(0.65, 1, fall)), lean = 0.02 * Math.sin(time * 1.1);
        part(garden, at, tilt, lean, size, "[^lo].*", "core" + all + "/" + dry + "/" + lost, bones -> core(bones, all, dry, lost));
        for (int i = 0; i < PETALS; i++) {
            int index = i;
            part(garden, at, tilt, lean, size, "o" + i + "_0", opened[i] + "/" + dry + "/" + lost, bones -> outer(bones, index, opened[index], dry, lost));
        }
        double sway = step(all, 3);
        for (int i = 0; i < LAMPS; i++) {
            int index = i;
            double lit = step(lamp(i, time), 3);
            part(garden, at, tilt, lean, size, "l" + i, lit + "/" + sway, bones -> {
                bones.bone("l" + index).rotation[0] = (float) (-10 * sway);
                Arrays.fill(bones.bone("g" + index).scale, (float) Math.max(0.001, lit));
            });
        }
        BoneModel model = Models.get(Flora.name("sky_bloom"));
        for (int i = 0; i < LAMPS; i++) {
            double on = lamp(i, time);
            if (on < 0.1) continue;
            BoneModel.Bone lantern = model.bone("b" + i);
            Vec3 place = new Vec3(lantern.pivot(0), lantern.pivot(1) + 20, lantern.pivot(2)).scale(size);
            double cos = Math.cos(tilt), sin = Math.sin(tilt);
            garden.light(GLOW, 0, at.add(place.x, place.y * cos - place.z * sin, place.y * sin + place.z * cos), 46 + 24 * beat).tint(0xFFA040).alpha(0.5 * on);
        }
        garden.light(GLOW, 0, at.add(0, -30, 0), 300 + 60 * beat).tint(RED).alpha((0.14 + 0.2 * all + 0.16 * beat) * shown * (1 - wilt) * (1 - shed));
    }

    /** 하늘 꽃의 한 조각. 하나만 움직여도 전체를 다시 굳히지 않게 꽃잎과 등불을 따로 놓는다. keeps는 남길 조각의 이름이다. */
    private static void part(Garden garden, Vec3 at, double tilt, double lean, double size, String keeps, String state, Consumer<BoneModel> pose) {
        garden.prop("sky_bloom", null, 0, false, at, tilt, 0, lean, size, new Flora.Change(keeps + ":" + state, bones -> {
            pose.accept(bones);
            bones.hide(name -> TOPS.matcher(name).matches() && !name.matches(keeps));
        }));
    }

    private static void outer(BoneModel bones, int index, double open, double wilt, double shed) {
        double fly = shed > 0 ? Effect.clamp(shed * 1.7 - index * 0.06) : 0;
        bend(bones, "o" + index, 5, Garden.mixed(74, -12, open) + 44 * wilt, j -> Garden.mixed(7, 9 - 4.6 * j, open) + 20 * wilt, ramp(0.2, 0.8, fly));
        bones.bone("o" + index + "_0").position[1] += (float) (140 * fly);
    }

    private static void core(BoneModel bones, double all, double wilt, double shed) {
        for (int i = 0; i < PETALS; i++) {
            bend(bones, "c" + i, 4, Garden.mixed(48, -8, ramp(0.1, 1, all)) + 24 * wilt, j -> Garden.mixed(9, 5 - 5 * j, all) + 16 * wilt, ramp(0.3, 0.9, shed));
            bend(bones, "d" + i, 4, Garden.mixed(30, -10, ramp(0.2, 1, all)) + 14 * wilt, j -> Garden.mixed(9, 2 - 5 * j, all) + 12 * wilt, ramp(0.45, 0.95, shed));
        }
        for (int i = 0; i < 7; i++) bend(bones, "n" + i, 4, Garden.mixed(16, -12, all) + 10 * wilt, j -> Garden.mixed(7, 2 - 3 * j, all) + 10 * wilt, 0);
        for (int i = 0; i < 5; i++) bend(bones, "h" + i, 3, Garden.mixed(4, -14, all), j -> Garden.mixed(8, 3, all), 0);
    }

    /** 밑동부터 이어진 꽃잎 하나를 굽힌다. */
    private static void bend(BoneModel bones, String name, int joints, double first, IntToDoubleFunction rest, double gone) {
        BoneModel.Bone base = bones.bone(name + "_0");
        base.rotation[0] = (float) first;
        for (int j = 1; j < joints; j++) bones.bone(name + "_" + j).rotation[0] = (float) rest.applyAsDouble(j);
        if (gone > 0) Arrays.fill(base.scale, (float) Math.max(0.001, 1 - gone));
    }

    /** 꽃이 다 터진 뒤 하늘의 꽃잎이 쏟아져 화면을 덮는다. */
    private static void storm(Garden garden, Vec3 here, double age, boolean full) {
        if (age <= 0 || !full) return;
        garden.flash(here.add(SKY).add(0, -20, 0), age, 560, 0xFFB868, 0.9);
        for (int i = 0; i < 8; i++) FALLEN.draw(garden, here.add(SKY).add(90 * Math.sin(i * CIRCLE / 8), -20, 90 * Math.cos(i * CIRCLE / 8)), age, 20, 130, i * 23 + 500);
        double shown = ramp(0.1, 0.9, age) * (1 - ramp(3.2, 4.6, age));
        for (int i = 0; i < 600 && shown > 0; i++) {
            if (!Quality.keeps(i)) continue;
            double far = 30 + 300 * Math.sqrt(dice(i, 81)), angle = i * 2.4 + age * (1.5 + 90 / (far + 40)), fall = wrap(dice(i, 82) + age * (0.22 + 0.16 * dice(i, 83)), 1);
            Wilts.petal(garden, i, here.add(Math.sin(angle) * far, 240 * (1 - fall) + 2 + 8 * Math.sin(age * 3 + i), Math.cos(angle) * far), age * 3 + i, i + age * 2, age * 2.3 + i,
                    (0.6 + Math.pow(dice(i, 84), 2)) * shown * Math.min(1, fall * 8), LEAFY[i % 4]);
            if (i % 4 != 0) continue;
            double rise = wrap(dice(i, 86) + age * 0.5, 1);
            garden.light("bloom_mote", i % 4, here.add(Math.sin(angle + 1) * far * 0.9, 230 * rise, Math.cos(angle + 1) * far * 0.9), 2.6 + 2.4 * dice(i, 87)).tint(i % 8 == 0 ? 0xFFD080 : EMBER).alpha(shown * Math.sin(rise * Math.PI));
        }
    }

    /** 모두 부수면 뿌리가 끊기고, 되돌아온 힘이 클로리스를 때린다. */
    private static void snap(Garden garden, Vec3 here, double time, double cut, Chloris chloris) {
        double hit = cut - 0.75;
        garden.flash(here.add(0, 32, 0), hit, 260, 0xFFC070, 0.6);
        garden.sparks(here.add(0, 30, 0), hit, 40, 70, SUN, 4);
        CUT.draw(garden, here.add(0, 30, 0), hit, 40, 80, 61);
        garden.quake(here, hit, 110, EMBER, 0.7);
        for (int i = 0; i < 8; i++) FALLEN.draw(garden, here.add(SKY).add(96 * Math.sin(i * CIRCLE / 8), -40 - 60 * ramp(0.9, 2, cut), 96 * Math.cos(i * CIRCLE / 8)), cut - 0.6 - i * 0.12, 16, 60, i * 23 + 700);
        double shines = bump(1.2, 2.4, 5.4, 6.6, cut);
        for (int i = 0; i < 4; i++) Wilts.shaft(garden, here.add(-150 + i * 90, 300, -110 + 30 * i), here.add(-70 + i * 52, 0, -30 + 26 * (i % 2)), 12, 30, SUN, 0.28 * shines, time, i + 60);
        if (chloris.isAlive() && chloris.action() == Chloris.Action.DAZED) garden.rest(here, cut, DAZED);
    }

    // ---- 땅의 시든 꽃 ----

    /** 피어 있는 동안 몸을 해치는 자리가 은은하게 붉고 불티가 오른다. */
    private void resting(Garden garden, double time) {
        if (!(scene.source instanceof DeadBloom bloom) || !bloom.isAlive() && time > 0.3) return;
        double seed = bloom.getId() * 0.37, shown = ramp(0.4, DeadBloom.GROW_TICKS / 20.0, time) * (bloom.isWilting() ? 1 - ramp(0, 20, bloom.wiltedAge(partial())) : 1);
        double opened = bloom.opened(partial());
        for (int i = 0; i < 5 && time < 1; i++) garden.sparks(new Vec3(0, 2, 0), time, 3, 14, Garden.EMBER, seed + i);
        garden.light(GLOW, 0, new Vec3(0, 26, 0), 40 + 44 * opened).tint(ChlorisScenes.blend(0xC06038, 0xFF7020, opened)).alpha((0.2 + 0.3 * opened) * shown);
        garden.groundLight(GLOW, 0, NONE, 74).tint(RED).alpha((0.2 + 0.04 * Math.sin(time * 3 + seed) + 0.14 * opened) * shown);
        Wilts.embers(garden, NONE, time, seed, (0.3 + 0.7 * opened) * shown);
    }

    /** 클로리스에게서 꽃까지 땅 위로 불거진 뿌리의 자리 */
    private static DoubleFunction<Vec3> vein(Garden garden, Vec3 from, double seed) {
        double length = from.horizontalDistance();
        Vec3 side = new Vec3(-from.z, 0, from.x).normalize();
        return part -> {
            double along = Garden.mixed(0.09, 0.93, part);
            return garden.land(Garden.flat(from).scale(1 - along).add(side.scale(11 * Math.sin(part * length * 0.055 + seed) * Math.sin(part * Math.PI))))
                    .add(0, 1.6 + 4.5 * Math.abs(Math.sin(part * length * 0.06 + seed * 2)), 0);
        };
    }

    private Vec3 rootEnd = NONE;
    private double plucked = -1;

    /** 뿌리로 이어져 달아오르고, 터지기 전에 발밑에서 거대한 겹꽃이 피어나 폭발할 범위를 알려 준다. 부서지면 뿌리가 튕기며 말려 들어간다. */
    private void opening(Garden garden, double time) {
        if (!(scene.source instanceof DeadBloom bloom)) return;
        double seed = bloom.getId() * 0.37, whole = (ChlorisCue.ROOT_TICKS + bloom.openTicks()) / 20.0, beats = beats(time + ROOTS);
        if (bloom.isAlive() && bloom.rootedTo() != null) rootEnd = scene.view.local(bloom.rootedTo().getPosition(partial()));
        if (plucked < 0 && time > 0.2 && (!bloom.isAlive() || bloom.openTicks() == 0)) plucked = time;
        double length = rootEnd.horizontalDistance();
        if (length < 8 || length > 640) return;
        DoubleFunction<Vec3> way = vein(garden, rootEnd, seed);
        int count = (int) Math.max(5, Math.min(18, Math.round(length / 15)));
        if (plucked >= 0) {
            double age = time - plucked;
            if (age > 0.9 || plucked > whole - 0.05 && bloom.openTicks() > 0) return;
            Wilts.root(garden, part -> way.apply(part).add(0, 26 * Math.sin(part * 5 - age * 12) * part * Math.sin(age / 0.9 * Math.PI), 0), count,
                    part -> (0.72 - 0.2 * part) * (1 - 0.6 * age), 1 - ramp(0, 0.85, age), part -> age < 0.3 ? 1 : 0);
            return;
        }
        Wilts.root(garden, way, count, part -> 0.72 - 0.2 * part, ramp(0, ChlorisCue.ROOT_TICKS / 20.0 - 0.1, time), part -> time * 20 > ChlorisCue.ROOT_TICKS ? Wilts.thump(beats - 0.1 - part * 0.45) : 0);
        threat(garden, Effect.clamp((time - whole + SWELL) / SWELL), time, seed);
    }

    /** 터질 범위: 안쪽부터 층층이 벌어지는 겹꽃. 바깥 끝이 정확히 폭발의 끝이다. */
    private static void threat(Garden garden, double swell, double time, double seed) {
        if (swell <= 0) return;
        garden.groundLight(GLOW, 0, NONE, 150 * swell).tint(RED).alpha(0.42 + 0.16 * Math.sin(time * 18));
        int color = ChlorisScenes.blend(0xC09090, 0xFFFFFF, ramp(0.3, 1, swell));
        for (int row = 0; row < ZONES.length; row++) {
            int count = (int) ZONES[row][1];
            for (int i = 0; i < count; i++) {
                double grown = ramp(0.12 * row + 0.1 * dice(i, row), 0.12 * row + 0.42, swell);
                if (grown < 0.02) continue;
                double angle = (i + row * 0.5) * CIRCLE / count + seed, size = 0.52 * ZONES[row][2] * (0.93 + 0.07 * (i % 2));
                garden.piece("zone_petal", "zone_petal", garden.land(around(angle, ZONES[row][0] - 43 * size, 0)).add(0, 0.6 + (2 - row) * 0.7 + 0.3 * (i % 2), 0),
                        (1 - grown) * 1.1 + 0.16 - 0.07 * row + 0.05 * swell * Math.sin(time * 24 + i * 2), -angle, 0, size * (0.4 + 0.6 * grown), size * grown, size * grown, color);
            }
        }
    }

    /** 터지는 힘에 땅이 들썩이고 꽃잎이 쏟아진다. */
    private static void blast(Garden garden, double age, double seed) {
        Vec3 heart = new Vec3(0, 26, 0);
        double reach = ChlorisCue.BLAST_RANGE * 16;
        garden.flash(heart, age, 230, 0xFFC070, 0.5);
        garden.quake(NONE, age, reach * 2 + 8, RED, 0.75);
        garden.sparks(heart, age, 30, 78, SUN, seed);
        Wilts.smoke(garden, NONE, age / 1.5, 60, 34, 14, 0x9C6450, 0.75, seed);
        if (age < 0.8) {
            double part = 1 - Math.pow(1 - age / 0.8, 3);
            for (int i = 0; i < 26; i++) {
                double angle = i * CIRCLE / 26 + age;
                Wilts.petal(garden, i, around(angle, reach * part, 4 + 12 * Math.sin(age / 0.8 * Math.PI)), -1 - age * 5, -angle, 0, 1.1 * (1 - ramp(0.5, 0.8, age)), LEAFY[i % 3]);
            }
            garden.groundLight(GLOW, 0, NONE, 230 * part).tint(RED).alpha(0.8 * (1 - age / 0.8));
        }
        BURST.draw(garden, heart, age, 45, 84, seed);
    }

    /** 부서진 꽃이 고개를 떨구며 마르고 꽃잎이 흩어진다. */
    private void broken(Garden garden, double age, double seed) {
        Vec3 heart = new Vec3(0, 22, 0);
        double turn = scene.source instanceof DeadBloom bloom ? Math.toRadians(bloom.getYRot() + scene.show.yaw() - 180) : seed;
        if (age < 1.6) garden.prop("wilt_rose", age < 0.25 ? "wilt_rose_warm" : "wilt_rose", "wither", Math.min(1, age / 1.2), false, NONE, 0, turn, 0, DeadBloom.SIZE * (1 - ramp(1.1, 1.6, age)));
        garden.sparks(heart, age, 22, 40, SUN, seed);
        garden.flash(heart, age, 90, WARM);
        CUT.draw(garden, heart, age, 26, 46, seed);
    }

    /** 하얀 꽃잎이 사방으로 밀려 나가며 눈앞의 재를 걷어 낸다. */
    private void cleared() {
        Entity source = scene.source;
        if (source != null) scene.view.follow(source.getId());
        scene.garden(1.4, (garden, time) -> {
            garden.flash(new Vec3(0, 18, 0), time, 420, 0xFFFFFF, 0.6);
            for (int i = 0; i < 90; i++) {
                double high = dice(i, 51), angle = i * 2.4 + time, far = 220 * (1 - Math.pow(1 - Math.min(1, time / 1.3), 2.4)) * (0.6 + 0.4 * dice(i, 52)), wide = far * Math.sqrt(1 - high * high * 0.8);
                Wilts.petal(garden, i, new Vec3(Math.sin(angle) * wide, 12 + high * far * 0.6, Math.cos(angle) * wide), time * 6 + i, i, time * 4, (0.6 + 0.5 * dice(i, 53)) * (1 - time / 1.4), 0xFFFFFF);
            }
        });
    }
}
