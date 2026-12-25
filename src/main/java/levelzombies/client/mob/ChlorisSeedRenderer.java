package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.mob.ChlorisSeed;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.EnumMap;
import java.util.Map;

/** 씨앗과 다 자란 식물 일곱 가지. 종류마다 모델과 그림이 다르다. */
class ChlorisSeedRenderer extends MobRenderer<ChlorisSeed, ChlorisSeedRenderer.Model> {
    ChlorisSeedRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.3F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisSeed seed) {
        return MobModels.texture("plant_" + seed.plant().id());
    }

    @Override
    protected void scale(ChlorisSeed seed, PoseStack pose, float partial) {
        pose.scale(0.5F, 0.5F, 0.5F);
    }

    /** 부서진 식물은 옆으로 넘어지지 않고 그 자리에서 사라진다. */
    @Override
    protected float getFlipDegrees(ChlorisSeed seed) {
        return 0;
    }

    static final class Model extends MobModels.Animated<ChlorisSeed> {
        private static final float GROWN = ChlorisSeed.GROW_TICKS / 20F;
        /** 파리지옥이 다무는 때, 물고 있는 때, 다시 벌리는 때 (초) */
        private static final float SNAP = 0.5F;
        private static final float BITTEN = 2.6F;
        private static final float OPEN = 3.6F;

        private final Map<ChlorisSeed.Plant, BoneModel> models = new EnumMap<>(ChlorisSeed.Plant.class);
        private BoneModel now;

        Model(ResourceManager resources) {
            super(resources, "plant_vine");
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) {
                models.put(plant, plant == ChlorisSeed.Plant.VINE ? bones : new BoneModel(resources, "plant_" + plant.id()));
            }
            now = bones;
        }

        @Override
        public void animate(ChlorisSeed seed, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            now = models.get(seed.plant());
            now.reset();
            float time = (seed.tickCount - seed.stageStart() + partial) / 20;
            switch (seed.stage()) {
                case SLEEP -> now.play("sleep", age / 20, true, 1);
                case GROWING -> now.play("grow", Math.min(time, GROWN), false, 1);
                case GROWN -> {
                    float grow = time + GROWN;
                    if (grow < now.length("grow")) now.play("grow", grow, false, 1);
                    else if (seed.plant() == ChlorisSeed.Plant.TRAP) now.play("idle", biteTime(seed, partial), false, 1);
                    else now.play("idle", grow, true, 1);
                }
            }
        }

        private static float biteTime(ChlorisSeed seed, float partial) {
            if (seed.isHolding()) return Math.min(BITTEN, SNAP + (seed.tickCount - seed.heldAt + partial) / 20);
            return Math.min(OPEN, BITTEN + (seed.tickCount - seed.freedAt + partial) / 20);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            now.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    private static final class Glow extends RenderLayer<ChlorisSeed, Model> {
        private static final Map<ChlorisSeed.Plant, RenderType> TYPES = new EnumMap<>(ChlorisSeed.Plant.class);

        static {
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put(plant, RenderType.eyes(MobModels.texture("plant_" + plant.id() + "_glow")));
        }

        private Glow(ChlorisSeedRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChlorisSeed seed, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(TYPES.get(seed.plant())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
