package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 대리석 메두사의 돌기둥. 뒤에 숨으면 시선과 광선을 막아 주지만, 남아 있으면 메두사가 여기서 되살아난다. */
public class StonePillar extends MedusaProp {
    /** 금이 간 정도 0~2 */
    private static final EntityDataAccessor<Integer> HARM = SynchedEntityData.defineId(StonePillar.class, EntityDataSerializers.INT);
    /** 메두사가 되살아날 때가 가까워 금빛 금이 빛난다. */
    private static final EntityDataAccessor<Boolean> GOLDEN = SynchedEntityData.defineId(StonePillar.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(StonePillar.class, EntityDataSerializers.INT);
    /** 병사가 나오느라 금빛으로 열린 때 */
    private static final byte OPEN_EVENT = 71, BREAK_EVENT = 72;
    public static final int BREAK_TICKS = 32;
    public static final int RISE_TICKS = 14;

    /** 화면 쪽에서 마지막으로 맞은 때, 열린 때, 깨진 때 */
    public int struckAt = -100;
    public int openedAt = -100;
    private int brokenAt = -1;

    public StonePillar(EntityType<? extends StonePillar> type, Level level) {
        super(type, level);
    }

    /** wait틱 뒤에 솟는다. */
    static void raise(HardMedusa medusa, Vec3 place, int wait) {
        StonePillar pillar = ModMobs.STONE_PILLAR.get().create(medusa.level());
        if (pillar == null) return;
        pillar.owner = medusa.getUUID();
        pillar.entityData.set(WAIT, wait);
        pillar.moveTo(place.x, place.y, place.z, medusa.getRandom().nextFloat() * 360, 0);
        medusa.level().addFreshEntity(pillar);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HARM, 0);
        entityData.define(GOLDEN, false);
        entityData.define(WAIT, 0);
    }

    public int harm() {
        return entityData.get(HARM);
    }

    public boolean isGolden() {
        return entityData.get(GOLDEN);
    }

    void setGolden(boolean golden) {
        if (golden != isGolden()) entityData.set(GOLDEN, golden);
    }

    /** 솟기 시작한 뒤의 틱. 음수면 아직 땅속이다. */
    public int age() {
        return tickCount - entityData.get(WAIT);
    }

    /** 깨진 뒤의 틱. 멀쩡하면 -1 */
    public int broken() {
        return brokenAt < 0 ? -1 : tickCount - brokenAt;
    }

    public boolean isStanding() {
        return isAlive() && brokenAt < 0 && age() >= RISE_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (age() == 0) level().playLocalSound(getX(), getY(), getZ(), SoundEvents.GRAVEL_BREAK, getSoundSource(), 1, 0.6F, false);
            return;
        }
        if (brokenAt >= 0) {
            if (broken() >= BREAK_TICKS) discard();
            return;
        }
        if (age() == 1) playSound(ModSounds.STONE_WAKE, 0.8F, 0.7F);
        if (tickCount % 5 == 0) {
            HardMedusa medusa = medusa();
            if (medusa != null) setGolden(medusa.isNearRevival());
        }
    }

    void open() {
        level().broadcastEntityEvent(this, OPEN_EVENT);
        crumbs(Blocks.CALCITE, 20, 0.5, 0.9);
    }

    @Override
    void onHit(int hits) {
        entityData.set(HARM, Math.min(2, hits));
        if (hits == 0 || tickCount == 0) return;
        level().broadcastEntityEvent(this, (byte) 33);
        playSound(SoundEvents.STONE_BREAK, 1.2F, 0.7F);
        crumbs(Blocks.CALCITE, 16, 0.5, 0.5);
    }

    @Override
    void shatter() {
        crumble();
    }

    @Override
    void crumble() {
        if (brokenAt >= 0) return;
        brokenAt = tickCount;
        level().broadcastEntityEvent(this, BREAK_EVENT);
        MedusaCue.PILLAR_BREAK.show(this);
        playSound(ModSounds.STONE_BREAK, 1.4F, 0.8F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case 33 -> struckAt = tickCount;
            case OPEN_EVENT -> openedAt = tickCount;
            case BREAK_EVENT -> brokenAt = tickCount;
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean isPickable() {
        return isStanding();
    }

    @Override
    public boolean canBeCollidedWith() {
        return isStanding();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", age());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(WAIT, -Math.max(RISE_TICKS, tag.getInt("Age")));
    }
}
