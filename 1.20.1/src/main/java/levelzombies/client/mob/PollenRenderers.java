package levelzombies.client.mob;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.mob.PollenCloud;
import levelzombies.mob.PollenPouch;
import levelzombies.mob.Powder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.RandomSource;

/** 날아가는 꽃가루 주머니와 터진 구름 */
final class PollenRenderers {
    private PollenRenderers() {
    }

    static final class Pouch extends EntityRenderer<PollenPouch> {
        private final Map<Powder, BoneModel> models = new EnumMap<>(Powder.class);

        Pouch(EntityRendererProvider.Context context) {
            super(context);
            for (Powder powder : Powder.values()) models.put(powder, new BoneModel(context.getResourceManager(), "pouch_" + powder.id()));
            shadowRadius = 0.25F;
        }

        @Override
        public ResourceLocation getTextureLocation(PollenPouch pouch) {
            return MobModels.texture("pouch_" + pouch.powder().id());
        }

        @Override
        public void render(PollenPouch pouch, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            BoneModel model = models.get(pouch.powder());
            model.reset();
            model.play("fly", (pouch.tickCount + partial) / 20, true, 1);
            pose.pushPose();
            pose.scale(-0.5F, -0.5F, 0.5F);
            pose.translate(0, -1.5, 0);
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(pouch))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            model.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture("pouch_" + pouch.powder().id() + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            pose.popPose();
            super.render(pouch, yaw, partial, pose, buffers, light);
        }
    }

    /** 그림 네 칸: 큰 뭉치, 작은 뭉치, 무늬, 티끌 */
    static final class Cloud extends EntityRenderer<PollenCloud> {
        private static final int GRAINS = 84;
        /** 넓은 구름이 오르내리는 땅의 높이 차이 */
        private static final int SLOPE = 2;

        Cloud(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(PollenCloud cloud) {
            return MobModels.texture("powder_" + cloud.powder().id());
        }

        @Override
        public void render(PollenCloud cloud, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = cloud.tickCount + partial;
            float open = Mth.clamp(0.15F + age / 14, 0, 1);
            float fade = Mth.clamp((cloud.life() - age) / 20, 0, 1);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(cloud)));
            // 같은 구름은 늘 같은 자리에 알갱이가 있어야 한다.
            RandomSource random = RandomSource.create(cloud.getId());
            // 넓은 구름은 알갱이가 더 많고 조금 더 크다.
            float wide = cloud.radius() / PollenCloud.SMALL, scale = (float) Math.pow(wide, 0.35);
            int grains = Math.round(GRAINS * (float) Math.pow(wide, 1.5));
            float[][] ground = wide > 1 ? ground(cloud) : null;
            for (int i = 0; i < grains; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI + age * 0.006;
                double distance = Math.sqrt(random.nextDouble()) * cloud.radius() * 0.9 * open;
                float height = random.nextFloat() * 1.1F * (0.3F + 0.7F * open);
                float phase = random.nextFloat() * Mth.TWO_PI;
                int frame = i % 7 == 0 ? 2 : i % 5 == 0 ? 3 : i % 2;
                float size = frame == 0 ? 0.75F : frame == 1 ? 0.5F : 0.32F;
                if (frame < 2) size *= scale;
                if (frame < 2) size *= 0.5F + 0.5F * open;
                pose.pushPose();
                double x = Math.sin(angle) * distance, z = Math.cos(angle) * distance;
                pose.translate(x, 0.2 + rise(ground, cloud.getX(partial), cloud.getZ(partial), x, z) + height + Mth.sin(age * 0.07F + phase) * 0.08, z);
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                pose.mulPose(Axis.YP.rotationDegrees(180));
                quad(pose, buffer, size / 2, frame, frame < 2 ? fade * 0.62F : fade, light);
                pose.popPose();
            }
        }

        /** 구름 둘레 칸마다의 땅 높이를 구름에서 잰 것. 턱과 비탈을 따라 가루가 깔리게 한다. */
        private static float[][] ground(PollenCloud cloud) {
            int reach = Mth.ceil(cloud.radius()) + 1, x = Mth.floor(cloud.getX()), y = Mth.floor(cloud.getY() + 0.1), z = Mth.floor(cloud.getZ());
            float[][] ground = new float[2 * reach + 1][2 * reach + 1];
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = -reach; i <= reach; i++) {
                for (int j = -reach; j <= reach; j++) {
                    int rise = 0;
                    if (isOpen(cloud.level(), pos.set(x + i, y, z + j))) {
                        while (rise > -SLOPE && isOpen(cloud.level(), pos.set(x + i, y + rise - 1, z + j))) rise--;
                        // 낭떠러지 너머의 가루는 그대로 떠 있다.
                        if (rise == -SLOPE && isOpen(cloud.level(), pos.set(x + i, y + rise - 1, z + j))) rise = 0;
                    } else {
                        while (rise < SLOPE && !isOpen(cloud.level(), pos.set(x + i, y + rise, z + j))) rise++;
                        if (rise == SLOPE && !isOpen(cloud.level(), pos.set(x + i, y + rise, z + j))) rise = 0;
                    }
                    ground[i + reach][j + reach] = rise;
                }
            }
            return ground;
        }

        private static boolean isOpen(Level level, BlockPos pos) {
            return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
        }

        /** 이웃한 네 칸의 높이를 이어서, 알갱이가 흘러가며 툭툭 튀지 않게 한다. */
        private static double rise(@Nullable float[][] ground, double cloudX, double cloudZ, double x, double z) {
            if (ground == null) return 0;
            int reach = ground.length / 2;
            double gridX = cloudX + x - Mth.floor(cloudX) - 0.5 + reach, gridZ = cloudZ + z - Mth.floor(cloudZ) - 0.5 + reach;
            int i = Mth.clamp(Mth.floor(gridX), 0, 2 * reach - 1), j = Mth.clamp(Mth.floor(gridZ), 0, 2 * reach - 1);
            return Mth.lerp2(Mth.clamp(gridX - i, 0, 1), Mth.clamp(gridZ - j, 0, 1), ground[i][j], ground[i + 1][j], ground[i][j + 1], ground[i + 1][j + 1]);
        }

        private static void quad(PoseStack pose, VertexConsumer buffer, float half, int frame, float alpha, int light) {
            float left = frame / 4F;
            float right = left + 0.25F;
            vertex(pose, buffer, -half, -half, left, 1, alpha, light);
            vertex(pose, buffer, half, -half, right, 1, alpha, light);
            vertex(pose, buffer, half, half, right, 0, alpha, light);
            vertex(pose, buffer, -half, half, left, 0, alpha, light);
        }

        private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float u, float v, float alpha, int light) {
            PoseStack.Pose last = pose.last();
            buffer.vertex(last.pose(), x, y, 0).color(1, 1, 1, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(last.normal(), 0, 1, 0).endVertex();
        }
    }
}
