package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.LevelZombies;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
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

/** 바라보는 좀비의 능력을 화면 왼쪽에 보여 준다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class LookPanel {
    private static final int MARGIN = 6;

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
        lines.addAll(ZombieText.abilities(info, font, maxWidth));

        int width = lines.stream().mapToInt(font::width).max().orElse(0);
        int lineHeight = font.lineHeight + 2;
        int top = event.getWindow().getGuiScaledHeight() / 3;
        PoseStack pose = event.getMatrixStack();
        GuiComponent.fill(pose, MARGIN - 4, top - 4, MARGIN + width + 4, top + lines.size() * lineHeight + 2, 0x90000000);
        for (int i = 0; i < lines.size(); i++) {
            font.drawShadow(pose, lines.get(i), MARGIN, top + i * lineHeight, 0xFFFFFF);
        }
    }
}
