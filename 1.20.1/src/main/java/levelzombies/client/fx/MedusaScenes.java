package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.look.Grips;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.Medusa;
import levelzombies.mob.Medusa.Action;
import levelzombies.mob.MedusaCue;
import levelzombies.mob.MedusaForm;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BooleanSupplier;

import static levelzombies.client.fx.MedusaShapes.*;
import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.bump;
import static levelzombies.client.fx.Sculptor.dice;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.ramp;
import static levelzombies.client.fx.Sculptor.wrap;

/** 메두사와 돌 병사의 장면. 도안 페이지에서 옮겼다. 길이는 1/16블록, 시간은 초, 앞은 -Z다. */
final class MedusaScenes {
    /** 시선이 닿는 부채꼴의 절반 각도 */
    private static final double HALF = Math.toRadians(32);
    private static final double REACH = Medusa.GAZE_RANGE * 16;
    /** 기둥 둘레의 흙이 남아 있을 수 있는 가장 긴 시간 */
    private static final double LONG = 600;

    private final SceneView view;
    private final Show show;
    private final Entity source;
    private final MedusaCue cue;
    private final List<Vec3> places;
    private final Hue hue;

    MedusaScenes(SceneView view, Show show, Entity source) {
        this.view = view;
        this.show = show;
        this.source = source;
        cue = MedusaCue.values()[(int) show.number()];
        places = show.places().stream().map(view::local).toList();
        hue = source instanceof HardMedusa hard ? Hue.of(hard.form()) : source instanceof Medusa medusa && medusa.getClass() != Medusa.class ? Hue.VIOLET : Hue.GREEN;
    }

    void fill() {
        switch (cue) {
            case GAZE_READY -> gazeReady();
            case GAZE -> gaze();
            case SLOUGH -> slough(MedusaForm.values()[(int) show.seconds()]);
            case SPLIT -> split();
            case SINK -> sink();
            case EMERGE -> emerge();
            case SHADOW_EYES -> shadowEyes();
            case VANISH -> vanish();
            case CHARGE -> charge();
            case BEAM -> beam();
            case EGGS -> eggs();
            case SPIT -> spit();
            case POOLS -> pools();
            case BRAID -> {
                if (source instanceof Medusa medusa) view.add(new GiantSnake(view, show).braid(medusa));
            }
            case TUNNEL -> tunnel();
            case GIANT_RISE -> view.add(new GiantSnake(view, show).rise());
            case GIANT_STRIKE -> view.add(new GiantSnake(view, show).strike());
            case CRACKS -> cracks();
            case CALL -> call();
            case CRUMBLE -> crumble();
            case REVIVED -> revived();
            case DENIED -> denied();
            case PARRY -> parry();
            case PILLAR_BREAK -> pillarBreak();
            case EGG_BREAK -> eggBreak();
            case EGG_HATCH -> eggHatch();
        }
    }

    // ---- 놓기 ----

    /** 장면의 자리에 놓는다. */
    private void at(double from, double to, Sculptor.Scene scene) {
        view.add(new Sculptor(from, to, scene));
    }

    /** 메두사의 몸을 따라다닌다. */
    private void on(double to, Sculptor.Scene scene) {
        if (source instanceof LivingEntity body) view.add(new Sculptor(0, to, scene).on(body));
    }

    /** 메두사가 지금 보는 쪽으로 이만큼 앞의 땅 */
    private Vec3 ahead(double far) {
        return source instanceof LivingEntity body ? view.local(new Spot(body.position(), body.yBodyRot, 1).toWorld(new Vec3(0, 0, -far))) : new Vec3(0, 0, -far);
    }

    private boolean does(Action... actions) {
        if (!(source instanceof Medusa medusa) || !medusa.isAlive()) return false;
        for (Action action : actions) if (medusa.action() == action) return true;
        return false;
    }

    /** 몸을 따라다니는 장면에서 본, 지금 자세의 한 점. rest는 가만히 선 모델에서의 자리다. */
    static Vec3 grip(Entity body, String bone, double x, double y, double z) {
        Vec3 rest = new Vec3(x, y, z);
        return Grips.of(body.getId(), bone, rest, rest).scale(0.5);
    }

    private Vec3[] eyes() {
        return hue == Hue.GREEN ? new Vec3[]{grip(source, "head", -3.8, 66.5, -8.5), grip(source, "head", 3.8, 66.5, -8.5)}
                : new Vec3[]{grip(source, "head", -4, 73, -10), grip(source, "head", 4, 73, -10)};
    }

    private static void flash(Sculptor stage, Vec3 at, double age, double size, int color, double life) {
        if (age >= 0 && age < life) stage.light(Sculptor.GLOW, 0, at, size).tint(color).alpha(0.9 * (1 - age / life));
    }

    // ---- 석화의 시선 ----

    /** 부채꼴 안의 먼지와 잔돌이 떠올라 메두사 쪽으로 끌려간다. */
    private void gazeReady() {
        double[] ended = {-1};
        on(4.6, (stage, time) -> {
            if (ended[0] < 0 && time > 0.3 && !does(Action.GAZE_READY, Action.SHUT)) ended[0] = time;
            double left = ended[0] < 0 ? 1 : 1 - ramp(0, 0.4, time - ended[0]), k = ramp(0.2, 1.2, time) * left;
            if (k <= 0) return;
            stage.soil(ground -> {
                for (int i = 0; i < 90; i++) {
                    if (!Quality.keeps(i)) continue;
                    double a = (dice(i, 1) - 0.5) * 2 * HALF, u = wrap(dice(i, 2) - time * (0.05 + 0.06 * dice(i, 3)), 1), far = 18 + 190 * u;
                    double high = (2 + 15 * dice(i, 4) + 2 * Math.sin(time * 3 + i)) * k, size = (0.9 + 1.5 * dice(i, 5)) * k * Math.sin(Math.min(1, u * 6) * Math.PI / 2);
                    if (i % 3 > 0) glow(ground, around(a, far, high), time * 2 + i, i, time + i, size, size, size, hue.main[i % 3]);
                    else solid(ground, around(a, far, high * 0.7), time + i, i, time, size * 1.3, size, size * 1.2, GREY[i % 4]);
                }
            });
            // 눈을 감고 속일 때는 눈이 빛나지 않는다.
            if (!does(Action.SHUT)) for (Vec3 eye : eyes()) stage.light(Sculptor.GLOW, 0, eye, 16 * ramp(0.5, 1.8, time) * left * (0.6 + 0.3 * Math.sin(time * 18))).tint(hue.eye).alpha(0.85);
        });
    }

    /** 두 눈에서 빛줄기가 벌어져 앞으로 흘러간다. 돌이 되는 땅은 진짜 블록이 바뀐다. */
    private void gaze() {
        on(2.4, (stage, time) -> {
            double far = REACH * (1 - Math.pow(1 - Sculptor.lin(0, 1.1, time), 2)), live = (1 - ramp(1.95, 2.2, time)) * ramp(0, 0.08, time);
            if (time > 0.2 && !does(Action.GAZE)) live = 0;
            if (live < 0.01) return;
            Vec3[] eyes = eyes();
            for (Vec3 eye : eyes) stage.light(Sculptor.GLOW, 0, eye, 21 * live).tint(hue.eye).alpha(0.85);
            double shown = live;
            stage.air(air -> {
                for (int i = 0; i < 18; i++) {
                    Vec3 eye = eyes[i % 2];
                    double a = (dice(i, 12) - 0.5) * 2 * HALF * 0.92, length = far * (0.8 + 0.2 * dice(i, 13));
                    Vec3 way = new Vec3(Math.sin(a) * length, (dice(i, 14) - 0.5) * 26 - 22, -Math.cos(a) * length).normalize();
                    double wide = (0.5 + 0.8 * dice(i, 15)) * shown * (0.7 + 0.3 * Math.sin(time * 24 + i));
                    ray(air, eye.add(way.scale(length / 2)), way, wide, length, i % 4 > 0 ? hue.ray[0] : hue.ray[1]);
                    for (int j = 0; j < 3; j++) {
                        double u = wrap(time * 1.5 + dice(i, 20 + j), 1), size = (0.7 + 1.1 * dice(i, j + 30)) * shown;
                        if (u * 190 < length) glow(air, eye.add(way.scale(8 + u * 185)), time * 5, i + j, time * 8, size, size, size, hue.bit[j % 3]);
                    }
                }
            });
        });
        // 빛이 지나가는 앞쪽 가장자리에서 흙과 돌이 튄다.
        on(1.4, (stage, time) -> stage.soil(ground -> {
            double front = REACH * (1 - Math.pow(1 - Sculptor.lin(0, 1.1, time), 2));
            for (int i = 0; i < 60; i++) {
                if (!Quality.keeps(i)) continue;
                double a = (dice(i, 31) - 0.5) * 2 * HALF, far = 20 + 200 * dice(i, 32), age = (front - far) / 160;
                if (age <= 0 || age > 0.6 || front < far) continue;
                double size = (1 + 2 * dice(i, 33)) * (1 - age / 0.6);
                solid(ground, around(a, far, Math.max(size / 2, 40 * age - 90 * age * age)), age * 8 + i, i, age * 6, size, size, size, i % 4 > 0 ? GREY[i % 4] : hue.main[0]);
            }
        }));
    }

    // ---- 허물 벗기 ----

    /** 빈 허물이 남아 있다가 천천히 부서지고, 얇은 껍질이 흩날린다. */
    private void slough(MedusaForm old) {
        Hue next = Hue.of(old.next());
        view.add(new Husk(old).time(0, MedusaCue.HUSK_LASTS));
        at(0, MedusaCue.HUSK_LASTS + 0.3, (stage, late) -> {
            flash(stage, new Vec3(0, 30, 0), late, 105, next.eye, 0.4);
            double thin = 1 - ramp(0, 0.5, late);
            if (thin > 0) stage.light(Sculptor.GLOW, 0, new Vec3(0, 24, 0), 62 * thin).tint(next.eye).alpha(0.4);
            stage.soil(ground -> {
                for (int i = 0; i < 130; i++) {
                    double born = 0.9 * dice(i, 1), age = late - born, from = 52 * (1 - born) + 4, turn = i * 2.4;
                    if (age < 0 || age > 2.6 || !Quality.keeps(i)) continue;
                    double high = Math.max(0.4, from + 10 * age - 24 * age * age), far = 7 + 44 * (1 - Math.exp(-1.6 * age)) * Math.pow(dice(i, 2), 1.7) * (1 + 0.6 * Math.sin(turn * 2 + 1));
                    double size = (2 + 3.4 * dice(i, 3)) * (1 - ramp(1.4 + dice(i, 7), 2.6, age));
                    boolean flying = high > 0.5;
                    Vec3 place = new Vec3(Math.sin(turn) * far + (flying ? 3 * Math.sin(age * 5 + i) : 0), high, Math.cos(turn) * far);
                    int color = i % 5 > 0 ? PAPER[i % 4] : next.main[i % 3];
                    if (flying) solid(ground, place, 0.9 * Math.sin(age * 4 + i), turn + age * 2, 0.9 * Math.cos(age * 3 + i), size * 1.3, 0.5, size, color);
                    else solid(ground, place, 0, turn, 0, size * 1.3, 0.5, size, color);
                }
                // 빈 허물이 부서지며 흘러내린다.
                if (late > 5) for (int i = 0; i < 40; i++) {
                    if (!Quality.keeps(i)) continue;
                    double u = wrap(late * 0.7 + dice(i, 1), 1), turn = i * 2.4, size = 2 * (1 - u) * (1 - ramp(7, 7.8, late)), far = 8 + 9 * dice(i, 2);
                    solid(ground, new Vec3(Math.sin(turn) * far, 20 * (1 - u) * dice(i, 3) + 0.3, Math.cos(turn) * far), u * 5, turn, u * 3, size * 1.4, 0.5, size, PAPER[i % 4]);
                }
                if (old == MedusaForm.EMERALD) shards(ground, NONE, late * 0.8, 50, 24, GREY, 0, 14, 34, 1, 2.6, false);
            });
        });
    }

    /** 찢어진 채 서 있는 껍질. 위에서부터 사라진다. */
    private static final class Husk extends Effect {
        private final String name;

        private Husk(MedusaForm form) {
            name = "medusa_hard_" + form.key;
        }

        private Husk time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        @Override
        void draw(Painter painter, double late) {
            double gone = late < 1.1 ? 0.5 * ramp(0, 1.1, late) : 0.5 + 0.5 * ramp(5.2, MedusaCue.HUSK_LASTS, late);
            if (gone >= 1) return;
            BoneModel model = Models.get(name);
            model.reset();
            model.play("slough", (float) MedusaCue.TEAR, false, 1);
            var pose = painter.poseAt(NONE);
            pose.scale(0.5F, 0.5F, 0.5F);
            Painter.solid();
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            Models.renderFading(name, name + "_husk_2", (float) Math.max(0.0011, gone), pose, buffers, painter.lightAt(NONE));
            buffers.endBatch();
            Painter.setUp();
        }
    }

    // ---- 흑요석 ----

    private void split() {
        on(2, (stage, a) -> {
            double born = a - 0.95;
            flash(stage, new Vec3(0, 34, 0), born + 0.1, 120, Hue.VIOLET.eye, 0.4);
            stage.air(air -> {
                if (a > 0.2 && a < 1) for (int i = 0; i < 40; i++) {
                    if (!Quality.keeps(i)) continue;
                    double u = wrap(a * 1.7 + dice(i, 1), 1), turn = i * 2.4 + a * 5, far = 34 * (1 - u), size = 2.6 * u * ramp(0.2, 0.5, a);
                    dark(air, new Vec3(Math.sin(turn) * far, 4 + 40 * dice(i, 2), Math.cos(turn) * far), a * 7, turn, 0, size, size, size, i % 5 > 0 ? DARK[i % 4] : Hue.VIOLET.main[0]);
                }
                if (born > -0.1 && born < 0.9) for (int i = 0; i < 90; i++) {
                    if (!Quality.keeps(i)) continue;
                    double side = i % 2 > 0 ? 1 : -1, u = Sculptor.clamp(born * 1.3 - 0.3 * dice(i, 1)), size = 4 * Math.sin(u * Math.PI) * (0.4 + dice(i, 2));
                    dark(air, new Vec3(side * 54 * u + 8 * (dice(i, 3) - 0.5), 4 + 54 * dice(i, 4), 14 * (dice(i, 5) - 0.5)), born * 6 + i, i, born * 4, size * 1.6, size, size, DARK[i % 4]);
                }
            });
        });
    }

    private void sink() {
        at(0, 1.6, (stage, a) -> stage.soil(ground -> shade(ground, NONE, 20, a, ramp(0.05, 0.4, a) * (1 - ramp(1.1, 1.35, a)))));
    }

    private void emerge() {
        at(0, 1.2, (stage, b) -> stage.soil(ground -> {
            shade(ground, NONE, 18, b, 1 - ramp(0.5, 1.1, b));
            for (int i = 0; i < 36; i++) {
                double age = b - 0.3 * dice(i, 1), turn = i * 2.4, size = 3 * (1 - age / 0.7);
                if (age > 0 && age < 0.7) dark(ground, new Vec3(Math.sin(turn) * (12 + 16 * age), 50 * age * dice(i, 2) + 2, Math.cos(turn) * (12 + 16 * age)), age * 7, turn, 0, size * 0.5, size * 1.6, size * 0.5, DARK[i % 4]);
            }
        }));
    }

    /** 뒤를 노린 하나만 상대의 그림자에서 눈을 뜬다. 상대가 보는 쪽의 뒤에서 열린다. */
    private void shadowEyes() {
        if (!(Minecraft.getInstance().level.getEntity(show.target()) instanceof LivingEntity prey)) return;
        double to = (MedusaCue.STEP_UP - MedusaCue.STEP_AIM) / 20.0 + 0.1;
        view.add(new Sculptor(0, to, (stage, a) -> {
            double open = ramp(0, 0.25, a) * (1 - ramp(to - 0.12, to, a));
            stage.soil(ground -> {
                shade(ground, new Vec3(0, 0, 26), 15, a, open);
                for (int side : new int[]{-1, 1}) {
                    dark(ground, new Vec3(side * 6, 3, 26), 0, 0, 0, 5, 1, 2.8 * open, Hue.VIOLET.bit[1]);
                    dark(ground, new Vec3(side * 8.4, 3, 24.8), 0, 0, 0, 3, 1, 2.8 * open, Hue.VIOLET.bit[1]);
                    dark(ground, new Vec3(side * 6, 3.4, 26), 0, 0, 0, 1.2, 1, 2.8 * open, 0x1C0840);
                }
            });
            for (int side : new int[]{-1, 1}) stage.light(Sculptor.GLOW, 0, new Vec3(side * 6, 5, 26), 16 * open).tint(Hue.VIOLET.eye).alpha(0.9);
        }).on(prey));
        view.weigh(SceneView.Weight.NEEDED);
    }

    private void vanish() {
        int[] colors = {DARK[0], DARK[1], DARK[2], DARK[3], Hue.VIOLET.main[0]};
        at(0, 1.3, (stage, g) -> {
            flash(stage, new Vec3(0, 34, 0), g, 100, Hue.VIOLET.eye, 0.35);
            stage.soil(ground -> shards(ground, NONE, g, 170, 26, colors, 7, 4, 58, 1, 3.4, true));
        });
    }

    /** 눈으로 빛 조각이 모인다. */
    private void charge() {
        on(1.12, (stage, a) -> {
            if (a > 0.2 && !does(Action.BEAM)) return;
            Vec3 face = grip(source, "head", 0, 73, -10);
            double k = ramp(0.1, 0.9, a);
            stage.light(Sculptor.GLOW, 0, face, 40 * k).tint(Hue.VIOLET.eye).alpha(0.6);
            stage.air(air -> {
                for (int i = 0; i < 40; i++) {
                    if (!Quality.keeps(i)) continue;
                    double u = wrap(a * 1.7 + dice(i, 1), 1), turn = i * 2.4 + a * 3, far = 30 * Math.pow(1 - u, 1.4), size = 1.9 * u * k;
                    glow(air, face.add(Math.sin(turn) * far, Math.cos(turn) * far * 0.8, -4 - 8 * dice(i, 2) * (1 - u)), u * 6, turn, 0, size, size, size, Hue.VIOLET.bit[i % 3]);
                }
            });
        });
    }

    /** 광선이 땅을 훑고 되돌아온다. 이 장면은 도안의 0.7초부터다. */
    private void beam() {
        if (!(source instanceof Medusa medusa) || show.places().isEmpty()) return;
        double early = 0.7;
        Vec3 center = show.places().get(0), front = center.subtract(show.origin()).multiply(1, 0, 1).normalize();
        int side = show.seconds() > 0 ? 1 : -1;
        Track track = seconds -> view.local(MedusaCue.beamSpot(center, front, side, seconds));
        Scorch scorch = new Scorch(track, MedusaCue.BEAM_FROM, MedusaCue.BEAM_TO);
        double[] cut = {Double.MAX_VALUE};
        view.weigh(SceneView.Weight.NEEDED);
        at(0, MedusaCue.BEAM_TO + 4.6 - early, (stage, time) -> {
            double a = time + early;
            if (cut[0] == Double.MAX_VALUE && a > 1 && a < MedusaCue.BEAM_TO && !does(Action.BEAM)) cut[0] = a;
            scorch.draw(stage, a, Math.min(a, cut[0]));
            double hot = a > cut[0] ? 0 : ramp(1.04, 1.1, a) * (1 - ramp(3.1, 3.25, a));
            if (hot < 0.03) return;
            Vec3 spot = MedusaCue.beamSpot(center, front, side, a);
            for (int q = 0; q < 2; q++) {
                Vec3 start = world(medusa, grip(source, "head", q == 0 ? -4 : 4, 73, -10)), eye = view.local(start);
                Vec3 end = track.at(a).add((q == 0 ? -1 : 1) * 1.6, 0, 0);
                HitResult wall = medusa.level().clip(new ClipContext(start, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, medusa));
                if (wall.getType() != HitResult.Type.MISS) end = view.local(wall.getLocation());
                stage.light(Sculptor.GLOW, 0, eye, 22 * hot).tint(Hue.VIOLET.eye).alpha(0.9);
                Vec3 from = eye, to = end;
                int seed = q;
                stage.air(air -> line(air, from, to, hot, a, seed));
            }
            Vec3 hit = track.at(a);
            stage.light(Sculptor.GLOW, 0, hit.add(0, 3, 0), 54 * hot).tint(Hue.VIOLET.eye).alpha(0.85);
            stage.soil(ground -> {
                for (int i = 0; i < 34; i++) {
                    if (!Quality.keeps(i)) continue;
                    double u = wrap(a * 2.6 + dice(i, 1), 1), turn = i * 2.4 + Math.floor(a * 2.6 + dice(i, 1)), size = 2 * (1 - u) * hot, far = 20 * u * dice(i, 2);
                    glow(ground, hit.add(Math.sin(turn) * far, Math.max(0.6, 34 * u * dice(i, 3) - 30 * u * u), Math.cos(turn) * far), u * 9, turn, 0, size, size, size, i % 3 > 0 ? Hue.VIOLET.bit[i % 3] : 0xFFFFFF);
                }
            });
        });
    }

    /** 몸을 따라다니는 좌표를 세계의 자리로 바꾼다. */
    private static Vec3 world(LivingEntity body, Vec3 local) {
        float part = Minecraft.getInstance().getFrameTime();
        return new Spot(SceneView.position(body, part), net.minecraft.util.Mth.rotLerp(part, body.yBodyRotO, body.yBodyRot), 1).toWorld(local);
    }

    // ---- 에메랄드 ----

    private boolean isEmerald() {
        return source instanceof HardMedusa hard && hard.isAlive() && hard.form() == MedusaForm.EMERALD && hard.action() != Action.SLOUGH;
    }

    /** 알이 구르며 날아가 흙에 박힌다. */
    private void eggs() {
        double flight = MedusaCue.EGG_FLIGHT / 20.0;
        for (int i = 0; i < places.size(); i++) {
            Vec3 spot = places.get(i);
            double born = i / 20.0;
            int index = i;
            view.add(new ModelEffect("medusa_egg").play(0, "idle", true).scale(new double[]{born, 0.2}, new double[]{born + flight, 0.42})
                    .at(time -> {
                        double u = Sculptor.lin(born, born + flight, time);
                        return new Vec3(mix(spot.x * 0.12, spot.x, u), mix(14, spot.y, u) + 150 * u * (1 - u), mix(-10, spot.z, u));
                    }).turn(time -> new Vec3(360 * Sculptor.lin(born, born + flight, time), index * 97, 0)).time(born, born + flight));
            at(born + flight, 11, (stage, time) -> {
                double land = time - born - flight, there = ramp(0, 0.15, land) * (1 - ramp(8.4, 9.4, land));
                stage.soil(ground -> {
                    heap(ground, spot, there, index, 11);
                    shards(ground, spot, land, 26, 16, EARTH, index, 1, 4, 1.5, 3.4, false);
                });
            });
        }
    }

    private void eggBreak() {
        at(0, 2.4, (stage, dead) -> stage.soil(ground -> {
            shards(ground, NONE, dead, 54, 24, SHELL, 1, 1, 14, 1, 3.6, false);
            shards(ground, NONE, dead, 40, 18, Hue.JADE.main, 5, 2, 8, 1.3, 2.4, true);
            venom(ground, NONE, 9, ramp(0, 0.2, dead) * (1 - ramp(1.6, 2.4, dead)), dead, 3);
        }));
    }

    private void eggHatch() {
        at(0, 1.2, (stage, hatch) -> {
            flash(stage, new Vec3(0, 9, 0), hatch, 50, Hue.JADE.eye, 0.5);
            stage.soil(ground -> shards(ground, NONE, hatch, 26, 16, SHELL, 2, 10, 8, 1, 2.4, false));
        });
    }

    /** 머리 뱀의 입에서 독 줄기가 하늘로 솟는다. */
    private void spit() {
        on(1.7, (stage, a) -> stage.air(air -> {
            for (int i = 0; i < MedusaForm.EMERALD.heads; i++) {
                if (!Quality.keeps(i)) continue;
                Vec3 mouth = grip(source, "h" + i + "_head", 0, 90, 0);
                double turn = i * 2.4;
                if (mouth.y < 30) continue;
                for (int j = 0; j < 16; j++) {
                    double u = a - 0.06 * (i % 5) - j * 0.054, size = 1.5 + 1.4 * dice(i, j);
                    if (u < 0 || u > 0.5) continue;
                    glow(air, new Vec3(mouth.x + Math.sin(turn) * 14 * u, mouth.y + 230 * u - 60 * u * u, mouth.z + Math.cos(turn) * 14 * u - 24 * u), 0, i, 0, size * 0.7, size * 3.6, size * 0.7,
                            j % 4 > 0 ? Hue.JADE.main[(i + j) % 3] : 0xE8FFD0);
                }
            }
        }));
    }

    /** 거품이 오르는 자리에 송곳니가 떨어져 독 웅덩이가 된다. */
    private void pools() {
        view.weigh(SceneView.Weight.NEEDED);
        double[] ended = {Double.MAX_VALUE};
        for (int i = 0; i < places.size(); i++) {
            Vec3 spot = places.get(i);
            double land = MedusaCue.POOL_WARN + i * MedusaCue.POOL_LATER, wide = MedusaCue.POOL_WIDE[i % MedusaCue.POOL_WIDE.length] * 16;
            int index = i;
            at(0, land + MedusaCue.POOL_LASTS + 1.2, (stage, time) -> {
                if (ended[0] > time && time > 0.3 && !isEmerald()) ended[0] = time;
                double b = time - land, left = (1 - ramp(MedusaCue.POOL_LASTS, MedusaCue.POOL_LASTS + 1, b)) * (1 - ramp(0, 0.6, time - ended[0]));
                if (left <= 0) return;
                stage.soil(ground -> {
                    venom(ground, spot, wide, ramp(0, 0.3, b) * left, time, index);
                    double warn = b + 1;
                    if (warn > 0 && b < 0.1) for (int j = 0; j < 14; j++) {
                        double u = wrap(warn * 1.5 + dice(j, index), 1), turn = j * 2.4, far = wide * 0.8 * dice(j, index + 3), size = 2.6 * Math.sin(u * Math.PI) * ramp(0, 0.3, warn);
                        glow(ground, spot.add(Math.sin(turn) * far, 7 * u, Math.cos(turn) * far), 0, turn, 0, size, size, size, Hue.JADE.main[j % 3]);
                    }
                    for (int j = 0; j < 7; j++) {
                        double f = b + 0.45 - 0.07 * j, turn = j * 2.4 + index, far = j > 0 ? wide * 0.62 : 0, size = j > 0 ? 0.8 : 1.25;
                        Vec3 at = spot.add(Math.sin(turn) * far, 0, Math.cos(turn) * far);
                        if (f > 0 && f < 0.45) fang(ground, at.add(0, 150 * (1 - Math.pow(f / 0.45, 1.5)), 0), size);
                        if (f > 0.45 && f < 1.1) shards(ground, at, (f - 0.45) * 1.3, 7, 11, Hue.JADE.main, j + index * 9, 1, 2, 1.1, 2.4, true);
                    }
                    // 웅덩이에서 뱀이 기어 나온다.
                    shards(ground, spot, (b - 1.3) * 1.2, 26, 16, Hue.JADE.main, index, 2, 4, 1.3, 2.6, true);
                });
            });
        }
    }

    /** 흙이 들썩이며 상대 쪽으로 다가오고, 솟을 자리의 땅이 부풀고 금이 간다. */
    private void tunnel() {
        Vec3 hole = places.isEmpty() ? new Vec3(0, 0, -60) : places.get(0), from = ahead(31), way = hole.subtract(from);
        Vec3 across = new Vec3(way.z, 0, -way.x).normalize();
        view.weigh(SceneView.Weight.NEEDED);
        Track dug = t -> {
            double u = Sculptor.clamp(t / 1.35);
            return from.add(way.scale(u)).add(across.scale(20 * Math.sin(u * Math.PI * 2) * (1 - u * 0.4)));
        };
        at(0, 3.2, (stage, a) -> stage.soil(ground -> {
            for (int i = 0; i < 26; i++) {
                double born = 1.35 * i / 25, age = a - born;
                if (age < 0 || age > 1.7) continue;
                Vec3 at = dug.at(born);
                double k = ramp(0, 0.12, age) * (1 - ramp(0.5, 1.7, age));
                for (int side = -1; side <= 1; side++) {
                    double size = (0.38 + 0.18 * dice(i, side + 4)) * 16;
                    soilBox(ground, at.add(across.scale(side * 6)).add(2 * (dice(i, side) - 0.5), k * (side != 0 ? 5 : 9) - size / 2, 3 * (dice(i, side + 9) - 0.5)), size, i, side);
                }
                if (age < 0.5) shards(ground, at, age, 6, 9, EARTH, i, 1, 4, 1.5, 3.4, false);
            }
            double swell = ramp(1.25, 1.7, a);
            if (swell > 0 && a < 1.75) {
                heap(ground, hole, swell, 3, 13);
                fissures(ground, hole, swell, 1);
            }
        }));
    }

    // ---- 대리석 ----

    /** 내리친 자리에서 기둥 자리까지 땅이 갈라지고, 기둥 둘레에 흙이 밀려 올라온다. */
    private void cracks() {
        Vec3 slam = ahead(26);
        at(0, 5, (stage, a) -> {
            flash(stage, slam.add(0, 6, 0), a, 70, Hue.GOLD.eye, 0.3);
            stage.soil(ground -> {
                shards(ground, slam, a, 40, 26, GREY, 3, 1, 4, 1.4, 3, false);
                double head = ramp(0, 0.4, a), out = 1 - ramp(3.6, 4.8, a), hot = 1 - ramp(0.5, 2.4, a);
                for (int i = 0; i < places.size(); i++) {
                    Vec3 gap = places.get(i).subtract(slam), across = new Vec3(gap.z, 0, -gap.x).normalize();
                    int count = (int) (gap.horizontalDistance() / 5);
                    for (int j = 0; j < count * head; j++) {
                        Vec3 at = slam.add(gap.scale(j / (double) count)).add(across.scale(4.5 * (dice(j, i) - 0.5)));
                        double turn = Math.atan2(-gap.x, -gap.z) + 0.9 * (dice(j, i + 4) - 0.5);
                        dark(ground, at.add(0, 0.3, 0), 0, turn, 0, 2.6 * out, 0.6, 6.4, 0x2C1C10);
                        if (hot > 0) glow(ground, at.add(0, 0.7, 0), 0, turn, 0, 1.2 * hot, 0.5, 5.8, Hue.GOLD.main[j % 3]);
                        for (int side : new int[]{-1, 1}) {
                            double size = (2.6 + 1.6 * dice(j, side + 5)) * out;
                            dirt(ground, at.add(across.scale(side * 3)).add(0, 0.6, 0), 0, turn, 0, size, size * 0.8, size, EARTH[(j + side + 1) % 4]);
                        }
                    }
                }
            });
        });
        for (int i = 0; i < places.size(); i++) {
            Vec3 spot = places.get(i), world = show.places().get(i);
            double born = (8 + 2 * i) / 20.0;
            int index = i;
            double[] fell = {-1};
            BooleanSupplier stands = () -> !Minecraft.getInstance().level.getEntitiesOfClass(levelzombies.mob.StonePillar.class, new net.minecraft.world.phys.AABB(world, world).inflate(0.6), pillar -> pillar.broken() < 0).isEmpty();
            at(born, LONG, (stage, time) -> {
                double u = time - born;
                if (fell[0] < 0 && u > 1 && !stands.getAsBoolean()) fell[0] = time;
                double left = fell[0] < 0 ? 1 : 1 - ramp(3, 5, time - fell[0]);
                if (left <= 0) return;
                stage.soil(ground -> {
                    heap(ground, spot, ramp(0, 0.3, u) * left, index, fell[0] < 0 ? 10 : 5);
                    if (u < 1.4) for (int j = 0; j < 26; j++) {
                        double age = u - 0.35 * dice(j, index), turn = j * 2.4, far = 9 + 26 * age * dice(j, 6), size = 2.8 * (0.4 + dice(j, 8)) * (1 - ramp(0.5, 0.9, age));
                        if (age > 0 && age < 0.9) dirt(ground, spot.add(Math.sin(turn) * far, Math.max(1, 2 + (50 + 40 * dice(j, 7)) * age - 130 * age * age), Math.cos(turn) * far), age * 9, turn, age * 6, size, size, size, EARTH[j % 4]);
                    }
                });
            });
        }
    }

    /** 두 손에서 피어오른 금빛이 기둥으로 이어지고, 기둥이 금빛으로 열린다. 도안의 0.7초부터다. */
    private void call() {
        on(2.7, (stage, time) -> {
            double a = time + 0.7, k = ramp(0.3, 0.9, a) * (1 - ramp(2.8, 3.4, a));
            for (String hand : new String[]{"right_hand", "left_hand"}) {
                Vec3 palm = grip(source, hand, hand.startsWith("r") ? 14 : -14, 40, 0);
                stage.light(Sculptor.GLOW, 0, palm, 17 * k).tint(Hue.GOLD.eye).alpha(0.6);
                stage.air(air -> sparks(air, palm, 16, 7, 22, 2.2 * k, a));
            }
        });
        at(0, 5, (stage, time) -> {
            double a = time + 0.7;
            for (Vec3 spot : places) stage.soil(ground -> stream(ground, NONE, spot, a - 0.9, 1.1, 70, 5));
            for (int i = 0; i < places.size(); i++) {
                double x = a - 2, open = ramp(-0.7, 0, x) * (1 - ramp(1, 2.2, x));
                Vec3 spot = places.get(i);
                flash(stage, spot.add(0, 26, 0), x, 74, Hue.GOLD.eye, 0.5);
                int index = i;
                stage.soil(ground -> {
                    rising(ground, spot, open, a, index);
                    shards(ground, spot, x, 40, 18, GREY, index, 6, 38, 1, 2.6, false);
                });
            }
        });
    }

    private void crumble() {
        if (places.isEmpty()) return;
        Vec3 gate = places.get(0);
        view.weigh(SceneView.Weight.NEEDED);
        at(0, 4, (stage, a) -> stage.soil(ground -> {
            fall(ground, a - 0.35);
            stream(ground, NONE, gate, a - 1, 1.2, 90, 12);
            for (int i = 1; i < places.size(); i++) stream(ground, places.get(i), gate, a - 1.5, 1.4, 60, i % 2 > 0 ? 14 : 6);
            if (a > 1.9 && a < 3.1) rising(ground, gate, ramp(1.9, 2.5, a), a, 5);
        }));
    }

    private void revived() {
        at(0, 1.8, (stage, out) -> {
            flash(stage, new Vec3(0, 34, 0), out, 150, Hue.GOLD.eye, 0.5);
            stage.soil(ground -> ruin(ground, NONE, out, 7));
        });
    }

    private void pillarBreak() {
        at(0, 1.7, (stage, dead) -> stage.soil(ground -> ruin(ground, NONE, dead, source.getId() % 9)));
    }

    /** 무너지려다 가루가 도로 달라붙는다. */
    private void denied() {
        on(1.8, (stage, a) -> {
            double k = bump(0, 0.7, 0.9, 1.5, a);
            stage.air(air -> {
                for (int i = 0; i < 80; i++) {
                    if (!Quality.keeps(i)) continue;
                    double g = k * (0.5 + 0.5 * dice(i, 1)), turn = i * 2.4 + a, far = 8 + 34 * g, size = 2.2 * Math.min(1, k * 2) * (0.4 + dice(i, 3));
                    Vec3 at = new Vec3(Math.sin(turn) * far, 6 + 44 * dice(i, 2) * (1 - 0.5 * g), Math.cos(turn) * far);
                    if (i % 3 > 0) solid(air, at, a * 5 + i, turn, a * 3, size, size * 0.6, size * 0.8, GREY[i % 4]);
                    else glow(air, at, a * 5 + i, turn, a * 3, size, size * 0.6, size * 0.8, Hue.GOLD.bit[i / 3 % 3]);
                }
            });
        });
    }

    /** 방패에 막혀 튀는 불꽃 */
    private void parry() {
        Entity guard = Minecraft.getInstance().level.getEntity(show.target());
        Vec3 spot = guard == null ? new Vec3(0, 24, -20) : view.local(guard.position().add(0, 1.4, 0)).scale(0.7);
        at(0, 0.5, (stage, h) -> {
            flash(stage, spot, h, 40, 0xFFF4D0, 0.2);
            stage.air(air -> {
                for (int i = 0; i < 26; i++) {
                    double turn = i * 2.4, far = 44 * h * 0.6, size = 1.8 * (1 - h * 2);
                    glow(air, spot.add(Math.sin(turn) * far, Math.cos(turn) * far, 8 * dice(i, 1) * h * 4), h * 9, turn, 0, size * 0.5, size * 0.5, size * 2, new int[]{0xFFF0B0, 0xFFFFFF, Hue.VIOLET.bit[0]}[i % 3]);
                }
            });
        });
    }
}
