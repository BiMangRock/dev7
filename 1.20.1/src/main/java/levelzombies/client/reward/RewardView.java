package levelzombies.client.reward;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.math.Axis;
import net.minecraft.network.chat.MutableComponent;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.client.myth.Poses;
import levelzombies.grove.Grove;
import levelzombies.grove.PollenBag;
import levelzombies.net.RelicAction;
import levelzombies.net.Vision;
import levelzombies.relic.JackMask;
import levelzombies.reward.DawnWings;
import levelzombies.reward.Rewards;
import levelzombies.reward.Slots.Slot;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** 여명의 유물의 키와 화면 글, 붉은 여명으로 변신한 모습 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class RewardView {
    private static final String CATEGORY = "key.categories.levelzombies";
    private static final KeyMapping PUSH = new KeyMapping("key.levelzombies.dawn_push", InputConstants.KEY_B, CATEGORY);
    private static final KeyMapping STRIKE = new KeyMapping("key.levelzombies.dawn_strike", InputConstants.KEY_N, CATEGORY);
    private static final KeyMapping FLOOR = new KeyMapping("key.levelzombies.dawn_floor", InputConstants.KEY_M, CATEGORY);

    private static final String TITAN = "dawn_titan";
    private static final String RED = "dawn_titan_0";
    private static final float SIZE = 0.34F;
    private static final double GROW = 0.7;
    private static final double SHRINK = 0.5;

    /** 변신해 있는 사람. 시각은 초 */
    private record Form(double from, double to) {
    }

    /** 스킬을 쓰는 동작. air는 내려찍기 전에 떠 있는 초 */
    record Flap(String clip, double from, double air) {
        private static final double RISE = 1.2;

        private double age() {
            return EffectScreen.now() - from;
        }

        /** 떠 있는 시간이 길어지면 그 부분의 동작만 늘인다. */
        float time(float length) {
            double u = age();
            if (clip.equals("slam")) u = u < RISE ? 0.5 + u : u < RISE + air ? 1.7 + 1.48 * (u - RISE) / air : 3.18 + u - RISE - air;
            return (float) Math.min(length, u);
        }

        private boolean isOver() {
            return age() > (clip.equals("slam") ? RISE + air + 2 : clip.equals("judging") ? 1.6 : 2);
        }
    }

    private static final Map<Integer, Form> FORMS = new HashMap<>();
    private static final Map<Integer, Flap> FLAPS = new HashMap<>();
    private static final double[] READY = new double[Slot.values().length];

    private RewardView() {
    }

    public static void clear() {
        FORMS.clear();
        FLAPS.clear();
        Arrays.fill(READY, 0);
    }

    // ---- 알림 ----

    public static void rest(Vision vision) {
        int slot = (int) vision.number();
        if (slot >= 0 && slot < READY.length && !vision.places().isEmpty()) READY[slot] = EffectScreen.now() + vision.places().get(0).x / 20;
    }

    public static void receive(Vision vision) {
        double now = EffectScreen.now();
        int id = vision.subject();
        switch (vision.kind()) {
            case FORM -> {
                if (vision.number() <= 0) FORMS.computeIfPresent(id, (key, form) -> new Form(form.from, now + SHRINK));
                else FORMS.put(id, new Form(now - (vision.places().isEmpty() ? 0 : vision.places().get(0).x / 20), now + vision.number() / 20 + SHRINK));
            }
            case WING_GUST -> FLAPS.put(id, new Flap("gust", now, 0));
            case WING_SLAM -> FLAPS.put(id, new Flap("slam", now, vision.places().size() < 2 ? 1 : vision.places().get(1).y));
            case BEAT -> FLAPS.put(id, new Flap("beat", now, 0));
            case RAIN, ROSE -> FLAPS.put(id, new Flap("judging", now, 0));
            case WAKING -> Poses.play(id, Poses.Act.RAISE, 0, vision.number());
            case RAPTURE -> Poses.play(id, Poses.Act.PLANT, 0, vision.places().isEmpty() ? 5 : vision.places().get(0).y);
            default -> {
            }
        }
    }

    /** 지금 하고 있는 날개 동작. 없으면 null */
    @Nullable
    static Flap flap(Entity entity) {
        Flap flap = FLAPS.get(entity.getId());
        return flap == null || flap.isOver() || flap.clip.equals("beat") || flap.clip.equals("judging") ? null : flap;
    }

    private static boolean isRisen(Player player) {
        Form form = FORMS.get(player.getId());
        return form != null && player.isAlive() && EffectScreen.now() < form.to - SHRINK;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || player == null) return;
        FLAPS.values().removeIf(Flap::isOver);
        FORMS.values().removeIf(form -> EffectScreen.now() > form.to);
        boolean risen = isRisen(player), winged = !DawnWings.worn(player).isEmpty();
        while (PUSH.consumeClick()) if (risen || winged) RelicAction.send(RelicAction.Kind.DAWN_PUSH);
        while (STRIKE.consumeClick()) if (risen || winged) RelicAction.send(RelicAction.Kind.DAWN_STRIKE);
        while (FLOOR.consumeClick()) if (risen) RelicAction.send(RelicAction.Kind.DAWN_FLOOR);
    }

    // ---- 붉은 여명의 모습 ----

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRender(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        Form form = FORMS.get(player.getId());
        if (form == null || event.isCanceled() || !player.isAlive()) return;
        double now = EffectScreen.now(), age = now - form.from, left = form.to - now;
        if (left <= 0) return;
        event.setCanceled(true);
        float size = SIZE * (float) (Mth.clamp(age / GROW, 0.3, 1) * Mth.clamp(left / SHRINK, 0, 1));
        if (size <= 0.02F) return;
        BoneModel model = Models.get(TITAN);
        model.reset();
        model.play("idle", (float) (now % 3600), true, 1);
        Flap flap = FLAPS.get(player.getId());
        if (age < 2.4 && model.has("dawn")) model.play("dawn", (float) age, false, (float) Mth.clamp((2.4 - age) * 3, 0, 1));
        else if (flap != null && model.has(flap.clip)) model.play(flap.clip, (float) flap.age(), flap.clip.equals("judging"), (float) Mth.clamp((1.6 - flap.age()) * 4, 0, 1));
        else if (player.walkAnimation.speed() > 0.3F) model.play("glide", (float) (now % 3600), true, Math.min(1, player.walkAnimation.speed()));
        float yaw = Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, 0.35 + 0.12 * Math.sin(now * 1.6), 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(size, size, size);
        Models.render(TITAN, RED, pose, event.getMultiBufferSource(), LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    // ---- 화면 글 ----

    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Post event) {
        GuiGraphics gui = event.getGuiGraphics();
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (game.options.hideGui || player == null || player.isSpectator() || game.screen != null) return;
        PoseStack pose = gui.pose();
        int x = 4, y = event.getWindow().getGuiScaledHeight() - 34;
        // 잭의 가면의 글과 겹치지 않게 그 위에 쓴다.
        if (!JackMask.worn(player).isEmpty()) y -= 50;
        if (isRisen(player)) {
            int left = (int) Math.ceil(FORMS.get(player.getId()).to - SHRINK - EffectScreen.now());
            gui.drawString(game.font, Component.translatable("levelzombies.dawn_relic.form", left).withStyle(ChatFormatting.RED), x, y - 12, 0xFFFFFF);
            line(gui, PUSH, Slot.BEAT, x, y);
            line(gui, STRIKE, Slot.RAIN, x, y + 11);
            line(gui, FLOOR, Slot.FLOOR, x, y + 22);
        } else if (!DawnWings.worn(player).isEmpty()) {
            line(gui, PUSH, Slot.GUST, x, y + 11);
            line(gui, STRIKE, Slot.SLAM, x, y + 22);
        }
    }

    private static void line(GuiGraphics gui, KeyMapping key, Slot slot, int x, int y) {
        int left = (int) Math.ceil(READY[slot.ordinal()] - EffectScreen.now());
        Component name = Component.translatable("levelzombies.dawn_relic." + slot.name().toLowerCase(Locale.ROOT));
        MutableComponent text = Component.translatable("levelzombies.relic.key", key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT), name);
        gui.drawString(Minecraft.getInstance().font, left <= 0 ? text.withStyle(ChatFormatting.WHITE) : Component.translatable("levelzombies.relic.left", text, left).withStyle(ChatFormatting.GRAY), x, y, 0xFFFFFF);
    }

    // ---- 등록 ----

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            for (KeyMapping key : new KeyMapping[]{PUSH, STRIKE, FLOOR}) event.register(key);
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(Rewards.WINGS.get(), LevelZombies.id("saved"), (stack, level, holder, seed) -> DawnWings.saved(stack) / 10F + 0.001F);
                ItemProperties.register(Grove.POLLEN_BAG.get(), LevelZombies.id("dust"), (stack, level, holder, seed) -> PollenBag.chosen(stack).ordinal() / 10F + 0.001F);
            });
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(Rewards.ACOLYTE.get(), AcolyteRenderer::new);
        }

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                EntityRenderer<? extends Player> renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer player) player.addLayer(new WingsOnBack<>(player));
            }
            var stand = event.getRenderer(EntityType.ARMOR_STAND);
            if (stand instanceof ArmorStandRenderer renderer) renderer.addLayer(new WingsOnBack<>(renderer));
        }
    }
}
