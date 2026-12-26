package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import com.mojang.math.Vector4f;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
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

    /** 채찍 동작을 돌리는 빠르기 */
    private static final float WHIP_SPEED = 1.4F;
    private static final float BLADE_AWAY = 9;
    /** 꽃잎의 마디마다 휘는 각도 */
    private static final float[] BEND = {0, 5.7F, 9.7F, 13.8F, 17.2F};
    private static final float[] TWIST = {0, 2.9F, 4.6F, 5.7F, 6.9F};
    private static final int LINKS = 30;
    private static final double LASH_LENGTH = 74;
    /** 채찍의 {초, 좌우 각도, 위아래 각도} */
    private static final double[][] SWING = {{0, 38, -62}, {0.3, 70, -30}, {0.66, 160, 40}, {0.84, 146, -14}, {1.06, 8, -30}, {1.32, -62, -26},
            {1.75, -40, -44}, {2.3, 30, -62}, {3, 38, -62}};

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
        shadowRadius = chloris instanceof ChlorisMirage || chloris.isHidden() ? 0 : SHADOW;
        if (chloris.isHidden()) return;
        super.render(chloris, yaw, partial, pose, buffers, light);
        weapon(chloris, partial, pose, buffers, light);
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

    private static float actionTime(Chloris chloris, float partial) {
        return (chloris.tickCount - chloris.actionStart() + partial) / 20;
    }

    // ---- 큰 꽃잎과 채찍 ----

    /** 손에 든 것을 몸과 따로 그린다. 좌표는 1/16블록이고 앞이 -Z, 오른쪽이 +X다. */
    private void weapon(Chloris chloris, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean cuts = chloris.action() == Chloris.Action.CUT;
        if (!cuts && chloris.action() != Chloris.Action.WHIP || chloris.isInvisible()) return;
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, chloris.yBodyRotO, chloris.yBodyRot)));
        float time = actionTime(chloris, partial);
        if (cuts) blade(time, chloris.isWithered(), pose, buffers, light);
        else lash(time * WHIP_SPEED, pose, buffers, light);
        pose.popPose();
    }

    /** 꽃잎 한 장을 칼처럼 휘두른다. 빠를수록 뒤로 휜다. */
    private static void blade(float time, boolean withered, PoseStack pose, MultiBufferSource buffers, int light) {
        float size = (float) ChlorisCue.bladeSize(time);
        if (size < 0.02F) return;
        String name = withered ? "chloris_petal_dark" : "chloris_petal";
        BoneModel petal = Models.get(name);
        petal.reset();
        petal.play("idle", time, true, 1);
        double angle = Math.toRadians(ChlorisCue.bladeAngle(time));
        float speed = Mth.clamp((float) (ChlorisCue.bladeAngle(time - 0.02) - ChlorisCue.bladeAngle(time - 0.09)) / 70, -1, 1);
        for (int i = 1; i < BEND.length; i++) {
            BoneModel.Bone part = petal.bone("s" + i);
            part.rotation[0] += speed * BEND[i];
            part.rotation[2] += speed * TWIST[i];
        }
        float tilt = time < 1 ? 0.3F : time < 1.7F ? -0.3F : 0;
        pose.pushPose();
        pose.translate(Math.sin(angle) * BLADE_AWAY / 16, (20 + tilt * BLADE_AWAY * Math.sin(angle) * 0.5) / 16, -Math.cos(angle) * BLADE_AWAY / 16);
        pose.mulPose(Vector3f.YP.rotation((float) -angle));
        pose.mulPose(Vector3f.XP.rotation(-1.371F));
        pose.mulPose(Vector3f.ZP.rotation(1 + tilt * 0.5F));
        pose.scale(size, size, size);
        Models.render(name, pose, buffers, light);
        pose.popPose();
    }

    /** 손에서 뻗는 덩굴 채찍. 휘두름이 손에서 끝으로 늦게 전해진다. */
    private void lash(float time, PoseStack pose, MultiBufferSource buffers, int light) {
        float reach = (float) (ChlorisCue.ease(0.05, 0.5, time) * (1 - 0.97 * ChlorisCue.ease(1.62, 2.25, time)));
        PoseStack hand = new PoseStack();
        getModel().now.follow("whip0", hand);
        BoneModel.Bone grip = getModel().now.bone("whip0");
        Vector4f tip = new Vector4f(-grip.pivot(0) / 16, 1.5F - grip.pivot(1) / 16, grip.pivot(2) / 16, 1);
        tip.transform(hand.last().pose());
        // 모델은 절반 크기로 그린다.
        double x = -tip.x() * 8, y = (1.5 - tip.y()) * 8, z = tip.z() * 8;
        BoneModel link = Models.get("chloris_lash");
        for (int i = 0; i < LINKS; i++) {
            double along = (i + 0.5) / LINKS, late = 0.06 + 0.2 * (1 - Math.pow(1 - along, 1.8));
            double[] swing = swing(Math.max(0, time - late));
            double curl = ChlorisCue.ease(1.5, 2.2, time) * along * 300;
            double wave = 7 * Math.sin(time * 5 - along * 5) * (1 - ChlorisCue.ease(0.86, 1, time) + ChlorisCue.ease(1.3, 1.6, time));
            double turn = Math.toRadians(swing[0] + curl + wave);
            double rise = Math.toRadians(swing[1] * (swing[1] < 0 ? 1 - 0.35 * along : 1) + wave * 0.8
                    - 14 * along * (1 - ChlorisCue.ease(0.8, 1, time - late * 0.5) * (1 - ChlorisCue.ease(1.2, 1.5, time))));
            double length = LASH_LENGTH * reach / LINKS;
            double toX = x + Math.sin(turn) * Math.cos(rise) * length, toY = Math.max(2.4, y + Math.sin(rise) * length), toZ = z - Math.cos(turn) * Math.cos(rise) * length;
            double gap = Math.sqrt((toX - x) * (toX - x) + (toY - y) * (toY - y) + (toZ - z) * (toZ - z));
            if (gap > 0.12) {
                float wide = 0.66F - 0.44F * i / LINKS;
                link.reset();
                link.bone("l-1").scale[0] = i % 6 == 2 ? 1 : 0;
                link.bone("l1").scale[0] = i % 6 == 5 ? 1 : 0;
                pose.pushPose();
                pose.translate((x + toX) / 32, (y + toY) / 32, (z + toZ) / 32);
                pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(toX - x, toZ - z)));
                pose.mulPose(Vector3f.XP.rotation((float) -Math.asin((toY - y) / gap)));
                pose.scale(wide, wide, (float) Math.max(0.05, gap / 9.4));
                Models.render("chloris_lash", pose, buffers, light);
                pose.popPose();
            }
            x = toX;
            y = toY;
            z = toZ;
        }
    }

    private static double[] swing(double time) {
        int i = 0;
        while (i < SWING.length - 2 && time > SWING[i + 1][0]) i++;
        double part = ChlorisCue.ease(SWING[i][0], SWING[i + 1][0], time);
        return new double[]{Mth.lerp(part, SWING[i][1], SWING[i + 1][1]), Mth.lerp(part, SWING[i][2], SWING[i + 1][2])};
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
        float size = 0.5F * shown(chloris, partial);
        pose.scale(size, size, size);
    }

    /** 씨앗 순간이동에서는 꽃잎으로 줄어들어 사라졌다가 꽃 속에서 커지며 나온다. */
    private static float shown(Chloris chloris, float partial) {
        if (chloris.action() != Chloris.Action.WARP) return 1;
        float age = chloris.tickCount - chloris.actionStart() + partial;
        if (age < ChlorisCue.GROWN) return (float) Math.max(0.01, 1 - ChlorisCue.ease(ChlorisCue.THROWN, ChlorisCue.GONE, age));
        return (float) (0.3 + 0.7 * ChlorisCue.ease(ChlorisCue.GROWN + 4, ChlorisCue.OPEN + 12, age));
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
            float time = actionTime(chloris, partial);
            if (action == Chloris.Action.WARP && time * 20 >= ChlorisCue.GROWN) {
                emerge(time - ChlorisCue.GROWN / 20F);
                return;
            }
            switch (action) {
                case WHIP -> time *= WHIP_SPEED;
                case GUARD -> time = Math.min(time, CLOSED);
                case BURST -> time += OPENING;
                case STAGGER, TIRED, DIZZY -> time += STAGGER;
                default -> {
                }
            }
            boolean follows = action == Chloris.Action.BLOOM || action == Chloris.Action.HIDE || action == Chloris.Action.BURST || action == Chloris.Action.STAGGER
                    || action == Chloris.Action.TIRED || action == Chloris.Action.DIZZY;
            now.play(action.clip, time, false, follows ? 1 : Mth.clamp(time * 8, 0, 1));
            if (action == Chloris.Action.GUARD || action == Chloris.Action.BURST) tearPetals(chloris, partial);
            // 온몸으로 하는 동작이 아니면 스킬을 쓰는 동안에도 상대를 본다.
            if (!follows && action != Chloris.Action.GUARD && action != Chloris.Action.CUT) look(headYaw, headPitch);
        }

        /** 꽃봉오리를 두른 채 나와서 확 피어난다. */
        private void emerge(float time) {
            float opening = time - (ChlorisCue.OPEN - ChlorisCue.GROWN) / 20F;
            if (opening < 1.25F) now.play("guard", opening < 0 ? 1.4F + 0.6F * time : 2.72F + opening, false, 1);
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
            float air = chloris.isAirborne() || chloris.isTakingOff() ? spread : 0;
            now.bone("wings").scale[0] = 1 - Math.min(1, spread * 1.2F);
            now.bone("fig").rotation[0] = -4 * air - 46 * lean;
            for (int i = 0; i < ROOTS; i++) {
                for (int joint = 1; joint <= JOINTS; joint++) {
                    BoneModel.Bone root = now.bone("root" + i + (joint == 1 ? "" : "_" + joint));
                    float wave = Mth.sin(seconds * 2.4F - joint * 0.8F + i) * 5 * air;
                    root.rotation[0] += joint == 1 ? -44 * air + wave * 0.6F - lean * 12 : -0.72F * air * root.rest(0) + wave;
                }
            }
            float up = chloris.action() == Chloris.Action.SKY ? 150 : chloris.isTakingOff() ? 20 : 12;
            float side = chloris.isTakingOff() ? 50 : 28;
            if (chloris.action() == Chloris.Action.VOLLEY) {
                // 두 팔을 들어 겨누다가 앞으로 뻗어 날린다.
                float time = actionTime(chloris, partial);
                double ready = ChlorisCue.ease(0, 0.5, time) * (1 - ChlorisCue.ease(1.2, 1.7, time)), thrown = ChlorisCue.ease(0.8, 1, time) * ready;
                up += (float) (120 * ready - 60 * thrown);
                side += (float) (14 * ready);
                now.bone("body").rotation[0] -= (float) (8 * thrown);
            }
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
