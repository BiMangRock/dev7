package levelzombies.net;

import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import net.minecraft.network.FriendlyByteBuf;

import java.util.LinkedHashMap;
import java.util.Map;

/** 화면에 보여 줄 좀비 정보. 서버에서 플레이어에게 보낸다. */
public record ZombieSync(int entityId, int grade, int level, float healthScale, float bodyScale, float barrier, boolean revealed,
                         Map<Ability, Integer> abilities) {

    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeByte(grade);
        buffer.writeVarInt(level);
        buffer.writeFloat(healthScale);
        buffer.writeFloat(bodyScale);
        buffer.writeFloat(barrier);
        buffer.writeBoolean(revealed);
        buffer.writeVarInt(abilities.size());
        abilities.forEach((ability, lv) -> {
            buffer.writeUtf(ability.id);
            buffer.writeVarInt(lv);
        });
    }

    public static ZombieSync read(FriendlyByteBuf buffer) {
        int entityId = buffer.readVarInt();
        int grade = buffer.readByte();
        int level = buffer.readVarInt();
        float healthScale = buffer.readFloat();
        float bodyScale = buffer.readFloat();
        float barrier = buffer.readFloat();
        boolean revealed = buffer.readBoolean();
        Map<Ability, Integer> abilities = new LinkedHashMap<>();
        int count = buffer.readVarInt();
        for (int i = 0; i < count; i++) {
            Ability ability = Abilities.byId(buffer.readUtf());
            int lv = buffer.readVarInt();
            if (ability != null) abilities.put(ability, lv);
        }
        return new ZombieSync(entityId, grade, level, healthScale, bodyScale, barrier, revealed, abilities);
    }
}
