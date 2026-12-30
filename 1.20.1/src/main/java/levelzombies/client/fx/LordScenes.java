package levelzombies.client.fx;

import levelzombies.client.mob.LordRenderer;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.LordCue;
import levelzombies.lord.LordProp;
import levelzombies.lord.Skill;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.DoubleFunction;

import static levelzombies.client.fx.Bits.BONE;
import static levelzombies.client.fx.Bits.DUST;
import static levelzombies.client.fx.Bits.FLESH;
import static levelzombies.client.fx.Bits.GOLD;
import static levelzombies.client.fx.Bits.GREEN;
import static levelzombies.client.fx.Bits.PURPLE;
import static levelzombies.client.fx.Bits.RED;
import static levelzombies.client.fx.Bits.SOUL;
import static levelzombies.client.fx.Bits.TEAL;
import static levelzombies.client.fx.Bits.VOLT;
import static levelzombies.client.fx.Bits.mix;
import static levelzombies.client.fx.Bits.part;
import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lane;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Effect.random;

/**
 * 망자의 군주의 스킬 장면. 길이는 1/16블록, 앞은 -Z, 시각은 스킬을 시작한 뒤의 초다.
 * 서버에서 피해가 들어가는 박자는 LordSkills에 있다.
 */
final class LordScenes {
    private static final double CIRCLE = Math.PI * 2;
    private static final ResourceLocation ZOMBIE = new ResourceLocation("textures/entity/zombie/zombie.png");

    private final SceneView view;
    private final Show show;
    @Nullable
    private final DeadLord lord;
    private final List<Vec3> places;
    private final boolean giant;
    /** 몸의 마지막 자리. 사라져도 그 자리에 남는다. */
    private Vec3 body;

    LordScenes(SceneView view, Show show, @Nullable Entity source) {
        this.view = view;
        this.show = show;
        lord = source instanceof DeadLord found ? found : null;
        body = Vec3.ZERO;
        places = show.places().stream().map(view::local).toList();
        giant = lord != null && lord.form() == Form.GIANT;
    }

    // ---- 도구 ----

    private void add(Effect... effects) {
        view.add(effects);
    }

    private void bits(double from, double to, Bits.Drawing drawing) {
        add(new Bits(from, to, drawing));
    }

    private Vec3 place(int index) {
        return index < places.size() ? places.get(index) : new Vec3(0, 0, -40);
    }

    /** 괴물이 지금 있는 자리 */
    private Vec3 body() {
        if (lord != null && !lord.isRemoved()) body = view.local(SceneView.position(lord, Minecraft.getInstance().getFrameTime()));
        return body;
    }

    private Vec3 body(double x, double y, double z) {
        return body().add(x, y, z);
    }

    private static Vec3 at(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static double ramp(double from, double to, double time) {
        double k = part(from, to, time);
        return k * k * (3 - 2 * k);
    }

    private static boolean on(double time, double from, double to) {
        return time >= from && time < to;
    }

    /** 내려찍히는 자리의 붉은 원 */
    private void target(Vec3 place, double size, double from, double to) {
        add(decal("target_red").at(place).size(size).time(from, to).grow(0.6).pulse(0.04));
    }

    private void crack(Vec3 place, double size, double from) {
        add(decal("crack").at(place).size(size).time(from, from + 2.5).grow(0.1));
        bits(from, from + 0.9, (b, u) -> b.burst(place.add(0, 2, 0), u - from, 34, DUST, size, 0.85, 4));
    }

    private void path(double back, double width, double to) {
        add(lane("lane_red", at(0, 0, back), place(0).add(0, 0, -10), width).time(0, to).grow(0.6));
    }

    private void dust(double from, double to, double size) {
        bits(from, to, (b, u) -> b.steam(body(0, 2, 8), 2.2, 10, DUST, 40, size));
    }

    // ---- 장면 ----

    void fill() {
        int number = Math.round(show.number());
        Skill[] skills = Skill.values();
        if (number < skills.length) skill(skills[number]);
        else if (number - skills.length < LordCue.values().length) cue(LordCue.values()[number - skills.length]);
    }

    private void cue(LordCue cue) {
        double height = lord == null ? 40 : new double[]{44, 26, 74, 78}[lord.form().ordinal()];
        switch (cue) {
            case BORN, BORN_WRONG -> {
                bits(0, 1, (b, u) -> b.burst(at(0, height * 0.7, 0), u, 60, cue == LordCue.BORN ? FLESH : PURPLE, 90, 0.95, 5, 30));
                if (cue == LordCue.BORN_WRONG) add(Effect.pillar("purple", Vec3.ZERO, 90, 190).time(0, 1.3));
            }
            case SHED -> bits(0, 0.7, (b, u) -> b.burst(at(0, height * 0.7, -8), u, 26, FLESH, 60, 0.65, 3.6));
            // 옛 몸이 무너지고 새 몸이 부푸는 모습은 LordRenderer가 그린다.
            case SHRINK -> bits(0, 1.6, (b, u) -> {
                b.burst(at(0, height, 0), u, 34, FLESH, 56, 0.9, 4);
                b.burst(at(0, 4, 0), u - 0.42, 34, DUST, 70, 1, 4.5, 30);
            });
            case REJOIN -> bits(0, 0.8, (b, u) -> {
                b.stream(place(0).add(0, 16, 0), body(0, height * 0.7, 0), u / 0.7, 26, GREEN, 3.6);
                b.burst(place(0).add(0, 12, 0), u, 16, GREEN, 30, 0.6, 3);
            });
            case END -> {
                if (lord != null) add(new Remains(lord));
                bits(0, 2.4, (b, u) -> {
                    b.burst(at(0, height, 0), u, 34, FLESH, 56, 0.9, 4);
                    b.burst(at(0, 4, 0), u - 0.42, 34, DUST, 70, 1, 4.5, 30);
                    b.burst(at(0, 6, 0), u - 1.3, 30, SOUL, 36, 1.1, 2.4, -30);
                });
            }
            case BURST -> {
                crack(Vec3.ZERO, 170, 0);
                add(decal("ring_red").size(190).time(0, 0.6).grow(0));
                bits(0, 1.4, (b, u) -> {
                    b.burst(at(0, 34, 0), u, 130, RED, 150, 1.2, 8, 40);
                    b.burst(at(0, 34, 0), u, 60, FLESH, 120, 1.3, 6);
                });
            }
            case SHOT -> {
                Vec3 to = place(0);
                double fly = show.seconds();
                add(decal("target_yellow").at(to).size(36).time(0, fly + 0.1).grow(0.1));
                bits(0, fly + 0.75, (b, u) -> {
                    double k = u / fly;
                    for (int i = 0; i < 9 && k < 1; i++) b.put(mix(Vec3.ZERO, to.add(0, 3, 0), Math.max(0, k - i * 0.035)), 8 - i * 0.8, GREEN, i < 3 ? 2 : i, u * 9 + i);
                    b.burst(to.add(0, 3, 0), u - fly, 28, GREEN, 52, 0.7, 4);
                });
            }
        }
    }

    /** 모두 흩어진 뒤 그 자리에 무너지는 몸 */
    private static final class Remains extends Effect {
        private final DeadLord lord;

        private Remains(DeadLord lord) {
            this.lord = lord;
            to = LordRenderer.lastsAfterEnd();
        }

        @Override
        void draw(Painter painter, double time) {
            Painter.solid();
            var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            LordRenderer.renderEnded(lord, time, painter.poseAt(Vec3.ZERO), buffers, painter.lightAt(Vec3.ZERO));
            buffers.endBatch();
            Painter.setUp();
        }
    }

    private void skill(Skill skill) {
        switch (skill) {
            case BITE -> bite();
            case SMASH -> {
                target(at(0, 0, -29), 62, 0.1, 0.95);
                crack(at(0, 0, -29), 60, 0.95);
            }
            case POUNCE -> {
                target(place(0), 62, 0.1, 1.62);
                crack(place(0), 60, 1.62);
            }
            case SLAM -> {
                target(at(0, 0, -34), 64, 0.2, 1.2);
                crack(at(0, 0, -34), 76, 1.2);
                bits(1.2, 3, (b, u) -> {
                    double radius = 6 + (u - 1.2) * 72;
                    if (radius < 130) b.shock(at(0, 0, -34), radius);
                });
            }
            case THROW -> throwArm();
            case SPIT -> spit();
            case BREATH -> breath();
            case MEND -> mend();
            case FRENZY -> bits(0.6, 2.9, (b, u) -> {
                double[] times = {0.6, 1.15, 1.55, 1.85, 2.1, 2.35};
                for (int i = 0; i < times.length; i++) b.slash(body(0, 24, -28), u - times[i], 38, i % 2 == 0 ? -0.7 : 0.7, RED);
            });
            case GALLOP -> {
                path(8, 36, 2.1);
                dust(0.7, 2.1, 3);
            }
            case CHARGE -> {
                path(8, 44, 2.2);
                dust(0.8, 2.2, 4);
            }
            case ROAR -> bits(0.8, 2.3, (b, u) -> {
                for (int i = 0; i < 3; i++) {
                    double k = part(0.8 + i * 0.25, 1.7 + i * 0.25, u);
                    if (k > 0 && k < 1) b.ring(Vec3.ZERO, 150 * k, 44, 3.4, RED, 2);
                }
            });
            case PIN -> pin();
            case WEB -> web();
            case COCOON -> cocoon();
            case AMBUSH -> ambush();
            case CIRCLE -> circle();
            case HANDS -> bits(0.8, 2.4, (b, u) -> {
                for (int i = 0; i < 3; i++) b.burst(at(0, 8, 24), u - 0.8 - i * 0.45, 16, FLESH, 34, 0.5, 3);
            });
            case HURL -> hurl();
            case RODS -> rods();
            case GATHER -> {
                add(decal("circle_heal").size(110).time(0.3, 3).spin(35).grow(0.5));
                bits(0.8, 3, (b, u) -> b.souls(Vec3.ZERO, 30, 84, 30, GREEN, 3.4));
            }
            case WHIRL -> whirl();
            case BANNER, REVIVAL -> {
                target(place(0), 40, 0.2, 1);
                crack(place(0), 44, 1);
                flagGround(skill == Skill.BANNER ? LordProp.Type.BANNER : LordProp.Type.REVIVAL_BANNER);
            }
            case RAIN -> rain();
            case DRAIN -> drain();
            case LANCE -> lance();
            case RETURN -> returning();
            case TEMPEST -> tempest();
            case POINT -> point();
            case WAVE -> wave();
            case CANNON -> bits(0.2, 1.2, (b, u) -> b.souls(Vec3.ZERO, 40, 90, 34, GREEN, 4));
            case TOLL -> toll();
        }
    }

    // ---- 삼두 좀비 ----

    private void bite() {
        for (double angle : new double[]{0, -0.62, 0.62}) {
            Vec3 end = at(Math.sin(angle) * -46, 0, Math.cos(angle) * -46);
            add(lane("aim_red", mix(Vec3.ZERO, end, 0.35), end, 10).time(0, 0.9).grow(0.6));
            bits(0.9, 1.5, (b, u) -> b.burst(end.scale(0.85).add(0, 24, 0), u - 0.9, 12, FLESH, 30, 0.5, 2.4));
        }
    }

    private void spit() {
        double far = -place(0).z;
        for (int i = 0; i < 6; i++) {
            int volley = i / 3, lane = i % 3 - 1, index = i;
            double angle = lane * 0.42 + volley * 0.21, from = 0.95 + volley * 0.45;
            Vec3 start = at(lane * 9, 38, -14), end = at(-Math.sin(angle) * far, 3, -Math.cos(angle) * far);
            add(lane("aim_teal", end.multiply(0.15, 0, 0.15), end.multiply(1, 0, 1), 12).time(from - 0.65, from + 0.4).grow(0.5));
            fly("trident_projectile", start, end, 6, from, from + 0.5, 0.8, 1.3, TEAL);
            bits(from + 0.5, from + 1, (b, u) -> b.burst(end, u - from - 0.5, 8 + index % 3, DUST, 26, 0.5, 2.4));
        }
    }

    private void breath() {
        bits(0.2, 2.8, (b, u) -> {
            for (int i = -1; i <= 1; i++) if (u < 0.8) b.steam(at(i * 8, 36, -16), 2, 5, VOLT, 12, 2);
            if (!on(u, 0.8, 2.5)) return;
            double angle = Math.toRadians(44 - 88 * ramp(0.8, 2.5, u)), x = -Math.sin(angle), z = -Math.cos(angle);
            for (int i = -1; i <= 1; i++) {
                Vec3 mouth = at(i * 8 + x * 16, 36, z * 16), end = b.untilWall(mouth, at(x * 112 + i * 5, 5, z * 112));
                b.bolt(mouth, end, i + 1, 4);
                b.steam(end, 2.5, 5, VOLT, 34, 2.6);
            }
        });
        add(decal("cone_storm").at(at(0, 0, -56)).size(112).time(0.1, 0.85).grow(0.4));
    }

    private void mend() {
        add(decal("circle_heal").size(66).time(0.4, 2.8).spin(50).grow(0.3));
        bits(0.6, 2.6, (b, u) -> {
            b.souls(Vec3.ZERO, 22, 46, 26, GREEN, 3);
            for (int i = 0; i < 12; i++) {
                double k = (u * 1.1 + random(i)) % 1;
                b.put(mix(at(-12, 58, -4), at(0, 24, 0), k).add((random(i + 4) - 0.5) * 14, 0, (random(i + 7) - 0.5) * 14), 3 * (1 - k * 0.5), GREEN, i, i);
            }
        });
    }

    // ---- 시체 거미 ----

    private void pin() {
        target(at(0, 0, -42), 48, 0.1, 1);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 claw = at(side * 12, 0, -38);
            add(decal("crack").at(claw).size(26).time(1, 3).grow(0.1));
            bits(1, 1.7, (b, u) -> {
                b.burst(claw.add(0, 2, 0), u - 1, 10, DUST, 34, 0.6, 3);
                b.burst(claw.add(0, 2, 0), u - 1, 8, TEAL, 34, 0.6, 3);
            });
        }
    }

    private void web() {
        bits(0.8, 3.7, (b, u) -> {
            double grown = ramp(0.8, 1.4, u), radius = 78 * grown, fade = 1 - ramp(3.3, 3.7, u);
            if (grown == 0 || fade == 0) return;
            boolean live = on(u, 1.8, 2.05) || on(u, 2.5, 2.75) || on(u, 3.1, 3.3);
            Bits.Colors colors = live ? VOLT : SOUL;
            double size = (live ? 3.4 : 1.8) * fade;
            for (int i = 0; i < 10; i++) {
                strand(b, Vec3.ZERO, webPoint(i, radius), 14, size, colors);
                for (double ring : new double[]{0.35, 0.65, 1}) strand(b, webPoint(i, radius * ring), webPoint(i + 1, radius * ring), 7, size, colors);
            }
            for (int i = 0; i < 6 && live; i++) {
                double angle = random(i + Math.floor(u * 12) * 7) * CIRCLE, far = 78 * random(i + 30);
                Vec3 foot = b.onFloor(at(Math.sin(angle) * far, 0, Math.cos(angle) * far), 1);
                b.bolt(foot, foot.add(4, 21, 0), i, 3);
            }
        });
    }

    private static Vec3 webPoint(int spoke, double radius) {
        return at(Math.sin(spoke / 10.0 * CIRCLE) * radius, 0, Math.cos(spoke / 10.0 * CIRCLE) * radius);
    }

    private static void strand(Bits bits, Vec3 from, Vec3 to, int count, double size, Bits.Colors colors) {
        for (int i = 0; i <= count; i++) bits.put(bits.onFloor(mix(from, to, i / (double) count), 1), size, colors, i, 0);
    }

    private void cocoon() {
        for (int i = 0; i < places.size(); i++) {
            Vec3 nest = place(i);
            add(decal("circle_heal").at(nest).size(40).time(0.4, 3.2).spin(45));
            bits(0.4, 3.9, (b, u) -> {
                if (u < 1.5) b.line(at(0, 14, -14), nest.add(0, 14, 0), 14, 1.8, BONE, part(0.4, 0.7, u));
                if (on(u, 1.2, 3)) b.souls(nest, 12, 40, 12, GREEN, 3);
                b.burst(nest.add(0, 16, 0), u - 3.1, 30, GREEN, 50, 0.8, 3);
            });
        }
    }

    private void ambush() {
        double top = place(1).y;
        add(decal("target_red").at(time -> body().multiply(1, 0, 1).add(0, place(0).y, 0)).size(58).time(0.2, 1.75).grow(0.8).pulse(0.05));
        bits(0.1, 1.45, (b, u) -> b.line(body(0, 24, 0), at(body().x, top + 60, body().z), 24, 1.4, BONE, 1));
        bits(1.75, 2.6, (b, u) -> {
            Vec3 floor = body().multiply(1, 0, 1).add(0, place(0).y, 0);
            b.burst(floor.add(0, 2, 0), u - 1.75, 32, DUST, 52, 0.8, 4);
            b.slash(floor.add(0, 14, -24), u - 1.8, 44, 0.6, RED);
            b.slash(floor.add(0, 14, -24), u - 1.95, 44, -0.6, RED);
        });
    }

    private void circle() {
        Vec3 center = place(0);
        dust(0.1, 2.6, 3);
        add(decal("target_red").at(center).size(50).time(1.4, 2.9).grow(0.6),
                lane("lane_red", time -> body(), time -> center.add(center.subtract(body()).multiply(1, 0, 1).normalize().scale(60)), 36).time(2.6, 2.8).grow(0.1));
        dust(2.7, 3.4, 4);
    }

    // ---- 뼈 거인 ----

    private void throwArm() {
        Vec3 end = place(0);
        bits(0.9, 1.7, (b, u) -> {
            b.burst(at(-18, 58, 0), u - 0.9, 28, FLESH, 34, 0.8, 3);
            b.burst(at(-18, 58, 0), u - 0.9, 12, BONE, 34, 0.8, 3);
        });
        target(end, 48, 0.9, 2.15);
        // 1.6초까지는 오른손에 들고 있다가 던진다.
        DoubleFunction<Vec3> path = k -> mix(at(18, 66, -38), end.add(0, 5, 0), k).add(0, 160 * k * (1 - k), 0);
        add(new ModelEffect("lord_arm").time(0.95, 3.3).scale(new double[]{3, 1}, new double[]{3.3, 0.05})
                .at(time -> time < 1.6 ? mix(at(18, 24, -10), at(18, 66, -38), ramp(1, 1.6, time)) : path.apply(part(1.6, 2.15, time)))
                .turn(time -> time < 1.6 ? at(-60 + 80 * part(1, 1.4, time), 0, 0) : time < 2.15 ? at(-800 * part(1.6, 2.15, time), 0, 17) : at(86, 0, 23)));
        crack(end, 48, 2.15);
        bits(2.4, 3.2, (b, u) -> {
            for (int i = 0; i < 14; i++) {
                b.put(at(-18 + (random(i) - 0.5) * 14, 58 - random(i + 9) * 34 * part(2.5, 3.1, u), (random(i + 5) - 0.5) * 14), 2.4, SOUL, i, u + i);
            }
        });
    }

    private void hurl() {
        Vec3 end = place(0);
        path(-20, 24, 1.6);
        add(new ModelEffect("bone_trident").time(0.25, 1.2).scale(new double[]{0.25, 0.05}, new double[]{0.6, 1})
                .at(time -> at(20, 40 + 34 * ramp(0.7, 1.1, time), 4 - 24 * ramp(0.7, 1.1, time)))
                .turn(time -> at(52 - 46 * ramp(0.7, 1.1, time), 0, 0)));
        bits(0.25, 0.9, (b, u) -> b.burst(at(20, 40, 0), u - 0.25, 20, SOUL, 26, 0.6, 3, 0));
        fly("bone_trident", at(18, 78, -34), end.add(0, 9, 18), 12, 1.2, 1.6, 1.62, 1, SOUL);
        crack(end, 62, 1.6);
    }

    private void rods() {
        for (int i = 1; i < 5; i++) {
            Vec3 foot = place(i);
            add(decal("circle_necro").at(foot).size(28).time(0.3, 1.4).spin(60));
            bits(1, 1.6, (b, u) -> b.burst(foot.add(0, 2, 0), u - 1, 14, DUST, 32, 0.6, 3));
        }
        Vec3 center = place(0);
        add(decal("circle_storm").at(center).size(76).time(0.6, 3.4).spin(-20).grow(0.6));
        bits(1.8, 3.35, (b, u) -> {
            // 기둥 하나라도 부서지면 이어지지 않는다.
            if (count(LordProp.Type.ROD) < 4) return;
            for (int i = 1; i < 5; i++) {
                Vec3 top = place(i).add(0, 36, 0);
                b.bolt(top, place(i % 4 + 1).add(0, 36, 0), i, 3.2);
                if ((int) (u * 5) % 2 == 0) b.bolt(top, center.add(0, 2, 0), i + 8, 3);
                if (u % 0.5 < 0.12) b.bolt(top.add(0, 180, 0), top, i + 20, 4.5);
            }
        });
    }

    /** 가까이에 서 있는 것의 수 */
    private int count(LordProp.Type type) {
        if (lord == null) return 0;
        return lord.level().getEntitiesOfClass(LordProp.class, lord.getBoundingBox().inflate(24), prop -> prop.type() == type).size();
    }

    private void whirl() {
        bits(0.5, 3.7, (b, u) -> {
            if (on(u, 0.7, 2.5)) {
                for (int blade = 0; blade < 3; blade++) {
                    for (int i = 0; i < 16; i++) {
                        double angle = i / 16.0 * 2.2 + u * 13 + blade * 2.1, far = 44 + blade * 4;
                        b.put(body(Math.sin(angle) * far, 34 + blade * 9, Math.cos(angle) * far), 3.6 * i / 16, blade == 1 ? RED : BONE, 1, 0);
                    }
                }
                b.steam(body(0, 2, 0), 2.5, 12, DUST, 60, 3);
            }
            // 어지러워 머리 위에 별이 돈다.
            for (int i = 0; i < 5 && u > 2.6; i++) {
                double angle = u * 5 + i * CIRCLE / 5;
                b.put(body(Math.sin(angle) * 13, 88, Math.cos(angle) * 13), 3, GOLD, 1, u);
            }
        });
    }

    /** 깃발이 서 있는 동안 힘이 닿는 원 */
    private void flagGround(LordProp.Type type) {
        Vec3 pole = place(0);
        Bits.Colors colors = type == LordProp.Type.BANNER ? RED : GREEN;
        double range = LordProp.BANNER_RANGE * 16;
        bits(1, 1 + type.life / 20.0, (b, u) -> {
            if (u > 1.5 && count(type) == 0) return;
            b.ring(pole, range * ramp(1, 1.5, u), 44, 2.6, colors, 0.5);
            if (type == LordProp.Type.REVIVAL_BANNER) b.souls(pole, range * 0.8, 30, 16, GREEN, 2.6);
        });
    }

    // ---- 조합 스킬 ----

    private void rain() {
        for (int i = 0; i < places.size(); i++) {
            Vec3 end = place(i);
            double land = 1 + Math.round(i * 2.6) / 20.0;
            int id = i;
            add(decal("target_yellow").at(end).size(28).time(land - 0.75, land).grow(0.2));
            fly("storm_trident_projectile", end.add(14, 150, 20), end.add(0, 8, 0), 0, land - 0.28, land, 2.4, 1.2, VOLT);
            bits(land, land + 0.55, (b, u) -> {
                if (on(u - land, 0.05, 0.28)) b.bolt(end.add(0, 230, 0), end.add(0, 6, 0), id, 5);
                b.burst(end.add(0, 3, 0), u - land, 10, VOLT, 34, 0.5, 2.6);
            });
        }
    }

    private void drain() {
        double height = giant ? 48 : 20;
        add(decal("circle_heal").size(giant ? 96 : 66).time(0.9, 2.7).spin(35));
        bits(1, 3, (b, u) -> {
            for (int i = 0; i < 3; i++) {
                double age = u - 1 - i * 0.4;
                b.slash(at(0, 24, -38), age, 48, i % 2 == 0 ? -0.8 : 0.8, RED);
                b.stream(at(0, 20, -46), at(0, height, 0), age, 16, GREEN, 3.4);
            }
        });
    }

    private void lance() {
        path(10, 26, 2);
        add(new ModelEffect("bone_trident").time(0.1, 2.3).scale(new double[]{0.1, 0.05}, new double[]{0.4, 1.15}).at(time -> body(giant ? 16 : 0, giant ? 34 : 22, -34)));
        dust(0.8, 2, 3.4);
        bits(0.8, 2, (b, u) -> {
            for (int i = 0; i < 18; i++) {
                b.put(body((random(i) - 0.5) * 30, 14 + random(i + 5) * 26, -60 + (u * 160 + random(i + 9) * 90) % 90), 1.8, TEAL, i, 0);
            }
        });
    }

    private void returning() {
        boolean second = show.seconds() > 0;
        double from = second ? 0.35 : 0.7, to = from + 0.6;
        path(6, 38, to);
        bits(from, to + 0.7, (b, u) -> {
            double fade = 1 - part(to + 0.1, to + 0.7, u);
            b.line(at(second ? 7 : -5, 24, 0), body(second ? 7 : -5, 24, 0), 26, 3.6 * fade, RED, 1);
        });
        dust(from, to, 3.4);
    }

    private void tempest() {
        double top = giant ? 128 : 84;
        bits(0.3, 4.2, (b, u) -> {
            double grown = ramp(0.3, 0.9, u) * (1 - ramp(3.7, 4.2, u));
            b.cloud(body(0, top, 0), 62 * grown, 90);
            b.ring(body(), 64 * grown, 44, 2.2, VOLT, 0.6);
            for (int i = 0; i < places.size(); i++) {
                double strike = 1 + i * 0.3;
                Vec3 end = body().add(offset(i));
                if (on(u, strike - 0.4, strike)) b.ring(end, 14, 12, 2.2, VOLT, 4);
                if (on(u, strike, strike + 0.16)) b.bolt(end.add(0, top, 0), end.add(0, 1, 0), i, 4.5);
                b.burst(end.add(0, 2, 0), u - strike, 10, VOLT, 36, 0.5, 2.6);
            }
        });
    }

    /** 서버는 괴물에게서 얼마나 떨어졌는지를 월드 방향으로 보낸다. */
    private Vec3 offset(int index) {
        return view.local(show.origin().add(show.places().get(index)));
    }

    // ---- 망자의 왕 ----

    private void point() {
        add(lane("lane_red", at(0, 0, -30), at(0, 0, -196), 24).time(0.3, 1.9).grow(0.5));
        for (int i = 0; i < 32; i++) {
            int row = i / 2;
            double from = 0.9 + row * 0.085;
            Vec3 foot = at((i % 2 == 0 ? -6 : 6) + (random(i) - 0.5) * 5, 0, -36 - row * 10.4);
            double turn = random(i + 5) * 360;
            add(new ModelEffect("grave_hand").time(from, from + 1.5).play(from, "grab", true).turn(time -> at(-14, turn, 0))
                    .at(time -> foot.add(0, -17 * (1 - ramp(from, from + 0.14, time) * (1 - ramp(from + 1.1, from + 1.5, time))), 0)));
            bits(from, from + 0.5, (b, u) -> b.burst(foot.add(0, 1, 0), u - from, 5, DUST, 30, 0.5, 3));
        }
    }

    private void wave() {
        bits(0.8, 2, (b, u) -> b.burst(at(0, 24, 0), u - 0.8, 60, FLESH, 70, 0.9, 6));
        bits(4.3, 5.2, (b, u) -> b.burst(at(0, 24, 0), u - 4.3, 50, SOUL, 60, 0.8, 4));
        add(lane("lane_red", at(0, 0, 0), at(0, 0, -152), 128).time(0.1, 1.2).grow(0.8));
        for (int i = 0; i < 30; i++) {
            int row = i / 6, id = i;
            double x = (i % 6 - 2.5) * 21 + (random(i) - 0.5) * 12;
            add(new ModelEffect("crowd_zombie").skin(ZOMBIE).time(0.95, 4.35).play(0, "walk", true).at(time -> {
                double k = back(time), swell = Math.sin(time * 7 + id * 1.7);
                return at(x * (1 - k * 0.8), Math.max(0, swell) * 13 + (row == 0 ? 6 : 0), lerp(Math.min(-6, front(time) + row * 17), -6, k * k));
            }).turn(time -> at(back(time) > 0 ? 28 : -43 + Math.sin(time * 7 + id * 1.7) * 28, 0, Math.sin((time * 7 + id * 1.7) * 0.7 + id) * 34)));
        }
        bits(1, 4.3, (b, u) -> {
            for (int i = 0; i < 6; i++) b.steam(at((random(i) - 0.5) * 120, 2, lerp(front(u), -6, back(u))), 2, 5, DUST, 40, 4);
        });
    }

    private static double front(double time) {
        return lerp(-8, -152, ramp(1, 2.4, time));
    }

    private static double back(double time) {
        return part(2.9, 4.3, time);
    }

    private void toll() {
        double[] times = {0.8, 1.7, 2.6};
        double radius = 108;
        add(decal("circle_necro").solid("toll").size(radius * 2).time(0.2, 3).spin(18).grow(0.6));
        ModelEffect bell = new ModelEffect("soul_bell").time(0.1, 4).at(time -> at(0, 122, 6))
                .scale(new double[]{0.1, 0.05}, new double[]{0.6, 1}, new double[]{3.6, 1}, new double[]{4, 0.05});
        for (double time : times) bell.play(time, "ring", false);
        add(bell);
        bits(0.6, 3.9, (b, u) -> {
            int rung = 0;
            for (int i = 0; i < 3; i++) {
                double k = part(times[i], times[i] + 0.7, u);
                boolean last = i == 2;
                if (u >= times[i]) rung++;
                if (k > 0 && k < 1) b.ring(Vec3.ZERO, radius * k, 60, last ? 6 : 3.4, last ? RED : SOUL, last ? 5 : 3);
                b.burst(at(0, 122, 6), u - times[i], 16, GOLD, 50, 0.5, 3, 0);
            }
            for (int i = 0; i < 90 && u > 2.6; i++) {
                double angle = random(i) * CIRCLE, far = Math.sqrt(random(i + 100)), k = clamp((u - 2.6) * 1.4 - far * 0.5);
                if (k > 0) b.put(at(Math.sin(angle) * far * radius, k * 46, Math.cos(angle) * far * radius), 6 * (1 - k), SOUL, i, i + u * 3);
            }
            // 몇 번 울렸는지 보여 주는 불
            for (int i = 0; i < 3; i++) b.put(at((i - 1) * 13, 176, 6), 7, i < rung ? RED : Bits.CLOUD, 1, 0);
        });
    }

    // ---- 날아가는 것 ----

    /** 앞이 뾰족한 모델을 던진다. gone까지는 박혀 있다. */
    private void fly(String model, Vec3 from, Vec3 to, double arc, double start, double land, double gone, double size, Bits.Colors tail) {
        DoubleFunction<Vec3> path = k -> mix(from, to, k).add(0, 4 * arc * k * (1 - k), 0);
        Vec3 gap = to.subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-gap.x, -gap.z)), flat = Math.sqrt(gap.x * gap.x + gap.z * gap.z);
        add(new ModelEffect(model).time(start, land + gone).scale(new double[]{0, size}).at(time -> path.apply(part(start, land, time)))
                .turn(time -> at(Math.toDegrees(Math.atan2(gap.y + 4 * arc * (1 - 2 * part(start, land, time)), flat)), yaw, 0)));
        bits(start, land, (b, u) -> b.tail(path, part(start, land, u), 8, 2.8, tail));
    }
}
