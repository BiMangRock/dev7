package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 플레이어가 그 시간 동안 움직이지 못한다. */
public record Stun(int ticks) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(ticks);
    }

    public static Stun read(FriendlyByteBuf buffer) {
        return new Stun(buffer.readVarInt());
    }
}
