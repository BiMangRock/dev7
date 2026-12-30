package levelzombies.client.fx;

import levelzombies.mob.Chloris;
import levelzombies.mob.ChlorisCue;
import levelzombies.mob.ChlorisSeed;
import levelzombies.mob.ChlorisSeed.Mood;
import levelzombies.mob.ChlorisSeed.Plant;
import levelzombies.mob.ChlorisSeed.Stage;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleFunction;

import static levelzombies.client.fx.Effect.clamp;
import static levelzombies.client.fx.Garden.GLOW;
import static levelzombies.client.fx.Garden.NONE;
import static levelzombies.client.fx.Garden.around;
import static levelzombies.client.fx.Garden.block;
import static levelzombies.client.fx.Garden.bump;
import static levelzombies.client.fx.Garden.facing;
import static levelzombies.client.fx.Garden.flat;
import static levelzombies.client.fx.Garden.mix;
import static levelzombies.client.fx.Garden.slab;
import static levelzombies.client.fx.Garden.wrap;
import static levelzombies.client.fx.Strokes.CIRCLE;
import static levelzombies.client.fx.Strokes.dice;
import static levelzombies.client.fx.Strokes.ramp;

/** 클로리스의 식물이 자라고, 예고하고, 스킬을 쓰고, 시드는 이펙트. 범위 고리는 두지 않고 몸짓과 흩날리는 것으로 알린다. */
final class PlantScenes {
    private static final int[] LEAF = {0x56B848, 0x349044, 0xC8F088}, SPORE = {0x9048CC, 0x86CC34, 0xD8FF80}, ROSY = {0xFF5C90, 0xFFA8C8, 0xFFE0EC}, FUSE = {0xFF5C50, 0xFFC848, 0xFFF0C0},
            HONEY = {0xFFC040, 0xFF80A0, 0xFFF0A0}, CUT = {0x3C9C44, 0x74C850, 0xEAFFB0}, SPAT = {0xFFC040, 0xFFF0A0, 0xFFFFFF}, SUNNY = {0xFAB81C, 0xFFD848, 0xFFFCE0}, STALK = {0x25793F, 0x43A04A, 0xB6EA80},
            RIND = {0x2F7C3C, 0xFF5C50, 0xE4FAB0}, WOOD = {0x7A5434, 0x52AA4C, 0xC8F490};
    private static final int[] DAISY = {0xFF8CB4, 0xFFD0E0, 0xFFD848, 0x3C9C44}, SUNFLOWER = {0xFFCC34, 0xFFE880, 0x7C4820, 0x50A846};
    private static final int[] MIST = {0x7830B8, 0xA860E0, 0x9048CC, 0x86CC34, 0x6020A0};
    private static final int[] PULP = {0xFF4C40, 0xE43C40, 0xFF745C}, STEAM = {0xFFB090, 0xFF745C, 0xFFE0C0}, DUST = {0x8A6038, 0xB08850, 0x6A4428, 0xD0A868};
    /** 해바라기의 회복 덩이가 덩굴을 지나가는 초 */
    private static final double FLOW = 0.35;
    /** 받침 나무 꼭대기의 높이 */
    private static final double CROWN = 45;

    private final ChlorisScenes scene;
    private final SceneView view;
    @Nullable
    private final ChlorisSeed seed;

    PlantScenes(ChlorisScenes scene) {
        this.scene = scene;
        view = scene.view;
        seed = scene.source instanceof ChlorisSeed found ? found : null;
    }

    void fill(ChlorisCue cue) {
        if (cue == ChlorisCue.CHARMED) {
            charmed();
            return;
        }
        if (seed == null) return;
        switch (cue) {
            case SPROUT -> sprout();
            case PLANT_WARN -> warn();
            case PLANT_ACT -> act();
            case CRUMBLE -> crumble();
            case PLUCKED -> plucked();
            case MELON -> burst();
            case FUSE -> fuse();
            case COIL -> coil();
            case SPORES -> scene.garden(ChlorisSeed.CLOUD_TICKS / 20.0 + 0.8, (garden, time) -> mist(garden, time, ChlorisSeed.CLOUD_TICKS / 20.0, 90, MIST));
            case HEART -> heart();
            default -> {
            }
        }
    }

    // ---- 함께 쓰는 것 ----

    private static float partial() {
        return Minecraft.getInstance().getFrameTime();
    }

    private Vec3 place(Entity entity) {
        return view.local(entity.getPosition(partial()));
    }

    private boolean stands() {
        return seed.isAlive() && !seed.isRemoved();
    }

    private double moodAge() {
        return (seed.tickCount - seed.moodStart() + partial()) / 20;
    }

    /** 범위 안의 사람들. 화면 쪽에서는 클로리스의 편이 아닌 가까운 몹으로 본다. */
    private List<LivingEntity> victims(double range) {
        return seed.level().getEntitiesOfClass(LivingEntity.class, seed.getBoundingBox().inflate(range),
                other -> other.isAlive() && !(other instanceof Enemy) && !other.isSpectator() && other.distanceToSqr(seed) < range * range);
    }

    @Nullable
    private LivingEntity nearest(double range) {
        return victims(range).stream().min(Comparator.comparingDouble(seed::distanceToSqr)).orElse(null);
    }

    /** 씨앗이 깬 뒤의 초. 다 자란 것은 자라는 시간을 더한다. */
    private double grown() {
        double age = (seed.tickCount - seed.stageStart() + partial()) / 20;
        return seed.stage() == Stage.GROWING ? age : seed.stage() == Stage.GROWN ? age + ChlorisSeed.GROW_TICKS / 20.0 : seed.stage() == Stage.WILTING ? 20 : 0;
    }

    private static int[] colors(Plant plant) {
        return switch (plant) {
            case VINE, TREE -> LEAF;
            case POISON -> SPORE;
            case CHARM -> ROSY;
            case MELON -> RIND;
            case SUN -> SUNNY;
            case TRAP -> HONEY;
        };
    }

    private static double tall(Plant plant) {
        return switch (plant) {
            case CHARM -> 40;
            case SUN -> 46;
            case TRAP -> 36;
            default -> 30;
        };
    }

    // ---- 자라기와 시들기 ----

    /** 싹이 트며 흙 부스러기가 튀고, 식물이 있는 동안 작은 흙무덤이 남는다. */
    private void sprout() {
        boolean tree = seed.plant() == Plant.TREE;
        double radius = tree ? 15 : 8;
        scene.garden(30, (garden, time) -> {
            if (!stands()) return;
            double age = grown(), risen = ramp(1.5, 2.1, age), popped = age - 1.95;
            if (risen <= 0) return;
            double shakes = tree && seed.mood() == Mood.WARN ? 0.6 * Math.abs(Math.sin(time * 30)) : 0;
            garden.soil(ground -> {
                for (int i = 0; i < 9; i++) {
                    double angle = i * CIRCLE / 9 + 0.3, size = (3 + 2.4 * dice(i, 41)) * risen * (1 - 0.45 * ramp(3, 5, age)) * (1 + shakes);
                    block(ground, around(angle, radius * 0.62 + 2 * dice(i, 42), size * 0.2 - 1), 0.3 * dice(i, 43), angle, 0.3, size / 16, size / 16, size / 16);
                    if (tree) block(ground, around(i * CIRCLE / 9 + 0.1, 20, -1.4 + 1.6 * risen), 0.4, angle, 0, 0.24 * risen * (1 + shakes), 0.24 * risen * (1 + shakes), 0.24 * risen);
                }
                if (popped > 0 && popped < 0.9) clods(ground, popped, 14, 16, 26);
            });
        });
    }

    private static void clods(Solid ground, double age, int count, double slow, double spread) {
        for (int i = 0; i < count; i++) {
            double angle = i * 2.4, far = 3 + (slow + spread * dice(i, 44)) * Math.min(age, 0.6), high = Math.max(1, 3 + 54 * dice(i, 45) * age - 92 * age * age), size = (2 + 2 * dice(i, 46)) / 16 * (1 - ramp(0.6, 0.9, age));
            block(ground, around(angle, far, high), age * 7, angle, age * 5, size, size, size);
        }
    }

    /** 바스러진 갈색 조각이 바람에 날린다. */
    private void crumble() {
        double high = tall(seed.plant());
        scene.garden(4, (garden, time) -> garden.soil(ground -> {
            for (int i = 0; i < 34; i++) {
                double age = time - 2 - dice(i, 51) * 0.8;
                if (age < 0 || age > 1.2) continue;
                double angle = i * 2.4, left = 1 - age / 1.25;
                slab(ground, new Vec3(Math.sin(angle) * 11 * dice(i, 52) + 22 * age * age, Math.max(1, high * (1 - dice(i, 51)) * 0.8 + 6 * age - 10 * age * age), Math.cos(angle) * 11 * dice(i, 53) - 8 * age),
                        age * 6, i, age * 4, 2.6 * left, 0.8, 2 * left, DUST[i % 4]);
            }
        }));
    }

    /** 부서지면 제 빛깔의 꽃잎과 잎이 고리를 이루며 흩어진다. */
    private void plucked() {
        Plant plant = seed.plant();
        double high = tall(plant) * 0.55;
        scene.garden(1.4, (garden, time) -> {
            garden.flash(new Vec3(0, high, 0), time, 60, colors(plant)[2]);
            garden.soil(ground -> {
                Snips.gust(ground, new Vec3(0, high, 0), time, 96, plant == Plant.TREE ? WOOD : colors(plant), 1.3, 36);
                Snips.gust(ground, new Vec3(0, 10, 0), time, 60, STALK, 1.1, 18);
                Snips.sparks(ground, new Vec3(0, high * 0.8, 0), time, 14, 22, colors(plant)[2], 3);
            });
        });
    }

    // ---- 예고 ----

    private void warn() {
        double lasts = seed.plant().warnTicks / 20.0;
        switch (seed.plant()) {
            case VINE -> {
                drifting(lasts, ChlorisSeed.VINE_RANGE, 34, LEAF, false);
                Vec3[] foot = {null};
                scene.garden(lasts, (garden, time) -> {
                    if (!stands()) return;
                    LivingEntity prey = nearest(ChlorisSeed.VINE_RANGE + 0.8);
                    if (prey != null) foot[0] = place(prey);
                    if (foot[0] != null) for (int late = 0; late < 2; late++) creeper(garden, foot[0], 0.2 * ramp(0.15 + 0.22 * late, 1, time), late, 0, 0, time);
                });
            }
            case POISON -> {
                drifting(lasts, ChlorisSeed.POISON_RANGE, 44, SPORE, false);
                scene.garden(lasts, (garden, time) -> {
                    if (!stands()) return;
                    double full = time / lasts;
                    garden.glow(new Vec3(0, 11, 0), 60 * full, 0xB0FF50, 0.5 * full);
                    garden.soil(ground -> {
                        for (int i = 0; i < 14; i++) {
                            double left = 1 - wrap(full * 2 + dice(i, 7), 1), angle = i * 2.4;
                            slab(ground, around(angle, 9 + 30 * left, 4 + 12 * dice(i, 8)), time * 4, angle, 0, 1.6 * left, 1.6 * left, 1.6 * left, 0xC4FF5C);
                        }
                    });
                });
            }
            case CHARM -> scene.garden(lasts, (garden, time) -> {
                if (!stands()) return;
                garden.glow(new Vec3(0, 26, 0), 60 * time / lasts, 0xFF70A8, 0.55);
                garden.soil(ground -> {
                    for (int i = 0; i < 34; i++) {
                        double part = wrap(time * 0.9 + dice(i, 2), 1), angle = i * 2.4 + part * 3, size = Math.min(1, Math.min(part * 5, (1 - part) * 5));
                        Snips.petal(ground, around(angle, 74 * Math.pow(1 - part, 1.4) + 5, 3 + 22 * part), angle + time * 4, 1.2 + time * 3 + i, 2.6, size, ROSY, i);
                    }
                });
            });
            case MELON -> {
                drifting(lasts, ChlorisSeed.MELON_RANGE, 44, FUSE, true);
                smolder(lasts, 9, 26);
            }
            case TREE -> {
            }
            case SUN -> scene.garden(lasts + 0.15, (garden, time) -> {
                double shown = bump(0, 0.3, lasts - 0.1, lasts + 0.15, time);
                if (!stands()) return;
                garden.glow(new Vec3(0, 28, 0), 90 * clamp(time / lasts), 0xFFD040, 0.6 * shown);
                garden.soil(ground -> {
                    for (int i = 0; i < 9; i++) {
                        double angle = i * CIRCLE / 9 + time * 0.5, wide = (1.6 + 1.6 * dice(i, 4)) * shown / 16;
                        Vec3 at = around(angle, (14 + 5 * Math.sin(i * 2)) * 0.6, 76).scale(1 / 16.0);
                        ground.box(Solid.Kind.BEAM, at.x, at.y, at.z, wide, 110 / 16.0, wide, 0xFFD860, 0.09 * Math.cos(angle), 0, 0.09 * Math.sin(angle));
                    }
                    for (int i = 0; i < 40; i++) {
                        double part = wrap(time * 1.1 + dice(i, 5), 1), angle = i * 2.4 + part * 2, size = 2.6 * shown * Math.min(1, Math.min(part * 5, (1 - part) * 5));
                        slab(ground, around(angle, 26 * (1 - part) + 4, 27 + 60 * Math.pow(1 - part, 1.3)), time * 3, angle, 0, size, size, size, i % 3 > 0 ? 0xFFE070 : 0xFFFCE0);
                    }
                });
            });
            case TRAP -> drifting(lasts, ChlorisSeed.TRAP_RANGE, 26, HONEY, false);
        }
    }

    /** 스킬이 닿는 곳까지 가벼운 꽃잎이 떠다닌다. */
    private void drifting(double lasts, double range, int count, int[] colors, boolean spreads) {
        scene.garden(lasts + 0.4, (garden, time) -> {
            double shown = ramp(0, 0.5, time) * (1 - ramp(lasts, lasts + 0.4, time)) * (stands() ? 1 : 0);
            garden.soil(ground -> Snips.drift(ground, range * 16, count, shown, time, colors, spreads));
        });
    }

    /** 수박이 점점 빨리 두근거리고 꼭지의 불꽃이 튄다. */
    private void smolder(double lasts, double middle, double top) {
        scene.garden(lasts, (garden, time) -> {
            if (!stands()) return;
            double full = time / lasts, beat = Math.max(0, Math.sin(CIRCLE * (1.6 * time + 1.7 * time * time)));
            garden.flare(GLOW, 0, new Vec3(0, middle, 0), 40 + 50 * full * beat).tint(0xFF5030).alpha(0.12 + 0.3 * full * beat);
            garden.soil(ground -> {
                for (int i = 0; i < 10; i++) {
                    double part = wrap(time * 1.6 + dice(i, 3), 1), size = 1.5 * (1 - part) * Math.min(1, full * 4);
                    slab(ground, new Vec3(Math.sin(i * 2.4) * 5 * part, top + 14 * part, Math.cos(i * 2.4) * 5 * part), time * 5, i, 0, size, size, size, i % 3 == 0 ? 0xFFC848 : i % 3 == 1 ? 0xFF7C1C : 0xFFF8C8);
                }
            });
        });
    }

    // ---- 스킬 ----

    private void act() {
        switch (seed.plant()) {
            case VINE -> bind();
            case POISON -> {
                // 부수면 안개도 곧 걷힌다.
                double[] lasts = {3};
                scene.garden(3.8, (garden, time) -> {
                    if (!stands()) lasts[0] = Math.min(lasts[0], time);
                    mist(garden, time, lasts[0], 120, MIST);
                });
            }
            case CHARM -> scene.garden(1.2, (garden, time) -> {
                Vec3 middle = new Vec3(0, 26, 0);
                garden.flash(middle, time, 120, 0xFFA0C8);
                garden.soil(ground -> {
                    Snips.gust(ground, new Vec3(0, 16, 0), time, 164, ROSY, 1.1, 44);
                    if (time > 0.35) return;
                    for (LivingEntity victim : victims(5)) {
                        Vec3 to = place(victim).add(0, 49, 0);
                        for (int i = 0; i < 5; i++) {
                            double part = clamp(time / 0.2 - i * 0.18);
                            if (part > 0 && part < 1) Snips.heart(ground, mix(middle, to, part).add(0, 14 * Math.sin(part * Math.PI), 0), 1 - i * 0.12, facing(to.subtract(garden.eye())));
                        }
                    }
                });
            });
            case TREE -> lift();
            case SUN -> shine();
            case TRAP -> bite();
            default -> {
            }
        }
    }

    /** 두 줄기가 다리에 달라붙어 돌며 오른 뒤 꽉 조인다. 놓이면 땅의 줄기가 식물 쪽으로 물러나고 토막이 흩어진다. */
    private void bind() {
        double[] freed = {-1};
        boolean[] caught = {false};
        Vec3[] foot = {null};
        scene.garden(5, (garden, time) -> {
            LivingEntity held = seed.held();
            if (held != null) {
                caught[0] = true;
                foot[0] = place(held);
            } else if (!caught[0]) {
                LivingEntity prey = nearest(ChlorisSeed.VINE_RANGE + 0.8);
                if (prey != null && time < 0.15) foot[0] = place(prey);
            }
            if (freed[0] < 0 && (held == null && time > 0.4 || !stands())) freed[0] = time;
            if (foot[0] == null) return;
            double free = freed[0] < 0 ? -1 : time - freed[0], squeeze = 0;
            for (double at : new double[]{0.95, 1.15, 2.15, 3.15}) squeeze = Math.max(squeeze, bump(at - 0.12, at, at + 0.1, at + 0.5, time));
            for (int i = 0; i < 2; i++) {
                double late = 0.22 * i, climbed = caught[0] ? 0.8 * ramp(-0.05 + late, 0.85 + late, time) : 0;
                double tip = free > 0 ? 0.24 * (1 - ramp(0.05, 0.8, free)) : 0.2 + climbed;
                creeper(garden, foot[0], tip, i, free > 0 ? 0 : squeeze, free > 0 ? 0 : ramp(0.8 + late, 1.1 + late, time), time);
            }
            double beat = squeeze;
            garden.soil(ground -> {
                for (int i = 0; i < 3; i++) if (caught[0] && free < 0) Snips.sparks(ground, foot[0].add(0, 12, 0), time - 0.15 - i, 12, 16, 0xB8EE74, i);
                if (free > 0 && caught[0]) Snips.gust(ground, foot[0].add(0, 8, 0), free, 74, CUT, 0.9, 18);
            });
            if (free > 0 && caught[0]) snapped(garden, foot[0], free);
            else if (beat > 0.5) garden.glow(foot[0].add(0, 10, 0), 30, 0xB8EE74, 0.3 * beat);
        });
    }

    private static void snapped(Garden garden, Vec3 foot, double age) {
        garden.flash(foot.add(0, 14, 0), age, 60, 0xE8FFB0);
        if (age > 1.1) return;
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.4, high = Math.max(1.5, 3 + 16 * dice(i, 3) + 30 * age * dice(i, 4) - 80 * age * age);
            garden.prop("live_link", null, 0, false, foot.add(around(angle, 5 + 34 * age * (0.4 + dice(i, 5)), high)), age * 9 + i, angle, age * 6, 0.4 * (1 - ramp(0.75, 1.1, age)));
        }
    }

    /**
     * 사람을 감는 덩굴 한 줄기. 0에서 0.24까지는 땅을 기고, 그 뒤로는 다리에 붙어 돌며 오른다.
     *
     * @param tip   끝이 간 곳
     * @param index 0은 굵은 줄기, 1은 반대로 도는 가는 줄기
     * @param tight 조이는 정도
     * @param set   자리를 잡은 정도
     */
    private static void creeper(Garden garden, Vec3 foot, double tip, int index, double tight, double set, double time) {
        if (tip <= 0.02) return;
        double side = index == 0 ? 1 : -1, far = index == 0 ? 0 : 1.3, turns = index == 0 ? 4.4 : 3, low = index == 0 ? 1.8 : 3, high = index == 0 ? 14 : 15.5, thick = index == 0 ? 1.35 : 0.95, crawl = 0.24;
        Vec3 way = flat(foot).lengthSqr() < 1 ? new Vec3(0, 0, -1) : flat(foot).normalize(), across = new Vec3(-way.z * side, 0, way.x * side);
        DoubleFunction<Vec3> round = angle -> {
            // 네모난 다리에 맞춰 모서리가 둥근 네모로 돈다.
            double c = Math.cos(angle), s = Math.sin(angle), out = Math.pow(Math.pow(Math.abs(c), 3) + Math.pow(Math.abs(s), 3), -1 / 3.0);
            return across.scale(c * out * (4.9 + far)).add(way.scale(s * out * (3 + far)));
        };
        Vec3 from = way.scale(3).add(across.scale(4)), start = foot.add(round.apply(0));
        DoubleFunction<Vec3> path = at -> {
            double near = Math.exp((at - tip) / 0.05) * (1 - set), lead = near * (1 + 0.5 * Math.sin(time * 9 + side));
            if (at < crawl) {
                double part = at / crawl;
                Vec3 place = mix(from, start, part).add(across.scale(Math.sin(part * CIRCLE) * -3.6 * (1 - 0.35 * set) + 1.6 * Math.sin(part * Math.PI) * side));
                return new Vec3(place.x, mix(from, foot, part).y + low * part + 1.4 * (1 - part) + 1.2 * Math.abs(Math.sin(part * CIRCLE)) + 4.5 * lead, place.z);
            }
            double part = (at - crawl) / (1 - crawl), end = ramp(0.93, 1, part);
            return foot.add(round.apply(part * turns * CIRCLE).scale((1 + 0.75 * near) * (1 - 0.07 * tight) * (1 + 0.55 * end)))
                    .add(0, Mth.lerp(part, low, high) + 2.5 * lead + end * (3 + 1.2 * Math.sin(time * 4 + side)), 0);
        };
        int count = Math.max(3, (int) (110 * tip) + 1);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= count; i++) points.add(path.apply(tip * i / count));
        garden.tube("vine", points, part -> thick * (1 - 0.45 * part * tip) * (1 - 0.8 * ramp(0.9, 1, part)) * (1 + 0.1 * tight), 0, 0.8 * tip);
        // 자리를 잡은 줄기에서 잎이 돋는다.
        garden.soil(ground -> {
            for (int i = 0; i < 22; i++) {
                double at = 0.05 + i * 0.042, grown = ramp(0.04, 0.16, tip - at) * (at < crawl ? 0.8 : 1);
                if (grown <= 0) continue;
                Vec3 place = path.apply(at), out = at < crawl ? across.scale(i % 2 == 0 ? -1 : 1) : place.subtract(foot);
                double turn = Math.atan2(out.x, -out.z) + (i % 2 == 0 ? -0.7 : 0.7);
                if (side > 0 || i % 3 > 0) Snips.petal(ground, place, turn, 1.05 + 0.15 * Math.sin(time * 2.5 + i), 2 * grown, 3.6 * grown, 0.7 * grown, i % 3 > 0 ? 0x56B848 : 0x349044, 0xC8F088, 0.8);
                else Snips.flower(ground, place, 0.26 * grown, turn, DAISY, 5, 0.3);
            }
        });
    }

    /** 갓 밑에서 밀려 나와 범위 끝까지 굴러가고 바닥에 깔려 도는 안개 */
    private void mist(Garden garden, double time, double lasts, int count, int[] colors) {
        double left = 1 - ramp(lasts, lasts + 0.8, time), pushed = 1 - Math.pow(1 - clamp(time / 0.8), 3), range = ChlorisSeed.POISON_RANGE * 16;
        for (int i = 0; i < count; i++) {
            double angle = i * 2.4 + time * (0.45 + 0.3 * dice(i, 11)), far = (0.35 + 0.65 * Math.sqrt(dice(i, 12))) * range * pushed;
            double size = (6 + 8 * dice(i, 13)) * Math.min(1, time * 5) * left * (0.85 + 0.15 * Math.sin(time * 3 + i));
            garden.puff(garden.land(around(angle, far, 3 + 13 * dice(i, 14) + 2 * Math.sin(time * 2 + i) + 10 * Math.sin(pushed * Math.PI) * dice(i, 15))), size, angle, colors[i % colors.length]);
        }
        garden.soil(ground -> {
            for (int i = 0; i < 26; i++) {
                double part = wrap(time * 0.6 + dice(i, 16), 1), size = 2.6 * Math.sin(part * Math.PI) * left * Math.min(1, time * 3);
                slab(ground, around(i * 2.4, 44 * Math.sqrt(dice(i, 17)) * pushed, 3 + 22 * part), 0, i, 0, size, size, size, i % 3 > 0 ? 0xC4FF5C : 0xF4FFC0);
            }
            for (int i = 0; i < 3; i++) {
                double part = wrap(time / 1.3 + i / 3.0, 1);
                Vec3 at = around(i * 2.1 + 1 + time * 0.3, 27 * pushed, 16 + 18 * part);
                Snips.skull(ground, at, 0.95 * Math.sin(part * Math.PI) * left, facing(at.subtract(garden.eye())));
            }
            // 안개 속의 사람에게서 독 방울이 떠오른다.
            for (LivingEntity victim : victims(ChlorisSeed.POISON_RANGE)) {
                Vec3 at = place(victim);
                for (int i = 0; i < 9; i++) {
                    double part = wrap(time * 1.1 + dice(i, 21), 1), size = 2.6 * left * Math.sin(part * Math.PI);
                    slab(ground, at.add(around(i * 2.4 + time, 7, 14 + 26 * part)), 0, i, 0, size, size, size, i % 2 > 0 ? 0x86CC34 : 0xB468EC);
                }
            }
        });
    }

    /** 줄기를 감고 도는 잎바람과 함께 솟고, 다 솟으면 등불이 켜지고 잎이 진다. */
    private void lift() {
        double lasts = seed.plant().actTicks / 20.0;
        scene.garden(lasts, (garden, time) -> {
            if (!stands()) return;
            double up = bump(0.12, 0.5, 4.1, 4.8, time), high = Mth.lerp(up, 12, CROWN), burst = time - 0.12;
            garden.glow(new Vec3(0, high - 7, 0), 26 + 2 * Math.sin(time * 5), 0xFFB040, 0.4 * up);
            garden.soil(ground -> {
                if (burst > 0 && burst < 1.3) {
                    for (int i = 0; i < 30; i++) {
                        double size = (3 + 3 * dice(i, 4)) / 16 * (1 - ramp(0.8, 1.3, burst));
                        block(ground, around(i * 2.4, 9 + 34 * burst * dice(i, 2), Math.max(1.4, 4 + 90 * burst * dice(i, 3) - 110 * burst * burst)), burst * 6, i * 2.4, burst * 5, size, size, size);
                    }
                }
                ground.anchor(0, 0);
                for (int i = 0; i < 54; i++) {
                    double part = (time - 0.05 - i * 0.007) / 0.95, angle = i * 2.09 + part * 8;
                    if (part <= 0 || part >= 1) continue;
                    double size = Math.min(1, Math.min(part * 6, (1 - part) * 5));
                    Snips.petal(ground, around(angle, 17 - 5 * Math.sin(part * Math.PI), 3 + 52 * part), angle + 1.5, 1.2 + part * 5, 3.4 * size, 5.6 * size, size, i % 4 > 0 ? 0x52AA4C : 0xFFB8D0, i % 4 > 0 ? 0xC8F490 : 0xFFFFFF, 0);
                }
                for (int i = 0; i < 16 && up > 0.1; i++) {
                    double part = wrap(time * 0.3 + dice(i, 5), 1), size = Math.sin(part * Math.PI) * up;
                    Snips.petal(ground, around(i * 2.4 + part * 3, 22 + 8 * part, (high + 6) * (1 - part) + 1), i + time * 2, 1.2 + time * 2 + i, 2.6 * size, 4.2 * size, 0.8 * size, i % 2 > 0 ? 0x8CD460 : 0xFFB8D0, 0xF4FFE0, 0);
                }
                ground.free();
            });
        });
    }

    /** 덥석 문 순간의 번쩍임과, 물고 흔드는 동안 튀는 꿀 */
    private void bite() {
        double[] over = {-1};
        boolean[] caught = {false};
        Vec3[] mouth = {null};
        scene.garden(4.2, (garden, time) -> {
            LivingEntity held = seed.held();
            if (held != null) {
                caught[0] = true;
                mouth[0] = place(held).add(0, 16, 0);
            }
            if (over[0] < 0 && time > 0.4 && (held == null || !stands())) over[0] = time;
            if (!caught[0]) return;
            double age = time - 0.15, free = over[0] < 0 ? -1 : time - over[0];
            Vec3 at = mouth[0];
            garden.flash(at, age, 62, 0xFF90A0, 0.22);
            garden.soil(ground -> {
                Snips.sparks(ground, at, age, 20, 34, 0xF4E8C0, 2);
                double shown = 1 - ramp(0, 0.55, age);
                for (int i = 0; i < 24 && age > 0 && shown > 0.03; i++) {
                    double angle = i * CIRCLE / 12;
                    slab(ground, at.add(around(angle, 12 + 60 * age, i < 12 ? 5 : -4)), 0, -angle, 0, 6 * shown, 1.2 * shown, 1.2 * shown, i % 2 == 0 ? 0xFFFFFF : 0xFF80A0);
                }
                for (int i = 1; i < 4 && free < 0; i++) Snips.sparks(ground, at, age - i, 14, 22, i % 2 > 0 ? 0xFF80A0 : 0xFFC040, i);
                for (int i = 0; i < 10 && free < 0; i++) {
                    double part = wrap(time * 1.4 + dice(i, 5), 1), size = 1 - part;
                    slab(ground, at.add(Math.sin(i * 2.4) * 10, -4 - 12 * part * part, Math.cos(i * 2.4) * 10), 0, i, 0, 1.2 * size, 2.4 * size, 1.2 * size, 0xFFC040);
                }
                Snips.gust(ground, at, free, 60, SPAT, 0.8, 16);
            });
        });
    }

    // ---- 해바라기 ----

    @Nullable
    private Chloris healed() {
        return seed.level().getEntitiesOfClass(Chloris.class, seed.getBoundingBox().inflate(26), other -> other.isAlive() && other.isAwake())
                .stream().min(Comparator.comparingDouble(seed::distanceToSqr)).orElse(null);
    }

    /** 햇살 덩굴 두 줄기가 꼬이며 이어져 클로리스의 몸을 감고, 회복이 굵은 마디로 흘러간다. */
    private void shine() {
        double lasts = seed.plant().actTicks / 20.0;
        double[] over = {-1};
        scene.garden(lasts + 0.5, (garden, time) -> {
            Chloris chloris = healed();
            if (over[0] < 0 && (!stands() || chloris == null || seed.mood() != Mood.ACT && time > 0.3 || time > lasts)) over[0] = time;
            double on = ramp(0, 0.3, time) * (over[0] < 0 ? 1 : 1 - ramp(0, 0.25, time - over[0]));
            if (chloris == null || on <= 0) return;
            Vec3 goal = place(chloris), way = flat(goal).lengthSqr() < 1 ? new Vec3(0, 0, -1) : flat(goal).normalize(), side = new Vec3(-way.z, 0, way.x);
            Vec3 face = new Vec3(0, 26, 0).add(way.scale(6)), spot = goal.add(0, 20, 0);
            DoubleFunction<Vec3> middle = part -> mix(face.add(way.scale(2)), spot.subtract(way.scale(13)), part).add(0, 17 * Math.sin(part * Math.PI) - 10 * (1 - ramp(0, 0.24, part)), 0);
            garden.flash(face, time, 70, 0xFFE070, 0.25);
            int count = 84, last = Math.max(2, (int) (count * on));
            for (int strand = 0; strand < 2; strand++) {
                int which = strand;
                DoubleFunction<Vec3> path = part -> strand(middle, side, way, spot, part, which, time);
                List<Vec3> points = new ArrayList<>();
                for (int i = 0; i <= last; i++) points.add(path.apply(i / (double) count));
                garden.tube(strand == 0 ? "sun" : "leaf", points, part -> {
                    double at = part * last / count;
                    return (which == 0 ? 1.35 : 1) * (1 - 0.55 * ramp(0.86, 1, at)) * (1 + 0.75 * pulse(at / 0.8, time)) * Math.min(1, 0.35 + at * 9);
                }, time * 34, 3);
                garden.soil(ground -> {
                    ground.anchor(0, 0);
                    for (int i = 0; i < 13; i++) {
                        double at = (i + 0.6) / 14;
                        if (at > on - 0.04) continue;
                        double turn = i * 2.4 + which * 1.7, size = ramp(at, at + 0.12, on) * (1 + 0.5 * pulse(at / 0.8, time));
                        Vec3 place = path.apply(at);
                        if (which == 1) Snips.petal(ground, place, turn, 1 + 0.2 * Math.sin(time * 3 + i), 2.6 * size, 5 * size, 0.8 * size, 0x50A846, 0xA4DE70, 0.8);
                        else if (i % 3 == 1) Snips.flower(ground, place.add(0, -2, 0), 0.4 * size, turn, SUNFLOWER, 8, 0.2);
                        else Snips.petal(ground, place, turn, 0.9 + 0.2 * Math.sin(time * 3 + i), 2.2 * size, 3.8 * size, 0.8 * size, 0xFFC22C, 0xFFF0A0, 1);
                    }
                    ground.free();
                });
            }
            for (int i = 0; i < 15; i++) {
                double at = (i + 0.5) / 15;
                if (at < on) garden.glow(middle.apply(at), 20 + 16 * pulse(at, time), 0xFFC830, 0.2 + 0.3 * pulse(at, time));
            }
            garden.soil(ground -> {
                ground.anchor(0, 0);
                for (int i = 0; i < 26; i++) {
                    double part = wrap(time * 0.55 + dice(i, 8), 1), angle = i * 2.4 + time * 2, size = 1.3 * Math.sin(part * Math.PI) * on;
                    if (part < on) slab(ground, middle.apply(part).add(side.scale(Math.cos(angle) * 5.5)).add(0, Math.sin(angle) * 5.5, 0), time * 3, angle, 0, size, size, size, i % 3 > 0 ? 0xFFE070 : 0xC8F888);
                }
                for (int tick = 0; tick < 4; tick++) {
                    double age = time - 0.25 - tick, passed = age / FLOW, landed = age - FLOW;
                    if (age < 0 || over[0] >= 0 && landed < 0) continue;
                    if (passed < 1) {
                        Vec3 at = middle.apply(passed).add(0, 6, 0);
                        Snips.cross(ground, at, 2.6, facing(at.subtract(garden.eye())));
                        garden.glow(at, 26, 0x90FF60, 0.5);
                    }
                    for (int i = 0; i < 9 && landed > 0 && landed < 1; i++) {
                        double part = clamp(landed - dice(i, 6) * 0.25);
                        Snips.cross(ground, goal.add(around(i * 2.4 + part, 13 + 3 * dice(i, 7), 6 + 40 * part)), 1.5 * Math.sin(clamp(part / 0.75) * Math.PI), i);
                    }
                }
                ground.free();
            });
            for (int tick = 0; tick < 4; tick++) garden.flash(goal.add(0, 21, 0), time - 0.25 - tick - FLOW, 46, 0xA0FF70);
        });
    }

    /** 그 자리를 지나가는 회복 덩이의 굵기 */
    private static double pulse(double part, double time) {
        double most = 0;
        for (int tick = 0; tick < 4; tick++) {
            double at = (time - 0.25 - tick) / FLOW;
            if (at > -0.1 && at < 1.25) most = Math.max(most, Math.exp(-Math.pow((part - at) / 0.055, 2)));
        }
        return most;
    }

    /** 덩굴 한 줄기의 자리. 0.8까지는 꼬이며 가고, 그 뒤로는 클로리스의 몸을 돈다. */
    private static Vec3 strand(DoubleFunction<Vec3> middle, Vec3 side, Vec3 way, Vec3 spot, double part, int which, double time) {
        double offset = which * Math.PI;
        if (part <= 0.8) {
            double at = part / 0.8, angle = at * 10 - time * 2.2 * at + offset, wide = Mth.lerp(ramp(0, 0.22, at), 5, 2.7) * (1 + 0.5 * pulse(at, time));
            return middle.apply(at).add(side.scale(Math.cos(angle) * wide)).add(0, Math.sin(angle) * wide, 0);
        }
        double at = (part - 0.8) / 0.2, angle = 10 - time * 2.2 + offset, round = Math.atan2(-way.x, way.z) + (which == 1 ? 1 : -1) * at * 4.4;
        Vec3 from = middle.apply(1).add(side.scale(Math.cos(angle) * 2.7)).add(0, Math.sin(angle) * 2.7, 0);
        return mix(from, spot.add(around(round, 13 - 1.5 * at, (which == 1 ? 5 : -5) * at)), ramp(0, 0.35, at));
    }

    // ---- 수박 ----

    /** 걷는 수박이 멈춰 서서 부푼다. 불티가 닿지 않는 곳이면 안전하다. */
    private void fuse() {
        view.follow(seed.getId());
        double lasts = Plant.MELON.strikeAt / 20.0;
        drifting(lasts, ChlorisSeed.MELON_RANGE, 44, FUSE, true);
        smolder(lasts, 12, 28);
    }

    /** 씨와 과즙이 범위 끝까지 날아가 땅에 묻는다. */
    private void burst() {
        boolean walks = seed.canRoam();
        String model = walks ? seed.isGrim() ? "grim_melon" : "walker_melon" : "bloom/live_melon";
        double from = walks ? Plant.MELON.strikeAt / 20.0 : 0;
        view.add(new ModelEffect(model).scale(new double[]{0, 0.5}).play(-from, "act", false).time(0, walks ? 3 - from : 1.9));
        double range = ChlorisSeed.MELON_RANGE * 16 + 2;
        scene.garden(2.4, (garden, time) -> {
            garden.flash(new Vec3(0, 12, 0), time, 190, 0xFFA060, 0.45);
            for (int i = 0; i < 26; i++) {
                double part = clamp(time / 0.75), angle = i * CIRCLE / 26;
                if (part < 1) garden.puff(around(angle, 8 + 46 * (1 - Math.pow(1 - part, 2)), 5 + 9 * dice(i, 35) + 8 * part), 15 * (1 - part) * (0.7 + 0.5 * dice(i, 36)), angle, STEAM[i % 3]);
            }
            garden.soil(ground -> {
                for (int i = 0; i < 70; i++) {
                    double angle = i * 2.4, far = range * (1 - Math.pow(1 - clamp(time / 0.6), 2)) * (0.35 + 0.65 * dice(i, 31)), high = Math.max(0.7, 10 + 74 * dice(i, 32) * time - 120 * time * time);
                    double size = (2.2 + 3.4 * dice(i, 33)) * (1 - ramp(1.5, 2.3, time));
                    boolean landed = high < 1;
                    slab(ground, around(angle, far, high), landed ? 0 : time * 8, angle, landed ? 0 : time * 6, landed ? size * 1.5 : size, landed ? 0.9 : size, landed ? size * 1.3 : size, i % 6 == 0 ? 0x281014 : PULP[i % 3]);
                }
            });
        });
    }

    // ---- 걷는 넝쿨과 이쁜 꽃 ----

    /** 다리를 세 바퀴 감는 굵은 줄기 하나. 놓이면 토막이 되어 흩어진다. */
    private void coil() {
        double[] over = {-1};
        scene.garden(5, (garden, time) -> {
            if (over[0] < 0 && time > 0.3 && (!stands() || !seed.isHolding())) over[0] = time;
            LivingEntity held = seed.held();
            Vec3 foot = held == null ? NONE : place(held);
            if (over[0] >= 0) {
                double free = time - over[0];
                snapped(garden, NONE, free);
                garden.soil(ground -> Snips.gust(ground, new Vec3(0, 8, 0), free, 74, CUT, 0.9, 18));
                return;
            }
            double grown = ramp(0, 0.5, time);
            int count = 60, last = (int) (count * grown);
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i <= last; i++) {
                double part = i / (double) count, angle = part * CIRCLE * 3 + Math.PI, far = 7.4 + 0.6 * Math.sin(time * 7 + part * 9);
                points.add(foot.add(Math.sin(angle) * far, 1.6 + 15 * part, Math.cos(angle) * far));
            }
            garden.tube("vine", points, part -> 1.7 * (1 - 0.6 * part), time * 8, 0);
            garden.soil(ground -> {
                for (int i = 0; i < 3; i++) Snips.sparks(ground, foot.add(0, 12, 0), time - i, 12, 16, 0xB8EE74, i);
            });
        });
    }

    /** 큰 하트 하나가 겨눈 자리로 날아가 터진다. */
    private void heart() {
        double fly = ChlorisSeed.HEART_TICKS / 20.0;
        Vec3 from = new Vec3(0, 28, -12), to = scene.places.get(0).add(0, 14, 0);
        scene.garden(fly + 1, (garden, time) -> {
            double part = time / fly;
            Vec3 at = mix(from, to, clamp(part)).add(0, 4 * Math.sin(part * 9), 0);
            if (part < 1) garden.glow(at, 34, 0xFF70A8, 0.5);
            garden.flash(to, time - fly, 60, 0xFF80B0);
            garden.soil(ground -> {
                if (part < 1) Snips.heart(ground, at, 1.1 + 0.7 * part, facing(at.subtract(garden.eye())));
                for (int i = 0; i < 12; i++) {
                    double age = time - i * fly / 12, left = 1 - age / 0.6;
                    if (age > 0 && left > 0) Snips.petal(ground, mix(from, to, i / 12.0).add(3 * Math.sin(i * 5), 3 * Math.cos(i * 3) - 8 * age, 0), i + age * 4, 1 + age * 5, 2, left, ROSY, i);
                }
                Snips.gust(ground, to, time - fly, 60, ROSY, 0.9, 18);
            });
        });
    }

    /** 홀려 있는 동안 머리 위에 하트가 두근거리고, 정신이 들면 반으로 깨진다. */
    private void charmed() {
        if (scene.source == null) return;
        view.follow(scene.source.getId());
        double lasts = ChlorisSeed.CHARM_TICKS / 20.0, head = scene.source.getBbHeight() * 16 + 17;
        scene.garden(lasts + 0.9, (garden, time) -> {
            double shown = bump(0, 0.3, lasts - 0.1, lasts, time), beat = 1 + 0.2 * Math.pow(Math.max(0, Math.sin(time * 14)), 3);
            Vec3 at = new Vec3(0, head + 1.5 * Math.sin(time * 9), 0);
            double turn = facing(at.subtract(garden.eye()));
            if (shown > 0.02) garden.glow(at, 46 * beat, 0xFF5090, 0.55 * shown);
            garden.soil(ground -> {
                if (shown > 0.02) Snips.heart(ground, at, 1.75 * shown * beat, turn);
                Snips.broken(ground, new Vec3(0, head, 0), time - lasts, 1.7, turn);
            });
        });
    }
}
