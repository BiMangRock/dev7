package levelzombies.client.mob;

import levelzombies.mob.SmallSnake;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

class SmallSnakeRenderer extends MobRenderer<SmallSnake, MobModels.SnakeModel> {
    SmallSnakeRenderer(EntityRendererProvider.Context context) {
        super(context, new MobModels.SnakeModel(context.getResourceManager()), 0.3F);
        addLayer(new MobModels.Glow<>(this, "snake_glow"));
    }

    @Override
    public ResourceLocation getTextureLocation(SmallSnake snake) {
        return MobModels.texture("snake");
    }
}
