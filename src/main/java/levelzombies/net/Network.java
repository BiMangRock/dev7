package levelzombies.net;

import levelzombies.LevelZombies;
import levelzombies.client.ClientZombies;
import levelzombies.data.ZombieData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Map;
import java.util.Optional;

public final class Network {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            LevelZombies.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {
    }

    public static void init() {
        CHANNEL.registerMessage(0, ZombieSync.class, ZombieSync::write, ZombieSync::read, (message, context) -> {
            context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientZombies.receive(message)));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToTracking(Zombie zombie, ZombieData data) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> zombie), message(zombie, data));
    }

    public static void sendTo(ServerPlayer player, Zombie zombie, ZombieData data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message(zombie, data));
    }

    private static ZombieSync message(Zombie zombie, ZombieData data) {
        return new ZombieSync(zombie.getId(), data.grade(), data.level(), data.healthScale(),
                data.bodyScale(), data.barrier(), Map.copyOf(data.abilities()));
    }
}
