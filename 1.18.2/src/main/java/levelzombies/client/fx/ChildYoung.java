package levelzombies.client.fx;

import levelzombies.child.Form;
import net.minecraft.world.phys.Vec3;

import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.sin;

/** 어른이 되기 전부터 쓰는 기술: 새싹의 폴짝, 아기의 던지기, 어린이의 재주 */
final class ChildYoung extends ChildStage.Piece {
    ChildYoung(ChildStage stage) {
        super(stage, 4.6);
    }

    @Override
    void draw(double a) {
        switch (stage.act()) {
            case HOP -> hop(a);
            case THROW -> toss(a);
            default -> trick(a);
        }
    }

    private void hop(double a) {
        Vec3 c = meUp(stage.tall() + 4), foe = body(0, a);
        int[] pollen = fire ? ORANGES : PINKS;
        double k = a - 0.62;
        if (k < 0) return;
        boom(c, k, 40, 22, pollen, 3, 0.5, 1.7, 1.3);
        if (fire) {
            if (stage.count() == 0) return;
            toss(c, foe, k / 0.5, ORANGES, 8, 9, 0.75);
            struck(0, a, k - 0.48);
            boom(foe, k - 0.48, 12, 16, ORANGES, 5, 0.5, 1);
        } else {
            motes(mix(me, own, 0.5), a, bump(0.6, 0.9, 1.9, 2.6, a), 34, 20, 28, pollen);
            toss(c, ownUp(20), k / 0.5, PINKS, 10, 9, 0.6);
            helix(own, a, ramp(0.7, 1.2, a), ramp(1.7, 2.3, a), 8, 34, PINKS);
        }
    }

    private void toss(double a) {
        int[] C = colors;
        Vec3 c = me.add(front(yaw).scale(5)).add(0, stage.tall() * 0.6, 0), foe = body(0, a), heart = ownUp(18);
        double u = (a - 0.5) / 0.45;
        if (u < 0) {
            orb(meUp(stage.tall() + 2), 2.4 * ramp(0.1, 0.4, a), C[0], C[1], a);
            return;
        }
        Form form = look.form();
        throwOrb(c, form == Form.YELLOW ? heart : foe, u, a, form == Form.RAINBOW ? new int[]{C[0], C[4]} : C);
        if (form != Form.YELLOW) struck(0, a, a - 0.95);
        if (form == Form.RAINBOW) {
            double v = clamp((a - 0.6) / 0.45);
            if (v < 1) orb(up(mix(c, heart, v), 9 * sin(v * PI)), 2.2, C[1], C[2], a);
            boom(heart, a - 1.05, 10, 14, new int[]{C[1], C[2]}, 6, 0.45, 1);
        }
        if (form == Form.WITHER) motes(feet(0, a), a, bump(0.95, 1.1, 2.2, 2.7, a), 26, 11, 38, C);
    }

    private void throwOrb(Vec3 from, Vec3 to, double u, double a, int[] tints) {
        if (u < 1) orb(up(mix(from, to, u), 9 * sin(u * PI)), 2.8, tints[0], tints[1], a);
        toss(from, to, u, tints, 9, 9, 0.5);
        boom(to, a - 0.95, 14, 16, tints, 2, 0.5, 1.1);
    }

    private void trick(double a) {
        int[] C = colors;
        Vec3 c = meUp(13), foe = body(0, a), heart = ownUp(18);
        double k = a - 0.75;
        switch (look.form()) {
            case RED -> {
                // 바람개비가 적을 지나갔다가 돌아온다.
                Vec3 way = flat(foe.subtract(c)).normalize(), far = foe.add(way.scale(10)), side = new Vec3(way.z, 0, -way.x);
                if (k > 0 && k < 1.5) {
                    double u = k / 1.45, z = ramp(0, 0.08, u) * (1 - ramp(0.92, 1, u));
                    Vec3 p = mix(c, far, sin(min(1, u) * PI)).add(side.scale(11 * sin(u * CIRCLE)));
                    for (int i = 0; i < 6; i++) for (int j = 0; j < 5; j++) {
                        double q = i * CIRCLE / 6 + a * 17 - j * 0.16, r = 2 + j * 1.9;
                        leaf(p.add(sin(q) * r, sin(a * 5 + i) * 0.5, cos(q) * r), 1.45, q, 0, (1.05 - 0.1 * j) * z, C[(i + j) % 4]);
                    }
                    for (int i = 1; i < 10; i++) {
                        double v = max(0, u - i * 0.02);
                        leaf(mix(c, far, sin(v * PI)).add(side.scale(11 * sin(v * CIRCLE))).add(3 * sin(i * 5), 3 * cos(i * 4), 0), a * 6 + i, i, a, 0.5 * z, C[i % 4]);
                    }
                }
                struck(0, a, a - 1.1);
                struck(1, a, a - 1.35);
                struck(0, a, a - 1.8);
                boom(foe, a - 1.1, 16, 24, C, 1);
            }
            case YELLOW -> {
                double g = ramp(0.75, 1.25, a) * (1 - ramp(3, 3.4, a));
                Vec3 f = land(mix(me, own, 0.55));
                toss(up(c, 8), f, k / 0.4, C, 8, 9, 0.75);
                sunny(f, g, 0.95, toEye(f));
                helix(own, a, ramp(1.2, 1.8, a), ramp(2.6, 3.1, a), 9, 38, GOLDS);
                motes(mix(f, own, 0.5), a, g, 30, 17, 40, 0xFFE468, 0xFFF8D0, 0xFFC830);
                boom(up(f, 6), a - 1.15, 18, 20, C, 4, 0.55, 1.5);
            }
            case TREE -> {
                double g = ramp(0.8, 1.2, a) * (1 - ramp(3, 3.4, a)) * (1 + 0.12 * bump(1.2, 1.28, 1.3, 1.5, a));
                Vec3 f = land(at(0, 0, -21));
                toss(up(c, 8), f, k / 0.35, C, 8, 9, 0.75);
                sapling(f, 2.5 * g, 0.3);
                boom(up(f, 10), a - 1.1, 20, 20, C, 4, 0.6, 1.5);
                boom(f.add(0, 15, -7), a - 1.75, 14, 20, C, 8, 0.55, 1.5);
                pop(f.add(0, 15, -7), a - 1.75, 34, 0xFFF0C8);
            }
            case WITHER -> {
                double u = clamp(k / 0.5);
                Vec3 head = stage.head(0, a);
                Vec3 p = u < 1 ? up(mix(up(c, 8), up(head, 2), u), 16 * sin(u * PI)) : head.add(1.5 * sin(a * 6), -1, 0);
                if (k > 0) boxRose(p, 1.1 * ramp(0, 0.1, u) * (1 - ramp(2.9, 3.2, a)), 0.85, u < 1 ? a * 4 : 0, BLACK_ROSE, 0);
                boom(head, a - 1.25, 20, 18, C, 5, 0.55, 1.5);
                struck(0, a, a - 1.25);
            }
            case RAINBOW -> {
                for (int i = 0; i < 3; i++) {
                    Vec3 goal = i == 0 ? foe : heart;
                    comet(up(c, 9), goal, (a - 0.75 - i * 0.22) / 0.42, THREE[i], 11, 5 * (i - 1), 0.95, 20);
                    burst(goal, a - 1.17 - i * 0.22, 7, 16, THREE[i], i * 4);
                }
                struck(0, a, a - 1.17);
                guard(me, a, bump(1.6, 1.9, 3.6, 4.3, a));
            }
            case RAGE -> {
                if (k > 0 && k < 1.6) {
                    Vec3 way = flat(foe.subtract(me)).normalize(), p = land(me.add(way.scale(min(1.2, k / 1.1) * 72)));
                    double z = bump(0, 0.12, 1.1, 1.5, k);
                    for (int i = 0; i < 46; i++) {
                        double h = i / 46.0, q = i * 1.1 + a * 14, r = 3 + 9 * h;
                        leaf(p.add(sin(q) * r, 1 + 27 * h, cos(q) * r), a * 9 + i, q, a * 4, 0.8 * z, C[i % 4]);
                    }
                }
                struck(0, a, a - 1.3);
                struck(1, a, a - 1.55);
                struck(2, a, a - 1.7);
            }
        }
    }
}
