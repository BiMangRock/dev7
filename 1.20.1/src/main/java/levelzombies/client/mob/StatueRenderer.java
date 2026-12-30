package levelzombies.client.mob;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.PetrifyView;
import levelzombies.mob.Statue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** 원래 몹을 하나 만들어 움직이지 않는 채로 돌 무늬를 덮어 그린다. */
class StatueRenderer extends EntityRenderer<Statue> {
    private final Map<Statue, LivingEntity> models = new WeakHashMap<>();

    StatueRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(Statue statue) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Statue statue, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        LivingEntity model = models.get(statue);
        if (model == null || model.getType() != statue.shape()) {
            model = create(statue);
            if (model == null) return;
            models.put(statue, model);
            PetrifyView.markStatue(model);
        }
        model.yBodyRot = model.yBodyRotO = model.yHeadRot = model.yHeadRotO = statue.yBodyRot;
        model.setYRot(statue.yBodyRot);
        model.yRotO = statue.yBodyRot;
        entityRenderDispatcher.getRenderer(model).render(model, statue.yBodyRot, 1, pose, buffers, light);
    }

    private static LivingEntity create(Statue statue) {
        if (statue.shape() == EntityType.PLAYER) return new RemotePlayer((ClientLevel) statue.level(), new GameProfile(UUID.randomUUID(), "statue"));
        Entity entity = statue.shape().create(statue.level());
        return entity instanceof LivingEntity living ? living : null;
    }
}
