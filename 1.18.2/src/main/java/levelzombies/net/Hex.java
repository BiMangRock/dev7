package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * 내게 걸린 봉인과 사망 선고. 화면에 자물쇠와 남은 시간을 그린다.
 *
 * @param slots 잠긴 핫바 칸마다 한 자리씩
 * @param ticks 칸이 풀릴 때까지 남은 시간
 * @param doom  사망 선고가 떨어질 때까지 남은 시간. 없으면 0
 */
public record Hex(int slots, int ticks, int doom) {
    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(slots);
        buffer.writeVarInt(ticks);
        buffer.writeVarInt(doom);
    }

    static Hex read(FriendlyByteBuf buffer) {
        return new Hex(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }
}
