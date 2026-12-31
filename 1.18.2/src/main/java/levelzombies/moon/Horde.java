package levelzombies.moon;

import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.Random;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** 붉은 달에 몰려오는 좀비와 핏빛 대장 */
public final class Horde {
    /** 어느 날 밤의 좀비인지 적어 둔다. */
    private static final String KEY = "LevelZombiesMoon";
    private static final String ROAR = "LevelZombiesRoar";
    private static final UUID SIGHT = UUID.fromString("b2f4b0c6-5a0f-4d0e-8f5b-6d2a0e9c4b31");
    /** 물결마다 등급별 비율 % */
    private static final int[][] GRADES = {{45, 30, 18, 7, 0, 0}, {15, 30, 30, 18, 7, 0}, {0, 20, 32, 28, 15, 5}};
    private static final int NEAR = 20, FAR = 34;
    /** 대장이 포효하는 간격과 고리가 보이는 시간(틱), 닿는 거리 */
    private static final int ROAR_EVERY = 200, ROAR_READY = 32;
    public static final double ROAR_RANGE = 7;
    private static final float ROAR_DAMAGE = 7;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1, 0.12F, 0.08F), 1.6F);

    private Horde() {
    }

    /** 붉은 달의 좀비면 그날, 아니면 0 */
    public static long nightOf(Entity entity) {
        return entity instanceof Zombie ? entity.getPersistentData().getLong(KEY) : 0;
    }

    /** 새벽에 흩어지지 않게 무리에서 뺀다. */
    public static void leave(Zombie zombie) {
        zombie.getPersistentData().remove(KEY);
    }

    static List<? extends Zombie> all(ServerLevel level) {
        return level.getEntities(EntityType.ZOMBIE, zombie -> zombie.isAlive() && nightOf(zombie) > 0);
    }

    static int grade(int wave, Random random) {
        int roll = random.nextInt(100);
        int[] odds = GRADES[Math.max(1, Math.min(wave, GRADES.length)) - 1];
        for (int grade = 0; grade < odds.length; grade++) {
            roll -= odds[grade];
            if (roll < 0) return grade;
        }
        return 0;
    }

    @Nullable
    public static Zombie send(ServerLevel level, ServerPlayer player, long night, int grade) {
        BlockPos place = findPlace(level, player);
        return place == null ? null : raise(level, Vec3.atBottomCenterOf(place), player, night, grade, Kind.roll(grade, level.getRandom()).inCrew());
    }

    @Nullable
    private static Zombie raise(ServerLevel level, Vec3 place, ServerPlayer player, long night, int grade, Kind kind) {
        Zombie zombie = Growth.summon(level, place, level.getRandom().nextFloat() * 360, grade, 1, kind, MobSpawnType.EVENT);
        if (zombie == null) return null;
        zombie.getPersistentData().putLong(KEY, night);
        zombie.setTarget(player);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, place.x, place.y + 0.3, place.z, 6, 0.3, 0.2, 0.3, 0.01);
        level.sendParticles(RED, place.x, place.y + 1, place.z, 8, 0.4, 0.6, 0.4, 0);
        return zombie;
    }

    /** 마지막 물결의 대장. 4등급 둘이 곁을 지킨다. */
    @Nullable
    public static Zombie sendCaptain(ServerLevel level, ServerPlayer player, long night, int players) {
        BlockPos place = findPlace(level, player);
        if (place == null) return null;
        Zombie captain = raise(level, Vec3.atBottomCenterOf(place), player, night, ZombieData.MAX_GRADE, Kind.NORMAL);
        if (captain == null) return null;
        captain.setBaby(false);
        ZombieData data = ZombieData.get(captain);
        data.crown(players);
        ZombieStats.refresh(captain, data);
        captain.setHealth(captain.getMaxHealth());
        captain.setCustomName(new TranslatableComponent("levelzombies.moon.captain"));
        captain.getPersistentData().putLong(ROAR, level.getGameTime() + ROAR_EVERY / 2);
        for (int i = 0; i < 2; i++) raise(level, captain.position().add(i * 2 - 1, 0, 0.5), player, night, 4, Kind.NORMAL);
        return captain;
    }

    /** 땅 위의 트인 곳. 플레이어가 땅속에 있으면 같은 높이의 굴을 먼저 찾는다. */
    @Nullable
    public static BlockPos findPlace(ServerLevel level, ServerPlayer player) {
        BlockPos center = player.blockPosition();
        boolean inside = !level.canSeeSky(center);
        for (int i = 0; i < 24; i++) {
            double turn = level.getRandom().nextDouble() * Math.PI * 2, far = NEAR + level.getRandom().nextDouble() * (FAR - NEAR);
            BlockPos column = center.offset((int) Math.round(Math.cos(turn) * far), 0, (int) Math.round(Math.sin(turn) * far));
            if (!level.isLoaded(column)) continue;
            BlockPos place = inside && i < 12 ? cave(level, column) : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (place != null && canStand(level, place)) return place;
        }
        return null;
    }

    @Nullable
    private static BlockPos cave(ServerLevel level, BlockPos center) {
        for (int up = 6; up >= -6; up--) {
            BlockPos place = center.above(up);
            // 불을 밝힌 집 안에는 나오지 않는다.
            if (level.getMaxLocalRawBrightness(place) <= 3 && canStand(level, place)) return place;
        }
        return null;
    }

    private static boolean canStand(ServerLevel level, BlockPos place) {
        return level.getBlockState(place.below()).isFaceSturdy(level, place.below(), Direction.UP) && level.getFluidState(place).isEmpty()
                && level.noCollision(EntityType.ZOMBIE.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(place)));
    }

    /** 멀리서도 플레이어를 쫓아온다. */
    public static void chase(Zombie zombie, List<ServerPlayer> players) {
        AttributeInstance sight = zombie.getAttribute(Attributes.FOLLOW_RANGE);
        if (sight != null && sight.getModifier(SIGHT) == null) sight.addTransientModifier(new AttributeModifier(SIGHT, "levelzombies.moon", 30, AttributeModifier.Operation.ADDITION));
        if (zombie.getTarget() != null && zombie.getTarget().isAlive()) return;
        ServerPlayer near = null;
        for (ServerPlayer player : players) if (near == null || player.distanceToSqr(zombie) < near.distanceToSqr(zombie)) near = player;
        if (near != null) zombie.setTarget(near);
    }

    /** 새벽이 되면 재로 흩어진다. 타고 있던 말도 함께 사라진다. */
    static void scatter(Zombie zombie) {
        if (zombie.level instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
            level.sendParticles(ParticleTypes.FLAME, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 6, 0.3, 0.6, 0.3, 0.02);
        }
        if (zombie.getVehicle() != null) zombie.getVehicle().discard();
        zombie.discard();
    }

    // ---- 포효 ----

    /** 매 틱 부른다. 붉은 고리가 보인 뒤 고리 안의 사람을 날려 버리고, 주변 무리를 재촉한다. */
    static void tickCaptain(Zombie captain) {
        ServerLevel level = (ServerLevel) captain.level;
        long left = captain.getPersistentData().getLong(ROAR) - level.getGameTime();
        if (left > ROAR_READY) return;
        if (left == ROAR_READY && level.getNearestPlayer(captain, ROAR_RANGE + 6) == null || left < -5) {
            // 가까이에 아무도 없으면 조금 뒤에 다시 본다.
            captain.getPersistentData().putLong(ROAR, level.getGameTime() + ROAR_READY + 40);
            return;
        }
        if (left > 0) {
            if (left == ROAR_READY) level.playSound(null, captain, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2, 0.6F);
            if (left % 4 == 0) ring(level, captain.position(), ROAR_RANGE, 40);
            if (left % 4 == 2) ring(level, captain.position(), ROAR_RANGE * (1 - left / (double) ROAR_READY), 20);
            return;
        }
        captain.getPersistentData().putLong(ROAR, level.getGameTime() + ROAR_EVERY);
        roar(captain);
    }

    private static void ring(ServerLevel level, Vec3 center, double range, int count) {
        for (int i = 0; i < count; i++) {
            double turn = Math.PI * 2 * i / count;
            level.sendParticles(RED, center.x + Math.cos(turn) * range, center.y + 0.15, center.z + Math.sin(turn) * range, 1, 0, 0, 0, 0);
        }
    }

    public static void roar(Zombie captain) {
        ServerLevel level = (ServerLevel) captain.level;
        level.playSound(null, captain, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5F, 0.7F);
        level.sendParticles(ParticleTypes.EXPLOSION, captain.getX(), captain.getY() + 0.4, captain.getZ(), 8, 2, 0.2, 2, 0);
        for (int i = 1; i <= 3; i++) ring(level, captain.position(), ROAR_RANGE * i / 3, 14 * i);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, captain.getBoundingBox().inflate(ROAR_RANGE), one -> one.isAlive() && !one.isSpectator())) {
            Vec3 away = player.position().subtract(captain.position());
            if (away.horizontalDistance() > ROAR_RANGE || Math.abs(away.y) > 4 || !player.hurt(DamageSource.mobAttack(captain), ROAR_DAMAGE)) continue;
            Vec3 push = new Vec3(away.x, 0, away.z).normalize().scale(1.1);
            levelzombies.net.Network.push(player, new Vec3(push.x, 0.5, push.z));
        }
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, captain.getBoundingBox().inflate(16), one -> one != captain && nightOf(one) > 0)) {
            zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0));
        }
    }

    /** 대장이 쓰러지면 남은 무리가 약해진다. */
    static void weaken(ServerLevel level) {
        for (Zombie zombie : all(level)) {
            zombie.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 0));
            zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200, 0));
        }
    }
}
