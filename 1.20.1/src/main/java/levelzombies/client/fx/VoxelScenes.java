package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.net.ShotLook;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Voxels.ball;
import static levelzombies.client.fx.Voxels.ease;
import static levelzombies.client.fx.Voxels.hump;
import static levelzombies.client.fx.Voxels.wrap;

/** 상자로 그리는 장면: 화살이 맞은 자리, 연쇄 폭죽, 마법구와 영혼탄, 조커 카드와 불씨가루의 폭발, 독과 화염과 저주. 길이는 1/16블록 */
final class VoxelScenes {
    private static final int[] CONFETTI = {0xF04070, 0xFFD040, 0x48D0F0, 0x70E060, 0xB060F0, 0xFFFFFF};
    private static final int[] SMOKE = {0x8A3AB8, 0xD04888, 0x5A2A90, 0xF08AB8};
    private static final String[] CARDS = {"jack_card_heart", "jack_card_spade", "jack_card_joker"};
    private static final int[] FIRE = {0xFFF3B0, 0xFFC23C, 0xFF7A1E, 0xD9341C, 0x6A2020};
    private static final int[] PETALS = {0xFF8AB4, 0xF45C96, 0xFFB4CC};
    /** 도안의 조커 고리와 꽃잎이 다 퍼졌을 때의 반지름 */
    private static final double JOKER_WIDE = 62, BLOOM_WIDE = 58;

    private VoxelScenes() {
    }

    // ---- 화살 ----

    static int pale(ShotLook look) {
        return switch (look) {
            case PINK -> 0xFFC0E4;
            case CYAN -> 0xC0FAFF;
            case GREEN -> 0xD4FFB0;
            default -> 0xFFF0A0;
        };
    }

    static int deep(ShotLook look) {
        return switch (look) {
            case PINK -> 0xFF4FA8;
            case CYAN -> 0x30C8F0;
            case GREEN -> 0x58D83C;
            case ARROW -> 0xFF7A40;
            default -> 0xFFC020;
        };
    }

    /** out은 맞은 면의 바깥쪽. block은 맞은 블록의 색이고, 음수면 몸에 맞은 것이라 파편 대신 불티만 튄다. */
    static Effect struck(Vec3 out, ShotLook look, int block) {
        boolean wall = block >= 0;
        Vec3 side = Math.abs(out.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(out.z, 0, -out.x).normalize(), up = out.cross(side);
        double tilt = -Math.asin(clamp(Math.abs(out.y)) * Math.signum(out.y)), turn = Math.atan2(out.x, out.z);
        int[] chips = {0x8A6238, block, 0x5E4024, block};
        return new Voxels(0, wall ? 1.1 : 0.6, (v, t) -> {
            v.flash(out.scale(2), t, wall ? 14 : 11, look == ShotLook.ARROW ? 0xFFD890 : pale(look));
            if (wall && t < 0.45) {
                int count = Quality.few(26);
                for (int i = 0; i < count; i++) {
                    double a = i * CIRCLE / count, far = 4 + 18 * Math.sqrt(t / 0.45);
                    v.box(side.scale(Math.cos(a) * far).add(up.scale(Math.sin(a) * far)).add(out.scale(1.5 + t * 8)), 2.6 * (1 - t / 0.45), Solid.scale(block, 1.25), a);
                }
            }
            if (t < 0.25) {
                for (int i = 0; i < 9; i++) {
                    double a = i * CIRCLE / 9, far = 5 + t * 85;
                    Vec3 way = side.scale(Math.cos(a)).add(up.scale(Math.sin(a))), at = way.scale(far).add(out.scale(1 + t * 8));
                    v.rod(at, at.add(way.scale(9 * (1 - t * 4))), 0.9 * (1 - t * 4), 0xFFE0A0);
                }
            }
            for (int i = 0; wall && i < Quality.few(26); i++) {
                Vec3 at = out.scale((16 + 34 * dice(i, 1)) * t).add(side.scale((dice(i, 2) - 0.5) * 74 * t)).add(up.scale((dice(i, 3) - 0.5) * 74 * t)).add(0, 22 * t - 95 * t * t, 0);
                double left = Math.min(1, (1.1 - t) * 3), wide = (1 + 3.2 * dice(i, 8)) * left;
                v.box(at, wide, 1.1 * left, 1.1 * left, chips[i % 4], i + t * 12, i * 2, t * 9);
            }
            int spark = deep(look);
            for (int i = 0; t < 0.6 && i < Quality.few(wall ? 16 : 24); i++) {
                Vec3 at = out.scale((14 + 40 * dice(i, 4)) * t).add(side.scale((dice(i, 5) - 0.5) * 90 * t)).add(up.scale((dice(i, 6) - 0.5) * 90 * t)).add(0, 16 * t - 60 * t * t, 0);
                v.lit(at, 1.7 * (1 - t / 0.6), i % 4 == 0 ? 0xFFF0C0 : spark, i + t * 6);
            }
        });
    }

    /** 사방으로 튀는 자리. speed는 1초에 가는 거리 */
    private static Vec3 fly(int index, double age, double speed, double up, double gravity) {
        double a = index * 2.39996, high = dice(index, 1), far = speed * (0.45 + 0.75 * dice(index, 2)) * Math.sqrt(1 - high * high * 0.7);
        return new Vec3(Math.cos(a) * far * age, up * (0.35 + high) * age - gravity * age * age / 2, Math.sin(a) * far * age);
    }

    static Effect firework(double high) {
        ShotLook[] looks = {ShotLook.GOLD, ShotLook.PINK, ShotLook.CYAN, ShotLook.GREEN};
        return new Voxels(0, 1.1, (v, t) -> {
            v.frame(new Vec3(0, high, 0), 0, 1);
            v.flash(Vec3.ZERO, t, 34, 0xFFE0B0);
            for (int i = 0; i < Quality.few(70); i++) {
                ShotLook look = looks[i % 4];
                v.lit(fly(i, t, 74, 64, 70), 2.3 * (1 - t / 1.1), dice(i, (int) (t * 14)) > 0.6 ? pale(look) : deep(look), i + t * 4);
            }
        });
    }

    // ---- 마법구 ----

    /** way는 시각마다의 자리. end초에 맞는다. */
    static Effect orb(Effect.Place way, double end) {
        return new Voxels(0, end + 0.2, (v, t) -> {
            // 지나온 자리에 남는 꼬리
            int trail = Quality.few(46);
            for (int i = 0; i < trail; i++) {
                double a = wrap(t * 1.5 + dice(i, 1)), w = i * 2.4 + t * 3, then = t - a * 0.22;
                if (then < 0 || then > end) continue;
                v.lit(way.at(then).add(Math.cos(w) * 5 * (1 - a), Math.sin(w) * 5 * (1 - a), Math.sin(w * 1.7) * 5 * (1 - a)), (3.6 * (1 - a) + 0.2) * (0.6 + 0.5 * dice(i, 3)),
                        a < 0.3 ? 0xE0B8FF : a < 0.65 ? 0xA050F0 : 0x6028C0, i + t * 4);
            }
            if (t >= end) return;
            v.frame(way.at(t), 0, 0.9 * ramp(-0.05, 0.12, t));
            v.halo(Vec3.ZERO, 46, 0x7030E0, 0.55);
            v.lit(Vec3.ZERO, 7 + 0.4 * Math.sin(t * 9), 0xF0DCFF, t * 3);
            int shell = Math.max(26, Quality.few(54));
            double tile = 2.7 * Math.sqrt(54.0 / shell);
            for (int i = 0; i < shell; i++) {
                Vec3 out = ball(i, shell).yRot((float) (t * 1.6));
                v.box(out.scale(8.2 + 0.55 * (1 + Math.sin(t * 5 + i * 1.3))), tile, tile, 1.1, new int[]{0x7A3AE0, 0x9A5CF4, 0x5A28B8, 0xC49CFF}[i % 4], -Math.asin(out.y), Math.atan2(out.x, out.z), 0);
            }
            for (int j = 0; j < 2; j++) {
                for (int i = 0; i < 20; i++) {
                    double a = i * CIRCLE / 20 + t * (j > 0 ? -3 : 3.6), k = i % 10 / 10.0;
                    v.lit(Voxels.turned(Math.cos(a) * 13.6, 0, Math.sin(a) * 13.6, 0.5 + j * 1.5, 0, 0.5 - j * 0.9), 1.9 * (1 - k) + 0.3, j > 0 ? 0xFF9CF0 : 0xC0A0FF, a);
                }
            }
        });
    }

    /** 구슬이 깨지며 수정 조각이 튄다. */
    static Effect orbHit(double far) {
        return new Voxels(0, 0.7, (v, t) -> {
            v.flash(Vec3.ZERO, t, Math.min(40, far * 1.2), 0xB070FF);
            double k = 1 - t / 0.7, gone = ease(0, 0.6, t);
            int count = Quality.few(54);
            for (int i = 0; i < count; i++) {
                Vec3 out = ball(i, count);
                double size = 2.8 * k * (0.6 + 0.8 * dice(i, 2));
                v.box(out.scale(8 + far * gone * (0.5 + 0.6 * dice(i, 1))).add(0, -24 * t * t, 0), size, size, 1.2 * k, i % 2 > 0 ? 0x9A5CF4 : 0x6A30D0, i + t * 8, i, t * 6);
                if (i % 2 == 0) v.lit(out.scale(6 + far * 1.1 * gone * dice(i, 4)), 1.8 * k, i % 4 > 0 ? 0xFF9CF0 : 0xD0B0FF, i);
            }
        });
    }

    // ---- 하데스의 영혼탄 ----

    /** leave초에 떠나 hit초에 맞는다. */
    static Effect soul(Effect.Place way, double leave, double hit) {
        return new Voxels(0, hit + 0.25, (v, t) -> {
            Vec3 head = way.at(Math.min(t, hit)), gap = way.at(Math.min(t, hit) + 0.02).subtract(way.at(Math.min(t, hit) - 0.02));
            boolean flies = t > leave && gap.lengthSqr() > 1e-4;
            Vec3 ahead = flies ? gap.normalize() : new Vec3(0, 0, -1);
            Vec3 side = Math.abs(ahead.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(ahead.z, 0, -ahead.x).normalize(), up = ahead.cross(side);
            double trail = 0.24 * clamp((t - leave) / 0.15);
            int count = Quality.few(20);
            for (int j = 0; j < 5; j++) {
                double w = j * CIRCLE / 5;
                for (int i = 0; i < count; i++) {
                    double k = (i + 0.5) / count, then = t - k * trail, size = (4.4 - j % 2) * (1 - k) + 0.3;
                    if (then > hit) continue;
                    Vec3 at = way.at(Math.max(0, then)).subtract(ahead.scale(3 + 12 * k)).add(side.scale(Math.cos(w) * 4 * (1 - k * 0.4) + Math.cos(k * 6 - t * 8 + j * 2) * 3 * k))
                            .add(up.scale(Math.sin(w) * 4 * (1 - k * 0.4) + Math.sin(k * 7 - t * 9 + j) * 3.4 * k));
                    v.lit(at, size, k < 0.2 ? 0xB8FBFF : k < 0.55 ? 0x38CDEE : 0x1878C0, w);
                }
            }
            if (t >= hit) return;
            v.halo(head, 44, 0x20A8D0, 0.6);
            v.skull(head, 1.05 * ramp(-0.1, 0.1, t), -Math.asin(ahead.y), Math.atan2(ahead.x, ahead.z), 0.09 * Math.sin(t * 4), 0.55 + 0.45 * Math.sin(t * 8), 0x9CF0F4, 0x0C4454, 0xFFFFFF);
        });
    }

    // ---- 터지기 ----

    /** 아래에 있는 땅까지의 높이(음수). 여섯 블록 안에 없으면 그만큼 */
    private static double floor(Vec3 world) {
        var player = Minecraft.getInstance().player;
        if (player == null) return -8;
        HitResult hit = player.level().clip(new ClipContext(world, world.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return (hit.getLocation().y - world.y) * 16;
    }

    /** 조커 카드가 색종이와 카드를 흩뿌리며 터진다. */
    static List<Effect> joker(Vec3 world, double range) {
        double size = range * 16 / JOKER_WIDE, floor = floor(world) / size, piece = Math.max(1, 1 / size);
        List<Effect> effects = new ArrayList<>();
        effects.add(new Voxels(0, 2, (v, t) -> {
            v.frame(Vec3.ZERO, 0, size);
            v.flash(Vec3.ZERO, t, 40, 0xFFC8F0);
            if (t < 0.5) {
                v.ring(new Vec3(0, floor + 1, 0), 6 + 79 * Math.sqrt(t), 44, 3.4 * piece * (1 - t * 2), 0xFF5AA8);
                v.ring(new Vec3(0, floor + 1, 0), 4 + 58 * Math.sqrt(t), 36, 3 * piece * (1 - t * 2), 0xFFD040);
            }
            for (int i = 0; t < 0.7 && i < Quality.few(26); i++) {
                v.box(fly(i + 60, 1 - Math.exp(-t * 5), 26, 22, 0), 6.5 * piece * (1 - t / 0.7) * (0.6 + 0.6 * dice(i, 4)), SMOKE[i % 4], i + t);
            }
            for (int i = 0; i < Quality.few(120); i++) {
                double fall = Math.max(0, t - 0.12), left = piece * Math.min(1, (2 - t) * 3);
                Vec3 at = fly(i, 1 - Math.exp(-t * 2.6), 62, 74, 0).add(Math.sin(t * 7 + i) * 2.5, -34 * fall * fall - 10 * fall, 0);
                boolean landed = at.y < floor + 0.5;
                if (landed) at = new Vec3(at.x, floor + 0.5, at.z);
                v.box(at, 2.5 * left, 0.5 * left, 1.7 * left, CONFETTI[i % 6], landed ? 0 : t * 11 + i, i, landed ? 0 : t * 8 + i);
            }
        }));
        for (int i = 0; i < 9; i++) {
            double a = i * CIRCLE / 9 + 0.2, up = 0.6 + 0.5 * dice(i, 3), lies = floor + 0.8 + i * 0.05;
            int index = i;
            Effect.Place place = t -> new Vec3(Math.cos(a) * 60 * (1 - Math.exp(-t * 3.2)), Math.max(lies, 58 * t * up - 62 * t * t), Math.sin(a) * 60 * (1 - Math.exp(-t * 3.2))).scale(size);
            effects.add(new ModelEffect("jack_card").look(CARDS[i % 3]).at(place).time(0, 1.9).scale(new double[]{0, 0.55 * size * piece}, new double[]{1.6, 0.55 * size * piece}, new double[]{1.9, 0})
                    .turn(t -> place.at(t).y <= lies * size + 0.01 ? new Vec3(90, index * 50, 0) : new Vec3(t * 520 + index * 40, t * 740 + index * 57, index * 30)));
        }
        return effects;
    }

    /** 불씨가루가 불붙은 꽃잎으로 터지고 땅에 불꽃 한 송이가 핀다. */
    static Effect petals(Vec3 world, double range) {
        double size = range * 16 / BLOOM_WIDE, floor = floor(world) / size;
        return new Voxels(0, 2.1, (v, t) -> {
            v.frame(Vec3.ZERO, 0, size);
            v.flash(Vec3.ZERO, t, 52, 0xFFC070);
            double open = 1 - Math.exp(-t * 7), left = clamp((1.7 - t) * 1.6);
            for (int i = 0; left > 0 && i < 8; i++) {
                double a = i * CIRCLE / 8, cos = Math.cos(a), sin = Math.sin(a);
                for (int j = 0; j < 9; j++) {
                    double k = (j + 0.5) / 9, wide = Math.sin(k * Math.PI) * 8.5, far = 6 + k * 50 * open;
                    for (int s = -2; s <= 2; s++) {
                        if (Math.abs(s) > 1 && (k < 0.2 || k > 0.86)) continue;
                        double off = wide * s / 2 * open, shown = left * (0.75 + 0.35 * dice(i * 9 + j + s, (int) (t * 12)));
                        v.lit(new Vec3(cos * far - sin * off, floor + 0.9 + 0.3 * Math.sin(t * 14 + i + j), sin * far + cos * off), 5 * Math.min(1, shown), 1, 4 * Math.min(1, shown),
                                Math.abs(s) == 2 || j == 8 ? 0xFFD060 : j < 3 ? 0xFF9030 : 0xE8385A, 0, -a, 0);
                    }
                }
            }
            for (int i = 0; t < 0.55 && i < Quality.few(30); i++) {
                v.lit(fly(i + 40, 1 - Math.exp(-t * 6), 24, 30, 0), 11 * (1 - t / 0.55) * (0.6 + 0.6 * dice(i, 4)), FIRE[(int) Math.min(4, (t * 1.5 + dice(i, 5) * 0.2) * 5)], i + t * 3);
            }
            for (int i = 0; i < Quality.few(64); i++) {
                double fall = Math.max(0, t - 0.15), burnt = clamp(t * 0.75 + dice(i, 6) * 0.35), big = Math.min(1, (2.1 - t) * 2.5) * (0.8 + 0.5 * dice(i, 7));
                Vec3 at = fly(i, 1 - Math.exp(-t * 3), 58, 66, 0).add(Math.sin(t * 4 + i) * 3, -20 * fall * fall - 6 * fall, Math.cos(t * 3 + i) * 3);
                boolean landed = at.y < floor + 0.7;
                if (landed) at = new Vec3(at.x, floor + 0.7, at.z);
                double tilt = landed ? 0 : t * 5 + i, lean = landed ? 0 : t * 4 + i * 2;
                int color = burnt > 0.85 ? 0x4A3438 : burnt > 0.6 ? 0x9A4048 : PETALS[i % 3];
                v.box(at, 4.4 * big, 0.6 * big, 3.4 * big, color, tilt, i, lean);
                v.box(at.add(Voxels.turned(2.6 * big, 0, 0, tilt, i, lean)), 2 * big, 0.6 * big, 2.2 * big, color, tilt, i, lean);
                for (int s = -1; burnt < 0.95 && s <= 1; s++) {
                    v.lit(at.add(Voxels.turned((Math.abs(s) * 0.8 - 2.6) * big, 0, s * 2 * big, tilt, i, lean)), 1.4 * big, 1.1 * big, 1.8 * big, dice(i, (int) (t * 14) + s) > 0.5 ? 0xFFD050 : 0xFF7020, tilt, i, lean);
                }
            }
            for (int i = 0; t < 1.9 && i < Quality.few(40); i++) {
                double a = wrap(t * 0.8 + dice(i, 1));
                if (t * 0.8 > dice(i, 1) * 0.3) v.lit(new Vec3((dice(i, 2) - 0.5) * 76 + Math.sin(t * 5 + i) * 3, floor + 3 + a * 56, (dice(i, 3) - 0.5) * 76), 1.8 * (1 - a), 0xFFA040, i + t);
            }
        });
    }

    // ---- 때렸을 때. tall은 맞은 몸의 키 ----

    /** 도안은 키가 32인 몸에 맞춰 그렸다. */
    private static double fit(double tall) {
        return Math.max(0.35, tall / 32);
    }

    /** 위아래에서 독니가 물고, 독이 흘러내리며 거품이 끓는다. */
    static Effect venom(double tall) {
        return new Voxels(0, 1.7, (v, t) -> {
            v.frame(Vec3.ZERO, v.toViewer(), fit(tall));
            double shut = ramp(0, 0.16, t), off = ramp(0.3, 0.52, t), left = 1 - off, front = 8.5 + (1 - shut) * 4;
            for (int jaw = -1; left > 0.02 && jaw <= 1; jaw += 2) {
                double away = 22 * (1 - shut) + 12 * off;
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 9; i++) {
                        double k = i / 9.0;
                        v.box(new Vec3(side * 4.5, 20 + jaw * (1.5 + away + (8 - i) * 1.5), front - k * k * 2.5), 3.6 * (1 - k * 0.85) * left, 1.7 * left, 3.4 * (1 - k * 0.8) * left,
                                k > 0.7 ? 0x9CF04A : k > 0.4 ? 0xE6F4C0 : 0xFFFBE8, 0, 0, 0);
                    }
                }
                Vec3 gum = new Vec3(0, 20 + jaw * (15 + away), front - 1.5);
                v.box(gum, 15 * left, 3.4 * left, 7 * left, 0x3F8A34, 0, 0, 0);
                v.box(gum.add(0, -jaw * 2, 1), 13 * left, 1.2 * left, 5.5 * left, 0xC8486A, 0, 0, 0);
            }
            double age = t - 0.14;
            if (age < 0) return;
            v.flash(new Vec3(0, 20, 7), age, 16, 0x90FF50);
            for (int i = 0; age < 1 && i < Quality.few(34); i++) {
                Vec3 at = new Vec3((dice(i, 1) - 0.5) * 74 * age, Math.max(0.5, 20 + (dice(i, 2) * 50 - 4) * age - 88 * age * age), 5 + dice(i, 3) * 36 * age);
                v.box(at, 3.1 * (1 - age) * (0.6 + 0.7 * dice(i, 4)), new int[]{0x6CD832, 0xA8F050, 0x3C9A28}[i % 3], i);
            }
            for (int i = 0; i < Quality.few(20); i++) {
                double a = age * 1.15 - dice(i, 5) * 0.6, w = i * 2.4;
                if (a < 0 || a > 1) continue;
                double size = (1.2 + 3.2 * dice(i, 6)) * Math.min(1, a * 5);
                Vec3 at = new Vec3(Math.cos(w) * (9 + dice(i, 7) * 4) + Math.sin(age * 6 + i), 5 + a * 30, Math.sin(w) * (6 + dice(i, 8) * 4));
                if (a < 0.88) {
                    v.box(at, size, size, size, i % 2 > 0 ? 0x58B832 : 0x7BE040, 0, 0, 0);
                    v.lit(at.add(-size * 0.3, size * 0.35, size * 0.5), size * 0.3, size * 0.3, size * 0.15, 0xF0FFC0, 0, 0, 0);
                } else for (int j = 0; j < 4; j++) v.lit(at.add(Math.cos(j * 1.57) * size, Math.sin(j * 1.57) * size, 0), 1, 0xB0FF60, i);
            }
            for (int i = 0; i < 14; i++) {
                double shown = Math.min(1, (1.55 - age) * 4), drop = clamp(age * 1.6 - dice(i, 9) * 0.3) * (4 + 9 * dice(i, 3));
                if (shown > 0) v.box(new Vec3((dice(i, 1) - 0.5) * 15, 24 * (1 - 0.3 * dice(i, 2)) - drop / 2, 2.6), 1.5 * shown, drop * shown, 0.8, i % 2 > 0 ? 0x62C432 : 0x8AE446, 0, 0, 0);
            }
        });
    }

    /** 불길이 몸을 타고 오른다. */
    static Effect blaze(double tall) {
        return new Voxels(0, 1.7, (v, t) -> {
            v.frame(Vec3.ZERO, 0, fit(tall));
            double up = ramp(0, 0.35, t), left = clamp((1.45 - t) * 2.4);
            v.flash(new Vec3(0, 18, 4), t, 22, 0xFFB050);
            v.halo(new Vec3(0, 14, 0), 60, 0xFF7020, 0.4 * up * left);
            int tongues = Math.max(9, Quality.few(15)), steps = Quality.get() == Quality.HIGH ? 11 : 8;
            for (int i = 0; left > 0 && i < tongues; i++) {
                double a = i * CIRCLE / tongues, far = new double[]{8.6, 6.2, 10.2}[i % 3], high = (14 + 22 * dice(i, 1)) * up * left * (1 + 0.25 * Math.sin(t * 17 + i * 2));
                double x = Math.cos(a) * far * 1.05, z = Math.sin(a) * far * 0.85;
                for (int j = 0; j < steps; j++) {
                    double k = j / (double) steps, size = (3.6 * Math.sin((0.25 + k * 0.75) * Math.PI) + 0.5) * left, w = t * 9 + i * 1.9 - k * 5, heat = k + dice(i, 9) * 0.3;
                    v.lit(new Vec3(x * (1 - k * 0.3) + Math.sin(w) * 2.4 * k, 1 + k * high, z * (1 - k * 0.3) + Math.cos(w) * 2 * k), size, high / steps * 1.15, size,
                            heat < 0.35 ? 0xFFE070 : heat < 0.68 ? 0xFF9428 : 0xE83A18, 0, 0, 0);
                }
            }
            for (int i = 0; t < 1.55 && i < Quality.few(30); i++) {
                double a = wrap(t * 1.3 + dice(i, 3));
                if (t > a * 0.6) v.lit(new Vec3((dice(i, 4) - 0.5) * 24 + Math.sin(t * 7 + i) * 2, 6 + a * 46, (dice(i, 5) - 0.5) * 24), 2 * (1 - a), a < 0.4 ? 0xFFE080 : 0xFF6A20, i + t);
            }
            for (int i = 0; t > 0.4 && i < Quality.few(12); i++) {
                double a = wrap(t * 0.9 + dice(i, 7));
                v.box(new Vec3((dice(i, 8) - 0.5) * 12 + a * 5, 32 + a * 22, (dice(i, 9) - 0.5) * 10), 4 * hump(a) * clamp((1.7 - t) * 3), i % 2 > 0 ? 0x5C4C52 : 0x4A3C44, i + a * 3);
            }
        });
    }

    /** 해골이 머리를 물고, 글자 고리 셋이 몸을 조인다. */
    static Effect curse(double tall) {
        return new Voxels(0, 1.8, (v, t) -> {
            v.frame(Vec3.ZERO, v.toViewer(), fit(tall));
            double hold = ramp(0.5, 0.75, t), left = clamp((1.75 - t) * 3.5), size = 1.35 * ramp(0, 0.28, t) * left, high = 47 - 6 * ramp(0.5, 0.64, t) + 4 * ramp(0.8, 1.2, t);
            v.halo(new Vec3(0, high, 0), 40, 0x9030E0, 0.4 * left);
            v.skull(new Vec3(0, high, 0), size, 0.16, 0.18 * Math.sin(t * 3), 0, t < 0.5 ? ramp(0.15, 0.45, t) : 1 - ramp(0.52, 0.64, t), 0xD8C8F0, 0x2A1040, 0xFF50FF);
            for (int i = 0; i < Quality.few(24); i++) {
                double a = wrap(t * 1.4 + dice(i, 1)), w = i * 2.4;
                v.lit(new Vec3(Math.cos(w) * 7 * (1 - a * 0.5), high + 4 + a * 15, Math.sin(w) * 7 * (1 - a * 0.5)), 3.8 * (1 - a) * left * ramp(0, 0.28, t), a < 0.4 ? 0xC060FF : 0x6A28C8, i + t * 4);
            }
            int signs = Quality.get() == Quality.LOW ? 9 : 14;
            for (int j = 0; j < 3; j++) {
                double far = mix(25, 9.8, hold) + j * 0.4, y = 8 + j * 10 + (1 - hold) * (j - 1) * 3, big = mix(1, 0.55, hold) * 16 / signs, shown = ramp(0.05 * j, 0.2 + 0.05 * j, t) * left;
                int color = hold > 0.9 && t < 0.95 ? 0xFF9CFF : 0xB050FF;
                for (int i = 0; i < signs; i++) {
                    double a = i * CIRCLE / signs + t * (j % 2 > 0 ? -3 : 3) * (1 - hold * 0.7), kind = dice(i, j * 5);
                    Vec3 at = new Vec3(Math.sin(a) * far, y, Math.cos(a) * far), along = new Vec3(Math.cos(a), 0, -Math.sin(a)).scale(big);
                    v.lit(at, 3.6 * big * shown, 0.8 * shown, 0.7, color, 0, a, 0);
                    if (kind > 0.35) v.lit(at.add(0, 1.7 * big, 0), 0.9 * shown, 3 * big * shown, 0.7, color, 0, a, 0);
                    if (kind < 0.7) v.lit(at.add(along).add(0, -1.6 * big, 0), 0.9 * shown, 2.8 * big * shown, 0.7, color, 0, a, 0);
                }
            }
            v.flash(new Vec3(0, 18, 4), t - 0.62, 22, 0xC050FF);
            for (int i = 0; i < Quality.few(22); i++) {
                double a = wrap(t * 0.9 + dice(i, 6)), w = i * 2.4;
                v.box(new Vec3(Math.cos(w) * (12 + 5 * a), 1 + a * 9, Math.sin(w) * (12 + 5 * a)), 5 * hump(a) * left * Math.min(1, t * 4), new int[]{0x2C1840, 0x40245A, 0x1C1028}[i % 3], i + a * 2);
            }
        });
    }
}
