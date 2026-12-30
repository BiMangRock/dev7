package levelzombies.client.fx;

import net.minecraft.world.phys.Vec3;

/** 작은 정육면체 알갱이로 그리는 이펙트. 망자의 군주의 스킬에 쓴다. 매 순간 시각만 보고 모두 새로 놓는다. */
final class Bits extends Effect {
    interface Drawing {
        void draw(Bits bits, double time);
    }

    /** 알갱이의 색들. 빛나지 않는 색은 어두운 곳에서 어둡다. */
    record Colors(boolean glows, int... values) {
        private int get(int index) {
            return values[Math.floorMod(index, values.length)];
        }
    }

    static final Colors SOUL = new Colors(true, 0x2FB4D6, 0x7DF0FF, 0xEAFFFF);
    static final Colors GREEN = new Colors(true, 0x3FBF5F, 0x9BF58A, 0xEFFFD9);
    static final Colors VOLT = new Colors(true, 0xFFD92E, 0xFFF7B0, 0xFFFFFF);
    static final Colors RED = new Colors(true, 0xB81F2C, 0xFF5A4A, 0xFFD0C0);
    static final Colors TEAL = new Colors(true, 0x3AA79C, 0x7FE0CC, 0xD8FFF4);
    static final Colors PURPLE = new Colors(true, 0xB06CFF, 0xE4BCFF, 0x6540A3);
    static final Colors GOLD = new Colors(true, 0xE8A92C, 0xFFE07A);
    static final Colors DUST = new Colors(false, 0x6C5A5C, 0x85706F, 0x54464B);
    static final Colors FLESH = new Colors(false, 0x742A3C, 0x4A6E3E, 0x5F8A4E, 0x9A4250);
    static final Colors BONE = new Colors(false, 0xD2CDB8, 0xF4F1E4, 0x9D967F);
    static final Colors CLOUD = new Colors(false, 0x5B5A78, 0x474563, 0x6F6D8E);

    private static final double CIRCLE = Math.PI * 2;
    private static final double GRAVITY = 70;

    private final Drawing drawing;
    private Painter painter;
    private double time;

    Bits(double from, double to, Drawing drawing) {
        this.from = from;
        this.to = to;
        this.drawing = drawing;
    }

    @Override
    void draw(Painter painter, double time) {
        this.painter = painter;
        this.time = time;
        painter.beginCubes();
        drawing.draw(this, time);
        painter.endCubes();
    }

    static Vec3 mix(Vec3 a, Vec3 b, double k) {
        return a.add(b.subtract(a).scale(k));
    }

    static double part(double from, double to, double time) {
        return clamp((time - from) / (to - from));
    }

    // ---- 알갱이 ----

    void put(Vec3 place, double size, Colors colors, int index, double turn) {
        if (size > 0.05) painter.cube(place, size, turn, colors.get(index), colors.glows ? 1 : painter.brightness(place));
    }

    void put(double x, double y, double z, double size, Colors colors, int index) {
        put(new Vec3(x, y, z), size, colors, index, index);
    }

    /** age초 전에 터진 뭉치 */
    void burst(Vec3 center, double age, int count, Colors colors, double power, double life, double size) {
        burst(center, age, count, colors, power, life, size, GRAVITY);
    }

    void burst(Vec3 center, double age, int count, Colors colors, double power, double life, double size, double gravity) {
        if (age < 0 || age > life) return;
        double light = colors.glows ? 1 : painter.brightness(center);
        for (int i = 0; i < count; i++) {
            double angle = random(i) * CIRCLE, rise = random(i + 50) * 1.5 - 0.3, speed = power * (0.4 + random(i + 90));
            double y = Math.max(0.6 - center.y, Math.sin(rise) * speed * age - gravity * age * age / 2);
            Vec3 place = center.add(Math.sin(angle) * Math.cos(rise) * speed * age, y, Math.cos(angle) * Math.cos(rise) * speed * age);
            painter.cube(place, size * (0.5 + random(i + 20)) * (1 - age / life), age * 5 + i, colors.get(i), light);
        }
    }

    /** 끊이지 않고 피어오르는 뭉치. rate는 1초에 터지는 횟수 */
    void steam(Vec3 center, double rate, int count, Colors colors, double power, double size) {
        double life = 1 / rate;
        for (int i = 0; i < 3; i++) burst(center, (time + i * life / 3) % life, count, colors, power, life, size);
    }

    /** 둘레를 돌며 떠오르는 영혼 */
    void souls(Vec3 center, double radius, double height, int count, Colors colors, double size) {
        for (int i = 0; i < count; i++) {
            double k = (time * 0.8 + random(i)) % 1, angle = random(i + 30) * CIRCLE + time * 1.5, far = radius * (0.6 + random(i + 60) * 0.5);
            put(center.add(Math.sin(angle) * far, k * height, Math.cos(angle) * far), size * (1 - k), colors, i, time + i);
        }
    }

    /** shown만큼 자란 줄 */
    void line(Vec3 from, Vec3 to, int count, double size, Colors colors, double shown) {
        if (shown <= 0) return;
        for (int i = 0; i <= count && i <= count * shown; i++) put(mix(from, to, i / (double) count), size, colors, i, 0);
    }

    /** 꺾이는 번개. 1초에 열두 번 모양이 바뀐다. */
    void bolt(Vec3 from, Vec3 to, int id, double size) {
        double shape = Math.floor(time * 12) * 7 + id * 31;
        int bends = Math.max(3, (int) (to.distanceTo(from) / 16));
        Vec3 last = from;
        for (int i = 1; i <= bends; i++) {
            Vec3 next = mix(from, to, i / (double) bends);
            if (i < bends) next = next.add((random(shape + i) - 0.5) * 13, (random(shape + i + 60) - 0.5) * 13, (random(shape + i + 120) - 0.5) * 13);
            line(last, next, 6, size, VOLT, 1);
            last = next;
        }
    }

    /** 바닥에 놓인 점들의 고리. spin은 1초에 도는 라디안 */
    void ring(Vec3 center, double radius, int count, double size, Colors colors, double spin) {
        if (radius < 1) return;
        for (int i = 0; i < count; i++) {
            double angle = i / (double) count * CIRCLE + time * spin;
            put(onFloor(center.add(Math.sin(angle) * radius, 0, Math.cos(angle) * radius), 1), size, colors, i, 0);
        }
    }

    Vec3 onFloor(Vec3 place, double above) {
        return new Vec3(place.x, painter.floorHeight(place) + above, place.z);
    }

    Vec3 untilWall(Vec3 from, Vec3 to) {
        return painter.untilWall(from, to);
    }

    /** 휘두른 자국 */
    void slash(Vec3 center, double age, double length, double tilt, Colors colors) {
        if (age < 0 || age > 0.32) return;
        for (int i = 0; i < 16; i++) {
            double k = i / 15.0 - 0.5, fade = 1 - age / 0.32;
            put(center.add(k * length, k * length * tilt + Math.cos(k * 3) * 5, -Math.cos(k * 3) * 5), 3.6 * fade * (1 - Math.abs(k)), colors, i, 0);
        }
    }

    /** a에서 b로 휘며 흘러가는 알갱이. k는 0에서 1까지 */
    void stream(Vec3 a, Vec3 b, double k, int count, Colors colors, double size) {
        if (k < 0 || k > 1) return;
        for (int i = 0; i < count; i++) {
            double at = clamp(k * 1.5 - random(i) * 0.5);
            if (at <= 0 || at >= 1) continue;
            put(mix(a, b, at).add((random(i + 9) - 0.5) * 14 * (1 - at), Math.sin(at * 3.1) * 14, (random(i + 5) - 0.5) * 14 * (1 - at)), size, colors, i, at * 6 + i);
        }
    }

    /** 땅이 들썩이며 퍼지는 물결 */
    void shock(Vec3 center, double radius) {
        int count = (int) Math.min(64, radius * CIRCLE / 8);
        for (int wave = 0; wave < 2; wave++) {
            double far = radius - wave * 9;
            if (far < 5) continue;
            for (int i = 0; i < count; i++) {
                double angle = i / (double) count * CIRCLE + wave * 0.1;
                Vec3 place = onFloor(center.add(Math.sin(angle) * far, 0, Math.cos(angle) * far), (wave == 0 ? 2.5 : -1) + random(i) * 2.5);
                put(place, 8, DUST, i, random(i) * 0.5);
            }
        }
        for (int i = 0; i < 40; i++) {
            double angle = random(i) * CIRCLE;
            put(onFloor(center.add(Math.sin(angle) * radius, 0, Math.cos(angle) * radius), 6 + random(i + 9) * 8), 2.2, SOUL, i, i);
        }
    }

    void cloud(Vec3 center, double radius, int count) {
        if (radius < 1) return;
        for (int i = 0; i < count; i++) {
            double angle = random(i) * CIRCLE + time * 0.5, far = Math.sqrt(random(i + 70)) * radius;
            put(center.add(Math.sin(angle) * far, (random(i + 140) - 0.5) * 14, Math.cos(angle) * far), 13 + random(i + 30) * 8, CLOUD, i, 0);
        }
    }

    /** 날아가는 것의 꼬리. path는 0에서 1까지의 진행에 따른 자리 */
    void tail(java.util.function.DoubleFunction<Vec3> path, double k, int count, double size, Colors colors) {
        if (k <= 0 || k >= 1) return;
        for (int i = 1; i < count; i++) put(path.apply(Math.max(0, k - i * 0.05)), size * (1 - i / (double) count), colors, i, i);
    }
}
