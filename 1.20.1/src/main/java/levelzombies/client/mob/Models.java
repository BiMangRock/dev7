package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import levelzombies.LevelZombies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 몹이 아닌 것의 모델: 신화 무기, 모루, 저승문, 이펙트로 나오는 뱀 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Models {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "mob_models", END = ".json";
    private static final Map<String, BoneModel> LOADED = new HashMap<>();

    /** 미리 읽어 둔 모델. 리소스를 다시 읽을 때마다 새로 만든다. */
    private static volatile Map<String, BoneModel> warm = new ConcurrentHashMap<>();

    private Models() {
    }

    public static BoneModel get(String name) {
        return LOADED.computeIfAbsent(name, key -> {
            BoneModel ready = warm.remove(key);
            return ready != null ? ready : new BoneModel(Minecraft.getInstance().getResourceManager(), key);
        });
    }

    /** 리소스를 다시 읽으면 모델도 새로 읽는다. */
    @SubscribeEvent
    public static void onReload(EntityRenderersEvent.AddLayers event) {
        LOADED.clear();
        Flora.clear();
    }

    /** 큰 모델을 싸우는 도중에 읽으면 화면이 멈칫한다. 렌더러가 스스로 읽은 것을 뺀 나머지를 뒤에서 천천히 읽어 둔다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void warmUp(EntityRenderersEvent.AddLayers event) {
        Map<String, BoneModel> into = new ConcurrentHashMap<>();
        warm = into;
        Set<String> read = Set.copyOf(BoneModel.READ);
        BoneModel.READ.clear();
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        Thread thread = new Thread(() -> warmUp(resources, read, into), "levelzombies models");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    private static void warmUp(ResourceManager resources, Set<String> read, Map<String, BoneModel> into) {
        for (ResourceLocation file : resources.listResources(FOLDER, path -> path.getPath().endsWith(END)).keySet()) {
            if (warm != into) return;
            if (!file.getNamespace().equals(LevelZombies.ID)) continue;
            String name = file.getPath().substring(FOLDER.length() + 1, file.getPath().length() - END.length());
            if (read.contains(name) || BoneModel.READ.contains(name)) continue;
            try {
                BoneModel model = new BoneModel(resources, name);
                model.rank();
                into.put(name, model);
            } catch (RuntimeException e) {
                // 읽지 못한 것은 쓸 때 다시 읽고, 그때 무엇이 잘못됐는지 알린다.
                LOGGER.warn("Could not warm up model {}", name, e);
            }
        }
    }

    /** 빛나는 부분이 없는 모델을 다른 그림으로 그린다. */
    public static void render(String name, ResourceLocation skin, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        get(name).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 지금 자세 그대로, 빛나는 부분까지 그린다. pose는 Y가 위이고 앞이 -Z인 좌표여야 한다. */
    public static void render(String name, PoseStack pose, MultiBufferSource buffers, int light) {
        render(name, name, pose, buffers, light);
    }

    /** 위에서부터 part(0~1)만큼 조각나 사라진 모습 */
    public static void renderFading(String name, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        renderFading(name, name, part, pose, buffers, light);
    }

    /** 다른 그림을 입고 위에서부터 사라지는 모습 */
    public static void renderFading(String name, String skin, float part, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel model = get(name);
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        model.renderFading(part, true, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(skin))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        model.renderFading(part, true, pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(skin + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 색만 다른 그림이 여럿인 모델. skin은 입힐 그림의 이름 */
    public static void render(String name, String skin, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel model = get(name);
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(skin))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        model.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(skin + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 말라 굳어 가는 모델. hard(0~1)만큼 _dry 그림을 덮고, cut(0~1)만큼 상자가 흩어져 사라졌다. */
    static void renderAging(String name, float hard, float cut, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel model = get(name);
        float gone = Math.max(0.001F, cut);
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        if (hard < 1) {
            model.renderFading(gone, false, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(name))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            float glow = 1 - hard;
            model.renderFading(gone, false, pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(name + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glow, glow, glow, 1);
        }
        if (hard > 0) {
            RenderType dry = hard < 1 ? RenderType.entityTranslucent(MobModels.texture(name + "_dry")) : RenderType.entityCutoutNoCull(MobModels.texture(name + "_dry"));
            model.renderFading(gone, false, pose, buffers.getBuffer(dry), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, hard);
        }
        pose.popPose();
    }

    /** 위에서부터 bare(0~1)만큼 살이 벗겨져 뼈가 드러난 모델. cut이 커지면 뼈까지 사라진다. */
    static void renderBaring(String name, float bare, float cut, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel model = get(name);
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        float gone = Math.max(0.001F, Math.max(bare, cut));
        model.renderFading(gone, true, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(name))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        if (cut < 0.5F) model.renderBones(bare, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(name + "_bone"))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
}
