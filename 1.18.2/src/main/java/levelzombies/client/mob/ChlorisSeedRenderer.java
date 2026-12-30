package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.HardChloris;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 씨앗과 다 자란 식물 일곱 가지. 종류마다 모델과 그림이 다르다. */
class ChlorisSeedRenderer extends MobRenderer<ChlorisSeed, ChlorisSeedRenderer.Model> {
    private static final String[] MIXES = {"seed_vine_poison", "seed_charm_trap", "seed_sun_melon"};
    private static final String ROOTED = "bloom/live_";
    /** 이보다 멀면 간단히 그리는 거리와, 그때 그리는 상자의 수 */
    private static final double[] AWAY = {16, 32};
    private static final int[] BOXES = {BoneModel.EVERY, 96, 28};
    private static final double CORD_RANGE = 26;
    /** 뿌리 토막 모델의 길이 (픽셀) */
    private static final float LINK_LENGTH = 16.6F;

    ChlorisSeedRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.getResourceManager()), 0.3F);
        addLayer(new Dry(this));
        addLayer(new Glow(this));
    }

    @Override
    public void render(ChlorisSeed seed, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model.step = Detail.step(seed, Math.sqrt(entityRenderDispatcher.distanceToSqr(seed)), AWAY);
        shadowRadius = isWalker(seed) ? 0.5F : 0.3F;
        super.render(seed, yaw, partial, pose, buffers, light);
        if (seed.isLinked()) cords(seed, partial, pose, buffers, light);
    }

    /** 클로리스의 등으로 이어진 두 가닥 뿌리. 서로 꼬이고, 빨아들인 것이 굵은 마디로 흘러간다. */
    private static void cords(ChlorisSeed seed, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        HardChloris chloris = seed.level.getEntitiesOfClass(HardChloris.class, seed.getBoundingBox().inflate(CORD_RANGE), other -> other.action() == Chloris.Action.DRAIN)
                .stream().min(Comparator.comparingDouble(seed::distanceToSqr)).orElse(null);
        if (chloris == null) return;
        Vec3 gap = chloris.getPosition(partial).add(0, 1.5, 0).subtract(seed.getPosition(partial));
        float time = (seed.tickCount + partial) / 20, grown = (float) ChlorisCue.ease(0, 0.7, (chloris.tickCount - chloris.actionStart() + partial) / 20);
        int count = Mth.clamp((int) (gap.length() * 1.6), 8, 26);
        BoneModel link = Models.get("chloris_root_link");
        link.reset();
        for (int strand = 0; strand < 2; strand++) {
            Vec3 from = cord(gap, 0, strand, time);
            for (int i = 0; i < count * grown; i++) {
                Vec3 to = cord(gap, (i + 1) / (double) count, strand, time), way = to.subtract(from);
                float pulse = (float) Math.pow(Math.max(0, Math.sin(i / (double) count * 9 - time * 7 + strand * 2)), 4);
                float wide = (strand == 0 ? 0.42F : 0.3F) * (1 + 0.5F * pulse);
                pose.pushPose();
                pose.translate((from.x + to.x) / 2, (from.y + to.y) / 2, (from.z + to.z) / 2);
                pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(way.x, way.z)));
                pose.mulPose(Vector3f.XP.rotation((float) -Math.asin(way.y / way.length())));
                pose.scale(wide, wide, (float) way.length() * 16 / LINK_LENGTH);
                Models.render("chloris_root_link", pose, buffers, light);
                pose.popPose();
                from = to;
            }
        }
    }

    private static Vec3 cord(Vec3 gap, double part, int strand, float time) {
        double bow = Math.sin(part * Math.PI), wave = part * 9 + strand * Math.PI - time * 1.6;
        return new Vec3(gap.x * part + 0.17 * bow * Math.cos(wave), 0.25 + (gap.y - 0.25) * part + 0.8 * bow + 0.17 * bow * Math.sin(wave), gap.z * part);
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisSeed seed) {
        return MobModels.texture(skin(seed));
    }

    /** 자라기 전의 두 색 씨앗은 그림과 모델이 따로 있다. */
    private static String skin(ChlorisSeed seed) {
        return isMixedSeed(seed) ? mixed(seed.plant()) : (isRooted(seed) ? ROOTED : isWalker(seed) ? seed.isGrim() ? "grim_" : "walker_" : "plant_") + seed.plant().id();
    }

    /** 이지의 뿌리박힌 식물은 예고 동작이 있는 모델을 쓴다. */
    private static boolean isRooted(ChlorisSeed seed) {
        return !seed.canRoam();
    }

    /** 하드의 식물은 다 자라면 걷는 모습이 된다. */
    private static boolean isWalker(ChlorisSeed seed) {
        return seed.canRoam() && seed.stage() == ChlorisSeed.Stage.GROWN;
    }

    private static boolean isMixedSeed(ChlorisSeed seed) {
        return seed.isMixed() && seed.stage() != ChlorisSeed.Stage.GROWN && seed.plant().partner() != null;
    }

    private static String mixed(ChlorisSeed.Plant plant) {
        return switch (plant) {
            case VINE, POISON -> "seed_vine_poison";
            case CHARM, TRAP -> "seed_charm_trap";
            default -> "seed_sun_melon";
        };
    }

    @Override
    protected void scale(ChlorisSeed seed, PoseStack pose, float partial) {
        float size = 0.5F * (isWalker(seed) ? grown(seed, partial) : 1);
        pose.scale(size, size, size);
    }

    /** 땅에서 돋으며 살짝 넘치게 커졌다가 제 크기가 된다. */
    private static float grown(ChlorisSeed seed, float partial) {
        float part = Mth.clamp((seed.tickCount - seed.stageStart() + partial) / ChlorisSeed.UPROOT_TICKS, 0.02F, 1);
        float back = part - 1;
        return 1 + 2.7F * back * back * back + 1.7F * back * back;
    }

    /** 부서진 식물은 옆으로 넘어지지 않고 그 자리에서 사라진다. */
    @Override
    protected float getFlipDegrees(ChlorisSeed seed) {
        return 0;
    }

    static final class Model extends MobModels.Animated<ChlorisSeed> {
        private static final float GROWN = ChlorisSeed.GROW_TICKS / 20F;
        /** 뿌리박힌 식물이 다 자라기까지와, 끊긴 스킬을 거두어들이는 동안 (초) */
        private static final float GROW_SECONDS = 3.2F;
        private static final float TAIL = 0.5F;
        /** 파리지옥 들개가 물고 흔드는 때 (초) */
        private static final float BITING = 1.6F;
        /** 문 뒤 고쳐 무는 동작으로 넘어가기까지의 초 */
        private static final float BIT = 0.75F;
        /** 덩굴 뱀의 몸 마디 수와 한 마디의 길이 (블록) */
        private static final int SEGMENTS = 24;
        private static final double SEGMENT = 5 / 32.0;

        private final Map<ChlorisSeed.Plant, BoneModel> models = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<ChlorisSeed.Plant, BoneModel> rooted = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<ChlorisSeed.Plant, BoneModel> walkers = new EnumMap<>(ChlorisSeed.Plant.class);
        /** 각성한 클로리스의 걷는 식물 */
        private final Map<ChlorisSeed.Plant, BoneModel> grims = new EnumMap<>(ChlorisSeed.Plant.class);
        private final Map<String, BoneModel> mixes = new HashMap<>();
        private BoneModel now;
        /** 멀어서 간단히 그리는 단계 */
        private int step;
        /** 뿌리박힌 식물이 위에서부터 사라진 정도와 바싹 마른 정도 */
        private float cut;
        private float dry;

        Model(ResourceManager resources) {
            super(resources, "plant_vine");
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) {
                models.put(plant, plant == ChlorisSeed.Plant.VINE ? bones : new BoneModel(resources, "plant_" + plant.id()));
                rooted.put(plant, new BoneModel(resources, ROOTED + plant.id()));
                walkers.put(plant, new BoneModel(resources, "walker_" + plant.id()));
                grims.put(plant, new BoneModel(resources, "grim_" + plant.id()));
            }
            now = bones;
            for (String name : MIXES) mixes.put(name, new BoneModel(resources, name));
        }

        @Override
        public void animate(ChlorisSeed seed, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float time = (seed.tickCount - seed.stageStart() + partial) / 20;
            cut = 0;
            dry = 0;
            if (isMixedSeed(seed)) {
                now = mixes.get(mixed(seed.plant()));
                now.reset();
                now.play("idle", age / 20, true, 1);
                // 깨어나면 점점 세게 들썩인다.
                if (seed.stage() == ChlorisSeed.Stage.GROWING) now.bone("root").position[1] += Math.abs(Mth.sin(time * 9)) * time * 2;
                return;
            }
            now = (isRooted(seed) ? rooted : isWalker(seed) ? seed.isGrim() ? grims : walkers : models).get(seed.plant());
            now.reset();
            if (isRooted(seed)) stand(seed, time, age, partial);
            else if (isWalker(seed)) walk(seed, age, walkAmount, partial);
            else if (seed.stage() == ChlorisSeed.Stage.GROWING) now.play("grow", Math.min(time, GROWN), false, 1);
            else now.play("sleep", age / 20, true, 1);
        }

        // ---- 뿌리박힌 식물 ----

        private static float ramp(float from, float to, float now) {
            float part = Mth.clamp((now - from) / (to - from), 0, 1);
            return part * part * (3 - 2 * part);
        }

        /** 씨앗에서 비틀리며 자라고, 다가온 사람을 쳐다보고, 고개를 떨구고 말라서 바스러진다. */
        private void stand(ChlorisSeed seed, float time, float age, float partial) {
            ChlorisSeed.Stage stage = seed.stage();
            if (stage == ChlorisSeed.Stage.SLEEP) {
                now.play("sleep", age / 20, true, 1);
                open(0);
                return;
            }
            boolean wilts = stage == ChlorisSeed.Stage.WILTING;
            float grown = wilts ? GROW_SECONDS : stage == ChlorisSeed.Stage.GROWN ? time + GROWN : time;
            float live = ramp(2.75F, 3.3F, grown) * (wilts ? 1 - ramp(0, 0.8F, time) : 1);
            if (grown < GROW_SECONDS) now.play("grow", grown, false, 1);
            if (wilts) now.play("wilt", time, false, 1);
            float mood = (seed.tickCount - seed.moodStart() + partial) / 20, stopped = (seed.tickCount - seed.stoppedAt() + partial) / 20, act = -1, doing = 0;
            if (seed.mood() == ChlorisSeed.Mood.ACT) act = mood;
            // 끊긴 스킬은 거두어들이는 끝부분으로 건너뛴다.
            else if (stopped < TAIL && !wilts) act = now.length("act") - TAIL + stopped;
            boolean warns = seed.mood() == ChlorisSeed.Mood.WARN;
            if (warns) doing = ramp(0, 0.15F, mood);
            else if (act >= 0 && act < now.length("act")) doing = 1 - ramp(now.length("act") - 0.25F, now.length("act"), act);
            if (live > 0) now.play("idle", age / 20 + seed.getId() % 7, true, live * (1 - doing));
            if (warns) now.play("warn", mood, false, doing);
            else if (doing > 0) now.play("act", act, false, 1);
            if (grown >= GROW_SECONDS) hide("seed");
            float sees = seed.alert(partial), awake = seed.plant() == ChlorisSeed.Plant.TREE ? seed.mood() == ChlorisSeed.Mood.IDLE ? 0 : 1 : sees;
            if (seed.plant() != ChlorisSeed.Plant.TREE) {
                // 독초는 목이 없어서 눈만 뜬다.
                if (now.hasBone(gazing(seed.plant()))) now.bone(gazing(seed.plant())).rotation[1] -= seed.gaze(partial) * sees;
                float noticed = (seed.tickCount - seed.noticedAt() + partial) / 20, hop = ramp(0, 0.1F, noticed) * (1 - ramp(0.14F, 0.34F, noticed));
                now.bone("b").scale[1] *= 1 + 0.1F * hop;
                now.bone("b").position[1] += 1.5F * hop;
            }
            open(awake * (Mth.sin(age / 20 * 1.9F + seed.getId()) > 0.985F ? 0.05F : 1));
            // 맞으면 휘청이고, 다친 만큼 위에서부터 부서진다.
            float hit = Math.max(0, seed.hurtTime - partial) / 10;
            if (hit > 0) {
                now.bone("b").rotation[2] += 9 * hit;
                now.bone("b").scale[1] *= 1 - 0.1F * hit;
            }
            cut = 0.42F * (1 - seed.getHealth() / seed.getMaxHealth());
            if (seed.deathTime > 0) cut = Math.max(cut, (seed.deathTime + partial) / ChlorisSeed.PLUCKED_TICKS);
            if (!wilts) return;
            dry = ramp(0.2F, 1.7F, time);
            cut = Math.max(cut, ramp(2, 3, time));
        }

        /** 목이 긴 넝쿨과 파리지옥은 목부터 돈다. */
        private static String gazing(ChlorisSeed.Plant plant) {
            return plant == ChlorisSeed.Plant.VINE || plant == ChlorisSeed.Plant.TRAP ? "nk0" : "hd";
        }

        private void hide(String bone) {
            if (now.hasBone(bone)) Arrays.fill(now.bone(bone).scale, 0);
        }

        /** 뜬 눈과 감은 눈 가운데 하나만 보인다. */
        private void open(float awake) {
            if (!now.hasBone("eo")) return;
            if (awake < 0.25F) hide("eo");
            else now.bone("eo").scale[1] *= awake;
            if (awake > 0.35F) hide("ec");
        }

        // ---- 걷는 식물 ----

        /** 걷는 식물은 나아간 만큼 걸음을 옮기고, 상대를 쳐다보고, 멈춰 서서 스킬 동작을 한다. */
        private void walk(ChlorisSeed seed, float age, float walkAmount, float partial) {
            ChlorisSeed.Plant plant = seed.plant();
            // 각성한 클로리스의 수박만 굴러다닌다.
            boolean acts = seed.mood() == ChlorisSeed.Mood.ACT, rolls = plant == ChlorisSeed.Plant.MELON && seed.isGrim();
            float time = (seed.tickCount - seed.moodStart() + partial) / 20, begun = acts ? Mth.clamp(time * 6, 0, 1) : 0, doing = 0;
            now.play("idle", (age + seed.getId() * 7) / 20, true, 1);
            // 구르던 수박은 멈춰도 돌아가 있던 만큼 그대로 있다.
            float walking = rolls ? 1 : Mth.clamp(walkAmount * 2, 0, 1);
            if (walking > 0.01F) now.play("walk", seed.stride(partial) * now.length("walk"), true, walking);
            if (rolls) now.bone("ball").rotation[0] = Mth.wrapDegrees(now.bone("ball").rotation[0]) * (1 - begun);
            if (acts) {
                boolean bites = plant == ChlorisSeed.Plant.TRAP && seed.isHolding();
                boolean chews = plant == ChlorisSeed.Plant.TRAP && now.has("hold") && seed.heldAt >= seed.moodStart();
                float held = (seed.tickCount - seed.heldAt + partial) / 20;
                if (chews && bites && held > BIT) {
                    // 문 채로 되풀이해 고쳐 문다.
                    now.play("hold", held - BIT, true, 1);
                    doing = 1;
                    time = now.length("act");
                } else if (chews && !bites) {
                    time = Math.min(time, plant.strikeAt / 20F + BIT + (seed.tickCount - seed.freedAt + partial) / 20);
                } else if (bites && !chews) time = Math.min(time, BITING + 0.18F * Mth.sin((seed.tickCount + partial) * 0.45F));
                // 터지는 순간의 자세를 넘겨 커지지 않는다.
                if (plant == ChlorisSeed.Plant.MELON) time = Math.min(time, plant.strikeAt / 20F);
                float spun = rolls ? now.bone("ball").rotation[0] : 0;
                if (time < now.length("act")) {
                    doing = begun * Mth.clamp((now.length("act") - time) * 5, 0, 1);
                    now.play("act", time, false, doing);
                }
                if (rolls) now.bone("ball").rotation[0] = spun;
            }
            if (plant == ChlorisSeed.Plant.VINE) slither(seed, partial);
            // 독버섯은 눈을 돌리지 않는 예전 모델 그대로다.
            if (!seed.isGrim() && plant != ChlorisSeed.Plant.POISON) look(seed, doing, partial);
        }

        /** 고개를 나누어 돌리는 뼈와 그 몫 */
        private static final Map<ChlorisSeed.Plant, Map<String, Float>> NECKS = Map.of(
                ChlorisSeed.Plant.MELON, Map.of("ball", 0.6F),
                ChlorisSeed.Plant.TRAP, Map.of("nk", 0.35F, "nk2", 0.3F, "hd", 0.35F),
                ChlorisSeed.Plant.VINE, Map.of("n1", 0.2F, "n2", 0.2F, "n3", 0.2F, "n4", 0.2F, "head", 0.2F),
                ChlorisSeed.Plant.SUN, Map.of("hd", 0.75F, "hip", 0.12F),
                ChlorisSeed.Plant.CHARM, Map.of("to", 0.25F, "hd", 0.6F),
                ChlorisSeed.Plant.TREE, Map.of("nk", 0.5F, "hd", 0.35F));

        /** 스킬 중에도 쳐다보는 정도. 이쁜 꽃과 해바라기는 빙글 도는 동안 앞만 본다. */
        private static float kept(ChlorisSeed.Plant plant) {
            return switch (plant) {
                case MELON -> 1;
                case TRAP, VINE -> 0.8F;
                case TREE -> 0.6F;
                default -> 0;
            };
        }

        /** 눈의 높이 (픽셀) */
        private static float eye(ChlorisSeed.Plant plant) {
            return switch (plant) {
                case TREE -> 54;
                case TRAP -> 17;
                default -> 30;
            };
        }

        /** 쫓아가는 상대를 눈으로 좇는다. */
        private void look(ChlorisSeed seed, float doing, float partial) {
            ChlorisSeed.Plant plant = seed.plant();
            if (seed.watched() == null) return;
            float sees = seed.alert(partial) * Mth.lerp(doing, 1, kept(plant)), turn = -Mth.clamp(seed.gaze(partial), -72, 72) * sees;
            Vec3 gap = seed.watched().getPosition(partial).subtract(seed.getPosition(partial));
            float tilt = (float) Mth.clamp(Math.toDegrees(Math.atan2(gap.y * 16 + 24 - eye(plant), gap.horizontalDistance() * 16)), -29, 23) * sees * 0.7F;
            boolean nods = plant != ChlorisSeed.Plant.MELON && plant != ChlorisSeed.Plant.VINE;
            NECKS.get(plant).forEach((name, part) -> {
                BoneModel.Bone bone = now.bone(name);
                bone.rotation[1] += turn * part;
                if (nods) bone.rotation[0] += tilt * part;
            });
            if (nods) return;
            for (String pupil : new String[]{"pu-1", "pu1"}) if (now.hasBone(pupil)) now.bone(pupil).position[0] -= Mth.sin((float) Math.toRadians(turn)) * 0.9F;
        }

        /** 몸의 마디가 머리가 지나온 길을 그대로 따라 굽이친다. */
        private void slither(ChlorisSeed seed, float partial) {
            double turned = Math.PI - Math.toRadians(Mth.rotLerp(partial, seed.yBodyRotO, seed.yBodyRot));
            Vec3 place = seed.trail(0, partial);
            for (int i = 0; i < SEGMENTS; i++) {
                Vec3 gap = place.subtract(seed.trail((i + 1) * SEGMENT, partial));
                double length = Math.max(0.001, gap.horizontalDistance()), heading = Math.atan2(-gap.x, -gap.z);
                now.bone("s" + i).rotation[1] = Mth.wrapDegrees((float) Math.toDegrees(heading - turned));
                turned = heading;
                place = place.subtract(gap.x / length * SEGMENT, 0, gap.z / length * SEGMENT);
            }
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            BoneModel.simplify(BOXES[step]);
            if (cut > 0) now.renderFading(cut, true, pose, buffer, light, overlay, red, green, blue, alpha);
            else now.render(pose, buffer, light, overlay, red, green, blue, alpha);
            BoneModel.simplify(BoneModel.EVERY);
        }
    }

    /** 시드는 동안 마른 그림을 점점 진하게 덧그린다. */
    private static final class Dry extends RenderLayer<ChlorisSeed, Model> {
        private Dry(ChlorisSeedRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChlorisSeed seed, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            float dry = getParentModel().dry;
            if (dry > 0) getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(MobModels.texture(ROOTED + seed.plant().id() + "_dry"))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, dry);
        }
    }

    private static final class Glow extends RenderLayer<ChlorisSeed, Model> {
        private static final Map<String, RenderType> TYPES = new HashMap<>();

        static {
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("plant_" + plant.id(), RenderType.eyes(MobModels.texture("plant_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("walker_" + plant.id(), RenderType.eyes(MobModels.texture("walker_" + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put(ROOTED + plant.id(), RenderType.eyes(MobModels.texture(ROOTED + plant.id() + "_glow")));
            for (ChlorisSeed.Plant plant : ChlorisSeed.Plant.values()) TYPES.put("grim_" + plant.id(), RenderType.eyes(MobModels.texture("grim_" + plant.id() + "_glow")));
            for (String name : MIXES) TYPES.put(name, RenderType.eyes(MobModels.texture(name + "_glow")));
        }

        private Glow(ChlorisSeedRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChlorisSeed seed, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            float left = 1 - getParentModel().dry;
            if (getParentModel().step == 0 && left > 0) getParentModel().renderToBuffer(pose, buffers.getBuffer(TYPES.get(skin(seed))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, left, left, left, 1);
        }
    }
}
