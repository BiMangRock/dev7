package levelzombies.client.myth;

import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import levelzombies.LevelZombies;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.HadesScythe;
import levelzombies.myth.MedusaShield;
import levelzombies.myth.MythGear;
import levelzombies.myth.MythWeapon;
import levelzombies.net.MythAction;
import levelzombies.net.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** 신화 무기의 게이지를 보여 주고, 막으면서 하는 좌클릭을 서버에 알린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class MythView {
    private static final int WIDTH = 62;
    private static final int DARK = 0xE0140E1E;
    /** 서버가 일을 시작했다고 알려 올 때까지 기다리는 틱 */
    private static final int START_TICKS = 40;

    /** 다시 열 모루. 없으면 null */
    @Nullable
    private static BlockPos waiting;
    private static int tab;
    private static int slot;
    private static int waited;
    private static boolean working;

    private MythView() {
    }

    public static void clear() {
        Held.clear();
        Poses.clear();
        SkyView.clear();
        waiting = null;
    }

    /** 모루가 일을 마치면 창을 다시 연다. */
    static void waitFor(BlockPos pos, int openTab, int bagSlot) {
        waiting = pos;
        tab = openTab;
        slot = bagSlot;
        waited = 0;
        working = false;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || waiting == null || game.player == null) return;
        boolean busy = game.level.getBlockEntity(waiting) instanceof GodsAnvilEntity anvil && anvil.isNear(game.player) && anvil.work() != GodsAnvilEntity.Work.NONE;
        if (busy) working = true;
        if (busy || !working && waited++ < START_TICKS) return;
        BlockPos pos = waiting;
        waiting = null;
        // 그사이 자리를 떠났거나 다른 창을 열었으면 그만둔다.
        if (working && game.screen == null && game.level.getBlockEntity(pos) instanceof GodsAnvilEntity anvil && anvil.isNear(game.player)) AnvilScreen.reopen(pos, tab, slot);
    }

    /** 막는 동안에는 게임이 좌클릭을 버리므로 직접 듣는다. */
    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || game.screen != null || event.getAction() != 1 || !game.options.keyAttack.matchesMouse(event.getButton())) return;
        ItemStack stack = player.getUseItem();
        if (!player.isUsingItem() || !(stack.getItem() instanceof MedusaShield) || !MythWeapon.isCharged(stack)) return;
        player.swing(player.getUsedItemHand());
        Network.act(new MythAction(MythAction.Kind.GARDEN, BlockPos.ZERO, 0));
    }

    // ---- 게이지 ----

    @SubscribeEvent
    public static void onOverlay(RenderGuiEvent.Post event) {
        GuiGraphics gui = event.getGuiGraphics();
        Minecraft game = Minecraft.getInstance();
        if (game.options.hideGui || game.player == null || game.player.isSpectator()) return;
        int left = event.getWindow().getGuiScaledWidth() / 2 + 98;
        int bottom = event.getWindow().getGuiScaledHeight() - 6;
        ItemStack main = game.player.getMainHandItem(), off = game.player.getOffhandItem();
        if (MythGear.is(main)) bottom -= draw(gui, main, left, bottom);
        if (MythGear.is(off)) bottom -= draw(gui, off, left, bottom);
        // 머리에 쓴 왕관과 가면
        ItemStack worn = game.player.getItemBySlot(EquipmentSlot.HEAD);
        if (MythGear.is(worn)) draw(gui, worn, left, bottom);
    }

    /** 그린 높이를 돌려준다. */
    private static int draw(GuiGraphics gui, ItemStack stack, int x, int bottom) {
        Minecraft game = Minecraft.getInstance();
        MythGear gear = (MythGear) stack.getItem();
        int level = MythGear.level(stack);
        boolean weapon = stack.getItem() instanceof MythWeapon;
        int y = bottom - (weapon ? 19 : 14);
        gui.drawString(game.font, "Lv " + level, x, y, level >= MythGear.MAX_LEVEL ? 0xFFD866 : 0xFFFFFF);
        double grown = level >= MythGear.MAX_LEVEL ? 1 : MythGear.experience(stack) / gear.experienceToNext(level);
        bar(gui, x, y + 10, 3, grown, 0xFF3E9A46, 0xFF8AEA3A);
        if (weapon) {
            boolean locked = level < MythGear.ULTIMATE_LEVEL, full = MythWeapon.isCharged(stack);
            double charged = locked ? 0 : MythWeapon.gauge(stack) / MythWeapon.MAX_GAUGE;
            boolean blink = full && System.currentTimeMillis() / 250 % 2 == 0;
            bar(gui, x, y + 14, 5, charged, blink ? 0xFFFFF0A0 : 0xFFC07A1C, blink ? 0xFFFFFFFF : 0xFFFFD866);
        }
        int souls = stack.getItem() instanceof HadesScythe ? HadesScythe.souls(stack) : 0;
        for (int i = 0; i < souls; i++) icon(gui, "soul", x + 28 + i * 7, y - 1, 8, 6);
        return weapon ? 24 : 18;
    }

    private static void bar(GuiGraphics gui, int x, int y, int height, double ratio, int low, int high) {
        gui.fill(x - 1, y - 1, x + WIDTH + 1, y + height, DARK);
        int wide = (int) Math.round(WIDTH * Math.min(1, ratio));
        gui.fill(x, y, x + wide, y + height - 1, low);
        gui.fill(x, y, x + wide, y + 1, high);
    }

    private static void icon(GuiGraphics gui, String name, int x, int y, int size, int frames) {
        ResourceLocation texture = LevelZombies.id("textures/fx/" + name + ".png");
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        gui.blit(texture, x, y, 0, 0, size, size, size * frames, size);
    }
}
