package levelzombies.client.fx;

import levelzombies.ability.Ability;
import levelzombies.ability.Dooms;
import levelzombies.client.mob.BoneModel;
import levelzombies.net.Grim;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.client.fx.GrimProps.GOLD;
import static levelzombies.client.fx.GrimProps.PINK;
import static levelzombies.client.fx.GrimProps.PRISM;
import static levelzombies.client.fx.GrimProps.TAU;
import static levelzombies.client.fx.GrimProps.v;
import static levelzombies.client.fx.Wear.FIRE;
import static levelzombies.client.fx.Wear.PI;
import static levelzombies.client.fx.Wear.cos;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.sin;
import static levelzombies.client.fx.Wear.wrap;

/** 적응, 영역 전개, 복사, 사망 선고, 봉인 좀비가 몸에 두르는 기운과 자세 */
public final class GrimLooks {
    public static final Set<String> ALL = Set.of("adapt", "domain", "copy", "doom", "seal");
    private static final int[] BLOOD = {0xFFD0A0, 0xFF7A48, 0xE8302C, 0xA81420, 0x5A0A14};

    /** 몸의 일부를 그대로 베껴 오는 능력과 그 빛. 나머지는 빛나는 결정으로 달린다. */
    private static final Map<String, Integer> LIMBS = Map.of("frost", 0, "blazing", 1, "cursed", 2, "vampiric", 3, "infectious", 4);
    static final int[] LIGHTS = {0xA8ECFF, 0xFF8A20, 0xC060FF, 0xFF3048, 0xD8F060};
    /** 복사한 능력이 자리 잡는 곳: 오른팔, 왼팔, 머리, 몸, 다리 */
    static final Vec3[] SEATS = {v(-7, 17, 8), v(7, 17, 8), v(0, 29, 2), v(0, 18, 1), v(0, 6, 1)};

    private GrimLooks() {
    }

    // ---- 자세 ----

    /** 두 팔을 늘 정해진 모양으로 들고 있는 몸. 때리는 동작은 게임의 좀비를 따른다. */
    public static void arms(String body, HumanoidModel<?> model) {
        switch (body) {
            // 가슴 앞에서 손뼉을 친 손
            case "domain" -> arms(model, -1.5F, -0.42F, 0, -1.5F, 0.42F, 0);
            // 오른손은 낫을 쥐고 왼손은 늘어뜨린다
            case "doom" -> arms(model, -1.12F, 0, 0, -0.72F, 0, -0.34F);
            case "seal" -> arms(model, -1.42F, 0.34F, 0, -1.42F, -0.34F, 0);
            default -> { }
        }
    }

    private static void arms(HumanoidModel<?> model, float rightX, float rightY, float rightZ, float leftX, float leftY, float leftZ) {
        float swing = swing(model);
        model.rightArm.xRot = rightX + swing;
        model.rightArm.yRot = rightY;
        model.rightArm.zRot = rightZ;
        model.leftArm.xRot = leftX + swing;
        model.leftArm.yRot = leftY;
        model.leftArm.zRot = leftZ;
    }

    private static float swing(HumanoidModel<?> model) {
        float attack = model.attackTime, back = 1 - (1 - attack) * (1 - attack);
        return Mth.sin(attack * Mth.PI) * 1.2F - Mth.sin(back * Mth.PI) * 0.4F;
    }

    /** 굳은 판과 모래시계처럼 지금 상태를 따르는 뼈 */
    public static void pose(String body, BoneModel bones, int entity, int lv, HumanoidModel<?> model) {
        if (body.equals("adapt")) {
            double plates = Grims.plates(entity, lv);
            for (int i = 0; i < 10; i++) {
                double k = Math.max(0, Math.min(1, plates - i));
                scale(bones, "pl" + i, k >= 1 ? 1 : k * (1.5 - 0.5 * k));
            }
        } else if (body.equals("doom")) {
            double left = share(entity);
            scale(bones, "sandT", Math.max(0.06, 0.3 + 0.7 * left));
            scale(bones, "sandB", Math.max(0.06, 1 - 0.7 * left));
            bones.bone("scythe").rotation[0] = -swing(model) * 40;
        }
    }

    private static void scale(BoneModel bones, String name, double size) {
        float[] scale = bones.bone(name).scale;
        scale[0] = scale[1] = scale[2] = (float) size;
    }

    /** 멀어서 굳힌 몸에서 보일 단계. 적응은 판의 짝, 사망 선고와 봉인은 레벨이다. */
    public static int stage(String body, int entity, int lv, boolean near) {
        return body.equals("adapt") ? near ? 5 : Math.min(lv, Grims.of(entity).hits()) : lv;
    }

    /** 60초 가운데 남은 비율. 아직 선고하지 않았으면 가득 차 있다. */
    private static double share(int entity) {
        double left = Grims.doom(entity);
        return left > 0 ? left / Dooms.SECONDS : 1;
    }

    /** 이 능력을 베꼈을 때 덧입힐 몸. 없으면 null */
    @Nullable
    public static String limb(Ability ability) {
        return LIMBS.containsKey(ability.id) ? "copy_" + ability.id : null;
    }

    static int light(Ability ability, int index) {
        Integer limb = LIMBS.get(ability.id);
        return limb != null ? LIGHTS[limb] : PRISM[index % 3];
    }

    static Vec3 seat(Ability ability, int index) {
        return SEATS[LIMBS.getOrDefault(ability.id, index % SEATS.length)];
    }

    // ---- 몸에 두르는 기운 ----

    static void wear(String body, Wear w, double t, int entity, int lv) {
        switch (body) {
            case "adapt" -> adapt(w, t, lv, Grims.of(entity).remembered());
            case "domain" -> domain(w, t, lv, Grims.dome(entity));
            case "copy" -> copy(w, t, lv, entity);
            case "doom" -> doom(w, t, lv, Grims.doom(entity), share(entity));
            case "seal" -> seal(w, t, lv);
            default -> { }
        }
    }

    private static void adapt(Wear w, double t, int lv, int remembered) {
        w.plot(37, 9 + lv, 4.2, cell -> {
            if (cell.far() > 0.98) return;
            if (cell.edge() < 0.8) w.gleam(cell, 0.3, cell.far() < 0.6 ? 0xFFF0B0 : 0xE0A838);
            else w.tile(cell, 0.35 + 0.5 * dice(cell.id(), 7), new int[]{0xC8CCD0, 0xB0B6BE, 0xDCDEDC}[cell.id() % 3]);
        });
        w.ember(40, 0xFFC040, 0.35);
        // 등 뒤의 다섯 칸. 기억하는 무기만 켜진다.
        for (int i = 0; i < 5; i++) {
            double a = PI * (0.08 + 0.84 * i / 4);
            boolean on = (remembered & 1 << i) != 0;
            Vec3 at = v(-cos(a) * 19, 24 + sin(a) * 22 + 0.6 * sin(t * PI + i * 2), -6);
            double size = on ? 1 + 0.05 * sin(t * TAU) : 1;
            for (int j = 0; j < 6; j++) {
                double turn = j * PI / 3;
                Vec3 side = at.add(cos(turn) * 4.7 * size, sin(turn) * 4.7 * size, 0);
                if (on) w.lit(side, 0.9, 5.2, 0.8, GOLD, Twist.lean(turn));
                else w.box(side, 0.7, 5, 0.6, 0x59617A, Twist.lean(turn));
            }
            GrimProps.gear(w, i, at.add(-1.5, -1.8, 0), Twist.turn(PI / 2).then(q(0.75, 0, 0)), 0.42, !on);
            if (on) w.halo(at.x, at.y, at.z, 15, 0xFFC040, 0.35);
        }
        w.halo(0, 22, -6, 46, 0xE0A030, 0.3);
        w.swirl(14, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), r = 7 + 4 * dice(i, 2);
            w.lit(cos(a) * r, 2 + k * 28, sin(a) * r, 0.5, 0.9, 0.5, 0xFFE8A0, Twist.NONE);
        });
    }

    private static void domain(Wear w, double t, int lv, double left) {
        GrimProps.eclipse(w, v(0, 33, -10), 6.5 + lv * 1.3, t, 1);
        GrimProps.abyss(w, 9 + lv * 1.5, t);
        int count = 4 + lv * 2;
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count + t * TAU / 24, r = 13 + 2 * (i % 2);
            Twist turn = q(0.3 * sin(i), PI / 2 - a, 0.4 * sin(i * 2));
            Vec3 at = v(cos(a) * r, 8 + 7 * dice(i, 3) + 1.5 * sin(t * PI + i), sin(a) * r);
            w.box(at, 3.4, 4.4, 0.6, 0x0B0A18, turn);
            w.lit(at.add(turn.at(0, 2.3, 0)), 3.4, 0.5, 0.8, PINK, turn);
            for (int j = 0; j < 3 && w.near; j++) w.lit(at.add(turn.at((dice(i, j) - 0.5) * 2.6, (dice(i, j + 4) - 0.5) * 3.4, 0)), 0.4, 0.4, 0.8, j > 0 ? 0xFFFFFF : 0xFF9AD0, turn);
        }
        double beat = 0.5 + 0.5 * sin(t * PI);
        w.box(0, 21.2, 12.6, 1.7 + 0.5 * beat, 0x0A0814, q(t, t * 2, 0));
        for (int i = 0; i < 10; i++) {
            double a = i * TAU / 10 + t * PI / 2;
            w.lit(cos(a) * 2.6, 21.2 + sin(a) * 2.6, 12.6, 0.5, 1.2, 0.5, i % 2 > 0 ? 0xFFFFFF : PINK, Twist.lean(a));
        }
        w.halo(0, 21.2, 13, 18, PINK, 0.6);
        if (left > 0) GrimProps.number(w, v(0, 66, 0), (int) Math.ceil(left), 1.3, 0xFFB0DC);
    }

    private static void copy(Wear w, double t, int lv, int entity) {
        GrimProps.mirror(w, 9 + lv, t);
        int count = w.near ? 9 : 5;
        for (int i = 0; i < count; i++) {
            double a = i * TAU / count - t * TAU / 16, r = 13 + 2.5 * (i % 2);
            Vec3 at = v(cos(a) * r, 9 + 16 * dice(i, 2) + 1.4 * sin(t * PI + i), sin(a) * r);
            Twist turn = q(0.2 * sin(i), PI / 2 - a + 0.6 * sin(t * PI / 2 + i), 0.5 * sin(i * 3));
            w.box(at, 3, 4.6, 0.5, i % 2 > 0 ? 0xB8C8EA : 0x92A4D0, turn);
            w.lit(at.add(turn.at(0.3, 0.4, 0)), 0.6, 3.6, 0.7, 0xFFFFFF, turn.then(Twist.lean(0.5)));
            w.lit(at.add(turn.at(-1.6, 0, 0)), 0.35, 4.6, 0.7, PRISM[i % 3], turn);
        }
        w.halo(0, 22, -6, 46, 0x7090FF, 0.28);
        copied(w, t, entity);
    }

    /** 베낀 능력마다 팔다리에 도는 기운과, 머리 위에 남은 시간 */
    private static void copied(Wear w, double t, int entity) {
        Grim grim = Grims.of(entity);
        double left = Grims.copy(entity);
        if (left <= 0) return;
        List<Ability> all = grim.copied();
        for (int i = 0; i < all.size(); i++) limb(w, t, all.get(i), i);
        for (int i = 0; i < 10; i++) {
            Vec3 middle = v(0, 63, 0);
            Twist turn = GrimProps.face(w, middle);
            Vec3 at = middle.add(turn.at((i - 4.5) * 2.2, 0, 0));
            if (i / 10.0 < left / 20) w.lit(at, 1.9, 2, 1.2, PRISM[i % 3], turn);
            else w.box(at, 1.9, 2, 1, 0x2A3048, turn);
        }
    }

    private static void limb(Wear w, double t, Ability ability, int index) {
        switch (ability.id) {
            case "frost" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 2 + dice(i, 1));
                w.lit(-7 + cos(a) * 4, 20 - k * 14, 9 + sin(a) * 4, 0.7 * sin(k * PI) + 0.05, 0xF4FDFF, q(i, t * 3, 0));
            });
            case "blazing" -> {
                w.tongue(6.4, 24.8, -1, 6, 2.2, t, 3, FIRE, 2);
                w.tongue(6.6, 22.4, 9.4, 4.6, 1.8, t, 8, FIRE, 0);
                w.swirl(8, (i, a) -> {
                    double k = wrap(t / 2 + dice(i, 4));
                    w.lit(6.4 + cos(a) * 3, 20 + k * 14, 6 + sin(a) * 4, 0.8 * (1 - k), 0xFFA030, Twist.NONE);
                });
            }
            case "cursed" -> {
                for (int i = 0; i < 22; i++) {
                    double a = i * TAU / 22 + t * TAU / 16;
                    w.lit(cos(a) * 9.5, 29 + sin(a) * 9.5, -7.5, 2.1, 0.8, 0.4, 0xC878FF, Twist.lean(a + PI / 2));
                }
                w.halo(0, 29, -9, 30, 0x9040E0, 0.45);
            }
            case "infectious" -> w.swirl(9, (i, a) -> {
                double k = wrap(t / 4 + dice(i, 6));
                w.lit(cos(a) * 6, 1 + k * 12, sin(a) * 6, 0.7 * sin(k * PI) + 0.05, 0xE8FF80, Twist.NONE);
            });
            case "vampiric" -> w.halo(0, 18, 4, 18, LIGHTS[3], 0.35);
            // 몸이 따로 없는 능력은 자리마다 도는 거울 결정이 된다.
            default -> {
                Vec3 seat = SEATS[index % SEATS.length];
                double r = index == 3 ? 7.5 : index == 2 ? 8 : 5;
                for (int i = 0; i < 4; i++) {
                    double a = i * TAU / 4 + t * PI / 2;
                    w.lit(seat.add(cos(a) * r, sin(t * PI + i) * 1.2, sin(a) * r), 1.2, 2.6, 1.2, PRISM[(index + i) % 3], q(0.4, -a, 0.4));
                }
                w.halo(seat.x, seat.y, seat.z, 20, PRISM[index % 3], 0.35);
            }
        }
    }

    /** 처형을 기다리는 칼. 바깥을 향해 부채처럼 펼쳐진다. */
    private static void swords(Wear w, double t, int count) {
        double[] tilts = {0.32, 0.72, -0.1}, heights = {1, 8, -7};
        for (int i = 0; i < count; i++) {
            int side = i % 2 > 0 ? 1 : -1, k = i >> 1;
            Twist turn = Twist.lean(-side * (PI / 2 - tilts[k]));
            Vec3 at = v(side * (15 + k * 0.6), 24 + heights[k] + 0.7 * sin(t * PI + i), -8);
            w.box(at.add(turn.at(0, -3.4, 0)), 1.6, 1.3, 1.6, 0xD09A3C, turn);
            w.box(at.add(turn.at(0, -1.8, 0)), 0.9, 2.4, 0.9, 0x3A1A14, turn);
            w.box(at.add(turn.at(0, -0.2, 0)), 4.6, 0.9, 1.2, 0xA06C24, turn);
            w.box(at.add(turn.at(0, 0.5, 0)), 2.4, 0.7, 1.4, 0xF4CC6C, turn);
            for (int j = 0; j < 6; j++) {
                double wide = 2.3 - j * 0.12;
                w.box(at.add(turn.at(-wide * 0.27, 1.7 + j * 1.7, 0)), wide * 0.5, 1.72, 0.7, 0x4A525E, turn);
                w.box(at.add(turn.at(wide * 0.27, 1.7 + j * 1.7, 0)), wide * 0.5, 1.72, 0.7, 0x9AA6B2, turn);
            }
            w.box(at.add(turn.at(0, 12, 0)), 1.2, 1, 0.6, 0xB4BEC8, turn);
            w.box(at.add(turn.at(0, 12.9, 0)), 0.6, 1, 0.5, 0xE4EAEE, turn);
            w.lit(at.add(turn.at(0, 5.4, 0)), 0.45, 8.4, 0.95, 0xFF3C28, turn);
            Vec3 middle = at.add(turn.at(0, 5, 0));
            w.halo(middle.x, middle.y, middle.z, 13, 0xFF2A18, 0.3);
        }
    }

    private static void doom(Wear w, double t, int lv, double left, double share) {
        GrimProps.clock(w, 11.5 + lv * 0.7, t, share, share < 0.2 ? 0.3 * sin(t * TAU * 3) : 0);
        if (left > 0) GrimProps.timer(w, v(0, 74, 0), (int) Math.ceil(left), share, 1.15 * (share < 0.2 ? 1 + 0.18 * Math.pow(0.5 + 0.5 * sin(t * TAU * 3), 2) : 1));
        swords(w, t, new int[]{0, 2, 2, 4, 4, 6}[Mth.clamp(lv, 0, 5)]);
        w.swirl(16, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), r = 4 + k * (8 + lv), size = sin(k * PI);
            w.box(cos(a) * r, 0.8 + 1.2 * size, sin(a) * r, 3.2 * size, 1.6 * size, 3.2 * size, new int[]{0x191622, 0x24202F, 0x100E17}[i % 3], Twist.turn(i + k * 2));
        });
        w.swirl(8 + lv * 3, (i, a) -> {
            double k = wrap(t / 2 + dice(i, 1)), r = 5 + 8 * dice(i, 2);
            w.lit(cos(a) * r + sin(t * PI + i) * 1.5 * k, 1 + k * (18 + lv * 3), sin(a) * r, (0.35 + 0.5 * dice(i, 4)) * (1 - k) + 0.05, k < 0.4 ? 0xFFB050 : 0xF0301C, q(i, i, 0));
        });
        if (lv >= 5) {
            for (double[] one : new double[][]{{0, 36, 2, 8}, {-2.6, 34.6, 1, 6}, {2.6, 34.6, 1, 6}}) w.tongue(one[0], one[1], one[2], one[3], 2.8, t, one[0] + 4, BLOOD, 3);
            for (int side = -1; side <= 1; side += 2) {
                w.tongue(side * 8, 27, 0.6, 6, 2.2, t, side * 3 + 7, BLOOD, 2);
                w.tongue(side * 6.6, 26.6, -1.6, 4.6, 1.9, t, side * 5 + 3, BLOOD, 2);
            }
        }
        w.halo(0, 17, 7, 15, 0xFF9A30, 0.4);
        w.halo(0, 25, -9, 44 + lv * 4, 0xB01820, 0.24 + 0.05 * lv);
    }

    /** 사슬 고리와 자물쇠에 갇힌 무기 */
    private static void caged(Wear w, Vec3 at, double t, int index) {
        double radius = 5.4;
        for (int j = 0; j < 14; j++) {
            double a = j * TAU / 14 + t * TAU / 40;
            Vec3 link = at.add(cos(a) * radius, sin(a) * radius, 0);
            Twist turn = Twist.lean(a);
            if (j % 2 == 0) {
                w.box(link, 0.6, 2.9, 1.7, 0x5A6678, turn);
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                w.box(link.add(turn.at(side * 0.62, 0, 0)), 0.5, 2.9, 0.6, 0x8894A6, turn);
                w.box(link.add(turn.at(0, side * 1.2, 0)), 1.7, 0.5, 0.6, 0xB4BECE, turn);
            }
        }
        GrimProps.gear(w, index, at.add(-3, -3.2, 0), Twist.turn(PI / 2).then(q(0.75, 0, 0)), 0.68, false);
        GrimProps.padlock(w, at.add(0, -radius - 0.6, 1.2), Twist.NONE, 0.78, 0);
        w.halo(at.x, at.y, at.z, 18, 0xFF5020, 0.32);
        if (w.near) GrimProps.chain(w, at.add(0, -radius - 2.4, 0), v(at.x * 0.62, 0.6, at.z * 0.6 - 1), 13, -1.2, 0.8, 0x5A6678);
    }

    private static void seal(Wear w, double t, int lv) {
        double radius = 11.5 + lv * 0.7;
        GrimProps.sealRing(w, radius, t);
        for (int i = 0; i < lv; i++) {
            double a = PI * switch (lv) {
                case 1 -> 0.5;
                case 2 -> 0.25 + 0.5 * i;
                case 3 -> 0.1 + 0.4 * i;
                default -> -0.06 + 1.12 * i / (lv - 1);
            };
            caged(w, v(-cos(a) * 24, (lv == 2 || lv == 3 ? 26 : 24) + sin(a) * (lv == 1 ? 25 : 26) + 0.6 * sin(t * PI + i * 2), -9), t, i);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * TAU / 6 + 0.26 + PI / 3;
            Vec3 at = v(sin(a) * radius * 1.02, 0, -cos(a) * radius * 1.02);
            if (at.z > 4 && Math.abs(at.x) < 7) continue;
            w.box(at.x, 3.4, at.z, 0.5, 6.8, 0.5, 0x5E3018, Twist.NONE);
            Twist turn = Twist.turn(PI - a);
            GrimProps.talisman(w, at.add(0, 5, 0).add(turn.at(0, 0, 0.5)), turn.then(Twist.lean(0.04 * sin(t * PI + i))), 0.62, i);
        }
        w.swirl(10 + lv * 2, (i, a) -> {
            double k = wrap(t / 4 + dice(i, 1)), r = 6 + 8 * dice(i, 2), size = 1.2 * sin(k * PI);
            Twist turn = q(i + k * 4, i, k * 3);
            if (i % 3 > 0) w.lit(cos(a) * r, 1 + k * 30, sin(a) * r, 0.5 * size + 0.03, i % 2 > 0 ? 0xFFB040 : 0xFF5028, turn);
            else w.box(cos(a + k) * r, 1 + k * 30, sin(a + k) * r, size, size * 1.5, 0.2, GrimProps.PAPER[i % 2], turn);
        });
        w.halo(0, 16.5, 9, 14, 0xFF7028, 0.4);
        w.halo(0, 24, -9, 44 + lv * 4, 0xFF9A28, 0.2 + 0.04 * lv);
    }

    // ---- 나중에 얻었을 때의 작은 표시 ----

    static void hint(String ability, Wear w, double t, int entity) {
        switch (ability) {
            case "adapt" -> {
                for (int i = 0; i < 3; i++) {
                    double a = i * TAU / 3 + t * TAU / 8;
                    Vec3 at = v(cos(a) * 11.5, 20 + 1.5 * sin(t * PI + i), sin(a) * 10);
                    Twist turn = Twist.turn(PI / 2 - a);
                    w.box(at, 4, 5, 0.9, 0xDFE4E6, turn);
                    w.lit(at.add(turn.at(0, -2.6, 0)), 4.3, 0.8, 1.2, GOLD, turn);
                    w.lit(at.add(turn.at(0, 0.6, 0.3)), 1.2, 1.2, 0.9, GOLD, turn.then(Twist.lean(PI / 4)));
                }
            }
            case "domain" -> {
                GrimProps.eclipse(w, v(-11, 33 + sin(t * PI), -3), 3.4, t, 0.5);
                double left = Grims.dome(entity);
                if (left > 0) GrimProps.number(w, v(0, 66, 0), (int) Math.ceil(left), 1.3, 0xFFB0DC);
            }
            case "copy" -> {
                for (int i = 0; i < 5; i++) {
                    double a = i * TAU / 5 - t * TAU / 8;
                    Vec3 at = v(cos(a) * 11.5, 14 + 12 * dice(i, 2) + sin(t * PI + i), sin(a) * 10);
                    Twist turn = q(0, PI / 2 - a + t, 0.4);
                    w.box(at, 2.4, 3.8, 0.5, 0xC8D6F0, turn);
                    w.lit(at, 0.5, 3.2, 0.7, PRISM[i % 3], turn);
                }
                copied(w, t, entity);
            }
            case "doom" -> {
                double left = Grims.doom(entity), share = share(entity);
                if (left > 0) GrimProps.timer(w, v(0, 72, 0), (int) Math.ceil(left), share, 1);
                for (int i = 0; i < 12; i++) {
                    double a = i * TAU / 12;
                    w.lit(sin(a) * 13.5, 0.9, -cos(a) * 13.5, 1, 0.8, 2.4, i / 12.0 < share ? 0xFFE0A0 : 0x8A2418, Twist.turn(-a));
                }
            }
            case "seal" -> {
                for (int i = 0; i < 4; i++) {
                    double a = i * TAU / 4 + t * TAU / 10;
                    GrimProps.talisman(w, v(cos(a) * 11.5, 17 + 3 * sin(t * PI + i * 2), sin(a) * 10.5), Twist.turn(PI / 2 - a).then(Twist.lean(0.1)), 0.55, i);
                }
                GrimProps.padlock(w, v(0, 17, 6.6), Twist.NONE, 0.75, 0);
            }
            default -> { }
        }
    }
}
