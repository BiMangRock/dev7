package levelzombies.client.nemesis;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.ability.Ability;
import levelzombies.client.AbilityIcons;
import levelzombies.client.ClientZombies;
import levelzombies.client.Quality;
import levelzombies.client.fx.EffectScreen;
import levelzombies.data.Kind;
import levelzombies.growth.Gear;
import levelzombies.nemesis.Fellows;
import levelzombies.net.NemesisSync;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static levelzombies.client.nemesis.Cubes.PI;
import static levelzombies.client.nemesis.Cubes.TAU;
import static levelzombies.client.nemesis.Cubes.cos;
import static levelzombies.client.nemesis.Cubes.dice;
import static levelzombies.client.nemesis.Cubes.sin;
import static levelzombies.client.nemesis.Cubes.wrap;

/** 숙적, 부하, 동료애 좀비가 몸에 걸치는 것. 팔다리를 따라 움직인다. 좌표는 도안 그대로다. */
public final class NemesisLook {
    private static final double NEAR = 14, MIDDLE = 30, FAR = 56;
    private static final int RED = 0xB3201F, DARK_RED = 0x7C1418, IRON = 0x54505A, BRIGHT_IRON = 0x86808C, DARK_IRON = 0x2E2B34, GOLD = 0xE0AC3C;
    private static final int BLUE = 0x34588E, BRIGHT_BLUE = 0x5682C0, DARK_BLUE = 0x223C66, STEEL = 0x687084, BRIGHT_STEEL = 0xA4AEC0, DARK_STEEL = 0x444A5A;
    private static final int[] SOUL = {0xE4F4FF, 0xA8D4FF, 0x6CA8F0, 0x4478CC};

    private NemesisLook() {
    }

    private static double away(LivingEntity zombie) {
        return Math.sqrt(Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(zombie)) / Quality.get().reach;
    }

    /** 붉은 검을 들고 있으므로 게임의 검은 그리지 않는다. 활이나 삼지창은 그대로 든다. */
    public static boolean hidesItem(LivingEntity holder, ItemStack stack) {
        NemesisSync mark = holder instanceof Zombie ? Marks.get(holder) : null;
        return mark != null && mark.owner() != null && mark.stage() > 0 && stack.getItem() instanceof SwordItem && away(holder) < FAR && holder.getMainHandItem() == stack && wieldsSword(holder);
    }

    private static boolean wieldsSword(LivingEntity zombie) {
        ZombieSync info = ClientZombies.get(zombie);
        return info != null && info.kind() == Kind.NORMAL && (zombie.getMainHandItem().isEmpty() || zombie.getMainHandItem().getItem() instanceof SwordItem);
    }

    /** attach는 pose를 그 뼈로 옮긴다. */
    public static void draw(Zombie zombie, PoseStack pose, MultiBufferSource buffers, int light, Consumer<String> attach) {
        Marks.Mark mark = Marks.mark(zombie);
        double away = away(zombie);
        if (mark == null || away > FAR) return;
        NemesisSync sync = mark.sync();
        double least = away < NEAR ? 0 : away < MIDDLE ? 1.25 : 2.1, t = EffectScreen.now() % 3600 + zombie.getId() * 0.37;
        Function<String, Cubes> on = bone -> {
            pose.pushPose();
            // 몸을 따라 돌지 않고 발밑에 놓이는 것도 있다.
            if (!bone.isEmpty()) attach.accept(bone);
            Cubes cubes = Cubes.on(pose, buffers, light, least);
            pose.popPose();
            return cubes;
        };
        double chest = Gear.isGear(zombie.getItemBySlot(EquipmentSlot.CHEST)) ? 1.2 : 0.5, head = Gear.isGear(zombie.getItemBySlot(EquipmentSlot.HEAD)) ? 1.2 : 0.5;
        if (sync.owner() != null) nemesis(on, sync, t, chest, head, wieldsSword(zombie));
        else if (sync.gang()) minion(on, t, zombie.getId(), chest, head);
        if (!sync.fellows().isEmpty()) comrade(on, zombie, mark, t, away, chest, head, sync.owner() == null && !sync.gang());
    }

    // ---- 숙적 ----

    private static void nemesis(Function<String, Cubes> on, NemesisSync sync, double t, double bulk, double headBulk, boolean sword) {
        int stage = sync.stage();
        head(on.apply("head"), stage, t, headBulk);
        body(on.apply("body"), stage, t, bulk);
        if (stage > 0) {
            Cubes b = on.apply("right_arm");
            if (stage > 1) for (int i = 0; i < 3; i++) b.box(-6.8 - i * 0.3, 24.6 - i * 1.5, 0, 6.4 - i * 0.5, 1.5, 7 - i * 0.6, i % 2 > 0 ? IRON : BRIGHT_IRON);
            if (sword) sword(b.shift(0, 1, -3), 0x4A3038, 0xFF4A30, 0xFF8A60);
            b = on.apply("left_arm");
            b.slab(7.4, 23.8, 0, 6.6, 3.6, 7.2, IRON, BRIGHT_IRON, DARK_IRON);
            b.box(8.6, 26.4, -2, 1.5, 3.4, 1.5, 0xD8CCB4, 0, 0, -0.35);
            b.box(8.6, 26.4, 1.6, 1.5, 3.4, 1.5, 0xD8CCB4, 0, 0, -0.35);
            for (int i = 0; i < 3; i++) b.box(6, 16.6 - i * 1.7, 0, 4.8 + bulk, 0.9, 4.8 + bulk, RED);
        }
        if (stage > 1) {
            Cubes b = on.apply("body");
            b.box(4.6, 33, -5.4, 1.2, 46, 1.2, 0x4A3222);
            Flags.cloth(b.shift(4.6, 0, -5.4), sync.flag(), t, Faces.of(sync.owner()));
        }
    }

    static void sword(Cubes b, int steel, int edge, int tip) {
        b.box(-6, 10.8, 6, 1.2, 1.2, 5, 0x3A2620);
        b.box(-6, 10.8, 3, 1.8, 1.8, 1.4, GOLD);
        b.box(-6, 10.8, 9, 1.5, 6.4, 1.4, DARK_IRON);
        b.box(-6, 12.6, 9, 1.7, 1.4, 1.7, GOLD);
        b.box(-6, 9, 9, 1.7, 1.4, 1.7, GOLD);
        b.box(-6, 10.8, 19, 1.1, 3.6, 19, steel);
        b.lit(-6, 12.3, 19, 0.7, 1.1, 19.4, edge);
        b.lit(-6, 10.8, 29.4, 0.9, 2, 2.4, tip);
        for (int i = 0; i < 3; i++) b.box(-6, 8.7, 13 + i * 5, 0.9, 1.6, 1.8, steel, 0.6, 0, 0);
    }

    private static void head(Cubes b, int stage, double t, double bulk) {
        double z = 4.5 + bulk * 0.7;
        b.lit(2, 28.4, z, 1, 5.4, 0.8, 0xFF3A24, 0, 0, 0.62);
        b.lit(2, 28.4, z, 1, 5.4, 0.8, 0xFF3A24, 0, 0, -0.62);
        b.lit(2, 28.4, z + 0.2, 1.3, 1.3, 0.8, 0xFFD0A0);
        b.lit(-2, 28, z - 0.1, 2, 1.2, 0.7, 0xFF2A1C);
        if (stage > 1) {
            b.box(0, 25, z - 0.3, 7.4, 3.6, 1.4, IRON);
            b.box(0, 26.6, z - 0.2, 7.8, 0.7, 1.5, BRIGHT_IRON);
            for (int i = 0; i < 4; i++) b.box(-2.4 + i * 1.6, 24.8, z + 0.5, 0.7, 2.2, 0.5, DARK_IRON);
        }
        if (stage <= 2) return;
        crown(b, z);
        // 타오르는 눈
        for (int e = -1; e <= 1; e += 2) {
            for (int i = 0; i < 5; i++) {
                double a = wrap(t * 1.3 + i / 5.0);
                b.lit(e * 2 + e * a * 2, 28.4 + a * 8, z + 1.1 - a * 3, 1.5 * (1 - a), i % 2 > 0 ? 0xFF5A2A : 0xFFB050);
            }
        }
    }

    /** 뿔 왕관. 머리 꼭대기가 32다. */
    static void crown(Cubes b, double z) {
        b.box(0, 32.6, 0, 11, 2, 11, DARK_IRON);
        b.box(0, 33.2, z + 0.8, 11.2, 1, 1, GOLD);
        b.lit(0, 33.6, z + 1.2, 2.4, 2.6, 1, 0xFF3A24);
        for (int e = -1; e <= 1; e += 2) {
            b.box(e * 6.6, 33, 0, 3.4, 3, 3.4, 0x4A3A34);
            b.box(e * 8.8, 35, 0, 2.8, 4, 2.8, 0x6A5448);
            b.box(e * 9.8, 38.6, 0, 2.2, 4.4, 2.2, 0x94785E);
            b.box(e * 9.4, 42, 0, 1.4, 3.4, 1.4, 0xD8BC94);
        }
        for (int i = -1; i <= 1; i++) b.box(i * 3.4, i == 0 ? 36.4 : 35.4, 3.4, 1.4, i == 0 ? 6 : 4, 1.4, GOLD);
    }

    private static void body(Cubes b, int stage, double t, double bulk) {
        double z = 2.6 + bulk;
        b.box(0, 24, 0, 9.6 + bulk, 2.2, 6.4 + bulk, RED);
        b.box(0, 22.9, z, 7, 1.6, 1, DARK_RED);
        for (int j = 0; j < 7; j++) b.box(-3.2 - j * 0.2, 23 - j * 1.7, -z - 0.6 - j * 0.9 - sin(t * PI - j * 0.7) * 0.35 * j / 3, 2.6, 2.1, 0.6, j % 2 > 0 ? RED : 0xC62C26, 0.4, 0, 0);
        b.box(1.6, 20.6, z + 0.2, 0.4, 3.6, 0.4, GOLD, 0, 0, -0.3);
        b.box(-1.6, 20.6, z + 0.2, 0.4, 3.6, 0.4, GOLD, 0, 0, 0.3);
        b.box(0, 17.8, z + 0.4, 4.6, 2.8, 0.6, GOLD);
        b.box(0, 17.8, z + 0.8, 3.4, 0.6, 0.3, 0x5A1414);
        if (stage > 0) {
            b.box(0, 12.8, 0, 9 + bulk * 1.6, 1.6, 5.4 + bulk * 2, 0x3A2620);
            for (int i = 0; i <= stage; i++) b.box(-2.6 + i * 1.6, 12.8, z + 0.3, 0.6, 2.4, 0.5, 0xF0E0C0);
            for (double[] arrow : new double[][]{{2.4, 20, 0.5}, {-1.2, 17, 0.2}}) {
                b.box(arrow[0], arrow[1], -z - 3, 0.6, 0.6, 6, 0x8A6A40, arrow[2], 0, 0);
                b.box(arrow[0], arrow[1] + 2.4 * arrow[2], -z - 5.8, 1.8, 1.8, 1.6, 0xE8E4DC, arrow[2], 0, 0);
            }
        }
        if (stage > 1) {
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 10; j++) {
                    if (j == 9 && i % 2 > 0 || j == 8 && i % 3 == 0) continue;
                    double w = sin(t * PI - j * 0.5 + i * 0.6);
                    b.box((i - 3.5) * 1.5 * (1 + j * 0.05), 22.6 - j * 2.05, -z - 1 - j * 0.62 - w * 0.4 * j / 4, 1.7, 2.3, 0.6, j > 7 ? 0x5A1014 : (i + j) % 5 != 0 ? DARK_RED : 0x94191C);
                }
            }
        }
    }

    /** 부하는 붉은 완장과 머리띠, 횃불을 든다. */
    private static void minion(Function<String, Cubes> on, double t, int seed, double bulk, double headBulk) {
        on.apply("left_arm").box(6, 19, 0, 5.2 + bulk, 2.2, 5.2 + bulk, RED);
        Cubes b = on.apply("head");
        b.box(0, 30.6, 0, 9 + headBulk * 1.4, 1.4, 9 + headBulk * 1.4, RED);
        for (int e = -1; e <= 1; e += 2) b.lit(e * 2, 28, 4.5 + headBulk * 0.8, 1.7, 1.1, 0.6, 0xFF3A1C);
        b = on.apply("right_arm");
        b.box(-6, 10, 3.4, 1.4, 1.4, 12, 0x5A3D24);
        for (int j = 0; j < 4; j++) {
            double a = wrap(t * 1.7 + j / 4.0 + seed * 0.3);
            b.lit(-6 + sin(j * 4 + t * 6) * 0.6, 10 - a * 1.5, 10 + a * 5, 2.9 * (1 - a) + 0.4, a < 0.4 ? 0xFFE890 : 0xFF8A28);
        }
    }

    // ---- 동료애 ----

    /** 쓰러진 동료의 물건을 하나씩 걸친다. full이 아니면 이미 숙적의 옷을 입고 있어서 겹치는 것은 뺀다. */
    private static void comrade(Function<String, Cubes> on, Zombie zombie, Marks.Mark mark, double t, double away, double bulk, double headBulk, boolean full) {
        List<String> got = mark.sync().fellows();
        int n = got.size();
        double age = EffectScreen.now() - mark.since(), pulse = Math.max(0, 1 - Math.abs(age - 0.35) / 0.5), wide = (bulk - 0.5) * 1.2;
        if (full) {
            Cubes b = on.apply("head");
            double z = 4.2 + headBulk * 0.7, more = (headBulk - 0.5) * 1.4;
            for (int e = -1; e <= 1; e += 2) b.lit(e * 2, 28, z, 1.7, 1, 0.6, 0x9CD4FF);
            b.box(0, 31, 0, 9.2 + more, 1.7, 9.2 + more, BLUE);
            b.box(0, 31.2, z + 0.1, 2.6, 2.4, 0.6, 0xD0D8E4);
            b.lit(0, 31.2, z + 0.5, 1.2, 1.2, 0.4, 0x8CC8FF);
            for (int e = 0; e < 2; e++) for (int i = 0; i < 4; i++) b.box(-2.4 + e * 2 - i * 0.2, 30.4 - i * 1.7, -5 - more / 2 - i * 0.7 - 0.5 * sin(t * PI - i * 0.8 + e) * i / 2, 1.7, 2, 0.6, i % 2 > 0 ? BLUE : BRIGHT_BLUE, 0.4, 0, 0);
            if (n > 6) {
                b.slab(0, 32.8, 0, 9.8 + more, 2.8, 9.8 + more, STEEL, BRIGHT_STEEL, DARK_STEEL);
                b.box(4.6 + more / 2, 28.4, 0.4, 0.9, 5, 6, STEEL);
                b.box(0, 35, 0, 1.6, 3, 8, BRIGHT_BLUE);
            }
        }
        fellowBody(on.apply("body"), n, t, pulse, wide, full);
        if (full) {
            Cubes b = on.apply("left_arm");
            int[] bands = {BRIGHT_BLUE, 0xB03C34, 0xD0B060, 0x4A8A5A};
            for (int i = 0; i < Math.min(4, n); i++) b.box(6, 19.6 - i * 1.9, 0, 5 + wide, 1.2, 5 + wide, bands[i]);
            if (n > 2) {
                b.slab(7.2, 24, 0, 6.2, 3.4, 6.6, STEEL, BRIGHT_STEEL, DARK_STEEL);
                b.box(8.4, 26.2, 0, 2, 2, 4, BRIGHT_STEEL);
            }
            b = on.apply("right_arm");
            b.box(-6, 13.4, 0, 4.6 + wide, 4.2, 4.6 + wide, 0xC4B898);
            if (n > 7) b.slab(-7.2, 24, 0, 6.2, 3.4, 6.6, STEEL, BRIGHT_STEEL, DARK_STEEL);
        }
        got.stream().distinct().forEach(id -> power(on, id, t));
        if (away > NEAR * 1.5) return;
        Cubes b = on.apply("");
        for (int i = 0; i < 4 + n; i++) {
            double a = wrap(t * 0.5 + i * 0.37), w = i * 2.4;
            b.lit(cos(w) * (8 + 3 * a), 4 + a * 36, sin(w) * (7 + 3 * a), 0.9 * (1 - a), 3 * (1 - a), 0.9 * (1 - a), SOUL[1 + i % 2]);
        }
        for (int i = 0; i < n; i++) {
            Ability ability = Fellows.ability(got.get(i));
            double[] at = seat(i, n, t);
            double grown = i == n - 1 ? Math.max(0, Math.min(1, age / 0.45)) : 1;
            if (ability != null && grown > 0.05) b.sign(AbilityIcons.texture(ability), at[0], at[1] + 7.5, at[2] + 1, 6 * grown);
        }
        // 비치는 것은 마지막에 한꺼번에 그린다.
        for (int i = 0; i < n; i++) soul(b, seat(i, n, t), 0.72 * (i == n - 1 ? Math.max(0, Math.min(1, age / 0.45)) : 1), t, i, away < NEAR);
        if (n >= Fellows.MOST) giant(b, t, Math.max(0, Math.min(1, age / 0.9)));
    }

    /** 혼이 떠 있는 자리. 양옆에서 머리 뒤로 둥글게 선다. */
    private static double[] seat(int i, int n, double t) {
        double a = PI * (n < 2 ? 0.8 : -0.06 + 1.12 * i / (n - 1)) + 0.06 * sin(t * PI / 2 + i), r = 27 + 4 * (i % 2);
        return new double[]{cos(a) * r * 1.12, 15 + sin(a) * 36 + 2 * sin(t * PI + i * 2), -9 + 4 * (i % 2)};
    }

    private static void fellowBody(Cubes b, int n, double t, double pulse, double wide, boolean full) {
        double z = 3 + wide / 2;
        if (full) {
            b.box(0, 24, 0, 10 + wide, 2.4, 6.8 + wide, BLUE);
            b.box(0, 22.8, z, 7.4, 1.8, 1.2, BRIGHT_BLUE);
            for (int j = 0; j < 6; j++) b.box(3.4 + j * 0.15, 22.4 - j * 1.7, -0.4 - z - j * 0.8 - 0.35 * sin(t * PI - j * 0.7) * j / 3, 2.6, 2, 0.6, j % 2 > 0 ? BLUE : BRIGHT_BLUE, 0.4, 0, 0);
        }
        // 동료들의 인식표
        for (int i = 0; i < Math.min(6, n); i++) {
            double x = (i - 2.5) * 1.5, y = (full ? 20.6 : 15.4) - 1.6 * cos((i - 2.5) * 0.55);
            b.box(x, y + 1, z + 0.3, 0.3, 1.6, 0.3, 0x98A0AE);
            if (i == n - 1 && pulse > 0.05) b.lit(x, y - 0.9, z + 0.5, 1.25, 2.2, 0.5, 0xF4FAFF);
            else b.box(x, y - 0.9, z + 0.5, 1.25, 2.2, 0.5, 0xB4BCCA);
            b.box(x, y - 0.9, z + 0.8, 0.7, 0.4, 0.2, 0x545C6C);
        }
        if (n > 4 && full) {
            int[] patches = {DARK_BLUE, BLUE, 0x4A3A34, 0x3A4A3C};
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 10; j++) {
                    if (j == 9 && i % 2 > 0 || j == 8 && i % 3 == 1) continue;
                    double w = sin(t * PI - j * 0.5 + i * 0.6);
                    b.box((i - 3.5) * 1.55 * (1 + j * 0.05), 22.4 - j * 2.1, -0.8 - z - j * 0.6 - w * 0.4 * j / 4, 1.7, 2.3, 0.6, j == 7 ? 0x8A96AC : patches[(int) (dice(i >> 1, (j >> 1) + 4) * 4)]);
                }
            }
        }
        if (n > 3) helmet(b, -3, 0.22, 0xA86A3C, z);
        if (n > 5) helmet(b, 3, -0.22, 0x808A9C, z);
        if (n > 8) helmet(b, 0, 0, 0x4A8A4A, z);
        double k = 0.8 + 0.2 * sin(t * PI * 2) + pulse;
        if (!full) return;
        b.box(0, 16.2, z - 0.1, 3, 3, 0.6, 0x14243E);
        b.lit(0, 16.2, z + 0.2, 1.8 * k, 1.8 * k, 0.6, 0x9CD4FF);
    }

    /** 동료의 투구를 얹어 등에 꽂은 창. r만큼 기운다. */
    private static void helmet(Cubes b, double x, double r, int color, double back) {
        double[][] parts = {{28, 1, 32, 1, 0x5A4028, 0}, {45.4, 1.4, 4, 1, 0xC4CCD8, 0}, {41, 5, 3.4, 5, color, 0}, {39, 5.4, 1.2, 5.8, color - 0x202020, -0.6}, {37, 3.6, 1.2, 0.6, BRIGHT_BLUE, 0}};
        for (double[] p : parts) {
            double high = p[0] - 14;
            b.box(x - high * sin(r), 14 + high * cos(r), -1.6 - back + p[5], p[1], p[2], p[3], (int) p[4], 0, 0, r);
        }
    }

    /** 쓰러진 동료의 혼: 얼굴, 갈라진 턱, 뒤로 끌리는 꼬리 */
    static void soul(Cubes b, double[] at, double s, double t, int i, boolean near) {
        if (s < 0.05) return;
        double jaw = 0.5 + 0.5 * sin(t * PI * 2 + i * 2);
        ghost(b, at, s, 0, 0.6, 0, 6, 5.4, 5.4, SOUL[1], 0.72);
        ghost(b, at, s, 0, 3.5, -0.2, 5, 1, 4.6, SOUL[0], 0.8);
        ghost(b, at, s, 0, -3.4 - jaw * 0.8, 0.4, 4.2, 1.1, 4, SOUL[2], 0.8);
        for (int e = -1; e <= 1; e += 2) ghost(b, at, s, e * 1.5, 0.6, 2.8, 1.7, 1.5, 0.4, 0x10203C, 0.95);
        if (near) {
            ghost(b, at, s, 0, 1.9, 2.6, 6.2, 0.9, 0.8, SOUL[0], 0.9);
            ghost(b, at, s, 0, -1, 2.8, 0.9, 0.9, 0.4, 0x1C3458, 0.9);
            for (int e = -1; e <= 1; e += 2) {
                ghost(b, at, s, e * 1.5, 0.5, 3.1, 0.7, 0.7, 0.3, 0xFFFFFF, 0.98);
                ghost(b, at, s, e * 3.7, -1.4 + sin(t * PI * 2 + i + e) * 0.5, 0.6, 1.5, 3, 1.5, SOUL[2], 0.7);
            }
            for (int k = -1; k < 2; k++) ghost(b, at, s, k * 1.6, -2.2, 2.4, 1, 1, 0.6, SOUL[0], 0.9);
        }
        for (int k = 0; k < 5; k++) {
            double w = 3.6 - k * 0.6;
            ghost(b, at, s, sin(t * PI * 1.6 - k * 0.7 + i) * (0.5 + k * 0.45), -4.6 - k * 1.7, -0.8 - k * 0.5, w, 1.7, w * 0.8, k < 2 ? SOUL[2] : SOUL[3], k < 3 ? 0.7 : 0.4);
        }
    }

    private static void ghost(Cubes b, double[] at, double s, double x, double y, double z, double wide, double high, double deep, int color, double alpha) {
        b.ghost(at[0] + x * s, at[1] + y * s, at[2] + z * s, wide * s, high * s, deep * s, color, alpha);
    }

    /** 열 번을 채우면 등 뒤에 커다란 혼이 선다. */
    private static void giant(Cubes b, double t, double u) {
        double lift = 6 * sin(t * PI / 2) * 0.3;
        double[][] parts = {{0, 84, 0, 20, 18, 16, SOUL[2], 0.24}, {0, 94, 0, 22, 4, 17, SOUL[1], 0.3}, {-9, 60, 0, 17, 28, 12, SOUL[3], 0.2}, {9, 60, 0, 17, 28, 12, SOUL[3], 0.2},
                {-30, 62, 2, 11, 30, 11, SOUL[2], 0.21}, {30, 62, 2, 11, 30, 11, SOUL[2], 0.21}, {-29, 42, 8, 10, 9, 12, SOUL[1], 0.26}, {29, 42, 8, 10, 9, 12, SOUL[1], 0.26},
                {-5, 85, 8.6, 5, 3, 1, 0xF4FBFF, 0.98}, {5, 85, 8.6, 5, 3, 1, 0xF4FBFF, 0.98}};
        for (double[] p : parts) b.ghost(p[0] * u, 16 + (p[1] - 30) * u + lift, p[2] - 26, p[3] * u, p[4] * u, p[5] * u, (int) p[6], p[7]);
        for (int i = -2; i < 3; i++) b.ghost(i * 3.4 * u, 16 + 48 * u + lift, -17.4, 2 * u, 2.4 * u, u, 0xA8D4FF, 0.95);
    }

    /** 얻은 능력이 몸에 드러나는 모습. 화염, 맹독, 서리, 가시처럼 게임이 이미 그리는 것은 뺐다. */
    private static void power(Function<String, Cubes> on, String id, double t) {
        switch (id) {
            case "flying" -> {
                Cubes b = on.apply("body");
                double f = 0.35 * sin(t * PI * 2);
                for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 8; i++) b.box(e * (5 + i * 2), 25 + i * 0.9 - i * i * 0.08 + f * i * 0.8, -4.6 - i * 0.3, 2.1, 9 - i * 0.8, 1, i < 2 ? 0xE8ECF4 : i % 2 > 0 ? 0xCCD4E4 : 0xB4C0D8, 0, 0, e * (-0.22 - i * 0.05));
            }
            case "arrow_proof" -> {
                Cubes b = on.apply("left_arm");
                b.box(8.8, 15.4, 1, 1.2, 11, 9, 0x6A4A2E);
                b.box(9.5, 15.4, 1, 0.8, 9, 7, 0x3E68A8);
                b.box(9.9, 15.4, 1, 0.8, 9, 1.4, 0xD0D8E4);
                b.box(9.9, 15.4, 1, 0.8, 1.4, 7, 0xD0D8E4);
                b.box(10.3, 15.4, 1, 0.8, 2.4, 2.4, 0xE0B04C);
            }
            case "heavy" -> {
                on.apply("right_leg").slab(-2.2, 2.4, 0.3, 5.2, 4.8, 6, 0x4C505C, 0x7C8290, 0x30343C);
                on.apply("left_leg").slab(2.2, 2.4, 0.3, 5.2, 4.8, 6, 0x4C505C, 0x7C8290, 0x30343C);
            }
            case "swift" -> {
                for (int e = -1; e <= 1; e += 2) {
                    Cubes b = on.apply(e < 0 ? "right_leg" : "left_leg");
                    for (int i = 0; i < 4; i++) {
                        double a = wrap(t * 1.6 + i / 4.0);
                        b.lit(e * (2.4 + a), 2 + i * 1.6, -2.6 - a * 8, 0.7, 0.7, 4 * (1 - a), 0xB8F4FF);
                    }
                }
            }
            case "berserk" -> {
                Cubes b = on.apply("head");
                for (int i = 0; i < 7; i++) {
                    double a = wrap(t * 1.2 + i / 7.0);
                    b.lit((i - 3) * 1.3, 33 + a * 7, -1 + sin(i * 2) * 2, 1.8 * (1 - a), 2.6 * (1 - a), 1.8 * (1 - a), i % 2 > 0 ? 0xFF4A28 : 0xFF8A40);
                }
            }
            case "light" -> {
                Cubes b = on.apply("head");
                for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 4; i++) b.box(e * (4.8 + i * 0.8), 30 + i * 1.5, -i * 0.9, 0.8, 3.4 - i * 0.4, 2, 0xF0F4FA, -0.4, 0, -e * 0.3);
            }
            case "commander" -> {
                Cubes b = on.apply("body");
                b.box(-4, 34, -4.2, 1, 28, 1, 0x5A4028);
                for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) b.box(-3 + i * 1.4, 47 - j * 1.4, -4.2 + 0.6 * sin(t * PI * 1.5 - i * 0.6) * i / 4, 1.45, 1.45, 0.5, (i == 2 || i == 3) && j > 0 && j < 5 ? 0xFFE0A0 : 0xB03028);
            }
            default -> { }
        }
    }
}
