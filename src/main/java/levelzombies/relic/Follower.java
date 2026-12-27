package levelzombies.relic;

import levelzombies.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** [망자의 왕관]에서 나온 부하. 모습은 종류에 맞는 몹을 그대로 빌려 그린다. */
public final class Follower extends Friend {
    private static final EntityDataAccessor<Integer> BREED = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.INT);
    /** 크리퍼가 부풀고 있는가 */
    private static final EntityDataAccessor<Boolean> SWELLING = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.BOOLEAN);
    /** 터진 크리퍼가 다시 나올 때까지 보이지 않는다. */
    private static final EntityDataAccessor<Boolean> GONE = SynchedEntityData.defineId(Follower.class, EntityDataSerializers.BOOLEAN);
    private static final int REGEN_TICKS = 40;

    /** 담긴 몹의 번호. [감염]으로 잠깐 일어난 좀비면 null */
    @Nullable
    private UUID captive;
    /** 0보다 크면 이만큼 뒤에 사라진다. */
    private int ticksLeft;
    final FollowerSkills skills = new FollowerSkills(this);

    // ---- 화면 쪽에서만 쓴다 ----

    /** 이 부하의 모습을 대신 그릴 몹 */
    @Nullable
    public LivingEntity puppet;
    @Nullable
    public Breed puppetBreed;
    public int swell;
    public int swellBefore;
    /** 마지막으로 공격 동작을 시작한 틱 */
    public int actedAt = -1;

    public Follower(EntityType<? extends Follower> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BREED, 0);
        entityData.define(LEVEL, 1);
        entityData.define(SWELLING, false);
        entityData.define(GONE, false);
    }

    // ---- 부르기 ----

    /** side는 주인 앞의 왼쪽(0)부터 오른쪽(1)까지 */
    static void call(Player player, Captive captive, double side) {
        // 앞을 가리지 않게 양옆과 뒤에 선다.
        Vec3 place = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + 50 + 260 * (float) side).scale(2.5));
        Follower follower = add(player, captive.breed(), captive.level(), place);
        if (follower == null) return;
        follower.captive = captive.id();
        captive.setOut(follower.getUUID());
        RelicCue.CALLED.show(follower);
    }

    /** [감염] 잡은 적의 자리에서 잠깐 일어나는 좀비 */
    static void raise(Player player, int level, Vec3 place, int ticks) {
        Follower follower = add(player, Breed.ZOMBIE, level, place);
        if (follower == null) return;
        follower.ticksLeft = ticks;
        RelicCue.CALLED.show(follower);
    }

    @Nullable
    private static Follower add(Player player, Breed breed, int level, Vec3 place) {
        Follower follower = RelicItems.FOLLOWER.get().create(player.level);
        if (follower == null) return null;
        follower.setOwner(player);
        follower.entityData.set(BREED, breed.ordinal());
        follower.refreshDimensions();
        AABB room = follower.getDimensions(Pose.STANDING).makeBoundingBox(place);
        // 벽 속이나 내려앉은 곳이라면 주인의 자리에서 나온다.
        if (!player.level.noCollision(follower, room) || player.level.noCollision(follower, room.expandTowards(0, -1, 0))) place = player.position();
        follower.moveTo(place.x, place.y, place.z, player.getYRot(), 0);
        follower.yHeadRot = follower.yBodyRot = player.getYRot();
        follower.setLevel(level);
        follower.setHealth(follower.getMaxHealth());
        player.level.addFreshEntity(follower);
        return follower;
    }

    private void setLevel(int level) {
        entityData.set(LEVEL, level);
        Breed breed = breed();
        float before = getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(breed.health * (1 + 0.1 * (level - 1)));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(breed.speed);
        getAttribute(Attributes.ARMOR).setBaseValue(4 + level / 5 * 2);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(breed == Breed.LORD ? 1 : 0.2);
        heal(Math.max(0, getMaxHealth() - before));
    }

    public Breed breed() {
        return Breed.values()[entityData.get(BREED)];
    }

    public int level() {
        return entityData.get(LEVEL);
    }

    public boolean isSwelling() {
        return entityData.get(SWELLING);
    }

    void swell(boolean swelling) {
        entityData.set(SWELLING, swelling);
    }

    public boolean isGone() {
        return entityData.get(GONE);
    }

    void setGone(boolean gone) {
        entityData.set(GONE, gone);
        setInvisible(gone);
    }

    @Nullable
    UUID captive() {
        return captive;
    }

    /** which는 0부터 2까지. 1, 5, 10레벨에 하나씩 배운다. */
    boolean knows(int which) {
        return level() >= Breed.UNLOCKS[which];
    }

    /** 한 대의 세기. 받고 있는 강화까지 더한다. */
    float power() {
        return (float) breed().damage * (1 + 0.08F * (level() - 1)) * skills.boost();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BREED.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        Breed breed = breed();
        return EntityDimensions.scalable(breed.width, breed.height);
    }

    @Override
    public Component getName() {
        return hasCustomName() ? super.getName() : breed().title();
    }

    // ---- 움직임 ----

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide) return;
        swellBefore = swell;
        swell = isSwelling() ? Math.min(30, swell + 1) : Math.max(0, swell - 2);
    }

    @Override
    protected void fight(LivingEntity target) {
        skills.fight(target);
    }

    @Override
    protected void support(Player owner) {
        if (ticksLeft > 0 && --ticksLeft == 0) {
            leave();
            return;
        }
        if (captive != null && tickCount % 20 == 0 && Crown.findHome(owner, captive).isEmpty()) {
            // 왕관을 버리거나 상자에 넣으면 부하도 돌아간다.
            leave();
            return;
        }
        if (tickCount % REGEN_TICKS == 0 && tickCount - getLastHurtByMobTimestamp() > 100) heal(1);
        skills.support(owner);
    }

    @Override
    protected void leave() {
        if (isRemoved()) return;
        RelicCue.LEFT.showAt(this, position(), 0);
        discard();
    }

    @Override
    public boolean onClimbable() {
        return breed() == Breed.SPIDER && knows(2) && horizontalCollision || super.onClimbable();
    }

    @Override
    public boolean isPushable() {
        return !isGone() && super.isPushable();
    }

    @Override
    public boolean fireImmune() {
        return breed() == Breed.BLAZE || breed() == Breed.WITHER_SKELETON || super.fireImmune();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isGone() && !source.isBypassInvul()) return false;
        return super.hurt(source, amount * skills.guard(source));
    }

    // ---- 크기 ----

    void grow(Player player, Captive kept, float amount) {
        int grown = kept.addExperience(amount);
        if (grown == 0) return;
        int before = level();
        setLevel(kept.level());
        RelicCue.GROWN.show(this);
        playSound(ModSounds.LEVELUP_B, 0.8F, 1);
        for (int i = 0; i < Breed.UNLOCKS.length; i++) {
            if (before >= Breed.UNLOCKS[i] || level() < Breed.UNLOCKS[i]) continue;
            player.displayClientMessage(new TranslatableComponent("levelzombies.crown.learned", breed().title(), breed().ability(i)).withStyle(ChatFormatting.AQUA), false);
            return;
        }
        player.displayClientMessage(new TranslatableComponent("levelzombies.crown.grown", breed().title(), level()).withStyle(ChatFormatting.GREEN), true);
    }

    // ---- 쓰러지기 ----

    /** 없어지지 않고 왕관에서 쉰다. */
    @Override
    public void die(DamageSource source) {
        Player player = owner();
        if (!level.isClientSide && captive != null && player != null) {
            ItemStack home = Crown.findHome(player, captive);
            Captive kept = home.isEmpty() ? null : Crown.captive(home, captive);
            if (kept != null) {
                kept.setOut(null);
                kept.rest(level.getGameTime() + Crown.REST_TICKS);
                player.displayClientMessage(new TranslatableComponent("levelzombies.crown.fallen", breed().title(), Crown.REST_TICKS / 20).withStyle(ChatFormatting.YELLOW), true);
            }
        }
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (!level.isClientSide && ++deathTime >= 12) {
            RelicCue.LEFT.showAt(this, position(), 0);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (breed()) {
            case SKELETON -> SoundEvents.SKELETON_HURT;
            case SPIDER -> SoundEvents.SPIDER_HURT;
            case CREEPER -> SoundEvents.CREEPER_HURT;
            case ENDERMAN -> SoundEvents.ENDERMAN_HURT;
            case BLAZE -> SoundEvents.BLAZE_HURT;
            case WITHER_SKELETON -> SoundEvents.WITHER_SKELETON_HURT;
            case HORSEMAN -> SoundEvents.SKELETON_HORSE_HURT;
            case LORD -> ModSounds.LORD_HURT;
            default -> SoundEvents.ZOMBIE_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (breed()) {
            case SKELETON -> SoundEvents.SKELETON_DEATH;
            case SPIDER -> SoundEvents.SPIDER_DEATH;
            case CREEPER -> SoundEvents.CREEPER_DEATH;
            case ENDERMAN -> SoundEvents.ENDERMAN_DEATH;
            case BLAZE -> SoundEvents.BLAZE_DEATH;
            case WITHER_SKELETON -> SoundEvents.WITHER_SKELETON_DEATH;
            case LORD -> ModSounds.LORD_DEATH;
            default -> SoundEvents.ZOMBIE_DEATH;
        };
    }
}
