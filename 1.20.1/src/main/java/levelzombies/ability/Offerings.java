package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** [제물 소환]으로 불려 나온 주민. 부른 좀비만 노리고, 주민은 그 좀비에게서 느리게 달아난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Offerings {
    private static final String TAG = "LevelZombiesOffering";
    private static final int LIFE_TICKS = 600;
    private static final double HUNT_RANGE = 16;
    /** 구속 III에 걸린 채로 1초에 한 블록쯤 달아난다. */
    private static final double FLEE_SPEED = 0.55;
    private static final int FLEE_DISTANCE = 10;
    /** 바보 주민은 단계가 늘 1이다. 화면에서 제물을 알아보게 다른 값을 적어 둔다. */
    private static final int MARK = 5;
    private static final String DOWN = "DownUntil";

    private Offerings() {
    }

    static boolean isOffering(Entity entity) {
        return entity instanceof Villager && entity.getPersistentData().contains(TAG);
    }

    /** 서버가 적어 둔 것이 없는 화면 쪽에서 제물을 알아본다. */
    public static boolean looksLikeOffering(Villager villager) {
        return villager.getVillagerData().getProfession() == VillagerProfession.NITWIT && villager.getVillagerData().getLevel() == MARK;
    }

    static boolean isOf(@Nullable Entity offering, Entity zombie) {
        return offering != null && isOffering(offering) && offering.getPersistentData().getCompound(TAG).getUUID("Owner").equals(zombie.getUUID());
    }

    static Vec3 findPlace(Zombie zombie) {
        Vec3 place = Motion.randomFloor(zombie, 2, 4);
        return place == null ? zombie.position() : place;
    }

    static void summon(Zombie zombie, Vec3 place, double health) {
        Villager villager = EntityType.VILLAGER.create(zombie.level());
        if (villager == null) return;
        villager.moveTo(place.x, place.y, place.z, zombie.getYRot() + 180, 0);
        // 바보 주민은 직업을 얻지 않아서 마을의 일터를 차지하지 않는다.
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.NITWIT).setLevel(MARK));
        villager.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        villager.setHealth((float) health);
        // 골렘을 본 지 얼마 안 됐다고 여기면 골렘을 부르지 않는다.
        villager.getBrain().setMemoryWithExpiry(MemoryModuleType.GOLEM_DETECTED_RECENTLY, true, LIFE_TICKS * 2L);
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", zombie.getUUID());
        tag.putLong("Until", zombie.level().getGameTime() + LIFE_TICKS);
        villager.getPersistentData().put(TAG, tag);
        villager.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LIFE_TICKS * 2, 2));
        zombie.level().addFreshEntity(villager);
    }

    /** 자기 제물이 있으면 플레이어보다 먼저 노린다. */
    static void hunt(Zombie zombie) {
        if (zombie.getTarget() != null && zombie.getTarget().isAlive() && isOf(zombie.getTarget(), zombie)) return;
        Villager nearest = null;
        for (Villager villager : zombie.level().getEntitiesOfClass(Villager.class, zombie.getBoundingBox().inflate(HUNT_RANGE), other -> isOf(other, zombie))) {
            if (villager.isAlive() && (nearest == null || villager.distanceToSqr(zombie) < nearest.distanceToSqr(zombie))) nearest = villager;
        }
        if (nearest != null) zombie.setTarget(nearest);
    }

    // ---- 달아나기 ----

    /** 부른 좀비의 반대쪽으로 비틀거리며 달아난다. 갈고리에 걸려 엎어져 있으면 못 움직인다. */
    private static void flee(Villager villager) {
        CompoundTag tag = villager.getPersistentData().getCompound(TAG);
        // 마을 주민의 행동은 모두 지운다. 일터를 찾거나 잠을 자러 가지 않는다.
        villager.getBrain().removeAllBehaviors();
        if (villager.level().getGameTime() < tag.getLong(DOWN)) {
            villager.getNavigation().stop();
            return;
        }
        if (villager.tickCount % 5 != 0 || !(((ServerLevel) villager.level()).getEntity(tag.getUUID("Owner")) instanceof Zombie owner)) return;
        if (!villager.getNavigation().isDone() && villager.tickCount % 40 != 0) return;
        Vec3 place = DefaultRandomPos.getPosAway(villager, FLEE_DISTANCE, 4, owner.position());
        if (place != null) villager.getNavigation().moveTo(place.x, place.y, place.z, FLEE_SPEED);
    }

    /** ticks 동안 엎어진 채로 있는다. */
    static void knockDown(LivingEntity offering, int ticks) {
        offering.getPersistentData().getCompound(TAG).putLong(DOWN, offering.level().getGameTime() + ticks);
    }

    private static void smoke(Villager villager) {
        Stage.show(Scene.VANISH, villager);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().level().isClientSide || !isOffering(event.getEntity())) return;
        Villager villager = (Villager) event.getEntity();
        if (villager.level().getGameTime() < villager.getPersistentData().getCompound(TAG).getLong("Until")) {
            if (!villager.isNoAi()) flee(villager);
            return;
        }
        smoke(villager);
        // 침대를 차지했다면 돌려놓는다.
        villager.releasePoi(MemoryModuleType.HOME);
        villager.releasePoi(MemoryModuleType.MEETING_POINT);
        villager.discard();
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && isOffering(event.getNewTarget()) && event.getEntity() instanceof Mob mob && !isOf(event.getNewTarget(), mob)) {
            event.setNewTarget(null);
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
