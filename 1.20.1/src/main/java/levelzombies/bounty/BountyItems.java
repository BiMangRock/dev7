package levelzombies.bounty;

import com.google.common.collect.ImmutableSet;
import levelzombies.LevelZombies;
import levelzombies.ItemTab;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;
import java.util.stream.Collectors;

/** 현상수배 게시판과 포졸이라는 직업 */
public final class BountyItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LevelZombies.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, LevelZombies.ID);
    private static final DeferredRegister<PoiType> PLACES = DeferredRegister.create(ForgeRegistries.POI_TYPES, LevelZombies.ID);
    private static final DeferredRegister<VillagerProfession> JOBS = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, LevelZombies.ID);

    public static final RegistryObject<Block> BOARD = BLOCKS.register("wanted_board",
            () -> new WantedBoard(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).pushReaction(PushReaction.DESTROY).strength(2.5F).sound(SoundType.WOOD).noOcclusion().lightLevel(state -> 9)));
    public static final RegistryObject<BlockEntityType<WantedBoardEntity>> BOARD_ENTITY = BLOCK_ENTITIES.register("wanted_board",
            () -> BlockEntityType.Builder.of(WantedBoardEntity::new, BOARD.get()).build(null));
    /** 아래 칸만 일터로 친다. */
    public static final RegistryObject<PoiType> PLACE = PLACES.register("wanted_board", () -> new PoiType(lower(), 1, 1));
    public static final RegistryObject<VillagerProfession> CONSTABLE = JOBS.register("constable",
            () -> new VillagerProfession("levelzombies:constable", place -> place.is(PLACE.getId()), place -> place.is(PLACE.getId()), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER));

    static {
        ItemTab.MYTH.add(ITEMS.register("wanted_board", () -> new BlockItem(BOARD.get(), new Item.Properties())));
    }

    private BountyItems() {
    }

    private static Set<net.minecraft.world.level.block.state.BlockState> lower() {
        return BOARD.get().getStateDefinition().getPossibleStates().stream()
                .filter(state -> state.getValue(WantedBoard.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER).collect(Collectors.toUnmodifiableSet());
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        PLACES.register(bus);
        JOBS.register(bus);
    }
}
