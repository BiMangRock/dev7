package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.mob.SmallSnake;
import levelzombies.mob.SnakeMove;
import levelzombies.mob.SnakeStage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/** 자라는 뱀. 몸의 마디마다 월드에서의 방향을 직접 정하므로 몸 전체를 돌리지 않는다. */
class SmallSnakeRenderer extends FineRenderer<SmallSnake> {
    private static final float BLEND = 0.3F;
    private static final float[] SHADOW = {0.3F, 0.4F, 0.6F, 1.2F};

    private record Doing(SnakeStage stage, SnakeMove move) {
    }

    private final BoneModel[] models = new BoneModel[SnakeStage.values().length];
    private final SnakePose[] poses = new SnakePose[models.length];
    private final Map<SmallSnake, Blend> blends = new WeakHashMap<>();

    SmallSnakeRenderer(EntityRendererProvider.Context context) {
        super(context, 0.3F);
        ResourceManager resources = context.getResourceManager();
        for (SnakeStage stage : SnakeStage.values()) {
            models[stage.ordinal()] = new BoneModel(resources, stage.model);
            poses[stage.ordinal()] = new SnakePose(models[stage.ordinal()], stage);
        }
    }

    @Override
    BoneModel model(SmallSnake snake) {
        return models[snake.stage().ordinal()];
    }

    @Override
    String texture(SmallSnake snake) {
        return snake.stage().model;
    }

    @Override
    String glow(SmallSnake snake) {
        return snake.stage().model + "_glow";
    }

    /** 막 자랐을 때는 허물에서 빠져나오며 부풀어 오른다. */
    private float size(SmallSnake snake, float partial) {
        float grown = (snake.tickCount - snake.grownAt + partial) / 20;
        float size = snake.size();
        if (grown > 0.9F || snake.stage() == SnakeStage.BABY) return size;
        float part = Mth.clamp(grown / 0.7F, 0, 1);
        return size * Mth.lerp(part * part * (3 - 2 * part), 0.62F, 1) * (1 + 0.1F * Mth.sin(part * Mth.PI));
    }

    @Override
    void animate(SmallSnake snake, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
        poses[snake.stage().ordinal()].apply(snake, partial, size(snake, partial));
        blends.computeIfAbsent(snake, key -> new Blend()).apply(bones, new Doing(snake.stage(), snake.move()), snake.tickCount + partial, BLEND);
    }

    @Override
    public void render(SmallSnake snake, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // 땅속을 지나는 동안은 그리지 않는다.
        if (snake.isHidden()) return;
        shadowRadius = snake.isBuried() ? 0 : SHADOW[snake.stage().ordinal()];
        super.render(snake, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void setupRotations(SmallSnake snake, PoseStack pose, float age, float yaw, float partial) {
    }

    @Override
    protected void scale(SmallSnake snake, PoseStack pose, float partial) {
        super.scale(snake, pose, partial);
        float size = size(snake, partial);
        pose.scale(size, size, size);
    }

    /** 광폭해질수록 붉게 달아오른다. */
    @Override
    float warmth(SmallSnake snake) {
        int rage = snake.rage();
        return rage == 0 ? 0 : rage * (0.11F + 0.03F * Mth.sin(snake.tickCount * 0.45F));
    }

    /** 땅속에 있어도 위에서 받는 빛으로 그린다. */
    private static BlockPos lit(SmallSnake snake, BlockPos pos) {
        return snake.move() == SnakeMove.BURST || snake.move() == SnakeMove.DIG ? BlockPos.containing(snake.movePlace().add(0, 1.2, 0)) : pos;
    }

    @Override
    protected int getSkyLightLevel(SmallSnake snake, BlockPos pos) {
        return super.getSkyLightLevel(snake, lit(snake, pos));
    }

    @Override
    protected int getBlockLightLevel(SmallSnake snake, BlockPos pos) {
        return super.getBlockLightLevel(snake, lit(snake, pos));
    }
}
