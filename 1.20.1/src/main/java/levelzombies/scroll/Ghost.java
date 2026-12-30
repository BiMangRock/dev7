package levelzombies.scroll;

import net.minecraft.core.registries.BuiltInRegistries;
import levelzombies.ModSounds;
import levelzombies.myth.Foes;
import levelzombies.relic.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;

/** 망령을 새긴 무기로 잡은 적이 잠깐 내 편이 된 유령. 살아 있을 때의 모습 그대로 푸르게 비친다. */
public final class Ghost extends Friend {
    private static final EntityDataAccessor<Integer> BODY = SynchedEntityData.defineId(Ghost.class, EntityDataSerializers.INT);
    private static final int ATTACK_TICKS = 20;
    private static final double MOST_HEALTH = 40;
    private static final double MOST_ATTACK = 10;
    private static final double COUNT_RANGE = 64;
    private static final double BURST_RANGE = 3;
    private static final float BURST_DAMAGE = 8;

    private int ticksLeft = 100;
    private boolean bursting;
    private int attackAt;
    /** 화면 쪽에서 대신 그리는 몹. 세계에는 없다. */
    @Nullable
    public LivingEntity puppet;

    public Ghost(EntityType<? extends Ghost> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    /** 자리가 다 찼으면 가장 오래된 유령이 자리를 내준다. */
    static void raise(Player owner, LivingEntity dead, Rune rune) {
        if (owner.isRemoved() || owner.level() != dead.level()) return;
        List<Ghost> all = of(owner);
        for (int i = 0; i <= all.size() - rune.ghosts(); i++) all.get(i).leave();
        Ghost ghost = ScrollItems.GHOST.get().create(owner.level());
        if (ghost == null) return;
        ghost.setOwner(owner);
        ghost.entityData.set(BODY, BuiltInRegistries.ENTITY_TYPE.getId(dead.getType()));
        ghost.refreshDimensions();
        ghost.ticksLeft = rune.ghostTicks();
        ghost.bursting = rune.isSpecial();
        ghost.moveTo(dead.getX(), dead.getY(), dead.getZ(), dead.getYRot(), 0);
        ghost.yHeadRot = ghost.yBodyRot = dead.yBodyRot;
        ghost.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Mth.clamp(dead.getMaxHealth(), 10, MOST_HEALTH));
        double attack = dead.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 3 : dead.getAttributeValue(Attributes.ATTACK_DAMAGE);
        ghost.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Mth.clamp(attack, 3, MOST_ATTACK));
        ghost.setHealth(ghost.getMaxHealth());
        owner.level().addFreshEntity(ghost);
        ScrollCue.GHOST.show(ghost, 0);
        ghost.playSound(ModSounds.REVENANT, 0.8F, 1.3F);
    }

    /** 그 사람의 유령을 오래된 순서로 */
    static List<Ghost> of(Player owner) {
        List<Ghost> all = owner.level().getEntitiesOfClass(Ghost.class, owner.getBoundingBox().inflate(COUNT_RANGE), ghost -> ghost.isAlive() && ghost.isOwnedBy(owner));
        all.sort(Comparator.comparingInt(ghost -> -ghost.tickCount));
        return all;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BODY, 0);
    }

    /** 살아 있을 때의 종류 */
    public EntityType<?> body() {
        return BuiltInRegistries.ENTITY_TYPE.byId(entityData.get(BODY));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BODY.equals(key)) {
            puppet = null;
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // 몸을 만드는 도중에는 아직 종류가 없다.
        return entityData.get(BODY) == 0 ? super.getDimensions(pose) : body().getDimensions();
    }

    @Override
    public void tick() {
        super.tick();
        // 몸에서 혼불이 피어올라 진짜 적과 헷갈리지 않는다.
        if (level().isClientSide && random.nextInt(4) == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
    }

    @Override
    protected void fight(LivingEntity target) {
        getLookControl().setLookAt(target, 30, 30);
        double reach = getBbWidth() / 2 + target.getBbWidth() / 2 + 1.4;
        if (distanceToSqr(target) > reach * reach) {
            if (tickCount % 5 == 0) getNavigation().moveTo(target, 1.2);
            return;
        }
        getNavigation().stop();
        if (tickCount < attackAt) return;
        attackAt = tickCount + ATTACK_TICKS;
        swing(InteractionHand.MAIN_HAND);
        if (owner() != null) target.setLastHurtByPlayer(owner());
        target.invulnerableTime = 0;
        target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    @Override
    protected void support(Player owner) {
        if (--ticksLeft <= 0) leave();
    }

    /** 10% 주문서의 유령은 사라질 때 폭발한다. */
    @Override
    protected void leave() {
        if (isRemoved()) return;
        Player player = owner();
        Vec3 place = position();
        if (bursting && player != null) {
            ScrollCue.GHOST_BURST.showAt(this, place, BURST_RANGE);
            playSound(ModSounds.LORD_SKULL_BURST, 0.8F, 1.2F);
            for (LivingEntity foe : ScrollPowers.near(player, Foes.middle(this), BURST_RANGE)) ScrollDamage.strike(player, Engraving.WRAITH, foe, BURST_DAMAGE);
        } else {
            ScrollCue.GHOST_LEFT.showAt(this, place, 0);
            playSound(ModSounds.REVENANT_LEAVE, 0.6F, 1.3F);
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) leave();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
