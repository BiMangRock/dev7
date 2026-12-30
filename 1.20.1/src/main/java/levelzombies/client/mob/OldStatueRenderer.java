package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.StoneView;
import levelzombies.mob.OldStatue;
import levelzombies.mob.StonePose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** 원래 몹을 하나 만들어 굳은 순간의 자세로 세우고 이끼 낀 돌로 그린다. */
class OldStatueRenderer extends EntityRenderer<OldStatue> {
    private record Model(CompoundTag shape, LivingEntity mob, StonePose pose) {
    }

    private final Map<OldStatue, Model> models = new WeakHashMap<>();

    OldStatueRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(OldStatue statue) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(OldStatue statue, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Model model = models.get(statue);
        if (model == null || !model.shape.equals(statue.shape())) {
            if (!(statue.type().create(statue.level()) instanceof LivingEntity mob)) return;
            mob.load(statue.shape().getCompound("Looks"));
            model = new Model(statue.shape(), mob, StonePose.load(statue.shape().getCompound("Pose")));
            models.put(statue, model);
            StoneView.markOld(mob, model.pose);
        }
        LivingEntity mob = model.mob;
        model.pose.hold(mob);
        model.pose.turn(mob, statue.yBodyRot);
        mob.setPos(statue.position());
        entityRenderDispatcher.getRenderer((Entity) mob).render(mob, statue.yBodyRot, 1, pose, buffers, light);
    }
}
