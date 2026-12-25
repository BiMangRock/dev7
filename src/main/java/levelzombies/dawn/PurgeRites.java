package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static levelzombies.dawn.LawRites.flat;

/** 2페이즈의 정화. 시간은 초로 적는다. */
final class PurgeRites {
    /** 자기 빛에 다쳐 주저앉은 신이 받는 피해 */
    private static final float WEAK = 1.5F;

    private PurgeRites() {
    }

    private static void tell(LivingEntity foe, String key) {
        if (foe instanceof Player player) player.displayClientMessage(new TranslatableComponent("message.levelzombies.dawn." + key), true);
    }

    /** 스테인드글라스 단두대: 바닥이 색유리로 물들고 하얀 칸만 안전하다. */
    static final class Glass extends Rite {
        private static final double[] AT = {2.6, 6};
        private static final double SHOWN = 2.1;
        private static final int HALF = 5;
        private static final double CELL = 2.5;
        private static final int SAFE = 9;
        private static final double NEAR = 7;
        private static final float DAMAGE = 14;

        private List<Vec3> safe = List.of();

        Glass(DawnPriest boss) {
            super(boss, 7.6);
        }

        @Override
        void tick(int age) {
            if (age == 0) boss.hover(0, 0, 4);
            for (double at : AT) {
                if (at(age, at - SHOWN)) {
                    safe = pick();
                    boss.send(new Vision(Kind.GLASS, boss.getId(), -1, boss.stage(), (float) CELL, safe));
                    boss.playSound(ModSounds.DAWN_GLASS_FLOOR, 4, 1);
                    boss.foes().forEach(foe -> tell(foe, "glass"));
                }
                if (at(age, at - 0.6)) boss.start(Gesture.BEAT);
                if (!at(age, at)) continue;
                boss.playSound(ModSounds.DAWN_GLASS_FALL, 5, 1);
                for (LivingEntity foe : boss.foes()) if (!isSafe(foe.position())) boss.strike(foe, DAMAGE, null);
            }
            if (at(age, 7.2)) boss.keep(Gesture.IDLE);
        }

        /** 칸 끝에 걸친 발은 봐준다. */
        private boolean isSafe(Vec3 place) {
            Vec3 gap = place.subtract(boss.stage());
            double half = CELL / 2 + 0.2;
            return Math.max(Math.abs(gap.x), Math.abs(gap.z)) > HALF * CELL + half
                    || safe.stream().anyMatch(cell -> Math.abs(gap.x - cell.x * CELL) < half && Math.abs(gap.z - cell.z * CELL) < half);
        }

        /** 서로 떨어진 칸들. 누구에게나 달려서 닿을 칸이 하나는 있다. */
        private List<Vec3> pick() {
            List<Vec3> cells = new ArrayList<>(), chosen = new ArrayList<>();
            for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) if (x * x + z * z < 27) cells.add(new Vec3(x, 0, z));
            Collections.shuffle(cells, boss.getRandom());
            for (LivingEntity foe : boss.foes()) {
                Vec3 there = foe.position().subtract(boss.stage());
                if (chosen.stream().anyMatch(cell -> flat(cell.scale(CELL), there) < NEAR)) continue;
                cells.stream().filter(cell -> flat(cell.scale(CELL), there) > 2.6 && flat(cell.scale(CELL), there) < NEAR).findFirst().ifPresent(chosen::add);
            }
            for (Vec3 cell : cells) if (chosen.size() < SAFE && chosen.stream().allMatch(other -> Math.abs(other.x - cell.x) + Math.abs(other.z - cell.z) > 2)) chosen.add(cell);
            return chosen;
        }
    }

    /** 백색의 실명: 신을 똑바로 보면 눈앞이 하얘진다. 등지고 날갯소리로 자리를 찾는다. */
    static final class Blind extends Rite {
        private static final int WINGS = 22;
        private static final double FACING = 0.75;
        private static final int STARE = 34;
        private static final float SEAR = 3;

        private final Map<LivingEntity, Integer> stares = new HashMap<>();

        Blind(DawnPriest boss) {
            super(boss, 9.4);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.keep(Gesture.GENESIS);
                boss.hover(0, 0.6, 3);
                boss.show(Kind.BLIND, boss.position(), 0);
                boss.playSound(ModSounds.DAWN_BLIND, 4, 1);
                boss.foes().forEach(foe -> tell(foe, "blind"));
            }
            // 눈을 감은 사이에 소리 없이 자리를 옮긴다.
            if (at(age, 3) || at(age, 6)) {
                double angle = boss.getRandom().nextDouble() * Math.PI * 2;
                boss.hover(Math.sin(angle) * 5, 0.2, Math.cos(angle) * 5, 1.5);
            }
            if (at(age, 8.6)) boss.keep(Gesture.IDLE);
            if (age > 0 && age % WINGS == 0 && age < ticks(8.6)) boss.playSound(ModSounds.DAWN_WINGS, 3, 1);
            if (!between(age, 1.6, 8.6)) return;
            for (LivingEntity foe : boss.foes()) {
                Vec3 gap = boss.position().add(0, boss.getBbHeight() * 0.6, 0).subtract(foe.getEyePosition()).normalize();
                int stare = foe.getLookAngle().dot(gap) > FACING ? stares.getOrDefault(foe, 0) + 1 : Math.max(0, stares.getOrDefault(foe, 0) - 2);
                stares.put(foe, stare);
                if (stare > STARE && stare % 16 == 0) boss.strike(foe, SEAR, null);
            }
        }
    }

    /** 진리의 거울망: 거울 여섯이 광선을 꺾는다. 마지막 한 줄기를 방패로 되받아치면 신이 떨어진다. */
    static final class Mirrors extends Rite {
        /** 별 모양 길이라 가운데를 세 번 지난다. */
        private static final int[] ORDER = {5, 2, 1, 4, 0, 3};
        private static final double FIRST = 3.6;
        private static final double GAP = 0.5;
        private static final double LAST = 7;
        private static final double LOCK = 0.24;
        private static final double UP = 3.4;
        private static final double LOW = 0.56;
        private static final double HIGH = 1.7;
        /** 거울에 닿을 때의 광선의 높이. 낮으면 뛰어넘고 높으면 웅크린다. */
        static final double[] HEIGHTS = {LOW, LOW, HIGH, HIGH, LOW, LOW};
        private static final double THICK = 0.5;
        private static final float DAMAGE = 8;
        private static final float LAST_DAMAGE = 13;
        private static final float PARRIED = 0.1F;

        private final Vec3 center;
        private final Vec3[] mirrors = new Vec3[6];
        private Entity aimed;
        private Vec3 aim = Vec3.ZERO;
        private boolean fell;

        Mirrors(DawnPriest boss) {
            super(boss, 11);
            center = boss.on(0, -2);
            for (int i = 0; i < 6; i++) {
                double angle = (ORDER[i] * 60 + 30) * Mth.DEG_TO_RAD;
                mirrors[i] = boss.on(Math.sin(angle) * 5.9, -2 - Math.cos(angle) * 4.8);
            }
        }

        private static double shotAt(int index) {
            return index < 6 ? FIRST + index * GAP : LAST;
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.BEAT);
                boss.send(new Vision(Kind.MIRRORS, boss.getId(), -1, center, 0, List.of(mirrors)));
                boss.playSound(ModSounds.DAWN_MIRRORS, 4, 1);
                boss.foes().forEach(foe -> tell(foe, "mirrors"));
            }
            if (at(age, 1.3)) boss.keep(Gesture.GENESIS);
            if (age < ticks(LAST + 0.35)) boss.hover(0, UP, 4.4);
            else if (fell) boss.hover(0, 0, 2.5, 3.4);
            else boss.hover(0, 0, 3);
            for (int i = 0; i < 6; i++) {
                if (at(age, shotAt(i))) ModSounds.playAt(boss.level, mirrors[i], ModSounds.DAWN_RAY, 2, 0.9F + 0.05F * i);
                if (at(age, shotAt(i) + 0.05)) sweep(i);
            }
            if (at(age, LAST - LOCK)) aimAt();
            if (at(age, LAST)) shoot();
            if (fell && at(age, LAST + 0.4)) {
                boss.start(Gesture.HURT);
                boss.burnSelf(PARRIED);
            }
            if (fell && at(age, LAST + 1)) boss.keep(Gesture.TIRED);
            if (!fell && at(age, LAST + 0.6) || at(age, 10.6)) boss.keep(Gesture.IDLE);
        }

        /** 앞 거울에서 이 거울까지의 광선 */
        private void sweep(int index) {
            Vec3 from = index == 0 ? boss.position().add(0, 3, 0) : mirrors[index - 1].add(0, HEIGHTS[index - 1], 0), to = mirrors[index].add(0, HEIGHTS[index], 0);
            Vec3 way = to.subtract(from);
            for (LivingEntity foe : boss.foes()) {
                Vec3 gap = foe.position().subtract(from);
                double part = Mth.clamp((gap.x * way.x + gap.z * way.z) / way.horizontalDistanceSqr(), 0, 1);
                Vec3 near = from.add(way.scale(part));
                if (flat(foe.position(), near) > THICK + foe.getBbWidth() / 3 || foe.getY() > near.y + 0.12 || foe.getY() + foe.getBbHeight() < near.y - 0.12) continue;
                boss.strike(foe, DAMAGE, null);
            }
        }

        /** 방패를 든 사람을 먼저 겨눈다. */
        private void aimAt() {
            LivingEntity foe = boss.foes().stream().min(Comparator.comparing((LivingEntity one) -> !one.isBlocking()).thenComparingDouble(one -> flat(one.position(), center))).orElse(null);
            if (foe == null) return;
            aimed = foe;
            aim = foe.position();
            boss.show(Kind.AIM, foe);
            tell(foe, "parry");
        }

        private void shoot() {
            ModSounds.playAt(boss.level, center, ModSounds.DAWN_RAY, 4, 0.7F);
            if (!(aimed instanceof LivingEntity foe) || !foe.isAlive()) return;
            Vec3 way = mirrors[5].subtract(foe.position()).multiply(1, 0, 1).normalize();
            if (foe.isBlocking() && foe.getLookAngle().multiply(1, 0, 1).normalize().dot(way) > 0.2) {
                fell = true;
                boss.show(Kind.PARRY, foe);
                ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_PARRY, 4, 1);
            } else if (flat(foe.position(), aim) < 1 && foe.getY() < aim.y + 1.6) boss.strike(foe, LAST_DAMAGE, null);
            ModSounds.playAt(boss.level, center, ModSounds.DAWN_MIRROR_BREAK, 3, 1);
        }

        @Override
        float weakness() {
            return fell && boss.riteAge() > ticks(LAST + 0.4) ? WEAK : 1;
        }
    }

    /** 굴절의 제단: 프리즘을 때려 돌려 신의 빛을 신의 보호막으로 되돌린다. */
    static final class Prisms extends Rite {
        private static final double REACH = 5.25;
        private static final double[][] PLACES = {{-REACH, 0, -135, 2}, {0, -REACH, 135, 3}, {REACH, 0, 45, 2}};
        private static final double CENTER = -1.5;
        private static final double BEAM = 2.2;
        private static final double UP = 3.7;
        private static final double LIMIT = 45;
        private static final double DAZED = 6.6;
        private static final float BURN = 3;
        private static final float FALL = 0.12F;
        private static final float FAIL = 10;
        private static final float FAIL_HEAL = 0.08F;
        private static final int PUNISH = 56;

        private final List<DawnProp> prisms = new ArrayList<>();
        private final Vec3 center;
        private int doneAt = -1;
        private boolean failed;
        private Vec3 mark;

        Prisms(DawnPriest boss) {
            super(boss, 0);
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
                boss.foes().forEach(foe -> tell(foe, "prisms"));
            }
            if (doneAt < 0) hold(age);
            else fall(age - doneAt);
        }

        private void hold(int age) {
            boss.hover(0, UP, 4.6);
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
            if (age < ticks(LIMIT)) return;
            failed = true;
            boss.show(Kind.PRISM_FAIL, center, 0);
            boss.playSound(ModSounds.DAWN_GENESIS, 3, 1.2F);
            boss.heal(boss.getMaxHealth() * FAIL_HEAL);
            for (LivingEntity foe : boss.foes()) boss.strike(foe, FAIL, null);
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
            if (at(age, 6.2)) boss.keep(Gesture.IDLE);
        }

        @Override
        boolean isOver(int age) {
            return failed || doneAt >= 0 && age - doneAt > ticks(DAZED);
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

    /** 궁극기 천지개벽: 하얀 제단의 원 안에서 무릎을 꿇은 자만 산다. 빛이 걷히면 신은 지쳐 있다. */
    static final class Genesis extends Rite {
        private static final double ALTAR = -3.6;
        /** 원의 가운데는 제단보다 조금 앞이다. */
        private static final double FRONT = 0.5;
        private static final double SAFE = 2.5;
        private static final double START = 6;
        private static final double STOP = 9.4;
        private static final double LANDS = 10.2;
        private static final double TIRED = 15;
        private static final float SHARE = 0.25F;
        private static final int EVERY = 10;
        private static final float EXHAUSTED = 2;

        private final Vec3 altar;
        private final Set<LivingEntity> kneeling = new HashSet<>();

        Genesis(DawnPriest boss) {
            super(boss, 15.6);
            altar = boss.on(0, ALTAR);
        }

        private boolean kneels(LivingEntity foe) {
            return foe.isCrouching() && flat(foe.position(), altar.add(0, 0, -FRONT)) < SAFE && Math.abs(foe.getY() - altar.y) < 1.5;
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.play(DawnPriest.Tune.GENESIS);
                boss.keep(Gesture.GENESIS);
                boss.show(Kind.GENESIS, altar, 0);
                boss.playSound(ModSounds.DAWN_GENESIS_CHARGE, 5, 1);
                boss.pray(ticks(TIRED));
            }
            if (at(age, 2.2)) {
                ModSounds.playAt(boss.level, altar, ModSounds.DAWN_ALTAR, 4, 1);
                boss.foes().forEach(foe -> tell(foe, "altar"));
            }
            if (at(age, 4.6)) boss.foes().forEach(foe -> tell(foe, "kneel"));
            if (age < ticks(LANDS)) boss.hover(0, 4.6, 4.6, 1.8);
            else boss.hover(0, 0, 1.5, 1.8);
            if (between(age, 2.4, STOP)) {
                for (LivingEntity foe : boss.foes()) {
                    if (kneels(foe) ? !kneeling.add(foe) : !kneeling.remove(foe)) continue;
                    ModSounds.playAt(boss.level, altar, kneeling.contains(foe) ? ModSounds.DAWN_SWORD_PLANT : ModSounds.DAWN_SWORD_DRAW, 2, 1);
                }
            }
            if (at(age, START)) {
                boss.say(Line.GENESIS);
                boss.playSound(ModSounds.DAWN_GENESIS, 6, 1);
            }
            if (between(age, START, STOP) && age % EVERY == 0) for (LivingEntity foe : boss.foes()) if (!kneels(foe)) purge(foe);
            if (at(age, LANDS)) boss.keep(Gesture.TIRED);
            if (at(age, 11.4) && !kneeling.isEmpty()) {
                ModSounds.playAt(boss.level, altar, ModSounds.DAWN_SWORD_DRAW, 3, 1);
                kneeling.forEach(foe -> tell(foe, "strike"));
            }
            if (at(age, TIRED)) boss.keep(Gesture.IDLE);
        }

        /** 갑옷도 마법도 막아 주지 못한다. */
        private void purge(LivingEntity foe) {
            foe.invulnerableTime = 0;
            foe.hurt(new Light(boss, null).bypassArmor().bypassMagic(), foe.getMaxHealth() * SHARE);
        }

        @Override
        void end() {
            boss.pray(0);
            if (boss.isAlive()) boss.play(DawnPriest.Tune.PURGE);
        }

        @Override
        boolean guards(DamageSource source) {
            return boss.riteAge() < ticks(LANDS + 0.6);
        }

        @Override
        float weakness() {
            return EXHAUSTED;
        }
    }
}
