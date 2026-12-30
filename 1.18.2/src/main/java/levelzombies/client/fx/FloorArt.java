package levelzombies.client.fx;

import com.mojang.math.Matrix4f;
import levelzombies.client.fx.Solid.Kind;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntUnaryOperator;

/** 장면을 쓰지 않는 곳에서 바닥에 블록 도안을 세우는 창구. 자리와 길이는 세계의 것이고, 그리지 못했으면 거짓을 돌려준다. */
public final class FloorArt {
    /** 떨어진 해가 땅에 박혀 있는 초 */
    public static final double BURIED = BossFigures.BURIED;

    private final Painter painter;

    public FloorArt(Matrix4f matrix, Camera camera) {
        painter = new Painter(Minecraft.getInstance().level, matrix, camera, Painter.newFloors());
    }

    /** 빛깔을 바꾸는 방법. 돌에는 쓰지 않는다. */
    public void dye(IntUnaryOperator dye) {
        painter.solids().dye = dye;
    }

    /** @param turn 나타난 뒤로 돈 각도 (라디안) */
    public boolean disc(String name, Vec3 place, double radius, double age, double left, double turn) {
        return left > 0 && age >= 0 && paint(place, () -> Solids.disc(painter, name, Vec3.ZERO, radius * 2 / Spot.UNIT, new Span(age, left, turn, false)));
    }

    public boolean road(String name, Vec3 start, Vec3 end, double half, double age, double left) {
        Vec3 way = end.subtract(start).multiply(1, 0, 1);
        double length = way.length();
        return left > 0 && age >= 0 && paint(start, () -> Solids.road(painter, name, Vec3.ZERO, Math.toDegrees(Math.atan2(-way.x, -way.z)), half * 2 / Spot.UNIT,
                length, length * Solid.out(age / 0.5), new Span(age, left, 0, false)));
    }

    /** 금테를 두른 두꺼운 색유리 한 칸 */
    public boolean pane(Vec3 place, double size, int color) {
        return paint(place, () -> {
            Solid g = painter.solids();
            if (!g.begin(Vec3.ZERO, 0, size / Spot.UNIT, 0)) return false;
            double half = size / 2;
            g.box(Kind.WATER, 0, 0.07, 0, size * 0.9, 0.14, size * 0.9, color);
            g.box(Kind.WATER, 0, 0.09, 0, size * 0.46, 0.14, size * 0.46, Solid.scale(color, 1.25), 0, Math.PI / 4, 0);
            for (int side = -1; side <= 1; side += 2) {
                g.box(Kind.SMOOTH, side * half * 0.95, 0.09, 0, size * 0.06, 0.18, size, 0xD8A02C);
                g.box(Kind.SMOOTH, 0, 0.09, side * half * 0.95, size, 0.18, size * 0.06, 0xD8A02C);
            }
            g.end();
            return true;
        });
    }

    private interface Work {
        boolean run();
    }

    private boolean paint(Vec3 place, Work work) {
        painter.moveTo(new Spot(place, 180, 1));
        Painter.setUp();
        boolean done = work.run();
        Painter.cleanUp();
        return done;
    }
}
