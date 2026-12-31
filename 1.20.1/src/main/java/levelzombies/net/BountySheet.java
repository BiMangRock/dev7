package levelzombies.net;

import levelzombies.bounty.Notice;
import net.minecraft.network.FriendlyByteBuf;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * 게시판에 붙은 전단 모두. 받으면 창이 열린다.
 *
 * @param chosen    길 안내를 켜 둔 좀비
 * @param nemesis   이 사람의 숙적. 없으면 null
 * @param constable 포졸이 살아 있는가. 없으면 새 전단이 붙지 않는다.
 */
public record BountySheet(List<Notice> notices, @Nullable UUID chosen, @Nullable UUID nemesis, boolean constable, long now) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeCollection(notices, (into, notice) -> notice.write(into));
        buffer.writeBoolean(chosen != null);
        if (chosen != null) buffer.writeUUID(chosen);
        buffer.writeBoolean(nemesis != null);
        if (nemesis != null) buffer.writeUUID(nemesis);
        buffer.writeBoolean(constable);
        buffer.writeLong(now);
    }

    public static BountySheet read(FriendlyByteBuf buffer) {
        return new BountySheet(buffer.readList(Notice::read), buffer.readBoolean() ? buffer.readUUID() : null, buffer.readBoolean() ? buffer.readUUID() : null, buffer.readBoolean(), buffer.readLong());
    }
}
