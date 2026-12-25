package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.dawn.Follower;
import levelzombies.dawn.Follower.Act;
import levelzombies.dawn.Follower.Kind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 여명 교단의 신도 여섯 */
final class FollowerRenderer extends FineRenderer<Follower> {
    private static final float BLEND = 0.25F;
    /** 하늘로 올라가다 사라지기 시작하는 때 */
    private static final float FADE = 64;

    private final Map<Kind, BoneModel> models = new EnumMap<>(Kind.class);
    private final Map<Follower, Blend> blends = new WeakHashMap<>();

    FollowerRenderer(EntityRendererProvider.Context context) {
        super(context, 0.4F);
        for (Kind kind : Kind.values()) models.put(kind, new BoneModel(context.getResourceManager(), "dawn_" + kind.id()));
    }

    @Override
    BoneModel model(Follower entity) {
        return models.get(entity.kind());
    }

    @Override
    String texture(Follower entity) {
        return "dawn_" + entity.kind().id();
    }

    @Override
    String glow(Follower entity) {
        return texture(entity) + "_glow";
    }

    @Override
    int overlay(Follower entity, int normal) {
        return OverlayTexture.pack(OverlayTexture.u(entity.doing() == Act.FLOAT ? 0.45F : entity.hurtTime * 0.05F), OverlayTexture.v(false));
    }

    @Override
    protected int getBlockLightLevel(Follower entity, BlockPos place) {
        return Math.max(11, super.getBlockLightLevel(entity, place));
    }

    @Override
    protected void scale(Follower entity, PoseStack pose, float partial) {
        super.scale(entity, pose, partial);
        if (entity.doing() != Act.FLOAT) return;
        float left = 1 - Mth.clamp((entity.tickCount - entity.actStart() + partial - FADE) / (Follower.ASCEND_TICKS - FADE), 0, 1);
        pose.scale(left, left, left);
    }

    @Override
    void animate(Follower entity, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        Act act = entity.doing();
        float now = entity.tickCount + partial, time = Math.max(0, now - entity.actStart()) / 20;
        // 저마다 다른 때에 숨을 쉰다.
        bones.play("idle", age / 20 + entity.getId() % 7 * 0.37F, true, 1);
        if (act == Act.IDLE) bones.play("walk", walk * 0.09F, true, walkAmount);
        else bones.play(act.clip(), time, act != Act.ACT && act != Act.PUSHED, 1);
        if (entity.hurtTime > 0 && act != Act.FLOAT) bones.play("hurt", (10 - entity.hurtTime + partial) / 20, false, Mth.sin((entity.hurtTime - partial) / 10 * Mth.PI));
        blends.computeIfAbsent(entity, key -> new Blend()).apply(bones, act, now, BLEND);
        if (act == Act.FLOAT || act == Act.PUSHED) return;
        BoneModel.Bone head = bones.bone("head");
        head.rotation[0] -= headPitch * 0.7F;
        head.rotation[1] -= headYaw * 0.7F;
    }
}
