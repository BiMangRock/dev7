package levelzombies.net;

import levelzombies.child.ChildData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;

/** 기술 수첩에 보일 아이의 기록. open이면 창을 새로 연다. */
public record ChildSheet(CompoundTag data, boolean open) {
    public static ChildSheet of(ChildData data, Level level, boolean open) {
        return new ChildSheet(data.sheet(level), open);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeNbt(data);
        buffer.writeBoolean(open);
    }

    public static ChildSheet read(FriendlyByteBuf buffer) {
        CompoundTag data = buffer.readNbt();
        return new ChildSheet(data == null ? new CompoundTag() : data, buffer.readBoolean());
    }
}
