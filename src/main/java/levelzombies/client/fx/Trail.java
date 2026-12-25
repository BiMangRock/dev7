package levelzombies.client.fx;

import levelzombies.client.myth.Held;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;

/** 휘두른 무기가 지나간 자리. 무기가 실제로 그려진 자리를 따라간다. */
final class Trail extends Effect {
    private record Mark(Vec3 tip, Vec3 inner, double at) {
    }

    private final LivingEntity owner;
    private final int edge;
    private final int core;
    private final double life;
    private final Deque<Mark> marks = new ArrayDeque<>();

    Trail(LivingEntity owner, int edge, int core, double life) {
        this.owner = owner;
        this.edge = edge;
        this.core = core;
        this.life = life;
    }

    @Override
    void draw(Painter painter, double time) {
        Held held = Held.of(owner.getId());
        if (held != null && owner.swinging) marks.addLast(new Mark(held.tip(), held.tip().add(held.hand().subtract(held.tip()).scale(0.45)), time));
        while (!marks.isEmpty() && time - marks.peekFirst().at > life) marks.removeFirst();
        if (marks.size() < 2) return;
        painter.beginColor();
        Mark last = null;
        for (Mark mark : marks) {
            // 손을 바꾸거나 순간이동한 사이는 잇지 않는다.
            if (last != null && mark.at - last.at < 0.12 && mark.tip.distanceToSqr(last.tip) < 9) {
                double old = 1 - (time - last.at) / life, fresh = 1 - (time - mark.at) / life;
                Vec3 lastMiddle = last.tip.add(last.inner).scale(0.5), middle = mark.tip.add(mark.inner).scale(0.5);
                band(painter, last.tip, mark.tip, lastMiddle, middle, core, core, old, fresh);
                band(painter, lastMiddle, middle, last.inner, mark.inner, edge, edge, old * 0.7, fresh * 0.7);
            }
            last = mark;
        }
        painter.end();
    }

    private static void band(Painter painter, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int outer, int inner, double old, double fresh) {
        painter.color(a, outer, old * 0.75);
        painter.color(b, outer, fresh * 0.75);
        painter.color(d, inner, fresh * 0.35);
        painter.color(c, inner, old * 0.35);
    }
}
