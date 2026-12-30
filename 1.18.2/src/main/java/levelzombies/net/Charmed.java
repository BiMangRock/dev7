package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 클로리스에게 매혹되어 그쪽으로 걸어간다. */
public record Charmed(int charmerId, int ticks) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(charmerId);
        buffer.writeVarInt(ticks);
    }

    static Charmed read(FriendlyByteBuf buffer) {
        return new Charmed(buffer.readVarInt(), buffer.readVarInt());
    }
}
