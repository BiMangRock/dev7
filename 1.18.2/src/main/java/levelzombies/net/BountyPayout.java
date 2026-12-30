package levelzombies.net;

import levelzombies.bounty.Badge;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 현상금을 받는 순간의 그림.
 *
 * @param times   1, 2, 5배
 * @param amount  곱한 뒤의 정수
 * @param revenge 나를 죽였던 좀비라서 큐브를 더 받는가
 * @param mine    구경하는 것이 아니라 내가 받는가
 */
public record BountyPayout(Badge badge, int times, int amount, boolean revenge, boolean mine) {
    public void write(FriendlyByteBuf buffer) {
        badge.write(buffer);
        buffer.writeByte(times);
        buffer.writeVarInt(amount);
        buffer.writeBoolean(revenge);
        buffer.writeBoolean(mine);
    }

    public static BountyPayout read(FriendlyByteBuf buffer) {
        return new BountyPayout(Badge.read(buffer), buffer.readByte(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean());
    }
}
