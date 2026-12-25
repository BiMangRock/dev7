package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisMirage;
import levelzombies.mob.HardChloris;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** 체력이 줄면 봄, 여름, 가을 색으로 바뀌고, 시들면 모델이 바뀐다. 다른 몹보다 픽셀이 두 배 촘촘해서 절반 크기로 그린다. */
class ChlorisRenderer extends MobRenderer<Chloris, ChlorisRenderer.Model> {
    private static final String[] SEASONS = {"spring", "summer", "autumn", "withered"};

    private static final float SHADOW = 0.7F;

    private final BoneModel flower;

    ChlorisRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), SHADOW);
        addLayer(new Glow(this));
        addLayer(new Wings(this, context.getResourceManager()));
        flower = new BoneModel(context.getResourceManager(), "chloris_bloom");
    }

    /** 나는 동안 둘레를 도는 꽃 */
    @Override
    public void render(Chloris chloris, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // 환각은 그림자가 없다.
        shadowRadius = chloris instanceof ChlorisMirage ? 0 : SHADOW;
        super.render(chloris, yaw, partial, pose, buffers, light);
        if (chloris.flowers() == 0) return;
        float time = chloris.tickCount + partial;
        for (int i = 0; i < Chloris.MAX_FLOWERS; i++) {
            if (!chloris.hasFlower(i)) continue;
            Vec3 place = chloris.flowerPlace(i, time);
            pose.pushPose();
            pose.translate(place.x, place.y, place.z);
            ChlorisFlowerRenderer.bloom(flower, time * 0.1F, 1, pose, buffers, light);
            pose.popPose();
        }
    }

    private static int season(Chloris chloris) {
        if (chloris.isWithered()) return 3;
        // 메마른 땅에서는 처음부터 시들어 있다.
        if (chloris.soil() == Chloris.Soil.BARREN) return 2;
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
        private static final int ROOTS = 8;
        private static final int JOINTS = 5;

        private final BoneModel withered;
        private BoneModel now;

        Model(ResourceManager resources) {
            super(resources, "chloris");
            withered = new BoneModel(resources, "chloris_withered");
            now = bones;
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            now.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }

        @Override
        public void animate(Chloris chloris, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            Chloris.Action action = chloris.action();
            float seconds = age / 20;
            now = chloris.isWithered() ? withered : bones;
            now.reset();
            now.play("idle", seconds, true, 1);
            if (action == Chloris.Action.DISGUISE) {
                now.play("disguise", seconds, true, 1);
                return;
            }
            if (action == Chloris.Action.RISE) {
                rise(chloris, partial);
                return;
            }
            float spread = chloris.spread(partial);
            if (spread > 0.02F) fly(chloris, seconds, spread, partial);
            else now.play("walk", walk * 0.11F, true, walkAmount);
            if (action.clip.isEmpty()) {
                look(headYaw, headPitch);
                return;
            }
            float time = (chloris.tickCount - chloris.actionStart() + partial) / 20;
            switch (action) {
                case GUARD -> time = Math.min(time, CLOSED);
                case BURST -> time += OPENING;
                case STAGGER, TIRED -> time += STAGGER;
                default -> {
                }
            }
            boolean follows = action == Chloris.Action.BLOOM || action == Chloris.Action.HIDE || action == Chloris.Action.BURST || action == Chloris.Action.STAGGER
                    || action == Chloris.Action.TIRED;
            now.play(action.clip, time, false, follows ? 1 : Mth.clamp(time * 8, 0, 1));
            if (action == Chloris.Action.GUARD || action == Chloris.Action.BURST) tearPetals(chloris, partial);
            // 온몸으로 하는 동작이 아니면 스킬을 쓰는 동안에도 상대를 본다.
            if (!follows && action != Chloris.Action.GUARD && action != Chloris.Action.SPIN) look(headYaw, headPitch);
        }

        private void look(float yaw, float pitch) {
            BoneModel.Bone head = now.bone("head");
            head.rotation[0] -= pitch;
            head.rotation[1] -= yaw;
        }

        /** 꽃으로 오그라들었다가 검은 몸으로 다시 피어난다. */
        private void rise(Chloris chloris, float partial) {
            float time = (chloris.tickCount - chloris.actionStart() + partial) / 20;
            float middle = HardChloris.WITHER_AT / 20F;
            if (chloris.isWithered()) now.play("bloom", Math.max(0, time - middle), false, 1);
            else now.play("hide", time * now.length("hide") / middle, false, 1);
        }

        /** 뿌리를 아래로 늘어뜨리고, 돌진할 때는 몸을 앞으로 숙인다. */
        private void fly(Chloris chloris, float seconds, float spread, float partial) {
            float lean = chloris.lean(partial);
            float air = chloris.isAirborne() || chloris.action() == Chloris.Action.TAKEOFF ? spread : 0;
            now.bone("wings").scale[0] = 1 - Math.min(1, spread * 1.2F);
            now.bone("fig").rotation[0] = -4 * air - 46 * lean;
            for (int i = 0; i < ROOTS; i++) {
                for (int joint = 1; joint <= JOINTS; joint++) {
                    BoneModel.Bone root = now.bone("root" + i + (joint == 1 ? "" : "_" + joint));
                    float wave = Mth.sin(seconds * 2.4F - joint * 0.8F + i) * 5 * air;
                    root.rotation[0] += joint == 1 ? -44 * air + wave * 0.6F - lean * 12 : -0.72F * air * root.rest(0) + wave;
                }
            }
            float up = chloris.action() == Chloris.Action.SKY ? 150 : chloris.action() == Chloris.Action.TAKEOFF ? 20 : 12;
            float side = chloris.action() == Chloris.Action.TAKEOFF ? 50 : 28;
            up += 130 * lean;
            for (String name : new String[]{"right", "left"}) {
                BoneModel.Bone arm = now.bone(name + "_arm");
                arm.rotation[0] += up * air;
                arm.rotation[2] += (name.equals("right") ? side : -side) * air * (1 - lean);
            }
        }

        /** 뜯긴 꽃잎은 바깥으로 젖혀지며 떨어진다. */
        private void tearPetals(Chloris chloris, float partial) {
            for (int i = 0; i < Chloris.PETALS; i++) {
                if (!chloris.isTorn(i)) continue;
                float part = Mth.clamp((chloris.tickCount - chloris.tornAt(i) + partial) / TEAR_TICKS, 0, 1);
                BoneModel.Bone petal = now.bone("bud" + i);
                petal.rotation[0] -= 62 * part;
                petal.rotation[2] += 20 * part;
                float size = part < 0.5F ? 1 : 2 - 2 * part;
                for (int axis = 0; axis < 3; axis++) petal.scale[axis] = size;
            }
        }
    }

    /** 날아오를 때 등에서 펼쳐지는 큰 나비 날개. 몸의 뼈를 따라 움직인다. */
    private static final class Wings extends RenderLayer<Chloris, Model> {
        private static final RenderType BASE = RenderType.entityCutoutNoCull(MobModels.texture("chloris_wings"));
        private static final RenderType GLOW = RenderType.eyes(MobModels.texture("chloris_wings_glow"));
        private static final float SIZE = 1.25F;
        private static final String[] SIDES = {"r", "l"};
        private static final String[] PAIRS = {"up", "low"};

        private final BoneModel wings;

        private Wings(ChlorisRenderer parent, ResourceManager resources) {
            super(parent);
            wings = new BoneModel(resources, "chloris_wings");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            float spread = chloris.spread(partial);
            if (spread < 0.05F || chloris.isInvisible()) return;
            wings.reset();
            wings.play("fly", age / 20 * (1 + chloris.lean(partial)), true, chloris.isAirborne() ? 1 : 0.4F);
            for (String side : SIDES) {
                for (String pair : PAIRS) {
                    BoneModel.Bone wing = wings.bone("fly_" + pair + "_" + side);
                    wing.rotation[1] += (side.equals("r") ? 74 : -74) * (1 - spread);
                    for (int axis = 0; axis < 3; axis++) wing.scale[axis] = 0.15F + 0.85F * spread;
                }
            }
            pose.pushPose();
            getParentModel().now.follow("body", pose);
            pose.translate(0, 1.5 + 11 / 16F, -1 / 16F);
            pose.scale(SIZE, SIZE, SIZE);
            pose.translate(0, -1.5, 0);
            wings.render(pose, buffers.getBuffer(BASE), light, LivingEntityRenderer.getOverlayCoords(chloris, 0), 1, 1, 1, 1);
            wings.render(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            pose.popPose();
        }
    }

    private static final class Glow extends RenderLayer<Chloris, Model> {
        private static final RenderType[] TYPES = {glow(0), glow(1), glow(2), glow(3)};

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
