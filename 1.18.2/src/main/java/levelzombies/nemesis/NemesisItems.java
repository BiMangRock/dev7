package levelzombies.nemesis;

import levelzombies.LevelZombies;
import levelzombies.myth.MythItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 복수에 성공하면 얻는 것 */
public final class NemesisItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LevelZombies.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITIES, LevelZombies.ID);

    public static final RegistryObject<Block> FLAG_BLOCK = BLOCKS.register("nemesis_flag",
            () -> new NemesisFlag(BlockBehaviour.Properties.of(Material.DECORATION, MaterialColor.WOOD).noCollission().strength(1).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<BlockEntityType<NemesisFlag.Entity>> FLAG_ENTITY = BLOCK_ENTITIES.register("nemesis_flag",
            () -> BlockEntityType.Builder.of(NemesisFlag.Entity::new, FLAG_BLOCK.get()).build(null));

    public static final RegistryObject<Item> TOKEN = ITEMS.register("nemesis_token", () -> new NemesisToken(new Item.Properties().tab(MythItems.TAB).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> FLAG = ITEMS.register("nemesis_flag", () -> new NemesisFlag.Rolled(FLAG_BLOCK.get(), new Item.Properties().tab(MythItems.TAB).stacksTo(16).rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> CROWN = ITEMS.register("nemesis_crown", () -> new NemesisCrown(new Item.Properties().tab(MythItems.TAB).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private NemesisItems() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }
}
