package levelzombies.grove;

import levelzombies.LevelZombies;
import levelzombies.mob.ModMobs;
import levelzombies.myth.MythConfig;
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

import java.util.List;
import java.util.function.Function;

/** 클로리스를 이기면 얻는 숲의 무기 넷과 지팡이가 부르는 신수 */
public final class Grove {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);

    public static final RegistryObject<Item> SPRING_STAFF = weapon("spring_staff", properties -> new BeastStaff(false, properties));
    public static final RegistryObject<Item> WILT_STAFF = weapon("wilt_staff", properties -> new BeastStaff(true, properties));
    public static final RegistryObject<Item> POLLEN_BAG = weapon("pollen_bag", PollenBag::new);
    public static final RegistryObject<Item> ROOT_HAMMER = weapon("root_hammer", RootHammer::new);

    public static final RegistryObject<EntityType<Beast>> BEAST = TYPES.register("grove_beast",
            () -> EntityType.Builder.<Beast>of(Beast::new, MobCategory.MISC).sized(1, 2).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("grove_beast"));
    public static final RegistryObject<EntityType<JadePouch>> JADE_POUCH = TYPES.register("jade_pouch",
            () -> EntityType.Builder.<JadePouch>of(JadePouch::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().noSummon().clientTrackingRange(6).updateInterval(2).build("jade_pouch"));

    private Grove() {
    }

    private static RegistryObject<Item> weapon(String id, Function<Item.Properties, Item> maker) {
        return ITEMS.register(id, () -> maker.apply(new Item.Properties().tab(MythItems.TAB).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    }

    /** 그 보스가 떨어뜨리는 숲의 무기. 쉬운 클로리스는 봄의 지팡이와 주머니, 하드는 시든 지팡이와 망치 */
    public static List<Item> dropsOf(EntityType<?> boss) {
        if (boss == ModMobs.CHLORIS.get()) return List.of(SPRING_STAFF.get(), POLLEN_BAG.get());
        return boss == ModMobs.HARD_CHLORIS.get() ? List.of(WILT_STAFF.get(), ROOT_HAMMER.get()) : List.of();
    }

    /** 0에서 1까지 */
    public static double chance(EntityType<?> boss) {
        return MythConfig.GROVE_CHANCE.get() / 100 * (boss == ModMobs.HARD_CHLORIS.get() ? 2 : 1);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(BEAST.get(), Beast.attributes().build()));
    }
}
