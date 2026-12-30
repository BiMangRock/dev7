package levelzombies.net;

import levelzombies.bounty.Notice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 쫓고 있는 좀비가 있는 곳. 1초마다 보낸다.
 *
 * @param notice null이면 길 안내를 끈다.
 * @param sure   지금 자리면 true, 마지막으로 본 자리면 false
 */
public record BountyGuide(@Nullable Notice notice, Vec3 place, @Nullable ResourceLocation world, boolean sure) {
    public static final BountyGuide OFF = new BountyGuide(null, Vec3.ZERO, null, false);

    public void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(notice != null);
        if (notice == null) return;
        notice.write(buffer);
        buffer.writeDouble(place.x);
        buffer.writeDouble(place.y);
        buffer.writeDouble(place.z);
        buffer.writeResourceLocation(world);
        buffer.writeBoolean(sure);
    }

    public static BountyGuide read(FriendlyByteBuf buffer) {
        if (!buffer.readBoolean()) return OFF;
        return new BountyGuide(Notice.read(buffer), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readResourceLocation(), buffer.readBoolean());
    }
}
