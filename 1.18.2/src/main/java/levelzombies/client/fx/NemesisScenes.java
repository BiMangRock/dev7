package levelzombies.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import levelzombies.client.look.Acts;
import levelzombies.client.nemesis.Marks;
import levelzombies.nemesis.Moment;
import levelzombies.net.NemesisSync;
import levelzombies.net.Show;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.DoubleUnaryOperator;

import static levelzombies.client.fx.Strokes.ramp;
import static levelzombies.client.fx.Wear.dice;
import static levelzombies.client.fx.Wear.q;
import static levelzombies.client.fx.Wear.wrap;

/** 숙적과 동료애의 장면. 도안과 같은 순서다. 길이는 1/16블록이고, 여기서는 앞이 +Z다. */
final class NemesisScenes {
    private static final double PI = Math.PI, CIRCLE = PI * 2;
    private static final int[] SOUL = {0xE4F4FF, 0xA8D4FF, 0x6CA8F0, 0x4478CC};
    private static final int BLOOD = 0x7C1418, IRON = 0x54505A;

    private final SceneView view;
    private final Show show;
    @Nullable
    private final Entity source, target;

    NemesisScenes(SceneView view, Show show, @Nullable Entity source, @Nullable Entity target) {
        this.view = view;
        this.show = show;
        this.source = source;
        this.target = target;
    }

    // ---- 도구 ----

    private void draw(double from, double to, Wear.Drawing drawing) {
        view.add(new Wear(from, to, (w, t) -> {
            w.frame(Vec3.ZERO, 0, 1);
            drawing.draw(w, t);
        }));
    }

    /** 세계의 자리를 장면을 그리는 좌표로 */
    private static Vec3 flip(Vec3 local) {
        return new Vec3(-local.x, local.y, -local.z);
    }

    private Vec3 place(int index) {
        return index < show.places().size() ? flip(view.local(show.places().get(index))) : Vec3.ZERO;
    }

    private static Vec3 mix(Vec3 from, Vec3 to, double k) {
        return from.lerp(to, k);
    }

    /** 땅 위에서 언제나 보는 사람을 향하는 글 */
    private static final class Words extends Effect {
        private final Component text;
        private final int color;
        private final Place place;
        private final DoubleUnaryOperator size, shown;

        private Words(double from, double to, Component text, int color, Place place, DoubleUnaryOperator size, DoubleUnaryOperator shown) {
            this.from = from;
            this.to = to;
            this.text = text;
            this.color = color;
            this.place = place;
            this.size = size;
            this.shown = shown;
        }

        @Override
        void draw(Painter painter, double time) {
            double alpha = clamp(shown.applyAsDouble(time));
            if (alpha < 0.05) return;
            Vec3 at = painter.world(place.at(time)).subtract(painter.camera());
            PoseStack pose = new PoseStack();
            pose.last().pose().load(painter.matrix());
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            float scale = (float) (size.applyAsDouble(time) / 16);
            pose.scale(-scale, -scale, scale);
            Painter.solid();
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            Font font = Minecraft.getInstance().font;
            font.drawInBatch(text, -font.width(text) / 2F, -4, (int) (alpha * 255) << 24 | color, false, pose.last().pose(), buffers, false, 0, LightTexture.FULL_BRIGHT);
            buffers.endBatch();
            Painter.setUp();
        }
    }

    // ---- 동료애 ----

    /** 쓰러진 자리에서 넋이 휘돌아 날아온다. */
    void fellow() {
        double end = Math.max(0.1, show.seconds());
        Effect.Place on = source == null ? time -> flip(place(0)) : view.on(source, 0.7);
        draw(0, end + 0.35, (w, t) -> {
            // 몸이 있던 자리에서 넋이 빠져나온다.
            w.swirl(22, (i, a) -> {
                double u = t / 0.8 - dice(i, 1) * 0.3;
                if (u > 0 && u < 1) w.lit(Math.cos(a) * (3 + 9 * u), 4 + 14 * dice(i, 2) + 14 * u, Math.sin(a) * (3 + 9 * u), 1.7 * (1 - u), SOUL[1 + i % 3], q(i, t * 4, 0));
            });
            w.ember(40, 0x4C90FF, 0.5 * (1 - ramp(0.3, 0.9, t)));
            Vec3 goal = flip(on.at(t)), start = new Vec3(0, 14, 0);
            double u = ramp(0, end, t);
            for (int i = 0; i < 20; i++) {
                double v = u - i * 0.024;
                if (v <= 0 || v >= 1) continue;
                Vec3 at = fly(start, goal, v);
                w.lit(at.x, at.y, at.z, 3.2 - i * 0.14, SOUL[Math.min(3, i / 4)], q(i, t * 4, 0));
            }
            if (u <= 0 || u >= 1) return;
            Vec3 head = fly(start, goal, u);
            w.halo(head.x, head.y, head.z, 26, 0x4C90FF, 0.8);
            for (int side = -1; side <= 1; side += 2) w.lit(head.x + side * 1.6, head.y + 0.8, head.z + 1.8, 1.1, 1.3, 0.8, 0x10203C, Twist.NONE);
        });
    }

    private static Vec3 fly(Vec3 from, Vec3 to, double v) {
        double w = (1 - v) * 2.4;
        return mix(from, to, v).add(Math.sin(w * 2) * 6 * (1 - v) * Math.min(1, v * 6), 20 * Math.sin(v * PI), Math.cos(w * 2) * 5 * (1 - v) * Math.min(1, v * 6));
    }

    /** 넋이 스며드는 순간. seconds는 동료를 알아채는 거리(블록)다. */
    void gain() {
        double reach = show.seconds() * 16;
        draw(0, 1.1, (w, t) -> {
            double u = ramp(0, 0.7, t), far = 8 + reach * u;
            int count = w.near ? 44 : 24;
            for (int i = 0; i < count && u < 1; i++) {
                double a = CIRCLE * i / count;
                w.lit(Math.cos(a) * far, 0.7, Math.sin(a) * far, far * CIRCLE / count, 2.4 * (1 - u) + 0.2, 1.3, SOUL[i % 2], Twist.turn(PI / 2 - a));
            }
            w.swirl(20, (i, a) -> {
                double k = t / 0.9;
                if (k < 1) w.lit(Math.cos(a) * (9 + 4 * dice(i, 1)), 4 + k * 46 * dice(i, 2), Math.sin(a) * (9 + 4 * dice(i, 1)), 0.9, 8 * (1 - k), 0.9, SOUL[i % 3], Twist.NONE);
            });
            w.flash(0, 24, 0, t * 0.5, 20, 0xA8D4FF);
            w.ember(reach * 1.4, 0x2454B8, 0.6 * (1 - ramp(0.4, 1.1, t)));
        });
    }

    // ---- 숙적 ----

    void nemesis() {
        switch (Moment.at(show.number())) {
            case BIRTH -> birth();
            case RISE -> rise();
            case CALL -> call();
            case SLAM_READY -> slamReady();
            case SLAM -> slam();
            case WIN -> win();
            case CROW -> crow();
            case LEAVE -> leave();
            case POWER -> power();
        }
    }

    /** 쓰러진 사람의 이름이 날아와 이마의 흉터가 된다. */
    private void birth() {
        Vec3 from = target == null ? new Vec3(0, 14, 40) : flip(view.local(target.position())).add(0, 14, 0);
        Effect.Place head = source == null ? time -> new Vec3(0, 30, 0) : view.on(source, 0.9);
        if (target != null) {
            view.add(new Words(0.2, 2.4, target.getName(), 0xFF6A48, time -> {
                double go = ramp(1, 2.3, time);
                return mix(flip(from), head.at(time), go).add(0, 12 * ramp(0.2, 0.9, time) * (1 - go) + 14 * Math.sin(go * PI), 0);
            }, time -> 0.75 * (1 - 0.6 * ramp(1, 2.3, time)), time -> ramp(0.2, 0.6, time)));
        }
        draw(0.2, 3.6, (w, t) -> {
            Vec3 goal = flip(head.at(t));
            double u = ramp(0.2, 0.9, t), go = ramp(1, 2.3, t), got = ramp(2.2, 2.6, t);
            w.swirl(22, (i, a) -> {
                double k = Math.max(0, go - wrap(t * 0.8 + i / 22.0) * 0.3);
                if (go >= 1) return;
                Vec3 at = mix(from.add(0, 12, 0), goal, k);
                w.lit(at.x + Math.cos(a) * 8 * (1 - k), at.y + 14 * Math.sin(k * PI) + Math.sin(a) * 5, at.z + Math.sin(a) * 6 * (1 - k), 1.3 * u * (1 - 0.5 * k), 0xFF6A40, q(i, t * 3, 0));
            });
            if (got <= 0) return;
            w.flash(goal.x, goal.y, goal.z, (t - 2.25) * 0.35, 26, 0xFF5030);
            w.ember(56, 0xC02818, 0.7 * got * (1 - ramp(2.9, 3.6, t)));
            w.swirl(18, (i, a) -> {
                double k = (t - 2.3) / 1.2;
                if (k > 0 && k < 1) w.lit(Math.cos(a) * (6 + 12 * k), 4 + 30 * k * dice(i, 3), Math.sin(a) * (6 + 12 * k), 1.8 * (1 - k), i % 2 > 0 ? 0xFF7A38 : 0xFFB860, q(i, t * 3, 0));
            });
        });
    }

    private void rise() {
        draw(0, 1.2, (w, t) -> {
            for (int i = 0; i < 60; i++) {
                double a = i * 2.4, u = 20 + 44 * dice(i, 1);
                w.lit(Math.cos(a) * (8 + u * t), 4 + 48 * dice(i, 2) + 20 * t, Math.sin(a) * (8 + u * t), 2.6 * (1 - t / 1.2), i % 2 > 0 ? 0xFF5A30 : 0xFFC070, q(i, t * 3, 0));
            }
            w.flash(0, 24, 0, t * 0.45, 50, 0xFF7040);
            w.ember(80, 0xC03018, 0.8 * (1 - ramp(0.5, 1.2, t)));
        });
    }

    /** 이름이 불린 사람의 발밑. 그 사람을 따라다닌다. */
    private void call() {
        if (source != null) view.follow(source.getId());
        double end = show.seconds();
        draw(0, end, (w, t) -> {
            double shown = ramp(0, 0.3, t) * (1 - ramp(end - 0.5, end, t));
            for (int i = 0; i < 28; i++) {
                double a = CIRCLE * i / 28 + t;
                w.lit(Math.cos(a) * 13, 0.8, Math.sin(a) * 13, 2.6 * shown, 0.8, 1.4 * shown, 0xFF3A24, Twist.turn(PI / 2 - a));
            }
            for (int i = 0; i < 4; i++) {
                double a = CIRCLE * i / 4 - t * 1.6, far = 19 + 2 * Math.sin(t * 6);
                w.lit(Math.cos(a) * far, 0.8, Math.sin(a) * far, 1.6 * shown, 0.8, 6 * shown, 0xFF6A3A, Twist.turn(PI / 2 - a));
            }
            w.ember(46, 0xFF3018, 0.8 * shown);
        });
    }

    // ---- 결투 ----

    /** 이제 내려칠 자리에 붉은 줄이 깜빡인다. */
    private void slamReady() {
        if (source != null) Acts.ready(source.getId(), "sword_ready", 0, show.seconds());
        double length = place(0).multiply(1, 0, 1).length(), end = show.seconds();
        draw(0, end, (w, t) -> {
            double u = ramp(0, 0.35, t);
            int tiles = (int) Math.max(3, length / 5.5);
            for (int i = 0; i < tiles; i++) {
                double far = (i + 0.5) / tiles * length, blink = wrap(t * 3) < 0.6 ? 1 : 0.55;
                w.lit(0, 0.7, far, 18 * u, 0.5, length / tiles * 0.8, i % 2 > 0 ? Wear.shade(0x6A0C08, blink, 0xFF3A24) : 0xB01C14, Twist.NONE);
            }
            for (int side = -1; side <= 1; side += 2) w.lit(side * 10 * u, 0.9, length / 2, 0.9, 0.9, length * u, 0xFF6A48, Twist.NONE);
            // 치켜든 칼끝에 힘이 모인다.
            w.halo(-6, 52, 0, 30 * u, 0xFF5030, 0.8 * u);
            w.swirl(10, (i, a) -> {
                double k = wrap(t * 1.6 + i / 10.0);
                w.lit(-6 + Math.cos(a) * 14 * (1 - k), 48 + Math.sin(a * 2) * 9 * (1 - k), Math.sin(a) * 14 * (1 - k), 1.4 * k, 0xFF8A50, q(i, t, 0));
            });
        });
    }

    /** 땅이 갈라지고 칼이 박힌다. */
    private void slam() {
        if (source != null) Acts.ready(source.getId(), "stuck_ready", 0, show.seconds());
        double length = place(0).multiply(1, 0, 1).length(), end = Math.max(0.6, show.seconds());
        Shock.jolt(show.origin(), 0.5);
        draw(0, end + 0.7, (w, t) -> {
            double k = 1 - ramp(end, end + 0.7, t);
            for (int i = 0; i < 9; i++) {
                double high = (4 + 7 * dice(i, 3)) * Math.min(1, t * 9) * k;
                if (high > 0.2) w.box((dice(i, 1) - 0.5) * 11, high / 2 - 1, length * (i + 0.8) / 9.5, 3.4, high, 5, new int[]{0x4A4A58, 0x5C5C6C, 0x3C3C48}[i % 3], q(0.6 * (dice(i, 4) - 0.5), i, 0.3 * (dice(i, 2) - 0.5)));
            }
            for (int i = 0; i < 12; i++) w.lit((dice(i, 5) - 0.5) * 3, 0.5, length * (i + 0.5) / 12, 1.6 * k, 0.6, length / 12, i % 2 > 0 ? 0xFF7A38 : 0xFFC070, q(0, dice(i, 6) - 0.5, 0));
            w.swirl(34, (i, a) -> {
                double v = 12 + 26 * dice(i, 1), up = (26 + 30 * dice(i, 2)) * t - 50 * t * t;
                if (up > 0) w.box(Math.cos(a) * v * t * 1.4, up, length * 0.6 + Math.sin(a) * v * t * 1.4, 1.4 + 2 * dice(i, 3), 0x5C5C6C, q(i, t * 6, 0));
            });
            w.flash(0, 5, length * 0.6, t * 0.5, 34, 0xFFA060);
        });
        // 이때가 틈이다.
        view.add(new Words(0.15, end, new TranslatableComponent("levelzombies.nemesis.open"), 0xFFE08A, time -> new Vec3(0, 46 + 1.5 * Math.sin(time * 9), 0), time -> 0.42, time -> ramp(0.15, 0.3, time) * (1 - ramp(end - 0.25, end, time))));
    }

    /** 결투하는 동안 둘레를 도는 불의 고리. States가 서버가 보낸 자리에 그린다. */
    static void ring(Wear w, double t, Vec3 center) {
        int count = w.near ? 46 : 26;
        for (int i = 0; i < count; i++) {
            double a = CIRCLE * i / count, x = center.x + Math.cos(a) * 160, z = center.z + Math.sin(a) * 160, high = 0.7 + 0.4 * Math.sin(t * 6 + i * 2);
            for (int j = 0; j < 3; j++) {
                double u = wrap(t * 1.2 + j / 3.0 + dice(i, 1));
                w.lit(x + Math.sin(i + j * 3 + t * 4), center.y + 1 + u * 15 * high, z, 4.4 * (1 - u) + 0.4, u < 0.35 ? 0xFFD880 : u < 0.7 ? 0xFF8030 : 0xD83A18, Twist.turn(i));
            }
        }
    }

    // ---- 복수 ----

    /** 숙적이 부서지고 그 이름이 주인의 무기로 옮겨 간다. */
    private void win() {
        NemesisSync mark = source == null ? null : Marks.get(source);
        Effect.Place hand = target == null ? time -> new Vec3(0, 40, -20) : view.on(target, 0.7);
        Component foe = source == null || levelzombies.client.ClientZombies.get(source) == null ? null : levelzombies.client.ClientZombies.get(source).badge().alias();
        boolean king = mark != null && mark.stage() >= 2;
        if (foe != null) view.add(new Words(0.1, 2.8, foe, 0xFF6A48, time -> new Vec3(0, 34 + 8 * ramp(0, 0.7, time), 0), time -> 0.7, time -> ramp(0.1, 0.5, time) * (1 - ramp(1.7, 2.6, time))));
        draw(0, 3.8, (w, t) -> {
            w.swirl(130, (i, a) -> {
                double r = dice(i, 1) * 9, v = 4 + 16 * dice(i, 2), y = 4 + 30 * dice(i, 3) + (14 + 26 * dice(i, 4)) * t * 0.9 - 9 * t * t, k = 1 - ramp(0.5, 1.7, t), size = (1.4 + 2.2 * dice(i, 5)) * k;
                if (k <= 0 || y < 0) return;
                if (i % 3 > 0) w.box(Math.cos(a) * (r + v * t), y, Math.sin(a) * (r + v * t), size, i % 3 == 1 ? BLOOD : king ? IRON : 0x4A6A44, q(i, t * 4, i));
                else w.lit(Math.cos(a) * (r + v * t), y, Math.sin(a) * (r + v * t), size, 0xFF7040, q(i, t, 0));
            });
            w.flash(0, 20, 0, t * 0.4, 56, 0xFFA070);
            w.ember(90, 0xC04018, 0.8 * (1 - ramp(0.6, 1.6, t)));
            Vec3 goal = flip(hand.at(t));
            double e = ramp(1.5, 3, t);
            w.swirl(34, (i, a) -> {
                double k = Effect.clamp(e * 1.5 - dice(i, 1) * 0.5);
                if (k <= 0 || k >= 1) return;
                Vec3 at = mix(new Vec3(Math.cos(a) * 10, 40 + Math.sin(a) * 5, Math.sin(a) * 4), goal, k);
                w.lit(at.x, at.y + 10 * Math.sin(k * PI), at.z, 1.7, 0xFF8A50, q(i, t * 3, 0));
            });
            double got = ramp(2.4, 2.9, t) * (1 - ramp(3.1, 3.8, t));
            w.halo(goal.x, goal.y, goal.z, 44, 0xFF7A40, 0.8 * got);
        });
    }

    /** 까마귀가 날아와 머리 위에서 편지를 떨어뜨리고 간다. */
    private void crow() {
        draw(0, 5.6, (w, t) -> {
            double in = ramp(0, 2, t), drop = ramp(2.1, 3.4, t), away = ramp(2.5, 5.4, t);
            Vec3 at = t < 2.4 ? new Vec3(-150 * (1 - in), 62 + 46 * (1 - in) + 2 * Math.sin(t * 5), 70 * (1 - in) + 22) : new Vec3(190 * away, 62 + 70 * away + 2 * Math.sin(t * 5), 22 + 50 * away);
            double flap = Math.sin(t * CIRCLE * 2.2) * 0.8, turn = t < 2.4 ? 1.9 : 1.3, c = Math.cos(turn), s = Math.sin(turn);
            Twist facing = Twist.turn(turn);
            Limb crow = (x, y, z, wide, high, deep, color, glow, twist) -> {
                Vec3 spot = at.add(facing.at(x, y, z).scale(1.5));
                Twist way = twist == Twist.NONE ? facing : facing.then(twist);
                if (glow) w.lit(spot, wide * 1.5, high * 1.5, deep * 1.5, color, way);
                else w.box(spot, wide * 1.5, high * 1.5, deep * 1.5, color, way);
            };
            crow.put(0, 0, 0, 4.4, 4.4, 9, 0x1C1820, false, Twist.NONE);
            crow.put(0, 3, 5.4, 4, 4, 4.4, 0x1C1820, false, Twist.NONE);
            crow.put(0, 2.6, 8.6, 1.4, 1.4, 3, 0xD89A3C, false, Twist.NONE);
            crow.put(0, 0.4, -6.4, 3.4, 0.9, 5, 0x322C3A, false, Twist.NONE);
            for (int e = -1; e <= 1; e += 2) {
                crow.put(e * 2.1, 3.6, 6, 0.5, 1, 1, 0xFF3A24, true, Twist.NONE);
                Twist wing = Twist.lean(e * flap);
                Vec3 inner = wing.at(e * 4, 0, 0), outer = wing.at(e * 10, 0, 0);
                crow.put(inner.x + e * 2, inner.y + 1.4, inner.z, 8, 0.9, 6.4, 0x322C3A, false, wing);
                crow.put(outer.x + e * 2, outer.y + 1.4, outer.z, 6, 0.8, 4.6, 0x1C1820, false, wing);
            }
            if (drop <= 0) {
                crow.put(0, -5, 1, 0.8, 5.6, 8, 0xE8D6A4, false, Twist.NONE);
                return;
            }
            double fade = 1 - ramp(4.6, 5.4, t), y = 54 * (1 - drop) + 1.2;
            Twist tilt = q(-PI / 2 * ramp(0.75, 1, drop) + 0.5 * Math.sin(drop * 11) * (1 - drop), 0, 0.5 * Math.sin(drop * 8) * (1 - drop) + 0.2);
            Vec3 letter = new Vec3(6 * Math.sin(drop * 9) * (1 - drop), y, 22);
            w.box(letter, 9 * fade, 6.4 * fade, 0.7, 0xE8D6A4, tilt);
            w.box(letter.add(tilt.at(0, 0, 0.5)), 2.4 * fade, 2.4 * fade, 0.5, 0xB3201F, tilt);
            if (drop >= 1) w.halo(letter.x, 3, letter.z, 26 + 3 * Math.sin(t * 4), 0xFF5030, 0.6 * fade);
        });
    }

    private interface Limb {
        void put(double x, double y, double z, double wide, double high, double deep, int color, boolean glow, Twist twist);
    }

    /** 붉은 연기에 싸여 물러난다. */
    private void leave() {
        draw(0, 1.4, (w, t) -> w.swirl(46, (i, a) -> {
            double k = 1 - t / 1.4, far = 4 + (10 + 10 * dice(i, 1)) * t;
            w.box(Math.cos(a + t * 2) * far, 3 + 34 * dice(i, 2) + 14 * t, Math.sin(a + t * 2) * far, (2.4 + 3 * dice(i, 3)) * k, i % 3 > 0 ? 0x3A2028 : 0x5A1A1C, q(i, t * 2, i));
        }));
    }

    /** 증표를 새긴 무기가 번쩍인다. */
    private void power() {
        draw(0, 0.5, (w, t) -> {
            double u = t / 0.5;
            for (int i = 0; i < 12; i++) {
                double a = CIRCLE * i / 12;
                w.lit(Math.cos(a) * (9 + 5 * u), 20 + Math.sin(a) * (9 + 5 * u), 8, 1.8 * (1 - u), i % 2 > 0 ? 0xFF6A48 : 0xFFD8A0, q(0, 0, a));
            }
            w.halo(0, 20, 8, 30, 0xFF5030, 0.7 * (1 - u));
        });
    }
}
