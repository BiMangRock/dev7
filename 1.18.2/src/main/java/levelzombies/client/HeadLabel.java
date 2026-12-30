package levelzombies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import levelzombies.LevelZombies;
import levelzombies.ability.Tier;
import levelzombies.client.fx.Sprite;
import levelzombies.client.look.Looks;
import levelzombies.data.Kind;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** 머리 위의 등급, 이름, 레벨, 체력바, 신화와 상위 스킬 그림 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class HeadLabel {
    static final double RANGE = 24;
    private static final int BAR_WIDTH = 72;
    private static final int BAR_HEIGHT = 7;
    private static final int BAR_TOP = 12;
    private static final int STAR_ROW = 12;
    private static final int MARK = 10;

    private HeadLabel() {
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        // 번호가 음수인 것은 부하의 모습을 대신 그리는 몹이다.
        if (!(entity instanceof Zombie) || entity.getId() < 0) return;
        ZombieSync info = ClientZombies.get(entity);
        Minecraft game = Minecraft.getInstance();
        if (info == null || !entity.isAlive() || !Minecraft.renderNames() || entity.isInvisibleTo(game.player)
                || !isInRange(entity, info)) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, (entity.getBbHeight() + 0.65 + extraHeight(info)) * info.bodyScale(), 0);
        pose.mulPose(game.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);

        drawBar(pose.last().pose(), entity, info.barrier() / (entity.getMaxHealth() * info.healthScale()), 0xFF5C0F1C, 0xFFC92A35, 0xFFFF7A6A);
        MultiBufferSource buffers = event.getMultiBufferSource();
        drawTitle(pose, buffers, entity, info);
        int stars = drawStars(pose.last().pose(), buffers, info);

        pose.pushPose();
        pose.translate(0, stars > 0 ? -STAR_ROW : 0, 0);
        AbilityIcons.drawAbove(pose, buffers, info);
        pose.popPose();

        // 체력바보다 조금 앞에 숫자를 쓴다.
        pose.translate(0, BAR_TOP + 1, -0.5);
        pose.scale(0.65F, 0.65F, 1);
        String health = ZombieText.health(entity, info);
        game.font.drawInBatch(health, -game.font.width(health) / 2F, 0, 0xFFFFFFFF, true, pose.last().pose(), buffers, false, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** 모자, 뿔, 머리 장식에 가리지 않게 더 띄운다. */
    private static double extraHeight(ZombieSync info) {
        if (info.kind() != Kind.NORMAL) return 0.4;
        return info.abilities().keySet().stream().anyMatch(ability -> ability.tier == Tier.MYTHIC) ? 0.25 : 0;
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

    /** 되살아날 수 있으면 해골, 밤의 힘이 깨어 있으면 달을 이름 앞에 붙인다. */
    private static void drawTitle(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, ZombieSync info) {
        Minecraft game = Minecraft.getInstance();
        List<Sprite> marks = new ArrayList<>();
        if (info.canRevive()) marks.add(Sprite.of("ic_skull"));
        if (!info.night().isEmpty()) marks.add(Sprite.of("ic_moon"));
        Component name = ZombieText.name(entity, info);
        float x = -(game.font.width(name) + marks.size() * (MARK + 2)) / 2F;
        for (Sprite mark : marks) {
            image(pose.last().pose(), buffers, mark, x, -1, MARK);
            x += MARK + 2;
        }
        int background = (int) (game.options.getBackgroundOpacity(0.25F) * 255) << 24;
        game.font.drawInBatch(name, x, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, false, background, LightTexture.FULL_BRIGHT);
    }

    private static int drawStars(Matrix4f matrix, MultiBufferSource buffers, ZombieSync info) {
        int grade = Looks.grade(info);
        for (int i = 0; i < grade; i++) image(matrix, buffers, Sprite.of("star_" + grade), i * 10 - grade * 5F, -STAR_ROW, 9);
        return grade;
    }

    private static void image(Matrix4f matrix, MultiBufferSource buffers, Sprite sprite, float x, float y, float size) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.text(sprite.texture()));
        buffer.vertex(matrix, x, y + size, 0).color(255, 255, 255, 255).uv(0, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x + size, y + size, 0).color(255, 255, 255, 255).uv(1, 1).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x + size, y, 0).color(255, 255, 255, 255).uv(1, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
        buffer.vertex(matrix, x, y, 0).color(255, 255, 255, 255).uv(0, 0).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    /** 체력 뒤에 방어막을 잇는다. 둘을 더한 것이 최대 체력을 넘으면 그 길이가 막대를 채운다. */
    public static void drawBar(Matrix4f matrix, LivingEntity entity, float shield, int dark, int middle, int bright) {
        float health = Math.max(0, entity.getHealth() / entity.getMaxHealth());
        Gauge gauge = Gauge.of(entity.getId(), health);
        float whole = Math.max(1, health + shield);
        float left = -BAR_WIDTH / 2F, right = left + BAR_WIDTH, top = BAR_TOP, bottom = top + BAR_HEIGHT;
        float filled = left + BAR_WIDTH * health / whole;

        RenderSystem.enableDepthTest();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        quad(buffer, matrix, left - 2, top - 1, right + 2, bottom + 1, 0, 0xFF140E1E);
        quad(buffer, matrix, left - 1, top - 2, right + 1, bottom + 2, 0, 0xFF140E1E);
        quad(buffer, matrix, left - 1, top - 1, right + 1, top, -0.05F, 0xFF8B8896);
        quad(buffer, matrix, left, top, right, bottom, -0.05F, 0xFF3A3448);
        quad(buffer, matrix, left, top, left + BAR_WIDTH * (float) gauge.trail() / whole, bottom, -0.1F, 0xFFFFF0D0);
        fill(buffer, matrix, left, filled, dark, middle, bright);
        if (shield > 0) {
            fill(buffer, matrix, filled, filled + BAR_WIDTH * shield / whole, 0xFF2659A8, 0xFF4A9CF0, 0xFFC8ECFF);
            quad(buffer, matrix, filled, top, filled + 1, bottom, -0.25F, 0xFFF0FAFF);
        }
        for (int i = 1; i < 6; i++) quad(buffer, matrix, left + i * 12, top, left + i * 12 + 1, bottom, -0.3F, 0x8C140E1E);
        if (gauge.flashes()) quad(buffer, matrix, left, top, right, bottom, -0.35F, 0xBFFFFFFF);
        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableTexture();
    }

    /** 위는 밝고 아래는 어두운 막대 */
    private static void fill(BufferBuilder buffer, Matrix4f matrix, float x1, float x2, int dark, int middle, int bright) {
        quad(buffer, matrix, x1, BAR_TOP, x2, BAR_TOP + BAR_HEIGHT, -0.15F, middle);
        quad(buffer, matrix, x1, BAR_TOP, x2, BAR_TOP + 2, -0.2F, bright);
        quad(buffer, matrix, x1, BAR_TOP + BAR_HEIGHT - 1, x2, BAR_TOP + BAR_HEIGHT, -0.2F, dark);
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2, float z, int argb) {
        int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        buffer.vertex(matrix, x1, y2, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y2, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x2, y1, z).color(r, g, b, a).endVertex();
        buffer.vertex(matrix, x1, y1, z).color(r, g, b, a).endVertex();
    }
}
