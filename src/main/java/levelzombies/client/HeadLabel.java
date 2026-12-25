package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 머리 위의 등급, 이름, 레벨, 체력바, 신화와 상위 스킬 그림 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class HeadLabel {
    static final double RANGE = 24;
    private static final int BAR_WIDTH = 60;

    private HeadLabel() {
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Zombie)) return;
        ZombieSync info = ClientZombies.get(entity);
        Minecraft game = Minecraft.getInstance();
        if (info == null || !entity.isAlive() || !Minecraft.renderNames() || entity.isInvisibleTo(game.player)
                || !isInRange(entity, info)) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, (entity.getBbHeight() + 0.65) * info.bodyScale(), 0);
        pose.mulPose(game.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);

        drawBar(pose.last().pose(), entity.getHealth() / entity.getMaxHealth(),
                info.barrier() / (entity.getMaxHealth() * info.healthScale()));
        Font font = game.font;
        Component title = ZombieText.title(entity, info);
        int background = (int) (game.options.getBackgroundOpacity(0.25F) * 255) << 24;
        font.drawInBatch(title, -font.width(title) / 2F, 0, 0xFFFFFFFF, false, pose.last().pose(),
                event.getMultiBufferSource(), false, background, LightTexture.FULL_BRIGHT);

        AbilityIcons.drawAbove(pose, event.getMultiBufferSource(), info);

        // 체력바보다 조금 앞에 숫자를 쓴다.
        pose.translate(0, 11.5, -0.1);
        pose.scale(0.6F, 0.6F, 1);
        String health = ZombieText.health(entity, info);
        font.drawInBatch(health, -font.width(health) / 2F, 0, 0xFFFFFFFF, false, pose.last().pose(),
                event.getMultiBufferSource(), false, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** 이름표를 단 좀비는 위 글에 이름이 들어가므로 게임의 이름표는 숨긴다. */
    @SubscribeEvent
    public static void onNameplate(RenderNameplateEvent event) {
        if (event.getEntity() instanceof Zombie zombie && ClientZombies.get(zombie) != null
                && isInRange(zombie, ClientZombies.get(zombie))) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static boolean isInRange(LivingEntity zombie, ZombieSync info) {
        double range = ClientZombies.labelRange(info);
        return Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(zombie) <= range * range;
    }

    private static void drawBar(Matrix4f matrix, float ratio, float barrier) {
        RenderSystem.enableDepthTest();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float left = -BAR_WIDTH / 2F;
        float filled = BAR_WIDTH * Math.max(0, Math.min(1, ratio));
        quad(buffer, matrix, left - 1, 10, left + BAR_WIDTH + 1, 18, 0, 0x101010);
        quad(buffer, matrix, left, 11, left + filled, 17, -0.05F, ratio > 0.3F ? 0xC03028 : 0xF07020);
        // 방어막은 체력 바로 뒤에 하늘색으로 잇고, 자리가 없으면 끝에 겹친다.
        float shield = BAR_WIDTH * Math.min(1, barrier);
        float shieldLeft = Math.min(left + filled, left + BAR_WIDTH - shield);
        if (shield > 0) quad(buffer, matrix, shieldLeft, 11, shieldLeft + shield, 17, -0.07F, 0x58C8F0);
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.enableTexture();
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float z, int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        buffer.vertex(matrix, x1, y2, z).color(r, g, b, 255).endVertex();
        buffer.vertex(matrix, x2, y2, z).color(r, g, b, 255).endVertex();
        buffer.vertex(matrix, x2, y1, z).color(r, g, b, 255).endVertex();
        buffer.vertex(matrix, x1, y1, z).color(r, g, b, 255).endVertex();
    }
}
