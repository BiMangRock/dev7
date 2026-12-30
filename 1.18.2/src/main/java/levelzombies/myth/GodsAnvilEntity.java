package levelzombies.myth;

import levelzombies.ModSounds;
import levelzombies.grove.BeastStaff;
import levelzombies.grove.RootHammer;
import levelzombies.net.Network;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.net.Vision;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.DawnWings;
import levelzombies.reward.Powers;
import levelzombies.reward.Rewards;
import levelzombies.scroll.Engraving;
import levelzombies.scroll.ScrollCue;
import levelzombies.scroll.ScrollItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;

/** 모루가 하고 있는 일. 끝나면 결과를 시킨 사람에게 준다. */
public final class GodsAnvilEntity extends BlockEntity {
    private static final double REACH = 8;
    /** 주문서 한 장과 바꾸는 재 */
    public static final int ASHES = 10;

    /** 망치질의 종류. hits는 내려치는 틱, end는 끝나는 틱 */
    public enum Work {
        NONE(0),
        CRAFT(75, 44),
        STAR(84, 20, 36, 56),
        CUBE(76),
        REPAIR(75, 44),
        DAWN(75, 44),
        SCROLL(75, 44);

        private final int end;
        private final int[] hits;

        Work(int end, int... hits) {
            this.end = end;
            this.hits = hits;
        }
    }

    private Work work = Work.NONE;
    private long startedAt;
    /** 가방의 이 칸으로 돌려준다. */
    private int slot = -1;
    /** 마지막 망치질 뒤에 나는 소리. 저장하지 않는다. */
    @Nullable
    private SoundEvent ending;
    private ItemStack result = ItemStack.EMPTY;
    @Nullable
    private UUID worker;
    /** 부적 칸에 올려 둔 [헤파이스토스의 부적] */
    private ItemStack charms = ItemStack.EMPTY;
    /** 부적이 대신 탔다. 저장하지 않는다. */
    private boolean saved;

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

    public int charms() {
        return charms.getCount();
    }

    /** 가방의 부적을 모두 올려 둔다. */
    public void putCharms(Player player) {
        if (!isNear(player)) return;
        Inventory bag = player.getInventory();
        int before = charms();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (!stack.is(MythItems.CHARM.get())) continue;
            int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - charms());
            if (moved <= 0) break;
            charms = new ItemStack(MythItems.CHARM.get(), charms() + moved);
            stack.shrink(moved);
        }
        if (charms() == before) return;
        bag.setChanged();
        play(SoundEvents.ITEM_FRAME_ADD_ITEM, 1, 0.8F);
        changed();
    }

    /** 올려 둔 부적을 모두 가져간다. */
    public void takeCharms(Player player) {
        if (!isNear(player) || charms.isEmpty()) return;
        ItemStack taken = charms;
        charms = ItemStack.EMPTY;
        player.getInventory().placeItemBackInInventory(taken);
        play(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1, 0.8F);
        changed();
    }

    /** 모루가 부서졌다. */
    void dropCharms() {
        if (level == null || level.isClientSide || charms.isEmpty()) return;
        level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, charms));
        charms = ItemStack.EMPTY;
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

    /** 가방의 slot번째 것에 별을 붙여 본다. 결과는 바로 정하고, 망치질이 끝나면 보여 준다. */
    public void star(Player player, int slot) {
        ItemStack gear = take(player, slot, MythGear::isForged);
        if (gear.isEmpty() || StarForce.stars(gear) >= StarForce.MAX) return;
        if (!AnvilRecipe.pay(player.getInventory(), stack -> stack.is(MythItems.ESSENCE.get()), StarForce.cost(gear))) return;
        int before = StarForce.stars(gear);
        ItemStack made = gear.copy();
        StarForce.Result result = StarForce.tryStar(made, level.random);
        if (result == StarForce.Result.BROKEN && !charms.isEmpty()) {
            // 파괴가 나왔을 때만 탄다.
            charms.shrink(1);
            result = StarForce.Result.SAVED;
            StarForce.save(made);
            saved = true;
        }
        if (result == StarForce.Result.BROKEN) made = BrokenWeapon.of(made);
        begin(Work.STAR, player, slot, made);
        ending = result == StarForce.Result.SUCCESS ? ModSounds.ANVIL_STAR_SUCCESS : result == StarForce.Result.BROKEN ? ModSounds.ANVIL_STAR_BREAK : ModSounds.ANVIL_STAR_FAIL;
        show(Scene.ANVIL_STAR, player, before * 4 + (result == StarForce.Result.SAVED ? StarForce.Result.KEPT : result).ordinal(), gear);
    }

    /** 큐브 하나로 잠재능력을 다시 뽑는다. */
    public void cube(Player player, int slot) {
        ItemStack gear = take(player, slot, MythGear::isForged);
        if (gear.isEmpty() || !AnvilRecipe.pay(player.getInventory(), stack -> stack.is(MythItems.CUBE.get()), 1)) return;
        ItemStack made = gear.copy();
        Potential.roll(made, level.random);
        begin(Work.CUBE, player, slot, made);
        ending = ModSounds.ANVIL_CUBE;
        show(Scene.ANVIL_CUBE, player, Potential.tier(made).ordinal(), gear);
    }

    /** 부서진 무기를 그 신의 조각으로 고친다. */
    public void repair(Player player, int slot) {
        ItemStack made = BrokenWeapon.repaired(take(player, slot, stack -> stack.is(MythItems.BROKEN_WEAPON.get())));
        AnvilRecipe recipe = AnvilRecipe.of(made);
        if (recipe == null || !recipe.payRepair(player.getInventory())) return;
        begin(Work.REPAIR, player, slot, made);
        show(Scene.ANVIL_REPAIR, player, 0, made);
    }

    /** 여명의 유물이나 숲의 무기를 한 단계 강화한다. 늘 성공한다. shards면 여신의 조각으로, 아니면 에메랄드로 낸다. */
    public void upgrade(Player player, int slot, boolean shards) {
        ItemStack relic = take(player, slot, stack -> stack.getItem() instanceof DawnRelic);
        if (relic.isEmpty() || DawnRelic.level(relic) >= ((DawnRelic) relic.getItem()).most()) return;
        int before = DawnRelic.level(relic);
        long cost = ((DawnRelic) relic.getItem()).cost(before) * (shards ? 1 : Powers.EMERALDS);
        Item material = shards ? Rewards.SHARD.get() : Items.EMERALD;
        if (cost > Integer.MAX_VALUE || !AnvilRecipe.pay(player.getInventory(), stack -> stack.is(material), (int) cost)) return;
        ItemStack made = relic.copy();
        DawnRelic.setLevel(made, before + 1);
        int kind = relic.is(Rewards.WINGS.get()) ? 0 : relic.is(Rewards.CANDLES.get()) ? 1 : relic.is(Rewards.HEART.get()) ? 2 : relic.getItem() instanceof BeastStaff staff ? staff.isWilt() ? 5 : 4 : relic.getItem() instanceof RootHammer ? 6 : 3;
        begin(Work.DAWN, player, slot, made);
        ending = ModSounds.ANVIL_STAR_SUCCESS;
        Network.vision((Entity) player, new Vision(Vision.Kind.FORGE, player.getId(), -1, top(), shards ? cost : 0, List.of(new Vec3(kind, DawnWings.saved(relic), before))));
    }

    /** 주문서의 재 열 장을 그 보스의 60% 주문서로 바꾼다. 늘 성공한다. */
    public void trade(Player player, Engraving kind) {
        if (work != Work.NONE || !isNear(player) || !AnvilRecipe.pay(player.getInventory(), stack -> stack.is(ScrollItems.ASH.get()), ASHES)) return;
        start(Work.SCROLL, player, new ItemStack(ScrollItems.scroll(kind, 60)));
        ending = ModSounds.ANVIL_STAR_SUCCESS;
        ScrollCue.TRADE.showAt(player, top(), kind.ordinal());
    }

    /** 일할 수 있을 때 그 칸의 것. 아직 가져가지는 않는다. */
    private ItemStack take(Player player, int slot, Predicate<ItemStack> wanted) {
        Inventory bag = player.getInventory();
        if (work != Work.NONE || !isNear(player) || slot < 0 || slot >= bag.getContainerSize()) return ItemStack.EMPTY;
        return wanted.test(bag.getItem(slot)) ? bag.getItem(slot) : ItemStack.EMPTY;
    }

    private void begin(Work next, Player player, int from, ItemStack made) {
        player.getInventory().setItem(from, ItemStack.EMPTY);
        slot = from;
        start(next, player, made);
    }

    /** 모루가 보는 쪽을 앞으로 삼는다. number에는 어떤 무기인지도 함께 담는다. */
    private void show(Scene scene, Player player, int number, ItemStack gear) {
        Vec3 front = Vec3.atLowerCornerOf(getBlockState().getValue(GodsAnvil.FACING).getNormal());
        boolean awake = MythGear.modelName(gear).endsWith("_25");
        int kind = AnvilRecipe.of(gear).ordinal() * 2 + (awake ? 1 : 0);
        Stage.showFrom(scene, player, top(), top().add(front), 0, number * 100 + kind, List.of());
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
            play(ModSounds.GOD_HAMMER, 1, 1);
            if (work != Work.STAR) play(ModSounds.PROMOTE, 0.8F, 1.1F);
        }
        // 큐브 소리는 0.6초 돌다가 울리므로 그만큼 먼저 낸다.
        if (ending != null && age == (work == Work.STAR ? 57 : work == Work.CUBE ? 38 : 50)) play(ending, 1, 1);
        if (saved && age == 57) burnCharm();
        if (age >= work.end || age < 0) finish();
    }

    /** 부적이 무기 대신 타오른다. */
    private void burnCharm() {
        saved = false;
        Vec3 at = top().add(0, 1.3, 0);
        ServerLevel world = (ServerLevel) level;
        world.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 40, 0.25, 0.3, 0.25, 0.04);
        world.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 8, 0.2, 0.1, 0.2, 0);
        world.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, 12, 0.2, 0.3, 0.2, 0.01);
        play(SoundEvents.TOTEM_USE, 0.7F, 1.3F);
        play(SoundEvents.FIRECHARGE_USE, 1, 0.8F);
        Player player = worker == null ? null : level.getPlayerByUUID(worker);
        if (player != null) player.displayClientMessage(new TranslatableComponent("levelzombies.anvil.charm_burned", charms()).withStyle(ChatFormatting.GOLD), true);
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** 만든 것을 준다. 시킨 사람이 멀리 있으면 모루 위에 떨어뜨린다. */
    void finish() {
        if (work == Work.NONE || level == null || level.isClientSide) return;
        ItemStack made = result;
        Player player = worker == null ? null : level.getPlayerByUUID(worker);
        int home = slot;
        slot = -1;
        ending = null;
        start(Work.NONE, null, ItemStack.EMPTY);
        if (player != null && isNear(player) && home >= 0 && player.getInventory().getItem(home).isEmpty()) {
            player.getInventory().setItem(home, made);
            return;
        }
        if (made.isEmpty() || player != null && isNear(player) && player.getInventory().add(made)) return;
        level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, made));
    }

    // ---- 저장과 전송 ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Work", work.name());
        tag.putLong("StartedAt", startedAt);
        tag.putInt("Slot", slot);
        if (!result.isEmpty()) tag.put("Result", result.save(new CompoundTag()));
        if (worker != null) tag.putUUID("Worker", worker);
        if (!charms.isEmpty()) tag.put("Charms", charms.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        work = tag.contains("Work") ? Work.valueOf(tag.getString("Work")) : Work.NONE;
        startedAt = tag.getLong("StartedAt");
        slot = tag.contains("Slot") ? tag.getInt("Slot") : -1;
        result = ItemStack.of(tag.getCompound("Result"));
        worker = tag.hasUUID("Worker") ? tag.getUUID("Worker") : null;
        charms = ItemStack.of(tag.getCompound("Charms"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        // 결과를 미리 알려 주지 않는다.
        tag.remove("Result");
        return tag;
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
