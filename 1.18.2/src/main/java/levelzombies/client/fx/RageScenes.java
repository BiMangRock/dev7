package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 화가 쌓이고, “살인자!!!”를 외치며 광폭화하고, 심은 꽃으로 잠드는 장면. 길이는 1/16블록, 앞은 -Z다. */
final class RageScenes {
    static final int[] BLOODY = {0xFF5060, 0xFF8070, 0xD02840, 0x901830};
    private static final int BLOOD = 0xFF4850, DUST = 0x8A6A54, WARM = 0xFFE8A0, CALM = 0xFFE8F0;
    private static final int NIGHT = 0x12040A;
    private static final int[] BARK = {0x6C4A30, 0x5A3C28, 0x84603E};
    private static final String[] KINDS = {"calm_poppy", "calm_daisy", "calm_cornflower", "calm_dandelion"};
    private static final double ROAR = ChlorisCue.ROAR_AT / 20.0, ROOTED = ChlorisCue.ROOTED / 20.0, DIVE = ChlorisCue.DIVE_AT / 20.0;
    /** 번진 꽃밭의 반지름과 꽃의 수 */
    private static final double MEADOW = 150;
    private static final int BLOSSOMS = 90;

    private final ChlorisScenes scene;

    RageScenes(ChlorisScenes scene) {
        this.scene = scene;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case ANGER -> anger();
            case MURDER -> murder();
            case DIVE -> dive();
            case DIVED -> dived();
            case PLANTED -> planted();
            case UPROOTED -> uprooted();
            default -> calmed();
        }
    }

    private void anger() {
        scene.garden(2.6, (garden, time) -> {
            garden.flash(new Vec3(0, 34, 0), time, 200, 0xFF4050, 0.5);
            new Wilts.Scatter(BLOODY, 0.8, 2.6, 1).draw(garden, new Vec3(0, 40, 0), time, 50, 60, 5);
        });
    }

    /** 어두워지는 동안 핏빛 알갱이가 몸으로 빨려 들고, 외치는 순간 땅이 터지며 꽃잎이 고리를 이루어 밀려 나간다. */
    private void murder() {
        Wilts.Scatter thrown = new Wilts.Scatter(BLOODY, 1.2, 3.4, 0.8);
        scene.garden(ROAR + 5.2, (garden, time) -> {
            double age = time - ROAR, dark = 0.55 * ramp(0.6, 2.4, time) * (1 - ramp(-0.02, 0.12, age));
            if (dark > 0.02) SkyView.hold((float) dark, NIGHT);
            if (age < 0) {
                for (int i = 0; i < 44; i++) {
                    double part = wrap(time * 1.1 + i / 44.0, 1), angle = i * 2.4 + time, far = 90 * (1 - part);
                    garden.light("bloom_mote", i % 4, new Vec3(Math.sin(angle) * far, 32 + 50 * (1 - part) * Math.sin(i * 1.7), Math.cos(angle) * far), 3.6).tint(BLOOD).alpha(part * ramp(0.8, 2, time));
                }
                return;
            }
            garden.flash(new Vec3(0, 38, 0), age, 420, 0xFF5058, 0.55);
            crater(garden, NONE, age, 84, 5.2, 3);
            for (int i = 0; i < 64; i++) {
                double part = (age - 0.1 * dice(i, 81)) / 1.1;
                if (part < 0 || part > 1) continue;
                double angle = i * CIRCLE / 64 + 0.8 * part, far = 26 + 190 * (1 - Math.pow(1 - part, 2)) * (0.85 + 0.3 * dice(i, 82));
                Wilts.petal(garden, i, around(angle, far, 8 + 26 * dice(i, 83) + 10 * Math.sin(part * Math.PI)), time * 9 + i, angle, time * 7 + i, 0.8 * (1 - ramp(0.7, 1, part)), BLOODY[i % 4]);
            }
            for (int i = 0; i < 3; i++) thrown.draw(garden, new Vec3(0, 34, 0), age - i * 0.12, 34, 130, i * 40);
            garden.sparks(new Vec3(0, 40, 0), age, 46, 110, 0xFF8078, 3);
            Wilts.smoke(garden, NONE, age / 1.3, 150, 46, 20, DUST, 0.4, 3);
        });
    }

    // ---- 내리꽂기 ----

    private void dive() {
        Vec3 at = scene.places.get(0);
        scene.garden(DIVE + 1.2, (garden, time) -> {
            double left = scene.is(Chloris.Action.DIVE) ? 1 : 0, full = ramp(0, DIVE + 0.5, time);
            garden.seal(garden.land(at), 2 * 35, full, Garden.WARN, ramp(0, 0.15, time) * left, time);
        });
    }

    private void dived() {
        scene.garden(3.2, (garden, time) -> {
            crater(garden, NONE, time, 34, 3.2, 8);
            garden.shock(NONE, time, 100, Garden.WARN);
            Wilts.smoke(garden, NONE, time / 1.1, 60, 26, 10, DUST, 0.4, 5);
            new Wilts.Scatter(BLOODY, 0.8, 2.6, 1).draw(garden, new Vec3(0, 8, 0), time, 30, 50, 71);
        });
    }

    // ---- 꽃을 심어 잠재우기 ----

    /** 심은 꽃에서 뿌리가 뻗는다. 다 뿌리내리면 환하게 피고, 누가 캐 가면 사라진다. */
    private void planted() {
        Vec3 origin = scene.show.origin();
        BlockPos pos = new BlockPos(origin.x, origin.y + 0.1, origin.z);
        double[] gone = {-1};
        scene.garden(600, (garden, time) -> {
            var level = Minecraft.getInstance().level;
            if (gone[0] < 0 && time > 0.4 && (level == null || level.getBlockState(pos).isAir())) gone[0] = time;
            double left = gone[0] < 0 ? 1 : 1 - ramp(0, 0.3, time - gone[0]), grown = Math.min(1, time / ROOTED), age = time - ROOTED;
            if (left <= 0) return;
            garden.soil(ground -> {
                for (int i = 0; i < 8; i++) {
                    double angle = i * CIRCLE / 8 + origin.x, far = 11 * ramp(0, 1, grown * 1.3 - 0.3 * dice(i, 4)) * left;
                    if (far < 0.4) continue;
                    rail(ground, around(angle, 1.5, 0.6), around(angle + 0.3 * Math.sin(i), far * 0.6 + 1.5, 0.9), 0.9, 1.5, 0x8A6A44);
                    rail(ground, around(angle + 0.3 * Math.sin(i), far * 0.6 + 1.5, 0.9), around(angle + 0.5 * Math.sin(i * 3), far + 1.5, 0.5), 0.9, 1.5, 0xA88458);
                }
            });
            if (age < 0) {
                garden.groundLight(GLOW, 0, NONE, 40 * grown).tint(WARM).alpha(0.5 * grown * left);
                // 남은 시간만큼 줄어드는 빛의 고리
                garden.groundLight("bloom_ring", 5, NONE, 34 * (1 - grown) + 12).tint(WARM).alpha(0.8 * left);
                return;
            }
            garden.bloom(new Vec3(0, 12, 0), age, 20, 0xFFE0F0, 16, "bloom_petal", true);
            garden.groundLight(GLOW, 0, NONE, 100).tint(0xFFF0B8).alpha(0.6 * ramp(0, 0.4, age) * left);
            garden.haze(NONE, 16, 0xFFF0C0, 0.8 * left, 8, time, 30);
        });
    }

    private void uprooted() {
        scene.garden(3.4, (garden, time) -> {
            crater(garden, NONE, time, 34, 3.4, 8);
            Wilts.smoke(garden, NONE, time / 1.1, 60, 26, 10, DUST, 0.4, 5);
            new Wilts.Scatter(BLOODY, 0.8, 2.6, 1).draw(garden, new Vec3(0, 8, 0), time, 30, 50, 71);
        });
    }

    /** 다섯 송이에서 빛기둥이 서고 꽃밭이 번지며, 하얀 빛이 하늘로 오른다. */
    private void calmed() {
        scene.garden(6, (garden, time) -> {
            garden.flash(new Vec3(0, 36, 0), time, 300, 0xFFD8E8, 0.7);
            garden.sparks(new Vec3(0, 36, 0), time, 30, 40, 0xFFF0F4, 5);
            double radius = MEADOW * ramp(0, 2.2, time), left = 1 - ramp(4.8, 5.9, time);
            for (int i = 0; i < BLOSSOMS; i++) {
                double far = Math.sqrt(dice(i, 61)) * MEADOW, grown = ramp(far, far + 26, radius) * left;
                if (far < 22 || grown < 0.03) continue;
                String kind = KINDS[i % 4];
                garden.place("bloom/calm", "bloom/" + kind, "idle", time + i, true, 4, garden.land(around(i * 2.4, far, 0)), 0, i, 0, sized(i, grown), sized(i, grown), sized(i, grown));
            }
            for (int i = 0; i < scene.places.size(); i++) {
                Vec3 at = scene.places.get(i);
                Wilts.shaft(garden, at.add(-40, 220, -60), at, 8, 20, 0xFFF0C8, 0.3 * bump(0.1, 0.8, 3, 5, time), time, i);
            }
            double rises = bump(0.4, 1, 2.4, 3.4, time);
            for (int i = 0; i < 8 && rises > 0; i++) {
                double angle = i * CIRCLE / 8 + time * 0.7;
                Vec3 at = around(angle, 50, 14 + 24 * dice(i, 9) + 70 * ramp(0, 3, time));
                for (int j = 0; j < 4; j++) garden.light("bloom_mote", j, at.add(5 * Math.sin(j * 2 + time), 10 * j - 10, 5 * Math.cos(j * 2 + time)), 5).tint(CALM).alpha(rises);
            }
        });
    }

    private static double sized(int index, double grown) {
        return (0.4 + 0.3 * dice(index, 62)) * grown;
    }

    // ---- 터진 땅 ----

    /** 두 자리를 잇는 두꺼운 줄 */
    static void rail(Solid ground, Vec3 from, Vec3 to, double high, double deep, int color) {
        Vec3 gap = to.subtract(from);
        double length = gap.length();
        if (length > 0.3) Garden.slab(ground, mix(from, to, 0.5), 0, Math.atan2(-gap.z, gap.x), Math.asin(gap.y / length), length + deep * 0.35, high, deep, color);
    }

    /**
     * 터진 땅. 진짜 땅은 파지 않고, 검게 그을린 자리의 둘레로 덩어리가 들리고 금이 가고 흙덩이가 튀어 떨어진다. life초 뒤에는 가라앉는다.
     */
    static void crater(Garden garden, Vec3 center, double age, double radius, double life, double seed) {
        double back = 1 - ramp(life - 1.1, life, age), open = ramp(-0.03, 0.2, age) * back;
        if (age < 0 || open < 0.05) return;
        Vec3 at = garden.land(center);
        double hot = 1 - ramp(0.05, 1.3, age);
        garden.ground("bloom_scorch", 0, at, radius * 2.1 * open).alpha(0.85 * back);
        garden.shade(at, radius * 2.2 * open, 0.75 * back);
        garden.groundLight(GLOW, 0, at, radius * 2.6).tint(BLOOD).alpha(0.8 * hot);
        garden.soil(ground -> {
            double up = open * (1 + 0.3 * bump(0.05, 0.16, 0.16, 0.42, age));
            int chunks = (int) Math.round(CIRCLE * radius / 15);
            for (int i = 0; i < chunks; i++) {
                double angle = (i + 0.7 * (dice(i, seed + 11) - 0.5)) * CIRCLE / chunks, big = dice(i, seed + 12);
                if (big < 0.14) continue;
                double wide = 0.5 + 0.55 * dice(i, seed + 13), high = 0.4 + 0.45 * big, tilt = (0.18 + 0.62 * dice(i, seed + 14)) * up;
                Vec3 place = at.add(around(angle, radius * open * edge(angle, seed) + 3 + 6 * dice(i, seed + 17), (-8 + 9.5 * big) * up - 6 * (1 - up) - 1 + 8 * high));
                Garden.block(ground, place, tilt, Math.PI - angle + 0.7 * (dice(i, seed + 15) - 0.5), 0.45 * (dice(i, seed + 16) - 0.5) * up, wide, high, 0.45 + 0.35 * dice(i, seed + 18));
            }
            int cracks = (int) Math.round(radius / 9);
            for (int i = 0; i < cracks; i++) {
                double angle = (i + 0.6 * dice(i, seed + 31)) * CIRCLE / cracks, length = radius * (0.22 + 0.4 * dice(i, seed + 32)) * open, from = radius * open * edge(angle, seed) + 2;
                Vec3 last = at.add(around(angle, from, 0.15));
                for (int j = 1; j <= 5; j++) {
                    Vec3 next = at.add(around(angle + 7 * (dice(i * 7 + j, seed + 33) - 0.5) / radius, from + length * j / 5, 0.15));
                    rail(ground, last, next, 0.3, 3.4 * (1 - (j - 1) / 5.0) + 0.5, 0x24160E);
                    last = next;
                }
            }
            int roots = (int) Math.round(radius / 7);
            for (int i = 0; i < roots; i++) {
                double angle = i * CIRCLE / roots + 0.5 * dice(i, seed + 21), length = (10 + 16 * dice(i, seed + 22)) * open, from = radius * open * edge(angle, seed) + 1;
                Vec3 last = at.add(around(angle, from, 3));
                for (int j = 1; j <= 4; j++) {
                    Vec3 next = at.add(around(angle + 0.05 * Math.sin(j * 1.9 + i), from - length * j / 4, 3 + 2.5 * Math.sin(j * 0.9 + i) * open));
                    rail(ground, last, next, 2.1 - 0.36 * j, 2.1 - 0.36 * j, BARK[i % 3]);
                    last = next;
                }
            }
            int clods = (int) Math.round(radius * 1.2);
            for (int i = 0; i < clods; i++) {
                if (!Quality.keeps(i)) continue;
                double size = Math.pow(dice(i, seed + 42), 2.2) * 0.42 + 0.08, far = radius * (0.95 + 1.05 * dice(i, seed + 43)), flight = 0.55 + 0.75 * dice(i, seed + 44);
                double part = Math.min(1, age / flight), high = 4 * radius * (0.4 + 0.9 * dice(i, seed + 45)) * part * (1 - part), spin = part * (5 + 6 * dice(i, seed + 46));
                boolean lies = part >= 1;
                double shown = size * (lies ? back : 1);
                if (shown < 0.03) continue;
                Vec3 place = at.add(around(CIRCLE * dice(i, seed + 41), radius * 0.4 + (far - radius * 0.4) * part, Math.max(high, 7 * size)));
                Garden.dirt(ground, place, lies ? 0.3 * Math.sin(i) : spin, i, lies ? 0.3 * Math.cos(i * 3) : spin * 0.7, shown, dice(i, seed + 47) < 0.25);
            }
        });
    }

    /** 터진 자리의 둘레가 들쭉날쭉한 정도 */
    private static double edge(double angle, double seed) {
        return 1 + 0.1 * Math.sin(angle * 3 + seed) + 0.07 * Math.sin(angle * 5 + seed * 2.3) + 0.05 * Math.sin(angle * 9 + seed * 4.1);
    }
}
