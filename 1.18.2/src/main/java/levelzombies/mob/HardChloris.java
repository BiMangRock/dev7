package levelzombies.mob;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 클로리스 하드. 식물이 걸어 다니고, 씨앗이 두 색으로 섞이고, 꽃봉오리 안에서 회복하고, 만개가 두 번 핀다.
 * 꽃잎 드레스를 두르면 날아오는 것을 튕겨 내고, 꽃봉오리를 못 뜯으면 뿌리가 사방으로 퍼진다.
 * 체력이 0이 되면 시든 클로리스로 한 번 다시 일어나 {@link WitheredSkills}를 쓰고, 체력이 10%가 되면 각성해 {@link AshenSkills}를 쓴다.
 */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public class HardChloris extends Chloris {
    private static final EntityDataAccessor<Boolean> WITHERED = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.BOOLEAN);
    /** 꽃잎 드레스를 두르고 있는가 */
    private static final EntityDataAccessor<Boolean> GOWNED = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.BOOLEAN);
    /** 드레스가 지금까지 돈 바퀴 수 */
    private static final EntityDataAccessor<Integer> TWIRLS = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> ASHEN = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.BOOLEAN);
    /** 검은 해바라기가 띄운 검은 해의 수 */
    /** 둘레를 도는 나비의 수. 다 모이면 다음 한 대를 피한다. */
    private static final EntityDataAccessor<Integer> MOTHS = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SUNS = SynchedEntityData.defineId(HardChloris.class, EntityDataSerializers.INT);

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
    /** 체력이 이만큼 남으면 각성하고, 이만큼까지 다시 찬다. */
    private static final float REBIRTH_HEALTH = 0.1F;
    static final float REBORN_HEALTH = 0.4F;
    public static final int MAX_SUNS = 3;
    private static final int SUN_TICKS = 400;
    private static final float SUN_POWER = 0.12F;
    private static final double WITHERED_ATTACK = 1.2;
    private static final double WITHERED_SPEED = 0.31;
    private static final double FLIGHT_GAP = 2.4;
    private static final int PRICK_EVERY = 20;
    private static final float BUD_THORNS = 2;
    private static final double DIVE_SPEED = 0.35;
    private static final double SPLIT_NEAR = 4;
    private static final double SPLIT_FAR = 8;

    private static final double RING_RANGE = 7;
    private static final double RING_FROM = 1.9;
    private static final double RING_BAND = 0.9;
    private static final float RING_DAMAGE = 9;

    private static final int GOWN_TICKS = 160;
    private static final int GOWN_COOLDOWN = 600;
    /** 싸움을 시작하고 처음 두르기까지 */
    private static final int GOWN_FIRST = 200;
    /** 많이 맞아도 벗은 뒤 이만큼은 지나야 다시 두른다. */
    private static final int GOWN_LEAST = 240;
    /** 상대가 한 번 다칠 때마다 줄어드는 재사용 시간 */
    private static final int GOWN_HASTE = 40;
    private static final double GOWN_RANGE = 28;
    private static final double BACK_SPEED = 1.6;

    public static final int MAX_MOTHS = 6;
    /** 나비 한 마리가 모이는 틱 */
    private static final int MOTH_EVERY = 40;
    /** 맞은 자리에서 옮겨 갈 자리까지의 거리 */
    private static final double SHIFT_NEAR = 6;
    private static final double SHIFT_FAR = 10;
    private static final int SHIFT_TRIES = 12;
    /** 쓰러진 뒤 보상이 나오는 틱과 가까운 사람에게 주는 거리 */
    private static final int LAST_GIFT = (int) (ChlorisCue.LAST_SIT * 20);
    public static final double GIFT_RANGE = 24;

    /** 드레스를 타고 돌고 있는, 곧 돌아갈 것 */
    private record Caught(int at, @Nullable Entity shooter, float damage, @Nullable AbstractArrow arrow) {
    }

    private int gownLeft;
    private int gownCooldown = GOWN_FIRST;
    private int gownless = GOWN_LEAST;
    private final List<Caught> caught = new ArrayList<>();
    /** 한 바퀴 돌기 시작한 tickCount와 드레스를 입거나 벗은 때. 서버와 화면 쪽이 따로 센다. */
    private int twirlStart = -1000;
    private int gownChanged = -1000;
    final WitheredSkills withered = new WitheredSkills(this);
    private final AshenSkills ashen = new AshenSkills(this);
    private int sunsUntil;
    private Vec3 shiftTo = Vec3.ZERO;
    /** 마지막 나비가 가져다줄 보상 */
    private final List<ItemStack> gifts = new ArrayList<>();
    /** 지금 밀려나지 않고 다치는 상대 */
    @Nullable
    private static LivingEntity sickened;
    /** 상대마다 마지막으로 가시에 찔린 때 */
    private final Map<Integer, Integer> pricked = new HashMap<>();
    private final Set<LivingEntity> struck = new HashSet<>();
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
        entityData.define(GOWNED, false);
        entityData.define(TWIRLS, 0);
        entityData.define(ASHEN, false);
        entityData.define(SUNS, 0);
        entityData.define(MOTHS, 0);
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
        if (isWithered() && !isAshen() && !(this instanceof ChlorisMirage) && getHealth() <= getMaxHealth() * REBIRTH_HEALTH && action() != Action.RISE && action() != Action.REBIRTH) crumble();
        super.customServerAiStep();
        if (isAshen()) {
            ashen.tick();
            if (suns() > 0 && tickCount > sunsUntil) entityData.set(SUNS, 0);
        } else withered.tick();
        // 꽃 숲에서 날거나 돌진한 자리에도 가시가 남아 자란다.
        if (isFlying() && flowers() > 0 && isAirborne() && action() != Action.TAKEOFF) withered.leaveThorn(FLIGHT_GAP);
        if (isAshen()) gatherMoths();
        else dress();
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
            case BURST -> {
                int row = age - ChlorisCue.RING_AT;
                if (row >= 0 && row % ChlorisCue.RING_GAP == 0 && row / ChlorisCue.RING_GAP < ChlorisCue.RING_ROWS) eruptRow(row / ChlorisCue.RING_GAP);
            }
            case RAISE -> {
                if (age == SECOND_RAISE_AT) raiseAgain();
            }
            case RISE -> {
                if (age == WITHER_AT) witherAway();
                if (age > WITHER_AT) setHealth(getHealth() + getMaxHealth() / (Action.RISE.ticks - WITHER_AT - 2));
            }
            case REBIRTH -> rebirth(age);
            case SHIFT -> {
                if (age == ChlorisCue.SHIFT_MOVE) land(shiftTo);
            }
            default -> {
                if (isAshen()) ashen.act(action, age);
                else withered.act(action, age);
            }
        }
    }

    /** 남은 꽃잎이 많을수록 많이 회복한다. */
    private void healInBud() {
        int petals = 0;
        for (int i = 0; i < petals(); i++) if (!isTorn(i)) petals++;
        heal(GUARD_HEAL * petals / petals());
        ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(0.8), getZ(), 2 * petals, 0.8, 0.8, 0.8, 0);
    }

    // ---- 사방으로 퍼지는 뿌리 ----

    @Override
    public double burstRange() {
        return RING_RANGE;
    }

    /** 가운데에서 몇 번째 줄에 솟는 꽃의 거리 */
    public static double ringRadius(int row) {
        return RING_FROM + (RING_RANGE - RING_FROM - 0.3) * row / (ChlorisCue.RING_ROWS - 1);
    }

    /** 꽃봉오리를 못 뜯으면 땅이 사방으로 갈라지고 안쪽부터 차례로 솟는다. */
    @Override
    void burst() {
        playSound(ModSounds.CHLORIS_BURST, 2, 1);
        playSound(ModSounds.CHLORIS_STOMP, 2, 0.8F);
        ChlorisCue.BURST.show(this);
        struck.clear();
        List<Vec3> places = new ArrayList<>();
        for (int line = 0; line < ChlorisCue.RING_LINES; line++) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot + 360F * line / ChlorisCue.RING_LINES);
            for (int row = 0; row < ChlorisCue.RING_ROWS; row++) {
                Vec3 place = groundBelow(position().add(way.scale(ringRadius(row))).add(0, 1, 0));
                if (place == null || Math.abs(place.y - getY()) > 2) break;
                places.add(place);
            }
        }
        if (!places.isEmpty()) ChlorisCue.RING.showFrom(this, places);
        for (ChlorisSeed seed : seeds()) if (seed.distanceToSqr(this) < RING_RANGE * RING_RANGE) seed.wake();
        scatterSeeds();
    }

    private void eruptRow(int row) {
        playSound(ModSounds.PATH_FLOWER_BURST, 1.8F, 0.7F + 0.08F * row);
        ruin(position(), ringRadius(row) + RING_BAND);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RING_RANGE + 1, 0.5, RING_RANGE + 1), this::isFoe)) {
            double away = victim.position().subtract(position()).horizontalDistance();
            if (away > ringRadius(row) + RING_BAND || row > 0 && away < ringRadius(row) - RING_BAND || victim.getY() > getY() + 2) continue;
            if (struck.add(victim) && victim.hurt(DamageSource.mobAttack(this), RING_DAMAGE)) toss(victim, new Vec3(0, 0.8, 0));
        }
    }

    // ---- 꽃잎 드레스 ----

    public boolean isGowned() {
        return entityData.get(GOWNED);
    }

    /** 드레스를 입거나 벗은 때 */
    public int gownChanged() {
        return gownChanged;
    }

    public int twirlStart() {
        return twirlStart;
    }

    void setGowned(boolean gowned) {
        if (gowned == isGowned()) return;
        entityData.set(GOWNED, gowned);
        if (gowned) ChlorisCue.GOWN.show(this);
    }

    void setTwirls(int twirls) {
        if (twirls == twirls()) return;
        entityData.set(TWIRLS, twirls);
        // 갓 생긴 가짜는 진짜가 예전에 돈 횟수를 이어받을 뿐이다.
        if (tickCount > 0) ChlorisCue.TWIRL.show(this);
    }

    int twirls() {
        return entityData.get(TWIRLS);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // 화면에 막 나타났을 때는 이미 입고 있던 것이다.
        int now = tickCount == 0 ? -1000 : tickCount;
        if (GOWNED.equals(key)) gownChanged = now;
        if (TWIRLS.equals(key)) twirlStart = now;
    }

    /** 꽃봉오리로 웅크리거나 날거나 쓰러져 있을 때는 두르지 않는다. */
    private boolean canWearGown() {
        return isAwake() && !isFlying() && switch (action()) {
            case BLOOM, GUARD, BURST, STAGGER, TIRED, DIZZY, WARP, RISE, DRAIN, CIRCLE, CHARGE, GUST, BURN, DANCE, REBIRTH, SCOURGE, EMBERS, WRAP, UNFOLD, FULL_BLOOM, DAZED, SHIFT, NIGHTMARE, FALLEN, MURDER, DIVE -> false;
            default -> true;
        };
    }

    @Override
    boolean canGuard() {
        return !isGowned();
    }

    private void dress() {
        for (Caught back : List.copyOf(caught)) {
            if (tickCount < back.at) continue;
            caught.remove(back);
            sendBack(back);
        }
        if (isGowned()) {
            if (--gownLeft > 0 && canWearGown()) return;
            setGowned(false);
            gownCooldown = GOWN_COOLDOWN;
            gownless = 0;
            return;
        }
        gownless++;
        if (getTarget() == null) return;
        gownCooldown--;
        // 가루와 식물의 독은 때린 이가 남지 않아서 1초에 한 번씩 따로 센다.
        if (tickCount % 20 == 0 && getTarget().hasEffect(MobEffects.POISON)) gownCooldown -= GOWN_HASTE;
        if (gownCooldown <= 0 && gownless >= GOWN_LEAST && canWearGown() && distanceToSqr(getTarget()) < GOWN_RANGE * GOWN_RANGE) wearGown();
    }

    public void wearGown() {
        gownLeft = GOWN_TICKS;
        setGowned(true);
        playSound(ModSounds.CHLORIS_FLOWERS, 1.8F, 1.2F);
    }

    public int gownCooldown() {
        return isGowned() ? 0 : gownCooldown;
    }

    /** 클로리스나 식물에게 다칠 때마다 드레스가 빨리 돌아온다. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || event.getEntity().level.isClientSide || !(event.getSource().getEntity() instanceof HardChloris chloris)) return;
        if (event.getEntityLiving() instanceof Player && !chloris.isGowned()) chloris.gownCooldown -= GOWN_HASTE;
    }

    /** 날아온 것은 치맛자락을 타고 한 바퀴 돈 뒤 쏜 쪽으로 돌아간다. */
    @Override
    boolean deflect(DamageSource source, float amount) {
        if (!isGowned() || !(source.getDirectEntity() instanceof Projectile shot)) return false;
        if (tickCount - twirlStart >= ChlorisCue.TWIRL_TICKS) {
            setTwirls(twirls() + 1);
            playSound(ModSounds.CHLORIS_SPIN, 1.6F, 1.2F);
        }
        playSound(ModSounds.BUD_DEFLECT, 1.4F, 1.2F);
        ChlorisCue.CATCH.showFrom(this, List.of(shot.position()));
        // 삼지창은 던진 사람의 것이라 그대로 떨어뜨리고, 돌아가는 것은 꽃잎이다.
        AbstractArrow arrow = shot instanceof AbstractArrow found && !(shot instanceof ThrownTrident) ? found : null;
        if (arrow != null) arrow.discard();
        caught.add(new Caught(tickCount + ChlorisCue.RIDE, source.getEntity(), amount / 2, arrow));
        return true;
    }

    private void sendBack(Caught back) {
        if (!(back.shooter instanceof LivingEntity shooter) || !shooter.isAlive() || shooter.level != level || shooter == this) return;
        Vec3 from = position().add(shooter.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2)).add(0, 1.4, 0);
        playSound(ModSounds.CHLORIS_THROW, 1.2F, 1.4F);
        AbstractArrow arrow = back.arrow == null ? null : (AbstractArrow) back.arrow.getType().create(level);
        if (arrow == null) {
            ChlorisFlower.sendBack(this, from, shooter, back.damage);
            return;
        }
        arrow.setPos(from);
        arrow.setOwner(this);
        arrow.pickup = back.arrow.pickup;
        arrow.setBaseDamage(back.damage / BACK_SPEED);
        Vec3 gap = shooter.position().add(0, shooter.getBbHeight() / 3, 0).subtract(from);
        arrow.shoot(gap.x, gap.y + gap.horizontalDistance() * 0.2, gap.z, (float) BACK_SPEED, 0);
        level.addFreshEntity(arrow);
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
        if (!isWithered() || !(isAshen() ? ashen.choose(target) : withered.choose(target))) super.choose(target);
    }

    @Override
    public void start(Action action) {
        super.start(action);
        if (isWithered() && action() == Action.STAGGER && !level.isClientSide) ChlorisCue.REST.show(this);
    }

    /** 시든 클로리스나 각성한 클로리스의 스킬을 쓴다. */
    @Override
    public void use(Action action, LivingEntity target) {
        start(action);
        if (isAshen()) ashen.prepare(action, target);
        else withered.prepare(action, target);
    }

    @Override
    boolean attackAloft(LivingEntity target) {
        return isWithered() && (isAshen() ? ashen.chooseRaging(target, true) : withered.chooseRaging(target, true)) || !isAshen() && super.attackAloft(target);
    }

    @Override
    boolean attackBelow(LivingEntity target) {
        return isWithered() && (isAshen() ? ashen.chooseRaging(target, false) : withered.chooseRaging(target, false)) || super.attackBelow(target);
    }

    @Override
    void settleDown() {
        super.settleDown();
        setGowned(false);
        mirages().forEach(ChlorisMirage::vanish);
    }

    /** 각성한 뒤에는 땅을 가르는 마른 채찍만 쓴다. */
    @Override
    boolean canWhip() {
        return !isAshen();
    }

    /** 시든 몸은 만개하지 않는다. */
    @Override
    boolean canRaise() {
        return !isWithered();
    }

    // ---- 꽃가루 ----

    /** 같은 가루를 이어서 던지지 않는다. 나는 동안에는 환각가루를 쓰지 않는다. */
    @Override
    Powder pickPowder() {
        List<Powder> choices = new ArrayList<>(List.of(Powder.values()));
        choices.remove(lastPowder);
        if (isFlying() || isAshen() || !mirages().isEmpty()) choices.remove(Powder.MIRAGE);
        // 졸다가 연달아 맞는 일이 없게 한다.
        if (isWithered()) choices.remove(Powder.SLEEP);
        lastPowder = choices.get(random.nextInt(choices.size()));
        return lastPowder;
    }

    List<ChlorisMirage> mirages() {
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
        playSound(ModSounds.MIRAGE_SPLIT, 2, 1);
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
        if (level.isClientSide || isAshen() || source.isBypassInvul()) {
            super.die(source);
            if (!level.isClientSide && isAshen()) {
                bossBar.setVisible(false);
                setDeltaMovement(Vec3.ZERO);
                LivingEntity winner = getKillCredit();
                ChlorisCue.LAST.showAt(this, position(), List.of(winner == null ? position().add(getLookAngle()) : winner.position()));
            }
            return;
        }
        setHealth(1);
        if (isWithered()) {
            crumble();
            return;
        }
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
        withered.begin();
        playSound(ModSounds.CHLORIS_WITHER, 2, 1);
        ((ServerLevel) level).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(0.4), getZ(), 50, 1.2, 0.6, 1.2, 0.02);
    }

    private void showWithered() {
        bossBar.setName(getDisplayName());
        bossBar.setColor(isAshen() ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE);
    }

    // ---- 각성 ----

    @Override
    public boolean isAshen() {
        return entityData.get(ASHEN);
    }

    void setAshen(boolean ashen) {
        entityData.set(ASHEN, ashen);
    }

    // ---- 나비 이동 ----

    /** 둘레를 도는 나비의 수 */
    public int moths() {
        return entityData.get(MOTHS);
    }

    private void gatherMoths() {
        if (moths() < MAX_MOTHS && action() != Action.SHIFT && tickCount % MOTH_EVERY == 0) entityData.set(MOTHS, moths() + 1);
    }

    void readyMoths() {
        entityData.set(MOTHS, MAX_MOTHS);
    }

    /** 나비가 다 모였으면 맞는 대신 흩어져 다른 자리로 옮긴다. 다른 스킬을 쓰는 중에는 그대로 맞는다. */
    private boolean slipsAway(DamageSource source) {
        if (!isAshen() || moths() < MAX_MOTHS || action() != Action.NONE || !(source.getEntity() instanceof LivingEntity attacker) || attacker instanceof Enemy) return false;
        Vec3 place = null;
        for (int i = 0; i < SHIFT_TRIES && place == null; i++) {
            Vec3 found = groundBelow(attacker.position().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(Mth.lerp(random.nextDouble(), SHIFT_NEAR, SHIFT_FAR))).add(0, 2, 0));
            if (found != null && Math.abs(found.y - getY()) < 4 && found.distanceToSqr(position()) > SHIFT_NEAR * SHIFT_NEAR && level.noCollision(this, getBoundingBox().move(found.subtract(position())))) place = found;
        }
        if (place == null) return false;
        entityData.set(MOTHS, 0);
        shiftTo = place;
        setDeltaMovement(Vec3.ZERO);
        start(Action.SHIFT);
        ChlorisCue.SHIFT.showAt(this, position(), List.of(place));
        playSound(ModSounds.MIRAGE_SPLIT, 2, 1.2F);
        return true;
    }

    private void land(Vec3 place) {
        teleportTo(place.x, place.y, place.z);
        if (getTarget() != null) faceTo(getTarget());
        playSound(ModSounds.CHLORIS_FLOWERS, 1.6F, 0.8F);
    }

    // ---- 쓰러질 때 ----

    /** 보상은 마지막 나비가 내려앉을 때 준다. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntityLiving() instanceof HardChloris chloris) || !chloris.isAshen()) return;
        event.getDrops().forEach(item -> chloris.gifts.add(item.getItem()));
        event.getDrops().clear();
    }

    /** 가까운 사람의 앞에 보상을 내려놓는다. 아무도 없으면 쓰러진 자리에 놓는다. */
    private void giveGifts() {
        Player player = level.getNearestPlayer(this, GIFT_RANGE);
        Vec3 place = player == null ? position().add(0, 0.5, 0) : player.position().add(player.getLookAngle().multiply(1, 0, 1).scale(0.6)).add(0, 1.2, 0);
        for (ItemStack gift : gifts) {
            ItemEntity item = new ItemEntity(level, place.x, place.y, place.z, gift);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        gifts.clear();
        playSound(ModSounds.CHLORIS_FLOWERS, 1.5F, 1.4F);
    }

    /** 각성한 몸은 천천히 나비로 흩어진다. */
    @Override
    protected void tickDeath() {
        if (!isAshen()) {
            super.tickDeath();
            return;
        }
        deathTime++;
        if (level.isClientSide) return;
        if (deathTime == LAST_GIFT) giveGifts();
        if (deathTime >= LAST_GIFT + 10) remove(RemovalReason.KILLED);
    }

    /** 보상을 주기 전에 사라지게 되면 그 자리에 남긴다. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level.isClientSide && reason.shouldDestroy() && !gifts.isEmpty()) giveGifts();
        super.remove(reason);
    }

    /** 재가 되어 무너진다. 식물도 함께 스러진다. */
    private void crumble() {
        removeAllEffects();
        clearFire();
        land();
        setGowned(false);
        caught.clear();
        mirages().forEach(ChlorisMirage::vanish);
        seeds().forEach(ChlorisSeed::wither);
        setDeltaMovement(Vec3.ZERO);
        start(Action.REBIRTH);
        ChlorisCue.REBIRTH.show(this);
    }

    /** 나비로 흩어져 하늘에 모였다가, 떨어지며 바싹 마른 몸으로 뭉친다. */
    private void rebirth(int age) {
        if (age < ChlorisCue.ASHES && age % 2 == 0) ((ServerLevel) level).sendParticles(ParticleTypes.ASH, getX(), getY(0.5), getZ(), 40, 0.6, 0.9, 0.6, 0);
        if (age == ChlorisCue.ASHES + 4) playSound(ModSounds.MIRAGE_SPLIT, 2, 0.7F);
        if (age == ChlorisCue.HUSK_OPEN) playSound(ModSounds.CHLORIS_BLOOM, 2, 0.7F);
        if (age < ChlorisCue.REBORN) return;
        if (age == ChlorisCue.REBORN) {
            setAshen(true);
            showWithered();
            ashen.begin();
            playSound(ModSounds.CHLORIS_BURST, 2, 0.7F);
        }
        float part = (age - ChlorisCue.REBORN) / (float) (Action.REBIRTH.ticks - ChlorisCue.REBORN - 1);
        setHealth(Math.max(getHealth(), getMaxHealth() * REBORN_HEALTH * part));
    }

    /** 몸이 나비로 흩어졌거나 꿈 밖에 있어서 맞지 않는가 */
    @Override
    public boolean isHidden() {
        int age = tickCount - actionStart();
        return super.isHidden() || switch (action()) {
            case REBIRTH -> age >= ChlorisCue.ASHES && age < ChlorisCue.HUSK_OPEN;
            case SHIFT -> age < ChlorisCue.SHIFT_BACK;
            case NIGHTMARE -> age >= ChlorisCue.DREAM_AT;
            default -> false;
        };
    }

    boolean isAlone() {
        return AshenSkills.isAlone(this);
    }

    /** 달리는 쪽으로 몸을 돌린다. */
    void turnAlong(Vec3 way) {
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        yBodyRot = yHeadRot = getYRot();
    }

    /** 맞은 쪽이 밀려나지 않게 다치게 한다. 가까이 있는 동안 계속 다치는 것에 쓴다. */
    boolean sicken(LivingEntity victim, DamageSource source, float amount) {
        sickened = victim;
        boolean hurt = victim.hurt(source, amount);
        sickened = null;
        return hurt;
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntityLiving() == sickened) event.setCanceled(true);
    }

    /** 떠 있는 검은 해. 하나마다 모든 공격이 세진다. */
    public int suns() {
        return entityData.get(SUNS);
    }

    void raiseSun() {
        entityData.set(SUNS, Math.min(MAX_SUNS, suns() + 1));
        sunsUntil = tickCount + SUN_TICKS;
    }

    /** 검은 해바라기가 쓰러지면 해도 진다. */
    void dropSuns() {
        entityData.set(SUNS, 0);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof HardChloris chloris && chloris.suns() > 0) event.setAmount(event.getAmount() * (1 + SUN_POWER * chloris.suns()));
    }

    /** 가시에 찔릴 차례인가. 가시가 겹쳐 있어도 1초에 한 번만 다친다. */
    boolean pricks(LivingEntity victim) {
        if (tickCount - pricked.getOrDefault(victim.getId(), -PRICK_EVERY) < PRICK_EVERY) return false;
        pricked.put(victim.getId(), tickCount);
        return true;
    }

    /** 돌진에 치인다. */
    void trample(LivingEntity victim, float damage, Vec3 way) {
        if (victim.hurt(DamageSource.mobAttack(this), damage)) toss(victim, way.scale(0.7).add(0, 0.35, 0));
    }

    /** 몸이 땅에서 조금 떠서 움직이는 스킬 */
    private boolean isHovering() {
        int age = tickCount - actionStart();
        return switch (action()) {
            case CIRCLE -> age >= ChlorisCue.CIRCLE_FROM && age < ChlorisCue.CIRCLE_TO;
            case CHARGE, DANCE, EMBERS -> true;
            case NIGHTMARE -> age < ChlorisCue.DREAM_AT;
            case BURN -> age >= ChlorisCue.BURN_AT;
            default -> false;
        };
    }

    @Override
    public boolean isAirborne() {
        return super.isAirborne() || isHovering();
    }

    @Override
    boolean spreadsWings() {
        return action() != Action.BURN && action() != Action.SHIFT && super.spreadsWings() || action() == Action.CIRCLE && tickCount - actionStart() < ChlorisCue.CIRCLE_TO
                || action() == Action.REBIRTH && tickCount - actionStart() >= ChlorisCue.REBORN && tickCount - actionStart() < Action.REBIRTH.ticks - 14;
    }

    /** 달리는 동안에만 숙인다. */
    @Override
    boolean isDiving() {
        return super.isDiving() || (action() == Action.CHARGE || action() == Action.DANCE || action() == Action.EMBERS) && position().subtract(xOld, yOld, zOld).horizontalDistance() > DIVE_SPEED;
    }

    /** 시든 꽃봉오리에는 가시가 돋아서, 가까이에서 때리면 찔린다. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level.isClientSide && !source.isBypassInvul()) {
            // 스스로 터뜨리며 지나가는 불씨에는 다치지 않는다.
            if (action() == Action.BURN && source.isExplosion()) return false;
            if (slipsAway(source)) return false;
            boolean thorns = source instanceof EntityDamageSource struck && struck.isThorns();
            if (isWithered() && !isAshen() && action() == Action.GUARD && !thorns && !source.isMagic() && source.getDirectEntity() instanceof LivingEntity attacker && !(attacker instanceof Enemy)) {
                attacker.hurt(DamageSource.thorns(this), BUD_THORNS);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected Component getTypeName() {
        if (isAshen()) return new TranslatableComponent("entity.levelzombies.chloris_ashen");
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
        tag.putBoolean("Ashen", isAshen());
        if (gifts.isEmpty()) return;
        ListTag list = new ListTag();
        gifts.forEach(gift -> list.add(gift.save(new CompoundTag())));
        tag.put("Gifts", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWithered(tag.getBoolean("Withered"));
        setAshen(tag.getBoolean("Ashen"));
        if (isWithered()) showWithered();
        gifts.clear();
        for (Tag gift : tag.getList("Gifts", Tag.TAG_COMPOUND)) gifts.add(ItemStack.of((CompoundTag) gift));
    }

    @Override
    public void readyAll() {
        super.readyAll();
        withered.ready();
        ashen.ready();
    }

    public void readyGown() {
        gownCooldown = 0;
        gownless = GOWN_LEAST;
    }
}
