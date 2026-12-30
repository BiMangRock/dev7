package levelzombies.relic;

import levelzombies.ModSounds;
import levelzombies.client.relic.TokenScreen;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** [보스 증표] 열 개를 모으면 원하는 유물 하나로 바꾼다. */
public final class Token extends Relic {
    public static final int PRICE = 10;

    Token(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) TokenScreen.open();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    public static int count(Player player) {
        return player.getInventory().items.stream().filter(stack -> stack.is(RelicItems.TOKEN.get())).mapToInt(ItemStack::getCount).sum()
                + (player.getOffhandItem().is(RelicItems.TOKEN.get()) ? player.getOffhandItem().getCount() : 0);
    }

    static void exchange(Player player, int which) {
        if (which < 0 || which >= RelicItems.relics().size() || !player.isCreative() && count(player) < PRICE) return;
        if (!player.isCreative()) player.getInventory().clearOrCountMatchingItems(stack -> stack.is(RelicItems.TOKEN.get()), PRICE, player.inventoryMenu.getCraftSlots());
        player.getInventory().placeItemBackInInventory(new ItemStack(RelicItems.relics().get(which)));
        RelicCue.EXCHANGED.show(player, null, which, java.util.List.of());
        Crown.sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
        Crown.sound(player, ModSounds.MYTHIC, 1, 1);
    }
}
