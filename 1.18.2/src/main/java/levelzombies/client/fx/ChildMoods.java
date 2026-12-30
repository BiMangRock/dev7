package levelzombies.client.fx;

import levelzombies.child.Act;
import levelzombies.child.Age;
import levelzombies.child.ChildCue;
import net.minecraft.world.phys.Vec3;

import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

/** 싸움이 아닌 때의 장면: 태어나고, 먹고, 자라고, 배우고, 떠난다. */
final class ChildMoods extends ChildStage.Piece {
    private static final int[] MERCY = {0xFFFFFF, 0xFFE0EC, 0xFFEEB0, 0xFFC8DC};
    private static final String[] MARK = {".###.", "#...#", "....#", "..##.", "..#..", ".....", "..#.."};
    /** 쓰러진 아이가 꽃잎이 되기 시작하는 때 */
    private static final double SCATTERS = 2.6;

    private final ChildCue cue;
    private final double tall;

    ChildMoods(ChildStage stage, ChildCue cue) {
        super(stage, cue == ChildCue.LEAVING ? 8 : cue == ChildCue.SECRET ? 5 : 4.4);
        this.cue = cue;
        tall = stage.tall();
    }

    @Override
    void draw(double a) {
        int[] C = look.age() == Age.SPROUT ? fire ? ORANGES : PINKS : colors;
        switch (cue) {
            case BORN -> {
                Vec3 ground = land(me);
                dust(ground, a, 16);
                for (int i = 0; i < 14; i++) {
                    double k = clamp(a * 1.8), q = i * CIRCLE / 14;
                    if (a < 0.7) chip(ground.add(sin(q) * (4 + 10 * k), 9 * sin(min(1, k * 1.2) * PI) * (0.5 + dice(i, 3)), cos(q) * (4 + 10 * k)), a * 8 + i, i, 0, 2.6 * (1 - k), i % 3 > 0 ? 0x7C5A42 : 0x5C9C38);
                }
                gather(meUp(9), a, bump(0, 0.1, 0.3, 0.5, a), 30, 26, C);
                burst(meUp(9), a - 0.4, 16, 32, C, 3);
                helix(me, a, ramp(0.4, 1.2, a), ramp(1.8, 2.6, a), 9, 26, C);
                motes(me, a, bump(0.5, 0.9, 2.4, 3.4, a), 30, 16, 34, C);
            }
            case FED -> {
                // 세 번 베어 물 때마다 부스러기가 튄다.
                Vec3 mouth = me.add(front(yaw).scale(6)).add(0, tall * 0.45, 0);
                for (int i = 0; i < 3; i++) boom(mouth, a - 1.05 - 0.45 * i, 6, 8, C, i * 9, 0.35, 0.8);
                boom(meUp(tall * 0.8), a - 2.1, 26, 22, C, 7, 0.62, 1.6);
                pop(meUp(tall * 0.7), a - 2.1, 44, 0xFFF4D0);
                for (int i = 0; i < 3; i++) heart(me.add(8 * sin(i * 2.1), tall + 6 + 16 * lin(2.1, 3.6, a) + 3 * i, 8 * cos(i * 2.1)), 0.55 * bump(2.1 + 0.15 * i, 2.3 + 0.15 * i, 3, 3.6, a), toEye(me));
            }
            case GROWN -> grow(a, C, 46, 40 + 8 * look.age().ordinal());
            case CHANGED -> grow(a, C, 60, 46);
            case RANKED -> {
                gather(meUp(20), a, bump(0, 0.1, 0.4, 0.6, a), 40, 38, C);
                boom(meUp(18), a - 0.55, 50, 46, join(C, 0xFFE080), look.rank() * 5, 0.75, 1.8);
                pop(meUp(18), a - 0.55, 110, 0xFFF0C0);
                helix(me, a, ramp(0.5, 1.2, a), ramp(2.2, 3, a), 13, 50, join(C, 0xFFE080));
                // 솜씨의 단계만큼 큰 꽃송이가 머리 위에 떠오른다.
                for (int i = 0; i < look.rank(); i++) {
                    Vec3 c = meUp(tall + 16 + 1.5 * sin(a * 3 + i));
                    double turn = toEye(c), g = bump(0.6 + 0.15 * i, 0.9 + 0.15 * i, 3, 3.5, a);
                    bloom(c.add(cos(turn) * (i - (look.rank() - 1) / 2.0) * 13, 0, -sin(turn) * (i - (look.rank() - 1) / 2.0) * 13), -PI / 2, turn, 0, 1.4 * g, 0xFFD848);
                }
            }
            case LEARNED -> learn(a);
            case ROOM -> scroll(a, "child_scroll_memory", new int[]{0xFFE8A0, 0xFFC4DC, 0xB8A4FF, WHITE});
            case SECRET -> secret(a);
            case BLOCKED -> {
                Vec3 c = me.add(front(yaw).scale(12)).add(0, 15, 0);
                thing("child_leafguard", "open", 0.999, false, c, 0, yaw, 0, 0.92 * (1 + 0.12 * bump(0, 0.05, 0.07, 0.3, a)) * (1 - ramp(0.18, 0.34, a)));
                burst(c, a, 16, 34, SPROUTS, 3);
                boom(c, a - 0.2, 60, 46, SPROUTS, 6, 1, 2, 0.8);
                pop(c, a, 74, 0xF0FFD0);
            }
            case FLARE -> {
                // 적의 한가운데에서 불꽃 한 송이가 터진다.
                Vec3 c = Vec3.ZERO;
                gather(c, a, 1 - ramp(0, 0.12, a), 20, 20, ORANGES);
                burst(c, a, 20, 40, ORANGES, 3);
                for (int i = 0; i < 10; i++) {
                    double q = i * CIRCLE / 10 + a, r = 8 + 34 * (1 - Math.exp(-a * 4)), g = 1 - ramp(0.4, 1, a);
                    if (g > 0.03) plain("bloom_flame", (a * 12 + i * 3) % 8, c.add(sin(q) * r, 6 * sin(a * 3 + i), cos(q) * r), 11 * g).alpha(0.92);
                }
            }
            case FLAME_BLOOM -> {
                int[] hot = {0xFFC860, 0xFF8C30, 0xE85018, 0xFFF0A0};
                gather(meUp(22), a, bump(0, 0.15, 0.6, 0.8, a), 90, 48, hot);
                helix(me, a * 2, ramp(0.1, 0.7, a), ramp(1.6, 2.2, a), 13, 54, hot);
                burst(meUp(22), a - 0.75, 34, 64, hot, 4);
                pop(meUp(22), a - 0.75, 170, 0xFFC080);
                for (int i = 0; i < 12; i++) {
                    double q = i * CIRCLE / 12 + a * 1.6, r = 12 + 26 * ramp(0.7, 1.5, a), g = bump(0.5, 0.8, 1.6, 2.4, a);
                    if (g > 0.03) plain("bloom_flame", (a * 12 + i * 3) % 8, me.add(sin(q) * r, 8 + 12 * (i % 3) + 8 * a, cos(q) * r), 14 * g).alpha(0.92);
                }
                cinders(me, a, 60 * bump(0.6, 1, 3, 4, a), 16);
            }
            case MERCY -> {
                // 품에 지닌 용서의 꽃이 커다랗게 피어 아이를 감싼다.
                double end = ramp(1.7, 2.5, a), z = 0.4 * (0.6 + 0.35 * look.age().ordinal()) * (1 - end) * ramp(0, 0.3, a);
                actor("flower_mercy", bones -> bones.play("open", (float) (0.999 * ramp(0.3, 1.4, a) * bones.length("open")), false, 1), land(me), 0, 0.25 * a, z);
                motes(me, a, bump(0, 0.3, 2.4, 3.4, a), 50, 24, 52, WHITE, 0xFFE898, 0xFFC8DC);
                pop(meUp(tall * 0.55), a, 150, 0xFFF0E0);
                boom(meUp(tall * 0.55), a, 60, 58, MERCY, 8, 0.8, 2.6);
                helix(me, a, ramp(0.3, 1.2, a), ramp(2.4, 3.2, a), 12, 46, MERCY);
            }
            case LEAVING -> {
                double k = a - SCATTERS;
                boom(meUp(tall * 0.5), a, 18, 22, C, 2, 0.62, 1.5);
                for (int i = 0; i < 30; i++) {
                    double v = wrap(a * 0.8 + dice(i, 5), 1), g = bump(0, 0.3, 1.4, 1.8, k), r = 3 + 7 * dice(i, 7);
                    if (g > 0.02) leaf(me.add(sin(i * 2.4) * r + 10 * sin(i + a) * v, tall * 0.5 * dice(i, 8) + 26 * v, cos(i * 2.4) * r + 10 * cos(i + a) * v), a * 3 + i, i, a * 2, 0.7 * sin(v * PI) * g, C[i % C.length]);
                }
                rising(land(me), k - 0.6, C, 40);
                motes(land(me), a, bump(SCATTERS + 1, SCATTERS + 2, 6.6, 7.8, a), 16, 9, 24, join(C, 0xFFF0B0));
            }
            case FAREWELL -> {
                // 떠난 친구가 다시 꽃잎이 되어 하늘로 돌아간다.
                rising(me, a, ChildSecrets.GHOSTS, 60);
                boom(meUp(20), a, 40, 30, ChildSecrets.GHOSTS, 3, 0.7, 2.2);
                motes(me, a, 1 - ramp(1.5, 3, a), 34, 12, 60, ChildSecrets.GHOSTS);
                glowing(meUp(20), 0.3 * (1 - ramp(0, 1.4, a)), 0xB8D8FF, 66);
            }
            default -> { }
        }
    }

    /** 소용돌이치며 하늘로 올라가는 꽃잎 */
    private void rising(Vec3 at, double k, int[] C, int count) {
        if (k > 0) for (int i = 0; i < count; i++) {
            double v = k * 0.34 - 0.5 * dice(i, 11), q = i * 2.4 + v * 5;
            if (v > 0 && v < 1) leaf(at.add(sin(q) * (5 + 12 * v), 4 + 70 * v, cos(q) * (5 + 12 * v)), k * 2 + i, i, k * 3, 0.65 * sin(v * PI), C[i % C.length]);
        }
    }

    private void grow(double a, int[] C, int count, double power) {
        double g = ramp(0, 0.45, a);
        if (a < 0.5) for (int i = 0; i < 34; i++) {
            double q = i * 2.4 + a * 6, r = mixed(40, 11, g) * (0.8 + 0.3 * dice(i, 1));
            leaf(me.add(sin(q) * r, 2 + (tall + 5) * dice(i, 9) + 4 * sin(a * 3 + i), cos(q) * r), q, i, a * 3, 0.75, C[i % C.length]);
        }
        boom(meUp(tall * 0.6), a - 0.45, count, power, C, 9, 0.8, 2.2);
        burst(meUp(tall * 0.6), a - 0.45, 12, power * 0.8, C, 4);
        pop(meUp(tall * 0.6), a - 0.45, 70 + 16 * look.age().ordinal(), 0xFFF4D0);
        helix(me, a, ramp(0.5, 1.3, a), ramp(2, 2.8, a), 11, tall + 14, C);
    }

    /** 머리 위에서 주문서가 펼쳐졌다가 꽃잎이 되어 아이에게 스며든다. */
    private void scroll(double a, String model, int[] C) {
        Vec3 top = meUp(tall + 14 + 1.2 * sin(a * 2));
        double open = ramp(0.15, 0.9, a), gone = ramp(1.5, 2.3, a), g = ramp(0, 0.25, a);
        if (model != null) actor(model, model, bones -> {
            bones.play("open", (float) (0.999 * open * bones.length("open")), false, 1);
            if (bones.has("idle")) bones.add("idle", (float) a, true, 1);
        }, up(top, -4), 0, toEye(top), 0, 0.36 * g, 0.36 * g, 0.36 * g, gone);
        soak(a, top, C, g);
    }

    private void soak(double a, Vec3 top, int[] C, double g) {
        motes(up(top, -4), a, 0.8 * g * (1 - ramp(1.5, 2.3, a)), 26, 17, 30, C);
        for (int i = 0; i < 60; i++) {
            double v = (a - 0.7 - dice(i, 3) * 0.9) / 0.8, q = i * 2.4 + v * 5;
            if (v > 0 && v < 1) leaf(mix(top.add(14 * sin(i * 3), 16 * cos(i * 5), 0), meUp(tall * 0.6), v * v).add(5 * sin(q) * sin(v * PI), 0, 5 * cos(q) * sin(v * PI)), v * 8 + i, i, v * 5, 0.75 * sin(v * PI), C[i % C.length]);
        }
        burst(meUp(tall * 0.6), a - 2.3, 18, 36, join(C, 0xFFE080), 4);
        helix(me, a, ramp(1.6, 2.3, a), ramp(2.8, 3.5, a), 12, tall + 14, C);
    }

    private void learn(double a) {
        Act act = look.act();
        int[] C = ChildMoves.colorsOf(act);
        String model = switch (act) {
            case BLOOM -> "scroll_bloom_100";
            case STONE -> "scroll_stone_100";
            case JEST -> "scroll_jest_100";
            case WRAITH -> "scroll_wraith_100";
            case HOLY -> "scroll_holy_100";
            default -> null;
        };
        scroll(a, model, C);
        if (model != null) return;
        // 보고 배운 것은 주문서 대신 그 모양이 떠오른다.
        Vec3 top = meUp(tall + 14 + 1.2 * sin(a * 2));
        double g = bump(0, 0.3, 1.6, 2.1, a), turn = toEye(top);
        if (act == Act.ARROW) rod("child_seedarrow", top.add(-cos(turn) * 9, -9, sin(turn) * 9), at(cos(turn), 1, -sin(turn)), 0.8 * g);
        else thing("child_leafguard", "open", 0.999, false, top, 0, turn, 0, 0.5 * g);
    }

    /** 물음표가 뒤집히며 히든 기술의 꽃이 된다. */
    private void secret(double a) {
        int[] C = ChildSecrets.colorsOf(stage);
        Vec3 c = meUp(tall + 20 + 1.2 * sin(a * 3));
        double flip = ramp(0.85, 1.25, a), z = 1.6 * ramp(0, 0.25, a) * (1 - ramp(3.6, 4.2, a)), turn = toEye(c) + (flip < 0.5 ? flip : flip - 1) * PI;
        Vec3 X = at(cos(turn), 0, -sin(turn));
        if (flip < 0.5) {
            for (int j = 0; j < 7; j++) for (int i = 0; i < 5; i++)
                if (MARK[j].charAt(i) == '#') slab(c.add(X.scale((2 - i) * 1.9 * z)).add(0, (3 - j) * 1.9 * z, 0), 0, turn, 0, 1.95 * z, 1.95 * z, 1.3 * z, j < 3 ? 0xFFE080 : 0xFFC040);
        } else {
            for (int j = 0; j < 5; j++) {
                double q = j * CIRCLE / 5 + a * 0.6;
                bloom(c.add(X.scale(sin(q) * 4.6 * z)).add(0, cos(q) * 4.6 * z, 0), -PI / 2, turn, 0, 0.95 * z, C[j % C.length]);
            }
            bloom(c.add(front(turn).scale(0.8)), -PI / 2, turn, 0, 0.95 * z, 0xFFE080);
        }
        gather(c, a, bump(0.2, 0.4, 0.8, 1, a), 60, 44, C);
        burst(c, a - 1.05, 24, 44, C, look.act().ordinal());
        helix(me, a, ramp(1.1, 1.9, a), ramp(3, 3.8, a), 13, 50, C);
        for (int i = 0; i < 30; i++) {
            double v = wrap(a * 0.5 + dice(i, 2), 1), q = i * 2.4, r = 30 * sqrt(dice(i, 4));
            leaf(me.add(sin(q) * r, 60 * (1 - v), cos(q) * r), a * 3 + i, i, a, 0.6 * bump(1.2, 1.6, 3.4, 4.4, a) * min(1, 6 * v) * max(0, min(1, 6 * (1 - v))), C[i % C.length]);
        }
    }
}
