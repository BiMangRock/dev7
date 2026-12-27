package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.HeadLabel;
import levelzombies.grove.Beast;
import levelzombies.grove.BeastKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

/** 숲의 신수. 나아간 만큼 걸음을 옮기고, 목과 머리와 몸을 나눠 돌려 상대를 바라본다. */
public final class BeastRenderer extends EntityRenderer<Beast> {
    /**
     * 신수마다의 생김새.
     *
     * @param size  모델의 크기
     * @param hover 떠 있는 높이 (블록)
     * @param top   체력바의 높이 (블록)
     * @param head  머리가 도는 한계 (도)
     * @param body  머리가 다 못 돌아갈 때 몸이 도는 한계
     * @param nod   위아래로 보는 한계
     * @param gazes 바라볼 때 도는 뼈
     */
    private record Look(float size, float hover, float top, float head, float body, float nod, String gazes) {
    }

    private static final Look[] LOOKS = {
            new Look(0.21F, 0, 3.9F, 96, 30, 38, "head"), new Look(0.2F, 0.75F, 2.25F, 0, 180, 26, "b2"),
            new Look(0.2375F, 0, 2, 76, 46, 26, "head"), new Look(0.225F, 0.5F, 1.75F, 0, 22, 8, "s0"),
            new Look(0.2375F, 0, 3.1F, 58, 14, 26, "head"), new Look(0.215F, 0, 2.9F, 92, 28, 34, "head"),
            new Look(0.2F, 0.6F, 2.5F, 118, 58, 40, "head"), new Look(0.2F, 0, 3.1F, 80, 26, 36, "head")};

    private static final Pattern LEGS = Pattern.compile("(fr|br|fl|bl)k?|b");
    /** 목이 나눠 도는 몫과, 동작의 끄덕임을 시선에 맞추는 몫 */
    private static final float NECK = 0.45F, NODS = 0.6F;
    /** 고개를 돌리는 빠르기. 처음엔 빠르고 다가갈수록 느려진다. */
    private static final float TURN_RATE = 11, TURN_MOST = 750;
    private static final double STILL = 0.5, RUN = 2.4;
    /** 부엉이가 적 위를 날 때 더 오르는 높이 */
    private static final float SOAR = 2.1F;
    private static final double LABEL_RANGE = 24;
    private static final float BLEND = 0.18F;

    /** 신수 하나의 지금까지의 움직임 */
    private static final class Mood {
        private final Blend blend = new Blend();
        private float seen = -1000;
        private double speed;
        private float walked;
        /** 바라보는 쪽: 세계의 가로 각도, 몸에서 잰 각도, 위아래, 바라보는 정도 */
        private float world;
        private float yaw;
        private float pitch;
        private float gaze;
        private float fan;
        private float soar;
    }

    private final Map<Beast, Mood> moods = new WeakHashMap<>();

    public BeastRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Beast beast) {
        return MobModels.texture(model(beast.kind()));
    }

    private static String model(BeastKind kind) {
        return "grove/" + kind.id();
    }

    @Override
    public void render(Beast beast, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BeastKind kind = beast.kind();
        Look look = LOOKS[kind.ordinal()];
        Mood mood = moods.computeIfAbsent(beast, key -> new Mood());
        float now = beast.tickCount + partial, gap = Mth.clamp((now - mood.seen) / 20, 0, 0.25F);
        boolean fresh = now - mood.seen > 5 || now < mood.seen;
        mood.seen = now;
        double speed = Math.hypot(beast.getX() - beast.xo, beast.getZ() - beast.zo) * 20;
        mood.speed = fresh ? speed : Mth.lerp(1 - Math.exp(-14 * gap), mood.speed, speed);
        float death = beast.deathTime > 0 ? (beast.deathTime + partial) / 20 : 0;
        float shown = shown(beast, partial) * (1 - 0.96F * ramp(1, 1.55F, death));
        shadowRadius = shown < 0.4F ? 0 : beast.getBbWidth() * 0.45F;
        if (shown < 0.03F) return;

        Baked model = Baked.get(model(kind));
        BoneModel bones = model.bones;
        bones.reset();
        String doing = animate(beast, bones, mood, now, partial, gap);
        mood.blend.apply(bones, doing, now, BLEND);
        mood.soar += (((kind == BeastKind.OWL && beast.doing() == Beast.Act.GLIDE) ? 1 : 0) - mood.soar) * (fresh ? 1 : 1 - (float) Math.exp(-7 * gap));
        float tip = ramp(0.15F, 0.7F, death), hover = look.hover * (1 - tip) + SOAR * mood.soar;
        if (look.hover > 0) hover += 0.12F * Mth.sin(now * 0.07F + beast.getId()) * (1 - tip);
        if (beast.doing() == Beast.Act.ARRIVE) hover += 0.8F * Mth.sin(Mth.clamp((now - beast.actStart()) / 11, 0, 1) * Mth.PI);
        float turned = Mth.rotLerp(partial, beast.yBodyRotO, beast.yBodyRot);
        if (death <= 0) turned += gaze(beast, look, bones, mood, turned, hover, partial, fresh, gap);
        boolean near = entityRenderDispatcher.distanceToSqr(beast) < LABEL_RANGE * LABEL_RANGE;

        pose.pushPose();
        pose.translate(0, hover, 0);
        pose.mulPose(Vector3f.YP.rotationDegrees(180 - turned));
        pose.mulPose(Vector3f.ZP.rotation(1.25F * tip));
        // 헤엄치는 잉어는 도는 쪽으로 기운다.
        if (kind == BeastKind.KOI) pose.mulPose(Vector3f.ZP.rotationDegrees(Mth.clamp(Mth.wrapDegrees(beast.yBodyRot - beast.yBodyRotO) * 2, -16, 16)));
        float size = look.size * shown;
        pose.scale(size, size, size);
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(beast.hurtTime > 0));
        model.draw(pose, buffers, light, overlay, Detail.step(beast, Math.sqrt(entityRenderDispatcher.distanceToSqr(beast)), Baked.AWAY));
        pose.popPose();

        if (near && death < 0.8F && shown > 0.9F && Minecraft.renderNames()) label(beast, look.top + hover - look.hover, pose, buffers);
        super.render(beast, yaw, partial, pose, buffers, light);
    }

    /** 이름은 쳐다볼 때만 보인다. */
    @Override
    protected boolean shouldShowName(Beast beast) {
        return beast == entityRenderDispatcher.crosshairPickEntity && beast.isAlive() && Minecraft.renderNames();
    }

    private void label(Beast beast, float height, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0, height, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(-0.016F, -0.016F, 0.016F);
        HeadLabel.drawBar(pose.last().pose(), beast, 0, 0xFF0C5C66, 0xFF22C9BA, 0xFFB8FFF2);
        pose.popPose();
    }

    private static float ramp(float from, float to, float now) {
        float part = Mth.clamp((now - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** 순간이동할 때 작아졌다가 커진다. */
    private static float shown(Beast beast, float partial) {
        float age = (beast.tickCount - beast.actStart() + partial) / 20;
        return switch (beast.doing()) {
            case LEAVE -> 1 - 0.98F * ramp(0, 0.35F, age);
            case ARRIVE -> Math.max(0.02F, ramp(0, 0.35F, age));
            default -> 1;
        };
    }

    // ---- 동작 ----

    /** 자세를 잡고 어떤 동작인지 돌려준다. 이름이 바뀌면 앞 자세에서 이어 간다. */
    private static String animate(Beast beast, BoneModel bones, Mood mood, float now, float partial, float gap) {
        BeastKind kind = beast.kind();
        Beast.Act act = beast.doing();
        float age = (beast.tickCount - beast.actStart() + partial) / 20, idle = now / 20 + beast.getId() % 7;
        boolean moving = mood.speed > STILL, bounds = (kind == BeastKind.DEER || kind == BeastKind.FOX) && mood.speed > RUN;
        String gait = !moving ? "idle" : bounds ? "run" : "walk";
        // 빨리 가면 걸음도 빨라진다.
        mood.walked += gap * (float) Mth.clamp(mood.speed / (bounds ? 3.6 : kind == BeastKind.TURTLE ? 1.6 : 2.2), 0.7, 1.7);
        float step = moving ? mood.walked : idle;
        switch (act) {
            case TAUNT -> {
                bones.play("taunt", age, false, 1);
                return "taunt" + beast.turn();
            }
            case SHOOT -> {
                bones.play("act", age, false, 1);
                return "act" + beast.turn();
            }
            case HOP -> {
                // 뛰어오른 때부터 내려앉을 때까지를 동작의 떠 있는 부분에 맞춘다.
                bones.play("walk", 0.14F + age * 0.8F, false, 1);
                return "hop" + beast.turn();
            }
            case BIG_HOP -> {
                bones.play("act", 0.19F + age * 0.82F, false, 1);
                return "act" + beast.turn();
            }
            case LEAP -> {
                bones.play("run", 0.56F * Mth.lerp(Mth.clamp(age / 0.75F, 0, 1), 0.22F, 0.84F), false, 1);
                return "leap" + beast.turn();
            }
            case GLIDE -> {
                bones.play("walk", age * 1.2F, true, 1);
                return "glide";
            }
            case GUARD -> {
                bones.play(gait, step, true, 1);
                over(bones, "act", age);
                return "guard" + gait;
            }
            default -> {
            }
        }
        if (kind != BeastKind.PEACOCK) {
            bones.play(gait, step, true, 1);
            return gait;
        }
        // 싸우는 동안에는 꼬리를 펴고 춤추듯 걷는다.
        boolean open = act == Beast.Act.VOLLEY || beast.watched() != null && !(beast.watched() instanceof net.minecraft.world.entity.player.Player);
        mood.fan += ((open ? 1 : 0) - mood.fan) * (1 - (float) Math.exp(-6 * gap));
        String clip = !open ? gait : moving ? "strut" : "fan";
        bones.play(clip, step, true, 1);
        if (open && bones.hasBone("fan")) for (int axis = 0; axis < 3; axis++) bones.bone("fan").scale[axis] *= Mth.lerp(mood.fan, 0.35F, 1);
        return clip;
    }

    /** 다리는 그대로 걷고 윗몸만 그 동작을 한다. */
    private static void over(BoneModel bones, String clip, float time) {
        Map<BoneModel.Bone, float[][]> legs = new HashMap<>();
        bones.bones().forEach((name, bone) -> {
            if (LEGS.matcher(name).matches()) legs.put(bone, new float[][]{bone.rotation.clone(), bone.position.clone()});
        });
        bones.play(clip, time, false, 1);
        legs.forEach((bone, was) -> {
            System.arraycopy(was[0], 0, bone.rotation, 0, 3);
            System.arraycopy(was[1], 0, bone.position, 0, 3);
        });
    }

    // ---- 시선 ----

    /** 몸에서 잰 상대의 방향. 오른쪽과 위가 +이다. */
    @Nullable
    private static float[] toward(Entity target, Beast beast, float height, float partial, float turned) {
        Vec3 way = target.getPosition(partial).add(0, target.getBbHeight() * 0.8, 0).subtract(beast.getPosition(partial).add(0, height, 0));
        double flat = way.horizontalDistance();
        if (flat < 0.05) return null;
        return new float[]{Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-way.x, way.z)) - turned), (float) Math.toDegrees(Math.atan2(way.y, flat))};
    }

    /** 머리를 상대 쪽으로 돌린다. 머리가 다 못 돌아간 만큼 몸이 더 돌아야 하는 각도를 돌려준다. */
    private static float gaze(Beast beast, Look look, BoneModel bones, Mood mood, float turned, float hover, float partial, boolean fresh, float gap) {
        Entity target = beast.watched();
        boolean flying = beast.doing() == Beast.Act.HOP || beast.doing() == Beast.Act.BIG_HOP;
        float[] way = target == null || flying ? null : toward(target, beast, hover + beast.getBbHeight() * 0.8F, partial, turned);
        float yaw = way == null ? 0 : way[0], pitch = way == null ? 0 : Mth.clamp(way[1], -look.nod, look.nod), on = way == null ? 0 : 1;
        if (fresh) {
            mood.world = yaw + turned;
            mood.yaw = yaw;
            mood.pitch = pitch;
            mood.gaze = on;
        } else {
            float part = 1 - (float) Math.exp(-TURN_RATE * gap);
            mood.world += Mth.wrapDegrees(yaw + turned - mood.world) * part;
            float goal = Mth.wrapDegrees(mood.world - turned);
            // 바로 뒤에 있으면 돌아보던 쪽으로 계속 본다.
            if (Math.abs(goal) > 130 && goal * mood.yaw < 0 && Math.abs(mood.yaw) > 60) goal -= 360 * Math.signum(goal);
            mood.yaw += Mth.clamp(goal - mood.yaw, -TURN_MOST * gap, TURN_MOST * gap);
            mood.pitch += (pitch - mood.pitch) * part;
            mood.gaze += (on - mood.gaze) * part;
        }
        float easy = look.head * 0.72F, turn = Mth.clamp(mood.yaw - Mth.clamp(mood.yaw, -easy, easy), -look.body, look.body);
        float left = Mth.clamp(mood.yaw - turn, -look.head, look.head);
        BoneModel.Bone head = bones.bone(look.gazes);
        if (look.head == 0) {
            head.rotation[0] += mood.pitch * NODS;
            return turn;
        }
        if (mood.gaze < 0.02F) return turn;
        if (bones.hasBone("neck")) {
            bones.bone("neck").rotation[1] -= left * NECK;
            bones.bone("neck").rotation[0] += mood.pitch * NECK;
        }
        // 목이 기울어 있어도 얼굴이 그쪽을 보게, 지금 보는 쪽을 재어 모자란 만큼 더 돌린다.
        Vec3 front = bones.front(look.gazes);
        float tilt = Mth.lerp(NODS, (float) Math.toDegrees(Math.asin(Mth.clamp(front.y, -1, 1))), mood.pitch);
        for (int i = 0; i < 2; i++) {
            float side = (float) Math.toDegrees(Math.atan2(front.x, -front.z)), rise = (float) Math.toDegrees(Math.asin(Mth.clamp(front.y, -1, 1)));
            head.rotation[1] -= Mth.wrapDegrees(left - side) * mood.gaze;
            head.rotation[0] += (tilt - rise) * mood.gaze;
            front = bones.front(look.gazes);
        }
        return turn;
    }
}
