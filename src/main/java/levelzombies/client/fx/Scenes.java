package levelzombies.client.fx;

import levelzombies.ability.BodySize;
import levelzombies.client.ClientZombies;
import levelzombies.client.Lift;
import levelzombies.client.look.Acts;
import levelzombies.client.look.Grips;
import levelzombies.client.look.Looks;
import levelzombies.client.mob.OfferingRenderer;
import levelzombies.data.Kind;
import levelzombies.lord.Skill;
import levelzombies.mob.SnakeCue;
import levelzombies.net.Scene;
import levelzombies.net.Show;
import levelzombies.net.ZombieSync;
import levelzombies.relic.RelicCue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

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
    /** 살인자의 동작에서 갈고리가 손을 떠나는 순간 */
    private static final double THROWN = 1.02;
    /** 냄새를 찾아 고개를 돌리는 순간과, 붉은 눈이 가장 오래 남는 시간 */
    private static final double SNAP = 0.6;
    private static final double SCENTED = 12;
    /** 말을 잃은 기마병이 일어나 포효하는 순간 */
    private static final double ROAR = 1.5;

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

    /** 특수 좀비의 몸에 있는 한 점. rest는 가만히 선 모델에서의 자리다. */
    private Effect.Place grip(String bone, double x, double y, double z) {
        Vec3 rest = new Vec3(x, y, z);
        if (!(source instanceof LivingEntity body)) return time -> new Vec3(x, y, z);
        return time -> {
            float part = Minecraft.getInstance().getFrameTime();
            Vec3 at = Grips.of(body.getId(), bone, rest, rest);
            return view.local(new Spot(SceneView.position(body, part), Mth.rotLerp(part, body.yBodyRotO, body.yBodyRot), BodySize.scale(body)).toWorld(at));
        };
    }

    private Effect.Place halo() {
        return grip("head", 0, 38, 6);
    }

    /** 뛰는 빠르기, 0에서 1을 x에 적는다. */
    static Effect.Place running(LivingEntity body) {
        return time -> new Vec3(Math.min(1, body.animationSpeed * 1.8), 0, 0);
    }

    @Nullable
    static ZombieSync info(@Nullable Entity zombie) {
        return zombie == null ? null : ClientZombies.get(zombie);
    }

    @Nullable
    private Kind kind() {
        ZombieSync info = info(source);
        return info == null ? null : info.kind();
    }

    /** 죽어 가는 몸 대신 마지막 동작을 그린다. 그 종류가 아니면 거짓이다. */
    private boolean lastStand(Kind kind, String clip, double fade, double gone) {
        if (kind() != kind || ((LivingEntity) source).isBaby()) return false;
        Looks.hide(show.source());
        add(new ModelEffect(kind.id()).play(0, clip, false).crumble(fade, gone).time(0, gone));
        return true;
    }

    private void fill() {
        int id = show.source();
        switch (show.scene()) {
            case STOP -> { }
            case LORD -> new LordScenes(view, show, source).fill();
            case SERPENT -> new SnakeScenes(view, show, source).fill();
            case CHLORIS -> new ChlorisScenes(view, show, source).fill();
            case RELIC -> new RelicScenes(view, show, source, target).fill();

            case RAISE_READY -> {
                Acts.ready(id, "summon", 1.25, end);
                raiseReady();
            }
            case RAISE -> {
                Acts.play(id, "summon", 1.25);
                raise();
            }
            case SACRIFICE -> sacrifice();
            case HARVEST -> harvest();
            case OVERLORD_READY -> {
                Acts.ready(id, "overlord", 3, end);
                overlordReady();
            }
            case OVERLORD -> {
                Acts.play(id, "overlord", 3);
                overlord();
            }

            case HEAL_READY -> {
                Acts.ready(id, "heal", 1.33, end);
                healReady();
            }
            case HEAL -> {
                Acts.play(id, "heal", 1.33);
                heal();
            }
            case HEALED -> healed();
            case PRAYER -> prayer();
            case REVIVE_READY -> {
                Acts.ready(id, "revive", 2, end);
                reviveReady();
            }
            case REVIVE -> {
                Acts.play(id, "revive", 2);
                revive();
            }

            case SLASH_READY -> {
                Acts.ready(id, "slash", 0.93, end);
                add(decal("cone_slash").at(new Vec3(0, 0, -28)).size(56).time(0, end + 0.1).grow(0.15), warning("warn_red", 46));
            }
            case SLASH -> {
                Acts.play(id, "slash", 0.93);
                slash();
            }
            case OFFERING_READY -> {
                Acts.ready(id, "call", 1, end);
                for (Vec3 place : places) add(decal("circle_blood").at(place).size(60).time(0.1, end + 1).spin(-45), KindSculptures.rumble(place, end));
            }
            case OFFERING -> {
                boolean feasting = Acts.is(id, "feast") || info(source) != null && info(source).feasting();
                if (!feasting) Acts.play(id, "call", 1);
                for (Vec3 place : places) offering(place, feasting);
            }
            case HOOK_READY -> Acts.ready(id, "offering", THROWN, end);
            case HOOK -> {
                Acts.play(id, "offering", THROWN);
                boolean hit = show.number() > 0;
                if (hit && target instanceof LivingEntity prey) OfferingRenderer.hooked(prey, 0.16);
                add(KindSculptures.hook(grip("left_hand", -7.6, 7.2, 0), targetPlace(0.35), place(0), hit));
            }
            case FEAST_READY -> {
                Acts.ready(id, "feast", 1.5, end);
                add(SkillSculptures.feast(end + 15));
            }
            case FEAST -> Acts.play(id, "feast", 1.5);
            case FEAST_KILL -> add(KindSculptures.drink(grip("head", 0, 27.4, -6)), decal("blood_pool").size(40).time(0.2, MARK).grow(0.3));

            case RALLY_READY -> {
                Acts.ready(id, "rally", 0.65, end);
                add(decal("circle_command").size(blocks(show.number() * 2)).time(0, end + 3).spin(12).grow(0.9));
            }
            case RALLY -> {
                Acts.play(id, "rally", 0.65);
                add(KindSculptures.horn(grip("wh3", 7, 10.6, -9)));
                for (int i = 0; i < 3; i++) add(decal("ring_gold").size(blocks(show.number() * 2.6)).time(i * 0.3, i * 0.3 + 0.8).grow(0));
            }
            case RALLIED -> {
                view.follow(id);
                if (show.number() > 0 && source instanceof LivingEntity body) {
                    Acts.pose(id, "rush", 5);
                    add(KindSculptures.blaze(running(body), body.getBbHeight() * 16 / BodySize.scale(body), 5).on(body));
                    return;
                }
                add(parts("arrow_up", 9).at(0, 10, 0).spread(9, 5, 9).speed(0, 30, 0).size(10).time(0, 2.4), decal("ring_red").size(44).time(0, 0.6).grow(0));
            }
            case REVENGE -> {
                boolean stays = lastStand(Kind.COMMANDER, "avenge", 1.9, 2.75);
                if (stays) add(new ModelEffect("war_banner").at(time -> new Vec3(0, 14 * (1 - Sculptor.ease(0.5, 0.68, time)) - 14, -18.2)).play(0, "idle", true).time(0.5, 3.2),
                        KindSculptures.avenge(1.35, blocks(show.number())));
                else add(pillar("red", Vec3.ZERO, 46, 130).time(0.25, 1.3));
                add(decal("ring_red").size(blocks(show.number() * 2.4)).time(0.3, 1.1).grow(0),
                    decal("ring_red").size(blocks(show.number() * 2.4)).time(0.5, 1.3).grow(0));
            }
            case ASSAULT_READY -> {
                Acts.ready(id, "assault", 1.5, end);
                assaultReady();
            }
            case ASSAULT -> {
                Acts.play(id, "assault", 1.5);
                assault();
            }

            case THROW_READY -> {
                Acts.ready(id, "throw", 0.81, end);
                throwReady("teal");
            }
            case THROW -> Acts.play(id, "throw", 0.81);
            case STORM_READY -> {
                Acts.ready(id, "storm", 0.85, end);
                throwReady("yellow");
            }
            case STORM -> Acts.play(id, "storm", 0.85);
            case EYE_READY -> {
                boolean storm = kind() == Kind.STORM_TRIDENT;
                Acts.ready(id, "eye", storm ? 0.95 : 0.92, end);
                throwReady(storm ? "yellow" : "teal");
            }
            case EYE -> Acts.play(id, "eye", kind() == Kind.STORM_TRIDENT ? 0.95 : 0.92);
            case TRIDENT_LANDED -> landed(show.number() > 0);
            case BOLT -> bolt(40, 46);
            case STORM_EYE -> stormEye();

            case VOLLEY_READY -> {
                Acts.ready(id, "volley", 0.49, end);
                add(decal("target_red").at(targetPlace(0)).size(30).time(0, end + 1).pulse(0.03),
                        decal("bracket_red").at(targetPlace(0)).size(34).time(0, end + 0.12).scale(new double[]{0, 2.6}, new double[]{end, 1}));
                if (!places.isEmpty()) add(lane("aim_red", place(0).normalize().scale(14), place(0), 3).time(0, end + 0.3).speed(1.4));
            }
            case VOLLEY -> Acts.play(id, "volley", 0.49);
            case CHARGE_READY -> {
                Acts.ready(id, "charge", 1.1, end);
                add(lane("lane_red", new Vec3(0, 0, -10), place(0), 46).time(0, end + 0.9), warning("warn_red", 40));
            }
            case CHARGE -> {
                // 유령 기마대의 돌격이면 그 동작을 이어 간다.
                if (Acts.is(id, "cavalry")) Acts.play(id, "cavalry", 1.5);
                else Acts.play(id, "charge", 1.1);
                view.follow(id);
                add(decal("crack").size(44).time(0, 0.3).grow(0.05),
                        parts("dust", 30).at(0, -14, 8).spread(8, 1, 6).speed(0, 14, 10).size(15).life(0.6).time(0, show.seconds() + 0.6),
                        parts("rage_flame", 14).at(0, -8, 12).spread(6, 3, 4).size(9).life(0.4).time(0, show.seconds() + 0.4));
            }
            case TRAMPLE -> add(impact(20, 38, 0));
            case BERSERK -> {
                Acts.play(id, "fall", 0);
                berserk();
            }
            case CAVALRY_READY -> {
                Acts.ready(id, "cavalry", 1.5, end);
                add(KindSculptures.gather(IntStream.range(1, places.size() / 2).mapToObj(i -> places.get(i * 2)).toList()));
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
                add(MythSculptures.zeusFeathers(blocks(show.number()), end));
            }
            case ZEUS -> add(MythSculptures.zeusStrike(blocks(show.number())));
            case HADES_DOWN -> hadesDown();
            case HADES_UP -> {
                add(MythSculptures.hadesUp(2));
                if (source instanceof LivingEntity body) MythSculptures.leap(body, view);
            }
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
                add(MythSculptures.shell(blocks(show.number()), end));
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
        add(KindSculptures.bolt(size * 3.6, 3), decal("scorch").size(scorch).time(0, MARK).grow(0.05), decal("ring_yellow").size(80).time(0, 0.5).grow(0));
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
        add(KindSculptures.wisps(places, end * 0.55, end + 0.5), decal("circle_necro").size(72).time(0, end + 1).spin(25),
                parts("soul_flame", 26).path((index, age) -> around(index * 2.4 + age * 1.5, 33, 4 + age * 16)).size(9).time(0, end + 0.4));
        for (int i = 0; i < places.size(); i++) {
            double from = Math.min(end / 2, 0.3 + i * 0.2);
            add(decal("circle_soul").solid("grave").at(places.get(i)).size(36).time(from, end + 1.2));
        }
    }

    private void raise() {
        for (int i = 0; i < places.size(); i++) {
            Vec3 place = places.get(i);
            double from = i * 0.1;
            add(KindSculptures.erupt(place, from, new int[]{0x3AD0F0, 0x90F2FF}, i), decal("ring_cyan").at(place).size(60).time(from, from + 0.6).grow(0),
                    parts("dust", 8).at(place.add(0, 2, 0)).spread(9, 0, 9).speed(0, 14, 0).jitter(14, 6, 14).size(12).life(0.7).time(from, from + 1.2));
        }
    }

    /** 넋의 고리에 붙들린 소환수가 대신 맞는다. */
    private void sacrifice() {
        if (source == null) return;
        Acts.playIfFree(show.source(), "shield", 2.8);
        add(KindSculptures.shield(targetPlace(0.55)));
    }

    /** 죽은 소환수의 영혼이 부른 좀비에게 빨려 간다. 장면은 소환수의 자리에 있다. */
    private void harvest() {
        Effect.Place owner = targetPlace(0.85);
        add(KindSculptures.harvest(owner));
    }

    private void overlordReady() {
        Vec3 center = middle();
        add(decal("circle_overlord").at(center).size(128).time(0, end + 1.6).spin(40).grow(0.6), decal("circle_necro").size(60).time(0, end + 0.8).spin(-30));
        add(KindSculptures.haunt(end + 0.2));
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
        if (target != source) add(KindSculptures.heal(grip("plus", -5.4, 5, -3), targetPlace(0.65)));
        if (show.number() > 0) add(decal("ring_green").at(targetPlace(0)).size(blocks(show.number() * 2.4)).time(0.1, 0.8).grow(0));
    }

    /** 치유받은 좀비마다 */
    private void healed() {
        view.follow(show.source());
        add(KindSculptures.healed(source == null ? 32 : source.getBbHeight() * 16 / scale), decal("ring_green").size(76).time(0, 0.6).grow(0));
    }

    private void prayer() {
        if (lastStand(Kind.HEALER, "prayer", 2.1, 2.9)) add(KindSculptures.prayer(1.25, blocks(show.number())));
        else add(pillar("green", Vec3.ZERO, 46, 150).time(0.3, 1.7));
        add(decal("circle_heal").size(80).time(0.1, 2.3).spin(60),
                decal("ring_green").size(blocks(show.number() * 2.4)).time(0.3, 1.1).grow(0), decal("ring_gold").size(blocks(show.number() * 2)).time(0.55, 1.4).grow(0));
    }

    private void reviveReady() {
        Vec3 place = place(0);
        add(decal("circle_heal").size(50).time(0, end + 1).spin(30), decal("circle_revive").at(place).size(72).time(0.3, end + 1).spin(35),
                KindSculptures.halo(halo(), place, 0.45 * end, end, 0, end));
    }

    private void revive() {
        Vec3 place = place(0);
        add(decal("circle_revive").at(place).size(72).time(0, 1.6).grow(0).spin(35), KindSculptures.halo(halo(), place, -1.1, 0, 0, 1.2),
                decal("ring_gold").at(place).size(110).time(0.1, 0.8).grow(0),
                parts("plus_gold", 12).at(place.add(0, 16, 0)).jitter(44, 36, 44).size(10).life(0.9).burst(0.1));
        // 빛에 끌려 떠올랐다가 땅을 딛는다.
        Lift.put(show.target(), 0.65, time -> new Lift.Move(new Vec3(0, 0.95 * (1 - Sculptor.ease(0.4, 0.65, time)), 0), 0));
    }

    // ---- 살인자 ----

    private void slash() {
        add(KindSculptures.slash(target != null), decal("crack").at(new Vec3(0, 0, -34)).size(38).time(0.12, MARK).grow(0.06));
    }

    /** 피의 축제 때는 피 기둥 속에서, 보통 때는 땅을 뚫고 나온다. */
    private void offering(Vec3 place, boolean feasting) {
        if (feasting) {
            add(KindSculptures.spout(place));
            return;
        }
        add(KindSculptures.erupt(place, 0, KindSculptures.BLOOD, 0), decal("circle_blood").at(place).size(60).time(0, 1.4).grow(0).spin(-45),
                decal("ring_red").at(place).size(80).time(0.05, 0.65).grow(0));
    }

    /** 상처에서 난 피 냄새를 들이마시고 눈이 붉게 켜진다. 냄새를 맡는 동안 눈과 대상의 표시가 남는다. */
    void scent() {
        Acts.playIfFree(show.source(), "scent", 1.5);
        add(KindSculptures.scent(targetPlace(0.55), grip("head", 0, 27.4, -6)));
        if (!(source instanceof LivingEntity body)) return;
        BooleanSupplier lasts = () -> body.isAlive() && info(body) != null && info(body).scenting();
        double tall = body.getBbHeight() * 16 / BodySize.scale(body);
        add(KindSculptures.gaze(eye(body, 2.3, tall), eye(body, -2.3, tall), running(body), lasts, SNAP, SNAP + SCENTED).on(body),
                KindSculptures.mark(time -> targetPlace(1).at(time).add(0, 10, 0), () -> lasts.getAsBoolean() && target != null && target.isAlive(), SNAP, SNAP + SCENTED));
    }

    private static Effect.Place eye(LivingEntity body, double side, double tall) {
        Vec3 rest = new Vec3(side, 29.6, -5.2), plain = new Vec3(side * 0.85, tall * 0.86, -4.8);
        return time -> Grips.of(body.getId(), "head", rest, plain);
    }

    // ---- 지휘관 ----

    private void assaultReady() {
        add(decal("circle_assault").at(targetPlace(0)).size(60).time(0, end + 1).spin(60),
                decal("bracket_red").at(targetPlace(0)).size(68).time(0, end + 0.7).scale(new double[]{0, 2.4}, new double[]{end + 0.7, 1}),
                KindSculptures.doom(targetPlace(1), end, end + 1.6));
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
        add(decal("circle_storm").size(reach * 2.4).time(0.1, end).spin(30), KindSculptures.storm(reach, end));
    }

    // ---- 기마병 ----

    private void berserk() {
        add(KindSculptures.berserk(ROAR), parts("dust", 16).at(0, 8, 0).spread(10, 4, 16).jitter(34, 20, 34).size(17).burst(0.7),
                decal("ring_red").size(170).time(ROAR, ROAR + 0.7).grow(0));
        if (source instanceof LivingEntity body) add(KindSculptures.fury(() -> info(source) != null && info(source).raging(), ROAR, 20).on(body));
    }

    // ---- 신화 ----

    private void hadesDown() {
        add(MythSculptures.hadesDown(end));
        if (source instanceof LivingEntity body) MythSculptures.ride(body, view, end);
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
        add(MythSculptures.clock(blocks(show.number()), end));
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
        add(MythSculptures.rewind());
    }

    private void charm() {
        add(MythSculptures.charm(blocks(show.number())));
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
        double peak = 0.9, last = peak + 2.8;
        add(SkillSculptures.stars(peak, last, top, 0.72));
        if (source instanceof LivingEntity body) {
            add(SkillSculptures.wings(body, peak, last));
            Lift.put(body.getId(), last, time -> new Lift.Move(new Vec3(0, SkillSculptures.lift(peak, last, time) / 16 * BodySize.scale(body), 0), 0));
        }
        for (int i = 0; i < 5; i++) {
            double turn = i * CIRCLE / 5;
            add(sheet("star_" + grade).at(time -> {
                double k = clamp(time / peak);
                return around(turn + k * k * 8, 40 * (1 - k * k), 4 + k * 40);
            }).size(9).time(0, peak).frame(0));
        }
        add(parts("spark_gold", 30).at(0, 2, 0).spread(34, 0, 34).speed(0, 34, 0).life(0.7).time(0, peak + 0.2),
                sheet("impact").at(0, 18, 0).size(74).time(peak - 0.05, peak + 0.25),
                parts("spark_" + color, 30).at(0, 22, 0).jitter(80, 60, 80).size(11).life(1).burst(peak),
                sheet("tx_promote").at(0, 74, 0).size(22).time(peak + 0.1, 2.8).frame(0).scale(new double[]{peak + 0.1, 1.5}, new double[]{peak + 0.3, 1}).throughWalls());
    }

    /** 다섯 개의 불꽃이 머리 위에 모이고 보랏빛 고치가 깨진다. */
    private void evolve() {
        view.follow(show.source());
        double peak = 1.4;
        add(SkillSculptures.stars(peak, peak + 2.4, true, 0.6));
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
                parts("spark_purple", 26).at(0, 20, 0).jitter(70, 50, 70).size(11).life(0.9).burst(peak),
                sheet("ic_blaze2").at(time -> new Vec3(0, 62 + Math.sin(time * 3), 0)).size(19).time(peak, peak + 2.4).frame(0)
                        .scale(new double[]{peak, 0.3}, new double[]{peak + 0.2, 1.5}, new double[]{peak + 0.4, 1}),
                sheet("tx_evolve").at(0, 80, 0).size(17).time(peak + 0.2, peak + 2.4).frame(0).throughWalls());
    }
}
