package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 각성한 클로리스가 내보내는 것의 모델. 먼지와 빛은 장면이 그린다. */
class ChlorisAshRenderer extends EntityRenderer<ChlorisAsh> {
    private static final float QUILL = 0.52F;
    /** 가시 모델의 길이 (블록) */
    private static final double QUILL_LONG = QUILL * 65 / 16;
    private static final int LEAVES = 8;
    private static final double LEAF_AWAY = 97 / 16.0;
    private static final float LEAF_HIGH = 190 / 16F;
    /** 잎이 덜컥거리며 닫히는 횟수 */
    private static final int JOLTS = 6;
    private static final float LEAF_LENGTH = 9.99F;
    private static final int CLODS = 9;
    private static final float GOLD = 1.25F;

    ChlorisAshRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisAsh ash) {
        return MobModels.texture("chloris_quill");
    }

    @Override
    public void render(ChlorisAsh ash, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = ash.tickCount + partial;
        pose.pushPose();
        switch (ash.form()) {
            case QUILL -> quill(ash, partial, pose, buffers, light);
            case BLOSSOM -> blossom(ash, age, pose, buffers, light);
            case FURROW -> furrow(ash, age, pose, buffers, light);
            case FLY -> {
                pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, ash.yRotO, ash.getYRot())));
                pose.mulPose(Vector3f.ZP.rotationDegrees(12 * Mth.sin(age * 0.3F + ash.number())));
                draw("chloris_ash_fly", "chloris_ash_fly", "fly", age / 20 + ash.number() * 0.13F, 0.7F * Mth.clamp(age / 8, 0.1F, 1), pose, buffers, light);
            }
            case SPARK -> spark(ash, age, partial, pose, buffers);
            case LEAVES -> leaves(ash, age, partial, pose, buffers, light);
            case WHITE -> {
                pose.mulPose(Vector3f.YP.rotationDegrees(ash.getYRot()));
                BoneModel flower = Models.get("chloris_white_flower");
                flower.reset();
                if (age < 24) flower.play("grow", age / 12, false, 1);
                else flower.play("idle", age / 20, true, 1);
                render("chloris_white_flower", "chloris_white_flower", 0.5F, pose, buffers, light);
            }
            case MINE -> {
                // 튀어나온 씨앗이 바닥에 박혀 두근거린다.
                float beat = 1 + 0.12F * Mth.sin(age * (age > 160 ? 1.2F : 0.35F));
                pose.translate(0, 1.6 * Math.max(0, Math.sin(Math.min(1, age / 12) * Math.PI)), 0);
                pose.mulPose(Vector3f.YP.rotationDegrees(ash.getYRot() + (age < 12 ? age * 30 : 0)));
                draw("chloris_twin_seed_ash", "chloris_twin_seed_ash", "idle", age / 40, 0.62F * beat, pose, buffers, LightTexture.FULL_BRIGHT);
            }
            case GOLD -> {
                boolean rests = ash.state() == ChlorisAsh.RESTING;
                pose.translate(0, 0.4, 0);
                pose.mulPose(Vector3f.YP.rotationDegrees(180 - Mth.rotLerp(partial, ash.yRotO, ash.getYRot())));
                pose.mulPose(Vector3f.XP.rotation(-0.25F));
                pose.mulPose(Vector3f.ZP.rotation(0.25F * Mth.sin(age * 0.15F)));
                pose.scale(GOLD, GOLD, GOLD);
                Flora.draw(Flora.name("wilt_moth"), Flora.name("wilt_gold"), "fly", age / 20 * (rests ? 0.35 : 1), true, 32, pose, buffers, LightTexture.FULL_BRIGHT, Flora.Change.NONE);
            }
            case PUDDLE -> {
            }
        }
        pose.popPose();
        super.render(ash, yaw, partial, pose, buffers, light);
    }

    /** +Y를 보는 모델을 그 방향으로 돌린다. */
    private static void aim(PoseStack pose, Vec3 way) {
        pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Vector3f.XP.rotation((float) Math.acos(Mth.clamp(way.y / way.length(), -1, 1))));
    }

    private static void draw(String model, String skin, String clip, float time, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        Models.get(model).reset();
        Models.get(model).play(clip, time, true, 1);
        render(model, skin, size, pose, buffers, light);
    }

    private static void render(String model, String skin, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        if (size < 0.01F) return;
        pose.pushPose();
        pose.scale(size, size, size);
        Models.render(model, skin, pose, buffers, light);
        pose.popPose();
    }

    // ---- 등 뒤의 마른 가시 ----

    /** 등 뒤에서 비틀리며 돋아 떠 있다가, 겨눈 쪽으로 돌아서서 살짝 물러났다 날아가 박힌다. */
    private static void quill(ChlorisAsh ash, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float grown = Mth.clamp((ash.tickCount + partial - 4 - ChlorisAsh.QUILL_SPROUT * Math.abs(ash.number() - 4)) / 14, 0, 1);
        float age = ash.state() == 0 ? -1 : ash.stateAge(partial), size = QUILL * grown * (1 + 0.16F * Mth.sin(grown * Mth.PI));
        if (size < 0.02F) return;
        Vec3 here = new Vec3(Mth.lerp(partial, ash.xOld, ash.getX()), Mth.lerp(partial, ash.yOld, ash.getY()), Mth.lerp(partial, ash.zOld, ash.getZ())), held = Vec3.ZERO, out = new Vec3(0, 1, 0);
        if (ash.source() instanceof LivingEntity chloris) {
            Vec3 place = ChlorisAsh.quillPlace(Mth.rotLerp(partial, chloris.yBodyRotO, chloris.yBodyRot), ash.number()), body = chloris.getPosition(partial);
            held = body.add(place).add(0, 0.07 * Math.sin((ash.tickCount + partial) * 0.12 + ash.number()), 0).subtract(here);
            out = place.subtract(0, 1.9, 0).normalize();
        }
        double flown = age < ChlorisAsh.QUILL_AIM ? 0 : Math.min(1, (age - ChlorisAsh.QUILL_AIM) / ChlorisAsh.QUILL_FLIGHT);
        Vec3 way = held.scale(-1), spot = held;
        if (age >= 0 && way.lengthSqr() > 0.01) {
            way = way.normalize();
            double turned = ChlorisCue.ease(0, ChlorisAsh.QUILL_AIM - 1, age);
            out = out.scale(1 - turned).add(way.scale(turned)).normalize();
            // 끝이 땅에 닿게, 몸통의 길이만큼 뒤에 둔다.
            Vec3 end = way.scale(0.55 - QUILL_LONG);
            spot = held.scale(1 - flown * flown).add(end.scale(flown * flown)).subtract(way.scale(0.5 * turned * (1 - flown)));
        }
        float stuck = age - ChlorisAsh.QUILL_LANDED, gone = (float) ChlorisCue.ease(18, 30, stuck);
        pose.translate(spot.x, spot.y - gone * 0.6, spot.z);
        aim(pose, stuck > 0 ? out.add(0.16 * Math.exp(-stuck * 0.3) * Math.sin(stuck * 3), 0, 0) : out);
        pose.mulPose(Vector3f.YP.rotation((1 - grown) * 5 + ash.number() + (float) flown * 8));
        draw("chloris_quill", "chloris_quill", "idle", (ash.tickCount + partial) / 20, size * (1 - gone), pose, buffers, light);
    }

    // ---- 마른 꽃비 ----

    private static void blossom(ChlorisAsh ash, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        BoneModel flower = Models.get("chloris_dry_flower");
        flower.reset();
        float part = age / ChlorisAsh.BLOSSOM_FALL, over = age - ChlorisAsh.BLOSSOM_FALL;
        if (over < 0) {
            pose.translate(0.3 * Math.sin(age * 0.3), ChlorisAsh.BLOSSOM_HIGH * (1 - part * (0.4 + 0.6 * part)), 0.3 * Math.cos(age * 0.3));
            pose.mulPose(Vector3f.YP.rotation(age * 0.35F));
            pose.mulPose(Vector3f.XP.rotation(0.3F * Mth.sin(age * 0.3F)));
            flower.play("fall", age / 20, true, 1);
        } else flower.play("land", Math.min(0.49F, over / 20), false, 1);
        render("chloris_dry_flower", "chloris_dry_flower", 0.8F * (1 - (float) ChlorisCue.ease(6, 14, over)), pose, buffers, light);
    }

    // ---- 채찍이 가른 골 ----

    /** 갈라진 골의 양쪽에 흙덩이가 들려 있고, 그 사이에서 마른 가시가 휘감아 솟는다. */
    private static void furrow(ChlorisAsh ash, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        float up = (float) (ChlorisCue.ease(0, 3, age) * (1 - ChlorisCue.ease(56, 65, age))), pop = Math.max(0, Mth.sin(Math.min(1, age / 8) * Mth.PI));
        pose.mulPose(Vector3f.YP.rotationDegrees(-ash.getYRot()));
        BlockState ground = ash.level.getBlockState(new BlockPos(ash.getX(), ash.getY() - 0.4, ash.getZ()));
        BlockState clod = ground.getRenderShape() == RenderShape.MODEL ? ground.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : ground : Blocks.COARSE_DIRT.defaultBlockState();
        for (int i = 0; i < CLODS; i++) {
            double a = dice(ash.getId() + i), b = dice(ash.getId() * 3 + i), side = i % 2 == 0 ? 1 : -1;
            float size = (float) (0.24 + 0.22 * a) * up;
            if (size < 0.02F) continue;
            pose.pushPose();
            pose.translate((i / (CLODS - 1.0) - 0.5) * 1.7, 0.02 + 0.3 * pop * b, side * (0.4 + 0.18 * b));
            pose.mulPose(Vector3f.YP.rotation((float) a * 6));
            pose.mulPose(Vector3f.XP.rotation((float) (0.3 + 0.7 * b)));
            pose.scale(size, size * 1.15F, size);
            pose.translate(-0.5, -0.45, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(clod, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        BoneModel vines = Models.get("chloris_thorn_vines");
        vines.reset();
        float time = (age - 3) / 20;
        if (time < 0) return;
        if (age > 48) vines.play("wither", Math.min(1.39F, (age - 48) / 13), false, 1);
        else if (time < 0.6F) vines.play("grow", time * 2, false, 1);
        else vines.play("idle", time, true, 1);
        pose.mulPose(Vector3f.YP.rotation(ash.getId()));
        render("chloris_thorn_vines", "chloris_thorn_vines_ash", 0.34F, pose, buffers, light);
    }

    private static double dice(int seed) {
        double value = Math.sin(seed * 127.1 + 17.3) * 43758.5453;
        return value - Math.floor(value);
    }

    // ---- 불씨 ----

    /** 손을 떠난 불씨가 마른 꽃잎에 싸여 휘어 날아간다. */
    private static void spark(ChlorisAsh ash, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 place = ash.sparkPlace(partial);
        if (place == null) return;
        pose.translate(place.x, place.y, place.z);
        pose.mulPose(Vector3f.YP.rotation(age * 0.9F));
        pose.mulPose(Vector3f.XP.rotation(age * 0.7F));
        pose.translate(0, -0.22, 0);
        draw("chloris_twin_seed_ash", "chloris_twin_seed_ash", "idle", age / 20, 0.6F, pose, buffers, LightTexture.FULL_BRIGHT);
    }

    // ---- 감싸는 잎 ----

    /** 잎 여덟 장이 땅에서 일어나 여섯 번 덜컥거리며 닫힌다. 하늘이 닫힌 만큼 시간이 지난 것이다. */
    private static void leaves(ChlorisAsh ash, float age, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float close = closed(ash, partial), over = ash.state() == ChlorisAsh.CLOSING ? 0 : ash.stateAge(partial) / 20;
        boolean torn = ash.state() == ChlorisAsh.TORN, spat = ash.state() == ChlorisAsh.SPAT;
        float gone = torn ? (float) ChlorisCue.ease(0.75, 1.65, over) : spat ? (float) ChlorisCue.ease(0.6, 1.65, over) : 0;
        float chew = ash.state() == ChlorisAsh.SHUT ? Math.max(0, Mth.sin(over * 9)) : 0;
        int bright = Math.max(light, LightTexture.pack(5, 5));
        BoneModel leaf = Models.get("chloris_big_leaf");
        for (int i = 0; i < LEAVES; i++) {
            float angle = i * Mth.TWO_PI / LEAVES + 0.39F, risen = (float) ChlorisCue.ease(4 + i * 1.4, 32 + i, age);
            if (risen <= 0 || gone >= 1) continue;
            leaf.reset();
            leaf.play("close", close * LEAF_LENGTH, false, 1);
            // 찢기면 바깥으로 젖혀지며 시든다.
            if (torn) leaf.bone("w0").rotation[0] -= 43 * (float) ChlorisCue.ease(0, 1, over);
            pose.pushPose();
            pose.translate(Mth.sin(angle) * LEAF_AWAY, -LEAF_HIGH * (1 - risen) - 5 * gone, -Mth.cos(angle) * LEAF_AWAY);
            pose.mulPose(Vector3f.YP.rotation(-angle));
            pose.scale(1 - 0.1F * chew, 1 - 0.13F * chew, 1 - 0.1F * chew);
            Models.render("chloris_big_leaf", pose, buffers, bright);
            pose.popPose();
        }
    }

    private static float closed(ChlorisAsh ash, float partial) {
        if (ash.state() == ChlorisAsh.SHUT) return 1;
        if (ash.state() == ChlorisAsh.SPAT) return 1 - (float) ChlorisCue.ease(0, 9, ash.stateAge(partial));
        float whole = Mth.clamp((ash.tickCount - (ash.state() == ChlorisAsh.TORN ? ash.stateAge(0) : 0) + partial - ChlorisCue.LEAF_RISE) / Math.max(1, ash.number()), 0, 1);
        float steps = whole * JOLTS, step = (float) Math.floor(steps), part = steps - step;
        float jolt = whole > 0 && whole < 1 ? 0.012F * (float) (Math.exp(-part * 7) * Math.sin(part * 50)) : 0;
        float close = 0.95F * Math.min(1, (step + (step < JOLTS ? 0.55F * (float) ChlorisCue.ease(0, 0.3, part) + 0.45F * part : 0)) / JOLTS) + jolt;
        return Mth.clamp(ash.state() == ChlorisAsh.TORN ? close * (1 - (float) ChlorisCue.ease(0, 10, ash.stateAge(partial))) : close, 0, 1);
    }
}
