package levelzombies.dex;

import levelzombies.ItemTab;
import levelzombies.LevelZombies;
import levelzombies.moon.MoonChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 좀비 도감과 붉은 달의 상자 */
public final class DexItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);

    public static final RegistryObject<Item> BOOK = ItemTab.MYTH.add(ITEMS.register("zombie_dex", () -> new DexBook(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))));
    public static final RegistryObject<Item> CHEST = ItemTab.MYTH.add(ITEMS.register("moon_chest", () -> new MoonChest(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant())));

    private DexItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
