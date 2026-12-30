package levelzombies.net;

import levelzombies.bounty.Badge;
import levelzombies.data.Kind;
import net.minecraft.network.FriendlyByteBuf;

/** 새로 수배됐거나 등급이 오른 좀비의 전단을 화면 옆에 잠깐 띄운다. */
public record BountyNews(Badge badge, Kind kind, int grade, int level) {
    public void write(FriendlyByteBuf buffer) {
        badge.write(buffer);
        buffer.writeEnum(kind);
        buffer.writeByte(grade);
        buffer.writeVarInt(level);
    }

    public static BountyNews read(FriendlyByteBuf buffer) {
        return new BountyNews(Badge.read(buffer), buffer.readEnum(Kind.class), buffer.readByte(), buffer.readVarInt());
    }
}
