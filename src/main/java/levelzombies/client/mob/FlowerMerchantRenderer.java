package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.child.FlowerMerchant;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 꽃수레를 끌고 온 떠돌이 상인 */
final class FlowerMerchantRenderer extends MobRenderer<FlowerMerchant, VillagerModel<FlowerMerchant>> {
    private static final ResourceLocation TRADER = new ResourceLocation("textures/entity/wandering_trader.png");
    private static final float SIZE = 0.9375F;
    private static final float CART = 0.42F;

    FlowerMerchantRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.WANDERING_TRADER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(FlowerMerchant merchant) {
        return TRADER;
    }

    @Override
    protected void scale(FlowerMerchant merchant, PoseStack pose, float partial) {
        pose.scale(SIZE, SIZE, SIZE);
    }

    /** 수레는 상인의 옆에 서서 손님 쪽을 본다. */
    @Override
    public void render(FlowerMerchant merchant, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(merchant, yaw, partial, pose, buffers, light);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - merchant.cartYaw()));
        pose.translate(1.75, 0, 0.2);
        pose.scale(CART, CART, CART);
        BoneModel cart = Models.get("child_flowercart");
        cart.reset();
        cart.play("idle", (merchant.tickCount + partial) / 20, true, 1);
        Models.render("child_flowercart", pose, buffers, light);
        pose.popPose();
    }
}
