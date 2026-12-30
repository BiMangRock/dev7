package levelzombies.grove;

import levelzombies.LevelZombies;
import levelzombies.myth.Foes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** 꽃가루 구름. 화면의 구름은 장면으로 그리고, 여기서는 닿은 적에게 가루를 묻힌다. 나와 내 편, 다른 플레이어에게는 아무 일도 없다. */
@Mod.EventBusSubscriber(modid = LevelZombies.ID)
final class JadeCloud {
    static final int TICKS = 120;
    static final double WIDE = 2.5;
    private static final int EVERY = 5;
    private static final List<JadeCloud> ALL = new ArrayList<>();

    private final ServerPlayer player;
    private final ServerLevel level;
    private final Vec3 place;
    private final Dust dust;
    private int age;

    private JadeCloud(ServerPlayer player, Vec3 place, Dust dust) {
        this.player = player;
        level = player.serverLevel();
        this.place = place;
        this.dust = dust;
    }

    static void open(ServerPlayer player, Vec3 hit, Dust dust, Entity pouch) {
        // 벽이나 천장에 맞으면 그 아래 바닥에 깔린다.
        HitResult floor = player.level().clip(new ClipContext(hit.add(0, 0.2, 0), hit.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, pouch));
        Vec3 place = floor.getType() == HitResult.Type.MISS ? hit : floor.getLocation();
        ALL.add(new JadeCloud(player, place, dust));
        GroveCue.CLOUD.showAt(pouch, place, dust.ordinal());
    }

    private boolean tick() {
        if (player.level() != level || player.hasDisconnected()) return false;
        if (++age % EVERY == 0) {
            for (LivingEntity foe : Foes.around(player, place.add(0, 1, 0), WIDE + 1)) {
                Vec3 gap = foe.position().subtract(place);
                if (gap.horizontalDistance() < WIDE + foe.getBbWidth() / 2 && Math.abs(gap.y) < 2) Spells.dust(foe, player, dust);
            }
        }
        return age < TICKS;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !ALL.isEmpty()) ALL.removeIf(cloud -> !cloud.tick());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }
}
