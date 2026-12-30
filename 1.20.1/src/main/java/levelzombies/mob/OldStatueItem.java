package levelzombies.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 캐낸 석상. 땅에 대고 쓰면 자기를 보는 쪽으로 세운다. */
public class OldStatueItem extends Item {
    OldStatueItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag body(ItemStack stack) {
        CompoundTag tag = stack.getTagElement(OldStatue.BODY);
        return tag == null ? new CompoundTag() : tag;
    }

    @Override
    public Component getName(ItemStack stack) {
        return OldStatue.nameOf(body(stack));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPlaceContext place = new BlockPlaceContext(context);
        OldStatue statue = ModMobs.OLD_STATUE.get().create(level);
        if (statue == null || !place.canPlace()) return InteractionResult.FAIL;
        Vec3 at = Vec3.atBottomCenterOf(place.getClickedPos());
        // 45도씩 끊어서 세우면 여럿을 나란히 놓기 쉽다.
        float yaw = Math.round((context.getRotation() + 180) / 45) * 45F;
        statue.stand(body(context.getItemInHand()), at.x, at.y, at.z, yaw);
        if (!level.noCollision(statue)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.addFreshEntity(statue);
            statue.playSound(SoundEvents.STONE_PLACE, 1, 0.8F);
        }
        context.getItemInHand().shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
