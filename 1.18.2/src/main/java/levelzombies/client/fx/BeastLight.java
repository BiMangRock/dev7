package levelzombies.client.fx;

import levelzombies.grove.Beast;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** 신수의 발밑을 도는 옥색 조각 */
final class BeastLight {
    private static final double RANGE = 32;
    private static final Map<Integer, SceneView> SHOWN = new HashMap<>();

    private BeastLight() {
    }

    static void clear() {
        SHOWN.clear();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null || viewer.tickCount % 5 != 0) return;
        Set<Integer> wanted = new HashSet<>();
        for (Beast beast : game.level.getEntitiesOfClass(Beast.class, new AABB(viewer.position(), viewer.position()).inflate(RANGE), Entity::isAlive)) {
            wanted.add(beast.getId());
            if (!SHOWN.containsKey(beast.getId())) SHOWN.put(beast.getId(), EffectScreen.add(GroveScenes.feet(beast)));
        }
        SHOWN.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            EffectScreen.remove(entry.getValue());
            return true;
        });
    }
}
