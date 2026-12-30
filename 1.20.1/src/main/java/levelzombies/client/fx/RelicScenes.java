package levelzombies.client.fx;

import levelzombies.client.look.Acts;
import levelzombies.client.relic.Puppets;
import levelzombies.lord.Skill;
import levelzombies.net.Show;
import levelzombies.relic.JackClone;
import levelzombies.relic.RelicCue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

import static levelzombies.client.fx.Bits.GOLD;
import static levelzombies.client.fx.Bits.GREEN;
import static levelzombies.client.fx.Bits.PURPLE;
import static levelzombies.client.fx.Bits.RED;
import static levelzombies.client.fx.Bits.SOUL;
import static levelzombies.client.fx.Bits.mix;
import static levelzombies.client.fx.Bits.part;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lane;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.pillar;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.sheet;

/** 유물과 좀비 영혼의 장면. 도안에서 보여 준 것과 같은 순서다. 길이는 1/16블록, 앞은 -Z다. */
final class RelicScenes {
    private static final double CIRCLE = Math.PI * 2;
    private static final Bits.Colors SMOKE = new Bits.Colors(false, 0x6C4384, 0x9268A8, 0xF2E8CC, 0x4C2B62);
    private static final Bits.Colors PARTY = new Bits.Colors(true, 0xE8443C, 0x3F94EE, 0xFFE880, 0xFF9CCC, 0xFFFFFF);
    private static final Bits.Colors LIME = new Bits.Colors(true, 0x96DC28, 0xC8FF50, 0xF0FFB0);
    private static final Bits.Colors STONE = new Bits.Colors(false, 0xB0B4B0, 0x8C908C, 0xD4D8D0);
    private static final Bits.Colors PETAL = new Bits.Colors(true, 0xFF9CCC, 0xFFCCE4, 0x6CD4A0, 0xFFF0F8);
    private static final Bits.Colors FIRE = new Bits.Colors(true, 0xE0440C, 0xFF8420, 0xFFE470);
    private static final Bits.Colors WEB = new Bits.Colors(false, 0xF4F4F8, 0xDCDCE8);
    private static final Bits.Colors END = new Bits.Colors(true, 0xC060F0, 0xE8A8FF, 0x7020B0);
    private static final Bits.Colors GHOST = new Bits.Colors(true, 0x98ECF8, 0xD8FCFF, 0x4CB4DC);
    private static final Bits.Colors HUE = new Bits.Colors(true, 0xFF5C5C, 0xFFB040, 0xFFF060, 0x60E870, 0x58D0FF, 0x8C78FF, 0xFF70D8);
    private static final Bits.Colors[] SOULS = {GREEN, RED, Bits.VOLT, GHOST, FIRE};
    private static final String[] POTIONS = {"relic_potion_poison", "relic_potion_slow", "relic_potion_harm", "relic_potion_weak"};
    private static final String[] CARDS = {"relic_card_heart", "relic_card_spade", "relic_card_joker"};
    /** 두 배로 촘촘한 도안을 게임의 크기로 */
    private static final double HALF = 0.5;

    private final SceneView view;
    private final Show show;
    @Nullable
    private final Entity source;
    @Nullable
    private final Entity target;
    private final double value;
    private final List<Vec3> places;
    private final double height;

    RelicScenes(SceneView view, Show show, @Nullable Entity source, @Nullable Entity target) {
        this.view = view;
        this.show = show;
        this.source = source;
        this.target = target;
        value = show.seconds();
        places = show.places().stream().map(view::local).toList();
        height = source == null ? 30 : source.getBbHeight() * 16;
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

    private Vec3 place(int index) {
        return index < places.size() ? places.get(index) : at(0, 0, -40);
    }

    private static double blocks(double count) {
        return count * 16;
    }

    /** source의 몸을 따라다니는 자리 */
    private Effect.Place body(double share) {
        Vec3 still = at(0, height * share, 0);
        return source == null ? time -> still : view.on(source, share);
    }

    private void smoke(Vec3 place, double from, double size, Bits.Colors colors) {
        bits(from, from + 1.1, (b, u) -> b.burst(place, u - from, 46, colors, size * 1.6, 1.1, 6.5, 12));
    }

    /** 포물선으로 던진 것이 seconds 뒤에 떨어진다. */
    private static Vec3 lob(Vec3 from, Vec3 to, double k, double high) {
        return mix(from, to, k).add(0, Math.sin(k * Math.PI) * high, 0);
    }

    private ModelEffect model(String name, String look, double size) {
        return new ModelEffect(name).look(look).scale(new double[]{0, size});
    }

    private static int pick(Vec3 origin, int count) {
        return Math.floorMod((int) (origin.x * 7 + origin.z * 13), count);
    }

    // ---- 장면 ----

    void fill() {
        switch (RelicCue.of(show.number())) {
            case CATCH -> caught();
            case CAUGHT -> {
                view.follow(show.source());
                add(decal("circle_soul").size(48).time(0, 1.4).spin(60), decal("ring_cyan").size(80).time(0, 0.7).grow(0));
                bits(0, 1.2, (b, u) -> {
                    b.burst(at(0, height + 8, 0), u, 50, SOUL, 60, 1.1, 3.2);
                    b.burst(at(0, height + 8, 0), u, 16, GOLD, 40, 1.1, 3.2);
                });
            }
            case ESCAPED -> {
                add(decal("ring_red").size(70).time(0, 0.5).grow(0));
                bits(0, 0.9, (b, u) -> {
                    b.burst(at(0, 18, 0), u, 40, SOUL, 80, 0.8, 4);
                    b.burst(at(0, 18, 0), u, 20, RED, 60, 0.8, 3);
                });
            }
            case CALLED -> {
                add(decal("circle_necro").size(46).time(0, 1.6).spin(50), pillar("cyan", Vec3.ZERO, 22, 80).time(0, 0.9));
                bits(0, 1.4, (b, u) -> {
                    b.burst(at(0, 4, 0), u, 34, SOUL, 60, 1, 3.4);
                    b.souls(Vec3.ZERO, 14, 34, (int) (22 * (1 - u / 1.4)), SOUL, 3);
                });
            }
            case LEFT -> {
                add(decal("ring_cyan").size(44).time(0, 0.5).grow(0));
                bits(0, 1.1, (b, u) -> b.burst(at(0, 14, 0), u, 36, SOUL, 34, 1, 3.6, -30));
            }
            case REWARD -> {
                view.follow(show.source());
                bits(0, 1.2, (b, u) -> b.souls(Vec3.ZERO, 12, height + 12, (int) (14 * (1 - u / 1.2)), GREEN, 3));
            }
            case GROWN -> {
                view.follow(show.source());
                add(decal("circle_level").size(56).time(0, 1.4).spin(50), pillar("gold", Vec3.ZERO, 26, 90).time(0, 1.1),
                        parts("arrow_up", 8).at(0, 10, 0).spread(9, 5, 9).speed(0, 30, 0).size(9).time(0, 1.6));
            }
            case FUSE -> {
                add(decal("circle_overlord").size(120).time(0, 3).grow(0.6).spin(50), decal("circle_gate").size(76).time(0.2, 3).spin(-80), pillar("purple", Vec3.ZERO, 60, 170).time(1.1, 2.6));
                bits(0, 3, (b, u) -> {
                    double near = part(0, 1.3, u);
                    for (int i = 0; i < 3; i++) {
                        double angle = i * CIRCLE / 3 + u * (1.5 + near * 6), far = 46 * (1 - near);
                        for (int j = 0; j < 8 && near < 1; j++) b.put(at(Math.sin(angle - j * 0.09) * far, 30 + 10 * near, Math.cos(angle - j * 0.09) * far), 7 - j * 0.8, SOUL, j, u * 6);
                    }
                    b.burst(at(0, 40, 0), u - 1.3, 80, PURPLE, 90, 1.2, 5, 30);
                    b.burst(at(0, 40, 0), u - 1.3, 40, SOUL, 70, 1.2, 4, 0);
                });
            }

            case WEB -> {
                add(decal("circle_soul").size(40).time(0, 2).grow(0.1).alpha(0.4));
                bits(0, 2, (b, u) -> {
                    for (int i = 0; i < 8; i++) {
                        double angle = i * CIRCLE / 8;
                        Vec3 end = at(Math.sin(angle) * 18, 1, Math.cos(angle) * 18);
                        b.line(at(0, height * 0.7, 0), end, 9, 1.4 * Math.min(1, (2 - u) * 3), WEB, u * 8);
                    }
                    for (int ring = 1; ring < 4; ring++) b.ring(Vec3.ZERO, ring * 5.5, 10 + ring * 5, 1.3 * Math.min(1, (2 - u) * 3), WEB, 0);
                });
            }
            case LIGHTNING -> {
                add(decal("scorch").size(36).time(0, 3).grow(0.05), decal("ring_yellow").size(56).time(0, 0.4).grow(0),
                        sheet("bolt").at(0, 45, 0).size(30).standing().time(0, 0.28), parts("spark_yellow", 12).at(0, 8, 0).jitter(60, 50, 60).size(8).life(0.5).burst(0));
                bits(0, 0.3, (b, u) -> b.bolt(at(0, 170, 0), at(0, 2, 0), 1, 3));
            }
            case SLASH_WIDE -> bits(0, 0.45, (b, u) -> {
                for (int i = 0; i < 26; i++) {
                    double k = i / 25.0, angle = (k - 0.5) * 2.6, far = blocks(value) * 0.7, shown = part(k * 0.14, k * 0.14 + 0.05, u) * (1 - part(0.2, 0.45, u));
                    b.put(at(-Math.sin(angle) * far, 18 + 5 * Math.sin(k * 6), -Math.cos(angle) * far), 5 * shown, END, i, u * 4 + i);
                }
            });
            case FIRE_RAIN -> fireRain();
            case SLAM -> {
                double size = blocks(value);
                add(decal("crack").size(size * 1.6).time(0, 3).grow(0.1));
                bits(0, 0.9, (b, u) -> {
                    b.shock(Vec3.ZERO, size * part(0, 0.45, u) * (u < 0.45 ? 1 : 0));
                    b.burst(at(0, 3, 0), u, 40, Bits.DUST, 80, 0.85, 7);
                });
            }
            case ROAR -> {
                Puppets.act(source, Skill.ROAR);
                for (int i = 0; i < 3; i++) add(decal("ring_purple").size(blocks(value * 2)).time(i * 0.22, i * 0.22 + 0.7));
                bits(0, 1, (b, u) -> b.steam(at(0, height * 0.8, -10), 2.5, 20, PURPLE, 60, 4));
            }
            case RIDERS -> riders();
            case PRAYER -> {
                add(pillar("green", Vec3.ZERO, 46, 170).time(0, 1.8), decal("circle_revive").size(80).time(0, 2).spin(40));
                bits(0, 1.8, (b, u) -> {
                    b.stream(place(0).add(0, 20, 0), at(0, 20, 0), u / 1.2, 40, GREEN, 4);
                    b.souls(Vec3.ZERO, 16, 40, 20, GOLD, 3);
                });
            }
            case COMMAND -> {
                Puppets.act(source, "rally", 0.6);
                for (int i = 0; i < 2; i++) add(decal("ring_gold").size(blocks(value * 1.4)).time(i * 0.25, i * 0.25 + 0.8).grow(0));
                add(decal("circle_command").size(70).time(0, 1.6).spin(20), parts("arrow_up", 10).at(0, 12, 0).spread(20, 4, 20).speed(0, 30, 0).size(10).time(0, 1.6));
            }
            case DASH -> {
                view.follow(show.source());
                bits(0, value + 0.4, (b, u) -> b.steam(at(0, 6, 8), 3, 16, u < value ? GHOST : Bits.DUST, 40, 4));
                Puppets.act(source, "charge", 1.1);
            }

            case SOCKET -> {
                view.follow(show.source());
                Bits.Colors colors = SOULS[Math.floorMod((int) value, SOULS.length)];
                add(decal("circle_forge").size(54).time(0, 1.3).spin(80), decal("ring_white").size(70).time(0.5, 1).grow(0));
                bits(0, 1.4, (b, u) -> {
                    double angle = u * 9, far = 24 * (1 - part(0, 0.5, u));
                    if (u < 0.5) for (int i = 0; i < 9; i++) b.put(at(Math.sin(angle - i * 0.2) * far, 22 + 6 * u, Math.cos(angle - i * 0.2) * far), 5 - i * 0.5, colors, i, u * 5);
                    b.burst(at(0, 24, 0), u - 0.5, 46, colors, 60, 0.9, 3.6);
                });
            }
            case BLEED -> bits(0, 0.7, (b, u) -> b.burst(at(0, height * 0.6, 0), u, (int) (4 + 5 * value), RED, 34, 0.65, 2.6));
            case HEAL -> {
                view.follow(show.source());
                if (target != null) Puppets.act(target, "heal", 0.7);
                add(parts("plus_heal", 6).at(0, 14, 0).spread(9, 8, 9).speed(0, 20, 0).size(7).time(0, 1));
                bits(0, 0.6, (b, u) -> b.stream(place(0).add(0, 18, 0), at(0, 18, 0), u / 0.6, 14, GREEN, 3));
            }
            case BANNER -> banner();
            case RIDE -> {
                view.face(show.source());
                add(new ModelEffect("skeleton_horse").at(time -> at(0, -4, 6)).scale(new double[]{0, 0}, new double[]{0.1, 1}, new double[]{value, 1}, new double[]{value + 0.25, 0}).play(0, "walk", true).time(0, value + 0.25));
                bits(0, value + 0.5, (b, u) -> {
                    b.steam(at(0, 6, 18), 3, 24, GHOST, 40, 4);
                    if (u < value) for (int i = 0; i < 16; i++) b.put(at((random(i) - 0.5) * 40, random(i + 9) * 36, -30 + (u * 260 + random(i + 30) * 90) % 90), 2, GHOST, i, 0);
                });
            }

            case GAZE -> {
                view.face(show.source());
                add(decal("cone_gaze").at(at(0, 0, -blocks(5))).size(blocks(10)).time(0, value).grow(0.3).alpha(0.7), decal("circle_gaze").size(40).time(0, value).spin(40));
                bits(0, value, (b, u) -> {
                    for (int i = 0; i < 34; i++) {
                        double k = (u * 1.5 + random(i)) % 1, spread = (random(i + 40) - 0.5) * 1.1;
                        b.put(at(Math.sin(spread) * k * 150, 24 - 10 * k + Math.sin(u * 9 + i) * 3, -Math.cos(spread) * k * 150 - 8), 2.6 * (1 - k * 0.6), LIME, i, u * 3 + i);
                    }
                });
            }

            case BOX -> box(Vec3.ZERO, 0, 0.6);
            case SHOW -> {
                add(decal("circle_wine").size(90).time(0, 1.6).spin(60));
                bits(0, 1.4, (b, u) -> b.burst(at(0, 34, 0), u, 90, PARTY, 90, 1.3, 3.2, 60));
            }
            case JACK_LEFT -> smoke(at(0, 16, 0), 0, 24, SMOKE);
            case SWAP -> {
                Bits.Colors colors = source instanceof JackClone || source instanceof net.minecraft.world.entity.player.Player ? SMOKE : END;
                smoke(at(0, 16, 0), 0, 20, colors);
                smoke(place(0).add(0, 16, 0), 0, 20, colors);
            }
            case POTION -> {
                Acts.play(show.source(), "throw", 0.25);
                potion(at(6, 26, -6), place(0), 0, value, pick(show.origin(), POTIONS.length));
            }
            case CARD -> cards();
            case TRICK -> {
                Acts.play(show.source(), "laugh", 0);
                add(decal("target_red").size(70).time(0, 1.3).pulse(0.05));
                box(Vec3.ZERO, 0, 1.3);
            }
            case PULL -> {
                Acts.play(show.source(), "pull", 0);
                add(decal("circle_pull").size(blocks(value * 2)).time(0, 1).spin(-200));
                bits(0, 1, (b, u) -> {
                    for (int i = 0; i < 48; i++) {
                        double k = (u * 1.6 + random(i)) % 1, angle = random(i + 20) * CIRCLE + k * 2, far = blocks(value) * (1 - k);
                        b.put(at(Math.sin(angle) * far, 6 + 12 * k, Math.cos(angle) * far), 3, PARTY, i, k * 6);
                    }
                });
            }
            case MIMIC_TAKEN -> {
                view.follow(show.source());
                bits(0, 1.4, (b, u) -> {
                    b.stream(place(0).add(0, 30, 0), at(0, 28, 0), u, 40, LIME, 4);
                    b.burst(at(0, 28, 0), u - 0.8, 24, PURPLE, 40, 0.6, 3);
                });
            }
            case MIMIC_PETRIFY -> {
                add(decal("cone_gaze").at(at(0, 0, -blocks(value / 2))).size(blocks(value)).time(0, 1.4).grow(0.2), decal("circle_gaze").size(56).time(0, 1.4).spin(80));
                bits(0, 1.3, (b, u) -> {
                    for (int i = 0; i < 5; i++) b.line(at(0, 26, -4), at((i - 2) * 34, 14, -blocks(value) + Math.abs(i - 2) * 16), 30, 4 * (1 - part(0.8, 1.3, u)), LIME, part(0, 0.25, u));
                    b.burst(at(0, 14, -blocks(value * 0.7)), u - 0.2, 50, STONE, 90, 1, 4);
                });
            }
            case MIMIC_FLOWERS -> {
                add(decal("circle_spring").size(120).time(0, 1.8).spin(30));
                for (int i = 0; i < places.size(); i++) flower(place(i), 0.1 + i * 0.04, 0.7, i);
            }
            case ENCORE -> {
                bits(0, value + 1.3, (b, u) -> {
                    if (u > value * 0.5 && u < value) for (int i = 0; i < 26; i++) {
                        double angle = i / 26.0 * CIRCLE + u * 5;
                        b.put(at(Math.sin(angle) * 28, 3 + 10 * random(i), Math.cos(angle) * 28), 4, PARTY, i, angle);
                    }
                    b.burst(at(0, 30, 0), u - value, 110, SMOKE, 120, 1.2, 9, 20);
                    b.burst(at(0, 50, 0), u - value, 90, PARTY, 130, 1.3, 4);
                });
                add(decal("circle_wine").size(150).time(value, value + 2).spin(60));
            }
            case GIANT_THROW -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 goal = i == 0 ? place(0) : place(0).add((random(show.origin().x + i) - 0.5) * 60, 0, (random(show.origin().z + i * 3) - 0.5) * 60);
                    potion(at(i % 2 == 0 ? 26 : -26, 58, -10), goal, i * 0.08, value, pick(show.origin(), POTIONS.length) + i);
                }
            }
            case GIANT_END -> smoke(at(0, 34, 0), 0, 60, SMOKE);

            case FLOWER -> flower(place(0), 0, value, pick(show.origin(), 5));

            case DROPPED -> bits(0, 1.3, (b, u) -> {
                b.burst(at(0, 14, 0), u, 50, STONE, 70, 1, 4);
                b.burst(at(0, 14, 0), u, 40, GOLD, 80, 1.2, 3.4, 40);
            });
            case EXCHANGED -> {
                view.follow(show.source());
                add(pillar("rainbow", Vec3.ZERO, 40, 220).time(0, 2.4), decal("circle_judge").size(80).time(0, 2.4).spin(50));
                for (int i = 0; i < 10; i++) {
                    int index = i;
                    add(new ModelEffect("boss_token").at(time -> {
                        double k = part(0, 1.1, time), angle = index * CIRCLE / 10 + time * 5;
                        return at(Math.sin(angle) * 34 * (1 - k), 10 + 26 * k, Math.cos(angle) * 34 * (1 - k));
                    }).turn(time -> at(0, time * 300, 0)).scale(new double[]{0, 0.26}, new double[]{0.9, 0.26}, new double[]{1.1, 0}).play(0, "idle", true).time(0, 1.1));
                }
                bits(1, 2.6, (b, u) -> b.burst(at(0, 34, 0), u - 1.1, 90, HUE, 100, 1.4, 4, 50));
            }
        }
    }

    // ---- 왕관 ----

    /** 몹이 빛 덩어리가 되어 흔들리다가 왕관으로 빨려 들어간다. 실패하면 value초에 깨진다. */
    private void caught() {
        Vec3 ball = place(0);
        double suck = 0.55;
        add(decal("circle_soul").at(at(ball.x, 1, ball.z)).size(46).time(0, value).spin(70));
        bits(0, value + 0.1, (b, u) -> {
            b.burst(ball, u, 40, SOUL, 60, 0.6, 4);
            Vec3 crown = at(0, height + 6, 0);
            // 16, 28, 40틱에 흔들린다.
            double shake = 0;
            for (double beat : new double[]{0.8, 1.4, 2}) shake += Math.sin((u - beat) * 40) * Math.max(0, 1 - Math.abs(u - beat - 0.12) / 0.14);
            Vec3 core = mix(ball, crown, part(value - suck, value, u) * (value > 2.7 ? 1 : 0)).add(shake * 5, Math.abs(shake) * 2, 0);
            double size = 11 * part(0, 0.3, u) * (value > 2.7 ? 1 - 0.6 * part(value - suck, value, u) : 1);
            b.put(core, size, SOUL, 1, u * 2);
            b.put(core, size * 1.25, SOUL, 0, -u * 2 + 0.6);
            for (int i = 0; i < 12; i++) {
                double angle = i * CIRCLE / 12 + u * 4;
                b.put(core.add(Math.sin(angle) * size, Math.sin(angle * 2 + u) * 4, Math.cos(angle) * size), 2.4, SOUL, i, angle);
            }
            b.line(core, crown, 22, 1.2 + 0.8 * Math.sin(u * 20), SOUL, part(0.1, 0.4, u));
        });
    }

    private void fireRain() {
        double size = blocks(value);
        add(decal("target_red").size(size * 2).time(0, 2.2).grow(0.4), decal("scorch").size(size * 1.8).time(0.8, 5).grow(0.6));
        bits(0, 2.6, (b, u) -> {
            for (int i = 0; i < 22; i++) {
                double start = 0.45 + i * 0.075, k = (u - start) / 0.35, angle = random(i) * CIRCLE, far = Math.sqrt(random(i + 40)) * size * 0.9;
                Vec3 goal = at(Math.sin(angle) * far, 2, Math.cos(angle) * far), sky = goal.add(30, 130, 0);
                if (k > 0 && k < 1) for (int j = 0; j < 6; j++) b.put(mix(sky, goal, Math.max(0, k - j * 0.05)), 7 - j, FIRE, j, u * 9 + j);
                b.burst(goal, u - start - 0.35, 12, FIRE, 40, 0.5, 4);
            }
        });
    }

    /** 유령 말 셋이 나란히 지나간다. */
    private void riders() {
        Vec3 goal = at(0, 0, -blocks(value));
        for (int i = -1; i <= 1; i++) {
            double side = i * 34, late = Math.abs(i) * 0.1;
            add(lane("lane_ghost", at(side, 0, 0), goal.add(side, 0, 0), 26).time(0, 1),
                    new ModelEffect("skeleton_horse").at(time -> mix(at(side, 0, 10), goal.add(side, 0, 0), part(0.3 + late, 1.1 + late, time))).play(0, "walk", true)
                            .scale(new double[]{0, 0}, new double[]{0.25, 1}, new double[]{1.05 + late, 1}, new double[]{1.25 + late, 0}).time(0, 1.25 + late));
        }
        bits(0.2, 1.4, (b, u) -> {
            for (int i = -1; i <= 1; i++) b.steam(mix(at(i * 34, 8, 16), goal.add(i * 34, 8, 6), part(0.3, 1.1, u)), 3, 18, GHOST, 40, 5);
        });
    }

    private void banner() {
        double shown = value;
        add(new ModelEffect("war_banner").at(time -> Vec3.ZERO).scale(new double[]{0, 0}, new double[]{0.2, 1.1}, new double[]{0.3, 1}, new double[]{shown - 0.3, 1}, new double[]{shown, 0}).play(0, "idle", true).time(0, shown),
                decal("circle_command").size(blocks(16)).time(0, shown).grow(0.6).spin(14).alpha(0.8), decal("ring_gold").size(blocks(18)).time(0, 0.7).grow(0),
                parts("arrow_up", (int) (shown * 6)).at(0, 4, 0).spread(90, 0, 90).speed(0, 26, 0).size(9).life(1.1).time(0.3, shown));
        bits(0, 0.8, (b, u) -> b.burst(at(0, 4, 0), u, 40, FIRE, 70, 0.75, 4));
    }

    // ---- 가면 ----

    /** 상자가 덜컹거리다 pop초에 용수철 주먹이 튀어나온다. */
    private void box(Vec3 place, double from, double pop) {
        add(new ModelEffect("relic_trickbox").at(time -> place).scale(new double[]{from, 0}, new double[]{from + 0.12, HALF * 1.1}, new double[]{pop + 1.1, HALF * 1.1}, new double[]{pop + 1.3, 0})
                .play(from, "rattle", true).play(pop, "pop", false).time(from, pop + 1.3));
        smoke(place.add(0, 14, 0), from, 18, SMOKE);
        bits(pop, pop + 1.1, (b, u) -> b.burst(place.add(0, 18, 0), u - pop, 70, PARTY, 90, 1, 3.4));
    }

    private void potion(Vec3 from, Vec3 to, double start, double flight, int color) {
        String look = POTIONS[Math.floorMod(color, POTIONS.length)];
        Bits.Colors splash = new Bits.Colors[]{GREEN, GHOST, RED, SMOKE}[Math.floorMod(color, POTIONS.length)];
        double land = start + flight;
        add(model("relic_potion", look, HALF).at(time -> lob(from, to, part(start, land, time), 34)).turn(time -> at((time - start) * 700, 0, (time - start) * 260)).time(start, land));
        add(decal(new String[]{"ring_green", "ring_blue", "ring_red", "ring_purple"}[Math.floorMod(color, POTIONS.length)]).at(to).size(blocks(5)).time(land, land + 0.5).grow(0));
        bits(land, land + 0.9, (b, u) -> b.burst(to.add(0, 3, 0), u - land, 40, splash, 60, 0.85, 4));
    }

    private void cards() {
        Acts.play(show.source(), "cards", 0.35);
        for (int i = 0; i < places.size(); i++) {
            for (int j = 0; j < 3; j++) {
                double start = j * 0.15, land = start + value;
                Vec3 goal = place(i).add((j - 1) * 5, 16, 0);
                String look = CARDS[source instanceof JackClone clone && clone.color() == JackClone.BLACK ? 2 : (i + j) % 2];
                int turned = j;
                add(model("relic_card", look, HALF * 1.2).at(time -> mix(at(0, 28, -8), goal, part(start, land, time)))
                        .turn(time -> at(90, (time - start) * 1100 + turned * 40, 0)).time(start, land));
                bits(land, land + 0.4, (b, u) -> b.burst(goal, u - land, 10, look.endsWith("joker") ? PURPLE : RED, 40, 0.4, 2.6));
            }
        }
    }

    // ---- 날개 ----

    /** 꽃이 돌며 떨어져 터진다. */
    private void flower(Vec3 goal, double from, double fall, int index) {
        Vec3 start = goal.y < -8 ? Vec3.ZERO : goal.add(0, 90, 0);
        double land = from + fall;
        bits(from, land + 1, (b, u) -> {
            double k = part(from, land, u);
            if (u < land) {
                Vec3 now = mix(start, goal, k * k);
                b.put(now, 3.4, GOLD, index, u * 3);
                for (int i = 0; i < 6; i++) {
                    double angle = i * CIRCLE / 6 + u * 5;
                    b.put(now.add(Math.sin(angle) * 3.6, 0, Math.cos(angle) * 3.6), 3, PETAL, i / 2 + index, angle);
                }
            }
            b.burst(goal.add(0, 3, 0), u - land, 46, PETAL, 76, 0.95, 4);
            b.burst(goal.add(0, 3, 0), u - land, 14, GOLD, 50, 0.8, 3);
        });
        add(decal("ring_pink").at(goal).size(blocks(5.5)).time(land, land + 0.5).grow(0), decal("ring_pink").at(goal).size(26).time(from + fall * 0.4, land).grow(0.2).pulse(0.1));
    }
}
