package levelzombies.reward;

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

import java.util.function.Function;

/** 여명 교단을 이기면 얻는 것: 구한 수에 따라 다른 유물 넷과 강화 재료 */
public final class Rewards {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);

    /** 여명의 날개. 한 명에서 다섯 명까지 구했을 때 */
    public static final RegistryObject<Item> WINGS = relic("dawn_wings", DawnWings::new);
    /** 여섯 촛불. 여섯을 모두 구했을 때 */
    public static final RegistryObject<Item> CANDLES = relic("six_candles", SixCandles::new);
    /** 붉은 여명의 심장과 금 간 제단의 검. 아무도 구하지 않았을 때 둘 가운데 하나 */
    public static final RegistryObject<Item> HEART = relic("red_heart", RedHeart::new);
    public static final RegistryObject<Item> SWORD = relic("cracked_sword", CrackedSword::new);
    /** 여신의 조각. 결백의 파편과 다른 것이다. */
    public static final RegistryObject<Item> SHARD = ITEMS.register("goddess_shard", () -> new GoddessShard(new Item.Properties().tab(MythItems.TAB).rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<EntityType<Acolyte>> ACOLYTE = TYPES.register("acolyte",
            () -> EntityType.Builder.<Acolyte>of(Acolyte::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("acolyte"));

    private Rewards() {
    }

    private static RegistryObject<Item> relic(String id, Function<Item.Properties, Item> maker) {
        return ITEMS.register(id, () -> maker.apply(new Item.Properties().tab(MythItems.TAB).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(ACOLYTE.get(), Acolyte.attributes().build()));
    }
}
