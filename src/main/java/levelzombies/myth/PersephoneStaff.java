package levelzombies.myth;

import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import levelzombies.myth.Potential.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

/** [페르세포네의 지팡이] 꽃이 물결처럼 퍼진다. 25레벨이면 꽃밭 위에서 천천히 회복한다. */
public final class PersephoneStaff extends MythTool {
    private static final int RAISE_TICKS = 21;
    /** 1틱에 퍼지는 거리 */
    private static final double WAVE = 0.2;
    private static final double DENSITY = 0.4;
    /** 앞에서부터 레벨이 오를수록 더 많은 종류가 나온다. */
    private static final List<Block> FLOWERS = List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.AZURE_BLUET,
            Blocks.PINK_TULIP, Blocks.RED_TULIP, Blocks.WHITE_TULIP, Blocks.ORANGE_TULIP, Blocks.ALLIUM, Blocks.LILY_OF_THE_VALLEY, Blocks.BLUE_ORCHID,
            Blocks.PEONY, Blocks.ROSE_BUSH, Blocks.LILAC);

    PersephoneStaff(Properties properties) {
        super(properties);
    }

    @Override
    int seconds() {
        return 30;
    }

    @Override
    public int[] unlocks() {
        return new int[]{1, SKILL_LEVEL, ULTIMATE_LEVEL, MAX_LEVEL};
    }

    static double radius(ItemStack stack) {
        return Math.min(8, 4 + MythGear.level(stack) / 5) + StarForce.stars(stack) / 5 + Potential.sum(stack, Option.RANGE);
    }

    static int kinds(ItemStack stack) {
        return Math.min(FLOWERS.size(), 3 + power(stack) / 2);
    }

    /** 꽃밭의 기운이 남는 초 */
    static int lasting(ItemStack stack) {
        return (int) ((10 + 2 * power(stack)) * Potential.more(stack, Option.LASTING));
    }

    @Override
    boolean work(Player player, ItemStack stack) {
        double radius = radius(stack);
        int kinds = kinds(stack), lasting = lasting(stack);
        Vec3 center = player.position();
        BlockPos middle = player.blockPosition();
        Random random = new Random(player.getRandom().nextLong());
        Stage.show(Scene.BLOOM, player, lasting, radius);
        player.level.playSound(null, middle, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.2F);
        int reach = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach))) {
            double far = Math.sqrt(pos.distSqr(middle));
            if (far > radius || random.nextDouble() > DENSITY) continue;
            BlockPos column = pos.immutable();
            Block flower = FLOWERS.get(random.nextInt(kinds));
            TickEndQueue.add(RAISE_TICKS + (int) (far / WAVE), () -> plant(player, column, flower));
        }
        TickEndQueue.add(RAISE_TICKS, () -> player.level.playSound(null, middle, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.5F, 0.8F));
        if (MythGear.level(stack) >= MAX_LEVEL) {
            for (int second = 2; second <= lasting; second++) TickEndQueue.add(second * 20, () -> heal(player.level, center, radius));
        }
        return true;
    }

    /** 위아래로 두 칸 안에서 심을 땅을 찾는다. 있던 블록은 바꾸지 않는다. */
    private static void plant(Player player, BlockPos column, Block flower) {
        Level level = player.level;
        for (int up = 2; up >= -2; up--) {
            BlockPos pos = column.above(up);
            if (!level.isLoaded(pos)) return;
            BlockState now = level.getBlockState(pos);
            boolean open = now.isAir() || now.is(Blocks.GRASS) || now.is(Blocks.SNOW);
            BlockState bloom = flower.defaultBlockState();
            if (!open || !level.getBlockState(pos.below()).is(BlockTags.DIRT) || !bloom.canSurvive(level, pos)) continue;
            if (!level.mayInteract(player, pos) || !player.getAbilities().mayBuild) return;
            if (flower instanceof DoublePlantBlock) {
                if (level.isEmptyBlock(pos.above())) DoublePlantBlock.placeAt(level, bloom, pos, Block.UPDATE_ALL);
            } else {
                level.setBlock(pos, bloom, Block.UPDATE_ALL);
            }
            return;
        }
    }

    private static void heal(Level level, Vec3 center, double radius) {
        for (Player player : level.players()) {
            if (player.isAlive() && player.position().distanceToSqr(center) <= radius * radius && player.getHealth() < player.getMaxHealth()) player.heal(1);
        }
    }
}
