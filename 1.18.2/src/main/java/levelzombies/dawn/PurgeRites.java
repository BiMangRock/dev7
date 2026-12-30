package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.dawn.DawnPriest.tell;
import static levelzombies.dawn.LawRites.flat;

/** 2페이즈의 정화. 시간은 초로 적는다. */
final class PurgeRites {
    /** 자기 빛에 다쳐 주저앉은 신이 받는 피해 */
    private static final float WEAK = 1.5F;

    private PurgeRites() {
    }

    /** 스테인드글라스 단두대: 바닥이 색유리로 물들고 빛나는 칸만 안전하다. 유리 밖으로 나가면 칼날이 쫓아온다. */
    static final class Glass extends Rite {
        /** 가로 일곱, 세로 여섯 칸 */
        static final int ACROSS = 7;
        static final int DEEP = 6;
        static final double CELL_X = 2.5;
        static final double CELL_Z = 2.375;
        static final double FIRST_Z = -3.6;
        private static final double EDGE_X = 8.8;
        private static final double EDGE_NORTH = -9.8;
        private static final double EDGE_SOUTH = 4.6;

        private static final double[] AT = {2.6, 6};
        private static final double[] LAST_AT = {2.6, 5.8, 9};
        private static final double SHOWN = 2.1;
        private static final int WHITE_PANES = 4;
        private static final double NEAR = 8.5;
        private static final float DAMAGE = 0.35F;
        private static final float LAST_DAMAGE = 0.6F;

        /** 유리 밖: 작은 칼날이 쫓아오다가 큰 칼날이 떨어진다. */
        private static final int CHASE = 15;
        private static final double CHASE_WARN = 0.7;
        private static final double CHASE_RADIUS = 0.94;
        private static final float CHASE_SHARE = 0.05F;
        private static final int LEAVE = 60;
        private static final int LAST_LEAVE = 40;
        private static final float OUTSIDE = 0.5F;
        /** 최종 단계에서 유리 밖에 머문 벌. 1이면 즉사이고, 너무 세면 0.5로 낮춘다. */
        private static final float LAST_OUTSIDE = 1;

        private record Blade(Vec3 place, int at) {
        }

        private final boolean last;
        private final double[] times;
        private final List<Blade> blades = new ArrayList<>();
        private final Map<LivingEntity, Integer> outside = new HashMap<>();
        private List<Vec3> safe = List.of();

        Glass(DawnPriest boss, boolean last) {
            super(boss, last ? 10.6 : 7.6);
            this.last = last;
            times = last ? LAST_AT : AT;
        }

        private static Vec3 cell(int index) {
            return new Vec3((index % ACROSS - 3) * CELL_X, 0, (index / ACROSS + FIRST_Z) * CELL_Z);
        }

        @Override
        void tick(int age) {
            boss.hover(0, last ? DawnPriest.FLY : 0, 5.6);
            for (double at : times) {
                if (at(age, at - SHOWN)) {
                    safe = pick();
                    boss.send(new Vision(Kind.GLASS, boss.getId(), -1, boss.stage(), last ? 1 : 0, safe));
                    boss.playSound(ModSounds.DAWN_GLASS_FLOOR, 4, 1);
                    boss.foes().forEach(foe -> tell(foe, last ? "glass_red" : "glass"));
                }
                if (at(age, at - 0.6)) boss.start(Gesture.BEAT);
                if (!at(age, at)) continue;
                boss.playSound(ModSounds.DAWN_GLASS_FALL, 5, 1);
                for (LivingEntity foe : boss.foes()) if (isInside(foe.position()) && !isSafe(foe.position())) boss.scorch(foe, last ? LAST_DAMAGE : DAMAGE, null);
            }
            if (between(age, 1.6, times[times.length - 1] + 0.5)) watch(age);
            blades.removeIf(blade -> {
                if (age < blade.at) return false;
                ModSounds.playAt(boss.level, blade.place, ModSounds.DAWN_SPEAR_HIT, 1.2F, 0.8F);
                for (LivingEntity victim : boss.foesAt(blade.place, CHASE_RADIUS)) boss.scorch(victim, CHASE_SHARE, null);
                return true;
            });
            if (at(age, times[times.length - 1] + 1.2)) boss.keep(Gesture.IDLE);
        }

        private boolean isInside(Vec3 place) {
            Vec3 gap = place.subtract(boss.stage());
            return Math.abs(gap.x) <= EDGE_X && gap.z >= EDGE_NORTH && gap.z <= EDGE_SOUTH;
        }

        /** 칸 끝에 걸친 발은 봐준다. */
        private boolean isSafe(Vec3 place) {
            Vec3 gap = place.subtract(boss.stage());
            return safe.stream().anyMatch(cell -> Math.abs(gap.x - cell.x) < CELL_X / 2 + 0.2 && Math.abs(gap.z - cell.z) < CELL_Z / 2 + 0.2);
        }

        private void watch(int age) {
            int leave = last ? LAST_LEAVE : LEAVE;
            for (LivingEntity foe : boss.foes()) {
                if (!(foe instanceof Player) || isInside(foe.position())) {
                    outside.remove(foe);
                    continue;
                }
                int out = outside.merge(foe, 1, Integer::sum);
                if (out % 20 == 1) {
                    boss.send(new Vision(Kind.STRAY, boss.getId(), foe.getId(), foe.position(), (leave - out) / 20F, List.of()));
                    tell(foe, "edge");
                }
                if (out % CHASE == 5) {
                    Vec3 place = boss.ground(boss.ahead(foe, 5));
                    blades.add(new Blade(place, age + ticks(CHASE_WARN)));
                    boss.send(new Vision(Kind.BLADE, boss.getId(), -1, place, (float) CHASE_RADIUS, List.of(new Vec3(CHASE_WARN, 0, 0))));
                }
                if (out == leave - 14) boss.send(new Vision(Kind.BLADE, boss.getId(), foe.getId(), foe.position(), 3, List.of(new Vec3(0.7, 0, 0))));
                if (out < leave) continue;
                outside.put(foe, 0);
                ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_GLASS_FALL, 4, 0.7F);
                boss.scorch(foe, last ? LAST_OUTSIDE : OUTSIDE, null);
            }
        }

        /** 아무도 못 구했으면 맨 모서리, 한둘이면 가장자리다. 그래도 달려서 닿을 칸을 고른다. */
        private List<Vec3> pick() {
            int count = last ? Mercy.SAFE_PANES[boss.saved()] : WHITE_PANES;
            List<Vec3> cells = new ArrayList<>(), chosen = new ArrayList<>();
            for (int i = 0; i < ACROSS * DEEP; i++) {
                int x = i % ACROSS, z = i / ACROSS;
                boolean side = x == 0 || x == ACROSS - 1, end = z == 0 || z == DEEP - 1;
                if (!last || count > 1 || (boss.saved() == 0 ? side && end : side || end)) cells.add(cell(i));
            }
            Collections.shuffle(cells, boss.getRandom());
            LivingEntity foe = boss.anyFoe();
            Vec3 there = foe == null ? Vec3.ZERO : foe.position().subtract(boss.stage());
            // 닿을 수 있으면서 지금 선 자리는 아닌 칸이 먼저다.
            cells.sort(Comparator.comparingDouble(cell -> flat(cell, there) < 2.6 ? NEAR : Math.max(NEAR - 1, flat(cell, there))));
            for (int apart = 3; apart >= 0 && chosen.size() < count; apart--) {
                for (Vec3 cell : cells) {
                    double gap = apart * CELL_X;
                    if (chosen.size() < count && !chosen.contains(cell) && chosen.stream().allMatch(other -> flat(other, cell) > gap)) chosen.add(cell);
                }
            }
            return chosen;
        }
    }

    /**
     * 백색의 실명: 날갯짓에 밀려난 뒤 신을 등진 채 뒷걸음으로 다가간다. 앞바닥에 비친 그림자를 읽어 비키고 막다가,
     * 종이 울리면 돌아서서 벤다.
     */
    static final class Blind extends Rite {
        private static final double PUSH_AT = 1.6;
        private static final double PUSH = 5.6;
        private static final double LAST_PUSH = 3.3;
        private static final double STARE_FROM = 3.3;
        private static final double FACING = 0.6;
        private static final int STARE = 3;
        private static final int BLINDED = 50;
        private static final float SEAR = 0.05F;
        private static final double FOLD = 1.5;
        private static final double LOCK = 0.95;
        private static final double HALF_WIDTH = 1.2;
        private static final float HURTS = 0.15F;
        private static final double HOPE = 2.8;
        private static final double DAZED = 4.6;
        private static final float WEAK = 1.5F;
        /** 최종 단계에서 한 번 더 밀쳐낼 때마다 늦어지는 시간 */
        private static final double DELAY = 1.75;
        private static final double[] MORE = {7.1, 10.1};
        private static final double TWIN = 2.75;
        private static final int MOST = 4;

        private final boolean last;
        private final int extra;
        private final double[] wings;
        private final double spear;
        private final double bell;
        /** 진짜 신이 선 쪽. 그림자가 하나면 0 */
        private final int side;
        private final Map<LivingEntity, Integer> stares = new HashMap<>();
        private final Map<LivingEntity, Double> lanes = new HashMap<>();
        private int struckAt = -1;

        Blind(DawnPriest boss, boolean last) {
            super(boss, 0);
            this.last = last;
            extra = last ? Mercy.BLIND_PUSHES[boss.saved()] - 1 : 0;
            wings = last ? new double[]{later(5.4), later(10.4)} : new double[]{6.2, 11.6};
            spear = later(last ? 7.9 : 8.6);
            bell = later(last ? 11.9 : 15);
            side = !last || boss.saved() >= Mercy.NO_TWIN ? 0 : boss.getRandom().nextBoolean() ? 1 : -1;
        }

        /** 그전에 더 밀쳐낸 만큼 늦춘 때 */
        private double later(double at) {
            double late = at;
            for (int i = 0; i < extra; i++) if (at > MORE[i]) late += DELAY;
            return late;
        }

        private double pushAt(int index) {
            return index == 0 ? PUSH_AT : MORE[index - 1] + DELAY * (index - 1);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.keep(Gesture.GENESIS);
                boss.send(new Vision(Kind.BLIND, boss.getId(), -1, boss.stage(), side, List.of(new Vec3(bell / boss.pace(), STARE_FROM / boss.pace(), 0))));
                boss.playSound(ModSounds.DAWN_BLIND, 4, 1);
                boss.foes().forEach(foe -> tell(foe, "blind"));
            }
            boss.hover(side * TWIN, last && age < ticks(bell - 0.8) ? 1.6 : 0, 3, 2.6);
            for (int i = 0; i <= extra; i++) push(age, pushAt(i), i == 0 ? PUSH : LAST_PUSH);
            for (double at : wings) wing(age, at);
            spear(age);
            if (between(age, STARE_FROM, bell)) boss.foes().forEach(this::watch);
            if (age % 26 == 9 && age < ticks(bell)) boss.playSound(ModSounds.DAWN_WINGS, 2.4F, 0.9F);
            if (at(age, bell)) {
                boss.playSound(ModSounds.DAWN_BELL, 6, 1.2F);
                boss.show(Kind.BELL, boss.position(), 0);
                boss.foes().forEach(foe -> tell(foe, "turn"));
            }
            if (struckAt >= 0 && age == struckAt + 10) boss.keep(Gesture.TIRED);
        }

        private void push(int age, double at, double blocks) {
            if (at(age, at - 0.8)) gust(boss);
            if (!at(age, at)) return;
            for (LivingEntity foe : boss.foes()) boss.shove(foe, foe.position().subtract(boss.position()), blocks);
        }

        /** 그림자가 날개를 접으면 옆으로 비킨다. */
        private void wing(int age, double at) {
            if (at(age, at - FOLD)) boss.show(Kind.SHADE, boss.position(), 1);
            if (at(age, at - LOCK)) {
                lanes.clear();
                List<LivingEntity> foes = boss.foes();
                for (LivingEntity foe : foes.subList(0, Math.min(MOST, foes.size()))) {
                    Vec3 way = foe.position().subtract(boss.position());
                    double angle = Math.atan2(way.x, way.z);
                    lanes.put(foe, angle);
                    boss.send(new Vision(Kind.LANE, boss.getId(), -1, foe.position(), (float) angle, List.of(new Vec3(HALF_WIDTH, LOCK / boss.pace(), 0))));
                }
                boss.start(Gesture.BEAT);
            }
            if (!at(age, at)) return;
            boss.playSound(ModSounds.DAWN_LANE, 3, 1.1F);
            for (LivingEntity foe : boss.foes()) if (lanes.values().stream().anyMatch(angle -> LawRites.isIn(foe, boss.position(), angle, HALF_WIDTH))) boss.scorch(foe, HURTS, null);
        }

        /** 창은 머리 위를 넘어 앞에서 되돌아온다. 보고 있는 쪽으로 방패를 들면 막힌다. */
        private void spear(int age) {
            if (at(age, spear - 1.5)) {
                boss.show(Kind.SHADE, boss.position(), 2);
                boss.start(Gesture.SPEARS);
                boss.playSound(ModSounds.DAWN_SPEARS, 3, 1);
                boss.foes().forEach(foe -> tell(foe, "spear"));
            }
            if (at(age, spear - 0.3)) boss.playSound(ModSounds.DAWN_SPEAR_THROW, 3, 1);
            if (at(age, spear + 0.8)) boss.keep(Gesture.GENESIS);
            if (!at(age, spear)) return;
            for (LivingEntity foe : boss.foes()) {
                ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_SPEAR_HIT, 1.5F, 1);
                boss.scorch(foe, HURTS, foe.position().add(foe.getLookAngle().multiply(1, 0, 1).normalize().scale(4)));
            }
        }

        /** 종이 울리기 전에 돌아보면 눈이 먼다. */
        private void watch(LivingEntity foe) {
            Vec3 gap = boss.position().subtract(foe.position()).multiply(1, 0, 1).normalize();
            boolean looks = foe.getLookAngle().dot(gap) > FACING;
            int stare = stares.merge(foe, looks ? 1 : -1, (old, step) -> old < 0 ? old + 1 : Math.max(0, old + step));
            if (stare < STARE || !(foe instanceof Player)) return;
            stares.put(foe, -BLINDED);
            foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDED + 20, 0, false, false));
            boss.scorch(foe, SEAR, null);
            ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_BRAND, 2, 1.3F);
            tell(foe, "seared");
        }

        @Override
        void struck(DamageSource source) {
            if (struckAt >= 0 || boss.riteAge() < ticks(bell) || !(source.getEntity() instanceof LivingEntity)) return;
            struckAt = boss.riteAge();
            boss.start(Gesture.HURT);
            boss.playSound(ModSounds.DAWN_SHIELD_BREAK, 3, 1.2F);
        }

        @Override
        boolean isOver(int age) {
            return age > ticks(struckAt >= 0 ? bell + DAZED : bell + HOPE);
        }

        @Override
        boolean guards(DamageSource source) {
            return boss.riteAge() < ticks(bell);
        }

        @Override
        float weakness() {
            return WEAK;
        }

        @Override
        boolean letsGeysers() {
            return false;
        }
    }

    /** 날개를 뒤로 젖혔다가 0.8초 뒤에 앞으로 친다. */
    static void gust(DawnPriest boss) {
        boss.start(Gesture.GUST);
        boss.show(Kind.GUST, boss.position(), 0);
        boss.playSound(ModSounds.DAWN_WINGS, 5, 0.7F);
    }

    /** 굴절의 제단: 프리즘을 때려 돌려 신의 빛을 신의 보호막으로 되돌린다. */
    static final class Prisms extends Rite {
        private static final double REACH = 5.25;
        private static final double[][] PLACES = {{-REACH, 0, -135, 2}, {0, -REACH, 135, 3}, {REACH, 0, 45, 2}};
        private static final double CENTER = -1.5;
        private static final double BEAM = 2.2;
        private static final double UP = 3.7;
        private static final double LIMIT = 45;
        private static final double LAST_LIMIT = 31;
        /** 최종 단계에서는 돌려 둔 프리즘이 저절로 되돌아간다. */
        private static final int UNDONE = 100;
        private static final double DAZED = 6.6;
        private static final double LAST_DAZED = 5.2;
        private static final float BURN = 3;
        private static final float FALL = 0.12F;
        private static final float FAIL = 10;
        private static final float FAIL_HEAL = 0.08F;
        private static final int PUNISH = 56;

        private final List<DawnProp> prisms = new ArrayList<>();
        private final Vec3 center;
        private final boolean last;
        /** 프리즘마다 맞는 방향이 된 때 */
        private final int[] turnedAt = new int[PLACES.length];
        private int doneAt = -1;
        private boolean failed;
        private Vec3 mark;

        Prisms(DawnPriest boss, boolean last) {
            super(boss, 0);
            this.last = last;
            center = boss.on(0, CENTER);
        }

        /** 빛이 순서대로 지나가는 프리즘 셋과, 쓸모없는 넷째 */
        List<DawnProp> prisms() {
            return prisms;
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.keep(Gesture.PRAY);
                boss.show(Kind.PRISMS, center, (float) REACH);
                boss.playSound(ModSounds.DAWN_PRISM_RISE, 4, 1);
                boss.pray(600);
                for (double[] at : PLACES) prisms.add(DawnProp.prism(boss, boss.on(at[0], CENTER + at[1]), (float) at[2], (int) at[3]));
                prisms.add(DawnProp.prism(boss, boss.on(0, CENTER + REACH), 90, 1));
                boss.foes().forEach(foe -> tell(foe, Mercy.BLEEDING[boss.saved()] > 0 ? "prisms_bleed" : "prisms"));
            }
            if (doneAt < 0) hold(age);
            else fall(age - doneAt);
        }

        private void hold(int age) {
            boss.hover(0, last ? DawnPriest.FLY : UP, 4.6);
            if (last && boss.saved() < Mercy.PRISMS_STAY) undo(age);
            if (at(age, 1.4)) boss.playSound(ModSounds.DAWN_PRISM_BEAM, 4, 1);
            if (age > ticks(1.8) && age % 10 == 0) for (LivingEntity foe : boss.foesAt(center, BEAM)) boss.strike(foe, BURN, null);
            // 기도하는 동안에도 발밑으로 벌이 내린다.
            if (age > 60 && age % PUNISH == 0) {
                LivingEntity foe = boss.anyFoe();
                mark = foe == null ? null : boss.ground(foe.position());
                if (mark != null) boss.show(Kind.PILLAR, mark, 1);
            }
            if (mark != null && age > 60 && age % PUNISH == 22) {
                ModSounds.playAt(boss.level, mark, ModSounds.DAWN_PILLAR, 1.2F, 1.1F);
                for (LivingEntity victim : boss.foesAt(mark, 0.9)) boss.strike(victim, 5, null);
                mark = null;
            }
            if (age > ticks(2) && prisms.subList(0, 3).stream().allMatch(prism -> prism.left() == 0)) {
                doneAt = age;
                boss.show(Kind.PRISM_DONE, center, 0);
                boss.playSound(ModSounds.DAWN_PRISM_BEAM, 5, 1.3F);
                return;
            }
            if (age < ticks(last ? LAST_LIMIT : LIMIT)) return;
            failed = true;
            boss.show(Kind.PRISM_FAIL, center, 0);
            boss.playSound(ModSounds.DAWN_GENESIS, 3, 1.2F);
            boss.heal(boss.getMaxHealth() * FAIL_HEAL * (last ? DawnPriest.LAST_AT * 2 : 1));
            for (LivingEntity foe : boss.foes()) boss.strike(foe, FAIL, null);
        }

        /** 맞춰 둔 지 오래된 것부터 한 칸 되돌아간다. 하나씩만 되돌아가므로 서두르면 이을 수 있다. */
        private void undo(int age) {
            int oldest = -1;
            for (int i = 0; i < PLACES.length; i++) {
                if (prisms.get(i).left() > 0) turnedAt[i] = 0;
                else if (turnedAt[i] == 0) turnedAt[i] = age;
                if (turnedAt[i] > 0 && age - turnedAt[i] > UNDONE && (oldest < 0 || turnedAt[i] < turnedAt[oldest])) oldest = i;
            }
            if (oldest < 0) return;
            turnedAt[oldest] = 0;
            prisms.get(oldest).setLeft(1);
            prisms.get(oldest).playSound(ModSounds.DAWN_PRISM_TURN, 2, 0.7F);
        }

        private void fall(int age) {
            if (age < 23) return;
            boss.hover(0, 0, 2, 3.2);
            if (age == 23) {
                boss.playSound(ModSounds.DAWN_SHIELD_BREAK, 5, 1);
                boss.start(Gesture.HURT);
                boss.burnSelf(FALL);
                boss.pray(0);
            }
            if (age == 35) boss.keep(Gesture.TIRED);
            if (at(age, (last ? LAST_DAZED : DAZED) - 0.4)) boss.keep(Gesture.IDLE);
        }

        @Override
        boolean isOver(int age) {
            return failed || doneAt >= 0 && age - doneAt > ticks(last ? LAST_DAZED : DAZED);
        }

        @Override
        void end() {
            prisms.forEach(Entity::discard);
            boss.pray(0);
        }

        @Override
        boolean guards(DamageSource source) {
            boolean shielded = doneAt < 0 || boss.riteAge() - doneAt < 23;
            if (shielded && source.getEntity() instanceof LivingEntity foe) tell(foe, "prisms");
            return shielded;
        }

        @Override
        float weakness() {
            return WEAK;
        }
    }

    /**
     * 궁극기 천지개벽: 하얀 제단의 원 안에서 무기를 꽂고 무릎을 꿇은 자만 산다. 빛이 걷히면 신은 지쳐 있다.
     * 최종 단계에서는 시전하는 동안 날갯짓으로 밀쳐내고, 아무도 구하지 않았으면 원 안에서도 살 수 없다.
     */
    static final class Genesis extends Rite {
        static final double ALTAR = -3.6;
        /** 원의 가운데는 제단보다 조금 앞이다. */
        static final double FRONT = 0.5;
        private static final double SAFE = 2.5;
        private static final double START = 6;
        private static final double STOP = 9.4;
        private static final double LANDS = 10.2;
        private static final double TIRED = 15;
        /** 최종 단계에서 시전이 길어지는 만큼 */
        private static final double LONGER = 4.8;
        private static final float SHARE = 0.25F;
        private static final int EVERY = 10;
        private static final float EXHAUSTED = 2;

        private static final double[] GUSTS = {2.9, 4.6, 6.3, 8};
        private static final double ALONE_FIRST = 2.7;
        private static final double ALONE_EVERY = 1.4;
        private static final int ALONE_GUSTS = 7;
        private static final double FIRST_PUSH = 4.9;
        private static final double PUSH = 4;
        private static final double SHIELDED = 1.25;
        /** 길에 솟는 기둥: x, z, 때 */
        private static final double[][] PILLARS = {{3.25, -7, 2.5}, {1.4, -8, 2.9}, {2.1, -5.5, 3.4}, {-0.5, -7, 3.8}, {-2.5, -5.75, 4.2}, {3, -3.9, 4.4}};
        private static final double PILLAR = 1.25;
        private static final float PILLAR_SHARE = 0.12F;

        private final boolean last;
        private final boolean alone;
        private final double late;
        private final Vec3 altar;
        private final Set<LivingEntity> planted = new HashSet<>();
        private final Set<LivingEntity> kneeling = new HashSet<>();

        Genesis(DawnPriest boss, boolean last) {
            super(boss, last ? 21 : 15.6);
            this.last = last;
            alone = last && boss.saved() == 0;
            late = last ? LONGER : 0;
            altar = boss.on(0, ALTAR);
        }

        private boolean isInside(LivingEntity foe) {
            return flat(foe.position(), altar.add(0, 0, -FRONT)) < SAFE && Math.abs(foe.getY() - altar.y) < 1.5;
        }

        /** 꽂을 무기가 하나도 없는 사람은 웅크리기만 해도 된다. */
        private boolean kneels(LivingEntity foe) {
            return foe.isCrouching() && isInside(foe) && (planted.contains(foe) || !carriesWeapon(foe));
        }

        static boolean isWeapon(ItemStack stack) {
            return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
        }

        private static boolean carriesWeapon(LivingEntity foe) {
            return foe instanceof Player player ? player.getInventory().items.stream().anyMatch(Genesis::isWeapon) : isWeapon(foe.getMainHandItem());
        }

        /** 원 안에서 무기를 꽂는다. 가방에서 사라지지는 않는다. */
        boolean plant(LivingEntity foe) {
            if (!between(boss.riteAge(), 2.2, STOP + late) || !isInside(foe) || !isWeapon(foe.getMainHandItem())) return false;
            if (planted.add(foe)) {
                ModSounds.playAt(boss.level, altar, ModSounds.DAWN_SWORD_PLANT, 2, 1);
                tell(foe, "kneel");
            }
            return true;
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.play(DawnPriest.Tune.GENESIS);
                boss.keep(Gesture.GENESIS);
                boss.show(Kind.GENESIS, altar, (float) late);
                boss.playSound(ModSounds.DAWN_GENESIS_CHARGE, 5, 1);
                boss.pray(ticks(TIRED));
                if (alone) boss.say(Line.ALONE);
            }
            if (at(age, 2.2)) {
                ModSounds.playAt(boss.level, altar, ModSounds.DAWN_ALTAR, 4, 1);
                boss.foes().forEach(foe -> tell(foe, "altar"));
            }
            if (at(age, 4.6 + late)) boss.foes().forEach(foe -> tell(foe, planted.contains(foe) || !carriesWeapon(foe) ? "kneel" : "plant"));
            if (age < ticks(LANDS + late)) boss.hover(0, 4.6, 4.6, 1.8);
            else boss.hover(0, 0, 1.5, 1.8);
            if (last) hinder(age);
            planted.removeIf(foe -> !isInside(foe) || !foe.isAlive());
            if (between(age, 2.4, STOP + late)) {
                for (LivingEntity foe : boss.foes()) {
                    if (kneels(foe) ? !kneeling.add(foe) : !kneeling.remove(foe)) continue;
                    if (kneeling.contains(foe)) ModSounds.playAt(boss.level, altar, ModSounds.DAWN_SWORD_PLANT, 1.2F, 1.3F);
                }
            }
            if (at(age, START + late)) {
                boss.say(Line.GENESIS);
                boss.playSound(ModSounds.DAWN_GENESIS, 6, 1);
            }
            if (between(age, START + late, STOP + late) && age % EVERY == 0) for (LivingEntity foe : boss.foes()) if (alone || !kneels(foe)) purge(foe);
            if (at(age, LANDS + late)) boss.keep(Gesture.TIRED);
            if (at(age, 11.4 + late) && !kneeling.isEmpty()) {
                ModSounds.playAt(boss.level, altar, ModSounds.DAWN_SWORD_DRAW, 3, 1);
                kneeling.forEach(foe -> tell(foe, "strike"));
            }
            if (at(age, TIRED + late)) boss.keep(Gesture.IDLE);
        }

        /** 제단에서 멀어지게 밀쳐내고 길에 기둥을 세운다. */
        private void hinder(int age) {
            int most = alone ? ALONE_GUSTS : Mercy.GENESIS_PUSHES[boss.saved()];
            for (int i = 0; i < most; i++) {
                double at = alone ? ALONE_FIRST + ALONE_EVERY * i : GUSTS[i];
                if (at(age, at - 0.8)) gust(boss);
                if (!at(age, at)) continue;
                for (LivingEntity foe : boss.foes()) {
                    // 꽂은 무기를 붙들면 밀리지 않는다.
                    if (!alone && planted.contains(foe)) continue;
                    boolean shielded = !alone && foe.isBlocking();
                    boss.shove(foe, foe.position().subtract(boss.position()), shielded ? SHIELDED : i == 0 ? FIRST_PUSH : PUSH);
                }
            }
            for (int i = 0; i < Mercy.GENESIS_PILLARS[boss.saved()]; i++) {
                if (at(age, PILLARS[i][2] - 1.1)) boss.judge(new Judgement.Spot(boss, boss.on(PILLARS[i][0], PILLARS[i][1]), PILLAR * boss.breadth(), PILLAR_SHARE));
            }
        }

        /** 갑옷도 마법도 막아 주지 못한다. */
        private void purge(LivingEntity foe) {
            foe.invulnerableTime = 0;
            foe.hurt(new Light(boss, null).bypassArmor().bypassMagic(), foe.getMaxHealth() * (alone ? 1 : SHARE));
        }

        @Override
        void end() {
            boss.pray(0);
            if (boss.isAlive()) boss.play(DawnPriest.Tune.PURGE);
        }

        @Override
        boolean letsGeysers() {
            return false;
        }

        @Override
        boolean guards(DamageSource source) {
            return boss.riteAge() < ticks(LANDS + late + 0.6);
        }

        @Override
        float weakness() {
            return EXHAUSTED;
        }
    }
}
