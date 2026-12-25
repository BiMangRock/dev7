package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 몹이나 플레이어의 석화 정도. 100이면 석상, 0이면 풀림 */
public record Petrified(int entityId, int percent) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeVarInt(percent);
    }

    public static Petrified read(FriendlyByteBuf buffer) {
        return new Petrified(buffer.readVarInt(), buffer.readVarInt());
    }
}
