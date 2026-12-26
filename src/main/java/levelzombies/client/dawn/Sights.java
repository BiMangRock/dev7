package levelzombies.client.dawn;

import levelzombies.client.mob.BoneModel;
import levelzombies.dawn.DawnPriest;
import levelzombies.net.Vision;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.dawn.Brush.CREAM;
import static levelzombies.client.dawn.Brush.GLASS;
import static levelzombies.client.dawn.Brush.GOLD;
import static levelzombies.client.dawn.Brush.LIGHT;
import static levelzombies.client.dawn.Brush.PALE;
import static levelzombies.client.dawn.Brush.SOUL;
import static levelzombies.client.dawn.Brush.WHITE;
import static levelzombies.client.dawn.Brush.hash;
import static levelzombies.client.dawn.Brush.lin;
import static levelzombies.client.dawn.Brush.mix;
import static levelzombies.client.dawn.Brush.ramp;
import static levelzombies.client.dawn.Brush.swell;

/** 여명 교단의 스킬마다 보이는 빛. 시간은 서버의 스킬과 같다. */
final class Sights {
    private static final double SKY = 420;

    private Sights() {
    }

    /** 화면에 그릴 것이 없는 알림이면 null */
    @Nullable
    static Sight of(Vision vision) {
        return switch (vision.kind()) {
            case OPEN -> new Open(vision);
            case HUBRIS -> new Hubris(vision);
            case LANE -> new Lane(vision);
            case TOTEM -> new Totem(vision);
            case VOW -> new Vow(vision);
            case BOLTS -> new Bolts(vision);
            case SMITE -> new Smite(vision);
            case PILLAR -> new Pillar(vision);
            case SOULS -> new Souls(vision);
            case SPEARS -> new Spears(vision);
            case GLASS -> new Glass(vision);
            case BLIND -> new Blind(vision);
            case MIRRORS -> new Mirrors(vision);
            case PRISMS -> new Prisms(vision);
            case PRISM_FAIL -> new Fail(vision);
            case ECHO -> new Echo(vision);
            case GENESIS -> new Genesis(vision);
            case RISE -> new Rise(vision);
            case END -> new End(vision);
            case CUT -> new Cut(vision);
            case PUSHED -> new Pushed(vision);
            case EMPOWERED -> new Empowered(vision);
            case LIFT -> new Lift(vision);
            default -> null;
        };
    }

    // ---- 함께 쓰는 빛 ----

    /** 바닥의 문양이 커지다가 하늘에서 빛기둥이 꽂힌다. w는 떨어지는 순간부터 잰 시간 */
    static void pillar(Brush b, double x, double y, double z, double radius, double w, double seed, double warn, double strength) {
        double k = ramp(-warn, -warn * 0.55, w);
        if (w < 1.5) b.sigil(x, z, radius * k * (1 + 0.12 * ramp(0, 0.3, w)), GOLD, w < 0 ? 1.1 + 0.5 * Math.sin(b.clock * 12) * ramp(-0.5, 0, w) : 1.5 * (1 - lin(0, 1.4, w)), b.clock * 1.2, y + 0.5);
        if (w < 0) b.beam(x, z, radius * 0.1 + radius * 0.9 * (1 - k), SKY, CREAM, 0.3 * k, y, b.clock);
        if (w > -0.08 && w < 1) {
            double fall = lin(-0.08, 0.02, w), e = strength * Math.pow(1 - lin(0.12, strength < 1 ? 0.7 : 1, w), 1.6), low = y + SKY * (1 - fall);
            b.beam(x, z, radius * (0.9 + 0.15 * w), SKY, GOLD, 1.1 * e, low, b.clock);
            b.beam(x, z, radius * 0.62 * e + 1, SKY, CREAM, 1.2 * e, low, -b.clock);
            b.beam(x, z, radius * 0.3 * e + 0.5, SKY, WHITE, 1.5 * e, low, 0);
            b.glow(x, y + 10, z, radius * 6, CREAM, 1.2 * strength * (1 - lin(0, 0.5, w)));
        }
        b.ring(x, z, w, radius * 2.3, LIGHT, 30, 0.7, 3.4);
        b.burst(x, y + 3, z, w, LIGHT, 32, 14, 0.8, 2.4, seed);
        b.falling(x, z, w - 0.05, 4, radius, 40, seed * 13, 2.8);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double k) {
        return a.add(b.subtract(a).scale(k));
    }

    // ---- 이야기 ----

    private static final class Open extends Sight {
        Open(Vision vision) {
            super(vision, 9, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = swell(0.1, 6, u);
            Vec3 boss = boss(b);
            b.beam(0, 0, 40 * k, SKY, GOLD, 0.9 * k);
            b.beam(0, 0, 22 * k, SKY, CREAM, 0.7 * k, 0, -b.clock * 0.4);
            b.sigil(0, 0, 62 * ramp(1, 3.4, u) * (1 - ramp(6, 7.6, u)), GOLD, 1.1, b.clock * 0.4);
            b.glow(boss.x, boss.y + 40, boss.z, 260, CREAM, 0.7 * k);
            b.falling(0, -20, u - 1.4, 40, 110, 90, 6, 5);
        }
    }

    private static final class Rise extends Sight {
        Rise(Vision vision) {
            super(vision, 14, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(3.6, 5, u) * (1 - ramp(8.3, 9.3, u)), m = u - 4.5, pulse = 1 + 0.06 * Math.sin(b.clock * 20);
            Vec3 boss = boss(b);
            b.beam(0, 0, 40 * k * pulse, SKY, GOLD, 1.1 * k);
            b.beam(0, 0, 20 * k, SKY, WHITE, 0.7 * k);
            b.sigil(0, 0, 84 * k, GOLD, 1.2, b.clock * 0.5);
            b.sigil(0, 0, 54 * k, WHITE, 0.8, -b.clock);
            if (u < 7.2) b.glow(boss.x, boss.y + 44, boss.z, 120 * ramp(2.8, 4.4, u) + 1, WHITE, 1.3);
            double white = swell(5.8, 8.6, u);
            b.glow(0, 60, 0, 620 * white, WHITE, 1.4 * white);
            if (m > 0 && m < 3) mask(b, m);
            for (int i = 0; i < 80; i++) {
                double q = (b.clock * 0.5 + hash(i)) % 1, a = hash(i * 3) * 6.28 + q * 3, r = 60 * (1 - q * 0.7) * k;
                b.bit(Math.sin(a) * r, q * 170, Math.cos(a) * r, 3 * Math.sin(q * Math.PI) * k, LIGHT[i % 4], q * 7);
            }
            double w = u - 8.4;
            b.burst(0, 80, 0, w, LIGHT, 150, 120, 1.4, 5, 0);
            b.ring(0, 0, w, 190, LIGHT, 90, 1.2, 5);
            b.falling(0, -38, w, 70, 140, 110, 7, 5);
        }

        /** 벗겨진 가면이 바닥에 떨어져 흩어진다. */
        private void mask(Brush b, double m) {
            double y = Math.max(2, 44 + 14 * m - 21 * m * m), front = Math.toRadians(yaw()), far = 8 + 13 * m;
            boolean landed = y <= 2;
            double spread = landed ? 1 + Math.min(1, m - 1.1) * 3 : 1;
            for (int i = -3; i <= 3; i++) {
                for (int j = -4; j <= 3; j++) {
                    if (Math.abs(i) == 3 && Math.abs(j) > 2) continue;
                    double side = i * 1.05 * spread, deep = far + j * 1.05 * (landed ? spread : Math.sin(m * 3)), high = y + (landed ? 0 : j * 1.05 * Math.cos(m * 3));
                    b.bit(-Math.sin(front) * deep + Math.cos(front) * side, high, Math.cos(front) * deep + Math.sin(front) * side, 1.25 * (1 - ramp(2.2, 3, m)), (i + j) % 5 == 0 ? CREAM : WHITE, 0);
                }
            }
        }
    }

    private static final class End extends Sight {
        End(Vision vision) {
            super(vision, 15, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(1.4, 3, u) * (1 - ramp(9.6, 11.4, u));
            Vec3 boss = boss(b);
            b.beam(boss.x, boss.z, 54 * k, SKY, CREAM, 0.8 * k, 0, b.clock * 0.25);
            b.beam(boss.x, boss.z, 26 * k, SKY, CREAM, 0.4 * k, 0, -b.clock * 0.3);
            b.sigil(boss.x, boss.z, 90 * k, GOLD, 0.9, b.clock * 0.3, 0.5);
            b.glow(boss.x, boss.y + 60, boss.z, 380, WHITE, 0.8 * k);
            b.falling(boss.x, boss.z, u - 1.5, 60, 130, 120, 4, 6);
            b.falling(boss.x, boss.z, u - 6.4, 50, 130, 120, 9, 6);
        }
    }

    /** 종을 울린 자리에서 하늘로 들어 올리는 빛 */
    private static final class Lift extends Sight {
        Lift(Vision vision) {
            super(vision, 4, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0, 1.2, u) * (1 - ramp(2.8, 3.8, u));
            b.beam(0, 0, 90 * k, 900, GOLD, 1.6 * k);
            b.beam(0, 0, 40 * k, 900, CREAM, 1.2 * k, 0, -b.clock * 0.4);
            b.sigil(0, 0, 100 * k, GOLD, 1.2, b.clock * 0.6);
            for (int i = 0; i < 70; i++) {
                double q = (b.clock * 0.7 + hash(i)) % 1, a = i * 2.4, r = 90 * hash(i * 3) * k;
                b.bit(Math.sin(a) * r, q * 220, Math.cos(a) * r, 4 * Math.sin(q * Math.PI) * k, LIGHT[i % 4], q * 6);
            }
        }
    }

    /** 피 대신 빛이 샌다. */
    private static final class Cut extends Sight {
        private Vec3 place;

        Cut(Vision vision) {
            super(vision, 0.6, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b);
            if (place == null) {
                Vec3 way = boss.scale(-1).multiply(1, 0, 1).normalize();
                double size = isTitan() ? 1.8 : 1;
                place = way.scale(8 * size).add(0, (24 + 14 * (hash(start) - 0.5)) * size, 0);
            }
            Vec3 at = boss.add(place);
            double k = 1 - lin(0, 0.5, u);
            b.glow(at, 40, WHITE, k);
            for (int i = 0; i < 5; i++) {
                double a = i * 1.26 + hash(start + i) * 0.8, r = 6 + 14 * hash(start * 3 + i);
                b.ray(at, at.add(Math.cos(a) * r, Math.sin(a) * r, Math.sin(a * 2) * r * 0.4), 1.2, CREAM, k);
            }
            b.burst(at.x, at.y, at.z, u, LIGHT, 16, 9, 0.5, 1.6, start);
        }
    }

    private static final class Pushed extends Sight {
        Pushed(Vision vision) {
            super(vision, 0.6, false);
        }

        @Override
        void draw(Brush b, double u) {
            b.glow(0, 0, 0, 40, CREAM, 0.8 * (1 - lin(0, 0.4, u)));
            for (int i = 0; i < 10; i++) {
                double a = i * 0.63, r = 4 + 40 * u;
                b.bit(Math.cos(a) * r, Math.sin(a) * r * 0.6, Math.sin(a * 2) * 6, 2 * (1 - lin(0, 0.6, u)), LIGHT[i % 4], u * 6);
            }
        }
    }

    /** 상인의 기도를 받은 교주가 한동안 더 뜨겁게 빛난다. */
    private static final class Empowered extends Sight {
        Empowered(Vision vision) {
            super(vision, 10, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 at = boss(b);
            double left = 1 - lin(9, 10, u), tall = isTitan() ? 52 : 30;
            b.glow(at.x, at.y + tall, at.z, 170, GOLD, (0.6 + 0.12 * Math.sin(b.clock * 6)) * ramp(0, 0.3, u) * left);
            b.glow(at.x, at.y + tall, at.z, 260, CREAM, 1 - lin(0, 0.6, u));
            for (int i = 0; i < 2; i++) b.sigil(at.x, at.z, 44 + 16 * i, CREAM, 0.7 * left, b.clock * (i == 0 ? 0.8 : -0.6), at.y + 1);
            b.ring(at.x, at.z, u, 110, LIGHT, 90, 1.1, 4.4);
            b.burst(at.x, at.y + tall, at.z, u, LIGHT, 70, 60, 1.2, 3.4, 4);
        }
    }

    // ---- 1페이즈 ----

    /** 머리 위의 황금 천칭 */
    private static final class Hubris extends Sight {
        private static final int[] LOOT = {0x5CDCD4, 0xFFD23C, 0x4A4048, 0xB070FF};

        Hubris(Vision vision) {
            super(vision, 9.4, true);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 man = subject(b), boss = boss(b);
            double k = ramp(0.7, 1.6, u) * (1 - ramp(7.4, 8, u)), y = man.y + 41 + 16 * (1 - ramp(0.7, 1.6, u));
            // 스프링처럼 출렁이며 기운다.
            double t = Math.max(0, u - 1.7), tilt = 22 * (1 - Math.exp(-1.2 * t) * Math.cos(3.6 * t)), radians = Math.toRadians(tilt);
            BoneModel scales = Brush.still("dawn_scales");
            scales.bone("beam").rotation[2] = (float) -tilt;
            scales.bone("pan_r").rotation[2] = (float) tilt;
            scales.bone("pan_l").rotation[2] = (float) tilt;
            b.model("dawn_scales", new Vec3(man.x, y, man.z), 0, 0, 0.4 * k);
            b.glow(man.x, y + 25, man.z, 90 * k, GOLD, 0.7 * k);
            double panX = man.x - Math.cos(radians) * 13.2, panY = y + 8.6 - Math.sin(radians) * 13.2;
            for (int i = 0; i < 9; i++) {
                double q = lin(1.3 + i * 0.16, 1.75 + i * 0.16, u);
                if (q > 0) b.bit(panX + (hash(i) - 0.5) * 6, mix(panY + 40, panY + i % 3 * 1.6, q * q), man.z + (hash(i * 3) - 0.5) * 6, 3 * k, LOOT[i % 4], i + (1 - q) * 6);
            }
            b.sigil(man.x, man.z, 21 * k, GOLD, 1.1, -b.clock * 0.6, man.y + 0.5);
            for (int i = 0; i < 18; i++) {
                double q = 1 - (b.clock * 1.1 + hash(i)) % 1, a = i * 2.4;
                b.bit(man.x + Math.sin(a) * 15, man.y + 4 + q * 60, man.z + Math.cos(a) * 15, 2.4 * k * Math.sin(q * Math.PI), LIGHT[i % 3], 0);
            }
            b.glow(boss.x, boss.y + 30, boss.z, 60, CREAM, k * 0.7);
        }
    }

    private static final class Lane extends Sight {
        private static final double WARN = 1.9;

        Lane(Vision vision) {
            super(vision, WARN + 1, true);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - WARN, angle = vision.number(), t = ramp(-WARN, -1.3, w);
            if (w < 0) {
                b.lane(0, 0, angle, 30 * t, 0.5, 440, GOLD, 0.4 + 0.25 * Math.sin(b.clock * 12) * ramp(-0.5, 0, w));
                for (int side = -1; side <= 1; side += 2) b.lane(Math.cos(angle) * 15 * t * side, -Math.sin(angle) * 15 * t * side, angle, 1.6, 0.5, 440, PALE, 1);
                return;
            }
            double e = Math.pow(1 - lin(0.1, 0.9, w), 1.5);
            b.lane(0, 0, angle, 28 * e, 56 * e + 6, 440, GOLD, 0.4 * e);
            b.lane(0, 0, angle, 13 * e, 74 * e + 6, 440, WHITE, 0.4 * e);
            for (int i = -8; i <= 8; i++) {
                double x = Math.sin(angle) * i * 26, z = Math.cos(angle) * i * 26;
                b.glow(x, 10, z, 70, CREAM, 0.4 * e);
                b.burst(x, 3, z, w, LIGHT, 22, 5, 0.8, 2.8, i);
            }
        }
    }

    /** 손에 든 토템이 하얗게 탄다. 넣으면 end가 정해진다. */
    static final class Totem extends Sight {
        private double end = Double.MAX_VALUE;

        Totem(Vision vision) {
            super(vision, 7, true);
        }

        void stop(double u) {
            end = Math.min(end, u);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 man = subject(b), boss = boss(b);
            double k = ramp(0, 0.4, u) * (1 - ramp(end, end + 0.4, u));
            double front = Math.toRadians(yaw());
            Vec3 finger = boss.add(-Math.sin(front) * 20 - Math.cos(front) * 7, 32, Math.cos(front) * 20 - Math.sin(front) * 7), hand = man.add(0, isMine() ? 14 : 20, 0);
            b.ray(finger, hand, 5 + Math.sin(b.clock * 22), GOLD, 0.7 * k);
            b.ray(finger, hand, 2, WHITE, 1.2 * k);
            b.glow(finger, 42, CREAM, k);
            if (!isMine()) b.glow(hand, 66 + 8 * Math.sin(b.clock * 15), WHITE, 1.1 * k);
            for (int i = 0; i < 46; i++) {
                double q = (b.clock * 1.7 + hash(i)) % 1, a = i * 2.4, r = (isMine() ? 14 : 6) * (1 - q * 0.7);
                b.bit(hand.x + Math.sin(a) * r, hand.y - 3 + q * 24, hand.z + Math.cos(a) * r, 3.4 * (1 - q) * k, i % 3 > 0 ? WHITE : i % 2 > 0 ? SOUL[1] : CREAM, q * 6);
            }
            b.burst(man.x, man.y + 20, man.z, u - end, LIGHT, 16, 14, 0.5, 1.8, 0);
        }
    }

    /** 대성당의 종과 도는 룬 고리 */
    private static final class Vow extends Sight {
        private static final double[] BELLS = {1.6, 3.4, 5.2, 7};

        Vow(Vision vision) {
            super(vision, 11, true);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b);
            double k = ramp(0.3, 1.4, u) * (1 - ramp(9.3, 10.3, u)), q = u - 1.6, size = isTitan() ? 1.7 : 1;
            double swing = q > -0.3 && u < 10.1 ? Math.sin(q * 3.49 + 0.3) * 26 * ramp(-0.3, 0.3, q) * (1 - ramp(8.6, 10, u)) : 0;
            Vec3 bell = boss.add(0, 104 * Math.min(1.35, size) + 240 * (1 - k), 0);
            BoneModel bones = Brush.still("dawn_bigbell");
            bones.bone("sw").rotation[2] = (float) swing;
            bones.bone("cl").rotation[2] = (float) (-swing * 0.7);
            b.model("dawn_bigbell", bell, 0, 0, 0.9 * k);
            b.glow(bell.x, bell.y + 36, bell.z, 190, GOLD, 0.5 * k);
            double e = ramp(1.2, 1.9, u) * (1 - ramp(8.8, 9.4, u));
            Vec3 middle = boss.add(0, 36 * size, 0);
            b.seal(middle, 46 * e * size, Math.PI / 2 - 0.3, 0.2, b.clock * 0.9, WHITE, 0.95 * e);
            b.seal(middle, 39 * e * size, Math.PI / 2 + 0.45, -0.35, -b.clock * 1.2, CREAM, 0.95 * e);
            b.seal(middle, 52 * e * size, 0.25, 0.2 + b.clock * 0.4, b.clock * 0.6, GOLD, 0.95 * e);
            b.dome(middle.add(0, -4, 0), 40 * e * size, WHITE, 0.4 * e);
            for (double at : BELLS) {
                double w = u - at;
                if (w <= 0 || w >= 1.7) continue;
                double r = w * 170, o = Math.pow(1 - w / 1.7, 1.4);
                b.sigil(boss.x, boss.z, r, WHITE, 0.9 * o, b.clock);
                b.seal(bell.add(0, 26, 0), r * 0.6, Math.PI / 2, 0, -b.clock, GOLD, 0.8 * o);
            }
        }
    }

    /** 네 줄기씩 0.3초마다 떨어지는 벼락 */
    private static final class Bolts extends Sight {
        Bolts(Vision vision) {
            super(vision, 5.4, false);
        }

        @Override
        void draw(Brush b, double u) {
            for (int i = 0; i < vision.places().size(); i++) {
                Vec3 place = b.local(vision.places().get(i));
                pillar(b, place.x, place.y, place.z, vision.number() * 16 + 1, u - 1.1 - i / 4 * 0.3, i, 1.1, 0.45);
            }
        }
    }

    /** 정수리에 내리꽂히는 황금 벼락 */
    private static final class Smite extends Sight {
        Smite(Vision vision) {
            super(vision, 0.8, false);
        }

        @Override
        void draw(Brush b, double u) {
            double e = 1 - lin(0.1, 0.75, u), seed = Math.floor(u * 14) + 9;
            for (int n = 0; n < 3; n++) {
                Vec3 from = new Vec3((hash(seed + n) - 0.5) * 60, 330, (hash(seed + n * 3) - 0.5) * 60);
                for (int i = 1; i <= 9; i++) {
                    double k = i / 9.0;
                    Vec3 to = i == 9 ? Vec3.ZERO : new Vec3(mix(from.x, 0, k * 0.5) + (hash(seed * 3 + i + n * 11) - 0.5) * 34 * (1 - k), 330 * (1 - k), mix(from.z, 0, k * 0.5) + (hash(seed * 5 + i + n * 7) - 0.5) * 34 * (1 - k));
                    b.ray(from, to, (n > 0 ? 3.5 : 8) * e, GOLD, 1.2 * e);
                    b.ray(from, to, (n > 0 ? 1.5 : 3.5) * e, WHITE, 1.6 * e);
                    from = to;
                }
            }
            b.beam(0, 0, 15, SKY, CREAM, e);
            b.glow(0, 14, 0, 190, CREAM, 1.4 * e);
            b.ring(0, 0, u, 60, LIGHT, 46, 0.7, 4);
            b.sigil(0, 0, 26, GOLD, 1.6 * e, b.clock * 2);
        }
    }

    private static final class Pillar extends Sight {
        private static final double WARN = 1.1;

        Pillar(Vision vision) {
            super(vision, WARN + 3, false);
        }

        @Override
        void draw(Brush b, double u) {
            pillar(b, 0, 0, 0, vision.number() * 16, u - WARN, start, WARN, 1);
        }
    }

    /** 죽인 짐승의 영혼 다섯이 에워싼다. */
    static final class Souls extends Sight {
        private static final String[] KINDS = {"sheep", "cow", "pig", "chicken", "zombie"};
        private double free = Double.MAX_VALUE;
        private double turn;
        private double last;

        Souls(Vision vision) {
            super(vision, 11, true);
        }

        void stop(double u) {
            free = Math.min(free, u);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 man = subject(b);
            double on = ramp(0.3, 1.3, u), up = ramp(free, free + 2, u), tie = ramp(1.1, 1.6, u) * (1 - ramp(free - 0.1, free + 0.3, u));
            turn += (u - last) * (u < free ? 0.55 : 0.12);
            last = u;
            double r = u < 1.2 ? 58 - 14 * ramp(0, 1.2, u) : 44 - 19 * ramp(1.2, 4.4, Math.min(u, free)) + 10 * up;
            for (int i = 0; i < 5; i++) {
                double a = turn + i * 1.2566, x = man.x + Math.sin(a) * r, z = man.z + Math.cos(a) * r, y = man.y + 5 * (1 - on) + 170 * Math.pow(up, 1.7) + 2, size = on * (1 - ramp(free + 1.1, free + 2, u));
                String name = "dawn_soul_" + KINDS[i];
                Brush.still(name).play("idle", (float) (b.clock + i), true, 1);
                b.model(name, new Vec3(x, y, z), Math.toDegrees(a), 0, size);
                b.glow(x, y + 14, z, 56, SOUL[1], 0.55 * size);
                b.sigil(x, z, 11, SOUL[1], 0.8 * on * (1 - up), b.clock, man.y + 0.5);
                if (up > 0) b.beam(x, z, 9, 300, SOUL[1], 0.6 * Math.sin(Math.PI * up), man.y, b.clock);
                Vec3 from = new Vec3(x, man.y + 15, z), to = man.add(0, 12 + 5 * Math.sin(i * 2), 0);
                b.ray(from, to, 1.6, SOUL[1], 0.9 * tie);
                for (int j = 0; j < 9; j++) {
                    double q = (b.clock * 0.7 + j / 9.0) % 1;
                    Vec3 bead = lerp(from, to, isMine() ? q * 0.7 : q);
                    b.bit(bead.x, bead.y + Math.sin(q * Math.PI) * 7, bead.z, 2.2 * tie, SOUL[j % 3], j);
                }
            }
            for (int j = 0; j < 3; j++) b.seal(man.add(0, 7 + j * 7, 0), 11 + 1.5 * Math.sin(b.clock * 5 + j), Math.PI / 2, 0, b.clock * (j % 2 > 0 ? 2 : -2), SOUL[1], 1.1 * tie);
            b.burst(man.x, man.y + 14, man.z, u - free, SOUL, 36, 40, 0.9, 2.6, 0);
        }
    }

    /** 부채꼴로 떠 있다가 하나씩 날아가는 창 일곱 */
    static final class Spears extends Sight {
        private static final double FIRST = 1.75;
        private static final double GAP = 0.42;
        private static final double SPEED = 320;

        private final Map<Integer, Vec3> aims = new HashMap<>();
        private final Vec3[] froms = new Vec3[7];

        Spears(Vision vision) {
            super(vision, 7.6, true);
        }

        void aim(int index, Vec3 place) {
            aims.put(index, place);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b);
            double radians = Math.toRadians(yaw()), size = isTitan() ? 1.7 : 1;
            Vec3 front = new Vec3(-Math.sin(radians), 0, Math.cos(radians)), side = new Vec3(-front.z, 0, front.x);
            for (int i = 0; i < 7; i++) {
                double fan = Math.toRadians((i - 3) * 24), k = ramp(0.2 + i * 0.1, 0.75 + i * 0.1, u), at = FIRST + i * GAP, w = u - at;
                if (k <= 0) continue;
                Vec3 aim = aims.get(i) == null ? null : b.local(aims.get(i));
                if (froms[i] == null || w < 0) froms[i] = boss.add(side.scale(Math.sin(fan) * 46 * size)).subtract(front.scale(12)).add(0, (44 + Math.cos(fan) * 34) * size + Math.sin(b.clock * 2 + i) * 1.5, 0);
                Vec3 from = froms[i], rest = side.scale(Math.sin(fan)).add(0, Math.cos(fan), 0), to = aim == null ? null : aim.add(0, 2, 0);
                Vec3 want = to == null ? front.scale(1).add(0, -0.4, 0).normalize() : to.subtract(from).normalize();
                double bend = to == null ? 0.7 * ramp(at - 0.5, at - 0.22, u) : ramp(at - 0.36, at - 0.02, u);
                Vec3 way = lerp(rest, want, Math.max(bend, 0)).normalize(), place = from;
                double shown = k;
                if (to != null) {
                    double flight = from.distanceTo(to) / SPEED, q = Mth.clamp(w / flight, 0, 1);
                    if (w < flight) b.ray(from, to, 1.4, CREAM, 0.9 * ramp(-0.2, 0, w));
                    if (w > -0.22) b.sigil(aim.x, aim.z, 12, GOLD, 1.2 * (1 - lin(flight + 0.6, flight + 1.2, w)), b.clock, aim.y + 0.5);
                    place = lerp(from, aim.add(0, 9, 0), q * q * 0.3 + q * 0.7);
                    if (w > flight) {
                        double land = w - flight;
                        shown = 1 - ramp(1, 1.4, land);
                        b.burst(aim.x, aim.y + 4, aim.z, land, LIGHT, 26, 18, 0.7, 2.4, i);
                        b.ring(aim.x, aim.z, land, 26, LIGHT, 24, 0.5, 2.6);
                        b.glow(aim.x, aim.y + 8, aim.z, 70, CREAM, 1.1 * (1 - lin(0, 0.4, land)));
                    } else if (w > 0) for (int j = 1; j < 7; j++) b.glow(place.subtract(way.scale(j * 7)), 15 - j, GOLD, 0.6 - j * 0.08);
                } else if (w > 0.3) shown = 1 - ramp(0.3, 0.7, w);
                b.pointed("dawn_spear", place, way, 0.62 * size * shown);
                if (w < 0) b.glow(place, 34 * size, GOLD, 0.4 * k + 0.5 * (1 - ramp(0.2, 0.6, Math.abs(u - 0.5 - i * 0.1))));
            }
        }
    }

    // ---- 2페이즈 ----

    private static final class Glass extends Sight {
        private static final double WARN = 2.1;
        private static final int HALF = 5;

        Glass(Vision vision) {
            super(vision, WARN + 1.9, true);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - WARN, cell = vision.number() * 16;
            for (int cx = -HALF; cx <= HALF; cx++) {
                for (int cz = -HALF; cz <= HALF; cz++) {
                    int i = (cx + HALF) * 11 + cz + HALF, gx = cx, gz = cz;
                    if (cx * cx + cz * cz > 45) continue;
                    double x = cx * cell, z = cz * cell, late = Math.hypot(cx, cz) * 0.07, o = ramp(-WARN + late, -WARN + 0.5 + late, w) * (1 - ramp(1.1, 1.8, w));
                    if (o <= 0) continue;
                    if (vision.places().stream().anyMatch(safe -> safe.x == gx && safe.z == gz)) {
                        b.pane(x, z, (cell - 2) * o, WHITE, 1);
                        b.beam(x, z, 16 * o, 30, WHITE, 0.45);
                        b.sigil(x, z, 17 * o, SOUL[1], 0.9, b.clock * 0.5, 1);
                        continue;
                    }
                    int color = GLASS[Math.floorMod(i * 3 + (int) start * 2 + cz, 7)];
                    b.pane(x, z, (cell - 2) * o, color, (0.72 + 0.28 * ramp(-0.6, 0, w)) * o);
                    double v = w - hash(i * 7 + start) * 0.22;
                    if (v > -0.35 && v < 1.1) {
                        double tall = 92 + 40 * hash(i), y = 340 * (1 - lin(-0.35, 0, v));
                        if (v < 0.32) b.shard(x, y - 4, z, 13, tall, color, 0.8);
                        if (v > 0) {
                            b.glow(x, 8, z, 80, color, 0.9 * (1 - lin(0, 0.4, v)));
                            b.burst(x, v < 0.32 ? 3 : 34, z, v < 0.32 ? v : v - 0.32 + 0.001, new int[]{color, WHITE, color}, 40, 6, 0.8, 4.4, i);
                        }
                    }
                }
            }
        }
    }

    private static final class Blind extends Sight {
        Blind(Vision vision) {
            super(vision, 9.4, true);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0.6, 1.6, u) * (1 - ramp(8.4, 9.2, u));
            Vec3 boss = boss(b).add(0, 70, 0);
            b.glow(boss, 420 * k, WHITE, 0.9 * k);
            b.glow(boss, 190 * k, WHITE, 0.8 * k);
            b.glow(boss, 620 * k, GOLD, 0.5 * k);
            for (int i = 0; i < 18; i++) {
                double a = i / 18.0 * 6.283 + b.clock * 0.12, r = 170 + 50 * Math.sin(b.clock * 2 + i * 1.7), h = i * 2.4;
                Vec3 way = new Vec3(Math.cos(a) * Math.cos(h), Math.sin(a), Math.cos(a) * Math.sin(h));
                b.ray(boss.add(way.scale(50)), boss.add(way.scale(r)), 6, CREAM, 0.35 * k);
            }
        }
    }

    /** 거울 여섯이 차례로 꺾는 광선 */
    static final class Mirrors extends Sight {
        private static final double[] HEIGHTS = {9, 9, 27, 27, 9, 9};
        private static final double BREAK = 7.45;

        private int aimed = -1;
        private double parried = Double.MAX_VALUE;
        @Nullable
        private Vec3 hold;
        @Nullable
        private Vec3 aim;

        Mirrors(Vision vision) {
            super(vision, 12, true);
        }

        void aim(Vision at) {
            aimed = at.subject();
            aim = at.origin();
        }

        void parry(double u) {
            parried = u;
        }

        private static double shotAt(int index) {
            return index < 6 ? 3.6 + index * 0.5 : 7;
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b), chest = boss.add(0, 50, 0);
            if (u < 7) hold = null;
            else if (hold == null) hold = chest;
            List<Vec3> places = new ArrayList<>();
            for (Vec3 place : vision.places()) places.add(b.local(place));
            if (places.size() < 6) return;
            Vec3 me = aim == null ? new Vec3(0, 17, 0) : b.local(aim).add(0, 17, 0);
            for (int i = 0; i < 6; i++) {
                Vec3 p = places.get(i), before = i > 0 ? places.get(i - 1) : boss, after = i < 5 ? places.get(i + 1) : me;
                double k = ramp(0.6 + i * 0.12, 1.3 + i * 0.12, u), broken = u - BREAK - i * 0.07, y = p.y + 1.5 * Math.sin(b.clock * 1.7 + i) + 40 * (1 - k);
                if (k > 0 && broken < 0) {
                    Vec3 look = before.subtract(p).multiply(1, 0, 1).normalize().add(after.subtract(p).multiply(1, 0, 1).normalize());
                    Brush.still("dawn_mirror");
                    b.model("dawn_mirror", new Vec3(p.x, y, p.z), Math.toDegrees(Math.atan2(-look.x, -look.z)), 0, 0.95 * k);
                    b.glow(p.x, y + 23, p.z, 64 * k, SOUL[1], 0.4);
                    b.sigil(p.x, p.z, 17 * k, GOLD, 0.8, b.clock * 0.8 + i);
                }
                b.burst(p.x, p.y + 24, p.z, broken, SOUL, 42, 26, 0.9, 4, i);
                double q = lin(0.2 + i * 0.08, 1.05 + i * 0.08, u);
                if (q > 0 && q < 1) {
                    for (int j = 0; j < 6; j++) {
                        double w = Brush.clamp(q * 1.25 - j * 0.05), e = w * w * (3 - 2 * w);
                        if (w > 0 && w < 1) b.plume(mix(boss.x, p.x, e), mix(boss.y + 70, 24, e) + 40 * Math.sin(w * Math.PI), mix(boss.z, p.z, e), 1.3, w * 7, i + j, w * 5);
                    }
                }
            }
            for (int i = 0; i < 7; i++) shot(b, u, i, places, chest, me);
            double w = u - Math.max(7.04, parried);
            if (parried < Double.MAX_VALUE && w > 0 && w < 0.8) {
                double k = 1 - lin(0.25, 0.8, w);
                Vec3 to = boss.add(0, 50, 0);
                b.laser(me, lerp(me, to, lin(0, 0.1, w)), 9 * k + 1, k);
                b.glow(me, 130, WHITE, k);
                b.glow(to, 230, WHITE, 1.4 * k);
                b.burst(me.x, me.y, me.z, w, LIGHT, 34, 22, 0.6, 2.6, 0);
                b.burst(to.x, to.y, to.z, w - 0.1, LIGHT, 80, 46, 1, 4.6, 1);
            }
        }

        private void shot(Brush b, double u, int i, List<Vec3> places, Vec3 chest, Vec3 me) {
            double w = u - shotAt(i);
            Vec3 from = i == 0 ? hold == null ? chest : hold : places.get(i - 1).add(0, i == 6 ? 20 : HEIGHTS[i - 1], 0), to = i < 6 ? places.get(i).add(0, HEIGHTS[i], 0) : me;
            if (w < 0) {
                if (i == 6 && aimed < 0) return;
                double k = ramp(2 + i * 0.16, 2.3 + i * 0.16, u) * (0.55 + 0.45 * Math.sin(b.clock * 14) * ramp(-0.4, 0, w));
                b.ray(from, to, 1.4, GOLD, 0.9 * k);
                b.ray(new Vec3(from.x, 0.9, from.z), new Vec3(to.x, 0.9, to.z), 3, CREAM, 0.6 * k);
                if (i == 6) b.glow(from, 90 * ramp(-0.24, 0, w), WHITE, 1.3);
                return;
            }
            double hot = 1 - lin(0.18, 0.55, w), k = Math.max(hot, i == 6 ? 0 : 0.34 * (1 - ramp(7.15, 7.6, u)));
            if (k <= 0) return;
            b.laser(from, lerp(from, to, lin(0, 0.09, w)), 2.4 + 7 * hot * (i > 0 ? 1 : 1.5), k);
            b.glow(to, 110 * hot, WHITE, 1.2 * hot);
            if (i == 6) return;
            for (int j = 1; j < 8; j++) {
                if (i == 0 && j < 4) continue;
                double x = mix(from.x, to.x, j / 8.0), z = mix(from.z, to.z, j / 8.0);
                b.burst(x, 2, z, w - j * 0.012, LIGHT, 17, 5, 0.65, 3, i * 9 + j);
                b.glow(x, 4, z, 44, CREAM, 0.8 * hot);
            }
        }
    }

    /** 해의 광선과 신의 보호막. 프리즘 사이를 잇는 빛은 DawnScreen이 그린다. */
    static final class Prisms extends Sight {
        private double done = Double.MAX_VALUE;

        Prisms(Vision vision) {
            super(vision, 55, true);
        }

        void finish(double u) {
            done = Math.min(done, u);
        }

        @Override
        void draw(Brush b, double u) {
            double w = done == Double.MAX_VALUE ? -1 : u - done;
            if (w > 7) return;
            Vec3 boss = boss(b);
            double on = ramp(1, 2, u) * (1 - ramp(1.2, 1.9, w)), pulse = 1 + 0.06 * Math.sin(b.clock * 17), y = boss.y + 48;
            b.sigil(0, 0, 78 * on, GOLD, 1.2, b.clock * 0.3, 250);
            b.sigil(0, 0, 54 * on, WHITE, 1.2, -b.clock * 0.5, 250);
            b.beam(0, 0, 17 * on * pulse, 255, GOLD, 1.2 * on);
            b.beam(0, 0, 8 * on * pulse, 255, WHITE, 1.1 * on, 0, -b.clock);
            b.glow(0, 8, 0, 130 * on * pulse, CREAM, 0.9);
            b.sigil(0, 0, 38 * on, CREAM, 1.3, b.clock);
            b.ray(boss.add(0, 78, 0), new Vec3(0, 250, 0), 4, CREAM, 0.5 * on);
            for (int i = 0; i < 46; i++) {
                double q = (b.clock * 1.2 + hash(i)) % 1, a = i * 2.4;
                b.bit(Math.sin(a) * (16 + 24 * q), 1 + 26 * q * hash(i * 3), Math.cos(a) * (16 + 24 * q), 3.4 * (1 - q) * on, LIGHT[i % 4], q * 6);
            }
            double shield = ramp(0.8, 1.6, u) * (w < 1.15 ? 1 : 0), crack = ramp(0.2, 1.1, w);
            if (shield > 0) {
                b.dome(new Vec3(boss.x, y, boss.z), 66 * shield, crack > 0 ? WHITE : CREAM, 0.95 + 0.8 * crack);
                b.glow(boss.x, y, boss.z, 260 * crack, WHITE, crack);
            }
            b.burst(boss.x, y + 8, boss.z, w - 1.15, new int[]{WHITE, CREAM, SOUL[1]}, 120, 90, 1.2, 6, 0);
            b.ring(boss.x, boss.z, w - 2, 90, LIGHT, 60, 0.8, 4);
            b.falling(boss.x, boss.z, w - 1.2, 26, 70, 110, 8, 4);
        }

        /** 프리즘을 지나온 빛이 마지막에 보호막으로 간다. 0에서 1까지 */
        double reach(double u) {
            return done == Double.MAX_VALUE ? -1 : u - done < 1.9 ? lin(0, 0.15, u - done) : -1;
        }

        /** 기둥이 바닥에서 솟은 정도 */
        double raised(double u) {
            return ramp(0.5, 1.6, u) * (done == Double.MAX_VALUE ? 1 : 1 - ramp(1.3, 2.2, u - done));
        }

        double strength(double u) {
            return ramp(2, 2.3, u) * (done == Double.MAX_VALUE ? 1 : 1 - ramp(1.2, 1.9, u - done));
        }
    }

    private static final class Fail extends Sight {
        Fail(Vision vision) {
            super(vision, 1.6, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = 1 - lin(0, 1.4, u);
            b.beam(0, 0, 200 * lin(0, 0.5, u) + 20, SKY, GOLD, 1.5 * k);
            b.glow(0, 30, 0, 500, WHITE, 1.5 * k);
            b.ring(0, 0, u, 230, LIGHT, 90, 1.4, 5);
        }
    }

    /** 화살을 멈춰 세 자루의 창으로 돌려보내는 심판경 */
    static final class Echo extends Sight {
        private static final double LOCK = 1.2;
        private static final double LAND = 1.4;

        @Nullable
        private Vec3 aim;

        Echo(Vision vision) {
            super(vision, 3.4, false);
        }

        void aim(Vec3 place) {
            if (aim == null) aim = place;
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0, 0.16, u) * (1 - ramp(2.4, 3, u)), power = vision.number();
            Vec3 man = subject(b), way = man.multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
            double yaw = Math.toDegrees(Math.atan2(-way.x, -way.z));
            BoneModel mirror = Brush.still("dawn_hexa");
            mirror.bone("s").rotation[2] = (float) ((1 - k) * 137);
            b.model("dawn_hexa", new Vec3(0, -28 * 1.3 * k, 0), yaw, 0, 1.3 * k);
            b.seal(way.scale(4), 52 * k, 0, Math.toRadians(yaw), b.clock * 0.5, GOLD, 0.7 * k);
            b.glow(0, 0, 0, 150 * k, CREAM, 0.5);
            Vec3 tip = way.scale(6);
            if (u < 0.85) {
                double shown = 1 - ramp(0.5, 0.85, u), c = lin(0.1, 0.8, u);
                b.ray(tip.add(way.scale(18)), tip, 2 * shown, 0x8A5C34, 1);
                b.glow(tip, 40 + 110 * c * power, WHITE, c);
                for (int i = 0; i < 3; i++) b.seal(tip, (12 + i * 11) * (1 - c * 0.5) * power, 0, Math.toRadians(yaw), b.clock * (i % 2 > 0 ? 4 : -4), LIGHT[i], c);
            }
            double o = u - 0.6;
            if (o <= 0) return;
            Vec3 target = aim == null ? man : b.local(aim);
            double fly = lin(LOCK, LAND, u), size = ramp(0, 0.3, o) * (1 - ramp(1.6, 2.1, o)) * power, hot = 1 - lin(LAND, LAND + 0.4, u);
            for (int i = -1; i <= 1; i++) {
                Vec3 from = way.scale(14).add(side.scale(i * 26 * power)).add(0, 8 + (i == 0 ? 20 * power : 0), 0), to = target.add(side.scale(i * 13)).add(0, 9, 0), now = lerp(from, to, fly);
                b.pointed("dawn_spear", now, to.subtract(from).normalize(), 0.9 * size);
                b.glow(now, 60 * size, GOLD, 0.7);
                if (u < LOCK) {
                    b.ray(from, to, 1.4, CREAM, 0.8 * ramp(0.1, 0.5, o));
                    b.sigil(to.x, to.z, 10, GOLD, ramp(0.1, 0.5, o), b.clock, target.y + 0.5);
                } else {
                    b.ray(from, now, 7 * hot * power, GOLD, hot);
                    b.ray(from, now, 3 * hot * power, WHITE, 1.3 * hot);
                    b.burst(to.x, target.y + 6, to.z, u - LAND, LIGHT, 34 * power, 20, 0.8, 3 * power, i + 5);
                }
            }
            b.ring(target.x, target.z, u - LAND, 54 * power, LIGHT, 44, 0.7, 3.4 * power);
        }
    }

    /** 천지개벽. 기준점은 제단이고 원은 그 앞에 있다. */
    private static final class Genesis extends Sight {
        private static final double FRONT = -8;

        Genesis(Vision vision) {
            super(vision, 16, true);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b);
            double d = ramp(1, 2.3, u), k = ramp(0.8, 3.8, u) * (1 - ramp(9.8, 11, u));
            double y = 300 * (1 - d) * (1 - d) + 120 * ramp(12.4, 13.4, u), size = d * (1 - ramp(12.6, 13.4, u));
            BoneModel altar = Brush.still("dawn_altar");
            // 누가 원 안에서 무릎을 꿇으면 검이 꽂힌다.
            if (!DawnScreen.someoneKneels(vision.origin()) || u > 11.4) for (int axis = 0; axis < 3; axis++) altar.bone("sword").scale[axis] = 0.01F;
            b.model("dawn_altar", new Vec3(0, y, 0), 0, 0, size);
            b.beam(0, 0, 30, SKY, CREAM, 0.9 * swell(0.6, 3.2, u));
            b.ring(0, 0, u - 2.2, 70, LIGHT, 50, 0.8, 3.6);
            b.sigil(boss.x, boss.z, 165 * k, GOLD, k, b.clock * 0.16, 250);
            b.sigil(boss.x, boss.z, 120 * k, CREAM, 0.9 * k, -b.clock * 0.3, 266);
            b.sigil(boss.x, boss.z, 72 * k, WHITE, 0.8 * k, b.clock * 0.5, 284);
            b.beam(boss.x, boss.z, 46 * k, 270, GOLD, 0.6 * k);
            b.beam(boss.x, boss.z, 20 * k, 270, 0xFFF4D0, 0.6 * k, 0, -b.clock * 0.5);
            b.glow(boss.x, boss.y + 52, boss.z, 400 * k, GOLD, 0.5 * k);
            for (int i = 0; i < 70; i++) {
                double q = (b.clock * 0.22 + hash(i)) % 1, a = hash(i * 3) * 6.28 + q * 1.5, r = 20 + 180 * hash(i * 7);
                b.bit(boss.x + Math.sin(a) * r, q * 230, boss.z + Math.cos(a) * r, 2.8 * k * Math.sin(q * Math.PI), LIGHT[i % 4], q * 6);
            }
            double blaze = ramp(6, 6.4, u) * (1 - ramp(9.1, 10.2, u));
            if (blaze > 0) {
                for (int i = 0; i < 60; i++) {
                    double turn = Math.floor(b.clock * 1.6 + hash(i)), q = (b.clock * 1.6 + hash(i)) % 1, x = (hash(i * 3 + turn * 7) - 0.5) * 430, z = 58 + (hash(i * 9 + turn * 5) - 0.5) * 430;
                    if (Math.hypot(x, z - FRONT) < 56) continue;
                    b.beam(x, z, 9 + 13 * hash(i), SKY, i % 3 > 0 ? GOLD : CREAM, 0.8 * blaze * Math.sin(q * Math.PI));
                    if (q < 0.5) b.glow(x, 5, z, 60, CREAM, blaze * (1 - q * 2));
                }
            }
            // 살 수 있는 곳은 파랗게 보인다.
            double safe = d * (1 - ramp(10.4, 11.2, u));
            b.sigil(0, FRONT, 40 * safe, 0x5CB4FF, 1.8, b.clock * 0.5);
            b.dome(new Vec3(0, 2, FRONT), 40 * safe, 0x6CB8FF, 0.7 + blaze);
            if (u < 6) b.beam(0, FRONT, 40 * safe, 60, 0x6CB8FF, 0.8 * safe);
            for (int i = 0; i < 48; i++) {
                double a = i / 48.0 * 6.283 + b.clock * 0.3;
                b.bit(Math.sin(a) * 40, 2 + Math.sin(b.clock * 3 + i), FRONT + Math.cos(a) * 40, 2.6 * safe, i % 2 > 0 ? 0x3C84F0 : 0x6CB0FF, a);
            }
            b.falling(0, 58, u - 10, 46, 160, 100, 3, 4.6);
        }
    }
}
