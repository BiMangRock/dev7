package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 굳은 플레이어가 움직이는 키를 눌렀다. */
public record Struggle() {
    public void write(FriendlyByteBuf buffer) {
    }

    public static Struggle read(FriendlyByteBuf buffer) {
        return new Struggle();
    }
}
