package levelzombies.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.fx.Sprite;
import levelzombies.myth.Revenant;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** 저승문에서 나온 좀비. 푸르게 비친다. */
final class RevenantRenderer extends HumanoidMobRenderer<Revenant, ZombieModel<Revenant>> {
    private static final ResourceLocation TEXTURE = LevelZombies.id("textures/entity/revenant.png");

    RevenantRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.4F);
        addLayer(new HumanoidArmorLayer<>(this, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Revenant revenant) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(Revenant revenant, boolean visible, boolean ghost, boolean outline) {
        return visible ? RenderType.entityTranslucent(TEXTURE) : super.getRenderType(revenant, false, ghost, outline);
    }

    /** 몸을 타고 오르는 영혼의 빛 */
    private static final class Glow extends RenderLayer<Revenant, ZombieModel<Revenant>> {
        private Glow(RenderLayerParent<Revenant, ZombieModel<Revenant>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Revenant revenant, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            double now = EffectScreen.now();
            var buffer = buffers.getBuffer(RenderType.energySwirl(Sprite.of("aura_soul").texture(), (float) (now * 0.2 % 1), (float) (now * 0.6 % 1)));
            getParentModel().renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.5F, 0.5F, 0.5F, 1);
        }
    }
}
