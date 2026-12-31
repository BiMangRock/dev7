package levelzombies.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.client.bounty.Ink;
import levelzombies.net.MoonGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.mojang.math.Matrix4f;

/** 붉은 달이 뜬 하늘. 낮부터 조금씩 붉어지고, 밤에는 커다란 붉은 달이 뜬다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class MoonView {
    private static final ResourceLocation MOON = LevelZombies.id("textures/misc/red_moon.png");
    private static final ResourceLocation HALO = LevelZombies.id("textures/misc/red_moon_halo.png");
    private static final float CHANGE_PER_TICK = 0.008F;
    private static final float MOON_SIZE = 34, HALO_SIZE = 105;
    /** 1초에 이보다 적게 그리면 효과를 줄인다. */
    private static final int SLOW = 30;
    private static final int PATIENCE = 4;

    private static float goal;
    private static float strength;
    private static int frames;
    private static int ticks;
    private static int slowSeconds;

    private MoonView() {
    }

    public static void receive(MoonGlow glow) {
        goal = glow.strength();
    }

    public static float strength() {
        return strength;
    }

    public static Vec3 redden(Vec3 color) {
        // 밤하늘은 거의 검어서, 섞기만 하면 붉어지지 않는다.
        return color.scale(1 - 0.75 * strength).add(new Vec3(0.34, 0.03, 0.04).scale(strength));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.level.dimension() != Level.OVERWORLD) {
            strength = 0;
            Quality.ease(0);
            return;
        }
        if (game.isPaused()) {
            frames = ticks = 0;
            return;
        }
        strength += Math.max(-CHANGE_PER_TICK, Math.min(CHANGE_PER_TICK, goal - strength));
        if (++ticks >= 20) {
            watchSpeed(frames);
            frames = ticks = 0;
        }
    }

    /** 좀비가 몰려와 화면이 느려지면 효과 품질을 한 단계씩 낮추고, 붉은 달이 지면 되돌린다. */
    static void watchSpeed(int drawn) {
        if (strength < 0.5F) {
            Quality.ease(0);
            slowSeconds = 0;
            return;
        }
        // 창을 내려 두어 그리지 않는 동안은 세지 않는다.
        slowSeconds = drawn > 2 && drawn < SLOW ? slowSeconds + 1 : 0;
        if (slowSeconds < PATIENCE) return;
        slowSeconds = 0;
        if (Quality.get() != Quality.LOW) Quality.ease(Quality.eased() + 1);
    }

    @SubscribeEvent
    public static void onFog(EntityViewRenderEvent.FogColors event) {
        if (strength <= 0 || event.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        Vec3 red = redden(new Vec3(event.getRed(), event.getGreen(), event.getBlue()));
        event.setRed((float) red.x);
        event.setGreen((float) red.y);
        event.setBlue((float) red.z);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (strength <= 0.4F || event.getType() != RenderGameOverlayEvent.ElementType.ALL || Minecraft.getInstance().options.hideGui) return;
        Ink ink = new Ink(event.getMatrixStack());
        ink.push(0, 0, 1);
        // 같은 깊이에 깔면 보스 체력바의 이름이 가려진다.
        ink.forward(-500);
        ink.box(0, 0, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), (int) (26 * strength) << 24 | 0xB01010);
        ink.pop();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        goal = strength = 0;
        Quality.ease(0);
    }

    // ---- 달 ----

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        frames++;
        ClientLevel level = Minecraft.getInstance().level;
        if (strength <= 0.4F || level == null || level.dimension() != Level.OVERWORLD) return;
        float partial = event.getPartialTick(), clear = 1 - level.getRainLevel(partial), shown = Math.min(1, (strength - 0.4F) / 0.5F) * clear;
        if (shown <= 0.01F) return;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Vector3f.YP.rotationDegrees(-90));
        pose.mulPose(Vector3f.XP.rotationDegrees(level.getTimeOfDay(partial) * 360));
        Matrix4f place = pose.last().pose();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        float beat = 1 + 0.04F * (float) Math.sin((level.getGameTime() + partial) * 0.05);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        quad(place, HALO, HALO_SIZE * beat, -99.8F, shown);
        // 보통 달을 가리고 그 자리에 그린다.
        RenderSystem.defaultBlendFunc();
        quad(place, MOON, MOON_SIZE, -99.5F, shown);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        pose.popPose();
    }

    private static void quad(Matrix4f pose, ResourceLocation texture, float size, float y, float alpha) {
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(pose, -size, y, size).uv(0, 1).endVertex();
        buffer.vertex(pose, size, y, size).uv(1, 1).endVertex();
        buffer.vertex(pose, size, y, -size).uv(1, 0).endVertex();
        buffer.vertex(pose, -size, y, -size).uv(0, 0).endVertex();
        Tesselator.getInstance().end();
    }
}
