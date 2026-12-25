package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.ability.BodySize;
import levelzombies.client.ClientZombies;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.MobModels;
import levelzombies.client.mob.LordRenderer;
import levelzombies.data.Kind;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Skill;
import levelzombies.net.ZombieSync;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Zombie;

/** 네크로맨서나 기마병처럼 모습이 통째로 다른 좀비 */
final class SpecialRenderer extends MobRenderer<Zombie, SpecialRenderer.Model> {
    /** 게임에서 다리가 한 번 오가는 동안의 걸음 */
    static final float STEP = Mth.TWO_PI / 0.6662F;
    /** 탄 몸은 안장의 뼈에서 이만큼 아래에 있다. */
    private static final float SEAT = 13 / 16F;

    private final Kind kind;
    private final HorseRenderer horses;

    SpecialRenderer(EntityRendererProvider.Context context, Kind kind, HorseRenderer horses) {
        super(context, new Model(context.getResourceManager(), kind), 0.5F);
        this.kind = kind;
        this.horses = horses;
        addLayer(new MobModels.Glow<>(this, kind.id() + "_glow"));
        addLayer(new Wear(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie zombie) {
        return MobModels.texture(kind.id());
    }

    @Override
    protected void scale(Zombie zombie, PoseStack pose, float partial) {
        if (zombie.isBaby()) pose.scale(0.5F, 0.5F, 0.5F);
        if (zombie.getVehicle() instanceof DeadLord lord) {
            float scale = BodySize.scale(zombie);
            pose.scale(1 / scale, 1 / scale, 1 / scale);
            LordRenderer.sit(lord, zombie, partial, pose);
            pose.scale(scale, scale, scale);
            return;
        }
        if (kind != Kind.HORSEMAN || !(zombie.getVehicle() instanceof SkeletonHorse horse)) return;
        // 말은 커지지 않으므로 커진 배율을 잠시 되돌리고 말의 안장으로 옮긴다.
        float scale = BodySize.scale(zombie);
        double drop = Mth.lerp(partial, zombie.yOld, zombie.getY()) - Mth.lerp(partial, horse.yOld, horse.getY());
        pose.scale(1 / scale, 1 / scale, 1 / scale);
        pose.translate(0, drop - 1.5, 0);
        horses.follow(horse, partial, pose);
        pose.translate(0, 1.5 - SEAT, 0);
        pose.scale(scale, scale, scale);
    }

    static final class Model extends MobModels.Animated<Zombie> {
        private final Kind kind;

        private Model(ResourceManager resources, Kind kind) {
            super(resources, kind.id());
            this.kind = kind;
        }

        @Override
        protected void animate(Zombie zombie, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            bones.play("idle", age / 20, true, 1);
            if (zombie.getVehicle() instanceof DeadLord lord && bones.has("sit")) {
                sit(lord, age, partial);
            } else if (kind != Kind.HORSEMAN) {
                bones.play("walk", walk / STEP * bones.length("walk"), true, walkAmount);
            } else if (zombie.getVehicle() instanceof SkeletonHorse horse) {
                float amount = Math.min(1, Mth.lerp(partial, horse.animationSpeedOld, horse.animationSpeed) * 1.5F);
                bones.play("walk", (horse.animationPosition - horse.animationSpeed * (1 - partial)) / STEP * bones.length("walk"), true, amount);
            } else {
                bones.play("stand", age / 20, true, 1);
                bones.play("foot_walk", walk / STEP * bones.length("foot_walk"), true, walkAmount);
            }

            BoneModel.Bone head = bones.bone("head");
            Acts.Act act = Acts.get(zombie);
            if (act != null && act.show(bones)) {
                // 말은 옆으로 돌며 달리므로 쏠 때는 윗몸을 표적 쪽으로 튼다.
                if (kind == Kind.HORSEMAN && act.clip().startsWith("volley")) {
                    float turn = Mth.clamp(headYaw, -80, 80);
                    bones.bone("body").rotation[1] -= turn;
                    headYaw -= turn;
                }
            } else if (attackTime > 0) {
                bones.bone("right_arm").rotation[0] += 100 * Mth.sin(attackTime * Mth.PI);
                bones.bone("body").rotation[1] += 14 * Mth.sin(attackTime * Mth.TWO_PI);
            }
            head.rotation[0] -= headPitch;
            head.rotation[1] -= headYaw;
        }

        /** 왕좌에 앉아서 왕의 스킬을 지휘한다. */
        private void sit(DeadLord lord, float age, float partial) {
            bones.play("sit", age / 20, true, 1);
            Skill skill = lord.skill();
            if (skill == null) return;
            float time = (lord.skillAge() + partial) / 20;
            if (skill == Skill.POINT) bones.play("sit_point", time, false, 1);
            else if (skill == Skill.CANNON || skill == Skill.TOLL) bones.play("sit_cast", time, true, Math.min(1, time * 6));
        }
    }

    /** 신화 장식과 몸을 감싸는 빛 */
    private static final class Wear extends RenderLayer<Zombie, Model> {
        private Wear(RenderLayerParent<Zombie, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Zombie zombie, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            ZombieSync info = ClientZombies.get(zombie);
            if (info == null || zombie.isInvisible()) return;
            BoneModel body = getParentModel().bones;
            Decoration mythic = Looks.mythic(info);
            if (mythic != null) mythic.render(pose, buffers, light, bone -> body.follow(bone, pose));
            for (Aura aura : Aura.of(info)) {
                float brightness = aura.brightness();
                body.renderShell(pose, aura.buffer(buffers), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, brightness, brightness, brightness);
            }
        }
    }
}
