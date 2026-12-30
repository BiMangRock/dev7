package levelzombies.myth;

import levelzombies.mob.ModMobs;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/** [신들의 모루]에서 만드는 것. 무기는 그 신의 조각이, 도구는 무기가 없는 신들의 조각이 든다. */
public enum AnvilRecipe {
    ZEUS_SWORD(MythItems.ZEUS_SWORD, God.ZEUS),
    HADES_SCYTHE(MythItems.HADES_SCYTHE, God.HADES),
    MEDUSA_SHIELD(MythItems.MEDUSA_SHIELD, God.MEDUSA),
    PAN_SICKLE(MythItems.PAN_SICKLE, null),
    PERSEPHONE_STAFF(MythItems.PERSEPHONE_STAFF, null),
    DEMETER_STAFF(MythItems.DEMETER_STAFF, null),
    DIONYSUS_CUP(MythItems.DIONYSUS_CUP, null),
    /** 메두사를 부르는 제물. 조각 대신 거미 눈과 에메랄드가 든다. */
    SNAKE_OFFERING(ModMobs.SNAKE_OFFERING, null);

    private static final int EYES = 3;
    /** 제물에 더 드는 에메랄드 */
    public static final int EMERALDS = 1;

    private final RegistryObject<Item> result;
    /** null이면 무기가 없는 신의 조각을 섞어 쓴다. */
    @Nullable
    private final God god;

    AnvilRecipe(RegistryObject<Item> result, @Nullable God god) {
        this.result = result;
        this.god = god;
    }

    public ItemStack result() {
        return new ItemStack(result.get());
    }

    public int essence() {
        return isOffering() ? 10 : 5;
    }

    public boolean isOffering() {
        return this == SNAKE_OFFERING;
    }

    public static int emeraldsIn(Inventory inventory) {
        return count(inventory, stack -> stack.is(Items.EMERALD));
    }

    public int fragments() {
        if (isOffering()) return EYES;
        return god == null ? 5 : 10;
    }

    public boolean isMixed() {
        return god == null && !isOffering();
    }

    /** 재료 칸에 보여 줄 조각. 섞어 쓰는 것은 차례로 바뀐다. */
    public ItemStack fragmentIcon(int turn) {
        if (god != null) return new ItemStack(MythItems.fragment(god));
        if (isOffering()) return new ItemStack(Items.SPIDER_EYE);
        int others = 0;
        for (God other : God.values()) if (!other.hasWeapon()) others++;
        int wanted = turn % others;
        for (God other : God.values()) if (!other.hasWeapon() && wanted-- == 0) return new ItemStack(MythItems.fragment(other));
        return ItemStack.EMPTY;
    }

    private boolean isFragment(ItemStack stack) {
        if (god != null) return stack.is(MythItems.fragment(god));
        if (isOffering()) return stack.is(Items.SPIDER_EYE);
        for (God other : God.values()) if (!other.hasWeapon() && stack.is(MythItems.fragment(other))) return true;
        return false;
    }

    public int fragmentsIn(Inventory inventory) {
        return count(inventory, this::isFragment);
    }

    public static int essenceIn(Inventory inventory) {
        return count(inventory, stack -> stack.is(MythItems.ESSENCE.get()));
    }

    public static int cubesIn(Inventory inventory) {
        return count(inventory, stack -> stack.is(MythItems.CUBE.get()));
    }

    public static int count(Inventory inventory, Predicate<ItemStack> wanted) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) if (wanted.test(inventory.getItem(slot))) count += inventory.getItem(slot).getCount();
        return count;
    }

    public boolean canMake(Inventory inventory) {
        return inventory.player.isCreative() || fragmentsIn(inventory) >= fragments() && essenceIn(inventory) >= essence() && (!isOffering() || emeraldsIn(inventory) >= EMERALDS);
    }

    /** 그 무기를 만드는 법. 무기도 도구도 아니면 null */
    @Nullable
    public static AnvilRecipe of(ItemStack made) {
        for (AnvilRecipe recipe : values()) if (made.is(recipe.result.get())) return recipe;
        return null;
    }

    /** 재료를 가져간다. 모자라면 아무것도 가져가지 않고 false */
    boolean pay(Inventory inventory) {
        if (!canMake(inventory)) return false;
        if (inventory.player.isCreative()) return true;
        take(inventory, this::isFragment, fragments());
        take(inventory, stack -> stack.is(MythItems.ESSENCE.get()), essence());
        if (isOffering()) take(inventory, stack -> stack.is(Items.EMERALD), EMERALDS);
        return true;
    }

    /** count개를 가져간다. 모자라면 아무것도 가져가지 않고 false */
    public static boolean pay(Inventory inventory, Predicate<ItemStack> wanted, int count) {
        if (inventory.player.isCreative()) return true;
        if (count(inventory, wanted) < count) return false;
        take(inventory, wanted, count);
        return true;
    }

    boolean payRepair(Inventory inventory) {
        return pay(inventory, this::isFragment, BrokenWeapon.FRAGMENTS);
    }

    private static void take(Inventory inventory, Predicate<ItemStack> wanted, int count) {
        for (int slot = 0; slot < inventory.getContainerSize() && count > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!wanted.test(stack)) continue;
            int taken = Math.min(count, stack.getCount());
            stack.shrink(taken);
            count -= taken;
        }
        inventory.setChanged();
    }
}
