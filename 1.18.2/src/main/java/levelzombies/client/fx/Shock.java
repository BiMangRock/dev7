package levelzombies.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.client.Quality;
import levelzombies.mob.LongStone;
import levelzombies.net.Scene;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * 큰 공격이 땅을 때릴 때의 느낌. 때린 좀비가 아주 잠깐 멈췄다가 화면이 흔들리고, 가까우면 화면 가장자리로 돌이 튄다.
 * 자기 화면에서만 일어나고, 비디오 설정에서 끌 수 있다. 보스의 공격은 땅을 때리는 소리와 함께 온다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
final class Shock {
    /** 느껴지는 거리와 돌이 튀는 거리 (블록) */
    private static final double RANGE = 26, ROCKS = 8;
    private static final double SECONDS = 1.1;
    /** 때린 순간부터 흔들리기까지의 틈 */
    private static final double HOLD = 0.07;
    private static final int HOLD_TICKS = 2;
    /** 땅을 때리는 소리마다의 세기 */
    private static final Map<ResourceLocation, Double> HITS = new HashMap<>();

    private static double hitAt = -10;
    private static double strength;
    private static double rocksAt = -10;
    private static double rocks;
    /** 멈춰 있는 좀비와 남은 틱 */
    private static final Map<Integer, Integer> HELD = new HashMap<>();
    /** [티탄의 힘]이 땅을 울리는 나머지 두 번 */
    private record Later(double at, Vec3 place, double strength) {
    }

    private static final java.util.List<Later> LATER = new java.util.ArrayList<>();

    static {
        hit(ModSounds.LORD_SLAM, 1);
        hit(ModSounds.CHLORIS_STOMP, 0.8);
        hit(ModSounds.JACK_SLAM, 1);
        hit(ModSounds.JACK_BOOM, 0.8);
    }

    private Shock() {
    }

    private static void hit(SoundEvent sound, double strength) {
        HITS.put(sound.getLocation(), strength);
    }

    static void clear() {
        hitAt = rocksAt = -10;
        HELD.clear();
        LATER.clear();
    }

    /** 장면이 도착한 순간에 부른다. */
    static void feel(Show show) {
        double power = switch (show.scene()) {
            case SLAM -> 0.55;
            case LANDED -> 0.65;
            case WRECK -> 0.45;
            case TITAN, EXPLODE -> 1;
            default -> 0;
        };
        if (power == 0) return;
        if (show.scene() != Scene.EXPLODE) HELD.put(show.source(), HOLD_TICKS);
        strike(show.origin(), power);
        if (show.scene() == Scene.TITAN) for (int i = 1; i <= 2; i++) LATER.add(new Later(EffectScreen.now() + i * 0.5, show.origin(), power));
    }

    /** 다른 장면이 한자리를 흔든다. */
    static void jolt(Vec3 place, double power) {
        strike(place, power);
    }

    private static void strike(Vec3 place, double power) {
        if (!Quality.shakes()) return;
        double away = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(place), now = EffectScreen.now();
        if (away > RANGE) return;
        double felt = power * Math.pow(1 - away / RANGE, 1.6);
        // 여럿이 한꺼번에 때려도 더해지지 않고 가장 센 것만 느껴진다.
        if (felt >= strength * Math.exp(-4.2 * Math.max(0, now - hitAt))) {
            hitAt = now;
            strength = felt;
        }
        if (away < ROCKS && power * (1 - away / ROCKS) > 0.2 && now - rocksAt > 0.5) {
            rocksAt = now;
            rocks = power * (1 - away / ROCKS);
        }
    }

    static void onTick() {
        double now = EffectScreen.now();
        LATER.removeIf(later -> {
            if (now < later.at) return false;
            strike(later.place, later.strength);
            return true;
        });
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (event.getOriginalSound() == null || Minecraft.getInstance().level == null) return;
        Double power = HITS.get(event.getOriginalSound().getLocation());
        if (power != null) strike(new Vec3(event.getOriginalSound().getX(), event.getOriginalSound().getY(), event.getOriginalSound().getZ()), power);
    }

    @SubscribeEvent
    public static void onCamera(EntityViewRenderEvent.CameraSetup event) {
        double age = EffectScreen.now() - hitAt - HOLD;
        if (age < 0 || age > SECONDS || !Quality.shakes()) return;
        double k = strength * Math.exp(-age * 4.2);
        event.setPitch(event.getPitch() + (float) (2.6 * k * Math.sin(age * 57 + 1)));
        event.setYaw(event.getYaw() + (float) (1.2 * k * Math.sin(age * 71)));
        event.setRoll(event.getRoll() + (float) (1.5 * k * Math.sin(age * 64)));
    }

    /** 때린 좀비만 두 틱 동안 멈춘다. 게임 전체의 시간은 그대로다. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLiving(LivingEvent.LivingUpdateEvent event) {
        if (HELD.isEmpty() || !(event.getEntity() instanceof Zombie zombie) || !zombie.level.isClientSide) return;
        Integer left = HELD.get(zombie.getId());
        if (left == null) return;
        if (left <= 1 || zombie.isDeadOrDying()) HELD.remove(zombie.getId());
        else HELD.put(zombie.getId(), left - 1);
        if (zombie.isDeadOrDying()) return;
        event.setCanceled(true);
        still(zombie);
    }

    private static void still(LivingEntity body) {
        LongStone.stopTime(body);
        body.yBodyRotO = body.yBodyRot;
        body.yHeadRotO = body.yHeadRot;
        body.oAttackAnim = body.attackAnim;
        body.tickCount++;
    }

    // ---- 화면 가장자리로 튀는 돌 ----

    private static final int[] STONES = {0x6B5A44, 0x80705A, 0x5C4D3A};

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        double age = EffectScreen.now() - rocksAt - HOLD;
        if (age < 0 || age > 0.75 || !Quality.shakes()) return;
        draw(event.getMatrixStack(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), age / 0.75);
    }

    private static void draw(PoseStack pose, int width, int height, double part) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 12; i++) {
            double side = i % 2 > 0 ? 1 : -1, size = height * (0.03 + 0.05 * Wear.dice(i, 4)) * (0.5 + rocks) * (0.5 + part * 1.6), turn = i + part * 6;
            double x = width / 2.0 + side * width * (0.3 + 0.06 * Wear.dice(i, 1) + part * (0.22 + 0.2 * Wear.dice(i, 5)));
            double y = height * (0.95 - (0.35 + 0.75 * Wear.dice(i, 2)) * part * 1.5 + 1.1 * part * part);
            int alpha = (int) (235 * Math.min(1, (1 - part) * 3)), color = STONES[i % 3];
            square(buffer, pose, x + size * 0.12, y + size * 0.14, size, turn, 0x1E1813, alpha);
            square(buffer, pose, x, y, size, turn, color, alpha);
            square(buffer, pose, x - size * 0.14, y - size * 0.16, size * 0.55, turn, Wear.shade(color, 0.3, 0xFFF0D8), alpha);
        }
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
    }

    private static void square(BufferBuilder buffer, PoseStack pose, double x, double y, double size, double turn, int color, int alpha) {
        for (int corner = 0; corner < 4; corner++) {
            double a = turn + corner * Math.PI / 2;
            buffer.vertex(pose.last().pose(), (float) (x + Math.cos(a) * size), (float) (y + Math.sin(a) * size), 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
        }
    }
}
