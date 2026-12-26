package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.HardChloris;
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
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 씨앗과 다 자란 식물 일곱 가지. 종류마다 모델과 그림이 다르다. */
class ChlorisSeedRenderer extends MobRenderer<ChlorisSeed, ChlorisSeedRenderer.Model> {
    private static final String[] MIXES = {"seed_vine_poison", "seed_charm_trap", "seed_sun_melon"};
    /** 이보다 멀면 작은 잎과 빛을 빼고 간단히 그린다. */
    private static final double FAR = 24;
    private static final float COARSE = 5;
    private static final double CORD_RANGE = 26;
    /** 뿌리 토막 모델의 길이 (픽셀) */
    private static final float LINK_LENGTH = 16.6F;

    ChlorisSeedRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.3F);
        addLayer(new Glow(this));
    }

    private boolean isFar(ChlorisSeed seed) {
        return entityRenderDispatcher.distanceToSqr(seed) > FAR * FAR;
    }

    @Override
    public void render(ChlorisSeed seed, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.coarse = isWalker(seed) && isFar(seed) ? COARSE : 0;
        shadowRadius = isWalker(seed) ? 0.5F : 0.3F;
        super.render(seed, yaw, partial, pose, buffers, light);
        if (seed.isLinked()) cords(seed, partial, pose, buffers, light);
    }

    /** 클로리스의 등으로 이어진 두 가닥 뿌리. 서로 꼬이고, 빨아들인 것이 굵은 마디로 흘러간다. */
    private static void cords(ChlorisSeed seed, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        HardChloris chloris = seed.level.getEntitiesOfClass(HardChloris.class, seed.getBoundingBox().inflate(CORD_RANGE), other -> other.action() == Chloris.Action.DRAIN)
                .stream().min(Comparator.comparingDouble(seed::distanceToSqr)).orElse(null);
        if (chloris == null) return;
        Vec3 gap = chloris.getPosition(partial).add(0, 1.5, 0).subtract(seed.getPosition(partial));
        float time = (seed.tickCount + partial) / 20, grown = (float) ChlorisCue.ease(0, 0.7, (chloris.tickCount - chloris.actionStart() + partial) / 20);
        int count = Mth.clamp((int) (gap.length() * 1.6), 8, 26);
        BoneModel link = Models.get("chloris_root_link");
        link.reset();
        for (int strand = 0; strand < 2; strand++) {
            Vec3 from = cord(gap, 0, strand, time);
            for (int i = 0; i < count * grown; i++) {
                Vec3 to = cord(gap, (i + 1) / (double) count, strand, time), way = to.subtract(from);
                float pulse = (float) Math.pow(Math.max(0, Math.sin(i / (double) count * 9 - time * 7 + strand * 2)), 4);
                float wide = (strand == 0 ? 0.42F : 0.3F) * (1 + 0.5F * pulse);
                pose.pushPose();
                pose.translate((from.x + to.x) / 2, (from.y + to.y) / 2, (from.z + to.z) / 2);
                pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(way.x, way.z)));
                pose.mulPose(Vector3f.XP.rotation((float) -Math.asin(way.y / way.length())));
                pose.scale(wide, wide, (float) way.length() * 16 / LINK_LENGTH);
                Models.render("chloris_root_link", pose, buffers, light);
                pose.popPose();
                from = to;
            }
        }
    }

    private static Vec3 cord(Vec3 gap, double part, int strand, float time) {
        double bow = Math.sin(part * Math.PI), wave = part * 9 + strand * Math.PI - time * 1.6;
        return new Vec3(gap.x * part + 0.17 * bow * Math.cos(wave), 0.25 + (gap.y - 0.25) * part + 0.8 * bow + 0.17 * bow * Math.sin(wave), gap.z * part);
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisSeed seed) {
        return MobModels.texture(skin(seed));
    }

    /** 자라기 전의 두 색 씨앗은 그림과 모델이 따로 있다. */
    private static String skin(ChlorisSeed seed) {
        return isMixedSeed(seed) ? mixed(seed.plant()) : (isRooted(seed) ? "easy_" : isWalker(seed) ? seed.isGrim() ? "grim_" : "walker_" : "plant_") + seed.plant().id();
    }

    /** 이지의 뿌리박힌 식물은 예고 동작이 있는 모델을 쓴다. */
    private static boolean isRooted(ChlorisSeed seed) {
        return !seed.canRoam();
    }

    /** 하드의 식물은 다 자라면 걷는 모습이 된다. */
    private static boolean isWalker(ChlorisSeed seed) {
        return seed.canRoam() && seed.stage() == ChlorisSeed.Stage.GROWN;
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

    @Override
    protected void scale(ChlorisSeed seed, PoseStack pose, float partial) {
        float size = 0.5F * (isWalker(seed) ? grown(seed, partial) : 1);
        pose.scale(size, size, size);
    }

    /** 땅에서 돋으며 살짝 넘치게 커졌다가 제 크기가 된다. */
    private static float grown(ChlorisSeed seed, float partial) {
        float part = Mth.clamp((seed.tickCount - seed.stageStart() + partial) / ChlorisSeed.UPROOT_TICKS, 0.02F, 1);
        float back = part - 1;
        return 1 + 2.7F * back * back * back + 1.7F * back * back;
    }

    /** 부서진 식물은 옆으로 넘어지지 않고 그 자리에서 사라진다. */
    @Override
    protected float getFlipDegrees(ChlorisSeed seed) {
        return 0;
    }

    static final class Model extends MobModels.Animated<ChlorisSeed> {
        private static final float GROWN = ChlorisSeed.GROW_TICKS / 20F;
        /** 파리지옥 들개가 물고 흔드는 때 (초) */
        private static final float BITING = 1.6F;
        /** 덩굴 뱀의 몸 마디 수와 한 마디의 길이 (블록) */
        private static final int SEGMENTS = 24;
        private static final double SEGMENT = 5 / 32.0;

        private final Map<ChlorisSeed.Plant, BoneModel> models = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<ChlorisSeed.Plant, BoneModel> rooted = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<ChlorisSeed.Plant, BoneModel> walkers = new EnumMap<>(ChlorisSeed.Plant.class);
        /** 각성한 클로리스의 걷는 식물 */
        private final Map<ChlorisSeed.Plant, BoneModel> grims = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<String, BoneModel> mixes = new HashMap<>();
        private BoneModel now;
        private float coarse;

        Model(ResourceManager resources) {
            super(resources, "plant_vine");
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) {
                models.put(plant, plant == ChlorisSeed.Plant.VINE ? bones : new BoneModel(resources, "plant_" + plant.id()));
                rooted.put(plant, new BoneModel(resources, "easy_" + plant.id()));
                walkers.put(plant, new BoneModel(resources, "walker_" + plant.id()));
                grims.put(plant, new BoneModel(resources, "grim_" + plant.id()));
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
            now = (isRooted(seed) ? rooted : isWalker(seed) ? seed.isGrim() ? grims : walkers : models).get(seed.plant());
            now.reset();
            if (isWalker(seed)) {
                walk(seed, age, walkAmount, partial);
                return;
            }
            switch (seed.stage()) {
                case SLEEP -> now.play("sleep", age / 20, true, 1);
                case GROWING -> now.play("grow", Math.min(time, GROWN), false, 1);
                case GROWN -> {
                    float grow = time + GROWN;
                    if (seed.mood() != ChlorisSeed.Mood.IDLE) act(seed, partial);
                    else if (grow < now.length("grow")) now.play("grow", grow, false, 1);
                    else now.play("idle", age / 20, true, 1);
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

        /** 걷는 식물은 나아간 만큼 걸음을 옮기고, 멈춰 서서 스킬 동작을 한다. */
        private void walk(ChlorisSeed seed, float age, float walkAmount, float partial) {
            ChlorisSeed.Plant plant = seed.plant();
            boolean acts = seed.mood() == ChlorisSeed.Mood.ACT, rolls = plant == ChlorisSeed.Plant.MELON;
            float time = (seed.tickCount - seed.moodStart() + partial) / 20, begun = acts ? Mth.clamp(time * 5, 0, 1) : 0;
            now.play("idle", (age + seed.getId() * 7) / 20, true, 1);
            // 구르던 수박은 멈춰도 돌아가 있던 만큼 그대로 있다.
            float walking = rolls ? 1 : Mth.clamp(walkAmount * 2, 0, 1);
            if (walking > 0.01F) now.play("walk", seed.stride(partial) * now.length("walk"), true, walking);
            if (rolls) now.bone("ball").rotation[0] = Mth.wrapDegrees(now.bone("ball").rotation[0]) * (1 - begun);
            if (acts) {
                boolean bites = plant == ChlorisSeed.Plant.TRAP && seed.isHolding();
                if (bites) time = Math.min(time, BITING + 0.18F * Mth.sin((seed.tickCount + partial) * 0.45F));
                // 터지는 순간의 자세를 넘겨 커지지 않는다.
                if (rolls) time = Math.min(time, plant.strikeAt / 20F);
                float spun = rolls ? now.bone("ball").rotation[0] : 0;
                if (time < now.length("act")) now.play("act", time, false, begun * Mth.clamp((now.length("act") - time) * 5, 0, 1));
                if (rolls) now.bone("ball").rotation[0] = spun;
            }
            if (plant == ChlorisSeed.Plant.VINE) slither(seed, partial);
        }

        /** 몸의 마디가 머리가 지나온 길을 그대로 따라 굽이친다. */
        private void slither(ChlorisSeed seed, float partial) {
            double turned = Math.PI - Math.toRadians(Mth.rotLerp(partial, seed.yBodyRotO, seed.yBodyRot));
            Vec3 place = seed.trail(0, partial);
            for (int i = 0; i < SEGMENTS; i++) {
                Vec3 gap = place.subtract(seed.trail((i + 1) * SEGMENT, partial));
                double length = Math.max(0.001, gap.horizontalDistance()), heading = Math.atan2(-gap.x, -gap.z);
                now.bone("s" + i).rotation[1] = Mth.wrapDegrees((float) Math.toDegrees(heading - turned));
                turned = heading;
                place = place.subtract(gap.x / length * SEGMENT, 0, gap.z / length * SEGMENT);
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            now.renderCoarse(coarse, pose, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    private static final class Glow extends RenderLayer<ChlorisSeed, Model> {
        private static final Map<String, RenderType> TYPES = new HashMap<>();

        static {
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("plant_" + plant.id(), RenderType.eyes(MobModels.texture("plant_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("walker_" + plant.id(), RenderType.eyes(MobModels.texture("walker_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("easy_" + plant.id(), RenderType.eyes(MobModels.texture("easy_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("grim_" + plant.id(), RenderType.eyes(MobModels.texture("grim_" + plant.id() + "_glow")));
            for (String name : MIXES) TYPES.put(name, RenderType.eyes(MobModels.texture(name + "_glow")));
        }

        private Glow(ChlorisSeedRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChlorisSeed seed, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (getParentModel().coarse == 0) getParentModel().renderToBuffer(pose, buffers.getBuffer(TYPES.get(skin(seed))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
