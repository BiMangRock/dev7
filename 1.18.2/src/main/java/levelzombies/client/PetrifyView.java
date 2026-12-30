package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.mob.SmallSnake;
import levelzombies.net.Petrified;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** 석화가 쌓인 몸과 화면, 발에 감긴 뱀 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class PetrifyView {
    private static final ResourceLocation STONE = new ResourceLocation("textures/block/stone.png");
    private static final RenderType[] STAGES = {stone(1), stone(2), stone(3)};
    private static final int BAR_WIDTH = 60;
    private static final int BANDS = 6;

    private static final Map<Integer, Integer> AMOUNTS = new HashMap<>();
    /** 석상을 그리려고 만든, 월드에는 없는 몹 */
    private static final Set<LivingEntity> STATUES = Collections.newSetFromMap(new WeakHashMap<>());

    private PetrifyView() {
    }

    private static RenderType stone(int stage) {
        return RenderType.entityCutoutNoCull(LevelZombies.id("textures/effect/stone_" + stage + ".png"));
    }

    public static void receive(Petrified message) {
        if (message.percent() == 0) AMOUNTS.remove(message.entityId());
        else AMOUNTS.put(message.entityId(), message.percent());
    }

    public static void markStatue(LivingEntity entity) {
        STATUES.add(entity);
    }

    /** 몸에 덮을 돌 무늬. 없으면 null */
    @Nullable
    public static RenderType overlay(LivingEntity entity) {
        if (isStatue(entity)) return STAGES[2];
        int amount = AMOUNTS.getOrDefault(entity.getId(), 0);
        return amount >= 60 ? STAGES[1] : amount >= 30 ? STAGES[0] : null;
    }

    /** 완전히 굳었으면 갑옷과 털까지 돌 속에 묻힌다. */
    public static boolean isStatue(LivingEntity entity) {
        return STATUES.contains(entity) || entity.level.getEntity(entity.getId()) == entity && AMOUNTS.getOrDefault(entity.getId(), 0) >= 100;
    }

    private static boolean isBound(LocalPlayer player) {
        return !player.level.getEntitiesOfClass(SmallSnake.class, player.getBoundingBox().inflate(1), snake -> snake.isAlive() && snake.coiled() == player).isEmpty();
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!(event.getPlayer() instanceof LocalPlayer player)) return;
        boolean bound = isBound(player);
        if (bound) {
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
        }
        if (bound || AMOUNTS.getOrDefault(player.getId(), 0) >= 60) event.getInput().jumping = false;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || game.player == null || game.options.hideGui) return;
        int amount = AMOUNTS.getOrDefault(game.player.getId(), 0);
        if (amount <= 0 || !game.player.isAlive()) return;
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        PoseStack pose = event.getMatrixStack();
        if (amount >= 30 && game.options.getCameraType().isFirstPerson()) edges(pose, width, height, amount);

        int left = (width - BAR_WIDTH) / 2;
        int top = height / 2 + 14;
        GuiComponent.fill(pose, left - 1, top - 1, left + BAR_WIDTH + 1, top + 4, 0xC0000000);
        GuiComponent.fill(pose, left, top, left + BAR_WIDTH * amount / 100, top + 3, amount >= 60 ? 0xFFC8FF5A : 0xFF9AA3AD);
        // 굳은 동안에는 어떻게 풀려나는지 알려 준다.
        TranslatableComponent text = amount >= 100 ? new TranslatableComponent("levelzombies.petrify.struggle")
                : new TranslatableComponent("levelzombies.petrify.amount", amount);
        game.font.drawShadow(pose, text, (width - game.font.width(text)) / 2F, top + 7, 0xFFFFFF);
    }

    /** 돌이 화면 가장자리에서 안쪽으로 자라난다. */
    private static void edges(PoseStack pose, int width, int height, int amount) {
        int depth = height * (amount - 10) / 400;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, STONE);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < BANDS; i++) {
            int near = depth * i / BANDS;
            int far = depth * (i + 1) / BANDS;
            int alpha = 230 * (BANDS - i) / BANDS;
            quad(buffer, matrix, near, near, width - near, far, alpha);
            quad(buffer, matrix, near, height - far, width - near, height - near, alpha);
            quad(buffer, matrix, near, far, far, height - far, alpha);
            quad(buffer, matrix, width - far, far, width - near, height - far, alpha);
        }
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x0, float y0, float x1, float y1, int alpha) {
        float tile = 32;
        buffer.vertex(matrix, x0, y1, 0).uv(x0 / tile, y1 / tile).color(255, 255, 255, alpha).endVertex();
        buffer.vertex(matrix, x1, y1, 0).uv(x1 / tile, y1 / tile).color(255, 255, 255, alpha).endVertex();
        buffer.vertex(matrix, x1, y0, 0).uv(x1 / tile, y0 / tile).color(255, 255, 255, alpha).endVertex();
        buffer.vertex(matrix, x0, y0, 0).uv(x0 / tile, y0 / tile).color(255, 255, 255, alpha).endVertex();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        AMOUNTS.clear();
    }
}
