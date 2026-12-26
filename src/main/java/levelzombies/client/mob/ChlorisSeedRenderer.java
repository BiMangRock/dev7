package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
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
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 씨앗과 다 자란 식물 일곱 가지. 종류마다 모델과 그림이 다르다. */
class ChlorisSeedRenderer extends MobRenderer<ChlorisSeed, ChlorisSeedRenderer.Model> {
    private static final RenderType LEGS = RenderType.entityCutoutNoCull(MobModels.texture("plant_legs"));
    /** 걸을 때 다리 위로 올라가는 높이 (블록) */
    private static final float LIFTED = 0.375F;
    private static final int LIFT_TICKS = 8;

    private static final String[] MIXES = {"seed_vine_poison", "seed_charm_trap", "seed_sun_melon"};

    private final BoneModel legs;

    ChlorisSeedRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.3F);
        addLayer(new Glow(this));
        legs = new BoneModel(context.getResourceManager(), "plant_legs");
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisSeed seed) {
        return MobModels.texture(skin(seed));
    }

    /** 자라기 전의 두 색 씨앗은 그림과 모델이 따로 있다. */
    private static String skin(ChlorisSeed seed) {
        return isMixedSeed(seed) ? mixed(seed.plant()) : (isRooted(seed) ? "easy_" : "plant_") + seed.plant().id();
    }

    /** 이지의 뿌리박힌 식물은 예고 동작이 있는 모델을 쓴다. */
    private static boolean isRooted(ChlorisSeed seed) {
        return !seed.canRoam();
    }

    private static boolean isMixedSeed(ChlorisSeed seed) {
        return seed.isMixed() && seed.stage() != ChlorisSeed.Stage.GROWN && seed.plant().partner() != null;
    }

    private static String mixed(ChlorisSeed.Plant plant) {
        return switch (plant) {
            case VINE, POISON -> "seed_vine_poison";
            case CHARM, TRAP -> "seed_charm_trap";
            default -> "seed_sun_melon";
        };
    }

    /** 뿌리를 뽑으면 다리가 나와 몸이 들린다. 수박은 다리 없이 굴러간다. */
    @Override
    public void render(ChlorisSeed seed, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!seed.isRoaming() || seed.plant() == ChlorisSeed.Plant.MELON) {
            super.render(seed, yaw, partial, pose, buffers, light);
            return;
        }
        float up = Mth.clamp((seed.tickCount - seed.stageStart() - ChlorisSeed.UPROOT_TICKS + partial) / LIFT_TICKS, 0, 1);
        float walk = seed.animationPosition - seed.animationSpeed * (1 - partial);
        pose.pushPose();
        pose.translate(0, LIFTED * (up - 1), 0);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, seed.yBodyRotO, seed.yBodyRot)));
        pose.scale(-0.5F, -0.5F, 0.5F);
        pose.translate(0, -1.5, 0);
        legs.reset();
        legs.play("walk", walk * 0.1F, true, Mth.clamp(seed.animationSpeed * 3, 0, 1));
        legs.render(pose, buffers.getBuffer(LEGS), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
        pose.translate(0, LIFTED + Math.abs(Mth.sin(walk * 0.9F)) * 0.08F, 0);
        super.render(seed, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void scale(ChlorisSeed seed, PoseStack pose, float partial) {
        pose.scale(0.5F, 0.5F, 0.5F);
        // 걷는 파리지옥은 양쪽 턱이 가는 길의 좌우에 오게 돌린다.
        if (seed.canRoam() && seed.stage() == ChlorisSeed.Stage.GROWN && seed.plant() == ChlorisSeed.Plant.TRAP) pose.mulPose(Vector3f.YP.rotationDegrees(90));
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
        /** 열매 가운데의 높이 (픽셀) */
        private static final float MELON_MIDDLE = 12;
        private static final String[] MELON_VINES = {"g0", "g1", "g2", "g3", "g4", "s"};

        private final Map<ChlorisSeed.Plant, BoneModel> models = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<ChlorisSeed.Plant, BoneModel> rooted = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<String, BoneModel> mixes = new HashMap<>();
        private BoneModel now;

        Model(ResourceManager resources) {
            super(resources, "plant_vine");
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) {
                models.put(plant, plant == ChlorisSeed.Plant.VINE ? bones : new BoneModel(resources, "plant_" + plant.id()));
                rooted.put(plant, new BoneModel(resources, "easy_" + plant.id()));
            }
            now = bones;
            for (String name : MIXES) mixes.put(name, new BoneModel(resources, name));
        }

        @Override
        public void animate(ChlorisSeed seed, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float time = (seed.tickCount - seed.stageStart() + partial) / 20;
            if (isMixedSeed(seed)) {
                now = mixes.get(mixed(seed.plant()));
                now.reset();
                now.play("idle", age / 20, true, 1);
                // 깨어나면 점점 세게 들썩인다.
                if (seed.stage() == ChlorisSeed.Stage.GROWING) now.bone("root").position[1] += Math.abs(Mth.sin(time * 9)) * time * 2;
                return;
            }
            now = (isRooted(seed) ? rooted : models).get(seed.plant());
            now.reset();
            if (seed.isRoaming() && seed.plant() == ChlorisSeed.Plant.MELON) {
                roll(seed, partial);
                return;
            }
            switch (seed.stage()) {
                case SLEEP -> now.play("sleep", age / 20, true, 1);
                case GROWING -> now.play("grow", Math.min(time, GROWN), false, 1);
                case GROWN -> {
                    float grow = time + GROWN;
                    if (isRooted(seed) && seed.mood() != ChlorisSeed.Mood.IDLE) act(seed, partial);
                    else if (grow < now.length("grow")) now.play("grow", grow, false, 1);
                    else if (isRooted(seed)) now.play("idle", age / 20, true, 1);
                    else if (seed.plant() == ChlorisSeed.Plant.TRAP) now.play("idle", biteTime(seed, partial), false, 1);
                    else now.play("idle", grow, true, 1);
                }
            }
        }

        /** 예고하거나 스킬을 쓴다. 넝쿨과 파리지옥이 아무도 못 잡으면 일찍 풀린다. */
        private void act(ChlorisSeed seed, float partial) {
            float time = (seed.tickCount - seed.moodStart() + partial) / 20;
            boolean warns = seed.mood() == ChlorisSeed.Mood.WARN;
            if (warns) now.play("idle", (seed.tickCount + partial) / 20, true, 1);
            now.play(warns ? "warn" : "act", time, false, warns ? Math.min(1, time * 6) : 1);
        }

        /** 넝쿨을 떼어 내고 열매만 굴러간다. */
        private void roll(ChlorisSeed seed, float partial) {
            now.play("idle", 0, false, 1);
            for (String name : MELON_VINES) now.bone(name).scale[0] = now.bone(name).scale[1] = now.bone(name).scale[2] = 0;
            BoneModel.Bone fruit = now.bone("fruit");
            float turn = (seed.animationPosition - seed.animationSpeed * (1 - partial)) * 0.5F;
            fruit.rotation[0] -= (float) Math.toDegrees(turn);
            // 뼈의 축은 바닥에 있으므로 열매의 가운데로 돌게 옮긴다.
            fruit.position[1] += MELON_MIDDLE * (1 - Mth.cos(turn));
            fruit.position[2] += MELON_MIDDLE * Mth.sin(turn);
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
        private static final Map<String, RenderType> TYPES = new HashMap<>();

        static {
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("plant_" + plant.id(), RenderType.eyes(MobModels.texture("plant_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("easy_" + plant.id(), RenderType.eyes(MobModels.texture("easy_" + plant.id() + "_glow")));
            for (String name : MIXES) TYPES.put(name, RenderType.eyes(MobModels.texture(name + "_glow")));
        }

        private Glow(ChlorisSeedRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChlorisSeed seed, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            getParentModel().renderToBuffer(pose, buffers.getBuffer(TYPES.get(skin(seed))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
