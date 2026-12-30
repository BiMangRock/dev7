package levelzombies.net;

import net.minecraft.network.FriendlyByteBuf;

/** 잭의 장난에 걸린 몸. ticks가 0이면 풀린 것이다. x와 z는 도망치거나 끌려가는 자리다. */
public record Trick(int victimId, Kind kind, int ticks, double x, double z) {
    public enum Kind {
        HAT_RED, HAT_BLUE,
        /** 닭이 되었다. */
        CHICKEN,
        /** 놀라서 몸이 멋대로 달아난다. */
        SCARED,
        /** 인형 줄에 묶여 끌려간다. */
        TIED
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(victimId);
        buffer.writeEnum(kind);
        buffer.writeVarInt(ticks);
        buffer.writeDouble(x);
        buffer.writeDouble(z);
    }

    static Trick read(FriendlyByteBuf buffer) {
        return new Trick(buffer.readVarInt(), buffer.readEnum(Kind.class), buffer.readVarInt(), buffer.readDouble(), buffer.readDouble());
    }
}
