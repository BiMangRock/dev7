package levelzombies.myth;

import levelzombies.ModSounds;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** 모루가 하고 있는 일. 끝나면 결과를 시킨 사람에게 준다. */
public final class GodsAnvilEntity extends BlockEntity {
    private static final double REACH = 8;

    /** 망치질의 종류. hits는 내려치는 틱, end는 끝나는 틱 */
    public enum Work {
        NONE(0),
        CRAFT(75, 44);

        private final int end;
        private final int[] hits;

        Work(int end, int... hits) {
            this.end = end;
            this.hits = hits;
        }
    }

    private Work work = Work.NONE;
    private long startedAt;
    private ItemStack result = ItemStack.EMPTY;
    @Nullable
    private UUID worker;

    public GodsAnvilEntity(BlockPos pos, BlockState state) {
        super(MythItems.GODS_ANVIL_ENTITY.get(), pos, state);
    }

    public Work work() {
        return work;
    }

    public long startedAt() {
        return startedAt;
    }

    public ItemStack result() {
        return result;
    }

    public boolean isNear(Player player) {
        return player.isAlive() && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= REACH * REACH;
    }

    /** 플레이어가 창에서 만들기를 눌렀다. */
    public void craft(Player player, AnvilRecipe recipe) {
        if (work != Work.NONE || !isNear(player) || !recipe.pay(player.getInventory())) return;
        start(Work.CRAFT, player, recipe.result());
        Stage.showAt(Scene.ANVIL_CRAFT, player, top(), 0, recipe.ordinal());
    }

    private Vec3 top() {
        return Vec3.atBottomCenterOf(worldPosition);
    }

    private void start(Work next, @Nullable Player player, ItemStack made) {
        work = next;
        startedAt = level.getGameTime();
        result = made;
        worker = player == null ? null : player.getUUID();
        changed();
    }

    private void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    void serverTick() {
        if (work == Work.NONE) return;
        long age = level.getGameTime() - startedAt;
        for (int hit : work.hits) {
            if (age != hit) continue;
            play(SoundEvents.ANVIL_LAND, 0.8F, 1.1F);
            play(ModSounds.PROMOTE, 0.8F, 1.1F);
        }
        if (age >= work.end || age < 0) finish();
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** 만든 것을 준다. 시킨 사람이 멀리 있으면 모루 위에 떨어뜨린다. */
    void finish() {
        if (work == Work.NONE || level == null || level.isClientSide) return;
        ItemStack made = result;
        Player player = worker == null ? null : level.getPlayerByUUID(worker);
        start(Work.NONE, null, ItemStack.EMPTY);
        if (made.isEmpty() || player != null && isNear(player) && player.getInventory().add(made)) return;
        level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, made));
    }

    // ---- 저장과 전송 ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Work", work.name());
        tag.putLong("StartedAt", startedAt);
        if (!result.isEmpty()) tag.put("Result", result.save(new CompoundTag()));
        if (worker != null) tag.putUUID("Worker", worker);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        work = tag.contains("Work") ? Work.valueOf(tag.getString("Work")) : Work.NONE;
        startedAt = tag.getLong("StartedAt");
        result = ItemStack.of(tag.getCompound("Result"));
        worker = tag.hasUUID("Worker") ? tag.getUUID("Worker") : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** 망치와 떠 있는 구슬이 블록 밖으로 나온다. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2, 3, 2);
    }
}
