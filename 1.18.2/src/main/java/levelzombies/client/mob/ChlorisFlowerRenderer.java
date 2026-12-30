package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisFlower;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** 날아가는 꽃과 꽃잎, 꽃길의 꽃, 하늘 꽃과 거기서 쏟아지는 빛, 독 방울 */
class ChlorisFlowerRenderer extends EntityRenderer<ChlorisFlower> {
    private static final ResourceLocation BLOOM = MobModels.texture("chloris_bloom");
    private static final RenderType BLOOM_GLOW = RenderType.eyes(MobModels.texture("chloris_bloom_glow"));
    private static final ResourceLocation SKY = MobModels.texture("chloris_sky_flower");
    private static final RenderType SKY_GLOW = RenderType.eyes(MobModels.texture("chloris_sky_flower_glow"));
    private static final float PETAL_SIZE = 0.36F;
    private static final float SKY_SIZE = 2.2F;
    private static final int BEAMS = 130;
    /** 빛줄기 하나가 위에서 아래까지 떨어지는 틱 */
    private static final float FALL = 9;
    private static final float[][] COLORS = {{1, 0.96F, 0.75F}, {1, 1, 1}, {1, 0.75F, 0.86F}};

    private final BoneModel bloom;
    private final BoneModel sky;

    ChlorisFlowerRenderer(EntityRendererProvider.Context context) {
        super(context);
        bloom = new BoneModel(context.getResourceManager(), "chloris_bloom");
        sky = new BoneModel(context.getResourceManager(), "chloris_sky_flower");
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisFlower flower) {
        return flower.form() == ChlorisFlower.Form.SKY ? SKY : BLOOM;
    }

    @Override
    public void render(ChlorisFlower flower, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = flower.tickCount + partial;
        switch (flower.form()) {
            case SHOT -> bloom(bloom, age * 0.4F, 1.2F, pose, buffers, light);
            case PATH -> bloom(bloom, age * 0.05F, Math.min(1, age / 5) * (1.1F + 0.3F * Mth.clamp((age - ChlorisFlower.PATH_FUSE + 7) / 7, 0, 1)), pose, buffers, light);
            case PETAL -> petal(flower, partial, pose, buffers);
            case VENOM -> {
                Models.get("chloris_venom").reset();
                Models.get("chloris_venom").play("idle", age / 20, true, 1);
                pose.pushPose();
                pose.scale(0.7F, 0.7F, 0.7F);
                Models.render("chloris_venom", pose, buffers, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            case SKY -> {
                float open = Mth.clamp(age / 10, 0, 1) * Mth.clamp((ChlorisFlower.SKY_LIFE - age) / 14, 0, 1);
                pose.pushPose();
                pose.mulPose(Vector3f.YP.rotation(age * 0.0125F));
                sky.reset();
                sky.play("open", Math.min(2.99F, age / 20 * 0.7F), false, 1);
                draw(sky, SKY, SKY_GLOW, SKY_SIZE * Math.max(0.01F, open), pose, buffers, LightTexture.FULL_BRIGHT);
                pose.popPose();
                if (age > ChlorisFlower.RAIN_FROM - FALL && age < ChlorisFlower.RAIN_TO + FALL) rain(flower, age, pose, buffers);
            }
        }
        super.render(flower, yaw, partial, pose, buffers, light);
    }

    /** 겨누는 동안은 부채로 서 있고, 날아갈 때는 끝을 앞으로 두고 돈다. */
    private static void petal(ChlorisFlower flower, float partial, PoseStack pose, MultiBufferSource buffers) {
        float age = flower.tickCount + partial, size = PETAL_SIZE * Mth.clamp(age / 7, 0.02F, 1);
        Vec3 way = new Vec3(flower.getX() - flower.xOld, flower.getY() - flower.yOld, flower.getZ() - flower.zOld);
        // 광폭화하면 붉은 꽃잎 칼날을 던진다.
        boolean blade = flower.blade() > 0;
        String name = blade ? "bloom/blade" : "chloris_petal", skin = !blade ? flower.isDry() ? "chloris_petal_ash" : name : flower.blade() == 1 ? "bloom/blade_pink" : "bloom/blade_dark";
        Models.get(name).reset();
        Models.get(name).play("idle", age / 20, true, 1);
        pose.pushPose();
        if (age > flower.launchAt() + 1 && way.lengthSqr() > 0.05) {
            pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(-way.x, -way.z)));
            pose.mulPose(Vector3f.XP.rotation((float) Math.asin(way.normalize().y) - Mth.HALF_PI));
            pose.mulPose(Vector3f.YP.rotation(age * 0.25F));
        } else {
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - flower.getYRot()));
            pose.mulPose(Vector3f.ZP.rotation(-flower.fanAngle()));
        }
        pose.scale(size, size, size);
        Models.render(name, skin, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    static void bloom(BoneModel model, float turn, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        model.reset();
        model.play("idle", turn, true, 1);
        draw(model, BLOOM, BLOOM_GLOW, 0.5F * size, pose, buffers, light);
    }

    private static void draw(BoneModel model, ResourceLocation texture, RenderType glow, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.scale(-size, -size, size);
        pose.translate(0, -1.5, 0);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        model.render(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 빛줄기는 지붕이나 나뭇잎에 닿으면 거기서 멈춘다. */
    private static void rain(ChlorisFlower flower, float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        Random random = new Random(flower.getId());
        float bottom = (float) -ChlorisFlower.SKY_ABOVE;
        for (int i = 0; i < BEAMS; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float away = Mth.sqrt(random.nextFloat()) * ChlorisFlower.SKY_RANGE;
            float x = Mth.cos(angle) * away;
            float z = Mth.sin(angle) * away;
            float down = (age / FALL + random.nextFloat()) % 1;
            // 이번에 떨어지기 시작한 때가 비가 오는 동안인 것만
            float began = age - down * FALL;
            if (began < ChlorisFlower.RAIN_FROM - FALL || began > ChlorisFlower.RAIN_TO) continue;
            float floor = Math.max(bottom, (float) (flower.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(flower.getX() + x), Mth.floor(flower.getZ() + z)) - flower.getY()));
            float low = bottom * down;
            float high = Math.min(0, low + 1.6F);
            low = Math.max(low, floor);
            if (high > low) beam(buffer, matrix, x, z, low, high, COLORS[i % COLORS.length]);
        }
    }

    private static void beam(VertexConsumer buffer, Matrix4f matrix, float x, float z, float low, float high, float[] color) {
        float half = 0.08F;
        for (int side = 0; side < 2; side++) {
            float dx = side == 0 ? half : 0;
            float dz = side == 0 ? 0 : half;
            // 양쪽에서 다 보이도록 앞뒤로 그린다.
            for (int face = -1; face <= 1; face += 2) {
                buffer.vertex(matrix, x - dx * face, low, z - dz * face).color(color[0], color[1], color[2], 0.75F).endVertex();
                buffer.vertex(matrix, x + dx * face, low, z + dz * face).color(color[0], color[1], color[2], 0.75F).endVertex();
                buffer.vertex(matrix, x + dx * face, high, z + dz * face).color(color[0], color[1], color[2], 0.1F).endVertex();
                buffer.vertex(matrix, x - dx * face, high, z - dz * face).color(color[0], color[1], color[2], 0.1F).endVertex();
            }
        }
    }
}
