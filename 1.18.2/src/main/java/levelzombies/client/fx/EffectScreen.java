package levelzombies.client.fx;

import levelzombies.LevelZombies;
import levelzombies.client.Lift;
import levelzombies.client.Quality;
import levelzombies.client.Sight;
import levelzombies.client.look.Acts;
import levelzombies.client.mob.Flora;
import levelzombies.client.myth.MythView;
import levelzombies.net.Scene;
import levelzombies.net.ShotLook;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 재생 중인 장면을 모아 두고 세계 위에 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class EffectScreen {
    private static final double RANGE = 64;

    private static final List<SceneView> SCENES = new ArrayList<>();
    private static long ticks;

    private EffectScreen() {
    }

    /** 게임을 멈추면 함께 멈추는 시각(초) */
    public static double now() {
        return (ticks + (Minecraft.getInstance().isPaused() ? 0 : Minecraft.getInstance().getFrameTime())) / 20;
    }

    public static void receive(Show show) {
        if (Minecraft.getInstance().level == null) return;
        if (show.scene() == Scene.SHOT) {
            ShotTrails.mark(show.source(), ShotLook.of((int) show.number()));
            return;
        }
        if (show.scene() == Scene.STOP) {
            Acts.stop(show.source());
            MergeScene.stop(show.source());
            SCENES.removeIf(scene -> scene.cancelable && scene.source == show.source());
            return;
        }
        add(Scenes.create(show));
        Shock.feel(show);
    }

    static SceneView add(SceneView scene) {
        if (SCENES.size() >= room()) makeRoom();
        SCENES.add(scene);
        return scene;
    }

    /** 한꺼번에 재생할 장면의 수. 좀비가 몰려 몸 둘레의 빛이 많으면 줄이되, 공격 이펙트가 모두 밀려나지 않게 얼마는 남긴다. */
    private static int room() {
        int most = Quality.get().scenes;
        return Math.max(most / 4, most - States.all().size());
    }

    /** 꾸미기만 하는 장면부터, 그다음은 잠깐 나오는 장면을 오래된 것부터 하나 지운다. 공격을 알리는 장면만 남았으면 지우지 않는다. */
    private static void makeRoom() {
        SCENES.stream().filter(old -> old.weight() == SceneView.Weight.DECOR).findFirst()
                .or(() -> SCENES.stream().filter(old -> old.weight() == SceneView.Weight.PASSING).findFirst()).ifPresent(SCENES::remove);
    }

    static void remove(SceneView scene) {
        SCENES.remove(scene);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || game.level == null || game.isPaused()) return;
        ticks++;
        States.onTick();
        Domes.onTick();
        GrimScenes.onTick();
        Shock.onTick();
        MythGlow.onTick();
        RelicLight.onTick();
        BeastLight.onTick();
        RageAura.onTick();
        TreeSteps.onTick();
        ShotTrails.onTick();
        SCENES.removeIf(scene -> scene.isOver(ticks / 20.0));
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Flora.frame();
            Sculptor.startFrame();
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SCENES.isEmpty() && ShotTrails.isEmpty() && States.all().isEmpty() || game.level == null) return;
        Map<BlockPos, Double> floors = Painter.newFloors();
        Sight.look(event.getPoseStack().last().pose());
        Painter painter = new Painter(game.level, event.getPoseStack().last().pose(), event.getCamera(), floors);
        double now = now();
        List<SceneView> near = SCENES.stream().filter(scene -> scene.isNear(event.getCamera().getPosition(), RANGE)).toList();
        Painter.setUp();
        for (SceneView scene : near) scene.draw(painter, now, event.getPartialTick(), true);
        painter.flush();
        SceneView.drawBodies(States.all(), painter, now, event.getPartialTick());
        for (SceneView scene : near) scene.draw(painter, now, event.getPartialTick(), false);
        painter.flush();
        if (!ShotTrails.isEmpty()) ShotTrails.draw(painter, now);
        Painter.cleanUp();
    }

    @SubscribeEvent
    public static void onUnload(WorldEvent.Unload event) {
        if (event.getWorld().isClientSide()) clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        clear();
    }

    private static void clear() {
        SCENES.clear();
        States.clear();
        Domes.clear();
        GrimScenes.clear();
        Grims.clear();
        Shock.clear();
        MythGlow.clear();
        RelicLight.clear();
        BeastLight.clear();
        RageAura.clear();
        TreeSteps.clear();
        ShotTrails.clear();
        MythView.clear();
        Acts.clear();
        MergeScene.clear();
        Lift.clear();
    }
}
