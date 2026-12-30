package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.dawn.Follower;
import levelzombies.dawn.Pilgrim;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 떠도는 신자. 주민과 나누는 말풍선과 하늘에서 내려오는 두건까지 그린다. */
final class PilgrimRenderer extends FollowerRenderer {
    private static final double RANGE = 24;
    private static final double OVER_HEAD = 2.45;

    private final BoneModel cowl;

    PilgrimRenderer(EntityRendererProvider.Context context) {
        super(context);
        cowl = HostageRenderer.cowl(context);
    }

    @Override
    public void render(Follower follower, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(follower, yaw, partial, pose, buffers, light);
        Pilgrim pilgrim = (Pilgrim) follower;
        if (!pilgrim.isAlive() || entityRenderDispatcher.distanceToSqr(pilgrim) > RANGE * RANGE) return;
        Entity partner = pilgrim.partner();
        Pilgrim.Speech speech = pilgrim.speech();
        if (speech != null && speech.mine()) Caption.say(pose, buffers, OVER_HEAD, speech.key(), Caption.LIGHT);
        if (partner == null) return;
        Vec3 gap = partner.getPosition(partial).subtract(pilgrim.getPosition(partial));
        pose.pushPose();
        pose.translate(gap.x, gap.y, gap.z);
        // 두건을 쓰면 뾰족한 끝에 가리지 않게 더 위에 띄운다.
        double above = pilgrim.scene() == Pilgrim.Scene.TALK && pilgrim.sceneAge() >= Pilgrim.HOODED_AT ? 0.45 : 0;
        if (speech != null && !speech.mine()) Caption.say(pose, buffers, OVER_HEAD + above, speech.key(), Caption.PAPER);
        float fall = (pilgrim.sceneAge() + partial - Pilgrim.HOOD_FROM) / (Pilgrim.HOODED_AT - Pilgrim.HOOD_FROM);
        if (pilgrim.scene() == Pilgrim.Scene.TALK && fall > 0 && fall < 1) {
            pose.translate(0, Mth.lerp(fall * fall * (3 - 2 * fall), 4.1, 1.9), 0);
            pose.mulPose(Vector3f.YP.rotationDegrees(180 - partner.getYRot()));
            HostageRenderer.drop(cowl, pose, buffers, LightTexture.FULL_BRIGHT, 0, 1);
        }
        pose.popPose();
    }
}
