package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 1페이즈의 계율. 시간은 초로 적는다. */
final class LawRites {
    /** 두 자리의 옆 거리 */
    static double flat(Vec3 a, Vec3 b) {
        return a.subtract(b).horizontalDistance();
    }

    private LawRites() {
    }

    /**
     * 오만의 무게: 받침대 넷 가운데 무엇을 내려놓을지 고른다. 내려놓은 만큼 가벼워져 빛의 길 아홉을 비키기 쉽지만, 맞으면 더 아프다.
     */
    static final class Hubris extends Rite {
        /** 투구, 갑옷, 바지, 신발의 받침대 */
        static final double[][] PADS = {{-1.6, -5.25}, {-4.5, -3.6}, {1.6, -5.25}, {4.5, -3.6}};
        private static final double PAD = 0.85;
        private static final int STAND = 4;
        private static final double CHOOSE = 2;
        private static final double CHOSEN = 11.6;

        private static final double[] AT = {13.6, 15.1, 16.5, 17.8, 19, 20.1, 21.1, 22.05, 23.5};
        private static final double[] WARN = {1.3, 1.3, 1.2, 1.2, 1.1, 1.05, 1, 0.95, 1.35};
        private static final double[][] ANGLES = {{0.35}, {-0.6, 1}, {1.15}, {0.2, -1.1}, {-0.35}, {0.8, -0.8}, {1.4}, {0.1}, {0, 1.05, -1.05}};
        static final double HALF_WIDTH = 2.06;
        private static final int MOST = 3;
        /** 걷는 빠르기(초당 블록): 다 입었을 때와, 벗은 부위마다 더하는 수 */
        private static final double SLOW = 1.4;
        private static final double[] LIGHTER = {0.75, 1.75, 1.25, 0.9};
        private static final double WALK = 4.317;
        private static final float SHARE = 0.075F;
        private static final float BARE = 0.25F;

        private record Lane(Vec3 place, double angle, int at) {
        }

        private final List<Lane> lanes = new ArrayList<>();
        private final Map<LivingEntity, Integer> standing = new HashMap<>();
        private final double turn;

        Hubris(DawnPriest boss) {
            super(boss, 25.6);
            turn = boss.getRandom().nextDouble() * Math.PI;
        }

        private static int bare(LivingEntity foe) {
            int bare = 0;
            if (foe instanceof Player) for (EquipmentSlot slot : Vestments.SLOTS) if (foe.getItemBySlot(slot).isEmpty()) bare++;
            return bare;
        }

        private static double pace(LivingEntity foe) {
            double pace = SLOW;
            for (int i = 0; i < LIGHTER.length; i++) if (foe.getItemBySlot(Vestments.SLOTS[i]).isEmpty()) pace += LIGHTER[i];
            return pace / WALK;
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.PRESS);
                boss.say(Line.HUBRIS);
                List<Vec3> pads = new ArrayList<>();
                for (double[] pad : PADS) pads.add(boss.on(pad[0], pad[1]));
                boss.send(new Vision(Kind.HUBRIS, boss.getId(), -1, boss.stage(), 0, pads));
                boss.playSound(ModSounds.DAWN_SCALES, 3, 1);
                boss.foes().forEach(foe -> DawnPriest.tell(foe, "hubris"));
            }
            boss.hover(0, DawnPriest.FLY, 4.1);
            if (between(age, CHOOSE, CHOSEN)) choose();
            if (at(age, CHOSEN)) boss.playSound(ModSounds.DAWN_SCALES, 4, 0.7F);
            if (between(age, 12, 24.3) && age % 5 == 0) for (LivingEntity foe : boss.foes()) if (pace(foe) < 1) Burden.weigh(foe, pace(foe), 8);
            for (int i = 0; i < AT.length; i++) {
                if (at(age, AT[i] - WARN[i])) aim(i);
                if (!at(age, AT[i])) continue;
                fall(age);
                for (LivingEntity foe : boss.foes()) if (foe instanceof Player player) player.displayClientMessage(new TextComponent(i + 1 + " / " + AT.length), true);
            }
            if (at(age, 24.6)) boss.keep(Gesture.IDLE);
        }

        /** 받침대에 올라서면 그 부위를 내려놓는다. */
        private void choose() {
            for (LivingEntity foe : boss.foes()) {
                if (!(foe instanceof ServerPlayer player)) continue;
                for (int i = 0; i < PADS.length; i++) {
                    if (flat(foe.position(), boss.on(PADS[i][0], PADS[i][1])) > PAD || foe.getItemBySlot(Vestments.SLOTS[i]).isEmpty()) continue;
                    if (standing.merge(foe, 1, Integer::sum) < STAND) return;
                    standing.remove(foe);
                    boss.keepVestments();
                    boss.send(new Vision(Kind.LAID, boss.getId(), foe.getId(), boss.on(PADS[i][0], PADS[i][1]), i, List.of()));
                    if (!Vestments.take(boss, player, Vestments.SLOTS[i])) return;
                    ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_ALTAR, 1.5F, 1.3F);
                    DawnPriest.tell(foe, "laid");
                    return;
                }
                standing.remove(foe);
            }
        }

        private void aim(int index) {
            List<LivingEntity> foes = boss.foes();
            for (LivingEntity foe : foes.subList(0, Math.min(MOST, foes.size()))) {
                Vec3 place = boss.ground(foe.position());
                for (double angle : ANGLES[index]) {
                    lanes.add(new Lane(place, turn + angle, ticks(AT[index])));
                    boss.send(new Vision(Kind.LANE, boss.getId(), -1, place, (float) (turn + angle), List.of(new Vec3(HALF_WIDTH, WARN[index], 0))));
                }
            }
        }

        private void fall(int age) {
            List<Lane> now = lanes.stream().filter(lane -> lane.at == age).toList();
            if (!now.isEmpty()) ModSounds.playAt(boss.level, now.get(0).place, ModSounds.DAWN_LANE, 3, 1);
            for (LivingEntity foe : boss.foes()) {
                if (now.stream().anyMatch(lane -> isIn(foe, lane.place, lane.angle, HALF_WIDTH))) boss.scorch(foe, SHARE * (1 + BARE * bare(foe)), null);
            }
        }

        @Override
        boolean guards(DamageSource source) {
            return boss.riteAge() < ticks(24.3);
        }
    }

    /** 길 위에 서 있는가 */
    static boolean isIn(LivingEntity foe, Vec3 place, double angle, double half) {
        Vec3 gap = foe.position().subtract(place);
        return Math.abs(gap.x * Math.cos(angle) - gap.z * Math.sin(angle)) < half && Math.abs(gap.y) < 6;
    }

    /** 집결: 신도들이 모여 천천히 다가온다. 그동안은 다치지도 밀리지도 않고, 닿으면 신성함이 몸을 태운다. */
    static final class Gather extends Rite {
        private static final double GATHERED = 2.6;
        private static final double DONE = 10.8;
        private static final double APART = 3.2;
        private static final double TOUCH = 1.1;
        private static final int HOLY = 80;
        private static final float BURN = 2;
        private static final int TIRED = 108;

        private final Map<LivingEntity, Integer> holy = new HashMap<>();

        Gather(DawnPriest boss) {
            super(boss, 11.6);
        }

        @Override
        void tick(int age) {
            List<Follower> flock = boss.flock().all();
            if (age == 0) {
                boss.start(Gesture.BLESS);
                boss.say(Line.GATHER);
                boss.hover(0, 0.6, 4);
                boss.show(Kind.GATHER, boss.stage(), 0);
                boss.playSound(ModSounds.DAWN_CHOIR, 4, 0.8F);
                boss.foes().forEach(foe -> DawnPriest.tell(foe, "gather"));
            }
            if (at(age, 1.1)) boss.keep(Gesture.BLESSING);
            if (age < ticks(GATHERED)) {
                for (int i = 0; i < flock.size(); i++) {
                    double angle = (i - (flock.size() - 1) / 2.0) * 0.5;
                    flock.get(i).march(boss.on(Math.sin(angle) * 6, 3.5 - Math.cos(angle) * 4.5));
                }
            } else if (age < ticks(DONE)) flock.forEach(one -> advance(one, flock));
            if (at(age, DONE)) {
                scatter(flock);
                boss.keep(Gesture.IDLE);
            }
            burn(age, flock);
        }

        /** 가까운 상대에게 다가가되 서로 벌어져서 걷는다. */
        private void advance(Follower one, List<Follower> flock) {
            LivingEntity prey = boss.foes().stream().min(Comparator.comparingDouble(foe -> flat(foe.position(), one.position()))).orElse(null);
            if (prey == null) return;
            Vec3 way = prey.position().subtract(one.position()).multiply(1, 0, 1).normalize();
            for (Follower other : flock) {
                Vec3 gap = one.position().subtract(other.position()).multiply(1, 0, 1);
                if (other != one && gap.length() < APART && gap.lengthSqr() > 1e-4) way = way.add(gap.normalize().scale((APART - gap.length()) / APART * 1.4));
            }
            one.march(one.position().add(way.normalize().scale(1.5)));
        }

        private void burn(int age, List<Follower> flock) {
            if (age < ticks(DONE)) {
                for (LivingEntity foe : boss.foes()) {
                    if (flock.stream().noneMatch(one -> flat(one.position(), foe.position()) < TOUCH && Math.abs(one.getY() - foe.getY()) < 1.8)) continue;
                    if (holy.put(foe, age + HOLY) == null) ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_BRAND, 1.2F, 1.4F);
                    if (age % 10 == 0) boss.send(new Vision(Kind.HOLY, boss.getId(), foe.getId(), foe.position(), HOLY / 20F, List.of()));
                }
            }
            holy.entrySet().removeIf(entry -> age > entry.getValue());
            if (age % 10 == 0) holy.keySet().forEach(foe -> boss.drain(foe, BURN / 2));
        }

        private void scatter(List<Follower> flock) {
            flock.forEach(one -> {
                one.march(null);
                one.tire(TIRED);
            });
        }

        @Override
        void end() {
            boss.flock().all().forEach(one -> one.march(null));
        }
    }

    /** 불사의 파기: 손에 든 토템이 하얗게 타오르며 생명을 태운다. 가방에 넣으면 멈춘다. */
    static final class Totem extends Rite {
        private static final float DRAIN = 1;

        private final Map<LivingEntity, Boolean> burning = new HashMap<>();
        private int calm;

        Totem(DawnPriest boss) {
            super(boss, 7);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.POINT);
                boss.openEyes(true);
                boss.hover(0, 0, 3);
            }
            if (at(age, 0.6)) boss.say(Line.TOTEM);
            if (at(age, 1)) {
                for (LivingEntity foe : boss.foes()) {
                    if (!Burden.holdsTotem(foe)) continue;
                    burning.put(foe, true);
                    boss.show(Kind.TOTEM, foe);
                    ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_TOTEM_BURN, 2, 1);
                }
            }
            if (age <= ticks(1.2)) return;
            calm++;
            burning.replaceAll((foe, on) -> {
                if (!on) return false;
                if (!Burden.holdsTotem(foe) || !foe.isAlive()) {
                    boss.show(Kind.TOTEM_SAFE, foe);
                    ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_TOTEM_SAFE, 1.5F, 1);
                    return false;
                }
                calm = 0;
                if (age % 4 == 0 && age > ticks(1.7) && foe.getHealth() > DRAIN + 1) {
                    foe.setHealth(foe.getHealth() - DRAIN);
                    if (age % 8 == 0) foe.level.broadcastEntityEvent(foe, (byte) 2);
                }
                if (age % 20 == 0 && foe instanceof Player player) player.displayClientMessage(new TranslatableComponent("message.levelzombies.dawn.totem"), true);
                return true;
            });
        }

        @Override
        boolean isOver(int age) {
            return super.isOver(age) || calm > 14;
        }
    }

    /** 참회의 징벌: 종이 울릴 때마다 벼락이 8, 12, 16줄기로 는다. 종소리 중에 때리면 제 머리 위로 떨어진다. */
    static final class Vow extends Rite {
        private static final double[] BELLS = {1.6, 3.4, 5.2, 7};
        private static final double FALL = 1.1;
        private static final double WAVE = 0.3;
        private static final double RADIUS = 1;
        private static final double APART = 2.4;
        private static final int MOST = 3;
        private static final float DAMAGE = 6;
        private static final float SMITE = 10;

        private record Bolt(Vec3 place, int at) {
        }

        private final List<Bolt> bolts = new ArrayList<>();
        private final Map<LivingEntity, Integer> smitten = new HashMap<>();

        Vow(DawnPriest boss) {
            super(boss, 10.4);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.JUDGE);
                boss.hover(0, 0.4, 3);
                boss.show(Kind.VOW, boss.stage(), 0);
                boss.playSound(ModSounds.DAWN_JUDGE, 3, 1);
            }
            if (at(age, 1.4)) boss.openEyes(true);
            if (at(age, 9)) {
                boss.openEyes(false);
                boss.keep(Gesture.IDLE);
            }
            for (int i = 0; i < BELLS.length; i++) {
                if (!at(age, BELLS[i])) continue;
                boss.playSound(ModSounds.DAWN_BELL, 5, 1);
                if (i > 0) ring(age, 4 + 4 * i);
            }
            bolts.removeIf(bolt -> {
                if (age < bolt.at) return false;
                ModSounds.playAt(boss.level, bolt.place, ModSounds.DAWN_PILLAR, 0.8F, 1.1F + boss.getRandom().nextFloat() * 0.2F);
                for (LivingEntity victim : boss.foesAt(bolt.place, RADIUS - 0.1)) boss.strike(victim, DAMAGE, null);
                return true;
            });
            smitten.replaceAll((foe, at) -> {
                if (at != age) return at;
                boss.show(Kind.SMITE, foe.position(), 0);
                ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_PILLAR, 3, 0.7F);
                boss.strike(foe, SMITE, null);
                return -1;
            });
        }

        /** 네 줄기씩 이어서 떨어진다. 첫 줄기는 발밑, 둘째는 달리는 길 앞을 노린다. */
        private void ring(int age, int count) {
            List<LivingEntity> foes = boss.foes();
            if (foes.isEmpty()) return;
            Random random = boss.getRandom();
            for (LivingEntity foe : foes.subList(0, Math.min(MOST, foes.size()))) {
                List<Vec3> places = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    int at = age + ticks(FALL + i / 4 * WAVE);
                    Vec3 place = foe.position();
                    for (int tries = 0; tries < 24; tries++) {
                        if (tries == 0 && i % 4 < 2) place = i % 4 == 0 ? foe.position() : boss.ahead(foe, ticks(0.55 + i / 4 * WAVE));
                        else place = foe.position().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(2.1 + random.nextDouble() * 4.6));
                        Vec3 spot = place;
                        if (flat(spot, boss.stage()) < DawnPriest.STAGE && bolts.stream().noneMatch(bolt -> Math.abs(bolt.at - at) <= 10 && flat(bolt.place, spot) < APART)) break;
                    }
                    place = boss.ground(place);
                    bolts.add(new Bolt(place, at));
                    places.add(place);
                }
                boss.send(new Vision(Kind.BOLTS, boss.getId(), foe.getId(), boss.stage(), (float) RADIUS, places));
            }
        }

        @Override
        boolean guards(DamageSource source) {
            int age = boss.riteAge();
            if (!between(age, 1.4, 9)) return false;
            if (source.getEntity() instanceof LivingEntity sinner && boss.isFoe(sinner) && smitten.getOrDefault(sinner, -1) < age - 1) smitten.put(sinner, age + 6);
            return true;
        }
    }

    /** 결백의 피: 신도를 베면 낙인을 따라 빛 여덟이 쫓아온다. */
    static final class Blood extends Rite {
        private static final int ORBS = 8;

        Blood(DawnPriest boss) {
            super(boss, 7.4);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.BLESS);
                boss.hover(0, 0.6, 3);
            }
            if (at(age, 1.1)) boss.start(Gesture.FLING);
            if (at(age, 1.2)) boss.openEyes(true);
            if (at(age, 6.4)) boss.keep(Gesture.IDLE);
            for (int i = 0; i < ORBS; i++) {
                if (!at(age, 1.8 + i * 0.5)) continue;
                LivingEntity prey = boss.foes().stream().max(Comparator.comparingInt(boss::sin)).orElse(null);
                if (prey == null) return;
                Vec3 front = Vec3.directionFromRotation(0, boss.getYRot()), side = front.yRot(i % 2 == 0 ? 0.9F : -0.9F);
                DawnProp.orb(boss, prey, boss.position().add(side.scale(1.4)).add(0, 1.9, 0), side);
                boss.playSound(ModSounds.DAWN_ORB, 2, 0.95F + 0.03F * i);
            }
        }
    }

    /** 도살자의 참회: 죽인 짐승의 영혼들이 에워싸 묶는다. 웅크리고 고개를 숙이면 떠나간다. */
    static final class Souls extends Rite {
        private static final double BOUND = 1.2;
        private static final double UNTIL = 7.5;
        private static final int BOW_TICKS = 14;
        private static final float BOW_ANGLE = 25;
        private static final float SQUEEZE = 1.5F;

        private final Map<LivingEntity, Integer> bowed = new HashMap<>();
        private int freeAt = -1;

        Souls(DawnPriest boss) {
            super(boss, UNTIL + 1.2);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.keep(Gesture.PRAY);
                boss.hover(0, 0.5, 4);
                for (LivingEntity foe : boss.foes()) {
                    bowed.put(foe, 0);
                    boss.show(Kind.SOULS, foe);
                    ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_SOULS, 2.5F, 1);
                }
            }
            if (age < ticks(BOUND)) return;
            bowed.entrySet().removeIf(entry -> {
                LivingEntity foe = entry.getKey();
                boolean person = foe instanceof Player;
                boolean bows = person ? foe.isShiftKeyDown() && foe.getXRot() >= BOW_ANGLE : age > ticks(4.6);
                entry.setValue(bows ? entry.getValue() + 1 : 0);
                if (entry.getValue() >= BOW_TICKS && age > ticks(1.6) || age >= ticks(UNTIL) || !foe.isAlive()) {
                    Burden.bind(foe, 0);
                    boss.show(Kind.SOULS_FREE, foe);
                    ModSounds.playAt(boss.level, foe.position(), ModSounds.DAWN_SOULS_FREE, 2, 1);
                    return true;
                }
                if (age % 5 == 0) Burden.bind(foe, 8);
                if (person && age % 30 == 0) ((Player) foe).displayClientMessage(new TranslatableComponent("message.levelzombies.dawn.bow"), true);
                // 버둥거릴수록 조여 온다.
                if (age > ticks(2) && age % 12 == 0 && !bows) boss.strike(foe, foe.swinging ? SQUEEZE * 2 : SQUEEZE, null);
                return false;
            });
            if (bowed.isEmpty() && freeAt < 0) freeAt = age;
        }

        @Override
        boolean isOver(int age) {
            return super.isOver(age) || freeAt >= 0 && age > freeAt + 24;
        }

        @Override
        void end() {
            bowed.keySet().forEach(foe -> Burden.bind(foe, 0));
        }
    }

    /** 빛의 창: 창 일곱 자루가 하나씩 날아온다. */
    static final class Spears extends Rite {
        private static final int COUNT = 7;
        private static final double FIRST = 1.75;
        private static final double GAP = 0.42;
        private static final double AIMED = 0.22;
        private static final double FLIGHT = 20;
        private static final double RADIUS = 0.55;
        private static final float DAMAGE = 6;

        private final Vec3[] aims = new Vec3[COUNT];
        private final int[] lands = new int[COUNT];

        Spears(DawnPriest boss) {
            super(boss, 5.6);
        }

        /** 등 뒤에 부채꼴로 떠 있는 창의 자리. 화면 쪽과 같은 식이다. */
        static Vec3 from(DawnPriest boss, int index) {
            double angle = (index - 3) * 24 * Mth.DEG_TO_RAD, size = boss.isTitan() ? 1.7 : 1;
            Vec3 front = Vec3.directionFromRotation(0, boss.getYRot()), side = new Vec3(-front.z, 0, front.x);
            return boss.position().add(side.scale(Math.sin(angle) * 2.9 * size)).subtract(front.scale(0.75)).add(0, (2.75 + Math.cos(angle) * 2.1) * size, 0);
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.start(Gesture.SPEARS);
                boss.show(Kind.SPEARS, boss.position(), 0);
                boss.playSound(ModSounds.DAWN_SPEARS, 3, 1);
            }
            if (at(age, 1.4)) boss.start(Gesture.FLING);
            if (at(age, 4.75)) boss.keep(Gesture.IDLE);
            for (int i = 0; i < COUNT; i++) {
                double throwAt = FIRST + i * GAP;
                if (at(age, throwAt - AIMED)) {
                    LivingEntity foe = boss.anyFoe();
                    if (foe == null) continue;
                    aims[i] = boss.ground(boss.ahead(foe, 3));
                    lands[i] = ticks(throwAt) + Math.max(1, (int) Math.round(from(boss, i).distanceTo(aims[i]) / FLIGHT * 20));
                    boss.show(Kind.SPEAR, aims[i], i);
                }
                if (aims[i] == null) continue;
                if (at(age, throwAt)) boss.playSound(ModSounds.DAWN_SPEAR_THROW, 2, 0.95F + boss.getRandom().nextFloat() * 0.1F);
                if (age != lands[i]) continue;
                ModSounds.playAt(boss.level, aims[i], ModSounds.DAWN_SPEAR_HIT, 1.2F, 1);
                for (LivingEntity victim : boss.foesAt(aims[i], RADIUS)) boss.strike(victim, DAMAGE, from(boss, i));
            }
        }
    }
}
