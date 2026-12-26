package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostage.Captor;
import levelzombies.hostage.Hostage.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 보스에게 잡힌 상인과 주민: 석상, 꽃봉오리와 꽃 인형, 하얀 두건 */
final class HostageRenderer extends FineRenderer<Hostage> {
    private static final float BLEND = 0.3F;
    private static final String[] POSES = {"fear_a", "fear_b", "fear_c"};
    private static final List<String> FACES = List.of("face_ok", "face_fear", "face_doll", "face_pray", "face_sleep", "face_joy");
    private static final List<String> FLOWERS = List.of("blossom", "vines", "right_arm_vine", "right_fore_vine", "right_leg_vine", "right_shin_vine", "left_arm_vine", "left_fore_vine", "left_leg_vine", "left_shin_vine");
    private static final List<String> HOODS = List.of("cowl", "mantle", "right_arm_wh", "right_fore_wh", "left_arm_wh", "left_fore_wh");
    /** 두건을 쓰면 가려지는 것 */
    private static final List<String> HATS = List.of("hood", "straw");
    /** 머리의 꽃과 두건이 떨어져 나가 사라지기까지 (초) */
    private static final float FLY = 2.6F;
    private static final double NEAR = 16;
    private static final double FAR = 26;
    /** 돌이 되는 선이 지나는 높이 (블록) */
    private static final float LINE_FROM = -0.2F;
    private static final float LINE_TO = 2.6F;

    private final BoneModel trader;
    private final BoneModel villager;
    private final BoneModel blossom;
    private final BoneModel cowl;
    private final BoneModel outer;
    private final BoneModel inner;
    private final BoneModel roots;
    private final Map<Hostage, Blend> blends = new WeakHashMap<>();
    /** 돌이 되는 중에 지금 그리는 쪽. 0이면 나누지 않는다. */
    private int half;

    HostageRenderer(EntityRendererProvider.Context context) {
        super(context, 0.4F);
        trader = new BoneModel(context.getResourceManager(), "captive_trader");
        villager = new BoneModel(context.getResourceManager(), "captive_villager");
        blossom = new BoneModel(context.getResourceManager(), "captive_trader", box -> box.equals("stem") || box.equals("pollen") || box.startsWith("pt") || box.matches("in\\d.*"));
        cowl = cowl(context);
        outer = new BoneModel(context.getResourceManager(), "chloris_bud", box -> box.startsWith("p0_"));
        inner = new BoneModel(context.getResourceManager(), "chloris_bud", box -> box.startsWith("p1_"));
        roots = new BoneModel(context.getResourceManager(), "chloris_bud", box -> !box.matches("p[01]_.*"));
    }

    /** 머리에 씌우기 전의 하얀 두건만 */
    static BoneModel cowl(EntityRendererProvider.Context context) {
        return new BoneModel(context.getResourceManager(), "captive_trader", box -> box.startsWith("cowl"));
    }

    private static float time(Hostage hostage, float partial) {
        return hostage.age() + partial;
    }

    private static float ramp(float from, float to, float x) {
        float k = Mth.clamp((x - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- 그림 ----

    @Override
    BoneModel model(Hostage hostage) {
        return hostage.isVillager() ? villager : trader;
    }

    private static int crack(Hostage hostage) {
        return Math.min(3, 1 + hostage.age() * 3 / State.CRACKING.ticks);
    }

    @Override
    String texture(Hostage hostage) {
        String name = hostage.isVillager() ? "captive_villager" : "captive_trader";
        if (!hostage.isStatue()) return name;
        return name + switch (hostage.state()) {
            case SEIZED -> half < 0 ? "_stone" : "";
            case CRACKING -> hostage.hits() > 0 ? "_chip" + Math.min(2, hostage.hits()) : "_crack" + crack(hostage);
            default -> "_stone";
        };
    }

    @Override
    String glow(Hostage hostage) {
        if (!hostage.isStatue()) return texture(hostage) + "_glow";
        return hostage.state() == State.CRACKING && hostage.hits() == 0 ? texture(hostage) + "_glow" : null;
    }

    /** 꽃봉오리 안의 사람도 어두운 곳에서 비쳐 보인다. */
    @Override
    protected int getBlockLightLevel(Hostage hostage, net.minecraft.core.BlockPos place) {
        return Math.max(hostage.captor() == Captor.CHLORIS ? 10 : hostage.captor() == Captor.DAWN ? 9 : 5, super.getBlockLightLevel(hostage, place));
    }

    // ---- 동작 ----

    private static String clip(Hostage hostage, int age) {
        boolean moves = hostage.animationSpeed > 0.08F;
        return switch (hostage.state()) {
            case HELD -> switch (hostage.captor()) {
                case MEDUSA -> POSES[hostage.slot()];
                case CHLORIS -> "asleep";
                case DAWN -> "pray";
            };
            case SEIZED -> hostage.captor() == Captor.MEDUSA ? age < 2 ? "idle" : POSES[hostage.slot()] : age < Hostage.SHUT_AT - 8 ? "fear_a" : "asleep";
            case CRACKING -> POSES[hostage.slot()];
            case OPENING -> age < 22 ? "asleep" : "doll";
            case DOLL -> moves ? "doll_walk" : age < Hostage.HEAL_FROM ? "doll" : "doll_heal";
            case PRAYING -> "pray";
            case SPENT -> age < Hostage.WAKE_AT ? "faint" : "dizzy";
            case FOLLOWING -> moves ? "walk" : "idle";
            case WILTED -> age < 24 ? "dizzy" : "faint";
            case FREED -> age < 32 ? "dizzy" : age < 40 ? "idle" : age < 58 ? "bow" : age < 64 ? "idle" : age < 87 ? "throw" : "wave";
            case LEAVING -> "run";
            case LURE -> "idle";
        };
    }

    private static String face(Hostage hostage, int age) {
        return "face_" + switch (hostage.state()) {
            case HELD -> switch (hostage.captor()) {
                case MEDUSA -> "fear";
                case CHLORIS -> "sleep";
                case DAWN -> "pray";
            };
            case SEIZED -> hostage.captor() == Captor.CHLORIS && age > Hostage.SHUT_AT - 8 ? "sleep" : "fear";
            case CRACKING -> "fear";
            case OPENING -> age < 22 ? "sleep" : "doll";
            case DOLL -> "doll";
            case PRAYING, FOLLOWING -> "pray";
            case SPENT -> age < Hostage.WAKE_AT ? "sleep" : "ok";
            case WILTED -> "sleep";
            case FREED -> age < 32 ? "ok" : "joy";
            case LEAVING -> "joy";
            case LURE -> "ok";
        };
    }

    private static void show(BoneModel bones, List<String> names, boolean on) {
        if (on) return;
        for (String name : names) {
            BoneModel.Bone bone = bones.bone(name);
            if (bone != null) bone.scale[0] = bone.scale[1] = bone.scale[2] = 0;
        }
    }

    @Override
    void animate(Hostage hostage, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        State state = hostage.state();
        int ticks = hostage.age();
        float now = hostage.tickCount + partial, time = time(hostage, partial) / 20;
        String clip = clip(hostage, ticks);
        switch (clip) {
            case "walk", "doll_walk", "run" -> bones.play(clip, walk * 0.075F, true, 1);
            case "throw" -> bones.play(clip, time - 3.2F, false, 1);
            case "fear_a", "fear_b", "fear_c" -> bones.play(clip, 0, false, 1);
            default -> bones.play(clip, age / 20 + hostage.getId() % 7 * 0.37F, true, 1);
        }
        blends.computeIfAbsent(hostage, key -> new Blend()).apply(bones, clip, now, state == State.WILTED ? 0.6F : BLEND);
        boolean doll = state == State.DOLL || state == State.OPENING && ticks >= 22;
        boolean hooded = hostage.captor() == Captor.DAWN && (hostage.isBound() || state == State.HELD);
        String face = face(hostage, ticks);
        for (String name : FACES) show(bones, List.of(name), name.equals(face));
        show(bones, FLOWERS, doll);
        show(bones, HOODS, hooded);
        show(bones, HATS, !hooded);
        // 시간이 다 되어 가면 머리의 꽃이 시든다.
        if (state != State.DOLL) return;
        float wilt = 1 - 0.45F * ramp(State.DOLL.ticks - 100, State.DOLL.ticks, ticks);
        BoneModel.Bone flower = bones.bone("blossom");
        for (int i = 0; i < 3; i++) flower.scale[i] *= wilt;
    }

    @Override
    protected void scale(Hostage hostage, PoseStack pose, float partial) {
        super.scale(hostage, pose, partial);
        float age = time(hostage, partial);
        // 깨지기 직전에는 돌이 떤다.
        float shake = hostage.state() == State.CRACKING ? ramp(200, 300, age) * 0.05F : 0;
        if (shake > 0) pose.translate(Mth.sin(age * 3.3F) * shake, 0, Mth.cos(age * 2.9F) * shake);
        // 커지는 꽃이 받쳐 올린다.
        if (hostage.state() == State.SEIZED && hostage.captor() == Captor.CHLORIS) pose.translate(0, -0.6F * Mth.sin(Mth.PI * Mth.clamp(age / 16, 0, 1)), 0);
    }

    // ---- 그리기 ----

    @Override
    public void render(Hostage hostage, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = time(hostage, partial);
        State state = hostage.state();
        shadowRadius = state == State.LURE ? 0 : 0.4F;
        if (state == State.SEIZED && hostage.captor() == Captor.MEDUSA) {
            float line = Mth.lerp(Mth.clamp((age - Hostage.STONE_FROM) / (Hostage.STONE_TO - Hostage.STONE_FROM), 0, 1), LINE_FROM, LINE_TO);
            for (half = 1; half >= -1; half -= 2) {
                boolean above = half > 0;
                super.render(hostage, yaw, partial, pose, type -> new Waterline(buffers.getBuffer(type), pose, line, above), light);
            }
            half = 0;
        } else if (state != State.LURE) super.render(hostage, yaw, partial, pose, buffers, light);
        if (hostage.isStatue() && state != State.SEIZED) rubble(hostage, pose, buffers, light);
        if (hostage.captor() == Captor.CHLORIS) bud(hostage, age, pose, buffers, light);
        if (state == State.FREED && age < FLY * 20) fly(hostage, age / 20, pose, buffers, light);
        double far = entityRenderDispatcher.distanceToSqr(hostage);
        if (far < FAR * FAR) speak(hostage, age, partial, far < NEAR * NEAR, pose, buffers);
    }

    /** 발치에 떨어진 돌 조각 */
    private static void rubble(Hostage hostage, PoseStack pose, MultiBufferSource buffers, int light) {
        for (int i = 0; i < 8; i++) {
            float angle = i * 2.4F + hostage.getId() % 10, far = 0.5F + 0.3F * (i * 7 % 5) / 5F, size = 0.1F + 0.12F * (i * 3 % 4) / 4F;
            pose.pushPose();
            pose.translate(Mth.sin(angle) * far, 0, Mth.cos(angle) * far);
            pose.mulPose(Vector3f.YP.rotation(angle));
            pose.scale(size, size * 0.8F, size);
            pose.translate(-0.5, 0, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock((i % 3 == 0 ? Blocks.COBBLESTONE : Blocks.ANDESITE).defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** 닫혀 있으면 안이 비치고, 벌어지면 꽃잎이 또렷해진다. */
    private void bud(Hostage hostage, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        float open = 0, size = 1, sink = 0;
        switch (hostage.state()) {
            case LURE -> {
                open = 1;
                size = 0.2F * ramp(0, 16, age);
            }
            case SEIZED -> {
                open = 1 - ramp(16, Hostage.SHUT_AT, age);
                size = Mth.lerp(ramp(0, Hostage.GROWN_AT, age), 0.2F, 1);
            }
            case HELD -> {
            }
            case OPENING -> open = ramp(0, State.OPENING.ticks, age);
            case DOLL -> {
                open = 1;
                sink = ramp(Hostage.STEP_OUT - 6, Hostage.STEP_OUT + 14, age);
            }
            default -> sink = 1;
        }
        if (sink >= 1) return;
        float breath = 1 + 0.018F * Mth.sin((hostage.tickCount + age % 1) * 0.12F + hostage.getId() * 2) * (1 - open), wide = size * breath * (1 - 0.6F * sink), tall = size / breath * (1 - 0.8F * sink);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(hostage.getId() * 47 % 360));
        pose.scale(-0.5F * wide, -0.5F * tall, 0.5F * wide);
        pose.translate(0, -1.5, 0);
        for (BoneModel part : new BoneModel[]{roots, inner, outer}) {
            part.reset();
            part.play("open", open * 0.999F, false, 1);
            float alpha = part == roots ? 1 : Mth.lerp(open, part == inner ? 0.2F : 0.4F, 1);
            part.render(pose, buffers.getBuffer(part == roots || open >= 1 ? RenderType.entityCutoutNoCull(MobModels.texture("chloris_bud")) : RenderType.entityTranslucent(MobModels.texture("chloris_bud"))),
                    light, OverlayTexture.NO_OVERLAY, 1, 1, 1, alpha);
        }
        roots.render(pose, buffers.getBuffer(RenderType.eyes(MobModels.texture("chloris_bud_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    /** 꺾인 꽃이나 벗겨진 두건이 포물선을 그리며 날아간다. */
    private void fly(Hostage hostage, float u, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel piece = hostage.captor() == Captor.CHLORIS ? blossom : hostage.captor() == Captor.DAWN ? cowl : null;
        if (piece == null) return;
        float q = Math.min(1, u / 1.1F), left = 1 - ramp(FLY - 0.6F, FLY, u);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - hostage.yBodyRot));
        pose.translate(1.6 * q, Math.max(0.2, 1.9 + 2 * q - 3.8 * q * q), -0.9 * q);
        drop(piece, pose, buffers, light, q * 280, left);
        pose.popPose();
    }

    /** 머리에 쓰는 것 하나를 pose의 자리에 가운데를 맞춰 그린다. */
    static void drop(BoneModel piece, PoseStack pose, MultiBufferSource buffers, int light, float turn, float size) {
        if (size <= 0.02F) return;
        pose.pushPose();
        pose.mulPose(Vector3f.XP.rotationDegrees(turn));
        pose.scale(-0.5F * size, -0.5F * size, 0.5F * size);
        pose.translate(0, 3.8 - 1.5, 0);
        piece.reset();
        piece.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MobModels.texture("captive_trader"))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
    }

    // ---- 글 ----

    private void speak(Hostage hostage, float age, float partial, boolean near, PoseStack pose, MultiBufferSource buffers) {
        State state = hostage.state();
        float left = 1 - age / Math.max(1, state.ticks);
        double up = 2.55;
        switch (state) {
            case CRACKING -> {
                String line = age < 100 ? "cracking" : age < 250 ? "break_now" : "too_late";
                caption(pose, buffers, up, line, age < 100 ? Caption.WHITE : age < 250 ? Caption.YELLOW : Caption.RED, left);
            }
            case DOLL -> caption(pose, buffers, up + 0.45, "pluck", Caption.YELLOW, left);
            case PRAYING -> caption(pose, buffers, up + 0.1, age < 50 ? "praying" : "push", age < 50 ? Caption.WHITE : Caption.YELLOW, left);
            case SEIZED -> {
                if (age < 20) caption(pose, buffers, up, "surprise", Caption.RED, -1);
                else if (hostage.captor() == Captor.CHLORIS && age > Hostage.SHUT_AT) caption(pose, buffers, up + 0.7, "shut", Caption.YELLOW, -1);
                else if (hostage.captor() == Captor.MEDUSA && age > Hostage.STONE_TO) caption(pose, buffers, up, "stoned", Caption.YELLOW, -1);
            }
            case SPENT -> {
                if (near && age > Hostage.WAKE_AT) Caption.say(pose, buffers, up, "talk.levelzombies.hostage.where", Caption.PAPER);
            }
            case WILTED -> caption(pose, buffers, 1.1, "wilted", Caption.WHITE, -1);
            case FREED -> {
                if (age > 32) caption(pose, buffers, age < 64 ? up : up + 0.4, age < 64 ? "thanks" : "gift", Caption.GREEN, -1);
            }
            case LURE -> {
                Entity guest = hostage.level.getEntity(hostage.guestId());
                if (guest == null || !near) return;
                Vec3 gap = guest.getPosition(partial).subtract(hostage.getPosition(partial));
                pose.pushPose();
                pose.translate(gap.x, gap.y, gap.z);
                Caption.say(pose, buffers, 2.5, "talk.levelzombies.hostage." + (gap.horizontalDistance() > 1.8 ? "pretty" : "smell"), Caption.PAPER);
                pose.popPose();
            }
            default -> {
            }
        }
    }

    private static void caption(PoseStack pose, MultiBufferSource buffers, double up, String line, int color, float left) {
        Caption.write(pose, buffers, up, "caption.levelzombies.hostage." + line, color, left);
    }
}
