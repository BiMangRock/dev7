package levelzombies.client.fx;

import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisBriar;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.ChlorisScenes.WARNING;
import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 시든 클로리스의 장면. 길이는 1/16블록, 앞은 -Z다. */
final class ChlorisWitheredScenes {
    private static final Vec3 NONE = Vec3.ZERO;
    private static final int THORN = 0xFF4A88;
    private static final int VENOM = 0xB050FF;
    private static final int EMBER = 0xFF7A20;
    /** 포자 돌풍의 가루와 색. places와 같은 순서다. */
    private static final String[] POWDERS = {"bloom_mirage", "bloom_ember", "bloom_tickle"};
    private static final int[] POWDER_COLORS = {0xB868FF, 0xFF8838, 0xFFDC60};
    private static final double LINE_WIDE = 9;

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
            case PRICKLE -> prickle();
            case CAGE -> cage();
            case VENOM -> venom();
            case SPIKE -> spike();
            case LEECH -> leech();
            case GUST -> gust();
            case SCRATCH -> scratch();
            case BLAZE -> blaze();
            default -> new ChlorisAshenScenes(scene).fill(cue);
        }
    }

    private boolean isIn(Chloris.Action action) {
        return scene.chloris != null && scene.chloris.isAlive() && scene.chloris.action() == action;
    }

    // ---- 돌진 ----

    /** 달려들 줄이 앞에서부터 붉게 차오르고, 지나가면 사라진다. */
    private void line() {
        double aim = ChlorisCue.CHARGE_AIM / 20.0;
        int count = places.size() - 1;
        Vec3[] left = new Vec3[count + 1], right = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            Vec3 way = places.get(Math.min(count, i + 1)).subtract(places.get(Math.max(0, i - 1))).multiply(1, 0, 1).normalize();
            left[i] = places.get(i).add(-way.z * LINE_WIDE, 0.7, way.x * LINE_WIDE);
            right[i] = places.get(i).add(way.z * LINE_WIDE, 0.7, -way.x * LINE_WIDE);
        }
        scene.strokes(aim + 0.6, (strokes, time) -> {
            double shown = ramp(0, 0.12, time) * (1 - ramp(aim + 0.1, aim + 0.55, time)), filled = ramp(0, aim * 0.75, time) * count;
            for (int i = 0; i < filled; i++) {
                double part = Math.min(1, filled - i);
                Vec3[] near = {left[i], right[i]}, far = {Bits.mix(left[i], left[i + 1], part), Bits.mix(right[i], right[i + 1], part)};
                strokes.band("bloom_beam", near, far, WARNING, (0.8 + 0.2 * Math.sin(time * 22)) * shown);
            }
            for (int i = 0; i <= count; i += 2) {
                if (i > filled) break;
                strokes.groundLight("bloom_glow", 0, places.get(i), 26).tint(WARNING).alpha(0.5 * shown);
            }
        });
    }

    // ---- 가시 ----

    /** 가시 하나가 떨어져 박히며 작은 가시가 솟고, 다시 땅이 갈라지며 큰 가시가 자란다. */
    private void prickle() {
        boolean grows = scene.source instanceof ChlorisBriar briar && briar.grows();
        double landed = 0.3, cracked = ChlorisBriar.CRACK_AT / 20.0, grown = ChlorisBriar.REGROW_AT / 20.0;
        view.add(new ModelEffect("chloris_thorn").scale(new double[]{0, 0.6}).time(0, landed).turn(time -> new Vec3(-90, 0, 0)).at(time -> new Vec3(0, 26 * (1 - time * time / landed / landed) + 2, 0)));
        scene.strokes(grows ? grown + 1.4 : landed + 1.4, (strokes, time) -> {
            strokes.erupt(NONE, time - landed, 7, THORN);
            if (!grows || time < cracked) return;
            double open = ramp(cracked, grown, time), gone = 1 - ramp(grown + 0.4, grown + 1.2, time);
            strokes.ground("bloom_crack", open * 4.9, NONE, 30).alpha(gone);
            strokes.groundLight("bloom_glow", 0, NONE, 40).tint(0xFF4080).alpha(gone * open * (0.65 + 0.25 * Math.sin(time * 16)));
            strokes.erupt(NONE, time - grown, 15, THORN);
        });
    }

    /** 땅이 분홍으로 갈라지며 솟을 자리를 알리고, 뿌리가 솟을 때 흙이 튄다. */
    private void cage() {
        double risen = ChlorisBriar.CAGE_AT / 20.0;
        scene.strokes(risen + 1.4, (strokes, time) -> {
            double open = ramp(0, risen * 0.8, time), gone = 1 - ramp(risen + 0.2, risen + 1.1, time);
            for (int i = 0; i < 5; i++) {
                Vec3 place = i == 0 ? NONE : around(i * CIRCLE / 4, 13, 0);
                strokes.ground("bloom_crack", Math.max(0, open * 6 - (i == 0 ? 0 : 1.4)), place, 28).turn(i * 1.7).alpha(gone);
            }
            strokes.groundLight("bloom_glow", 0, NONE, 74 * open).tint(0xFF3C90).alpha(gone * (0.6 + 0.3 * Math.sin(time * 18)));
            strokes.ground("bloom_zone", 0, NONE, 40).tint(WARNING).alpha(0.9 * ramp(0, 0.15, time) * (1 - ramp(risen, risen + 0.3, time)));
            strokes.erupt(NONE, time - risen, 20, 0xFF5CA0);
            strokes.bloom(new Vec3(0, 14, 0), time - risen, 24, 0xFF5CA0, 16, "bloom_leaf", false);
        });
    }

    // ---- 검은 하늘 꽃 ----

    private static double fallen(double time) {
        double part = Effect.clamp(time * 20 / ChlorisBriar.FALL_TICKS);
        return (ChlorisBriar.SKY_ABOVE - 1) * 16 * (1 - part * part);
    }

    /** 떨어질 자리의 고리가 좁혀 들고, 방울이 꼬리를 끌며 떨어져 튄다. */
    private void venom() {
        double landed = ChlorisBriar.FALL_TICKS / 20.0;
        scene.strokes(landed + 2, (strokes, time) -> {
            if (time < landed) {
                double high = fallen(time);
                target(strokes, time / landed, 0xD060FF);
                strokes.light("bloom_glow", 0, new Vec3(0, high + 3, 0), 28).tint(VENOM).alpha(0.7);
                for (int i = 1; i < 9; i++) {
                    strokes.plain("bloom_mote", i < 4 ? 0 : 1, new Vec3(Math.sin(i * 3) * 1.4, high + 4 + i * 3.6, Math.cos(i * 5) * 1.2), 8 - i * 0.7).tint(i % 3 == 0 ? 0xE8B8FF : 0xA048F0).alpha(1 - i / 10.0).bright();
                }
                return;
            }
            double age = time - landed;
            strokes.ground("bloom_puddle", age < 0.25 ? age * 14 : 4 + (int) (age * 3) % 2, NONE, 28).alpha(1 - ramp(1.2, 2, age));
            if (age > 0.55) return;
            strokes.plain("bloom_splash", age / 0.55 * 6.9, new Vec3(0, 9, 0), 28);
            strokes.light("bloom_glow", 0, new Vec3(0, 4, 0), 42).tint(VENOM).alpha(0.8 * (1 - age / 0.55));
            strokes.groundLight("bloom_ring", age * 14, NONE, 38 * ramp(-0.1, 0.5, age)).tint(0xC880FF).alpha(1 - age / 0.55);
        });
    }

    private void spike() {
        double landed = ChlorisBriar.FALL_TICKS / 20.0;
        scene.strokes(landed + 1.3, (strokes, time) -> {
            if (time >= landed) {
                strokes.erupt(NONE, time - landed, 11, THORN);
                return;
            }
            target(strokes, time / landed, WARNING);
            double high = fallen(time);
            Vec3[] left = {new Vec3(-1.6, high + 8, 0), new Vec3(0, high + 40, 0)}, right = {new Vec3(1.6, high + 8, 0), new Vec3(0, high + 40, 0)};
            strokes.band("bloom_streak", left, right, 0xFF80B0, 0.7);
        });
    }

    private static void target(Strokes strokes, double part, int color) {
        strokes.ground("bloom_zone", 0, NONE, 38).tint(color).alpha(0.75 * ramp(0, 0.2, part));
        strokes.groundLight("bloom_ring", 5, NONE, 38 * (1.7 - part)).tint(color).alpha(part);
    }

    // ---- 뿌리 착취 ----

    /** 이어진 식물마다 빛 알갱이가 뿌리를 타고 흘러들고, 몸이 붉게 고동친다. */
    private void leech() {
        view.follow(scene.source == null ? -1 : scene.source.getId());
        scene.strokes(Chloris.Action.DRAIN.ticks / 20.0, (strokes, time) -> {
            if (!isIn(Chloris.Action.DRAIN)) return;
            double shown = ramp(0.2, 0.9, time);
            Vec3 heart = new Vec3(0, 24, 0);
            strokes.light("bloom_glow", 0, heart, 62).tint(0xFF2C70).alpha(shown * (0.45 + 0.15 * Math.sin(time * 7)));
            strokes.groundLight("bloom_ring", 5, NONE, 56 + 5 * Math.sin(time * 5)).tint(0xFF3C7C).alpha(0.6 * shown);
            float partial = Minecraft.getInstance().getFrameTime();
            for (ChlorisSeed seed : scene.chloris.level.getEntitiesOfClass(ChlorisSeed.class, scene.chloris.getBoundingBox().inflate(26), other -> other.isAlive() && other.isLinked())) {
                Vec3 from = view.local(seed.getPosition(partial)).add(0, 4, 0);
                strokes.groundLight("bloom_ring", 4, from.add(0, -4, 0), 26).tint(VENOM).alpha(0.7 * shown);
                for (int i = 0; i < 12; i++) {
                    double part = (time * 0.55 + i / 12.0) % 1, angle = i * 2.4 + part * 9, bow = Math.sin(part * Math.PI);
                    Vec3 place = Bits.mix(from, heart, part).add(Math.sin(angle) * 5 * bow, 13 * bow + Math.cos(angle) * 5 * bow, 0);
                    strokes.light("bloom_mote", i % 4, place, 4.4).tint(i % 3 == 0 ? 0xA0FF90 : 0xFF5C98).alpha(shown * bow);
                    if (i % 3 == 0) strokes.light("bloom_glow", 0, place, 15).tint(0xFF3C7C).alpha(0.6 * shown * bow);
                }
            }
        });
    }

    // ---- 포자 돌풍 ----

    /** 고리를 셋으로 나눈 가루가 소용돌이 팔처럼 휘며 밀려 나간다. */
    private void gust() {
        double begun = ChlorisCue.GUST_AT / 20.0, lasts = ChlorisCue.GUST_TICKS / 20.0;
        scene.strokes(begun + lasts + 1.5, (strokes, time) -> {
            double age = time - begun, reach = ChlorisCue.gustReach(age) * 16, shown = ramp(-0.1, 0.35, age) * (1 - ramp(lasts, lasts + 1.3, age));
            // 물러날 범위를 먼저 보여 준다.
            strokes.ground("bloom_zone", 0, NONE, ChlorisCue.GUST_RANGE * 32).tint(WARNING).alpha(0.6 * ramp(0, 0.3, time) * (1 - ramp(lasts, lasts + 0.4, age)));
            if (shown < 0.01) return;
            for (int third = 0; third < 3; third++) {
                double middle = Math.atan2(places.get(third).x, -places.get(third).z);
                edge(strokes, middle, reach, POWDER_COLORS[third], shown);
                for (int i = 0; i < 34; i++) {
                    // 앞쪽 가루는 짙고, 지나간 자리에는 옅게 남는다.
                    double part = (dice(i, 5 + third) + age * 0.16) % 1, near = Math.sqrt(part);
                    double angle = middle + (dice(i, 11 + third) - 0.5) * CIRCLE / 3.25 + 0.14 * Math.sin(age * 2 + i);
                    double size = 22 + 12 * near, high = 7 + 13 * dice(i, 17) + 2 * Math.sin(age * 3 + i);
                    strokes.plain(POWDERS[third] + i % 3, 1 + 7 * Effect.clamp(age / (lasts + 1.2)) + dice(i, 3), around(angle, reach * (0.18 + 0.82 * near), high), size)
                            .turn(age * 0.9 + i).alpha(shown * (0.35 + 0.55 * near) * Math.min(1, Math.min(part, 1 - part) * 9));
                }
                for (int i = 0; i < 14; i++) {
                    double part = (time * 0.7 + dice(i, 31)) % 1, angle = middle + (dice(i, 33) - 0.5) * CIRCLE / 3.3;
                    strokes.light("bloom_mote", i % 4, around(angle, reach * (0.3 + 0.7 * dice(i, 34)), 3 + 30 * part), 4).tint(POWDER_COLORS[third]).alpha(shown * Math.sin(part * Math.PI));
                }
            }
            // 바람이 몸에서 사방으로 휘감아 나간다.
            for (int i = 0; i < 9; i++) {
                double far = reach * (0.35 + 0.6 * dice(i, 1)), from = i * 0.7 + time * 3.4, high = 5 + 24 * dice(i, 2);
                int count = 14;
                Vec3[] above = new Vec3[count + 1], below = new Vec3[count + 1];
                for (int j = 0; j <= count; j++) {
                    double angle = from - 1.1 + j * 0.085, half = 1.5 * j / count;
                    above[j] = around(-angle, far, high + j * 0.2 + half);
                    below[j] = around(-angle, far, high + j * 0.2 - half);
                }
                strokes.band("bloom_streak", above, below, 0xFFF4FF, 0.55 * shown);
            }
        });
    }

    /** 가루가 지금 닿은 곳을 바닥에 색으로 그린다. */
    private static void edge(Strokes strokes, double middle, double reach, int color, double alpha) {
        int count = 12;
        Vec3[] outer = new Vec3[count + 1], inner = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            double angle = middle + (i / (double) count - 0.5) * CIRCLE / 3;
            outer[i] = around(angle, reach + 3, 0.8);
            inner[i] = around(angle, reach - 6, 0.8);
        }
        strokes.band("bloom_beam", outer, inner, color, 0.95 * alpha);
    }

    // ---- 불타는 돌진 ----

    /** 뿌리가 땅을 긁어 불꽃이 뒤로 튀고, 달리는 동안에는 불꽃이 몸을 감싼다. */
    private void scratch() {
        view.follow(scene.source == null ? -1 : scene.source.getId());
        double run = (ChlorisCue.BURN_AT - 2) / 20.0;
        double[] over = {-1};
        scene.strokes(3.2, (strokes, time) -> {
            if (over[0] < 0 && time > 0.3 && !isIn(Chloris.Action.BURN)) over[0] = time;
            double shown = ramp(0, 0.2, time) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.35, time - over[0]));
            if (shown < 0.01) return;
            boolean runs = time > run;
            strokes.light("bloom_glow", 0, new Vec3(0, 10, 0), runs ? 84 : 34 + 30 * time).tint(0xFF7020).alpha(0.65 * shown);
            for (int i = 0; i < (runs ? 26 : 20); i++) {
                double turn = time * (2.6 + dice(i, 7)) + dice(i, 8), part = turn % 1;
                double side = (dice(i, 9 + (int) turn) - 0.5) * 26, high = 1 + 34 * part * (1 - part) * dice(i, 10) + (runs ? 10 * dice(i, 12) : 0);
                Vec3 place = new Vec3(side * (0.4 + part), high, 6 + 34 * part);
                strokes.light("bloom_mote", 2 + i % 2, place, 3.6 * (1 - part) + 1.4).tint(i % 3 == 0 ? 0xFFF0B0 : 0xFFA038).alpha(shown * (1 - part * part));
            }
            for (int i = 0; i < (runs ? 9 : 4); i++) {
                double angle = i * 0.9, size = (runs ? 11 : 6) * (0.85 + 0.2 * Math.sin(time * 19 + i * 2));
                flame(strokes, time + i * 0.13, new Vec3(11 * Math.sin(angle), 0, 3 + 7 * Math.cos(angle)), size, shown);
            }
        });
    }

    /** 땅에서 타오르는 불꽃. 카메라 쪽으로 서 있다. */
    static void flame(Strokes strokes, double time, Vec3 ground, double size, double alpha) {
        Vec3 place = ground.add(0, size * 0.95, 0);
        strokes.plain("bloom_flame", (time * 12) % 8, place, 1).lay(strokes.across(place).scale(size * 0.62), new Vec3(0, size, 0)).alpha(alpha).bright();
    }

    /** 지나간 자리에 남은 불. 연기를 올리며 3초 동안 탄다. */
    private void blaze() {
        double lasts = 3, seed = dice(scene.show.origin().x, scene.show.origin().z) * 8;
        scene.strokes(lasts + 0.2, (strokes, time) -> {
            double lit = ramp(0, 0.2, time) * (1 - ramp(lasts - 0.7, lasts, time));
            strokes.ground("bloom_scorch", 0, NONE, 34 * ramp(-0.05, 0.3, time)).turn(seed).alpha(0.75 * (1 - ramp(lasts - 0.3, lasts + 0.2, time)));
            strokes.light("bloom_glow", 0, new Vec3(0, 5, 0), 44).tint(EMBER).alpha(0.4 * lit * (0.85 + 0.15 * Math.sin(time * 21 + seed)));
            for (int i = 0; i < 5; i++) {
                double angle = seed + i * CIRCLE / 4, far = i == 0 ? 0 : 9;
                flame(strokes, time + dice(i, seed), around(angle, far, 0), (i == 0 ? 11 : 7.5) * lit * (0.85 + 0.2 * Math.sin(time * 9 + i * 2 + seed)), lit);
            }
            for (int i = 0; i < 3; i++) {
                double part = (time * 1.1 + dice(i, seed)) % 1;
                strokes.light("bloom_mote", 2, new Vec3(10 * (dice(i, seed + 3) - 0.5) + 3 * Math.sin(part * 8 + i), 5 + 24 * part, 10 * (dice(i, seed + 5) - 0.5)), 2.6).tint(0xFF9C34).alpha(lit * (1 - part));
            }
            double part = (time * 0.7 + seed) % 1;
            strokes.plain("bloom_smoke" + (int) seed % 3, 3 + part * 6.9, new Vec3(0, 14 + 22 * part, 0), 19).alpha(0.45 * lit * ramp(0, 0.2, part));
        });
    }
}
