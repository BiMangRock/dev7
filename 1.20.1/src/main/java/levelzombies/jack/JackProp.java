package levelzombies.jack;

import levelzombies.ModSounds;
import levelzombies.ability.CrowdControl;
import levelzombies.mob.ModMobs;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import java.util.Set;

/** 잭이 던지거나 세우는 소품. 잭이 사라지면 함께 사라지고 월드에 저장되지 않는다. */
public class JackProp extends Entity {
    public enum Type {
        POTION(80, 0.4F, 0.4F), CARD(26, 0.5F, 0.5F),
        /** 상대에게 날아가 씌워지는 모자 */
        HAT(40, 0.6F, 0.6F), BOMB(26, 0.8F, 1), GIFT(900, 1, 1.2F), ROULETTE(100, 2, 4),
        /** 깨진 포션이 남긴 웅덩이 */
        PUDDLE(110, 2.4F, 0.1F),
        /** 불의 벽과 함께 밀려오는 고리 */
        HOOP(80, 3, 3.4F), MIRROR(310, 2.2F, 4.2F),
        /** 인형 줄을 쥔 장갑 */
        PUPPET(130, 1.6F, 2.6F),
        /** 바닥에 박힌 거대 잭의 용수철 목. 보이지 않는다. */
        NECK(64, 2, 2);

        public final int life;
        private final EntityDimensions size;

        Type(int life, float width, float height) {
            this.life = life;
            this.size = EntityDimensions.fixed(width, height);
        }

        private boolean canBeHit() {
            return this == MIRROR || this == PUPPET || this == NECK;
        }
    }

    public enum Potion {
        POISON(0x4C9A2A), SLOW(0x5CB8E8), HARM(0xD02828), WEAK(0x808894), HEAL(0xF48CBC);

        public final int color;

        Potion(int color) {
            this.color = color;
        }

        public String texture() {
            return "jack_potion_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** 룰렛에서 나오는 것. 판에 그려진 순서와 같다. */
    public enum Prize {
        BOMBS(40), HEAL(20), CHICKEN(25), GIFT(15);

        private final int chance;

        Prize(int chance) {
            this.chance = chance;
        }

        static Prize draw(RandomSource random) {
            int roll = random.nextInt(100);
            for (Prize prize : values()) if ((roll -= prize.chance) < 0) return prize;
            return BOMBS;
        }
    }

    /** 불의 벽의 반지름. 관객석 앞까지 닿는다. */
    public static final double WALL = 11.6;
    public static final double HOOP_SPEED = 0.32;
    private static final double GRAVITY = 0.05;
    private static final float POTION_DAMAGE = 2;
    private static final float HARM_DAMAGE = 7;
    private static final double SPLASH = 1.8;
    private static final double CARD_SPEED = 0.8;
    private static final float CARD_DAMAGE = 5;
    private static final float JOKER_DAMAGE = 9;
    private static final double JOKER_RANGE = 2.3;
    private static final float BOMB_DAMAGE = 9;
    private static final double BOMB_RANGE = 2.4;
    private static final int BOMB_FALL = 24;
    private static final double BOMB_HEIGHT = 13;
    private static final float HOOP_DAMAGE = 9;
    private static final double HOOP_GAP = 1.35;
    /** 고리가 바닥에서 떠 있는 높이. 뛰어야 지나간다. */
    public static final double HOOP_LIFT = 0.35;
    private static final int STRINGS = 3;

    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(JackProp.class, EntityDataSerializers.INT);
    /** 포션의 종류, 카드의 그림, 모자의 색, 룰렛의 결과처럼 종류마다 뜻이 다른 수 */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(JackProp.class, EntityDataSerializers.INT);
    /** 벽의 가운데가 고리에서 옆으로 떨어진 거리와 무대 가운데까지 남은 거리 */
    private static final EntityDataAccessor<Float> SIDE = SynchedEntityData.defineId(JackProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DEPTH = SynchedEntityData.defineId(JackProp.class, EntityDataSerializers.FLOAT);
    /** 인형 줄에 묶인 상대 */
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(JackProp.class, EntityDataSerializers.INT);

    @Nullable
    private Jack owner;
    @Nullable
    private LivingEntity prey;
    private Vec3 speed = Vec3.ZERO;
    private Vec3 goal = Vec3.ZERO;
    private boolean leavesPuddle;
    private int hitsLeft = STRINGS;
    private final Set<LivingEntity> touched = new HashSet<>();
    private int steps;
    private double toX;
    private double toY;
    private double toZ;

    public JackProp(EntityType<? extends JackProp> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    // ---- 만들기 ----

    private static JackProp place(Jack owner, Type type, int variant, Vec3 place, float yaw) {
        JackProp prop = new JackProp(ModMobs.JACK_PROP.get(), owner.level());
        prop.owner = owner;
        prop.entityData.set(TYPE, type.ordinal());
        prop.entityData.set(VARIANT, variant);
        prop.moveTo(place.x, place.y, place.z, yaw, 0);
        owner.level().addFreshEntity(prop);
        return prop;
    }

    /** ticks 뒤에 goal에 닿는 포물선으로 던진다. */
    static void potion(Jack owner, Potion kind, Vec3 goal, int ticks, boolean leavesPuddle) {
        Vec3 from = owner.position().add(owner.facing().scale(0.5)).add(0, 1.6, 0), gap = goal.subtract(from);
        JackProp potion = place(owner, Type.POTION, kind.ordinal(), from, owner.getRandom().nextFloat() * 360);
        potion.speed = new Vec3(gap.x / ticks, gap.y / ticks + GRAVITY * (ticks - 1) / 2, gap.z / ticks);
        potion.leavesPuddle = leavesPuddle;
    }

    /** 관객이 던져 주는 회복 포션 */
    static void gift(Jack owner, Vec3 from, Vec3 goal) {
        JackProp potion = place(owner, Type.POTION, Potion.HEAL.ordinal(), from, 0);
        Vec3 gap = goal.subtract(from);
        potion.speed = new Vec3(gap.x / 22, gap.y / 22 + GRAVITY * 21 / 2, gap.z / 22);
    }

    static void card(Jack owner, Vec3 from, Vec3 way, boolean joker) {
        JackProp card = place(owner, Type.CARD, joker ? 2 : owner.getRandom().nextInt(2), from, (float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        card.speed = way.scale(CARD_SPEED);
    }

    static void hat(Jack owner, LivingEntity prey, Jack.Tint tint) {
        place(owner, Type.HAT, tint.ordinal(), owner.position().add(0, 2, 0), 0).prey = prey;
    }

    static void bomb(Jack owner, Vec3 goal) {
        JackProp bomb = place(owner, Type.BOMB, 0, goal.add(0, BOMB_HEIGHT, 0), owner.getRandom().nextFloat() * 360);
        bomb.goal = goal;
    }

    static void gift(Jack owner, Vec3 goal) {
        place(owner, Type.GIFT, 0, goal.add(0, BOMB_HEIGHT, 0), owner.yBodyRot).goal = goal;
    }

    static void roulette(Jack owner, Vec3 place, float yaw, Prize prize) {
        place(owner, Type.ROULETTE, prize.ordinal(), place, yaw);
    }

    /** 방금 돌린 룰렛의 결과 */
    static Optional<Prize> prizeOf(Jack owner) {
        return owner.level().getEntitiesOfClass(JackProp.class, owner.getBoundingBox().inflate(6), prop -> prop.owner == owner && prop.type() == Type.ROULETTE)
                .stream().min(Comparator.comparingInt(prop -> prop.tickCount)).map(prop -> Prize.values()[prop.variant()]);
    }

    /** 무대 끝에서 끝까지 yaw 쪽으로 밀려가는 불의 벽 */
    static JackProp hoop(Jack owner, float yaw, double side) {
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        JackProp hoop = place(owner, Type.HOOP, owner.getRandom().nextBoolean() ? 1 : -1, owner.stage().subtract(way.scale(WALL)), yaw);
        hoop.goal = owner.stage();
        hoop.speed = way.scale(HOOP_SPEED);
        hoop.entityData.set(SIDE, (float) side);
        hoop.entityData.set(DEPTH, (float) -WALL);
        return hoop;
    }

    static JackProp mirror(Jack owner, Vec3 place, float yaw) {
        return place(owner, Type.MIRROR, 0, place, yaw);
    }

    /** 묶을 수 없는 상대면 null */
    @Nullable
    static JackProp puppet(Jack owner, LivingEntity prey) {
        if (!Tricks.tie(prey, owner.position(), Type.PUPPET.life)) return null;
        JackProp puppet = place(owner, Type.PUPPET, 0, prey.position().add(0, prey.getBbHeight() + 0.3, 0), owner.yBodyRot);
        puppet.prey = prey;
        puppet.entityData.set(HELD, prey.getId());
        return puppet;
    }

    static void neck(Jack owner, Vec3 place) {
        place(owner, Type.NECK, 0, place, 0);
    }

    // ---- 상태 ----

    public Type type() {
        return Type.values()[entityData.get(TYPE)];
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    /** 고리가 벽의 가운데에서 옆으로 떨어진 거리 */
    public float side() {
        return entityData.get(SIDE);
    }

    /** 벽이 무대 가운데를 지나온 거리. 다가오는 동안은 0보다 작다. */
    public float depth() {
        return entityData.get(DEPTH);
    }

    @Nullable
    public Entity held() {
        return level().getEntity(entityData.get(HELD));
    }

    @Nullable
    Jack owner() {
        return owner;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(TYPE, 0);
        entityData.define(VARIANT, 0);
        entityData.define(SIDE, 0F);
        entityData.define(DEPTH, 0F);
        entityData.define(HELD, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TYPE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return type().size;
    }

    // ---- 매 틱 ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (steps > 0) {
                setPos(getX() + (toX - getX()) / steps, getY() + (toY - getY()) / steps, getZ() + (toZ - getZ()) / steps);
                steps--;
            }
            return;
        }
        // 선물은 잭이 사라져도 남는다.
        if (type() != Type.GIFT && (owner == null || owner.isRemoved() || !owner.isAlive()) || tickCount > type().life) {
            if (type() == Type.CARD && variant() == 2 && owner != null) explode(JOKER_RANGE, JOKER_DAMAGE);
            vanish();
            return;
        }
        switch (type()) {
            case POTION -> flyPotion();
            case CARD -> flyCard();
            case HAT -> flyHat();
            case BOMB -> fallBomb();
            case GIFT -> fallGift();
            case PUDDLE -> soak();
            case HOOP -> sweep();
            case PUPPET -> hang();
            default -> {
            }
        }
    }

    /** 움직이다가 벽에 닿으면 닿은 자리, 아니면 null */
    @Nullable
    private Vec3 advance() {
        Vec3 next = position().add(speed);
        HitResult hit = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean blocked = hit.getType() != HitResult.Type.MISS;
        setPos(blocked ? hit.getLocation() : next);
        return blocked ? hit.getLocation() : null;
    }

    @Nullable
    private LivingEntity touchedFoe(double grow) {
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(speed.scale(-1)).inflate(grow), owner::isFoe)) return victim;
        return null;
    }

    private void flyPotion() {
        boolean blocked = advance() != null;
        speed = speed.add(0, -GRAVITY, 0);
        if (blocked || touchedFoe(0.1) != null) splash();
    }

    private void splash() {
        Potion kind = Potion.values()[variant()];
        level().levelEvent(2002, blockPosition(), kind.color);
        for (LivingEntity victim : owner.foes(position(), SPLASH)) apply(kind, victim, POTION_DAMAGE, HARM_DAMAGE);
        if (kind == Potion.HEAL && owner.distanceToSqr(this) < SPLASH * SPLASH) owner.heal(6);
        if (leavesPuddle) {
            Vec3 floor = new Vec3(getX(), owner.stage().y, getZ());
            if (Math.abs(getY() - floor.y) < 2) place(owner, Type.PUDDLE, variant(), floor.add(0, 0.02 + random.nextFloat() * 0.02, 0), random.nextFloat() * 360);
        }
        discard();
    }

    private void apply(Potion kind, LivingEntity victim, float small, float big) {
        if (kind == Potion.HEAL) {
            victim.heal(big / 2);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, victim.getX(), victim.getY(0.9), victim.getZ(), 3, 0.3, 0.2, 0.3, 0);
            return;
        }
        if (!owner.strike(victim, kind == Potion.HARM ? big : small, this)) return;
        switch (kind) {
            case POISON -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, 80));
            case SLOW -> {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
                CrowdControl.markSlowed(victim, 70);
            }
            case WEAK -> victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120));
            default -> {
            }
        }
    }

    private void soak() {
        if (tickCount % 12 != 0) return;
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0, 0.3, 0), owner::isFoe)) {
            if (victim.onGround()) apply(Potion.values()[variant()], victim, 1, 2);
        }
    }

    private void flyCard() {
        boolean blocked = advance() != null, joker = variant() == 2;
        LivingEntity victim = touchedFoe(0.1);
        if (joker && (blocked || victim != null)) {
            explode(JOKER_RANGE, JOKER_DAMAGE);
            discard();
        } else if (victim != null) {
            owner.strike(victim, CARD_DAMAGE, this);
            discard();
        } else if (blocked) discard();
    }

    private void explode(double range, float damage) {
        ServerLevel world = (ServerLevel) level();
        if (type() == Type.CARD) Stage.showAt(Scene.JOKER, this, position().add(0, 0.4, 0), 0, range);
        else {
            world.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.4, getZ(), 6, range / 3, 0.4, range / 3, 0);
            world.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.4, getZ(), 24, 0.4, 0.3, 0.4, 0.12);
        }
        playSound(ModSounds.JACK_BOOM, 1.6F, 1);
        for (LivingEntity victim : owner.foes(position(), range)) {
            if (owner.strike(victim, damage, this)) {
                Vec3 way = victim.position().subtract(position()).multiply(1, 0, 1);
                Jack.push(victim, way.lengthSqr() < 0.01 ? new Vec3(0, 0.3, 0) : way.normalize().scale(0.45).add(0, 0.25, 0));
            }
        }
    }

    private void flyHat() {
        if (prey == null || !prey.isAlive()) {
            discard();
            return;
        }
        Vec3 gap = prey.getEyePosition().add(0, 0.3, 0).subtract(position());
        double pace = 0.3 + tickCount * 0.04;
        if (gap.length() > pace) {
            setPos(position().add(gap.normalize().scale(pace)));
            return;
        }
        Tricks.wear(prey, Jack.Tint.values()[variant()]);
        discard();
    }

    private void fallBomb() {
        double left = 1 - (double) tickCount / BOMB_FALL;
        if (tickCount % 3 == 0) Jack.ring(level(), goal.add(0, 0.12, 0), BOMB_RANGE * (0.4 + 0.6 * Math.max(0, left)), 0xFF3020);
        setPos(goal.x, goal.y + BOMB_HEIGHT * Math.max(0, left), goal.z);
        if (left > 0) return;
        explode(BOMB_RANGE, BOMB_DAMAGE);
        discard();
    }

    private void fallGift() {
        if (getY() > goal.y) setPos(goal.x, Math.max(goal.y, getY() - 0.35), goal.z);
    }

    private void sweep() {
        float depth = depth() + (float) HOOP_SPEED;
        if (depth > WALL) {
            discard();
            return;
        }
        Vec3 way = speed.normalize(), right = way.yRot(-Mth.HALF_PI);
        // 고리는 벽을 따라 옆으로 구른다.
        float side = side() + variant() * 0.07F;
        if (Math.abs(side) > 6) entityData.set(VARIANT, -variant());
        entityData.set(DEPTH, depth);
        entityData.set(SIDE, Mth.clamp(side, -6, 6));
        setPos(goal.add(way.scale(depth)).add(right.scale(side())));
        if (tickCount % 30 == 1) playSound(ModSounds.JACK_FIRE, 2, 1);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(goal, goal).inflate(WALL + 1, 4, WALL + 1), owner::isFoe)) {
            Vec3 gap = victim.position().subtract(goal);
            if (Math.abs(gap.dot(way) - depth) > 0.55 || Math.abs(gap.dot(right)) > halfWidth(depth) || touched.contains(victim)) continue;
            double high = victim.getY() - goal.y;
            if (Math.abs(gap.dot(right) - side()) < HOOP_GAP && high > HOOP_LIFT - 0.05) {
                touched.add(victim);
                if (owner instanceof HardJack hard) hard.applaud(12);
                playSound(ModSounds.JACK_TRUE, 1, 1.3F);
            } else if (high < 2.8) {
                touched.add(victim);
                if (owner.strike(victim, HOOP_DAMAGE, this)) victim.setSecondsOnFire(3);
            }
        }
    }

    /** 무대는 둥글어서 벽의 너비가 자리마다 다르다. */
    public static double halfWidth(double depth) {
        return Math.sqrt(Math.max(0, WALL * WALL - depth * depth));
    }

    private void hang() {
        if (prey == null || !prey.isAlive() || !(owner instanceof HardJack hard)) {
            vanish();
            return;
        }
        setPos(prey.getX(), prey.getY() + prey.getBbHeight() + 0.3, prey.getZ());
        if (prey.position().multiply(1, 0, 1).distanceTo(owner.position().multiply(1, 0, 1)) > 1.9) return;
        hard.catchPuppet(prey);
        vanish();
    }

    /** 사라지는 모습은 종류마다 다르다. */
    void vanish() {
        if (isRemoved()) return;
        if (type() == Type.PUPPET && prey != null) Tricks.untie(prey);
        if (type() == Type.MIRROR) {
            ((ServerLevel) level()).sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()),
                    getX(), getY() + 2, getZ(), 60, 0.8, 1.2, 0.8, 0.1);
        }
        if (type() == Type.ROULETTE) Jack.puff(level(), position().add(0, 1.5, 0), 30);
        discard();
    }

    // ---- 맞기와 열기 ----

    @Override
    public boolean isPickable() {
        return !isRemoved() && (type().canBeHit() || type() == Type.GIFT);
    }

    @Override
    public boolean canBeCollidedWith() {
        return type() == Type.MIRROR && !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !type().canBeHit() || source.getEntity() == null || source.getEntity() instanceof Enemy || !(owner instanceof HardJack hard)) return false;
        switch (type()) {
            case MIRROR -> hard.mirrorHit(this, source);
            case NECK -> hard.neckHit(source, amount);
            case PUPPET -> {
                playSound(ModSounds.JACK_SNIP, 1.5F, 1 + 0.15F * (STRINGS - hitsLeft));
                entityData.set(VARIANT, STRINGS - --hitsLeft);
                if (hitsLeft > 0) return true;
                hard.puppetFreed();
                vanish();
            }
            default -> {
            }
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (type() != Type.GIFT) return InteractionResult.PASS;
        if (!level().isClientSide && !isRemoved()) {
            spawnAtLocation(new ItemStack(Items.EMERALD, 2 + random.nextInt(4)));
            spawnAtLocation(new ItemStack(Items.GOLD_INGOT, 1 + random.nextInt(3)));
            if (random.nextInt(3) == 0) spawnAtLocation(Items.DIAMOND);
            ((ServerLevel) level()).sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 0.8, getZ(), 24, 0.3, 0.3, 0.3, 0.12);
            playSound(ModSounds.JACK_TRUE, 1.5F, 1);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---- 게임의 규칙 ----

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        toX = x;
        toY = y;
        toZ = z;
        steps = type() == Type.POTION || type() == Type.CARD ? 2 : 3;
        setRot(yaw, pitch);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return type() == Type.HOOP ? getBoundingBox().inflate(WALL * 2, 2, WALL * 2) : getBoundingBox().inflate(3);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
