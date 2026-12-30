package levelzombies.client.mob;

import levelzombies.lord.DeadLord;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** 군주마다 상대가 몇 초 전에 어디 있었는지 기억한다. 머리마다 조금씩 늦게 따라 보는 데 쓴다. */
final class LordMind {
    private static final Map<LivingEntity, LordMind> MINDS = new WeakHashMap<>();
    /** 기억하는 틱 */
    private static final int LENGTH = 10;
    /** 상대가 바뀌면 이만큼씩 눈을 옮긴다. */
    private static final double FOLLOW = 0.35;
    /** 상대가 없을 때 쳐다보는 거리(블록) */
    private static final double AHEAD = 6;

    private final Vec3[] seen = new Vec3[LENGTH];
    private int tick = Integer.MIN_VALUE;

    private LordMind() {
    }

    static LordMind of(DeadLord lord) {
        LordMind mind = MINDS.computeIfAbsent(lord, key -> new LordMind());
        mind.watch(lord);
        return mind;
    }

    private void watch(DeadLord lord) {
        if (tick == lord.tickCount) return;
        Vec3 now = goal(lord);
        int steps = tick == Integer.MIN_VALUE ? LENGTH : Mth.clamp(lord.tickCount - tick, 1, LENGTH);
        boolean fresh = seen[0] == null;
        tick = lord.tickCount;
        for (int i = 0; i < steps; i++) {
            System.arraycopy(seen, 0, seen, 1, LENGTH - 1);
            seen[0] = fresh || seen[1] == null ? now : seen[1].add(now.subtract(seen[1]).scale(FOLLOW));
        }
    }

    private static Vec3 goal(DeadLord lord) {
        Entity aim = lord.aim();
        if (aim != null) return aim.getEyePosition();
        return lord.getEyePosition().add(Vec3.directionFromRotation(lord.getXRot(), lord.yHeadRot).scale(AHEAD));
    }

    /** ago초 전에 상대가 있던 자리 (월드) */
    Vec3 look(double ago, float partial) {
        double back = Mth.clamp(ago * 20 + 1 - partial, 0, LENGTH - 1.001);
        int i = (int) back;
        return seen[i].add(seen[i + 1].subtract(seen[i]).scale(back - i));
    }
}
