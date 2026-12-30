package levelzombies.dawn;

import levelzombies.LevelZombies;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 천지개벽의 푸른 원 안에서 무기를 들고 오른쪽 클릭하면 바닥에 꽂힌다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class DawnEvents {
    private static final double RANGE = 24;

    private DawnEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!plants(event)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!plants(event)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static boolean plants(PlayerInteractEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return false;
        for (DawnPriest boss : player.level().getEntitiesOfClass(DawnPriest.class, player.getBoundingBox().inflate(RANGE))) if (boss.plant(player)) return true;
        return false;
    }
}
