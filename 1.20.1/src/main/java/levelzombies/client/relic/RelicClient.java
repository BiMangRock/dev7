package levelzombies.client.relic;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import levelzombies.client.Draw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.MutableComponent;
import com.mojang.blaze3d.platform.InputConstants;
import levelzombies.LevelZombies;
import levelzombies.child.ChildItems;
import levelzombies.data.Kind;
import levelzombies.client.ClientZombies;
import levelzombies.myth.MythGear;
import levelzombies.net.RelicAction;
import levelzombies.net.ZombieSync;
import levelzombies.relic.Breed;
import levelzombies.relic.Crown;
import levelzombies.relic.JackMask;
import levelzombies.relic.RelicItems;
import levelzombies.scroll.ScrollItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Locale;

/** 유물의 키와 화면 글, 그리기 등록 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class RelicClient {
    private static final String CATEGORY = "key.categories.levelzombies";
    static final KeyMapping SHOW = new KeyMapping("key.levelzombies.show", InputConstants.KEY_R, CATEGORY);
    static final KeyMapping MIMIC = new KeyMapping("key.levelzombies.mimic", InputConstants.KEY_G, CATEGORY);
    static final KeyMapping CROWN = new KeyMapping("key.levelzombies.crown", InputConstants.KEY_V, CATEGORY);

    private RelicClient() {
    }

    /** 날갯짓은 움직이는 본인의 화면에서만 셈한다. */
    public static boolean isFlapping(Player player) {
        return player instanceof LocalPlayer local && local.input.jumping;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || player == null) return;
        boolean masked = !JackMask.worn(player).isEmpty();
        while (SHOW.consumeClick()) if (masked) RelicAction.send(RelicAction.Kind.SHOW);
        while (MIMIC.consumeClick()) if (masked) RelicAction.send(RelicAction.Kind.MIMIC);
        while (CROWN.consumeClick()) CrownScreen.open();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        Puppets.clear();
    }

    // ---- 화면 글 ----

    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Post event) {
        GuiGraphics gui = event.getGuiGraphics();
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (game.options.hideGui || player == null || player.isSpectator()) return;
        int middle = event.getWindow().getGuiScaledWidth() / 2, bottom = event.getWindow().getGuiScaledHeight();
        Component chance = player.isShiftKeyDown() ? chance(player) : null;
        if (chance != null) Draw.text(gui, game.font, chance, middle - game.font.width(chance) / 2F, bottom / 2F + 14, 0xFFFFFF);
        ItemStack mask = JackMask.worn(player);
        if (mask.isEmpty() || game.screen != null) return;
        int y = bottom - 34, level = MythGear.level(mask), x = 4;
        int giant = JackMask.giantLeft(player);
        if (giant > 0) gui.drawString(game.font, Component.translatable("levelzombies.mask.giant", giant / 20 + 1).withStyle(ChatFormatting.LIGHT_PURPLE), x, y - 12, 0xFFFFFF);
        if (level >= JackMask.SHOW_LEVEL) gui.drawString(game.font, line(SHOW, Component.translatable("levelzombies.mask.show"), JackMask.left(mask, player.level(), JackMask.Timer.SHOW)), x, y, 0xFFFFFF);
        JackMask.Mimic stolen = JackMask.stolen(mask);
        if (stolen != null) gui.drawString(game.font, line(MIMIC, Component.translatable("levelzombies.mimic." + stolen.id()), 0), x, y + 11, 0xFFFFFF);
        if (level >= JackMask.ENCORE_LEVEL) gui.drawString(game.font, line(null, Component.translatable("levelzombies.mask.encore_name"), JackMask.left(mask, player.level(), JackMask.Timer.ENCORE)), x, y + 22, 0xFFFFFF);
    }

    private static Component line(KeyMapping key, MutableComponent name, int left) {
        MutableComponent text = key == null ? name : Component.translatable("levelzombies.relic.key", key.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT), name);
        return left == 0 ? text.withStyle(ChatFormatting.WHITE) : Component.translatable("levelzombies.relic.left", text, (left + 19) / 20).withStyle(ChatFormatting.GRAY);
    }

    /** 왕관을 들고 웅크린 채 몹을 보면 담길 확률을 보여 준다. */
    private static Component chance(LocalPlayer player) {
        ItemStack crown = MythGear.held(player, RelicItems.CROWN.get());
        Mob mob = crown.isEmpty() ? null : Crown.lookedAt(player);
        if (mob == null) return null;
        ZombieSync info = ClientZombies.get(mob);
        Breed breed = Breed.of(mob, info == null ? Kind.NORMAL : info.kind());
        if (breed == null) return Component.translatable("levelzombies.crown.cannot", mob.getDisplayName()).withStyle(ChatFormatting.GRAY);
        int level = MythGear.level(crown);
        if (level < breed.crownLevel) return Component.translatable("levelzombies.crown.too_strong", breed.title(), breed.crownLevel).withStyle(ChatFormatting.RED);
        int percent = Math.round(100 * Crown.chance(level, breed, mob.getHealth() / mob.getMaxHealth(), info == null ? 0 : info.grade()));
        return Component.translatable("levelzombies.crown.chance", percent).withStyle(percent >= 60 ? ChatFormatting.GREEN : percent >= 30 ? ChatFormatting.YELLOW : ChatFormatting.RED);
    }

    // ---- 등록 ----

    @Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            for (KeyMapping key : new KeyMapping[]{SHOW, MIMIC, CROWN}) event.register(key);
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(ChildItems.FLOWER_LEFT.get(), LevelZombies.id("form"), (stack, level, holder, seed) -> ChildItems.formOf(stack).ordinal() / 10F + 0.001F);
            });
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(RelicItems.FOLLOWER.get(), FollowerRenderer::new);
            event.registerEntityRenderer(RelicItems.JACK_CLONE.get(), JackCloneRenderer::new);
            event.registerEntityRenderer(ScrollItems.GHOST.get(), GhostView::new);
        }

        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                EntityRenderer<? extends Player> renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer player) player.addLayer(new WingsLayer<>(player));
            }
            var stand = event.getRenderer(EntityType.ARMOR_STAND);
            if (stand instanceof net.minecraft.client.renderer.entity.ArmorStandRenderer renderer) renderer.addLayer(new WingsLayer<>(renderer));
        }
    }
}
