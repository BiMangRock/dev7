package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.fx.MedusaShapes.Hue;
import levelzombies.mob.Medusa;
import levelzombies.mob.MedusaCue;
import levelzombies.net.Show;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static levelzombies.client.fx.MedusaShapes.EARTH;
import static levelzombies.client.fx.MedusaShapes.NONE;
import static levelzombies.client.fx.MedusaShapes.glow;
import static levelzombies.client.fx.MedusaShapes.heap;
import static levelzombies.client.fx.MedusaShapes.fissures;
import static levelzombies.client.fx.MedusaShapes.shards;
import static levelzombies.client.fx.MedusaShapes.solid;
import static levelzombies.client.fx.Sculptor.clamp;
import static levelzombies.client.fx.Sculptor.dice;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.ramp;
import static levelzombies.client.fx.Sculptor.wrap;

/** 머리 뱀이 하나로 꼬인 거대한 뱀. 길 위에 마디를 하나씩 놓는다. 시각은 솟구친 때부터 잰다. */
final class GiantSnake {
    private static final String MODEL = "medusa_giant";
    private static final int SEGMENTS = 34;
    private static final double SIZE = 0.66, SMALL = 0.36, NECK = 21, SEGMENT = 17.5;
    /** 이보다 깊이 들어간 마디는 그리지 않는다. */
    private static final double BURIED = -34;
    /** 물려고 떨어지기 시작하는 때와, 자리를 정하는 때 (솟구친 뒤 초) */
    private static final double DROP = 1.35, AIM = (MedusaCue.GIANT_AIM - MedusaCue.GIANT_UP) / 20.0, HIT = 1.47;
    /** 자리가 정해지지 않으면 이때 사라진다. */
    private static final double LOST = 2;
    /** 지금 솟아 있는 뱀. 내리꽂히는 장면이 이어받는다. */
    private static final Map<Integer, GiantSnake> UP = new HashMap<>();

    private final SceneView view;
    private final Show show;
    private boolean isStruck;

    GiantSnake(SceneView view, Show show) {
        this.view = view;
        this.show = show;
    }

    /** 점들을 지나는 매끄러운 길. 양 끝은 곧게 이어진다. */
    private static final class Road {
        private static final int PARTS = 12;
        private final Vec3[] points;
        private final double[] far;

        private Road(double[]... keys) {
            int count = (keys.length - 1) * PARTS + 1;
            points = new Vec3[count];
            far = new double[count];
            for (int i = 0; i < count; i++) {
                int at = Math.min(i / PARTS, keys.length - 2);
                double u = i / (double) PARTS - at;
                double[] a = keys[Math.max(0, at - 1)], b = keys[at], c = keys[at + 1], d = keys[Math.min(keys.length - 1, at + 2)], p = new double[3];
                for (int q = 0; q < 3; q++) p[q] = 0.5 * (2 * b[q] + (c[q] - a[q]) * u + (2 * a[q] - 5 * b[q] + 4 * c[q] - d[q]) * u * u + (3 * b[q] - a[q] - 3 * c[q] + d[q]) * u * u * u);
                points[i] = new Vec3(p[0], p[1], p[2]);
                far[i] = i == 0 ? 0 : far[i - 1] + points[i].distanceTo(points[i - 1]);
            }
        }

        private Vec3 at(double distance) {
            int i = 0;
            while (i < points.length - 2 && far[i + 1] < distance) i++;
            return points[i].add(points[i + 1].subtract(points[i]).scale((distance - far[i]) / Math.max(1e-6, far[i + 1] - far[i])));
        }

        /** 이 점까지의 거리 */
        private double to(int key) {
            return far[key * PARTS];
        }
    }

    private interface Path {
        Vec3 at(double distance);
    }

    /** 턱을 벌린 정도(도), 고개, 갈기가 선 정도 */
    private record Look(double open, double nod, double mane) {
    }

    /** 길을 따라 head만큼 간 뱀을 놓는다. root가 참이면 길의 처음에서 자라 나온다. */
    private static void put(Sculptor stage, Path path, double head, double size, boolean root, Look look, double turned, double time) {
        stage.actor(MODEL, pose -> {
            pose.play("idle", time % 3);
            for (int i = 0; i < SEGMENTS; i++) {
                double at = head - (NECK + SEGMENT * i) * size;
                String bone = "s" + i;
                if (root && at < 0 || !place(pose, bone, path, at, size, turned, 0)) {
                    pose.scale(bone, 0.001);
                    continue;
                }
                if (root) pose.thin(bone, 0.35 + 0.65 * clamp(at / (50 * size)));
            }
            if (!place(pose, "head", path, head, size, turned, look.nod + look.open * 0.42)) pose.scale("head", 0.001);
            pose.turn("jaw", 0, -look.open);
            for (int i = 0; i < 9; i++) pose.turn("m" + i, 0, -38 * look.mane);
        }, NONE, 0, 0, 0, size, size, size);
    }

    private static boolean place(Sculpture.Pose pose, String bone, Path path, double at, double size, double turned, double nod) {
        Vec3 spot = path.at(at);
        if (spot.y < BURIED) return false;
        // turned만큼 돌아간 쪽이 앞이다.
        Vec3 way = path.at(at + 3).subtract(path.at(at - 3)), front = new Vec3(-Math.sin(turned), 0, -Math.cos(turned));
        double ahead = way.dot(front), side = way.x * -front.z + way.z * front.x;
        pose.place(bone, spot.scale(1 / size), Math.atan2(way.y, ahead) + Math.toRadians(nod), turned - Math.max(-0.6, Math.min(0.6, side / 9)) * Math.min(1, Math.abs(ahead) / 3));
        return true;
    }

    // ---- 장면 ----

    /** 머리 뱀이 하나로 꼬이며 뽑혀 나와 땅으로 파고든다. */
    Effect braid(Medusa medusa) {
        return new Sculptor(0.42, 8, (stage, a) -> {
            double f = a - 0.42;
            Vec3 root = MedusaScenes.grip(medusa, "head", 0, 80, 1);
            if (f < 2 && medusa.isAlive()) {
                Road road = new Road(new double[]{root.x, root.y, root.z}, new double[]{root.x * 0.7, root.y + 18, root.z - 8}, new double[]{0, 58, -26}, new double[]{0, 24, -31},
                        new double[]{0, -12, -32}, new double[]{0, -200, -34});
                put(stage, road::at, 250 * Math.pow(f, 1.5), SMALL, true, new Look(14, 0, 0.2), 0, a);
                if (f < 0.7) stage.air(air -> {
                    for (int i = 0; i < 60; i++) {
                        if (!Quality.keeps(i)) continue;
                        double u = clamp(f * 1.6 - 0.5 * dice(i, 1)), turn = i * 2.4 + f * 8, far = 13 * (1 - u), size = 2.6 * Math.sin(u * Math.PI);
                        glow(air, root.add(Math.sin(turn) * far, 26 * u, Math.cos(turn) * far - 6 * u), f * 7, turn, 0, size, size, size, Hue.JADE.main[i % 3]);
                    }
                });
            }
            Vec3 hole = new Vec3(0, 0, -31);
            stage.soil(ground -> {
                shards(ground, hole, f - 0.42, 50, 20, EARTH, 2, 1, 4, 1.5, 3.4, false);
                heap(ground, hole, ramp(0.36, 0.55, f) * (1 - ramp(6, 7, a)), 1, 12);
            });
        }).on(medusa);
    }

    private static Road hang() {
        return new Road(new double[]{0, -420, 0}, new double[]{0, -30, 0}, new double[]{0, 20, 1}, new double[]{0, 58, 6}, new double[]{0, 84, 0}, new double[]{0, 92, -20}, new double[]{0, 80, -38});
    }

    /** 땅을 터뜨리며 솟구쳐 내려다본다. */
    Effect rise() {
        UP.put(show.source(), this);
        Road hang = hang();
        view.weigh(SceneView.Weight.NEEDED);
        return new Sculptor(0, 6, (stage, g) -> {
            if (!isStruck && g < LOST) {
                double sink = 330 * ramp(LOST - 0.4, LOST, g);
                put(stage, d -> sway(hang.at(d), g, 0, d), head(hang, g) - sink, SIZE, false, look(g), 0, g);
                venom(stage, hang.at(hang.to(6)), g);
            }
            stage.soil(ground -> {
                shards(ground, NONE, g, 130, 38, EARTH, 5, 1, 4, 1.5, 3.4, false);
                heap(ground, NONE, ramp(0, 0.12, g) * (1 - ramp(4.6, 5.6, g)), 3, 19);
                fissures(ground, NONE, 1, 1 - ramp(3.6, 4.6, g));
                // 몸에서 흙이 흘러내린다.
                for (int i = 0; i < 40; i++) {
                    if (!Quality.keeps(i)) continue;
                    double u = wrap(g * 1.3 + dice(i, 1), 1), turn = i * 2.4, size = 2.6 * (1 - u) * (1 - ramp(1.2, 1.8, g)), far = 9 + 8 * u;
                    solid(ground, new Vec3(Math.sin(turn) * far, 70 * dice(i, 2) * (1 - u * u), Math.cos(turn) * far), u * 7, turn, u * 4, size, size, size, EARTH[i % 3]);
                }
            });
        });
    }

    /** 솟구치는 동안 머리가 간 거리 */
    private static double head(Road hang, double g) {
        double top = hang.to(6) - 4, up = 1 - Math.pow(1 - clamp(g / 0.55), 2.6);
        return mix(330, top, up) + 3 * Math.sin(g * 22) * (1 - ramp(0.5, 1, g)) - 14 * ramp(DROP - 0.35, DROP - 0.05, g);
    }

    private static Look look(double g) {
        return new Look(40 * ramp(0.35, 0.8, g) + 3 * Math.sin(g * 30) * ramp(0.6, 0.9, g), -12 * ramp(0.4, 0.8, g), 0.5 - 0.9 * ramp(0.3, 0.8, g));
    }

    private static Vec3 sway(Vec3 at, double g, double dropped, double distance) {
        double sway = (1 - dropped) * ramp(0.4, 0.8, g), high = clamp(at.y / 80);
        return at.add((5 * Math.sin(g * 3.4) * sway + 2.4 * dropped * Math.sin(distance * 0.06 - g * 8)) * high, 1.5 * Math.sin(g * 5) * sway * high, 0);
    }

    /** 송곳니에서 독이 떨어진다. */
    private static void venom(Sculptor stage, Vec3 head, double g) {
        if (g < 0.5) return;
        for (int side : new int[]{-1, 1}) {
            Vec3 fang = head.add(side * 5, -12, -20);
            stage.light(Sculptor.GLOW, 0, fang, 13).tint(Hue.JADE.eye).alpha(0.6);
            stage.soil(ground -> {
                for (int i = 0; i < 9; i++) {
                    double u = wrap(g * 1.7 + dice(i, side + 1), 1), size = 2.4 * (1 - u * 0.4);
                    glow(ground, new Vec3(fang.x, Math.max(0.8, fang.y - 96 * u * u), fang.z), 0, 0, 0, size * 0.7, size * 1.7, size * 0.7, Hue.JADE.main[i % 3]);
                }
            });
        }
    }

    /** 정한 자리로 내리꽂혀 물고, 몸이 그 뒤를 따라 땅속으로 들어간다. */
    Effect strike() {
        GiantSnake before = UP.remove(show.source());
        double turned = 0;
        if (before != null) {
            before.isStruck = true;
            // 솟아 있던 쪽에서 새로 정한 쪽으로 고개를 돌린다.
            Vec3 old = before.view.wayOf(new Vec3(0, 0, -16)), was = view.local(show.origin().add(old));
            turned = Math.atan2(-was.x, -was.z);
        }
        Vec3 spot = show.places().isEmpty() ? new Vec3(0, 0, -62) : view.local(show.places().get(0));
        double k = Math.max(30, -spot.z) / 62, low = spot.y, from = turned;
        Road hang = hang(), arch = new Road(new double[]{0, -420, 0}, new double[]{0, -30, 0}, new double[]{0, 20, 1}, new double[]{0, 58, -2 * k}, new double[]{0, 76, -20 * k},
                new double[]{0, 58 + low * 0.6, -46 * k}, new double[]{0, 16 + low, -60 * k}, new double[]{0, -40 + low, -64 * k}, new double[]{0, -900 + low, -68 * k});
        double bitten = arch.to(6) + 31, top = hang.to(6) - 4;
        view.weigh(SceneView.Weight.NEEDED);
        return new Sculptor(0, 5.4, (stage, time) -> {
            double g = time + AIM, s = g - DROP, m = ramp(0, 0.16, s), turn = from * (1 - ramp(0, 0.42, time));
            double head = s < 0 ? head(hang, g) : s < 0.17 ? mix(top - 14, bitten, Math.pow(s / 0.17, 1.4)) : bitten + 330 * (s - 0.17) * Math.min(1, 0.55 + s);
            Path path = distance -> {
                Vec3 at = sway(m <= 0 ? hang.at(distance) : m >= 1 ? arch.at(distance) : Sculptor.mix(hang.at(distance), arch.at(distance), m), g, m, distance);
                double cos = Math.cos(turn), sin = Math.sin(turn);
                return new Vec3(at.x * cos + at.z * sin, at.y, at.z * cos - at.x * sin);
            };
            if (g < 4.2) put(stage, path, head, SIZE, false, s < 0 ? look(g) : new Look(46 * (1 - ramp(0.12, 0.2, s)), 0, 0.4 + 0.6 * m), turn, g);
            if (s < 0) venom(stage, path.at(head), g);
            double hit = g - HIT;
            if (hit < 0) return;
            Vec3 floor = new Vec3(0, low, -62 * k);
            if (hit < 0.3) stage.light(Sculptor.GLOW, 0, floor.add(0, 10, 0), 60).tint(Hue.JADE.eye).alpha(0.9 * (1 - hit / 0.3));
            stage.soil(ground -> {
                Vec3 flat = new Vec3(floor.x, 0, floor.z);
                shards(ground, flat, hit, 120, 40, EARTH, 7, 1, 4, 1.5, 3.4, false);
                heap(ground, flat, ramp(0, 0.1, hit) * (1 - ramp(3, 4, hit)), 5, 20);
            });
        });
    }
}
