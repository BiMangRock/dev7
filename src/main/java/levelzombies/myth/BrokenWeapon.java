package levelzombies.myth;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 스타포스에 실패해 부서진 무기. 원래 무기를 품고 있어서 고치면 레벨과 잠재능력이 그대로 돌아온다. */
public final class BrokenWeapon extends Item {
    /** 고치는 데 드는 그 신의 조각 */
    public static final int FRAGMENTS = 5;
    private static final String INSIDE = "Inside";

    BrokenWeapon(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ItemStack weapon) {
        ItemStack broken = new ItemStack(MythItems.BROKEN_WEAPON.get());
        broken.getOrCreateTag().put(INSIDE, weapon.save(new net.minecraft.nbt.CompoundTag()));
        return broken;
    }

    /** 고치면 나올 무기. 별은 0개가 된다. */
    public static ItemStack repaired(ItemStack broken) {
        if (!broken.is(MythItems.BROKEN_WEAPON.get()) || !broken.hasTag()) return ItemStack.EMPTY;
        ItemStack weapon = ItemStack.of(broken.getTag().getCompound(INSIDE));
        if (!(weapon.getItem() instanceof MythWeapon)) return ItemStack.EMPTY;
        StarForce.setStars(weapon, 0);
        MythGear.edit(weapon).putInt("Fails", 0);
        return weapon;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        ItemStack weapon = repaired(stack);
        if (weapon.isEmpty()) return;
        lines.add(weapon.getHoverName().copy().withStyle(ChatFormatting.GOLD));
        lines.add(new TranslatableComponent("levelzombies.myth.broken").withStyle(ChatFormatting.GRAY));
    }
}
