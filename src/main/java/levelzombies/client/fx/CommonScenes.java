package levelzombies.client.fx;

import levelzombies.client.look.Acts;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static levelzombies.client.fx.Effect.beam;
import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.lane;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.pillar;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.ray;
import static levelzombies.client.fx.Effect.sheet;
import static levelzombies.client.fx.Scenes.CIRCLE;
import static levelzombies.client.fx.Scenes.MARK;
import static levelzombies.client.fx.Scenes.around;

/** 누구나 뽑는 기본, 중급, 상급 능력과 장비 마법부여, 메두사의 장면 */
final class CommonScenes {
    private final Scenes scenes;
    private final double end;
    private final double number;

    CommonScenes(Scenes scenes) {
        this.scenes = scenes;
        this.end = scenes.end;
        this.number = scenes.show.number();
    }

    private void add(Effect... effects) {
        scenes.add(effects);
    }

    /** 장면을 일으킨 몹의 키 */
    private double height() {
        return scenes.source == null ? 30 : scenes.source.getBbHeight() * 16;
    }

    /** 맞은 몹을 따라다니며 몸에서 나는 이펙트. 자기 눈앞을 가리면 안 되므로 1인칭에서는 바닥 그림만 보인다. */
    private void onBody(Effect... effects) {
        Entity body = scenes.source;
        scenes.view.follow(scenes.show.source());
        boolean mine = body != null && body == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        for (Effect effect : effects) if (!mine || effect instanceof Effect.Decal) add(effect);
    }

    void fill() {
        int id = scenes.show.source();
        double tall = height();
        double middle = tall * 0.55;
        // 이름표와 체력바를 가리지 않는 높이
        double icon = tall + 14;
        switch (scenes.show.scene()) {
            // ---- 때렸을 때 ----
            case VENOM -> onBody(parts("venom_drop", 12).at(0, middle, 0).jitter(30, 24, 30).speed(0, 22, 0).gravity(130).size(8).life(0.7).burst(0),
                    parts("poison", 6).at(0, middle, 0).spread(8, tall * 0.3, 8).speed(0, 10, 0).size(12).life(0.8).time(0, 1.4));
            case BLAZE -> onBody(decal("ring_fire").size(46).time(0, 0.4).grow(0),
                    parts("sun_flame", 12).at(0, middle * 0.7, 0).spread(8, tall * 0.25, 8).speed(0, 30, 0).size(13).life(0.5).time(0, 0.9));
            case SLAM -> onBody(decal("ring_dust").size(66).time(0, 0.45).grow(0), decal("crack").size(38).time(0, MARK).grow(0.05), Scenes.impact(middle, 30, 0),
                    parts("dust", 10).at(0, 3, 0).spread(6, 0, 6).jitter(50, 8, 50).size(14).life(0.6).burst(0));
            case INFECT -> onBody(pillar("green", Vec3.ZERO, 34, 100).time(0, 1.1), decal("circle_summon").size(48).time(0, 1.8).spin(-70),
                    parts("poison", 26).path((index, age) -> around(index * 2.4 + age * 5, 15, 3 + age * 34)).size(14).life(0.9).time(0, 1.9));
            case DRAIN -> add(beam("blood_drop", scenes.targetPlace(0.6), time -> new Vec3(0, middle, 0), 9).time(0, 0.6).wave(2),
                    parts("plus_heal", 3).at(0, middle, 0).spread(8, 6, 8).speed(0, 22, 0).time(0.3, 1.2));
            case FROST -> {
                // 얼음은 맞은 자리에 남는다.
                EffectScreen.add(new SceneView(new Spot(scenes.show.origin(), scenes.show.yaw(), 1), scenes.show.origin(), id, false, 0)
                        .add(SkillSculptures.frost(id, EffectScreen.now(), 26)));
                onBody(parts("snow", 14).at(0, middle, 0).jitter(26, 20, 26).size(7).life(1).burst(0));
            }
            case CURSE -> onBody(sheet("hex_skull").at(time -> new Vec3(0, tall + 6 + time * 10, 0)).size(13).time(0, 1).loop(5),
                    parts("spark_purple", 10).path((index, age) -> around(index * 2.4 - age * 4, 14 * (1 - age * 0.6), 4 + age * tall)).size(8).life(0.8).time(0, 1.2),
                    parts("smoke_dark", 8).at(0, middle, 0).spread(8, tall * 0.3, 8).speed(0, 12, 0).size(10).time(0, 1.3));
            case WRECK -> onBody(Scenes.impact(middle, 44, 0), decal("crack").size(50).time(0, MARK).grow(0.05),
                    parts("stone_chip", 14).at(0, middle, 0).jitter(60, 36, 60).speed(0, 30, 0).gravity(150).size(8).life(0.8).burst(0));
            case ABSORB -> absorb();
            case COWER -> onBody(parts("arrow_down", 8).at(0, tall, 0).spread(11, 5, 11).speed(0, -26, 0).size(10).life(0.9).time(0, 1.8),
                    decal("ring_purple").size(48).time(0, 0.5).grow(0));
            case FIREWORK -> {
                String[] colors = {"gold", "pink", "cyan", "green"};
                // 개수가 같으면 같은 쪽으로 날아가 겹친다.
                for (int i = 0; i < colors.length; i++) {
                    add(parts("spark_" + colors[i], 12 + i).at(0, middle, 0).jitter(110, 80, 110).gravity(40).size(9).life(0.9).burst(0));
                }
                add(Scenes.impact(middle, 50, 0), decal("ring_gold").size(110).time(0, 0.5).grow(0));
            }

            // ---- 맞았을 때 ----
            case THORNS -> {
                for (int i = 0; i < 8; i++) {
                    double angle = i * CIRCLE / 8 + 0.2;
                    add(sheet("thorn").at(time -> around(angle, 8 + 9 * Effect.clamp(time * 9), middle * (0.7 + 0.5 * random(angle)))).size(9).time(0, 0.45).frame(0));
                }
                add(beam("thorn", time -> new Vec3(0, middle, 0), scenes.targetPlace(0.6), 4).time(0, 0.35).wave(0), sheet("impact").at(scenes.targetPlace(0.6)).size(24).time(0.1, 0.35));
            }
            case GUARDED -> {
                scenes.view.follow(id);
                add(sheet("guard").at(0, icon + 8, 0).size(12).time(0, 0.6).frame(0).scale(new double[]{0, 1.6}, new double[]{0.15, 1}));
                if (scenes.target != scenes.source) add(beam("spark_blue", scenes.targetPlace(0.6), time -> new Vec3(0, middle, 0), 8).time(0, 0.5).wave(1),
                        decal("ring_blue").at(scenes.targetPlace(0)).size(44).time(0, 0.4).grow(0));
            }
            case RESISTED -> {
                String shield = number > 0 ? "shield_purple" : "shield_blue";
                scenes.view.follow(id);
                add(sheet(shield).at(0, middle, -11).size(tall * 0.9).time(0, 0.4).frames(new double[]{0, 4}, new double[]{0.12, 4.9}, new double[]{0.4, 7.9}),
                        parts(number > 0 ? "spark_purple" : "spark_white", 8).at(0, middle, -12).jitter(40, 30, 14).size(8).life(0.4).burst(0));
            }
            case COUNTER -> {
                scenes.view.follow(id);
                add(scenes.warning("warn_red", icon).time(0, 0.6), decal("ring_red").size(60).time(0, 0.4).grow(0));
                // 표시는 던진 곳이 아니라 떨어질 자리에 그대로 있어야 한다.
                if (!scenes.places.isEmpty()) {
                    SceneView mark = EffectScreen.add(new SceneView(new Spot(scenes.show.places().get(0), 0, 1), scenes.show.places().get(0), id, false, EffectScreen.now()));
                    mark.add(decal("target_red").size(28).time(0, end + 0.2), decal("bracket_red").size(32).time(0, end + 0.2).scale(new double[]{0, 2.2}, new double[]{Math.max(0.05, end), 1}));
                }
            }
            case POTION -> potion();
            case BLINK -> {
                for (Vec3 place : new Vec3[]{Vec3.ZERO, scenes.place(0)}) {
                    double from = place == Vec3.ZERO ? 0 : 0.08;
                    add(pillar("purple", place, 30, 70).time(from, from + 0.5), decal("ring_purple").at(place).size(56).time(from, from + 0.45).grow(0),
                            parts("spark_purple", 18).at(place.add(0, middle, 0)).spread(6, tall * 0.4, 6).jitter(36, 24, 36).size(8).life(0.6).burst(from));
                }
                add(beam("spark_purple", time -> new Vec3(0, middle, 0), time -> scenes.place(0).add(0, middle, 0), 12).time(0, 0.4).wave(1));
            }
            case DECOY -> {
                add(beam("mist", time -> new Vec3(0, middle, 0), time -> scenes.place(0).add(0, middle, 0), 8).time(0, 0.4).wave(2));
                puff(scenes.place(0), "mist", "ring_teal", tall);
            }

            // ---- 움직임과 둘레 ----
            case LEAP -> add(decal("ring_white").size(60).time(0, 0.45).grow(0), parts("dust", 9).at(0, 2, 0).spread(7, 0, 7).jitter(34, 6, 34).size(12).life(0.6).burst(0),
                    parts("gust", 7).at(0, 5, 0).spread(9, 3, 9).speed(0, 50, 0).size(20).life(0.5).burst(0));
            case LANDED -> add(decal("ring_dust").size(70).time(0, 0.45).grow(0), decal("crack").size(30).time(0, 2).grow(0.05),
                    parts("dust", 12).at(0, 2, 0).spread(6, 0, 6).jitter(56, 6, 56).size(14).life(0.6).burst(0));
            case DIG -> add(parts("stone_chip", 6).jitter(30, 24, 30).speed(0, 20, 0).gravity(150).size(6).life(0.6).burst(0),
                    parts("dust", 3).at(0, 1, 0).jitter(14, 10, 14).size(12).life(0.6).burst(0));
            case MEND -> add(decal("ring_green").size(scenes.blocks(number * 2.2)).time(0, 1).grow(0), decal("circle_heal").size(46).time(0, 1.5).spin(40).alpha(0.8),
                    parts("spark_green", 12).path((index, age) -> around(index * 2.4 + age * 2, scenes.blocks(number) * age, 5 + age * 6)).size(8).life(0.9).time(0, 1.3));
            case TERROR -> {
                scenes.view.follow(id);
                add(sheet("fear_eye").at(0, icon + 16, 0).size(34).time(0, 1.1).scale(new double[]{0, 0.5}, new double[]{0.25, 1.15}, new double[]{0.4, 1}),
                        decal("ring_purple").size(120).time(0, 0.7).grow(0),
                        parts("black_flame", 14).at(0, 3, 0).spread(12, 2, 12).speed(0, 26, 0).size(13).life(0.7).time(0, 1.4));
                if (scenes.target != Minecraft.getInstance().getCameraEntity()) add(parts("smoke_dark", 12).at(scenes.targetPlace(0.85)).spread(7, 5, 7).size(11).time(0, 1.8));
            }
            case COMMAND -> {
                scenes.view.follow(id);
                add(decal("ring_gold").size(scenes.blocks(number * 2.2)).time(0, 0.9).grow(0), parts("arrow_gold", 4).at(0, tall, 0).spread(8, 3, 8).speed(0, 18, 0).size(9).time(0, 1.3));
            }
            case SHIMMER -> onBody(parts("spark_white", 16).at(0, middle, 0).spread(9, tall * 0.45, 9).size(8).life(0.5).time(0, 0.9),
                    parts("mist", 6).at(0, middle, 0).spread(8, tall * 0.3, 8).size(14).life(0.6).burst(0));
            case SCENT -> add(beam("blood_drop", scenes.targetPlace(0.5), time -> new Vec3(0, tall * 0.85, -4), 10).time(0, 1).wave(2), scenes.warning("anger", icon).time(0, 0.9),
                    decal("ring_red").size(56).time(0, 0.5).grow(0));
            case PURIFIED -> onBody(parts("spark_white", 16).path((index, age) -> around(index * 2.4 + age * 5, 13, age * (tall + 8))).size(8).life(0.8).time(0, 1.4),
                    decal("ring_white").size(54).time(0, 0.5).grow(0));
            case TAUNT -> {
                add(decal("ring_red").size(90).time(0, 0.6).grow(0), decal("ring_red").size(90).time(0.2, 0.8).grow(0),
                        sheet("anger").at(scenes.targetPlace(1.15)).size(18).time(0, 1.2).loop(6),
                        beam("spark_yellow", scenes.targetPlace(0.8), time -> new Vec3(0, middle, 0), 9).time(0, 0.7).wave(1));
            }
            case STUNNED -> {
                scenes.view.follow(id);
                // 화면 가장자리의 회색 테두리가 자기 몫의 표시다.
                for (int i = 0; i < 4; i++) {
                    double angle = i * CIRCLE / 4;
                    onBody(sheet("spark_yellow").at(time -> around(angle + time * 5, 11, tall + 5 + Math.sin(time * 6 + angle) * 1.5)).size(10).time(0, end).frame(2));
                }
                onBody(sheet("swirl_slow").at(0, tall + 6, 0).size(9).time(0, end).loop(6), decal("ring_yellow").size(46).time(0, 0.4).grow(0));
            }
            case ENTHRALLED -> {
                onBody(parts("heart", (int) (4 * Math.max(1, end))).at(0, tall, 0).spread(8, 3, 8).speed(0, 16, 0).size(9).life(0.9).time(0, end + 0.3));
                if (number > 0) add(beam("heart", scenes.targetPlace(0.8), time -> new Vec3(0, middle, 0), 9).time(0, 0.8), decal("ring_pink").size(64).time(0, 0.6).grow(0));
            }
            case FREED -> onBody(decal("ring_green").size(66).time(0, 0.6).grow(0), sheet("shield_heart").at(0, middle, 0).size(tall * 1.4).time(0, 0.4).frames(new double[]{0, 5}, new double[]{0.4, 7.9}),
                    parts("spark_green", 18).at(0, middle, 0).jitter(36, 34, 36).size(9).life(0.8).burst(0));

            // ---- 나타나고 사라지기 ----
            case EXPLODE_READY -> {
                double size = number * 32;
                add(decal("circle_blast").size(size).time(0, end + 0.1).grow(0.12).spin(120), decal("bracket_red").size(size).time(0, end).scale(new double[]{0, 1.5}, new double[]{end, 1}),
                        parts("sun_flame", 16).path((index, age) -> around(index * 2.4, size / 2 * (1 - age), 4 + 12 * age)).size(11).life(0.3).time(0, end),
                        parts("smoke_dark", 10).at(0, 8, 0).spread(8, 8, 8).speed(0, 20, 0).size(12).time(0, end + 0.4));
            }
            case EXPLODE -> {
                double reach = number * 16;
                add(Scenes.impact(8, reach * 1.5, 0), decal("ring_fire").size(reach * 2.4).time(0, 0.5).grow(0), decal("scorch").size(reach * 1.1).time(0, MARK).grow(0.05),
                        parts("sun_flame", 26).at(0, 8, 0).jitter(reach * 2, reach, reach * 2).size(16).life(0.6).burst(0),
                        parts("smoke_dark", 14).at(0, 8, 0).jitter(reach, reach * 0.8, reach).speed(0, 16, 0).size(18).life(1.2).burst(0.1));
            }
            case SUMMON_READY -> {
                Acts.pose(id, "call", end);
                add(decal("circle_summon").at(scenes.place(0)).size(38).time(0, end + 0.4).spin(-60), decal("circle_summon").size(40).time(0, end).spin(50).alpha(0.7),
                        parts("poison", 8).at(scenes.place(0)).spread(10, 0, 10).speed(0, 14, 0).size(11).life(0.8).time(0.2, end + 0.4),
                        parts("dust", 7).at(scenes.place(0)).spread(9, 0, 9).jitter(12, 8, 12).size(10).life(0.5).time(end * 0.5, end + 0.3));
            }
            case SUMMON -> {
                add(pillar("green", scenes.place(0), 30, 80).time(0, 0.8));
                puff(scenes.place(0), "dust", "ring_green", tall);
            }
            case SPLIT -> {
                puff(Vec3.ZERO, "poison", "ring_green", 24);
                add(parts("venom_drop", 18).at(0, 14, 0).jitter(70, 30, 70).speed(0, 40, 0).gravity(150).size(9).life(0.8).burst(0), Scenes.impact(14, 40, 0));
            }
            case TWIN -> {
                Vec3 place = scenes.place(0);
                add(beam("spark_cyan", time -> new Vec3(0, middle, 0), time -> place.add(0, middle, 0), 10).time(0, 0.9).wave(2),
                        decal("circle_soul").size(44).time(0, 1.3).spin(80), decal("circle_soul").at(place).size(44).time(0, 1.3).spin(-80),
                        pillar("cyan", place, 34, 90).time(0, 0.9));
                puff(place, "mist", "ring_cyan", tall);
            }
            case TWIN_RAGE -> {
                scenes.view.follow(id);
                Vec3 grave = scenes.place(0);
                add(parts("soul", 8).path((index, age) -> grave.scale(1 - age).add(around(index * 2.1 + age * 5, 9 * Math.sin(age * Math.PI), 8 + age * middle))).size(11).life(0.9).animate(8).time(0, 1.4),
                        pillar("red", Vec3.ZERO, 44, 130).time(0.7, 1.7), decal("ring_red").size(120).time(0.7, 1.3).grow(0), decal("ring_red").size(120).time(0.95, 1.55).grow(0),
                        sheet("anger").at(9, tall + 8, 0).size(18).time(0.6, 2).loop(6));
            }
            case VANISH -> {
                if (number > 0) add(parts("soul", 5).at(0, middle * 0.6, 0).spread(9, 4, 9).speed(0, 30, 0).size(11).life(1).animate(8).time(0, 1.3));
                puff(Vec3.ZERO, "smoke_dark", number > 0 ? "ring_cyan" : "ring_purple", tall);
            }

            // ---- 끌어당기기 ----
            case PULL_READY -> {
                Acts.pose(id, "call", end);
                double size = scenes.blocks(number * 2);
                scenes.view.follow(id);
                add(decal("circle_pull").size(size).time(0, end + 0.2).grow(end * 0.7).spin(-60), scenes.warning("warn", icon),
                        parts("spark_purple", 14).path(Scenes.gather(30, 4, middle, -3)).size(9).life(0.5).time(0, end));
            }
            case PULL -> {
                Acts.pose(id, "pull", end);
                double size = scenes.blocks(number * 2);
                scenes.view.follow(id);
                add(decal("circle_pull").size(size).time(0, end).grow(0).spin(-160),
                        parts("spark_purple", 60).path((index, age) -> around(index * 2.4 - age * 3, size / 2 * (1 - age), 3 + age * 14)).size(9).life(0.7).time(0, end),
                        parts("dust", 26).path((index, age) -> around(index * 1.7 - age * 2, size / 2 * (1 - age), 2 + age * 5)).size(12).life(0.8).time(0, end));
                // 고리가 바깥에서 안으로 거듭 줄어든다.
                for (double from = 0; from < end - 0.3; from += 0.4) {
                    add(decal("circle_pull").size(size).time(from, from + 0.4).alpha(0.6).scale(new double[]{from, 1}, new double[]{from + 0.4, 0.1}));
                }
            }

            // ---- 과충전의 마법구와 응급 토템 ----
            case ORB -> {
                Effect.Place goal = scenes.targetPlace(0.5), stop = scenes.target != null ? goal : time -> scenes.place(0);
                Effect.Place way = time -> stop.at(time).scale(Math.min(1, time / end));
                add(sheet("orb").at(way).size(17).time(0, end).loop(12), parts("spark_purple", (int) (end * 34) + 2).at(way).jitter(9, 9, 9).size(8).life(0.45).time(0, end + 0.4));
            }
            case ORB_HIT -> {
                double size = number > 0 ? number * 32 : 34;
                add(Scenes.impact(0, size * 0.9, 0), sheet("shield_purple").size(size).time(0, 0.35).frames(new double[]{0, 5}, new double[]{0.35, 7.9}),
                        parts("spark_purple", 16).jitter(size, size * 0.8, size).size(9).life(0.5).burst(0));
            }
            case TOTEM -> {
                double size = number * 32;
                add(decal("circle_totem").size(size).time(0, end + 0.2).grow(0).alpha(0.75), decal("ring_gold").size(size * 1.1).time(0, 0.8).grow(0),
                        parts("plus_gold", 7).at(0, 12, 0).spread(8, 6, 8).speed(0, 20, 0).size(9).time(0, end + 0.4));
            }
            case TOTEM_BREAK -> add(Scenes.impact(10, 34, 0), decal("ring_gold").size(60).time(0, 0.5).grow(0),
                    parts("coin", 12).at(0, 10, 0).jitter(46, 24, 46).speed(0, 30, 0).gravity(140).size(6).life(0.8).animate(12).burst(0),
                    parts("dust", 6).at(0, 8, 0).jitter(20, 14, 20).size(12).life(0.6).burst(0));

            // ---- 메두사 ----
            case SERPENTS -> {
                add(decal("circle_snake").size(70).time(0, end + 0.8).spin(40), decal("ring_lime").size(110).time(end, end + 0.6).grow(0));
                for (Vec3 place : scenes.places) {
                    add(lane("lane_gaze", place, place.scale(3), 12).time(0.1, end + 0.3),
                            parts("poison", 6).at(place).spread(4, 1, 4).speed(0, 16, 0).size(12).life(0.7).time(end, end + 0.8));
                }
            }
            case VENOM_BITE -> onBody(sheet("bite").at(0, middle, 0).size(20).time(0, 0.35),
                    sheet("poison_stack").at(0, tall + 12, 0).size(26).time(0, 1.6).frame((int) number - 1).scale(new double[]{0, 1.5}, new double[]{0.15, 1}),
                    parts("venom_drop", 9).at(0, middle, 0).jitter(28, 20, 28).speed(0, 20, 0).gravity(130).size(8).life(0.7).burst(0.05));
            case REFLECT -> {
                Effect.Place shield = scenes.targetPlace(0.7);
                Effect.Place eyes = time -> new Vec3(0, tall * 0.85, 0);
                add(ray("lane_gaze", shield, eyes, 12).time(0, 0.7).speed(6), sheet("impact").at(shield).size(34).time(0, 0.3), sheet("impact").at(eyes).size(48).time(0.1, 0.4),
                        decal("ring_stone").size(100).time(0.15, 0.8).grow(0), decal("ring_lime").at(scenes.targetPlace(0)).size(70).time(0, 0.5).grow(0),
                        parts("stone_chip", 16).at(0, tall * 0.7, 0).jitter(50, 30, 50).speed(0, 20, 0).gravity(140).size(8).life(0.9).burst(0.15));
            }
            case MOLT -> add(decal("circle_snake").size(80).time(0, 1.4).spin(-90), decal("ring_lime").size(120).time(0, 0.6).grow(0),
                    lane("lane_gaze", Vec3.ZERO, scenes.place(0), 26).time(0, end + 0.3), decal("circle_snake").at(scenes.place(0)).size(56).time(0.1, end + 0.5).spin(60),
                    parts("poison", 16).at(0, tall * 0.4, 0).spread(10, tall * 0.3, 10).speed(0, 14, 0).size(16).life(0.9).time(0, 1.3));
            case COILED -> {
                scenes.view.follow(id);
                add(decal("circle_snake").size(36).time(0, end).spin(-50).pulse(0.05), parts("venom_drop", (int) (end * 4)).at(0, 8, 0).spread(8, 2, 8).speed(0, 8, 0).gravity(60).size(6).time(0, end));
            }
            case PETRIFIED -> add(decal("ring_stone").size(76).time(0, 0.5).grow(0), decal("ring_lime").size(110).time(0.1, 0.7).grow(0), decal("crack").size(40).time(0, 2.4).grow(0.1),
                    parts("stone_chip", 14).path((index, age) -> around(index * 2.4, 24 * (1 - age), 4 + random(index) * tall)).size(8).life(0.35).time(0, 0.5));
            case SHATTER -> add(Scenes.impact(middle, 40, 0), decal("ring_stone").size(80).time(0, 0.5).grow(0),
                    parts("stone_chip", 26).at(0, middle, 0).spread(6, tall * 0.35, 6).jitter(60, 30, 60).speed(0, 30, 0).gravity(160).size(9).life(0.9).burst(0),
                    parts("dust", 10).at(0, middle * 0.6, 0).spread(6, tall * 0.2, 6).jitter(24, 10, 24).size(15).life(0.8).burst(0));
            default -> { }
        }
    }

    /** 펑 하고 연기에 싸인다. */
    private void puff(Vec3 place, String smoke, String ring, double tall) {
        add(decal(ring).at(place).size(54).time(0, 0.5).grow(0),
                parts(smoke, 14).at(place.add(0, tall * 0.5, 0)).spread(8, tall * 0.35, 8).jitter(22, 12, 22).size(15).life(0.8).burst(0));
    }

    /** 죽은 자리에서 영혼이나 핏방울이 죽인 좀비에게 빨려 간다. */
    private void absorb() {
        Effect.Place killer = scenes.targetPlace(0.6);
        boolean blade = number > 0;
        add(parts(blade ? "blood_drop" : "soul", blade ? 14 : 7).path((index, age) -> {
            Vec3 goal = killer.at(0);
            return new Vec3(goal.x * age * age, lerp(8, goal.y, age), goal.z * age * age).add(around(index * 2.1 + age * 5, Math.sin(age * Math.PI) * 10, 0));
        }).size(blade ? 8 : 10).life(0.9).animate(8).time(0, 1.5), decal(blade ? "ring_red" : "ring_cyan").at(killer).size(54).time(0.9, 1.4).grow(0));
        if (!blade) add(parts("arrow_up", 4).at(scenes.targetPlace(0.9)).spread(8, 3, 8).speed(0, 20, 0).size(9).time(1, 2));
    }

    /** 물약마다 다른 구름. 0부터 독, 감속, 나약함, 위더 */
    private void potion() {
        String cloud = new String[]{"poison", "mist", "smoke_dark", "black_flame"}[Math.max(0, (int) number)];
        String ring = new String[]{"ring_green", "ring_blue", "ring_purple", "ring_cyan"}[Math.max(0, (int) number)];
        add(decal(ring).size(130).time(0, 0.6).grow(0), Scenes.impact(4, 28, 0),
                parts(cloud, 24).at(0, 6, 0).spread(30, 3, 30).jitter(14, 6, 14).speed(0, 8, 0).size(17).life(1.1).time(0, 1.5));
    }
}
