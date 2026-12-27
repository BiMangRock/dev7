package levelzombies.client.relic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.scroll.Ghost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;

/** 망령이 부른 유령. 살아 있을 때의 몹을 그대로 빌려 푸르고 비치게 그린다. */
public final class GhostView extends EntityRenderer<Ghost> {
    /** 부하의 번호와 겹치지 않는다. */
    private static final int FIRST_ID = -500_000_000;
    private static final double BOB = 0.08;

    private static boolean drawing;

    GhostView(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Ghost ghost) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Ghost ghost, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        LivingEntity puppet = puppet(ghost);
        if (puppet == null) return;
        Puppets.copy(ghost, puppet);
        pose.pushPose();
        pose.translate(0, BOB * (1 + Math.sin((ghost.tickCount + partial) * 0.15)), 0);
        drawing = true;
        try {
            Puppets.render(puppet, yaw, partial, pose, type -> new Mist(buffers.getBuffer(type)), LightTexture.FULL_BRIGHT);
        } finally {
            drawing = false;
        }
        pose.popPose();
    }

    @Nullable
    private static LivingEntity puppet(Ghost ghost) {
        if (ghost.puppet == null && ghost.body().create(Minecraft.getInstance().level) instanceof LivingEntity made) {
            made.setId(FIRST_ID - ghost.getId());
            if (made instanceof Mob mob) mob.setAggressive(true);
            ghost.puppet = made;
        }
        return ghost.puppet;
    }

    /** 유령을 그리는 동안에는 몸을 비치는 것으로 바꾼다. */
    public static RenderType body(RenderType type, ResourceLocation texture) {
        return drawing && type != null ? RenderType.entityTranslucent(texture) : type;
    }

    /** 색을 푸르게, 몸을 비치게 바꾼다. */
    private record Mist(VertexConsumer inner) implements VertexConsumer {
        private static final float RED = 0.38F, GREEN = 0.85F, ALPHA = 0.55F;

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            inner.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            inner.color((int) (red * RED), (int) (green * GREEN), blue, (int) (alpha * ALPHA));
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            inner.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            inner.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            inner.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            inner.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            inner.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            inner.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            inner.unsetDefaultColor();
        }
    }
}
