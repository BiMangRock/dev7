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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Map;
import java.util.regex.Pattern;

/** 체력이 줄면 봄, 여름, 가을 색으로 바뀌고, 하드는 꽃의 여신으로 시작해 시들면 다시 모델이 바뀐다. 다른 몹보다 픽셀이 두 배 촘촘해서 절반 크기로 그린다. */
class ChlorisRenderer extends MobRenderer<Chloris, ChlorisRenderer.Model> {
    private static final String[] SEASONS = {"spring", "summer", "autumn"};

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

    /** 이보다 멀면 간단히 그린다 (블록). 몸과 날개를 합쳐 상자 200개가 넘지 않는다. */
    private static final double FAR = 32;
    private static final int BODY_BOXES = 150, WING_BOXES = 24;

    /** 말이 보이는 거리 */
    private static final double HEARD = 48;

    private static final double MOTH_AWAY = 1.8;
    private static final float MOTH = 0.62F;
    private static final double SUN_AWAY = 1.75;
    private static final float SUN = 0.13F;

    private final BoneModel flower;

    ChlorisRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), SHADOW);
        addLayer(new Glow(this));
        addLayer(new Wings(this));
        addLayer(new Gown(this));
        addLayer(new Buds(this));
        flower = new BoneModel(context.getResourceManager(), "chloris_bloom");
    }

    /** 나는 동안 둘레를 도는 꽃 */
    @Override
    public void render(Chloris chloris, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // 환각은 그림자가 없다.
        shadowRadius = chloris instanceof ChlorisMirage || chloris.isHidden() ? 0 : SHADOW;
        if (chloris.isHidden() && !fades(chloris)) return;
        // 멀면 몸과 날개와 옷을 윤곽만 남겨 그린다.
        model.simple = Detail.step(chloris, Math.sqrt(entityRenderDispatcher.distanceToSqr(chloris)), FAR) > 0;
        super.render(chloris, yaw, partial, pose, buffers, light);
        weapon(chloris, partial, pose, buffers, light);
        speak(chloris, partial, pose, buffers);
        if (chloris instanceof HardChloris hard) {
            suns(hard, partial, pose, buffers);
            moths(hard, partial, pose, buffers, light);
        }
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

    /** 화난 클로리스의 말이 머리 위에 떠오른다. “살인자!!!”는 크고 붉게 떨린다. */
    private void speak(Chloris chloris, float partial, PoseStack pose, MultiBufferSource buffers) {
        Chloris.Line line = chloris.said();
        if (line == null || chloris.isInvisible() || entityRenderDispatcher.distanceToSqr(chloris) > HEARD * HEARD) return;
        float age = (chloris.tickCount - chloris.saidAt() + partial) / 20, left = Chloris.Line.TICKS / 20F - age;
        boolean scream = line == Chloris.Line.MURDERER;
        int alpha = (int) (255 * Mth.clamp(Math.min(age / 0.15F, left / 0.5F), 0, 1));
        // 글자를 그리는 곳은 거의 다 비치는 것을 꽉 찬 것으로 여긴다.
        if (alpha < 8) return;
        float size = scream ? 0.09F * (1 + 0.5F * Math.max(0, 1 - age * 5)) : 0.035F;
        Component text = new TranslatableComponent(line.key());
        pose.pushPose();
        pose.translate(0, chloris.getBbHeight() + (scream ? 2 : 1.1) + 0.2 * Math.min(1, age), 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(-size, -size, size);
        if (scream) pose.translate(1.6 * Math.sin(age * 71) * Math.max(0, 1 - age), 1.6 * Math.sin(age * 50) * Math.max(0, 1 - age), 0);
        getFont().drawInBatch(text, -getFont().width(text) / 2F, 0, alpha << 24 | (scream ? 0xFF2838 : 0xFFE0E8), scream, pose.last().pose(), buffers, false, alpha / 3 << 24, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** 다음 한 대를 피할 준비를 알리며 둘레를 도는 나비 */
    private static void moths(HardChloris chloris, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        double time = (chloris.tickCount + partial) / 20;
        for (int i = 0; i < chloris.moths(); i++) {
            double angle = time * 1.3 + i * Math.PI * 2 / HardChloris.MAX_MOTHS;
            pose.pushPose();
            pose.translate(Math.sin(angle) * MOTH_AWAY, 2.1 + 0.3 * Math.sin(time * 2 + i * 2), -Math.cos(angle) * MOTH_AWAY);
            pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(-Math.cos(angle), -Math.sin(angle))));
            pose.mulPose(Vector3f.XP.rotation((float) (-0.25 + 0.3 * Math.sin(time * 4 + i))));
            pose.mulPose(Vector3f.ZP.rotation((float) (0.25 * Math.sin(time * 3 + i))));
            pose.scale(MOTH, MOTH, MOTH);
            Flora.draw(Flora.name("wilt_moth"), Flora.name("wilt_moth"), "fly", time + i * 0.11, true, 32, pose, buffers, light, Flora.Change.NONE);
            pose.popPose();
        }
    }

    /** 바로 넘어지지 않고 무릎을 꿇은 채 나비로 흩어진다. */
    @Override
    protected float getFlipDegrees(Chloris chloris) {
        return chloris.isAshen() ? 0 : super.getFlipDegrees(chloris);
    }

    /** 강해진 만큼 클로리스의 둘레를 도는 작은 검은 해 */
    private void suns(HardChloris chloris, float partial, PoseStack pose, MultiBufferSource buffers) {
        float time = (chloris.tickCount + partial) / 20;
        for (int i = 0; i < chloris.suns(); i++) {
            double angle = time * 1.1 + i * Math.PI * 2 / HardChloris.MAX_SUNS;
            pose.pushPose();
            pose.translate(Math.sin(angle) * SUN_AWAY, 2 + 0.12 * Math.sin(time * 2 + i), Math.cos(angle) * SUN_AWAY);
            pose.mulPose(Vector3f.YP.rotationDegrees(-entityRenderDispatcher.camera.getYRot()));
            pose.scale(SUN, SUN, SUN);
            pose.translate(0, 0, 0.12);
            Models.get("chloris_corona").reset();
            Models.get("chloris_corona").play("idle", time * 1.3F + i, true, 1);
            Models.render("chloris_corona", pose, buffers, LightTexture.FULL_BRIGHT);
            pose.translate(0, 0, -0.12);
            pose.mulPose(Vector3f.YP.rotation(time * 0.5F));
            Models.get("chloris_black_sun").reset();
            Models.get("chloris_black_sun").play("idle", time, true, 1);
            Models.render("chloris_black_sun", pose, buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    /** 숨어 있어도 상자가 하나씩 흩어지거나 모이는 모습을 보이는가 */
    private static boolean fades(Chloris chloris) {
        return chloris.action() == Chloris.Action.REBIRTH || chloris.action() == Chloris.Action.SHIFT;
    }

    /** 나비 떼가 되었다가 다시 뭉친 뒤의 모습인가 */
    private static boolean isBurnt(Chloris chloris) {
        return chloris.isAshen() || chloris.action() == Chloris.Action.REBIRTH && chloris.tickCount - chloris.actionStart() >= ChlorisCue.HUSK_OPEN;
    }

    private static float actionTime(Chloris chloris, float partial) {
        return (chloris.tickCount - chloris.actionStart() + partial) / 20;
    }

    // ---- 큰 꽃잎과 채찍 ----

    /** 손에 든 것을 몸과 따로 그린다. 좌표는 1/16블록이고 앞이 -Z, 오른쪽이 +X다. */
    private void weapon(Chloris chloris, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean cuts = chloris.action() == Chloris.Action.CUT;
        if (!cuts && chloris.action() != Chloris.Action.WHIP && chloris.action() != Chloris.Action.SCOURGE || chloris.isInvisible()) return;
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, chloris.yBodyRotO, chloris.yBodyRot)));
        float time = actionTime(chloris, partial);
        if (cuts) blade(time, "chloris_petal" + kind(chloris), pose, buffers, light);
        else lash(time * WHIP_SPEED, "chloris_lash" + kind(chloris), pose, buffers, light);
        pose.popPose();
    }

    private static String kind(Chloris chloris) {
        return chloris.isAshen() ? "_ash" : chloris.isWithered() ? "_dark" : "";
    }

    /** 꽃잎 한 장을 칼처럼 휘두른다. 빠를수록 뒤로 휜다. */
    private static void blade(float time, String skin, PoseStack pose, MultiBufferSource buffers, int light) {
        float size = (float) ChlorisCue.bladeSize(time);
        if (size < 0.02F) return;
        // 마른 꽃잎은 모델은 같고 그림만 다르다.
        String name = skin.endsWith("_ash") ? "chloris_petal" : skin;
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
        Models.render(name, skin, pose, buffers, light);
        pose.popPose();
    }

    /** 손에서 뻗는 덩굴 채찍. 휘두름이 손에서 끝으로 늦게 전해진다. */
    private void lash(float time, String skin, PoseStack pose, MultiBufferSource buffers, int light) {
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
                Models.render("chloris_lash", skin, pose, buffers, light);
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

    private static final String[] FORMS = {"easy", "goddess", "withered", "ashen"};

    /** 이지, 꽃의 여신, 시든, 각성의 차례 */
    private static int form(Chloris chloris) {
        return isBurnt(chloris) ? 3 : chloris.isWithered() ? 2 : chloris instanceof HardChloris ? 1 : 0;
    }

    /** 날개와 가시가 돋은 광폭화한 모습인가. 외치기 전에 떠는 동안에는 날개와 가시를 접어 둔다. */
    private static boolean isRaging(Chloris chloris) {
        return chloris.isRaging() || chloris.action() == Chloris.Action.MURDER;
    }

    private static String look(Chloris chloris) {
        return (chloris.temper() == Chloris.Temper.CALM && !isRaging(chloris) ? skin(chloris) : Flora.name((isRaging(chloris) ? "rage_" : "angry_") + FORMS[form(chloris)])) + (chloris instanceof ChlorisMirage && chloris.isWithered() ? "_fake" : "");
    }

    private static String skin(Chloris chloris) {
        if (isBurnt(chloris)) return "chloris_ashen";
        if (chloris.isWithered()) return "chloris_withered";
        if (chloris instanceof HardChloris) return "chloris_goddess";
        float left = chloris.getHealth() / chloris.getMaxHealth();
        // 메마른 땅에서는 처음부터 시들어 있다.
        return "chloris_" + SEASONS[chloris.soil() == Chloris.Soil.BARREN || left <= 0.25F ? 2 : left > 0.6F ? 0 : 1];
    }

    @Override
    public ResourceLocation getTextureLocation(Chloris chloris) {
        // 시든 가짜는 눈이 청록색이다.
        return MobModels.texture(look(chloris));
    }

    @Override
    protected void scale(Chloris chloris, PoseStack pose, float partial) {
        float size = 0.5F * shown(chloris, partial);
        pose.scale(size, size, size);
    }

    /** 씨앗 순간이동에서는 꽃잎으로 줄어들어 사라졌다가 꽃 속에서 커지며 나온다. */
    private static float shown(Chloris chloris, float partial) {
        float age = chloris.tickCount - chloris.actionStart() + partial;
        // 감싸는 잎 안에서는 꽃봉오리가 더 크다.
        if (chloris.action() == Chloris.Action.WRAP) return (float) (1 + 0.2 * ChlorisCue.ease(0, 20, age));
        if (chloris.action() == Chloris.Action.UNFOLD) return (float) (1.2 - 0.2 * ChlorisCue.ease(0, 20, age));
        if (chloris.action() != Chloris.Action.WARP) return 1;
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
        /** 검은 하늘 꽃을 다 피우고 팔을 내리는 때 (초) */
        private static final float GLOOM_DOWN = 4.6F;
        private static final int GUST_TURNS = 5;
        /** 날아오르기 시작하는 때와 접어 둔 날개가 풀리는 때 (초) */
        private static final double RISING = 4.4;
        private static final float UNFOLDED = 2.75F;
        private static final Pattern WING = Pattern.compile("rw_(up|low)_[rl]"), THORN = Pattern.compile("cth\\d+|horn\\d");
        /** 모델에 있는 꽃봉오리 꽃잎의 수 */
        private static final int BUDS = 5;
        private static final int ROOTS = 8;
        private static final int JOINTS = 5;

        /** 모습마다 평소, 화남, 광폭화 */
        private final BoneModel[][] moods = new BoneModel[FORMS.length][3];
        private BoneModel now;
        private boolean simple;
        /** 상자가 흩어져 사라진 정도 0~1. fromTop이면 머리부터 사라진다. */
        private float gone;
        private boolean fromTop;
        /** 쓰러지는 동안에는 붉게 물들지 않는다. */
        private boolean dying;

        Model(ResourceManager resources) {
            super(resources, "chloris");
            for (int form = 0; form < FORMS.length; form++) {
                BoneModel calm = form == 0 ? bones : new BoneModel(resources, "chloris_" + FORMS[form]);
                moods[form] = new BoneModel[]{calm, new BoneModel(resources, Flora.name("angry_" + FORMS[form])).borrow(calm), new BoneModel(resources, Flora.name("rage_" + FORMS[form])).borrow(calm)};
            }
            now = bones;
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            BoneModel.simplify(simple ? BODY_BOXES : BoneModel.EVERY);
            int shade = dying ? OverlayTexture.NO_OVERLAY : overlay;
            if (gone > 0) now.renderFading(gone, fromTop, pose, buffer, light, shade, red, green, blue, alpha);
            else now.render(pose, buffer, light, shade, red, green, blue, alpha);
            BoneModel.simplify(BoneModel.EVERY);
        }

        @Override
        public void animate(Chloris chloris, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            Chloris.Action action = chloris.action();
            float seconds = age / 20;
            boolean raging = isRaging(chloris);
            now = moods[form(chloris)][raging ? 2 : chloris.temper().ordinal()];
            now.reset();
            now.play("idle", seconds, true, 1);
            gone = 0;
            dying = chloris.isAshen() && chloris.deathTime > 0;
            if (dying) {
                fall((chloris.deathTime + partial) / 20);
                return;
            }
            if (action == Chloris.Action.DISGUISE) {
                now.play("disguise", seconds, true, 1);
                return;
            }
            if (action == Chloris.Action.RISE) {
                rise(chloris, partial);
                return;
            }
            if (action == Chloris.Action.REBIRTH) {
                rebirth(actionTime(chloris, partial));
                return;
            }
            if (action == Chloris.Action.SHIFT) {
                shift(actionTime(chloris, partial));
                return;
            }
            if (action == Chloris.Action.MURDER) {
                scream(actionTime(chloris, partial));
                return;
            }
            float spread = chloris.spread(partial);
            if (raging) soar(chloris, seconds, spread, partial);
            else if (spread > 0.02F) fly(chloris, seconds, spread, partial);
            else now.play("walk", walk * 0.11F, true, walkAmount);
            if (action == Chloris.Action.FULL_BLOOM) {
                summon(actionTime(chloris, partial));
                return;
            }
            if (action.clip.isEmpty()) {
                look(headYaw, headPitch);
                mourn(chloris, partial);
                if (chloris instanceof HardChloris hard) twirl(hard, partial);
                if (action == Chloris.Action.GUST) spin(actionTime(chloris, partial));
                if (action == Chloris.Action.BURN) scratch(actionTime(chloris, partial));
                if (action == Chloris.Action.EMBERS) dart(actionTime(chloris, partial));
                if (action == Chloris.Action.NIGHTMARE) {
                    double up = ChlorisCue.ease(0.2, 0.8, actionTime(chloris, partial));
                    raise(up);
                    now.bone("fig").position[1] += (float) (52 * up);
                }
                return;
            }
            float time = actionTime(chloris, partial);
            if (action == Chloris.Action.WARP && time * 20 >= ChlorisCue.GROWN) {
                emerge(time - ChlorisCue.GROWN / 20F);
                return;
            }
            switch (action) {
                case WHIP, SCOURGE -> time *= WHIP_SPEED;
                case GUARD, WRAP -> time = Math.min(time, CLOSED);
                case BURST, UNFOLD -> time += OPENING;
                case STAGGER, TIRED, DIZZY, DAZED, FALLEN -> time += STAGGER;
                // 검은 꽃이 비를 뿌리는 동안 두 팔을 들고 버틴다.
                case GLOOM -> time = time < 1 ? time : time < GLOOM_DOWN ? 1 + 0.12F * Mth.sin((time - 1) * 5) : time - GLOOM_DOWN + 1.2F;
                default -> {
                }
            }
            boolean follows = action == Chloris.Action.BLOOM || action == Chloris.Action.HIDE || action == Chloris.Action.BURST || action == Chloris.Action.STAGGER
                    || action == Chloris.Action.TIRED || action == Chloris.Action.DIZZY || action == Chloris.Action.UNFOLD || action == Chloris.Action.DAZED || action == Chloris.Action.FALLEN;
            now.play(action.clip, time, action == Chloris.Action.DRAIN, follows ? 1 : Mth.clamp(time * 8, 0, 1));
            if (action == Chloris.Action.GUARD || action == Chloris.Action.BURST || action == Chloris.Action.WRAP || action == Chloris.Action.UNFOLD) tearPetals(chloris, partial);
            // 온몸으로 하는 동작이 아니면 스킬을 쓰는 동안에도 상대를 본다.
            if (!follows && action != Chloris.Action.GUARD && action != Chloris.Action.WRAP && action != Chloris.Action.CUT) look(headYaw, headPitch);
            if (chloris instanceof HardChloris hard) twirl(hard, partial);
        }

        /** 고개를 숙이고 떨다가 날개와 가시가 터져 나오며 외치고, 그대로 날아오른다. */
        private void scream(float time) {
            float rises = (float) ChlorisCue.ease(RISING, RISING + 0.6, time);
            now.play("rage_start", Math.max(0, time - 1), false, 1);
            if (rises > 0) now.play("rage_fly", time, true, rises);
            if (time >= UNFOLDED) return;
            float thorn = (float) (0.9 * (1 - ChlorisCue.ease(1.2, 2.2, time)));
            for (Map.Entry<String, BoneModel.Bone> entry : now.bones().entrySet()) {
                String name = entry.getKey();
                if (WING.matcher(name).matches()) Arrays.fill(entry.getValue().scale, 0);
                else if (THORN.matcher(name).matches()) Arrays.fill(entry.getValue().scale, thorn);
            }
        }

        /** 광폭화한 동안 떠 있거나 내리꽂는 자세 */
        private void soar(Chloris chloris, float seconds, float spread, float partial) {
            float lean = chloris.lean(partial);
            now.play("rage_fly", seconds, true, spread * (1 - lean));
            if (lean > 0.01F) now.play("rage_dive", seconds, true, lean);
            if (chloris.action() == Chloris.Action.VOLLEY) aim(actionTime(chloris, partial), 1);
        }

        /** 식물이 죽으면 그쪽을 홱 돌아보며 움찔한다. */
        private void mourn(Chloris chloris, float partial) {
            float age = (chloris.tickCount - chloris.mournedAt() + partial) / 20;
            if (age < 0 || age > 1) return;
            float much = (float) (ChlorisCue.ease(0, 0.18, age) * (1 - ChlorisCue.ease(0.6, 1, age)));
            now.bone("body").rotation[1] -= Mth.clamp(Mth.wrapDegrees(chloris.mourned() - chloris.yBodyRot), -70, 70) * much;
            now.bone("body").rotation[0] -= 14 * much;
            now.bone("head").rotation[0] += 8 * much;
            for (String side : new String[]{"right", "left"}) {
                now.bone(side + "_arm").rotation[0] += 50 * much;
                now.bone(side + "_fore").rotation[0] += 30 * much;
            }
        }

        /** 비틀거리며 머리부터 나비로 흩어지고, 내려온 나비 떼가 뭉쳐 각성한 몸이 된다. */
        private void rebirth(float time) {
            float open = ChlorisCue.HUSK_OPEN / 20F, born = ChlorisCue.REBORN / 20F;
            fromTop = time < open;
            if (fromTop) {
                gone = (float) ChlorisCue.ease(0.25, 1.55, time);
                now.play("guard_break", 3.1F + time * 0.6F, false, 1);
                now.bone("fig").position[1] -= 3 * gone;
                return;
            }
            gone = 1 - (float) ChlorisCue.ease(open + 0.15, born + 0.15, time);
            raise(ChlorisCue.ease(born - 0.1, born + 0.25, time) * (1 - ChlorisCue.ease(5.2, 5.95, time)));
            now.bone("fig").position[1] += (float) (28 * ChlorisCue.ease(born - 0.1, born + 0.3, time) * (1 - ChlorisCue.ease(5, 5.95, time)));
        }

        /** 나비로 흩어졌다가 옮겨 간 자리에서 다시 뭉치고, 잠깐 비틀거린다. */
        private void shift(float time) {
            float moved = ChlorisCue.SHIFT_MOVE / 20F, back = ChlorisCue.SHIFT_BACK / 20F;
            fromTop = false;
            gone = time < moved ? Math.max(0.001F, (float) ChlorisCue.ease(0, 0.42, time)) : 1 - (float) ChlorisCue.ease(moved, back + 0.1, time);
            if (time < moved) {
                double bent = ChlorisCue.ease(0, 0.2, time);
                now.bone("body").rotation[0] -= (float) (16 * bent);
                raise(bent * 0.8);
                return;
            }
            now.play("guard_break", 2.9F + Math.max(0, time - back) * 0.7F, false, (float) (ChlorisCue.ease(back, back + 0.2, time) * (1 - ChlorisCue.ease(back + 0.75, back + 1, time))));
        }

        /** 무릎을 꿇고 두 팔을 벌린 채 하늘을 보다가, 머리부터 나비가 되어 올라간다. */
        private void fall(float time) {
            double kneels = ChlorisCue.ease(0.1, 0.9, time), opens = ChlorisCue.ease(1, ChlorisCue.LAST_FALL, time);
            fromTop = true;
            gone = time < ChlorisCue.LAST_FALL ? 0 : Math.max(0.001F, (float) ChlorisCue.ease(ChlorisCue.LAST_FALL, ChlorisCue.LAST_DAY + 0.1, time));
            now.play("guard_break", 2.7F + Math.min(2.2F, time * 0.9F), false, (float) (kneels * (1 - 0.8 * opens)));
            now.bone("fig").position[1] -= (float) (7 * kneels);
            now.bone("head").rotation[0] -= (float) (24 * opens);
            for (String side : new String[]{"right", "left"}) {
                reach(now.bone(side + "_arm"), opens, 34, side.equals("right") ? 34 : -34);
                reach(now.bone(side + "_fore"), opens, 22, 0);
            }
        }

        /** 손바닥의 재를 불고, 떠올라 꽃이 다 터질 때까지 하늘로 두 팔을 들고 있다. */
        private void summon(float time) {
            if (time < 1.9F) now.play("throw", time * 0.85F, false, (float) (ChlorisCue.ease(0, 0.3, time) * (1 - ChlorisCue.ease(1.5, 1.9, time))));
            raise(ChlorisCue.ease(1.9, 2.6, time) * (1 + 0.03 * Math.sin(time * 1.6)));
            now.bone("fig").position[1] += (float) (20 * ChlorisCue.ease(2, 3.5, time));
        }

        /** 두 팔을 높이 든다. */
        private void raise(double much) {
            for (String side : new String[]{"right", "left"}) {
                int way = side.equals("right") ? 1 : -1;
                reach(now.bone(side + "_arm"), much, 10, 128 * way);
                reach(now.bone(side + "_fore"), much, 8, 16 * way);
            }
            now.bone("head").rotation[0] -= (float) (10 * much);
        }

        /** 몸을 숙여 미끄러지듯 달리다가 멈춰 서서 불씨를 던진다. */
        private void dart(float time) {
            float leg = ChlorisCue.DART_LEG / 20F, move = ChlorisCue.DART_MOVE / 20F, now = time % leg;
            double run = ChlorisCue.ease(0, 0.12, now) * (1 - ChlorisCue.ease(move - 0.1, move + 0.08, now));
            if (now > move) this.now.play("throw", (now - move) * 2 + 0.5F, false, 1 - (float) ChlorisCue.ease(leg - 0.12, leg, now));
            this.now.bone("fig").rotation[0] -= (float) (30 * run);
            this.now.bone("fig").position[1] += (float) (3 * run);
            this.now.bone("head").rotation[0] += (float) (18 * run);
            for (String side : new String[]{"right", "left"}) reach(this.now.bone(side + "_arm"), run, -62, side.equals("right") ? 26 : -26);
            for (int i = 0; i < ROOTS; i++) this.now.bone("root" + i).rotation[0] += (float) ((10 * Math.sin(time * 26 + i * 2.1) - 20) * run);
        }

        /** 드레스를 두르고 한 바퀴 돈다. 살짝 뒤로 감았다가 두 팔을 들고 떠오르며 돌고, 조금 지나쳤다가 돌아온다. */
        private void twirl(HardChloris chloris, float partial) {
            float changed = Gown.changed(chloris, partial), time = Gown.twirl(chloris, partial);
            if (chloris.isGowned() ? changed > 0.4F : changed < 0.3F) now.bone("skirt").scale[0] = 0;
            // 두를 때는 두 팔을 들어 꽃잎이 허리에 감기게 한다.
            if (chloris.isGowned() && changed < ChlorisCue.GOWN_WEAR) raise(ChlorisCue.ease(0, 0.25, changed) * (1 - ChlorisCue.ease(0.6, 1.2, changed)));
            if (time < 0) return;
            double raised = ChlorisCue.ease(0.05, 0.35, time) * (1 - ChlorisCue.ease(1, 1.5, time));
            now.bone("fig").rotation[1] -= (float) Math.toDegrees(ChlorisCue.twirlTurn(time));
            now.bone("fig").position[1] += (float) ChlorisCue.twirlRise(time);
            now.bone("head").rotation[0] -= (float) (7 * raised);
            now.bone("head").rotation[2] += (float) (9 * raised);
            for (String side : new String[]{"right", "left"}) {
                boolean right = side.equals("right");
                reach(now.bone(side + "_arm"), raised, 14, right ? 148 : -96);
                reach(now.bone(side + "_fore"), raised, right ? 34 : 12, 0);
            }
        }

        /** 두 팔을 벌리고 낮게 뜬 채 빠르게 돈다. 처음에는 반대로 감았다가 돌기 시작한다. */
        private void spin(float time) {
            float from = ChlorisCue.GUST_AT / 20F, to = from + ChlorisCue.GUST_TICKS / 20F;
            double open = ChlorisCue.ease(0.1, from, time) * (1 - ChlorisCue.ease(to, to + 0.6, time)), turning = ChlorisCue.ease(from - 0.25, to + 0.5, time);
            now.bone("fig").rotation[1] -= (float) (360 * GUST_TURNS * turning - 40 * ChlorisCue.ease(0, 0.4, time) * (1 - ChlorisCue.ease(0.4, 0.8, time)));
            now.bone("fig").position[1] += (float) (7 * open);
            now.bone("head").rotation[0] += (float) (12 * open);
            for (String side : new String[]{"right", "left"}) {
                boolean right = side.equals("right");
                reach(now.bone(side + "_arm"), open, -8, right ? 82 : -82);
                reach(now.bone(side + "_fore"), open, -14, right ? 12 : -12);
            }
            for (int i = 0; i < ROOTS; i++) now.bone("root" + i).rotation[0] += (float) (26 * open);
        }

        /** 몸을 낮추고 뿌리로 땅을 긁다가, 앞으로 숙인 채 내달린다. */
        private void scratch(float time) {
            float from = ChlorisCue.BURN_AT / 20F;
            double low = ChlorisCue.ease(0, 0.3, time) * (1 - ChlorisCue.ease(from + 0.5, from + 1, time)), run = ChlorisCue.ease(from - 0.1, from + 0.1, time) * (1 - ChlorisCue.ease(from + 0.5, from + 0.9, time));
            now.bone("fig").rotation[0] -= (float) (16 * low + 24 * run);
            now.bone("fig").position[1] -= (float) (4 * low);
            now.bone("head").rotation[0] += (float) (14 * low + 14 * run);
            for (String side : new String[]{"right", "left"}) reach(now.bone(side + "_arm"), low, (float) (-46 - 20 * run), side.equals("right") ? 34 : -34);
            for (int i = 0; i < ROOTS; i++) {
                double claw = Math.sin(time * 22 + i * 2.1) * low;
                for (int joint = 1; joint <= JOINTS; joint++) now.bone("root" + i + (joint == 1 ? "" : "_" + joint)).rotation[0] += (float) (claw * (joint == 1 ? 9 : 7));
            }
        }

        /** 뼈를 원래 기울기에 상관없이 그 각도 쪽으로 당긴다. */
        private static void reach(BoneModel.Bone bone, double weight, float x, float z) {
            bone.rotation[0] = (float) Mth.lerp(weight, bone.rotation[0], x - bone.rest(0));
            bone.rotation[1] = (float) Mth.lerp(weight, bone.rotation[1], -bone.rest(1));
            bone.rotation[2] = (float) Mth.lerp(weight, bone.rotation[2], z - bone.rest(2));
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
            float up = (chloris.action() == Chloris.Action.SKY ? 150 : chloris.isTakingOff() ? 20 : 12) + 130 * lean;
            float side = chloris.isTakingOff() ? 50 : 28;
            if (chloris.action() == Chloris.Action.VOLLEY) aim(actionTime(chloris, partial), air);
            for (String name : new String[]{"right", "left"}) {
                BoneModel.Bone arm = now.bone(name + "_arm");
                arm.rotation[0] += up * air;
                arm.rotation[2] += (name.equals("right") ? side : -side) * air * (1 - lean);
            }
        }

        /** 두 팔을 들어 겨누다가 앞으로 뻗어 날린다. */
        private void aim(float time, float weight) {
            double ready = ChlorisCue.ease(0, 0.5, time) * (1 - ChlorisCue.ease(1.2, 1.7, time)) * weight, thrown = ChlorisCue.ease(0.8, 1, time) * ready;
            now.bone("body").rotation[0] -= (float) (8 * thrown);
            for (String side : new String[]{"right", "left"}) {
                now.bone(side + "_arm").rotation[0] += (float) (120 * ready - 60 * thrown);
                now.bone(side + "_arm").rotation[2] += (float) ((side.equals("right") ? 14 : -14) * ready);
            }
        }

        /** 뜯긴 꽃잎은 바깥으로 젖혀지며 떨어진다. */
        private void tearPetals(Chloris chloris, float partial) {
            if (chloris.isWithered() && !chloris.isAshen()) {
                // 시든 몸은 따로 그리는 장미 봉오리가 감싼다.
                for (int i = 0; i < BUDS; i++) now.bone("bud" + i).scale[0] = 0;
                return;
            }
            // 화난 몸의 꽃잎은 따로 그린다.
            for (int i = 0; i < BUDS && now == calm(chloris); i++) if (chloris.isTorn(i)) tear(now.bone("bud" + i), chloris, i, partial);
        }

        private static void tear(BoneModel.Bone petal, Chloris chloris, int index, float partial) {
            float part = Mth.clamp((chloris.tickCount - chloris.tornAt(index) + partial) / TEAR_TICKS, 0, 1);
            petal.rotation[0] -= 62 * part;
            petal.rotation[2] += 20 * part;
            Arrays.fill(petal.scale, part < 0.5F ? 1 : 2 - 2 * part);
        }

        private BoneModel calm(Chloris chloris) {
            return moods[form(chloris)][0];
        }
    }

    /** 화난 몸을 감싸는 꽃잎. 평소 모델의 꽃잎 다섯 장을 돌려 가며 여섯 장이나 여덟 장을 두른다. */
    private static final class Buds extends RenderLayer<Chloris, Model> {
        private Buds(ChlorisRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            BoneModel now = getParentModel().now, calm = getParentModel().calm(chloris);
            boolean closes = switch (chloris.action()) {
                case GUARD, BURST, WRAP, UNFOLD -> true;
                default -> false;
            };
            boolean warps = chloris.action() == Chloris.Action.WARP;
            if (now == calm || !closes && !warps || chloris.isInvisible() || chloris.isWithered() && !chloris.isAshen()) return;
            VertexConsumer skin = buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(skin(chloris))));
            int petals = closes ? chloris.petals() : Model.BUDS, overlay = LivingEntityRenderer.getOverlayCoords(chloris, 0);
            for (int i = 0; i < petals; i++) {
                int drawn = i % Model.BUDS;
                calm.mirror(now);
                if (closes && chloris.isTorn(i)) Model.tear(calm.bone("bud" + drawn), chloris, i, partial);
                calm.renderBone("bud" + drawn, 360F * i / petals - 360F * drawn / Model.BUDS, pose, skin, light, overlay);
            }
        }
    }

    /** 날아오를 때 등에서 펼쳐지는 큰 나비 날개. 몸의 뼈를 따라 움직인다. */
    private static final class Wings extends RenderLayer<Chloris, Model> {
        private static final float SIZE = 1.25F;
        private static final String[] SIDES = {"r", "l"};
        private static final String[] PAIRS = {"up", "low"};

        private Wings(ChlorisRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            float spread = chloris.spread(partial);
            // 광폭화한 모델에는 날개가 달려 있다.
            if (spread < 0.05F || chloris.isInvisible() || isRaging(chloris)) return;
            String name = chloris.isWithered() ? "chloris_dark_wings" : "chloris_wings", skin = chloris.isAshen() ? "chloris_ash_wings" : name;
            BoneModel wings = Models.get(name);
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
            boolean simple = getParentModel().simple;
            BoneModel.simplify(simple ? WING_BOXES : BoneModel.EVERY);
            wings.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(skin))), light, LivingEntityRenderer.getOverlayCoords(chloris, 0), 1, 1, 1, 1);
            if (!simple) wings.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(skin + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            BoneModel.simplify(BoneModel.EVERY);
            pose.popPose();
        }
    }

    /** 거꾸로 핀 꽃 모양의 드레스. 봉오리가 뒤집히며 입혀지고, 치맛단의 꽃이 1초에 한 송이씩 진다. */
    private static final class Gown extends RenderLayer<Chloris, Model> {
        private Gown(ChlorisRenderer parent) {
            super(parent);
        }

        /** 드레스를 입거나 벗은 뒤의 초 */
        static float changed(HardChloris chloris, float partial) {
            return (chloris.tickCount - chloris.gownChanged() + partial) / 20;
        }

        /** 돌기 시작한 뒤의 초. 돌고 있지 않으면 -1 */
        static float twirl(HardChloris chloris, float partial) {
            float age = chloris.tickCount - chloris.twirlStart() + partial;
            return age >= 0 && age < ChlorisCue.TWIRL_TICKS ? age / 20 : -1;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (!(chloris instanceof HardChloris hard) || chloris.isInvisible() || chloris.isAshen()) return;
            float changed = changed(hard, partial), time = twirl(hard, partial);
            String name = Flora.name(chloris.isWithered() ? "gown_thorn" : "gown_peony");
            BoneModel gown = Models.get(name);
            boolean on = hard.isGowned();
            if (!on && changed >= gown.length("off")) return;
            gown.reset();
            if (!on) gown.play("off", changed, false, 1);
            else if (time >= 0) gown.play("twirl", time, false, 1);
            else if (changed < ChlorisCue.GOWN_WEAR) gown.play("wear", changed, false, 1);
            else gown.play("idle", age / 20, true, 1);
            int spent = on ? ChlorisCue.gownSpent(changed) : ChlorisCue.GOWN_BUDS;
            for (int i = 0; i < spent; i++) gown.bone("t" + i).scale[0] = 0;
            pose.pushPose();
            getParentModel().now.follow("body", pose);
            BoneModel.simplify(getParentModel().simple ? WING_BOXES : BoneModel.EVERY);
            gown.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture(name))), light, LivingEntityRenderer.getOverlayCoords(chloris, 0), 1, 1, 1, 1);
            gown.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(name + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            BoneModel.simplify(BoneModel.EVERY);
            pose.popPose();
        }
    }

    private static final class Glow extends RenderLayer<Chloris, Model> {
        private Glow(ChlorisRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Chloris chloris, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (!chloris.isInvisible() && !getParentModel().simple) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture(look(chloris) + "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }
}
