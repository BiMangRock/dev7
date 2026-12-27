package levelzombies.client.fx;

import levelzombies.client.Quality;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Sculptor.around;
import static levelzombies.client.fx.Sculptor.dice;
import static levelzombies.client.fx.Sculptor.ease;
import static levelzombies.client.fx.Sculptor.facing;
import static levelzombies.client.fx.Sculptor.lin;
import static levelzombies.client.fx.Sculptor.mix;
import static levelzombies.client.fx.Sculptor.ramp;
import static levelzombies.client.fx.Sculptor.wrap;

/** 특수 좀비의 스킬에서 몸 둘레와 공중에 뜨는 것의 도안. 바닥은 Scenes가 따로 깐다. 길이는 1/16블록이다. */
final class KindSculptures {
    private static final Vec3 O = Vec3.ZERO;
    static final int[] BLOOD = {0xC22838, 0x98162A, 0xE8404C};
    static final int[] SOIL = {0x6C4C38, 0x7C5A42, 0x58943E};
    private static final int[] SOUL = {0x90F2FF, 0x3AD0F0, 0x1590B8, 0xE8FFFF};
    private static final int[] GREEN = {0x78F08E, 0xB8FFC4, 0x34B45C};
    private static final int[] GOLD = {0xFFE07A, 0xFFF2B0, 0xF0B42C};
    private static final int[] FIRE = {0xFFE07A, 0xFF9A3A, 0xF0502C, 0xB02418};
    private static final int[] IRON = {0x7F8A9C, 0xB0BAC8};
    private static final int[] CLOUD = {0x3A4460, 0x4C5876, 0x64728E, 0x7C8AA6};

    private KindSculptures() {
    }

    // ---- 조각 놓기 ----

    private static void slab(Solid solid, Solid.Kind kind, Vec3 at, double tilt, double turn, double lean, double wide, double high, double deep, int color) {
        solid.box(kind, at.x / 16, at.y / 16, at.z / 16, wide / 16, high / 16, deep / 16, color, tilt, turn, lean);
    }

    /** way 쪽으로 누운 막대 */
    private static void along(Solid solid, Solid.Kind kind, Vec3 at, Vec3 way, double lean, double wide, double high, double deep, int color) {
        slab(solid, kind, at, Math.atan2(way.y, Math.hypot(way.x, way.z)), facing(way), lean, wide, high, deep, color);
    }

    /** 사방으로 튀었다가 떨어지는 조각 */
    private static void burst(Solid solid, Solid.Kind kind, Vec3 at, double age, int count, int[] colors, double speed, double up, double size, double life, int seed) {
        if (age <= 0 || age > life) return;
        for (int i = 0; i < count; i++) {
            if (!Quality.keeps(i)) continue;
            double angle = i * 2.4 + seed, far = speed * (0.3 + 0.7 * dice(i, seed + 1)) * age, high = at.y + up * (0.3 + 0.7 * dice(i, seed + 2)) * age - 60 * age * age;
            double wide = size * (0.6 + 0.8 * dice(i, seed + 3)) * (1 - Math.pow(age / life, 2));
            if (high > 0) slab(solid, kind, new Vec3(at.x + Math.sin(angle) * far, high, at.z + Math.cos(angle) * far), age * 9, angle, age * 7, wide, wide, wide, colors[i % colors.length]);
        }
    }

    private static void cross(Solid solid, Vec3 at, double size, double turn, int color) {
        if (size < 0.1) return;
        slab(solid, Solid.Kind.GLOW, at, 0, turn, 0, size, 3 * size, size * 0.8, color);
        slab(solid, Solid.Kind.GLOW, at, 0, turn, 0, 3 * size, size, size * 0.78, color);
    }

    /** 층층이 쌓여 흔들리는 불꽃 */
    private static void flame(Solid solid, Vec3 at, double size, double time, int index) {
        if (size < 0.15) return;
        for (int j = 0; j < 3; j++) {
            double wide = size * (1 - j * 0.28), high = at.y + size * (0.5 + j * 0.75) + 0.4 * Math.sin(time * 14 + index + j);
            slab(solid, Solid.Kind.GLOW, new Vec3(at.x + Math.sin(time * 9 + index + j) * size * 0.18 * j, high, at.z), 0, time * 3 + index + j, 0.3 * Math.sin(time * 11 + j + index), wide, wide * 1.2, wide, FIRE[2 - j]);
        }
    }

    /** 꼬리를 끌며 나는 넋 */
    private static void soul(Solid solid, Vec3 at, Vec3 way, double size) {
        if (size < 0.1) return;
        Vec3 ahead = way.normalize();
        for (int j = 0; j < 4; j++) {
            double wide = 2.4 * size * (1 - j * 0.24);
            along(solid, Solid.Kind.GLOW, at.subtract(ahead.scale(j * 2.1 * size)), way, 0, wide, wide, 2.6 * size, SOUL[j == 0 ? 0 : 1 + j % 2]);
        }
    }

    /** 고리가 번갈아 누운 쇠사슬. sag는 가운데가 처지는 정도 */
    private static void chain(Solid solid, Vec3 from, Vec3 to, double sag, double shake) {
        int count = Math.max(4, (int) Math.round(from.distanceTo(to) / 4));
        Vec3 before = null;
        for (int i = 0; i <= count; i++) {
            double part = i / (double) count;
            Vec3 at = mix(from, to, part).add(0.4 * Math.sin(i + shake * 9), -sag * Math.sin(part * Math.PI), 0);
            if (at.y < 1) at = new Vec3(at.x, 1, at.z);
            if (before != null) along(solid, Solid.Kind.SMOOTH, mix(at, before, 0.5), at.subtract(before), i % 2 * Math.PI / 2, 1.9, 0.9, at.distanceTo(before) * 1.05, IRON[i % 2]);
            before = at;
        }
    }

    private static Vec3 flying(Vec3 from, Vec3 to, double part, double high) {
        return mix(from, to, part).add(0, high * 4 * part * (1 - part), 0);
    }

    // ---- 살인자 ----

    /** 칼이 지나간 자리와 튀는 흙, 맞았으면 피 */
    static Effect slash(boolean hit) {
        return new Sculptor(0, 0.8, (stage, t) -> {
            stage.air(solid -> {
                if (hit) burst(solid, Solid.Kind.SMOOTH, new Vec3(1, 14, -26), t, 26, BLOOD, 40, 60, 1.8, 0.7, 0);
                burst(solid, Solid.Kind.SMOOTH, new Vec3(3, 1, -24), t, 16, SOIL, 50, 50, 2.4, 0.8, 4);
            });
            if (t > 0.16) return;
            List<Vec3> arc = new ArrayList<>();
            for (int i = 0; i <= 12; i++) {
                double angle = mix(2.3, -0.35, i / 12.0 * Effect.clamp((t + 0.08) / 0.12));
                arc.add(new Vec3(5 - i / 4.0, 20 + Math.sin(angle) * 24, -6 - Math.cos(angle) * 24));
            }
            stage.ribbon("sculpt_slash", arc, part -> 9, 0xFF8080, 0.8 * (1 - lin(0.04, 0.16, t)), true);
        });
    }

    /** 제물이 나올 땅이 들썩인다. */
    static Effect rumble(Vec3 place, double end) {
        return new Sculptor(0.1, end, (stage, t) -> stage.soil(ground -> {
            double grown = ease(0.1, end * 0.9, t);
            for (int i = 0; i < 14; i++) {
                double far = 11 * Math.sqrt(dice(i, 3)), hop = 1.6 * grown * Math.max(0, Math.sin(t * 34 + i * 2));
                Sculptor.block(ground, place.add(Math.sin(i * 2.4) * far, -1.4 + 2.2 * grown + hop, Math.cos(i * 2.4) * far), 0.5 * dice(i, 4) * grown, i * 2.4, 0.5 * dice(i, 5) * grown, (0.2 + 0.16 * dice(i, 6)) * grown, 0xFFFFFF);
            }
        }));
    }

    /** 땅이 터지며 솟는다. */
    static Effect erupt(Vec3 place, double from, int[] colors, int seed) {
        return new Sculptor(from, from + 1.5, (stage, now) -> {
            double t = now - from;
            stage.clods(place, t, 16, 9, seed);
            stage.air(solid -> {
                burst(solid, Solid.Kind.SMOOTH, place.add(0, 1, 0), t, 30, SOIL, 42, 76, 2.6, 1, seed + 7);
                burst(solid, Solid.Kind.GLOW, place.add(0, 1, 0), t - 0.1, 12, colors, 28, 62, 1.7, 0.9, seed + 2);
            });
        });
    }

    /** 피가 층진 기둥으로 솟고 그 속에서 제물이 밀려 올라온다. */
    static Effect spout(Vec3 place) {
        return new Sculptor(0, 1.2, (stage, t) -> stage.soil(solid -> {
            double high = 50 * ease(0, 0.18, t) * (1 - ramp(0.35, 1, t));
            if (high < 1) return;
            for (int i = 0; i < 9; i++) {
                double up = i / 8.0, wide = 2 * Math.round((7 + 6 * Math.pow(1 - up, 3) + 4 * up * up + 1.2 * Math.sin(i * 2 + Math.floor(t * 12))) * Math.min(1, 0.4 + high / 40));
                slab(solid, Solid.Kind.SMOOTH, place.add(0, high * up + 2, 0), 0, i * 0.4 + Math.floor(t * 10) * 0.2, 0, wide, high / 8 + 1, wide, new int[]{0x680C19, 0x7B1020, 0x93182A}[(i + (int) (t * 12)) % 3]);
            }
            for (int i = 0; i < 12; i++) {
                double part = wrap(t * 1.3 + dice(i, 3), 1), angle = i * 2.4, far = 9 + 20 * part, size = 3.4 * (1 - part * 0.6);
                slab(solid, Solid.Kind.SMOOTH, place.add(Math.sin(angle) * far, Math.max(1, high + 26 * part - 74 * part * part), Math.cos(angle) * far), part * 5, angle, 0, size, size, size, BLOOD[i % 3]);
            }
        }));
    }

    /** 잡은 제물의 피가 살인자에게 빨려 든다. */
    static Effect drink(Effect.Place mouth) {
        return new Sculptor(0, 1.3, (stage, t) -> stage.air(solid -> {
            burst(solid, Solid.Kind.SMOOTH, new Vec3(0, 14, 0), t, 34, BLOOD, 50, 68, 2, 0.9, 3);
            Vec3 goal = mouth.at(t);
            for (int i = 0; i < 22; i++) {
                double part = Effect.clamp((t - 0.15 - 0.4 * dice(i, 1)) / 0.6), size = 2.6 * Math.sin(part * Math.PI);
                if (part <= 0 || part >= 1 || !Quality.keeps(i)) continue;
                Vec3 at = flying(new Vec3((dice(i, 2) - 0.5) * 16, 4 + 14 * dice(i, 3), (dice(i, 4) - 0.5) * 16), goal, part * part, 4 + 6 * dice(i, 5));
                slab(solid, Solid.Kind.SMOOTH, at, part * 6, i, part * 5, size, size, size * 1.6, BLOOD[i % 3]);
            }
        }));
    }

    /** 갈고리가 손에서 떠나는 순간이 0초다. 맞으면 허리에 감겨 끌려오고, 빗나가면 땅에 박혔다가 되감긴다. */
    static Effect hook(Effect.Place hand, Effect.Place prey, Vec3 spot, boolean hit) {
        double land = 0.16, pull = 0.35, drawn = 0.85;
        return new Sculptor(0, hit ? 1.15 : 0.9, (stage, t) -> {
            Vec3 from = hand.at(t), body = prey.at(t);
            double fly = lin(0, land, t), back = hit ? 0 : ease(land + 0.16, land + 0.46, t), taut = hit ? ease(land, pull - 0.05, t) : 0;
            Vec3 stuck = spot.add(0, 1.5, 0), end = fly < 1 ? flying(from, hit ? body : stuck, fly, 7) : hit ? body : flying(stuck, from, back, 8);
            Vec3 way = end.subtract(from).normalize();
            stage.air(solid -> {
                if (back < 1) chain(solid, from, end, (fly < 1 ? 3 : hit ? 7 : 5) * (1 - taut) * (1 - back), t * (1 - taut));
                if (back < 1 && (fly < 1 || !hit)) {
                    along(solid, Solid.Kind.SMOOTH, end.add(way), way, 0, 1.5, 1.5, 5, 0xC4CCD8);
                    along(solid, Solid.Kind.SMOOTH, end.add(way.scale(3.4)).add(0, -1.8, 0), way, 0, 1.5, 4.6, 1.5, 0xC4CCD8);
                    along(solid, Solid.Kind.SMOOTH, end.add(way.scale(1.6)).add(0, -3.8, 0), way, 0, 1.3, 1.5, 3.6, 0x98162A);
                } else if (hit) {
                    for (int i = 0; i < 24; i++) {
                        double angle = i * CIRCLE / 12, far = 5.6 + 0.4 * (i / 12);
                        slab(solid, Solid.Kind.SMOOTH, body.add(Math.sin(angle) * far, i / 12 * 3 - 1.5, Math.cos(angle) * far * 0.8), 0, angle, 0, 3.2, i % 2 > 0 ? 0.9 : 1.9, i % 2 > 0 ? 1.9 : 0.9, IRON[i % 2]);
                    }
                }
                burst(solid, Solid.Kind.SMOOTH, hit ? body : stuck, t - land, hit ? 14 : 20, hit ? new int[]{0xFFF0D0, 0xC4CCD8, 0xC22838} : SOIL, 44, 40, hit ? 1.4 : 2.2, hit ? 0.4 : 0.7, 3);
            });
            // 끌려오는 길에 흙과 먼지가 인다.
            double drag = lin(pull, drawn, t);
            if (!hit || drag <= 0 || drag >= 1) return;
            stage.soil(ground -> {
                for (int i = 0; i < 8; i++) {
                    Vec3 at = new Vec3(body.x + (dice(i, 4) - 0.5) * 18, 0, body.z).add(way.multiply(1, 0, 1).scale(4 + 22 * dice(i, 5)));
                    Sculptor.block(ground, at.add(0, 2 + 10 * Math.abs(Math.sin(t * 14 + i)), 0), t * 9 + i, i, 0, 0.16, 0xFFFFFF);
                }
            });
        });
    }

    /** 상처에서 흘러나온 피 안개가 굽이치며 날아와 코로 빨려 든다. */
    static Effect scent(Effect.Place wound, Effect.Place nose) {
        return new Sculptor(0, 1.5, (stage, t) -> {
            Vec3 from = wound.at(t), to = nose.at(t);
            double head = ease(-0.05, 0.55, t), tail = ease(0.7, 1.25, t);
            if (head <= tail + 0.02) return;
            for (int i = 0; i < 3; i++) {
                List<Vec3> points = new ArrayList<>();
                for (int j = 0; j <= 24; j++) points.add(drift(from, to, mix(tail, head, j / 24.0), i, 1, t));
                double wide = new double[]{5, 3.4, 2.4}[i];
                stage.ribbon("sculpt_slash", points, part -> wide * (0.75 + 0.3 * Math.sin(part * 19 - t * 11)), BLOOD[i], 0.7, false);
            }
            for (int i = 0; i < 46; i++) {
                if (!Quality.keepsHaze(i) && i % 3 > 0) continue;
                double part = mix(tail, head, wrap(t * 0.75 + i / 46.0, 1)), size = (5 + 8 * dice(i, 5)) * Math.sin(Effect.clamp((part - tail) / (head - tail)) * Math.PI) * (1 - 0.55 * part);
                stage.plain("bloom_dust" + i % 3, 1 + 5 * dice(i, 8), drift(from, to, part, i % 3, 1.3, t).add((dice(i, 6) - 0.5) * 7, (dice(i, 7) - 0.5) * 7, 0), size).tint(BLOOD[i % 3]).alpha(0.8);
            }
            // 숨을 들이쉴 때마다 코앞의 피가 확 빨린다.
            if (t < 0.25 || t > 1) return;
            Vec3 ahead = from.subtract(to).normalize();
            stage.air(solid -> {
                for (int i = 0; i < 12; i++) {
                    double part = wrap(t * 4 + dice(i, 1) * 0.3, 1), far = 9 * (1 - part), size = 1.3 * part;
                    slab(solid, Solid.Kind.SMOOTH, to.add(ahead.scale(9 * (1 - part))).add(Math.sin(i * 2.4) * far * 0.8, Math.cos(i * 2.4) * far * 0.8, 0), i * 2.4, t * 5, 0, size, size, size * 2, BLOOD[i % 3]);
                }
            });
        });
    }

    private static Vec3 drift(Vec3 from, Vec3 to, double part, int index, double wide, double t) {
        double belly = Math.sin(part * Math.PI);
        return mix(from, to, part).add(Math.sin(part * 8.5 - t * 3.4 + index * 2.1) * 7 * belly * wide, 9 * belly * Math.sin(part * 5 + index * 1.7 - t * 1.3) + 5 * belly, 0);
    }

    /** 피 냄새를 맡는 동안 붉게 켜진 두 눈. 뛰면 눈빛과 피 안개가 뒤로 끌린다. */
    static Sculptor gaze(Effect.Place right, Effect.Place left, Effect.Place speed, BooleanSupplier lasts, double from, double to) {
        double[] over = {-1};
        return new Sculptor(from, to, (stage, now) -> {
            if (over[0] < 0 && now > from + 0.5 && !lasts.getAsBoolean()) over[0] = now;
            double t = now - from, lit = ramp(0, 0.12, t) * (1 - ramp(to - 0.4, to, now)) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.4, now - over[0])), fresh = 1 - ramp(0, 0.35, t), run = Math.min(1, speed.at(now).x);
            if (lit < 0.03) return;
            int index = 0;
            for (Effect.Place side : List.of(right, left)) {
                Vec3 eye = side.at(now);
                stage.glow(eye.add(0, 0, -1), (9 + 14 * fresh) * lit, 0xFF2838, 0.5 * lit);
                int seed = index++;
                stage.air(solid -> {
                    slab(solid, Solid.Kind.GLOW, eye, 0, 0, 0, 2 * lit, 1.5 * lit, 1.3, 0xFF4048);
                    slab(solid, Solid.Kind.GLOW, eye.add(0, 0, -0.4), 0, 0, 0, lit, 0.8 * lit, 1, 0xFFD8D0);
                });
                if (run < 0.1) continue;
                List<Vec3> points = new ArrayList<>();
                for (int j = 0; j <= 10; j++) points.add(eye.add(0, 0.5 * Math.sin(j * 0.9 - now * 22 + seed) * j * 0.22, 1 + j * 2.6 * run));
                stage.ribbon("sculpt_slash", points, part -> 2.4 * (1 - part) + 0.2, 0xE8404C, 0.8 * lit, true);
            }
            if (run < 0.3) return;
            for (int i = 0; i < 14; i++) {
                if (!Quality.keepsHaze(i) && i % 2 > 0) continue;
                double part = wrap(now * 1.6 + dice(i, 1), 1);
                stage.plain("bloom_dust" + i % 3, 1 + part * 6, new Vec3((dice(i, 2) - 0.5) * 16, 5 + 24 * dice(i, 3) + 8 * part, 6 + 38 * part * run), 7 + 6 * dice(i, 4)).tint(BLOOD[i % 3]).alpha(0.6 * lit * run * (1 - part));
            }
        });
    }

    /** 냄새를 맡힌 대상의 머리 위에서 심장처럼 뛰는 핏방울 */
    static Effect mark(Effect.Place head, BooleanSupplier lasts, double from, double to) {
        double[] over = {-1};
        double[][] layers = {{-2.6, 3.4, 1.6, 0x98162A}, {-0.8, 5, 2.2, 0xC22838}, {1.2, 3.8, 2, 0xC22838}, {2.9, 2.4, 1.6, 0xE8404C}, {4.3, 1.1, 1.4, 0xE8404C}};
        return new Sculptor(from, to, (stage, now) -> {
            if (over[0] < 0 && now > from + 0.5 && !lasts.getAsBoolean()) over[0] = now;
            double t = now - from, size = ramp(0, 0.22, t) * (1 - ramp(to - 0.4, to, now)) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.2, now - over[0]));
            if (size < 0.03) return;
            double beat = size * (1 + 0.16 * Math.pow(Math.max(0, Math.sin(now * 11)), 3)) * (1.5 - 0.5 * ramp(0.1, 0.4, t)), turn = now * 1.6;
            Vec3 at = head.at(now).add(0, Math.sin(now * 3), 0);
            stage.glow(at, 20 * beat, 0xFF2838, 0.3);
            stage.air(solid -> {
                for (double[] layer : layers) slab(solid, Solid.Kind.SMOOTH, at.add(0, layer[0] * beat, 0), 0, turn, 0, layer[1] * beat, layer[2] * beat, layer[1] * beat, (int) layer[3]);
                slab(solid, Solid.Kind.GLOW, at.add(Math.sin(turn) * -2.6 * beat, -0.3 * beat, Math.cos(turn) * -2.6 * beat), 0, turn, 0, 1.1 * beat, 1.5 * beat, 0.5, 0xFFB8BC);
            });
        });
    }

    // ---- 네크로맨서 ----

    /** 되살아날 자리에서 넋이 길게 피어오른다. */
    static Effect wisps(List<Vec3> places, double from, double to) {
        return new Sculptor(from, to, (stage, t) -> {
            double grown = ramp(from, from + 0.5, t) * (1 - ramp(to - 0.4, to, t));
            stage.soil(solid -> {
                for (int i = 0; i < places.size(); i++) {
                    for (int j = 0; j < 8; j++) {
                        double part = wrap(t * 1.1 + dice(j, i + 3), 1), angle = j * 2.4 + t, far = 8 * (1 - part * 0.4);
                        slab(solid, Solid.Kind.GLOW, places.get(i).add(Math.sin(angle) * far, 1 + 26 * part, Math.cos(angle) * far), 0, angle, 0, 1.4 * grown, 4.4 * grown * Math.sin(part * Math.PI), 1.4 * grown, SOUL[j % 3]);
                    }
                }
            });
        });
    }

    /** 앞을 막아선 소환수를 붙든 넋의 고리 */
    static Effect shield(Effect.Place body) {
        return new Sculptor(0, 0.9, (stage, t) -> stage.air(solid -> {
            Vec3 at = body.at(t);
            double shown = ramp(0, 0.1, t) * (1 - ramp(0.6, 0.9, t));
            for (int i = 0; i < 10; i++) {
                double angle = i * CIRCLE / 10 + t * 6;
                slab(solid, Solid.Kind.GLOW, at.add(Math.sin(angle) * 9, 2.5 * Math.sin(angle * 2 + t * 5), Math.cos(angle) * 9), 0, angle, 0, 3.4, 2 * shown, 1.4, SOUL[i % 3]);
            }
            burst(solid, Solid.Kind.SMOOTH, at, t - 0.08, 20, new int[]{0xC22838, 0x98162A, 0x6D9053}, 38, 40, 1.8, 0.7, 2);
        }));
    }

    /** 빠져나온 넋 셋이 휘돌아 입으로 들어간다. */
    static Effect harvest(Effect.Place mouth) {
        return new Sculptor(0, 1.6, (stage, t) -> {
            Vec3 goal = mouth.at(t);
            stage.air(solid -> {
                for (int i = 0; i < 3; i++) {
                    double part = Effect.clamp((t - i * 0.12) / 0.95);
                    if (part <= 0 || part >= 1) continue;
                    double angle = part * 5 + i * 2.1, wide = Math.sin(part * Math.PI) * 13;
                    Vec3 at = mix(new Vec3(0, 8, 0), goal, part * part).add(Math.sin(angle) * wide, 14 * Math.sin(part * Math.PI), Math.cos(angle) * wide * 0.5);
                    soul(solid, at, goal.subtract(at).normalize().add(Math.cos(angle) * 0.8, 0.3, 0), 1.9);
                }
                for (int i = 0; i < 10; i++) {
                    double part = (t - 0.95) * (0.9 + 0.5 * dice(i, 2)) / 0.6;
                    if (part > 0 && part < 1) cross(solid, goal.add(Math.sin(i * 2.4) * 12, -18 + 34 * part, Math.cos(i * 2.4) * 12), 1.1 * Math.sin(part * Math.PI), i, SOUL[i % 3]);
                }
            });
            stage.flash(goal, t - 0.95, 60, 0x3AD0F0, 0.4);
        });
    }

    /** 둘레를 돌며 떠오르는 넋 */
    static Effect haunt(double to) {
        return new Sculptor(0.2, to, (stage, t) -> stage.air(solid -> {
            for (int i = 0; i < 7; i++) {
                double part = wrap(t * 0.5 + i / 7.0, 1), angle = i * 2.4 + part * 3;
                soul(solid, new Vec3(Math.sin(angle) * 14, 3 + 44 * part, Math.cos(angle) * 14), new Vec3(Math.cos(angle), 0.8, -Math.sin(angle)), 1.1 * Math.sin(part * Math.PI) * (1 - ramp(to - 0.3, to, t)));
            }
        }));
    }

    // ---- 힐러 ----

    /** 손에서 십자들이 다친 좀비에게 날아간다. */
    static Effect heal(Effect.Place hand, Effect.Place patient) {
        return new Sculptor(0, 1.5, (stage, t) -> stage.air(solid -> {
            Vec3 from = hand.at(t), to = patient.at(t);
            for (int i = 0; i < 12; i++) {
                double part = Effect.clamp((t - i * 0.07) / 0.55);
                if (part <= 0 || part >= 1) continue;
                double angle = i * 2.4 + part * 6, wide = 5 * Math.sin(part * Math.PI);
                cross(solid, flying(from, to, part, 9).add(Math.sin(angle) * wide, Math.cos(angle) * wide, 0), 1.5 * Math.sin(part * Math.PI), t * 6 + i, GREEN[i % 3]);
            }
        }));
    }

    /** 몸을 감고 오르는 십자 */
    static Effect healed(double tall) {
        return new Sculptor(0, 1.6, (stage, t) -> {
            stage.air(solid -> {
                for (int i = 0; i < 14; i++) {
                    double part = (t - dice(i, 2) * 0.5) / 1.05, angle = i * 2.4 + part * 3;
                    if (part > 0 && part < 1) cross(solid, new Vec3(Math.sin(angle) * 11, 2 + (tall + 8) * part, Math.cos(angle) * 11), 1.3 * Math.sin(part * Math.PI), i + t, GREEN[i % 3]);
                }
            });
            stage.flash(new Vec3(0, tall / 2, 0), t, 60, 0x78F08E, 0.35);
        });
    }

    /** 후광이 머리를 떠나 시신 위에 떴다가 돌아온다. rise는 되살아나는 순간이고, 그 전만 그리거나 그 뒤만 그린다. */
    static Effect halo(Effect.Place head, Vec3 place, double leave, double rise, double from, double to) {
        return new Sculptor(from, to, (stage, now) -> {
            double t = now, go = ease(leave, leave + 0.6, t), back = ramp(rise + 0.8, rise + 1.2, t), wide = mix(9, 17, go * (1 - back)), tilt = Math.min(1, 1 - go + back);
            if (t < leave || t > rise + 1.2) return;
            Vec3 over = place.add(0, 60 + 2 * Math.sin(t * 3), 0), at = back > 0 ? mix(over, head.at(t), back) : flying(head.at(t), over, go, 14);
            stage.glow(at, 70, 0xFFD95A, 0.25);
            double shine = ramp(leave + 0.45, leave + 0.8, t) * (1 - ramp(rise + 0.6, rise + 0.9, t));
            stage.air(solid -> {
                for (int i = 0; i < 20; i++) {
                    double angle = i * CIRCLE / 20 + t * 2.4, x = Math.sin(angle) * wide, y = Math.cos(angle) * wide;
                    boolean stands = tilt > 0.5;
                    slab(solid, Solid.Kind.GLOW, at.add(x, y * tilt, y * (1 - tilt)), 0, stands ? 0 : angle, stands ? -angle : 0, wide * 0.34, 2, 2, i % 2 > 0 ? 0xFFD95A : 0xFFF2B0);
                    if (i % 5 == 0) slab(solid, Solid.Kind.GLOW, at.add(x * 1.25, y * 1.25 * tilt, y * 1.25 * (1 - tilt)), 0, stands ? 0 : angle, stands ? -angle : 0, 1.4, stands ? 5 : 1.4, stands ? 1.4 : 5, 0xFFF2B0);
                }
                // 고리 안에서 빛살이 내려오고 금빛 조각이 떠오른다.
                for (int i = 0; i < 9 && shine > 0.03; i++) {
                    double angle = i * CIRCLE / 9 + t * 0.8;
                    slab(solid, Solid.Kind.BEAM, place.add(Math.sin(angle) * wide * 0.8, 30, Math.cos(angle) * wide * 0.8), 0, angle, 0, 3.4 * shine, 60 * shine, 1, 0xC09A30);
                }
                for (int i = 0; i < 26 && shine > 0.03; i++) {
                    if (!Quality.keeps(i)) continue;
                    double part = wrap(t * 0.8 + dice(i, 2), 1), angle = i * 2.4 + part * 4;
                    slab(solid, Solid.Kind.GLOW, place.add(Math.sin(angle) * wide * 0.8, 60 * part, Math.cos(angle) * wide * 0.8), 0, angle, 0, 1.4 * shine, 4 * shine * Math.sin(part * Math.PI), 1.4 * shine, GOLD[i % 3]);
                }
            });
        });
    }

    /** 죽어 가는 힐러의 후광이 사방으로 퍼진다. */
    static Effect prayer(double burst, double reach) {
        return new Sculptor(burst - 0.05, burst + 2.3, (stage, now) -> {
            double t = now - burst, grown = ease(0, 0.75, t), far = mix(20, reach, grown), left = 1 - ramp(1, 1.5, t), high = 46 - 28 * ease(0, 0.6, t);
            stage.flash(new Vec3(0, 40, 0), t, 170, 0xFFF2B0, 0.6);
            stage.air(solid -> {
                for (int i = 0; i < 40 && left > 0.03; i++) {
                    double angle = i * CIRCLE / 40 + t * 2.6;
                    slab(solid, Solid.Kind.GLOW, around(angle, far, high + 1.5 * Math.sin(angle * 6 + t * 5)), 0, -angle, 0, far * 0.13, 2.6 * left, 2.6 * left, i % 2 > 0 ? 0xFFD95A : 0xFFF2B0);
                    if (i % 5 == 0) cross(solid, around(angle, far, high + 8), 1.8 * left, angle, GREEN[i % 3]);
                }
                for (int i = 0; i < 22; i++) {
                    double part = (t - 0.85) / 1.4 - dice(i, 2) * 0.4, angle = i * 2.4 + part * 2;
                    if (part > 0 && part < 1) cross(solid, new Vec3(Math.sin(angle) * 9, 4 + 60 * part, Math.cos(angle) * 9), 1.3 * Math.sin(part * Math.PI), i + t, i % 2 > 0 ? GREEN[0] : GOLD[1]);
                }
            });
        });
    }

    // ---- 지휘관 ----

    /** 나팔에서 앞으로 퍼져 나가는 소리 */
    static Effect horn(Effect.Place mouth) {
        return new Sculptor(0, 1.8, (stage, t) -> stage.air(solid -> {
            Vec3 from = mouth.at(t);
            for (int j = 0; j < 5; j++) {
                double part = (t - j * 0.24) / 0.7, far = 3 + 15 * part;
                if (part <= 0 || part >= 1) continue;
                for (int i = 0; i < 16; i++) {
                    double angle = i * CIRCLE / 16;
                    slab(solid, Solid.Kind.GLOW, from.add(Math.cos(angle) * far, 6 * part + Math.sin(angle) * far, -2 - 40 * part), 0, 0, angle, 0.9 * (1 - part * 0.7), far * 0.34, 1.2, i % 2 > 0 ? 0xE8A92C : 0xFFE07A);
                }
            }
        }));
    }

    /** 명령을 받고 눈에 불이 붙은 좀비. 뛰면 불꽃이 뒤로 끌린다. */
    static Sculptor blaze(Effect.Place speed, double tall, double to) {
        return new Sculptor(0, to, (stage, t) -> {
            double shown = ramp(0, 0.25, t) * (1 - ramp(to - 0.5, to, t)), run = speed.at(t).x;
            stage.air(solid -> {
                for (int side = -1; side <= 1; side += 2) flame(solid, new Vec3(side * 2, tall * 0.86, -5), 1.7 * shown, t, side);
                if (run < 0.3) return;
                for (int i = 0; i < 8; i++) {
                    double part = wrap(t * 3 + dice(i, 1), 1), size = 1.2 * shown * (1 - part);
                    slab(solid, Solid.Kind.GLOW, new Vec3((dice(i, 5) - 0.5) * 10, 5 + tall * 0.75 * dice(i, 7), 6 + 30 * part), 0, 0, 0, size, size, 11 * (1 - part), FIRE[i % 4]);
                }
            });
        });
    }

    /** 표적의 머리 위에서 창끝 넷이 돌며 조여들고 뿔 달린 해골이 불탄다. */
    static Effect doom(Effect.Place head, double hit, double to) {
        double[][] skull = {{0, 4, 9, 7, 5}, {0, -1, 6, 4, 3.6}, {-6.4, 8, 2.4, 6, 3.6}, {6.4, 8, 2.4, 6, 3.6}, {-2.4, 4.2, 2.4, 2.4, 5.4}, {2.4, 4.2, 2.4, 2.4, 5.4}};
        int[] colors = {0xF0502C, 0xF0502C, 0xFFE07A, 0xFFE07A, 0x3A0C10, 0x3A0C10};
        return new Sculptor(0, to, (stage, t) -> {
            double shown = ramp(0.1, 0.5, t) * (1 - ramp(to - 0.5, to, t)), far = mix(26, 11, ease(0.2, hit, t)), turn = t * 1.5, size = 1.2 * shown;
            Vec3 at = head.at(t).add(0, 22 - 6 * ease(hit - 0.3, hit, t) + 1.5 * Math.sin(t * 5), 0);
            stage.glow(at.add(0, 6, 0), 56 * shown, 0xFF6A3A, 0.4);
            stage.air(solid -> {
                for (int i = 0; i < 4; i++) {
                    double angle = i * CIRCLE / 4 + t * 2.2;
                    Vec3 spike = at.add(Math.sin(angle) * far, -6, Math.cos(angle) * far);
                    for (int j = 0; j < 3; j++) slab(solid, Solid.Kind.GLOW, spike.add(0, 5 - j * 3.4, 0), 0, angle, 0, (5 - j * 1.6) * shown, 3.6 * shown, 1.8 * shown, FIRE[j]);
                    flame(solid, spike.add(0, 6, 0), 2.4 * shown, t, i);
                }
                for (int i = 0; i < skull.length; i++) {
                    double[] box = skull[i];
                    slab(solid, i < 4 ? Solid.Kind.GLOW : Solid.Kind.SMOOTH, at.add(box[0] * size * Math.cos(turn), 5 + box[1] * size, -box[0] * size * Math.sin(turn)), 0, turn, 0, box[2] * size, box[3] * size, box[4] * size, colors[i]);
                }
            });
        });
    }

    /** 꽂힌 깃발이 불타고, 불길이 몸 높이로 퍼져 나간다. */
    static Effect avenge(double at, double reach) {
        return new Sculptor(0, 3.2, (stage, t) -> {
            double age = t - at, left = 1 - ramp(2.7, 3.2, t);
            stage.glow(new Vec3(0, 42, -18), 80 * ramp(0, 0.3, age) * left, 0xFF6A3A, 0.35);
            stage.clods(new Vec3(0, 0, -13), t - 0.66, 12, 6, 3);
            stage.air(solid -> {
                for (int i = 0; i < 9; i++) flame(solid, new Vec3((i - 4) * 1.8, 40 + 3 * Math.sin(i * 2), -18), 2.6 * ramp(0, 0.3, age) * left, t, i);
                for (int i = 0; i < 2; i++) {
                    double part = (age - i * 0.2) / 0.8;
                    for (int j = 0; j < 30 && part > 0 && part < 1; j++) {
                        double angle = j * CIRCLE / 30;
                        slab(solid, Solid.Kind.GLOW, around(angle, reach * part, 34 - 14 * part), 0, -angle, 0, 4 + 14 * part, 5 * (1 - part), 2, FIRE[j % 3]);
                    }
                }
            });
        });
    }

    // ---- 기마병 ----

    /** 넋들이 소용돌이치며 모여 유령 말과 기수의 모양을 이룬다. */
    static Effect gather(List<Vec3> places) {
        return new Sculptor(0, 1.3, (stage, t) -> stage.air(solid -> {
            for (int i = 0; i < places.size(); i++) {
                for (int j = 0; j < 12; j++) {
                    double part = Effect.clamp((t - i * 0.06) / 0.75 - dice(j, i) * 0.25), angle = j * 2.4 + part * 6, far = 34 * (1 - part);
                    if (part > 0 && part < 1) soul(solid, places.get(i).add(Math.sin(angle) * far, 8 + 30 * dice(j, 3), Math.cos(angle) * far), new Vec3(Math.cos(angle), 0.2, -Math.sin(angle)), 1.5 * Math.sin(part * Math.PI));
                }
            }
        }));
    }

    /** 말의 뼛조각과 넋이 흩어지고, 포효하는 순간 불길이 터진다. */
    static Effect berserk(double roar) {
        return new Sculptor(0, roar + 0.8, (stage, t) -> stage.air(solid -> {
            burst(solid, Solid.Kind.SMOOTH, new Vec3(0, 12, 6), t - 0.55, 24, new int[]{0xD8D2BA, 0xB0A88C, 0xF4F1E4, 0xFF9A3A}, 40, 46, 2.6, 0.8, 1);
            for (int i = 0; i < 14; i++) {
                double part = (t - 0.6) / 1.3 - dice(i, 2) * 0.4;
                if (part > 0 && part < 1) soul(solid, new Vec3(30 * (dice(i, 3) - 0.5), 4 + 50 * part, 34 * (dice(i, 4) - 0.5)), new Vec3(0.2 * Math.sin(i + t * 3), 1, 0), 1.1 * Math.sin(part * Math.PI));
            }
            double part = (t - roar) / 0.7;
            for (int i = 0; i < 26 && part > 0 && part < 1; i++) {
                double angle = i * CIRCLE / 26;
                slab(solid, Solid.Kind.GLOW, around(angle, 70 * part, 28), 0, -angle, 0, 5 + 9 * part, 6 * (1 - part), 2, FIRE[i % 4]);
            }
        }));
    }

    /** 광포화한 몸을 타고 오르는 불길 */
    static Sculptor fury(BooleanSupplier lasts, double from, double to) {
        double[] over = {-1};
        return new Sculptor(from, to, (stage, t) -> {
            if (over[0] < 0 && !lasts.getAsBoolean()) over[0] = t;
            double shown = ramp(from, from + 0.4, t) * (1 - ramp(to - 0.5, to, t)) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.4, t - over[0]));
            stage.air(solid -> {
                for (int i = 0; i < 9; i++) {
                    double part = wrap(t * 1.5 + i / 9.0, 1), angle = i * 2.4 + part * 2, size = 2.6 * Math.sin(part * Math.PI) * shown;
                    slab(solid, Solid.Kind.GLOW, new Vec3(Math.sin(angle) * 9, 4 + 36 * part, Math.cos(angle) * 9), 0, angle, 0, size, size * 1.8, size, FIRE[i % 4]);
                }
            });
        });
    }

    // ---- 삼지창 ----

    /** 하늘에서 내리꽂히는 벼락. 줄기에서 잔가지가 갈라진다. */
    static Effect bolt(double high, double wide) {
        return new Sculptor(0, 0.75, (stage, t) -> {
            stage.air(solid -> burst(solid, Solid.Kind.GLOW, new Vec3(0, 4, 0), t, 22, new int[]{0xFFE75A, 0xFFF6B0, 0xFFC81E}, 54, 50, 1.9, 0.7, 2));
            stage.flash(new Vec3(0, 14, 0), t, 100, 0xFFF0A0, 0.3);
            if (t > 0.34 || wrap(t * 13, 1) > 0.75) return;
            int step = (int) (t * 13) * 7;
            stage.volts(Sculptor.jag(new Vec3(8, high, -6), O, step, 7, 12), part -> wide * (1.2 - 0.4 * part), 0.4);
            for (int side = -1; side <= 1; side += 2) stage.volts(Sculptor.jag(new Vec3(4, high * (0.5 + 0.08 * side), -3), new Vec3(side * 25, high * 0.16, 7 * side), step + side + 2, 5, 7), part -> wide * 0.45, 0.25);
        });
    }

    /** 구름이 소용돌이치며 가운데로 빨려 내려온다. 바람 띠가 닿는 범위를 알려 준다. */
    static Effect storm(double reach, double end) {
        return new Sculptor(0, end, (stage, t) -> {
            double shown = ramp(0, 0.8, t) * (1 - ramp(end - 0.5, end - 0.05, t)), beat = t < 1 ? 9 : wrap(t, 1);
            stage.glow(new Vec3(0, 62, 0), 120 * shown, 0xFFD830, 0.1 + 0.2 * (beat < 0.2 ? 1 : 0));
            stage.air(solid -> {
                for (int i = 0; i < 90; i++) {
                    if (i % 5 > 0 && !Quality.keeps(i) && Quality.get() == Quality.LOW) continue;
                    double out = i / 90.0, angle = i % 3 * CIRCLE / 3 + out * 5.4 - t * 2.4, far = (4 + reach * 1.1 * Math.pow(out, 0.8)) * (0.55 + 0.45 * shown), size = (7 + 10 * out) * shown * (0.8 + 0.4 * dice(i, 2));
                    Vec3 at = new Vec3(Math.sin(angle) * far, mix(50, 78, Math.pow(out, 0.55)) + 3 * Math.sin(i * 1.7), Math.cos(angle) * far);
                    slab(solid, Solid.Kind.STONE, at, 0.1, angle, 0, size * 1.6, size * 0.62, size, out < 0.2 ? 0x2C3450 : CLOUD[Math.min(3, (int) (out * 3) + i % 2)]);
                    if (i % 15 == 0) slab(solid, Solid.Kind.GLOW, at.add(0, -5, 0), 0, angle, 0, size, 1.4, 1.6, wrap(t * 5 + i * 0.3, 1) < 0.4 ? 0xFFF6B0 : 0x8C7A3C);
                }
                for (int i = 0; i < 26; i++) {
                    double part = i / 26.0, angle = part * 11 - t * 7, far = 3 + 6 * part * part;
                    slab(solid, Solid.Kind.SMOOTH, new Vec3(Math.sin(angle) * far, 16 + 38 * part, Math.cos(angle) * far), 0, angle, 0.3, 5 * shown, 1.6 * shown, 1.6 * shown, new int[]{0x7C8AA6, 0xB8C4DC, 0x64728E}[i % 3]);
                }
                for (int j = 0; j < 3; j++) {
                    for (int i = 0; i < 9; i++) {
                        double angle = j * CIRCLE / 3 + i * 0.1 - t * 3.2, thick = 2.4 * Math.sin((i + 0.5) / 9 * Math.PI) * shown;
                        slab(solid, Solid.Kind.SMOOTH, new Vec3(Math.sin(angle) * reach, 9 + 9 * j + 2 * Math.sin(angle * 2), Math.cos(angle) * reach), 0, angle, 0, 5, thick, 1.2, j == 1 ? 0x7DFFF0 : 0xD4DCEC);
                    }
                }
            });
            if (beat < 0.25 && shown > 0.5) stage.volts(Sculptor.jag(new Vec3(0, 60, 0), new Vec3(0, 14, 0), (int) (t * 20), 6, 8), part -> 2.4, 0.3);
        });
    }
}
