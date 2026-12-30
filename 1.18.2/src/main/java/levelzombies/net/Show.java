package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 장면 하나를 재생하라는 알림.
 *
 * @param source  장면을 일으킨 몹. 이미 없을 수도 있다.
 * @param target  장면의 상대. 없으면 -1
 * @param origin  장면이 놓이는 자리
 * @param yaw     장면의 앞쪽
 * @param seconds 준비 시간이나 날아가는 시간. 뜻은 장면마다 다르다.
 * @param number  반지름이나 등급. 뜻은 장면마다 다르다.
 * @param places  소환할 자리처럼 장면이 가리키는 곳들
 */
public record Show(Scene scene, int source, int target, Vec3 origin, float yaw, float seconds, float number, List<Vec3> places) {
    private static final int MAX_PLACES = 32;

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(scene);
        buffer.writeVarInt(source);
        buffer.writeVarInt(target + 1);
        writePlace(buffer, origin);
        buffer.writeFloat(yaw);
        buffer.writeFloat(seconds);
        buffer.writeFloat(number);
        buffer.writeCollection(places.subList(0, Math.min(MAX_PLACES, places.size())), Show::writePlace);
    }

    public static Show read(FriendlyByteBuf buffer) {
        return new Show(buffer.readEnum(Scene.class), buffer.readVarInt(), buffer.readVarInt() - 1, readPlace(buffer), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readList(Show::readPlace));
    }

    private static void writePlace(FriendlyByteBuf buffer, Vec3 place) {
        buffer.writeDouble(place.x);
        buffer.writeDouble(place.y);
        buffer.writeDouble(place.z);
    }

    private static Vec3 readPlace(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
