package levelzombies.client.look;

import levelzombies.client.mob.MobModels;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.ArmorStand;

/** [응급 토템]. 모습은 바닥 도안(fx/SkillFigures의 totem)이 그리므로 갑옷 거치대만 감춘다. */
final class TotemRenderer extends EntityRenderer<ArmorStand> {
    TotemRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.6F;
    }

    @Override
    public ResourceLocation getTextureLocation(ArmorStand stand) {
        return MobModels.texture("healing_totem");
    }
}
