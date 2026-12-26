package levelzombies.client.fx;

import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.DeadBloom;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.client.fx.ChlorisScenes.WARNING;
import static levelzombies.client.fx.ChlorisScenes.around;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 각성한 클로리스의 장면. 불길보다는 말라 바스러지는 잎과 재, 그 속에 남은 잔불이다. 길이는 1/16블록, 앞은 -Z다. */
final class ChlorisAshenScenes {
    private static final Vec3 NONE = Vec3.ZERO;
    private static final int EMBER = 0xFF7A28;
    private static final int WARM = 0xFFB868;
    private static final int DUST = 0xC8A078;
    private static final int[] SMOKE = {0x3A3230, 0x574A44, 0x241D1F};
    /** 시든 꽃이 해치는 범위와 폭발의 범위 */
    private static final double WILT = 32;
    private static final double BLAST = ChlorisCue.BLAST_RANGE * 16;
    /** 시든 꽃은 부수기 전까지 남으므로 아주 길게 잡아 두고, 꽃이 사라지면 그리지 않는다. */
    private static final double FOREVER = 1200;
    /** 재 구름이 남긴 웅덩이가 있는 동안 */
    private static final double PUDDLE = 5;

    private final ChlorisScenes scene;
    private final SceneView view;
    private final List<Vec3> places;

    ChlorisAshenScenes(ChlorisScenes scene) {
        this.scene = scene;
        view = scene.view;
        places = scene.places;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case REBIRTH -> rebirth();
            case QUILL -> quill();
            case BLOSSOM -> blossom();
            case FURROW -> furrow();
            case EMBER_BURST -> emberBurst();
            case LEAVES -> leaves();
            case ASH_BREATH -> breath();
            case DEAD_BLOOM -> deadBloom();
            case OPENING -> opening();
            case BLAST -> blast();
            case BROKEN -> scene.strokes(1.6, (strokes, time) -> {
                strokes.groundLight("bloom_ring", time * 10, NONE, 60 * ramp(-0.1, 0.7, time)).tint(DUST).alpha(0.8 * (1 - ramp(0.2, 0.8, time)));
                leaves(strokes, new Vec3(0, 14, 0), time, 26, 24, 1);
            });
            case CLEARED -> cleared();
            case ASH_CLOUD -> ashCloud();
            case ASH_PUDDLE -> puddle();
            case ECLIPSE -> eclipse();
            default -> {
            }
        }
    }

    private void follow() {
        if (scene.source != null) view.follow(scene.source.getId());
    }

    private boolean isAlive() {
        return scene.source != null && scene.source.isAlive();
    }

    private static float partial() {
        return Minecraft.getInstance().getFrameTime();
    }

    // ---- 자주 쓰는 모양 ----

    /** 튀어 올랐다가 나풀거리며 떨어져 땅에 눕는 마른 잎 */
    private static void leaves(Strokes strokes, Vec3 center, double age, int count, double far, double seed) {
        if (age < 0 || age > 1.6) return;
        for (int i = 0; i < count; i++) {
            double angle = i * 2.4 + seed, away = far * (0.3 + 0.9 * dice(i, seed)) * (1 - Math.exp(-age * 3.5));
            double high = Math.max(0.6, center.y + (14 + 26 * dice(i, seed + 1)) * age - 34 * age * age + 1.5 * Math.sin(age * 9 + i));
            strokes.plain("bloom_dry_leaf", high > 0.6 ? (age * 11 + i) % 6 : 1, new Vec3(center.x + Math.sin(angle) * away, high, center.z + Math.cos(angle) * away), 3.4 + 2.2 * dice(i, 7))
                    .turn(high > 0.6 ? age * 5 + i : i).alpha(1 - ramp(1.1, 1.6, age));
        }
    }

    private static void dust(Strokes strokes, Vec3 center, double age, double lasts, double far, double size, double alpha) {
        double part = age / lasts;
        if (part < 0 || part > 1) return;
        for (int i = 0; i < 10; i++) {
            double angle = i * CIRCLE / 10, away = far * (1 - Math.pow(1 - part, 2));
            strokes.plain("bloom_dust" + i % 3, 2 + 7 * part, center.add(Math.sin(angle) * away, 4 + 8 * part, Math.cos(angle) * away), size * (1 + 0.5 * part)).alpha(alpha * (1 - part));
        }
    }

    private static void sparks(Strokes strokes, Vec3 center, double age, int count, double speed) {
        if (age < 0 || age > 0.9) return;
        for (int i = 0; i < count; i++) {
            double angle = i * 2.4, away = speed * age * (0.4 + dice(i, 4)), high = center.y + speed * age * dice(i, 5) - 44 * age * age;
            if (high > 0) strokes.light("bloom_mote", i % 4, new Vec3(center.x + Math.sin(angle) * away, high, center.z + Math.cos(angle) * away), 3.2 * (1 - age / 0.9)).tint(i % 2 == 0 ? WARM : EMBER).alpha(1 - age / 0.9);
        }
    }

    // ---- 다시 피어남 ----

    /** 몸이 재가 되어 흩날리고, 갈라진 땅의 온기가 새싹으로 모이고, 열린 줄기에서 마른 꽃잎이 쏟아진다. */
    private void rebirth() {
        double ashes = ChlorisCue.ASHES / 20.0, open = ChlorisCue.HUSK_OPEN / 20.0, born = ChlorisCue.REBORN / 20.0;
        scene.strokes(born + 3.4, (strokes, time) -> {
            double gone = 1 - ramp(born + 1.4, born + 2.8, time);
            strokes.ground("bloom_scorch", 0, NONE, 96 * ramp(0.5, ashes + 0.6, time)).alpha(0.8 * gone);
            for (int i = 0; i < 8; i++) {
                double angle = i * CIRCLE / 8;
                strokes.ground("bloom_dry_crack", 4.9 * ramp(ashes - 0.4 + i * 0.03, ashes + 1, time), around(angle, 30, 0), 40).turn(angle).alpha(0.9 * gone);
            }
            // 바스러진 몸이 위에서부터 날려 간다.
            for (int i = 0; i < 80; i++) {
                double part = (time - 0.15 - i * 0.014) / 1.5;
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 + part * 2, away = 7 + 24 * part, high = 4 + 38 * dice(i, 2) * (1 - part) + 14 * part * (1 - part);
                strokes.plain("bloom_dry_leaf", (time * 9 + i) % 6, around(angle, away, high), 4.4).turn(time * 3 + i).tint(i % 3 == 0 ? 0x807878 : 0xFFFFFF).alpha(1 - part);
                if (i % 3 == 0) strokes.plain("bloom_smoke" + i % 3, 1 + 7 * part, around(angle, away * 0.7, high + 6 * part), 14 + 12 * part).tint(0x8A7E78).alpha(0.5 * (1 - part));
                if (i % 5 == 0) strokes.light("bloom_mote", 0, around(angle, away, high + 4), 2.6).tint(0xFF9438).alpha(1 - part);
            }
            // 땅의 온기가 금을 타고 새싹으로 모인다.
            double vein = ramp(ashes, ashes + 0.6, time) * (1 - ramp(born + 0.3, born + 1, time));
            for (int i = 0; i < 70 && vein > 0.01; i++) {
                double part = (time * (0.45 + 0.2 * dice(i, 11)) + dice(i, 12)) % 1, angle = CIRCLE * dice(i, 13) + part * 1.6;
                strokes.light("bloom_mote", 0, around(angle, 92 * Math.pow(1 - part, 1.2) + 2, 1.4 + 4 * part), 3).tint(i % 3 == 0 ? 0xFFE090 : 0xFF8C30).alpha(vein * Math.min(1, part * 5));
            }
            strokes.erupt(NONE, time - ashes - 0.1, 14, WARM);
            strokes.erupt(NONE, time - ashes - 0.7, 20, WARM);
            double seam = ramp(open - 0.7, open, time) * (1 - ramp(born + 0.4, born + 1.4, time));
            strokes.light("bloom_glow", 0, new Vec3(0, 30, 0), 60 + 70 * seam).tint(0xFF9030).alpha(0.55 * seam);
            strokes.bloom(new Vec3(0, 32, 0), time - open - 0.15, 34, DUST, 40, "bloom_dry_leaf", false);
            double age = time - born - 0.35;
            strokes.bloom(new Vec3(0, 34, 0), age, 46, 0xE0A060, 60, "bloom_dry_leaf", true);
            leaves(strokes, new Vec3(0, 40, 0), age, 70, 90, 3);
            dust(strokes, NONE, age, 1.4, 80, 30, 0.5);
            for (int i = 0; i < 3; i++) {
                double after = age - i * 0.2;
                if (after > 0) strokes.groundLight("bloom_ring", 4 + i, NONE, 170 * ramp(-0.1, 1.2, after)).tint(i == 1 ? 0xFFF0B0 : 0xFF8C38).alpha(1 - ramp(0.5, 1.3, after));
            }
        });
    }

    // ---- 등 뒤의 마른 가시 ----

    /** 겨눈 자리에 고리가 보이고, 가시가 박히면 땅이 갈라지며 흙이 튄다. */
    private void quill() {
        double landed = ChlorisAsh.QUILL_LANDED / 20.0;
        scene.strokes(landed + 1.8, (strokes, time) -> {
            double age = time - landed;
            strokes.ground("bloom_zone", 0, NONE, 38).turn(time).tint(0xE06030).alpha(0.9 * ramp(0, 0.12, time) * (1 - ramp(0, 0.25, age)));
            if (age < 0) {
                strokes.groundLight("bloom_ring", 5, NONE, 38 * (1.7 - time / landed)).tint(0xFF9050).alpha(time / landed);
                return;
            }
            double gone = 1 - ramp(1, 1.7, age);
            strokes.ground("bloom_scorch", 0, NONE, 28).alpha(0.7 * gone);
            strokes.ground("bloom_dry_crack", Math.min(4.9, age * 24), NONE, 32).alpha(gone);
            strokes.groundLight("bloom_glow", 0, NONE, 30).tint(EMBER).alpha(0.6 * gone * (0.7 + 0.3 * Math.sin(time * 14)));
            strokes.erupt(NONE, age, 12, WARM);
            sparks(strokes, new Vec3(0, 3, 0), age, 12, 40);
            leaves(strokes, new Vec3(0, 6, 0), age, 9, 20, scene.show.origin().x);
        });
    }

    // ---- 마른 꽃비 ----

    /** 떨어질 자리의 그늘이 점점 짙어지고, 꽃송이가 떨어져 바스러진다. */
    private void blossom() {
        double landed = ChlorisAsh.BLOSSOM_FALL / 20.0;
        scene.strokes(landed + 1.7, (strokes, time) -> {
            double part = time / landed, age = time - landed;
            if (age < 0) {
                strokes.ground("bloom_scorch", 0, NONE, 52 - 14 * part).alpha(0.95 * part);
                strokes.ground("bloom_zone", 0, NONE, 44).turn(time * 0.6).tint(0xE07040).alpha(0.85 * ramp(0, 0.25, part));
                double high = ChlorisAsh.BLOSSOM_HIGH * 16 * (1 - part * (0.4 + 0.6 * part));
                for (int i = 0; i < 7; i++) strokes.plain("bloom_dry_leaf", (time * 12 + i) % 6, new Vec3(5 * Math.sin(i * 2.4 + time * 6), high + 8 + i * 5, 5 * Math.cos(i * 2.4 + time * 6)), 4 - i * 0.3).turn(i + time * 5).alpha(1 - i / 8.0);
                return;
            }
            strokes.erupt(NONE, age, 11, WARM);
            strokes.ground("bloom_scorch", 0, NONE, 34).alpha(0.6 * (1 - ramp(0.9, 1.6, age)));
            leaves(strokes, new Vec3(0, 5, 0), age, 22, 28, scene.show.origin().z);
            sparks(strokes, new Vec3(0, 4, 0), age, 8, 34);
        });
    }

    // ---- 마른 덩굴 채찍 ----

    /** 채찍이 스치며 땅이 갈라지고, 틈에서 잔불이 새어 나온다. */
    private void furrow() {
        double lasts = 3.2, seed = dice(scene.show.origin().x, scene.show.origin().z) * 8;
        scene.strokes(lasts, (strokes, time) -> {
            double lit = ramp(0, 0.12, time) * (1 - ramp(lasts - 0.5, lasts, time));
            strokes.ground("bloom_dry_crack", Math.min(4.9, time * 26), NONE, 34).turn(seed).alpha(lit);
            strokes.groundLight("bloom_glow", 0, NONE, 30).tint(EMBER).alpha(lit * (0.5 + 0.25 * Math.sin(time * 7 + seed)));
            strokes.erupt(NONE, time, 11, WARM);
            leaves(strokes, new Vec3(0, 3, 0), time, 8, 22, seed);
            for (int i = 0; i < 4; i++) {
                double part = (time * 0.8 + dice(i, seed)) % 1;
                strokes.light("bloom_mote", 0, new Vec3(16 * (dice(i, seed + 2) - 0.5), 2 + 22 * part, 16 * (dice(i, seed + 3) - 0.5)), 2.2 * (1 - part) + 0.6).tint(0xFF9A40).alpha(lit * (1 - part));
            }
            double part = (time * 0.6 + seed) % 1;
            strokes.plain("bloom_smoke" + (int) seed % 3, 2 + 6 * part, new Vec3(0, 6 + 22 * part, 0), 12 + 9 * part).tint(0xC8BCB0).alpha(0.3 * lit * Math.sin(part * Math.PI));
        });
    }

    // ---- 불씨 ----

    private void emberBurst() {
        scene.strokes(1.7, (strokes, time) -> {
            Vec3 middle = new Vec3(0, 14, 0);
            strokes.light("bloom_glow", 0, middle, 74 * ramp(-0.05, 0.1, time)).tint(0xFF9040).alpha(0.9 * (1 - ramp(0.05, 0.45, time)));
            strokes.groundLight("bloom_ring", time * 14, NONE, 66 * ramp(-0.1, 0.4, time)).tint(WARM).alpha(1 - ramp(0.15, 0.5, time));
            dust(strokes, NONE, time, 1.1, 30, 20, 0.6);
            sparks(strokes, middle, time, 26, 62);
            leaves(strokes, middle, time, 26, 44, 5);
        });
    }

    // ---- 감싸는 잎 ----

    /** 잎이 솟을 때 흙이 튀고, 닫힐수록 바닥의 원이 좁아지며 하늘의 빛이 가늘어진다. */
    private void leaves() {
        double wide = ChlorisCue.LEAF_RANGE * 32, risen = ChlorisCue.LEAF_RISE / 20.0;
        double[] over = {-1};
        scene.strokes(20, (strokes, time) -> {
            ChlorisAsh ash = scene.source instanceof ChlorisAsh found && found.isAlive() ? found : null;
            if (over[0] < 0 && time > 0.3 && (ash == null || ash.state() != ChlorisAsh.CLOSING)) over[0] = time;
            double after = over[0] < 0 ? -1 : time - over[0], close = ash == null || ash.number() == 0 ? 0 : Effect.clamp((time - risen) * 20 / ash.number());
            for (int i = 0; i < 8 && time < 3; i++) {
                Vec3 place = around(i * CIRCLE / 8 + 0.39, 97, 0);
                strokes.erupt(place, time - 0.2 - i * 0.07, 20, WARM);
                dust(strokes, place, time - 0.3 - i * 0.07, 1.4, 24, 24, 0.5);
            }
            double shown = ramp(0.4, 1, time) * (after < 0 ? 1 : 1 - ramp(0, 0.3, after));
            strokes.ground("bloom_zone", 0, NONE, wide - 0.55 * wide * close).turn(time * 0.1).tint(ChlorisScenes.blend(0xFF9040, WARNING, close)).alpha(0.85 * shown);
            strokes.plain("bloom_beam", 0, new Vec3(0, 96, 0), 1).lay(strokes.across(NONE).scale(10 + 62 * (1 - close)), new Vec3(0, 92, 0)).tint(0xFFD9A0).alpha(0.22 * shown * (1 - 0.6 * close)).bright();
            // 닫히는 잎에서 마른 부스러기가 떨어진다.
            for (int i = 0; i < 34; i++) {
                double part = (time * 0.42 + dice(i, 1)) % 1;
                strokes.plain("bloom_dry_leaf", (time * 6 + i) % 6, around(i * 2.4 + part, (86 - 46 * close) * Math.sqrt(dice(i, 2)), 104 * (1 - part)), 4).turn(time * 2 + i).alpha(0.9 * shown * Math.sin(part * Math.PI));
            }
            if (after < 0 || ash == null) return;
            boolean torn = ash.state() == ChlorisAsh.TORN;
            if (torn) {
                strokes.light("bloom_glow", 0, new Vec3(0, 60, 0), 240).tint(0xFFE9B8).alpha(0.6 * (1 - ramp(0.1, 1.2, after)));
                for (int i = 0; i < 8; i++) leaves(strokes, around(i * CIRCLE / 8, 70, 60), after, 12, 44, i);
            } else if (ash.state() == ChlorisAsh.SPAT) {
                double spat = ash.stateAge(partial()) / 20;
                dust(strokes, NONE, spat, 1.3, 110, 36, 0.7);
                strokes.groundLight("bloom_ring", spat * 10, NONE, 220 * ramp(-0.1, 0.7, spat)).tint(WARM).alpha(1 - ramp(0.3, 0.9, spat));
                // 삼킨 생기가 클로리스에게 모인다.
                double heal = ramp(0.2, 0.5, spat) * (1 - ramp(1.2, 1.7, spat));
                for (int i = 0; i < 60; i++) {
                    double part = (spat * 0.8 + dice(i, 12)) % 1;
                    strokes.light("bloom_mote", 0, around(i * 2.4 + part * 2.4, 84 * Math.pow(1 - part, 1.2) + 4, 4 + 34 * part), 4.2).tint(i % 3 == 0 ? 0xFFE08A : 0xA8E070).alpha(heal * Math.min(1, part * 6));
                }
            }
        });
    }

    // ---- 재 불기 ----

    /** 손바닥에서 불어 낸 재가 사방으로 밀려가 앞을 가린다. */
    private void breath() {
        double blown = 1;
        scene.strokes(blown + 3, (strokes, time) -> {
            double drawn = ramp(0.2, 0.8, time) * (1 - ramp(blown, blown + 0.2, time));
            for (int i = 0; i < 16 && drawn > 0.01; i++) {
                double part = (time * 1.6 + i / 16.0) % 1, angle = i * 2.4 + time * 3;
                strokes.plain("bloom_mote", 1, new Vec3(-8 + 16 * (1 - part) * Math.sin(angle), 27 + 12 * (1 - part) * Math.cos(angle), -10), 3).tint(0xD0B8B0).alpha(drawn * part);
            }
            double age = time - blown;
            if (age < 0) return;
            for (int i = 0; i < 110; i++) {
                double begun = age - i * 0.008, part = begun / (1.5 + dice(i, 6));
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 + 0.5 * part, far = 8 + 150 * (0.35 + 0.65 * dice(i, 3)) * (1 - Math.pow(1 - part, 2.2)), high = 10 + 26 * dice(i, 4) + 7 * part;
                strokes.plain("bloom_smoke" + i % 3, 1 + 7.5 * part, around(angle, far, high), 26 + 26 * part).turn(i).tint(SMOKE[i % 3]).alpha(0.85 * (1 - ramp(0.55, 1, part)));
                if (i % 3 == 0) strokes.plain("bloom_dry_leaf", (time * 10 + i) % 6, around(angle + 0.2, far * 1.05, high), 4.4).turn(time * 5 + i).tint(0xB0A8A8).alpha(1 - part);
                if (i % 5 == 0) strokes.light("bloom_mote", 0, around(angle - 0.2, far, high), 3).tint(0xFF9030).alpha(1 - part);
            }
        });
    }

    // ---- 시든 꽃 ----

    /** 피어 있는 동안 해치는 범위를 고리로 보여 주고, 마른 홀씨가 떠오른다. */
    private void deadBloom() {
        double seed = dice(scene.show.origin().x, scene.show.origin().z) * 9, grown = DeadBloom.GROW_TICKS / 20.0;
        scene.strokes(FOREVER, (strokes, time) -> {
            if (!(scene.source instanceof DeadBloom bloom) || !bloom.isAlive() && time > 0.3) return;
            double shown = ramp(0.4, grown, time) * (bloom.isWilting() ? 1 - ramp(0, 20, bloom.wiltedAge(partial())) : 1), hot = bloom.opened(partial());
            strokes.erupt(NONE, time, 9, DUST);
            strokes.ground("bloom_scorch", 0, NONE, 40 * ramp(0, grown, time)).turn(seed).alpha(0.6 * shown);
            strokes.ground("bloom_zone", 0, NONE, WILT * 2).turn(time * 0.25).tint(hot > 0 ? 0xFF7030 : 0xC05A40).alpha((0.55 + 0.12 * Math.sin(time * 3 + seed)) * shown);
            for (int i = 0; i < 9; i++) {
                double part = (time * 0.3 + dice(i, seed)) % 1, angle = i * 2.4 + time * 0.7, far = 7 + 20 * dice(i, seed + 4);
                if (i % 3 == 0) strokes.plain("bloom_dust" + i % 3, 3 + 4 * part, around(angle, far, 3 + 9 * part), 14).tint(0xB08C80).alpha(0.35 * shown * Math.sin(part * Math.PI));
                else strokes.plain("bloom_mote", i % 4, around(angle, far, 2 + 26 * part), 2.4).tint(i % 2 == 0 ? 0xC08A68 : 0x7A4438).alpha(shown * Math.sin(part * Math.PI));
            }
        });
    }

    /** 뿌리로 이어져 달아오르는 동안 불티가 오르고, 터지기 전에 꽃잎 그늘이 폭발할 범위까지 퍼진다. */
    private void opening() {
        scene.strokes(20, (strokes, time) -> {
            if (!(scene.source instanceof DeadBloom bloom) || !bloom.isAlive() || bloom.openTicks() == 0) return;
            double opened = bloom.opened(partial()), left = (ChlorisCue.ROOT_TICKS + bloom.openTicks() - bloom.rootedAge(partial())) / 20;
            strokes.light("bloom_glow", 0, new Vec3(0, 24, 0), 54 * opened).tint(0xFF7828).alpha(0.6 * opened * (0.8 + 0.2 * Math.sin(time * 9)));
            for (int i = 0; i < 10; i++) {
                double part = (time * 0.6 + i / 10.0) % 1;
                strokes.light("bloom_mote", 0, around(i * 2.4 + time * 2, 4 + 14 * part, 22 + 32 * part), 2.6 * (1 - part) + 0.5).tint(i % 2 == 0 ? WARM : EMBER).alpha(opened * (1 - part));
            }
            double swell = 1 - Effect.clamp(left * 20 / ChlorisCue.SWELL_TICKS);
            if (swell <= 0) return;
            double reach = BLAST * ramp(0, 0.7, swell);
            strokes.ground("bloom_zone", 1, NONE, 2 * BLAST * swell).tint(WARNING).alpha(0.4);
            strokes.ground("bloom_zone", 0, NONE, 2 * reach).turn(time * 0.4).tint(0xFF5A28).alpha(0.9);
            for (int i = 0; i < 8; i++) {
                double angle = i * CIRCLE / 8 + time * 0.3;
                strokes.ground("bloom_petal", 0, around(angle, reach * 0.6, 0), reach * 0.6).turn(angle).tint(0x3A1A18).alpha(0.6 * swell);
            }
        });
    }

    /** 땅이 들썩이고, 터져 나온 꽃잎이 바람을 타고 맴돌며 넓게 내려앉는다. */
    private void blast() {
        double seed = dice(scene.show.origin().x, scene.show.origin().z) * 40;
        scene.strokes(4.6, (strokes, time) -> {
            strokes.light("bloom_glow", 0, new Vec3(0, 26, 0), 130 * ramp(-0.08, 0.15, time)).tint(0xFFB060).alpha(0.9 * (1 - ramp(0.05, 0.45, time)));
            for (int i = 0; i < 2; i++) {
                double age = time - i * 0.12;
                if (age > 0 && age < 0.9) strokes.groundLight("bloom_ring", age * 9, NONE, 2 * BLAST * (1 - Math.pow(1 - Math.min(1, age / 0.5), 3))).tint(i == 0 ? 0xFFE0B0 : EMBER).alpha(1 - ramp(0.3, 0.9, age));
            }
            strokes.ground("bloom_scorch", 0, NONE, 80).turn(seed).alpha(0.8 * ramp(0, 0.1, time) * (1 - ramp(3.2, 4.4, time)));
            strokes.erupt(NONE, time, 24, 0xFFC890);
            dust(strokes, NONE, time, 1.4, 48, 30, 0.6);
            sparks(strokes, new Vec3(0, 24, 0), time, 14, 60);
            double fall = Math.max(0, time - 0.5), shown = 1 - ramp(3.6, 4.5, time);
            for (int i = 0; i < 54; i++) {
                double h = dice(i, seed), g = dice(i, seed + 1), angle = i * 2.4 + seed + 1.1 * h * time, far = BLAST * (0.35 + 0.95 * h) * (1 - Math.exp(-time * 3.4)) + 5 * time;
                double high = Math.max(0.6, (14 + 46 * g) * (1 - Math.exp(-time * 5)) - (6 + 8 * h) * fall - 1.6 * fall * fall + 2.6 * Math.sin(time * 3 + i));
                strokes.plain(i % 3 == 0 ? "bloom_dry_petal" : "bloom_dry_leaf", high > 0.6 ? (time * 7 + i) % 6 : 1, around(angle, far, high), 5 + 3.4 * g).turn(high > 0.6 ? time * 2 + i : i).alpha(shown);
            }
        });
    }

    /** 하얀 꽃가루가 눈앞의 재를 밀어낸다. */
    private void cleared() {
        follow();
        scene.strokes(1.3, (strokes, time) -> {
            Vec3 head = new Vec3(0, 26, 0);
            strokes.bloom(head, time, 20, 0xFFFFFF, 0, "bloom_petal", true);
            for (int i = 0; i < 26; i++) {
                double away = 26 * (1 - Math.pow(1 - time / 1.3, 2));
                strokes.plain("bloom_petal", (time * 12 + i) % 6, around(i * 2.4, away, 26 + 10 * (dice(i, 2) - 0.3) + 6 * time), 4).turn(time * 4 + i).tint(0xFFFFFF).alpha(1 - time / 1.3).bright();
            }
        });
    }

    // ---- 각성한 식물 ----

    /** 재 버섯이 뿜은 무겁고 검은 구름 */
    private void ashCloud() {
        double lasts = ChlorisSeed.CLOUD_TICKS / 20.0, wide = ChlorisSeed.POISON_RANGE * 16;
        scene.strokes(lasts + 1, (strokes, time) -> {
            double open = 1 - Math.pow(1 - Math.min(1, time / 1.1), 3), shown = 1 - ramp(lasts - 0.3, lasts + 0.9, time);
            strokes.ground("bloom_zone", 0, NONE, wide * 2 * open).tint(0xC08060).alpha(0.8 * shown);
            leaves(strokes, new Vec3(0, 24, 0), time, 24, 60, 2);
            for (int i = 0; i < 56; i++) {
                double part = (time * 0.3 + dice(i, 32)) % 1, far = wide * Math.sqrt(dice(i, 31)) * open;
                strokes.plain("bloom_smoke" + i % 3, 1 + 7 * part, around(i * 2.4 + time * 0.16, far, 6 + 28 * part * dice(i, 33) + 4), 24 + 10 * part).turn(i).tint(SMOKE[i % 3]).alpha(0.72 * shown * Math.sin(Math.min(1, part + 0.15) * Math.PI));
            }
            for (int i = 0; i < 14; i++) {
                double part = (time * 0.5 + dice(i, 8)) % 1;
                strokes.light("bloom_mote", 0, around(i * 2.4, wide * open * dice(i, 9), 3 + 34 * part), 2.6).tint(0xFF9040).alpha(shown * Math.sin(part * Math.PI));
            }
        });
    }

    /** 가라앉은 재가 고여 거품을 올린다. */
    private void puddle() {
        scene.strokes(PUDDLE, (strokes, time) -> {
            double shown = ramp(0, 0.5, time) * (1 - ramp(PUDDLE - 0.7, PUDDLE, time));
            for (int i = 0; i < 6; i++) {
                Vec3 place = i == 0 ? NONE : around(i * CIRCLE / 5 + 0.4, 20, 0);
                strokes.ground("bloom_scorch", 0, place, 44 * shown).turn(i).alpha(shown);
                strokes.ground("bloom_puddle", 4 + (int) (time * 3 + i) % 2, place, 34).turn(i * 2).tint(0x1C1416).alpha(0.95 * shown);
                double part = (time * 0.8 + dice(i, 5)) % 1;
                strokes.plain("bloom_mote", 1, place.add(6 * Math.sin(i * 3), 1 + 10 * part, 0), 5 * Math.sin(part * Math.PI)).tint(0x4A3A3A).alpha(shown);
            }
            strokes.ground("bloom_zone", 0, NONE, 70).tint(0x9C5A44).alpha(0.7 * shown);
        });
    }

    /** 해바라기 위로 검은 해가 떠올라 재를 빨아들이고, 그 기운이 세 갈래로 꼬이며 클로리스에게 흘러든다. */
    private void eclipse() {
        follow();
        double lasts = 3.6;
        Vec3 plant = scene.show.places().get(0).add(0, 4.6, 0);
        double[][] size = {{0, 0.02}, {0.9, 0.42}, {lasts - 0.5, 0.45}, {lasts, 0.02}};
        view.add(new ModelEffect("chloris_corona").play(0, "idle", true).time(0, lasts).scale(size).at(time -> view.local(plant)).turn(time -> {
            Vec3 gap = view.local(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).subtract(view.local(plant));
            return new Vec3(0, Math.toDegrees(Math.atan2(-gap.x, -gap.z)), 0);
        }));
        view.add(new ModelEffect("chloris_black_sun").play(0, "idle", true).time(0, lasts).scale(size).at(time -> view.local(plant)).turn(time -> new Vec3(20, time * 26, 0)));
        scene.strokes(lasts + 0.6, (strokes, time) -> {
            double shown = ramp(0, 0.6, time) * (1 - ramp(lasts - 0.6, lasts, time));
            Vec3 sun = view.local(plant), heart = new Vec3(0, 28, 0);
            strokes.light("bloom_glow", 0, sun, 84 * shown).tint(EMBER).alpha(0.7 * shown);
            for (int i = 0; i < 60; i++) {
                double part = (time * (0.3 + 0.15 * dice(i, 1)) + dice(i, 2)) % 1, far = 14 + 46 * Math.pow(1 - part, 1.6), angle = i * 2.4 + 9 * part * part;
                Vec3 place = sun.add(Math.sin(angle) * far, (dice(i, 3) - 0.5) * 50 * (1 - part), Math.cos(angle) * far);
                if (i % 3 == 0) strokes.light("bloom_mote", 0, place, 3.4).tint(WARM).alpha(shown * Math.min(1, part * 5));
                else strokes.plain("bloom_dry_leaf", (time * 8 + i) % 6, place, 3).turn(time * 4 + i).tint(0xD0C0B0).alpha(shown * Math.min(1, part * 5) * (1 - ramp(0.88, 1, part)));
            }
            double flows = ramp(0.7, 1.3, time) * shown;
            for (int i = 0; i < 90 && flows > 0.01; i++) {
                double part = (time * (0.5 + 0.2 * dice(i, 11)) + dice(i, 9)) % 1, bow = Math.sin(part * Math.PI), angle = i % 3 * CIRCLE / 3 + part * 11 - time * 3, wide = 1.2 + 5 * bow;
                Vec3 place = Bits.mix(sun, heart, part).add(Math.cos(angle) * wide, 7 * bow + Math.sin(angle) * wide, 0);
                if (i % 3 == 0) strokes.light("bloom_mote", 0, place, 4.6).tint(i % 2 == 0 ? 0xFFB858 : EMBER).alpha(0.95 * flows);
                else strokes.plain("bloom_chunk", i % 4, place, 2.4).turn(time * 5 + i).tint(0x5A4640).alpha(flows);
            }
            double age = time - lasts + 0.3;
            if (age > 0) strokes.groundLight("bloom_ring", age * 10, NONE, 90 * ramp(-0.1, 0.6, age)).tint(EMBER).alpha(1 - ramp(0.3, 0.8, age));
        });
    }
}
