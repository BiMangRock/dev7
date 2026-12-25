package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IItemRenderProperties;

/** 손에 들거나 땅에 떨어진 메두사의 눈물. 가방 안에서는 평범한 그림이다. */
public final class TearRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IItemRenderProperties PROPERTIES = new IItemRenderProperties() {
        private TearRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getItemStackRenderer() {
            if (renderer == null) renderer = new TearRenderer();
            return renderer;
        }
    };
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(MobModels.texture("medusa_tear"));
    private static final RenderType GLOW = RenderType.eyes(MobModels.texture("medusa_tear_glow"));

    private BoneModel bones;

    private TearRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        bones = new BoneModel(Minecraft.getInstance().getResourceManager(), "medusa_tear");
    }

    @Override
    public void onResourceManagerReload(ResourceManager resources) {
        bones = new BoneModel(resources, "medusa_tear");
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        bones.reset();
        bones.play("idle", (System.currentTimeMillis() % 40000) / 1000F, true, 1);
        pose.pushPose();
        // 아이템 좌표는 0~1이고, 모델은 Y와 X가 뒤집힌 몹 좌표로 그린다.
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Vector3f.ZP.rotationDegrees(180));
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.translate(0, -1.5, 0);
        bones.render(pose, buffers.getBuffer(TYPE), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        bones.render(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }
}
