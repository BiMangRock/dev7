package levelzombies.nemesis;

import levelzombies.client.nemesis.NemesisGear;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** 숙적에게서 빼앗은 깃발. 집에 꽂아 두는 꾸미기다. */
public final class NemesisFlag extends BaseEntityBlock {
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);
    private static final String BLOCK = "BlockEntityTag";

    NemesisFlag(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ROTATION, 0));
    }

    /** 이름의 주인과 숙적이 적힌 깃발 */
    static ItemStack of(FlagStyle style, UUID owner, String name, int alias) {
        ItemStack stack = new ItemStack(NemesisItems.FLAG.get());
        CompoundTag tag = stack.getOrCreateTagElement(BLOCK);
        tag.putInt("Style", style.ordinal());
        tag.putUUID("Owner", owner);
        tag.putString("Name", name);
        tag.putInt("Foe", alias);
        return stack;
    }

    public static FlagStyle style(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(BLOCK);
        return tag == null ? FlagStyle.NORMAL : FlagStyle.at(tag.getInt("Style"));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    /** 놓은 사람을 바라본다. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ROTATION, Mth.floor((context.getRotation() + 180) * 16 / 360 + 0.5) & 15);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof Entity flag) stack.addTagElement(BLOCK, flag.data.copy());
        return stack;
    }

    /** 깃발의 모양과 적힌 이름 */
    public static final class Entity extends BlockEntity {
        private static final String[] KEYS = {"Style", "Owner", "Name", "Foe"};
        private CompoundTag data = new CompoundTag();

        public Entity(BlockPos pos, BlockState state) {
            super(NemesisItems.FLAG_ENTITY.get(), pos, state);
        }

        public FlagStyle style() {
            return FlagStyle.at(data.getInt("Style"));
        }

        @Nullable
        public UUID owner() {
            return data.hasUUID("Owner") ? data.getUUID("Owner") : null;
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            data = new CompoundTag();
            for (String key : KEYS) if (tag.contains(key)) data.put(key, tag.get(key).copy());
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.merge(data.copy());
        }

        @Override
        public CompoundTag getUpdateTag() {
            return saveWithoutMetadata();
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public AABB getRenderBoundingBox() {
            return new AABB(worldPosition).inflate(1.5, 3, 1.5);
        }
    }

    /** 말아 든 깃발 */
    static final class Rolled extends BlockItem {
        Rolled(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            return new TranslatableComponent("levelzombies.nemesis.flag." + style(stack).id());
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            CompoundTag tag = stack.getTagElement(BLOCK);
            if (tag != null && !tag.getString("Name").isEmpty()) {
                lines.add(new TranslatableComponent("levelzombies.nemesis.flag.won", tag.getString("Name"), new TranslatableComponent("levelzombies.bounty.name." + tag.getInt("Foe"))).withStyle(ChatFormatting.GOLD));
            }
            lines.add(new TranslatableComponent("levelzombies.nemesis.flag.how").withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public void initializeClient(Consumer<IItemRenderProperties> consumer) {
            consumer.accept(NemesisGear.PROPERTIES);
        }
    }
}
