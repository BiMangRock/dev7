package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 에메랄드 메두사가 흩뿌리는 알. 8초 안에 깨지 못하면 새끼 뱀 세 마리가 나온다. */
public class SnakeEgg extends MedusaProp {
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(SnakeEgg.class, EntityDataSerializers.INT);
    /** 놓인 뒤 깨어날 때까지 */
    public static final int HATCH_TICKS = 160;
    /** 갈라진 껍질이 사라질 때까지 */
    public static final int SHELL_TICKS = 64;
    public static final int BREAK_TICKS = 48;
    private static final int INSIDE = 3;
    private static final byte BREAK_EVENT = 72;

    private int brokenAt = -1;
    public int struckAt = -100;

    public SnakeEgg(EntityType<? extends SnakeEgg> type, Level level) {
        super(type, level);
    }

    /** wait틱 뒤에 메두사를 떠나 place에 놓인다. */
    static void lay(HardMedusa medusa, Vec3 place, int wait) {
        SnakeEgg egg = ModMobs.LAID_EGG.get().create(medusa.level());
        if (egg == null) return;
        egg.owner = medusa.getUUID();
        egg.entityData.set(WAIT, wait + MedusaCue.EGG_FLIGHT);
        egg.moveTo(place.x, place.y, place.z, medusa.getRandom().nextFloat() * 360, 0);
        medusa.level().addFreshEntity(egg);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(WAIT, 0);
    }

    /** 땅에 놓인 뒤의 틱. 음수면 날아오는 중이다. */
    public int age() {
        return tickCount - entityData.get(WAIT);
    }

    public int broken() {
        return brokenAt < 0 ? -1 : tickCount - brokenAt;
    }

    public boolean isWhole() {
        return isAlive() && brokenAt < 0 && age() >= 0 && age() < HATCH_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (brokenAt >= 0) {
            if (broken() >= BREAK_TICKS) discard();
            return;
        }
        int age = age();
        if (age == 0) playSound(SoundEvents.SLIME_BLOCK_PLACE, 1, 0.8F);
        if (age == HATCH_TICKS) hatch();
        if (age > HATCH_TICKS + SHELL_TICKS) discard();
    }

    private void hatch() {
        playSound(SoundEvents.TURTLE_EGG_HATCH, 1.4F, 0.7F);
        MedusaCue.EGG_HATCH.show(this);
        HardMedusa medusa = medusa();
        if (medusa == null) return;
        for (int i = 0; i < INSIDE; i++) HeadSnake.hatch(medusa, position().add(new Vec3(0.3, 0, 0).yRot(i * 2.1F)));
    }

    @Override
    void onHit(int hits) {
        if (hits == 0) return;
        level().broadcastEntityEvent(this, (byte) 33);
        playSound(SoundEvents.TURTLE_EGG_CRACK, 1.4F, 0.7F + 0.15F * hits);
    }

    @Override
    void shatter() {
        brokenAt = tickCount;
        level().broadcastEntityEvent(this, BREAK_EVENT);
        MedusaCue.EGG_BREAK.show(this);
        playSound(SoundEvents.TURTLE_EGG_BREAK, 1.5F, 0.6F);
        playSound(ModSounds.VENOM, 0.8F, 0.8F);
        crumbs(Blocks.SLIME_BLOCK, 14, 0.3, 0.3);
    }

    @Override
    void crumble() {
        shatter();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BREAK_EVENT) brokenAt = tickCount;
        else if (id == 33) struckAt = tickCount;
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean isPickable() {
        return isWhole();
    }
}
