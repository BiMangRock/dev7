package levelzombies.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.fx.Sprite;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythItems;
import levelzombies.myth.MythWeapon;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** 25레벨 신화 무기를 들면 온몸에 흐르는 빛 */
final class PlayerAura extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    PlayerAura(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walk, float walkAmount, float partial,
                       float age, float headYaw, float headPitch) {
        String aura = auraOf(player.getMainHandItem());
        if (aura == null) aura = auraOf(player.getOffhandItem());
        if (aura == null || player.isInvisible()) return;
        double now = EffectScreen.now();
        boolean quick = aura.equals("aura_bolt");
        var buffer = buffers.getBuffer(RenderType.energySwirl(Sprite.of(aura).texture(), (float) (now * (quick ? 1.7 : 0.2) % 1), (float) (now * (quick ? 2.3 : 0.5) % 1)));
        float bright = quick ? 0.28F : 0.17F;
        PlayerModel<AbstractClientPlayer> body = getParentModel();
        boolean hat = body.hat.visible;
        // 비어 있는 모자까지 칠하면 머리에 상자를 쓴 것처럼 보인다.
        body.hat.visible = false;
        pose.pushPose();
        // 겉옷 위로 나오게 조금 크게 그린다.
        pose.scale(1.04F, 1.04F, 1.04F);
        body.renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, bright, bright, bright, 1);
        pose.popPose();
        body.hat.visible = hat;
    }

    @Nullable
    private static String auraOf(ItemStack stack) {
        if (!(stack.getItem() instanceof MythWeapon) || MythGear.level(stack) < MythGear.MAX_LEVEL) return null;
        return stack.is(MythItems.ZEUS_SWORD.get()) ? "aura_bolt" : stack.is(MythItems.HADES_SCYTHE.get()) ? "aura_soul" : "aura_snake";
    }
}
