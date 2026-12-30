package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Gesture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.WeakHashMap;

/** 여명 교단의 교주와 얼굴 없는 빛의 거신 */
final class DawnRenderer extends FineRenderer<DawnPriest> {
    private static final float TITAN = 1.8F;
    private static final float BLEND = 0.35F;
    private static final float HALO_OUT = 14;
    private static final float HALO_IN = -20;

    private final BoneModel priest;
    private final BoneModel titan;
    private final Map<DawnPriest, Blend> blends = new WeakHashMap<>();

    DawnRenderer(EntityRendererProvider.Context context) {
        super(context, 0.7F);
        priest = new BoneModel(context.getResourceManager(), "dawn_priest");
        titan = new BoneModel(context.getResourceManager(), "dawn_titan");
    }

    /** 아직 내려오지 않은 신은 보이지 않는다. */
    @Override
    public boolean shouldRender(DawnPriest entity, Frustum view, double x, double y, double z) {
        return !entity.isHidden() && super.shouldRender(entity, view, x, y, z);
    }

    @Override
    BoneModel model(DawnPriest entity) {
        return entity.isTitan() ? titan : priest;
    }

    @Override
    String texture(DawnPriest entity) {
        return entity.mask();
    }

    @Override
    String glow(DawnPriest entity) {
        return entity.mask() + "_glow";
    }

    /** 다치면 붉어지지 않고 금 사이로 빛이 새어 하얘진다. */
    @Override
    int overlay(DawnPriest entity, int normal) {
        return OverlayTexture.pack(OverlayTexture.u(entity.hurtTime * 0.035F), OverlayTexture.v(false));
    }

    @Override
    protected int getBlockLightLevel(DawnPriest entity, BlockPos place) {
        return 15;
    }

    @Override
    protected void scale(DawnPriest entity, PoseStack pose, float partial) {
        super.scale(entity, pose, partial);
        if (entity.isTitan()) pose.scale(TITAN, TITAN, TITAN);
    }

    private record Doing(Gesture gesture, int start) {
    }

    @Override
    void animate(DawnPriest entity, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        float now = entity.tickCount + partial, time = Math.max(0, now - entity.gestureStart()) / 20;
        Gesture gesture = entity.gesture();
        if (!bones.has(gesture.clip)) gesture = Gesture.IDLE;
        // 한 번뿐인 몸짓이 끝나면 그 자세로 이어지는 몸짓을 한다.
        if (!gesture.loops && time > bones.length(gesture.clip)) {
            time -= bones.length(gesture.clip);
            gesture = gesture.held();
        }
        bones.play("idle", age / 20, true, 1);
        bones.play(gesture.clip, gesture == Gesture.IDLE ? age / 20 : time, gesture.loops, 1);
        blends.computeIfAbsent(entity, key -> new Blend()).apply(bones, new Doing(gesture, gesture.loops ? 0 : entity.gestureStart()), now, BLEND);
        bones.bone("halo1").rotation[2] += age / 20 * HALO_OUT % 360;
        bones.bone("halo2").rotation[2] += age / 20 * HALO_IN % 360;
        if (gesture != Gesture.TIRED && gesture != Gesture.FALLEN && gesture != Gesture.COCOON) bones.bone("head").rotation[0] -= headPitch * 0.5F;
    }
}
