package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.data.ZombieData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** [유령 기마대]의 반투명한 말. 잠시 서 있다가 곧게 달려 벽도 통과하고 사라진다. */
public class GhostHorse extends SkeletonHorse {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, LevelZombies.ID);
    public static final RegistryObject<EntityType<GhostHorse>> TYPE = TYPES.register("ghost_horse",
            () -> EntityType.Builder.<GhostHorse>of(GhostHorse::new, MobCategory.MISC).sized(1.4F, 1.6F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(1).build("ghost_horse"));

    static final int WARNING_TICKS = 30;
    /** 한 틱에 달리는 거리 */
    static final double SPEED = 0.9;
    private static final double LENGTH = 20;
    static final int RUN_TICKS = (int) Math.ceil(LENGTH / SPEED);
    private static final double SPACING = 2;
    private static final float DAMAGE = 10;
    private static final int STUN_TICKS = 30;

    /** 함께 달리는 말들은 맞힌 상대를 같이 기억해서 한 번만 다치게 한다. */
    private record Cavalry(Zombie owner, Vec3 direction, Set<UUID> hit) {
    }

    @Nullable
    private Cavalry cavalry;
    private int age;

    public GhostHorse(EntityType<? extends SkeletonHorse> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), createAttributes().build()));
    }

    /** 나란히 선 말들 사이에 한 자리를 비워 피할 틈을 만든다. */
    static void cavalry(Zombie owner, ZombieData data, Vec3 goal) {
        ServerLevel level = (ServerLevel) owner.level;
        Vec3 direction = Mount.flat(goal.subtract(owner.position()));
        Vec3 side = new Vec3(-direction.z, 0, direction.x);
        Entity body = owner.getRootVehicle();
        Vec3 start = body.position().subtract(direction.scale(2));
        int lanes = (data.isRaging() ? 7 : 5) + 1;
        int gap = owner.getRandom().nextInt(lanes);
        Cavalry cavalry = new Cavalry(owner, direction, new HashSet<>());
        for (int lane = 0; lane < lanes; lane++) {
            if (lane == gap) continue;
            GhostHorse horse = TYPE.get().create(level);
            if (horse == null) return;
            Vec3 place = start.add(side.scale((lane - (lanes - 1) / 2.0) * SPACING));
            float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            horse.moveTo(place.x, place.y, place.z, yaw, 0);
            horse.yBodyRot = yaw;
            horse.yHeadRot = yaw;
            horse.cavalry = cavalry;
            level.addFreshEntity(horse);
        }
        data.chargeFrom = level.getGameTime() + WARNING_TICKS;
        data.chargeUntil = data.chargeFrom + RUN_TICKS;
        data.chargeDirection = direction;
        level.playSound(null, owner.blockPosition(), SoundEvents.RAID_HORN, SoundSource.HOSTILE, 4, 0.6F);
    }

    /** 게임의 말 행동은 하나도 쓰지 않는다. */
    @Override
    public void tick() {
        if (level.isClientSide) {
            super.tick();
            return;
        }
        baseTick();
        if (cavalry == null || !cavalry.owner.isAlive() || age++ > WARNING_TICKS + RUN_TICKS) {
            vanish();
            return;
        }
        if (age <= WARNING_TICKS) {
            if (age % 5 == 1) showLane();
            return;
        }
        setPos(position().add(cavalry.direction.scale(SPEED)));
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.1), Sides::isFoe)) {
            if (!cavalry.hit.add(victim.getUUID())) continue;
            Sides.strike(cavalry.owner, victim, DAMAGE, "trample");
            CrowdControl.stun(victim, STUN_TICKS);
        }
        if (age % 2 == 0) ((ServerLevel) level).sendParticles(ParticleTypes.SOUL, getX(), getY(0.3), getZ(), 2, 0.4, 0.3, 0.4, 0.01);
    }

    private void showLane() {
        for (double at = 1; at <= LENGTH; at += 1) {
            Vec3 place = position().add(cavalry.direction.scale(at));
            ((ServerLevel) level).sendParticles(ParticleTypes.SOUL_FIRE_FLAME, place.x, place.y + 0.1, place.z, 1, 0, 0, 0, 0);
        }
    }

    private void vanish() {
        ((ServerLevel) level).sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 10, 0.5, 0.5, 0.5, 0.02);
        discard();
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
