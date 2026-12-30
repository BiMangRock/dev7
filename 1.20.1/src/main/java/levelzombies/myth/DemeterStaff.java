package levelzombies.myth;

import net.minecraft.network.chat.Component;
import levelzombies.ModSounds;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.myth.Potential.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/** [데메테르의 지팡이] 주변 작물과 열매를 익힌다. 20레벨부터 거두고 다시 심는다. */
public final class DemeterStaff extends MythTool {
    private static final int RAISE_TICKS = 21;
    /** 익은 것을 거둘 때까지의 틱 */
    private static final int REAP_TICKS = 45;
    private static final double WAVE = 0.2;
    private static final int HEIGHT = 2;
    private static final double GOLDEN_CARROT = 0.04;
    private static final double GOLDEN_APPLE = 0.005;

    DemeterStaff(Properties properties) {
        super(properties);
    }

    @Override
    int seconds() {
        return 45;
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, SKILL_LEVEL, ULTIMATE_LEVEL, MAX_LEVEL};
    }

    static double radius(ItemStack stack) {
        return 3 + power(stack) / 5 + Potential.sum(stack, Option.RANGE);
    }

    /** 하나를 거둘 때 수확물이 하나 더 나올 확률 */
    static double extra(ItemStack stack) {
        return 0.02 * power(stack) + Potential.sum(stack, Option.HARVEST) / 100.0;
    }

    @Override
    boolean work(Player player, ItemStack stack) {
        ServerLevel level = (ServerLevel) player.level();
        double radius = radius(stack);
        int reach = (int) radius;
        BlockPos middle = player.blockPosition();
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -HEIGHT, -reach), middle.offset(reach, HEIGHT, reach))) {
            double x = pos.getX() - middle.getX(), z = pos.getZ() - middle.getZ();
            if (x * x + z * z <= radius * radius && level.isLoaded(pos) && isCrop(level.getBlockState(pos)) && level.mayInteract(player, pos)) crops.add(pos.immutable());
        }
        if (crops.isEmpty()) {
            player.displayClientMessage(Component.translatable("levelzombies.myth.no_crops"), true);
            return false;
        }
        boolean reap = MythGear.level(stack) >= ULTIMATE_LEVEL;
        boolean golden = MythGear.level(stack) >= MAX_LEVEL;
        double extra = extra(stack);
        List<Vec3> shown = crops.stream().limit(32).map(Vec3::atBottomCenterOf).toList();
        Stage.showFrom(Scene.RIPEN, player, player.position(), player.position().add(player.getLookAngle()), reap ? 1 : 0, radius, shown);
        level.playSound(null, middle, ModSounds.DEMETER_STAFF_RAISE, SoundSource.PLAYERS, 1.2F, 1);
        for (BlockPos pos : crops) {
            int delay = RAISE_TICKS + (int) (Math.sqrt(pos.distSqr(middle)) / WAVE);
            TickEndQueue.add(delay, () -> {
                BlockState now = level.getBlockState(pos);
                BlockState ripe = ripe(now);
                if (ripe != null && ripe != now) level.setBlock(pos, ripe, Block.UPDATE_CLIENTS);
            });
        }
        if (reap) {
            TickEndQueue.add(RAISE_TICKS + REAP_TICKS, () -> {
                if (player.isRemoved()) return;
                for (BlockPos pos : crops) reap(level, player, pos, extra, golden);
                level.playSound(null, player.blockPosition(), ModSounds.REAP, SoundSource.PLAYERS, 1.5F, 1);
                level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1);
            });
        }
        return true;
    }

    private static boolean isCrop(BlockState state) {
        return ripe(state) != null;
    }

    /** 다 익은 모습. 익는 것이 아니면 null */
    @Nullable
    private static BlockState ripe(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.isMaxAge(state) ? state : crop.getStateForAge(crop.getMaxAge());
        if (block instanceof SweetBerryBushBlock) return state.setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE);
        if (block instanceof CocoaBlock) return state.setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE);
        if (block instanceof NetherWartBlock) return state.setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE);
        if (block instanceof StemBlock) return state.setValue(StemBlock.AGE, StemBlock.MAX_AGE);
        return state.hasProperty(CaveVines.BERRIES) ? state.setValue(CaveVines.BERRIES, true) : null;
    }

    /** 거둔 뒤 남는 모습. 줄기처럼 거둘 것이 없으면 null */
    @Nullable
    private static BlockState replanted(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.getStateForAge(0);
        if (block instanceof SweetBerryBushBlock) return state.setValue(SweetBerryBushBlock.AGE, 1);
        if (block instanceof CocoaBlock) return state.setValue(CocoaBlock.AGE, 0);
        if (block instanceof NetherWartBlock) return state.setValue(NetherWartBlock.AGE, 0);
        return state.hasProperty(CaveVines.BERRIES) ? state.setValue(CaveVines.BERRIES, false) : null;
    }

    private static void reap(ServerLevel level, Player player, BlockPos pos, double extra, boolean golden) {
        BlockState state = level.getBlockState(pos);
        BlockState after = replanted(state);
        if (after == null || state != ripe(state)) return;
        RandomSource random = level.random;
        List<ItemStack> drops = state.is(Blocks.SWEET_BERRY_BUSH) ? List.of(new ItemStack(Items.SWEET_BERRIES, 2 + random.nextInt(2)))
                : state.hasProperty(CaveVines.BERRIES) ? List.of(new ItemStack(Items.GLOW_BERRIES))
                : new ArrayList<>(Block.getDrops(state, level, pos, null, player, ItemStack.EMPTY));
        // 다시 심을 씨앗 하나를 뺀다.
        Item seed = state.getBlock().getCloneItemStack(level, pos, state).getItem();
        boolean planted = state.is(Blocks.SWEET_BERRY_BUSH) || state.hasProperty(CaveVines.BERRIES);
        for (ItemStack drop : drops) {
            if (!planted && drop.is(seed)) {
                drop.shrink(1);
                planted = true;
            }
        }
        if (!planted) return;
        level.setBlock(pos, after, Block.UPDATE_ALL);
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            if (!drop.is(seed) || drops.size() == 1) drop.grow(MythEvents.roll(random, extra));
            ItemHandlerHelper.giveItemToPlayer(player, drop);
        }
        if (!golden) return;
        double dice = random.nextDouble();
        if (dice < GOLDEN_APPLE) give(player, Items.GOLDEN_APPLE);
        else if (dice < GOLDEN_APPLE + GOLDEN_CARROT) give(player, Items.GOLDEN_CARROT);
    }

    private static void give(Player player, Item item) {
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(item));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.8F);
    }
}
