package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.mob.MobModels;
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

    /** 말의 지금 자세에서 안장이 있는 자리로 옮긴다. */
    void follow(SkeletonHorse horse, float partial, PoseStack pose) {
        model.bones.reset();
        model.animate(horse, horse.animationPosition - horse.animationSpeed * (1 - partial), model.gait(horse, partial), horse.tickCount + partial, partial, 0, 0);
        model.bones.follow("saddle", pose);
    }

    static final class Model extends MobModels.Animated<SkeletonHorse> {
        private Model(ResourceManager resources) {
            super(resources, "skeleton_horse");
        }

        private float gait(SkeletonHorse horse, float partial) {
            return Math.min(1, Mth.lerp(partial, horse.animationSpeedOld, horse.animationSpeed) * 2.5F);
        }

        @Override
        protected void animate(SkeletonHorse horse, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            bones.play("idle", age / 20, true, 1);
            bones.play("walk", walk / SpecialRenderer.STEP * bones.length("walk"), true, walkAmount);
            // 스킬 동작은 탄 좀비가 시작한다.
            Acts.Act act = horse.getFirstPassenger() == null ? null : Acts.get(horse.getFirstPassenger());
            if (act != null) act.show(bones);
        }
    }
}
