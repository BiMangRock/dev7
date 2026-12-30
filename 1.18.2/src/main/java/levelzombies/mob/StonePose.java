package levelzombies.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 돌이 된 순간의 자세
 *
 * @param walk   걸음의 어디쯤이었는지
 * @param stride 걷던 빠르기
 * @param attack 팔을 휘두르던 정도
 * @param ticks  살아온 시간. 숨 쉬듯 흔들리는 팔의 자세를 정한다.
 */
public record StonePose(float walk, float stride, float attack, int ticks, float body, float head, float pitch) {
    static StonePose of(LivingEntity entity) {
        return new StonePose(entity.animationPosition, entity.animationSpeed, entity.attackAnim, entity.tickCount, entity.yBodyRot, entity.yHeadRot, entity.getXRot());
    }

    /** 그 자세로 멈춰 세운다. */
    public void hold(LivingEntity entity) {
        entity.animationPosition = walk;
        entity.animationSpeed = entity.animationSpeedOld = stride;
        entity.attackAnim = entity.oAttackAnim = attack;
        entity.tickCount = ticks;
        turn(entity, body);
        entity.setXRot(pitch);
        entity.xRotO = pitch;
    }

    /** 다른 쪽을 보게 세우되 고개를 돌린 정도는 그대로 둔다. */
    public void turn(LivingEntity entity, float yaw) {
        entity.yBodyRot = entity.yBodyRotO = yaw;
        entity.yHeadRot = entity.yHeadRotO = yaw + Mth.wrapDegrees(head - body);
        entity.setYRot(yaw);
        entity.yRotO = yaw;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Walk", walk);
        tag.putFloat("Stride", stride);
        tag.putFloat("Attack", attack);
        tag.putInt("Ticks", ticks);
        tag.putFloat("Body", body);
        tag.putFloat("Head", head);
        tag.putFloat("Pitch", pitch);
        return tag;
    }

    public static StonePose load(CompoundTag tag) {
        return new StonePose(tag.getFloat("Walk"), tag.getFloat("Stride"), tag.getFloat("Attack"), tag.getInt("Ticks"), tag.getFloat("Body"), tag.getFloat("Head"), tag.getFloat("Pitch"));
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeNbt(save());
    }

    public static StonePose read(FriendlyByteBuf buffer) {
        CompoundTag tag = buffer.readNbt();
        return load(tag == null ? new CompoundTag() : tag);
    }
}
