package levelzombies.child;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.ItemTab;
import levelzombies.LevelZombies;
import levelzombies.client.myth.GearRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.annotation.Nullable;

/** 두 새싹, 아이가 남긴 꽃, 기억의 주문서, 그리고 아이와 꽃수레 상인 */
public final class ChildItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LevelZombies.ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, LevelZombies.ID);

    public static final RegistryObject<Item> SPROUT_FLOWER = add("sprout_flower", properties -> new Sprout(properties, false));
    public static final RegistryObject<Item> SPROUT_FIRE = add("sprout_fire", properties -> new Sprout(properties, true));
    public static final RegistryObject<Item> FLOWER_LEFT = add("flower_left", FlowerLeft::new);
    public static final RegistryObject<Item> SCROLL_MEMORY = add("scroll_memory", Memory::new);

    public static final RegistryObject<EntityType<Child>> CHILD = TYPES.register("chloris_child",
            () -> EntityType.Builder.<Child>of(Child::new, MobCategory.MISC).sized(0.6F, 1.85F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("chloris_child"));
    public static final RegistryObject<EntityType<FlowerMerchant>> MERCHANT = TYPES.register("flower_merchant",
            () -> EntityType.Builder.<FlowerMerchant>of(FlowerMerchant::new, MobCategory.MISC).sized(0.6F, 1.95F).noSave().fireImmune().clientTrackingRange(8).build("flower_merchant"));

    private ChildItems() {
    }

    private static RegistryObject<Item> add(String id, Function<Item.Properties, Item> maker) {
        return ItemTab.MYTH.add(ITEMS.register(id, () -> maker.apply(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CHILD.get(), Child.attributes().build());
            event.put(MERCHANT.get(), FlowerMerchant.attributes().build());
        });
    }

    /** 남겨진 꽃의 모습. 떠난 아이의 모습을 따른다. */
    public static Form formOf(ItemStack stack) {
        String id = stack.hasTag() ? stack.getTag().getString("Form") : "";
        return Arrays.stream(Form.values()).filter(form -> form.id().equals(id)).findFirst().orElse(Form.RAINBOW);
    }

    public static boolean has(Item item) {
        return item instanceof Shown;
    }

    /** 손에 들었을 때의 모델 */
    public static String modelOf(ItemStack stack) {
        return stack.is(SPROUT_FLOWER.get()) ? "child_tot" : stack.is(SPROUT_FIRE.get()) ? "child_totfire" : "child_" + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    /** 남겨진 꽃에 입히는 그림 */
    public static String skinOf(ItemStack stack) {
        return "child_flower_left_" + switch (formOf(stack)) {
            case RED -> "red";
            case YELLOW -> "gold";
            case TREE -> "wood";
            case WITHER -> "wither";
            case RAINBOW -> "all";
            case RAGE -> "rage";
        };
    }

    private static class Shown extends Item {
        private static final int HINTS = 2;

        private Shown(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            for (int i = 1; i <= HINTS; i++) lines.add(Component.translatable(getDescriptionId() + ".hint" + i).withStyle(i == 1 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> consumer) {
            consumer.accept(GearRenderer.PROPERTIES);
        }
    }

    /** 새싹. 손에 들고 우클릭하면 아이가 태어난다. */
    private static final class Sprout extends Shown {
        private final boolean fire;

        private Sprout(Properties properties, boolean fire) {
            super(properties);
            this.fire = fire;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.success(stack);
            if (!Children.begin(server, fire)) return InteractionResultHolder.fail(stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.consume(stack);
        }
    }

    /** 아이가 떠난 자리에 남는 꽃 */
    private static final class FlowerLeft extends Shown {
        private FlowerLeft(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            Form form = formOf(stack);
            String name = stack.hasTag() ? stack.getTag().getString("Name") : "";
            return Component.translatable("levelzombies.child.left", name.isEmpty() ? form.title() : name).withStyle(style -> style.withColor(form.color));
        }
    }

    /** 기억의 주문서. 상인이 파는 것에는 몇 칸이 되는지 적혀 있다. */
    private static final class Memory extends Shown {
        private Memory(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            int room = Care.roomOf(stack);
            if (room > 0) lines.add(Component.translatable("levelzombies.child.room_to", room - 1, room).withStyle(ChatFormatting.WHITE));
            super.appendHoverText(stack, level, lines, flag);
        }
    }
}
