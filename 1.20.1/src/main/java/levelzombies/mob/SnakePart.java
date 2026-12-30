package levelzombies.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/** 큰 뱀의 머리와 꼬리. 때리면 뱀이 다친다. */
public class SnakePart extends PartEntity<SmallSnake> {
    private EntityDimensions size = EntityDimensions.scalable(0.1F, 0.1F);

    SnakePart(SmallSnake snake) {
        super(snake);
        refreshDimensions();
    }

    /** 이번 틱의 자리와 크기. width가 0이면 없는 것과 같다. */
    void place(Vec3 to, float width, float height) {
        if (size.width != Math.max(0.1F, width) || size.height != Math.max(0.1F, height)) {
            size = EntityDimensions.scalable(Math.max(0.1F, width), Math.max(0.1F, height));
            refreshDimensions();
        }
        xo = xOld = getX();
        yo = yOld = getY();
        zo = zOld = getZ();
        setPos(to);
    }

    @Override
    public boolean isPickable() {
        return size.width > 0.2F && getParent().isAlive();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurt(source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
