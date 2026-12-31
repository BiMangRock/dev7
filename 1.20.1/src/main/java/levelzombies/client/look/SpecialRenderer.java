package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import levelzombies.ability.BodySize;
import levelzombies.ability.Fishing;
import levelzombies.ability.Treasure;
import levelzombies.client.ClientZombies;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Detail;
import levelzombies.client.mob.Flinch;
import levelzombies.client.mob.MobModels;
import levelzombies.client.mob.LordRenderer;
import levelzombies.client.nemesis.NemesisLook;
import levelzombies.data.Kind;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Skill;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 네크로맨서나 기마병처럼 모습이 통째로 다른 좀비 */
final class SpecialRenderer extends MobRenderer<Zombie, SpecialRenderer.Model> {
    /** 게임에서 다리가 한 번 오가는 동안의 걸음 */
    static final float STEP = Mth.TWO_PI / 0.6662F;
    /** 게임이 한 블록을 걸을 때마다 세는 걸음 */
    private static final float PER_BLOCK = 4;
    /** 탄 몸의 발밑은 말의 발밑에서 이만큼 위에 있다. */
    private static final float SEAT = 10 / 16F;
    /** 멀어질수록 윤곽을 이루는 상자만 남긴다. 거리는 블록이다. */
    static final double[] FAR = {16, 28, 44};
    static final int[] BOXES = {BoneModel.EVERY, 110, 60, 32};

    private final Kind kind;
    private final HorseRenderer horses;
    /** 능력의 레벨에 따라 모습이 다른 종류는 셋, 나머지는 하나 */
    private final Model[] tiers;

    SpecialRenderer(EntityRendererProvider.Context context, Kind kind, HorseRenderer horses) {
        super(context, new Model(context.getResourceManager(), kind, kind.id()), 0.5F);
        this.kind = kind;
        this.horses = horses;
        tiers = kind == Kind.FISHER || kind == Kind.TREASURE ? new Model[]{model, tier(context, kind, 3), tier(context, kind, 5)} : new Model[]{model};
        addLayer(new MobModels.Glow<>(this, kind.id() + "_glow"));
        addLayer(new Wear(this));
        if (kind == Kind.FISHER) addLayer(new Loot(this));
    }

    private static Model tier(EntityRendererProvider.Context context, Kind kind, int lv) {
        Model made = new Model(context.getResourceManager(), kind, kind.id() + "_" + lv);
        made.bones.light(context.getResourceManager(), MobModels.texture(kind.id() + "_glow"));
        return made;
    }

    /** 1~2, 3~4, 5레벨의 모습. 도감처럼 능력을 모르는 곳에는 가장 좋은 것을 보여 준다. */
    private Model modelOf(Zombie zombie) {
        if (tiers.length == 1) return model;
        ZombieSync info = ClientZombies.get(zombie);
        int lv = info == null ? 5 : info.abilities().getOrDefault(kind == Kind.FISHER ? Fishing.FISHING : Treasure.TREASURE, 5);
        return tiers[lv >= 5 ? 2 : lv >= 3 ? 1 : 0];
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie zombie) {
        return MobModels.texture(kind.id());
    }

    @Override
    public void render(Zombie zombie, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (Looks.isGone(zombie.getId())) return;
        model = modelOf(zombie);
        BoneModel.simplify(BOXES[Detail.crowdStep(zombie, Math.sqrt(entityRenderDispatcher.distanceToSqr(zombie)), FAR)]);
        try {
            super.render(zombie, yaw, partial, pose, buffers, light);
        } finally {
            BoneModel.simplify(BoneModel.EVERY);
        }
    }

    /** 뼈를 모두 움직인 모델 좌표에서 한 바퀴에 나아가는 거리(픽셀). 발이 땅에서 미끄러지지 않게 한다. */
    private static float stride(Kind kind, String clip) {
        return switch (clip) {
            case "hunt" -> 50;
            case "foot_walk" -> 38;
            default -> switch (kind) {
                case KILLER -> 25;
                case COMMANDER -> 32.7F;
                case HEALER -> 30;
                case TRIDENT -> 33.9F;
                case HORSEMAN -> 70.6F;
                case GAMBLER -> 24.1F;
                case FISHER -> 26;
                case TREASURE -> 46;
                default -> 40;
            };
        };
    }

    /** 게임이 센 걸음을 걷는 동작의 시각으로 바꾼다. */
    static float stepTime(float walk, float stride, float scale, float length) {
        return walk / PER_BLOCK * 16 / (stride * scale) * length;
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

    /** 몸을 감싸는 빛은 겹칠수록 밝아져서, 상자가 많은 모델에 다 입히면 본래 색이 안 보인다. 큰 상자에만 옅게 입힌다. */
    private static final int AURA_BOXES = 18;
    private static final float AURA_LIGHT = 0.6F;

    /** 동작의 from초부터 to초까지 몸을 떠나 있는 것 */
    private record Flown(String bone, String clip, double from, double to) {
        private void hide(BoneModel bones, String now, double time) {
            if (now.equals(clip) && time > from && time < to && bones.hasBone(bone)) bones.bone(bone).scale[0] = 0;
        }
    }

    static final class Model extends MobModels.Animated<Zombie> {
        private static final String[] LEGS = {"right_leg", "right_shin", "right_foot", "left_leg", "left_shin", "left_foot"};

        private final Kind kind;
        private static final List<Flown> FLOWN = List.of(new Flown("ch0", "offering", 0.95, 2.05), new Flown("halo", "revive", 0.95, 3.1));

        /** 스킬을 하기 전의 걷는 자세 */
        private float[] stance;

        private Model(ResourceManager resources, Kind kind, String name) {
            super(resources, name);
            this.kind = kind;
        }

        @Override
        protected void animate(Zombie zombie, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float phase = zombie.getId() % 7 * 0.43F;
            bones.play("idle", age / 20 + phase, true, 1);
            boolean riding = false, seated = zombie.getVehicle() instanceof DeadLord && bones.has("sit");
            if (seated) {
                sit((DeadLord) zombie.getVehicle(), age, partial);
            } else if (kind != Kind.HORSEMAN) {
                go(zombie, isHunting(zombie) ? "hunt" : "walk", walk, walkAmount);
            } else if (zombie.getVehicle() instanceof SkeletonHorse horse) {
                riding = true;
                float amount = Math.min(1, Mth.lerp(partial, horse.walkAnimation.speed(0), horse.walkAnimation.speed()) * 1.5F);
                bones.play("walk", stepTime(horse.walkAnimation.position() - horse.walkAnimation.speed() * (1 - partial), stride(kind, "walk"), 1, bones.length("walk")), true, amount);
            } else {
                bones.play("stand", age / 20, true, 1);
                go(zombie, "foot_walk", walk, walkAmount);
            }

            Acts.Act act = Acts.get(zombie);
            float acting = 0;
            if (act != null) {
                String clip = kind == Kind.HORSEMAN && !riding && act.clip().equals("volley") ? "foot_volley" : act.clip();
                boolean walks = !riding && !seated && walkAmount > 0.05F;
                if (walks) stance = bones.save(stance);
                acting = act.show(bones, clip);
                // 던진 사슬과 날아간 후광은 장면이 따로 그린다.
                if (acting > 0) for (Flown flown : FLOWN) flown.hide(bones, clip, act.time(bones.length(clip)));
                // 걷는 동안의 스킬은 윗몸으로만 한다.
                if (walks && acting > 0) for (String leg : LEGS) keepLeg(leg, walkAmount);
            }
            float turn = Mth.clamp(headYaw, -80, 80);
            if (kind == Kind.HORSEMAN && acting > 0 && act.clip().equals("volley")) {
                // 말은 옆으로 돌며 달리므로 쏠 때는 윗몸을 표적 쪽으로 튼다.
                bones.bone("body").rotation[1] -= turn * acting;
                turn *= 1 - acting;
            } else if (acting == 0 && attackTime > 0) {
                float swing = Mth.sin(attackTime * Mth.PI);
                bones.bone("right_arm").rotation[0] += 70 * swing;
                bones.bone("right_fore").rotation[0] += 25 * swing;
                bones.bone("chest").rotation[1] += 20 * Mth.sin(attackTime * Mth.TWO_PI);
            }
            // 고개만 꺾이지 않게 가슴과 허리도 조금씩 함께 돈다.
            bones.bone("head").rotation[0] -= headPitch * 0.8F;
            bones.bone("head").rotation[1] -= turn * 0.62F;
            bones.bone("chest").rotation[1] -= turn * 0.24F;
            bones.bone("body").rotation[1] -= turn * 0.14F;
            Flinch.Jolt jolt = Flinch.of(zombie, partial);
            Flinch.bend(bones, acting > 0 ? jolt.times(Mth.lerp(acting, 1, Flinch.BUSY)) : jolt);
            Grips.fill(zombie.getId(), bones);
        }

        private boolean isHunting(Zombie zombie) {
            if (kind != Kind.KILLER) return false;
            ZombieSync info = ClientZombies.get(zombie);
            return info != null && (info.scenting() || info.hunting() || info.feasting());
        }

        private void go(Zombie zombie, String clip, float walk, float amount) {
            // 아기는 게임이 걸음을 세 배로 센다.
            float scale = zombie.isBaby() ? 1.5F : BodySize.scale(zombie);
            bones.play(clip, stepTime(walk, stride(kind, clip), scale, bones.length(clip)), true, amount);
        }

        /** 다리를 걷던 자세로 되돌린다. */
        private void keepLeg(String name, float amount) {
            int at = 0;
            for (String bone : bones.names()) {
                if (bone.equals(name)) {
                    BoneModel.Bone leg = bones.bone(name);
                    for (int axis = 0; axis < 3; axis++) leg.rotation[axis] += Mth.wrapDegrees(stance[at + axis] - leg.rotation[axis]) * amount;
                    return;
                }
                at += 9;
            }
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

    /** 낚시꾼이 빼앗아 등의 바구니에 꽂은 무기 */
    private static final class Loot extends RenderLayer<Zombie, Model> {
        /** 바구니 입구에서 무기의 가운데가 오는 자리와, 가슴 뼈가 도는 자리 */
        private static final Vec3 PLACE = new Vec3(3.4, 27.5, 7), CHEST = new Vec3(0, 12.5, 0);

        private Loot(RenderLayerParent<Zombie, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Zombie zombie, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            ZombieSync info = ClientZombies.get(zombie);
            if (info == null || info.loot() == Items.AIR || zombie.isInvisible()) return;
            pose.pushPose();
            getParentModel().bones.follow("chest", pose);
            pose.translate((CHEST.x - PLACE.x) / 16, (CHEST.y - PLACE.y) / 16, (PLACE.z - CHEST.z) / 16);
            // 날이 위로 오게 세우고 조금 기울인다.
            pose.mulPose(Axis.ZP.rotationDegrees(180 + 45 + 14));
            pose.scale(1.05F, 1.05F, 1.05F);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(info.loot()), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, zombie.level(), zombie.getId());
            pose.popPose();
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
            if (mythic != null) mythic.render(pose, buffers, light, bone -> body.follow(bone.equals("body") && body.hasBone("chest") ? "chest" : bone, pose));
            NemesisLook.draw(zombie, pose, buffers, light, bone -> body.follow(bone.equals("body") && body.hasBone("chest") ? "chest" : bone, pose));
            int boxes = BoneModel.simplified();
            BoneModel.simplify(Math.min(boxes, AURA_BOXES));
            for (Aura aura : Aura.of(info)) {
                float brightness = aura.brightness() * AURA_LIGHT;
                body.renderShell(pose, aura.buffer(buffers), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, brightness, brightness, brightness);
            }
            BoneModel.simplify(boxes);
        }
    }
}
