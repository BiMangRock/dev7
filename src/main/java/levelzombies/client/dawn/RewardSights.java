package levelzombies.client.dawn;

import levelzombies.client.mob.Baked;
import levelzombies.client.mob.BoneModel;
import levelzombies.net.Vision;
import levelzombies.reward.DawnRelic;
import levelzombies.reward.DawnWings;
import levelzombies.reward.Powers;
import levelzombies.reward.Rewards;
import levelzombies.reward.SixCandles;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

import static levelzombies.client.dawn.Brush.CREAM;
import static levelzombies.client.dawn.Brush.GOLD;
import static levelzombies.client.dawn.Brush.LIGHT;
import static levelzombies.client.dawn.Brush.RUBY;
import static levelzombies.client.dawn.Brush.WHITE;
import static levelzombies.client.dawn.Brush.hash;
import static levelzombies.client.dawn.Brush.lin;
import static levelzombies.client.dawn.Brush.mix;
import static levelzombies.client.dawn.Brush.ramp;

/** 여명의 유물이 내는 빛. 강화가 아무리 높아도 넓이는 그대로 보여 주고 조각의 수에만 끝을 둔다. */
final class RewardSights {
    private static final int[] RED = {0xFFD8A8, 0xFF8050, 0xF03020, 0xA81420};
    private static final int ASH = 0x6C5878;
    /** 신도마다의 빛깔 셋 */
    private static final int[][] FLOCK = {{0x2C9C4C, 0x58D868, 0xA8FFA0}, {0xD84C88, 0xFF88B4, 0xFFC0D8}, {0xE08C18, 0xFFC038, 0xFFE88C},
            {0x2C6CD0, 0x58A4FF, 0xA4D8FF}, {0x7440C8, 0xA87CF8, 0xD4B8FF}, {0xB81C2C, 0xF04848, 0xFF9C84}};
    private static final String[] HEART = {".xx.xx.", "xoxxxxx", "xxxxxxx", ".xxxxx.", "..xxx..", "...x...", "......."};
    /** 그리는 프리즘의 끝 */
    private static final int MOST_PRISMS = 60;
    private static final int MOST_SPLITS = 40;
    private static final int MOST_ORBIT = 40;

    private RewardSights() {
    }

    private static Vec3 extra(Vision vision, int index) {
        return vision.places().size() > index ? vision.places().get(index) : Vec3.ZERO;
    }

    /** 그 몸이 바라보는 쪽(라디안). sin이 X, cos가 Z다. */
    private static double facing(Vision vision) {
        Entity entity = Minecraft.getInstance().level.getEntity(vision.subject());
        return entity instanceof LivingEntity living ? Math.toRadians(-living.getYRot()) : 0;
    }

    /** 하늘에서 내려와 w가 0일 때 바닥에 꽂혀 깨지는 프리즘 */
    private static void falling(Brush b, double x, double z, double w, double size, int seed, boolean few) {
        double before = 1.1;
        if (w < -before || w > 0.9) return;
        int color = RUBY[Math.floorMod(seed, RUBY.length)];
        if (w < 0) {
            double grown = ramp(-before, -before + 0.35, w), fall = w > -0.28 ? Math.pow((w + 0.28) / 0.28, 2) : 0, y = mix(105, 0, fall);
            if (few) b.shard(x, y, z, 10 * size * grown, 60 * size * grown, color, 0.9);
            else b.gem(new Vec3(x, y, z), size * grown, seed + b.clock * (fall > 0 ? 6 : 1.6), 1);
            b.glow(x, y + 36 * size, z, 62 * size * grown, color, 0.5);
            if (fall > 0) b.ray(new Vec3(x, y + 50 * size, z), new Vec3(x, y + 130 * size, z), 5 * size, color, 0.8 * fall);
            return;
        }
        b.burst(x, 10 * size, z, w, RUBY, 34 * size, few ? 5 : 14, 0.8, 4.4 * size, seed);
        b.glow(x, 10 * size, z, 90 * size, 0xFFB080, 0.9 * (1 - lin(0, 0.45, w)));
    }

    // ---- 늘 보이는 것 ----

    static boolean shines(Entity entity) {
        if (entity instanceof ItemEntity item) return item.getItem().getItem() instanceof DawnRelic || item.getItem().is(Rewards.SHARD.get());
        if (!(entity instanceof Player player) || player.isInvisible() || player.isSpectator()) return false;
        // 1인칭에서는 눈앞을 가린다.
        if (player == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) return false;
        return upgrade(player) >= 5;
    }

    /** 날개를 멨거나 촛대를 들었으면 그 강화 수 */
    private static int upgrade(Player player) {
        ItemStack wings = DawnWings.worn(player);
        if (!wings.isEmpty()) return DawnRelic.level(wings);
        for (ItemStack stack : player.getHandSlots()) if (stack.getItem() instanceof SixCandles) return DawnRelic.level(stack);
        return 0;
    }

    static void draw(Brush b, Entity entity, float partial) {
        if (entity instanceof Player player) {
            orbit(b, upgrade(player));
            return;
        }
        boolean relic = ((ItemEntity) entity).getItem().getItem() instanceof DawnRelic;
        double pulse = 1 + 0.08 * Math.sin(b.clock * 2.4 + entity.getId());
        int color = RUBY[entity.getId() % RUBY.length];
        b.glow(0, 6, 0, (relic ? 46 : 26) * pulse, color, 0.8);
        if (relic) {
            b.beam(0, 0, 4 * pulse, 240, CREAM, 0.7);
            b.sigil(0, 0, 14 * pulse, GOLD, 0.8, b.clock * 0.4);
        }
    }

    /** 5강마다 하나씩 느는 작은 프리즘이 둘레를 돈다. */
    private static void orbit(Brush b, int upgrade) {
        int count = Math.min(MOST_ORBIT, upgrade / 5);
        for (int i = 0; i < count; i++) {
            int row = i / 12;
            double a = (double) i / count * Mth.TWO_PI + b.clock * Math.PI / 4, r = 24 + row * 6;
            b.gem(new Vec3(Math.sin(a) * r, 16 + 6 * Math.sin(a * 2 + row) + row * 5, Math.cos(a) * r), 0.13, -a, 1);
        }
    }

    // ---- 여명의 날개 ----

    static final class WingGust extends Sight {
        private static final double HIT = 0.8;
        private final double way;
        private final int saved;

        WingGust(Vision vision) {
            super(vision, 1.8, false);
            way = facing(vision);
            saved = (int) extra(vision, 0).x;
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 at = boss(b);
            double w = u - HIT, far = 18 + vision.number() * 16 * 1.15;
            if (w < 0) {
                if (isMine()) return;
                for (int i = 0; i < 22; i++) {
                    double q = lin(0, HIT, u), a = hash(i) * 6.28, r = 40 * (1 - (q + hash(i * 3)) % 1);
                    b.bit(at.add(Math.sin(a) * r, 18 + Math.cos(a) * r * 0.6, 0), 1.4 * q, LIGHT[i % 3], b.clock * 4);
                }
                return;
            }
            double k = lin(0, 0.9, w), e = 1 - (1 - k) * (1 - k);
            for (int j = 0; j < 3; j++) b.sweep(at.add(0, 12 + j * 7, 0), way, Math.max(8, far * e - j * 9), 0.95, (4 + saved * 0.6) * (1 - k), LIGHT[j], 1.4 * (1 - k));
            for (int i = 0; i < 12 + saved * 6; i++) {
                double a = way + (hash(i) - 0.5) * 1.9, r = (20 + far * hash(i * 3)) * e + 8;
                b.plume(at.x + Math.sin(a) * r, at.y + 8 + 30 * hash(i * 5) - 8 * k, at.z + Math.cos(a) * r, 0.9 * (1 - k * k), 1.57, a, i, hash(i * 7) < saved / 5.0 ? WHITE : ASH);
            }
        }
    }

    static final class WingSlam extends Sight {
        private final double wide;
        private final int prisms;
        private final int saved;
        private final double hang;
        private final double hit;

        WingSlam(Vision vision) {
            super(vision, extra(vision, 1).x + extra(vision, 1).y + extra(vision, 1).z + 2.2, false);
            wide = vision.number() * 16;
            saved = (int) extra(vision, 0).x;
            prisms = (int) extra(vision, 0).z;
            hang = extra(vision, 1).x + extra(vision, 1).y;
            hit = hang + extra(vision, 1).z;
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - hit;
            b.sigil(0, 0, wide * ramp(0.2, 0.8, u), GOLD, w < 0 ? 0.9 : 1.4 * (1 - lin(0.6, 1.8, w)), b.clock * 0.4);
            int shown = Math.min(MOST_PRISMS, prisms);
            for (int i = 0; i < shown; i++) {
                Vec3 place = DawnWings.Slam.prism(i, shown, vision.number()).scale(16);
                falling(b, place.x, place.z, u - hang + (i % 6) * 0.05, 0.46, i, shown > 24);
            }
            if (w < 0) {
                Vec3 body = boss(b);
                if (!isMine()) for (int i = 0; i < 12; i++) {
                    double q = (u * 0.8 + hash(i)) % 1, a = i * 2.4;
                    b.plume(body.x + Math.sin(a) * (10 + 22 * q), body.y + 20 - 22 * q, body.z + Math.cos(a) * (10 + 22 * q), 0.8 * (1 - q), q * 3 + i, i, i, hash(i * 7) < saved / 5.0 ? WHITE : ASH);
                }
                if (u > hang) b.ray(body.add(0, 70, 0), body.add(0, 14, 0), 10, CREAM, 1);
                return;
            }
            b.ring(0, 0, w, wide * 1.2, LIGHT, 70, 0.9, 4);
            b.ring(0, 0, w - 0.1, wide * 0.9, RUBY, 50, 0.8, 3);
            b.burst(0, 4, 0, w, LIGHT, 40, 40, 0.9, 3.4, start);
            b.glow(0, 14, 0, 190, CREAM, 1.2 * (1 - lin(0, 0.35, w)));
            b.falling(0, 0, w, 8 + saved * 3, wide, 50, start, 2);
        }
    }

    // ---- 여섯 촛불 ----

    /** 신도가 빛에서 나타난다. */
    static final class Called extends Sight {
        Called(Vision vision) {
            super(vision, 1.2, false);
        }

        @Override
        void draw(Brush b, double u) {
            int[] colors = FLOCK[(int) vision.number() % FLOCK.length];
            double k = ramp(0, 0.2, u) * (1 - ramp(0.6, 1.2, u));
            b.beam(0, 0, 11 * k, 150, colors[1], 1.2 * k);
            b.sigil(0, 0, 18 * ramp(0, 0.4, u), colors[1], 1.2 * (1 - ramp(0.7, 1.2, u)), b.clock);
            for (int i = 0; i < 14; i++) {
                double q = (u * 0.9 + hash(i)) % 1, a = i * 2.4 + b.clock;
                b.bit(Math.sin(a) * 11, 2 + q * 40, Math.cos(a) * 11, 1.6 * k * (1 - q), colors[i % 3], b.clock * 3 + i);
            }
        }
    }

    /** 신도가 도울 때마다 주인에게 흘러가는 빛 */
    static final class Aid extends Sight {
        Aid(Vision vision) {
            super(vision, 1.4, false);
        }

        @Override
        void draw(Brush b, double u) {
            int kind = (int) vision.number() % FLOCK.length;
            int[] colors = FLOCK[kind];
            Vec3 from = boss(b).add(0, 22, 0), to = subject(b).add(0, 18, 0);
            double k = ramp(0, 0.15, u) * (1 - ramp(0.9, 1.4, u));
            // 순교자는 상처를 가져가므로 거꾸로 흐른다.
            Vec3 a = kind == 5 ? to : from, z = kind == 5 ? from : to;
            if (kind != 2) for (int i = 0; i < 14; i++) {
                double q = (u * 1.2 + i / 14.0) % 1;
                b.bit(a.add(z.subtract(a).scale(q)).add(0, Math.sin(q * Math.PI) * 10, 0), 1.6 * k, colors[i % 3], q * 8);
            }
            if (!isMine()) b.sigil(to.x, to.z, 16 * k, colors[1], 0.9, -b.clock, to.y - 17.4);
            switch (kind) {
                case 0 -> {
                    if (!isMine()) for (int i = 0; i < 3; i++) b.icon(to.add(Math.sin(i * 2.1) * 13, 10 + 22 * u, Math.cos(i * 2.1) * 13), HEART, 0xF04050, 0.8, k);
                }
                case 1 -> {
                    if (!isMine()) b.dome(to, 26 * ramp(0, 0.4, u), colors[1], 0.9 * k);
                }
                case 2 -> {
                    Vec3 way = from.subtract(to).multiply(1, 0, 1), front = to.add(way.lengthSqr() < 1 ? Vec3.ZERO : way.normalize().scale(22));
                    b.burst(front.x, front.y, front.z, u, colors, 16, 14, 0.6, 2.4, start);
                    b.glow(from, 50, GOLD, k);
                }
                case 3 -> {
                    for (int i = 0; i < 2; i++) b.ring(from.x, from.z, u - i * 0.35, 70, colors, 50, 0.9, 2.4);
                }
                case 4 -> b.beam(to.x, to.z, 13 * k, 110, colors[2], 0.7 * k, to.y - 18, b.clock);
                default -> b.burst(from.x, from.y, from.z, u - 0.25, colors, 20, 20, 0.7, 2.6, start);
            }
        }
    }

    // ---- 붉은 여명의 심장 ----

    /** 심장을 깨우는 동안 붉은 깃털이 모여든다. */
    static final class Waking extends Sight {
        Waking(Vision vision) {
            super(vision, vision.number(), false);
        }

        @Override
        void draw(Brush b, double u) {
            if (isMine()) return;
            Vec3 at = boss(b).add(0, 20, 0);
            double k = ramp(0, life, u);
            b.glow(at, 40 + 130 * k, 0xFF4028, 0.6 + 0.8 * k);
            for (int i = 0; i < 40; i++) {
                double q = (u * 0.9 + hash(i * 3)) % 1, a = i * 2.4 + q * 3, r = 90 * Math.pow(1 - q, 1.3);
                b.plume(at.x + Math.sin(a) * r, at.y + 40 * (hash(i * 5) - 0.4) * (1 - q), at.z + Math.cos(a) * r, 0.9 * Math.sin(q * Math.PI) * k, a, q * 6, i, RED[i % 4]);
            }
            b.sigil(at.x, at.z, 40 * k, 0xFF4028, 1, b.clock * 0.5, at.y - 19);
        }
    }

    /** 변신하는 순간과 풀리는 순간 */
    static final class Risen extends Sight {
        Risen(Vision vision) {
            super(vision, 2, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 at = boss(b);
            boolean ends = vision.number() <= 0;
            if (!ends && extra(vision, 0).x > 5) return;
            double e = 1 - lin(0, 0.8, u), size = ends ? 0.5 : 1;
            if (!isMine()) {
                b.glow(at.add(0, 36, 0), 260 * size * e, 0xFF5030, 1.4 * e);
                b.glow(at.add(0, 36, 0), 130 * size * e, 0xFFF0D0, 1.4 * e);
            }
            b.ring(at.x, at.z, u, 140 * size, RED, 80, 1.2, 5 * size);
            for (int i = 0; i < 40 * size; i++) {
                double a = hash(i * 3) * 6.283, tilt = (hash(i * 5) - 0.3) * 2, q = 1 - Math.exp(-u * 2.2), r = (30 + 80 * hash(i * 7)) * q * size;
                b.plume(at.x + Math.sin(a) * Math.cos(tilt) * r, Math.max(at.y + 1, at.y + 36 + Math.sin(tilt) * r * 0.8 - 8 * u * u), at.z + Math.cos(a) * Math.cos(tilt) * r, 1.2 * (1 - lin(1, 2, u)), u * 3 + i, u * 2 + i, i, RED[i % 4]);
            }
        }
    }

    static final class Beat extends Sight {
        private static final double HIT = 0.6;
        private final double way;

        Beat(Vision vision) {
            super(vision, 1.6, false);
            way = facing(vision);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - HIT;
            if (w < 0) return;
            Vec3 at = boss(b);
            double k = lin(0, 0.9, w), e = 1 - (1 - k) * (1 - k), far = 24 + vision.number() * 20;
            for (int j = 0; j < 4; j++) b.sweep(at.add(0, 10 + j * 10, 0), way, Math.max(10, far * e - j * 11), 1.05, 7 * (1 - k), RED[j], 1.5 * (1 - k));
            for (int i = 0; i < 50; i++) {
                double a = way + (hash(i) - 0.5) * 2.2, r = (24 + far * hash(i * 3)) * e + 8;
                b.plume(at.x + Math.sin(a) * r, at.y + 8 + 40 * hash(i * 5) - 8 * k, at.z + Math.cos(a) * r, 1.2 * (1 - k * k), 1.57, a, i, RED[i % 4]);
            }
            b.ring(at.x, at.z, w, far, RED, 70, 0.8, 3.4);
        }
    }

    /** 네모난 자리에 앞줄부터 꽂히는 프리즘 */
    static final class Rain extends Sight {
        private static final double FALL = 0.9;
        private final double wide;
        private final int rows;
        private final double way;
        private final double warn;

        Rain(Vision vision) {
            super(vision, extra(vision, 0).z + FALL + 1, false);
            wide = vision.number() * 16;
            rows = Math.max(1, (int) extra(vision, 0).x);
            way = Math.toRadians(-extra(vision, 0).y);
            warn = extra(vision, 0).z;
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 front = new Vec3(Math.sin(way), 0, Math.cos(way)), side = new Vec3(-front.z, 0, front.x);
            double k = ramp(0, 0.3, u) * (1 - ramp(warn + FALL, warn + FALL + 0.6, u)), half = wide / 2, each = wide / rows, size = 0.5 * Math.min(2.4, each / 24);
            Vec3 lift = new Vec3(0, 1.2, 0);
            for (int s = -1; s <= 1; s += 2) {
                b.ray(lift.add(side.scale(half * s)).subtract(front.scale(half * k)), lift.add(side.scale(half * s)).add(front.scale(half * k)), 2.4, RED[1], 1.4 * k);
                b.ray(lift.add(front.scale(half * s)).subtract(side.scale(half * k)), lift.add(front.scale(half * s)).add(side.scale(half * k)), 2.4, RED[1], 1.4 * k);
            }
            b.lane(0, 0, way, wide * k, 0, wide, RED[2], 0.35 * k);
            for (int row = 0; row < rows; row++) {
                double w = u - warn - FALL * row / rows;
                for (int i = 0; i < rows; i++) {
                    Vec3 at = front.scale((row + 0.5) * each - half).add(side.scale((i + 0.5) * each - half));
                    falling(b, at.x, at.z, w - 0.05 * hash(i * 7 + row), size, i * 5 + row * 3, rows > 5);
                }
            }
        }
    }

    /** 프리즘이 깨지며 남긴 색유리 장판. 10강, 20강, 30강에 모습이 더해진다. */
    static final class Rose extends Sight {
        private final double wide;
        private final int upgrade;
        private final double warn;
        private final double last;

        Rose(Vision vision) {
            super(vision, extra(vision, 0).y + extra(vision, 0).z + 0.8, false);
            wide = vision.number() * 16;
            upgrade = (int) extra(vision, 0).x;
            warn = extra(vision, 0).y;
            last = extra(vision, 0).z;
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - warn, out = 1 - ramp(last - 0.5, last, w), k = ramp(0, 0.35, w) * out, big = Math.min(4, Math.max(1, wide / 60));
            falling(b, 0, 0, w, 1.25, 2, false);
            if (w < 0) {
                b.sigil(0, 0, Math.min(wide, 48) * ramp(0, 0.4, u), RED[1], 1, b.clock);
                return;
            }
            b.rose(0, 0, wide * k, b.clock * 0.12, 0.9 * out);
            for (int i = 0; i < Math.min(120, 40 + wide * 0.4); i++) {
                double q = (b.clock * (0.5 + 0.4 * hash(i)) + hash(i * 3)) % 1, a = i * 2.4, r = wide * k * Math.sqrt(hash(i * 5));
                b.bit(Math.sin(a) * r, 2 + 26 * q, Math.cos(a) * r, 1.8 * Math.sin(q * Math.PI) * k, RUBY[i % 6], b.clock * 3 + i);
            }
            b.ring(0, 0, w, wide * 1.2, RED, 70, 0.8, 3.4 * Math.sqrt(big));
            if (upgrade >= 10) rim(b, wide * k, big, out);
            if (upgrade >= 20) for (int i = 0; i < 3; i++) small(b, i, w, big, out);
            int splits = Math.min(MOST_SPLITS, Powers.Heart.splits(upgrade));
            for (int i = 0; i < splits; i++) {
                double a = (double) i / splits * Mth.TWO_PI + 0.3;
                falling(b, Math.sin(a) * wide * 0.62, Math.cos(a) * wide * 0.62, w - 0.95, 0.5 * Math.pow(big, 0.6), i, splits > 12);
            }
        }

        /** 무지갯빛 테두리 */
        private void rim(Brush b, double radius, double big, double out) {
            for (int i = 0; i < 48; i++) {
                double a = i / 48.0 * Mth.TWO_PI + b.clock * 0.5, z = a + Mth.TWO_PI / 48;
                int color = Color.HSBtoRGB(i / 48F, 0.8F, 1) & 0xFFFFFF;
                b.ray(new Vec3(Math.sin(a) * radius, 3, Math.cos(a) * radius), new Vec3(Math.sin(z) * radius, 3, Math.cos(z) * radius), 3.4 * big, color, 1.5 * out);
                double q = (b.clock + hash(i)) % 1;
                if (i % 3 == 0) b.bit(Math.sin(a) * radius, 3 + 24 * q, Math.cos(a) * radius, 2 * big * (1 - q) * out, RUBY[i / 3 % 6], b.clock * 3 + i);
            }
        }

        /** 겹쳐 놓이는 작은 장판과 겹친 자리에서 터지는 빛 */
        private void small(Brush b, int i, double w, double big, double out) {
            double a = i * 2.094 + 0.5, x = Math.sin(a) * wide * 0.8, z = Math.cos(a) * wide * 0.8;
            b.rose(x, z, wide * 0.5 * ramp(0.5 + i * 0.15, 0.85 + i * 0.15, w), -b.clock * 0.3 + i, 0.9 * out);
            double from = 1.1 + i * 0.25;
            if (w < from || w > last) return;
            double q = (w - from) % 1.1, X = x * 0.72, Z = z * 0.72;
            b.beam(X, Z, 7 * big * (1 - q), 150, RUBY[i * 2], 1.2 * (1 - q));
            b.ring(X, Z, q, wide * 0.4, RUBY, 26, 0.8, 2.4 * Math.sqrt(big));
        }
    }

    // ---- 금 간 제단의 검 ----

    /** 검을 꽂고 빛을 모았다가 원의 끝까지 터진다. */
    static final class Rapture extends Sight {
        private final double wide;
        private final double cast;
        private final String sword;

        Rapture(Vision vision) {
            super(vision, extra(vision, 0).y + 2.8, true);
            wide = vision.number() * 16;
            cast = extra(vision, 0).y;
            sword = "cracked_sword_" + Powers.look((int) extra(vision, 0).x);
        }

        @Override
        void draw(Brush b, double u) {
            double w = u - cast, out = 1 - ramp(1.7, 2.6, w), charge = lin(0.6, cast, u), high = 92;
            // 꽂힌 검은 쓰는 사람 바로 앞에 선다.
            Vec3 front = new Vec3(Math.sin(facing(vision)), 0, Math.cos(facing(vision))).scale(13);
            BoneModel model = Brush.still(sword);
            model.play("idle", (float) b.clock, true, 1);
            b.model(sword, front.add(0, 33, 0), Math.toDegrees(facing(vision)), 180, 0.5 * ramp(0, 0.3, u) * out);
            b.sigil(0, 0, wide * ramp(0.2, 1.8, u), 0xFF4028, 1.2 * out, b.clock * 0.3);
            if (w < 0) {
                b.glow(0, high, 0, 30 + 120 * charge, 0xFF4028, 0.7 + 0.7 * charge);
                b.glow(0, high, 0, 14 + 60 * charge, 0xFFF0D0, 1.4 * charge);
                b.ray(front.add(0, 40, 0), new Vec3(0, high, 0), 2 + 5 * charge, 0xFF6040, charge);
                for (int i = 0; i < 40; i++) {
                    double q = (u * 0.7 + hash(i)) % 1, a = i * 2.4 + q * 2, r = 110 * (1 - q);
                    b.plume(Math.sin(a) * r, mix(4, high, q), Math.cos(a) * r, 1.1 * Math.sin(q * Math.PI) * charge, a, q * 5, i, RED[i % 4]);
                }
                return;
            }
            double k = 1 - Math.pow(1 - lin(0, 0.9, w), 2), r = wide * k, big = Math.min(5, Math.max(1, wide / 96)), tall = Math.max(420, wide * 1.6);
            b.beam(0, 0, r, tall, 0xFF5030, 1.6 * out);
            b.beam(0, 0, r * 0.4, tall, 0xFFE0B0, 1.6 * (1 - lin(0.8, 1.7, w)));
            b.sigil(0, 0, r, RED[0], 1.6 * out, -b.clock);
            for (int i = 0; i < 90; i++) {
                double a = i / 90.0 * Mth.TWO_PI;
                b.bit(Math.sin(a) * r, 2 + 6 * hash(i * 3), Math.cos(a) * r, 6 * Math.pow(big, 0.8) * out, RED[i % 4], w * 6 + i);
            }
            b.burst(0, 5, 0, w, RED, wide, 70, 1.3, 4.5 * Math.pow(big, 0.8), start);
            b.glow(0, 40, 0, 400, 0xFFF0D0, 2 * (1 - lin(0, 0.5, w)));
        }
    }

    // ---- 모루와 조각 ----

    /** 모루 위에 뜬 유물로 재료가 빨려 들어가고, 망치가 내려치면 강해진다. */
    static final class Forge extends Sight {
        private static final double HIT = 2.2;

        Forge(Vision vision) {
            super(vision, 3.7, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 what = extra(vision, 0);
            double w = u - HIT, k = ramp(0, 0.3, u) * (1 - ramp(3.3, 3.7, u)), swell = 1 + 0.25 * Math.sin(Math.PI * lin(0, 0.6, w));
            int kind = (int) what.x, look = Powers.look((int) what.z + (w > 0 ? 1 : 0)), count = (int) vision.number();
            String name = kind == 0 ? "dawn_wings_" + (int) what.y : kind == 1 ? "six_candles" : (kind == 2 ? "red_heart_" : "cracked_sword_") + look;
            if (kind >= 4) name = kind == 4 ? "grove/staff_spring" : kind == 5 ? "grove/staff_wilt" : "grove/hammer";
            BoneModel model = Brush.still(name);
            if (kind == 6) Baked.showStage(model, (int) what.z + (w > 0 ? 2 : 1));
            model.play(kind == 0 ? "spread" : "idle", (float) b.clock, true, 1);
            double up = kind == 0 ? 18 : kind == 1 ? 34 : kind == 2 ? 32 : kind == 3 ? 30 : 36;
            b.model(name, new Vec3(0, up + Math.sin(b.clock * 2), 0), b.clock * 40, 0, (kind == 0 ? 0.3 : kind == 3 ? 0.32 : kind >= 4 ? 0.13 : 0.4) * k * swell);
            Vec3 middle = new Vec3(0, 38, 0);
            b.glow(middle, 50 + 80 * (w > 0 ? 1 - lin(0, 0.7, w) : 0), 0xFF5030, 0.7 * k);
            b.sigil(0, 0, 24 * k, 0xFF7050, 0.9, b.clock * 0.4, 17);
            int shown = Math.min(8, Math.max(3, count));
            for (int i = 0; i < shown; i++) {
                double in = ramp(1.1 + i * 0.08, 2 + i * 0.02, u), a = (double) i / shown * Mth.TWO_PI + b.clock * 1.1, r = 30 * (1 - in), size = ramp(0, 0.3, u) * (1 - in);
                if (size <= 0.02) continue;
                Vec3 at = new Vec3(Math.sin(a) * r, 34 + 3 * Math.sin(b.clock * 2 + i), Math.cos(a) * r);
                if (count == 0) b.item(new ItemStack(Items.EMERALD), at, b.clock * 120, 0.4 * size);
                else {
                    Brush.still("goddess_shard");
                    b.model("goddess_shard", at.add(0, -6, 0), b.clock * 120, 0, 0.36 * size);
                }
            }
            b.burst(0, 36, 0, w, RUBY, 40, 46, 1.1, 2.6, start);
            b.ring(0, 0, w, 44, RED, 40, 0.9, 2);
        }
    }

    static final class Shattered extends Sight {
        Shattered(Vision vision) {
            super(vision, 1.2, false);
        }

        @Override
        void draw(Brush b, double u) {
            b.burst(0, 6, 0, u, RUBY, 30, 34, 1, 3, start);
            b.glow(0, 6, 0, 90, 0xFF70A0, 1 - lin(0, 0.5, u));
        }
    }
}
