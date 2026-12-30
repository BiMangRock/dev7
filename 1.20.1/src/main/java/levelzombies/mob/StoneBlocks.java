package levelzombies.mob;

import net.minecraft.world.level.material.PushReaction;
import levelzombies.LevelZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 메두사가 바라본 나무와 풀이 변한 돌. 되돌아올 블록이라 아이템은 없다. */
public final class StoneBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LevelZombies.ID);

    public static final RegistryObject<Block> LOG = BLOCKS.register("petrified_log", () -> new RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> LEAVES = BLOCKS.register("petrified_leaves", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.4F, 1).sound(SoundType.STONE).noOcclusion().noLootTable()
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)));
    public static final RegistryObject<Block> PLANT = BLOCKS.register("petrified_plant", () -> new Plant(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).pushReaction(PushReaction.DESTROY).instabreak().sound(SoundType.STONE).noCollission().noLootTable()));

    private StoneBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    private static final class Plant extends Block {
        private static final VoxelShape SHAPE = box(2, 0, 2, 14, 13, 14);

        private Plant(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        /** 받치던 땅을 캐면 같이 부서진다. */
        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return side == Direction.DOWN && other.isAir() ? Blocks.AIR.defaultBlockState() : state;
        }
    }
}
