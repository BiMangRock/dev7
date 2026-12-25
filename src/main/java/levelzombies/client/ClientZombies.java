package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import levelzombies.net.ZombieSync;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** 서버가 보내 준 좀비 정보 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ClientZombies {
    // 정보가 좀비보다 먼저 도착할 수 있어서 좀비가 아니라 번호로 적어 둔다.
    private static final Map<Integer, ZombieSync> KNOWN = new HashMap<>();

    private ClientZombies() {
    }

    public static void receive(ZombieSync message) {
        KNOWN.put(message.entityId(), message);
    }

    @Nullable
    public static ZombieSync get(Entity entity) {
        return KNOWN.get(entity.getId());
    }

    /** 조준과 그리기가 커진 몸을 알 수 있게 한다. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (!event.getEntity().level.isClientSide) return;
        ZombieSync info = get(event.getEntity());
        ZombieData data = info == null ? null : ZombieData.get(event.getEntity());
        if (data != null) data.setBodyScale(info.bodyScale());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        if (event.getWorld().isClientSide) KNOWN.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        KNOWN.clear();
    }
}
