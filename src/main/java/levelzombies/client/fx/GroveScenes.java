package levelzombies.client.fx;

import levelzombies.client.Quality;
import levelzombies.client.LyingView;
import levelzombies.client.mob.Flora;
import levelzombies.client.myth.Held;
import levelzombies.client.myth.Poses;
import levelzombies.grove.Beast;
import levelzombies.grove.BeastKind;
import levelzombies.grove.Dust;
import levelzombies.grove.GroveCue;
import levelzombies.grove.RootHammer;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.line;
import static levelzombies.client.fx.Garden.mixed;
import static levelzombies.client.fx.Jade.EARTH;
import static levelzombies.client.fx.Jade.J;
import static levelzombies.client.fx.Jade.MIXED;
import static levelzombies.client.fx.Jade.PALE;
import static levelzombies.client.fx.Jade.ROSE;
import static levelzombies.client.fx.Jade.SPARKS;
import static levelzombies.client.fx.Jade.around;
import static levelzombies.client.fx.Jade.at;
import static levelzombies.client.fx.Jade.fly;
import static levelzombies.client.fx.Jade.hash;
import static levelzombies.client.fx.Strokes.ramp;

/** 숲의 신수와 지팡이, 꽃가루 주머니, 뿌리 망치의 장면. 내 편의 효과는 모두 옥색이라 분홍과 주황을 쓰는 보스와 헷갈리지 않는다. */
final class GroveScenes {
    private static final double TAU = Math.PI * 2;
    private static final String ROOT = "grove/myroot";
    /** 도안의 크기를 1/16블록에 맞추는 배율 */
    private static final double ROOT_SIZE = 0.2;

    private final SceneView view;
    private final Show show;
    @Nullable
    private final Entity source;
    @Nullable
    private final Entity target;
    private final double value;
    private final List<Vec3> places;

    GroveScenes(SceneView view, Show show, @Nullable Entity source, @Nullable Entity target) {
        this.view = view;
        this.show = show;
        this.source = source;
        this.target = target;
        value = show.seconds();
        places = show.places().stream().map(view::local).toList();
    }

    // ---- 도구 ----

    private void scene(double seconds, Jade.Drawing drawing) {
        view.add(Jade.scene(seconds, drawing));
    }

    private interface Where {
        Vec3 at(Jade jade);
    }

    /** 움직이는 몹의 자리. 바닥에서 잰 높이다. */
    private Where on(@Nullable Entity entity, double height) {
        if (entity == null) return jade -> at(0, 16 * height, 0);
        Effect.Place place = view.on(entity, height);
        return jade -> place.at(0).add(0, -jade.base, 0);
    }

    /** 지팡이나 망치의 끝. 아직 그린 적이 없으면 어깨 높이 */
    private Vec3 tip(Jade jade) {
        Held held = source == null ? null : Held.of(source.getId());
        return held == null ? on(source, 1).at(jade).add(0, 4, 0) : view.local(held.tip()).add(0, -jade.base, 0);
    }

    private static boolean isGone(@Nullable Entity entity) {
        return entity == null || !entity.isAlive();
    }

    private BeastKind kind() {
        return BeastKind.values()[Math.max(0, Math.min(BeastKind.values().length - 1, (int) value))];
    }

    /** 신수를 다 감쌀 만한 높이 */
    private static double tall(BeastKind kind) {
        return switch (kind) {
            case DEER -> 62;
            case TURTLE, PEACOCK, OWL -> 52;
            default -> 46;
        };
    }

    void fill() {
        GroveCue cue = GroveCue.of(show.number());
        switch (cue) {
            case CALL_SPRING -> callSpring();
            case CALL_WILT -> callWilt();
            case BORN -> born();
            case WARP_OUT -> warpOut();
            case WARP_IN -> warpIn();
            case FALL -> fall();
            case TAUNT -> taunt();
            case TAUNTED -> taunted();
            case STAR -> star();
            case LANDED -> landed();
            case POND -> pond();
            case HEALED -> healed();
            case DOME -> dome();
            case DOME_END -> scene(0.9, (j, t) -> {
                j.ring(20 + 40 * ramp(0, 0.5, t), 1 - ramp(0.2, 0.8, t), 0);
                j.burst(at(0, 20, 0), t, 20, PALE, 34, 3, 0.8, 2.4);
            });
            case DEFLECT -> deflect();
            case CHARMED -> charmed();
            case CHARM_HIT -> smack(ROSE, 14);
            case FLOATED -> floated();
            case FLOAT_END -> floatEnd();
            case BEAM -> beam();
            case EYED -> eyed();
            case CLOUD -> cloud();
            case ASLEEP -> asleep();
            case AWAKE -> awake();
            case SNEEZE -> sneeze();
            case SPARK -> spark();
            case BOOM -> boom();
            case HEAVE -> {
                Poses.play(show.source(), Poses.Act.RAISE, 0, value);
                view.follow(show.source());
                scene(value, (j, t) -> gather(j, tip(j), t / value, 10));
            }
            case SLAM -> slam();
        }
    }

    /** 무기 끝으로 모여드는 빛 */
    private static void gather(Jade j, Vec3 at, double part, int count) {
        j.air();
        for (int i = 0; i < count; i++) {
            double p = (part * 1.6 + hash(i)) % 1, a = i * 2.4 + part * 5;
            j.bit(at.add(Math.sin(a) * 20 * (1 - p), 14 * (hash(i + 5) - 0.5) * (1 - p), Math.cos(a) * 20 * (1 - p)), 1.6 * p * (1 - ramp(0.8, 1, part)), SPARKS[i % 4], p * 6);
        }
        j.free();
    }

    /** 맞은 자리 */
    private void smack(int[] colors, int count) {
        Where hit = on(source, 0.6);
        Vec3[] where = {null};
        scene(0.7, (j, t) -> {
            if (where[0] == null) where[0] = hit.at(j);
            j.burst(where[0], t, count, colors, 34, show.source(), 0.6, 2.2);
            j.air();
            j.halo(where[0], 5 + 34 * t, 1 - ramp(0.1, 0.4, t), t);
        });
    }

    // ---- 부르기 ----

    /** 방울을 흔들면 덩굴이 자라 꽃 문이 되고, 그 속에서 신수가 튀어나온다. */
    private void callSpring() {
        Poses.play(show.source(), Poses.Act.RAISE, 0, 1.3);
        scene(value + 2.4, (j, t) -> {
            Vec3 top = tip(j);
            double out = 1 - ramp(value + 1.6, value + 2.2, t);
            j.air();
            for (int i = 0; i < 3; i++) {
                double p = (t * 1.1 + i / 3.0) % 1;
                if (t > i * 0.25 && t < 1.4) j.halo(top, 5 + 20 * p, 1 - p, p);
            }
            j.free();
            for (int n = 0; n < places.size(); n++) {
                Vec3 d = places.get(n);
                double yaw = Math.atan2(d.x, d.z);
                for (int i = 0; i < 7; i++) {
                    double p = line(0.5 + i * 0.08, 1.4 + i * 0.08, t);
                    if (p > 0 && p < 1) j.icon(i % 3 == 0 ? "note" : "petal", fly(top, at(d.x, 4, d.z), p, 26), 0.95, 1, p * 7 + i);
                }
                j.ring(d.x, d.z, 22, ramp(0.6, 1.1, t) * out, t * 0.6, 0.3);
                j.gate(d.x, d.z, 27, 60, ramp(0.7, 1.6, t) * out, t, yaw);
                for (int i = 0; i < 6; i++) {
                    double a = i / 6.0 * TAU + 0.2;
                    if (Quality.keeps(i)) j.flower(d.x + 38 * Math.sin(a), d.z + 34 * Math.cos(a), 1.1 * ramp(1.3 + i * 0.03, 1.7 + i * 0.03, t) * out, i % 2 == 0, t);
                }
            }
        });
    }

    /** 내 하트가 불꽃이 되어 날아가고, 갈라진 땅에서 신수가 솟아오른다. */
    private void callWilt() {
        Poses.play(show.source(), Poses.Act.PLANT, 0.9, 0.9);
        scene(value + 2.6, (j, t) -> {
            Vec3 top = tip(j), heart = on(source, 0.7).at(j);
            double p = line(0.1, 0.7, t), out = 1 - ramp(value + 1.8, value + 2.4, t);
            if (p > 0 && p < 1) j.icon("life", fly(heart, top, p, 8), 1.6 - 0.5 * p, 1, 0.3 * Math.sin(t * 20));
            j.air();
            if (t > 0.6 && t < 1) j.halo(top, 6 + 50 * (t - 0.6), 1 - (t - 0.6) / 0.4, t);
            j.free();
            for (int n = 0; n < places.size(); n++) {
                Vec3 d = places.get(n);
                double q = line(0.8, 1.35, t), open = ramp(1.3, 1.65, t) * out, u = t - value;
                if (q > 0 && q < 1) for (int i = 0; i < 6; i++) j.icon("wisp", fly(top, at(d.x, 2, d.z), Math.max(0, q - i * 0.05), 26), 1.6 - i * 0.2, 1 - i * 0.14, 0);
                j.rift(d.x, d.z, 34, open, t, true);
                j.orbit(d.x, d.z, 18, 38, open * (1 - ramp(value + 0.6, value + 1.4, t)), t * 1.6, 3, 28);
                for (int i = 0; i < 10; i++) {
                    double g = line(i * 0.03, 0.55 + i * 0.03, u), a = i * 2.4;
                    if (g > 0 && g < 1) j.icon("wisp", at(d.x + 15 * Math.sin(a), 60 * g, d.z + 15 * Math.cos(a)), 1.7 * (1 - 0.6 * g), 1 - g * g, 0);
                }
            }
        });
    }

    private void born() {
        boolean wilt = kind().isWilt();
        scene(1.6, (j, t) -> {
            j.burst(at(0, 4, 0), t, 40, wilt ? MIXED : SPARKS, 42, 4, 1, 2.6);
            j.ring(20 + 28 * ramp(0, 0.6, t), 1 - ramp(0.3, 0.9, t), 0);
            if (wilt) return;
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4, r = 34 * (1 - Math.pow(1 - Math.min(1, t), 2));
                j.icon("petal", at(Math.sin(a) * r, 10 + 34 * t - 22 * t * t + 6 * hash(i), Math.cos(a) * r), 0.9, 1 - ramp(1, 1.6, t), t * 6 + i);
            }
        });
    }

    // ---- 순간이동과 쓰러짐 ----

    /** 꽃잎(봄)이나 불씨(시든)가 휘감는 기둥 */
    private static void swirl(Jade j, double k, boolean wilt, double high, double t) {
        if (k <= 0.02 || k >= 0.98) return;
        for (int i = 0; i < 20; i++) {
            if (!Quality.keeps(i)) continue;
            double g = (i / 20.0 + t * 0.8) % 1, a = i * 2.4 + t * 7, r = 21 * (1 - 0.5 * g);
            j.icon(wilt ? i % 3 == 0 ? "seed" : "wisp" : "petal", at(Math.sin(a) * r, 3 + high * g, Math.cos(a) * r), 0.95, bump(0, 0.15, 0.8, 1, g) * bump(0, 0.25, 0.75, 1, k), a);
        }
    }

    private void warpOut() {
        BeastKind kind = kind();
        boolean wilt = kind.isWilt();
        double high = tall(kind);
        scene(1.1, (j, t) -> {
            double k = ramp(-0.1, 0.12, t) * (1 - ramp(0.5, 0.85, t)), shut = ramp(0, 0.32, t);
            if (wilt) j.cage(0, 0, 23, high, k, shut);
            else j.pod(0, 0, 26, high * 1.1, k, shut);
            swirl(j, line(-0.2, 1, t), wilt, high, t);
            j.burst(at(0, 14, 0), t - 0.45, 26, wilt ? SPARKS : PALE, 34, 2, 0.6, 2.2);
        });
    }

    private void warpIn() {
        BeastKind kind = kind();
        boolean wilt = kind.isWilt();
        double high = tall(kind);
        scene(1.7, (j, t) -> {
            double k = 1 - ramp(0.9, 1.5, t), shut = 1 - ramp(0.02, 0.45, t);
            if (wilt) j.cage(0, 0, 23, high, k, shut);
            else j.pod(0, 0, 26, high * 1.1, k, shut);
            swirl(j, line(-0.3, 1, t), wilt, high, t);
            j.burst(at(0, 6, 0), t, 34, wilt ? MIXED : SPARKS, 42, 4, 0.9, 2.4);
            j.ring(10 + 38 * ramp(0, 0.6, t), 1 - ramp(0.2, 0.8, t), 0);
        });
    }

    /** 꽃잎이나 재가 되어 날아가고, 그 자리에 꽃 한 송이나 씨 하나가 잠깐 남는다. */
    private void fall() {
        boolean wilt = kind().isWilt();
        scene(4.2, (j, t) -> {
            j.air();
            for (int i = 0; i < 36; i++) {
                if (!Quality.keeps(i)) continue;
                double g = line(0.8 + i * 0.02, 2.4 + i * 0.02, t), a = i * 2.4, r = 6 + 32 * g;
                if (g <= 0 || g >= 1) continue;
                Vec3 at = at(Math.sin(a) * r, 8 + 52 * g * hash(i + 2), Math.cos(a) * r);
                if (wilt) j.bit(at, 2.8 * (1 - g), new int[]{0xDFE9E8, 0x9FB0B4, 0x74F2DF}[i % 3], g * 6);
                else j.icon("petal", at, 0.95, 1 - g, g * 7 + i);
            }
            j.free();
            double s = ramp(1.4, 2, t) * (1 - ramp(3.6, 4.1, t));
            if (wilt) j.icon("seed", at(0, 9 * s, 0), 1.6 * s);
            else j.flower(0, 0, 1.6 * s, false, t);
            j.ring(11, s, t);
        });
    }

    // ---- 봄 신수 ----

    /** 앞발을 구르면 방울꽃 기둥이 솟고 소리가 물결쳐 나간다. */
    private void taunt() {
        double stomp = 1.15;
        Where head = on(source, 1.3);
        Vec3[] foot = {null};
        scene(4.4, (j, t) -> {
            Vec3 top = head.at(j), now = flat(on(source, 0).at(j));
            if (t < stomp || foot[0] == null) foot[0] = now;
            Vec3 d = foot[0];
            for (int i = 0; i < 8; i++) {
                double a = i / 8.0 * TAU + 0.3, s = 0.6 + i * 0.06;
                j.bellpost(d.x + Math.sin(a) * 34, d.z + Math.cos(a) * 34, 0.85, ramp(s, s + 0.3, t) * (1 - ramp(3.6, 4.2, t)), a, t);
            }
            j.icon("bell", top.add(0, 22 + 1.5 * Math.sin(t * 3), 0), 1.35 * ramp(0.1, 0.35, t) * (1 - ramp(3.6, 4, t)), 1, 0.45 * Math.sin(t * 17));
            double wave = t - stomp;
            if (wave > 0 && wave < 1.7) {
                for (int i = 0; i < 3; i++) {
                    double p = line(i * 0.22, 0.9 + i * 0.22, wave);
                    if (p > 0 && p < 1) j.ring(d.x, d.z, 14 + 110 * p, 1 - p, 0, 0.6);
                }
                j.kick(d.x, d.z, 22, wave / 0.8, 3, 8);
                j.burst(at(d.x, 2, d.z), wave, 26, MIXED, 34, 6, 0.8, 2.4);
            }
            for (int i = 0; i < 6; i++) {
                double p = (t * 0.8 + i / 6.0) % 1, a = i * 2.1;
                if (t < 3.6) j.icon("note", top.add(Math.sin(a) * (8 + 30 * p), 4 + 22 * p, Math.cos(a) * (8 + 26 * p)), 0.85, 1 - p, 0.4 * Math.sin(t * 7 + i));
            }
        });
    }

    private static Vec3 flat(Vec3 place) {
        return at(place.x, 0, place.z);
    }

    /** 약이 오른 적의 머리 위에 느낌표가 뜨고, 잠깐 사슴과 이어진다. */
    private void taunted() {
        view.follow(show.source());
        Where head = on(source, 1.25), deer = on(target, 1);
        scene(value, (j, t) -> {
            if (isGone(source) || isGone(target)) return;
            double k = ramp(0, 0.2, t) * (1 - ramp(value - 0.4, value, t));
            j.icon("bang", head.at(j).add(0, 7 + 1.4 * Math.sin(t * 6), 0), 0.95 * k);
            j.ring(11, k, -t);
            if (t > 1.6) return;
            Vec3 from = on(source, 0.9).at(j), to = deer.at(j);
            j.air();
            for (int i = 0; i < 8; i++) {
                double p = (i / 8.0 + t * 0.8) % 1;
                j.bit(fly(from, to, p, 10), 1.6 * k * (1 - ramp(1.1, 1.6, t)), J[i % 3], 0);
            }
            j.free();
        });
    }

    /** 별 씨앗이 날아가 별 꽃받침에 꽂힌다. */
    private void star() {
        Where from = on(source, 1), to = on(target, 0.55);
        Vec3[] line = new Vec3[2];
        scene(value + 1.5, (j, t) -> {
            if (line[0] == null) line[0] = from.at(j).add(0, 8, 0);
            if (line[1] == null || t < value) line[1] = to.at(j);
            Vec3 a = line[0], b = line[1];
            double hit = t - value;
            j.starbed(b.x, b.z, 16, ramp(0, value, t) * (1 - ramp(0.8, 1.4, hit)), 0.3 + show.target(), ramp(0, 0.1, hit));
            if (t < value) {
                double g = t / value;
                j.air();
                j.seedStar(fly(a, b, g * g, 10), 1.25, t * 14, Math.atan2(b.x - a.x, b.z - a.z) + Math.PI / 2);
                for (int i = 1; i < 9; i++) {
                    double back = Math.max(0, g - i * 0.045);
                    j.bit(fly(a, b, back * back, 10), 2.2 * (1 - i / 9.0), J[i % 3], i);
                }
                j.free();
                return;
            }
            j.burst(b, hit, 22, SPARKS, 34, show.target(), 0.7, 2.2);
            if (hit < 0.4) j.icon("star", b, 1 + 4 * hit, 1 - hit / 0.4, hit * 2);
        });
    }

    /** 내려앉은 자리마다 버섯과 꽃이 돋는다. value가 1이면 크게 뛴 것 */
    private void landed() {
        boolean big = value > 0;
        if (!big) view.weigh(SceneView.Weight.DECOR);
        int seed = show.source() * 7 + (int) (show.origin().x * 3);
        scene(big ? 4 : 2.6, (j, t) -> {
            double out = 1 - ramp(big ? 3.2 : 1.9, big ? 3.9 : 2.5, t);
            j.ring(5 + (big ? 44 : 20) * ramp(0, 0.5, t), 1 - ramp(0.2, 0.7, t), 0);
            j.burst(at(0, 1, 0), t, big ? 34 : 14, SPARKS, big ? 38 : 22, seed, 0.8, 2);
            if (!big) {
                j.mushroom(7, -5, 0.8, ramp(0, 0.3, t) * out, false);
                j.bush(-7, 4, 0.7, ramp(0.08, 0.38, t) * out, seed);
                for (int i = 0; i < 3; i++) if (Quality.keeps(i)) j.flower(Math.sin(i * 2.4 + seed) * 11, Math.cos(i * 2.4 + seed) * 11, 0.78 * ramp(i * 0.03, i * 0.03 + 0.25, t) * out, i % 2 == 0, t);
                return;
            }
            for (int i = 0; i < 8; i++) {
                double a = i / 8.0 * TAU + 0.4, k = ramp(0.05 + i * 0.05, 0.4 + i * 0.05, t) * out;
                if (i % 2 == 0) j.bush(Math.sin(a) * 40, Math.cos(a) * 40, 1.05, k, i);
                else j.mushroom(Math.sin(a) * 42, Math.cos(a) * 42, 1.1 + 0.4 * hash(i), k, i % 4 == 1);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4, r = 10 + 24 * Math.sqrt(i / 12.0);
                if (Quality.keeps(i)) j.flower(Math.sin(a) * r, Math.cos(a) * r, 0.85 * ramp(r * 0.012, r * 0.012 + 0.28, t) * out, i % 2 == 0, t);
            }
        });
    }

    /** 나를 따라다니는 연못과 잉어가 지나간 물길 */
    private void pond() {
        view.follow(show.source());
        Deque<Vec3> trail = new ArrayDeque<>();
        double[] last = {-1};
        double[] ended = {-1};
        scene(value + 0.6, (j, t) -> {
            if (ended[0] < 0 && (isGone(source) || isGone(target) || t > value)) ended[0] = t;
            double k = ramp(0, 0.7, t) * (ended[0] < 0 ? 1 : 1 - ramp(0, 0.5, t - ended[0]));
            j.pond(40, k, t);
            for (int i = 0; i < 6; i++) {
                double a = i * 1.05 + t * 0.3;
                j.pad(Math.sin(a) * 29, Math.cos(a) * 29, 6.4 * k, a, 1 + 0.5 * Math.sin(t * 1.6 + i));
            }
            j.air();
            for (int i = 0; i < 22; i++) {
                if (!Quality.keeps(i)) continue;
                double p = (t * (0.7 + 0.4 * hash(i)) + hash(i + 3)) % 1, a = i * 2.4, r = 36 * Math.sqrt(hash(i + 8));
                j.glow(Math.sin(a) * r, 50 * (1 - p), Math.cos(a) * r, 0.9 * k, 3 * k, 0.9 * k, PALE[i % 3], 0, 0, 0);
            }
            if (!isGone(target)) {
                Vec3 now = SceneView.position(target, Minecraft.getInstance().getFrameTime()).add(0, 0.5 + target.getBbHeight() * 0.4, 0);
                if (t - last[0] > 0.045) {
                    last[0] = t;
                    trail.addFirst(now);
                    if (trail.size() > 26) trail.removeLast();
                }
            }
            // 물길은 띠가 아니라 작아지는 물방울 토막으로 잇는다.
            int i = 0;
            for (Vec3 place : trail) {
                Vec3 at = view.local(place).add(0, -j.base + 1.5 * Math.sin(i * 0.9 - t * 9), 0);
                double s = (5.4 - i * 0.19) * k;
                if (i > 2) j.glow(at.x, at.y, at.z, s * 0.6, s, s * 0.6, i % 3 == 0 ? J[2] : i % 3 == 1 ? J[1] : 0x5FDED0, i * 0.5, 0, 0);
                i++;
            }
            j.free();
            for (int q = 0; q < 4; q++) {
                double p = (t * 0.55 + q / 4.0) % 1;
                j.icon("life", at(15 * Math.sin(q * 1.9 + t * 0.6), 6 + 36 * p, 15 * Math.cos(q * 1.9 + t * 0.6)), 0.8 * k * bump(0, 0.15, 0.75, 1, p));
            }
        });
    }

    private void healed() {
        view.follow(show.source());
        int count = value >= 3 ? 10 : 3;
        view.weigh(SceneView.Weight.DECOR);
        scene(1.7, (j, t) -> {
            for (int i = 0; i < count; i++) {
                double p = t * 0.8 - i * 0.05, w = 14;
                if (p > 0 && p < 1) j.icon("life", at(w * Math.sin(i * 2.4 + 1) * (0.5 + 0.5 * p), 8 + 34 * p, w * Math.cos(i * 2.4 + 1)), 0.9 * bump(0, 0.15, 0.7, 1, p));
            }
        });
    }

    // ---- 시든 신수 ----

    /** 거북의 돌판이 둘레에 솟고, 머리 위로 등딱지 무늬의 뼈대가 감싼다. */
    private void dome() {
        view.follow(show.source());
        double[] ended = {-1};
        scene(value + 0.8, (j, t) -> {
            if (ended[0] < 0 && (isGone(source) || isGone(target) || t > value)) ended[0] = t;
            double out = ended[0] < 0 ? 1 : 1 - ramp(0, 0.6, t - ended[0]);
            for (int i = 0; i < 8; i++) {
                double a = i / 8.0 * TAU + t * 0.12;
                j.shell(Math.sin(a) * 46, Math.cos(a) * 46, 14, a, ramp(0.1 + i * 0.05, 0.4 + i * 0.05, t) * out, bump(0.4, 0.5, 0.55, 0.9, t));
            }
            double up = ramp(0.3, 0.9, t) * out;
            if (up > 0.03) {
                j.air();
                for (int i = 0; i < 8; i++) {
                    double a = i / 8.0 * TAU + t * 0.12;
                    for (int q = 1; q < 6; q++) {
                        double e = q / 6.0 * Math.PI / 2, r = 46 * Math.cos(e), s = 2.2 * up * ((q + i) % 2 == 0 ? 1 : 0.7);
                        if (e / (Math.PI / 2) > up) continue;
                        j.box((q + i) % 2 == 0 ? Solid.Kind.WATER : Solid.Kind.SMOOTH, Math.sin(a) * r, 10 + 42 * Math.sin(e), Math.cos(a) * r, s, s * 2.4, s, J[(q + i) % 3], a, -e, 0);
                    }
                }
                j.halo(at(0, 10 + 42 * up, 0), 11, up, t);
                j.free();
                j.icon("shield", at(0, 60 + 1.5 * Math.sin(t * 3), 0), 0.95 * up);
            }
            j.ring(12 + 60 * ramp(0, 0.6, t), 1 - ramp(0.3, 0.8, t), 0);
        });
    }

    /** 막아 낸 자리에 등딱지가 번쩍인다. */
    private void deflect() {
        scene(0.8, (j, t) -> {
            double k = 1 - ramp(0.15, 0.55, t), s = 9 * (0.7 + 0.5 * ramp(0, 0.1, t));
            j.air();
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI / 3, r = i == 6 ? 0 : s * 0.98;
                for (int q = 0; q < 3; q++) j.glow(Math.cos(a) * r, -j.base + Math.sin(a) * r, 0, s * 0.86 * k, s * 0.5 * k, 1.4, i % 2 == 0 ? J[2] : J[0], 0, 0, q * Math.PI / 3);
            }
            j.free();
            j.burst(at(0, -j.base, 0), t, 20, SPARKS, 34, 6, 0.6, 2);
            if (t < 0.45) j.icon("crack", at(0, -j.base, -3), 1.2 + 3 * t, 1 - t / 0.45, 0);
        });
    }

    /** 뛰어넘은 자리에 등나무가 드리우고, 홀린 적의 머리 위에 하트가 뛴다. */
    private void charmed() {
        view.follow(show.source());
        Where fox = on(target, 0.8), body = on(source, 1);
        Vec3[] start = {null};
        scene(value, (j, t) -> {
            if (isGone(source)) return;
            if (start[0] == null) start[0] = fox.at(j);
            double k = ramp(0.1, 0.4, t) * (1 - ramp(value - 0.4, value, t)), beat = k * (1 + 0.16 * Math.sin(t * 9));
            if (t < 2.4) j.wisteria(20, 54, bump(0, 0.6, 1.8, 2.3, t), t);
            for (int i = 0; i < 18 && t < 1.2; i++) {
                double p = t * 1.4 - hash(i) * 0.5;
                if (p > 0 && p < 1 && Quality.keeps(i)) j.icon(i % 5 == 0 ? "heart" : "petal", fly(start[0], at(0, 24, 0), p, 14).add(0, 6 * Math.sin(p * 9 + i), 0), 0.75, 1, p * 8 + i);
            }
            Vec3 top = body.at(j);
            j.icon("heart", top.add(0, 10 + 1.6 * Math.sin(t * 4), 0), 1.2 * beat);
            for (int i = 0; i < 4; i++) {
                double p = (t * 0.5 + i / 4.0) % 1;
                j.icon("heart", at(10 * Math.sin(i * 2.4 + 1) * (0.5 + 0.5 * p), 26 + 22 * p, 10 * Math.cos(i * 2.4 + 1)), 0.6 * k * bump(0, 0.15, 0.7, 1, p));
            }
            j.ring(12, k, -t);
        });
    }

    /** 씨앗이 머리에 내려앉아 솜털이 되고, 적이 그것에 매달려 떠오른다. */
    private void floated() {
        view.follow(show.source());
        Where owl = on(target, 1);
        Vec3[] from = {null};
        scene(value + 0.3, (j, t) -> {
            if (isGone(source) || t > value) return;
            if (from[0] == null) from[0] = owl.at(j).add(0, 34, 0);
            // 장면이 떠오른 몹을 따라가므로 머리 위 자리는 바닥이 아니라 몸에서 잰다.
            double head = source.getBbHeight() * 16 - j.base, land = t - 0.4, g = ramp(0, 0.5, land), r = 12 * g;
            Vec3 top = at(0, head, 0);
            if (land < 0) {
                double p = t / 0.4;
                j.icon("seed", from[0].add(top.subtract(from[0]).scale(p)).add(5 * Math.sin(p * 5) * (1 - p), 0, 0), 1.3, 1, 0.4 * Math.sin(p * 8));
                return;
            }
            j.air();
            j.glow(0, head + 7 * g, 0, 1.1, 14 * g, 1.1, J[2], 0, 0, 0);
            j.puff(at(1.5 * Math.sin(t * 1.7), head + 14 * g + r, 0), r, t);
            for (int i = 0; i < 3; i++) {
                double p = (t * 0.8 + i / 3.0) % 1, high = -j.base;
                if (high > 5) j.halo(at(0, 2 + (high - 2) * p, 0), 12 - 5 * p, (1 - p) * 0.9, t + i);
            }
            j.free();
            j.ring(10, g, t);
        });
    }

    private void floatEnd() {
        double head = source == null ? 32 : source.getBbHeight() * 16;
        scene(1.2, (j, t) -> {
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4;
                j.icon("seed", at(Math.sin(a) * 28 * t, head - j.base + 22 + 12 * Math.cos(a * 3) * t - 10 * t * t, Math.cos(a) * 24 * t), 0.75, 1 - t / 1.2, a);
            }
            double down = t - 0.4;
            j.burst(at(0, 1, 0), down, 22, MIXED, 28, show.source(), 0.7, 2.4);
            if (down > 0) j.ring(6 + 26 * ramp(0, 0.4, down), 1 - ramp(0.2, 0.6, down), 0);
        });
    }

    /** 꼬리의 눈에서 나가는 빛. value는 몇 번째인가 */
    private void beam() {
        Where body = on(source, 0.5), to = on(target, 0.6);
        int eye = (int) value * 3 % 7;
        scene(0.5, (j, t) -> {
            if (source == null) return;
            Vec3 middle = body.at(j), hit = to.at(j), way = hit.subtract(middle).multiply(1, 0, 1).normalize(), side = at(-way.z, 0, way.x);
            double a = (eye / 6.0 - 0.5) * 2.4, k = bump(-0.02, 0.03, 0.14, 0.34, t);
            Vec3 from = middle.add(side.scale(Math.sin(a) * 26)).add(way.scale(-4)).add(0, 2 + Math.cos(a) * 28, 0);
            j.icon("eye", from, (0.6 + 0.5 * k) * (1 - ramp(0.3, 0.5, t)));
            j.air();
            j.ray(from, hit, 3.2 * k, t);
            j.halo(hit, 4 + 40 * t, 1 - ramp(0.15, 0.4, t), t);
            j.free();
            j.burst(hit, t, 12, SPARKS, 34, eye * 5, 0.45, 2);
        });
    }

    /** 공작이 노리는 적 둘레에 눈 기둥이 선다. */
    private void eyed() {
        view.follow(show.source());
        scene(value, (j, t) -> {
            if (isGone(source)) return;
            double k = ramp(0.1, 0.5, t) * (1 - ramp(value - 0.5, value, t));
            j.eye(0, 0, 15, k, t * 0.4);
            for (int i = 0; i < 4; i++) {
                double a = i / 4.0 * TAU + 0.6, s = 0.2 + i * 0.1;
                j.eyepost(Math.sin(a) * 28, Math.cos(a) * 28, 0.72, a + Math.PI, ramp(s, s + 0.35, t) * (1 - ramp(value - 0.6, value - 0.1, t)));
            }
        });
    }

    // ---- 꽃가루 주머니 ----

    private void cloud() {
        int dust = Math.max(0, Math.min(Dust.values().length - 1, (int) value));
        double life = 6;
        int puffs = Quality.get() == Quality.LOW ? 14 : Quality.get() == Quality.NORMAL ? 24 : 32;
        scene(life + 0.4, (j, t) -> {
            double k = ramp(0, 0.6, t) * (1 - ramp(life - 0.9, life, t));
            j.burst(at(0, 6, 0), t, 40, dust == 1 ? PALE : SPARKS, 44, 1, 0.9, 2.6);
            j.ring(41 * k, k, t * 0.15);
            for (int i = 0; i < puffs; i++) {
                double a = i * 2.4 + t * 0.22 * (i % 2 == 1 ? 1 : -0.6), d = 37 * Math.sqrt((i + 0.5) / puffs) * k, h = 2 + (dust == 0 ? 3 : d > 24 * k ? 5 : 9) * hash(i) + 1.2 * Math.sin(t * 1.5 + i);
                j.cloud(Math.sin(a) * d, h - 1, Math.cos(a) * d, (dust == 0 ? 0.4 : 0.55 + 0.4 * hash(i + 3)) * k * Math.sqrt(32.0 / puffs) * 0.9, dust, i);
            }
            for (int i = 0; i < 7; i++) {
                double a = i / 7.0 * TAU + 0.35, q = ramp(0.15 + i * 0.06, 0.55 + i * 0.06, t) * (1 - ramp(life - 0.9, life, t)), x = Math.sin(a) * 41, z = Math.cos(a) * 41, s = 0.8 + 0.4 * hash(i);
                if (dust == 0) j.mushroom(x, z, s * 0.75, q, i % 2 == 0);
                else if (dust == 1) j.reed(x, z, s * 1.1, q, t);
                else j.bomb(x, z, s, q, t);
            }
        });
    }

    /** 누워 자는 적 위로 달과 Z가 뜬다. */
    private void asleep() {
        LyingView.lay(show.source(), value);
        view.follow(show.source());
        scene(value, (j, t) -> {
            if (isGone(source) || !LyingView.isLying(show.source())) return;
            double k = ramp(0.2, 0.5, t) * (1 - ramp(value - 0.3, value, t));
            j.icon("moon", at(0, 30 + 1.5 * Math.sin(t * 2), 0), 1.05 * k);
            for (int i = 0; i < 3; i++) {
                double p = (t * 0.45 + i / 3.0) % 1;
                j.icon("zz", at(9 + 7 * p + 2 * Math.sin(p * 8), 22 + 30 * p, 3), (0.45 + 0.6 * p) * k, bump(0, 0.15, 0.75, 1, p), 0);
            }
            j.ring(12, k, t * 0.5);
        });
    }

    /** 자다가 두 배로 맞은 자리 */
    private void awake() {
        LyingView.rise(show.source());
        scene(0.9, (j, t) -> {
            j.burst(at(0, 12, 0), t, 30, SPARKS, 40, 3, 0.8, 2.8);
            j.icon("star", at(0, 14, 0), 1.2 + 4 * t, 1 - t / 0.9, t * 3);
            j.air();
            j.halo(at(0, 12, 0), 6 + 40 * t, 1 - ramp(0.1, 0.5, t), t);
            j.free();
        });
    }

    private void sneeze() {
        Where face = on(source, 0.85);
        Vec3[] at = {null};
        Vec3 way = source == null ? at(0, 0, 1) : view.local(source.position().add(source.getLookAngle())).subtract(view.local(source.position())).multiply(1, 0, 1).normalize();
        scene(0.7, (j, t) -> {
            if (at[0] == null) at[0] = face.at(j);
            j.icon("gust", at[0].add(way.scale(12 + 26 * t)), 0.85 + 0.7 * t, 1 - ramp(0.35, 0.7, t), 0);
            j.air();
            for (int i = 0; i < 14; i++) {
                if (!Quality.keeps(i)) continue;
                Vec3 side = at(-way.z, 0, way.x).scale(16 * (hash(i + 8) - 0.5));
                j.bit(at[0].add(way.scale(8 + 70 * t * (0.4 + hash(i)))).add(side).add(0, 30 * t * (hash(i + 3) - 0.5), 0), 2.2 * (1 - t / 0.7), PALE[i % 3], i);
            }
            j.free();
        });
    }

    /** 머리 위의 불씨 셋이 하나씩 꺼지며 셋을 센다. */
    private void spark() {
        view.follow(show.source());
        Where head = on(source, 1);
        scene(value, (j, t) -> {
            if (isGone(source)) return;
            int left = (int) Math.ceil((value - t) / value * 3);
            Vec3 top = head.at(j).add(0, 11, 0);
            for (int i = 0; i < left; i++) {
                double x = (i - (left - 1) / 2.0) * 9;
                j.icon("wisp", top.add(0, Math.sin(t * 9 + i), 0).add(across(j, x)), 1.25 * ramp(0, 0.25, t) * (1 + 0.2 * Math.sin(t * (left == 1 ? 40 : 16))));
            }
            j.ring(11, ramp(0, 0.2, t), t * 2);
        });
    }

    /** 보는 사람에게 오른쪽으로 x만큼 */
    private static Vec3 across(Jade j, double x) {
        return j.garden.across(Vec3.ZERO).scale(x);
    }

    private void boom() {
        Vec3[] at = {null};
        Where body = on(source, 0.6);
        scene(1.1, (j, t) -> {
            if (at[0] == null) at[0] = body.at(j);
            j.burst(at[0], t, 46, SPARKS, 56, show.source(), 0.9, 3.2);
            j.air();
            j.halo(at[0], 8 + 60 * t, 1 - ramp(0.2, 0.6, t), t);
            j.free();
            j.ring(8 + 50 * ramp(0, 0.5, t), 1 - ramp(0.2, 0.7, t), 0);
            j.kick(0, 0, 14, t / 0.8, 5, 7);
            if (t < 0.5) j.icon("star", at[0], 2 + 8 * t, 1 - t / 0.5, t * 3);
        });
    }

    // ---- 뿌리 망치 ----

    /** 땅에 금이 먼저 가고, 그 줄을 따라 뿌리가 솟는다. value는 단계 */
    private void slam() {
        int stage = Math.max(1, Math.min(RootHammer.STAGES, (int) value));
        boolean round = stage == RootHammer.STAGES;
        List<RootHammer.Root> roots = RootHammer.roots(stage);
        List<Vec3> spots = new ArrayList<>();
        for (RootHammer.Root root : roots) {
            double a = Math.toRadians(root.angle());
            spots.add(at(Math.sin(a) * root.far() * 16, 0, -Math.cos(a) * root.far() * 16));
        }
        // 사방에서 솟을 때는 32개가 한꺼번에 서므로 더 간단한 모양을 쓴다.
        Flora.Change shape = Flora.Change.simple(round ? 90 : 160);
        double stay = round ? 0.55 : 1.5;
        Vec3 front = round ? Vec3.ZERO : at(0, 0, -20);
        Poses.play(show.source(), Poses.Act.PLANT, 0, 0.5);
        scene(round ? 3.2 : 3, (j, t) -> {
            j.burst(at(front.x, 1, front.z), t, 40, MIXED, 42, 2, 0.9, 2.8);
            j.ring(front.x, front.z, 6 + 34 * ramp(0, 0.5, t), 1 - ramp(0.2, 0.7, t), 0, 0.8);
            j.rift(front.x, front.z, 20, ramp(0, 0.1, t) * (1 - ramp(2.2, 2.7, t)), t, false);
            j.kick(front.x, front.z, 20, t / 0.8, 1, 9);
            if (round) {
                for (int wave = 0; wave < 2; wave++) {
                    for (int q = 0; q < 3; q++) {
                        double s = 0.2 + 0.2 * q + 1.2 * wave, r = 32 + 24 * q;
                        j.ring(0, 0, r, bump(s - 0.2, s, s + 0.4, s + 0.8, t), 0, 0.9);
                        j.kick(0, 0, r, (t - s) / 0.9, wave, 11);
                    }
                }
            } else {
                double k = ramp(0, 0.3, t) * (1 - ramp(1.9, 2.5, t));
                for (int i = 0; i < roots.size(); i += 6) j.seam(0, 0, Math.PI - Math.toRadians(roots.get(i).angle()), 28, 132, k, 5, 11, i + 50);
            }
            for (int i = 0; i < roots.size(); i++) {
                double u = t - roots.get(i).delay() / 20.0;
                if (u < 0) continue;
                Vec3 at = spots.get(i);
                double y = u < 0.2 ? mixed(-34, 3, ramp(0, 0.2, u)) : u < 0.32 ? mixed(3, 0, line(0.2, 0.32, u)) : mixed(0, -36, ramp(stay, stay + 0.5, u));
                if (y > -33) {
                    j.garden.place(ROOT, ROOT, null, 0, false, 1, j.garden.land(at).add(0, y, 0), (hash(at.x + at.z * 5) - 0.5) * 0.26, hash(at.x + at.z * 3) * TAU, (hash(at.x * 2 + at.z) - 0.5) * 0.26,
                            ROOT_SIZE, ROOT_SIZE, ROOT_SIZE, shape);
                }
                if (Quality.keeps(i)) j.burst(at.add(0, 1, 0), u, 7, EARTH, 24, i, 0.6, 2.4);
            }
        });
    }

    // ---- 발밑의 고리 ----

    /** 신수마다 발밑을 도는 옥색 조각. 내 신수라는 표시라서 늘 보인다. */
    static SceneView feet(Beast beast) {
        double r = switch (beast.kind()) {
            case TURTLE -> 21;
            case OWL, KOI -> 14.5;
            case BUTTERFLY -> 13;
            default -> 17;
        };
        SceneView view = new SceneView(new Spot(beast.position(), 0, 1), beast.position(), beast.getId(), false, EffectScreen.now()).follow(beast.getId()).forever();
        return view.add(new Garden(0, Double.MAX_VALUE, (garden, time) -> {
            double k = beast.isAlive() && beast.doing() != Beast.Act.LEAVE ? ramp(0, 0.4, time) : 0;
            Jade.once(garden, j -> j.ring(r, 0.95 * k, time * 0.6));
        }));
    }
}
