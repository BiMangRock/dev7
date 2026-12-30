package levelzombies.relic;

import levelzombies.Harm;
import levelzombies.myth.Foes;
import levelzombies.myth.Revenant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/** 플레이어 편으로 싸우는 것: 왕관의 부하와 가면의 분신. 저장하지 않고, 주인이 없으면 사라진다. */
public abstract class Friend extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Friend.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final double FOLLOW_RANGE = 5;
    private static final double LOST_RANGE = 26;
    private static final int ANGER_TICKS = 100;

    protected Friend(EntityType<? extends Friend> type, Level level) {
        super(type, level);
        xpReward = 0;
        setMaxUpStep(1);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
    }

    public void setOwner(Player player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
    }

    @Nullable
    public Player owner() {
        return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null);
    }

    public boolean isOwnedBy(Entity entity) {
        return entityData.get(OWNER).filter(entity.getUUID()::equals).isPresent();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false, this::isPrey));
    }

    /** 주인에게서 이만큼 떨어진 적까지 쫓는다. */
    protected double guardRange() {
        return 18;
    }

    /** 다른 플레이어, 길들인 동물, 가만히 있는 엔더맨은 건드리지 않는다. */
    public boolean isPrey(LivingEntity entity) {
        Player player = owner();
        if (player == null || entity == player || entity instanceof Player || entity instanceof Friend || entity instanceof Revenant || !entity.isAlive()) return false;
        if (entity instanceof TamableAnimal pet && pet.isTame() || entity.distanceToSqr(player) > guardRange() * guardRange()) return false;
        if (entity == player.getLastHurtMob() && player.tickCount - player.getLastHurtMobTimestamp() < ANGER_TICKS) return true;
        if (entity instanceof NeutralMob neutral && !(neutral.getTarget() instanceof Player) && !(neutral.getTarget() instanceof Friend)) return false;
        return Foes.isFoe(player, entity);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return isPrey(target) && super.canAttack(target);
    }

    protected abstract void fight(LivingEntity target);

    /** 싸우지 않을 때도 매 틱 */
    protected abstract void support(Player owner);

    /** 사라질 때. 왜 사라졌는지는 상관없다. */
    protected abstract void leave();

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Player player = owner();
        if (player == null || !player.isAlive() || player.isSpectator()) {
            leave();
            return;
        }
        LivingEntity angry = player.getLastHurtMob();
        if (tickCount % 10 == 0 && angry != null && angry != getTarget() && player.tickCount - player.getLastHurtMobTimestamp() < 20 && isPrey(angry)) setTarget(angry);
        if (getTarget() != null && !isPrey(getTarget())) setTarget(null);
        setAggressive(getTarget() != null);
        support(player);
        if (isRemoved()) return;
        double far = distanceToSqr(player);
        if (far > LOST_RANGE * LOST_RANGE) comeBack(player);
        else if (getTarget() != null) fight(getTarget());
        else follow(player, far);
        if (getTarget() == null) getLookControl().setLookAt(player, 10, 20);
    }

    /** 싸우지 않을 때의 걸음. far는 주인까지 거리의 제곱 */
    protected void follow(Player player, double far) {
        if (far > FOLLOW_RANGE * FOLLOW_RANGE && tickCount % 10 == 0) getNavigation().moveTo(player, 1.25);
        else if (far <= 9) getNavigation().stop();
    }

    /** 뒤처지면 주인 곁으로 온다. 주인이 날고 있으면 내려올 때까지 기다린다. */
    protected void comeBack(Player player) {
        setTarget(null);
        if (tickCount % 10 != 0 || !player.onGround()) return;
        for (int i = 0; i < 8; i++) {
            Vec3 place = player.position().add((random.nextDouble() - 0.5) * 5, random.nextInt(2), (random.nextDouble() - 0.5) * 5);
            if (i == 7) place = player.position();
            else if (!level().noCollision(this, getDimensions(getPose()).makeBoundingBox(place))) continue;
            getNavigation().stop();
            moveTo(place.x, place.y, place.z, getYRot(), 0);
            fallDistance = 0;
            return;
        }
    }

    /** 잡으면 주인이 잡은 것으로 친다. */
    protected boolean strike(LivingEntity victim, float damage) {
        return strike(victim, damage, damageSources().mobAttack(this));
    }

    protected boolean strike(LivingEntity victim, float damage, DamageSource source) {
        if (!victim.isAlive()) return false;
        if (owner() != null) victim.setLastHurtByPlayer(owner());
        // 여럿이 함께 때려도 모두 들어가게 한다.
        victim.invulnerableTime = 0;
        return victim.hurt(source, damage);
    }

    /** 플레이어와 같은 편은 다치게 하지 못한다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player && !Harm.isAbsolute(source) || attacker instanceof Friend || attacker instanceof Revenant) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other instanceof Friend || other instanceof Revenant || isOwnedBy(other) || super.isAlliedTo(other);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** 주인을 저장하지 않으므로 불러온 것은 바로 사라진다. */
    @Override
    public boolean save(CompoundTag tag) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
