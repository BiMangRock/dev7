package levelzombies.client.mob;

import levelzombies.data.Kind;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.Mix;
import levelzombies.lord.Mutant;
import levelzombies.lord.Rise;
import levelzombies.lord.Skill;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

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
    private static final Pattern PART = Pattern.compile("(?:([pqn])_([a-z]+)_.*(?<!_jaw|_lid)|h(\\d)_([a-z]+))");
    private static final Map<String, Kind> KINDS = Map.of("trident", Kind.TRIDENT, "storm", Kind.STORM_TRIDENT, "healer", Kind.HEALER, "killer", Kind.KILLER,
            "horse", Kind.HORSEMAN, "commander", Kind.COMMANDER, "normal", Kind.NORMAL);
    private static final int MANY = 3;
    private static final float GROWN = 1.3F;
    /** [뒤섞인]의 부품이 돌아간 각도와 제각각인 몸의 크기 */
    private static final float[] TWISTS = {130, -95, 70, -150};
    private static final Map<String, Float> ODD_SIZES = Map.of("right_arm", 0.62F, "left_arm", 1.4F, "head_r", 1.45F, "head_l", 0.7F, "claw_r", 1.8F, "rider1", 1.35F, "c2", 1.4F);
    /** 발이 땅에 붙은 채로 하는 스킬의 동작. 나머지는 발도 동작을 따른다. */
    private static final Set<String> PLANTED = Set.of("bite", "slam", "pin", "command", "spit", "breath", "mend", "roar", "toll", "cannon");
    private static final float STEPS_PER_BLOCK = 4;
    /** 몸이 커서 한 대 맞았을 때는 좀비가 떨어져 나갈 때보다 작게 움찔한다. */
    private static final float JOLT = 0.4F;
    /** 새 몸이 옛 몸보다 늦게 부풀기 시작하는 시간 */
    static final float GROW_DELAY = 0.3F;
    private static final float GROW_TIME = 3;
    /** 일어서는 몸짓이 이어지는 시간 */
    private static final float RISE_TIME = 3;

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
    private final LordLife life;
    /** 살이 벗겨져 뼈가 드러난 정도 (0~1) */
    private float bareness;
    /** 아직 보이지 않는가 */
    private boolean hidden;

    LordModel(ResourceManager resources, Form form) {
        super(resources, form.model);
        this.form = form;
        life = new LordLife(bones, form);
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

    /** 지금 뜬 자세가 누구의 언제 것인가. 한 번 그리는 동안 여러 번 구하지 않는다. */
    @Nullable
    private DeadLord posed;
    private float posedAt;

    void pose(DeadLord lord, float partial) {
        setupAnim(lord, lord.walkAnimation.position() - lord.walkAnimation.speed() * (1 - partial), Mth.lerp(partial, lord.walkAnimation.speed(0), lord.walkAnimation.speed()), lord.tickCount + partial, 0, 0);
    }

    @Override
    public void setupAnim(DeadLord lord, float walk, float walkAmount, float age, float headYaw, float headPitch) {
        if (posed == lord && posedAt == age) return;
        super.setupAnim(lord, walk, walkAmount, age, headYaw, headPitch);
        posed = lord;
        posedAt = age;
    }

    @Override
    protected void animate(DeadLord lord, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        partial = age - lord.tickCount;
        LordLife.Mood mood = mood(lord, partial);
        boolean clings = lord.isHanging() || lord.climb(1) > 0;
        mood.walked = (clings ? age / 10 : walk / STEPS_PER_BLOCK) * 16 / lord.size();
        mood.walking = clings ? 1 : walkAmount;
        mood.wild = 0.3 * lord.rage();
        mood.scream = Wobble.bump(-0.05, 0.08, 0.4, 0.8, mood.flinch);
        skill(lord, mood, (lord.skillAge() + partial) / 20);
        bareness = 0;
        hidden = false;
        rise(lord, mood, age / 20);
        shrink(lord, mood, lord.sinceShrunk(partial) / 20 - GROW_DELAY);
        life.pose(time(lord, age), mood);
        dress(lord.mix(), lord.mutant() == Mutant.JUMBLED);
        paint(lord);
    }

    /** 군주마다 다르게 움직이는 시각 (초) */
    private static double time(DeadLord lord, float age) {
        return age / 20 + lord.getId() % 97 * 1.7;
    }

    /** 상대의 자리를 모델 좌표로 옮겨 노려보게 한다. */
    private static LordLife.Mood mood(DeadLord lord, float partial) {
        LordLife.Mood mood = new LordLife.Mood();
        LordMind mind = LordMind.of(lord);
        Vec3 at = lord.getPosition(partial);
        double yaw = Math.toRadians(Mth.rotLerp(partial, lord.yBodyRotO, lord.yBodyRot)), x = -Math.sin(yaw), z = Math.cos(yaw), unit = 16 / lord.size();
        boolean over = lord.flip(partial) > 0.5F;
        double height = lord.isHanging() ? lord.hitBox().getYsize() : DeadLord.HANG_DEPTH;
        mood.look = ago -> {
            Vec3 gap = mind.look(ago, partial).subtract(at);
            double side = -z * gap.x + x * gap.z, back = -x * gap.x - z * gap.z;
            return over ? new Vec3(-side * unit, (height - gap.y) * unit, back * unit) : new Vec3(side * unit, gap.y * unit, back * unit);
        };
        mood.flinch = lord.sinceShed(partial) / 20;
        mood.flinchSide = lord.mix().total() % 2 == 0 ? 1 : -1;
        Flinch.Jolt jolt = Flinch.of(lord, partial);
        mood.jolt = JOLT * jolt.amount();
        mood.joltSide = jolt.side();
        return mood;
    }

    private void skill(DeadLord lord, LordLife.Mood mood, float time) {
        Skill skill = lord.skill();
        if (skill == null || lord.isHanging()) return;
        String clip = skill.clip(form);
        // 걸으면서 쓰는 스킬은 실제로 움직인 만큼 발을 옮긴다.
        if (!bones.has(clip) || clip.equals("walk") || clip.equals("idle")) return;
        mood.clip = clip;
        mood.clipTime = time;
        mood.acting = Mth.clamp(Math.min(time, (float) skill.seconds - time) * 6, 0, 1);
        mood.kicks = !PLANTED.contains(clip);
        mood.bites = skill == Skill.BITE;
        mood.clipLoops = skill == Skill.AMBUSH;
        if (skill == Skill.AMBUSH && !lord.isAmbushing()) {
            // 떨어지면서 덮치는 자세로 바뀐다.
            mood.clip = "pounce";
            mood.clipTime = 1.35F + (time - 1.4F) * 0.9F;
            mood.clipLoops = false;
        }
        if (skill == Skill.ROAR || skill == Skill.POINT) mood.scream = Math.max(mood.scream, 0.8 * Wobble.bump(0.4, 0.7, 1.7, 2.3, time));
    }

    /** 막 합쳐져 일어서는 몸 */
    private void rise(DeadLord lord, LordLife.Mood mood, float k) {
        Rise rise = lord.rise();
        if (rise == null || k > RISE_TIME) return;
        double howl = rise == Rise.HEAP ? 1.45 : rise == Rise.GRAVE ? 1.5 : 1.65;
        mood.scream = Math.max(mood.scream, Wobble.bump(howl, howl + 0.18, howl + 0.9, howl + 1.35, k));
        mood.wild += 1.5 * (1 - Wobble.ramp(howl, howl + 1.4, k));
        switch (rise) {
            case HEAP -> {
                mood.climbing = k;
                mood.deep = Merge.HEAP_DEPTH[form.ordinal()];
                mood.base = Merge.heapHeight(form) * 0.34;
            }
            case GRAVE -> {
                mood.climbing = k - 0.06;
                mood.deep = Merge.GRAVE_DEPTH[form.ordinal()];
                mood.base = -3;
            }
            case STORM -> {
                mood.gathering = k;
                mood.orbit = i -> Merge.whirl(form, (int) i + 900, k + Merge.GATHER, 0.9);
                bareness = (float) (1 - Wobble.ramp(0.72, 1.5, k));
            }
        }
    }

    /** 한 단계 작아진 몸이 부풀어 오른다. */
    private void shrink(DeadLord lord, LordLife.Mood mood, float k) {
        if (lord.shrunkFrom() == null || k > GROW_TIME) return;
        hidden = k <= 0;
        mood.growing = Math.max(0, k);
        mood.scream = Math.max(mood.scream, Wobble.bump(1.12, 1.3, 1.9, 2.4, k));
        mood.wild += 1.4 * (1 - Wobble.ramp(1, 2.6, k));
    }

    /** k초 전에 무너지기 시작한 몸의 자세. mix는 무너지기 전에 섞여 있던 좀비 */
    void collapse(DeadLord lord, Mix mix, float partial, double k) {
        bones.reset();
        posed = null;
        LordLife.Mood mood = mood(lord, partial);
        mood.falling = k;
        mood.scream = 1 - Wobble.ramp(0.2, 0.7, k);
        mood.wild = 1.4;
        life.pose(time(lord, lord.tickCount + partial), mood);
        dress(mix, lord.mutant() == Mutant.JUMBLED);
        paint(lord);
        bareness = 0;
        hidden = false;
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
        if (hidden) return;
        choose(pass);
        if (bareness > 0) bones.renderFading(bareness, true, pose, buffer, light, overlay, red, green, blue, alpha);
        else bones.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }

    private void choose(Pass pass) {
        for (BoneModel.Bone bone : bones.bones().values()) bone.bare = pass != Pass.ALL && worn.contains(bone) != (pass == Pass.PARTS);
    }

    float bareness() {
        return hidden ? 0 : bareness;
    }

    /** 살이 벗겨진 자리에 드러난 뼈 */
    void renderBones(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        choose(ghost ? Pass.PARTS : Pass.ALL);
        bones.renderBones(bareness, pose, buffer, light, overlay, 1, 1, 1, 1);
    }

    /** 무너지는 몸을 part만큼 흩어진 채로 그린다. */
    void renderCrumbling(float part, boolean glows, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        choose(ghost ? Pass.PARTS : Pass.ALL);
        bones.renderFading(Math.max(0.001F, part), false, pose, buffer, light, overlay, glows ? 1 : red, glows ? 1 : green, glows ? 1 : blue, 1);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        render(ghost ? Pass.PARTS : Pass.ALL, pose, buffer, light, overlay, red * this.red, green * this.green, blue * this.blue, alpha);
    }
}
