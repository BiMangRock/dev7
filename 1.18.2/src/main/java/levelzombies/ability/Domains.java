package levelzombies.ability;

import levelzombies.LevelZombies;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.GrimCue;
import levelzombies.net.Network;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** [영역 전개] 솟아 있는 돔들. 안에서는 좀비가 세지고, 갇힌 플레이어는 좀비를 잡거나 시간이 끝나야 나간다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
public final class Domains {
    /** 손뼉을 친 뒤 돔이 닫힐 때까지. 그 전에는 뛰어나갈 수 있다. */
    public static final int CLOSING = 32;
    /** 벽에서 이만큼 안쪽까지만 갈 수 있다 (블록) */
    private static final double WALL = 1.1;
    /** 이보다 멀리 있으면 순간이동 명령처럼 막을 수 없는 방법으로 나간 것이다. */
    private static final double GONE = 24;

    public static final class Domain {
        private final Zombie zombie;
        private final ServerLevel level;
        private final long start;
        private final long until;
        private final int lv;
        public final Vec3 center;
        public final double radius;
        /** 갇힌 플레이어와 마지막으로 안에 있던 자리 */
        private final Map<UUID, Vec3> trapped = new HashMap<>();
        private final Map<UUID, Long> bumped = new HashMap<>();

        private Domain(Zombie zombie, int lv, int ticks) {
            this.zombie = zombie;
            this.lv = lv;
            level = (ServerLevel) zombie.level;
            start = level.getGameTime();
            until = start + CLOSING + ticks;
            center = zombie.position();
            radius = Domains.radius(lv);
        }

        public int age(long now) {
            return (int) (now - start);
        }

        public int left(long now) {
            return (int) Math.max(0, until - now);
        }

        public boolean isTrapped(Entity entity) {
            return trapped.containsKey(entity.getUUID());
        }

        private double away(Vec3 feet) {
            return feet.add(0, 0.9, 0).distanceTo(center);
        }

        /** 끝났으면 true */
        private boolean tick() {
            long now = level.getGameTime();
            if (!zombie.isAlive() || zombie.isRemoved() || zombie.level != level || now >= until) return true;
            if (now % 10 == 0) empower(now);
            if (now >= start + CLOSING) for (ServerPlayer player : level.players()) hold(player, now);
            return false;
        }

        private void empower(long now) {
            Nearby.zombies(level, center, radius, (other, data) -> {
                if (data.boost(Boost.DOMAIN, lv, now + 30, zombie.getUUID())) ZombieStats.refresh(other, data);
            });
        }

        private void hold(ServerPlayer player, long now) {
            UUID id = player.getUUID();
            double away = away(player.position());
            if (!Sides.isFoe(player) || !player.isAlive() || away > radius + GONE) {
                trapped.remove(id);
                return;
            }
            if (away < radius - WALL) {
                trapped.put(id, player.position());
                return;
            }
            Vec3 inside = trapped.get(id);
            if (inside == null) return;
            Vec3 way = center.subtract(player.position()).normalize();
            if (away > radius - WALL / 3) {
                if (player.isPassenger()) player.stopRiding();
                player.setPos(inside);
                player.teleportTo(inside.x, inside.y, inside.z);
            }
            Network.push(player, new Vec3(way.x * 0.55, 0.12, way.z * 0.55));
            if (now < bumped.getOrDefault(id, 0L)) return;
            bumped.put(id, now + 10);
            GrimCue.DOME_WALL.showAt(zombie, center.subtract(way.scale(radius)), 0, 0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.2F, 0.5F);
        }

        private void close() {
            ZombieData data = ZombieData.get(zombie);
            if (data != null && data.domain == this) {
                data.domain = null;
                data.dirty = true;
            }
            GrimCue.DOME_BREAK.showAt(zombie, center, 0, (int) radius);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3, 0.5F);
        }
    }

    // 서버 스레드에서만 쓴다. 저장하지 않으므로 세계를 다시 열면 풀린다.
    private static final List<Domain> OPEN = new ArrayList<>();

    private Domains() {
    }

    static double radius(int lv) {
        return 6 + 2 * lv;
    }

    static void open(Zombie zombie, ZombieData data, int lv, int ticks) {
        data.domain = new Domain(zombie, lv, ticks);
        data.dirty = true;
        OPEN.add(data.domain);
        zombie.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 2, 0.5F);
        zombie.level.playSound(null, zombie.getX(), zombie.getY(), zombie.getZ(), ModSounds.HEARTBEAT, SoundSource.HOSTILE, 3, 0.7F);
    }

    /** 이미 돔이 있는 자리인가. 겹치면 어느 벽인지 알아볼 수 없다. */
    static boolean overlaps(Zombie zombie, double radius) {
        return OPEN.stream().anyMatch(domain -> domain.level == zombie.level && domain.center.distanceTo(zombie.position()) < domain.radius + radius);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || OPEN.isEmpty()) return;
        for (Domain domain : List.copyOf(OPEN)) {
            if (!domain.tick()) continue;
            OPEN.remove(domain);
            domain.close();
        }
    }

    /** 엔더 진주와 후렴과로는 나가지 못한다. */
    @SubscribeEvent
    public static void onPearl(EntityTeleportEvent.EnderPearl event) {
        keep(event, event.getPlayer());
    }

    @SubscribeEvent
    public static void onFruit(EntityTeleportEvent.ChorusFruit event) {
        keep(event, event.getEntityLiving());
    }

    private static void keep(EntityTeleportEvent event, Entity entity) {
        for (Domain domain : OPEN) {
            if (domain.isTrapped(entity) && domain.away(event.getTarget()) > domain.radius - WALL) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
    }

}
