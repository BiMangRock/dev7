package levelzombies.client.fx;

import levelzombies.client.mob.BoneModel;
import levelzombies.client.mob.Flora;
import levelzombies.client.myth.SkyView;
import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisAsh;
import levelzombies.mob.ChlorisCue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import static levelzombies.client.fx.ChlorisScenes.blend;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.GOLD;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.PINK;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 나비 악몽. 바닥이 꿈속 꽃밭으로 바뀌고, 하늘에 난 창문으로 현실의 클로리스가 보인다. 길이는 1/16블록, 앞(-Z)은 클로리스가 있던 쪽이다. */
final class DreamScenes {
    private static final String[] FLOWERS = {"lily_blue", "cup_rosy", "daisy_iris"};
    private static final int[] LIGHTS = {0x80E0FF, 0xFF90E0, 0xD0B0FF};
    /** 창문의 자리와 크기 */
    private static final Vec3 WINDOW = new Vec3(0, 74, -170);
    private static final double PANE = 1.22;
    private static final String[] HEART = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
    private static final int[] FULL = {0xFF6078, 0xFF2848, 0xF01840, 0xD81038, 0xB00C30, 0x880824};
    private static final int[] EMPTY = {0x5C4868, 0x4C3C5C, 0x443454, 0x3C2E4C, 0x342844, 0x2C223C};
    private static final int PODS = 6;

    private final ChlorisScenes scene;
    private final List<Vec3> places;

    DreamScenes(ChlorisScenes scene) {
        this.scene = scene;
        places = scene.places;
    }

    void fill(ChlorisCue cue) {
        switch (cue) {
            case DREAM -> dream();
            case DREAM_ROWS -> rows();
            case DREAM_PATHS -> paths();
            default -> awaken();
        }
    }

    private boolean isDreaming() {
        return scene.is(Chloris.Action.NIGHTMARE);
    }

    /** 꿈이 끝난 때부터 seconds 동안 옅어지는 값 */
    private DoubleFunction<Double> fade(double seconds, Runnable ends) {
        double[] over = {-1};
        return time -> {
            if (over[0] < 0 && time > 0.3 && !isDreaming()) {
                over[0] = time;
                ends.run();
            }
            return over[0] < 0 ? 1 : 1 - ramp(0, seconds, time - over[0]);
        };
    }

    // ---- 꿈속 꽃밭 ----

    private void dream() {
        double from = ChlorisCue.DREAM_AT / 20.0, lasts = from + ChlorisCue.DREAM_SECONDS + 1;
        Vec3 body = places.get(0);
        SkyView.darken(lasts + 1, 0.26F, 0x2A1450);
        DoubleFunction<Double> fade = fade(0.4, SkyView::lift);
        scene.garden(lasts, (garden, time) -> {
            double left = fade.apply(time);
            if (left < 0.02) return;
            meadow(garden, time, left);
            garden.gust(new Vec3(0, 8, 0), time - from + 0.3, 420, new String[]{"dream"}, 1.2, 60);
            garden.flash(new Vec3(0, 40, 0), time - from + 0.12, 620, 0xE8C0FF, 0.55);
            for (int i = 0; i < 150 && time > 0.3 && time < 2.6; i++) {
                double part = (time - 0.3 - 0.7 * dice(i, 61)) / 1.4;
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 + part * 3, far = 10 + 190 * part * part * (0.3 + 0.7 * dice(i, 62));
                garden.flit(body.add(Math.sin(angle) * far, 34 + 70 * Math.sin(part * Math.PI) * dice(i, 63), 90 * part + Math.cos(angle) * far * 0.7), i, time, 11, Math.min(1, Math.min(part * 6, (1 - part) * 5)));
            }
            if (time > from) window(garden, time, time - from, ramp(from, from + 0.5, time) * left);
        });
        golden();
    }

    /** 가운데에서부터 빛나는 꽃이 번진다. 줄이 지나갈 가운데는 비워 둔다. */
    private static void meadow(Garden garden, double time, double left) {
        double reach = 260 * ramp(0.7, 2.3, time);
        for (int i = 0; i < 230; i++) {
            double angle = i * 2.4, far = 20 + 235 * Math.sqrt(dice(i, 51)), part = Effect.clamp((reach - far) / 26) * left, x = Math.sin(angle) * far, z = Math.cos(angle) * far;
            if (part <= 0 || Math.abs(x) < 125 && z > -80 && z < 140) continue;
            double size = (1.5 + 0.7 * dice(i, 52)) * part;
            Vec3 at = garden.land(new Vec3(x, 0, z));
            MothScenes.wild(garden, FLOWERS[i % 3], at, 1.35 * size, 0.5 * Math.sin(time * 0.8 + i) + 1.6 * (dice(i, 53) - 0.5), part);
            if (i % 3 == 0) garden.glow(at.add(0, 13 * size, 0), 20, LIGHTS[i % 9 / 3], 0.35 * part);
        }
        for (int i = 0; i < 60; i++) {
            double part = wrap(time * (0.12 + 0.1 * dice(i, 4)) + dice(i, 5), 1);
            garden.light("bloom_mote", i % 4, around(i * 2.4, 190 * Math.sqrt(dice(i, 6)), 90 * part + 2), 4).tint(i % 2 == 0 ? 0xFFB0F0 : 0x90E8FF).alpha(left * ramp(1, 2, time) * Math.sin(part * Math.PI));
        }
    }

    /** 둥근 창문 속에서 클로리스가 팔을 벌리고 회복한다. 하트가 1초에 하나씩 찬다. */
    private void window(Garden garden, double time, double dreamt, double open) {
        int full = (int) Math.min(ChlorisCue.DREAM_SECONDS, dreamt);
        double beat = dreamt % 1, pulse = Math.exp(-5 * beat);
        garden.moth(WINDOW.add(0, 6 + 4 * Math.sin(time * 1.5), -60), new Vec3(0, 0, 1), 0, time * 0.2, 7 * open, false);
        garden.glow(WINDOW.add(0, 4, -35), 210 * open, 0xD060D0, 0.55 * open);
        garden.soil(ground -> {
            for (int j = -4; j <= 4; j++) Garden.slab(ground, WINDOW.add(0, j * 9 * PANE, -14), 0, 0, 0, 2 * PANE * Math.sqrt(Math.max(0, 41 * 41 - j * j * 81)) * open, 9.1 * PANE, 2, blend(0x5C2C44, 0xE08868, (4 - j) / 8.0));
            for (int i = 0; i < 26; i++) {
                double angle = i * CIRCLE / 26;
                Garden.slab(ground, WINDOW.add(Math.sin(angle) * 43 * PANE * open, Math.cos(angle) * 43 * PANE * open, -12), 0, 0, -angle, 13 * open, 6, 7, i % 2 == 0 ? 0x7C4C88 : 0x4C2C58);
            }
            for (int i = 0; i < ChlorisCue.DREAM_SECONDS; i++) heart(ground, heartAt(i), 2 * open * (i == full - 1 ? 1 + 0.7 * Math.exp(-6 * beat) : 1), i < full);
        });
        Flora.Change raised = new Flora.Change("dream", bones -> {
            for (String side : new String[]{"right", "left"}) {
                BoneModel.Bone arm = bones.bone(side + "_arm");
                arm.rotation[0] += (10 - arm.rest(0)) * 0.5;
                arm.rotation[2] += ((side.equals("right") ? 128 : -128) - arm.rest(2)) * 0.5;
            }
        });
        garden.place("chloris_ashen", "chloris_ashen", "idle", time, true, 10, WINDOW.add(0, -40, 0), 0, Math.PI, 0, 0.8 * open, 0.8 * open, 0.8 * open, raised);
        garden.glow(WINDOW.add(0, -2, 10), 70 + 40 * pulse, 0xFF5070, (0.2 + 0.5 * pulse) * open);
        for (int i = 0; i < full; i++) garden.glow(heartAt(i).add(0, 0, 3), i == full - 1 ? 22 + 21 * Math.exp(-6 * beat) : 22, 0xFF3050, 0.45 * open);
        // 꿈의 꽃에서 붉은 기운이 창문으로 빨려 올라간다.
        for (int i = 0; i < 9; i++) {
            double angle = 0.9 + (i % 2 == 0 ? -1 : 1) * (0.5 + 0.34 * i);
            Vec3 start = new Vec3(Math.sin(angle + 2) * 150, 14, Math.cos(angle + 2) * 110 - 40), end = WINDOW.add(0, -4, 4);
            DoubleFunction<Vec3> way = part -> {
                double eased = part * part * (3 - 2 * part), bow = 26 * Math.sin(part * Math.PI);
                return mix(start, end, eased).add(bow * Math.sin(angle * 5 + part * 5), bow, 0);
            };
            List<Vec3> points = new ArrayList<>();
            for (int j = 0; j <= 14; j++) points.add(way.apply(j / 14.0));
            garden.ribbon("w_slash", points, part -> 5 * Math.sin(part * Math.PI) + 1, 0xFF4070, 0.4 * open, true);
            for (int j = 0; j < 4; j++) {
                double part = wrap(time * 0.55 + j / 4.0 + i * 0.13, 1);
                garden.light("bloom_mote", j, way.apply(part), 7 * Math.sin(part * Math.PI)).tint(j % 2 == 0 ? 0xFF98B8 : 0xFF4068).alpha(open);
            }
        }
    }

    private static Vec3 heartAt(int index) {
        double angle = (index - (ChlorisCue.DREAM_SECONDS - 1) / 2.0) * 0.205;
        return WINDOW.add(Math.sin(angle) * 72, Math.cos(angle) * 72 - 3, 0);
    }

    /** 상자로 만든 하트. size는 한 칸의 크기 */
    private static void heart(Solid ground, Vec3 at, double size, boolean full) {
        if (size < 0.05) return;
        for (int row = 0; row < HEART.length; row++) {
            String cells = HEART[row];
            for (int i = 0, run; i < cells.length(); i += run) {
                run = 1;
                if (cells.charAt(i) == '0') continue;
                while (i + run < cells.length() && cells.charAt(i + run) == '1') run++;
                Garden.slab(ground, at.add((i + run / 2.0 - 3.5) * size, (2.5 - row) * size, 0), 0, 0, 0, run * size, size, 2.6 * size, (full ? FULL : EMPTY)[row]);
            }
        }
        if (full) Garden.slab(ground, at.add(-1.5 * size, 1.5 * size, 1.5 * size), 0, 0, 0, size, size, 0.4 * size, 0xFFFFFF);
    }

    // ---- 휩쓰는 줄 ----

    /** 가시덩굴 두 가닥이 꼬이며 자라고, 마디의 고치가 달아올랐다가 앞에서부터 갈라지며 나비가 쏟아진다. */
    private void rows() {
        double warn = ChlorisCue.ROW_WARN / 20.0;
        DoubleFunction<Double> fade = fade(0.15, () -> {
        });
        scene.garden(warn + 1.1, (garden, time) -> {
            double left = fade.apply(time), now = time - warn, shown = bump(-1.15, -0.9, 0.55, 0.95, now) * left;
            if (shown < 0.02) return;
            for (int i = 0; i + 2 < places.size(); i += 2) row(garden, places.get(i + 1), places.get(i + 2), i / 2, time, now, left);
        });
    }

    private static void row(Garden garden, Vec3 from, Vec3 to, int index, double time, double now, double left) {
        Vec3 way = to.subtract(from).normalize(), side = new Vec3(-way.z, 0, way.x).scale(18);
        carpet(garden, from, to, side, 0xFF2060, 0.55 * bump(-1.15, -0.9, 0.1, 0.7, now) * left);
        double hot = ramp(-0.8, 0, now), grown = ramp(-1.15, -0.35, now), dry = (1 - ramp(0.45, 0.9, now)) * left;
        for (int strand = -1; strand <= 1; strand += 2) {
            List<Vec3> vine = new ArrayList<>();
            for (int j = 0; j <= 24; j++) {
                double part = j / 24.0;
                vine.add(garden.land(mix(from, to, part).add(side.scale(strand * 0.72 * Math.cos(part * Math.PI * PODS)))).add(0, 1.5 + 5 * Math.abs(Math.sin(part * Math.PI * PODS)) * (strand > 0 ? 1 : 0.5), 0));
            }
            garden.vine(vine, grown, 7 * dry, hot);
        }
        for (int j = 0; j < PODS; j++) {
            double part = (j + 0.5) / PODS, size = ramp(-1.1 + 0.7 * part, -0.75 + 0.7 * part, now), pop = Effect.clamp((now - 0.02 - 0.72 * part) / 0.5), heat = hot * (0.7 + 0.3 * Math.sin(time * 16 + j));
            if (pop >= 1) continue;
            Vec3 at = garden.land(mix(from, to, part)).add(0, 1, 0);
            garden.plant(heat > 0.35 ? "cocoon_hot" : "cocoon_dark", "burst", pop, at, 0, j * 1.3 + index, 0.05 * heat * Math.sin(time * 24 + j * 2), 0.6 * size * (1 + 0.08 * heat * Math.sin(time * 24 + j * 2)) * left);
            if (pop <= 0) garden.glow(at.add(0, 13, 0), 38, PINK, 0.6 * size * heat);
        }
        for (int j = 0; j < 42; j++) {
            double part = (now - 0.28 * dice(j, index + 70)) / 0.85;
            if (part <= -0.12 || part >= 1.1) continue;
            Vec3 at = garden.land(mix(from, to, part).add(side.scale((dice(j, index + 71) - 0.5) * 1.9 + 0.17 * Math.sin(time * 9 + j)))).add(0, 7 + 22 * dice(j, index + 72) + 3 * Math.sin(time * 12 + j), 0);
            double alpha = Math.min(1, Math.min((part + 0.12) * 8, (1.1 - part) * 8)) * left;
            if (j % 7 == 0) garden.moth(at, way, j, time, 0.85 * alpha, false);
            else garden.flit(at, j, time, 12, alpha);
        }
        double part = (now - 0.1) / 0.85;
        if (part <= 0 || part >= 1) return;
        garden.glow(mix(from, to, part).add(0, 14, 0), 74, 0xFF60A0, 0.6 * left);
        List<Vec3> wave = new ArrayList<>();
        for (int j = 0; j <= 8; j++) wave.add(mix(from, to, Math.max(0, part - 0.035 * (8 - j))).add(0, 15 + 5 * Math.sin(j + time * 9), 0));
        garden.ribbon("w_slash", wave, along -> 26 * along, 0xFF70A8, 0.5 * left, true);
    }

    private static void carpet(Garden garden, Vec3 from, Vec3 to, Vec3 side, int color, double alpha) {
        int count = 8;
        Vec3[] outer = new Vec3[count + 1], inner = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            Vec3 at = mix(from, to, i / (double) count);
            outer[i] = garden.land(at.add(side)).add(0, 0.6, 0);
            inner[i] = garden.land(at.subtract(side)).add(0, 0.6, 0);
        }
        garden.band("bloom_beam", outer, inner, color, alpha, true);
    }

    /** 하얀 꽃이 길을 따라 피는 안전한 줄 */
    private void paths() {
        double warn = ChlorisCue.ROW_WARN / 20.0;
        DoubleFunction<Double> fade = fade(0.15, () -> {
        });
        scene.garden(warn + 1.1, (garden, time) -> {
            double now = time - warn, shown = bump(-1.15, -0.9, 0.55, 0.95, now) * fade.apply(time);
            if (shown < 0.02) return;
            for (int i = 0; i + 2 < places.size(); i += 2) {
                Vec3 from = places.get(i + 1), to = places.get(i + 2), way = to.subtract(from).normalize(), side = new Vec3(-way.z, 0, way.x).scale(18);
                carpet(garden, from, to, side, 0x60FFE0, 0.3 * shown);
                for (int j = 0; j < 22; j++) {
                    double part = (j + 0.5) / 22, open = ramp(-1.1 + 0.5 * part, -0.7 + 0.5 * part, now) * shown;
                    if (open > 0.05) MothScenes.wild(garden, j % 3 == 0 ? "daisy_snow" : "lily_mint", garden.land(mix(from, to, part).add(side.scale((dice(j, 91) - 0.5) * 0.8 + (j % 2 == 0 ? -0.55 : 0.55)))), 1.05 * open, 0.8 * Math.sin(j * 2.1), open);
                }
            }
        });
    }

    // ---- 금빛 나비 ----

    /** 금빛 나비가 흘리는 빛 가루. 달아나면 꼬리가 길어지고, 지치면 바닥에 고리가 켜진다. */
    private void golden() {
        List<Vec3> past = new ArrayList<>();
        scene.garden(ChlorisCue.DREAM_AT / 20.0 + ChlorisCue.DREAM_SECONDS + 1, (garden, time) -> {
            if (!isDreaming() || time < ChlorisCue.DREAM_AT / 20.0 || scene.source == null) return;
            List<ChlorisAsh> found = scene.source.level.getEntitiesOfClass(ChlorisAsh.class, scene.source.getBoundingBox().inflate(40), ash -> ash.form() == ChlorisAsh.Form.GOLD);
            if (found.isEmpty()) return;
            ChlorisAsh moth = found.get(0);
            Vec3 world = moth.getPosition(Minecraft.getInstance().getFrameTime()).add(0, 0.4, 0), at = scene.view.local(world);
            int count = (int) (time * 40);
            while (past.size() <= count) past.add(world);
            garden.glow(at, 58 + 8 * Math.sin(time * 7), GOLD, 0.95);
            garden.light("bloom_star", wrap(time * 6, 4), at, 25).tint(0xFFF0B0).alpha(1);
            for (int i = 0; i < 16; i++) {
                Vec3 trail = scene.view.local(past.get(Math.max(0, past.size() - 1 - i * 3)));
                garden.light("bloom_mote", i % 4, trail.add(2 * Math.sin(i * 3), 2 * Math.cos(i * 5) - 5 * i / 16.0, 0), 4 * (1 - i / 16.0)).tint(0xFFE890).alpha(1 - i / 16.0);
            }
            if (moth.state() == ChlorisAsh.FLEEING) {
                List<Vec3> tail = new ArrayList<>();
                for (int i = 20; i >= 0; i -= 2) tail.add(scene.view.local(past.get(Math.max(0, past.size() - 1 - i))));
                garden.ribbon("w_slash", tail, part -> 1 + 9 * part, GOLD, 0.9, true);
            }
            if (moth.state() != ChlorisAsh.RESTING) return;
            for (int i = 0; i < 8; i++) {
                double part = wrap(time * 1.1 + i / 8.0, 1);
                garden.plain("w_petal", i % 6, at.add(7 * Math.sin(i * 2.4), 4 - 12 * part, 7 * Math.cos(i * 2.4)), 4).turn(i + part * 5).tint(GOLD).alpha(1 - part);
            }
            garden.groundLight("bloom_ring", 5, Garden.flat(at), 46 + 5 * Math.sin(time * 12)).tint(GOLD).alpha(0.9);
        });
    }

    // ---- 꿈이 깨진다 ----

    private void awaken() {
        Vec3 body = places.get(0);
        scene.garden(3.4, (garden, time) -> {
            garden.flash(NONE, time, 620, 0xFFF0D0, 0.55);
            garden.soil(ground -> {
                for (int i = 0; i < 70; i++) {
                    double part = time / (1 + 0.8 * dice(i, 85));
                    if (part >= 1) continue;
                    double angle = i * 2.4, far = 20 + 210 * part * (0.3 + 0.7 * dice(i, 86)), size = (1 - part * part) * (5 + 9 * dice(i, 87));
                    int color = switch (i % 4) {
                        case 0 -> 0xC8A0FF;
                        case 1 -> 0xF0D8FF;
                        case 2 -> 0x80C8FF;
                        default -> 0xFFE080;
                    };
                    Garden.slab(ground, new Vec3(Math.sin(angle) * far, Math.max(-14, far * 0.45 * dice(i, 88) - 70 * part * part), Math.cos(angle) * far), time * 5 + i, i, time * 4, size, size * 1.5, 1.3, color);
                }
            });
            for (int i = 0; i < 120; i++) {
                double part = time / (1 + dice(i, 81));
                if (part >= 1) continue;
                double angle = i * 2.4, far = 26 + 200 * part * (0.3 + 0.7 * dice(i, 83));
                garden.plain("w_shard", i % 3, new Vec3(Math.sin(angle) * far, Math.max(-14, (dice(i, 82) * 1.7 - 0.3) * far * 0.5 - 60 * part * part), Math.cos(angle) * far), (11 + 15 * dice(i, 84)) * (1 - 0.5 * part)).turn(i + time * 5 * (i % 2 == 0 ? -1 : 1)).alpha(1 - part * part);
            }
            garden.sparks(NONE, time, 30, 60, GOLD, 4);
            garden.shade(body, 60, 0.4);
            for (int i = 0; i < 5 && time < 3; i++) garden.light("bloom_star", (time * 6 + i) % 4, body.add(around(time * 2.6 + i * CIRCLE / 5, 13, 47)), 9).tint(0xFFE8A0).alpha(ramp(0.3, 0.6, time));
        });
    }
}
