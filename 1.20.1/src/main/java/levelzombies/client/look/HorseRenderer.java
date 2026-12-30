package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Detail;
import levelzombies.client.mob.MobModels;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;

/** 기마병이 타는, 갑옷 입은 해골 말 */
final class HorseRenderer extends MobRenderer<SkeletonHorse, HorseRenderer.Model> {
    HorseRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.75F);
        addLayer(new MobModels.Glow<>(this, "skeleton_horse_glow"));
    }

    @Override
    public ResourceLocation getTextureLocation(SkeletonHorse horse) {
        return MobModels.texture("skeleton_horse");
    }

    @Override
    public void render(SkeletonHorse horse, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel.simplify(SpecialRenderer.BOXES[Detail.crowdStep(horse, Math.sqrt(entityRenderDispatcher.distanceToSqr(horse)), SpecialRenderer.FAR)]);
        try {
            super.render(horse, yaw, partial, pose, buffers, light);
        } finally {
            BoneModel.simplify(BoneModel.EVERY);
        }
    }

    /** 무릎을 꿇고 무너지는 동작이 따로 있어서 옆으로 눕히지 않는다. */
    @Override
    protected float getFlipDegrees(SkeletonHorse horse) {
        return 0;
    }

    /** 말의 지금 자세에서 안장이 있는 자리로 옮긴다. */
    void follow(SkeletonHorse horse, float partial, PoseStack pose) {
        model.bones.reset();
        model.animate(horse, horse.walkAnimation.position() - horse.walkAnimation.speed() * (1 - partial), model.gait(horse, partial), horse.tickCount + partial, partial, 0, 0);
        model.bones.follow("saddle", pose);
    }

    static final class Model extends MobModels.Animated<SkeletonHorse> {
        /** 한 바퀴에 나아가는 거리(픽셀) */
        private static final float STRIDE = 70.6F;
        private static final float DEATH_TICKS = 20;

        /** 쓰러져 뼈가 흩어진 정도 */
        private float crumbled;

        private Model(ResourceManager resources) {
            super(resources, "skeleton_horse");
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            if (crumbled > 0) bones.renderFading(crumbled, true, pose, buffer, light, overlay, red, green, blue, alpha);
            else super.renderToBuffer(pose, buffer, light, overlay, red, green, blue, alpha);
        }

        private float gait(SkeletonHorse horse, float partial) {
            return Math.min(1, Mth.lerp(partial, horse.walkAnimation.speed(0), horse.walkAnimation.speed()) * 2.5F);
        }

        @Override
        protected void animate(SkeletonHorse horse, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            bones.play("idle", age / 20, true, 1);
            crumbled = 0;
            if (horse.deathTime > 0) {
                float dead = (horse.deathTime + partial) / DEATH_TICKS;
                bones.play("die", dead * bones.length("die"), false, 1);
                crumbled = Mth.clamp((dead - 0.6F) / 0.4F, 0, 0.999F);
                return;
            }
            bones.play("walk", SpecialRenderer.stepTime(walk, STRIDE, 1, bones.length("walk")), true, walkAmount);
            // 스킬 동작은 탄 좀비가 시작한다.
            Acts.Act act = horse.getFirstPassenger() == null ? null : Acts.get(horse.getFirstPassenger());
            if (act != null) act.show(bones);
        }
    }
}
