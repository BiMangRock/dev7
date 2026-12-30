package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.JackRenderer.PropModels;
import levelzombies.jack.JackProp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 잭이 던지거나 세운 소품 */
final class JackPropRenderer extends EntityRenderer<JackProp> {
    private static final ResourceLocation PUDDLE = MobModels.texture("jack_puddle");
    private static final String[] CARDS = {"jack_card_heart", "jack_card_spade", "jack_card_joker"};
    private static final int RISE = 12;
    /** 판이 멈출 때까지 도는 시간(틱)과 바퀴 수 */
    private static final float WHEEL_TICKS = 57;
    private static final int WHEEL_TURNS = 6;

    private final BoneModel mirrored;

    JackPropRenderer(EntityRendererProvider.Context context) {
        super(context);
        mirrored = new BoneModel(context.getResourceManager(), "jack_hard");
    }

    @Override
    public ResourceLocation getTextureLocation(JackProp prop) {
        return PUDDLE;
    }

    private static BoneModel ready(String model) {
        BoneModel bones = Models.get(model);
        bones.reset();
        return bones;
    }

    @Override
    public void render(JackProp prop, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = prop.tickCount + partial;
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, prop.yRotO, prop.getYRot())));
        switch (prop.type()) {
            case POTION -> {
                ready("jack_potion");
                pose.translate(0, 0.2, 0);
                pose.mulPose(Vector3f.XP.rotationDegrees(-age * 27));
                pose.scale(0.7F, 0.7F, 0.7F);
                pose.translate(0, -0.55, 0);
                PropModels.draw("jack_potion", JackProp.Potion.values()[prop.variant()].texture(), pose, buffers, light);
            }
            case CARD -> {
                ready("jack_card");
                pose.translate(0, 0.25, 0);
                // 눕혀서 팽이처럼 돌며 난다.
                pose.mulPose(Vector3f.YP.rotationDegrees(age * 40));
                pose.mulPose(Vector3f.XP.rotationDegrees(80));
                pose.scale(0.75F, 0.75F, 0.75F);
                pose.translate(0, -0.53, 0);
                PropModels.draw("jack_card", CARDS[prop.variant()], pose, buffers, light);
            }
            case HAT -> {
                ready("jack_hat");
                pose.mulPose(Vector3f.YP.rotationDegrees(age * 34));
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(0, -73 / 16F, 0);
                PropModels.draw("jack_hat", prop.variant() == 0 ? "jack_red" : "jack_blue", pose, buffers, light);
            }
            case BOMB -> {
                ready("jack_bomb").play("idle", age / 20, true, 1);
                pose.mulPose(Vector3f.ZP.rotationDegrees(12 * Mth.sin(age * 0.5F)));
                PropModels.draw("jack_bomb", "jack_bomb", pose, buffers, light);
            }
            case GIFT -> {
                ready("jack_gift").play("idle", age / 20, true, 1);
                pose.scale(0.8F, 0.8F, 0.8F);
                PropModels.draw("jack_gift", "jack_gift", pose, buffers, light);
            }
            case ROULETTE -> roulette(prop, age, pose, buffers, light);
            case PUDDLE -> puddle(prop, age, pose, buffers, light);
            case HOOP -> hoop(prop, age, pose, buffers);
            case MIRROR -> {
                float up = Math.min(1, age / RISE);
                ready("jack_mirror");
                pose.translate(0, -4.4 * (1 - up) * (1 - up), 0);
                pose.pushPose();
                pose.scale(0.5F, 0.5F, 0.5F);
                PropModels.draw("jack_mirror", "jack_mirror", pose, buffers, light);
                pose.popPose();
                pose.translate(0, 0.35, -0.1);
                pose.scale(0.95F, 0.95F, 0.02F);
                JackRenderer.reflection(mirrored, age / 20, pose, buffers);
            }
            case PUPPET -> puppet(prop, age, partial, pose, buffers, light);
            case NECK -> {
            }
        }
        pose.popPose();
        super.render(prop, yaw, partial, pose, buffers, light);
    }

    /** 점점 느려지다가 나온 그림이 바늘 앞에 멈춘다. */
    private static void roulette(JackProp prop, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel bones = ready("jack_roulette");
        float part = Mth.clamp(age / WHEEL_TICKS, 0, 1), slow = 1 - (1 - part) * (1 - part) * (1 - part);
        bones.bone("disk").rotation[2] = slow * (WHEEL_TURNS * 360 + WHEEL_STOP[prop.variant()]);
        pose.scale(0.75F * Math.min(1, age / 6), 0.75F * Math.min(1, age / 6), 0.75F);
        PropModels.draw("jack_roulette", "jack_roulette", pose, buffers, light);
    }

    /** 나온 것(폭탄, 회복, 닭, 선물)이 바늘 밑에 오는 각도 */
    private static final float[] WHEEL_STOP = {0, -45, -90, -135};

    private static void puddle(JackProp prop, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        int color = JackProp.Potion.values()[prop.variant()].color;
        float left = prop.type().life - age, size = 1.3F * Math.min(1, age / 6) * Mth.clamp(left / 15, 0, 1);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(PUDDLE));
        Matrix4f at = pose.last().pose();
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1 : 1, z = i < 2 ? -1 : 1;
            buffer.vertex(at, x * size, 0.02F, z * size).color(color >> 16 & 255, color >> 8 & 255, color & 255, 215).uv((x + 1) / 2, (z + 1) / 2)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), 0, 1, 0).endVertex();
        }
    }

    /** 무대를 가로지르는 불의 벽. 고리 안만 비어 있다. */
    private static void hoop(JackProp prop, float age, PoseStack pose, MultiBufferSource buffers) {
        BoneModel bones = ready("jack_hoop");
        bones.bone("ring").rotation[2] = -prop.side() * 38;
        pose.pushPose();
        pose.translate(0, JackProp.HOOP_LIFT, 0);
        pose.scale(0.5F, 0.5F, 0.5F);
        PropModels.draw("jack_hoop", "jack_hoop", pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
        double half = JackProp.halfWidth(prop.depth());
        // 앞이 -Z로 돌아가 있어서 오른쪽이 +X다.
        for (double at = -half; at < half; at += 0.8) {
            double x = at - prop.side();
            if (Math.abs(x + 0.4) < 1.95) continue;
            pose.pushPose();
            pose.translate(x, 0, -0.5);
            float high = 2.5F + 0.4F * Mth.sin(age * 0.5F + (float) at * 2);
            pose.scale(1, high * Math.min(1, age / 8), 1);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.FIRE.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    net.minecraftforge.client.model.data.EmptyModelData.INSTANCE);
            pose.popPose();
        }
    }

    /** 천장에서 줄을 쥔 장갑. 줄을 하나 끊을 때마다 한 가닥이 사라진다. */
    private static void puppet(JackProp prop, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        ready("jack_puppet").play("idle", age / 20, true, 1);
        float down = 1 - Math.min(1, age / 8);
        pose.translate(0, 1.4 + 6 * down * down, 0);
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 0.5F);
        PropModels.draw("jack_puppet", "jack_puppet", pose, buffers, light);
        pose.popPose();
        Entity held = prop.held();
        float low = held == null ? -2 : (float) (-1.4 - 0.3 - held.getBbHeight() * 0.45);
        VertexConsumer buffer = buffers.getBuffer(RenderType.leash());
        for (int i = prop.variant(); i < 3; i++) {
            float x = (i - 1) * 0.55F;
            string(buffer, pose, x, 0.1F, 0, (i - 1) * 0.35F, low + (i == 1 ? 0.8F : 0), 0);
        }
    }

    private static void string(VertexConsumer buffer, PoseStack pose, float x, float y, float z, float toX, float toY, float toZ) {
        Matrix4f at = pose.last().pose();
        float width = 0.03F;
        // 끈은 삼각형 띠라서 앞뒤로 보이지 않는 이음을 넣어 가닥을 끊는다.
        for (int step = 0; step <= 8; step++) {
            float part = step / 8F, px = Mth.lerp(part, x, toX), py = Mth.lerp(part, y, toY), pz = Mth.lerp(part, z, toZ);
            if (step == 0) buffer.vertex(at, px - width, py, pz).color(1F, 1F, 1F, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffer.vertex(at, px - width, py, pz).color(1F, 1F, 1F, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffer.vertex(at, px + width, py, pz).color(0.85F, 0.85F, 0.9F, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
            if (step == 8) buffer.vertex(at, px + width, py, pz).color(1F, 1F, 1F, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }
    }

    @Override
    public Vec3 getRenderOffset(JackProp prop, float partial) {
        return Vec3.ZERO;
    }
}
