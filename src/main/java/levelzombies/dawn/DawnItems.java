package levelzombies.dawn;

import levelzombies.LevelZombies;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static levelzombies.mob.ModMobs.TAB;

public final class DawnItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);

    /** 여명의 종. 하늘 아래에서 울리면 예배당이 열린다. */
    public static final RegistryObject<Item> BELL = ITEMS.register("dawn_handbell",
            () -> new Handbell(new Item.Properties().tab(TAB).stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    /** 결백의 파편. 신이 남기고 간 단 하나 */
    public static final RegistryObject<Item> SHARD = ITEMS.register("innocence_shard",
            () -> new InnocenceShard(new Item.Properties().tab(TAB).stacksTo(16).fireResistant().rarity(Rarity.EPIC)));

    /** 여명의 초대장. 예배당이 열릴 자리가 적혀 있다. */
    public static final RegistryObject<Item> INVITATION = ITEMS.register("dawn_invitation",
            () -> new ChapelLetter(new Item.Properties().tab(TAB).stacksTo(1).rarity(Rarity.RARE)));

    private DawnItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
