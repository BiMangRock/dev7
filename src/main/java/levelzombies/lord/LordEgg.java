package levelzombies.lord;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 망자의 군주를 부르는 알. 섞이는 좀비는 매번 무작위다. */
public class LordEgg extends Item {
    @Nullable
    private final Form form;
    private final boolean mutant;

    /** form이 null이면 모습도 무작위다. */
    public LordEgg(@Nullable Form form, boolean mutant, Properties properties) {
        super(properties);
        this.form = form;
        this.mutant = mutant;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos clicked = context.getClickedPos();
        boolean open = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty();
        Vec3 place = Vec3.atBottomCenterOf(open ? clicked : clicked.relative(context.getClickedFace()));
        Form shape = form != null ? form : Form.values()[level.random.nextInt(Form.values().length)];
        Mutant kind = mutant ? Mutant.values()[1 + level.random.nextInt(Mutant.values().length - 1)] : Mutant.NONE;
        if (Lords.summon(level, place, context.getRotation() + 180, (shape.ordinal() + 1) * Form.STEP, List.of(), kind) == null) return InteractionResult.FAIL;
        context.getItemInHand().shrink(1);
        level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, clicked);
        return InteractionResult.CONSUME;
    }
}
