package levelzombies.relic;

import levelzombies.net.RelicAction;
import levelzombies.reward.Boons;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** 플레이어가 창이나 키로 시킨 일 */
public final class RelicActions {
    private RelicActions() {
    }

    public static void run(ServerPlayer player, RelicAction action) {
        switch (action.kind()) {
            case SHOW -> JackMask.show(player);
            case MIMIC -> JackMask.mimic(player);
            case EXCHANGE -> Token.exchange(player, action.number());
            case DAWN_PUSH -> Boons.push(player);
            case DAWN_STRIKE -> Boons.strike(player);
            case DAWN_FLOOR -> Boons.floor(player);
            default -> {
                ItemStack crown = Crown.find(player);
                if (!crown.isEmpty()) crown(player, crown, action);
            }
        }
    }

    private static void crown(ServerPlayer player, ItemStack crown, RelicAction action) {
        switch (action.kind()) {
            case PICK -> Crown.toggle(player, crown, action.id());
            case CALL -> Crown.call(player, crown);
            case RECALL -> Crown.recall(player, crown);
            case RELEASE -> Crown.release(player, crown, action.id());
            case FUSE -> Crown.fuse(player, crown);
            case SPLIT -> Crown.split(player, crown, action.id());
            default -> { }
        }
    }
}
