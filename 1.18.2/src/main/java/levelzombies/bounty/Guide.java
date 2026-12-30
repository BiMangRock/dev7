package levelzombies.bounty;

import levelzombies.LevelZombies;
import levelzombies.net.BountyGuide;
import levelzombies.net.Network;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

/** 전단을 고른 사람에게만 보이는 길 안내. 한 번에 한 마리만 쫓는다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Guide {
    private static final Map<UUID, UUID> CHOSEN = new HashMap<>();

    private Guide() {
    }

    @Nullable
    public static UUID chosen(ServerPlayer player) {
        return CHOSEN.get(player.getUUID());
    }

    /** 같은 전단을 다시 고르면 끈다. */
    public static void choose(ServerPlayer player, UUID zombie) {
        Notice notice = BountyBoard.get(player.getServer()).find(zombie);
        if (zombie.equals(CHOSEN.get(player.getUUID())) || notice == null || notice.isCaught() || !notice.posted()) {
            stop(player);
            return;
        }
        CHOSEN.put(player.getUUID(), zombie);
        update(player);
    }

    private static void stop(ServerPlayer player) {
        if (CHOSEN.remove(player.getUUID()) != null) Network.guide(player, BountyGuide.OFF);
    }

    /** 불러와져 있으면 지금 자리, 아니면 마지막으로 본 자리를 가리킨다. */
    private static void update(ServerPlayer player) {
        UUID zombie = CHOSEN.get(player.getUUID());
        Notice notice = BountyBoard.get(player.getServer()).find(zombie);
        if (notice == null || notice.isCaught()) {
            stop(player);
            return;
        }
        for (ServerLevel level : player.getServer().getAllLevels()) {
            Entity entity = level.getEntity(zombie);
            if (entity == null || !entity.isAlive()) continue;
            Network.guide(player, new BountyGuide(notice, entity.position(), level.dimension().location(), true));
            return;
        }
        Network.guide(player, new BountyGuide(notice, net.minecraft.world.phys.Vec3.atBottomCenterOf(notice.place()), notice.world(), false));
    }

    static void onCaught(MinecraftServer server, UUID zombie) {
        end(server, zombie, null);
    }

    /** 사라졌으면 왜 꺼졌는지 알린다. */
    static void onLost(MinecraftServer server, UUID zombie) {
        end(server, zombie, "levelzombies.bounty.lost");
    }

    private static void end(MinecraftServer server, UUID zombie, @Nullable String why) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!zombie.equals(CHOSEN.get(player.getUUID()))) continue;
            stop(player);
            if (why != null) player.displayClientMessage(new TranslatableComponent(why), true);
        }
    }

    static void clear() {
        CHOSEN.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0 && CHOSEN.containsKey(player.getUUID())) update(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHOSEN.remove(event.getPlayer().getUUID());
    }
}
