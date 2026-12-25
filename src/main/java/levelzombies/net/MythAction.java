package levelzombies.net;

import levelzombies.myth.AnvilRecipe;
import levelzombies.myth.GodsAnvilEntity;
import levelzombies.myth.MedusaShield;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** 플레이어가 신화 아이템으로 하려는 일. number의 뜻은 일마다 다르다. */
public record MythAction(Kind kind, BlockPos pos, int number) {
    public enum Kind {
        /** 막으면서 좌클릭했다. */
        GARDEN,
        /** 모루에서 number번째 것을 만든다. */
        CRAFT,
        /** 모루에서 가방의 number번째 것에 별을 붙인다. */
        STAR,
        /** 모루에서 가방의 number번째 것의 잠재능력을 다시 뽑는다. */
        CUBE,
        /** 모루에서 가방의 number번째 부서진 무기를 고친다. */
        REPAIR
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(kind);
        buffer.writeBlockPos(pos);
        buffer.writeVarInt(number);
    }

    public static MythAction read(FriendlyByteBuf buffer) {
        return new MythAction(buffer.readEnum(Kind.class), buffer.readBlockPos(), buffer.readVarInt());
    }

    void run(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        if (kind == Kind.GARDEN) {
            MedusaShield.garden(player);
            return;
        }
        if (!player.level.isLoaded(pos) || !(player.level.getBlockEntity(pos) instanceof GodsAnvilEntity anvil)) return;
        switch (kind) {
            case CRAFT -> {
                if (number >= 0 && number < AnvilRecipe.values().length) anvil.craft(player, AnvilRecipe.values()[number]);
            }
            case STAR -> anvil.star(player, number);
            case CUBE -> anvil.cube(player, number);
            case REPAIR -> anvil.repair(player, number);
            default -> { }
        }
    }
}
