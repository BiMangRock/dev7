package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.mob.Chloris;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

/** 체력이 줄면 봄, 여름, 가을 색으로 바뀐다. 다른 몹보다 픽셀이 두 배 촘촘해서 절반 크기로 그린다. */
class ChlorisRenderer extends MobRenderer<Chloris, ChlorisRenderer.Model> {
    private static final String[] SEASONS = {"spring", "summer", "autumn"};

    ChlorisRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.7F);
        addLayer(new Glow(this));
    }

    private static int season(Chloris chloris) {
        float left = chloris.getHealth() / chloris.getMaxHealth();
        return left > 0.6F ? 0 : left > 0.25F ? 1 : 2;
    }

    @Override
    public ResourceLocation getTextureLocation(Chloris chloris) {
        return MobModels.texture("chloris_" + SEASONS[season(chloris)]);
    }

    @Override
    protected void scale(Chloris chloris, PoseStack pose, float partial) {
        pose.scale(0.5F, 0.5F, 0.5F);
    }

    static final class Model extends MobModels.Animated<Chloris> {
        /** 꽃봉오리가 다 닫혀 있는 때와 확 피기 시작하는 때 (초) */
        private static final float CLOSED = 1.6F;
        private static final float OPENING = 2.9F;
        /** 꽃잎이 다 뜯겨 비틀거리기 시작하는 때 */
        private static final float STAGGER = 2.7F;
        private static final int TEAR_TICKS = 14;

        Model(ResourceManager resources) {
            super(resources, "chloris");
        }

        @Override
        public void animate(Chloris chloris, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            Chloris.Action action = chloris.action();
            float seconds = age / 20;
            bones.play("idle", seconds, true, 1);
            if (action == Chloris.Action.DISGUISE) {
                bones.play("disguise", seconds, true, 1);
                return;
            }
            bones.play("walk", walk * 0.11F, true, walkAmount);
            if (action == Chloris.Action.NONE) {
                BoneModel.Bone head = bones.bone("head");
                head.rotation[0] -= headPitch;
                head.rotation[1] -= headYaw;
                return;
            }
            float time = (chloris.tickCount - chloris.actionStart() + partial) / 20;
            switch (action) {
                case GUARD -> time = Math.min(time, CLOSED);
                case BURST -> time += OPENING;
                case STAGGER -> time += STAGGER;
                default -> {
                }
            }
            boolean follows = action == Chloris.Action.BLOOM || action == Chloris.Action.HIDE || action == Chloris.Action.BURST || action == Chloris.Action.STAGGER;
            bones.play(action.clip, time, false, follows ? 1 : Mth.clamp(time * 8, 0, 1));
            if (action == Chloris.Action.GUARD || action == Chloris.Action.BURST) tearPetals(chloris, partial);
        }

        /** 뜯긴 꽃잎은 바깥으로 젖혀지며 떨어진다. */
        private void tearPetals(Chloris chloris, float partial) {
            for (int i = 0; i < Chloris.PETALS; i++) {
                if (!chloris.isTorn(i)) continue;
                float part = Mth.clamp((chloris.tickCount - chloris.tornAt(i) + partial) / TEAR_TICKS, 0, 1);
                BoneModel.Bone petal = bones.bone("bud" + i);
                petal.rotation[0] -= 62 * part;
                petal.rotation[2] += 20 * part;
                float size = part < 0.5F ? 1 : 2 - 2 * part;
                for (int axis = 0; axis < 3; axis++) petal.scale[axis] = size;
            }
        }
    }

    private static final class Glow extends RenderLayer<Chloris, Model> {
        private static final RenderType[] TYPES = {glow(0), glow(1), glow(2)};

        private Glow(ChlorisRenderer parent) {
            super(parent);
        }

        private static RenderType glow(int season) {
            return RenderType.eyes(MobModels.texture("chloris_" + SEASONS[season] + "_glow"));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (!chloris.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(TYPES[season(chloris)]), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }
}
