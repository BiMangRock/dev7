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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.stream.IntStream;

/** 자라나는 가시, 뿌리 감옥, 가시밭, 검은 하늘 꽃과 거기서 떨어지는 것. 불타는 길과 독 방울은 장면으로만 그린다. */
class ChlorisBriarRenderer extends EntityRenderer<ChlorisBriar> {
    private static final float SPIKES = 0.52F;
    private static final float BRAMBLE = 0.56F;
    private static final float ROSE = 0.44F;
    private static final float CAGE = 0.5F;
    /** 하늘 꽃이 오므리기 시작하는 때와 다 사라지는 때 (초) */
    private static final double SKY_CLOSE = 4.7;
    private static final double SKY_GONE = 6.2;
    private static final float SKY = 1.42F;
    private static final float FALLING = 0.95F;
    /** 가시를 잇는 덩굴의 마디 수와 마디 하나의 길이 (블록) */
    private static final int LINKS = 7;
    private static final double LINK = 9.6 / 16;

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
        if (briar.form() == ChlorisBriar.Form.PATCH) vine(briar, time, left, pose, buffers, light);
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(briar.getYRot()));
        switch (briar.form()) {
            case PATCH -> patch(briar, time, left, pose, buffers, light);
            case BED -> {
                pose.pushPose();
                pose.scale(1, 0.6F, 1);
                grown("bramble", time * 1.2, 0.5F * left, pose, buffers, light);
                pose.popPose();
                for (int i = 0; i < 3; i++) rose(time - 0.3 - i * 0.15, i * 2.1, 12, i * 2, (0.5F - i * 0.07F) * left, pose, buffers, light);
            }
            case CAGE -> cage(briar, time, over, pose, buffers, light);
            case SKY -> sky(time, left, pose, buffers);
            case SPIKE -> {
                float part = Mth.clamp((briar.tickCount + partial) / ChlorisBriar.FALL_TICKS, 0, 1);
                pose.translate(0, (ChlorisBriar.SKY_ABOVE - 1) * (1 - part * part), 0);
                pose.mulPose(Vector3f.XP.rotationDegrees(-90));
                pose.scale(FALLING, FALLING, FALLING);
                Flora.draw("chloris_thorn", "chloris_thorn", null, 0, false, 1, pose, buffers, LightTexture.FULL_BRIGHT, Flora.Change.NONE);
            }
            case VENOM, FIRE -> {
            }
        }
        pose.popPose();
        super.render(briar, yaw, partial, pose, buffers, light);
    }

    /** 가시와 장미가 먼저 솟고, 자랄 자리에서는 땅이 떨린 뒤 큰 덩굴이 휘감으며 솟는다. */
    private static void patch(ChlorisBriar briar, float time, float left, PoseStack pose, MultiBufferSource buffers, int light) {
        float cracked = time - ChlorisBriar.CRACK_AT / 20F, regrown = time - ChlorisBriar.REGROW_AT / 20F;
        float small = (briar.grows() ? 1 - (float) ChlorisCue.ease(0, 0.4, regrown) : 1) * left;
        if (time > 0.3F && small > 0.1F) {
            grown("spikes", (time - 0.3) * 1.8, SPIKES * small, pose, buffers, light);
            for (int i = 0; i < (briar.grows() ? 1 : 2); i++) rose(time - 0.45 - i * 0.15, 2 + i * 2.6, 5, i * 2, (ROSE - i * 0.1F) * small, pose, buffers, light);
        }
        if (!briar.grows() || cracked < 0) return;
        double open = ChlorisCue.ease(0, 1, cracked);
        pose.pushPose();
        if (regrown < 0) pose.translate(0.03 * Math.sin(time * 60) * open, 0, 0);
        grown("bramble", regrown < 0 ? 0.1 + 0.12 * open : 0.22 + regrown * 1.5, BRAMBLE * left, pose, buffers, light);
        pose.popPose();
    }

    /** 바로 앞의 가시까지 땅을 넘실거리며 이어지는 덩굴 */
    private static void vine(ChlorisBriar briar, float time, float left, PoseStack pose, MultiBufferSource buffers, int light) {
        ChlorisBriar before = briar.before();
        float reached = (float) ChlorisCue.ease(0.35, 0.85, time);
        if (before == null || reached <= 0) return;
        Vec3 from = before.position().subtract(briar.position()), side = new Vec3(-from.z, 0, from.x).normalize();
        Vec3 last = from.add(0, 0.09, 0);
        for (int i = 1; i <= LINKS && i <= reached * LINKS + 0.01; i++) {
            double part = i / (double) LINKS;
            Vec3 next = from.scale(1 - part).add(side.scale(0.3 * Math.sin(part * Math.PI))).add(0, 0.09 + 0.34 * Math.abs(Math.sin(part * Math.PI * 2)), 0), gap = next.subtract(last);
            double length = Math.max(0.01, gap.length());
            pose.pushPose();
            pose.translate(last.x, last.y, last.z);
            pose.mulPose(Vector3f.YP.rotation((float) Math.atan2(gap.x, gap.z)));
            pose.mulPose(Vector3f.XP.rotation((float) -Math.asin(gap.y / length)));
            pose.mulPose(Vector3f.ZP.rotation(i * 1.3F));
            float thick = 0.78F * left;
            pose.scale(thick, thick, (float) (length / LINK * 1.18));
            if (thick > 0.02F) Flora.draw(Flora.name("vine_dark"), Flora.name("vine_dark"), null, 0, false, 1, pose, buffers, light, Flora.Change.NONE);
            pose.popPose();
            last = next;
        }
    }

    /** 감옥에 달린 봉오리 수가 남은 횟수다. 맞을 때마다 하나씩 진다. */
    private static void cage(ChlorisBriar briar, float time, float over, PoseStack pose, MultiBufferSource buffers, int light) {
        float risen = time - ChlorisBriar.CAGE_AT / 20F;
        if (risen < 0) return;
        List<String> lost = IntStream.range(0, Math.min(ChlorisBriar.CAGE_HITS, briar.hits())).mapToObj(i -> "h" + i).toList();
        String clip = over >= 0 ? "out" : risen < 1 ? "rise" : "idle";
        pose.scale(CAGE, CAGE, CAGE);
        Flora.draw(Flora.name("rose_cage"), Flora.name("rose_cage"), clip, over >= 0 ? over : risen, clip.equals("idle"), 20, pose, buffers, light, Flora.Change.hiding(lost));
    }

    /** 하늘에 뒤집혀 핀 꽃. 비가 그치면 꽃잎을 오므리며 올라간다. */
    private static void sky(float time, float left, PoseStack pose, MultiBufferSource buffers) {
        float size = SKY * left * (1 - (float) ChlorisCue.ease(SKY_CLOSE + 0.7, SKY_GONE, time));
        if (size < 0.02F) return;
        // 오므리는 모습도 몇 단계로 굳혀 쓴다.
        int closing = Math.round(12 * (float) ChlorisCue.ease(SKY_CLOSE, 5.9, time));
        Flora.Change change = closing == 0 ? Flora.Change.NONE : new Flora.Change("close" + closing, bones -> bones.bones().forEach((name, bone) -> {
            // q 뒤의 첫 숫자는 바깥부터 센 줄이다.
            if (name.matches("q\\d+")) bone.rotation[0] += 74 * closing / 12F * (1 - 0.2F * (name.charAt(1) - '0'));
        }));
        pose.translate(0, 2.5 * ChlorisCue.ease(5, SKY_GONE, time), 0);
        pose.mulPose(Vector3f.YP.rotation(time * 0.16F));
        pose.scale(size, size, size);
        boolean opens = time < 1.5F;
        Flora.draw(Flora.name("gloom_flower"), Flora.name("gloom_flower"), opens ? "open" : "idle", time, !opens, 16, pose, buffers, LightTexture.FULL_BRIGHT, change);
    }

    private static void rose(double grown, double angle, double away, double turn, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        if (grown <= 0) return;
        pose.pushPose();
        pose.translate(Math.sin(angle) * away / 16, 0, -Math.cos(angle) * away / 16);
        pose.mulPose(Vector3f.YP.rotation((float) turn));
        grown("rose_stem", grown, size, pose, buffers, light);
        pose.popPose();
    }

    /** part만큼 자란 모습. 다 자란 뒤에는 그대로 서 있다. */
    private static void grown(String name, double part, float size, PoseStack pose, MultiBufferSource buffers, int light) {
        if (size < 0.02F || part <= 0) return;
        pose.pushPose();
        pose.scale(size, size, size);
        Flora.draw(Flora.name(name), Flora.name(name), "grow", Math.min(1, part), false, 14, pose, buffers, light, Flora.Change.NONE);
        pose.popPose();
    }
}
