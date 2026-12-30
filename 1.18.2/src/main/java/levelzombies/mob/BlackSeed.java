package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.client.mob.TearRenderer;
import levelzombies.hostage.Hostages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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

/** 검은 꽃씨. 이지를 잡으면 나오고, 흙이나 풀에 심으면 하드 클로리스가 피어난다. */
public class BlackSeed extends Item {
    BlackSeed(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos().above();
        Vec3 place = Vec3.atBottomCenterOf(pos);
        Level level = context.getLevel();
        if (context.getClickedFace() != Direction.UP || !ChlorisSeed.canGrowAt(level, place)) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel world)) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        Component refusal = refusal(world, place);
        if (refusal != null) {
            if (player != null) player.displayClientMessage(refusal, true);
            return InteractionResult.FAIL;
        }
        HardChloris chloris = ModMobs.HARD_CHLORIS.get().create(world);
        if (chloris == null) return InteractionResult.FAIL;
        chloris.moveTo(place.x, place.y, place.z, player == null ? 0 : player.getYRot() + 180, 0);
        chloris.yBodyRot = chloris.yHeadRot = chloris.getYRot();
        world.addFreshEntity(chloris);
        Hostages.plant(chloris);
        chloris.wakeUp();
        ModSounds.playAt(world, place, ModSounds.BLACK_SEED_PLANT, 1.5F, 1);
        if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    /** 심을 수 없는 까닭. 하드 클로리스는 한 번에 하나만 있을 수 있다. */
    @Nullable
    private static Component refusal(ServerLevel level, Vec3 place) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return new TranslatableComponent("item.levelzombies.black_flower_seed.peaceful");
        if (!level.noCollision(ModMobs.HARD_CHLORIS.get().getAABB(place.x, place.y, place.z))) return new TranslatableComponent("item.levelzombies.black_flower_seed.narrow");
        return level.getEntities(ModMobs.HARD_CHLORIS.get(), HardChloris::isAlive).isEmpty() ? null : new TranslatableComponent("item.levelzombies.black_flower_seed.taken");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(new TranslatableComponent("item.levelzombies.black_flower_seed.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(TearRenderer.BLACK_SEED);
    }
}
