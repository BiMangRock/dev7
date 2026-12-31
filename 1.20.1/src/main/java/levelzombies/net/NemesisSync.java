package levelzombies.net;

import levelzombies.data.ZombieData;
import levelzombies.nemesis.Fellows;
import levelzombies.nemesis.FlagStyle;
import levelzombies.nemesis.Grudge;
import levelzombies.nemesis.Lesson;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * 숙적과 부하, 동료애로 얻은 것의 모습.
 *
 * @param owner 이름의 주인. 숙적이 아니면 null
 * @param gang  습격에 따라온 부하인가
 * @param ring  결투하는 자리. 결투가 아니면 null
 * @param fellows 동료애로 얻은 능력. 얻은 차례대로다.
 */
public record NemesisSync(int entityId, @Nullable UUID owner, String name, int stage, List<Lesson> lessons, FlagStyle flag, boolean gang, @Nullable Vec3 ring, List<String> fellows) {
    public static NemesisSync of(Zombie zombie, ZombieData data) {
        Grudge grudge = data.grudge;
        return new NemesisSync(zombie.getId(), grudge.owner(), grudge.name(), grudge.stage(), grudge.lessons(), grudge.flag(), grudge.gang() != null, grudge.ring, data.fellows.gained());
    }

    public boolean isEmpty() {
        return owner == null && !gang && fellows.isEmpty();
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeBoolean(owner != null);
        if (owner != null) {
            buffer.writeUUID(owner);
            buffer.writeUtf(name, 64);
            buffer.writeByte(stage);
            buffer.writeByte(Lesson.pack(lessons));
            buffer.writeByte(flag.ordinal());
            buffer.writeBoolean(ring != null);
            if (ring != null) {
                buffer.writeDouble(ring.x);
                buffer.writeDouble(ring.y);
                buffer.writeDouble(ring.z);
            }
        }
        buffer.writeBoolean(gang);
        buffer.writeCollection(fellows, (into, id) -> into.writeUtf(id, 64));
    }

    public static NemesisSync read(FriendlyByteBuf buffer) {
        int entity = buffer.readVarInt();
        UUID owner = null;
        String name = "";
        int stage = 0;
        List<Lesson> lessons = List.of();
        FlagStyle flag = FlagStyle.NORMAL;
        Vec3 ring = null;
        if (buffer.readBoolean()) {
            owner = buffer.readUUID();
            name = buffer.readUtf(64);
            stage = Math.max(0, Math.min(Grudge.LAST, buffer.readByte()));
            lessons = Lesson.unpack(buffer.readByte());
            flag = FlagStyle.at(buffer.readByte());
            if (buffer.readBoolean()) ring = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }
        boolean gang = buffer.readBoolean();
        List<String> fellows = buffer.readList(from -> from.readUtf(64));
        return new NemesisSync(entity, owner, name, stage, lessons, flag, gang, ring, fellows.subList(0, Math.min(Fellows.MOST, fellows.size())));
    }
}
