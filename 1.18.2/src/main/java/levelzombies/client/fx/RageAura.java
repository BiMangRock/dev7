package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisMirage;
import levelzombies.mob.HardChloris;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 화난 클로리스를 감싸는 핏빛 기운과 꽃잎, 시든 나비, 재, 광폭화한 동안의 붉은 하늘 */
final class RageAura {
    private static final double RANGE = 64;
    /** 하늘이 붉은 정도와 다 물들기까지의 초 */
    private static final double SKY = 0.13, SKY_FADE = 1.5;
    private static final int SKY_COLOR = 0x8A1018;
    /** 화나기만 한 동안의 기운 */
    private static final double ANGRY = 0.35;
    private static final Map<Integer, SceneView> SHOWN = new HashMap<>();

    /** 모습마다의 기운 색 둘: 이지, 여신, 시든, 각성 */
    private static final int[][] TINTS = {{0xFF3050, 0xFFA0B0}, {0xFF4030, 0xFFD870}, {0xB0CCF0, 0xFFFFFF}, {0x9C1420, 0xF0ECE6}};

    private RageAura() {
    }

    static void clear() {
        SHOWN.clear();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null || viewer.tickCount % 5 != 0) return;
        List<Chloris> angry = game.level.getEntitiesOfClass(Chloris.class, new AABB(viewer.position(), viewer.position()).inflate(RANGE), RageAura::isAngry);
        for (Chloris chloris : angry) if (!SHOWN.containsKey(chloris.getId())) SHOWN.put(chloris.getId(), EffectScreen.add(create(chloris)));
        SHOWN.entrySet().removeIf(entry -> {
            if (angry.stream().anyMatch(chloris -> chloris.getId() == entry.getKey())) return false;
            EffectScreen.remove(entry.getValue());
            return true;
        });
    }

    private static boolean isAngry(Chloris chloris) {
        return chloris.temper() != Chloris.Temper.CALM && chloris.isAlive() && !(chloris instanceof ChlorisMirage);
    }

    private static SceneView create(Chloris chloris) {
        SceneView view = new SceneView(new Spot(chloris.position(), 0, 1), chloris.position(), chloris.getId(), false, EffectScreen.now()).follow(chloris.getId()).forever();
        double[] raged = {-1};
        return view.add(new Garden(0, Double.MAX_VALUE, (garden, time) -> {
            if (!isAngry(chloris)) return;
            boolean raging = chloris.isRaging();
            if (raging && raged[0] < 0) raged[0] = time;
            double strength = raging ? ANGRY + (1 - ANGRY) * ramp(0, 1.5, time - raged[0]) : ANGRY;
            if (raging) SkyView.hold((float) (SKY * ramp(0, SKY_FADE, time - raged[0])), SKY_COLOR);
            Vec3 at = view.local(SceneView.position(chloris, Minecraft.getInstance().getFrameTime()));
            int form = form(chloris);
            glow(garden, at, time, strength, form);
            if (form == 2) moths(garden, at, time, raging ? 12 : 5);
            if (form == 3) ashes(garden, at, time, strength);
        }));
    }

    private static int form(Chloris chloris) {
        return chloris.isAshen() ? 3 : chloris.isWithered() ? 2 : chloris instanceof HardChloris ? 1 : 0;
    }

    private static void glow(Garden garden, Vec3 at, double time, double strength, int form) {
        int[] tints = TINTS[form];
        garden.light(GLOW, 0, at.add(0, 28, 0), 190).tint(tints[0]).alpha(0.09 * strength);
        int count = (int) Math.round(26 * strength);
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(time * (0.3 + 0.3 * dice(i, 1)) + dice(i, 2), 1), angle = i * 2.4 + time * 1.3, far = 16 + 26 * dice(i, 3), shown = Math.sin(part * Math.PI);
            garden.light("bloom_mote", i % 4, at.add(Math.sin(angle) * far, -6 + 68 * part, Math.cos(angle) * far), 3.6 * (1 - part) + 0.8).tint(tints[i % 3 == 0 ? 1 : 0]).alpha(shown);
            if (i % 2 == 0 || form > 1) continue;
            Wilts.petal(garden, i, at.add(Math.sin(angle + 2) * far * 1.6, 52 - 66 * part, Math.cos(angle + 2) * far * 1.6), time * 2 + i, i, time + i, 0.62 * shown, RageScenes.BLOODY[i % 4]);
        }
    }

    /** 둘레를 따라다니는 시든 나비 */
    private static void moths(Garden garden, Vec3 at, double time, int count) {
        for (int i = 0; i < count; i++) {
            Vec3 place = flight(i, count, time), way = flight(i, count, time + 0.08).subtract(place);
            garden.moth(at.add(place), way, i, time, (0.55 + 0.25 * dice(i, 7)) * ramp(14, 56, at.add(place).distanceTo(garden.eye())), false);
            if (i % 2 == 1) garden.light("bloom_mote", i % 4, at.add(place).add(0, -4, 0), 3).tint(TINTS[2][0]).alpha(0.6);
        }
    }

    private static Vec3 flight(int index, int count, double time) {
        double angle = index * CIRCLE / count * 1.6 + time * (0.9 + 0.3 * dice(index, 4)), far = 34 + 22 * dice(index, 5) + 6 * Math.sin(time * 1.3 + index);
        return new Vec3(Math.sin(angle) * far, 10 + 56 * dice(index, 6) + 6 * Math.sin(time * 2.3 + index * 2), Math.cos(angle) * far);
    }

    /** 바람에 실려 떨어지는 재 */
    private static void ashes(Garden garden, Vec3 at, double time, double strength) {
        for (int i = 0; i < 26 * strength; i++) {
            if (!Quality.keeps(i)) continue;
            double part = wrap(time * 0.16 + dice(i, 8), 1), angle = i * 2.4 + part * 2;
            Vec3 place = at.add(Math.sin(angle) * (18 + 60 * dice(i, 9)), 84 - 96 * part, Math.cos(angle) * 26 + 6 * Math.sin(time + i));
            garden.ribbon("w_slash", List.of(place, place.add(1.6 + dice(i, 3), 0.5 * Math.sin(time * 3 + i), 0.6)), along -> 1.5, i % 3 == 0 ? 0x4C4440 : 0x8C8480, 0.8 * Math.sin(part * Math.PI), false);
        }
    }
}
