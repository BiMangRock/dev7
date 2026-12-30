package levelzombies.client.fx;

import levelzombies.client.Quality;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleUnaryOperator;

/** 이펙트 하나. 지금 시각만으로 모습이 정해진다. 길이는 1/16블록, 시간은 초다. */
abstract class Effect {
    /** 시각에 따라 움직이는 자리 */
    interface Place {
        Vec3 at(double time);
    }

    /** 입자가 지나는 길. index는 몇 번째 입자인지, age는 0에서 1까지의 나이 */
    interface Path {
        Vec3 at(int index, double age);
    }

    final Sprite sprite;
    double from;
    double to = Double.MAX_VALUE;
    double size = 16;
    double alpha = 1;

    private Effect(String sprite) {
        this.sprite = Sprite.of(sprite);
    }

    /** 그림 없이 색이나 모델로 그리는 이펙트 */
    Effect() {
        this.sprite = null;
    }

    final boolean isShown(double time) {
        return time >= from && time < to;
    }

    abstract void draw(Painter painter, double time);

    /** Painter.gather로만 그려서 앞뒤의 같은 그림과 이어 그릴 수 있는가 */
    boolean gathers() {
        return false;
    }

    /** 바닥에 눕는 그림인가. 다른 것보다 먼저 그린다. */
    final boolean isFlat() {
        return this instanceof Decal || this instanceof Lane;
    }

    // ---- 계산 ----

    static double clamp(double value) {
        return Mth.clamp(value, 0, 1);
    }

    static double lerp(double from, double to, double k) {
        return from + (to - from) * k;
    }

    /** 빨리 시작해 천천히 멈춘다. */
    private static double easeOut(double k) {
        return 1 - Math.pow(1 - clamp(k), 3);
    }

    /** 늘 같은 값이 나오는 무작위 수 */
    static double random(double seed) {
        double value = Math.sin(seed * 127.1 + 11.7) * 43758.5453;
        return value - Math.floor(value);
    }

    /** {시각, 값}을 곧게 잇는다. */
    static double track(double[][] keys, double time) {
        if (time <= keys[0][0]) return keys[0][1];
        for (int i = 1; i < keys.length; i++) {
            if (time < keys[i][0]) {
                return lerp(keys[i - 1][1], keys[i][1], (time - keys[i - 1][0]) / (keys[i][0] - keys[i - 1][0]));
            }
        }
        return keys[keys.length - 1][1];
    }

    // ---- 바닥 그림 ----

    static Decal decal(String sprite) {
        return new Decal(sprite);
    }

    static final class Decal extends Effect {
        private Place place = time -> Vec3.ZERO;
        private double grow = 0.3;
        private double spin;
        private double turn;
        private double pulse;
        private double[][] scale;
        /** 블록으로 세울 도안의 이름. 따로 정하지 않으면 그림의 이름이다. */
        private String solid;

        private Decal(String sprite) {
            super(sprite);
            solid = sprite;
        }

        /** 그림과 다른 도안으로 세운다. null이면 언제나 납작하게 그린다. */
        Decal solid(String design) {
            solid = design;
            return this;
        }

        Decal at(Vec3 local) {
            return at(time -> local);
        }

        Decal at(Place local) {
            place = local;
            return this;
        }

        Decal size(double size) {
            this.size = size;
            return this;
        }

        Decal time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        /** 다 커질 때까지의 시간 */
        Decal grow(double seconds) {
            grow = seconds;
            return this;
        }

        /** 1초에 도는 각도 */
        Decal spin(double degrees) {
            spin = degrees;
            return this;
        }

        Decal turn(double degrees) {
            turn = degrees;
            return this;
        }

        Decal pulse(double amount) {
            pulse = amount;
            return this;
        }

        Decal scale(double[]... keys) {
            scale = keys;
            return this;
        }

        Decal alpha(double alpha) {
            this.alpha = alpha;
            return this;
        }

        @Override
        void draw(Painter painter, double time) {
            double age = time - from;
            if (Solids.draw(painter, solid, this, place.at(time), turn, spin, grow, scale == null ? -1 : track(scale, time), time)) return;
            double shown = size * (scale != null ? track(scale, time) : grow == 0 ? 1 : easeOut(age / grow)) * (1 + pulse * Math.sin(age * 9));
            int frame = sprite.frames() == 1 ? 0 : (int) Math.min(sprite.frames() - 1, age / (to - from) * sprite.frames());
            painter.begin(sprite, false, false, VertexFormat.Mode.TRIANGLES);
            painter.ground(place.at(time), turn + spin * age, shown, shown * sprite.height() / sprite.width(),
                    (frame + 0.001) / sprite.frames(), (frame + 0.999) / sprite.frames(), 0.001, 0.999, alpha * clamp((to - time) / 0.2));
            painter.end();
        }
    }

    // ---- 바닥 띠 ----

    static Lane lane(String sprite, Vec3 start, Vec3 end, double width) {
        return new Lane(sprite, time -> start, time -> end, width);
    }

    static Lane lane(String sprite, Place start, Place end, double width) {
        return new Lane(sprite, start, end, width);
    }

    /** 무늬가 앞으로 흐르는 길 */
    static final class Lane extends Effect {
        private final Place start;
        private final Place end;
        private double grow = 0.35;
        private double speed = 2.5;
        private final String solid;

        private Lane(String sprite, Place start, Place end, double width) {
            super(sprite);
            solid = sprite;
            this.start = start;
            this.end = end;
            this.size = width;
        }

        Lane time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        Lane grow(double seconds) {
            grow = seconds;
            return this;
        }

        Lane speed(double speed) {
            this.speed = speed;
            return this;
        }

        @Override
        void draw(Painter painter, double time) {
            Vec3 near = start.at(time);
            Vec3 gap = end.at(time).subtract(near).multiply(1, 0, 1);
            double length = gap.length() * easeOut((time - from) / grow);
            Vec3 direction = gap.normalize();
            double turn = Math.toDegrees(Math.atan2(-direction.x, -direction.z));
            if (Solids.lane(painter, solid, this, near, turn, gap.length(), length, time)) return;
            double flow = (time - from) * speed;
            double repeats = length / (sprite.height() * size / sprite.width());
            painter.begin(sprite, false, false, VertexFormat.Mode.TRIANGLES);
            painter.ground(near.add(direction.scale(length / 2)), turn, size, length, 0.001, 0.999, flow - repeats, flow, clamp((to - time) / 0.2));
            painter.end();
        }
    }

    // ---- 광선 ----

    static Ray ray(String sprite, Place start, Place end, double width) {
        return new Ray(sprite, start, end, width);
    }

    /** 공중을 곧게 지나는 빛. 세 겹으로 엇갈린다. */
    static final class Ray extends Effect {
        private static final double GROW = 0.12;

        private final Place start;
        private final Place end;
        private double speed = 12;

        private Ray(String sprite, Place start, Place end, double width) {
            super(sprite);
            this.start = start;
            this.end = end;
            this.size = width;
        }

        Ray time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        Ray speed(double speed) {
            this.speed = speed;
            return this;
        }

        @Override
        void draw(Painter painter, double time) {
            Vec3 near = start.at(time);
            Vec3 gap = end.at(time).subtract(near).scale(easeOut((time - from) / GROW));
            double flow = (time - from) * speed;
            double repeats = gap.length() / (sprite.height() * size / sprite.width());
            painter.begin(sprite, true, false, VertexFormat.Mode.QUADS);
            painter.ray(near, gap, size, flow, flow - repeats, clamp((to - time) / 0.2));
            painter.end();
        }
    }

    // ---- 한 장짜리 판 ----

    static Sheet sheet(String sprite) {
        return new Sheet(sprite);
    }

    static final class Sheet extends Effect {
        private enum Face { CAMERA, STANDING, FIXED }

        private Place place = time -> Vec3.ZERO;
        private Face face = Face.CAMERA;
        private double yaw;
        private double loop;
        private DoubleUnaryOperator frames;
        private double[][] scale;
        private boolean throughWalls;

        private Sheet(String sprite) {
            super(sprite);
        }

        Sheet at(double x, double y, double z) {
            return at(new Vec3(x, y, z));
        }

        Sheet at(Vec3 local) {
            return at(time -> local);
        }

        Sheet at(Place local) {
            place = local;
            return this;
        }

        Sheet size(double size) {
            this.size = size;
            return this;
        }

        Sheet time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        /** 1초에 넘기는 프레임 수. 정하지 않으면 사라질 때까지 한 번 재생한다. */
        Sheet loop(double framesPerSecond) {
            loop = framesPerSecond;
            return this;
        }

        Sheet frames(double[]... keys) {
            return frames(time -> track(keys, time));
        }

        /** 시각마다 보여 줄 프레임 */
        Sheet frames(DoubleUnaryOperator frames) {
            this.frames = frames;
            return this;
        }

        Sheet frame(int frame) {
            return frames(time -> frame);
        }

        Sheet scale(double[]... keys) {
            scale = keys;
            return this;
        }

        Sheet standing() {
            face = Face.STANDING;
            return this;
        }

        Sheet facing(double yaw) {
            face = Face.FIXED;
            this.yaw = yaw;
            return this;
        }

        Sheet throughWalls() {
            throughWalls = true;
            return this;
        }

        @Override
        boolean gathers() {
            return true;
        }

        @Override
        void draw(Painter painter, double time) {
            double age = time - from;
            double progress = frames != null ? frames.applyAsDouble(time) : loop > 0 ? age * loop % sprite.frames() : age / (to - from) * sprite.frames();
            int frame = Mth.clamp((int) progress, 0, sprite.frames() - 1);
            double shown = size * (scale == null ? 1 : track(scale, time));
            painter.gather(sprite, throughWalls);
            switch (face) {
                case CAMERA -> painter.billboard(sprite, frame, place.at(time), shown, alpha);
                case STANDING -> painter.standing(sprite, frame, place.at(time), shown, alpha);
                case FIXED -> painter.fixed(sprite, frame, place.at(time), shown, yaw, alpha);
            }
        }
    }

    // ---- 빛기둥 ----

    static Pillar pillar(String color, Vec3 local, double width, double height) {
        return new Pillar("pillar_" + color, local, width, height);
    }

    static final class Pillar extends Effect {
        private static final double SPEED = 1.4;

        private final Vec3 local;
        private final double height;

        private Pillar(String sprite, Vec3 local, double width, double height) {
            super(sprite);
            this.local = local;
            this.size = width;
            this.height = height;
        }

        Pillar time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        @Override
        void draw(Painter painter, double time) {
            double k = (time - from) / (to - from);
            double flow = (time - from) * SPEED;
            painter.begin(sprite, true, false, VertexFormat.Mode.QUADS);
            painter.pillar(local, size * Math.min(1, Math.min(k * 6, (1 - k) * 3)), height * clamp(k * 5), flow, flow - height / 32, 0.6);
            painter.end();
        }
    }

    // ---- 두 자리를 잇는 줄 ----

    static Beam beam(String sprite, Place start, Place end, int count) {
        return new Beam(sprite, start, end, count);
    }

    static final class Beam extends Effect {
        private final Place start;
        private final Place end;
        private final int count;
        private double wave = 3;

        private Beam(String sprite, Place start, Place end, int count) {
            super(sprite);
            this.start = start;
            this.end = end;
            this.count = count;
            this.size = 8;
        }

        Beam time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        Beam wave(double wave) {
            this.wave = wave;
            return this;
        }

        @Override
        void draw(Painter painter, double time) {
            Vec3 a = start.at(time), b = end.at(time);
            double grown = clamp((time - from) / 0.25);
            painter.begin(sprite, false, false, VertexFormat.Mode.QUADS);
            for (int i = 0; i < count; i++) {
                double k = (i / (double) count + (time - from) * 0.6) % 1;
                if (k > grown) continue;
                Vec3 place = a.add(b.subtract(a).scale(k)).add(Math.sin(k * 9 + time * 8) * wave * 0.5,
                        Math.sin(k * Math.PI) * 4 + Math.sin(k * 12 - time * 10) * wave, 0);
                painter.billboard(sprite, (int) (time * 10 + i) % sprite.frames(), place, size, 1);
            }
            painter.end();
        }
    }

    // ---- 입자 ----

    /** count개가 from부터 to까지 나뉘어 나온다. */
    static Parts parts(String sprite, int count) {
        return new Parts(sprite, count);
    }

    static final class Parts extends Effect {
        private final int count;
        private double life = 0.8;
        /** 0보다 크면 끝없이 1초에 이만큼 나온다. */
        private double rate;
        private boolean burst;
        private Place place = time -> Vec3.ZERO;
        private Path path;
        private Vec3 spread = Vec3.ZERO;
        private Vec3 speed = Vec3.ZERO;
        private Vec3 jitter = Vec3.ZERO;
        private double gravity;
        private double framesPerSecond;

        private Parts(String sprite, int count) {
            super(sprite);
            this.count = count;
            this.size = 8;
        }

        Parts at(double x, double y, double z) {
            return at(new Vec3(x, y, z));
        }

        Parts at(Vec3 local) {
            return at(time -> local);
        }

        Parts at(Place local) {
            place = local;
            return this;
        }

        Parts path(Path path) {
            this.path = path;
            return this;
        }

        Parts size(double size) {
            this.size = size;
            return this;
        }

        Parts time(double from, double to) {
            this.from = from;
            this.to = to;
            return this;
        }

        Parts life(double seconds) {
            life = seconds;
            return this;
        }

        /** 한꺼번에 터진다. */
        Parts burst(double from) {
            burst = true;
            return time(from, from + life * 1.3);
        }

        Parts forever(double perSecond) {
            rate = perSecond;
            return this;
        }

        Parts spread(double x, double y, double z) {
            spread = new Vec3(x, y, z);
            return this;
        }

        Parts speed(double x, double y, double z) {
            speed = new Vec3(x, y, z);
            return this;
        }

        /** 입자마다 다르게 더해지는 속도 */
        Parts jitter(double x, double y, double z) {
            jitter = new Vec3(x, y, z);
            return this;
        }

        Parts gravity(double gravity) {
            this.gravity = gravity;
            return this;
        }

        Parts animate(double framesPerSecond) {
            this.framesPerSecond = framesPerSecond;
            return this;
        }

        @Override
        boolean gathers() {
            return true;
        }

        @Override
        void draw(Painter painter, double time) {
            double step = rate > 0 ? 1 / rate : Math.max(0.001, (to - from - life) / Math.max(1, count - 1));
            int first = burst ? 0 : Math.max(0, (int) Math.ceil((time - from - life) / step));
            int last = burst ? count - 1 : (int) Math.floor((time - from) / step);
            if (rate == 0) last = Math.min(last, count - 1);
            painter.gather(sprite, false);
            for (int i = first; i <= last; i++) {
                if (!Quality.keeps(i)) continue;
                double born = burst ? from + dice(i, 9) * 0.06 : from + step * i;
                double age = time - born;
                double k = age / (life * (burst ? 0.7 + 0.5 * dice(i, 8) : 1));
                if (k < 0 || k >= 1) continue;
                int frame = framesPerSecond > 0 ? (int) (age * framesPerSecond) % sprite.frames() : (int) (k * sprite.frames());
                painter.billboard(sprite, frame, path != null ? path.at(i, k) : fly(i, born, age), size, 1);
            }
        }

        private Vec3 fly(int index, double born, double age) {
            Vec3 start = place.at(born);
            return new Vec3(start.x + side(index, 0) * spread.x + (speed.x + side(index, 3) * jitter.x) * age,
                    Math.max(1, start.y + side(index, 1) * spread.y + (speed.y + side(index, 4) * jitter.y) * age - gravity * age * age / 2),
                    start.z + side(index, 2) * spread.z + (speed.z + side(index, 5) * jitter.z) * age);
        }

        private double dice(int index, int which) {
            return random(index % 9973 * 13 + which + count);
        }

        private double side(int index, int which) {
            return dice(index, which) * 2 - 1;
        }
    }
}
