package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import levelzombies.LevelZombies;
import levelzombies.mob.LongStone;
import levelzombies.mob.StonePose;
import levelzombies.net.Stoned;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 오래 굳는 석화의 모습. 맞은 순간의 자세로 멈추고, 돌이 발에서 머리로 번진다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class StoneView {
    /** 돌이 머리끝까지 번지는 데 걸리는 시간 */
    private static final float SPREAD_TICKS = 45;
    /** 돌이 번지는 경계의 빛나는 띠 */
    private static final float EDGE = 0.07F;
    private static final Block[] SPROUTS = {Blocks.GRASS, Blocks.FERN, Blocks.DANDELION};

    /** @param from 굳기 시작한 때의 게임 시각 */
    private record Frozen(long from, StonePose pose) {
    }

    private static final Map<Integer, Frozen> FROZEN = new HashMap<>();
    /** 석상을 그리려고 만든, 월드에는 없는 몹 */
    private static final Map<LivingEntity, StonePose> OLD = new WeakHashMap<>();

    private StoneView() {
    }

    public static void receive(Stoned message) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (message.age() < 0) FROZEN.remove(message.entityId());
        else FROZEN.put(message.entityId(), new Frozen(level.getGameTime() - message.age(), message.pose()));
    }

    public static void markOld(LivingEntity model, StonePose pose) {
        OLD.put(model, pose);
    }

    @Nullable
    private static Frozen frozen(LivingEntity entity) {
        if (FROZEN.isEmpty()) return null;
        Frozen frozen = FROZEN.get(entity.getId());
        return frozen != null && entity.level.getEntity(entity.getId()) == entity ? frozen : null;
    }

    /** 자세가 멈춰 있는가 */
    public static boolean isStill(LivingEntity entity) {
        return OLD.containsKey(entity) || frozen(entity) != null;
    }

    /** 돌이 다 번져서 걸친 것까지 묻혔는가 */
    public static boolean isCovered(LivingEntity entity) {
        if (OLD.containsKey(entity)) return true;
        Frozen frozen = frozen(entity);
        return frozen != null && entity.level.getGameTime() - frozen.from > SPREAD_TICKS * 0.6F;
    }

    /** 몸을 그린 바로 뒤에 같은 모델을 돌 그림으로 덮어 그린다. */
    public static <T extends LivingEntity> void cover(T entity, EntityModel<T> model, ResourceLocation skin, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean old = OLD.containsKey(entity);
        Frozen frozen = old ? null : frozen(entity);
        if (!old && frozen == null) return;
        float age = old ? LongStone.OLD_TICKS : entity.level.getGameTime() - frozen.from + Minecraft.getInstance().getFrameTime();
        ResourceLocation stone = StoneSkins.of(skin, age >= LongStone.OLD_TICKS ? 2 : age >= LongStone.HARD_TICKS ? 1 : 0);
        RenderType type = RenderType.entityCutoutNoCull(stone);
        int overlay = OverlayTexture.pack(0, entity.hurtTime > 0);
        if (age >= SPREAD_TICKS) {
            model.renderToBuffer(pose, buffers.getBuffer(type), light, overlay, 1, 1, 1, 1);
            return;
        }
        Matrix4f back = new Matrix4f(pose.last().pose());
        back.invert();
        // 몹마다 줄여 그리는 크기가 달라서 발밑의 자리를 모델의 좌표로 잰다.
        float scale = scale(pose);
        float feet = 1.501F;
        float line = (entity.getBbHeight() * 1.2F + 0.2F) / scale * Mth.clamp(age / SPREAD_TICKS, 0, 1) - 0.1F;
        model.renderToBuffer(pose, new CutConsumer(buffers.getBuffer(type), back, feet, -100, line), light, overlay, 1, 1, 1, 1);
        model.renderToBuffer(pose, new CutConsumer(buffers.getBuffer(type), back, feet, line, line + EDGE / scale), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.85F, 1, 0.3F, 1);
    }

    private static float scale(PoseStack pose) {
        Vector4f up = new Vector4f(0, 1, 0, 0);
        up.transform(pose.last().pose());
        return Math.max(0.05F, Mth.sqrt(up.x() * up.x() + up.y() * up.y() + up.z() * up.z()));
    }

    // ---- 시간 멈추기 ----

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!entity.level.isClientSide) return;
        Frozen frozen = frozen(entity);
        if (frozen == null || entity.isDeadOrDying()) return;
        event.setCanceled(true);
        frozen.pose.hold(entity);
        LongStone.stopTime(entity);
        LongStone.fall(entity);
    }

    /** 오래된 석상의 머리에는 풀과 꽃이 자란다. */
    @SubscribeEvent
    public static void onRendered(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!OLD.containsKey(entity)) return;
        PoseStack pose = event.getPoseStack();
        float wide = entity.getBbWidth();
        for (int i = 0; i < 3; i++) {
            float size = 0.42F - i * 0.07F;
            double angle = i * 2.4 + entity.getBbHeight();
            pose.pushPose();
            pose.translate(Math.cos(angle) * wide * 0.2 * Math.min(1, i), entity.getBbHeight() * (entity.getBbHeight() > 1.2F ? 1.0 : 0.9), Math.sin(angle) * wide * 0.2 * Math.min(1, i));
            pose.scale(size, size, size);
            pose.translate(-0.5, -0.05, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(SPROUTS[i].defaultBlockState(), pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        FROZEN.clear();
    }

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void onReload(EntityRenderersEvent.AddLayers event) {
            StoneSkins.clear();
        }
    }
}
