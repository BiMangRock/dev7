package levelzombies.client.scroll;

import com.mojang.math.Vector3f;
import levelzombies.LevelZombies;
import levelzombies.scroll.Carving;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.Rune;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** 새긴 무기를 휘두를 때 날리는 가루와, 결과를 기다리는 무기의 두근거림 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ScrollView {
    private static final double RANGE = 32;
    /** 휘두르는 동안 가루가 날리는 틱 */
    private static final int SWING_TICKS = 5;
    private static final int[] CONFETTI = {0xFF4858, 0x4880FF, 0xFFD840, 0xB060FF};

    private ScrollView() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || game.level == null || game.isPaused()) return;
        for (Player player : game.level.players()) {
            if (!player.swinging || player.swingTime > SWING_TICKS || player.isInvisible() || player.distanceToSqr(game.gameRenderer.getMainCamera().getPosition()) > RANGE * RANGE) continue;
            Rune rune = Rune.in(player.getItemInHand(player.swingingArm));
            if (rune != null) swing(player, rune.kind());
        }
    }

    /** 오른쪽 위에서 왼쪽 아래로 베는 길을 따라 뿌린다. */
    private static void swing(Player player, Engraving kind) {
        Random random = player.getRandom();
        Vec3 look = player.getLookAngle(), side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        for (int i = 0; i < 3; i++) {
            double k = (Math.max(0, player.swingTime) + random.nextDouble()) / (SWING_TICKS + 1);
            Vec3 place = player.getEyePosition().add(look.scale(1.5 + 0.4 * random.nextDouble())).add(side.scale(0.9 - 1.8 * k)).add(0, 0.35 - 0.8 * k, 0);
            player.level.addParticle(dust(kind, random), place.x, place.y, place.z, look.x * 0.05, 0.01, look.z * 0.05);
        }
    }

    private static ParticleOptions dust(Engraving kind, Random random) {
        return switch (kind) {
            case WRAITH -> random.nextInt(3) == 0 ? ParticleTypes.SOUL_FIRE_FLAME : dust(kind.color, 0.9F);
            case HOLY -> random.nextInt(3) == 0 ? ParticleTypes.END_ROD : dust(kind.color, 0.9F);
            case STONE -> dust(random.nextBoolean() ? kind.color : 0x9A9E90, 1);
            case JEST -> dust(CONFETTI[random.nextInt(CONFETTI.length)], 1);
            default -> dust(kind.color, 1);
        };
    }

    private static DustParticleOptions dust(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F), size);
    }

    /** 주문서를 바른 무기의 칸이 결과가 나올 때까지 그 보스의 색으로 두근거린다. */
    @SubscribeEvent
    public static void onSlots(ContainerScreenEvent.DrawForeground event) {
        if (event.getContainerScreen() instanceof CreativeModeInventoryScreen) return;
        for (Slot slot : event.getContainerScreen().getMenu().slots) {
            Rune rune = Carving.waiting(slot.getItem());
            if (rune == null || !slot.isActive()) continue;
            float beat = Mth.abs(Mth.sin((float) (Util.getMillis() % 100000) / 160));
            GuiComponent.fill(event.getPoseStack(), slot.x, slot.y, slot.x + 16, slot.y + 16, (int) (40 + 110 * beat) << 24 | rune.kind().color);
        }
    }
}
