package levelzombies.client.nemesis;

import levelzombies.LevelZombies;
import levelzombies.client.fx.EffectScreen;
import levelzombies.nemesis.Fellows;
import levelzombies.net.NemesisSync;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 서버가 보내 준 숙적과 부하, 동료애의 모습 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID, value = Dist.CLIENT)
public final class Marks {
    /** since는 마지막으로 동료를 이어받은 시각(초) */
    record Mark(NemesisSync sync, double since) {
    }

    private static final Map<Integer, Mark> KNOWN = new HashMap<>();

    private Marks() {
    }

    public static void receive(NemesisSync sync) {
        Mark old = KNOWN.get(sync.entityId());
        double since = old == null ? -100 : sync.fellows().size() > old.sync.fellows().size() ? EffectScreen.now() : old.since;
        if (sync.isEmpty()) KNOWN.remove(sync.entityId());
        else KNOWN.put(sync.entityId(), new Mark(sync, since));
        if (Minecraft.getInstance().level != null) reach(Minecraft.getInstance().level.getEntity(sync.entityId()));
    }

    /** 깃발과 커다란 혼은 몸보다 훨씬 커서, 몸이 화면 밖이어도 그린다. */
    private static void reach(@Nullable Entity entity) {
        Mark mark = entity == null ? null : KNOWN.get(entity.getId());
        if (mark != null) entity.noCulling = mark.sync.stage() >= 2 || mark.sync.fellows().size() >= Fellows.MOST;
    }

    @Nullable
    static Mark mark(Entity entity) {
        return KNOWN.get(entity.getId());
    }

    @Nullable
    public static NemesisSync get(Entity entity) {
        Mark mark = KNOWN.get(entity.getId());
        return mark == null ? null : mark.sync;
    }

    /** 화면의 사람을 노리는 숙적인가 */
    public static boolean isMine(NemesisSync sync) {
        UUID me = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getUUID();
        return me != null && me.equals(sync.owner());
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isClientSide) reach(event.getEntity());
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveWorldEvent event) {
        if (event.getWorld().isClientSide) KNOWN.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        KNOWN.clear();
        Faces.clear();
    }
}
