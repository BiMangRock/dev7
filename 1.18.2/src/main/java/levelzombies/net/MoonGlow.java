package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 하늘이 붉은 정도. 0이면 보통 하늘이고 1이면 붉은 달이 떠 있다. */
public record MoonGlow(float strength) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeFloat(strength);
    }

    public static MoonGlow read(FriendlyByteBuf buffer) {
        return new MoonGlow(buffer.readFloat());
    }
}
