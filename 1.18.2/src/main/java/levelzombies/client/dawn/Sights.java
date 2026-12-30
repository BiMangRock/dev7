package levelzombies.client.dawn;

import levelzombies.client.fx.FloorArt;
import levelzombies.client.mob.BoneModel;
import levelzombies.dawn.DawnPriest;
import levelzombies.net.Vision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
            case HUBRIS -> new HallSights.Hubris(vision);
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
            case RELIC -> new HallSights.Relic(vision);
            case SAVED -> new HallSights.Saved(vision);
            case BUFF -> new HallSights.Buff(vision);
            case GATHER -> new HallSights.Gather(vision);
            case HOLY -> new HallSights.Holy(vision);
            case LAID -> new HallSights.Laid(vision);
            case BELL -> new Bell(vision);
            case GUST -> new Gust(vision);
            case RAGE -> new Rage(vision);
            case BLADE -> new Blade(vision);
            case BLEED -> new HallSights.Bleed(vision);
            case OFFER -> new LastSights.Offer(vision);
            case OFFERED -> new LastSights.Offered(vision);
            case PRISMFALL -> new LastSights.PrismFall(vision);
            case WING_GUST -> new RewardSights.WingGust(vision);
            case WING_SLAM -> new RewardSights.WingSlam(vision);
            case CALLED -> new RewardSights.Called(vision);
            case AID -> new RewardSights.Aid(vision);
            case WAKING -> new RewardSights.Waking(vision);
            case FORM -> new RewardSights.Risen(vision);
            case BEAT -> new RewardSights.Beat(vision);
            case RAIN -> new RewardSights.Rain(vision);
            case ROSE -> new RewardSights.Rose(vision);
            case RAPTURE -> new RewardSights.Rapture(vision);
            case FORGE -> new RewardSights.Forge(vision);
            case SHATTERED -> new RewardSights.Shattered(vision);
            default -> null;
        };
    }

    // ---- 함께 쓰는 빛 ----

    /** 바닥의 문양이 커지다가 하늘에서 빛기둥이 꽂힌다. w는 떨어지는 순간부터 잰 시간 */
    static void pillar(Brush b, double x, double y, double z, double radius, double w, double seed, double warn, double strength) {
        double k = ramp(-warn, -warn * 0.55, w);
        boolean isSolid = b.solid(radius > 40 ? "sun" : "little_sun", new Vec3(x, y, z), radius, w + warn, FloorArt.BURIED - w);
        if (w < 1.5 && !isSolid) b.sigil(x, z, radius * k * (1 + 0.12 * ramp(0, 0.3, w)), GOLD, w < 0 ? 1.1 + 0.5 * Math.sin(b.clock * 12) * ramp(-0.5, 0, w) : 1.5 * (1 - lin(0, 1.4, w)), b.clock * 1.2, y + 0.5);
        // 해가 떨어지는 동안에는 그림자만 진다.
        if (w < 0 && !isSolid) b.beam(x, z, radius * 0.1 + radius * 0.9 * (1 - k), SKY, CREAM, 0.3 * k, y, b.clock);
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

    static Vec3 lerp(Vec3 a, Vec3 b, double k) {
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

    /** 땅을 가르는 빛의 길. 깃털이 비처럼 쏟아지고 얇은 빛의 장막이 선다. */
    private static final class Lane extends Sight {
        private static final double LONG = 440;
        private final double half;
        private final double warn;

        Lane(Vision vision) {
            super(vision, (vision.places().isEmpty() ? 1 : vision.places().get(0).y) + 1.4, true);
            half = vision.places().isEmpty() ? 14 : vision.places().get(0).x * 16;
            warn = vision.places().isEmpty() ? 1 : vision.places().get(0).y;
        }

        @Override
        void draw(Brush b, double u) {
            double w = u / pace - warn, angle = vision.number(), t = ramp(-warn, -warn * 0.55, w);
            Vec3 along = new Vec3(Math.sin(angle), 0, Math.cos(angle)), across = new Vec3(Math.cos(angle), 0, -Math.sin(angle));
            boolean isSolid = b.road(along.scale(-LONG / 2), along.scale(LONG / 2), half, u, life - u);
            if (w < 0) {
                if (!isSolid) {
                    b.lane(0, 0, angle, half * 2 * t, 0.5, LONG, GOLD, 0.22 + 0.16 * Math.sin(b.clock * 12) * ramp(-0.5, 0, w));
                    for (int side = -1; side <= 1; side += 2) b.lane(across.x * half * t * side, across.z * half * t * side, angle, 1.6, 0.5, LONG, PALE, 0.9);
                }
                for (int i = -7; i <= 7; i++) {
                    double y = 300 * (1 - ramp(-0.7, 0, w)) + 20;
                    Vec3 at = along.scale(i * 28).add(across.scale((hash(i + start) - 0.5) * half * 1.6));
                    b.plume(at.x, y + 40 * hash(i * 3 + start), at.z, 1.8 * ramp(-0.9, -0.5, w), 0.3, i, Math.sin(b.clock * 3 + i) * 0.4);
                }
                return;
            }
            double e = Math.pow(1 - lin(0.1, 1, w), 1.5);
            b.lane(0, 0, angle, half * 1.9 * e, 80 * e + 6, LONG, GOLD, 0.22 * e);
            b.lane(0, 0, angle, half * 0.9 * e, 110 * e + 6, LONG, WHITE, 0.25 * e);
            for (int i = -9; i <= 9; i++) {
                Vec3 at = along.scale(i * 23);
                b.glow(at.x, 14, at.z, half * 3.4, CREAM, 0.5 * e);
                b.burst(at.x, 3, at.z, w, LIGHT, half * 1.1, 4, 0.8, 2.8, i);
                for (int j = 0; j < 4; j++) {
                    double seed = i * 7 + j + start, q = Brush.clamp(w * 3.4 - hash(seed) * 0.6), side = (hash(seed * 3) - 0.5) * half * 1.8;
                    Vec3 feather = at.add(across.scale(side)).add(along.scale((hash(seed * 5) - 0.5) * 20));
                    b.plume(feather.x, 6 + 210 * (1 - q) * (1 - q) + 5 * Math.sin(w * 9 + j), feather.z, 1.7 * (1 - ramp(0.8, 1.35, w)), 0.2 + 0.5 * q, seed, Math.sin(seed) * 0.5, LIGHT[j % 3]);
                }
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
            super(vision, WARN + FloorArt.BURIED, false);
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

    /** 색유리 바닥과 위에서 내리꽂히는 칼날. 최종 단계에서는 어두운 유리 사이의 붉은 칸만 안전하다. */
    private static final class Glass extends Sight {
        private static final double WARN = 2.1;
        private static final int ACROSS = 7;
        private static final int DEEP = 6;
        private static final double CELL_X = 40;
        private static final double CELL_Z = 38;
        private static final double FIRST_Z = -3.6;
        private static final double SIDE = 141;
        private static final double NORTH = -157;
        private static final double SOUTH = 73;
        private static final int[] NIGHT = {0x24306C, 0x3A2C74, 0x1C2450, 0x4C2C80, 0x2C1C5C};
        private static final int RED = 0xFF3048;

        Glass(Vision vision) {
            super(vision, WARN + 1.9, true);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - WARN;
            boolean last = vision.number() > 0;
            for (int i = 0; i < ACROSS * DEEP; i++) {
                int column = i % ACROSS - 3, row = i / ACROSS;
                double x = column * CELL_X, z = (row + FIRST_Z) * CELL_Z, late = Math.hypot(column, row - 2.5) * 0.07;
                double o = ramp(-WARN + late, -WARN + 0.5 + late, w) * (1 - ramp(1.1, 1.8, w));
                if (o <= 0) continue;
                if (vision.places().stream().anyMatch(safe -> Math.abs(safe.x * 16 - x) < 4 && Math.abs(safe.z * 16 - z) < 4)) {
                    int color = last ? RED : WHITE;
                    b.pane(x, z, (CELL_Z - 2) * o, color, 1);
                    b.beam(x, z, 16 * o, last ? 90 : 30, color, last ? 0.9 : 0.45);
                    b.sigil(x, z, 17 * o, last ? RED : SOUL[1], 0.9, b.clock * 0.5, 1);
                    continue;
                }
                int color = last ? NIGHT[Math.floorMod(i * 3 + (int) start, NIGHT.length)] : GLASS[Math.floorMod(i * 3 + (int) start * 2 + row, 7)];
                b.pane(x, z, (CELL_Z - 2) * o, color, (0.72 + 0.28 * ramp(-0.6, 0, w)) * o);
                // 칸마다 조금씩 어긋나게, 하나 걸러 하나씩 큰 칼날이 떨어진다.
                double v = w - hash(i * 7 + start) * 0.16;
                if (v <= -0.35 || v >= 1.2) continue;
                if ((i + row) % 2 == 0) blade(b, new Vec3(x, 0, z), 0.72 + 0.2 * hash(i), 340 * (1 - lin(-0.35, 0, v)), v < 0.4 ? 1 : 0, i * 2.4);
                b.glow(x, 8, z, 80, color, 0.9 * (1 - lin(0, 0.4, Math.abs(v))));
                b.burst(x, v < 0.4 ? 3 : 34, z, v < 0.4 ? v : v - 0.4 + 0.001, new int[]{color, WHITE, color}, 40, 5, 0.8, 4.4, i);
            }
            rail(b, ramp(-WARN, -WARN + 0.6, w) * (1 - ramp(1.1, 1.8, w)));
        }

        /** 유리 바닥을 두른 금빛 울타리 */
        private static void rail(Brush b, double k) {
            Vec3[] corners = {new Vec3(-SIDE, 3, NORTH), new Vec3(SIDE, 3, NORTH), new Vec3(SIDE, 3, SOUTH), new Vec3(-SIDE, 3, SOUTH)};
            for (int i = 0; i < 4; i++) {
                Vec3 from = corners[i], to = corners[(i + 1) % 4];
                b.ray(from, to, 3, GOLD, 0.9 * k);
                b.ray(from.add(0, 13, 0), to.add(0, 13, 0), 1.6, CREAM, 0.7 * k);
                b.glow(from.add(0, 8, 0), 60, GOLD, 0.8 * k);
                for (int j = 0; j < 9; j++) {
                    Vec3 at = lerp(from, to, j / 9.0);
                    b.ray(at, at.add(0, 18 * k, 0), 1.4, GOLD, 0.8 * k);
                }
            }
        }
    }

    /** 스테인드글라스 칼날. 뾰족한 끝이 up만큼 떠 있다. */
    static void blade(Brush b, Vec3 place, double size, double up, double shown, double yaw) {
        if (shown <= 0) return;
        b.model("dawn_blade", place.add(0, up - 14 * size, 0), Math.toDegrees(yaw), 0, size * shown);
        if (up > 4) b.ray(place.add(0, up + 90 * size, 0), place.add(0, up + 190 * size, 0), 7 * size, CREAM, 0.6);
    }

    /** 유리 밖을 쫓아오는 칼날 */
    private static final class Blade extends Sight {
        private final double warn;

        Blade(Vision vision) {
            super(vision, 2, true);
            warn = vision.places().isEmpty() ? 0.7 : vision.places().get(0).x;
        }

        @Override
        void draw(Brush b, double u) {
            double w = u / pace - warn, radius = vision.number() * 16, size = vision.number() / 1.3;
            Vec3 at = vision.subject() < 0 ? Vec3.ZERO : subject(b);
            boolean isSolid = b.solid("target_red", at, radius, w + warn, 0.12 - w);
            if (!isSolid) b.sigil(at.x, at.z, radius * ramp(-warn, -warn * 0.5, w), 0xFF5040, 1.2 * (1 - lin(0, 0.6, w)), b.clock, at.y + 0.6);
            if (w > -0.3 && w < 0.7) blade(b, at, size, 300 * (1 - lin(-0.3, 0, w)), 1 - ramp(0.4, 0.7, w), start);
            b.ring(at.x, at.z, w, radius * 2.2, GLASS, 26, 0.7, 3);
            b.burst(at.x, at.y + 4, at.z, w, GLASS, radius * 1.6, 14, 0.7, 2.6, start);
        }
    }

    /**
     * 백색의 실명. 신은 등 뒤에 있으므로, 보는 쪽 앞바닥에 신의 그림자를 드리운다.
     * 다가갈수록 그림자가 가까워지고 커진다. 그림자가 둘이면 붉은 후광이 있는 쪽이 진짜다.
     */
    static final class Blind extends Sight {
        private static final int FOLD = 1;
        private static final int SPEAR = 2;
        private static final double HOLD = 1.7;
        private static final double TWIN = 44;
        private final double bell;
        private final double stare;
        private int pose;
        private double posed = -9;

        Blind(Vision vision) {
            super(vision, 30, true);
            bell = vision.places().isEmpty() ? 15 : vision.places().get(0).x;
            stare = vision.places().isEmpty() ? 3.3 : vision.places().get(0).y;
        }

        void pose(int pose, double u) {
            this.pose = pose;
            posed = u;
        }

        /** 똑바로 보면 눈이 부신 정도 */
        double glare(double u) {
            u /= pace;
            return ramp(stare - 0.8, stare, u) * (1 - ramp(bell - 0.1, bell + 0.1, u));
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0.6, 1.6, u) * (1 - ramp(bell * pace, bell * pace + 0.8, u));
            Vec3 boss = boss(b).add(0, 70, 0);
            b.glow(boss, 420 * k, WHITE, 0.9 * k);
            b.glow(boss, 190 * k, WHITE, 0.8 * k);
            b.glow(boss, 620 * k, GOLD, 0.5 * k);
            for (int i = 0; i < 18; i++) {
                double a = i / 18.0 * 6.283 + b.clock * 0.12, r = 170 + 50 * Math.sin(b.clock * 2 + i * 1.7), h = i * 2.4;
                Vec3 way = new Vec3(Math.cos(a) * Math.cos(h), Math.sin(a), Math.cos(a) * Math.sin(h));
                b.ray(boss.add(way.scale(50)), boss.add(way.scale(r)), 6, CREAM, 0.35 * k);
            }
            LocalPlayer me = Minecraft.getInstance().player;
            if (me == null || !me.isAlive() || k <= 0.01) return;
            float partial = Minecraft.getInstance().getFrameTime();
            Vec3 feet = b.local(me.getPosition(partial)), look = me.getViewVector(partial).multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) return;
            look = look.normalize();
            Vec3 right = new Vec3(-look.z, 0, look.x), gap = boss.subtract(feet).multiply(1, 0, 1);
            double near = 1 - lin(40, 150, gap.length()), ahead = mix(150, 58, near), size = mix(0.8, 1.35, near), side = Math.signum(gap.dot(right));
            boolean two = vision.number() != 0;
            // 그림자는 왼쪽과 오른쪽이 그대로다. 신이 왼쪽 뒤에 있으면 왼쪽에 비친다.
            shade(b, feet.add(look.scale(ahead)).add(right.scale(two ? TWIN * side : 0)), look, right, size, u, k, two);
            if (two) shade(b, feet.add(look.scale(ahead)).add(right.scale(-TWIN * side)), look, right, size, u, k, false);
        }

        private void shade(Brush b, Vec3 at, Vec3 up, Vec3 right, double size, double u, double k, boolean halo) {
            at = new Vec3(at.x, at.y + 0.9, at.z);
            double alpha = 0.62 * k, held = u - posed;
            double fold = pose == FOLD ? ramp(0, 0.4, held) * (1 - ramp(HOLD - 0.2, HOLD + 0.1, held)) : 0, lift = pose == SPEAR ? ramp(0, 0.4, held) * (1 - ramp(HOLD - 0.2, HOLD, held)) : 0;
            b.shadow(at.subtract(up.scale(24 * size)), at.add(up.scale(20 * size)), 13 * size, 5 * size, alpha);
            b.shadow(at.add(up.scale(20 * size)), at.add(up.scale(32 * size)), 6 * size, 4 * size, alpha);
            double beat = Math.sin(b.clock * 2.4) * 0.08;
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 3; i++) {
                    // 편 날개는 옆으로, 접은 날개는 위로 모인다.
                    double angle = mix(0.75 - i * 0.55 + beat, 1.35 - i * 0.12, fold), length = mix(52 - i * 7, 40 - i * 5, fold) * size;
                    Vec3 way = right.scale(Math.cos(angle) * s).add(up.scale(Math.sin(angle)));
                    Vec3 root = at.add(up.scale((12 - i * 5) * size)).add(right.scale(4 * s * size));
                    b.shadow(root, root.add(way.scale(length)), 7 * size, 1.5 * size, alpha);
                }
            }
            if (lift > 0) {
                Vec3 hand = at.add(right.scale(16 * size)).add(up.scale(10 * size));
                b.shadow(hand.subtract(up.scale(30 * size * lift)), hand.add(up.scale(52 * size * lift)), 2.4 * size, 0.6, alpha);
                b.ray(hand, hand.add(up.scale(52 * size * lift)), 1.6, 0x6CB0FF, 0.9 * lift);
            }
            if (halo) {
                b.sigil(at.x + up.x * 26 * size, at.z + up.z * 26 * size, 17 * size, 0xFF2030, 1.6 * k, b.clock * 0.7, at.y + 0.4);
                b.glow(at.add(up.scale(26 * size)).add(0, 3, 0), 70 * size, 0xFF2030, 0.8 * k);
            }
        }
    }

    /** 종소리가 퍼진다. */
    private static final class Bell extends Sight {
        Bell(Vision vision) {
            super(vision, 2, true);
        }

        @Override
        void draw(Brush b, double u) {
            double o = Math.pow(1 - lin(0, 1.6, u), 1.4);
            for (int i = 0; i < 3; i++) b.sigil(0, 0, (u - i * 0.16) * 190, i == 1 ? WHITE : GOLD, o, b.clock * (i % 2 == 0 ? 1 : -1), 2);
            b.glow(0, 60, 0, 420, GOLD, o);
            b.ring(0, 0, u, 210, LIGHT, 80, 1.3, 4);
        }
    }

    /** 여섯 날개가 일으킨 바람과 깃털 */
    private static final class Gust extends Sight {
        private static final double HIT = 0.8;

        Gust(Vision vision) {
            super(vision, 2.2, true);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u / pace - HIT;
            Vec3 boss = boss(b);
            b.glow(boss.add(0, 60, 0), 260, CREAM, 0.7 * ramp(-0.8, 0, w) * (1 - lin(0, 0.3, w)));
            if (w <= 0) return;
            double o = 1 - lin(0.2, 1.1, w), far = 30 + 260 * (1 - Math.pow(1 - lin(0, 1.1, w), 2));
            for (int i = 0; i < 26; i++) {
                double a = i * 0.2417 + hash(i) * 0.1, r = far * (0.75 + 0.35 * hash(i * 3));
                Vec3 way = new Vec3(Math.sin(a), 0, Math.cos(a)), at = boss.add(way.scale(r)).add(0, 12 + 40 * hash(i * 7) * o, 0);
                b.plume(at.x, Math.max(3, at.y - boss.y * lin(0, 0.6, w)), at.z, 1.6 * o, 1.2 + w * 5, a, w * 6 + i);
                b.ray(boss.add(way.scale(r * 0.6)).add(0, 14 - boss.y * lin(0, 0.5, w), 0), boss.add(way.scale(r)).add(0, 14 - boss.y * lin(0, 0.5, w), 0), 5, CREAM, 0.6 * o);
            }
            for (int i = 0; i < 2; i++) b.sigil(boss.x, boss.z, far * (1 - 0.2 * i), i == 0 ? GOLD : WHITE, 0.7 * o, w * 2, 1.5);
        }
    }

    /** 거울 밖으로 나간 벌. 신의 몸에서 주황빛이 터진다. */
    private static final class Rage extends Sight {
        Rage(Vision vision) {
            super(vision, 1.6, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 boss = boss(b);
            b.glow(boss.add(0, 50, 0), 420, 0xFF7A20, 1.4 * (1 - lin(0, 1.3, u)));
            b.burst(boss.x, boss.y + 50, boss.z, u, new int[]{0xFF7A20, 0xFFB040, 0xFF4818}, 120, 80, 1.2, 5, 3);
        }
    }

    /** 둥근 울타리를 두른 거울들. 금빛 길을 쏘고 마지막에 파란 빛을 쏜다. */
    static final class Mirrors extends Sight {
        private static final double SIZE = 0.62;
        private static final double GLASS_UP = 36 * SIZE;
        private static final int BLUE = 0x4C9CFF;

        /** 거울 하나가 쏘는 빛 */
        private static final class Shot {
            private final Vision vision;
            private final double at;
            private final int mirror;
            private double parried = Double.MAX_VALUE;

            private Shot(Vision vision, double at, int mirror) {
                this.vision = vision;
                this.at = at;
                this.mirror = mirror;
            }

            private boolean isBlue() {
                return vision.kind() == Vision.Kind.AIM;
            }
        }

        private final List<Shot> shots = new ArrayList<>();

        Mirrors(Vision vision) {
            super(vision, 22, true);
        }

        void aim(Vision at, double u) {
            if (at.places().size() < 2) return;
            shots.add(new Shot(at, u + at.places().get(1).x * pace, (int) at.places().get(1).y));
        }

        void parry(double u) {
            for (Shot shot : shots) if (shot.isBlue() && Math.abs(u - shot.at) < 1) shot.parried = u;
        }

        @Override
        void draw(Brush b, double u) {
            int around = (int) vision.number();
            double all = ramp(0.2, 1.2, u);
            double radius = vision.places().isEmpty() ? 82 : b.local(vision.places().get(0)).horizontalDistance();
            b.sigil(0, 0, radius * 1.02 * all, CREAM, 0.8 * all, b.clock * 0.1, 0.8);
            b.sigil(0, 0, radius * 0.62 * all, SOUL[1], 0.55 * all, -b.clock * 0.16, 1);
            for (int i = 0; i < vision.places().size(); i++) {
                Vec3 place = b.local(vision.places().get(i));
                boolean upper = i >= around;
                double shown = ramp(0.3 + i * 0.09, 1.1 + i * 0.09, u);
                Shot next = null;
                double broken = -1;
                for (Shot shot : shots) {
                    if (shot.mirror != i) continue;
                    if (u < shot.at + 0.15) next = shot;
                    else broken = u - shot.at - 0.15;
                }
                b.burst(place.x, place.y + GLASS_UP, place.z, broken, GLASS, 46, 26, 0.9, 4, i);
                // 깨진 거울은 최종 단계에서 다시 쏠 때만 새로 솟는다.
                if (broken >= 0 && next == null) continue;
                Vec3 in = upper ? new Vec3(0, -1, 0) : place.scale(-1).normalize();
                double y = place.y + 1.5 * Math.sin(b.clock * 1.7 + i) + 50 * (1 - shown), charge = next == null ? 0 : ramp(next.at - 1.2, next.at, u);
                BoneModel arch = Brush.still("dawn_arch");
                for (int axis = 0; axis < 3; axis++) arch.bone("eye").scale[axis] = (float) Math.max(0.01, axis == 1 ? ramp(0.1, 0.45, charge) : Math.min(1, charge * 6));
                double flap = Math.sin(b.clock * 2 + i) * 6;
                arch.bone("wr").rotation[1] += (float) flap;
                arch.bone("wl").rotation[1] -= (float) flap;
                String skin = next != null && next.isBlue() ? "dawn_arch_blue" : tone >= 0 && tone < 3 ? "dawn_arch_red" : "dawn_arch";
                Vec3 body = new Vec3(place.x, y, place.z);
                if (upper) b.model("dawn_arch", skin, body.add(0, 0, GLASS_UP), 0, -90, SIZE * shown);
                else b.model("dawn_arch", skin, body.add(0, 7, 0), Math.toDegrees(Math.atan2(-in.x, -in.z)), 0, SIZE * shown);
                b.glow(body.add(0, upper ? 0 : GLASS_UP, 0), 70 + 60 * charge, next != null && next.isBlue() ? BLUE : GOLD, 0.35 + 0.9 * charge);
            }
            for (Shot shot : shots) shot(b, u, shot, around);
        }

        private void shot(Brush b, double u, Shot shot, int around) {
            double w = (u - shot.at) / pace, warn = shot.vision.places().get(1).x;
            boolean upper = shot.mirror >= around;
            if (w > (upper && !shot.isBlue() ? FloorArt.BURIED : 1.4)) return;
            Vec3 from = b.local(shot.vision.origin()).add(0, upper ? 0 : GLASS_UP, 0), end = b.local(shot.vision.places().get(0));
            double k = ramp(-warn, -warn * 0.6, w) * (0.7 + 0.3 * Math.sin(b.clock * 14) * ramp(-0.5, 0, w)), hot = 1 - lin(0.12, 0.7, w), reach = lin(0, 0.1, w);
            if (shot.isBlue()) {
                blue(b, shot, from, w, k, hot, reach);
            } else if (upper) {
                double radius = shot.vision.number() * 16;
                boolean isSolid = b.solid("little_sun", end, radius, w + warn, FloorArt.BURIED - w);
                if (w < 0) {
                    if (!isSolid) b.sigil(end.x, end.z, radius * ramp(-warn, -warn * 0.5, w), GOLD, 1.2 * k, b.clock * 1.5, end.y + 0.7);
                    b.ray(from, end, 1.4, GOLD, 0.7 * k);
                    return;
                }
                b.braid(from, lerp(from, end, reach), 5 * hot + 1, GOLD, hot);
                b.ring(end.x, end.z, w, radius * 2.2, LIGHT, 30, 0.7, 3.4);
                b.burst(end.x, end.y + 3, end.z, w, LIGHT, 30, 14, 0.7, 2.8, shot.at);
            } else {
                Vec3 low = new Vec3(from.x, end.y, from.z), far = end.add(0, 20, 0);
                if (w < 0) {
                    b.arch(low, end, shot.vision.number() * 16, GOLD, k);
                    b.ray(from, far, 1.4, CREAM, 0.7 * k);
                    return;
                }
                b.arch(low, end, shot.vision.number() * 16 * hot, WHITE, hot);
                b.braid(from, lerp(from, far, reach), 7 * hot + 1, GOLD, hot);
                for (int j = 1; j < 7; j++) {
                    Vec3 at = lerp(low, end, j / 7.0);
                    b.burst(at.x, 3, at.z, w - j * 0.012, LIGHT, 24, 5, 0.65, 3, shot.at + j);
                }
            }
        }

        private void blue(Brush b, Shot shot, Vec3 from, double w, double k, double hot, double reach) {
            Entity foe = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(shot.vision.subject());
            Vec3 body = foe == null ? b.local(shot.vision.places().get(0)) : b.local(foe.getPosition(Minecraft.getInstance().getFrameTime()));
            Vec3 chest = body.add(from.subtract(body).multiply(1, 0, 1).normalize().scale(9)).add(0, 17, 0);
            if (w < 0) {
                b.ray(from, chest, 2.4, BLUE, k);
                b.sigil(body.x, body.z, 18, BLUE, 1.3 * k, b.clock * 2, body.y + 0.7);
                b.glow(from, 120 * ramp(-0.5, 0, w) + 20, BLUE, 1.2 * k);
                return;
            }
            b.braid(from, lerp(from, chest, reach), 11 * hot + 1, BLUE, hot);
            if (shot.parried == Double.MAX_VALUE) return;
            double back = w - 0.12;
            Vec3 boss = boss(b).add(0, 50, 0);
            if (back > 0) b.braid(chest, lerp(chest, boss, lin(0, 0.12, back)), 11 * hot + 1, BLUE, hot);
            b.glow(chest, 130, WHITE, hot);
            b.burst(chest.x, chest.y, chest.z, w, SOUL, 34, 22, 0.6, 2.6, 0);
            b.burst(boss.x, boss.y, boss.z, back - 0.1, SOUL, 80, 46, 1, 4.6, 1);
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
            int half = vision.places().size() < 2 ? 1 : (int) vision.places().get(1).x;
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
            for (int i = -half; i <= half; i++) {
                Vec3 from = way.scale(14).add(side.scale(i * 26 * power)).add(0, 8 + (i == 0 ? 20 * power : 0), 0), to = target.add(side.scale(i * 15)).add(0, 9, 0), now = lerp(from, to, fly);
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
            super(vision, 16 + vision.number(), true);
        }

        /** 최종 단계에서는 빛이 모이는 동안이 길다. 그 뒤의 장면은 같다. */
        private double shift(double u) {
            double late = vision.number();
            if (late <= 0 || u < 2) return u;
            return u < 2 + 2.6 + late ? 2 + (u - 2) * 2.6 / (2.6 + late) : u - late;
        }

        @Override
        void draw(Brush b, double u) {
            u = shift(u);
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
