package levelzombies.child;

import net.minecraft.network.chat.Component;
import levelzombies.net.ChildAction;
import net.minecraft.server.level.ServerPlayer;

/** 창에서 하는 일 */
public final class ChildActions {
    private static final int PATHS = 3;

    private ChildActions() {
    }

    /** 상인을 구해 준 것을 기억한다. */
    public static void rescued(ServerPlayer player) {
        Children.data(player).savedTrader = true;
        Children.save(player);
    }

    public static void run(ServerPlayer player, ChildAction action) {
        ChildData data = Children.data(player);
        if (!data.hasChild()) return;
        Child child = Children.of(player);
        Act act = Act.of(action.act());
        switch (action.kind()) {
            case WAIT -> Children.setWaiting(player, data.waiting == null);
            // 싸우는 동안에는 기술을 바꿀 수 없다.
            case SLOT -> {
                if (child != null && child.isFighting()) player.displayClientMessage(Component.translatable("levelzombies.child.in_fight"), true);
                else swap(data, act);
            }
            case PATH -> {
                if (data.level(act) >= ChildData.TOP_LEVEL && data.path(act) == 0 && action.number() >= 1 && action.number() <= PATHS) data.paths.put(act, action.number());
            }
            case HOLD -> {
                if (data.found.contains(act)) data.secret = act;
            }
        }
        Children.save(player);
        Children.updateSheet(player);
    }

    /** 칸에 든 것이면 빼고, 아니면 넣는다. 자리가 없으면 그대로다. */
    static void swap(ChildData data, Act act) {
        if (!Act.SLOTTED.contains(act) || !data.knows(act)) return;
        // 지금 모습이 못 쓰는 솜씨는 자리를 차지하지 않는다.
        data.slots.removeIf(old -> !data.knows(old));
        if (!data.slots.remove(act)) data.place(act);
        // 빈 채로 싸우지는 않는다.
        if (data.slots.isEmpty()) data.place(Act.ATTACK);
    }
}
