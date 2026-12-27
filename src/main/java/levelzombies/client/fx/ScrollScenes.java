package levelzombies.client.fx;

import levelzombies.client.myth.SkyView;
import levelzombies.net.Show;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.ScrollCue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import javax.annotation.Nullable;

import static levelzombies.client.fx.Bits.mix;
import static levelzombies.client.fx.Bits.part;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.pillar;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.sheet;

/** 보스 주문서와 특별한 꽃의 장면. 도안에서 보여 준 것과 같은 순서다. 길이는 1/16블록, 앞은 -Z다. */
final class ScrollScenes {
    private static final double CIRCLE = Math.PI * 2;
    /** 두 배로 촘촘한 도안을 게임의 크기로 */
    private static final double HALF = 0.5;

    private static final Bits.Colors HOLY = new Bits.Colors(true, 0xFFE090, 0xFFFFFF, 0xFFC050);
    private static final Bits.Colors FALLEN = new Bits.Colors(true, 0xFF4030, 0x801020, 0xFFA060);
    private static final Bits.Colors STONE = new Bits.Colors(false, 0x80C080, 0xB0B4A8, 0xD8DCCC, 0x8C908C);
    private static final Bits.Colors PINK = new Bits.Colors(true, 0xFF90C0, 0xF060A0, 0xFFC8E0, 0xFF74AC);
    private static final Bits.Colors JEST = new Bits.Colors(true, 0xFF4858, 0x4880FF, 0xFFD840, 0xB060FF);
    private static final Bits.Colors WRAITH = new Bits.Colors(true, 0x60E8FF, 0xC0FFFF, 0x3090C0);
    private static final Bits.Colors BLOOD = new Bits.Colors(true, 0xC81C30, 0x8C0C1C, 0xF04444, 0xA81428);
    private static final Bits.Colors WHITE = new Bits.Colors(true, 0xFFFFFF, 0xFFF0D8, 0xE0F4FF, 0xFFE4EC);
    private static final Bits.Colors ASH = new Bits.Colors(false, 0x5A5862, 0x3C3A44, 0x85838C);
    private static final Bits.Colors EMBER = new Bits.Colors(true, 0xFF8030, 0xFFB060, 0xE0440C);
    private static final Bits.Colors ICE = new Bits.Colors(true, 0x90D8FF, 0xE0F8FF, 0x5CB0F0);
    private static final Bits.Colors PRISM = new Bits.Colors(true, 0xFFE090, 0xFFB0D8, 0xA8E8FF, 0xC8FFC0, 0xFFFFFF);

    /** 하늘의 문양이 떠 있는 거리와 높이(블록), 크기 */
    private static final double SIGN_FAR = 60;
    private static final double SIGN_HIGH = 34;
    private static final double SIGN_SIZE = 9;

    private final SceneView view;
    private final Show show;
    @Nullable
    private final Entity source;
    private final double value;
    private final List<Vec3> places;
    private final double height;
    private final double width;

    ScrollScenes(SceneView view, Show show, @Nullable Entity source, @Nullable Entity target) {
        this.view = view;
        this.show = show;
        this.source = source;
        value = show.seconds();
        places = target != null ? List.of(view.local(target.position().add(0, target.getBbHeight() * 0.6, 0))) : show.places().stream().map(view::local).toList();
        height = source == null ? 30 : source.getBbHeight() * 16;
        width = source == null ? 10 : source.getBbWidth() * 16;
    }

    static Bits.Colors colors(Engraving kind) {
        return switch (kind) {
            case HOLY -> HOLY;
            case FALLEN -> FALLEN;
            case STONE -> STONE;
            case BLOOM -> PINK;
            case JEST -> JEST;
            case WRAITH -> WRAITH;
            case BLOOD -> BLOOD;
        };
    }

    // ---- 도구 ----

    private void add(Effect... effects) {
        view.add(effects);
    }

    private void bits(double from, double to, Bits.Drawing drawing) {
        add(new Bits(from, to, drawing));
    }

    private static Vec3 at(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static Vec3 around(double angle, double far, double high) {
        return at(Math.sin(angle) * far, high, Math.cos(angle) * far);
    }

    private static double blocks(double count) {
        return count * 16;
    }

    private static ModelEffect scroll(Engraving kind, int chance) {
        return new ModelEffect("scroll_" + kind.id() + "_" + chance).play(0, "idle", true).turn(time -> at(0, 180, 0));
    }

    /** 보스마다 다른 가루가 한 자리를 감싸고 돈다. */
    private static void dust(Bits bits, Vec3 center, double time, double shown, int count, double far, double high, Bits.Colors colors) {
        for (int i = 0; i < count; i++) {
            double k = (time * (0.25 + 0.1 * random(i)) + random(i + 40)) % 1;
            bits.put(center.add(around(i * 2.4 + time * 0.8, far * (0.7 + 0.5 * random(i + 80)), high * (k - 0.3))), 1.8 * shown * Math.sin(k * Math.PI), colors, i, time * 3 + i);
        }
    }

    /** 터져 나와 돌며 내려앉는 꽃잎 */
    private static void petals(Bits bits, Vec3 center, double age, int count, double power, Bits.Colors colors) {
        if (age < 0 || age > 2.6) return;
        for (int i = 0; i < count; i++) {
            double angle = random(i) * CIRCLE, far = power * (0.3 + 0.9 * random(i + 50)) * (1 - Math.exp(-age * 2.6));
            double high = center.y + power * (0.25 + 0.8 * random(i + 90)) * (1 - Math.exp(-age * 4)) - (10 + 14 * random(i + 130)) * age * age;
            bits.put(at(center.x + Math.sin(angle + age * 0.5) * far, Math.max(1, high), center.z + Math.cos(angle + age * 0.5) * far),
                    3 * (0.6 + 0.8 * random(i + 170)) * (1 - part(1.9, 2.6, age)), colors, i, age * 4 + i);
        }
    }

    // ---- 장면 ----

    void fill() {
        ScrollCue cue = ScrollCue.of(show.number());
        switch (cue) {
            case CARVE -> carve(ScrollCue.kindOf(value), ScrollCue.chanceOf(value));
            case CARVED -> carved(ScrollCue.kindOf(value));
            case FAILED -> failed(ScrollCue.kindOf(value), ScrollCue.chanceOf(value));
            case BLEND -> {
                view.face(show.source());
                Vec3 place = at(0, 25, -20);
                add(new ModelEffect("burst_blood").play(0, "idle", true).open(time -> time / 0.7).at(time -> place).scale(new double[]{0, 0.1}, new double[]{0.7, 0.4}, new double[]{1.3, 0.4}, new double[]{1.7, 0}).time(0, 1.7));
                bits(0, 2.4, (b, u) -> petals(b, place, u - 0.4, 40, 26, BLOOD));
            }
            case TRADE -> trade(Engraving.values()[(int) value]);
            case SIGN -> sign(Engraving.values()[(int) value]);

            case LIGHT -> light((int) value / 100, ScrollCue.kindOf((int) value % 100));
            case HOLY_PILLAR -> pillarOf(HOLY, "gold", "circle_judge");
            case BLOOD_PILLAR -> {
                pillarOf(FALLEN, "red", "circle_blood");
                add(decal("blood_pool").size(44).time(0.1, 3).grow(0.3));
            }
            case PRISM -> {
                double wide = blocks(5);
                add(decal("circle_judge").size(wide).time(0, value).grow(0.25).spin(30).alpha(0.7));
                bits(0, value, (b, u) -> {
                    double shown = Math.min(1, Math.min(u * 4, (value - u) * 3));
                    b.ring(at(0, 1, 0), wide / 2, 30, 2 * shown, PRISM, u * 0.8);
                    dust(b, at(0, 10, 0), u, shown, 26, wide * 0.34, 34, PRISM);
                });
            }
            case SPLINTERS -> bits(0, 0.9, (b, u) -> {
                b.burst(at(0, 14, 0), u, 50, STONE, 100, 0.8, 4.4);
                b.shock(Vec3.ZERO, blocks(value) * part(0, 0.35, u) * (u < 0.35 ? 1 : 0));
            });
            case PLANT -> plant("mark_pink", PINK);
            case BLOOD_PLANT -> {
                plant("mark_red", BLOOD);
                // 내 피가 실이 되어 꽃으로 흘러간다.
                if (!places.isEmpty()) bits(0, 0.8, (b, u) -> b.stream(places.get(0), at(0, height * 0.6, 0), u / 0.7, 26, FALLEN, 2.6));
            }
            case BURST -> {
                for (int i = 0; i < 3; i++) {
                    double angle = i * 2.1;
                    Vec3 place = at(Math.sin(angle) * 8, 14 + i * 7, Math.cos(angle) * 8);
                    add(new ModelEffect("mark_pink").open(time -> time / 0.4).at(time -> place).turn(time -> at(28, Math.toDegrees(angle), 0))
                            .scale(new double[]{0, 0}, new double[]{0.28, 1.1}, new double[]{0.95, 1.1}, new double[]{1.5, 0}).time(0, 1.5));
                }
                bits(0, 2.6, (b, u) -> petals(b, at(0, 18, 0), u, 44, blocks(value) * 0.75, PINK));
                add(decal("ring_pink").size(blocks(value * 2)).time(0, 0.5).grow(0.3));
            }
            case BLOOD_BURST -> {
                add(new ModelEffect("burst_blood").play(0, "idle", true).open(time -> time / 0.45).at(time -> at(0, 10, 0)).turn(time -> at(0, time * 40, 0))
                        .scale(new double[]{0, 0}, new double[]{0.28, 0.62}, new double[]{0.95, 0.62}, new double[]{1.6, 0}).time(0, 1.6), decal("ring_red").size(blocks(value * 2)).time(0, 0.5).grow(0.3));
                bits(0, 2.6, (b, u) -> petals(b, at(0, 18, 0), u, 80, blocks(value), BLOOD));
            }
            case HEAL -> {
                view.follow(show.source());
                Vec3 from = places.isEmpty() ? at(0, 20, -40) : places.get(0);
                Bits.Colors colors = colors(Engraving.values()[(int) value]);
                bits(0.3, 1.3, (b, u) -> b.stream(from, at(0, 20, 0), (u - 0.3) / 0.8, 16, colors, 3.4));
                add(parts("plus_heal", 5).at(0, 14, 0).spread(9, 8, 9).speed(0, 20, 0).size(7).time(0.8, 1.7));
            }
            case FIRE -> bits(0, 0.8, (b, u) -> {
                b.burst(at(0, height * 0.4, 0), u, 26, EMBER, 44, 0.7, 4, -40);
                b.ring(at(0, 2, 0), width * (0.8 + u), 16, 3 * (1 - u / 0.8), EMBER, u * 4);
            });
            case ICE -> {
                view.follow(show.source());
                add(decal("frost_floor").size(width * 4).time(0, value).grow(0.15).alpha(0.8));
                bits(0, 0.8, (b, u) -> b.burst(at(0, height * 0.5, 0), u, 30, ICE, 50, 0.7, 3.6));
            }
            case FIREWORK -> bits(0, 1, (b, u) -> {
                b.burst(at(0, 26, 0), u, 60, JEST, 100, 0.95, 3.4, 40);
                b.ring(at(0, 26, 0), blocks(value) * part(0, 0.3, u), 26, 3 * (1 - part(0.1, 0.5, u)), JEST, u * 3);
            });
            case GHOST -> {
                add(decal("circle_soul").size(46).time(0, 1.2).spin(60), pillar("cyan", Vec3.ZERO, 18, 60).time(0, 0.8));
                bits(0, 1.2, (b, u) -> b.souls(Vec3.ZERO, 12, height + 8, (int) (20 * (1 - u / 1.2)), WRAITH, 3));
            }
            case GHOST_LEFT -> bits(0, 1, (b, u) -> b.burst(at(0, height * 0.5, 0), u, 28, WRAITH, 26, 0.95, 3.2, -30));
            case GHOST_BURST -> {
                add(decal("ring_cyan").size(blocks(value * 2)).time(0, 0.5).grow(0.3), decal("scorch").size(40).time(0, 3).grow(0.05));
                bits(0, 1, (b, u) -> {
                    b.burst(at(0, height * 0.5, 0), u, 60, WRAITH, 100, 0.95, 5, 20);
                    b.shock(Vec3.ZERO, blocks(value) * part(0, 0.35, u) * (u < 0.35 ? 1 : 0));
                });
            }
            case BLOOD_FLOWER -> flower("flower_blood", BLOOD, "red");
            case MERCY_FLOWER -> flower("flower_mercy", WHITE, "gold");
        }
    }

    // ---- 새기기 ----

    /** 무기 위에 펼쳐져 빛을 모으며 두근거린다. */
    private void carve(Engraving kind, int chance) {
        view.face(show.source());
        double end = Carving.WAIT_TICKS / 20.0;
        Bits.Colors colors = colors(kind);
        add(scroll(kind, chance).open(time -> part(0.1, 0.9, time)).time(0, end)
                .at(time -> at(Math.sin(time * 50) * 0.7 * part(0.8, end, time), 8, -26)).scale(new double[]{0, 0}, new double[]{0.25, 0.34}, new double[]{end, 0.34}));
        add(decal("circle_forge").size(54).time(0, end).spin(80));
        bits(0, end, (b, u) -> {
            double near = part(0.4, end, u), pulse = 1 + 0.5 * Math.pow(Math.max(0, Math.sin(u * 9)), 4);
            for (int i = 0; i < 30; i++) {
                double k = (u * 0.9 + random(i)) % 1;
                b.put(at(0, 22, -26).add(around(i * 2.4 + u * 2, 34 * (1 - k), 26 * (random(i + 30) - 0.5) * (1 - k))), 2.2 * near * pulse * Math.sin(k * Math.PI), colors, i, u * 5);
            }
        });
    }

    private void carved(Engraving kind) {
        view.face(show.source());
        Bits.Colors colors = colors(kind);
        add(decal("circle_forge").size(64).time(0, 1.4).spin(120), decal("ring_white").size(90).time(0, 0.6).grow(0.2));
        bits(0, 1.8, (b, u) -> {
            b.burst(at(0, 24, -14), u, 70, colors, 70, 1.4, 3.6, 30);
            dust(b, at(0, 20, 0), u, 1 - part(1, 1.8, u), 30, 22, 44, colors);
        });
    }

    /** 가장자리부터 타서 재가 흩날린다. 무기는 그대로다. */
    private void failed(Engraving kind, int chance) {
        view.face(show.source());
        add(scroll(kind, chance).open(time -> 1 - 0.6 * part(0, 0.9, time)).time(0, 1).at(time -> at(0, 8 + 14 * part(0, 1, time), -26)).scale(new double[]{0, 0.34}, new double[]{0.3, 0.3}, new double[]{1, 0}),
                new ModelEffect("scroll_ash").play(0, "idle", true).time(0.7, 2.6).at(time -> at(0, 12 - 4 * part(0.7, 1.2, time), -24)).scale(new double[]{0.7, 0}, new double[]{1.1, 0.4}, new double[]{2.2, 0.4}, new double[]{2.6, 0}));
        bits(0, 2, (b, u) -> {
            for (int i = 0; i < 40; i++) {
                double k = (u - random(i)) / 0.9;
                if (k < 0 || k > 1) continue;
                b.put(at((random(i + 9) - 0.5) * 24 * (1 - 0.4 * k) + 3 * Math.sin(k * 7 + i), 36 - 28 * random(i) - 6 * k * k + 6 * k, -26 + 5 * Math.cos(k * 6 + i)), 2.4 * (1 - 0.6 * k), k < 0.35 ? EMBER : ASH, i, k * 8);
            }
        });
    }

    /** 재 열 장이 모루로 빨려 들고, 망치질에 그 보스의 주문서가 나온다. */
    private void trade(Engraving kind) {
        double hit = 2.2;
        Vec3 top = at(0, 25, 0);
        Bits.Colors colors = colors(kind);
        add(decal("circle_forge").size(96).time(0, 4).spin(36));
        for (int i = 0; i < 10; i++) {
            double turn = i * CIRCLE / 10, late = 0.7 + i * 0.1;
            add(new ModelEffect("scroll_ash").play(0, "idle", true).time(0, late + 0.6).turn(time -> at(0, time * 90, 0)).at(time -> {
                double k = part(late, late + 0.6, time);
                return mix(around(turn + time * 0.8, 38, 26 + 3 * Math.sin(time * 2 + turn * 3)), top, k).add(0, 14 * Math.sin(k * Math.PI), 0);
            }).scale(new double[]{0, 0}, new double[]{0.3, 0.3}, new double[]{late, 0.3}, new double[]{late + 0.6, 0.12}));
        }
        add(MythFigures.hammer(hit, true), sheet("hammer_spark").at(top).size(46).time(hit, hit + 0.25), decal("ring_gold").at(top).size(110).time(hit, hit + 0.4).grow(0), pillar("gold", Vec3.ZERO, 40, 110).time(hit, hit + 1.5));
        add(scroll(kind, 60).open(time -> part(hit + 0.2, hit + 0.9, time)).turn(time -> at(0, 0, 0)).time(hit, 4.2).at(time -> at(0, 26 + 4 * part(hit, hit + 0.8, time), 0))
                .scale(new double[]{hit, 0.05}, new double[]{hit + 0.5, 0.45}, new double[]{3.7, 0.45}, new double[]{4.2, 0}));
        bits(hit, 4.2, (b, u) -> {
            b.burst(top, u - hit, 60, ASH, 90, 1, 3.4, 90);
            dust(b, at(0, 44, 0), u, part(hit, hit + 0.6, u) * (1 - part(3.6, 4.2, u)), 24, 24, 40, colors);
        });
    }

    /** 조각들이 하늘로 올라가 문양이 되고, 움직이다가 가루로 내린다. 어디에 있든 저마다 보는 쪽의 하늘에 뜬다. */
    private void sign(Engraving kind) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        view.follow(player.getId());
        double born = 1.2, whole = 2.6, act = 3.6, end = 9, over = 10.6;
        Bits.Colors colors = colors(kind);
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot()), spot = view.local(show.origin().add(way.scale(SIGN_FAR)).add(0, SIGN_HIGH, 0));
        Vec3 low = spot.subtract(0, 36 * SIGN_SIZE, 0);
        double turn = Math.toDegrees(Math.atan2(spot.x, spot.z));
        SkyView.darken(over, 0.13F, kind.color);
        add(new ModelEffect("sign_" + kind.id()).aloft().play(0, "idle", true).play(act, "act", false).play(act + 3, "idle", true).turn(time -> at(0, turn + 6 * Math.sin(time * 0.5), 0))
                .at(time -> low.add(0, 14 * Math.sin(time * 0.9), 0)).time(born, over)
                .scale(new double[]{born, 0.02}, new double[]{whole, SIGN_SIZE * 1.05}, new double[]{whole + 0.4, SIGN_SIZE}, new double[]{end, SIGN_SIZE}, new double[]{over, 0.02}));
        bits(0, over, (b, u) -> {
            for (int i = 0; i < 90; i++) {
                double k = (u - 1.4 * random(i)) / 1.3;
                if (k <= 0 || k >= 1) continue;
                Vec3 goal = spot.add((random(i + 200) - 0.5) * 60 * SIGN_SIZE, (random(i + 300) - 0.5) * 60 * SIGN_SIZE, 0);
                b.put(mix(at(0, 60, 0), goal, k * k).add(around(k * 7 + i, 60 * Math.sin(k * Math.PI), 0)), 6 + 24 * k, colors, i, k * 9);
            }
            double falling = part(whole, whole + 1, u) * (1 - part(end + 0.6, over, u));
            for (int i = 0; i < 60; i++) {
                double k = (u * (0.1 + 0.05 * random(i)) + random(i + 400)) % 1;
                b.put(around(random(i + 500) * CIRCLE, 40 + 200 * random(i + 600), 170 * (1 - k)), 2.6 * falling * Math.min(1, Math.min(k, 1 - k) * 8), colors, i, u * 2 + i);
            }
        });
    }

    // ---- 때릴 때 ----

    /** 쌓인 수만큼 빛이 몸을 돈다. */
    private void light(int count, Engraving kind) {
        view.follow(show.source());
        Bits.Colors colors = colors(kind);
        bits(0, 1.6, (b, u) -> {
            for (int i = 0; i < count; i++) b.put(around(i * CIRCLE / 5 + u * 3, width * 0.8 + 6, height * 0.75), 4.5 * Math.min(1, (1.6 - u) * 3), colors, i, u * 4);
            b.burst(at(0, height * 0.7, 0), u, 10, colors, 30, 0.6, 2.4);
        });
    }

    private void pillarOf(Bits.Colors colors, String beam, String circle) {
        add(pillar(beam, Vec3.ZERO, 34, 260).time(0, 0.9), pillar(beam, Vec3.ZERO, 16, 260).time(0, 0.7), decal(circle).size(60).time(0, 1.4).grow(0.12).spin(60), decal("scorch").size(40).time(0.1, 3).grow(0.05));
        bits(0, 1.3, (b, u) -> {
            b.burst(at(0, 4, 0), u, 56, colors, 90, 1.1, 4.4, 60);
            b.shock(Vec3.ZERO, 40 * part(0, 0.35, u) * (u < 0.35 ? 1 : 0));
            for (int i = 0; i < 24; i++) b.put(around(i * 2.4, 13, (random(i) * 200 + u * 160) % 200), 3 * (1 - u / 1.3), colors, i, u * 6);
        });
    }

    /** 몸의 다섯 자리에 꽃이 피어 있다가, 죽으면 함께 사라진다. */
    private void plant(String mark, Bits.Colors colors) {
        if (!(source instanceof LivingEntity body)) return;
        view.weigh(SceneView.Weight.DECOR);
        view.follow(show.source());
        double[][] seats = {{0.3, 0.66, -30}, {-0.35, 0.5, 35}, {0.2, 0.98, 100}, {-0.3, 0.8, 200}, {0.4, 0.35, 160}};
        for (int i = 0; i < seats.length; i++) {
            double[] seat = seats[i];
            double born = i * 0.12, angle = Math.toRadians(seat[2]);
            add(new ModelEffect(mark).open(time -> (time - born) / 0.45).time(born, value).at(time -> {
                if (!body.isAlive()) return at(0, -900, 0);
                double facing = Math.toRadians(show.yaw() - body.yBodyRot) + angle + Math.PI;
                return around(facing, width * 0.52, height * seat[1]);
            }).turn(time -> at(-60, show.yaw() - body.yBodyRot + seat[2], 0)).scale(new double[]{born, 0}, new double[]{born + 0.3, HALF}, new double[]{value - 0.5, HALF}, new double[]{value, 0}));
        }
        bits(0, 1.4, (b, u) -> petals(b, at(0, height * 0.7, 0), u * 1.6, 10, 18, colors));
    }

    // ---- 클로리스가 남긴 꽃 ----

    /** 흩어진 꽃잎이 한 점으로 모여 꽃이 핀다. */
    private void flower(String model, Bits.Colors colors, String beam) {
        double born = 1.6, open = 3.4, end = 6;
        bits(0, end, (b, u) -> {
            petals(b, at(0, 34, 0), u, 90, 62, colors);
            for (int i = 0; i < 70; i++) {
                double k = (u - 0.4 - 0.5 * random(i)) / 0.9;
                if (k > 0 && k < 1) b.put(around(random(i) * CIRCLE + 5 * k * k, 100 * (0.4 + 0.7 * random(i + 20)) * Math.pow(1 - k, 1.3), 8 + (6 + 46 * random(i + 40)) * (1 - k)), 3 * (1 - 0.6 * k), colors, i, k * 9);
            }
            dust(b, at(0, 14, 0), u, part(born, open, u) * (1 - part(end - 0.8, end, u)), 24, 26, 40, colors);
        });
        add(new ModelEffect(model).play(0, "idle", true).open(time -> part(born + 0.2, open, time)).time(born, end)
                        .scale(new double[]{born, 0}, new double[]{born + 0.8, HALF}, new double[]{end - 0.6, HALF}, new double[]{end, 0}),
                pillar(beam, Vec3.ZERO, 26, 140).time(born, born + 1.4), decal("circle_spring").size(80).time(born, end).grow(0.4).spin(20));
    }
}
