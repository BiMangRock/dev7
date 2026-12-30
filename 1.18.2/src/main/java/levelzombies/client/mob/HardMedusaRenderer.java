package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.look.Grips;
import levelzombies.mob.HardMedusa;
import levelzombies.mob.Medusa;
import levelzombies.mob.Medusa.Action;
import levelzombies.mob.MedusaCue;
import levelzombies.mob.MedusaForm;
import levelzombies.mob.ShadeMedusa;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/** 하드 메두사의 세 모습과 그림자 분신 */
class HardMedusaRenderer extends FineRenderer<Medusa> {
    /** 이보다 멀면 윤곽만 그린다. */
    private static final double FAR = 26, FARTHER = 44;
    private static final int[] BOXES = {BoneModel.EVERY, 230, 110};
    /** 말이 보이는 거리 */
    private static final double HEARD = 48;
    private static final String FAKE = "medusa_hard_fake";
    /** 허물이 탁해지고 금이 가는 때 (초) */
    private static final float DULL = 1.15F, CRACKED = 1.75F;
    /** 땅속으로 들어가는 깊이 (블록) */
    private static final double SUNK = 4.2, DEEP = 5.8;

    private final Map<MedusaForm, BoneModel> models = new EnumMap<>(MedusaForm.class);
    private float fading;
    private boolean fromTop;

    HardMedusaRenderer(EntityRendererProvider.Context context) {
        super(context, 0.9F);
        for (MedusaForm form : MedusaForm.values()) {
            BoneModel model = new BoneModel(context.getResourceManager(), "medusa_hard_" + form.key);
            model.light(context.getResourceManager(), MobModels.texture("medusa_hard_" + form.key + "_glow"));
            models.put(form, model);
        }
    }

    private static MedusaForm form(Medusa medusa) {
        return medusa instanceof HardMedusa hard ? hard.form() : MedusaForm.OBSIDIAN;
    }

    private static float time(Medusa medusa, float partial) {
        return (medusa.tickCount - medusa.actionStart() + partial) / 20;
    }

    /** 허물을 벗기 전의 탁한 정도 0~2 */
    private static int dull(Medusa medusa) {
        if (!(medusa instanceof HardMedusa hard) || medusa.action() != Action.SLOUGH || hard.isTorn() || form(medusa) == MedusaForm.MARBLE) return 0;
        float time = time(medusa, 0);
        return time < DULL ? 0 : time < CRACKED ? 1 : 2;
    }

    @Override
    BoneModel model(Medusa medusa) {
        return models.get(form(medusa));
    }

    @Override
    String texture(Medusa medusa) {
        String name = "medusa_hard_" + form(medusa).key;
        if (medusa.action() == Action.STONED || isStony(medusa)) return name + "_stone";
        if (medusa instanceof ShadeMedusa shade && !shade.isLit()) return FAKE;
        int dull = dull(medusa);
        return dull > 0 ? name + "_husk_" + dull : name;
    }

    /** 돌가루로 무너지는 동안은 돌빛이다. */
    private static boolean isStony(Medusa medusa) {
        float time = time(medusa, 0);
        return medusa.action() == Action.REVIVE && time < MedusaCue.REVIVE_OUT / 20F && time > 0.4F;
    }

    @Override
    String glow(Medusa medusa) {
        String skin = texture(medusa);
        return skin.endsWith("_stone") || skin.equals(FAKE) ? null : skin + "_glow";
    }

    @Override
    boolean isLitOnly(Medusa medusa) {
        return dull(medusa) == 0;
    }

    @Override
    int boxes(Medusa medusa) {
        return BOXES[Detail.step(medusa, away(medusa), FAR, FARTHER)];
    }

    @Override
    float gone(Medusa medusa) {
        return fading;
    }

    @Override
    boolean isGoneFromTop(Medusa medusa) {
        return fromTop;
    }

    @Override
    void animate(Medusa medusa, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Action action = medusa.action();
        Slither slither = Slither.of(medusa);
        float time = time(medusa, partial);
        fade(medusa, partial);
        if (action == Action.STONED) {
            bones.play("stone", 0, false, 1);
            hair(medusa, bones, partial);
            return;
        }
        if (action == Action.RISE) {
            bones.play("rise", time, false, 1);
            hair(medusa, bones, partial);
            return;
        }
        float seconds = age / 20 + (medusa.getId() % 7) * 0.31F, walking = slither.walking(partial);
        bones.play("idle", seconds, true, 1);
        if (walking > 0) bones.play("walk", slither.steps(partial) * bones.length("walk"), true, walking);
        bones.play("snakes_" + (1 + (int) (2.99F * (1 - left(medusa)))), seconds, true, 1);

        float cast = cast(medusa, bones, action, time, partial), still = Math.max(cast, clawing(medusa, bones, partial));
        slither.lay(bones, medusa, partial, 1 - cast);
        hair(medusa, bones, partial);
        if (action != Action.BALD && !medusa.isLimp(action)) {
            // 몸을 뒤튼 만큼은 허리가, 나머지는 가슴부터 머리까지가 나누어 돈다. 몸은 서버보다 부드럽게 돈다.
            float gap = Mth.clamp(Mth.wrapDegrees(headYaw + Mth.rotLerp(partial, medusa.yBodyRotO, medusa.yBodyRot) - slither.body(partial)), -110, 110);
            float twist = Mth.clamp(gap * 0.62F, -54, 54), see = action == Action.BEAM || action == Action.GAZE || action == Action.GAZE_READY ? 0.6F : 1 - still;
            bones.bone("up").rotation[1] -= twist * (1 - cast);
            MedusaRenderer.look(bones, Mth.clamp(gap - twist, -75, 75), headPitch * 0.7F, see);
        }
        Grips.fill(medusa.getId(), bones);
    }

    /** 이 모습에서 남은 체력 0~1. 줄수록 머리 뱀이 거세게 꿈틀댄다. */
    private static float left(Medusa medusa) {
        float left = medusa.getHealth() / medusa.getMaxHealth();
        return Mth.clamp(switch (form(medusa)) {
            case OBSIDIAN -> (left - 0.7F) / 0.3F;
            case EMERALD -> (left - 0.4F) / 0.3F;
            case MARBLE -> left / 0.4F;
        }, 0, 1);
    }

    /** 지금 하는 기술의 동작을 덮고, 덮은 정도를 돌려준다. */
    private static float cast(Medusa medusa, BoneModel bones, Action action, float time, float partial) {
        String clip;
        float at = time, length = action.ticks / 20F;
        boolean loop = false;
        switch (action) {
            case GAZE_READY -> {
                bones.play("gaze", time, false, Mth.clamp(time * 6, 0, 1));
                return Mth.clamp(time * 6, 0, 1);
            }
            // 준비 2초에서 그대로 이어진다.
            case GAZE -> {
                float weight = Mth.clamp((length - time) * 5, 0, 1);
                bones.play("gaze", 2 + time, false, weight);
                return weight;
            }
            // 속임수는 바로 진짜 시선으로 이어진다.
            case SHUT -> clip = "shut";
            case BITE -> clip = "bite";
            case SHED -> clip = "shed";
            case BALD -> {
                clip = "bald";
                loop = true;
                length = form(medusa) == MedusaForm.EMERALD ? 8 : 5;
            }
            case RELEASE, EGGS -> clip = "release";
            case GIANT -> {
                clip = "release";
                length = bones.length(clip);
            }
            case STARE -> {
                clip = "gaze";
                at = 2 + time;
            }
            case SLOUGH -> clip = "slough";
            case SPLIT -> clip = "split";
            case STEP -> {
                // 녹아들 때는 갈라지는 동작의 앞부분으로 웅크린다.
                clip = "split";
                at = Math.min(0.85F, time * 1.2F);
                length = 1.3F;
            }
            case BEAM -> clip = "beam";
            case DAZE -> clip = "daze";
            case FOILED -> {
                clip = "daze";
                at = 0.4F + time;
            }
            case RAIN -> clip = "rain";
            case GARDEN -> clip = "raise";
            case ARISE -> clip = "arise";
            case REVIVE -> {
                float out = time - MedusaCue.REVIVE_OUT / 20F;
                clip = out < 0 ? "daze" : bones.has("split") ? "split" : "arise";
                at = out < 0 ? Math.min(time, 0.8F) : 2 + out;
            }
            case DENIED -> {
                clip = "daze";
                at = time < 1.5F ? Math.min(0.5F, time) : 0.3F + (time - 1.5F) * 0.9F;
            }
            default -> {
                return 0;
            }
        }
        if (!bones.has(clip)) return 0;
        float weight = Mth.clamp(Math.min(time * 6, (length - time) * 5), 0, 1);
        if (weight > 0) bones.play(clip, at, loop, weight);
        return weight;
    }

    private static float clawing(Medusa medusa, BoneModel bones, float partial) {
        int start = medusa instanceof HardMedusa hard ? hard.clawStart : medusa instanceof ShadeMedusa shade ? shade.clawStart : -100;
        float time = (medusa.tickCount - start + partial) / 20, length = bones.length("claw");
        if (time < 0 || time >= length) return 0;
        float weight = Mth.clamp(Math.min(time * 8, (length - time) * 6), 0, 1);
        bones.play("claw", time, false, weight);
        return weight;
    }

    /** 떨어져 나간 뱀은 크기를 0으로 해서 숨기면 그루터기가 드러난다. */
    private static void hair(Medusa medusa, BoneModel bones, float partial) {
        int heads = form(medusa).heads;
        float time = time(medusa, partial), back = MedusaCue.GIANT_GONE / 20F;
        for (int i = 0; i < heads; i++) {
            float size = medusa instanceof HardMedusa hard ? hard.hairSize(i, partial) : 1;
            // 거대 뱀이 되어 나갔다가 돌아온다.
            if (medusa.action() == Action.GIANT) size *= time < back ? 1 - ramp(0.3F + 0.012F * i, 0.6F + 0.012F * i, time) : ramp(back + 0.01F * i, back + 0.4F + 0.01F * i, time);
            float[] scale = bones.bone("h" + i).scale;
            for (int axis = 0; axis < 3; axis++) scale[axis] = size;
        }
    }

    private static float ramp(float from, float to, float now) {
        float k = Mth.clamp((now - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** 돌가루로 무너지거나 가짜가 갈라져 나올 때 상자가 흩어진다. */
    private void fade(Medusa medusa, float partial) {
        float time = time(medusa, partial);
        fading = 0;
        fromTop = false;
        if (medusa instanceof ShadeMedusa && medusa.tickCount < 16) fading = 1 - ramp(0, 14, medusa.tickCount + partial);
        if (medusa.action() == Action.REVIVE) {
            fromTop = true;
            float out = MedusaCue.REVIVE_OUT / 20F;
            fading = time < out ? ramp(0.35F, 1.3F, time) : 0;
        }
        if (medusa.action() == Action.DENIED) {
            fromTop = true;
            fading = 0.3F * ramp(0, 0.7F, time) * (1 - ramp(0.9F, 1.5F, time));
        }
    }

    // ---- 자리 ----

    @Override
    protected void setupRotations(Medusa medusa, PoseStack pose, float age, float yaw, float partial) {
        super.setupRotations(medusa, pose, age, Slither.of(medusa).body(partial), partial);
    }

    /** 그림자로 녹아들어 땅속에 있는 깊이 (블록) */
    private static double depth(Medusa medusa, float partial) {
        if (medusa.action() != Action.STEP) return 0;
        double time = time(medusa, partial), up = MedusaCue.STEP_UP / 20.0;
        if (time < up) return SUNK * Math.pow(Mth.clamp((time - 0.4) / 0.75, 0, 1), 1.6);
        return DEEP * (1 - ramp(0.05F, 0.35F, (float) (time - up)));
    }

    @Override
    public void render(Medusa medusa, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        double depth = depth(medusa, partial);
        if (medusa instanceof HardMedusa hard) speak(hard, partial, pose, buffers);
        shadowRadius = depth > 1 || medusa.action() == Action.REVIVE ? 0 : 0.9F;
        if (depth > SUNK - 0.05) return;
        pose.pushPose();
        pose.translate(0, -depth, 0);
        super.render(medusa, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    /** 새 모습이 되거나 돌 병사를 부를 때 말이 머리 위에 떠오른다. */
    private void speak(HardMedusa medusa, float partial, PoseStack pose, MultiBufferSource buffers) {
        HardMedusa.Line line = medusa.said();
        if (line == null || medusa.isInvisible() || away(medusa) > HEARD) return;
        float age = (medusa.tickCount - medusa.saidAt() + partial) / 20, left = HardMedusa.Line.TICKS / 20F - age;
        int alpha = (int) (255 * Mth.clamp(Math.min(age / 0.2F, left / 0.5F), 0, 1));
        // 글자를 그리는 곳은 거의 다 비치는 것을 꽉 찬 것으로 여긴다.
        if (alpha < 8) return;
        float size = line == HardMedusa.Line.ARISE ? 0.055F : 0.038F;
        int color = switch (line) {
            case OBSIDIAN -> 0xD8B8FF;
            case EMERALD -> 0xC0FFE4;
            case MARBLE, ARISE -> 0xFFF0A0;
        };
        Component text = new TranslatableComponent(line.key());
        pose.pushPose();
        pose.translate(0, medusa.getBbHeight() + 1 + 0.2 * Math.min(1, age), 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(-size, -size, size);
        getFont().drawInBatch(text, -getFont().width(text) / 2F, 0, alpha << 24 | color, false, pose.last().pose(), buffers, false, alpha / 3 << 24, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
