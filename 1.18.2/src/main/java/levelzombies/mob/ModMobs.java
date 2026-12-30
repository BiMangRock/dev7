package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.DawnProp;
import levelzombies.dawn.Follower;
import levelzombies.dawn.Pilgrim;
import levelzombies.hostage.Hostage;
import levelzombies.jack.HardJack;
import levelzombies.jack.Invitation;
import levelzombies.jack.Jack;
import levelzombies.jack.JackClone;
import levelzombies.jack.JackProp;
import levelzombies.jack.TrickBox;
import levelzombies.jack.TrickBoxItem;
import levelzombies.lord.DeadLord;
import levelzombies.lord.Form;
import levelzombies.lord.LordEgg;
import levelzombies.lord.LordProp;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;

/** 새 몹과 상태 효과, 소환 알 */
public final class ModMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, LevelZombies.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);

    public static final RegistryObject<EntityType<Medusa>> MEDUSA = TYPES.register("medusa",
            () -> EntityType.Builder.of(Medusa::new, MobCategory.MONSTER).sized(0.9F, 2.3F).clientTrackingRange(10).build("medusa"));
    public static final RegistryObject<EntityType<SmallSnake>> SNAKE = TYPES.register("small_snake",
            () -> EntityType.Builder.of(SmallSnake::new, MobCategory.MONSTER).sized(0.8F, 0.4F).clientTrackingRange(8).build("small_snake"));
    public static final RegistryObject<EntityType<Statue>> STATUE = TYPES.register("statue",
            () -> EntityType.Builder.of(Statue::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(8).build("statue"));
    /** 풀리지 않는 석상. 캐서 옮길 수 있다. */
    public static final RegistryObject<EntityType<OldStatue>> OLD_STATUE = TYPES.register("old_statue",
            () -> EntityType.Builder.of(OldStatue::new, MobCategory.MISC).sized(0.6F, 1.95F).noSummon().fireImmune().clientTrackingRange(8).build("old_statue"));
    public static final RegistryObject<EntityType<Chloris>> CHLORIS = TYPES.register("chloris",
            () -> EntityType.Builder.of(Chloris::new, MobCategory.MONSTER).sized(1, 2.4F).clientTrackingRange(10).build("chloris"));
    public static final RegistryObject<EntityType<HardChloris>> HARD_CHLORIS = TYPES.register("chloris_hard",
            () -> EntityType.Builder.<HardChloris>of(HardChloris::new, MobCategory.MONSTER).sized(1, 2.4F).clientTrackingRange(10).build("chloris_hard"));
    /** 환각가루가 보여 주는 가짜 클로리스 */
    public static final RegistryObject<EntityType<ChlorisMirage>> CHLORIS_MIRAGE = TYPES.register("chloris_mirage",
            () -> EntityType.Builder.<ChlorisMirage>of(ChlorisMirage::new, MobCategory.MONSTER).sized(1, 2.4F).noSave().noSummon().clientTrackingRange(10).build("chloris_mirage"));
    public static final RegistryObject<EntityType<ChlorisSeed>> CHLORIS_SEED = TYPES.register("chloris_seed",
            () -> EntityType.Builder.of(ChlorisSeed::new, MobCategory.MONSTER).sized(0.6F, 0.6F).noSummon().clientTrackingRange(8).build("chloris_seed"));
    public static final RegistryObject<EntityType<PollenPouch>> POLLEN_POUCH = TYPES.register("pollen_pouch",
            () -> EntityType.Builder.<PollenPouch>of(PollenPouch::new, MobCategory.MISC).sized(0.6F, 0.7F).noSave().noSummon().clientTrackingRange(6).updateInterval(2).build("pollen_pouch"));
    public static final RegistryObject<EntityType<PollenCloud>> POLLEN_CLOUD = TYPES.register("pollen_cloud",
            () -> EntityType.Builder.<PollenCloud>of(PollenCloud::new, MobCategory.MISC).sized(0.8F, 0.8F).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(10).build("pollen_cloud"));
    public static final RegistryObject<EntityType<ChlorisFlower>> CHLORIS_FLOWER = TYPES.register("chloris_flower",
            () -> EntityType.Builder.<ChlorisFlower>of(ChlorisFlower::new, MobCategory.MISC).sized(0.6F, 0.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("chloris_flower"));
    public static final RegistryObject<EntityType<ChlorisStalk>> CHLORIS_STALK = TYPES.register("chloris_stalk",
            () -> EntityType.Builder.<ChlorisStalk>of(ChlorisStalk::new, MobCategory.MISC).sized(0.6F, 0.6F).noSave().noSummon().fireImmune().clientTrackingRange(10).updateInterval(20).build("chloris_stalk"));
    public static final RegistryObject<EntityType<ChlorisPillar>> CHLORIS_PILLAR = TYPES.register("chloris_pillar",
            () -> EntityType.Builder.<ChlorisPillar>of(ChlorisPillar::new, MobCategory.MISC).sized(0.6F, 0.2F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20).build("chloris_pillar"));
    public static final RegistryObject<EntityType<ChlorisBriar>> CHLORIS_BRIAR = TYPES.register("chloris_briar",
            () -> EntityType.Builder.<ChlorisBriar>of(ChlorisBriar::new, MobCategory.MISC).sized(0.6F, 0.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20).build("chloris_briar"));
    public static final RegistryObject<EntityType<DeadBloom>> DEAD_BLOOM = TYPES.register("dead_bloom",
            () -> EntityType.Builder.<DeadBloom>of(DeadBloom::new, MobCategory.MISC).sized(1, 1.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(20).build("dead_bloom"));
    public static final RegistryObject<EntityType<ChlorisAsh>> CHLORIS_ASH = TYPES.register("chloris_ash",
            () -> EntityType.Builder.<ChlorisAsh>of(ChlorisAsh::new, MobCategory.MISC).sized(0.6F, 0.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("chloris_ash"));
    public static final RegistryObject<EntityType<DeadLord>> DEAD_LORD = TYPES.register("dead_lord",
            () -> EntityType.Builder.of(DeadLord::new, MobCategory.MONSTER).sized(0.98F, 2.6F).clientTrackingRange(10).updateInterval(1).build("dead_lord"));
    /** 망자의 군주가 세우거나 내보내는 것 */
    public static final RegistryObject<EntityType<LordProp>> LORD_PROP = TYPES.register("lord_prop",
            () -> EntityType.Builder.<LordProp>of(LordProp::new, MobCategory.MISC).sized(0.6F, 0.6F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("lord_prop"));
    public static final RegistryObject<EntityType<HardMedusa>> HARD_MEDUSA = TYPES.register("medusa_hard",
            () -> EntityType.Builder.of(HardMedusa::new, MobCategory.MONSTER).sized(1.2F, 2.7F).clientTrackingRange(10).build("medusa_hard"));
    /** 흑요석 메두사의 그림자 분신 */
    public static final RegistryObject<EntityType<ShadeMedusa>> SHADE_MEDUSA = TYPES.register("medusa_shade",
            () -> EntityType.Builder.of(ShadeMedusa::new, MobCategory.MONSTER).sized(1.2F, 2.7F).noSave().noSummon().clientTrackingRange(10).build("medusa_shade"));
    public static final RegistryObject<EntityType<SnakeEgg>> LAID_EGG = TYPES.register("snake_egg",
            () -> EntityType.Builder.<SnakeEgg>of(SnakeEgg::new, MobCategory.MISC).sized(0.8F, 0.9F).noSave().noSummon().fireImmune().clientTrackingRange(8).build("snake_egg"));
    public static final RegistryObject<EntityType<StonePillar>> STONE_PILLAR = TYPES.register("stone_pillar",
            () -> EntityType.Builder.<StonePillar>of(StonePillar::new, MobCategory.MISC).sized(1, 3.8F).noSummon().fireImmune().clientTrackingRange(8).build("stone_pillar"));
    public static final RegistryObject<EntityType<StoneSpear>> STONE_SPEAR = TYPES.register("stone_spear",
            () -> EntityType.Builder.<StoneSpear>of(StoneSpear::new, MobCategory.MISC).sized(0.3F, 0.3F).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(2).build("stone_spear"));
    public static final RegistryObject<EntityType<HeadSnake>> HEAD_SNAKE = TYPES.register("head_snake",
            () -> EntityType.Builder.of(HeadSnake::new, MobCategory.MONSTER).sized(1, 0.9F).clientTrackingRange(8).build("head_snake"));
    public static final RegistryObject<EntityType<StoneSoldier>> STONE_SOLDIER = TYPES.register("stone_soldier",
            () -> EntityType.Builder.of(StoneSoldier::new, MobCategory.MONSTER).sized(0.8F, 2.1F).fireImmune().clientTrackingRange(8).build("stone_soldier"));
    public static final RegistryObject<EntityType<GardenStatue>> GARDEN_STATUE = TYPES.register("garden_statue",
            () -> EntityType.Builder.of(GardenStatue::new, MobCategory.MISC).sized(0.8F, 2).fireImmune().clientTrackingRange(8).build("garden_statue"));
    public static final RegistryObject<EntityType<Jack>> JACK = TYPES.register("jack",
            () -> EntityType.Builder.of(Jack::new, MobCategory.MONSTER).sized(0.7F, 2.3F).fireImmune().clientTrackingRange(10).updateInterval(1).build("jack"));
    public static final RegistryObject<EntityType<HardJack>> HARD_JACK = TYPES.register("jack_hard",
            () -> EntityType.Builder.of(HardJack::new, MobCategory.MONSTER).sized(0.8F, 2.6F).fireImmune().clientTrackingRange(10).updateInterval(1).build("jack_hard"));
    /** 빨강 잭, 파랑 잭, 검정 잭 */
    public static final RegistryObject<EntityType<JackClone>> JACK_CLONE = TYPES.register("jack_clone",
            () -> EntityType.Builder.of(JackClone::new, MobCategory.MONSTER).sized(0.7F, 2.3F).noSave().noSummon().fireImmune().clientTrackingRange(10).updateInterval(1).build("jack_clone"));
    /** 잭이 던지거나 세우는 것 */
    public static final RegistryObject<EntityType<JackProp>> JACK_PROP = TYPES.register("jack_prop",
            () -> EntityType.Builder.<JackProp>of(JackProp::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("jack_prop"));
    public static final RegistryObject<EntityType<TrickBox>> TRICK_BOX = TYPES.register("trick_box",
            () -> EntityType.Builder.<TrickBox>of(TrickBox::new, MobCategory.MISC).sized(0.9F, 0.9F).fireImmune().clientTrackingRange(8).updateInterval(4).build("trick_box"));
    public static final RegistryObject<EntityType<DawnPriest>> DAWN_PRIEST = TYPES.register("dawn_priest",
            () -> EntityType.Builder.of(DawnPriest::new, MobCategory.MONSTER).sized(1, 3).fireImmune().clientTrackingRange(10).updateInterval(1).build("dawn_priest"));
    /** 여명 교단의 신도. 교주가 부른다. */
    public static final RegistryObject<EntityType<Follower>> DAWN_FOLLOWER = TYPES.register("dawn_follower",
            () -> EntityType.Builder.<Follower>of(Follower::new, MobCategory.MONSTER).sized(0.6F, 1.95F).noSave().noSummon().clientTrackingRange(8).build("dawn_follower"));
    /** 교회 밖을 떠도는 신자 */
    public static final RegistryObject<EntityType<Pilgrim>> DAWN_PILGRIM = TYPES.register("dawn_pilgrim",
            () -> EntityType.Builder.<Pilgrim>of(Pilgrim::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().clientTrackingRange(8).build("dawn_pilgrim"));
    /** 보스에게 잡힌 상인이나 주민 */
    public static final RegistryObject<EntityType<Hostage>> HOSTAGE = TYPES.register("hostage",
            () -> EntityType.Builder.of(Hostage::new, MobCategory.MISC).sized(0.6F, 1.95F).noSummon().fireImmune().clientTrackingRange(8).build("hostage"));
    /** 교주가 세우거나 내보내는 빛 */
    public static final RegistryObject<EntityType<DawnProp>> DAWN_PROP = TYPES.register("dawn_prop",
            () -> EntityType.Builder.<DawnProp>of(DawnProp::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1).build("dawn_prop"));
    public static final RegistryObject<MobEffect> VENOM = EFFECTS.register("snake_venom", VenomEffect::new);

    public static final CreativeModeTab TAB = new CreativeModeTab(LevelZombies.ID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(MEDUSA_EGG.get());
        }
    };

    static {
        for (int grade = 0; grade <= ZombieData.MAX_GRADE; grade++) egg("zombie_grade_" + grade + "_spawn_egg", Kind.NORMAL, grade, grade);
        for (Kind kind : Kind.values()) {
            if (kind != Kind.NORMAL) egg(kind.id() + "_spawn_egg", kind, kind.minGrade(), ZombieData.MAX_GRADE);
        }
    }

    // 그림에 이미 색이 있으므로 알에 덧입히는 색은 흰색이다.
    public static final RegistryObject<Item> MEDUSA_EGG = ITEMS.register("medusa_spawn_egg",
            () -> new ForgeSpawnEggItem(MEDUSA, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> SNAKE_EGG = ITEMS.register("small_snake_spawn_egg",
            () -> new ForgeSpawnEggItem(SNAKE, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));

    public static final RegistryObject<Item> CHLORIS_EGG = ITEMS.register("chloris_spawn_egg",
            () -> new ForgeSpawnEggItem(CHLORIS, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> HARD_CHLORIS_EGG = ITEMS.register("chloris_hard_spawn_egg",
            () -> new ForgeSpawnEggItem(HARD_CHLORIS, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> BLACK_SEED = ITEMS.register("black_flower_seed",
            () -> new BlackSeed(new Item.Properties().tab(TAB).stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> HARD_MEDUSA_EGG = ITEMS.register("medusa_hard_spawn_egg",
            () -> new ForgeSpawnEggItem(HARD_MEDUSA, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> HEAD_SNAKE_EGG = ITEMS.register("head_snake_spawn_egg",
            () -> new ForgeSpawnEggItem(HEAD_SNAKE, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> STONE_SOLDIER_EGG = ITEMS.register("stone_soldier_spawn_egg",
            () -> new ForgeSpawnEggItem(STONE_SOLDIER, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> MEDUSA_TEAR = ITEMS.register("medusa_tear",
            () -> new MedusaTear(new Item.Properties().tab(TAB).stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SNAKE_OFFERING = ITEMS.register("snake_offering",
            () -> new SnakeOffering(new Item.Properties().tab(TAB).stacksTo(16).fireResistant().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> OLD_STATUE_ITEM = ITEMS.register("old_statue",
            () -> new OldStatueItem(new Item.Properties().tab(TAB).stacksTo(16)));

    public static final RegistryObject<Item> JACK_EGG = ITEMS.register("jack_spawn_egg",
            () -> new ForgeSpawnEggItem(JACK, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> HARD_JACK_EGG = ITEMS.register("jack_hard_spawn_egg",
            () -> new ForgeSpawnEggItem(HARD_JACK, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));
    public static final RegistryObject<Item> TORN_INVITATION = ITEMS.register("torn_invitation",
            () -> new Invitation(new Item.Properties().tab(TAB).stacksTo(1).fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TRICK_BOX_ITEM = ITEMS.register("trick_box",
            () -> new TrickBoxItem(new Item.Properties().tab(TAB).stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> DAWN_PRIEST_EGG = ITEMS.register("dawn_priest_spawn_egg",
            () -> new ForgeSpawnEggItem(DAWN_PRIEST, 0xFFFFFF, 0xFFFFFF, new Item.Properties().tab(TAB)));

    static {
        lordEgg("three_headed_zombie", Form.THREE, false);
        lordEgg("corpse_spider", Form.SPIDER, false);
        lordEgg("bone_giant", Form.GIANT, false);
        lordEgg("king_of_dead", Form.KING, false);
        lordEgg("lord_mutant", null, true);
    }

    private ModMobs() {
    }

    private static void egg(String id, Kind kind, int minGrade, int maxGrade) {
        ITEMS.register(id, () -> new ZombieEgg(kind, minGrade, maxGrade, new Item.Properties().tab(TAB)));
    }

    private static void lordEgg(String id, @Nullable Form form, boolean mutant) {
        ITEMS.register(id + "_spawn_egg", () -> new LordEgg(form, mutant, new Item.Properties().tab(TAB)));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        EFFECTS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MEDUSA.get(), Medusa.attributes().build());
            event.put(DEAD_LORD.get(), DeadLord.attributes().build());
            event.put(SNAKE.get(), SmallSnake.attributes().build());
            event.put(CHLORIS.get(), Chloris.attributes().build());
            event.put(HARD_CHLORIS.get(), HardChloris.attributes().build());
            event.put(CHLORIS_MIRAGE.get(), HardChloris.attributes().build());
            event.put(CHLORIS_SEED.get(), ChlorisSeed.attributes().build());
            event.put(STATUE.get(), Statue.attributes().build());
            event.put(OLD_STATUE.get(), Statue.attributes().build());
            event.put(HARD_MEDUSA.get(), HardMedusa.attributes().build());
            event.put(SHADE_MEDUSA.get(), HardMedusa.attributes().build());
            event.put(HEAD_SNAKE.get(), HeadSnake.attributes().build());
            event.put(STONE_SOLDIER.get(), StoneSoldier.attributes().build());
            event.put(GARDEN_STATUE.get(), Statue.attributes().build());
            event.put(JACK.get(), Jack.attributes().build());
            event.put(HARD_JACK.get(), HardJack.attributes().build());
            event.put(JACK_CLONE.get(), Jack.attributes().build());
            event.put(DAWN_PRIEST.get(), DawnPriest.attributes().build());
            event.put(DAWN_FOLLOWER.get(), Follower.attributes().build());
            event.put(DAWN_PILGRIM.get(), Follower.attributes().build());
            event.put(HOSTAGE.get(), Hostage.attributes().build());
        });
    }
}
