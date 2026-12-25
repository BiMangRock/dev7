package levelzombies.relic;

import levelzombies.LevelZombies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** 깜짝 상자에 놀란 몹은 잠시 싸우지 않고 달아난다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
final class Scare {
    private record Fear(Vec3 from, long until) {
    }

    private static final Map<LivingEntity, Fear> SCARED = new WeakHashMap<>();

    private Scare() {
    }

    static void scare(Mob mob, Vec3 from, int ticks) {
        SCARED.put(mob, new Fear(from, mob.level.getGameTime() + ticks));
    }

    static boolean isScared(LivingEntity entity) {
        return SCARED.containsKey(entity);
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingUpdateEvent event) {
        if (SCARED.isEmpty() || event.getEntity().level.isClientSide) return;
        Fear fear = SCARED.get(event.getEntityLiving());
        if (fear == null) return;
        Mob mob = (Mob) event.getEntityLiving();
        if (mob.level.getGameTime() >= fear.until || !mob.isAlive()) {
            SCARED.remove(mob);
            return;
        }
        mob.setTarget(null);
        if (mob.tickCount % 6 != 0) return;
        Vec3 away = mob.position().subtract(fear.from).multiply(1, 0, 1).normalize().scale(7).add(mob.position());
        mob.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SCARED.clear();
    }
}
