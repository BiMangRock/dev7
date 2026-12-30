package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** 손에 들거나 땅에 떨어진 메두사의 눈물과 검은 꽃씨. 가방 안에서는 평범한 그림이다. */
public final class TearRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions PROPERTIES = properties("medusa_tear");
    public static final IClientItemExtensions BLACK_SEED = properties("black_flower_seed");

    private final String name;

    private TearRenderer(String name) {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.name = name;
    }

    private static IClientItemExtensions properties(String name) {
        return new IClientItemExtensions() {
            private TearRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new TearRenderer(name);
                return renderer;
            }
        };
    }

    @Override
    public void onResourceManagerReload(ResourceManager resources) {
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BoneModel bones = Models.get(name);
        bones.reset();
        bones.play("idle", System.currentTimeMillis() % 40000 / 1000F, true, 1);
        pose.pushPose();
        // 아이템 좌표는 한 칸이 0~1이고, 이 모델은 픽셀이 두 배 촘촘하다.
        pose.translate(0.5, 0, 0.5);
        pose.scale(0.5F, 0.5F, 0.5F);
        Models.render(name, pose, buffers, light);
        pose.popPose();
    }
}
