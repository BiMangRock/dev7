package levelzombies.net;

import levelzombies.relic.RelicActions;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** 플레이어가 유물로 하려는 일. id는 왕관에 담긴 몹의 번호, number는 바꿀 유물의 순서 */
public record RelicAction(Kind kind, UUID id, int number) {
    public enum Kind {
        /** 함께 부르기에 넣거나 뺀다. */
        PICK,
        CALL,
        RECALL,
        RELEASE,
        FUSE,
        SPLIT,
        /** 분신을 부르거나 자리를 바꾼다. */
        SHOW,
        MIMIC,
        EXCHANGE,
        /** 여명의 날개와 변신의 스킬 셋 */
        DAWN_PUSH, DAWN_STRIKE, DAWN_FLOOR
    }

    public static void send(Kind kind) {
        send(kind, Util.NIL_UUID, 0);
    }

    public static void send(Kind kind, UUID id, int number) {
        Network.act(new RelicAction(kind, id, number));
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeUUID(id);
        buffer.writeVarInt(number);
    }

    public static RelicAction read(FriendlyByteBuf buffer) {
        return new RelicAction(buffer.readEnum(Kind.class), buffer.readUUID(), buffer.readVarInt());
    }

    void run(ServerPlayer player) {
        if (!player.isSpectator() && player.isAlive()) RelicActions.run(player, this);
    }
}
