package levelzombies.ability;

import levelzombies.LevelZombies;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** [제물 소환]으로 불려 나온 주민. 부른 좀비만 노린다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Offerings {
    private static final String TAG = "LevelZombiesOffering";
    private static final int LIFE_TICKS = 600;
    private static final double HUNT_RANGE = 16;

    private Offerings() {
    }

    static boolean isOffering(Entity entity) {
        return entity instanceof Villager && entity.getPersistentData().contains(TAG);
    }

    private static boolean isOf(Entity offering, Entity zombie) {
        return isOffering(offering) && offering.getPersistentData().getCompound(TAG).getUUID("Owner").equals(zombie.getUUID());
    }

    static Vec3 findPlace(Zombie zombie) {
        Vec3 place = Motion.randomFloor(zombie, 2, 4);
        return place == null ? zombie.position() : place;
    }

    static void summon(Zombie zombie, Vec3 place, double health) {
        Villager villager = EntityType.VILLAGER.create(zombie.level);
        if (villager == null) return;
        villager.moveTo(place.x, place.y, place.z, zombie.getYRot() + 180, 0);
        // 바보 주민은 직업을 얻지 않아서 마을의 일터를 차지하지 않는다.
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.NITWIT));
        villager.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        villager.setHealth((float) health);
        // 골렘을 본 지 얼마 안 됐다고 여기면 골렘을 부르지 않는다.
        villager.getBrain().setMemoryWithExpiry(MemoryModuleType.GOLEM_DETECTED_RECENTLY, true, LIFE_TICKS * 2L);
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", zombie.getUUID());
        tag.putLong("Until", zombie.level.getGameTime() + LIFE_TICKS);
        villager.getPersistentData().put(TAG, tag);
        villager.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LIFE_TICKS * 2, 2));
        zombie.level.addFreshEntity(villager);
    }

    /** 자기 제물이 있으면 플레이어보다 먼저 노린다. */
    static void hunt(Zombie zombie) {
        if (zombie.getTarget() != null && zombie.getTarget().isAlive() && isOf(zombie.getTarget(), zombie)) return;
        Villager nearest = null;
        for (Villager villager : zombie.level.getEntitiesOfClass(Villager.class, zombie.getBoundingBox().inflate(HUNT_RANGE), other -> isOf(other, zombie))) {
            if (villager.isAlive() && (nearest == null || villager.distanceToSqr(zombie) < nearest.distanceToSqr(zombie))) nearest = villager;
        }
        if (nearest != null) zombie.setTarget(nearest);
    }

    private static void smoke(Villager villager) {
        ((ServerLevel) villager.level).sendParticles(ParticleTypes.LARGE_SMOKE, villager.getX(), villager.getY(0.5), villager.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntity().level.isClientSide || !isOffering(event.getEntity())) return;
        Villager villager = (Villager) event.getEntity();
        if (villager.level.getGameTime() < villager.getPersistentData().getCompound(TAG).getLong("Until")) return;
        smoke(villager);
        // 침대를 차지했다면 돌려놓는다.
        villager.releasePoi(MemoryModuleType.HOME);
        villager.releasePoi(MemoryModuleType.MEETING_POINT);
        villager.discard();
    }

    @SubscribeEvent
    public static void onTarget(LivingSetAttackTargetEvent event) {
        if (event.getTarget() != null && isOffering(event.getTarget()) && event.getEntity() instanceof Mob mob && !isOf(event.getTarget(), mob)) {
            mob.setTarget(null);
        }
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (isOffering(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onConvert(LivingConversionEvent.Pre event) {
        if (isOffering(event.getEntity())) event.setCanceled(true);
    }
}
