package levelzombies.client.fx;

import levelzombies.ability.BodySize;
import levelzombies.ability.HighAbilities;
import levelzombies.client.ClientZombies;
import levelzombies.client.look.Gulps;
import levelzombies.client.look.Looks;
import levelzombies.net.Show;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.DevourLooks.PALE;
import static levelzombies.client.fx.DevourLooks.SOUL;
import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** [흡수] 좀비가 플레이어를 삼키는 장면과, 죽으면서 빼앗은 것을 쏟아 내는 장면 */
final class DevourScenes {
    /** 이보다 멀리서 죽었으면 혀로 잡지 않고 조각만 날아간다 (블록) */
    private static final double LASH = 9;
    /** 몸이 부서지기 시작하는 순간 */
    private static final double TORN = 0.42;
    /** 배가 터지는 순간 */
    static final double BURST = 0.4;

    private DevourScenes() {
    }

    // ---- 삼키는 순간 ----

    /** number는 삼키기 전의 단계 */
    static void swallow(Show show) {
        Minecraft game = Minecraft.getInstance();
        if (!(game.level.getEntity(show.source()) instanceof LivingEntity victim) || !(game.level.getEntity(show.target()) instanceof LivingEntity eater)) return;
        int before = (int) show.number();
        List<PlayerShape.Bit> shape = PlayerShape.of(victim);
        double speed = Gulps.begin(eater.getId(), victim.getId(), before);
        Vec3 place = show.origin();
        float yaw = victim.yBodyRot;
        EffectScreen.add(new SceneView(new Spot(eater.position(), 0, 1), eater.position(), eater.getId(), false, EffectScreen.now()).follow(eater.getId())
                .add(new Wear(0, Gulps.END / speed, (w, t) -> {
                    if (eater.isRemoved()) return;
                    float body = Mth.rotLerp(game.getFrameTime(), eater.yBodyRotO, eater.yBodyRot);
                    double size = BodySize.scale(eater) * (eater.isBaby() ? 0.5 : 1);
                    w.frame(Vec3.ZERO, body, size);
                    ZombieSync info = ClientZombies.get(eater);
                    int now = info == null ? before + 1 : info.abilities().getOrDefault(HighAbilities.ABSORPTION, before + 1);
                    gulp(w, t * speed, shape, w.inside(place), Twist.turn(Math.toRadians(body - yaw)), 1 / size, Looks.mouth(eater) + 1, before, now, show.seconds() > 0 ? 0 : before);
                })));
    }

    /**
     * @param at    삼켜지는 사람의 발밑. 좀비의 자리에서 잰다.
     * @param turn  그 사람이 보는 쪽
     * @param small 좀비가 큰 만큼 작아 보이는 사람의 크기
     * @param taken 빼앗는 것이 몇 단계의 것까지인가
     */
    private static void gulp(Wear w, double t, List<PlayerShape.Bit> shape, Vec3 at, Twist turn, double small, double front, int before, int now, int taken) {
        Vec3 mouth = new Vec3(0, 16.4, front), chest = at.add(0, 18 * small, 0), way = chest.subtract(mouth);
        double far = way.length();
        double lash = far < LASH * 16 * small ? ramp(0.22, 0.4, t) * (1 - ramp(1.35, 1.7, t)) : 0;
        if (lash > 0.02 && far > 1) tongue(w, t, mouth, way, lash);
        // 두 팔을 들고 버티다가 배의 입으로 빨려 든다.
        double lift = 1.5 * ramp(0.05, 0.3, t), shake = t > 0.12 && t < TORN ? sin(t * 90) * 0.4 : 0;
        Vec3 flat = new Vec3(way.x, 0, way.z), ahead = flat.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : flat.normalize(), side = new Vec3(ahead.z, 0, -ahead.x);
        double swing = Math.min(26, 6 + far * 0.5);
        for (int i = 0; i < shape.size(); i++) {
            PlayerShape.Bit bit = shape.get(i);
            double y = bit.y(), z = bit.z();
            if (bit.arm()) {
                double down = bit.y() - 22, c = cos(lift), s = sin(lift);
                y = 22 + down * c + bit.z() * s;
                z = -down * s + bit.z() * c;
            }
            Vec3 from = at.add(turn.at((bit.x() + shake) * small, y * small, z * small));
            double late = from.subtract(chest).dot(ahead) * 0.026, k = clamp((t - TORN - 0.18 - late - dice(i, 1) * 0.18 - bit.y() * 0.004) / 0.72), fall = k * k;
            if (k >= 1) continue;
            double round = fall * 7 + i * 0.02, loose = (1 - fall) * fall * swing, size = 2 * small * (1 - fall * 0.62);
            Vec3 spot = from.lerp(mouth, fall).add(side.scale(cos(round) * loose * 0.8 - loose * 0.4)).add(0, sin(round) * loose * 0.55, 0);
            int color = t < TORN && t > 0.1 ? shade(bit.color(), 0.4, 0xFF4040) : DevourLooks.stained(bit.color(), fall * 0.7, i);
            w.box(spot, size, size, size * (1 + 4.8 * fall * (1 - fall)), color, k > 0 ? Twist.along(way).then(Twist.lean(round * 0.3)) : turn);
        }
        if (t > 0.5 && t < Gulps.SHUT) {
            double reach = Math.min(28, far);
            Twist line = Twist.along(way);
            w.swirl(26, (i, a) -> {
                double k = wrap(t * 1.6 + dice(i, 1)), wide = 22 * (1 - k);
                w.lit(mouth.add(line.at(cos(a + k * 5) * wide * 0.7, sin(a + k * 5) * wide * 0.55, (1 - k) * reach)), 0.4, 0.4, 2.6 * (1 - k) + 0.6, i % 3 > 0 ? SOUL : PALE, line);
            });
        }
        loot(w, t, mouth, at, small, taken);
        if (t > Gulps.SHUT && t < 2.5) {
            double k = (t - Gulps.SHUT) / 0.7, wide = 1.8 * (1 - k);
            for (int i = 0; i < 30; i++) {
                double a = i * CIRCLE / 30;
                w.lit(cos(a) * (5 + k * 17), 16.4 + sin(a) * (5 + k * 17), front + 1, wide, wide, 0.8, i % 2 > 0 ? SOUL : 0xFFFFFF, Twist.lean(a));
            }
            w.halo(0, 16, front + 2, 40 * (1 - k) + 8, 0x40FFD8, 1 - k);
        }
        // 한 단계 오르는 빛
        if (t > Gulps.GAIN && t < Gulps.GAIN + 0.65) {
            double k = (t - Gulps.GAIN) / 0.65;
            for (int i = 0; i < 34; i++) {
                double a = i * CIRCLE / 34 + k * 3;
                w.lit(cos(a) * 11, k * 42, sin(a) * 11, 1.5, 1.2, 1.5, SOUL, Twist.turn(-a));
                w.lit(cos(a) * 11, k * 42 - 3, sin(a) * 11, 0.4, 5 * dice(i, 4), 0.4, 0x2CB09A, Twist.NONE);
            }
        }
        if (t > Gulps.SHUT && t < Gulps.END - 0.05) DevourLooks.teeth(w, 54 + 1.5 * sin(Math.min(1, (t - Gulps.SHUT) * 5) * PI), t < Gulps.GAIN ? before : now);
    }

    private static void tongue(Wear w, double t, Vec3 mouth, Vec3 way, double lash) {
        Vec3 ahead = way.normalize();
        Twist line = Twist.along(way);
        double length = way.length() * lash, step = length / 16;
        for (int i = 0; i < 16; i++) {
            double u = i / 15.0, thick = 2.6 - u * 0.8;
            Vec3 at = mouth.add(ahead.scale((i + 0.5) * step)).add(line.at(sin(t * 24 + i * 0.7) * 0.7 * (1 - u), sin(u * PI) * 3, 0));
            w.box(at, thick, 1.5, step + 0.5, i % 2 > 0 ? 0xD04A68 : 0xA82C4C, line);
        }
    }

    /** 그 단계가 가져가는 것만 함께 빨려 든다. */
    private static void loot(Wear w, double t, Vec3 mouth, Vec3 at, double small, int stage) {
        for (int i = 0; i < 12; i++) {
            double k = clamp((t - 0.7 - i * 0.05) / 0.7);
            if (k <= 0 || k >= 1) continue;
            Vec3 from = at.add(0, (6 + i * 2) * small, 0), now = from.lerp(mouth, k * k).add(cos(i * 2.4 + k * 5) * 6 * sin(k * PI), sin(k * 8 + i) * 5 * sin(k * PI), 0);
            Twist turn = q(0, k * 5 + i, k * 7);
            if (i < 3 && stage >= 3) DevourLooks.orb(w, now, 1.9, i, t);
            else if (i >= 3 && i < 8 && stage >= 5) DevourLooks.icon(w, now, turn, 0.8 * (1 - k * 0.5), i);
            else if (i >= 8 && stage >= 6) DevourLooks.plate(w, now, turn, 1 - k * 0.5, i - 8);
        }
    }

    // ---- 되찾는 순간 ----

    /** number는 쏟아진 아이템의 수 * 2에, 경험치가 있으면 1을 더한 것 */
    static void spill(Show show) {
        Entity zombie = Minecraft.getInstance().level.getEntity(show.source());
        double size = zombie instanceof LivingEntity body ? BodySize.scale(body) * (body.isBaby() ? 0.5 : 1) : 1, front = zombie instanceof LivingEntity body ? Looks.mouth(body) : 6;
        ZombieSync info = zombie == null ? null : ClientZombies.get(zombie);
        int number = (int) show.number(), stage = info == null ? 1 : info.abilities().getOrDefault(HighAbilities.ABSORPTION, 1);
        EffectScreen.add(new SceneView(new Spot(show.origin(), 0, 1), show.origin(), show.source(), false, EffectScreen.now())
                .add(new Wear(0, 3, (w, t) -> {
                    w.frame(Vec3.ZERO, show.yaw(), size);
                    if (t < BURST) DevourLooks.haul(w, t, stage, front, 0);
                    else pour(w, t - BURST, number / 2, number % 2 > 0);
                })));
    }

    private static void pour(Wear w, double c, int items, boolean experience) {
        w.flash(0, 17, 6, c, 26, SOUL);
        if (c < 0.5) {
            for (int i = 0; i < 40; i++) {
                double a = i * CIRCLE / 40, far = 6 + c * 70;
                w.lit(cos(a) * far, 1, sin(a) * far, 2.6 * (1 - c * 2), 1.2, 1.4, i % 2 > 0 ? SOUL : 0xFFFFFF, Twist.turn(PI / 2 - a));
            }
        }
        w.ember(40 * (1 - ramp(1.4, 2.4, c)), 0x18B89C, 0.6);
        // 흩어졌다가 진짜 아이템이 떨어진 가운데로 모이며 사라진다.
        double back = 1 - ramp(1.3, 1.9, c);
        if (back > 0.02) {
            for (int i = 0; i < Math.min(9, items); i++) {
                Vec3 at = tossed(i * CIRCLE / 9 + 0.3, 14 + 3 * (i % 3), 36 + 10 * dice(i, 2), c, back);
                DevourLooks.icon(w, at, Twist.turn(c * 2.2 + i), 0.95 * back, i);
            }
            for (int i = 0; i < Math.min(4, items - 9); i++) DevourLooks.plate(w, tossed(i * CIRCLE / 4 + 0.9, 19, 30 + 4 * i, c, back), q(0, i + c, 0), back, i);
            if (experience) w.swirl(24, (i, a) -> DevourLooks.orb(w, tossed(a, 8 + 9 * dice(i, 1), 26 + 22 * dice(i, 2), c, back), 1.9 * back, i, c));
        }
        double k = clamp(c / 2.6);
        Vec3 at = new Vec3(3 * sin(k * 7), 16 + k * 32, 0);
        DevourLooks.ghost(w, at, Twist.turn(0.5 * sin(k * 9)), 1.7 * sin(Math.min(1, k * 4) * PI / 2) * (1 - ramp(0.75, 1, k)));
        w.halo(at.x, at.y, at.z, 30, 0x40E8C8, 0.5 * (1 - k));
    }

    /** 배에서 튀어 나가 땅에 떨어진다. */
    private static Vec3 tossed(double angle, double wide, double up, double c, double back) {
        double lands = 2 * up / 70, k = Math.min(c, lands), far = wide * k * back;
        return new Vec3(cos(angle) * far, Math.max(2, 17 + up * k - 35 * k * k - 14 * k / lands), sin(angle) * far);
    }

    /** 흡수 좀비의 몸이 부풀었다가 터진다. */
    static void burst(Wear w, double t, int[] shape, int skip) {
        double c = t - BURST, big = Math.sqrt(skip);
        if (c < 0) {
            double swell = ramp(0, BURST, t), wide = 1 + 0.34 * swell * swell, shake = sin(t * 70) * 0.5 * swell;
            DeathScenes.pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> w.box(x * wide + shake, y * (1 + 0.05 * swell), z * wide, 2 * big * wide, shade(color, swell * 0.4, 0x90FFE8), Twist.NONE));
            for (int i = 0; i < 14; i++) {
                if (swell > i / 15.0) w.lit((dice(i, 1) - 0.5) * 9 + shake, 6 + dice(i, 2) * 22, 7.2 * wide, 0.6, 2 + 4 * dice(i, 3), 0.6, 0xC8FFF0, Twist.lean((dice(i, 5) - 0.5) * 2.4));
            }
            return;
        }
        w.flash(0, 17, 6, c, 26, SOUL);
        double fade = DeathScenes.fade(t) * big;
        DeathScenes.pieces(shape, 0, shape.length, skip, (x, y, z, color, i) -> {
            boolean low = y < 9 || i % 5 == 0;
            DeathScenes.Thrown h = DeathScenes.Thrown.of(x, y, z, i, Math.max(0, low ? c - 0.12 : c), low ? 1.2 : 3.4, low ? 6 : 34);
            double s = (low ? 2 : 1.7) * fade;
            w.box(h.x(), h.y(), h.z(), s, h.down() ? s * 0.7 : s, s, shade(color, h.down() ? 0.3 : 0, 0x1A0C14), q(i + h.time() * 7, h.time() * 5, i));
        });
    }
}
