package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

import java.util.function.DoublePredicate;

/** 두 자리를 잇는 번개 줄기. 1초에 여러 번 모양이 바뀐다. */
final class Zap extends Effect {
    private static final int GLOW = 0xFFC01E;
    private static final int CORE = 0xFFFBD8;
    private static final double RATE = 14;

    private final Place start;
    private final Place end;
    private final int bends;
    private final double seed;
    private double spread = 6;
    private double grow = 0.08;
    private DoublePredicate on = time -> true;

    Zap(Place start, Place end, int bends, double width, double seed) {
        this.start = start;
        this.end = end;
        this.bends = bends;
        this.size = width;
        this.seed = seed;
    }

    Zap time(double from, double to) {
        this.from = from;
        this.to = to;
        return this;
    }

    /** 옆으로 꺾이는 폭 */
    Zap spread(double spread) {
        this.spread = spread;
        return this;
    }

    Zap when(DoublePredicate on) {
        this.on = on;
        return this;
    }

    @Override
    void draw(Painter painter, double time) {
        if (!on.test(time)) return;
        Vec3 a = start.at(time), gap = end.at(time).subtract(a);
        if (gap.lengthSqr() < 0.01) return;
        Vec3 side = Math.abs(gap.normalize().y) > 0.9 ? new Vec3(1, 0, 0) : gap.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(gap).normalize();
        double shape = Math.floor(time * RATE) * 31 + seed * 7;
        int shown = (int) Math.ceil(bends * clamp((time - from) / grow));
        double alpha = clamp((to - time) / 0.15);
        painter.beginColor();
        Vec3 last = a;
        for (int i = 1; i <= shown; i++) {
            Vec3 next = a.add(gap.scale(i / (double) bends));
            if (i < bends) {
                next = next.add(side.scale((random(shape + i) - 0.5) * 2 * spread)).add(up.scale((random(shape + i + 0.5) - 0.5) * 2 * spread));
            }
            painter.line(last, next, size * 3.4, GLOW, alpha * 0.45);
            painter.line(last, next, size, CORE, alpha);
            last = next;
        }
        painter.end();
    }
}
