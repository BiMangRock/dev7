package levelzombies.client.fx;

import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
import levelzombies.net.Show;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 클로리스의 장면. 길이는 1/16블록, 앞은 -Z, 시각은 장면이 시작된 뒤의 초다. 시든 뒤에는 색이 짙어지고 마른 잎이 섞인다. */
final class ChlorisScenes {
    private static final int[] FRESH = {0xFF9AD0, 0xB880F0, 0xFFE0F0};
    private static final int[] DARK = {0xE05098, 0x8048C0, 0xD0A0E8};
    private static final int[] ASHEN = {0xE09A60, 0x9A6448, 0xE8CCA4};
    static final int WARNING = 0xFF2430;
    /** 꽃봉오리 방어막의 가운데 높이와 반지름 */
    private static final double SHIELD_HIGH = 24;
    private static final double SHIELD = 30;
    private static final int SHIELD_ROWS = 7;

    final SceneView view;
    final Show show;
    @Nullable
    final Entity source;
    @Nullable
    final Chloris chloris;
    final List<Vec3> places;
    final boolean withered;
    final int[] colors;
    /** 흩날리는 잎과 꽃잎, 땅의 금. 각성하면 모두 바싹 마른 색이다. */
    final String leaf;
    final String petal;
    private final String crack;

    ChlorisScenes(SceneView view, Show show, @Nullable Entity source) {
        this.view = view;
        this.show = show;
        this.source = source;
        chloris = source instanceof Chloris found ? found : null;
        places = show.places().stream().map(view::local).toList();
        withered = chloris != null && chloris.isWithered();
        boolean ashen = chloris != null && chloris.isAshen();
        colors = ashen ? ASHEN : withered ? DARK : FRESH;
        leaf = ashen ? "bloom_dry_leaf" : withered ? "bloom_leaf" : "bloom_petal";
        petal = ashen ? "bloom_dry_petal" : "bloom_petal";
        crack = ashen ? "bloom_dry_crack" : "bloom_crack";
    }

    void garden(double to, Garden.Planting planting) {
        view.add(new Garden(0, to, planting));
    }

    void strokes(double to, Strokes.Drawing drawing) {
        view.add(new Strokes(0, to, drawing));
    }

    boolean is(Chloris.Action action) {
        return chloris != null && chloris.isAlive() && chloris.action() == action;
    }

    void fill() {
        ChlorisCue cue = ChlorisCue.values()[(int) show.number()];
        view.weigh(switch (cue) {
            case OPENED, SCATTER, CATCH, SNAP, HEART, CHARMED, SPROUT, CRUMBLE, PLUCKED, SCRATCH, MOTHS, BROKEN, UPROOTED, DIVED, ANGER -> SceneView.Weight.DECOR;
            default -> SceneView.Weight.NEEDED;
        });
        switch (cue) {
            case CUT -> cut();
            case SLAM -> slam();
            case GUARD -> {
                if (withered) new BudScene(this).fill();
                else guard();
            }
            case BURST -> {
                if (withered) BudScene.burst(this);
                else strokes(1.5, (strokes, time) -> {
                    strokes.bloom(new Vec3(0, 24, 0), time, 40, colors[0], 60, leaf, true);
                    strokes.groundLight("bloom_ring", 3 + time * 6, Vec3.ZERO, (chloris == null ? 5 : chloris.burstRange()) * 32 * ramp(-0.1, 0.5, time)).tint(colors[2]).alpha(1 - ramp(0.3, 0.8, time));
                });
            }
            case LANDING -> landing();
            case OPENED -> opened();
            case SCATTER -> strokes(1.5, (strokes, time) -> strokes.bloom(new Vec3(0, 16, 0), time, 26, colors[0], 40, leaf, true));
            case MELON, FUSE, HEART, CHARMED, SPROUT, PLANT_WARN, PLANT_ACT, CRUMBLE, PLUCKED -> new PlantScenes(this).fill(cue);
            case ANGER, MURDER, DIVE, DIVED, PLANTED, UPROOTED, CALMED -> new RageScenes(this).fill(cue);
            default -> new ChlorisHardScenes(this).fill(cue);
        }
    }

    // ---- 꽃잎 베기 ----

    /** 큰 꽃잎이 향하는 쪽. 몸의 앞에서 오른쪽으로 돈 라디안 */
    private double bladeAngle(double time) {
        double turned = chloris == null ? 0 : Mth.wrapDegrees(chloris.yBodyRot - show.yaw());
        return Math.toRadians(ChlorisCue.bladeAngle(time) + turned);
    }

    private void cut() {
        int wind = chloris != null && chloris.isAshen() ? 0xD8A070 : withered ? 0xFF3C78 : 0xFF8CC4;
        strokes(4.4, (strokes, time) -> {
            double speed = Math.abs(ChlorisCue.bladeAngle(time) - ChlorisCue.bladeAngle(time - 0.06)), blade = ChlorisCue.bladeSize(time);
            double swift = ramp(4, 16, speed);
            if (swift > 0 && is(Chloris.Action.CUT)) {
                int count = 22;
                Vec3[] outer = new Vec3[count + 1], inner = new Vec3[count + 1];
                for (int i = 0; i <= count; i++) {
                    double angle = bladeAngle(time - 0.17 * (1 - i / (double) count));
                    outer[i] = around(angle, 6 + 43 * blade, 22);
                    inner[i] = around(angle, 43 * blade - 22, 18);
                }
                strokes.band("bloom_waft", outer, inner, wind, 0.5 * swift);
            }
            // 지나간 자리에 남아 천천히 가라앉는 꽃잎
            for (int i = 0; i < 130; i++) {
                double born = i < 34 ? 0.64 + 0.19 * i / 34 : i < 68 ? 1.24 + 0.19 * (i - 34) / 34 : 2.36 + 0.42 * (i - 68) / 62, age = time - born;
                double part = age / (0.75 + 0.5 * dice(i, 40));
                if (part <= 0 || part >= 1) continue;
                double way = Math.signum(ChlorisCue.bladeAngle(born + 0.02) - ChlorisCue.bladeAngle(born - 0.02));
                double angle = Math.toRadians(ChlorisCue.bladeAngle(born) + way * 26 * (1 - Math.pow(1 - part, 3)) + 5 * Math.sin(part * 7 + i));
                double far = 14 + (i < 68 ? 26 : 38) * Math.sqrt(dice(i, 41)) + 7 * part;
                double high = 19 + (dice(i, 42) - 0.5) * 15 + 7 * part - 17 * part * part + 2 * Math.sin(part * 9 + i);
                strokes.plain(i % 3 == 0 ? petal : leaf, (age * 9 + i) % 6, around(angle, far, Math.max(0.6, high)), 3.6 + 2.8 * dice(i, 43))
                        .turn(age * 4 * (i % 2 == 0 ? -1 : 1) + i).alpha(Math.min(1, Math.min(part * 9, (1 - part) * 2.6)));
            }
            // 마지막 회전에서 꽃잎이 소용돌이치며 멀리 날린다.
            double last = time - 2.34;
            for (int i = 0; i < 110 && last > 0; i++) {
                double age = last - 0.5 * dice(i, 30), part = age / 1.55;
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 - 7.5 * Math.pow(part, 0.55), far = 12 + (34 + 30 * dice(i, 31)) * (1 - Math.pow(1 - part, 2));
                double high = 8 + 26 * dice(i, 32) + 22 * part * dice(i, 33) - 24 * part * part;
                if (high > 0.5) strokes.plain(i % 3 == 0 ? petal : leaf, (age * 16 + i) % 6, around(angle, far, high), 4 + 2.6 * dice(i, 34))
                        .turn(age * 7 + i).tint(!withered && i % 4 == 0 ? 0xFFF0A8 : 0xFFFFFF).alpha(Math.min(1, (1 - part) * 3));
            }
        });
        // 꽃송이도 함께 날린다.
        for (int i = 0; i < 8; i++) {
            int index = i;
            double born = 2.36 + i * 0.05;
            view.add(new ModelEffect("chloris_bloom").play(0, "idle", true).time(born, born + 1.5)
                    .at(time -> {
                        double part = (time - born) / 1.5, angle = index * 2.4 - 6.6 * Math.pow(part, 0.55);
                        return around(angle, 14 + (30 + 4 * (index % 5)) * (1 - Math.pow(1 - part, 2)), 12 + 4 * (index % 6) + 26 * part - 34 * part * part);
                    })
                    .turn(time -> new Vec3((time - born) * 340 + index * 57, (time - born) * 460, 0))
                    .scale(new double[]{born, 0.02}, new double[]{born + 0.2, 0.32}, new double[]{born + 1.1, 0.32}, new double[]{born + 1.5, 0.06}));
        }
    }

    static Vec3 around(double angle, double far, double high) {
        return new Vec3(Math.sin(angle) * far, high, -Math.cos(angle) * far);
    }

    // ---- 뿌리 내려찍기 ----

    /** 금이 번개처럼 뻗고, 그 틈에서 차례로 꽃이 솟는다. */
    private void slam() {
        int light = chloris != null && chloris.isAshen() ? 0xFF8A40 : withered ? 0xFF4A88 : 0xFFD070;
        Vec3 end = places.get(places.size() - 1);
        Vec3 start = new Vec3(0, 0, -15);
        int cracks = Math.max(3, (int) Math.round(end.subtract(start).horizontalDistance() / 11));
        strokes(6.2, (strokes, time) -> {
            strokes.erupt(start.add(-5, 0, 0), time, 13, light);
            strokes.erupt(start.add(5, 0, 0), time, 13, light);
            strokes.groundLight("bloom_ring", time * 10, start, 74 * ramp(-0.1, 0.6, time)).tint(light).alpha(1 - ramp(0.2, 0.7, time));
            double open = ramp(0, 0.55, time), gone = 1 - ramp(4.9, 5.6, time), charge = ramp(0.75, 1.2, time) * (1 - ramp(1.3, 1.9, time));
            for (int i = 0; i < cracks; i++) {
                double shown = open * cracks - i, along = i / (cracks - 1.0);
                if (shown <= 0) continue;
                Vec3 place = Bits.mix(start, end, along).add(i == 0 ? 0 : i % 2 == 0 ? -2.2 : 2.6, 0, 0);
                strokes.ground(crack, Math.min(4.9, shown * 2.2), place, 27 - i % 3 * 3).turn(i * 2.4).tint(withered ? 0xFFFFFF : 0xFFE49C).alpha(gone);
                strokes.groundLight("bloom_glow", 0, place, 26).tint(light).alpha(gone * (0.28 + 0.6 * charge + 0.1 * Math.sin(time * 9 + i)));
                strokes.erupt(place, (time - 0.55 * along) * 1.5, 5, light);
                for (int j = 0; j < 2 && charge > 0; j++) {
                    double rise = (time * 1.6 + along + j * 0.5) % 1;
                    strokes.light("bloom_mote", j, place.add(4 * Math.sin(i * 5 + j * 2), 2 + 20 * rise, 0), 3).tint(light).alpha(charge * (1 - rise));
                }
            }
            for (int i = 0; i < places.size(); i++) {
                double age = time - bornAt(i);
                strokes.erupt(places.get(i), age, 14, light);
                strokes.bloom(places.get(i).add(0, 7, 0), age - 0.22, 11, i % 2 == 0 ? 0xFF9CCC : light, 14, leaf, true);
            }
        });
        for (int i = 0; i < places.size(); i++) {
            double born = bornAt(i), end2 = born + 3 + i * 0.06, size = 0.34 + 0.05 * i;
            int index = i;
            Vec3 place = places.get(i);
            view.add(new ModelEffect("chloris_slam_flower").play(born, "grow", false).play(born + 1, "idle", true).play(end2, "wither", false).time(born, end2 + 0.98)
                    .at(time -> place).turn(time -> new Vec3(0, index * 97, 0)).scale(new double[]{0, size}));
        }
    }

    private static double bornAt(int flower) {
        return 1.2 + flower * ChlorisCue.ERUPT_GAP / 20.0;
    }

    // ---- 꽃봉오리 방어막 ----

    /** 꽃잎 비늘로 두른 방어막. 꽃잎 하나를 뜯을 때마다 다섯 조각 가운데 하나가 비고, 바닥의 원이 다 차면 터진다. */
    private void guard() {
        if (chloris == null) return;
        double[] over = {-1};
        strokes(BudScene.LONGEST + 0.6, (strokes, time) -> {
            // 꽃잎의 수는 장면보다 조금 늦게 전해지므로 그때그때 묻는다.
            double seconds = chloris.duration(Chloris.Action.GUARD) / 20.0;
            int petals = chloris.petals();
            if (over[0] < 0 && time > 0.3 && !is(Chloris.Action.GUARD)) over[0] = time;
            double gone = over[0] < 0 ? 1 : 1 - ramp(0, 0.3, time - over[0]);
            if (gone <= 0) return;
            double full = clamp(time / seconds), shown = ramp(0.2, 0.7, time) * gone, blink = full > 0.75 ? 0.7 + 0.3 * Math.sin(time * 22) : 1;
            int warm = blend(colors[0], WARNING, full);
            double wide = chloris.burstRange() * 32;
            strokes.ground("bloom_zone", 1, Vec3.ZERO, wide * full).tint(warm).alpha(0.5 * shown * blink);
            strokes.ground("bloom_zone", 0, Vec3.ZERO, wide * ramp(0.1, 0.7, time)).tint(warm).alpha(0.95 * shown * blink).turn(time * 0.15);
            double flash = 0;
            for (int i = 0; i < petals; i++) if (chloris.isTorn(i)) flash = Math.max(flash, 1 - sinceTorn(i) / 0.4);
            Vec3 middle = new Vec3(0, SHIELD_HIGH, 0);
            strokes.light("bloom_glow", 0, middle, 86).tint(colors[0]).alpha(0.3 * shown);
            scales(strokes, time, shown, flash);
            Vec3 across = strokes.across(middle);
            for (int i = 0; i < petals; i++) {
                double torn = chloris.isTorn(i) ? sinceTorn(i) : 0, angle = (i - (petals - 1) / 2.0) * 0.42;
                // 머리 위에 남은 꽃잎을 보여 준다.
                if (torn < 0.5) strokes.plain(petal, 0, across.scale(Math.sin(angle) * 34).add(0, SHIELD_HIGH + Math.cos(angle) * 38 - 30 * torn * torn, 0), 10 * shown)
                        .turn(-angle + torn * 5).alpha(1 - torn * 2).bright();
                if (torn > 0) strokes.bloom(around(i * CIRCLE / petals, 22, 22), torn, 13, colors[0], 18, leaf, false);
            }
        });
    }

    double sinceTorn(int petal) {
        return sinceTorn(chloris, petal);
    }

    static double sinceTorn(Chloris chloris, int petal) {
        return (chloris.tickCount - chloris.tornAt(petal) + net.minecraft.client.Minecraft.getInstance().getFrameTime()) / 20.0;
    }

    /** 공 모양으로 겹쳐 두른 꽃잎 비늘 */
    private void scales(Strokes strokes, double time, double shown, double flash) {
        double radius = SHIELD * (0.8 + 0.2 * shown) * (1 + 0.05 * flash);
        for (int row = 0; row < SHIELD_ROWS; row++) {
            double tilt = Math.toRadians(-38 + 118.0 * row / (SHIELD_ROWS - 1));
            int count = Math.max(5, (int) Math.round(20 * Math.cos(tilt)));
            for (int i = 0; i < count; i++) {
                double angle = CIRCLE * (i + row % 2 * 0.5) / count + time * 0.25;
                int part = Math.floorMod((int) Math.floor((angle - time * 0.25) / CIRCLE * chloris.petals()), chloris.petals());
                double torn = chloris.isTorn(part) ? sinceTorn(part) : 0;
                if (torn > 0.45) continue;
                double far = radius + 26 * torn;
                Vec3 out = new Vec3(Math.sin(angle) * Math.cos(tilt), Math.sin(tilt), -Math.cos(angle) * Math.cos(tilt));
                Vec3 right = new Vec3(Math.cos(angle), 0, Math.sin(angle)), up = right.cross(out).scale(-1);
                // 비늘 끝이 살짝 들려 아래 줄을 덮는다.
                Vec3 lifted = up.scale(0.96).add(out.scale(-0.28));
                double half = 7.4, sheen = 0.62 + 0.38 * clamp(0.5 + 0.35 * out.x + 0.55 * out.y - 0.2 * out.z), wave = 0.5 + 0.5 * Math.sin(time * 3 + row * 0.9 + i * 0.5);
                Vec3 place = out.scale(far).add(0, SHIELD_HIGH, 0);
                if (place.y < 1) continue;
                int shade = blend(0x000000, blend(colors[0], 0xFFFFFF, 0.25 + 0.7 * flash), sheen);
                strokes.plain(petal, 0, place, 1).lay(right.scale(half), lifted.scale(half)).tint(shade).alpha(shown * (0.5 + 0.12 * wave + 0.3 * flash) * (1 - torn / 0.45)).bright();
            }
        }
        Vec3 middle = new Vec3(0, SHIELD_HIGH, 0);
        strokes.light("bloom_shield", 0, middle, radius * 2.1).tint(blend(colors[0], 0xFFFFFF, 0.4)).alpha(shown * (0.16 + 0.6 * flash));
    }

    static int blend(int from, int to, double part) {
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) mixed |= (int) Math.round(Mth.lerp(part, from >> shift & 255, to >> shift & 255)) << shift;
        return mixed;
    }

    // ---- 씨앗 순간이동 ----

    /** 씨앗이 떨어질 자리의 표시. 꽃이 열릴 때 이 원 안에 있으면 다친다. */
    private void landing() {
        double landed = ChlorisCue.secondsOf(ChlorisCue.LANDED), open = ChlorisCue.secondsOf(ChlorisCue.OPEN);
        double wide = ChlorisCue.OPEN_RANGE * 32;
        double[] over = {-1};
        strokes(open + 0.5, (strokes, time) -> {
            if (over[0] < 0 && time > 0.3 && !is(Chloris.Action.WARP)) over[0] = time;
            double shown = ramp(0, 0.3, time) * (1 - ramp(open, open + 0.4, time)) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.4, time - over[0])), full = ramp(landed, open, time);
            int warm = blend(colors[0], WARNING, full * 0.7);
            strokes.groundLight("bloom_glow", 0, Vec3.ZERO, wide * 1.2).tint(colors[1]).alpha(0.7 * shown);
            strokes.ground("bloom_zone", 1, Vec3.ZERO, wide * full).tint(warm).alpha(0.45 * shown);
            strokes.ground("bloom_zone", 0, Vec3.ZERO, wide).tint(warm).alpha(shown * (0.8 + 0.2 * Math.sin(time * 9)));
            double age = time - landed;
            strokes.erupt(Vec3.ZERO, age, 14, colors[0]);
            strokes.erupt(Vec3.ZERO, age - 0.5, 18, colors[0]);
            strokes.erupt(Vec3.ZERO, age - 0.9, 14, colors[1]);
            strokes.bloom(new Vec3(0, 6, 0), age, 20, colors[0], 18, leaf, false);
            strokes.whirl(Vec3.ZERO, time, 22, 16, 56, colors, ramp(landed, landed + 0.4, time) * shown);
        });
    }

    private void opened() {
        double high = ChlorisCue.STALK_HEIGHT * 16;
        strokes(3, (strokes, time) -> {
            strokes.bloom(new Vec3(0, high + 24, 0), time, 44, colors[0], 60, leaf, true);
            for (int i = 0; i < 2; i++) {
                double age = time - 0.1 - i * 0.22;
                if (age > 0) strokes.groundLight("bloom_ring", 4 + i, Vec3.ZERO, ChlorisCue.OPEN_RANGE * 44 * ramp(0, 0.9, age)).tint(colors[i]).alpha(1 - ramp(0.5, 1.1, age));
            }
            strokes.whirl(new Vec3(0, high * (1 - ramp(0, 1.6, time)), 0), time, 26, 30, 46, colors, ramp(0, 0.4, time) * (1 - ramp(1.6, 2.6, time)));
            strokes.erupt(Vec3.ZERO, time - 1.3, 12, colors[0]);
        });
    }
}
