package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 도감의 goal번째 보상을 받겠다고 알린다. */
public record DexGift(int goal) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeByte(goal);
    }

    public static DexGift read(FriendlyByteBuf buffer) {
        return new DexGift(buffer.readByte());
    }
}
