package levelzombies.relic;

import levelzombies.ModSounds;
import levelzombies.myth.MythWeapon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 가방에서 집어 신화 무기에 우클릭하면 끼워진다. 먼저 있던 영혼은 돌아온다. */
public final class SoulItem extends Relic {
    private final Soul soul;

    SoulItem(Soul soul, Properties properties) {
        super(properties);
        this.soul = soul;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack carried, Slot slot, ClickAction action, Player player) {
        ItemStack weapon = slot.getItem();
        if (action != ClickAction.SECONDARY || !(weapon.getItem() instanceof MythWeapon) || !slot.mayPickup(player)) return false;
        Soul old = Soul.in(weapon);
        if (old == soul) return true;
        Soul.put(weapon, soul);
        player.containerMenu.setCarried(old == null ? ItemStack.EMPTY : new ItemStack(RelicItems.soul(old)));
        if (!player.level().isClientSide) {
            Crown.sound(player, ModSounds.ANVIL_CUBE, 0.8F, 1.4F);
            RelicCue.SOCKET.show(player, null, soul.ordinal(), java.util.List.of());
        }
        return true;
    }
}
