package levelzombies.hostage;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.child.ChildActions;
import levelzombies.dawn.Chapel;
import levelzombies.dawn.DawnPriest;
import levelzombies.dawn.Follower;
import levelzombies.mob.Chloris;
import levelzombies.mob.Medusa;
import levelzombies.mob.StoneSoldier;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 보스에게 잡힌 떠돌이 상인이나 마을 주민. 다치지 않고, 싸움이 이어지면 보스마다 다른 위험에 빠진다.
 * 늦기 전에 구하면 고맙다며 선물을 던져 준다. 보스를 잡으면 남은 사람도 모두 풀려난다.
 * 마주쳐서 잡힌 주민은 원래 모습을 지니고 있다가, 어떻게 끝나든 직업과 거래 그대로 돌아간다.
 */
public class Hostage extends PathfinderMob {
    public enum Captor {
        /** 돌이 되어 서 있다. 금이 가기 시작하면 곡괭이로 세 번 깨야 한다. 늦으면 돌 병사가 된다. */
        MEDUSA,
        /** 꽃봉오리에서 잠들어 있다. 꽃 인형이 되어 나오면 머리의 꽃을 꺾어야 한다. */
        CHLORIS,
        /** 두건에 홀려 기도한다. 곁의 신도를 밀쳐내면 깨어난다. 늦으면 교주가 강해진다. */
        DAWN;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** ticks가 지나면 다음으로 넘어간다. 0이면 다른 일이 생길 때까지 이어진다. */
    public enum State {
        HELD(0),
        /** 주민을 부르는 작은 꽃. 아직 아무도 갇히지 않았다. */
        LURE(500),
        /** 발끝부터 돌이 되거나 꽃잎에 갇히는 중 */
        SEIZED(70),
        CRACKING(300),
        OPENING(40), DOLL(400),
        PRAYING(300),
        /** 기도를 마치고 쓰러졌다가 정신을 차린다. */
        SPENT(110),
        /** 두건을 쓰고 신자를 따라간다. */
        FOLLOWING(0),
        /** 구하지 못한 꽃 인형이 지쳐 쓰러졌다. */
        WILTED(200),
        /** 비틀거리다 인사하고 선물을 던진다. */
        FREED(99),
        LEAVING(70);

        public final int ticks;

        State(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final EntityDataAccessor<Integer> CAPTOR = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);
    /** 셋 가운데 몇 번째인가. 굳은 자세와 곁을 지키는 신도가 달라진다. */
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);
    /** 지금 상태가 시작된 게임 시각. 뒤늦게 보기 시작한 화면도 남은 시간을 안다. */
    private static final EntityDataAccessor<Integer> SINCE = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HITS = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);
    /** 보스의 번호. 빛줄기를 잇는 데 쓴다. */
    private static final EntityDataAccessor<Integer> BOSS = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);

    /** 떠돌이 상인이 아니라 마을 주민인가 */
    private static final EntityDataAccessor<Boolean> VILLAGER = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.BOOLEAN);
    /** 꽃향기에 끌려오는 주민의 번호 */
    private static final EntityDataAccessor<Integer> GUEST = SynchedEntityData.defineId(Hostage.class, EntityDataSerializers.INT);

    public static final int HITS_NEEDED = 3;
    /** 메두사의 눈빛이 닿기 시작하고 끝나는 때 */
    public static final int STONE_FROM = 12;
    public static final int STONE_TO = 60;
    /** 꽃이 활짝 커지는 때와 꽃잎이 다 닫히는 때 */
    public static final int GROWN_AT = 18;
    public static final int SHUT_AT = 46;
    /** 꽃 인형이 봉오리에서 걸어 나오는 때 */
    public static final int STEP_OUT = 16;
    /** 인형이 봉오리에서 나와 치료를 시작하는 때 */
    public static final int HEAL_FROM = 36;
    public static final double HEAL_RANGE = 14;
    /** 선물이 손을 떠나는 때 */
    public static final int THROW_AT = 77;
    /** 기도를 마친 상인이 다시 깨어나는 때 */
    public static final int WAKE_AT = 72;

    private static final int FIRST_WAIT = 200;
    private static final int NEXT_WAIT = 450;
    private static final int PRAY_AGAIN = 900;
    private static final int CALMED_WAIT = 200;
    /** 이보다 서둘러 때리면 세지 않는다. */
    private static final int CAREFUL_TICKS = 10;
    private static final float DOLL_HEAL = 2;
    private static final double DOLL_NEAR = 5;
    private static final double GUARD_NEAR = 3.2;
    private static final double LURE_RANGE = 10;
    private static final double LURE_NEAR = 1.4;
    /** 꽃향기를 맡는 시간 */
    private static final int SNIFF_TICKS = 40;
    private static final double FAMILY_RANGE = 64;
    private static final double TELL_RANGE = 32;
    /** 보스가 이만큼 보이지 않으면 사라진다. */
    private static final int LOST_TICKS = 1200;
    private static final EntityDimensions BUD = EntityDimensions.scalable(1.5F, 2.8F);
    private static final EntityDimensions FLOWER = EntityDimensions.scalable(0.9F, 0.6F);
    private static final EntityDimensions KNEELING = EntityDimensions.scalable(0.7F, 1.5F);

    @Nullable
    private UUID owner;
    /** 마주쳐서 잡힌 주민의 원래 모습. 처음부터 잡혀 있던 상인에게는 없다. */
    @Nullable
    private CompoundTag kept;
    private int sniffed;
    private int stateStart;
    private int wait;
    private boolean forced;
    /** 먼저 구한 사람의 수. 많을수록 선물이 좋다. */
    private int rescued;
    private int lost;
    private long minedAt;
    @Nullable
    private LivingEntity rescuer;

    public Hostage(EntityType<? extends Hostage> type, Level level) {
        super(type, level);
        setMaxUpStep(1);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CAPTOR, 0);
        entityData.define(SLOT, 0);
        entityData.define(STATE, 0);
        entityData.define(SINCE, 0);
        entityData.define(HITS, 0);
        entityData.define(BOSS, -1);
        entityData.define(VILLAGER, false);
        entityData.define(GUEST, -1);
    }

    void bind(LivingEntity boss, Captor captor, int slot) {
        owner = boss.getUUID();
        entityData.set(CAPTOR, captor.ordinal());
        entityData.set(SLOT, slot);
        wait = FIRST_WAIT + NEXT_WAIT * slot;
        refreshDimensions();
    }

    /** 주민을 데려와 이 몸에 담는다. 담지 못하면 false */
    boolean take(AbstractVillager villager) {
        CompoundTag tag = new CompoundTag();
        villager.stopRiding();
        villager.ejectPassengers();
        villager.setDeltaMovement(Vec3.ZERO);
        if (!villager.save(tag)) return false;
        villager.discard();
        keep(tag);
        setCustomName(villager.getCustomName());
        return true;
    }

    void keep(@Nullable CompoundTag tag) {
        kept = tag;
        entityData.set(VILLAGER, tag != null && !tag.getString("id").equals("minecraft:wandering_trader"));
    }

    /** 이야기가 끝났다. 마을 주민이었으면 원래 모습으로 돌아가고, 떠돌이 상인은 사라진다. */
    public void finish() {
        if (isRemoved()) return;
        if (kept != null) {
            boolean inChapel = Chapel.covers(level(), blockPosition());
            if (inChapel && isBound()) Chapel.of((ServerLevel) level()).convert(kept);
            else Hostages.restore((ServerLevel) level(), kept, inChapel ? null : position());
            kept = null;
        }
        vanish();
    }

    /** 신자를 따라 예배당으로 간다. 다음에 예배당이 열리면 제단 앞에서 만난다. */
    public void ascend() {
        spray(ParticleTypes.END_ROD, 24);
        if (kept != null) Chapel.of(((ServerLevel) level()).getServer().overworld()).convert(kept);
        kept = null;
        discard();
    }

    // ---- 상태 ----

    public Captor captor() {
        return Captor.values()[entityData.get(CAPTOR)];
    }

    public int slot() {
        return entityData.get(SLOT);
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    public int stateStart() {
        return stateStart;
    }

    public int age() {
        return tickCount - stateStart;
    }

    public int hits() {
        return entityData.get(HITS);
    }

    public boolean isVillager() {
        return entityData.get(VILLAGER);
    }

    public int guestId() {
        return entityData.get(GUEST);
    }

    public int bossId() {
        return entityData.get(BOSS);
    }

    @Nullable
    UUID owner() {
        return owner;
    }

    /** 아직 잡혀 있는가 */
    public boolean isBound() {
        return isAlive() && state().ordinal() < State.WILTED.ordinal() && state() != State.LURE;
    }

    /** 지금 구해야 하는가 */
    public boolean isInPeril() {
        return switch (state()) {
            case CRACKING, OPENING, DOLL, PRAYING -> true;
            default -> false;
        };
    }

    /** 돌이나 꽃봉오리라서 길을 막는가 */
    public boolean isSolid() {
        return captor() == Captor.MEDUSA && (state() == State.HELD || state() == State.SEIZED || state() == State.CRACKING) || captor() == Captor.CHLORIS && state() == State.HELD;
    }

    /** 돌이 되어 서 있는가. 메두사의 시선을 막아 준다. */
    public boolean isStatue() {
        return captor() == Captor.MEDUSA && isSolid();
    }

    /** 곁의 신도가 와 있어야 하는가 */
    public boolean needsGuard() {
        return state() == State.PRAYING || state() == State.HELD && wait <= 0;
    }

    void start(State state) {
        entityData.set(STATE, state.ordinal());
        entityData.set(SINCE, (int) level().getGameTime());
        stateStart = tickCount;
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!STATE.equals(key) && !SINCE.equals(key) && !CAPTOR.equals(key)) return;
        refreshDimensions();
        if (level().isClientSide) stateStart = tickCount - Mth.clamp((int) level().getGameTime() - entityData.get(SINCE), 0, State.LURE.ticks);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (entityData == null) return super.getDimensions(pose);
        State state = state();
        if (state == State.LURE) return FLOWER;
        if (captor() == Captor.CHLORIS && (state == State.HELD || state == State.SEIZED || state == State.OPENING)) return BUD;
        return captor() == Captor.DAWN && isBound() && state != State.FOLLOWING ? KNEELING : super.getDimensions(pose);
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        State state = state();
        if (state == State.WILTED || state == State.FREED || state == State.LEAVING) {
            depart(state, age());
            return;
        }
        LivingEntity boss = boss();
        entityData.set(BOSS, boss == null ? -1 : boss.getId());
        lost = boss == null ? lost + 1 : 0;
        if (boss == null) {
            // 데려가던 신자가 쓰러지면 바로 정신을 차린다.
            if (state == State.FOLLOWING) free(null);
            else if (lost > LOST_TICKS || state == State.LURE) finish();
            return;
        }
        switch (state) {
            case HELD -> {
                if (!forced && !isFighting(boss)) return;
                if (wait > 0) wait--;
                if (wait <= 0) endanger(boss);
            }
            case LURE -> lure(age());
            case SEIZED -> seize(age());
            case FOLLOWING -> {
                if (age() % 5 != 0) return;
                if (distanceToSqr(boss) > 4) getNavigation().moveTo(boss, 1);
                else getNavigation().stop();
            }
            case CRACKING -> crack(boss, age());
            case OPENING -> {
                if (age() % 8 == 0) petals(10);
                if (age() >= state.ticks) emerge();
            }
            case DOLL -> dance((Chloris) boss, age());
            case PRAYING -> pray((DawnPriest) boss, age());
            case SPENT -> {
                if (age() < state.ticks) return;
                wait = PRAY_AGAIN;
                start(State.HELD);
            }
            default -> {
            }
        }
    }

    @Nullable
    private LivingEntity boss() {
        return owner != null && ((ServerLevel) level()).getEntity(owner) instanceof LivingEntity boss && boss.isAlive() ? boss : null;
    }

    private static boolean isFighting(LivingEntity boss) {
        if (!(boss instanceof net.minecraft.world.entity.Mob mob) || mob.getTarget() == null || !mob.getTarget().isAlive()) return false;
        if (boss instanceof Medusa medusa) return medusa.action() != Medusa.Action.RISE;
        if (boss instanceof Chloris chloris) return chloris.isAwake() && chloris.action() != Chloris.Action.RISE && chloris.action() != Chloris.Action.REBIRTH;
        return boss instanceof DawnPriest priest && canPrayTo(priest);
    }

    private static boolean canPrayTo(DawnPriest priest) {
        return (priest.phase() == DawnPriest.Phase.LAW || priest.phase() == DawnPriest.Phase.PURGE) && (priest.skill() == null || !priest.skill().isGenesis());
    }

    /** 한 번에 한 사람씩 위험해진다. */
    private void endanger(LivingEntity boss) {
        if (family().stream().anyMatch(Hostage::isInPeril)) return;
        if (boss instanceof DawnPriest priest) {
            Follower guard = priest.guardOf(this);
            if (guard == null || !guard.isCalm() || guard.distanceToSqr(this) > GUARD_NEAR * GUARD_NEAR) return;
        }
        forced = false;
        switch (captor()) {
            case MEDUSA -> {
                start(State.CRACKING);
                playSound(ModSounds.STATUE_CHIP, 1.5F, 0.6F);
                tell("cracking");
            }
            case CHLORIS -> {
                start(State.OPENING);
                playSound(ModSounds.CHLORIS_BLOOM, 1.2F, 1.3F);
            }
            case DAWN -> {
                start(State.PRAYING);
                playSound(ModSounds.DAWN_CHOIR, 1.5F, 1.1F);
                tell("praying");
            }
        }
    }

    /** 시험용. 기다리지 않고 바로 위험해진다. */
    void hurry() {
        wait = 0;
        forced = true;
    }

    /** 눈앞에서 잡히는 중. 다 되면 처음부터 잡혀 있던 사람과 같아진다. */
    private void seize(int age) {
        if (captor() == Captor.MEDUSA) {
            if (age == STONE_FROM) playSound(ModSounds.GAZE, 1.2F, 1.3F);
            if (age > STONE_FROM && age < STONE_TO && age % 6 == 0) dust(Blocks.STONE, 5);
            if (age == STONE_TO) {
                dust(Blocks.STONE, 40);
                playSound(ModSounds.STONE_BREAK, 1, 1.3F);
            }
        } else {
            if (age == 1 || age == SHUT_AT) petals(40);
            if (age == SHUT_AT) playSound(ModSounds.CHLORIS_HIDE, 1.2F, 1.3F);
        }
        if (age >= State.SEIZED.ticks) start(State.HELD);
    }

    /** 같은 보스에게 잡힌 다른 사람들 */
    private List<Hostage> family() {
        return level().getEntitiesOfClass(Hostage.class, getBoundingBox().inflate(FAMILY_RANGE), other -> other != this && other.isBound() && owner != null && owner.equals(other.owner));
    }

    private void tell(String message) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(TELL_RANGE))) hint(player, message);
    }

    private static void hint(Player player, String message) {
        player.displayClientMessage(Component.translatable("message.levelzombies.hostage." + message), true);
    }

    // ---- 메두사: 돌이 된 상인 ----

    private void crack(LivingEntity boss, int age) {
        if (age % 10 == 0) dust(Blocks.STONE, 4);
        if (age % 40 == 20) level().playSound(null, blockPosition(), ModSounds.HEARTBEAT, SoundSource.NEUTRAL, 1, 1 + 0.5F * age / State.CRACKING.ticks);
        if (age < State.CRACKING.ticks) return;
        dust(Blocks.STONE, 60);
        playSound(ModSounds.STONE_BREAK, 1.5F, 0.8F);
        StoneSoldier.hatch(this, ((Medusa) boss).getTarget(), kept);
        discard();
    }

    private void mine(Player player) {
        ItemStack tool = player.getMainHandItem();
        long now = level().getGameTime();
        if (state() == State.HELD) {
            clink(player);
            hint(player, "medusa.held");
        } else if (!tool.canPerformAction(ToolActions.PICKAXE_DIG)) {
            clink(player);
            player.displayClientMessage(Component.translatable("levelzombies.statue.need_pickaxe"), true);
        } else if (now - minedAt < CAREFUL_TICKS) {
            clink(player);
            player.displayClientMessage(Component.translatable("levelzombies.statue.careful"), true);
        } else {
            minedAt = now;
            tool.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            entityData.set(HITS, hits() + 1);
            playSound(ModSounds.STATUE_CHIP, 1.2F, 0.9F + 0.1F * hits());
            dust(Blocks.STONE, 20);
            if (hits() >= HITS_NEEDED) free(player);
        }
    }

    private void clink(Player player) {
        level().playSound(null, blockPosition(), ModSounds.STATUE_CLINK, SoundSource.NEUTRAL, 1, 1);
    }

    // ---- 클로리스: 꽃 인형 ----

    /** 향기에 끌려온 주민이 다가와 향기를 맡으면 꽃잎으로 감싼다. */
    private void lure(int age) {
        AbstractVillager guest = Hostages.meet(this, LURE_RANGE);
        entityData.set(GUEST, guest == null ? -1 : guest.getId());
        if (age >= State.LURE.ticks) {
            pluck();
        } else if (guest != null && age > 20) {
            boolean near = guest.position().subtract(position()).horizontalDistance() < LURE_NEAR;
            if (age % 5 == 0) Hostages.call(guest, near ? guest.position() : position());
            guest.getLookControl().setLookAt(this);
            sniffed = near ? sniffed + 1 : 0;
            if (sniffed < SNIFF_TICKS || !take(guest)) return;
            entityData.set(GUEST, -1);
            start(State.SEIZED);
            playSound(ModSounds.CHLORIS_BLOOM, 1.2F, 1.4F);
        }
    }

    /** 아무도 가두지 못하고 진다. */
    private void pluck() {
        petals(16);
        playSound(ModSounds.PETAL_HIT, 1, 1);
        discard();
    }

    private void emerge() {
        start(State.DOLL);
        petals(40);
        playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.5F, 1.2F);
        tell("doll");
    }

    /** 클로리스 곁으로 걸어가 치료한다. */
    private void dance(Chloris chloris, int age) {
        double far = distanceTo(chloris);
        if (age % 10 == 0 && age >= STEP_OUT) {
            if (far > DOLL_NEAR) getNavigation().moveTo(chloris, 1);
            else getNavigation().stop();
        }
        face(chloris.position());
        if (age >= HEAL_FROM && age % 20 == 0 && far < HEAL_RANGE && canHeal(chloris)) chloris.heal(DOLL_HEAL);
        if (age < State.DOLL.ticks) return;
        getNavigation().stop();
        petals(20);
        playSound(ModSounds.CHLORIS_PETAL_TEAR, 1, 0.6F);
        start(State.WILTED);
    }

    public static boolean canHeal(Chloris chloris) {
        return chloris.isAlive() && chloris.isAwake() && chloris.action() != Chloris.Action.RISE && chloris.action() != Chloris.Action.REBIRTH;
    }

    // ---- 여명 교단: 두건을 쓴 상인 ----

    private void pray(DawnPriest priest, int age) {
        if (!canPrayTo(priest) || priest.guardOf(this) == null) {
            wait = CALMED_WAIT;
            start(State.HELD);
        } else if (age >= State.PRAYING.ticks) {
            start(State.SPENT);
            priest.empower();
            tell("empowered");
        } else if (age % 60 == 59) playSound(ModSounds.DAWN_CHOIR, 1, 1.1F + 0.3F * age / State.PRAYING.ticks);
    }

    // ---- 풀려나기 ----

    /** by가 구했다. 보스가 쓰러져 저절로 풀려났으면 null */
    public void free(@Nullable LivingEntity by) {
        if (level().isClientSide || !isBound()) return;
        rescuer = by != null ? by : level().getNearestPlayer(this, TELL_RANGE);
        // 보스가 쓰러져 저절로 풀려난 사람은 구한 수에 넣지 않는다.
        if (by != null) family().forEach(other -> other.rescued++);
        if (by instanceof ServerPlayer player) ChildActions.rescued(player);
        getNavigation().stop();
        start(State.FREED);
        switch (captor()) {
            case MEDUSA -> {
                dust(Blocks.STONE, 60);
                playSound(ModSounds.STATUE_FREE, 1.2F, 1);
            }
            case CHLORIS -> {
                petals(50);
                playSound(ModSounds.CHLORIS_PETAL_TEAR, 1.6F, 1);
            }
            case DAWN -> {
                spray(ParticleTypes.END_ROD, 30);
                playSound(ModSounds.DAWN_CONFESS, 1.5F, 1.2F);
            }
        }
    }

    /** 정신을 차린 뒤 인사하고 선물을 준다. 주민은 제 삶으로 돌아가고 상인은 보스에게서 달아난다. */
    private void depart(State state, int age) {
        if (state == State.WILTED) {
            if (age >= state.ticks) goHome();
            return;
        }
        if (state == State.FREED) {
            if (age >= 30 && rescuer != null) face(rescuer.position());
            if (age == 40) say(SoundEvents.WANDERING_TRADER_YES);
            if (age == THROW_AT) giveGifts();
            if (age >= state.ticks) goHome();
            return;
        }
        if (age % 10 == 1) {
            LivingEntity boss = boss();
            Vec3 way = boss == null ? Vec3.directionFromRotation(0, getYRot() + 180) : position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            // 막힌 쪽이면 조금씩 비켜 간다.
            Vec3 to = position().add(way.yRot(age * 0.12F).scale(9));
            getNavigation().moveTo(to.x, to.y, to.z, 1.7);
        }
        if (age >= state.ticks) vanish();
    }

    private void goHome() {
        if (kept != null) finish();
        else start(State.LEAVING);
    }

    private void giveGifts() {
        say(SoundEvents.WANDERING_TRADER_TRADE);
        Vec3 from = position().add(0, 1.5, 0);
        Vec3 to = rescuer != null && rescuer.level() == level() && rescuer.distanceToSqr(this) < 144 ? rescuer.position() : position().add(Vec3.directionFromRotation(0, getYRot()).scale(2));
        Vec3 way = to.subtract(from).multiply(1, 0, 1).scale(0.075);
        for (ItemStack gift : Hostages.gifts(rescued)) {
            ItemEntity item = new ItemEntity(level(), from.x, from.y, from.z, gift, way.x + (random.nextDouble() - 0.5) * 0.08, 0.28, way.z + (random.nextDouble() - 0.5) * 0.08);
            item.setPickUpDelay(15);
            level().addFreshEntity(item);
        }
    }

    private void say(SoundEvent sound) {
        playSound(sound, 1, 1);
    }

    private void vanish() {
        spray(ParticleTypes.POOF, 12);
        discard();
    }

    private void face(Vec3 place) {
        Vec3 gap = place.subtract(position());
        if (gap.horizontalDistanceSqr() < 0.01) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-gap.x, gap.z)), 14));
        yHeadRot = getYRot();
    }

    private void dust(Block block, int count) {
        spray(new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), count);
    }

    private void petals(int count) {
        dust(Blocks.PINK_TULIP, count);
    }

    private void spray(ParticleOptions kind, int count) {
        ((ServerLevel) level()).sendParticles(kind, getX(), getY(0.5), getZ(), count, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, 0.05);
    }

    // ---- 손대기 ----

    /** 왼쪽 클릭. 상인은 다치지 않는다. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!level().isClientSide && attacker instanceof Player player) touch(player, true);
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isBound() && state() != State.LURE) return InteractionResult.PASS;
        if (!level().isClientSide) touch(player, false);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void touch(Player player, boolean hit) {
        switch (state()) {
            case HELD -> {
                if (isStatue() && hit) mine(player);
                else hint(player, captor().id() + ".held");
            }
            case CRACKING -> {
                if (hit) mine(player);
                else hint(player, "cracking");
            }
            case LURE -> pluck();
            case DOLL -> free(player);
            case PRAYING -> hint(player, "praying");
            default -> {
            }
        }
    }

    /** 화살로도 꽃을 떨어뜨릴 수 있다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (Harm.isAbsolute(source)) return super.hurt(source, amount);
        if (!level().isClientSide && state() == State.DOLL && source.getEntity() instanceof Player player) free(player);
        return false;
    }

    /** 명령어로 없애도 데려온 주민은 잃지 않는다. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide || kept == null) return;
        Hostages.restore((ServerLevel) level(), kept, Chapel.covers(level(), blockPosition()) ? null : position());
        kept = null;
    }

    // ---- 잡힌 몸답게 ----

    /** 걸을 때가 아니면 꼼짝하지 않는다. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || state() != State.DOLL && state() != State.FOLLOWING && state() != State.LEAVING;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = Mth.approachDegrees(yBodyRot, yHeadRot, 14);
            }
        };
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive() && isSolid();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    /** 꽃봉오리의 뿌리와 날아가는 두건까지 */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Captor", captor().name());
        tag.putString("State", state().name());
        tag.putInt("Age", age());
        tag.putInt("Slot", slot());
        tag.putInt("Hits", hits());
        tag.putInt("Wait", wait);
        tag.putInt("Rescued", rescued);
        if (owner != null) tag.putUUID("Owner", owner);
        if (kept != null) tag.put("Kept", kept);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Captor captor : Captor.values()) if (captor.name().equals(tag.getString("Captor"))) entityData.set(CAPTOR, captor.ordinal());
        for (State state : State.values()) if (state.name().equals(tag.getString("State"))) start(state);
        stateStart = tickCount - tag.getInt("Age");
        entityData.set(SINCE, (int) level().getGameTime() - tag.getInt("Age"));
        entityData.set(SLOT, Mth.clamp(tag.getInt("Slot"), 0, Hostages.COUNT - 1));
        entityData.set(HITS, tag.getInt("Hits"));
        wait = tag.getInt("Wait");
        rescued = tag.getInt("Rescued");
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        keep(tag.contains("Kept") ? tag.getCompound("Kept") : null);
        refreshDimensions();
        setPersistenceRequired();
    }
}
