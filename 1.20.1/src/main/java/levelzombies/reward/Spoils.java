package levelzombies.reward;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import net.minecraft.util.RandomSource;
import java.util.UUID;

/** 여명을 이긴 보상. 싸움에 참여한 사람마다 저마다의 유물 하나와 여신의 조각 셋에서 다섯 개를 받는다. */
public final class Spoils {
    private static final String WAITING = "levelzombies.dawn_spoils";
    private static final double NEAR = 48;
    private static final double SPREAD = 2.2;

    private Spoils() {
    }

    /** 구한 신도의 수에 맞는 유물 */
    public static ItemStack relic(int saved, RandomSource random) {
        if (saved >= 6) return new ItemStack(Rewards.CANDLES.get());
        if (saved >= 1) return DawnWings.of(saved);
        return new ItemStack(random.nextBoolean() ? Rewards.HEART.get() : Rewards.SWORD.get());
    }

    /** place의 둘레에 떨어뜨린다. 저마다의 몫은 그 사람만 주울 수 있다. */
    public static void drop(ServerLevel level, Vec3 place, int saved, Collection<UUID> fighters) {
        int index = 0;
        for (UUID id : fighters) {
            Player found = level.getPlayerByUUID(id);
            ServerPlayer player = found instanceof ServerPlayer here ? here : level.getServer().getPlayerList().getPlayer(id);
            if (player == null) continue;
            List<ItemStack> share = List.of(relic(saved, level.random), new ItemStack(Rewards.SHARD.get(), 3 + level.random.nextInt(3)));
            boolean near = player.isAlive() && player.level() == level && player.position().distanceTo(place) < NEAR;
            for (ItemStack stack : share) {
                if (near) scatter(level, place, stack, player, index++);
                else keep(player, stack);
            }
        }
    }

    private static void scatter(ServerLevel level, Vec3 place, ItemStack stack, ServerPlayer player, int index) {
        double a = index * 2.4;
        ItemEntity item = new ItemEntity(level, place.x + Mth.sin((float) a) * SPREAD, place.y + 1, place.z + Mth.cos((float) a) * SPREAD, stack);
        item.setDeltaMovement(0, 0.2, 0);
        item.setTarget(player.getUUID());
        item.setUnlimitedLifetime();
        item.setDefaultPickUpDelay();
        item.setInvulnerable(true);
        level.addFreshEntity(item);
    }

    // ---- 쓰러졌거나 멀리 있는 사람의 몫 ----

    private static void keep(ServerPlayer player, ItemStack stack) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ListTag waiting = kept.getList(WAITING, Tag.TAG_COMPOUND);
        waiting.add(stack.save(new CompoundTag()));
        kept.put(WAITING, waiting);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    /** 다시 일어나 있으면 가방에 넣어 준다. */
    static void handOver(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(WAITING) || !player.isAlive()) return;
        ListTag waiting = kept.getList(WAITING, Tag.TAG_COMPOUND);
        kept.remove(WAITING);
        for (int i = 0; i < waiting.size(); i++) player.getInventory().placeItemBackInInventory(ItemStack.of(waiting.getCompound(i)));
    }
}
