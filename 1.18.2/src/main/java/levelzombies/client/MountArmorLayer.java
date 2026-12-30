package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.LevelZombies;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.item.HorseArmorItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 게임은 일반 말의 갑옷만 그리므로 스켈레톤 말 위에도 같은 그림을 입힌다. */
public class MountArmorLayer extends RenderLayer<SkeletonHorse, HorseModel<SkeletonHorse>> {
    private final HorseModel<SkeletonHorse> model;

    private MountArmorLayer(RenderLayerParent<SkeletonHorse, HorseModel<SkeletonHorse>> parent, EntityModelSet models) {
        super(parent);
        model = new HorseModel<>(models.bakeLayer(ModelLayers.HORSE_ARMOR));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, SkeletonHorse horse, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        if (!(horse.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HorseArmorItem armor)) return;
        getParentModel().copyPropertiesTo(model);
        model.prepareMobModel(horse, limbSwing, limbSwingAmount, partialTick);
        model.setupAnim(horse, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(armor.getTexture()));
        model.renderToBuffer(pose, buffer, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            LivingEntityRenderer<SkeletonHorse, HorseModel<SkeletonHorse>> renderer = event.getRenderer(EntityType.SKELETON_HORSE);
            if (renderer != null) renderer.addLayer(new MountArmorLayer(renderer, event.getEntityModels()));
        }
    }
}
