package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Models;
import levelzombies.client.mob.Turn;
import levelzombies.mob.SnakeCue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 종유석 하나. 주황 표시가 차오르는 동안 돌가루가 떨어지고, 다 차면 땅에 꽂히는 순간 여덟 덩어리로 갈라져 무너진다.
 * 덩어리의 계산은 도안과 같이 32칸을 1블록으로 한다.
 */
final class Stalactite extends Effect {
    private static final double LAND = SnakeCue.WARN;
    private static final double FALL = 0.4;
    /** 갈라진 덩어리가 바스러지기 시작할 때까지 */
    private static final double REST = 1.55;
    private static final double GRAVITY = 360;
    private static final int CHUNKS = 8;
    /** 종유석의 키 */
    private static final double TALL = 47;
    private static final Bits.Colors LIGHT = new Bits.Colors(true, 0xA8E03C, 0xE8FF8A, 0xC7CBB8);
    private static final Bits.Colors HAZE = new Bits.Colors(false, 0xC7CBB8, 0xA3A89C, 0xDFE3D2);

    private final double high;
    private final double seed;
    private final Decal fill = decal("mark_stone_fill").size(34).time(0, LAND + 0.05).scale(new double[]{0, 0.1}, new double[]{LAND, 1}).alpha(0.8);
    private final Decal rim = decal("mark_stone_rim").size(34).time(0, LAND + 0.05).grow(0.1);
    private final Decal pit = decal("crack").size(44).time(LAND, LAND + REST + 1.4).grow(0.05);

    /** @param high 떨어지기 시작하는 높이 */
    Stalactite(double high, Vec3 origin) {
        this.high = high;
        seed = Math.abs(origin.x * 3.1 + origin.z * 7.7) % 97;
        from = 0;
        to = LAND + REST + 1.4;
    }

    @Override
    void draw(Painter painter, double time) {
        for (Decal mark : new Decal[]{fill, rim, pit}) if (mark.isShown(time)) mark.draw(painter, time);
        double landed = time - LAND;
        if (landed < 0) {
            fall(painter, landed);
        } else if (landed < REST + 0.4) shatter(painter, landed);
        new Bits(0, to, this::dust).draw(painter, time);
    }

    /** 땅에 닿기 직전의 높이. 땅속에 끝이 조금 박힌다. */
    private double height(double landed) {
        double k = clamp((landed + FALL) / FALL);
        return lerp(Math.max(0, high - TALL * 0.6), -7, k * k * 0.6 + k * 0.4);
    }

    private void fall(Painter painter, double landed) {
        // 떨어지기 전에는 천장에서 돋아나 흔들린다.
        double grown = clamp((landed + LAND) / 0.45);
        double shake = landed < -FALL ? Math.sin(landed * 60) * 0.5 * grown : 0;
        PoseStack pose = painter.poseAt(new Vec3(shake, height(landed), 0));
        pose.mulPose(Vector3f.YP.rotation((float) (seed * 1.9)));
        float size = (float) (0.5 * Math.max(0.05, grown));
        pose.scale(size, size, size);
        Models.get("stalactite").reset();
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Models.render("stalactite", pose, buffers, painter.lightAt(new Vec3(0, 8, 0)));
        buffers.endBatch();
        Painter.setUp();
    }

    private void dust(Bits bits, double time) {
        double landed = time - LAND;
        if (landed < 0) {
            bits.burst(new Vec3(0, Math.max(6, high - 4), 0), time, 6, SnakeScenes.ROCKS, 4, 1.1, 1.3);
            if (landed < -FALL) return;
            double y = height(landed);
            for (int i = 0; i < 9; i++) bits.put(new Vec3((random(seed + i) - 0.5) * 13, y + TALL + 3 + i * 6, (random(seed + i + 5) - 0.5) * 13), 2.6 - i * 0.2, i % 3 == 0 ? LIGHT : SnakeScenes.ROCKS, i, i);
            return;
        }
        bits.burst(new Vec3(0, 17, 0), landed - 0.02, 26, LIGHT, 40, 0.7, 1.5);
        bits.burst(new Vec3(0, 4, 0), landed, 40, SnakeScenes.ROCKS, 42, 1.1, 1.9);
        double wave = landed / 0.55;
        if (wave < 1) {
            for (int i = 0; i < 26; i++) {
                double angle = i / 26.0 * Math.PI * 2;
                double far = 6 + 29 * Math.sqrt(wave) * (0.85 + 0.3 * random(i));
                bits.put(new Vec3(Math.cos(angle) * far, 1.5 + 5 * wave * random(i + 3), Math.sin(angle) * far), 4.5 * (1 - wave) * (0.6 + random(i + 9) * 0.7), HAZE, i, angle + wave * 2);
            }
        }
        bits.burst(new Vec3(0, 3, 0), landed - REST, 26, SnakeScenes.ROCKS, 16, 0.7, 1.5);
    }

    /** 땅에 닿은 지 v초. 끝이 박히며 갈라지고, 몸통이 벌어지고, 윗부분이 무너져 내린다. */
    private void shatter(Painter painter, double v) {
        BoneModel model = Models.get("stalactite_broken");
        model.reset();
        double left = 1 - smooth((v - REST) / 0.4);
        for (int i = 0; i < CHUNKS; i++) {
            BoneModel.Bone chunk = model.bone("chunk" + i);
            double x = chunk.pivot(0), y = chunk.pivot(1), z = chunk.pivot(2);
            int band = i == 0 ? 0 : i < 4 ? 1 : 2;
            double dice = seed * 17 + i * 5;
            double age = Math.max(0, v - (band == 2 ? 0.015 : 0) - 0.02 * random(dice));
            double out = band == 0 ? random(dice) * 6.283 : Math.atan2(z, x) + (random(dice + 1) - 0.5) * 0.5;
            double speed = new double[]{10, 74, 62}[band] * (0.8 + 0.5 * random(dice + 2));
            double floor = new double[]{7, 9, 11}[band];
            double high = Math.max(floor, y - 14);
            double up = new double[]{34, 64, 34}[band] * (0.8 + 0.4 * random(dice + 3));
            double rest = age, far = 0, slow = 1, first = 0;
            // 두 번 튕기고 멈춘다.
            for (int bounce = 0; bounce < 3; bounce++) {
                double air = (up + Math.sqrt(up * up + 2 * GRAVITY * (high - floor))) / GRAVITY;
                if (bounce == 0) first = air;
                if (rest <= air) break;
                if (bounce == 2) {
                    up = 0;
                    rest = 0;
                    break;
                }
                rest -= air;
                far += speed * slow * air;
                slow *= 0.42;
                up = 0.3 * Math.sqrt(up * up + 2 * GRAVITY * (high - floor));
                high = floor;
            }
            far += speed * slow * rest;
            double height = Math.max(floor, high + up * rest - GRAVITY / 2 * rest * rest);
            double fallen = smooth(age / (first * 1.25));
            double tilt = fallen * new double[]{1.35, 1.25, 1.75}[band] * (0.8 + 0.35 * random(dice + 4));
            Vec3 axis = new Vec3(-Math.sin(out), 0, Math.cos(out));
            // 바깥쪽으로 넘어지며 조금 비틀린다.
            Turn.around(axis, -tilt).then(Turn.around(new Vec3(0, 1, 0), (random(dice + 6) - 0.5) * 1.4 * fallen)).write(chunk);
            chunk.position[0] = (float) (Math.cos(out) * far);
            chunk.position[1] = (float) (height * (0.3 + 0.7 * left) - y);
            chunk.position[2] = (float) (Math.sin(out) * far);
            chunk.scale[0] = chunk.scale[1] = chunk.scale[2] = (float) left;
        }
        PoseStack pose = painter.poseAt(Vec3.ZERO);
        pose.mulPose(Vector3f.YP.rotation((float) (seed * 1.9)));
        pose.scale(0.5F, 0.5F, 0.5F);
        Painter.solid();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Models.render("stalactite_broken", pose, buffers, painter.lightAt(new Vec3(0, 8, 0)));
        buffers.endBatch();
        Painter.setUp();
    }

    private static double smooth(double k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
