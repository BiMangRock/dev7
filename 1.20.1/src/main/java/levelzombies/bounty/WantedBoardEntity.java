package levelzombies.bounty;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** 게시판을 그릴 자리. 전단은 월드가 함께 쓰므로 저장할 것이 없다. */
public final class WantedBoardEntity extends BlockEntity {
    public WantedBoardEntity(BlockPos pos, BlockState state) {
        super(BountyItems.BOARD_ENTITY.get(), pos, state);
    }

    /** 지붕이 블록 밖으로 나온다. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1, 2, 1);
    }
}
