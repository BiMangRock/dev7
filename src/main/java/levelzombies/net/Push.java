package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** 플레이어의 속도에 더할 값 */
public record Push(Vec3 speed) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeFloat((float) speed.x);
        buffer.writeFloat((float) speed.y);
        buffer.writeFloat((float) speed.z);
    }

    public static Push read(FriendlyByteBuf buffer) {
        return new Push(new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
    }
}
