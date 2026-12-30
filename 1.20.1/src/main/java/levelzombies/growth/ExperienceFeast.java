package levelzombies.growth;

import levelzombies.LevelZombies;
import levelzombies.ability.Minions;
import levelzombies.data.ZombieData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** 플레이어를 죽인 좀비가 땅에 떨어진 그 플레이어의 경험치 구슬을 모두 빨아들인다. 구슬 1에 경험치 1. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class ExperienceFeast {
    /** 구슬이 땅에 흩어지는 것을 보여 준 뒤에 끌어당긴다. */
    private static final int SCATTER = 15;
    /** 이만큼 지나도 닿지 못하면 바로 준다. */
    private static final int LIMIT = 100;
    private static final int MAX_ORBS = 12;
    private static final double REACH = 0.8;

    private static final class Meal {
        final ExperienceOrb orb;
        final Zombie eater;
        int age;

        Meal(ExperienceOrb orb, Zombie eater) {
            this.orb = orb;
            this.eater = eater;
        }
    }

    /** 서버 스레드에서만 쓴다. 서버가 꺼지면 남은 구슬은 보통 구슬이 된다. */
    private static final List<Meal> MEALS = new ArrayList<>();

    private ExperienceFeast() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrop(LivingExperienceDropEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        int total = event.getDroppedExperience();
        Zombie eater = total > 0 ? eaterOf(player) : null;
        if (eater == null) return;
        event.setDroppedExperience(0);
        int orbs = Math.min(total, MAX_ORBS);
        for (int i = 0; i < orbs; i++) {
            int value = total / orbs + (i < total % orbs ? 1 : 0);
            ExperienceOrb orb = new ExperienceOrb(player.level(), player.getX(), player.getY(), player.getZ(), value);
            if (player.level().addFreshEntity(orb)) MEALS.add(new Meal(orb, eater));
        }
    }

    /** 마지막으로 때린 좀비. 그 좀비의 독이나 불로 죽어도 같다. 소환수는 크지 않으므로 부른 좀비가 대신 먹는다. */
    @Nullable
    private static Zombie eaterOf(Player player) {
        if (!(player.getLastHurtByMob() instanceof Zombie zombie) || !zombie.isAlive() || zombie.level() != player.level()) return null;
        ZombieData data = ZombieData.ready(zombie);
        if (data == null) return null;
        return data.isMinion() ? Minions.ownerOf(zombie, data) : zombie;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !MEALS.isEmpty()) MEALS.removeIf(ExperienceFeast::pull);
    }

    /** 끝났으면 true. 좀비가 먼저 죽으면 남은 구슬은 땅에 남아 누구나 줍는다. */
    private static boolean pull(Meal meal) {
        ExperienceOrb orb = meal.orb;
        Zombie eater = meal.eater;
        if (orb.isRemoved()) return true;
        if (!eater.isAlive() || eater.level() != orb.level()) {
            orb.noPhysics = false;
            orb.setNoGravity(false);
            return true;
        }
        if (++meal.age < SCATTER) return false;
        Vec3 way = eater.position().add(0, eater.getBbHeight() * 0.6, 0).subtract(orb.position());
        double distance = way.length();
        if (distance > REACH + eater.getBbWidth() / 2 && meal.age < LIMIT) {
            // 벽이 있어도 지나가고, 갈수록 빨라진다.
            orb.noPhysics = true;
            orb.setNoGravity(true);
            orb.setDeltaMovement(way.scale(Math.min(distance, 0.2 + (meal.age - SCATTER) * 0.03) / distance));
            orb.hasImpulse = true;
            return false;
        }
        int value = orb.getValue();
        orb.discard();
        eater.level().playSound(null, eater.getX(), eater.getY(), eater.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, eater.getSoundSource(),
                0.3F, 0.6F + eater.getRandom().nextFloat() * 0.3F);
        Growth.addExperience(eater, ZombieData.ready(eater), value);
        return true;
    }

    /** 빨려 가는 구슬은 곁의 플레이어가 가로채지 못한다. */
    @SubscribeEvent
    public static void onPickup(PlayerXpEvent.PickupXp event) {
        for (Meal meal : MEALS) {
            if (meal.orb == event.getOrb()) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        MEALS.clear();
    }
}
