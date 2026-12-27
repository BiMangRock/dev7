package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;

/** 픽셀이 두 배 촘촘해서 반으로 줄여 그리는 몹. 상태에 따라 모델과 텍스처를 통째로 바꿀 수 있다. */
abstract class FineRenderer<T extends Mob> extends MobRenderer<T, FineRenderer.Shown<T>> {
    private static final float SCALE = 0.5F;

    /** 지금 그릴 뼈대. 고르고 움직이는 일은 그리는 쪽이 한다. */
    static final class Shown<T extends Mob> extends EntityModel<T> {
        private FineRenderer<T> renderer;
        private BoneModel bones;
        private float shade = 1;
        private float warmth;
        private float partial;
        private T shown;

        private Shown() {
            super(RenderType::entityCutoutNoCull);
        }

        @Override
        public void prepareMobModel(T entity, float walk, float walkAmount, float partial) {
            this.partial = partial;
        }

        @Override
        public void setupAnim(T entity, float walk, float walkAmount, float age, float headYaw, float headPitch) {
            shown = entity;
            bones = renderer.model(entity);
            shade = renderer.shade(entity);
            warmth = renderer.warmth(entity);
            bones.reset();
            renderer.animate(entity, bones, walk, Math.min(1, walkAmount * 2.5F), age, partial, headYaw, headPitch);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            draw(pose, buffer, light, renderer.overlay(shown, overlay), red * shade, green * shade * (1 - warmth), blue * shade * (1 - warmth), alpha);
        }

        private void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            float gone = renderer.gone(shown, partial);
            if (gone > 0) bones.renderFading(gone, true, pose, buffer, light, overlay, red, green, blue, alpha);
            else bones.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    FineRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, new Shown<>(), shadow);
        model.renderer = this;
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float walk, float walkAmount, float partial,
                               float age, float headYaw, float headPitch) {
                String glow = entity.isInvisible() ? null : glow(entity);
                if (glow != null) {
                    model.draw(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(glow))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                }
            }
        });
    }

    abstract BoneModel model(T entity);

    abstract String texture(T entity);

    /** 어두운 곳에서도 빛나는 그림. 없으면 null */
    @Nullable
    abstract String glow(T entity);

    abstract void animate(T entity, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch);

    float shade(T entity) {
        return 1;
    }

    /** 몸이 붉게 달아오른 정도, 0에서 1 */
    float warmth(T entity) {
        return 0;
    }

    /** 위에서부터 흩어져 사라진 정도, 0에서 1 */
    float gone(T entity, float partial) {
        return 0;
    }

    /** 다쳤을 때 몸에 덮이는 색. normal은 붉은색이다. */
    int overlay(T entity, int normal) {
        return normal;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return MobModels.texture(texture(entity));
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** 쓰러지는 동작이 따로 있어서 옆으로 눕히지 않는다. */
    @Override
    protected float getFlipDegrees(T entity) {
        return 0;
    }
}
