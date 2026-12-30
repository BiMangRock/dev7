package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 졸음이 쌓인 정도(0~100)와, 잠들었다면 남은 시간 */
public record Drowsy(int amount, int asleepTicks) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(amount);
        buffer.writeVarInt(asleepTicks);
    }

    static Drowsy read(FriendlyByteBuf buffer) {
        return new Drowsy(buffer.readVarInt(), buffer.readVarInt());
    }
}
