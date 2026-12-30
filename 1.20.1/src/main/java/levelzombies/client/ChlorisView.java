package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.mob.ChlorisBriar;
import levelzombies.mob.ChlorisSeed;
import levelzombies.net.Charmed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 넝쿨이나 뿌리 감옥에 묶이거나 파리지옥에 물린 발, 매혹되어 저절로 걷는 몸 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ChlorisView {
    private static final float TURN_SPEED = 15;
    private static final double STOP_DISTANCE = 2;

    private static int charmer = -1;
    private static int charmedUntil;

    private ChlorisView() {
    }

    public static void charm(Charmed message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        charmer = message.charmerId();
        charmedUntil = player.tickCount + message.ticks();
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        if (charmer >= 0) walkToCharmer(event, player);
        if (!isHeld(player)) return;
        event.getInput().leftImpulse = 0;
        event.getInput().forwardImpulse = 0;
        event.getInput().jumping = false;
    }

    private static void walkToCharmer(MovementInputUpdateEvent event, LocalPlayer player) {
        Entity target = player.level().getEntity(charmer);
        if (target == null || !target.isAlive() || !player.isAlive() || player.tickCount >= charmedUntil) {
            charmer = -1;
            return;
        }
        Vec3 gap = target.position().subtract(player.position());
        player.setYRot(Mth.approachDegrees(player.getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), TURN_SPEED));
        event.getInput().leftImpulse = 0;
        event.getInput().forwardImpulse = gap.horizontalDistance() > STOP_DISTANCE ? 1 : 0;
        event.getInput().jumping = player.horizontalCollision;
        event.getInput().shiftKeyDown = false;
    }

    private static boolean isHeld(LocalPlayer player) {
        return !player.level().getEntitiesOfClass(ChlorisSeed.class, player.getBoundingBox().inflate(4), seed -> seed.isAlive() && seed.held() == player).isEmpty()
                || !player.level().getEntitiesOfClass(ChlorisBriar.class, player.getBoundingBox().inflate(2), cage -> cage.held() == player).isEmpty();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        charmer = -1;
    }
}
