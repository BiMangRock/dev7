package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.mob.HeadSnake;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

class HeadSnakeRenderer extends FineRenderer<HeadSnake> {
    private final BoneModel bones;

    HeadSnakeRenderer(EntityRendererProvider.Context context) {
        super(context, 0.5F);
        bones = new BoneModel(context.getResourceManager(), "head_snake");
    }

    @Override
    BoneModel model(HeadSnake snake) {
        return bones;
    }

    @Override
    String texture(HeadSnake snake) {
        return "head_snake_" + snake.look().key;
    }

    @Override
    String glow(HeadSnake snake) {
        return texture(snake) + "_glow";
    }

    @Override
    void animate(HeadSnake snake, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        bones.play("idle", age / 20, true, 1);
        if (snake.deathTime > 0) {
            bones.play("die", (snake.deathTime + partial) / 20, false, 1);
            return;
        }
        bones.play("walk", walk * 0.09F, true, walkAmount);
        float time = (snake.tickCount - snake.actionStart() + partial) / 20;
        switch (snake.action()) {
            case DROP -> bones.play("drop", time, false, 1);
            case BITE -> bones.play("bite", time, false, Mth.clamp(time * 8, 0, 1));
            default -> {
            }
        }
    }

    /** 알이나 독 웅덩이에서 나온 새끼는 작다. */
    @Override
    protected void scale(HeadSnake snake, PoseStack pose, float partial) {
        super.scale(snake, pose, partial);
        shadowRadius = snake.isSmall() ? 0.3F : 0.5F;
        if (snake.isSmall()) {
            float size = HeadSnake.SMALL_SIZE * Mth.clamp((snake.tickCount + partial) / 10, 0.3F, 1);
            pose.scale(size, size, size);
        }
    }
}
