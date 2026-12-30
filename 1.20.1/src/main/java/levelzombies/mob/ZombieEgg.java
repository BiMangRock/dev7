package levelzombies.mob;

import levelzombies.data.Kind;
import levelzombies.growth.Growth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** 정해진 등급이나 종류의 좀비를 부르는 알. 특수 좀비의 등급은 나올 수 있는 등급 가운데 무작위다. */
public class ZombieEgg extends Item {
    private final Kind kind;
    private final int minGrade;
    private final int maxGrade;

    ZombieEgg(Kind kind, int minGrade, int maxGrade, Properties properties) {
        super(properties);
        this.kind = kind;
        this.minGrade = minGrade;
        this.maxGrade = maxGrade;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos clicked = context.getClickedPos();
        boolean open = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty();
        Vec3 place = Vec3.atBottomCenterOf(open ? clicked : clicked.relative(context.getClickedFace()));
        int grade = minGrade + level.getRandom().nextInt(maxGrade - minGrade + 1);
        if (Growth.summon(level, place, context.getRotation() + 180, grade, 1, kind, MobSpawnType.SPAWN_EGG) == null) return InteractionResult.FAIL;
        context.getItemInHand().shrink(1);
        level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, clicked);
        return InteractionResult.CONSUME;
    }
}
