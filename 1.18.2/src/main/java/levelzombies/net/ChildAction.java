package levelzombies.net;

import levelzombies.child.Act;
import levelzombies.child.ChildActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** 플레이어가 아이에게 시키는 일. act는 기술의 순서, number는 고른 길 */
public record ChildAction(Kind kind, int act, int number) {
    public enum Kind {
        /** 여기서 기다리게 하거나 다시 따라오게 한다. */
        WAIT,
        /** 기술을 칸에 넣거나 뺀다. */
        SLOT,
        /** 마지막 단계의 길을 고른다. */
        PATH,
        /** 지닐 히든 기술을 고른다. */
        HOLD
    }

    public static void send(Kind kind, Act act, int number) {
        Network.act(new ChildAction(kind, act.ordinal(), number));
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeVarInt(act);
        buffer.writeVarInt(number);
    }

    public static ChildAction read(FriendlyByteBuf buffer) {
        return new ChildAction(buffer.readEnum(Kind.class), buffer.readVarInt(), buffer.readVarInt());
    }

    void run(ServerPlayer player) {
        if (!player.isSpectator() && player.isAlive()) ChildActions.run(player, this);
    }
}
