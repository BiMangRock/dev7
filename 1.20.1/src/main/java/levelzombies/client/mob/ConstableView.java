package levelzombies.client.mob;

import levelzombies.LevelZombies;
import levelzombies.bounty.Constables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** 포졸이 된 주민은 옷만이 아니라 몸 전체를 포졸 모델로 바꿔 그린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ConstableView {
    private static final String MODEL = "bounty_constable";
    /** 이만큼 가까이 가면 전단을 들어 보인다. */
    private static final double NEAR = 6;

    @Nullable
    private static ConstableRenderer renderer;

    private ConstableView() {
    }

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            Minecraft game = Minecraft.getInstance();
            renderer = new ConstableRenderer(new EntityRendererProvider.Context(game.getEntityRenderDispatcher(), game.getItemRenderer(), game.getBlockRenderer(), game.gameRenderer.itemInHandRenderer, game.getResourceManager(), game.getEntityModels(), game.font));
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        if (renderer == null || event.getRenderer() == renderer || !(event.getEntity() instanceof Villager villager) || villager.isBaby() || !Constables.isConstable(villager)) return;
        event.setCanceled(true);
        renderer.render(villager, 0, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    private static final class ConstableRenderer extends FineRenderer<Villager> {
        private static final Map<Villager, float[]> SHOWING = new WeakHashMap<>();
        private final BoneModel bones;

        private ConstableRenderer(EntityRendererProvider.Context context) {
            super(context, 0.5F);
            bones = new BoneModel(context.getResourceManager(), MODEL);
        }

        @Override
        BoneModel model(Villager villager) {
            return bones;
        }

        @Override
        String texture(Villager villager) {
            return MODEL;
        }

        @Nullable
        @Override
        String glow(Villager villager) {
            return null;
        }

        /** 0이면 내리고 있고 1이면 들어 보이고 있다. 셋째는 지난번에 본 시각 */
        private static float showing(Villager villager, float now) {
            float[] state = SHOWING.computeIfAbsent(villager, one -> new float[]{0, now});
            boolean want = Minecraft.getInstance().player != null && villager.distanceToSqr(Minecraft.getInstance().player) < NEAR * NEAR && !villager.isSleeping();
            state[0] = Mth.clamp(state[0] + (want ? 1 : -1) * Mth.clamp(now - state[1], 0, 5) / 10, 0, 1);
            state[1] = now;
            return state[0] * state[0] * (3 - 2 * state[0]);
        }

        @Override
        void animate(Villager villager, BoneModel bones, float walk, float walkAmount, float age, float partial, float headYaw, float headPitch) {
            float now = villager.tickCount + partial;
            bones.play("idle", now / 20 + villager.getId() % 7, true, 1);
            if (walkAmount > 0.01F) bones.play("walk", walk * 0.09F, true, walkAmount);
            float show = showing(villager, now);
            if (show > 0) bones.play("show", now / 20, true, show);
            BoneModel.Bone head = bones.bone("head");
            head.rotation[1] -= Mth.clamp(headYaw, -60, 60);
            head.rotation[0] -= headPitch;
            // 고개를 젓는 것은 주민의 원래 버릇이다.
            if (villager.getUnhappyCounter() > 0) head.rotation[1] += 14 * Mth.sin(now * 0.9F);
        }
    }
}
