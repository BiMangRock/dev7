package levelzombies.net;

import levelzombies.mob.StonePose;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 오래 굳는 석화에 걸린 몹
 *
 * @param age 굳은 뒤 지난 틱. 풀려났으면 -1
 */
public record Stoned(int entityId, int age, StonePose pose) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeInt(age);
        pose.write(buffer);
    }

    public static Stoned read(FriendlyByteBuf buffer) {
        return new Stoned(buffer.readVarInt(), buffer.readInt(), StonePose.read(buffer));
    }
}
