package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.JackRenderer.PropModels;
import levelzombies.jack.Invitation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IItemRenderProperties;

/** 손에 들거나 땅에 떨어진 찢어진 초대장과 깜짝 상자. 가방 안에서는 평범한 그림이다. */
public final class JackItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IItemRenderProperties PROPERTIES = new IItemRenderProperties() {
        private JackItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getItemStackRenderer() {
            if (renderer == null) renderer = new JackItemRenderer();
            return renderer;
        }
    };

    private JackItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resources) {
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean ticket = stack.getItem() instanceof Invitation;
        String model = ticket ? "jack_ticket" : "jack_trickbox";
        BoneModel bones = Models.get(model);
        bones.reset();
        bones.play(ticket ? "idle" : "still", 0, false, 1);
        pose.pushPose();
        // 아이템 좌표는 한 칸이 0~1이고, 이 모델은 픽셀이 두 배 촘촘하다.
        pose.translate(0.5, ticket ? 0.15 : 0, 0.5);
        pose.scale(0.5F, 0.5F, 0.5F);
        PropModels.draw(model, ticket ? model : "jack_trickbox_gift", pose, buffers, light);
        pose.popPose();
    }
}
