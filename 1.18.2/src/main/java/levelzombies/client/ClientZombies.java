package levelzombies.client;

import levelzombies.LevelZombies;
import levelzombies.ability.HighAbilities;
import levelzombies.client.fx.Grims;
import levelzombies.client.look.Looks;
import levelzombies.data.ZombieData;
import levelzombies.net.Push;
import levelzombies.net.ZombieSync;
import levelzombies.relic.Follower;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** 서버가 보내 준 좀비 정보 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class ClientZombies {
    // 정보가 좀비보다 먼저 도착할 수 있어서 좀비가 아니라 번호로 적어 둔다.
    private static final Map<Integer, ZombieSync> KNOWN = new HashMap<>();

    private static final float GROWTH_PER_TICK = 0.015F;

    private ClientZombies() {
    }

    public static void receive(ZombieSync message) {
        KNOWN.put(message.entityId(), message);
        Grims.receive(message);
    }

    @Nullable
    public static ZombieSync get(Entity entity) {
        return KNOWN.get(entity.getId());
    }

    /** 정보를 받은 좀비 모두. 아직 화면에 없는 것도 있다. */
    public static Collection<ZombieSync> all() {
        return KNOWN.values();
    }

    public static void push(Push message) {
        Player player = Minecraft.getInstance().player;
        if (player != null) player.push(message.speed().x, message.speed().y, message.speed().z);
    }

    /** [투명한] 때문에 이 거리에서는 안 보이는가 */
    public static boolean isHidden(Entity entity) {
        ZombieSync info = entity instanceof Zombie ? get(entity) : null;
        Player player = Minecraft.getInstance().player;
        if (info == null || info.revealed() || player == null || player.isSpectator()) return false;
        int lv = info.abilities().getOrDefault(HighAbilities.INVISIBLE, 0);
        return lv > 0 && entity.distanceToSqr(player) > HighAbilities.sightRange(lv) * HighAbilities.sightRange(lv);
    }

    /** 가까이에서 [피의 축제]를 열고 있는 좀비가 있는가 */
    static boolean isFeastNear(double range) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return false;
        for (ZombieSync info : KNOWN.values()) {
            if (!info.feasting()) continue;
            Entity zombie = player.level.getEntity(info.entityId());
            if (zombie != null && zombie.isAlive() && zombie.distanceToSqr(player) <= range * range) return true;
        }
        return false;
    }

    /** 머리 위 글과 능력 목록이 보이는 거리 */
    static double labelRange(ZombieSync info) {
        int stealth = info.abilities().getOrDefault(HighAbilities.STEALTH, 0);
        return stealth > 0 ? HighAbilities.sightRange(stealth) : HeadLabel.RANGE;
    }

    /** 조준과 그리기가 커진 몸을 알 수 있게 한다. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (!event.getEntity().level.isClientSide) return;
        ZombieSync info = get(event.getEntity());
        ZombieData data = info == null ? null : ZombieData.get(event.getEntity());
        if (data == null) return;
        // 처음 볼 때는 바로, 그 뒤에는 0.5초에 걸쳐 커진다.
        float gap = info.bodyScale() - data.bodyScale();
        boolean first = event.getEntity().tickCount <= 2;
        data.setBodyScale(first ? info.bodyScale() : data.bodyScale() + Math.max(-GROWTH_PER_TICK, Math.min(GROWTH_PER_TICK, gap)));
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        if (!event.getWorld().isClientSide) return;
        forget(event.getEntity().getId());
        // 부하의 모습을 대신 그리던 몹은 세계에 없어서 함께 지워야 한다.
        if (event.getEntity() instanceof Follower follower && follower.puppet != null) forget(follower.puppet.getId());
    }

    private static void forget(int entity) {
        KNOWN.remove(entity);
        Looks.forget(entity);
        Grims.forget(entity);
        Gauge.forget(entity);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        KNOWN.clear();
        Looks.clear();
        Gauge.clear();
    }
}
