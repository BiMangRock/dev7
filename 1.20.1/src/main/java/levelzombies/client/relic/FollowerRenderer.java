package levelzombies.client.relic;

import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.HeadLabel;
import levelzombies.data.Kind;
import levelzombies.lord.Skill;
import levelzombies.relic.Breed;
import levelzombies.relic.Follower;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** 왕관의 부하. 종류에 맞는 몹의 모습을 빌려 그리고, 머리 위에 푸른 이름과 초록 체력바를 단다. */
final class FollowerRenderer extends EntityRenderer<Follower> {
    private static final double LABEL_RANGE = 24;
    private static final int NAME = 0xFF9BF0FF;

    FollowerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Follower follower) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Follower follower, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        LivingEntity puppet = follower.isGone() ? null : Puppets.of(follower);
        if (puppet == null) return;
        // 팔을 휘두르기 시작할 때 그 좀비의 공격 동작도 시작한다.
        if (follower.swinging && follower.swingTime <= 0 && follower.tickCount != follower.actedAt) {
            follower.actedAt = follower.tickCount;
            strike(follower);
        }
        Puppets.render(puppet, yaw, partial, pose, buffers, light);
        if (follower.isAlive() && Minecraft.renderNames() && entityRenderDispatcher.distanceToSqr(follower) < LABEL_RANGE * LABEL_RANGE) label(follower, pose, buffers);
    }

    private static void strike(Follower follower) {
        Kind kind = follower.breed().kind();
        if (follower.breed() == Breed.LORD) Puppets.act(follower, Skill.SMASH);
        else if (kind == Kind.TRIDENT) Puppets.act(follower, "throw", 0.8);
        else if (kind == Kind.STORM_TRIDENT) Puppets.act(follower, "storm", 0.85);
        else if (kind == Kind.KILLER) Puppets.act(follower, "slash", 0.8);
    }

    private void label(Follower follower, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0, follower.breed().height + 0.75, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(-0.022F, -0.022F, 0.022F);
        Component name = Component.literal("Lv" + follower.rank() + " ").append(follower.getName());
        HeadLabel.drawBar(pose.last().pose(), follower, 0, 0xFF1C5A2A, 0xFF3FBF5F, 0xFF9BF58A);
        int back = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255) << 24;
        getFont().drawInBatch(name, -getFont().width(name) / 2F, 0, NAME, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, back, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
