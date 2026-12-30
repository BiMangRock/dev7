package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.relic.RelicItems;
import levelzombies.relic.SoulItem;
import levelzombies.scroll.ScrollItem;
import levelzombies.scroll.ScrollItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.Effect.decal;
import static levelzombies.client.fx.Effect.parts;

/** 떨어진 유물에서 솟는 무지개 빛기둥과, 영혼과 증표, 주문서와 꽃에서 솟는 금색 빛기둥 */
final class RelicLight {
    private static final double RANGE = 64;
    private static final Map<Integer, SceneView> SHOWN = new HashMap<>();

    private RelicLight() {
    }

    static void clear() {
        SHOWN.clear();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null || viewer.tickCount % 5 != 0) return;
        Set<Integer> wanted = new HashSet<>();
        for (ItemEntity item : game.level.getEntitiesOfClass(ItemEntity.class, new AABB(viewer.position(), viewer.position()).inflate(RANGE))) {
            ItemStack stack = item.getItem();
            boolean relic = RelicItems.relics().contains(stack.getItem());
            if (!relic && !(stack.getItem() instanceof SoulItem) && !(stack.getItem() instanceof ScrollItem) && !stack.is(ScrollItems.BLOOD_FLOWER.get()) && !stack.is(ScrollItems.MERCY_FLOWER.get()) && !stack.is(RelicItems.TOKEN.get())) continue;
            wanted.add(item.getId());
            if (!SHOWN.containsKey(item.getId())) SHOWN.put(item.getId(), EffectScreen.add(create(item, relic)));
        }
        SHOWN.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            EffectScreen.remove(entry.getValue());
            return true;
        });
    }

    private static SceneView create(ItemEntity item, boolean relic) {
        SceneView view = new SceneView(new Spot(item.position(), 0, 1), item.position(), item.getId(), false, EffectScreen.now()).follow(item.getId()).forever();
        if (relic) {
            view.add(decal("circle_judge").size(56).spin(24), new Column("pillar_rainbow", 24, 420));
            for (String color : new String[]{"pink", "yellow", "cyan", "green"}) view.add(motes("spark_" + color, 4, 14));
        } else {
            view.add(decal("ring_gold").size(30).spin(30), new Column("pillar_gold", 11, 190), motes("gold_mote", 7, 8));
        }
        return view;
    }

    /** 기둥을 감고 오르는 빛 */
    private static Effect motes(String sprite, double perSecond, double radius) {
        return parts(sprite, 0).path((index, age) -> {
            double angle = index * 2.4 + age * 4;
            return new Vec3(Math.sin(angle) * radius, 2 + age * 70, Math.cos(angle) * radius);
        }).size(6).life(1.8).forever(perSecond);
    }

    /** 사라질 때까지 솟는 빛기둥 */
    private static final class Column extends Effect {
        private static final double GROW = 0.6;

        private final Sprite image;
        private final double width;
        private final double height;

        private Column(String sprite, double width, double height) {
            image = Sprite.of(sprite);
            this.width = width;
            this.height = height;
        }

        @Override
        void draw(Painter painter, double time) {
            double flow = time * 0.7;
            // 밝은 하늘에서도 색이 남도록 더하지 않고 덮는다.
            painter.begin(image, false, false, VertexFormat.Mode.QUADS);
            painter.pillar(Vec3.ZERO, width * (1 + 0.08 * Math.sin(time * 3)), height * clamp(time / GROW), flow, flow - height / 64, 0.7);
            painter.end();
        }
    }
}
