package levelzombies.child;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.scroll.ScrollItems;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.Set;
import javax.annotation.Nullable;

/** 먹은 꽃이 정하는 여섯 모습 */
public enum Form {
    RED(0xF8687C, 1), YELLOW(0xFFD848, 1), TREE(0x8CCC5C, 1.6), WITHER(0xD8389C, 1), RAINBOW(0xB88CF4, 1), RAGE(0xF03C3C, 0.9);

    private static final Set<net.minecraft.world.item.Item> REDS = Set.of(Items.POPPY, Items.RED_TULIP, Items.ROSE_BUSH);
    private static final Set<net.minecraft.world.item.Item> YELLOWS = Set.of(Items.DANDELION, Items.SUNFLOWER);

    public final int color;
    /** 어린이부터의 체력에 곱하는 수 */
    final double health;

    Form(int color, double health) {
        this.color = color;
        this.health = health;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("levelzombies.child.form." + id());
    }

    /** 그 먹이가 키우는 모습. 빨강과 노랑이 아닌 꽃은 무지개를 키운다. 먹이가 아니면 null */
    @Nullable
    public static Form fedBy(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(ScrollItems.BLOOD_FLOWER.get())) return RAGE;
        if (stack.is(Items.WITHER_ROSE)) return WITHER;
        if (REDS.contains(stack.getItem())) return RED;
        if (YELLOWS.contains(stack.getItem())) return YELLOW;
        if (stack.is(ItemTags.SAPLINGS) || stack.is(ItemTags.LOGS)) return TREE;
        return stack.is(ItemTags.FLOWERS) ? RAINBOW : null;
    }

    static Form of(int index) {
        return values()[Math.floorMod(index, values().length)];
    }
}
