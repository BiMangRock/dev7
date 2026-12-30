package levelzombies;

import levelzombies.reward.DawnWings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 크리에이티브 탭 둘. 아이템은 등록한 차례로 놓인다. */
public enum ItemTab {
    MAIN("main", "itemGroup.levelzombies", "medusa_spawn_egg"), MYTH("myth", "itemGroup.levelzombies.myth", "zeus_sword");

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LevelZombies.ID);

    private final List<RegistryObject<? extends Item>> items = new ArrayList<>();
    private final String id;
    private final String title;
    private final String icon;

    ItemTab(String id, String title, String icon) {
        this.id = id;
        this.title = title;
        this.icon = icon;
    }

    public <T extends Item> RegistryObject<T> add(RegistryObject<T> item) {
        items.add(item);
        return item;
    }

    public List<Item> items() {
        return items.stream().<Item>map(RegistryObject::get).sorted(Comparator.comparingInt(BuiltInRegistries.ITEM::getId)).toList();
    }

    private CreativeModeTab build() {
        return CreativeModeTab.builder().title(Component.translatable(title)).withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                .icon(() -> new ItemStack(BuiltInRegistries.ITEM.get(LevelZombies.id(icon))))
                .displayItems((parameters, output) -> {
                    for (Item item : items()) {
                        if (item instanceof DawnWings) DawnWings.each().forEach(output::accept);
                        else output.accept(new ItemStack(item));
                    }
                }).build();
    }

    static void register(IEventBus bus) {
        for (ItemTab tab : values()) TABS.register(tab.id, tab::build);
        TABS.register(bus);
    }
}
