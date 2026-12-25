package levelzombies.client.mob;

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
        return "head_snake";
    }

    @Override
    String glow(HeadSnake snake) {
        return "head_snake_glow";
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
}
