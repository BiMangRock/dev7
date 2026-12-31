package levelzombies.net;

import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.bounty.Badge;
import levelzombies.data.Kind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 화면에 보여 줄 좀비 정보. 서버에서 플레이어에게 보낸다.
 *
 * @param scenting [피 냄새]로 강해져 있는가
 * @param hunting  제물에게 뛰어가고 있는가
 * @param badge    수배됐으면 별명과 현상금
 * @param swallowed [흡수]로 마지막에 삼킨 플레이어의 이름. 없으면 빈 글
 * @param captain 붉은 달의 핏빛 대장인가
 * @param grim    적응, 영역 전개, 복사, 사망 선고의 상태
 * @param dice    등에 꽂힌 칩마다 주사위에서 나온 눈
 * @param clock 보물 좀비가 달아나기까지 남은 초. 아직 들키지 않았으면 -1
 * @param loot  낚시꾼이 빼앗아 바구니에 꽂은 것. 없으면 공기
 */
public record ZombieSync(int entityId, Kind kind, boolean raging, boolean feasting, boolean scenting, boolean hunting, int grade, int level, float healthScale, float bodyScale, float barrier, boolean revealed,
                         boolean canRevive, Set<State> states, int minions, Map<Ability, Integer> abilities, Set<Ability> night, Badge badge, String swallowed, boolean captain, Grim grim, List<Integer> dice, int clock, Item loot) {

    public ZombieSync(int entityId, Kind kind, boolean raging, boolean feasting, boolean scenting, boolean hunting, int grade, int level, float healthScale, float bodyScale, float barrier, boolean revealed,
                      boolean canRevive, Set<State> states, int minions, Map<Ability, Integer> abilities, Set<Ability> night) {
        this(entityId, kind, raging, feasting, scenting, hunting, grade, level, healthScale, bodyScale, barrier, revealed, canRevive, states, minions, abilities, night, Badge.NONE, "", false, Grim.NONE, List.of(), -1, Items.AIR);
    }


    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeEnum(kind);
        buffer.writeBoolean(raging);
        buffer.writeBoolean(feasting);
        buffer.writeBoolean(scenting);
        buffer.writeBoolean(hunting);
        buffer.writeByte(grade);
        buffer.writeVarInt(level);
        buffer.writeFloat(healthScale);
        buffer.writeFloat(bodyScale);
        buffer.writeFloat(barrier);
        buffer.writeBoolean(revealed);
        buffer.writeBoolean(canRevive);
        buffer.writeByte(State.toBits(states));
        buffer.writeByte(minions);
        buffer.writeVarInt(abilities.size());
        abilities.forEach((ability, lv) -> {
            buffer.writeUtf(ability.id);
            buffer.writeVarInt(lv);
            buffer.writeBoolean(night.contains(ability));
        });
        badge.write(buffer);
        buffer.writeUtf(swallowed);
        buffer.writeBoolean(captain);
        grim.write(buffer);
        buffer.writeCollection(dice, FriendlyByteBuf::writeVarInt);
        buffer.writeByte(clock);
        buffer.writeVarInt(Item.getId(loot));
    }

    public static ZombieSync read(FriendlyByteBuf buffer) {
        int entityId = buffer.readVarInt();
        Kind kind = buffer.readEnum(Kind.class);
        boolean raging = buffer.readBoolean();
        boolean feasting = buffer.readBoolean();
        boolean scenting = buffer.readBoolean();
        boolean hunting = buffer.readBoolean();
        int grade = buffer.readByte();
        int level = buffer.readVarInt();
        float healthScale = buffer.readFloat();
        float bodyScale = buffer.readFloat();
        float barrier = buffer.readFloat();
        boolean revealed = buffer.readBoolean();
        boolean canRevive = buffer.readBoolean();
        Set<State> states = State.fromBits(buffer.readByte());
        int minions = buffer.readByte();
        Map<Ability, Integer> abilities = new LinkedHashMap<>();
        Set<Ability> night = new HashSet<>();
        int count = buffer.readVarInt();
        for (int i = 0; i < count; i++) {
            Ability ability = Abilities.byId(buffer.readUtf());
            int lv = buffer.readVarInt();
            boolean nightly = buffer.readBoolean();
            if (ability == null) continue;
            abilities.put(ability, lv);
            if (nightly) night.add(ability);
        }
        return new ZombieSync(entityId, kind, raging, feasting, scenting, hunting, grade, level, healthScale, bodyScale, barrier, revealed, canRevive, states, minions, abilities, night, Badge.read(buffer), buffer.readUtf(), buffer.readBoolean(), Grim.read(buffer), buffer.readList(FriendlyByteBuf::readVarInt), buffer.readByte(), Item.byId(buffer.readVarInt()));
    }
}
