package levelzombies.relic;

import levelzombies.LevelZombies;
import levelzombies.myth.MythItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** 하드 보스의 유물 넷, 특수 좀비의 영혼 다섯, 보스 증표 */
public final class RelicItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);

    public static final RegistryObject<Item> CROWN = add("dead_crown", 1, Crown::new);
    public static final RegistryObject<Item> MASK = add("jack_mask", 1, JackMask::new);
    public static final RegistryObject<Item> EYE = add("medusa_eye", 1, MedusaEye::new);
    public static final RegistryObject<Item> WINGS = add("flower_wings", 1, FlowerWings::new);
    public static final RegistryObject<Item> TOKEN = add("boss_token", 64, Token::new);
    private static final Map<Soul, RegistryObject<Item>> SOULS = new EnumMap<>(Soul.class);

    static {
        for (Soul soul : Soul.values()) SOULS.put(soul, add(soul.id(), 1, properties -> new SoulItem(soul, properties)));
    }

    public static final RegistryObject<EntityType<Follower>> FOLLOWER = TYPES.register("follower",
            () -> EntityType.Builder.<Follower>of(Follower::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().clientTrackingRange(8).updateInterval(2).build("follower"));
    public static final RegistryObject<EntityType<JackClone>> JACK_CLONE = TYPES.register("mask_jack",
            () -> EntityType.Builder.<JackClone>of(JackClone::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("mask_jack"));

    private RelicItems() {
    }

    private static RegistryObject<Item> add(String id, int stack, Function<Item.Properties, Item> maker) {
        return ITEMS.register(id, () -> maker.apply(new Item.Properties().tab(MythItems.TAB).stacksTo(stack).rarity(Rarity.EPIC).fireResistant()));
    }

    public static Item soul(Soul soul) {
        return SOULS.get(soul).get();
    }

    /** 증표로 바꿀 수 있는 것. 이 순서가 바꾸는 창의 순서다. */
    public static List<Item> relics() {
        return List.of(CROWN.get(), MASK.get(), EYE.get(), WINGS.get());
    }

    /** 손에 든 것과 입고 있던 것을 바꾼다. */
    public static InteractionResultHolder<ItemStack> wear(Level level, Player player, InteractionHand hand, EquipmentSlot slot) {
        ItemStack stack = player.getItemInHand(hand), worn = player.getItemBySlot(slot);
        if (net.minecraft.world.item.enchantment.EnchantmentHelper.hasBindingCurse(worn)) return InteractionResultHolder.fail(stack);
        player.setItemSlot(slot, stack.copy());
        player.setItemInHand(hand, worn.copy());
        player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1, 1);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(FOLLOWER.get(), Follower.attributes().build());
            event.put(JACK_CLONE.get(), JackClone.attributes().build());
        });
    }
}
