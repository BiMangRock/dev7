package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.VertexFormat;
import levelzombies.LevelZombies;
import levelzombies.ability.Abilities;
import levelzombies.ability.Ability;
import levelzombies.ability.BodySize;
import levelzombies.ability.Dice;
import levelzombies.ability.Tier;
import levelzombies.client.look.Acts;
import levelzombies.client.look.Grips;
import levelzombies.data.ZombieData;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Effect.lerp;
import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.shade;
import static levelzombies.client.fx.Wear.sin;

/** 도박사가 던진 주사위와, 굴릴 때마다 등에 꽂히는 칩. 좌표는 Wear처럼 발밑이 0, 앞이 +Z다. */
final class DiceScenes {
    /** 던지는 순간이 동작에서 몇 초인가 */
    private static final double THROWN = 1;
    /** 장면의 시각: 주사위가 멈추고, 떠오르고, 그림이 돌고, 정해지고, 몸에 들어오고, 끝난다. 얻는 때는 Dice.REVEAL과 맞춘다. */
    private static final double LAND = 1, RISE = 1.24, SPIN = 1.54, STOP = 2.4, GOT = 2.8, END = 4.2;
    /** 나온 눈의 색. 능력 단계의 색과 같은 차례다. */
    private static final int[] COLORS = {0xFFF0C0, 0xB8BEC8, 0x62E450, 0x4A9CF8, 0xB068F4, 0xFF4A9C, 0xFFCC30};
    private static final int GOLD = 0xDCB044, IVORY = 0xFFF6DC, INK = 0x15121A, SHADOW = 0x000000;
    /** 눈마다 그 면이 보는 쪽과 점의 자리 */
    private static final Vec3[] SIDES = {Vec3.ZERO, new Vec3(0, 0, 1), new Vec3(0, 1, 0), new Vec3(1, 0, 0), new Vec3(-1, 0, 0), new Vec3(0, -1, 0), new Vec3(0, 0, -1)};
    private static final int[][][] PIPS = {{}, {{0, 0}}, {{-1, 1}, {1, -1}}, {{-1, 1}, {0, 0}, {1, -1}}, {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}},
            {{-1, -1}, {1, 1}, {-1, 1}, {1, -1}, {0, 0}}, {{-1, -1}, {-1, 0}, {-1, 1}, {1, -1}, {1, 0}, {1, 1}}};
    private static final Vec3 UP = new Vec3(0, 1, 0), FRONT = new Vec3(0, 0, 1);
    /** 주사위가 멈추는 자리와 떠오르는 자리, 능력 그림이 도는 자리 */
    private static final double SIDE = 25, AHEAD = 13;
    private static final Vec3 HANG = new Vec3(24, 26, 9), CARD = new Vec3(24, 45, 9);
    /** 놀이판의 반지름 */
    private static final double FELT = 15.5;

    private DiceScenes() {
    }

    // ---- 물건 ----

    /** 상아 주사위. 멈춘 뒤에는 나온 눈이 빛난다. */
    private static void die(Wear w, Vec3 at, Twist turn, double size, int shown, boolean gold) {
        int[] body = gold ? new int[]{0xF0B830, 0xFFDC70, 0xC88A1C} : new int[]{0xEEE4C8, 0xFFFAEA, 0xCFC19C};
        // 멈춘 뒤에는 밤에도 눈이 잘 보이게 몸까지 밝다.
        boolean bright = shown > 0;
        slab(w, at, turn, size, 1, 0.82, 0.82, body[0], bright);
        slab(w, at, turn, size, 0.82, 1, 0.82, body[1], bright);
        slab(w, at, turn, size, 0.82, 0.82, 1, body[0], bright);
        slab(w, at, turn, size, 0.92, 0.92, 0.92, body[2], bright);
        for (int face = 1; face <= Dice.FACES; face++) {
            Vec3 out = SIDES[face], up = Math.abs(out.y) > 0.5 ? new Vec3(1, 0, 0) : UP, side = out.cross(up);
            boolean on = face == shown;
            double wide = face == 1 ? 0.3 : 0.19;
            for (int[] pip : PIPS[face]) {
                Vec3 spot = out.scale(0.5).add(up.scale(pip[1] * 0.25)).add(side.scale(pip[0] * 0.25));
                if (on) dot(w, at, turn, spot, out, size, wide + 0.07, 0.05, gold ? 0x7A4A08 : shade(COLORS[shown], 0.7, SHADOW), false);
                dot(w, at, turn, on ? spot.add(out.scale(0.015)) : spot, out, size, wide, 0.07, on ? gold ? 0xFFFBE8 : COLORS[shown] : face == 1 ? 0xC02020 : INK, on);
            }
        }
    }

    private static void slab(Wear w, Vec3 at, Twist turn, double size, double wide, double high, double deep, int color, boolean lit) {
        part(w, at, turn, 0, 0, 0, wide, high, deep, color, size, lit);
    }

    private static void dot(Wear w, Vec3 at, Twist turn, Vec3 spot, Vec3 out, double size, double wide, double thick, int color, boolean lit) {
        Vec3 place = at.add(turn.of(spot.scale(size)));
        double x = (Math.abs(out.x) > 0.5 ? thick : wide) * size, y = (Math.abs(out.y) > 0.5 ? thick : wide) * size, z = (Math.abs(out.z) > 0.5 ? thick : wide) * size;
        if (lit) w.lit(place, x, y, z, color, turn);
        else w.box(place, x, y, z, color, turn);
    }

    /** 칩 하나. 납작한 쪽이 +Y다. */
    private static void chip(Wear w, Vec3 at, Twist turn, int color, double size, boolean lit) {
        if (!w.near) {
            part(w, at, turn, 0, 0, 0, 5, 1.5, 5, color, size, lit);
            part(w, at, turn, 0, 0, 0, 2.4, 1.7, 2.4, IVORY, size, false);
            return;
        }
        part(w, at, turn, 0, 0, 0, 5.4, 1.5, 2.6, color, size, lit);
        part(w, at, turn, 0, 0, 0, 2.6, 1.5, 5.4, color, size, lit);
        part(w, at, turn, 0, 0, 0, 4.4, 1.5, 4.4, shade(color, 0.18, SHADOW), size, lit);
        for (int side = -1; side <= 1; side += 2) {
            part(w, at, turn, side * 2.3, 0, 0, 1, 1.62, 1.1, IVORY, size, false);
            part(w, at, turn, 0, 0, side * 2.3, 1.1, 1.62, 1, IVORY, size, false);
        }
        part(w, at, turn, 0, 0, 0, 2.4, 1.7, 2.4, IVORY, size, false);
    }

    private static void part(Wear w, Vec3 at, Twist turn, double x, double y, double z, double wide, double high, double deep, int color, double size, boolean lit) {
        Vec3 place = at.add(turn.at(x * size, y * size, z * size));
        if (lit) w.lit(place, wide * size, high * size, deep * size, color, turn);
        else w.box(place, wide * size, high * size, deep * size, color, turn);
    }

    // ---- 등에 꽂힌 칩 ----

    /** 칩을 꽂는 막대 여섯이 뻗은 각도 */
    private static final double[] RAYS = {1.02, -1.02, 0.6, -0.6, 1.46, -1.46};
    /** 막대가 모이는 자리. 가슴뼈를 따라 움직인다. */
    private static final Vec3 HUB = new Vec3(0, 19, -7);

    /** 가슴이 지금 놓인 자리와 기운 정도 */
    private record Chest(Vec3 hub, Twist turn) {
        private static Chest of(LivingEntity zombie) {
            // 모델은 앞이 -Z라서 옆과 앞이 뒤집혀 있다.
            Vec3 hub = grip(zombie, 0, 0), up = grip(zombie, 0, 10).subtract(hub).normalize(), side = grip(zombie, 10, 0).subtract(hub).normalize();
            return new Chest(hub, Twist.axes(side, up));
        }

        private static Vec3 grip(LivingEntity zombie, double x, double y) {
            Vec3 rest = new Vec3(-HUB.x - x, HUB.y + y, -HUB.z), at = Grips.of(zombie.getId(), "chest", rest, rest);
            return new Vec3(-at.x, at.y, -at.z);
        }

        private Vec3 at(double angle, double far) {
            return hub.add(turn.at(sin(angle) * far, cos(angle) * far, 0));
        }

        private Vec3 slot(int index) {
            return at(RAYS[index % RAYS.length], 14 + index / RAYS.length * 1.95);
        }
    }

    static void rack(Wear w, LivingEntity zombie, List<Integer> dice) {
        Chest chest = Chest.of(zombie);
        for (int i = 0; i < RAYS.length; i++) {
            Twist turn = chest.turn.then(q(0, 0, -RAYS[i]));
            int chips = (dice.size() + RAYS.length - 1 - i) / RAYS.length;
            double length = chips > 0 ? 7.5 + chips * 1.95 : 4;
            w.box(chest.at(RAYS[i], 5 + length / 2), 1, length + 3, 1, 0xB4842A, turn);
            w.lit(chest.at(RAYS[i], 6.8 + length), 1.3, 1.3, 1.3, 0x50F0A0, turn.then(q(0, 0, PI / 4)));
        }
        for (int i = 0; i < dice.size(); i++) chip(w, chest.slot(i), chest.turn.then(q(0, 0, -RAYS[i % RAYS.length])), COLORS[Mth.clamp(dice.get(i), 1, Dice.FACES)], 1, false);
    }

    // ---- 놀이판 ----

    /** 발밑에 깔리는 초록 판. 나온 눈의 칸이 켜진다. grown은 펼쳐진 정도 */
    private static void felt(Wear w, double grown, int on) {
        if (grown < 0.05) return;
        double far = FELT * grown;
        w.plot(61, far * 0.98, 5, cell -> {
            if (Math.hypot(cell.x(), cell.z()) < far * w.zoom() * 0.9) w.tile(cell, 0.2, cell.chance() > 0.5 ? 0x0E5A3C : 0x0C5236);
        });
        ring(w, far, 48, 1.9, 1.7, 0x5A3018, 0x6C3C20);
        ring(w, far * 1.07, 48, 0.6, 1.2, GOLD, GOLD);
        ring(w, far * 0.92, 48, 0.5, 1.2, 0xF8D878, 0xF8D878);
        ring(w, far * 0.4, 30, 0.5, 0.32, 0xE8C860, 0xE8C860);
        for (int face = 1; face <= Dice.FACES; face++) {
            double angle = (face - 1) * PI / 3 + PI / 6;
            Twist turn = Twist.turn(-angle);
            Vec3 middle = new Vec3(sin(angle) * far * 0.66, 0.3, -cos(angle) * far * 0.66);
            boolean lit = on == face || on == Dice.FACES;
            int line = lit ? COLORS[face] : 0xE0BC58;
            part(w, middle, turn, 0, 0.05, 0, 5, 0.35, 5, lit ? shade(COLORS[face], 0.72, SHADOW) : 0x083522, grown, false);
            for (int side = -1; side <= 1; side += 2) {
                part(w, middle, turn, side * 2.6, 0.15, 0, 0.4, 0.35, 5.6, line, grown, lit);
                part(w, middle, turn, 0, 0.15, side * 2.6, 5.6, 0.35, 0.4, line, grown, lit);
            }
            for (int[] pip : PIPS[face]) part(w, middle, turn, pip[0] * 1.4, 0.25, pip[1] * 1.4, 1.05, 0.35, 1.05, lit ? COLORS[face] : 0xF4ECD4, grown, lit);
        }
        w.ember(far * 3, on > 0 ? COLORS[on] : 0x20A868, on > 0 ? 0.45 : 0.3);
    }

    private static void ring(Wear w, double far, int count, double wide, double high, int first, int second) {
        for (int i = 0; i < count; i++) {
            double angle = (i + 0.5) * PI * 2 / count;
            w.box(sin(angle) * far, high / 2 + 0.06, -cos(angle) * far, PI * 2 * far / count * 0.96, high, wide, i % 2 > 0 ? first : second, Twist.turn(-angle));
        }
    }

    // ---- 글자 ----

    private static final String[] HEART = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
    private static final String[] PLUS = {"000", "010", "111", "010", "000"}, FIVE = {"111", "100", "111", "001", "111"};

    private static void print(Wear w, String[] rows, Vec3 at, double size, int color) {
        Twist face = w.toEye(at);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) != '1') continue;
                double right = (x - (rows[y].length() - 1) / 2.0) * size, up = ((rows.length - 1) / 2.0 - y) * size;
                // 밝은 하늘 앞에서도 읽히게 뒤에 어두운 테두리를 댄다.
                w.box(at.add(face.at(right, up, -0.8 * size)), size * 2, size * 2, size * 0.4, 0x1A1E24, face);
                w.lit(at.add(face.at(right, up, 0)), size, size, size, color, face);
            }
        }
    }

    // ---- 굴리는 장면 ----

    /** 통을 흔드는 동안 판이 펼쳐진다. */
    static void shake(Show show, LivingEntity zombie) {
        Acts.ready(show.source(), "roll", THROWN, show.seconds());
        double size = size(zombie);
        EffectScreen.add(new SceneView(new Spot(show.origin(), 0, 1), show.origin(), show.source(), true, EffectScreen.now())
                .add(new Wear(0, show.seconds() + 0.1, (w, t) -> {
                    w.frame(Vec3.ZERO, zombie.yBodyRot, size);
                    felt(w, Sculptor.pop(0, 0.4, t), 0);
                    Vec3 cup = w.inside(world(zombie, cup(zombie)));
                    double k = ramp(0.15, 0.3, t);
                    for (int i = 0; i < 6; i++) {
                        double angle = i * PI / 3 + t * 9;
                        w.lit(cup.x + cos(angle) * 6.5, cup.y + 3 + sin(angle) * 4.5, cup.z, 0.6 * k, 1.8 * k, 0.6 * k, 0xFFE8A0, q(0, 0, angle));
                    }
                })));
    }

    private static double size(LivingEntity zombie) {
        return BodySize.scale(zombie) * (zombie.isBaby() ? 0.5 : 1);
    }

    /** 통의 입구. 모델의 좌표다. */
    private static Vec3 cup(LivingEntity zombie) {
        Vec3 rest = new Vec3(6, 13, -2.6);
        return Grips.of(zombie.getId(), "cup", rest, new Vec3(8, 26, -13));
    }

    private static Vec3 world(LivingEntity zombie, Vec3 model) {
        float part = Minecraft.getInstance().getFrameTime();
        return new Spot(SceneView.position(zombie, part), Mth.rotLerp(part, zombie.yBodyRotO, zombie.yBodyRot), size(zombie)).toWorld(model);
    }

    static void roll(Show show, LivingEntity zombie) {
        Acts.play(show.source(), "roll", THROWN);
        int face = Mth.clamp((int) show.number(), 1, Dice.FACES);
        List<Ability> all = List.copyOf(Abilities.all()), won = new ArrayList<>();
        for (Vec3 place : show.places()) if (place.x >= 0 && place.x < all.size()) won.add(all.get((int) place.x));
        Throw thrown = new Throw(show, zombie, face, won, size(zombie));
        EffectScreen.add(new SceneView(new Spot(show.origin(), 0, 1), show.origin(), show.source(), false, EffectScreen.now())
                .add(new Wear(0, END, thrown::draw), new Cards(thrown)).weigh(SceneView.Weight.NEEDED));
    }

    private static final class Throw {
        private final Show show;
        private final LivingEntity zombie;
        private final int face;
        private final List<Ability> won;
        private final double size;
        /** 던진 손의 자리. 처음 그릴 때 잰다. */
        private Vec3 from;
        private final List<Card> cards = new ArrayList<>();

        private Throw(Show show, LivingEntity zombie, int face, List<Ability> won, double size) {
            this.show = show;
            this.zombie = zombie;
            this.face = face;
            this.won = won;
            this.size = size;
        }

        private void draw(Wear w, double t) {
            w.frame(Vec3.ZERO, show.yaw(), size);
            cards.clear();
            if (from == null) from = w.inside(world(zombie, cup(zombie)));
            int color = COLORS[face];
            double out = 1 - ramp(END - 0.35, END - 0.1, t);
            felt(w, t > END - 0.4 ? out : 1, t >= LAND ? face : 0);

            double floor = w.floor(SIDE, AHEAD);
            tumble(w, t, floor, out);
            if (t >= LAND) {
                w.flash(SIDE, floor + 6, AHEAD, t - LAND, face == Dice.FACES ? 24 : 14, color);
                double age = (t - LAND) / 0.94;
                if (age < 1) {
                    w.swirl(30, (i, a) -> {
                        double angle = i * PI / 15, far = 5 + age * 24.4, k = 1 - age;
                        w.lit(SIDE + cos(angle) * far, floor + 0.7, AHEAD + sin(angle) * far, k, k, 2.2 * k, color, Twist.turn(-angle));
                    });
                }
            }
            if (t > SPIN) spin(w, t, floor, out);
            if (t > STOP && zombie.isAlive()) take(w, t, floor);
        }

        /** 두 번 튀고 멈춘 다음, 떠올라 나온 눈을 보여 준다. */
        private void tumble(Wear w, double t, double floor, double out) {
            double f = clamp(t / LAND), slow = 1 - (1 - f) * (1 - f), up = ramp(RISE, RISE + 0.35, t), half = 3.4;
            double y = f < 0.38 ? lerp(from.y, floor + half, f / 0.38 * (f / 0.38)) : floor + half + (f < 0.72 ? 9 * sin((f - 0.38) / 0.34 * PI) : f < 0.92 ? 3 * sin((f - 0.72) / 0.2 * PI) : 0);
            Vec3 at = new Vec3(lerp(from.x, SIDE, slow), y, lerp(from.z, AHEAD, slow));
            double left = (1 - slow) * 17, wide = 6.8;
            Twist turn = q(left, left * 0.6, -left * 0.8).then(Twist.turn(0.5)).then(Twist.between(SIDES[face], UP));
            if (up > 0) {
                Vec3 hang = HANG.add(0, floor, 0);
                Twist shown = w.toEye(hang).then(q(0.34 + 0.05 * sin(t * PI), -0.42 + 0.08 * sin(t * PI / 2), 0)).then(Twist.between(SIDES[face], FRONT));
                turn = turn.toward(shown, up);
                at = at.lerp(hang, up);
                wide = lerp(wide, 11.5, up);
            }
            boolean landed = t >= LAND;
            if (wide * out > 0.4) die(w, at, turn, wide * out, landed ? face : 0, landed && face == Dice.FACES);
            if (landed) w.halo(at.x, at.y, at.z, wide * out * 3.2, COLORS[face], 0.5 * out);
        }

        /** 주사위 위에서 그 단계의 능력 그림이 돌다가 하나로 멈춘다. */
        private void spin(Wear w, double t, double floor, double out) {
            boolean stopped = t > STOP;
            for (int i = 0; i < won.size(); i++) {
                Ability ability = won.get(i);
                List<Ability> pool = pool(ability.tier);
                Ability shown = stopped ? ability : pool.get(Math.floorMod((int) (t * 13) + i * 3, pool.size()));
                double wide = (won.size() > 1 ? 11 : 13) * (stopped ? 1 + 0.35 * Math.max(0, 1 - (t - STOP) * 5) : 0.92) * ramp(SPIN, SPIN + 0.2, t) * out;
                Vec3 middle = CARD.add(0, floor + (stopped ? 0 : 0.8 * sin(t * 40 + i)), 0);
                Twist face = w.toEye(middle);
                Vec3 at = middle.add(face.at(won.size() > 1 ? (i - 0.5) * 14.5 : 0, 0, 0));
                if (wide < 0.5) continue;
                w.lit(at.add(face.at(0, 0, -0.06 * wide)), wide * 1.2, wide * 1.2, wide * 0.08, edge(ability.tier), face);
                w.box(at.add(face.at(0, 0, -0.02 * wide)), wide * 1.06, wide * 1.06, wide * 0.08, 0x34373D, face);
                w.halo(at.x, at.y, at.z, wide * 2.4, COLORS[this.face], 0.4);
                if (stopped) w.flash(at.x, at.y, at.z, t - STOP, 18, COLORS[this.face]);
                cards.add(new Card(shown.id, w.scene(at.add(face.at(0, 0, 0.1 * wide))), w.scene(at.add(face.at(wide / 2, 0, 0.1 * wide))), w.scene(at.add(face.at(0, wide / 2, 0.1 * wide)))));
            }
        }

        /** 빛과 칩이 몸으로 빨려 들고 최대 체력이 늘어난다. */
        private void take(Wear w, double t, double floor) {
            Vec3 foot = w.inside(SceneView.position(zombie, Minecraft.getInstance().getFrameTime())), card = CARD.add(0, floor, 0);
            w.swirl(46, (i, a) -> {
                double k = clamp((t - STOP - i * 0.008) / 0.4);
                if (k <= 0 || k >= 1 || won.isEmpty()) return;
                Vec3 at = card.lerp(foot.add((dice(i, 4) - 0.5) * 8, 12 + dice(i, 5) * 16, 0), k);
                w.lit(at.x + (dice(i, 2) - 0.5) * 8 * (1 - k), at.y + sin(k * PI) * 8 + (dice(i, 1) - 0.5) * 8 * (1 - k), at.z, 1.7 - k * 0.7, i % 4 > 0 ? COLORS[face] : 0xFFFFFF, q(i, k * 5, 0));
            });
            double fly = clamp((t - STOP) / (GOT - STOP));
            if (fly < 1) {
                var info = Scenes.info(zombie);
                int next = info == null ? 0 : info.dice().size() % ZombieData.CHIPS;
                Vec3 slot = Chest.of(zombie).slot(next), back = w.inside(world(zombie, new Vec3(-slot.x, slot.y, -slot.z)));
                Vec3 at = HANG.add(0, floor, 0).lerp(back, fly);
                chip(w, at.add(0, sin(fly * PI) * 16, 0), q(fly * 9, 0, fly * 7), COLORS[face], 1.3, true);
            }
            double age = t - GOT + 0.1, k = ramp(0, 0.12, age) * (1 - ramp(1.05, 1.25, age));
            if (k < 0.05) return;
            Vec3 above = foot.add(0, 47 + age * 3, 0);
            Twist face = w.toEye(above);
            print(w, HEART, above.add(face.at(-9.5, 0, 0)), 0.95 * k, 0xFF4A5C);
            print(w, PLUS, above.add(face.at(-1.4, 0, 0)), 1.15 * k, 0xFFFFFF);
            print(w, FIVE, above.add(face.at(3.4, 0, 0)), 1.15 * k, 0xFFFFFF);
        }
    }

    private static final Map<Tier, List<Ability>> POOLS = new HashMap<>();

    private static List<Ability> pool(Tier tier) {
        return POOLS.computeIfAbsent(tier, key -> Abilities.all().stream().filter(ability -> ability.tier == key).toList());
    }

    private static int edge(Tier tier) {
        return switch (tier) {
            case BASIC -> 0x9AA0A8;
            case LOW -> 0xC4CCD4;
            case MID -> 0x4A90E2;
            case HIGH -> 0xA45EE5;
            default -> 0xF0B429;
        };
    }

    // ---- 능력 그림 ----

    /** 능력 그림 하나. 장면의 좌표로 가운데와 오른쪽 가장자리와 위쪽 가장자리 */
    private record Card(String ability, Vec3 middle, Vec3 right, Vec3 top) {
    }

    /** 상자로 그린 틀 위에 능력 그림을 붙인다. */
    private static final class Cards extends Effect {
        private static final Map<String, Sprite> PICTURES = new HashMap<>();
        private final Throw thrown;

        private Cards(Throw thrown) {
            this.thrown = thrown;
            from = SPIN;
            to = END;
        }

        @Override
        void draw(Painter painter, double time) {
            for (Card card : thrown.cards) {
                Sprite sprite = PICTURES.computeIfAbsent(card.ability, id -> new Sprite(LevelZombies.id("textures/ability/" + id + ".png"), 16, 16, 1));
                painter.begin(sprite, false, false, VertexFormat.Mode.QUADS);
                painter.panel(sprite, 0, card.middle, card.right.subtract(card.middle), card.top.subtract(card.middle), 1);
                painter.end();
            }
        }
    }
}
