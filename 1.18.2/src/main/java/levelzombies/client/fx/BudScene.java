package levelzombies.client.fx;

import levelzombies.client.mob.Flora;
import levelzombies.mob.Chloris;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.ChlorisScenes.blend;
import static levelzombies.client.fx.Garden.HOT;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.PINK;
import static levelzombies.client.fx.Garden.WARN;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;

/** 가시 꽃봉오리. 진짜 장미 봉오리가 몸을 감싸고, 남은 꽃잎이 곧 남은 방어막이다. 바닥의 꽃잎 울타리가 다 달아오르면 터진다. */
final class BudScene {
    private static final String MODEL = "wither_bud";
    /** 모델에 있는 꽃잎의 수. 더 많으면 같은 꽃잎을 돌려 가며 놓는다. */
    private static final int DRAWN = 5;
    /** 꽃잎이 가장 많을 때 웅크리는 초 */
    static final double LONGEST = Chloris.MAX_PETALS * Chloris.PETAL_TICKS / 20.0;
    /** 겉 꽃잎을 뺀 속 */
    private static final Flora.Change INSIDE = new Flora.Change("inside", bones -> bones.hide(name -> name.matches("p\\d")));
    private static final double SIZE = 0.5;
    private static final double TEAR = 1.4;

    private final ChlorisScenes scene;
    private final Chloris chloris;

    BudScene(ChlorisScenes scene) {
        this.scene = scene;
        chloris = scene.chloris;
    }

    void fill() {
        double wide = chloris.burstRange() * 32 + 6;
        double[] over = {-1};
        scene.garden(LONGEST + 1.6, (garden, time) -> {
            if (over[0] < 0 && time > 0.3 && !scene.is(Chloris.Action.GUARD)) over[0] = time;
            double age = over[0] < 0 ? -1 : time - over[0], full = Effect.clamp(time / seconds());
            int warm = blend(PINK, WARN, full);
            double shown = ramp(0.2, 0.8, time) * (1 - ramp(0, 0.25, age));
            garden.seal(NONE, wide * ramp(0.1, 0.8, time), full, warm, shown * (full > 0.75 ? 0.75 + 0.25 * Math.sin(time * 22) : 1), time * 0.12);
            garden.shade(NONE, 86, 0.6 * (1 - ramp(0.6, 1.4, age)));
            garden.haze(NONE, 30, warm, shown, 26, time, 34);
            bud(garden, time, age, full);
            for (int i = 0; i < chloris.petals(); i++) if (chloris.isTorn(i)) torn(garden, i, scene.sinceTorn(i));
            left(garden, shown);
        });
    }

    /** 웅크리는 초. 꽃잎의 수는 장면보다 조금 늦게 전해지므로 그때그때 묻는다. */
    private double seconds() {
        return chloris.duration(Chloris.Action.GUARD) / 20.0;
    }

    /** 몸이 향하는 쪽을 도는 라디안으로 바꾼 것 */
    private double turn() {
        return Math.toRadians(scene.show.yaw() - chloris.yBodyRot) + 0.2;
    }

    private void bud(Garden garden, double time, double age, double full) {
        boolean bursts = age >= 0;
        double left = 1 - ramp(0.9, 1.5, age), beat = bursts ? 1 : 1 + 0.035 * Math.pow(Math.max(0, Math.sin(time * (4 + 9 * full))), 6), hit = chloris.hurtTime > 0 ? chloris.hurtTime / 10.0 : 0;
        // 꽃잎이 다 뜯기면 터지지 않고 그대로 진다.
        if (bursts && chloris.action() != Chloris.Action.BURST) left *= 1 - ramp(0, 0.4, age);
        String clip = bursts ? "burst" : time < 1.2 ? "close" : "idle";
        double size = SIZE * beat * (1 + 0.06 * hit) * left, now = bursts ? age : time;
        boolean loops = clip.equals("idle");
        if (chloris.petals() <= DRAWN) {
            List<String> gone = IntStream.range(0, chloris.petals()).filter(chloris::isTorn).mapToObj(i -> "p" + i).toList();
            garden.prop(MODEL, clip, now, loops, NONE, 0, turn(), 0, size, Flora.Change.hiding(gone));
            return;
        }
        garden.prop(MODEL, clip, now, loops, NONE, 0, turn(), 0, size, INSIDE);
        for (int i = 0; i < chloris.petals(); i++) if (!chloris.isTorn(i)) garden.prop(MODEL, clip, now, loops, NONE, 0, turn() + spin(i), 0, size, only(i));
    }

    /** i번째 자리에 놓으려면 모델에 있는 꽃잎을 더 돌려야 하는 만큼 */
    private double spin(int petal) {
        return petal * CIRCLE / chloris.petals() - petal % DRAWN * CIRCLE / DRAWN;
    }

    private static Flora.Change only(int petal) {
        String name = "p" + petal % DRAWN;
        return new Flora.Change("only" + name, bones -> bones.hide(other -> other.matches("p\\d|i\\d|r\\d_0") && !other.equals(name)));
    }

    /** 뜯긴 꽃잎이 통째로 뒤집히며 떨어져 나간다. */
    private void torn(Garden garden, int petal, double age) {
        if (age > 1.7) return;
        double angle = turn() + petal * CIRCLE / chloris.petals();
        Vec3 way = new Vec3(-Math.sin(angle), 0, -Math.cos(angle));
        if (age < TEAR) {
            garden.prop(MODEL, null, 0, false, way.scale(34 * age).add(0, 26 * age - 42 * age * age, 0), -2.1 * age, turn() + spin(petal), 0, SIZE * (1 - ramp(0.9, TEAR, age)), only(petal));
        }
        Vec3 place = way.scale(14).add(0, 24, 0);
        garden.petals(place, age, 16, 26, petal);
        garden.sparks(place, age, 16, 26, HOT, petal * 3);
        if (age < 0.5) garden.light("w_burst", Math.min(6, age * 12), place, 34).tint(HOT).alpha(1 - ramp(0.2, 0.5, age));
    }

    /** 봉오리 위에 핀 불빛 다섯. 남은 꽃잎 수를 보여 준다. */
    private void left(Garden garden, double shown) {
        Vec3 across = garden.across(new Vec3(0, 62, 0));
        for (int i = 0; i < chloris.petals(); i++) {
            double gone = chloris.isTorn(i) ? ramp(0, 0.3, scene.sinceTorn(i)) : 0;
            garden.plain("w_petal", 0, across.scale((i - (chloris.petals() - 1) / 2.0) * 9).add(0, 66 - 8 * gone, 0), 11 * shown).alpha(1 - gone).turn(-(i - (chloris.petals() - 1) / 2.0) * 0.25).bright();
        }
    }

    /** 못 뜯은 봉오리가 터지며 가시덩굴이 여덟 갈래로 뻗는다. */
    static void burst(ChlorisScenes scene) {
        double reach = scene.chloris == null ? 100 : scene.chloris.burstRange() * 16;
        scene.garden(2.9, (garden, time) -> {
            garden.glow(new Vec3(0, 30, 0), 190, PINK, 0.9 * (1 - ramp(0, 0.5, time)));
            for (int i = 0; i < 3; i++) garden.shock(NONE, time - i * 0.12, reach * 2 - 14 - i * 30, i == 0 ? HOT : PINK, 0.7);
            garden.petals(new Vec3(0, 26, 0), time, 90, 92, 4);
            double left = 1 - ramp(2, 2.8, time);
            for (int i = 0; i < 8; i++) {
                double angle = i * CIRCLE / 8;
                List<Vec3> vine = new ArrayList<>();
                for (int j = 0; j <= 12; j++) vine.add(garden.land(around(angle + 0.12 * Math.sin(j * 1.1 + i), Mth.lerp(j / 12.0, 8, reach - 12), 0)).add(0, 1.6 + 2.5 * Math.abs(Math.sin(j * 1.3)), 0));
                garden.vine(vine, ramp(0.05, 0.85, time), 5.4 * left, 0.7);
            }
        });
    }
}
