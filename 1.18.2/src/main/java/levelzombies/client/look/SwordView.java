package levelzombies.client.look;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import levelzombies.LevelZombies;
import levelzombies.client.ClientZombies;
import levelzombies.client.Quality;
import levelzombies.client.fx.EffectScreen;
import levelzombies.client.mob.Flora;
import levelzombies.data.Kind;
import levelzombies.growth.Gear;
import levelzombies.net.ZombieSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

/** 등급마다 다른 입체 검. 도안의 좌표는 y가 날 끝 쪽이고, 손잡이의 가운데가 -9.4다. */
public final class SwordView {
    private static final RenderType WHITE = RenderType.entityCutoutNoCull(LevelZombies.id("textures/entity/white.png"));
    /** 이보다 멀면 게임의 납작한 검을 든다 (블록) */
    private static final double FAR = 14;
    /** 도안의 한 칸이 게임의 그림에서 몇 칸인가 */
    private static final float SIZE = 0.6F;
    private static final double PI = Math.PI;
    /** 게임의 빛과 비슷하게 면마다 바깥으로 향한 쪽 */
    private static final int[][] FACES = {{0, 1, 2, 1}, {0, 1, 2, -1}, {1, 2, 0, 1}, {1, 2, 0, -1}, {2, 0, 1, 1}, {2, 0, 1, -1}};

    /** 검의 자리를 화면의 좌표로 옮기는 행렬 */
    private final float[] m;
    private final float[][] edge = new float[3][3];
    private final VertexConsumer buffer;
    private final int light;
    private final boolean near;

    private SwordView(float[] pose, VertexConsumer buffer, int light, boolean near) {
        this.m = pose;
        this.buffer = buffer;
        this.light = light;
        this.near = near;
    }

    /** 게임의 검 대신 그렸으면 true. pose는 손의 자리다. */
    public static boolean draw(LivingEntity holder, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(holder instanceof Zombie zombie) || !(stack.getItem() instanceof SwordItem) || !Gear.isGear(stack)) return false;
        ZombieSync info = ClientZombies.get(zombie);
        int grade = info == null || info.kind() != Kind.NORMAL ? 0 : Math.min(5, Looks.grade(info));
        double away = Math.sqrt(Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(zombie));
        if (grade < 1 || away > FAR * Quality.get().reach) return false;
        pose.pushPose();
        // 게임이 손에 든 검을 놓는 자리와 기울기
        pose.translate(0, 4 / 16.0, 0.5 / 16);
        turn(pose, 1, -90);
        turn(pose, 2, 55 - 45);
        pose.scale(0.85F, 0.85F, 0.85F);
        pose.translate(0, -0.8 / 16, 0);
        pose.scale(SIZE / 16, SIZE / 16, SIZE / 16);
        new SwordView(Flora.store(pose.last().pose()), buffers.getBuffer(WHITE), light, away < FAR / 2).draw(grade, EffectScreen.now() % 3600 + zombie.getId() * 0.37);
        pose.popPose();
        return true;
    }

    /** 1이면 세로축, 2면 앞뒤축으로 돌린다 (도). */
    private static void turn(PoseStack pose, int axis, float degrees) {
        pose.mulPose(axis == 1 ? com.mojang.math.Vector3f.YP.rotationDegrees(degrees) : com.mojang.math.Vector3f.ZP.rotationDegrees(degrees));
    }

    private void draw(int grade, double t) {
        switch (grade) {
            case 1 -> club();
            case 2 -> cleaver();
            case 3 -> crystal(t);
            case 4 -> magma(t);
            default -> bone(t);
        }
    }

    // ---- 상자 ----

    private void box(double x, double y, double z, double wide, double high, double deep, int color, double lean) {
        box(x, y, z, wide, high, deep, color, 0, lean, light);
    }

    private void box(double x, double y, double z, double wide, double high, double deep, int color) {
        box(x, y, z, wide, high, deep, color, 0, 0, light);
    }

    private void lit(double x, double y, double z, double wide, double high, double deep, int color, double lean) {
        box(x, y, z, wide, high, deep, color, 0, lean, LightTexture.FULL_BRIGHT);
    }

    /** turn으로 돌린 다음 lean으로 비튼 상자 */
    private void box(double x, double y, double z, double wide, double high, double deep, int color, double turn, double lean, int light) {
        double ct = Math.cos(turn), st = Math.sin(turn), cl = Math.cos(lean), sl = Math.sin(lean);
        double[][] axes = {{ct * cl, sl, -st * cl}, {-ct * sl, cl, st * sl}, {st, 0, ct}};
        double[] half = {wide / 2, high / 2, deep / 2};
        float red = (color >> 16 & 255) / 255F, green = (color >> 8 & 255) / 255F, blue = (color & 255) / 255F;
        float cx = (float) (m[0] * x + m[4] * y + m[8] * z + m[12]), cy = (float) (m[1] * x + m[5] * y + m[9] * z + m[13]), cz = (float) (m[2] * x + m[6] * y + m[10] * z + m[14]);
        // 상자의 세 축을 화면의 좌표로 옮긴다. 눈은 원점에 있다.
        for (int k = 0; k < 3; k++) {
            double[] axis = axes[k];
            for (int c = 0; c < 3; c++) edge[k][c] = (float) ((m[c] * axis[0] + m[4 + c] * axis[1] + m[8 + c] * axis[2]) * half[k]);
        }
        for (int[] face : FACES) {
            float[] u = edge[face[0]], v = edge[face[1]], n = edge[face[2]];
            int side = face[3];
            float px = cx + n[0] * side, py = cy + n[1] * side, pz = cz + n[2] * side;
            if ((px * n[0] + py * n[1] + pz * n[2]) * side > 0) continue;
            float size = side / (float) Math.max(1e-6, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]));
            for (int corner = 0; corner < 4; corner++) {
                int a = corner == 0 || corner == 3 ? -1 : 1, b = corner < 2 ? -1 : 1;
                buffer.vertex(px + u[0] * a + v[0] * b, py + u[1] * a + v[1] * b, pz + u[2] * a + v[2] * b, red, green, blue, 1,
                        0.5F, 0.5F, OverlayTexture.NO_OVERLAY, light, n[0] * size, n[1] * size, n[2] * size);
            }
        }
    }

    private void grip(int light, int dark) {
        for (int i = 0; i < 5; i++) {
            double wide = i % 2 > 0 ? 1.9 : 2.2;
            box(0, -13 + i * 1.8, 0, wide, 1.8, wide, i % 2 > 0 ? light : dark);
        }
    }

    private static double dice(double i, double j) {
        double value = Math.sin(i * 127.1 + j * 311.7 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    // ---- 검 다섯 ----

    /** 못 박은 몽둥이 */
    private void club() {
        grip(0x7A5A34, 0x4E3820);
        int[] wood = {0x7A5630, 0x6B4A28, 0x8A6438};
        for (int i = 0; i < 8; i++) {
            double wide = 2.6 + i * 0.42;
            box((dice(i, 1) - 0.5) * 0.5, -3.5 + i * 2.2, 0, wide, 2.25, wide, wood[i % 3]);
        }
        box(0, 8, 0, 5.7, 1.6, 5.7, 0x8B9099);
        box(0, 2, 0, 4.6, 1.2, 4.6, 0x7D828C);
        for (int i = 0; i < 12 && near; i++) {
            double a = i * 2.4;
            box(Math.cos(a) * 3.6, 3.4 + i % 6 * 1.9, Math.sin(a) * 3.6, 3.4, 0.7, 0.7, 0xC8CCD4, -a, 0, light);
        }
        box(2.4, 11, 1.6, 1.4, 2, 1.4, 0x7A1F28);
    }

    /** 이 빠진 큰 칼 */
    private void cleaver() {
        grip(0x3A2A22, 0x59402F);
        box(0, -3.6, 0, 6, 1.6, 2.6, 0x5A5F69);
        double[] chips = {0, 0, 0.9, 0, 0, 1.6, 0.2, 0, 1.1};
        int[] steel = {0x9AA1AD, 0x8B929E, 0xA6ADB8};
        for (int i = 0; i < 9; i++) {
            double wide = 5.4 - chips[i] + i * 0.16, y = -1.8 + i * 2;
            box(wide / 2 - 2.4, y, 0, wide, 2.05, 1.1, steel[i % 3]);
            box(wide - 2.2, y, 0, 0.9, 2.05, 0.5, 0xE4E8EE);
            if (near && dice(i, 4) < 0.5) box(0.4 * i % 2, y, 0, 1.6, 1.4, 1.25, 0x9A5A34);
        }
        box(-1, 16.8, 0, 3, 2.2, 1.1, 0x9AA1AD, 0.5);
        box(1.2, 13, 0, 1.5, 1.5, 1.4, 0x24262E);
        for (int i = 0; i < 4 && near; i++) box(2.6 - i * 0.7, 6 + i * 2.2, 0.62, 1.2, 1.6, 0.1, 0x7A1F28);
    }

    /** 수정 검 */
    private void crystal(double t) {
        grip(0x23303C, 0x3E5262);
        box(0, -3.4, 0, 9, 1.7, 2.6, 0x3A4D5C);
        box(-4.8, -2.4, 0, 1.7, 3.4, 2, 0x4E6678, 0.4);
        box(4.8, -2.4, 0, 1.7, 3.4, 2, 0x4E6678, -0.4);
        lit(0, -3.2, 0, 2.4, 2.4, 3.2, 0x7FFFF0, PI / 4);
        int[] gem = {0x2FB8AE, 0x43D2C6, 0x5FE6DA};
        for (int i = 0; i < 7; i++) {
            double wide = 5 - i * 0.45, side = i % 2 > 0 ? 0.35 : -0.35, lean = i % 2 > 0 ? 0.06 : -0.06;
            box(side, -0.6 + i * 2.9, 0, wide, 3.1, 2.2 - i * 0.14, gem[i % 3], lean);
            box(side + wide * 0.22, -0.4 + i * 2.9, 0.5, wide * 0.32, 2.5, 1.7, 0xC8FFF8, lean);
        }
        box(0, 20, 0, 1.6, 3, 1.2, 0xD8FFFA, PI / 4);
        box(-3, 1, 0, 1.4, 4.2, 1.4, 0x6FF0E4, 0.7);
        box(3.2, 4, 0, 1.4, 4.2, 1.4, 0x6FF0E4, -0.6);
        box(-2.8, 8, 0, 1.4, 4.2, 1.4, 0x6FF0E4, 0.5);
        double shine = (t * 0.5 - Math.floor(t * 0.5)) * 30 - 4;
        if (shine > 0 && shine < 20) lit(0, shine, 1.2, 3.4, 0.7, 0.5, 0xFFFFFF, 0.5);
    }

    private static final double[][] CRACKS = {{0, 0, 0.4}, {0.9, 2.6, -0.5}, {0.1, 5.2, 0.45}, {-0.9, 7.8, 0.3}, {0, 10.4, -0.55}, {1, 13, 0.35}, {0.2, 15.6, -0.4}};

    /** 금 간 대검. 틈에서 빛이 숨 쉰다. */
    private void magma(double t) {
        grip(0x2A1F1C, 0x4A342A);
        box(0, -3.4, 0, 11, 2, 3, 0x3A3034);
        box(-5.6, -1.6, 0, 1.8, 4, 2.2, 0xD89020, 0.3);
        box(5.6, -1.6, 0, 1.8, 4, 2.2, 0xD89020, -0.3);
        lit(0, -3.4, 0, 2.6, 2.6, 3.6, 0xFFB030, PI / 4);
        int[] iron = {0x262026, 0x30282F, 0x1F1A1F};
        for (int i = 0; i < 9; i++) {
            double wide = i < 8 ? 6.6 : 4.4, y = -1.3 + i * 2.35;
            box(0, y, 0, wide, 2.4, 1.8, iron[i % 3]);
            box(-wide / 2, y, 0, 0.9, 2.4, 1, 0x5A4C54);
            box(wide / 2, y, 0, 0.9, 2.4, 1, 0x5A4C54);
        }
        box(0, 20.6, 0, 3, 3, 1.6, 0x30282F, PI / 4);
        double heat = 0.25 + 0.25 * Math.sin(t * 2 * PI);
        int color = 0xFF0000 | (int) (0x5A + (0xE0 - 0x5A) * heat) << 8 | (int) (0x10 + (0x80 - 0x10) * heat);
        for (double[] c : CRACKS) {
            lit(c[0], c[1], 0.92, 0.7, 3.1, 0.3, color, c[2]);
            lit(c[0], c[1], -0.92, 0.7, 3.1, 0.3, color, c[2]);
        }
        lit(-1.8, 6.4, 0.92, 2.2, 0.6, 0.3, color, 0.5);
        lit(1.7, 11.4, 0.92, 2, 0.6, 0.3, color, -0.4);
        for (int i = 0; i < 8 && near; i++) {
            double a = t * 0.5 + dice(i, 1), k = a - Math.floor(a), size = 0.8 * Math.sin(k * PI);
            lit((dice(i, 2) - 0.5) * 8, k * 22, (dice(i, 3) - 0.5) * 4, size, size, size, 0xFFA030, 0);
        }
    }

    /** 눈이 달린 뼈 검. 눈동자가 두리번거리다 가끔 깜빡인다. */
    private void bone(double t) {
        grip(0x2A1C3A, 0x4A3466);
        box(0, -3.6, 0, 4, 2, 3, 0xCFC4DC);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) box(s * (2.6 + i * 1.4), -3.4 + i * i * 0.42, 0, 1.8, 1.7 - i * 0.2, 1.9 - i * 0.3, 0xD8CDE4, s * i * 0.25);
        box(0, 1, 0, 5.6, 5.2, 3, 0xB9A8CC);
        box(0, 1, 1.4, 4.2, 3.4, 1, 0x1A0C26);
        double blink = t % 2 > 1.85 ? 0.15 : 1, look = Math.sin(t * PI) * 0.4;
        lit(look, 1, 1.9, 3.2, 2.8 * blink, 0.6, 0xC060FF, 0);
        box(look, 1, 2.2, 0.7, 1.9 * blink, 0.4, 0x1A0420);
        int[] spine = {0xCABFD8, 0xB8A9CA, 0xDDD3E8};
        for (int i = 0; i < 7; i++) {
            double y = 5 + i * 2.3 + (i > 4 ? (i - 4) * 0.8 + Math.sin(t * PI + i) * 0.15 : 0), wide = 5 - i * 0.45;
            box(Math.sin(i * 1.3) * 0.4, y, 0, wide, 2.2, 1.9 - i * 0.12, spine[i % 3], Math.sin(i * 2) * 0.08);
            for (int s = -1; s <= 1; s += 2) box(s * (wide / 2 + 0.5), y + 0.5, 0, 1.5, 1.5, 0.9, 0xEEE6F6, s * PI / 4);
            lit(0, y, 1 - i * 0.05, 0.8, 2.4, 0.3, 0xB04CFF, 0);
        }
        box(0, 23, 0, 1.7, 3.4, 1, 0xF0E8FA, PI / 4);
        for (int i = 0; i < 5 && near; i++) {
            double a = i * 2 * PI / 5 + t * PI;
            lit(Math.cos(a) * 6, 9 + i * 2.6 + Math.sin(t * PI + i), Math.sin(a) * 6, 1.1, 2.4, 1.1, 0xD890FF, a);
        }
    }
}
