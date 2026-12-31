package levelzombies.client.nemesis;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import levelzombies.client.fx.EffectScreen;
import levelzombies.nemesis.NemesisFlag;
import levelzombies.nemesis.NemesisItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** 빼앗은 깃발과 뿔 왕관을 입체로 그린다. */
public final class NemesisGear extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions PROPERTIES = new IClientItemExtensions() {
        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (instance == null) instance = new NemesisGear();
            return instance;
        }
    };

    private static NemesisGear instance;

    private NemesisGear() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double t = EffectScreen.now() % 3600;
        pose.pushPose();
        if (stack.is(NemesisItems.CROWN.get())) {
            pose.translate(0.5, 0.5, 0.5);
            if (type == ItemDisplayContext.HEAD) {
                // 게임은 머리의 가운데에 0.625배로 놓아 준다. 얼굴은 -Z를 본다.
                pose.scale(1.6F, 1.6F, 1.6F);
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate(0, -28 / 16.0, 0);
            } else {
                pose.scale(0.6F, 0.6F, 0.6F);
                pose.translate(0, -36 / 16.0, 0);
            }
            NemesisLook.crown(Cubes.at(pose, buffers, light, 0, true), 4.6);
        } else {
            CompoundTag tag = stack.getTagElement("BlockEntityTag");
            pose.translate(0.5, 0, 0.5);
            if (type == ItemDisplayContext.GUI) {
                pose.translate(NemesisFlag.style(stack).isSideways() ? -0.42 : 0, -1.08, 0);
                pose.scale(0.58F, 0.58F, 0.58F);
            } else {
                pose.scale(0.42F, 0.42F, 0.42F);
                pose.translate(0, type == ItemDisplayContext.GROUND ? 0 : -0.4, 0);
            }
            Cubes cubes = Cubes.at(pose, buffers, light, 0, true);
            int[] face = Faces.of(tag != null && tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
            // 칸 안에서는 긴 깃대를 짧게 자른다.
            if (type == ItemDisplayContext.GUI) {
                cubes.box(0, 43, 0, 1.2, 24, 1.2, 0x4A3222);
                Flags.cloth(cubes, NemesisFlag.style(stack), t, face);
            } else Flags.draw(cubes, NemesisFlag.style(stack), t, face);
        }
        pose.popPose();
    }
}
