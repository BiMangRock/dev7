package levelzombies.client.fx;

import levelzombies.ability.Ability;
import levelzombies.ability.BodySize;
import levelzombies.ability.Tier;
import levelzombies.client.ClientZombies;
import levelzombies.net.State;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.parts;
import static levelzombies.client.fx.Effect.random;
import static levelzombies.client.fx.Effect.sheet;

/** 분노나 방어막처럼 이어지는 상태와, 신화 능력과 높은 등급이 늘 내는 빛 */
final class States {
    private static final double RANGE = 40;
    private static final double CIRCLE = Math.PI * 2;
    /** 방어막 그림: 0~3은 가만히, 4는 맞았을 때, 5~7은 깨질 때 */
    private static final int SHIELD_HIT = 4;
    private static final double HIT_SECONDS = 0.14;

    /** 이어지는 장면 하나를 가리키는 이름 */
    private record Key(int entity, String name) {
    }

    private static final Map<Key, SceneView> SHOWN = new LinkedHashMap<>();
    /** 방어막의 양과 마지막으로 맞은 시각 */
    private static final Map<Integer, double[]> SHIELDS = new HashMap<>();

    private States() {
    }

    static void clear() {
        SHOWN.clear();
        SHIELDS.clear();
    }

    /**
     * 몸 둘레의 빛은 좀비 수만큼 늘어나므로 재생 중인 장면에 넣지 않고 따로 모아 그린다. 넣으면 좀비가 몰렸을 때 공격 이펙트가 거의 다 밀려난다.
     */
    static Collection<SceneView> all() {
        return SHOWN.values();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        Set<Key> wanted = new HashSet<>();
        for (ZombieSync info : ClientZombies.all()) {
            if (viewer == null || !(game.level.getEntity(info.entityId()) instanceof LivingEntity zombie) || !zombie.isAlive()
                    || zombie.distanceToSqr(viewer) > RANGE * RANGE || ClientZombies.isHidden(zombie)) continue;
            watchShield(info);
            for (State state : info.states()) wanted.add(new Key(zombie.getId(), state.name()));
            for (Map.Entry<Ability, Integer> entry : info.abilities().entrySet()) {
                if (entry.getKey().tier == Tier.MYTHIC) wanted.add(new Key(zombie.getId(), entry.getKey().id));
            }
            if (info.grade() >= 4) wanted.add(new Key(zombie.getId(), "grade" + info.grade()));
        }
        for (Key key : wanted) {
            if (!SHOWN.containsKey(key)) SHOWN.put(key, create(key, (LivingEntity) game.level.getEntity(key.entity)));
        }
        SHOWN.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            breakShield(entry.getKey());
            return true;
        });
    }

    private static SceneView create(Key key, LivingEntity zombie) {
        SceneView view = new SceneView(new Spot(zombie.position(), 0, BodySize.scale(zombie)), zombie.position(), key.entity, false, EffectScreen.now())
                .follow(key.entity).forever();
        double height = zombie.getBbHeight() * 16;
        switch (key.name) {
            case "RAGE" -> view.add(parts("rage_flame", 0).at(0, height * 0.35, 0).spread(10, height * 0.3, 8).speed(0, 26, 0).size(12).life(0.6).forever(22),
                    sheet("anger").at(9, height + 5, 0).size(13).loop(6), decal("ring_red").size(90).time(0, 0.6).grow(0));
            case "SHIELD" -> view.add(bubble(key.entity, "shield_blue", height), decal("ring_cyan").size(80).time(0, 0.5).grow(0));
            case "OVERHEAL" -> view.add(bubble(key.entity, "shield_gold", height),
                    parts("plus_gold", 0).at(0, height * 0.3, 0).spread(15, height * 0.3, 12).speed(0, 18, 0).size(8).life(0.9).forever(6));
            case "INVULNERABLE" -> view.add(parts("spark_gold", 0).at(0, 4, 0).spread(18, 2, 18).speed(0, 34, 0).size(8).forever(8));
            case "FLYING" -> view.add(parts("gust", 0).at(0, 2, 0).spread(12, 4, 12).speed(0, -26, 0).size(20).life(0.5).forever(9),
                    parts("cloud", 0).at(0, 0, 0).spread(9, 1, 9).speed(0, -10, 0).size(12).life(0.6).forever(7));
            case "grade4" -> glints(view, "spark_gold", 3, 13, 22);
            case "grade5" -> {
                view.add(sheet("glow_purple").at(0, 18, 0).size(74).frame(0));
                glints(view, "spark_purple", 6, 15, 22);
            }
            case "zeus" -> {
                for (int i = 0; i < 4; i++) view.add(arc(i));
            }
            case "hades" -> view.add(flames("soul_flame", 11, 7, 10));
            case "poseidon" -> view.add(flames("water_drop", 16, 12, 6));
            case "aphrodite" -> view.add(flames("heart", 15, 5, 7));
            case "titan" -> view.add(flames("dust", 13, 5, 8));
            case "midas" -> glints(view, "spark_gold", 6, 15, 20);
            case "chronos" -> glints(view, "spark_gold", 3, 15, 24);
            case "nyx" -> glints(view, "spark_purple", 8, 22, 22);
            case "apollo" -> glints(view, "spark_gold", 6, 18, 32);
            case "aion" -> glints(view, "spark_purple", 5, 18, 26);
            default -> { }
        }
        return view;
    }

    // ---- 방어막 ----

    private static void watchShield(ZombieSync info) {
        double[] shield = SHIELDS.computeIfAbsent(info.entityId(), id -> new double[]{0, -1});
        if (info.barrier() < shield[0]) shield[1] = EffectScreen.now();
        shield[0] = info.barrier();
    }

    private static Effect bubble(int entity, String sprite, double height) {
        return sheet(sprite).at(0, height * 0.55, 0).size(height * 1.45).scale(new double[]{0, 0.3}, new double[]{0.2, 1.08}, new double[]{0.3, 1})
                .frames(time -> {
                    double[] shield = SHIELDS.get(entity);
                    return shield != null && EffectScreen.now() - shield[1] < HIT_SECONDS ? SHIELD_HIT : time * 5 % SHIELD_HIT;
                });
    }

    /** 방어막이 다 닳으면 조각나며 사라진다. */
    private static void breakShield(Key key) {
        boolean shield = key.name.equals("SHIELD");
        if (!shield && !key.name.equals("OVERHEAL")) return;
        SHIELDS.remove(key.entity);
        if (!(Minecraft.getInstance().level.getEntity(key.entity) instanceof LivingEntity zombie)) return;
        double height = zombie.getBbHeight() * 16;
        EffectScreen.add(new SceneView(new Spot(zombie.position(), 0, BodySize.scale(zombie)), zombie.position(), key.entity, false, EffectScreen.now())
                .follow(key.entity).add(sheet(shield ? "shield_blue" : "shield_gold").at(0, height * 0.55, 0).size(height * 1.45).time(0, 0.35)
                        .frames(new double[]{0, 5}, new double[]{0.35, 7.99})));
    }

    // ---- 늘 나는 빛 ----

    /** 몸 둘레 여기저기서 반짝인다. */
    private static void glints(SceneView view, String sprite, int count, double radius, double height) {
        for (int i = 0; i < count; i++) {
            int index = i;
            view.add(sheet(sprite).size(7).loop(7).at(time -> {
                double step = time * 0.7 + index * 1.7, turn = Math.floor(step);
                double angle = random(turn * 7 + index) * CIRCLE, reach = radius * Math.sqrt(random(turn + index * 31));
                return new Vec3(Math.sin(angle) * reach, 4 + random(turn * 3 + index * 17) * height * 1.6, Math.cos(angle) * reach);
            }));
        }
    }

    private static Effect flames(String sprite, double radius, double perSecond, double size) {
        return parts(sprite, 0).at(0, 6, 0).spread(radius, 6, radius * 0.7).speed(0, 20, 0).size(size).life(0.9).forever(perSecond);
    }

    /** 몸을 따라 튀는 전기 */
    private static Effect arc(int index) {
        return sheet("arc").size(13).frame(index % 2).at(time -> {
            double turn = Math.floor(time * 7 + index * 0.4);
            if (random(turn * 5 + index) <= 0.35) return new Vec3(0, -900, 0);
            double angle = random(turn + index * 9) * CIRCLE;
            return new Vec3(Math.sin(angle) * 13, 6 + random(turn * 3 + index) * 18 * 1.7, Math.cos(angle) * 13);
        });
    }
}
