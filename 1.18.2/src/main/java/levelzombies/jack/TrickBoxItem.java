package levelzombies.jack;

import levelzombies.client.mob.JackItemRenderer;
import levelzombies.mob.ModMobs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.IItemRenderProperties;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 설치하는 깜짝 상자. 남은 횟수를 기억한다. */
public class TrickBoxItem extends Item {
    private static final String USES = "Uses";

    public TrickBoxItem(Properties properties) {
        super(properties);
    }

    static ItemStack withUses(int uses) {
        ItemStack stack = new ItemStack(ModMobs.TRICK_BOX_ITEM.get());
        // 안 쓴 것끼리는 겹쳐진다.
        if (uses < TrickBox.USES) stack.getOrCreateTag().putInt(USES, uses);
        return stack;
    }

    private static int uses(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(USES) ? stack.getTag().getInt(USES) : TrickBox.USES;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (context.getClickedFace() != Direction.UP) return InteractionResult.FAIL;
        Vec3 place = new Vec3(context.getClickedPos().getX() + 0.5, context.getClickLocation().y, context.getClickedPos().getZ() + 0.5);
        TrickBox box = TrickBox.placed(level, place, Math.round((context.getRotation() + 180) / 90) * 90, uses(context.getItemInHand()));
        if (!level.noCollision(box) || !level.getEntitiesOfClass(TrickBox.class, box.getBoundingBox()).isEmpty()) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.addFreshEntity(box);
            box.playSound(SoundEvents.WOOD_PLACE, 1, 0.9F);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.trick_box.hint").withStyle(ChatFormatting.GRAY));
        lines.add(new TranslatableComponent("item.levelzombies.trick_box.uses", uses(stack)).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(JackItemRenderer.PROPERTIES);
    }
}
