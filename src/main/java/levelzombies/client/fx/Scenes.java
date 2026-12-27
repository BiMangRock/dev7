package levelzombies.client.fx;

import levelzombies.ability.BodySize;
import levelzombies.client.look.Acts;
import levelzombies.lord.Skill;
import levelzombies.mob.SnakeCue;
import levelzombies.net.Scene;
import levelzombies.net.Show;
import levelzombies.relic.RelicCue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.Effect.beam;
import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lane;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.pillar;
import static levelzombies.client.fx.Effect.ray;
import static levelzombies.client.fx.Effect.sheet;

/**
 * 장면마다 어떤 이펙트가 언제 어디에 나오는지. 길이는 1/16블록, 시간은 초, 앞은 -Z다.
 * 발동하는 장면은 발동한 순간이 0초다.
 */
final class Scenes {
    static final double CIRCLE = Math.PI * 2;
    /** 갈라진 땅과 그을린 자국이 남는 시간 */
    static final double MARK = 5;

    final SceneView view;
    final Show show;
    final Entity source;
    final Entity target;
    /** 준비 시간 */
    final double end;
    private final double scale;
    final List<Vec3> places;

    private Scenes(Show show) {
        this.show = show;
        source = Minecraft.getInstance().level.getEntity(show.source());
        target = Minecraft.getInstance().level.getEntity(show.target());
        scale = source instanceof LivingEntity body && isOnBody(show) ? BodySize.scale(body) : 1;
        view = new SceneView(new Spot(show.origin(), show.yaw(), scale), show.origin(), show.source(), isCast(show), EffectScreen.now());
        end = show.seconds();
        places = show.places().stream().map(view::local).toList();
    }

    /** 시전하던 좀비가 멈추거나 죽으면 사라지는 준비 표시인가. 번개, 매혹, 폭발은 표시한 뒤에는 막을 수 없다. */
    private static boolean isCast(Show show) {
        Scene scene = show.scene();
        if (scene == Scene.LORD) return show.number() < Skill.values().length;
        if (scene == Scene.RELIC) return RelicCue.of(show.number()) == RelicCue.GAZE;
        if (scene == Scene.SERPENT) return show.number() == SnakeCue.ROCK.ordinal() || show.number() == SnakeCue.COIL.ordinal();
        return switch (scene) {
            case ZEUS_READY, CHARM_READY, EXPLODE_READY -> false;
            case GAZE, PULL, TOTEM, COILED -> true;
            default -> scene.name().endsWith("_READY");
        };
    }

    /** 땅의 한 자리가 아니라 몹에게서 벌어지는 장면만 몸 크기를 따른다. */
    private boolean isOnBody(Show show) {
        return source.position().distanceToSqr(show.origin()) < 1;
    }

    static SceneView create(Show show) {
        Scenes scenes = new Scenes(show);
        scenes.fill();
        return scenes.view;
    }

    void add(Effect... effects) {
        view.add(effects);
    }

    /** 블록 수를 장면의 길이로 */
    double blocks(double count) {
        return count * 16 / scale;
    }

    Vec3 place(int index) {
        return index < places.size() ? places.get(index) : Vec3.ZERO;
    }

    Effect.Place targetPlace(double height) {
        if (target != null) return view.on(target, height);
        Vec3 place = place(0).add(0, 32 * height, 0);
        return time -> place;
    }

    private void fill() {
        int id = show.source();
        switch (show.scene()) {
            case STOP -> { }
            case LORD -> new LordScenes(view, show, source).fill();
            case SERPENT -> new SnakeScenes(view, show, source).fill();
            case CHLORIS -> new ChlorisScenes(view, show, source).fill();
            case RELIC -> new RelicScenes(view, show, source, target).fill();
            case GROVE -> new GroveScenes(view, show, source, target).fill();

            case RAISE_READY -> {
                Acts.ready(id, "summon", end);
                raiseReady();
            }
            case RAISE -> {
                Acts.play(id, "summon", 0.7);
                raise();
            }
            case SACRIFICE -> sacrifice();
            case HARVEST -> harvest();
            case OVERLORD_READY -> {
                Acts.ready(id, "summon", end);
                overlordReady();
            }
            case OVERLORD -> {
                Acts.play(id, "summon", 0.7);
                overlord();
            }

            case HEAL_READY -> {
                Acts.ready(id, "heal", end);
                healReady();
            }
            case HEAL -> {
                Acts.play(id, "heal", 0.7);
                heal();
            }
            case HEALED -> healed();
            case PRAYER -> prayer();
            case REVIVE_READY -> {
                Acts.ready(id, "heal", end);
                reviveReady();
            }
            case REVIVE -> {
                Acts.play(id, "heal", 0.7);
                revive();
            }

            case SLASH_READY -> {
                Acts.ready(id, "slash", end);
                add(decal("cone_slash").at(new Vec3(0, 0, -28)).size(56).time(0, end + 0.1).grow(0.15), warning("warn_red", 46));
            }
            case SLASH -> {
                Acts.play(id, "slash", 0.8);
                slash();
            }
            case OFFERING_READY -> {
                Acts.ready(id, "offering", end);
                for (Vec3 place : places) {
                    add(decal("circle_blood").at(place).size(60).time(0.1, end + 1).spin(-45),
                            parts("blood_drop", 14).at(place.add(0, 2, 0)).spread(22, 0, 22).speed(0, 40, 0).gravity(90).size(6).life(0.6).time(0.2, end + 0.4));
                }
            }
            case OFFERING -> {
                Acts.play(id, "offering", 0.9);
                for (Vec3 place : places) offering(place);
            }
            case FEAST_READY -> {
                Acts.ready(id, "offering", end);
                add(decal("circle_feast").size(200).time(0, end + 15).spin(14).grow(1.2));
                for (int i = 0; i < 3; i++) add(decal("ring_red").size(260).time(0.2 + i * 0.5, 1.1 + i * 0.5).grow(0));
            }
            case FEAST -> {
                Acts.play(id, "offering", 0.9);
                add(decal("ring_red").size(260).time(0, 0.9).grow(0), pillar("red", Vec3.ZERO, 40, 130).time(0, 1.2));
            }
            case FEAST_KILL -> add(blood(new Vec3(0, 18, 0), 0), decal("blood_pool").size(40).time(0.2, MARK).grow(0.3));

            case RALLY_READY -> {
                Acts.ready(id, "rally", end);
                add(decal("circle_command").size(blocks(show.number() * 2)).time(0, end + 3).spin(12).grow(0.9));
            }
            case RALLY -> {
                Acts.play(id, "rally", 0.6);
                for (int i = 0; i < 3; i++) add(decal("ring_gold").size(blocks(show.number() * 2.6)).time(i * 0.3, i * 0.3 + 0.8).grow(0));
                for (int i = 0; i < 4; i++) {
                    double from = i * 0.2;
                    add(sheet("ring_gold").at(time -> new Vec3(0, 34, -14 - (time - from) * 60)).size(34).time(from, from + 0.5));
                }
            }
            case RALLIED -> {
                view.follow(id);
                add(parts("arrow_up", 9).at(0, 10, 0).spread(9, 5, 9).speed(0, 30, 0).size(10).time(0, 2.4), decal("ring_red").size(44).time(0, 0.6).grow(0));
            }
            case REVENGE -> add(decal("ring_red").size(blocks(show.number() * 2.4)).time(0.3, 1.1).grow(0),
                    decal("ring_red").size(blocks(show.number() * 2.4)).time(0.5, 1.3).grow(0), pillar("red", Vec3.ZERO, 46, 130).time(0.25, 1.3));
            case ASSAULT_READY -> {
                Acts.ready(id, "rally", end);
                assaultReady();
            }
            case ASSAULT -> {
                Acts.play(id, "rally", 0.6);
                assault();
            }

            case THROW_READY -> {
                Acts.ready(id, "throw", end);
                throwReady("teal");
            }
            case THROW -> Acts.play(id, "throw", 0.8);
            case STORM_READY -> {
                Acts.ready(id, "storm", end);
                throwReady("yellow");
            }
            case STORM -> Acts.play(id, "storm", 0.85);
            case TRIDENT_LANDED -> landed(show.number() > 0);
            case BOLT -> bolt(40, 46);
            case STORM_EYE -> stormEye();

            case VOLLEY_READY -> {
                Acts.ready(id, "volley", end);
                add(decal("target_red").at(targetPlace(0)).size(30).time(0, end + 1).pulse(0.03),
                        decal("bracket_red").at(targetPlace(0)).size(34).time(0, end + 0.12).scale(new double[]{0, 2.6}, new double[]{end, 1}));
                if (!places.isEmpty()) add(lane("aim_red", place(0).normalize().scale(14), place(0), 3).time(0, end + 0.3).speed(1.4));
            }
            case VOLLEY -> Acts.play(id, "volley", 0.4);
            case CHARGE_READY -> {
                Acts.ready(id, "charge", end);
                add(lane("lane_red", new Vec3(0, 0, -10), place(0), 46).time(0, end + 0.9), warning("warn_red", 40));
            }
            case CHARGE -> {
                Acts.play(id, "charge", 1.1);
                view.follow(id);
                add(decal("crack").size(44).time(0, 0.3).grow(0.05),
                        parts("dust", 30).at(0, -14, 8).spread(8, 1, 6).speed(0, 14, 10).size(15).life(0.6).time(0, show.seconds() + 0.6),
                        parts("rage_flame", 14).at(0, -8, 12).spread(6, 3, 4).size(9).life(0.4).time(0, show.seconds() + 0.4));
            }
            case TRAMPLE -> add(impact(20, 38, 0));
            case BERSERK -> {
                Acts.play(id, "stand", 0);
                berserk();
            }
            case CAVALRY_READY -> {
                Acts.ready(id, "charge", end);
                for (int i = 0; i + 1 < places.size(); i += 2) {
                    boolean own = i == 0;
                    add(lane(own ? "lane_red" : "lane_ghost", places.get(i), places.get(i + 1), 30).time(own ? 0.1 : 0.2 + i * 0.05, end + 1.1));
                    if (!own) add(decal("circle_soul").at(places.get(i)).size(40).time(0.1 + i * 0.05, end).spin(60));
                }
            }

            case ZEUS_HIT -> add(sheet("bolt").at(0, 32, 0).size(13).standing().time(0, 0.2),
                    parts("spark_yellow", 6).at(0, 18, 0).jitter(40, 30, 40).size(7).life(0.4).burst(0));
            case ZEUS_READY -> {
                Acts.pose(id, "call", end);
                add(decal("circle_zeus").size(blocks(show.number() * 2)).time(0, end + 0.3).spin(90));
                target("yellow", Vec3.ZERO, end, 26);
            }
            case ZEUS -> {
                bolt(42, 60);
                add(sheet("impact").at(0, 10, 0).size(52).time(0, 0.25), decal("ring_yellow").size(96).time(0, 0.5).grow(0),
                        parts("spark_yellow", 22).at(0, 8, 0).jitter(90, 60, 90).size(11).life(0.6).burst(0));
            }
            case HADES_DOWN -> hadesDown();
            case HADES_UP -> add(pillar("cyan", Vec3.ZERO, 42, 130).time(0, 1.1), decal("ring_cyan").size(120).time(0, 0.7).grow(0),
                    decal("circle_hades").size(72).time(0, 1.4).grow(0).spin(45));
            case WAVE -> wave();
            case MIDAS -> {
                view.follow(id);
                add(sheet("impact").at(0, 20, 0).size(26).time(0, 0.25), decal("ring_gold").size(50).time(0, 0.5).grow(0),
                        parts("coin", 12).at(0, 20, 0).jitter(40, 24, 34).speed(0, 34, 0).gravity(130).size(6).life(0.9).animate(12).burst(0));
            }
            case CLOCK -> clock();
            case NYX -> {
                view.follow(id);
                add(decal("ring_purple").size(80).time(0, 0.6).grow(0),
                        parts("spark_purple", 60).at(0, 30, 0).spread(22, 6, 8).speed(0, -14, 0).size(8).life(1).time(0, 4));
            }
            case APOLLO_READY -> {
                Acts.pose(id, "aim", end);
                Effect.Place goal = beyond(targetPlace(0.6));
                add(lane("aim_yellow", time -> new Vec3(0, 0, -8), goal, 2).time(0, end).speed(1), ray("aim_yellow", eye(), goal, 1.5).time(0, end).speed(1),
                        parts("sun_flame", 16).path((index, age) -> new Vec3(Math.sin(index * 2.4) * 30 * (1 - age), 30 + Math.cos(index * 2.4) * 30 * (1 - age), -8))
                                .size(7).life(0.5).time(0.2, end + 0.5));
            }
            case APOLLO_LOCKED -> {
                Acts.pose(id, "aim", end);
                add(lane("aim_yellow", new Vec3(0, 0, -8), place(0), 9).time(0, end).grow(0.01).speed(3),
                        ray("aim_yellow", eye(), time -> place(0), 5).time(0, end).speed(3));
            }
            case APOLLO -> apollo();
            case TITAN -> titan();
            case AION -> aion();
            case CHARM_READY -> {
                Acts.pose(id, "call", end);
                double size = blocks(show.number() * 2);
                add(decal("circle_charm").size(size).time(0, end + 0.9).spin(16),
                        decal("circle_charm").size(size).time(0, end + 0.1).spin(-40).alpha(0.7).scale(new double[]{0.1, 0.05}, new double[]{end, 1}));
            }
            case CHARM -> charm();

            case LEVEL_UP -> levelUp();
            case PROMOTE -> promote((int) show.number());
            case EVOLVE -> evolve();

            // 신화 무기, 생활 도구, 신들의 모루
            case MYTH_LEVEL_UP, CHAIN, DASH, JUDGE, JUDGE_BOLT, SOUL_TAKEN, SOUL_SHOT, SOUL_BURST, GATE, REVENANT,
                 REVENANT_LEAVE, ENDURE, BLOCKED, GAZE, GARDEN, SHIELD_IMMUNE, PIPES, CALLED, BLOOM, RIPEN, WINE,
                 WINE_FRIEND, ANVIL_CRAFT, ANVIL_STAR, ANVIL_CUBE, ANVIL_REPAIR
                    -> new MythScenes(view, show, source, target).fill();
            default -> new CommonScenes(this).fill();
        }
    }

    // ---- 여럿이 함께 쓰는 것 ----

    Effect.Sheet warning(String sprite, double height) {
        return sheet(sprite).at(0, height + 8, 0).size(13).time(0.05, end).loop(8);
    }

    static Effect impact(double height, double size, double from) {
        return sheet("impact").at(0, height, 0).size(size).time(from, from + 0.28);
    }

    /** 바깥 괄호가 줄어들다가 hit초에 안쪽 표적과 겹친다. */
    void target(String color, Vec3 place, double hit, double size) {
        add(decal("target_" + color).at(place).size(size).time(0, hit + 0.12).pulse(0.03),
                decal("bracket_" + color).at(place).size(size * 1.12).time(0, hit + 0.12).scale(new double[]{0, 2.6}, new double[]{hit, 1}));
    }

    private void bolt(double size, double scorch) {
        add(sheet("bolt").at(0, size * 1.48, 0).size(size).standing().time(0, 0.32), sheet("impact").at(0, 8, 0).size(46).time(0, 0.25),
                decal("scorch").size(scorch).time(0, MARK).grow(0.05), decal("ring_yellow").size(80).time(0, 0.5).grow(0),
                parts("spark_yellow", 16).at(0, 6, 0).jitter(70, 50, 70).size(10).life(0.5).burst(0));
    }

    static Effect blood(Vec3 place, double from) {
        return parts("blood_drop", 16).at(place).jitter(36, 24, 30).speed(0, 26, 0).gravity(150).size(7).life(0.7).burst(from);
    }

    /** 바깥에서 돌며 모여드는 길 */
    static Effect.Path gather(double radius, double bottom, double height, double turn) {
        return (index, age) -> around(index * 2.4 + age * turn, radius * (1 - age), bottom + age * height);
    }

    static Vec3 around(double angle, double radius, double height) {
        return new Vec3(Math.sin(angle) * radius, height, Math.cos(angle) * radius);
    }

    // ---- 네크로맨서 ----

    private void raiseReady() {
        add(decal("circle_necro").size(72).time(0, end + 1).spin(25),
                parts("soul_flame", 26).path((index, age) -> around(index * 2.4 + age * 1.5, 33, 4 + age * 16)).size(9).time(0, end + 0.4));
        for (int i = 0; i < places.size(); i++) {
            double from = Math.min(end / 2, 0.3 + i * 0.2);
            add(decal("circle_soul").solid("grave").at(places.get(i)).size(36).time(from, end + 1.2),
                    parts("soul", 6).at(places.get(i).add(0, 2, 0)).spread(10, 0, 10).speed(0, 22, 0).size(9).life(0.9).animate(8).time(from + 0.3, end + 0.4));
        }
    }

    private void raise() {
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            double from = i * 0.1;
            add(pillar("cyan", place, 34, 110).time(from, from + 1), decal("ring_cyan").at(place).size(60).time(from, from + 0.6).grow(0),
                    parts("dust", 8).at(place.add(0, 2, 0)).spread(9, 0, 9).speed(0, 14, 0).jitter(14, 6, 14).size(12).life(0.7).time(from, from + 1.2));
        }
    }

    /** 소환수에게 사슬이 이어진다. */
    private void sacrifice() {
        if (source == null) return;
        add(beam("chain", view.on(source, 0.55), targetPlace(0.55), 6).time(0, 0.7).wave(0.6),
                sheet("impact").at(targetPlace(0.6)).size(22).time(0.1, 0.35),
                parts("blood_drop", 12).at(targetPlace(0.5)).jitter(26, 20, 26).speed(0, 20, 0).gravity(130).size(6).life(0.7).burst(0.1));
    }

    /** 죽은 소환수의 영혼이 부른 좀비에게 빨려 간다. 장면은 소환수의 자리에 있다. */
    private void harvest() {
        Effect.Place owner = targetPlace(0.6);
        add(parts("soul", 9).path((index, age) -> {
            Vec3 goal = owner.at(0);
            double wave = Math.sin(age * Math.PI) * 11;
            return new Vec3(goal.x * age * age, lerp(5, goal.y, age) + Math.sin(age * Math.PI) * 12, goal.z * age * age)
                    .add(around(index * 2.1 + age * 5, wave, 0));
        }).size(10).life(1).animate(8).time(0, 1.7), parts("plus_heal", 8).at(targetPlace(0.4)).spread(10, 8, 8).speed(0, 20, 0).time(0.9, 2.2));
    }

    private void overlordReady() {
        Vec3 center = middle();
        add(decal("circle_overlord").at(center).size(128).time(0, end + 1.6).spin(40).grow(0.6), decal("circle_necro").size(60).time(0, end + 0.8).spin(-30));
        for (Vec3 place : places) {
            add(beam("chain", time -> new Vec3(0, 26, -6), time -> place.add(0, 24, 0), 8).time(Math.min(end / 2, 0.8), end + 0.2).wave(1),
                    beam("soul", time -> place.add(0, 20, 0), time -> center.add(0, 30, 0), 10).time(end * 0.6, end + 0.2).wave(2));
        }
        Effect.Path path = gather(62, 4, 34, 4);
        add(parts("soul", 26).path((index, age) -> center.add(path.at(index, age))).size(10).life(0.9).animate(8).time(0.4, end + 0.9));
    }

    private Vec3 middle() {
        Vec3 sum = places.stream().reduce(Vec3.ZERO, Vec3::add);
        return places.isEmpty() ? sum : sum.scale(1.0 / places.size());
    }

    /** 거대한 좀비가 일어선 자리 */
    private void overlord() {
        Vec3 center = place(0);
        add(pillar("purple", center, 76, 170).time(0, 1.1), decal("ring_cyan").at(center).size(180).time(0.2, 0.9).grow(0),
                decal("crack").at(center).size(100).time(0.3, MARK).grow(0.15),
                parts("dust", 20).at(center.add(0, 3, 0)).spread(16, 0, 16).jitter(80, 16, 80).size(18).life(0.9).burst(0.25));
    }

    // ---- 힐러 ----

    private void healReady() {
        add(decal("circle_heal").size(56).time(0, end + 1).spin(30),
                parts("spark_green", 16).path((index, age) -> around(index * 2.4 + age * 2, 34 * (1 - age), 8 + age * 34)).life(0.7).time(0, end + 0.3),
                decal("circle_heal").at(targetPlace(0)).size(44).time(Math.min(end / 2, 0.4), end + 1.6).spin(-40).pulse(0.03));
    }

    private void heal() {
        if (target != source) add(beam("plus_heal", time -> new Vec3(-4, 44, -8), targetPlace(0.65), 16).time(0, 1.4));
        if (show.number() > 0) add(decal("ring_green").at(targetPlace(0)).size(blocks(show.number() * 2.4)).time(0.1, 0.8).grow(0));
    }

    /** 치유받은 좀비마다 */
    private void healed() {
        view.follow(show.source());
        add(pillar("green", Vec3.ZERO, 40, 100).time(0, 1.4), decal("ring_green").size(76).time(0, 0.6).grow(0),
                parts("plus_heal", 18).at(0, 4, 0).spread(13, 6, 13).speed(0, 30, 0).size(10).life(0.9).time(0, 1.8));
    }

    private void prayer() {
        add(decal("circle_heal").size(80).time(0.1, 2.3).spin(60), pillar("green", Vec3.ZERO, 46, 150).time(0.3, 1.7),
                decal("ring_green").size(blocks(show.number() * 2.4)).time(0.3, 1.1).grow(0), decal("ring_gold").size(blocks(show.number() * 2)).time(0.55, 1.4).grow(0));
    }

    private void reviveReady() {
        Vec3 place = place(0);
        add(decal("circle_heal").size(50).time(0, end + 1).spin(30), decal("circle_revive").at(place).size(72).time(0.3, end + 1).spin(35),
                parts("spark_gold", 20).at(place.add(0, 2, 0)).spread(26, 2, 26).speed(0, 36, 0).size(9).life(1).time(0.4, end + 0.8),
                beam("spark_gold", time -> new Vec3(-4, 44, -8), time -> place.add(0, 14, 0), 14).time(end / 2, end + 0.5));
    }

    private void revive() {
        Vec3 place = place(0);
        add(decal("circle_revive").at(place).size(72).time(0, 1.6).grow(0).spin(35), pillar("gold", place, 52, 190).time(0, 1.7),
                decal("ring_gold").at(place).size(110).time(0.1, 0.8).grow(0),
                parts("plus_gold", 12).at(place.add(0, 16, 0)).jitter(44, 36, 44).size(10).life(0.9).burst(0.1));
    }

    // ---- 살인자 ----

    private void slash() {
        add(sheet("slash_red").at(4, 20, -22).size(58).facing(90).time(0, 0.3), decal("crack").at(new Vec3(0, 0, -34)).size(38).time(0.12, MARK).grow(0.06));
        if (target != null) add(sheet("impact").at(targetPlace(0.6)).size(26).time(0.05, 0.3),
                parts("blood_drop", 16).at(targetPlace(0.6)).jitter(34, 24, 26).speed(0, 24, -20).gravity(150).size(7).life(0.7).burst(0.05));
    }

    private void offering(Vec3 place) {
        add(decal("circle_blood").at(place).size(60).time(0, 1.4).grow(0).spin(-45), pillar("red", place, 40, 90).time(0, 1),
                decal("ring_red").at(place).size(80).time(0.05, 0.65).grow(0));
    }

    // ---- 지휘관 ----

    private void assaultReady() {
        add(decal("circle_assault").at(targetPlace(0)).size(60).time(0, end + 1).spin(60),
                decal("bracket_red").at(targetPlace(0)).size(68).time(0, end + 0.7).scale(new double[]{0, 2.4}, new double[]{end + 0.7, 1}),
                sheet("warn_red").at(targetPlace(1.3)).size(14).time(0, end).loop(8));
        Vec3 goal = targetPlace(0).at(0);
        for (int i = 0; i < places.size(); i++) {
            Vec3 from = places.get(i);
            Vec3 stop = goal.add(from.subtract(goal).multiply(1, 0, 1).normalize().scale(16));
            add(lane("lane_red", from, stop, 20).time(0.2 + i * 0.05, end + 0.3));
        }
    }

    private void assault() {
        for (Vec3 place : places) add(parts("dust", 8).at(place.add(0, 3, 0)).spread(5, 1, 5).speed(0, 10, 0).size(12).life(0.5).time(0, 0.9));
        add(decal("ring_red").size(120).time(0, 0.6).grow(0));
    }

    // ---- 삼지창 ----

    /** number는 날아가는 시간 */
    private void throwReady(String color) {
        double hit = end + show.number();
        Vec3 middle = place(places.size() / 2);
        add(warning("warn", 42));
        if (places.size() > 1) {
            // 부채꼴 그림은 앞으로 60도쯤 펼쳐져 있다.
            double length = middle.multiply(1, 0, 1).length() + 10;
            add(decal("cone_storm").at(new Vec3(0, 0, -length / 2)).size(length).time(0, end + 0.4).grow(0.3));
        } else {
            add(lane("aim_" + color, new Vec3(0, 0, -12), middle.scale(Math.max(0, 1 - 16 / Math.max(17, middle.length()))), 4).time(0, hit).speed(1.4));
        }
        for (Vec3 place : places) target(color, place, hit, color.equals("teal") ? 32 : 26);
    }

    private void landed(boolean storm) {
        if (storm) {
            add(decal("ring_yellow").size(44).time(0, 0.4).grow(0), decal("scorch").size(28).time(0, MARK).grow(0.05),
                    parts("spark_yellow", 9).at(0, 5, 0).jitter(46, 34, 46).size(9).life(0.45).burst(0));
            return;
        }
        add(decal("ring_teal").size(60).time(0, 0.5).grow(0), decal("puddle").size(34).time(0, MARK).grow(0.15),
                parts("water_drop", 18).at(0, 5, 0).jitter(36, 26, 36).speed(0, 46, 0).gravity(150).size(8).life(0.7).burst(0),
                parts("mist", 7).at(0, 6, 0).jitter(20, 14, 20).size(14).life(0.6).burst(0));
    }

    private void stormEye() {
        double reach = show.number() * 16;
        add(decal("circle_storm").size(reach * 2.4).time(0.1, end).spin(30), parts("cloud", 90).path((index, age) ->
                around(index * 2.4 + age * 1.6, 6 + reach * Math.sqrt(Effect.random(index)), 68 + Effect.random(index + 0.5) * 12)).size(34).life(1.6).time(0, end));
    }

    // ---- 기마병 ----

    private void berserk() {
        view.follow(show.source());
        add(sheet("impact").at(0, 22, 0).size(34).time(0, 0.3),
                parts("dust", 16).at(0, 8, 0).spread(10, 4, 16).jitter(34, 20, 34).size(17).burst(0),
                parts("soul", 6).at(0, 10, 0).spread(8, 4, 12).speed(0, 34, 0).size(12).life(1.2).animate(8).time(0, 1.6),
                decal("ring_red").size(170).time(0.4, 1.1).grow(0), decal("ring_red").size(130).time(0.7, 1.4).grow(0));
    }

    // ---- 신화 ----

    private void hadesDown() {
        add(decal("circle_hades").size(72).time(0, end + 0.2).spin(45),
                parts("black_flame", 60).at(0, 3, 0).spread(17, 2, 17).speed(0, 26, 0).size(14).life(0.7).time(0, end + 0.5),
                parts("soul", 10).path(gather(40, 4, 14, 4)).size(10).life(1).animate(8).time(0.2, end + 0.2));
    }

    /** 맞은 자리에서 사방으로 퍼지는 물결. 여섯 갈래의 파도가 밖으로 나간다. */
    private void wave() {
        double reach = blocks(show.number());
        double length = 0.7;
        add(decal("ring_teal").size(reach * 2.3).time(0, length).grow(0), decal("puddle").size(reach * 1.2).time(0.2, MARK).grow(0.4));
        for (int i = 0; i < 8; i++) {
            double angle = CIRCLE * i / 8;
            add(sheet("wave").at(time -> around(angle, lerp(4, reach, clamp(time / length)), 11 - 14 * clamp((time - length + 0.2) / 0.4)))
                    .size(reach * 0.8).facing(Math.toDegrees(angle)).time(0, length + 0.2).loop(9));
        }
        add(parts("water_drop", 40).path((index, age) -> around(index * 2.4, lerp(6, reach, age), 4 + 40 * age * (1 - age) * 2)).size(7).life(0.6).time(0, length + 0.4));
    }

    private void clock() {
        view.follow(show.source());
        double size = blocks(show.number() * 2);
        add(decal("circle_clock").size(size).time(0, end).grow(0.7), decal("clock_hour").size(size).time(0.3, end).turn(60).spin(-12),
                decal("clock_minute").size(size).time(0.3, end).spin(-75),
                parts("spark_purple", 20).at(0, 2, 0).spread(size * 0.4, 0, size * 0.4).speed(0, 12, 0).size(7).life(1.6).time(0, end));
    }

    private Effect.Place eye() {
        return time -> new Vec3(0, 26, -6);
    }

    /** 광선이 닿는 20블록까지 늘인 자리 */
    private Effect.Place beyond(Effect.Place goal) {
        return time -> {
            Vec3 from = eye().at(time);
            return from.add(goal.at(time).subtract(from).normalize().scale(blocks(20)));
        };
    }

    private void apollo() {
        Vec3 from = eye().at(0), goal = place(0), gap = goal.subtract(from);
        add(lane("lane_sun", new Vec3(0, 0, -8), goal, 26).time(0, 0.9).grow(0.12).speed(9), ray("beam_sun", eye(), time -> goal, 16).time(0, 0.9),
                parts("sun_flame", 40).path((index, age) -> from.add(gap.scale(Effect.random(index + 0.3)))
                        .add((Effect.random(index + 0.1) - 0.5) * 14, (Effect.random(index + 0.2) - 0.5) * 12 + age * 8, 0)).size(12).life(0.5).time(0, 1.3),
                sheet("impact").at(goal).size(50).time(0.1, 0.4));
    }

    private void titan() {
        view.follow(show.source());
        for (int i = 0; i < 3; i++) {
            double from = i * 0.5;
            add(decal("ring_dust").size(90 + i * 30).time(from, from + 0.7).grow(0),
                    parts("dust", 12).at(0, 3, 0).spread(12, 0, 12).jitter(50, 12, 50).size(16).burst(from),
                    parts("stone_chip", 12).at(0, 4, 0).spread(10, 2, 10).jitter(40, 20, 40).speed(0, 50, 0).gravity(150).size(7).life(0.9).burst(from));
        }
        add(decal("crack").size(80).time(0, MARK).grow(0.1));
    }

    private void aion() {
        view.follow(show.source());
        add(decal("circle_clock").size(80).time(0, 2.2).grow(0.4).spin(-20), decal("clock_minute").size(80).time(0, 2.2).grow(0.4).spin(-150));
    }

    private void charm() {
        double size = blocks(show.number() * 2);
        add(decal("ring_pink").size(size * 1.25).time(0, 0.7).grow(0), pillar("pink", Vec3.ZERO, size * 0.75, 90).time(0, 0.9),
                parts("heart", 26).at(0, 8, 0).spread(size * 0.3, 4, size * 0.3).jitter(30, 20, 30).speed(0, 34, 0).size(11).life(1).burst(0));
        if (source == null) return;
        for (Vec3 place : places) add(beam("heart", view.on(source, 0.8), time -> place.add(0, 14, 0), 12).time(0, 1.1));
    }

    // ---- 성장 ----

    private void levelUp() {
        view.follow(show.source());
        add(decal("circle_level").size(46).time(0, 1.9).spin(60), decal("ring_gold").size(74).time(0.1, 0.7).grow(0),
                parts("spark_gold", 26).path((index, age) -> around(index * 1.1 + age * 5, 14, age * 40)).life(0.9).time(0.1, 2),
                parts("arrow_gold", 5).at(0, 14, 0).spread(12, 6, 10).speed(0, 24, 0).size(9).time(0.1, 1.7),
                sheet("tx_levelup").at(time -> new Vec3(0, 66 + 5 * clamp((time - 0.1) * 4), 0)).size(24).time(0.1, 1.9).frame(0).throughWalls());
    }

    private void promote(int grade) {
        view.follow(show.source());
        boolean top = grade == 5;
        String color = top ? "purple" : "gold";
        double peak = 0.9;
        add(decal("circle_promote").size(96).time(0, peak + 2.5).spin(30).grow(0.5));
        for (int i = 0; i < 5; i++) {
            double turn = i * CIRCLE / 5;
            add(sheet("star_" + grade).at(time -> {
                double k = clamp(time / peak);
                return around(turn + k * k * 8, 40 * (1 - k * k), 4 + k * 40);
            }).size(9).time(0, peak).frame(0));
        }
        add(parts("spark_gold", 30).at(0, 2, 0).spread(34, 0, 34).speed(0, 34, 0).life(0.7).time(0, peak + 0.2),
                pillar(color, Vec3.ZERO, 54, 240).time(peak - 0.15, peak + 1.5), sheet("impact").at(0, 18, 0).size(74).time(peak - 0.05, peak + 0.25),
                parts("spark_" + color, 30).at(0, 22, 0).jitter(80, 60, 80).size(11).life(1).burst(peak),
                sheet("tx_promote").at(0, 74, 0).size(22).time(peak + 0.1, 2.8).frame(0).scale(new double[]{peak + 0.1, 1.5}, new double[]{peak + 0.3, 1}).throughWalls());
        for (int i = 0; i < 3; i++) add(decal("ring_" + color).size(170).time(peak + i * 0.28, peak + i * 0.28 + 0.9).grow(0));
    }

    /** 다섯 개의 불꽃이 머리 위에 모이고 보랏빛 고치가 깨진다. */
    private void evolve() {
        view.follow(show.source());
        double peak = 1.4;
        add(decal("circle_evolve").size(84).time(0, peak + 2.2).spin(40).grow(0.5));
        for (int i = 0; i < 5; i++) {
            int index = i;
            add(sheet("ic_blaze").at(time -> {
                double k = clamp((time - 0.6) / (peak - 0.6));
                return around(index * CIRCLE / 5 + time * 2 + k * k * 9, 21 * (1 - k * k), 52 - k * 2 + Math.sin(time * 4 + index) * 1.4);
            }).size(11).time(0.05 + i * 0.08, peak).frame(0));
        }
        add(parts("spark_purple", 30).path(gather(46, 4, 26, 3)).size(9).time(0.1, peak),
                sheet("shield_purple").at(0, 18, 0).size(52).time(0.6, peak + 0.45)
                        .frames(new double[]{0.6, 0}, new double[]{peak - 0.1, 3.9}, new double[]{peak, 4}, new double[]{peak + 0.1, 5}, new double[]{peak + 0.45, 7.9})
                        .scale(new double[]{0.6, 0.2}, new double[]{0.9, 1.05}, new double[]{peak, 0.92}, new double[]{peak + 0.45, 1.3}),
                pillar("purple", Vec3.ZERO, 50, 170).time(peak, peak + 1.2),
                decal("ring_purple").size(130).time(peak, peak + 0.7).grow(0), decal("ring_purple").size(130).time(peak + 0.2, peak + 0.9).grow(0),
                parts("spark_purple", 26).at(0, 20, 0).jitter(70, 50, 70).size(11).life(0.9).burst(peak),
                sheet("ic_blaze2").at(time -> new Vec3(0, 62 + Math.sin(time * 3), 0)).size(19).time(peak, peak + 2.4).frame(0)
                        .scale(new double[]{peak, 0.3}, new double[]{peak + 0.2, 1.5}, new double[]{peak + 0.4, 1}),
                sheet("tx_evolve").at(0, 80, 0).size(17).time(peak + 0.2, peak + 2.4).frame(0).throughWalls());
    }
}
