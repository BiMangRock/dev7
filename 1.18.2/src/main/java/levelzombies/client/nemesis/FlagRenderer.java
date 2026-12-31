package levelzombies.client.nemesis;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.Quality;
import levelzombies.client.fx.EffectScreen;
import levelzombies.nemesis.NemesisFlag;
import levelzombies.nemesis.NemesisItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 집에 꽂아 둔 깃발 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FlagRenderer implements BlockEntityRenderer<NemesisFlag.Entity> {
    /** 도안의 깃대는 세 칸 반이라 두 칸 반으로 줄인다. */
    private static final float SIZE = 0.72F;

    private FlagRenderer() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(NemesisItems.FLAG_ENTITY.get(), context -> new FlagRenderer());
    }

    @Override
    public void render(NemesisFlag.Entity flag, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        double away = Math.sqrt(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(flag.getBlockPos()))) / Quality.get().reach;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Vector3f.YP.rotationDegrees(-flag.getBlockState().getValue(NemesisFlag.ROTATION) * 22.5F));
        pose.scale(SIZE, SIZE, SIZE);
        // 바람은 깃발마다 조금씩 다르게 분다.
        double t = EffectScreen.now() % 3600 + (flag.getBlockPos().asLong() & 63) * 0.31;
        Flags.draw(Cubes.at(pose, buffers, light, away < 28 ? 0 : 1.3, false), flag.style(), t, Faces.of(flag.owner()));
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(NemesisFlag.Entity flag) {
        return false;
    }
}
