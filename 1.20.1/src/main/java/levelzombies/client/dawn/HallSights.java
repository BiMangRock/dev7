package levelzombies.client.dawn;

import levelzombies.client.mob.BoneModel;
import levelzombies.net.Vision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static levelzombies.client.dawn.Brush.CREAM;
import static levelzombies.client.dawn.Brush.GLASS;
import static levelzombies.client.dawn.Brush.GOLD;
import static levelzombies.client.dawn.Brush.LIGHT;
import static levelzombies.client.dawn.Brush.RUBY;
import static levelzombies.client.dawn.Brush.WHITE;
import static levelzombies.client.dawn.Brush.hash;
import static levelzombies.client.dawn.Brush.lin;
import static levelzombies.client.dawn.Brush.mix;
import static levelzombies.client.dawn.Brush.ramp;

/** 성당과 신도의 빛: 깨지는 유물, 고해소, 버프, 집결, 방어구를 내려놓는 천칭 */
final class HallSights {
    private static final int HOLY = 0xFF9A2C;
    private static final int[] BUFFS = {0x4FD86A, 0xFFC83C, 0x34D0F0, 0xA25CF0};
    private static final String[][] ICONS = {
            {"..xxx..", "..xxx..", "xxxxxxx", "xxxxxxx", "xxxxxxx", "..xxx..", "..xxx.."},
            {"xxxxxxx", "xooxoox", "xooxoox", "xxxxxxx", "xooxoox", ".xoxox.", "..xxx.."},
            {"x..x...", "xx.xx..", ".xx.xx.", "..xx.xx", ".xx.xx.", "xx.xx..", "x..x..."},
            {"xx...xx", "xxx.xxx", ".xxxxx.", "..xxx..", ".xxxxx.", "xxx.xxx", "xx...xx"}};
    private static final String[] HOLY_ICON = {"...x...", "..xx...", ".xxx.x.", ".xxxxxx", "xxoooxx", "xxoooxx", ".xxxxx."};
    private static final String[] DROP = {"...x...", "...x...", "..xxx..", ".xxxxx.", ".xoxxx.", ".xxxxx.", "..xxx.."};

    private HallSights() {
    }

    private static Entity find(int id) {
        return Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(id);
    }

    private static Vec3 place(Entity entity) {
        return entity.getPosition(Minecraft.getInstance().getFrameTime());
    }

    /** 신의 심장이 깨지며 빛이 하늘로 솟는다. */
    static final class Relic extends Sight {
        Relic(Vision vision) {
            super(vision, 3, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = 1 - lin(0.4, 2.4, u);
            b.burst(0, 36, 0, u, RUBY, 90, 70, 1.4, 4.4, 1);
            b.burst(0, 24, 0, u, LIGHT, 60, 40, 1.1, 3.4, 5);
            b.beam(0, 0, 14 * k, 420, 0xFF4060, 1.3 * k);
            b.glow(0, 40, 0, 260, 0xFF5A60, 1.4 * k);
            b.ring(0, 0, u, 200, RUBY, 70, 1.2, 4);
        }
    }

    /** 신도가 고해소로 들어가 문이 닫힌다. */
    static final class Saved extends Sight {
        Saved(Vision vision) {
            super(vision, 3.4, false);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0.5, 1.1, u) * (1 - ramp(2.2, 3.2, u));
            Vec3 front = vision.places().isEmpty() ? Vec3.ZERO : vision.places().get(0).scale(22);
            b.beam(0, 0, 26 * k, 420, CREAM, k);
            b.glow(front.add(0, 34, 0), 130 * k, GOLD, k);
            b.ring(front.x, front.z, u - 0.6, 60, LIGHT, 40, 0.9, 3.2);
            b.falling(0, 0, u - 0.5, 14, 50, 110, start, 2.8);
        }
    }

    /** 거는 신도에게서 빛기둥이 서고 받는 이에게 빛구슬이 흘러간다. 받는 이의 머리 위에는 무슨 힘인지 뜬다. */
    static final class Buff extends Sight {
        Buff(Vision vision) {
            super(vision, 2.2, false);
        }

        @Override
        void draw(Brush b, double u) {
            int kind = (int) vision.number() % BUFFS.length, color = BUFFS[kind];
            double k = ramp(0, 0.2, u) * (1 - ramp(1.7, 2.2, u));
            Vec3 from = subject(b);
            b.beam(from.x, from.z, 8 * k, 130, color, 1.2 * k, from.y, b.clock);
            b.sigil(from.x, from.z, 16 * k, color, 1.2, b.clock, from.y + 0.6);
            for (Vec3 id : vision.places()) {
                Entity entity = find((int) id.x);
                if (entity == null) continue;
                Vec3 to = b.local(place(entity));
                double tall = entity.getBbHeight() * 16, arch = 18 + from.distanceTo(to) * 0.12;
                Vec3 a = from.add(0, 24, 0), z = to.add(0, tall * 0.55, 0);
                for (int i = 0; i < 14; i++) {
                    double q = (u * 1.1 + i / 14.0) % 1;
                    if (q > u * 1.6) continue;
                    Vec3 at = a.add(z.subtract(a).scale(q)).add(0, Math.sin(q * Math.PI) * arch, 0);
                    b.bit(at, 2.6 * k, i % 3 == 0 ? WHITE : color, q * 8);
                    b.glow(at, 13, color, 0.7 * k);
                }
                double shown = ramp(0.45, 0.7, u) * (1 - ramp(1.8, 2.2, u));
                b.icon(to.add(0, tall + 15 + 3 * ramp(0.45, 0.8, u), 0), ICONS[kind], color, 1.7, shown);
                b.sigil(to.x, to.z, 13 * shown, color, 1, -b.clock, to.y + 0.6);
            }
        }
    }

    /** 신도들의 발밑을 잇는 빛 */
    static final class Gather extends Sight {
        Gather(Vision vision) {
            super(vision, 11.2, true);
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0.4, 2.4, u) * (1 - ramp(10.4, 11.1, u));
            for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
                if (!(entity instanceof levelzombies.dawn.Follower follower) || !follower.isAlive() || entity.position().distanceTo(vision.origin()) > 24) continue;
                Vec3 at = b.local(place(entity));
                b.sigil(at.x, at.z, 18 * k, HOLY, 1.3 * k, b.clock * 1.4, at.y + 0.7);
                b.beam(at.x, at.z, 9 * k, 46, HOLY, 0.7 * k, at.y, b.clock);
                b.dome(at.add(0, 16, 0), 17 * k, GOLD, 0.55 * k);
                for (int i = 0; i < 5; i++) {
                    double q = (b.clock * 0.9 + hash(i + entity.getId())) % 1, a = i * 1.257 + b.clock;
                    b.bit(at.x + Math.sin(a) * 13, at.y + q * 40, at.z + Math.cos(a) * 13, 2.4 * k * Math.sin(q * Math.PI), LIGHT[i % 4], q * 6);
                }
            }
        }
    }

    /** 몸에 묻은 신성함 */
    static final class Holy extends Sight {
        Holy(Vision vision) {
            super(vision, 0.7, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 at = subject(b);
            double k = 1 - lin(0.4, 0.7, u);
            b.sigil(at.x, at.z, 14, HOLY, k, b.clock * 2, at.y + 0.7);
            if (isMine()) return;
            b.glow(at.add(0, 16, 0), 60, HOLY, 0.8 * k);
            b.icon(at.add(0, 46, 0), HOLY_ICON, HOLY, 1.7, k);
        }
    }

    static final class Bleed extends Sight {
        private static final int RED = 0xE83048;

        Bleed(Vision vision) {
            super(vision, 1.6, false);
        }

        @Override
        void draw(Brush b, double u) {
            Vec3 at = subject(b);
            double k = 1 - lin(1, 1.6, u);
            b.burst(at.x, at.y + 16, at.z, u, new int[]{RED, 0xFF7080, RED}, 16, 6 + 4 * (int) vision.number(), 0.6, 1.8, start);
            if (isMine()) return;
            int count = (int) vision.number();
            for (int i = 0; i < count; i++) b.icon(at.add((i - (count - 1) / 2.0) * 10, 46, 0), DROP, RED, 1.2, k);
        }
    }

    /** 하늘에서 내려오는 천칭과, 방어구를 올려놓는 받침대 넷 */
    static final class Hubris extends Sight {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        private static final double CHOSEN = 11.6;
        private int laid;
        private double laidAt = -9;

        Hubris(Vision vision) {
            super(vision, 25.6, true);
        }

        void lay(double u) {
            laid++;
            laidAt = u;
        }

        @Override
        void draw(Brush b, double u) {
            double k = ramp(0.4, 1.8, u) * (1 - ramp(CHOSEN + 0.2, CHOSEN + 1.6, u)), down = 60 + 260 * (1 - ramp(0.4, 1.9, u)) + 260 * ramp(CHOSEN + 0.2, CHOSEN + 1.8, u);
            // 내려놓을 때마다 반대쪽으로 출렁이며 가벼워진다.
            double t = Math.max(0, u - Math.max(1.9, laidAt)), tilt = 20 - 11 * laid + 9 * Math.exp(-1.4 * t) * Math.cos(5 * t);
            BoneModel scales = Brush.still("dawn_scales");
            scales.bone("beam").rotation[2] = (float) -tilt;
            scales.bone("pan_r").rotation[2] = (float) tilt;
            scales.bone("pan_l").rotation[2] = (float) tilt;
            Vec3 middle = new Vec3(0, down, -72);
            b.model("dawn_scales", middle, 0, 0, 1.1 * k);
            b.glow(middle.add(0, 60, 0), 200 * k, GOLD, 0.7 * k);
            b.beam(middle.x, middle.z, 30 * k, 420, GOLD, 0.35 * k);
            LocalPlayer me = Minecraft.getInstance().player;
            for (int i = 0; i < Math.min(4, vision.places().size()); i++) {
                Vec3 pad = b.local(vision.places().get(i));
                double on = ramp(1 + i * 0.15, 1.8 + i * 0.15, u) * (1 - ramp(CHOSEN, CHOSEN + 0.5, u));
                if (on <= 0) continue;
                ItemStack worn = me == null ? ItemStack.EMPTY : me.getItemBySlot(SLOTS[i]);
                b.sigil(pad.x, pad.z, 14 * on, worn.isEmpty() ? CREAM : GOLD, worn.isEmpty() ? 0.5 : 1.3, b.clock * 0.6, pad.y + 0.7);
                b.beam(pad.x, pad.z, 13 * on, 26, worn.isEmpty() ? CREAM : GOLD, worn.isEmpty() ? 0.25 : 0.8, pad.y, b.clock);
                b.item(worn, pad.add(0, 20 + 2 * Math.sin(b.clock * 2 + i), 0), b.clock * 50, 0.9 * on);
            }
            for (int i = 0; i < 24; i++) {
                double q = (b.clock * 0.3 + hash(i)) % 1, a = i * 2.4, r = 20 + 90 * hash(i * 3);
                b.bit(middle.x + Math.sin(a) * r, q * 160, middle.z + Math.cos(a) * r, 2.4 * k * Math.sin(q * Math.PI), LIGHT[i % 4], q * 5);
            }
        }
    }

    /** 내려놓은 방어구가 빛이 되어 천칭으로 올라간다. */
    static final class Laid extends Sight {
        Laid(Vision vision) {
            super(vision, 1.4, false);
        }

        @Override
        void draw(Brush b, double u) {
            double q = lin(0, 0.9, u), k = 1 - lin(0.8, 1.4, u);
            Vec3 at = new Vec3(0, mix(16, 130, q * q), 0);
            b.glow(at, 60 * k, GOLD, 1.2 * k);
            b.ray(new Vec3(0, 4, 0), at, 4, CREAM, 0.9 * k);
            b.ring(0, 0, u, 36, LIGHT, 28, 0.8, 3);
            b.burst(0, 14, 0, u, GLASS, 24, 14, 0.8, 2.4, start);
        }
    }
}
