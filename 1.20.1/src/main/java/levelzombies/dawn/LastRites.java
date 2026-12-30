package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** 마지막 제물과, 최종 단계에만 나오는 정화. 시간은 초로 적는다. */
final class LastRites {
    private LastRites() {
    }

    /** 궁극기 마지막 제물: 구하지 못한 신도들이 빛으로 터지고, 그 힘을 삼킨 신이 새로운 여명으로 날개를 편다. */
    static final class Offer extends Rite {
        /** 신도마다 선 자리 */
        private static final double[][] SPOTS = {{-4.4, -0.5}, {4.4, 0.4}, {-2.1, 2.1}, {5.25, -2.75}, {-5.75, -3.25}, {1.9, -1.9}};
        private static final double BURSTS = 4.4;
        private static final double GAP = 0.34;
        private static final double COCOON = 7.1;
        private static final double SPREAD = 10.6;
        private static final double DONE = 15;

        private final List<Follower.Kind> offered = new ArrayList<>();

        Offer(DawnPriest boss) {
            super(boss, DONE);
            for (Follower.Kind kind : Follower.Kind.values()) if (boss.flock().fate(kind) == Congregation.Fate.ALIVE) offered.add(kind);
        }

        static Vec3 spot(DawnPriest boss, Follower.Kind kind) {
            double[] at = SPOTS[kind.ordinal()];
            return boss.on(at[0], at[1]);
        }

        @Override
        void tick(int age) {
            boss.hover(0, age < ticks(1.2) ? 0 : DawnPriest.FLY, 3, 1.8);
            if (age == 0) {
                boss.start(Gesture.JUDGE);
                boss.play(DawnPriest.Tune.UNMASK);
                boss.say(Line.OFFER);
                boss.send(new Vision(Kind.OFFER, boss.getId(), -1, boss.stage(), boss.saved(), offered.stream().map(kind -> spot(boss, kind)).toList()));
                boss.playSound(ModSounds.DAWN_GENESIS_CHARGE, 4, 0.7F);
            }
            if (at(age, 4) && offered.isEmpty()) boss.say(boss.saved() == Congregation.BOOTHS ? Line.NONE : Line.LAST);
            for (int i = 0; i < offered.size(); i++) if (at(age, BURSTS + i * GAP)) burst(offered.get(i));
            if (at(age, COCOON)) {
                boss.start(Gesture.COCOON);
                boss.playSound(ModSounds.DAWN_BLIND, 4, 0.6F);
            }
            if (at(age, SPREAD)) {
                boss.start(Gesture.DAWN);
                boss.dawn();
                boss.playSound(ModSounds.DAWN_UNMASK, 6, 0.8F);
                boss.playSound(ModSounds.DAWN_GENESIS, 4, 1.2F);
            }
            if (at(age, SPREAD + 1.4)) boss.say(Line.dawn(boss.saved()));
            if (at(age, SPREAD + 3.8)) {
                boss.keep(Gesture.IDLE);
                boss.foes().forEach(foe -> DawnPriest.tell(foe, "last"));
            }
        }

        private void burst(Follower.Kind kind) {
            Vec3 place = boss.flock().all().stream().filter(one -> one.kind() == kind).map(Follower::position).findFirst().orElse(spot(boss, kind));
            boss.show(Kind.OFFERED, place, kind.ordinal());
            boss.inherit(kind);
            ModSounds.playAt(boss.level(), place, ModSounds.DAWN_FOLLOWER_ASCEND, 3, 0.8F);
            ModSounds.playAt(boss.level(), place, ModSounds.DAWN_MIRROR_BREAK, 2, 1.4F);
        }
    }

    /** 하늘의 프리즘: 신이 높이 떠올라 색유리 보석을 떨어뜨린다. 많이 구할수록 적고, 작고, 느리다. */
    static final class PrismFall extends Rite {
        private static final double FIRST = 3;
        private static final double SPAN = 11.4;
        private static final double QUICKER = 0.88;
        private static final double UP = 8;
        private static final double WIDE = 8.5;
        private static final double BIG = 1.25;
        private static final float SHARE = 0.12F;

        private record Gem(Vec3 place, double radius, int at) {
        }

        private final int count;
        private final double warn;
        private final double size;
        private final List<Gem> gems = new ArrayList<>();

        PrismFall(DawnPriest boss) {
            super(boss, 18);
            count = Mercy.FALLING[boss.saved()];
            warn = Mercy.FALLING_WARN[boss.saved()];
            size = Mercy.FALLING_SIZE[boss.saved()];
        }

        /** 갈수록 촘촘해진다. */
        private int landsAt(int index) {
            return ticks(FIRST + SPAN * Math.pow(index / (count - 1.0), QUICKER));
        }

        @Override
        void tick(int age) {
            if (age == 0) {
                boss.keep(Gesture.GENESIS);
                boss.playSound(ModSounds.DAWN_PRISM_RISE, 5, 0.7F);
                boss.foes().forEach(foe -> DawnPriest.tell(foe, "prismfall"));
            }
            boss.hover(0, age < ticks(16) ? UP : DawnPriest.FLY, 4, 1.6);
            for (int i = 0; i < count; i++) if (age == landsAt(i) - ticks(warn)) drop(i, age);
            gems.removeIf(gem -> {
                if (age < gem.at) return false;
                ModSounds.playAt(boss.level(), gem.place, ModSounds.DAWN_GLASS_FALL, 1.4F, (float) (1.5 - 0.35 * gem.radius));
                for (LivingEntity victim : boss.foesAt(gem.place, gem.radius)) boss.scorch(victim, SHARE, null);
                return true;
            });
            if (at(age, 17)) boss.keep(Gesture.IDLE);
        }

        private void drop(int index, int age) {
            LivingEntity foe = boss.anyFoe();
            if (foe == null) return;
            double radius = size * (index % 5 == 4 ? BIG : 1);
            Vec3 place = foe.position();
            // 셋에 하나는 발밑을, 나머지는 무대 여기저기를 노린다.
            if (index % 3 != 0) {
                double angle = boss.getRandom().nextDouble() * Math.PI * 2, far = Math.sqrt(boss.getRandom().nextDouble()) * WIDE;
                place = boss.stage().add(Math.sin(angle) * far, 0, Math.cos(angle) * far - 2);
            }
            place = boss.ground(place);
            gems.add(new Gem(place, radius, age + ticks(warn)));
            boss.send(new Vision(Kind.PRISMFALL, boss.getId(), index, place, (float) radius, List.of(new Vec3(warn / boss.pace(), 0, 0))));
        }

        @Override
        boolean letsGeysers() {
            return false;
        }
    }
}
