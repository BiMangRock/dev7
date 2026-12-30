package levelzombies.client.myth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.child.ChildItems;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.Baked;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Detail;
import levelzombies.client.mob.Models;
import levelzombies.grove.RootHammer;
import levelzombies.client.scroll.ScrollGlint;
import levelzombies.myth.MedusaShield;
import levelzombies.myth.MythGear;
import levelzombies.relic.RelicItems;
import levelzombies.scroll.ScrollItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IItemRenderProperties;

import java.util.Map;

/** 손에 든 신화 아이템을 도안의 모델로 그린다. 창과 바닥에서는 평면 그림을 쓴다. */
public final class GearRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IItemRenderProperties PROPERTIES = new IItemRenderProperties() {
        @Override
        public BlockEntityWithoutLevelRenderer getItemStackRenderer() {
            return instance();
        }
    };

    /** 아이템마다의 자리. 각도는 도, 길이는 1/16블록. 유물의 도안은 두 배로 촘촘해서 scale로 줄인다. */
    private record Grip(float scale, float tilt, float drop, float firstScale, float firstTilt, float firstDrop, double[] tip) {
        private Grip(float tilt, float drop, float firstScale, float firstTilt, float firstDrop, double[] tip) {
            this(1, tilt, drop, firstScale, firstTilt, firstDrop, tip);
        }
    }

    private static final Grip CROWN = new Grip(0.42F, 80, 4, 0.15F, 12, 10, new double[]{0, 12, 0});
    private static final Grip MASK = new Grip(0.42F, 80, -10, 0.15F, 0, -4, new double[]{0, 20, -10});
    private static final Grip SOUL = new Grip(0.3F, 80, 0, 0.15F, 0, 0, new double[]{0, 20, 0});

    private static final Grip DAWN = new Grip(0.24F, 80, -40, 0.09F, 0, -44, new double[]{0, 44, 0});
    private static final Grip HEART = new Grip(0.5F, 80, 0, 0.18F, 0, -6, new double[]{0, 10, 0});
    private static final Grip SWORD = new Grip(0.5F, 35, 0, 0.24F, -8, 0, new double[]{0, 68, 0});

    private static final Grip POUCH = new Grip(0.25F, 80, -14, 0.085F, 0, -14, new double[]{0, 20, 0});
    private static final Grip SCROLL = new Grip(0.22F, 80, -40, 0.065F, 0, -30, new double[]{0, 60, 0});
    private static final Grip FLOWER = new Grip(0.24F, 80, -10, 0.07F, 0, -26, new double[]{0, 60, 0});
    private static final Grip SPROUT = new Grip(0.4F, 80, -10, 0.13F, 0, -14, new double[]{0, 28, 0});
    private static final Grip ASH = new Grip(0.3F, 80, -8, 0.1F, 0, -8, new double[]{0, 16, 0});

    private static final Map<String, Grip> GRIPS = Map.ofEntries(
            Map.entry("zeus_sword", new Grip(35, 0, 0.5F, -8, 0, new double[]{0, 34, 0})),
            Map.entry("zeus_sword_25", new Grip(35, 0, 0.44F, -8, 0, new double[]{0, 42, 0})),
            Map.entry("hades_scythe", new Grip(60, -4, 0.42F, -4, -7, new double[]{0, 22, -26})),
            Map.entry("hades_scythe_25", new Grip(60, -4, 0.42F, -4, -7, new double[]{0, 22, -26})),
            Map.entry("medusa_shield", new Grip(0, 0, 0.48F, 0, 4, new double[]{0, 0, -8})),
            Map.entry("medusa_shield_25", new Grip(0, 0, 0.48F, 0, 4, new double[]{0, 0, -8})),
            Map.entry("pan_sickle", new Grip(35, 0, 0.45F, -5, 2, new double[]{0, 22, -6})),
            Map.entry("persephone_staff", new Grip(65, -6, 0.42F, -4, -7, new double[]{0, 34, 0})),
            Map.entry("demeter_staff", new Grip(65, -6, 0.42F, -4, -7, new double[]{0, 34, 0})),
            Map.entry("dionysus_cup", new Grip(80, 0, 0.42F, 0, 2, new double[]{0, 10, 0})),
            Map.entry("crown_1", CROWN), Map.entry("crown_10", CROWN), Map.entry("crown_25", new Grip(0.42F, 80, 4, 0.12F, 12, 10, new double[]{0, 12, 0})), Map.entry("mask_1", MASK), Map.entry("mask_25", MASK),
            Map.entry("medusa_eye", new Grip(0.32F, 80, 0, 0.12F, 0, -4, new double[]{0, 30, -12})),
            Map.entry("flower_wings", new Grip(0.24F, 80, 0, 0.09F, 0, 0, new double[]{0, 16, 0})),
            Map.entry("dawn_wings_1", DAWN), Map.entry("dawn_wings_2", DAWN), Map.entry("dawn_wings_3", DAWN), Map.entry("dawn_wings_4", DAWN), Map.entry("dawn_wings_5", DAWN),
            Map.entry("six_candles", new Grip(0.5F, 80, 0, 0.17F, 6, -6, new double[]{0, 30, 0})),
            Map.entry("red_heart_0", HEART), Map.entry("red_heart_1", HEART), Map.entry("red_heart_2", HEART), Map.entry("red_heart_3", HEART),
            Map.entry("cracked_sword_0", SWORD), Map.entry("cracked_sword_1", SWORD), Map.entry("cracked_sword_2", SWORD), Map.entry("cracked_sword_3", SWORD),
            Map.entry("grove/staff_spring", new Grip(0.18F, 65, 24, 0.06F, -4, 0, new double[]{0, 60, 0})),
            Map.entry("grove/staff_wilt", new Grip(0.18F, 65, 24, 0.06F, -4, 0, new double[]{0, 60, 0})),
            Map.entry("grove/pouch_sleep", POUCH), Map.entry("grove/pouch_sneeze", POUCH), Map.entry("grove/pouch_spark", POUCH),
            Map.entry("grove/hammer", new Grip(0.19F, 65, 20, 0.06F, -4, 0, new double[]{0, 48, 0})),
            Map.entry("scroll_ash", ASH), Map.entry("flower_blood", FLOWER), Map.entry("flower_mercy", FLOWER),
            Map.entry("child_tot", SPROUT), Map.entry("child_totfire", SPROUT), Map.entry("child_flower_left", new Grip(0.16F, 80, -8, 0.055F, 0, -44, new double[]{0, 60, 0})), Map.entry("child_scroll_memory", SCROLL),
            Map.entry("boss_token", new Grip(0.26F, 80, -4, 0.13F, 0, 0, new double[]{0, 16, 0})),
            Map.entry("soul_healer", SOUL), Map.entry("soul_killer", SOUL), Map.entry("soul_trident", SOUL), Map.entry("soul_horse", SOUL), Map.entry("soul_chief", SOUL));

    private static final float WORN = 0.5F;

    private static GearRenderer instance;

    private GearRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static GearRenderer instance() {
        if (instance == null) instance = new GearRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        String name = MythGear.modelName(stack);
        if (type == TransformType.HEAD) {
            wear(name, stack, pose, buffers, light);
            return;
        }
        Grip grip = stack.getItem() instanceof ScrollItem ? SCROLL : GRIPS.get(name);
        boolean left = type == TransformType.FIRST_PERSON_LEFT_HAND || type == TransformType.THIRD_PERSON_LEFT_HAND;
        boolean first = type == TransformType.FIRST_PERSON_LEFT_HAND || type == TransformType.FIRST_PERSON_RIGHT_HAND;
        boolean shield = stack.getItem() instanceof MedusaShield;
        boolean using = Held.holder != null && Held.holder.isUsingItem() && Held.holder.getUseItem() == stack;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (first) {
            if (shield) placeFirstShield(pose, left, using);
            else pose.mulPose(Vector3f.XP.rotationDegrees(grip.firstTilt));
            // 유물은 얼굴이 보이게 나를 향해 든다. 쓰는 동안에는 앞을 본다.
            if (!MythGear.isForged(stack)) {
                pose.translate(0, 0.2, 0);
                if (!using) pose.mulPose(Vector3f.YP.rotationDegrees(left ? 215 : 145));
            }
            // 초롱꽃이 달린 고리는 옆에서 봐야 보인다.
            if (name.equals("grove/staff_spring")) pose.mulPose(Vector3f.YP.rotationDegrees(left ? -70 : 70));
            pose.scale(grip.firstScale, grip.firstScale, grip.firstScale);
            pose.translate(0, grip.firstDrop / 16, 0);
        } else if (shield) {
            placeShield(pose, left, using);
        } else {
            // 가만히 들면 날이 앞으로 눕지 않고 비스듬히 선다.
            pose.mulPose(Vector3f.XP.rotationDegrees(grip.tilt));
            pose.scale(grip.scale, grip.scale, grip.scale);
            pose.translate(0, grip.drop / 16, 0);
        }
        Held.remember(pose, first, grip.tip);
        BoneModel model = Models.get(name);
        model.reset();
        animate(model, stack, using);
        // 숲의 무기는 조각이 많아 굳혀 둔 모양으로 그린다.
        if (name.startsWith("grove/")) drawGrove(name, stack, pose, buffers, light, overlay);
        else Models.render(name, stack.is(ChildItems.FLOWER_LEFT.get()) ? ChildItems.skinOf(stack) : name, pose, ScrollGlint.cover(stack, buffers), light);
        pose.popPose();
    }

    private static void drawGrove(String name, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int step = Held.holder == null || Held.holder == Minecraft.getInstance().player ? 0 : Detail.step(Held.holder, Math.sqrt(Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(Held.holder)), Baked.AWAY);
        if (stack.getItem() instanceof RootHammer) Baked.showStage(Models.get(name), RootHammer.stage(stack));
        Baked.get(name).draw(pose, buffers, light, overlay, step);
    }

    /** 머리에 쓴 왕관과 가면. 게임은 머리의 가운데에 0.625배로 놓아 준다. */
    private static void wear(String name, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(1.6F, 1.6F, 1.6F);
        // 왕관의 원점은 머리 꼭대기, 가면의 원점은 목이다.
        pose.translate(0, stack.is(RelicItems.CROWN.get()) ? 0.25 : -0.25, 0);
        pose.scale(WORN, WORN, WORN);
        BoneModel model = Models.get(name);
        model.reset();
        animate(model, stack, false);
        Models.render(name, pose, ScrollGlint.cover(stack, buffers), light);
        pose.popPose();
    }

    private static void animate(BoneModel model, ItemStack stack, boolean using) {
        float now = (float) (EffectScreen.now() % 3600);
        // 두루마리와 꽃은 활짝 연 채로 흔들린다.
        if (model.has("open")) {
            model.play("open", 1, false, 1);
            model.add("idle", now, true, 1);
            return;
        }
        var level = Minecraft.getInstance().level;
        boolean gazing = level != null && stack.getItem() instanceof MedusaShield && MedusaShield.isGazing(stack, level);
        // 가면은 가끔 낄낄 웃는다.
        String clip = gazing && model.has("opened") ? "opened" : using && model.has("gaze") ? "gaze" : now % 9 > 7.4F && model.has("laugh") ? "laugh" : model.has("loop") ? "loop" : "idle";
        if (model.has(clip)) model.play(clip, now, true, 1);
    }

    /** 평소에는 팔 바깥쪽을, 막을 때는 앞을 본다. */
    private static void placeShield(PoseStack pose, boolean left, boolean using) {
        int side = left ? -1 : 1;
        if (using) {
            pose.translate(-side * 0.1, 0.25, 0.05);
            pose.mulPose(Vector3f.XP.rotationDegrees(40));
            pose.mulPose(Vector3f.YP.rotationDegrees(-side * 25));
        } else {
            pose.translate(side * 0.12, 0, 0.2);
            pose.mulPose(Vector3f.YP.rotationDegrees(-side * 90));
            pose.mulPose(Vector3f.ZP.rotationDegrees(side * 90));
        }
    }

    private static void placeFirstShield(PoseStack pose, boolean left, boolean using) {
        int side = left ? -1 : 1;
        if (using) {
            pose.translate(-side * 0.3, -0.05, 0.05);
            pose.mulPose(Vector3f.YP.rotationDegrees(side * 12));
        } else {
            pose.translate(side * 0.02, -0.05, 0);
            pose.mulPose(Vector3f.YP.rotationDegrees(side * 28));
        }
    }
}
