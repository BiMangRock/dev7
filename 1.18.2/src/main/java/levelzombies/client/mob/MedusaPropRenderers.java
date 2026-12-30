package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.SnakeEgg;
import levelzombies.mob.StonePillar;
import levelzombies.mob.StoneSpear;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 하드 메두사가 두는 돌기둥과 뱀 알, 돌 병사가 던진 창 */
final class MedusaPropRenderers {
    private MedusaPropRenderers() {
    }

    private static float ramp(float from, float to, float now) {
        float k = Mth.clamp((now - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** 맞은 뒤 잠깐 떨리는 정도 */
    private static float shake(int struckAt, int tick, float partial) {
        float time = (tick - struckAt + partial) / 20;
        return time < 0 || time > 0.3F ? 0 : Mth.sin(time * 60) * (1 - time / 0.3F);
    }

    static final class Pillar extends EntityRenderer<StonePillar> {
        Pillar(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.6F;
        }

        @Override
        public ResourceLocation getTextureLocation(StonePillar pillar) {
            return MobModels.texture("stone_pillar");
        }

        @Override
        public void render(StonePillar pillar, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = (pillar.age() + partial) / 20;
            shadowRadius = age < 0.3F || pillar.broken() >= 0 ? 0 : 0.6F;
            if (age < 0 || pillar.broken() >= 0) return;
            float k = Mth.clamp(age / 0.7F, 0, 1), rise = 1 - (1 - k) * (1 - k) * (1 - k), shake = shake(pillar.struckAt, pillar.tickCount, partial);
            float open = (pillar.tickCount - pillar.openedAt + partial) / 20;
            if (open < 0.4F) shake += 0.5F * Mth.sin(open * 80);
            if (k < 1) shake += Mth.sin(age * 50) * (1 - k);
            // 병사가 나오는 동안과 메두사가 되살아날 때가 가까우면 금빛 금이 빛난다.
            int harm = pillar.isGolden() || open < 1.6F ? 2 : pillar.harm();
            pose.pushPose();
            pose.translate(shake * 0.04, -3.9 * (1 - rise), 0);
            pose.mulPose(Vector3f.YP.rotationDegrees(-pillar.getYRot()));
            pose.mulPose(Vector3f.ZP.rotation(shake * 0.02F));
            String name = "stone_pillar";
            BoneModel model = Models.get(name);
            model.reset();
            if (harm == 0) Models.render(name, MobModels.texture(name), pose, buffers, light);
            else Models.render(name, name + "_" + harm, pose, buffers, light);
            pose.popPose();
        }
    }

    static final class Egg extends EntityRenderer<SnakeEgg> {
        private static final float SIZE = 0.5F;

        Egg(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.4F;
        }

        @Override
        public ResourceLocation getTextureLocation(SnakeEgg egg) {
            return MobModels.texture("medusa_egg");
        }

        @Override
        public void render(SnakeEgg egg, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = (egg.age() + partial) / 20, hatching = age - SnakeEgg.HATCH_TICKS / 20F;
            shadowRadius = age < 0 || egg.broken() >= 0 || hatching > 2.4F ? 0 : 0.4F;
            // 날아오는 동안은 장면이 그린다.
            if (age < 0 || egg.broken() >= 0) return;
            BoneModel model = Models.get("medusa_egg");
            model.reset();
            float warmth = ramp(4.5F, 7.5F, age), beat = 0.35F + 0.65F * warmth;
            model.play("idle", (egg.tickCount + partial) / 20 * (1 + warmth), true, beat);
            float core = hatching > 0 ? Math.max(0.05F, 1 - hatching * 0.9F) : 1;
            if (hatching > 0) model.play("hatch", hatching, false, 1);
            for (int axis = 0; axis < 3; axis++) model.bone("core").scale[axis] = core;
            float bounce = age < 0.35F ? 0.26F * Mth.abs(Mth.sin(age / 0.35F * Mth.PI)) : 0, size = SIZE * (0.85F + 0.15F * ramp(0, 0.3F, age));
            pose.pushPose();
            pose.translate(shake(egg.struckAt, egg.tickCount, partial) * 0.05, bounce, 0);
            pose.mulPose(Vector3f.YP.rotationDegrees(-egg.getYRot()));
            pose.scale(size, size, size);
            if (hatching > 2.4F) Models.renderFading("medusa_egg", ramp(2.4F, 3.2F, hatching), pose, buffers, light);
            else Models.render("medusa_egg", pose, buffers, light);
            pose.popPose();
        }
    }

    static final class Spear extends EntityRenderer<StoneSpear> {
        private static final float SIZE = 0.5F;

        Spear(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(StoneSpear spear) {
            return MobModels.texture("stone_spear");
        }

        @Override
        public void render(StoneSpear spear, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float stuck = spear.isStuck() ? spear.tickCount - spear.stuckAt + partial : -1, gone = Mth.clamp((stuck - StoneSpear.STUCK_TICKS) / StoneSpear.CRUMBLE_TICKS, 0, 1);
            Models.get("stone_spear").reset();
            pose.pushPose();
            // 모델의 창끝은 앞(-Z)이 아니라 위를 본다.
            pose.mulPose(Vector3f.YP.rotationDegrees(-Mth.rotLerp(partial, spear.yRotO, spear.getYRot())));
            pose.mulPose(Vector3f.XP.rotationDegrees(Mth.lerp(partial, spear.xRotO, spear.getXRot()) + 90));
            // 꽂히면 자루가 떨리고, 창끝이 땅에 박힌다.
            if (stuck >= 0) pose.mulPose(Vector3f.XP.rotation(0.08F * Mth.sin(stuck * 2.4F) * Math.max(0, 1 - stuck / 10)));
            pose.scale(SIZE, SIZE, SIZE);
            pose.translate(0, stuck >= 0 ? -2.3 : 0, 0);
            if (gone > 0) Models.renderFading("stone_spear", gone, pose, buffers, light);
            else Models.render("stone_spear", pose, buffers, light);
            pose.popPose();
        }
    }
}
