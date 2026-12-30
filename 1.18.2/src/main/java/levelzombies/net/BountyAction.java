package levelzombies.net;

import levelzombies.bounty.Guide;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** 전단을 골라 길 안내를 켜거나 끈다. */
public record BountyAction(UUID zombie) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeUUID(zombie);
    }

    public static BountyAction read(FriendlyByteBuf buffer) {
        return new BountyAction(buffer.readUUID());
    }

    void run(ServerPlayer player) {
        if (player.isAlive()) Guide.choose(player, zombie);
    }
}
