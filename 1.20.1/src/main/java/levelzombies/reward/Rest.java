package levelzombies.reward;

import levelzombies.grove.Grove;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** 유물을 다시 쓸 수 있는 때. 사람에게 저장하므로 나갔다 오거나 죽거나 새 유물을 얻어도 그대로다. */
public enum Rest {
    CANDLES, HEART, SWORD,
    // 숲의 무기
    SPRING_STAFF, WILT_STAFF, POLLEN_BAG, ROOT_HAMMER;

    private static final String KEY = "levelzombies.dawn_rest";

    private Item item() {
        return switch (this) {
            case CANDLES -> Rewards.CANDLES.get();
            case HEART -> Rewards.HEART.get();
            case SWORD -> Rewards.SWORD.get();
            case SPRING_STAFF -> Grove.SPRING_STAFF.get();
            case WILT_STAFF -> Grove.WILT_STAFF.get();
            case POLLEN_BAG -> Grove.POLLEN_BAG.get();
            case ROOT_HAMMER -> Grove.ROOT_HAMMER.get();
        };
    }

    /** 남은 틱 */
    public int left(Player player) {
        long until = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getLong(name());
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, until - player.level().getGameTime()));
    }

    public void start(ServerPlayer player, int ticks) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), all = kept.getCompound(KEY);
        all.putLong(name(), player.level().getGameTime() + ticks);
        kept.put(KEY, all);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        show(player);
    }

    /** 아이템 칸에 도는 그늘을 맞춘다. */
    private void show(ServerPlayer player) {
        int left = left(player);
        if (left > 0) player.getCooldowns().addCooldown(item(), left);
        else player.getCooldowns().removeCooldown(item());
    }

    /** 시험용. 바로 다시 쓸 수 있게 한다. */
    public static void clear(ServerPlayer player) {
        for (Rest rest : values()) rest.start(player, 0);
    }

    static void showAll(ServerPlayer player) {
        for (Rest rest : values()) if (rest.left(player) > 0) rest.show(player);
    }
}
