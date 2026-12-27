package levelzombies.client.fx;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.client.Quality;
import levelzombies.mob.ChlorisSeed;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 나무 정령의 무거운 걸음. 발이 닿을 때마다 쿵 소리와 함께 흙이 튀고 잎이 떨어지고, 바로 옆에 있으면 화면이 조금 덜컹한다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
final class TreeSteps {
    private static final double RANGE = 28;
    private static final double SHAKES = 6;
    /** 몸의 가운데에서 닿는 발까지, 앞으로와 옆으로 (블록) */
    private static final double AHEAD = 0.85, ASIDE = 0.25;
    private static final int[] CLODS = {0x5C3C24, 0x7C5434, 0x4C8C34, 0x3C2818}, DUST = {0xB8A078, 0x9C8058, 0xCCB890}, LEAVES = {0x66B86C, 0x34905A, 0xFFC0D8};

    /** 나무마다 지금까지 디딘 걸음의 수 */
    private static final Map<Integer, Integer> STEPS = new HashMap<>();
    private static double shakenAt = -10;
    private static float shaken;

    private TreeSteps() {
    }

    static void clear() {
        STEPS.clear();
    }

    static void onTick() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null) return;
        List<ChlorisSeed> trees = game.level.getEntitiesOfClass(ChlorisSeed.class, new AABB(viewer.position(), viewer.position()).inflate(RANGE),
                seed -> seed.plant() == ChlorisSeed.Plant.TREE && seed.canRoam() && !seed.isGrim() && seed.isAlive() && seed.stage() == ChlorisSeed.Stage.GROWN);
        STEPS.keySet().removeIf(id -> trees.stream().noneMatch(tree -> tree.getId() == id));
        for (ChlorisSeed tree : trees) {
            int step = (int) Math.floor(tree.stride(1) * 2);
            Integer last = STEPS.put(tree.getId(), step);
            if (last != null && step > last) land(tree, step, viewer);
        }
    }

    private static void land(ChlorisSeed tree, int step, Entity viewer) {
        Vec3 ahead = Vec3.directionFromRotation(0, tree.yBodyRot), left = new Vec3(ahead.z, 0, -ahead.x);
        Vec3 foot = tree.position().add(ahead.scale(AHEAD)).add(left.scale(step % 2 == 0 ? ASIDE : -ASIDE));
        tree.level.playLocalSound(foot.x, foot.y, foot.z, ModSounds.CHLORIS_STOMP, SoundSource.HOSTILE, 0.45F, 0.62F + 0.06F * (step % 2), false);
        double away = viewer.distanceTo(tree);
        if (away < SHAKES) {
            shakenAt = EffectScreen.now();
            shaken = (float) (0.9 * (1 - away / SHAKES));
        }
        SceneView view = new SceneView(new Spot(foot, 0, 1), foot, tree.getId(), false, EffectScreen.now());
        Vec3 body = view.local(tree.position());
        EffectScreen.add(view.weigh(SceneView.Weight.DECOR).add(new Garden(0, 2.6, (garden, time) -> draw(garden, body, step, time))));
    }

    private static void draw(Garden garden, Vec3 body, int step, double time) {
        garden.soil(ground -> {
            for (int i = 0; i < 26 && time < 0.9; i++) {
                if (!Quality.keeps(i)) continue;
                double angle = i * 2.4 + step, far = 5 + (8 + 24 * dice(i, step)) * time, high = 1 + (26 + 40 * dice(step, i)) * time - 95 * time * time, size = 0.8 + 1.7 * dice(i, 3);
                if (high > 0) Garden.slab(ground, around(angle, far, high), time * 9 + i, angle, 0, size, size, size, CLODS[i % 4]);
            }
            double part = time / 1.1;
            for (int i = 0; i < 11 && part < 1; i++) {
                double angle = i * CIRCLE / 11 + step + dice(i, 9), far = 6 + (13 + 7 * dice(i, step)) * (1 - Math.pow(1 - part, 3)), size = (2.2 + 3.4 * dice(step, i)) * ramp(0, 0.12, part) * (1 - ramp(0.35, 1, part));
                if (size > 0.25) Garden.slab(ground, around(angle, far, 1.4 + 5 * part * dice(i, 4)), 0, i + time, 0, size, size, size, DUST[i % 3]);
            }
            // 잎은 흔들흔들 내려온다.
            double fall = time - 0.12;
            for (int i = 0; i < 6 && fall > 0; i++) {
                double angle = i * 1.9 + step * 2.2, far = 9 + 9 * dice(i, step + 5), high = 34 + 26 * dice(step, i + 3) - 22 * fall - 3 * Math.sin(fall * 5 + i), size = Math.min(1, fall * 5);
                if (high < 0.6) continue;
                Vec3 at = body.add(Math.sin(angle) * far + 3 * Math.sin(fall * 3.4 + i), high, Math.cos(angle) * far + 3 * Math.cos(fall * 2.7 + i));
                Garden.slab(ground, at, 0.7 * Math.sin(fall * 4 + i), angle + fall * 2, 0.8 * Math.cos(fall * 3.4 + i), 2.2 * size, 0.35, 1.3 * size, LEAVES[i % 3]);
            }
        });
    }

    /** 발이 닿는 순간 화면이 아래로 살짝 덜컹한다. */
    @SubscribeEvent
    public static void onCamera(EntityViewRenderEvent.CameraSetup event) {
        double age = EffectScreen.now() - shakenAt;
        if (age >= 0 && age < 0.6) event.setPitch(event.getPitch() + (float) (shaken * Math.exp(-age * 9) * Math.sin(age * 34)));
    }
}
