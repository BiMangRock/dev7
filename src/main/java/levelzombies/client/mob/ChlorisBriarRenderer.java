package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.mob.ChlorisBriar;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** 자라나는 가시, 뿌리 감옥, 가시밭, 검은 하늘 꽃과 거기서 떨어지는 것. 불타는 길은 장면으로만 그린다. */
class ChlorisBriarRenderer extends EntityRenderer<ChlorisBriar> {
    private static final float CAGE = 0.72F;
    private static final float BED = 0.6F;
    private static final float SKY = 1.7F;
    private static final float FALLING = 0.75F;
    private static final float VINES = 0.42F;
    private static final float SMALL = 0.4F;

    ChlorisBriarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ChlorisBriar briar) {
        return MobModels.texture("chloris_thorns");
    }

    @Override
    public void render(ChlorisBriar briar, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = (briar.tickCount + partial) / 20, over = briar.overAge(partial) / 20;
        float left = over < 0 ? 1 : 1 - (float) ChlorisCue.ease(0, 0.55, over);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(briar.getYRot()));
        switch (briar.form()) {
            case PATCH -> patch(briar, time, over, left, pose, buffers, light);
            case BED -> {
                grow("chloris_briar", time, 1);
                draw("chloris_briar", BED * left, pose, buffers, light);
            }
            case CAGE -> {
                BoneModel cage = Models.get("chloris_cage");
                cage.reset();
                float risen = time - ChlorisBriar.CAGE_AT / 20F;
                if (risen < 0) cage.play("crack", time, false, 1);
                else if (risen < 1) cage.play("rise", risen, false, 1);
                else cage.play("idle", risen, true, 1);
                draw("chloris_cage", CAGE * left, pose, buffers, light);
            }
            case SKY -> {
                float open = Mth.clamp(time / 0.6F, 0, 1) * left;
                pose.mulPose(Vector3f.YP.rotation(time * 0.25F));
                Models.get("chloris_dark_flower").reset();
                Models.get("chloris_dark_flower").play("open", Math.min(2.99F, time * 1.8F), false, 1);
                draw("chloris_dark_flower", SKY * open, pose, buffers, LightTexture.FULL_BRIGHT);
            }
            case VENOM, SPIKE -> {
                float part = Mth.clamp((briar.tickCount + partial) / ChlorisBriar.FALL_TICKS, 0, 1);
                boolean venom = briar.form() == ChlorisBriar.Form.VENOM;
                String name = venom ? "chloris_venom" : "chloris_thorn";
                pose.translate(0, (ChlorisBriar.SKY_ABOVE - 1) * (1 - part * part), 0);
                if (!venom) pose.mulPose(Vector3f.XP.rotationDegrees(-90));
                Models.get(name).reset();
                Models.get(name).play("idle", time, true, 1);
                draw(name, FALLING, pose, buffers, LightTexture.FULL_BRIGHT);
            }
            case FIRE -> {
            }
        }
        pose.popPose();
        super.render(briar, yaw, partial, pose, buffers, light);
    }

    /** 작은 가시가 먼저 솟고, 자랄 자리에서는 땅이 갈라진 뒤 큰 가시가 휘감으며 솟는다. */
    private static void patch(ChlorisBriar briar, float time, float over, float left, PoseStack pose, MultiBufferSource buffers, int light) {
        float cracked = time - ChlorisBriar.CRACK_AT / 20F, regrown = time - ChlorisBriar.REGROW_AT / 20F;
        float small = briar.grows() ? 1 - (float) ChlorisCue.ease(0, 0.5, regrown) : 1;
        if (time > 0.3F && small > 0.02F) {
            grow("chloris_thorns", time - 0.3F, 0.8F);
            draw("chloris_thorns", SMALL * small * left, pose, buffers, light);
        }
        if (!briar.grows() || cracked < 0) return;
        BoneModel vines = Models.get("chloris_thorn_vines");
        vines.reset();
        if (over >= 0) vines.play("wither", Math.min(1.39F, over), false, 1);
        else if (regrown < 0) vines.play("warn", cracked, false, 1);
        else if (regrown < 1.19F) vines.play("grow", regrown, false, 1);
        else vines.play("idle", regrown, true, 1);
        draw("chloris_thorn_vines", VINES, pose, buffers, light);
    }

    /** 다 자랄 때까지 grow를, 그다음부터 idle을 되풀이한다. */
    private static void grow(String name, float time, float grown) {
        BoneModel model = Models.get(name);
        model.reset();
        if (time < grown) model.play("grow", time, false, 1);
        else model.play("idle", time, true, 1);
    }

    private static void draw(String name, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        if (size < 0.01F) return;
        pose.pushPose();
        pose.scale(size, size, size);
        Models.render(name, pose, buffers, light);
        pose.popPose();
    }
}
