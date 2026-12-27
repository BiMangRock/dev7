package levelzombies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.fx.EffectScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleFunction;

/** 장면이 몹을 태우거나 들어 올릴 때, 몹이 그려지는 자리만 옮긴다. 진짜 자리와 맞는 자리는 그대로다. */
public final class Lift {
    /** 세계의 칸으로 잰 옮긴 거리와, 세로로 돈 각도(라디안) */
    public record Move(Vec3 gap, double turn) {
    }

    private record Ride(double start, double seconds, DoubleFunction<Move> way) {
    }

    private static final Map<Integer, Ride> RIDES = new HashMap<>();
    private static boolean moved;

    private Lift() {
    }

    /** way는 지금부터 지난 초를 받는다. 같은 몹에게 다시 부르면 앞의 것은 지워진다. */
    public static void put(int entity, double seconds, DoubleFunction<Move> way) {
        RIDES.put(entity, new Ride(EffectScreen.now(), seconds, way));
    }

    public static void clear() {
        RIDES.clear();
    }

    static void before(Entity entity, PoseStack pose) {
        moved = false;
        Ride ride = RIDES.get(entity.getId());
        if (ride == null) return;
        double age = EffectScreen.now() - ride.start;
        if (age > ride.seconds) {
            RIDES.remove(entity.getId());
            return;
        }
        Move move = ride.way.apply(age);
        moved = true;
        pose.pushPose();
        pose.translate(move.gap.x, move.gap.y, move.gap.z);
        pose.mulPose(Vector3f.YP.rotation((float) move.turn));
    }

    static void after(PoseStack pose) {
        if (moved) pose.popPose();
        moved = false;
    }
}
