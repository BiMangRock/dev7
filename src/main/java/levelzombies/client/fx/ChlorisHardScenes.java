package levelzombies.client.fx;

import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.HardChloris;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static levelzombies.client.fx.ChlorisScenes.WARNING;
import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.ChlorisScenes.blend;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 하드 클로리스와 걷는 식물의 장면. 길이는 1/16블록, 앞은 -Z다. */
final class ChlorisHardScenes {
    private static final Vec3 NONE = Vec3.ZERO;
    /** 드레스를 두르는 동안의 꽃잎 고리 */
    private static final double GOWN_SECONDS = 9;
    private static final double GOWN_WIDE = 31;
    private static final int[] SPORE = {0xA4FF58, 0xD090FF};

    private final ChlorisScenes scene;
    private final SceneView view;
    private final List<Vec3> places;
    private final int[] colors;
    private final String leaf;

    ChlorisHardScenes(ChlorisScenes scene) {
        this.scene = scene;
        view = scene.view;
        places = scene.places;
        colors = scene.colors;
        leaf = scene.leaf;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case RING -> ring();
            case GOWN -> gown();
            case TWIRL -> twirl();
            case CATCH -> caught();
            case FUSE -> fuse();
            case COIL -> coil();
            case SNAP -> snap();
            case SPORES -> spores();
            case HEART -> heart();
            case CHARMED -> charmed();
            case SUNLIGHT -> sunlight();
            case PILLARS -> pillars();
            default -> new ChlorisWitheredScenes(scene).fill(cue);
        }
    }

    private void follow() {
        if (scene.source != null) view.follow(scene.source.getId());
    }

    // ---- 사방으로 퍼지는 뿌리 ----

    /** 여덟 갈래로 금이 뻗고, 안쪽부터 한 바퀴씩 꽃이 솟는다. 시들었으면 가시가 솟는다. */
    private void ring() {
        int light = scene.withered ? 0xFF4A88 : 0xFFD070;
        double reach = HardChloris.ringRadius(ChlorisCue.RING_ROWS - 1) * 16;
        List<Vec3> ends = new ArrayList<>();
        for (Vec3 place : places) if (ends.isEmpty() || turnBetween(ends.get(ends.size() - 1), place) > 0.2) ends.add(place);
        else ends.set(ends.size() - 1, place);
        scene.strokes(5, (strokes, time) -> {
            double open = ramp(0, 0.5, time), gone = 1 - ramp(3.6, 4.4, time);
            strokes.erupt(NONE, time, 20, light);
            strokes.groundLight("bloom_ring", time * 8, NONE, reach * 2.3 * ramp(-0.1, 0.8, time)).tint(light).alpha(1 - ramp(0.4, 0.95, time));
            for (int line = 0; line < ends.size(); line++) {
                Vec3 end = ends.get(line);
                int cracks = Math.max(2, (int) Math.round(end.horizontalDistance() / 13));
                for (int i = 0; i < cracks; i++) {
                    double shown = open * cracks - i;
                    if (shown <= 0) continue;
                    Vec3 place = end.scale((i + 0.8) / cracks);
                    strokes.ground("bloom_crack", Math.min(4.9, shown * 2.4), place, 25 - i % 3 * 3).turn(i * 2.4 + line).tint(scene.withered ? 0xFFFFFF : 0xFFE49C).alpha(gone);
                    strokes.groundLight("bloom_glow", 0, place, 24).tint(light).alpha(gone * (0.3 + 0.1 * Math.sin(time * 9 + i + line)));
                }
            }
            for (int i = 0; i < places.size(); i++) {
                double age = time - ringBorn(places.get(i));
                strokes.erupt(places.get(i), age, 10, light);
                if (i % 2 == 0) strokes.bloom(places.get(i).add(0, 7, 0), age - 0.15, 10, i % 4 == 0 ? colors[0] : light, 9, leaf, false);
            }
        });
        if (scene.withered) {
            thorns();
            return;
        }
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            double born = ringBorn(place), end = born + 2.4 + 0.5 * dice(i, 3), size = 0.33 + 0.05 * dice(i, 4);
            ModelEffect model = new ModelEffect("chloris_slam_flower").play(born, "grow", false).play(born + 1, "idle", true);
            model.play(end, "wither", false).scale(new double[]{0, size});
            int index = i;
            view.add(model.time(born, end + 0.98).at(time -> place).turn(time -> new Vec3(0, index * 97, 0)));
        }
    }

    /** 시든 몸의 것은 가시와 장미가 솟는다. */
    private void thorns() {
        scene.garden(5, (garden, time) -> {
            for (int i = 0; i < places.size(); i++) {
                Vec3 place = places.get(i);
                double age = time - ringBorn(place), left = 1 - ramp(2.4, 3, age);
                if (age <= 0 || left <= 0) continue;
                garden.plant("spikes", "grow", age * 1.8, place, 0, i * 1.7, 0, (0.5 + 0.03 * (i % 4)) * left);
                if (i % 2 == 1) garden.rose(age - 0.15, place.add(around(i, 7, 0)), 0, i, 0, 0.46 * left);
                garden.glow(place.add(0, 8, 0), 24, Garden.PINK, 0.3 * left);
            }
        });
    }

    /** 바깥 줄일수록 늦게 솟는다. */
    private static double ringBorn(Vec3 place) {
        double step = (HardChloris.ringRadius(1) - HardChloris.ringRadius(0)) * 16;
        long row = Math.round((place.horizontalDistance() - HardChloris.ringRadius(0) * 16) / step);
        return (ChlorisCue.RING_AT + row * ChlorisCue.RING_GAP) / 20.0;
    }

    private static double turnBetween(Vec3 a, Vec3 b) {
        return Math.acos(Math.min(1, a.multiply(1, 0, 1).normalize().dot(b.multiply(1, 0, 1).normalize())));
    }

    // ---- 꽃잎 드레스 ----

    /** 기울어진 꽃잎 고리 셋이 몸을 돈다. 입고 벗을 때는 꽃잎이 감긴다. */
    private void gown() {
        follow();
        double[] over = {-1};
        scene.strokes(GOWN_SECONDS + 1.3, (strokes, time) -> {
            if (!(scene.chloris instanceof HardChloris chloris)) return;
            if (over[0] < 0 && time > 0.3 && !(chloris.isAlive() && chloris.isGowned())) over[0] = time;
            double off = over[0] < 0 ? -1 : time - over[0];
            wind(strokes, time, false);
            if (off >= 0) wind(strokes, off, true);
            double shown = ramp(0, 0.7, time) * (1 - ramp(0, 0.5, off));
            // 풀리기 전에 깜빡인다.
            if (off < 0 && time > 6.8) shown *= 0.55 + 0.45 * Math.cos((time - 6.8) * 16);
            if (shown < 0.02) return;
            for (int ring = 0; ring < 3; ring++) {
                double way = ring == 1 ? -1 : 1, turned = way * time * (0.75 + 0.1 * ring) + ring;
                for (int i = 0; i < 10; i++) {
                    double angle = i * CIRCLE / 10 + turned;
                    strokes.plain(leafOf(i), (time * 5 + i * 1.7) % 6, onRing(ring, angle), 3.8 + i % 3 * 0.7).turn(angle * 2 + time).tint(colors[(i + ring) % 3]).alpha(0.95 * shown);
                    if (i % 5 == 0) trail(strokes, ring, angle, way, 0.45 * shown);
                }
            }
            strokes.groundLight("bloom_ring", 5, NONE, 72 * shown).tint(colors[0]).alpha(0.45 * shown);
        });
    }

    private static Vec3 onRing(int ring, double angle) {
        double wide = GOWN_WIDE + ring * 1.5;
        return around(angle, wide, 27 + (ring - 1) * 9 + Math.sin(angle + ring) * wide * (ring - 1) * 0.25);
    }

    private void trail(Strokes strokes, int ring, double angle, double way, double alpha) {
        int count = 10;
        Vec3[] above = new Vec3[count + 1], below = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            Vec3 place = onRing(ring, angle - way * 0.07 * (count - i));
            double half = 1.7 * i / count;
            above[i] = place.add(0, half, 0);
            below[i] = place.add(0, -half, 0);
        }
        strokes.band("bloom_streak", above, below, colors[0], alpha);
    }

    /** 꽃잎이 감기며 모이거나 풀리며 흩어진다. */
    private void wind(Strokes strokes, double age, boolean leaving) {
        if (age > 1.4) return;
        for (int i = 0; i < 44; i++) {
            double part = Effect.clamp(age - i * 0.008);
            double angle = i * 2.4 + part * (leaving ? -6 : 6), out = leaving ? part : 1 - part;
            strokes.plain(leafOf(i), (age * 9 + i) % 6, around(angle, 10 + 34 * out, 3 + 24 * dice(i, 2) + 8 * out), 5.4).turn(angle + age * 3).tint(colors[i % 3]).alpha(Math.sin(Math.PI * part));
        }
    }

    private String leafOf(int index) {
        return index % 3 == 0 ? leaf : scene.petal;
    }

    /** 도는 치맛자락 끝에서 바람 띠와 꽃잎이 사방으로 뿌려진다. */
    private void twirl() {
        follow();
        scene.strokes(1.9, (strokes, time) -> {
            double swift = ramp(0.15, 0.4, time) * (1 - ramp(0.95, 1.3, time)), high = 17 + 5.5 * Math.sin(Math.PI * ramp(0.12, 1.15, time));
            for (int k = 0; k < 4 && swift > 0; k++) {
                double from = -6.5 * ramp(0.12, 1.1, time) + k * CIRCLE / 4;
                int count = 14;
                Vec3[] outer = new Vec3[count + 1], inner = new Vec3[count + 1];
                for (int i = 0; i <= count; i++) {
                    double angle = from + (count - i) * 0.1, wide = 27 + (count - i) * 0.35;
                    outer[i] = around(angle, wide, high);
                    inner[i] = around(angle, wide - 8, high + 3);
                }
                strokes.band("bloom_waft", outer, inner, colors[k % 2], 0.55 * swift);
            }
            for (int i = 0; i < 46; i++) {
                double born = 0.2 + 0.65 * i / 46, part = (time - born) / 0.95;
                if (part <= 0 || part >= 1) continue;
                double angle = -6.5 * ramp(0.12, 1.1, born) + i * 2.4 - 0.9 * part;
                strokes.plain(leafOf(i), (time * 11 + i) % 6, around(angle, 24 + 52 * (1 - (1 - part) * (1 - part)), Math.max(0.6, high + 10 * part * dice(i, 3) - 16 * part * part)), 4.8)
                        .turn(angle + part * 8).tint(colors[i % 3]).alpha(1 - part * part);
            }
            double gust = time - 0.25;
            if (gust < 0 || gust > 0.8) return;
            strokes.groundLight("bloom_ring", gust * 9, NONE, 150 * ramp(-0.1, 0.8, gust)).tint(colors[0]).alpha(0.8 * (1 - gust / 0.8));
            for (int i = 0; i < 14; i++) strokes.plain("bloom_dust" + i % 3, 2 + 7 * gust, around(i * CIRCLE / 14, 26 + 40 * ramp(0, 0.8, gust), 3 + 4 * gust), 13 + 8 * gust).alpha(0.4 * (1 - gust / 0.8));
        });
    }

    /** 날아온 것이 치맛자락에 얹혀 한 바퀴 미끄러져 돈다. 앞은 날아온 쪽이고, 도로 그쪽으로 날아간다. */
    private void caught() {
        follow();
        double ride = ChlorisCue.RIDE / 20.0;
        Vec3 hit = around(0, 24, 20);
        scene.strokes(1.2, (strokes, time) -> {
            if (time < 0.35) strokes.light("bloom_star", time * 10, hit, 30 * (1 - time / 0.35)).tint(0xFFF4D8).alpha(1);
            strokes.bloom(hit, time, 12, colors[0], 12, leaf, false);
            if (time < ride) {
                int count = 9;
                Vec3[] above = new Vec3[count + 1], below = new Vec3[count + 1];
                for (int i = 0; i <= count; i++) {
                    Vec3 place = riding((time - 0.014 * (count - i)) / ride);
                    above[i] = place.add(0, 1.8 * i / count, 0);
                    below[i] = place.add(0, -1.8 * i / count, 0);
                }
                strokes.band("bloom_streak", above, below, colors[0], 0.9);
                strokes.plain(scene.petal, time * 20 % 6, riding(time / ride), 6).turn(time * 14).bright();
                strokes.light("bloom_glow", 0, riding(time / ride), 14).tint(colors[2]).alpha(0.7);
            }
            double thrown = time - ride;
            if (thrown > 0 && thrown < 0.25) strokes.light("bloom_ring", thrown * 20, riding(1), 20 * ramp(-0.05, 0.25, thrown)).tint(colors[1]).alpha(1 - thrown / 0.25);
        });
    }

    private static Vec3 riding(double part) {
        double now = Effect.clamp(part);
        return around(-CIRCLE * now, 25 - 4 * now, 20 + 3 * now + 4 * Math.sin(Math.PI * now));
    }

    // ---- 걷는 식물 ----

    /** 수박이 부풀며 점점 빨리 깜빡이고, 바닥의 원이 터질 범위를 알린다. */
    private void fuse() {
        follow();
        double fuse = ChlorisSeed.Plant.MELON.strikeAt / 20.0, wide = ChlorisSeed.MELON_RANGE * 32;
        scene.strokes(fuse, (strokes, time) -> {
            if (scene.source == null || !scene.source.isAlive()) return;
            double full = time / fuse, blink = 0.6 + 0.4 * Math.sin(full * full * 40);
            strokes.light("bloom_glow", 0, new Vec3(0, 9, 0), 40 + 32 * full).tint(0xFF6030).alpha((0.25 + 0.45 * full) * blink);
            strokes.ground("bloom_zone", 1, NONE, wide * full).tint(WARNING).alpha(0.45 * blink);
            strokes.ground("bloom_zone", 0, NONE, wide * ramp(-0.1, 0.25, time)).tint(blend(0xFF9040, WARNING, full)).alpha(0.9);
        });
    }

    private boolean isHeld() {
        return scene.source instanceof ChlorisSeed seed && seed.isAlive() && seed.isHolding();
    }

    /** 발밑에서 넝쿨이 감아 올라와 조이다가, 놓이면 끊어져 흩어진다. */
    private void coil() {
        bind(this::isHeld, 4);
    }

    /** 헛친 자리에서는 넝쿨이나 이빨이 허공을 문다. */
    private void snap() {
        if (scene.source instanceof ChlorisSeed seed && seed.plant() == ChlorisSeed.Plant.VINE) {
            bind(() -> false, 1.6);
            return;
        }
        scene.strokes(1.3, (strokes, time) -> {
            strokes.erupt(NONE, time, 10, 0xC8A878);
            if (time < 0.35) strokes.light("bloom_star", time * 10, new Vec3(0, 14, 0), 24 * (1 - time / 0.35)).tint(0xFFE0C0).alpha(1);
        });
    }

    private void bind(BooleanSupplier held, double seconds) {
        boolean grim = scene.source instanceof ChlorisSeed seed && seed.isGrim();
        view.add(new ModelEffect("vine_coil").look(grim ? "vine_coil_ash" : "vine_coil").play(0, "grow", false).play(1, "idle", true).until(held, "snap").scale(new double[]{0, 0.5}).time(0, seconds + 0.7));
        double[] over = {-1};
        scene.strokes(seconds + 1.2, (strokes, time) -> {
            strokes.erupt(NONE, time, 13, grim ? 0xE09A60 : 0x7CF08C);
            if (time < 0.5) strokes.light("bloom_ring", time * 12, new Vec3(0, 14, 0), 34 * ramp(-0.1, 0.4, time)).tint(grim ? 0xFFC890 : 0xC8FFB0).alpha(1 - time / 0.5);
            if (over[0] < 0 && time > 0.3 && !held.getAsBoolean()) over[0] = time;
            if (over[0] >= 0) strokes.bloom(new Vec3(0, 12, 0), time - over[0], 16, grim ? 0xC8A078 : 0xA8F090, 20, "bloom_leaf", false);
        });
    }

    /** 몽글몽글 피어오르는 보라와 초록 홀씨 구름. 독이 남아 있는 범위를 고리로 보여 준다. */
    private void spores() {
        double lasts = ChlorisSeed.CLOUD_TICKS / 20.0, wide = ChlorisSeed.POISON_RANGE * 16;
        scene.strokes(lasts + 0.9, (strokes, time) -> {
            double open = 0.3 + 0.7 * ramp(0, 0.8, time), shown = 1 - ramp(lasts - 0.3, lasts + 0.8, time);
            strokes.ground("bloom_zone", 0, NONE, wide * 2 * open).tint(0xB060F0).alpha(0.8 * shown);
            strokes.groundLight("bloom_ring", time * 10, NONE, wide * 2 * ramp(-0.1, 0.8, time)).tint(SPORE[0]).alpha(1 - ramp(0.2, 0.8, time));
            for (int i = 0; i < 44; i++) {
                double turn = time * 0.42 + dice(i, 20), part = turn % 1;
                int round = (int) turn;
                double angle = CIRCLE * dice(i, 21 + round) + 0.5 * part, far = wide * 0.92 * open * Math.sqrt(dice(i, 40 + round));
                double high = 5 + 14 * dice(i, 60 + round) * (1 - far / wide * 0.6) + 9 * part;
                strokes.plain("bloom_venom" + i % 3, 1 + 8.4 * part, around(angle, far, high), 21 + 12 * part).turn(dice(i, 70) * 6).alpha(0.85 * shown * ramp(0, 0.12, part));
            }
            for (int i = 0; i < 30; i++) {
                double part = (time * 0.5 + dice(i, 3)) % 1, angle = i * 2.4 + part * 1.5;
                strokes.light("bloom_mote", i % 4, around(angle, wide * open * (0.3 + 0.7 * dice(i, 5)), 2 + 32 * part), 3 + 3 * dice(i, 6)).tint(SPORE[i % 2]).alpha(shown * Math.sin(part * Math.PI));
            }
        });
    }

    private static ModelEffect heartModel(double born, double end, double size) {
        return new ModelEffect("chloris_heart").time(born, end).scale(new double[]{born, 0.05}, new double[]{born + 0.12, size}, new double[]{Math.max(born + 0.13, end - 0.2), size}, new double[]{end, 0.02});
    }

    /** 큰 하트가 작은 하트를 끌고 날아가 터진다. */
    private void heart() {
        double fly = ChlorisSeed.HEART_TICKS / 20.0;
        Vec3 from = new Vec3(0, 26, -8), to = places.get(0);
        for (int i = 0; i < 5; i++) {
            int index = i;
            double born = i * 0.055;
            view.add(heartModel(born, fly + born * 0.4 + 0.02, i == 0 ? 1.05 : 0.5 - 0.05 * i)
                    .at(time -> Bits.mix(from, to, Effect.clamp((time - born) / fly)).add(index == 0 ? 0 : 3 * Math.cos(index * 3), 3 * Math.sin((time - born) * 14), 0))
                    .turn(time -> new Vec3(0, 22 * Math.sin(time * 8 + index), 10 * Math.sin(time * 11 + index))));
        }
        for (int i = 0; i < 9; i++) {
            double angle = i * CIRCLE / 9;
            view.add(heartModel(fly, fly + 0.85, 0.42)
                    .at(time -> to.add(around(angle, 30 * (1 - Math.pow(1 - (time - fly) / 0.85, 2)), 9 * (time - fly) + 8 * Math.cos(angle * 2))))
                    .turn(time -> new Vec3(0, -Math.toDegrees(angle), 0)));
        }
        scene.strokes(fly + 1.5, (strokes, time) -> {
            if (time < fly) strokes.light("bloom_glow", 0, Bits.mix(from, to, time / fly), 34).tint(0xFF4070).alpha(0.75);
            for (int i = 0; i < 16; i++) {
                double age = time - i * fly / 16, part = age / 0.6;
                if (part > 0 && part < 1) strokes.light("bloom_mote", i % 4, Bits.mix(from, to, i / 16.0).add(4 * Math.sin(i * 5), 4 * Math.cos(i * 3) - 8 * part, 0), 4).tint(0xFF9CC8).alpha(1 - part);
            }
            strokes.bloom(to, time - fly, 18, 0xFF80B8, 18, "bloom_petal", true);
        });
    }

    /** 홀려 있는 동안 머리 위의 하트가 두근거리고, 둘레에도 하트가 돈다. */
    private void charmed() {
        follow();
        double lasts = ChlorisSeed.CHARM_TICKS / 20.0;
        Entity source = scene.source;
        double head = source == null ? 36 : source.getBbHeight() * 16 + 12;
        view.add(heartModel(0, lasts, 0.85).at(time -> new Vec3(0, head + 1.5 * Math.sin(time * 5), 0)).turn(time -> new Vec3(0, time * 150, 0)));
        for (int i = 0; i < 5; i++) {
            double start = i * CIRCLE / 5;
            view.add(heartModel(0.05 * i, lasts, 0.4).at(time -> around(start + time * 2.6, 14, head * 0.55 + 5 * Math.sin(time * 3 + start * 2)))
                    .turn(time -> new Vec3(0, -Math.toDegrees(start + time * 2.6), 0)));
        }
        scene.strokes(lasts, (strokes, time) -> {
            double shown = ramp(0, 0.3, time) * (1 - ramp(lasts - 0.3, lasts, time));
            strokes.light("bloom_glow", 0, new Vec3(0, head, 0), 26).tint(0xFF3060).alpha(0.5 * shown * (0.7 + 0.3 * Math.sin(time * 14)));
            strokes.whirl(NONE, time, 14, 13, head, new int[]{0xFF9AD0, 0xFFE0F0}, shown);
        });
    }

    /** 해바라기에서 햇빛이 흘러와 클로리스를 비춘다. 빛은 클로리스를 따라다닌다. */
    private void sunlight() {
        follow();
        scene.strokes(2.4, (strokes, time) -> {
            double shown = ramp(0, 0.4, time) * (1 - ramp(1.7, 2.4, time));
            if (shown < 0.01) return;
            Vec3 sun = view.local(scene.show.places().get(0)).add(0, 40, 0);
            strokes.light("bloom_glow", 0, sun, 64).tint(0xFFD050).alpha(0.75 * shown);
            for (int i = 0; i < 3; i++) {
                double wide = (i == 1 ? 21 : 10) * shown;
                Vec3 place = new Vec3((i - 1) * 10, 48, (i % 2) * 5);
                strokes.plain("bloom_beam", 0, place, 1).lay(strokes.across(place).scale(wide), new Vec3(0, 52, 0)).tint(i == 1 ? 0xFFE27A : 0xFFF0B0).alpha((0.55 + 0.1 * Math.sin(time * 5 + i * 2)) * shown).bright();
            }
            strokes.groundLight("bloom_ring", 4, NONE, 66).tint(0xFFE070).alpha(0.7 * shown);
            strokes.groundLight("bloom_ring", time * 7 % 8, NONE, 70).tint(0xFFF0A0).alpha(0.45 * shown);
            for (int i = 0; i < 40; i++) {
                double part = (time * 0.9 + i / 40.0) % 1, angle = i * 2.4 + part * 7, spread = 1.5 + 5 * Math.sin(part * Math.PI);
                strokes.light("bloom_mote", i % 4, Bits.mix(sun, new Vec3(0, 24, 0), part).add(Math.sin(angle) * spread, 12 * Math.sin(part * Math.PI) + Math.cos(angle) * spread, 0), 4.2)
                        .tint(i % 3 == 0 ? 0xA8FF70 : 0xFFDC60).alpha(shown * Math.sin(part * Math.PI));
            }
            for (int i = 0; i < 8; i++) {
                double part = (time * 0.7 + i / 8.0) % 1;
                strokes.light("bloom_star", 2, around(i * 2.1, 19, 6 + 42 * part), 13).tint(0x8CFF9C).alpha(shown * Math.sin(part * Math.PI));
            }
        });
    }

    /** 땅이 갈라져 빛나다가 기둥이 솟으며 흙과 잎이 튄다. */
    private void pillars() {
        int light = scene.source instanceof ChlorisSeed seed && seed.isGrim() ? 0xFF9A50 : 0xB8FF80;
        scene.strokes(2.4, (strokes, time) -> {
            for (int i = 0; i < places.size(); i++) {
                Vec3 place = places.get(i);
                double born = (ChlorisCue.PILLAR_AT + i) / 20.0, age = time - born, gone = 1 - ramp(0.3, 1, age);
                if (gone > 0) {
                    strokes.ground("bloom_crack", 5 * Effect.clamp(time / born), place, 26).turn(i).tint(blend(light, 0xFFFFFF, 0.3)).alpha(gone);
                    strokes.light("bloom_glow", 0, place.add(0, 2, 0), 28).tint(light).alpha(0.7 * gone * Effect.clamp(time / born));
                }
                strokes.erupt(place, age, 14, light);
                strokes.bloom(place.add(0, 14, 0), age - 0.05, 16, light, 7, "bloom_leaf", false);
            }
        });
    }
}
