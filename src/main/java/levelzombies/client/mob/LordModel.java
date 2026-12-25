package levelzombies.client.mob;

import levelzombies.data.Kind;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.Mix;
import levelzombies.lord.Mutant;
import levelzombies.lord.Skill;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 망자의 군주의 몸. 섞인 좀비에 따라 달린 부품을 보이고 숨긴다. */
final class LordModel extends MobModels.Animated<DeadLord> {
    /** 부품의 이름: p는 섞이면 보이고 셋부터 커진다, q는 섞이면 보인다, n은 섞이면 숨는다, h번호는 그 순위의 머리에 쓰는 것 */
    private static final Pattern PART = Pattern.compile("(?:([pqn])_([a-z]+)_.*|h(\\d)_([a-z]+))");
    private static final Map<String, Kind> KINDS = Map.of("trident", Kind.TRIDENT, "storm", Kind.STORM_TRIDENT, "healer", Kind.HEALER, "killer", Kind.KILLER,
            "horse", Kind.HORSEMAN, "commander", Kind.COMMANDER, "normal", Kind.NORMAL);
    private static final int MANY = 3;
    private static final float GROWN = 1.3F;
    /** [뒤섞인]의 부품이 돌아간 각도와 제각각인 몸의 크기 */
    private static final float[] TWISTS = {130, -95, 70, -150};
    private static final Map<String, Float> ODD_SIZES = Map.of("right_arm", 0.62F, "left_arm", 1.4F, "head_r", 1.45F, "head_l", 0.7F, "claw_r", 1.8F, "rider1", 1.35F, "c2", 1.4F);
    /** 걷는 동작이 한 번 도는 동안 가는 거리(블록) */
    private static final float[] STRIDES = {1.9F, 2.7F, 3.4F, 1.7F};
    private static final float STEPS_PER_BLOCK = 4;
    private static final float HEAD_TURN = 45;

    /** 어느 뼈를 그릴지 */
    enum Pass {ALL, PARTS, BODY}

    private record Part(BoneModel.Bone bone, char use, @Nullable Kind kind, int rank) {
    }

    private final Form form;
    private final List<Part> parts = new ArrayList<>();
    /** 부품과 거기에 달린 뼈 */
    private final Set<BoneModel.Bone> worn = new HashSet<>();
    private float red = 1;
    private float green = 1;
    private float blue = 1;
    private boolean ghost;

    LordModel(ResourceManager resources, Form form) {
        super(resources, form.model);
        this.form = form;
        bones.bones().forEach((name, bone) -> {
            Matcher found = PART.matcher(name);
            boolean part = found.matches();
            if (part) {
                boolean hat = found.group(1) == null;
                parts.add(new Part(bone, hat ? 'h' : found.group(1).charAt(0), KINDS.get(found.group(hat ? 4 : 2)), hat ? Integer.parseInt(found.group(3)) : 0));
            }
            if (part && !name.startsWith("n_") || worn.contains(bone.parent)) worn.add(bone);
        });
    }

    void pose(DeadLord lord, float partial) {
        setupAnim(lord, lord.animationPosition - lord.animationSpeed * (1 - partial), Mth.lerp(partial, lord.animationSpeedOld, lord.animationSpeed), lord.tickCount + partial, 0, 0);
    }

    @Override
    protected void animate(DeadLord lord, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float seconds = age / 20;
        bones.play("idle", seconds * (1 + 0.5F * lord.rage()), true, 1);
        Skill skill = lord.skill();
        String clip = skill == null || lord.isHanging() ? "" : skill.clip(form);
        // 걸으면서 쓰는 스킬은 실제로 움직인 만큼 발을 옮긴다.
        boolean acting = bones.has(clip) && !clip.equals("walk") && !clip.equals("idle");
        if (!acting) {
            float amount = lord.isHanging() || lord.climb(1) > 0 ? 1 : walkAmount;
            float distance = lord.isHanging() || lord.climb(1) > 0 ? seconds * 2 : walk / STEPS_PER_BLOCK;
            bones.play("walk", distance / STRIDES[form.ordinal()] * bones.length("walk"), true, amount);
            BoneModel.Bone head = bones.bone("head");
            if (head != null) {
                head.rotation[0] -= headPitch * 0.6F;
                head.rotation[1] -= Mth.clamp(headYaw, -HEAD_TURN, HEAD_TURN);
            }
        } else {
            float time = (lord.skillAge() + partial) / 20;
            if (skill == Skill.AMBUSH && !lord.isAmbushing()) {
                // 떨어지면서 덮치는 자세로 바뀐다.
                bones.play("pounce", 1.35F + (time - 1.4F) * 0.9F, false, 1);
            } else {
                float left = (float) skill.seconds - time;
                bones.play(clip, time, skill == Skill.AMBUSH, Mth.clamp(Math.min(time, left) * 7, 0, 1));
            }
        }
        dress(lord.mix(), lord.mutant() == Mutant.JUMBLED);
        paint(lord);
    }

    private void dress(Mix mix, boolean jumbled) {
        int turned = 0;
        for (Part part : parts) {
            int count = part.kind == Kind.NORMAL && mix.normals() < MANY ? 0 : mix.count(part.kind);
            boolean shown = switch (part.use) {
                case 'h' -> !mix.most().isEmpty() && mix.most().get((part.rank + (jumbled ? 1 : 0)) % mix.most().size()).kind() == part.kind;
                case 'n' -> count == 0;
                default -> count > 0;
            };
            float size = !shown ? 0 : part.use == 'p' && count >= MANY ? GROWN : 1;
            if (jumbled && part.use == 'p') {
                part.bone.rotation[2] += TWISTS[turned++ % TWISTS.length];
                size *= 1.15F;
            }
            grow(part.bone, size);
        }
        if (!jumbled) return;
        ODD_SIZES.forEach((name, size) -> {
            BoneModel.Bone bone = bones.bone(name);
            if (bone != null) grow(bone, size);
        });
    }

    private static void grow(BoneModel.Bone bone, float size) {
        for (int i = 0; i < 3; i++) bone.scale[i] *= size;
    }

    private void paint(DeadLord lord) {
        ghost = lord.mutant() == Mutant.GHOST;
        float rage = lord.rage() / 4F, odd = lord.mutant() == Mutant.JUMBLED ? 1 : 0;
        red = 1 - 0.06F * odd;
        green = 1 - 0.55F * rage - 0.14F * odd;
        blue = 1 - 0.6F * rage;
    }

    boolean isGhost() {
        return ghost;
    }

    void render(Pass pass, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        for (BoneModel.Bone bone : bones.bones().values()) bone.bare = pass != Pass.ALL && worn.contains(bone) != (pass == Pass.PARTS);
        bones.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        render(ghost ? Pass.PARTS : Pass.ALL, pose, buffer, light, overlay, red * this.red, green * this.green, blue * this.blue, alpha);
    }
}
