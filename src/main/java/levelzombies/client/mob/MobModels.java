package levelzombies.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.LevelZombies;
import levelzombies.mob.Medusa;
import levelzombies.mob.ModMobs;
import levelzombies.mob.SmallSnake;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 메두사와 작은 뱀이 상태에 따라 취하는 자세 */
public final class MobModels {
    private MobModels() {
    }

    public abstract static class Animated<T extends LivingEntity> extends EntityModel<T> {
        public final BoneModel bones;
        private float partial;

        protected Animated(ResourceManager resources, String name) {
            super(RenderType::entityCutoutNoCull);
            bones = new BoneModel(resources, name);
        }

        protected abstract void animate(T entity, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch);

        @Override
        public void prepareMobModel(T entity, float walk, float walkAmount, float partial) {
            this.partial = partial;
        }

        @Override
        public void setupAnim(T entity, float walk, float walkAmount, float age, float headYaw, float headPitch) {
            bones.reset();
            animate(entity, walk, Math.min(1, walkAmount * 2.5F), age, partial, headYaw, headPitch);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            bones.render(pose, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    static final class MedusaModel extends Animated<Medusa> {
        MedusaModel(ResourceManager resources) {
            super(resources, "medusa");
        }

        @Override
        protected void animate(Medusa medusa, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            Medusa.Action action = medusa.action();
            float seconds = age / 20;
            boolean stoned = action == Medusa.Action.STONED;
            // 굳으면 동작이 멈춘다.
            if (stoned) seconds = medusa.actionStart() / 20F;
            bones.play("snakes_" + medusa.awakeSnakes(), seconds, true, 1);
            bones.play("idle", seconds, true, 1);
            if (stoned) return;
            bones.play("walk", walk * 0.09F, true, walkAmount);
            if (!action.clip.isEmpty()) {
                float time = (medusa.tickCount - medusa.actionStart() + partial) / 20;
                // 시선은 준비 자세에서 그대로 이어지므로 섞지 않는다.
                bones.play(action.clip, time, false, action == Medusa.Action.GAZE ? 1 : Mth.clamp(time * 8, 0, 1));
            }
            if (action == Medusa.Action.MOLT) return;
            BoneModel.Bone head = bones.bone("head");
            head.rotation[0] -= headPitch;
            head.rotation[1] -= headYaw;
        }
    }

    static final class SnakeModel extends Animated<SmallSnake> {
        SnakeModel(ResourceManager resources) {
            super(resources, "snake");
        }

        @Override
        protected void animate(SmallSnake snake, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            bones.play("idle", age / 20, true, 1);
            if (snake.isCoiled()) {
                float time = (snake.tickCount - snake.coilStart + partial) / 20;
                float wrap = bones.length("coil") / 3;
                if (time < wrap) bones.play("coil", time, false, 1);
                else bones.play("coil_hold", time - wrap, true, 1);
                // 고리의 가운데가 상대의 발에 오게 한다.
                bones.bone("root").position[0] += 6.6F;
                return;
            }
            bones.play("walk", walk * 0.12F, true, walkAmount);
            float bite = (snake.tickCount - snake.biteStart + partial) / 20;
            if (bite < bones.length("bite")) bones.play("bite", bite, false, Mth.clamp(bite * 8, 0, 1));
        }
    }

    /** 어두운 곳에서도 빛나는 눈과 보석 */
    public static final class Glow<T extends LivingEntity, M extends Animated<T>> extends RenderLayer<T, M> {
        private final RenderType type;

        public Glow(RenderLayerParent<T, M> parent, String texture) {
            super(parent);
            type = RenderType.eyes(texture(texture));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float walk, float walkAmount, float partial,
                           float age, float headYaw, float headPitch) {
            if (!entity.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
    }

    public static ResourceLocation texture(String name) {
        return LevelZombies.id("textures/entity/" + name + ".png");
    }

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void onRegister(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModMobs.MEDUSA.get(), MedusaRenderer::new);
            event.registerEntityRenderer(ModMobs.SNAKE.get(), SmallSnakeRenderer::new);
            event.registerEntityRenderer(ModMobs.CHLORIS.get(), ChlorisRenderer::new);
            event.registerEntityRenderer(ModMobs.HARD_CHLORIS.get(), ChlorisRenderer::new);
            event.registerEntityRenderer(ModMobs.CHLORIS_MIRAGE.get(), ChlorisRenderer::new);
            event.registerEntityRenderer(ModMobs.CHLORIS_SEED.get(), ChlorisSeedRenderer::new);
            event.registerEntityRenderer(ModMobs.CHLORIS_FLOWER.get(), ChlorisFlowerRenderer::new);
            event.registerEntityRenderer(ModMobs.POLLEN_POUCH.get(), PollenRenderers.Pouch::new);
            event.registerEntityRenderer(ModMobs.POLLEN_CLOUD.get(), PollenRenderers.Cloud::new);
            event.registerEntityRenderer(ModMobs.STATUE.get(), StatueRenderer::new);
            event.registerEntityRenderer(ModMobs.DEAD_LORD.get(), LordRenderer::new);
            event.registerEntityRenderer(ModMobs.LORD_PROP.get(), LordPropRenderer::new);
            event.registerEntityRenderer(ModMobs.HARD_MEDUSA.get(), HardMedusaRenderer::new);
            event.registerEntityRenderer(ModMobs.HEAD_SNAKE.get(), HeadSnakeRenderer::new);
            event.registerEntityRenderer(ModMobs.STONE_SOLDIER.get(), StoneSoldierRenderer::new);
            event.registerEntityRenderer(ModMobs.GARDEN_STATUE.get(), GardenStatueRenderer::new);
            event.registerEntityRenderer(ModMobs.JACK.get(), JackRenderer::new);
            event.registerEntityRenderer(ModMobs.HARD_JACK.get(), JackRenderer::new);
            event.registerEntityRenderer(ModMobs.JACK_CLONE.get(), JackRenderer::new);
            event.registerEntityRenderer(ModMobs.JACK_PROP.get(), JackPropRenderer::new);
            event.registerEntityRenderer(ModMobs.TRICK_BOX.get(), TrickBoxRenderer::new);
            event.registerEntityRenderer(ModMobs.DAWN_PRIEST.get(), DawnRenderer::new);
            event.registerEntityRenderer(ModMobs.DAWN_FOLLOWER.get(), FollowerRenderer::new);
            event.registerEntityRenderer(ModMobs.DAWN_PROP.get(), DawnPropRenderer::new);
        }
    }
}
