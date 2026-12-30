package levelzombies.scroll;

import levelzombies.LevelZombies;
import levelzombies.myth.MythItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/** 보스 주문서 스물한 장, 주문서의 재, 클로리스가 남기는 두 꽃, 망령이 부르는 유령 */
public final class ScrollItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);
    private static final Map<Rune, RegistryObject<Item>> SCROLLS = new LinkedHashMap<>();

    static {
        for (Engraving kind : Engraving.values()) {
            for (int chance : Rune.CHANCES) {
                Rune rune = new Rune(kind, chance, 0);
                SCROLLS.put(rune, add("scroll_" + kind.id() + "_" + chance, 16, chance == 10 ? Rarity.EPIC : chance == 60 ? Rarity.RARE : Rarity.UNCOMMON, properties -> new ScrollItem(rune, properties)));
            }
        }
    }

    public static final RegistryObject<Item> ASH = add("scroll_ash", 64, Rarity.COMMON, Keepsake::new);
    public static final RegistryObject<Item> BLOOD_FLOWER = add("flower_blood", 1, Rarity.EPIC, Keepsake.BloodFlower::new);
    public static final RegistryObject<Item> MERCY_FLOWER = add("flower_mercy", 1, Rarity.EPIC, Keepsake::new);

    public static final RegistryObject<EntityType<Ghost>> GHOST = TYPES.register("scroll_ghost",
            () -> EntityType.Builder.<Ghost>of(Ghost::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("scroll_ghost"));

    private ScrollItems() {
    }

    private static RegistryObject<Item> add(String id, int stack, Rarity rarity, Function<Item.Properties, Item> maker) {
        return ITEMS.register(id, () -> maker.apply(new Item.Properties().tab(MythItems.TAB).stacksTo(stack).rarity(rarity).fireResistant()));
    }

    public static Item scroll(Engraving kind, int chance) {
        return SCROLLS.get(new Rune(kind, chance, 0)).get();
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(GHOST.get(), Ghost.attributes().build()));
    }
}
