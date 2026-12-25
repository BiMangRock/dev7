package levelzombies.mob;

import levelzombies.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 클로리스 하드. 식물이 걸어 다니고, 씨앗이 두 색으로 섞이고, 꽃봉오리 안에서 회복하고, 만개가 두 번 핀다.
 * 체력이 0이 되면 시든 클로리스로 한 번 다시 일어나 식물의 생명력을 빨아들인다.
 */
public class HardChloris extends Chloris {
    private static final EntityDataAccessor<Boolean> WITHERED = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.BOOLEAN);

    private static final double MAX_HEALTH = 480;
    private static final double ATTACK = 10;
    private static final int XP = 300;
    private static final float PETAL_HEALTH = 12;
    private static final float MIXED_CHANCE = 0.35F;
    /** 꽃잎 다섯 장이 다 있을 때 0.5초마다 회복하는 양 */
    private static final float GUARD_HEAL = 6;
    /** 첫 만개에서 3초 뒤 */
    private static final int SECOND_RAISE_AT = 80;
    private static final int SECOND_RAISE_SEEDS = 4;
    /** 꽃으로 오그라든 뒤 검게 바뀌는 때 */
    public static final int WITHER_AT = 60;
    /** 시든 뒤의 최대 체력은 처음의 이만큼이다. */
    private static final double WITHERED_HEALTH = 0.5;
    private static final double WITHERED_ATTACK = 1.2;
    private static final double WITHERED_SPEED = 0.31;
    private static final int DRAIN_COOLDOWN = 400;
    private static final int DRAIN_PLANTS = 3;
    private static final int DRAIN_FROM = 15;
    private static final int DRAIN_TO = 55;
    private static final double DRAIN_RANGE = 24;
    private static final float DRAIN_HEAL = 10;
    private static final double SPLIT_NEAR = 4;
    private static final double SPLIT_FAR = 8;

    private int drainCooldown;
    private Powder lastPowder = Powder.SLEEP;

    public HardChloris(EntityType<? extends HardChloris> type, Level level) {
        super(type, level);
        xpReward = XP;
        bossBar.setColor(BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder attributes() {
        return Chloris.attributes().add(Attributes.MAX_HEALTH, MAX_HEALTH).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, ATTACK)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(WITHERED, false);
    }

    @Override
    double baseHealth() {
        return MAX_HEALTH;
    }

    @Override
    double baseAttack() {
        return ATTACK;
    }

    @Override
    int baseXp() {
        return XP;
    }

    @Override
    float petalHealth() {
        return PETAL_HEALTH;
    }

    /** 심어서 불러낸 클로리스는 멀어져도 사라지지 않는다. */
    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    void prepare(ChlorisSeed seed) {
        seed.harden(random.nextFloat() < MIXED_CHANCE);
    }

    // ---- 이지와 달라지는 동작 ----

    @Override
    protected void customServerAiStep() {
        drainCooldown--;
        super.customServerAiStep();
        if (isWithered() && tickCount % 4 == 0) {
            ((ServerLevel) level).sendParticles(ParticleTypes.ASH, getX(), getY(0.4), getZ(), 6, 1.2, 0.6, 1.2, 0);
        }
    }

    @Override
    void act(Action action, int age) {
        super.act(action, age);
        if (action() != action) return;
        switch (action) {
            case GUARD -> {
                if (age % 10 == 0) healInBud();
            }
            case RAISE -> {
                if (age == SECOND_RAISE_AT) raiseAgain();
            }
            case RISE -> {
                if (age == WITHER_AT) witherAway();
                if (age > WITHER_AT) setHealth(getHealth() + getMaxHealth() / (Action.RISE.ticks - WITHER_AT - 2));
            }
            case DRAIN -> {
                if (age >= DRAIN_FROM && age <= DRAIN_TO && age % 5 == 0) drainOne();
            }
            default -> {
            }
        }
    }

    /** 남은 꽃잎이 많을수록 많이 회복한다. */
    private void healInBud() {
        int petals = 0;
        for (int i = 0; i < PETALS; i++) if (!isTorn(i)) petals++;
        heal(GUARD_HEAL * petals / PETALS);
        ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.8), getZ(), 2 * petals, 0.8, 0.8, 0.8, 0);
    }

    /** 3초 뒤 새 씨앗을 뿌리며 한 번 더 피어난다. */
    private void raiseAgain() {
        float turn = random.nextFloat() * 360;
        for (int i = 0; i < SECOND_RAISE_SEEDS; i++) {
            dropSeed(position().add(Vec3.directionFromRotation(0, turn + 360F * i / SECOND_RAISE_SEEDS).scale(3 + random.nextInt(3))));
        }
        wakeAllSeeds();
    }

    @Override
    void choose(LivingEntity target) {
        if (isWithered() && drainCooldown <= 0 && getHealth() < getMaxHealth() * 0.9F && drainable().size() >= DRAIN_PLANTS) {
            drainCooldown = DRAIN_COOLDOWN;
            start(Action.DRAIN);
            playSound(ModSounds.CHLORIS_RAISE, 2, 0.6F);
            return;
        }
        super.choose(target);
    }

    // ---- 꽃가루 ----

    /** 같은 가루를 이어서 던지지 않는다. 나는 동안에는 환각가루를 쓰지 않는다. */
    @Override
    Powder pickPowder() {
        List<Powder> choices = new ArrayList<>(List.of(Powder.values()));
        choices.remove(lastPowder);
        if (isFlying() || !mirages().isEmpty()) choices.remove(Powder.MIRAGE);
        lastPowder = choices.get(random.nextInt(choices.size()));
        return lastPowder;
    }

    private List<ChlorisMirage> mirages() {
        return level.getEntitiesOfClass(ChlorisMirage.class, getBoundingBox().inflate(48), mirage -> mirage.isOf(this));
    }

    /** 상대 둘레의 세 자리에 진짜와 가짜 둘이 섞여 선다. */
    void split(LivingEntity victim) {
        Action action = action();
        if (isFlying() || action == Action.RISE || action == Action.HIDE || action == Action.DISGUISE || !mirages().isEmpty()) return;
        Vec3 gap = position().subtract(victim.position()).multiply(1, 0, 1);
        double radius = Mth.clamp(gap.length(), SPLIT_NEAR, SPLIT_FAR);
        float angle = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Vec3 place = groundBelow(victim.position().add(Vec3.directionFromRotation(0, angle + 120 * i).scale(radius)).add(0, 2, 0));
            if (place != null && level.noCollision(this, getBoundingBox().move(place.subtract(position())))) places.add(place);
        }
        if (places.isEmpty()) places.add(position());
        Collections.shuffle(places, random);
        burstOfPetals(40);
        Vec3 own = places.remove(0);
        teleportTo(own.x, own.y, own.z);
        faceTo(victim);
        burstOfPetals(40);
        for (Vec3 place : places) {
            ChlorisMirage mirage = ModMobs.CHLORIS_MIRAGE.get().create(level);
            if (mirage == null) return;
            mirage.moveTo(place.x, place.y, place.z, getYRot(), 0);
            mirage.copy(this);
            mirage.faceTo(victim);
            level.addFreshEntity(mirage);
            mirage.burstOfPetals(40);
        }
    }

    // ---- 시든 클로리스 ----

    @Override
    public boolean isWithered() {
        return entityData.get(WITHERED);
    }

    void setWithered(boolean withered) {
        entityData.set(WITHERED, withered);
    }

    /** 시든 몸으로는 날지 못한다. */
    @Override
    boolean canFly() {
        return super.canFly() && !isWithered();
    }

    /** 처음 쓰러질 때는 죽지 않고 꽃으로 오그라든다. */
    @Override
    public void die(DamageSource source) {
        if (level.isClientSide || isWithered() || source.isBypassInvul()) {
            super.die(source);
            return;
        }
        setHealth(1);
        removeAllEffects();
        clearFire();
        land();
        mirages().forEach(ChlorisMirage::vanish);
        start(Action.RISE);
    }

    /** 검게 시든 채 다시 피어난다. */
    private void witherAway() {
        setWithered(true);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(getAttribute(Attributes.MAX_HEALTH).getBaseValue() * WITHERED_HEALTH);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() * WITHERED_ATTACK);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(WITHERED_SPEED);
        showWithered();
        playSound(ModSounds.CHLORIS_BLOOM, 2, 0.6F);
        ((ServerLevel) level).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.4), getZ(), 50, 1.2, 0.6, 1.2, 0.02);
    }

    private void showWithered() {
        bossBar.setName(getDisplayName());
        bossBar.setColor(BossEvent.BossBarColor.PURPLE);
    }

    private List<ChlorisSeed> drainable() {
        return seeds().stream().filter(seed -> seed.distanceToSqr(this) < DRAIN_RANGE * DRAIN_RANGE).toList();
    }

    /** 가까운 식물부터 하나씩 시들게 하고 그 생명력으로 회복한다. */
    private void drainOne() {
        drainable().stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(seed -> {
            seed.flowTo(this);
            seed.wither();
            heal(DRAIN_HEAL);
            playSound(ModSounds.SUNFLOWER_HEAL, 1.2F, 0.6F);
        });
    }

    @Override
    protected Component getTypeName() {
        return isWithered() ? new TranslatableComponent("entity.levelzombies.chloris_withered") : super.getTypeName();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isWithered() ? 0.75F : 1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Withered", isWithered());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWithered(tag.getBoolean("Withered"));
        if (isWithered()) showWithered();
    }

    @Override
    public void readyAll() {
        super.readyAll();
        drainCooldown = 0;
    }
}
