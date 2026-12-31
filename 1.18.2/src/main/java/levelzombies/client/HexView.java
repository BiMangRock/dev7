package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.ability.Dooms;
import levelzombies.ability.Seals;
import levelzombies.client.fx.EffectScreen;
import levelzombies.net.Hex;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 내게 걸린 [봉인]과 [사망 선고]: 핫바의 사슬과 자물쇠, 그 옆의 남은 시간 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class HexView {
    private static final Hex NONE = new Hex(0, 0, 0);
    /** 사슬이 한 칸씩 채워지는 간격과, 한 칸이 채워지는 시간 */
    private static final double STEP = 0.22, SNAP = 0.2;
    private static final int LINKS = 8;
    /** 아이템보다 앞에 그린다. */
    private static final float ABOVE = 300;

    private static Hex hex = NONE;
    private static double heard;
    private static double sealedAt = -9;
    private static double freedAt = -9;
    private static double struckAt = -9;

    private HexView() {
    }

    public static void receive(Hex message) {
        if (hex.slots() == 0 && message.slots() != 0) sealedAt = EffectScreen.now();
        hex = message;
        heard = EffectScreen.now();
    }

    public static void seal() {
        freedAt = -9;
    }

    public static void unseal() {
        freedAt = EffectScreen.now();
    }

    /** 낫에 베였다. */
    public static void strike() {
        struckAt = EffectScreen.now() + 0.35;
    }

    private static double left(int ticks) {
        return Math.max(0, ticks / 20.0 - (EffectScreen.now() - heard));
    }

    private static boolean isLocked(Player player) {
        return hex.slots() != 0 && left(hex.ticks()) > 0 && ((hex.slots() & 1 << player.getInventory().selected) != 0 || Seals.isSealed(player.getMainHandItem()));
    }

    /** 잠긴 칸으로는 팔을 휘두르지도 않는다. 막는 일은 서버가 한다. */
    @SubscribeEvent
    public static void onClick(InputEvent.ClickInputEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !event.isAttack() || !isLocked(player)) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || game.player == null || game.options.hideGui || game.player.isSpectator()) return;
        PoseStack pose = event.getMatrixStack();
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        pose.pushPose();
        pose.translate(0, 0, ABOVE);
        if (left(hex.ticks()) > 0) hotbar(pose, width, height);
        double doom = left(hex.doom());
        if (doom > 0) doom(pose, width, height, doom);
        flash(pose, width, height, EffectScreen.now() - struckAt, 0.5, 0xC01010, 90);
        flash(pose, width, height, EffectScreen.now() - freedAt, 0.35, 0xFFD870, 35);
        pose.popPose();
    }

    private static void flash(PoseStack pose, int width, int height, double age, double seconds, int color, int strength) {
        if (age >= 0 && age < seconds) GuiComponent.fill(pose, 0, 0, width, height, (int) (strength * (1 - age / seconds)) << 24 | color);
    }

    private static void hotbar(PoseStack pose, int width, int height) {
        int order = 0;
        for (int slot = 0; slot < 9; slot++) {
            if ((hex.slots() & 1 << slot) == 0) continue;
            double snapped = Mth.clamp((EffectScreen.now() - sealedAt - STEP * order++) / SNAP, 0, 1);
            if (snapped <= 0) continue;
            int x = width / 2 - 90 + slot * 20, y = height - 21;
            GuiComponent.fill(pose, x, y, x + 20, y + 20, (int) (150 * snapped) << 24 | 0x1A0608);
            int links = (int) Math.ceil(LINKS * snapped);
            for (int i = 0; i < links; i++) {
                int step = 1 + i * 16 / (LINKS - 1);
                GuiComponent.fill(pose, x + step, y + step, x + step + 3, y + step + 2, i % 2 > 0 ? 0xFFA2ACBA : 0xFF606A7A);
                GuiComponent.fill(pose, x + 17 - step, y + step, x + 20 - step, y + step + 2, i % 2 > 0 ? 0xFF8A94A4 : 0xFF505866);
            }
            if (snapped < 1) continue;
            padlock(pose, x + 5, y + 4);
            int seconds = (int) Math.ceil(left(hex.ticks()));
            String text = String.valueOf(seconds);
            Minecraft.getInstance().font.drawShadow(pose, text, x + 10.5F - Minecraft.getInstance().font.width(text) / 2F, y - 10, seconds < 4 ? 0xFF6A48 : 0xFFD850);
        }
    }

    private static void padlock(PoseStack pose, int x, int y) {
        GuiComponent.fill(pose, x + 1, y - 1, x + 9, y + 5, 0xFF2A1408);
        GuiComponent.fill(pose, x + 2, y, x + 8, y + 2, 0xFFC0C8D4);
        GuiComponent.fill(pose, x + 2, y, x + 4, y + 5, 0xFFC0C8D4);
        GuiComponent.fill(pose, x + 6, y, x + 8, y + 5, 0xFFC0C8D4);
        GuiComponent.fill(pose, x + 4, y + 2, x + 6, y + 5, 0xFF2A1408);
        GuiComponent.fill(pose, x - 1, y + 4, x + 11, y + 13, 0xFF2A1408);
        GuiComponent.fill(pose, x, y + 5, x + 10, y + 12, 0xFFD8A83C);
        GuiComponent.fill(pose, x, y + 5, x + 10, y + 6, 0xFFFFE08C);
        GuiComponent.fill(pose, x, y + 11, x + 10, y + 12, 0xFF8A6018);
        GuiComponent.fill(pose, x + 4, y + 7, x + 6, y + 10, 0xFF2A1408);
    }

    /** 핫바 오른쪽의 해골과 남은 초 */
    private static void doom(PoseStack pose, int width, int height, double left) {
        int seconds = (int) Math.ceil(left), color = left > 30 ? 0xFFDC9A : left > 12 ? 0xFF9030 : 0xFF3A30;
        boolean beat = left < 12 && left % 1 > 0.75;
        int x = width / 2 + 140, y = height - 25;
        int filled = (int) Math.round(46 * left / Dooms.SECONDS);
        GuiComponent.fill(pose, x - 21, y + 17, x + 27, y + 21, 0xC0000000);
        GuiComponent.fill(pose, x - 20, y + 18, x - 20 + filled, y + 20, 0xFF000000 | color);
        skull(pose, x - 18, y, 0xFF000000 | color);
        String text = String.valueOf(seconds);
        pose.pushPose();
        pose.translate(x + 1, y + 0.5, 0);
        float size = beat ? 2.2F : 2;
        pose.scale(size, size, 1);
        Minecraft.getInstance().font.drawShadow(pose, text, 0, 0, color);
        pose.popPose();
    }

    private static void skull(PoseStack pose, int x, int y, int eye) {
        GuiComponent.fill(pose, x, y + 1, x + 14, y + 11, 0xFF1A0808);
        GuiComponent.fill(pose, x + 2, y, x + 12, y + 15, 0xFF1A0808);
        GuiComponent.fill(pose, x + 1, y + 2, x + 13, y + 10, 0xFFE6DCC8);
        GuiComponent.fill(pose, x + 3, y + 1, x + 11, y + 14, 0xFFE6DCC8);
        GuiComponent.fill(pose, x + 2, y + 5, x + 6, y + 9, 0xFF1A0808);
        GuiComponent.fill(pose, x + 8, y + 5, x + 12, y + 9, 0xFF1A0808);
        GuiComponent.fill(pose, x + 3, y + 6, x + 5, y + 8, eye);
        GuiComponent.fill(pose, x + 9, y + 6, x + 11, y + 8, eye);
        GuiComponent.fill(pose, x + 6, y + 9, x + 8, y + 10, 0xFF1A0808);
        for (int i = 0; i < 3; i++) GuiComponent.fill(pose, x + 4 + i * 2 + (i > 1 ? 1 : 0), y + 12, x + 5 + i * 2 + (i > 1 ? 1 : 0), y + 14, 0xFF1A0808);
    }

    /** 묶인 마법부여를 줄을 그어 보여 준다. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!Seals.isSealed(event.getItemStack())) return;
        event.getToolTip().add(1, new TranslatableComponent("levelzombies.sealed.tip").withStyle(ChatFormatting.RED));
        int line = 2;
        for (Tag one : Seals.kept(event.getItemStack())) {
            CompoundTag kept = (CompoundTag) one;
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(ResourceLocation.tryParse(kept.getString("id")));
            if (enchantment != null) event.getToolTip().add(line++, new TranslatableComponent(enchantment.getDescriptionId()).append(" ").append(new TranslatableComponent("enchantment.level." + kept.getInt("lvl")))
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.STRIKETHROUGH));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        hex = NONE;
        freedAt = struckAt = -9;
    }
}
