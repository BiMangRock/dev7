package levelzombies.jack;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.mob.ModMobs;
import levelzombies.myth.MythItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 깜짝 상자. 잭이 숨긴 것은 보물 상자처럼 생겼고 다가가면 튀어나와 겁을 준다. 셋 중 하나는 진짜 보물 상자다.
 * 사람이 설치한 것은 다가온 좀비를 놀라게 해 쫓아낸다.
 */
public class TrickBox extends Entity {
    public static final int POP_TICKS = 52;
    /** 사람이 설치한 상자가 망가질 때까지 튀어나오는 횟수 */
    public static final int USES = 20;
    private static final double TRIGGER = 1.7;
    private static final double ZOMBIE_TRIGGER = 2.6;
    private static final double ZOMBIE_RANGE = 5;
    private static final int ZOMBIE_COUNT = 6;
    private static final int ZOMBIE_SCARED = 100;
    private static final int RELOAD = 200;
    private static final int RATTLE_EVERY = 90;
    private static final int LIFE = 1200;
    private static final float DAMAGE = 3;
    private static final byte POP = 60;
    private static final byte RATTLE = 61;

    /** 사람이 설치한 선물 상자 모양인가 */
    private static final EntityDataAccessor<Boolean> PLACED = SynchedEntityData.defineId(TrickBox.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private Jack jack;
    private boolean treasure;
    private int usesLeft = USES;
    private int readyAt = 20;
    /** 튀어나온 때와 들썩인 때. 서버와 화면 쪽이 따로 센다. */
    private int popAt = -1000;
    private int rattleAt = -1000;

    public TrickBox(EntityType<? extends TrickBox> type, Level level) {
        super(type, level);
    }

    static void hide(Jack jack, Vec3 place, boolean treasure) {
        TrickBox box = new TrickBox(ModMobs.TRICK_BOX.get(), jack.level());
        box.jack = jack;
        box.treasure = treasure;
        box.moveTo(place.x, place.y, place.z, jack.getRandom().nextInt(4) * 90, 0);
        jack.level().addFreshEntity(box);
        Jack.puff(jack.level(), place.add(0, 0.4, 0), 16);
    }

    public static TrickBox placed(Level level, Vec3 place, float yaw, int uses) {
        TrickBox box = new TrickBox(ModMobs.TRICK_BOX.get(), level);
        box.entityData.set(PLACED, true);
        box.usesLeft = uses;
        box.moveTo(place.x, place.y, place.z, yaw, 0);
        return box;
    }

    /** 가짜 거울을 때리면 그 자리에서 바로 튀어나온다. */
    static void surprise(Jack jack, Vec3 place, LivingEntity victim) {
        TrickBox box = new TrickBox(ModMobs.TRICK_BOX.get(), jack.level());
        box.jack = jack;
        box.moveTo(place.x, place.y, place.z, jack.yawTo(place), 0);
        jack.level().addFreshEntity(box);
        box.pop();
        Tricks.scare(victim, place, Tricks.SCARED_TICKS);
    }

    boolean hasTreasure() {
        return treasure;
    }

    boolean isHiddenBy(Jack jack) {
        return this.jack == jack;
    }

    public boolean isPlaced() {
        return entityData.get(PLACED);
    }

    public int usesLeft() {
        return usesLeft;
    }

    /** 튀어나온 뒤 지난 틱 */
    public int sincePop() {
        return tickCount - popAt;
    }

    public int sinceRattle() {
        return tickCount - rattleAt;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(PLACED, false);
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, onGround() ? 0 : Math.max(-0.8, getDeltaMovement().y - 0.05), 0);
        move(MoverType.SELF, getDeltaMovement());
        if (level().isClientSide) return;
        if (isPlaced()) {
            guard();
            return;
        }
        if (jack == null || jack.isRemoved() || !jack.isAlive() || tickCount > LIFE || popAt >= 0 && sincePop() > POP_TICKS) {
            vanish();
            return;
        }
        if (popAt >= 0) return;
        // 진짜와 똑같이 생겼지만 가짜만 가끔 들썩인다.
        if (!treasure && (tickCount + getId() * 17) % RATTLE_EVERY == 0) {
            level().broadcastEntityEvent(this, RATTLE);
            playSound(ModSounds.JACK_RATTLE, 0.7F, 1);
        }
        if (treasure || tickCount < readyAt) return;
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(TRIGGER), jack::isFoe);
        if (near.isEmpty()) return;
        pop();
        for (LivingEntity victim : near) {
            jack.strike(victim, DAMAGE, this);
            Tricks.scare(victim, position(), Tricks.SCARED_TICKS);
        }
    }

    /** 사람이 설치한 상자. 좀비가 다가오면 튀어나온다. */
    private void guard() {
        if (tickCount < readyAt || tickCount % 4 != 0) return;
        List<Mob> near = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(ZOMBIE_RANGE), TrickBox::canScare);
        if (near.stream().noneMatch(mob -> mob.distanceToSqr(this) < ZOMBIE_TRIGGER * ZOMBIE_TRIGGER)) return;
        pop();
        readyAt = tickCount + RELOAD;
        near.stream().limit(ZOMBIE_COUNT).forEach(mob -> Tricks.scare(mob, position(), ZOMBIE_SCARED));
        if (--usesLeft > 0) return;
        playSound(ModSounds.TRICK_BOX_BREAK, 1, 0.9F);
        vanish();
    }

    /** 보스는 겁먹지 않는다. */
    private static boolean canScare(Mob mob) {
        return mob instanceof Zombie && mob.isAlive() && mob.canChangeDimensions();
    }

    private void pop() {
        popAt = tickCount;
        level().broadcastEntityEvent(this, POP);
        playSound(ModSounds.JACK_POP, 1.6F, 1);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == POP) popAt = tickCount;
        else if (id == RATTLE) rattleAt = tickCount;
        else super.handleEntityEvent(id);
    }

    void vanish() {
        if (isRemoved()) return;
        Jack.puff(level(), position().add(0, 0.4, 0), 16);
        discard();
    }

    // ---- 열기와 부수기 ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isPlaced() || popAt >= 0) return InteractionResult.PASS;
        if (!level().isClientSide && !isRemoved()) {
            if (treasure) open();
            else if (jack != null) {
                pop();
                jack.strike(player, DAMAGE, this);
                Tricks.scare(player, position(), Tricks.SCARED_TICKS);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void open() {
        playSound(ModSounds.TRICK_BOX_OPEN, 1, 1);
        spawnAtLocation(new ItemStack(Items.EMERALD, 1 + random.nextInt(3)));
        spawnAtLocation(new ItemStack(MythItems.ESSENCE.get(), 1 + random.nextInt(2)));
        if (random.nextInt(3) == 0) spawnAtLocation(new ItemStack(Items.GOLDEN_APPLE));
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.8, getZ(), 16, 0.4, 0.3, 0.4, 0);
        discard();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    /** 멀리서 쏘거나 때리면 겁먹지 않고 부술 수 있다. 설치한 상자는 거두어들인다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || source.getEntity() instanceof Enemy || source.getEntity() == null && !Harm.isAbsolute(source)) return false;
        if (isPlaced()) {
            if (!(source.getEntity() instanceof Player player && player.isCreative())) spawnAtLocation(TrickBoxItem.withUses(usesLeft));
            vanish();
        } else if (treasure) open();
        else if (popAt < 0) {
            playSound(ModSounds.TRICK_BOX_BREAK, 1, 1.1F);
            vanish();
        }
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModMobs.TRICK_BOX_ITEM.get());
    }

    // ---- 게임의 규칙 ----

    /** 잭이 숨긴 상자는 월드에 남기지 않는다. */
    @Override
    public boolean shouldBeSaved() {
        return isPlaced() && super.shouldBeSaved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(PLACED, true);
        if (tag.contains("Uses")) usesLeft = tag.getInt("Uses");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Uses", usesLeft);
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
