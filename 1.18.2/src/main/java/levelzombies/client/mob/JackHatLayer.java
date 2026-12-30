package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.client.JackView;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 잭이 사람에게 씌운 모자. 투구는 벗기지 않고 그 위에 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class JackHatLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** 모자 모델에서 머리 밑이 있는 높이 */
    private static final float NECK = 56 / 16F;
    /** 투구를 쓴 머리까지 덮는 크기 */
    private static final float SIZE = 0.56F;

    private JackHatLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) renderer.addLayer(new JackHatLayer(renderer));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walk, float walkAmount, float partial,
                       float age, float headYaw, float headPitch) {
        String texture = player.isInvisible() ? null : JackView.hat(player);
        if (texture == null) return;
        BoneModel bones = Models.get("jack_hat");
        bones.reset();
        bones.play("idle", age / 20, true, 1);
        pose.pushPose();
        ((HeadedModel) getParentModel()).getHead().translateAndRotate(pose);
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(0, NECK - 1.5, 0);
        bones.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(texture))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        bones.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(texture + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
}
