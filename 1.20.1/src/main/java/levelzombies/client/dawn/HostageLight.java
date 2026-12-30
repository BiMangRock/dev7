package levelzombies.client.dawn;

import levelzombies.dawn.Pilgrim;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostage.State;
import levelzombies.mob.Chloris;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static levelzombies.client.dawn.Brush.CREAM;
import static levelzombies.client.dawn.Brush.GOLD;
import static levelzombies.client.dawn.Brush.LIGHT;
import static levelzombies.client.dawn.Brush.WHITE;
import static levelzombies.client.dawn.Brush.clamp;
import static levelzombies.client.dawn.Brush.hash;
import static levelzombies.client.dawn.Brush.lin;
import static levelzombies.client.dawn.Brush.mix;
import static levelzombies.client.dawn.Brush.ramp;
import static levelzombies.client.dawn.Brush.swell;

/** 잡힌 사람들의 빛: 석상의 초록 금, 꽃봉오리의 분홍빛, 치료하는 꽃잎 줄기, 교주에게 닿는 기도 */
final class HostageLight {
    private static final int GREEN = 0xA8F050;
    private static final int STARE = 0xC8FF5A;
    private static final int PINK = 0xFF9CC8;
    private static final int[] STONE = {0x8C8C88, 0xA8A8A0, 0x74746E, 0xC8FF5A};
    private static final int[] PETAL = {0xFF6CAC, 0xFFB8D8, 0xFFE0EC, 0xE84C90};
    private static final int[] HEAL = {0x9CFF8C, 0x5CE07C, 0xFFB8D8};

    private HostageLight() {
    }

    static boolean shines(Entity entity) {
        return entity instanceof Hostage hostage && hostage.state() != State.LEAVING || entity instanceof Pilgrim pilgrim && pilgrim.scene() == Pilgrim.Scene.TALK;
    }

    static void draw(Brush b, Entity entity, float partial) {
        if (entity instanceof Hostage hostage) hostage(b, hostage, hostage.age() + partial, partial);
        else pilgrim(b, (Pilgrim) entity, ((Pilgrim) entity).sceneAge() + partial, partial);
    }

    private static void hostage(Brush b, Hostage hostage, double age, float partial) {
        double clock = b.clock + hostage.getId() % 13;
        Entity boss = hostage.level().getEntity(hostage.bossId());
        State state = hostage.state();
        if (state == State.FREED) {
            freed(b, hostage, age / 20);
            return;
        }
        switch (hostage.captor()) {
            case MEDUSA -> {
                if (state == State.SEIZED) stare(b, boss, age, partial);
                else if (state == State.CRACKING) {
                    double k = age / State.CRACKING.ticks;
                    b.glow(0, 20, 0, 60 + 40 * k, GREEN, 0.25 + 0.45 * k + 0.12 * Math.sin(clock * (4 + 8 * k)));
                } else b.glow(0, 20, 0, 44, GREEN, 0.12 + 0.08 * Math.sin(clock * 3));
            }
            case CHLORIS -> {
                if (state == State.LURE) {
                    double k = ramp(0, 16, age);
                    b.glow(0, 7, 0, 40, PINK, 0.8 * k);
                    for (int i = 0; i < 10; i++) {
                        double w = (clock * 0.5 + hash(i)) % 1, a = i * 2.4 + clock;
                        b.bit(Math.sin(a) * 5 * (1 + w), 6 + 22 * w, Math.cos(a) * 5 * (1 + w), 1.4 * Math.sin(w * Math.PI) * k, PETAL[i % 4], a);
                    }
                } else if (state == State.DOLL) heal(b, hostage, boss, age, clock, partial);
                else if (state != State.WILTED) b.glow(0, 21, 0, 58 + 5 * Math.sin(clock * 2), PINK, state == State.OPENING ? 0.45 * (1 - age / State.OPENING.ticks) : 0.45);
            }
            case DAWN -> {
                if (state == State.SPENT) return;
                if (state == State.FOLLOWING) {
                    b.glow(0, 30, 0, 46, CREAM, 0.35);
                    return;
                }
                boolean praying = state == State.PRAYING;
                b.sigil(0, 0, praying ? 16 : 13, CREAM, praying ? 1 : 0.55, clock * 0.4);
                b.glow(0, 26, 0, 40, CREAM, praying ? 0.6 : 0.25);
                if (praying && boss != null) pray(b, boss, age, clock, partial);
            }
        }
    }

    /** 메두사의 눈에서 뻗은 빛이 발끝부터 머리까지 훑는다. */
    private static void stare(Brush b, Entity boss, double age, float partial) {
        double on = ramp(Hostage.STONE_FROM - 4, Hostage.STONE_FROM, age) * (1 - ramp(Hostage.STONE_TO, Hostage.STONE_TO + 6, age));
        double line = mix(2, 36, lin(Hostage.STONE_FROM, Hostage.STONE_TO, age));
        if (boss != null && on > 0) {
            Vec3 eye = b.local(boss.getEyePosition(partial)), body = new Vec3(0, 22, 0);
            b.ray(eye, body, 5, 0x6CB020, 0.6 * on);
            b.ray(eye, body, 1.8, STARE, 1.3 * on);
            b.glow(eye, 40, STARE, on);
        }
        b.glow(0, line, 0, 54, GREEN, 0.7 * on);
        for (int i = 0; i < 16; i++) {
            double q = (b.clock * 1.4 + hash(i)) % 1, a = i * 2.4;
            b.bit(Math.sin(a) * 8, line + 6 * q, Math.cos(a) * 8, 1.4 * (1 - q) * on, i % 2 == 0 ? STARE : STONE[i % 3], q * 6);
        }
        b.burst(0, 20, 0, (age - Hostage.STONE_TO) / 20, STONE, 24, 26, 1, 2, 5);
    }

    /** 머리의 꽃에서 클로리스에게 흘러가는 꽃잎 */
    private static void heal(Brush b, Hostage hostage, Entity boss, double age, double clock, float partial) {
        b.glow(0, 40, 0, 40, PINK, 0.5);
        double on = ramp(Hostage.HEAL_FROM, Hostage.HEAL_FROM + 12, age);
        if (on <= 0 || !(boss instanceof Chloris chloris) || !Hostage.canHeal(chloris) || chloris.distanceTo(hostage) > Hostage.HEAL_RANGE) return;
        Vec3 from = new Vec3(0, 40, 0), to = b.local(chloris.getPosition(partial)).add(0, 26, 0);
        for (int i = 0; i < 26; i++) {
            double q = (clock * 0.55 + i / 26.0) % 1;
            Vec3 at = from.lerp(to, q).add(Math.sin(q * 9 + i + clock * 2) * 2.2, 16 * Math.sin(q * Math.PI) + Math.cos(q * 11 + i) * 1.6, Math.cos(i) * 1.6);
            b.bit(at, 2.2 * Math.sqrt(Math.sin(q * Math.PI)) * on, HEAL[i % 3], clock * 3 + i);
        }
        b.glow(to, 44, 0x8CFF9C, 0.4 * on);
    }

    /** 머리 위에서 교주에게 이어지는 빛줄기 */
    private static void pray(Brush b, Entity boss, double age, double clock, float partial) {
        double on = ramp(0, 24, age), wide = 1 + 0.8 * age / State.PRAYING.ticks;
        Vec3 from = new Vec3(0, 28, 0), to = b.local(boss.getPosition(partial)).add(0, boss.getBbHeight() * 11, 0), end = from.lerp(to, on);
        b.ray(from, end, 3.4 * wide, GOLD, 0.7);
        b.ray(from, end, 1.3 * wide, WHITE, 1.1);
        b.glow(end, 40 * wide, GOLD, 0.7 * on);
        for (int i = 0; i < 12; i++) {
            double q = (clock * 0.5 + i / 12.0) % 1 * on, a = i * 2.4 + clock * 3;
            b.bit(from.lerp(to, q).add(Math.sin(a) * 2.4, Math.cos(a) * 2.4, 0), 1.6, LIGHT[i % 4], a);
        }
    }

    private static void freed(Brush b, Hostage hostage, double u) {
        double flash = 1 - lin(0, 0.5, u);
        switch (hostage.captor()) {
            case MEDUSA -> {
                b.glow(0, 20, 0, 90, GREEN, 0.9 * flash);
                b.burst(0, 20, 0, u, STONE, 40, 60, 1.1, 3.2, 3);
                b.ring(0, 0, u, 34, STONE, 40, 0.8, 2.4);
            }
            case CHLORIS -> {
                b.glow(0, 40, 0, 90, 0xFFB8D8, 0.9 * flash);
                b.burst(0, 40, 0, u, PETAL, 34, 60, 1.6, 2.8, 2);
            }
            case DAWN -> {
                b.glow(0, 28, 0, 90, CREAM, 0.9 * flash);
                b.burst(0, 26, 0, u, LIGHT, 32, 46, 1, 2.6, 3);
            }
        }
        // 어지러운 머리 위를 도는 별
        if (u < 1.6) for (int i = 0; i < 3; i++) {
            double a = u * 4 + i * 2.1;
            b.bit(Math.sin(a) * 7, 36, Math.cos(a) * 7, 1.6, CREAM, a);
        }
    }

    /** 신자가 두 손에 담아 내미는 빛 */
    private static void pilgrim(Brush b, Pilgrim pilgrim, double age, float partial) {
        double on = ramp(Pilgrim.LIGHT_FROM, Pilgrim.LIGHT_FROM + 16, age) * (1 - ramp(Pilgrim.HOODED_AT, Pilgrim.HOODED_AT + 12, age));
        Entity partner = pilgrim.partner();
        if (partner == null) return;
        Vec3 there = b.local(partner.getPosition(partial)), hands = there.scale(0.42).add(0, 23, 0);
        if (on > 0) {
            b.glow(hands, 52 * on, CREAM, 0.9);
            b.bit(hands, 3.2 * on, 0xFFF6D0, b.clock * 2);
            for (int i = 0; i < 18; i++) {
                double q = (b.clock * 0.7 + i / 18.0) % 1, a = i * 2.4 + b.clock * 2;
                b.bit(hands.add(Math.sin(a) * 9 * (1 - q), Math.cos(a * 1.3) * 8 * (1 - q), Math.cos(a) * 9 * (1 - q)), 1.5 * q * on, LIGHT[i % 4], a);
            }
            b.sigil(there.x, there.z, 26 * on, CREAM, 0.6, b.clock * 0.4, there.y + 0.5);
        }
        b.glow(there.add(0, mix(62, 32, clamp((age - Pilgrim.HOOD_FROM) / (Pilgrim.HOODED_AT - Pilgrim.HOOD_FROM))), 0), 60, CREAM, 0.7 * swell(Pilgrim.HOOD_FROM, Pilgrim.HOODED_AT + 12, age));
        b.burst(there.x, there.y + 30, there.z, (age - Pilgrim.HOODED_AT) / 20, LIGHT, 28, 40, 1, 2.2, 4);
    }

    /** 초대장을 들고 있으면 예배당이 열릴 자리에 빛기둥이 선다. */
    static void letter(Brush b, net.minecraft.core.BlockPos spot) {
        Minecraft game = Minecraft.getInstance();
        Vec3 eye = game.gameRenderer.getMainCamera().getPosition();
        b.at(new Vec3(spot.getX() + 0.5, eye.y, spot.getZ() + 0.5));
        double pulse = 1 + 0.06 * Math.sin(b.clock * 2);
        b.beam(0, 0, 40 * pulse, 3200, GOLD, 1.6, -900, b.clock * 0.2);
        b.beam(0, 0, 20 * pulse, 3200, WHITE, 1.2, -900, -b.clock * 0.3);
    }
}
