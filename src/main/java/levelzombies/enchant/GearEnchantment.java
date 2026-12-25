package levelzombies.enchant;

import levelzombies.LevelZombies;
import levelzombies.ability.Ability;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/** 5등급 좀비의 장비에만 붙는 마법부여. 효과는 power가 능력과 같은 방식으로 처리한다. */
public class GearEnchantment extends Enchantment {
    /** 아무 아이템에도 맞지 않아서 마법부여대와 책으로는 얻을 수 없다. */
    private static final EnchantmentCategory NONE = EnchantmentCategory.create("LEVELZOMBIES_NONE", item -> false);

    public final Ability power;

    public GearEnchantment(Ability power) {
        super(Rarity.VERY_RARE, NONE, EquipmentSlot.values());
        this.power = power;
        setRegistryName(LevelZombies.id(power.id));
    }

    @Override
    public int getMaxLevel() {
        return power.maxLevel;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isAllowedOnBooks() {
        return false;
    }

    @Override
    public boolean isTradeable() {
        return false;
    }

    @Override
    public boolean isDiscoverable() {
        return false;
    }
}
