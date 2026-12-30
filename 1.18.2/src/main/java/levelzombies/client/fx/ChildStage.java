package levelzombies.client.fx;

import levelzombies.child.Act;
import levelzombies.child.Age;
import levelzombies.child.ChildCue.Look;
import levelzombies.child.Form;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/** 아기 클로리스의 장면에 나오는 이들: 아이와 주인, 그리고 적. 모두 움직이는 대로 따라간다. */
final class ChildStage {
    private static final int[][] COLORS = {
            {0xE03854, 0xF8687C, 0xB81C3C, 0xFFA4AC}, {0xFFD03C, 0xFFE468, 0xF4B020, 0xFFF0A0}, {0x64AC44, 0x8CCC5C, 0x448834, 0xA4825C},
            {0x4A3C58, 0x685476, 0xD8389C, 0x32283E}, {0xFC6878, 0xFFD848, 0x70D078, 0x74B8FC, 0xB88CF4, 0xFF9C48}, {0xCC1828, 0xF03C3C, 0x940C20, 0xFF8070}};
    private static final double[] SIZES = {0.42, 0.36, 0.57, 0.6, 0.47};
    private static final double[] HEADS = {9, 15, 20, 30, 33};
    /** 적이 없을 때 기술이 향하는 자리 */
    private static final Vec3 AHEAD = new Vec3(0, 0, -48);

    private record Foe(Effect.Place feet, Effect.Place body, Effect.Place head) {
    }

    final SceneView view;
    final Show show;
    final Look look;
    /** 모습의 빛깔 */
    final int[] colors;
    /** 모델 한 칸이 장면에서 몇 칸인가 */
    final double size;
    @Nullable
    private final Entity child;
    private final Effect.Place self;
    private final Effect.Place owner;
    private final List<Foe> foes = new ArrayList<>();
    /** 적들의 한가운데 */
    final Vec3 middle;

    ChildStage(SceneView view, Show show, @Nullable Entity source) {
        this.view = view;
        this.show = show;
        look = Look.of(show.seconds());
        child = source;
        colors = colors(look.form());
        size = size(look.age());
        self = source == null ? time -> Vec3.ZERO : view.on(source, 0);
        List<Vec3> places = show.places();
        Vec3 home = places.size() > 1 ? view.local(places.get(1)) : new Vec3(24, 0, 16);
        Entity master = places.isEmpty() ? null : entity(places.get(0));
        owner = master == null ? time -> home : view.on(master, 0);
        for (int i = 2; i + 1 < places.size(); i += 2) {
            Entity foe = entity(places.get(i));
            Vec3 at = view.local(places.get(i + 1));
            foes.add(foe == null ? still(at) : new Foe(view.on(foe, 0), view.on(foe, 0.5), view.on(foe, 1)));
        }
        if (foes.isEmpty()) middle = AHEAD;
        else {
            Vec3 sum = Vec3.ZERO;
            for (int i = 3; i < places.size(); i += 2) sum = sum.add(view.local(places.get(i)));
            middle = sum.scale(1.0 / foes.size());
        }
    }

    private static Foe still(Vec3 at) {
        return new Foe(time -> at, time -> at.add(0, 16, 0), time -> at.add(0, 32, 0));
    }

    @Nullable
    private static Entity entity(Vec3 id) {
        return Minecraft.getInstance().level.getEntity((int) id.x);
    }

    static int[] colors(Form form) {
        return COLORS[form.ordinal()];
    }

    static double size(Age age) {
        return SIZES[age.ordinal()];
    }

    String model() {
        return look.age() == Age.SPROUT ? look.fire() ? "child_totfire" : "child_tot" : look.age() == Age.BABY ? look.fire() ? "child_babyfire" : "child_baby" : "child_" + look.age().model + "_" + look.form().id();
    }

    /** 머리의 높이 */
    double tall() {
        return HEADS[look.age().ordinal()];
    }

    Vec3 self(double time) {
        return self.at(time);
    }

    Vec3 owner(double time) {
        return owner.at(time);
    }

    int count() {
        return foes.size();
    }

    private Foe foe(int index) {
        return foes.isEmpty() ? still(AHEAD) : foes.get(index % foes.size());
    }

    Vec3 feet(int index, double time) {
        return foe(index).feet.at(time);
    }

    Vec3 body(int index, double time) {
        return foe(index).body.at(time);
    }

    Vec3 head(int index, double time) {
        return foe(index).head.at(time);
    }

    /** 아이의 몸이 보는 각도 (라디안) */
    double yaw() {
        if (!(child instanceof LivingEntity body)) return 0;
        double turn = Math.toRadians(Mth.rotLerp(Minecraft.getInstance().getFrameTime(), body.yBodyRotO, body.yBodyRot));
        Vec3 from = show.origin();
        return Garden.facing(view.local(from.add(-Math.sin(turn), 0, Math.cos(turn))).subtract(view.local(from)));
    }

    /** 지난 틱에 아이가 움직인 거리 */
    Vec3 moved() {
        return child == null ? Vec3.ZERO : view.local(child.position()).subtract(view.local(new Vec3(child.xOld, child.yOld, child.zOld)));
    }

    Act act() {
        return look.act();
    }

    // ---- 그리는 것 ----

    /** 한 장면을 그리는 이펙트 */
    abstract static class Piece extends Posy {
        final ChildStage stage;
        final Look look;
        final int[] colors;
        final boolean fire;
        /** 지금 아이와 주인이 있는 자리, 아이가 보는 각도 */
        Vec3 me, own;
        double yaw;

        Piece(ChildStage stage, double to) {
            super(0, to);
            this.stage = stage;
            look = stage.look;
            colors = stage.colors;
            fire = look.fire();
        }

        @Override
        final void paint(double time) {
            me = stage.self(time);
            own = stage.owner(time);
            yaw = stage.yaw();
            draw(time);
        }

        abstract void draw(double a);

        /** 기술이 함께 노리는 적의 수 */
        int foes(int most) {
            return max(1, min(most, stage.count()));
        }

        Vec3 feet(int index, double a) {
            return stage.feet(index, a);
        }

        Vec3 body(int index, double a) {
            return stage.body(index, a);
        }

        Vec3 meUp(double high) {
            return up(me, high);
        }

        Vec3 ownUp(double high) {
            return up(own, high);
        }

        /** 맞은 자리의 번쩍임. 불꽃 새싹이면 불이 붙는다. */
        void struck(int index, double a, double age) {
            pop(body(index, a), age, 46, 0xFFE0D8);
            burn(fire, feet(index, a), age, a);
        }

        private static int max(int a, int b) {
            return Math.max(a, b);
        }

        private static int min(int a, int b) {
            return Math.min(a, b);
        }
    }
}
