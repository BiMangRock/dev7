package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import levelzombies.dex.DexBook;
import levelzombies.net.ZombieSync;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 바라보는 좀비의 능력을 화면 왼쪽에 그림으로 보여 준다. 웅크리면 이름이, 도감을 들면 설명이 나온다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class LookPanel {
    private static final int MARGIN = 6;
    private static final int PER_ROW = 6;
    private static final int MAX_ICONS = 18;
    private static final int LINE = 10;

    @Nullable
    private static Zombie target;

    private LookPanel() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) target = findTarget();
    }

    @Nullable
    private static Zombie findTarget() {
        Minecraft game = Minecraft.getInstance();
        Entity viewer = game.getCameraEntity();
        if (viewer == null || game.level == null) return null;
        // 벽 뒤의 좀비는 보이지 않게 블록까지만 찾는다.
        HitResult block = viewer.pick(HeadLabel.RANGE, 1, false);
        Vec3 from = viewer.getEyePosition(1);
        Vec3 to = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, from, to,
                viewer.getBoundingBox().expandTowards(to.subtract(from)).inflate(1),
                entity -> entity.isPickable() && !entity.isSpectator() && !entity.isInvisibleTo(game.player),
                from.distanceToSqr(to));
        return hit != null && hit.getEntity() instanceof Zombie zombie ? zombie : null;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || target == null || !target.isAlive()
                || game.options.hideGui || game.options.renderDebug) return;
        ZombieSync info = ClientZombies.get(target);
        if (info == null) return;
        double distance = game.player == null ? 0 : target.distanceToSqr(game.player);
        double range = ClientZombies.labelRange(info);
        if (distance > range * range || ClientZombies.isHidden(target)) return;

        Font font = game.font;
        int maxWidth = event.getWindow().getGuiScaledWidth() * 2 / 5;
        List<Component> lines = new ArrayList<>();
        lines.add(ZombieText.title(target, info));
        // 그림이 무엇인지 모르겠으면 웅크려서 이름을 볼 수 있다.
        boolean names = game.player != null && game.player.isShiftKeyDown();
        if (names) lines.addAll(ZombieText.abilities(info, font, maxWidth));

        if (game.player != null && DexBook.isHeld(game.player)) {
            drawNotes(event.getMatrixStack(), font, lines.get(0), info, maxWidth, event.getWindow().getGuiScaledHeight());
            return;
        }

        List<Map.Entry<Ability, Integer>> icons = names ? List.of() : ZombieText.sorted(info);
        int shown = Math.min(MAX_ICONS, icons.size());
        int hidden = icons.size() - shown;
        int rows = (shown + PER_ROW - 1) / PER_ROW;

        int width = Math.max(lines.stream().mapToInt(font::width).max().orElse(0), Math.min(shown, PER_ROW) * AbilityIcons.CELL);
        int lineHeight = font.lineHeight + 2;
        int top = event.getWindow().getGuiScaledHeight() / 3;
        int iconTop = top + lines.size() * lineHeight;
        int bottom = iconTop + rows * AbilityIcons.CELL + (hidden > 0 ? lineHeight : 0);
        PoseStack pose = event.getMatrixStack();
        GuiComponent.fill(pose, MARGIN - 4, top - 4, MARGIN + width + 4, bottom + 2, 0x90000000);
        for (int i = 0; i < lines.size(); i++) {
            font.drawShadow(pose, lines.get(i), MARGIN, top + i * lineHeight, 0xFFFFFF);
        }
        for (int i = 0; i < shown; i++) {
            AbilityIcons.draw(pose, font, icons.get(i), info.night().contains(icons.get(i).getKey()),
                    MARGIN + i % PER_ROW * AbilityIcons.CELL, iconTop + i / PER_ROW * AbilityIcons.CELL);
        }
        if (hidden > 0) font.drawShadow(pose, "+" + hidden, MARGIN, bottom - font.lineHeight, 0xAAAAAA);
    }

    /** 도감을 들고 있으면 능력마다 무엇을 하는지 적어 준다. */
    private static void drawNotes(PoseStack pose, Font font, Component title, ZombieSync info, int maxWidth, int height) {
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(title, maxWidth));
        List<Map.Entry<Ability, Integer>> all = ZombieText.sorted(info);
        int most = height * 2 / 3 / LINE, left = all.size();
        for (Map.Entry<Ability, Integer> one : all) {
            Ability ability = one.getKey();
            List<FormattedCharSequence> more = new ArrayList<>(font.split(new TextComponent("").append(ability.name()).append(" " + one.getValue()).withStyle(ChatFormatting.GOLD), maxWidth));
            more.addAll(font.split(new TranslatableComponent("levelzombies.dex." + ability.id).withStyle(ChatFormatting.GRAY), maxWidth));
            if (lines.size() + more.size() > most) break;
            lines.addAll(more);
            left--;
        }
        if (left > 0) lines.addAll(font.split(new TextComponent("+" + left).withStyle(ChatFormatting.DARK_GRAY), maxWidth));
        int width = lines.stream().mapToInt(font::width).max().orElse(0), top = Math.max(8, (height - lines.size() * LINE) / 2);
        GuiComponent.fill(pose, MARGIN - 4, top - 4, MARGIN + width + 4, top + lines.size() * LINE + 2, 0xA0000000);
        for (int i = 0; i < lines.size(); i++) font.drawShadow(pose, lines.get(i), MARGIN, top + i * LINE, 0xFFFFFF);
    }
}
