package levelzombies.mob;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 뱀이 지나온 길. 꼬리가 이 길을 그대로 따라간다. */
public final class Trail {
    private static final double LENGTH = 16;
    private static final double STEP = 0.06;

    /** @param way 태어나서 여기까지 기어온 거리 */
    private record Point(Vec3 place, double way) {
    }

    /** 새 자리가 뒤에 붙는다. */
    private final List<Point> points = new ArrayList<>();

    /** 곧게 뻗은 채로 시작한다. */
    private void lay(Vec3 place, Vec3 forward) {
        points.clear();
        for (double back = LENGTH; back >= 0; back -= 0.5) points.add(new Point(place.subtract(forward.scale(back)), -back));
    }

    void add(Vec3 place, Vec3 forward) {
        Point last = points.isEmpty() ? null : points.get(points.size() - 1);
        double moved = last == null ? Double.MAX_VALUE : last.place.distanceTo(place);
        if (moved > 6) {
            lay(place, forward);
            return;
        }
        if (moved < STEP) return;
        points.add(new Point(place, last.way + moved));
        while (points.size() > 2 && last.way - points.get(1).way > LENGTH) points.remove(0);
    }

    /** 뒤로 물러난다. 지나온 길을 되감아서 꼬리가 앞으로 접히지 않게 한다. */
    void retreat(Vec3 place) {
        while (points.size() > 2 && points.get(points.size() - 1).place.distanceToSqr(points.get(points.size() - 2).place) > place.distanceToSqr(points.get(points.size() - 2).place)) {
            points.remove(points.size() - 1);
        }
    }

    /** 지금 front에 있는 머리에서 길을 따라 back블록 뒤의 자리와, 그 자리까지 기어온 거리 */
    public Vec3 behind(Vec3 front, double back, double[] way) {
        Vec3 near = front;
        double left = back;
        double nearWay = points.isEmpty() ? 0 : points.get(points.size() - 1).way;
        for (int i = points.size() - 1; i >= 0; i--) {
            Point point = points.get(i);
            // 화면에서는 몸이 마지막 점보다 조금 뒤에 그려질 수 있다. 그때 되돌아가지 않게 한다.
            if (i == points.size() - 1 && i > 0 && front.distanceToSqr(points.get(i - 1).place) < point.place.distanceToSqr(points.get(i - 1).place)) continue;
            double gap = near.distanceTo(point.place);
            if (gap >= left && gap > 1.0E-6) {
                way[0] = nearWay + (point.way - nearWay) * left / gap;
                return near.lerp(point.place, left / gap);
            }
            left -= gap;
            near = point.place;
            nearWay = point.way;
        }
        way[0] = nearWay - left;
        if (points.size() < 2) return near;
        Vec3 tail = points.get(0).place.subtract(points.get(1).place);
        return tail.lengthSqr() < 1.0E-8 ? near : near.add(tail.normalize().scale(left));
    }
}
