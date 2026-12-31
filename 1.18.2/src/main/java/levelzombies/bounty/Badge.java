package levelzombies.bounty;

import levelzombies.data.Kind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

/**
 * 플레이어에게 보여 주는 수배 정보.
 *
 * @param name   이름의 번호. 한번 정해지면 바뀌지 않는다.
 * @param deed   별명 앞에 붙는 짓. 더 큰일을 저지르면 바뀐다.
 * @param amount 걸린 정수의 수
 */
public record Badge(Rank rank, int name, Deed deed, int amount) {
    public static final Badge NONE = new Badge(Rank.NONE, 0, Deed.HUNGRY, 0);

    /** 마을을 삼킨 칼론 */
    public Component alias() {
        return new TranslatableComponent(deed.key(), new TranslatableComponent("levelzombies.bounty.name." + name));
    }

    public boolean isWanted() {
        return rank != Rank.NONE;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(rank);
        if (!isWanted()) return;
        buffer.writeVarInt(name);
        buffer.writeEnum(deed);
        buffer.writeVarInt(amount);
    }

    public static Badge read(FriendlyByteBuf buffer) {
        Rank rank = buffer.readEnum(Rank.class);
        return rank == Rank.NONE ? NONE : new Badge(rank, buffer.readVarInt(), buffer.readEnum(Deed.class), buffer.readVarInt());
    }

    /** 이름 앞에 붙는 짓. 위에 있을수록 큰일이다. */
    public enum Deed {
        /** 플레이어를 쓰러뜨렸다. */
        HERO,
        /** 주민을 여럿 해쳤다. */
        VILLAGE,
        /** 오래 살아남았다. */
        NIGHTS,
        // 아직 큰일은 없다. 종류마다 다르다.
        HUNGRY, NECROMANCER, HEALER, KILLER, COMMANDER, TRIDENT, HORSEMAN, GAMBLER, FISHER, TREASURE;

        public String key() {
            return "levelzombies.bounty.deed." + name().toLowerCase(java.util.Locale.ROOT);
        }

        static Deed plain(Kind kind) {
            return switch (kind) {
                case NORMAL -> HUNGRY;
                case TRIDENT, STORM_TRIDENT -> TRIDENT;
                case HORSEMAN -> HORSEMAN;
                case HEALER -> HEALER;
                case KILLER -> KILLER;
                case NECROMANCER -> NECROMANCER;
                case COMMANDER -> COMMANDER;
                case GAMBLER -> GAMBLER;
                case FISHER -> FISHER;
                case TREASURE -> TREASURE;
            };
        }
    }
}
