package levelzombies.myth;

import levelzombies.LevelZombies;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/** 신화 무기와 생활 도구, 재료, 신들의 모루 */
public final class MythItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, LevelZombies.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITIES, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);

    public static final CreativeModeTab TAB = new CreativeModeTab(LevelZombies.ID + ".myth") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ZEUS_SWORD.get());
        }
    };

    public static final RegistryObject<Item> ZEUS_SWORD = gear("zeus_sword", ZeusSword::new);
    public static final RegistryObject<Item> HADES_SCYTHE = gear("hades_scythe", HadesScythe::new);
    public static final RegistryObject<Item> MEDUSA_SHIELD = gear("medusa_shield", MedusaShield::new);
    public static final RegistryObject<Item> PAN_SICKLE = gear("pan_sickle", PanSickle::new);
    public static final RegistryObject<Item> PERSEPHONE_STAFF = gear("persephone_staff", PersephoneStaff::new);
    public static final RegistryObject<Item> DEMETER_STAFF = gear("demeter_staff", DemeterStaff::new);
    public static final RegistryObject<Item> DIONYSUS_CUP = gear("dionysus_cup", DionysusCup::new);

    public static final RegistryObject<Item> ESSENCE = ITEMS.register("essence", () -> new Item(new Item.Properties().tab(TAB).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> CUBE = ITEMS.register("cube", () -> new Item(new Item.Properties().tab(TAB).rarity(Rarity.RARE)));
    /** 모루의 부적 칸에 두면 무기가 부서질 때 대신 탄다. */
    public static final RegistryObject<Item> CHARM = ITEMS.register("hephaestus_charm", () -> new HintItem(new Item.Properties().tab(TAB).rarity(Rarity.EPIC).fireResistant()));
    /** 부서지기 전의 무기를 품고 있어야 해서 크리에이티브 탭에는 없다. */
    public static final RegistryObject<Item> BROKEN_WEAPON = ITEMS.register("broken_weapon",
            () -> new BrokenWeapon(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    private static final Map<God, RegistryObject<Item>> FRAGMENTS = new EnumMap<>(God.class);

    static {
        for (God god : God.values()) {
            FRAGMENTS.put(god, ITEMS.register("fragment_" + god.id(), () -> new Item(new Item.Properties().tab(TAB).rarity(Rarity.RARE).fireResistant())));
        }
    }

    public static final RegistryObject<Block> GODS_ANVIL = BLOCKS.register("gods_anvil", () -> new GodsAnvil(
            BlockBehaviour.Properties.of(Material.HEAVY_METAL).strength(5, 1200).sound(SoundType.ANVIL).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 7)));
    public static final RegistryObject<BlockEntityType<GodsAnvilEntity>> GODS_ANVIL_ENTITY = BLOCK_ENTITIES.register("gods_anvil",
            () -> BlockEntityType.Builder.of(GodsAnvilEntity::new, GODS_ANVIL.get()).build(null));
    public static final RegistryObject<EntityType<Revenant>> REVENANT = TYPES.register("revenant",
            () -> EntityType.Builder.<Revenant>of(Revenant::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(8).build("revenant"));

    static {
        ITEMS.register("gods_anvil", () -> new BlockItem(GODS_ANVIL.get(), new Item.Properties().tab(TAB).rarity(Rarity.EPIC)));
    }

    private MythItems() {
    }

    private static RegistryObject<Item> gear(String id, Function<Item.Properties, Item> maker) {
        return ITEMS.register(id, () -> maker.apply(new Item.Properties().tab(TAB).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    }

    public static Item fragment(God god) {
        return FRAGMENTS.get(god).get();
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(REVENANT.get(), Revenant.createAttributes().build()));
    }
}
