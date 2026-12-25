package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.mob.PollenCloud;
import levelzombies.mob.PollenPouch;
import levelzombies.mob.Powder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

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
            float fade = Mth.clamp((PollenCloud.LIFE_TICKS - age) / 20, 0, 1);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(cloud)));
            // 같은 구름은 늘 같은 자리에 알갱이가 있어야 한다.
            Random random = new Random(cloud.getId());
            for (int i = 0; i < GRAINS; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI + age * 0.006;
                double distance = Math.sqrt(random.nextDouble()) * PollenCloud.RADIUS * 0.9 * open;
                float height = random.nextFloat() * 1.1F * (0.3F + 0.7F * open);
                float phase = random.nextFloat() * Mth.TWO_PI;
                int frame = i % 7 == 0 ? 2 : i % 5 == 0 ? 3 : i % 2;
                float size = frame == 0 ? 0.75F : frame == 1 ? 0.5F : 0.32F;
                if (frame < 2) size *= 0.5F + 0.5F * open;
                pose.pushPose();
                pose.translate(Math.sin(angle) * distance, 0.2 + height + Mth.sin(age * 0.07F + phase) * 0.08, Math.cos(angle) * distance);
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                pose.mulPose(Vector3f.YP.rotationDegrees(180));
                quad(pose, buffer, size / 2, frame, frame < 2 ? fade * 0.62F : fade, light);
                pose.popPose();
            }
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
