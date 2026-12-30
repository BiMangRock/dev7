package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.child.Act;
import levelzombies.child.Age;
import levelzombies.child.Child;
import levelzombies.child.ChildCue.Look;
import levelzombies.child.Form;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 아기 클로리스. 자란 정도와 먹은 꽃에 따라 모델이 바뀐다. */
final class ChildRenderer extends FineRenderer<Child> {
    /** 단계마다 모델 한 칸의 크기 */
    private static final float[] SIZES = {0.42F, 0.36F, 0.57F, 0.6F, 0.47F};
    private static final float BLEND = 0.2F;
    /** 떠날 때 꽃잎으로 흩어지기 시작하는 때와 다 흩어지는 때 (초) */
    private static final float SCATTER = 2.6F, SCATTERED = 4;
    /** 아기의 머리 장식은 이만큼 먹으면 다 자란다. */
    private static final float FULL_MEALS = 9;
    /** 이만큼 먹으면 장식의 빛깔이 몸에도 든다. */
    private static final int TINTED_MEALS = 3;
    /** 명인 장미 전사의 등에 있던 검이 날아다니는 동안 (초) */
    private static final float SWORDS_OUT = 0.35F, SWORDS_BACK = 3.4F;

    private final Map<Child, Blend> blends = new WeakHashMap<>();

    ChildRenderer(EntityRendererProvider.Context context) {
        super(context, 0.3F);
    }

    @Override
    BoneModel model(Child child) {
        return Models.get(name(child.look()));
    }

    private static String name(Look look) {
        return switch (look.age()) {
            case SPROUT -> look.fire() ? "child_totfire" : "child_tot";
            case BABY -> look.fire() ? "child_babyfire" : "child_baby";
            default -> "child_" + look.age().model + "_" + look.form().id();
        };
    }

    @Override
    String texture(Child child) {
        Look look = child.look();
        String name = name(look);
        return switch (look.age()) {
            case SPROUT -> name;
            case BABY -> name + "_" + (child.meals() < TINTED_MEALS ? "plain" : look.form().id());
            default -> child.isGhost() ? name + "_ghost" : look.fire() ? name + "_fire" : name;
        };
    }

    @Override
    String glow(Child child) {
        return texture(child) + "_glow";
    }

    @Override
    protected void scale(Child child, PoseStack pose, float partial) {
        float size = SIZES[child.look().age().ordinal()];
        pose.scale(size, size, size);
        // 새싹은 쓰러지는 동작이 없어서 천천히 시든다.
        if (child.deathTime > 0 && child.look().age() == Age.SPROUT) {
            float wilt = 1 - 0.35F * Mth.clamp((child.deathTime + Minecraft.getInstance().getFrameTime()) / 20 / SCATTER, 0, 1);
            pose.translate(0, 1.5 * (1 - wilt), 0);
            pose.scale(1, wilt, 1);
        }
    }

    @Override
    protected int getBlockLightLevel(Child child, BlockPos place) {
        return Math.max(child.isGhost() ? 15 : 8, super.getBlockLightLevel(child, place));
    }

    @Override
    int overlay(Child child, int normal) {
        return child.deathTime > 0 ? OverlayTexture.NO_OVERLAY : OverlayTexture.pack(OverlayTexture.u(child.hurtTime * 0.05F), OverlayTexture.v(false));
    }

    @Override
    float warmth(Child child) {
        return child.isBlazing() ? 0.14F + 0.08F * Mth.sin(child.tickCount * 0.4F) : 0;
    }

    @Override
    float gone(Child child) {
        return child.deathTime == 0 ? 0 : Mth.clamp(((child.deathTime + Minecraft.getInstance().getFrameTime()) / 20 - SCATTER) / (SCATTERED - SCATTER), 0, 1);
    }

    @Override
    boolean isGoneFromTop(Child child) {
        return true;
    }

    @Override
    void animate(Child child, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Look look = child.look();
        float now = child.tickCount + partial, seconds = age / 20 + child.getId() % 7 * 0.37F;
        Act act = child.act();
        float time = Math.max(0, now - child.actAt) / 20;
        boolean acting = act != Act.NONE && time < act.length(look.form());
        Object doing;
        bones.play("idle", seconds, true, 1);
        if (child.deathTime > 0) {
            doing = "die";
            if (bones.has("die")) bones.play("die", (child.deathTime + partial) / 20, false, 1);
        } else if (acting) {
            doing = child.actAt;
            String clip = clip(bones, act, look.form());
            if (clip != null) bones.play(clip, time, act == Act.TOGETHER, 1);
        } else if (child.isHiding() && bones.has("hide")) {
            doing = "hide";
            bones.play("hide", seconds, true, 1);
        } else {
            boolean flying = child.flies() && !child.isOnGround();
            doing = flying ? "fly" : "walk";
            if (flying) bones.play("fly", seconds, true, walkAmount);
            else bones.play("walk", walk * 0.075F, true, walkAmount);
        }
        if (child.hurtTime > 0 && child.deathTime == 0 && bones.has("hurt")) bones.play("hurt", (10 - child.hurtTime + partial) / 20, false, Mth.sin((child.hurtTime - partial) / 10 * Mth.PI));
        blends.computeIfAbsent(child, key -> new Blend()).apply(bones, name(look) + doing, now, BLEND);
        dress(child, look, bones, acting && act == Act.MASTER && time > SWORDS_OUT && time < SWORDS_BACK);
        if (acting || child.deathTime > 0) return;
        BoneModel.Bone head = bones.bone("head");
        if (head == null) return;
        head.rotation[0] -= Mth.clamp(headPitch, -35, 35) * 0.7F;
        head.rotation[1] -= Mth.clamp(headYaw, -50, 50) * 0.7F;
    }

    /** 자란 몸에는 어릴 때의 동작이 없어서 비슷한 것으로 대신한다. */
    @Nullable
    private static String clip(BoneModel bones, Act act, Form form) {
        String own = act.clip(form);
        for (String clip : new String[]{own, act == Act.HOP || act == Act.SULK ? "cheer" : "throw", "cast", "atk", "hop"}) if (bones.has(clip)) return clip;
        return null;
    }

    /** 아기의 머리 장식은 먹은 만큼 자라고, 어른의 장식은 솜씨가 오를 때마다 는다. */
    private static void dress(Child child, Look look, BoneModel bones, boolean swordsOut) {
        if (look.age() == Age.BABY) {
            for (Form form : Form.values()) size(bones, "t_" + form.id(), form == look.form() ? Math.min(1, child.meals() / FULL_MEALS) : 0);
        } else if (look.age() == Age.ADULT) {
            for (int i = 1; i <= 3; i++) if (look.rank() < i || i == 3 && swordsOut && look.form() == Form.RED) size(bones, "r" + i, 0);
        }
    }

    private static void size(BoneModel bones, String name, float size) {
        float[] scale = bones.bone(name).scale;
        scale[0] = scale[1] = scale[2] = size;
    }
}
