package levelzombies.mob;

import levelzombies.ModSounds;
import levelzombies.mob.Chloris.Action;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 나비 악몽 한 번. 나비 떼가 가시덩굴 줄을 따라 휩쓸고, 꽃길 줄은 안전하다.
 * 금빛 나비는 위험한 줄에만 머물며 다가가면 달아나다가 지친다. 맞히면 꿈이 깨지고, 그동안 클로리스는 꿈 밖에서 회복한다.
 */
final class Nightmare {
    /** 세로줄과 가로줄의 자리와 길이 (블록). 앞은 클로리스가 있던 쪽이고 오른쪽과 뒤가 +다. */
    private static final double[] COLUMNS = {-6.25, -3.125, 0, 3.125, 6.25};
    private static final double[] LINES = {-2.5, 0.25, 3, 5.75};
    private static final double COLUMN_FROM = -4.9;
    private static final double COLUMN_TO = 8.1;
    private static final double LINE_HALF = 9.4;
    private static final double ROW_HALF = 1.15;
    private static final double ROW_HIGH = 2.4;
    private static final float ROW_DAMAGE = 8;
    private static final int FIRST_ROW = 8;
    private static final double RANGE = 30;
    private static final float HEAL = 0.01F;

    /** 나비가 달아나기 시작하는 거리와 다시 마음을 놓는 거리 */
    private static final double SCARED = 5;
    private static final double CALM = 6.5;
    /** 이만큼 달아나면 지쳐서 이만큼 쉰다 (틱). */
    private static final int BREATH = 30;
    private static final int TIRED = 24;
    private static final double DRIFT = 0.16;
    private static final double FLEE = 0.42;
    private static final double HIGH = 1.7;
    private static final double LOW = 0.55;

    private record Row(Vec3 from, Vec3 to) {
        private Vec3 at(double part) {
            return from.add(to.subtract(from).scale(part));
        }
    }

    private final HardChloris chloris;
    private final Vec3 middle;
    private final Vec3 ahead;
    private final Vec3 right;
    private List<Row> dangers = List.of();
    private final Set<LivingEntity> swept = new HashSet<>();
    @Nullable
    private ChlorisAsh moth;
    private Vec3 goal;
    private int fled;
    private int resting;

    Nightmare(HardChloris chloris, LivingEntity target) {
        this.chloris = chloris;
        Vec3 way = chloris.position().subtract(target.position()).multiply(1, 0, 1);
        ahead = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, chloris.yBodyRot + 180) : way.normalize();
        right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 ground = chloris.groundBelow(target.position().add(0, 1, 0));
        middle = (ground == null ? target.position() : ground).add(ahead.scale(2.5));
        goal = middle.add(0, HIGH, 0);
        ChlorisCue.DREAM.showAt(chloris, middle, List.of(chloris.position()));
    }

    /** right쪽으로 x, 뒤로 z */
    private Vec3 place(double x, double z) {
        return middle.add(right.scale(x)).subtract(ahead.scale(z));
    }

    private List<LivingEntity> foes() {
        return chloris.level.getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(RANGE), chloris::isFoe);
    }

    void tick(int age) {
        if (age < 0) return;
        if (age == 0) {
            moth = ChlorisAsh.gold(chloris, place(-3, -2).add(0, HIGH, 0));
            chloris.playSound(ModSounds.MIRAGE_SPLIT, 3, 0.6F);
        }
        List<LivingEntity> foes = foes();
        if (moth == null || !moth.isAlive() || foes.isEmpty() || age > ChlorisCue.DREAM_SECONDS * 20) {
            chloris.start(Action.NONE);
            return;
        }
        if (age > 0 && age % 20 == 0) heal();
        int time = age - FIRST_ROW;
        if (time >= 0) {
            int step = time % ChlorisCue.ROW_EVERY;
            if (step == 0) announce(time / ChlorisCue.ROW_EVERY, foes);
            if (step >= ChlorisCue.ROW_WARN && step <= ChlorisCue.ROW_WARN + ChlorisCue.ROW_SWEEP) sweep((step - ChlorisCue.ROW_WARN) / (double) ChlorisCue.ROW_SWEEP, foes);
        }
        flutter(foes);
    }

    /** 다시 피어났을 때의 체력보다 많아지지는 않는다. */
    private void heal() {
        float most = chloris.getMaxHealth() * HardChloris.REBORN_HEALTH;
        if (chloris.getHealth() < most) chloris.setHealth(Math.min(most, chloris.getHealth() + chloris.getMaxHealth() * HEAL));
    }

    // ---- 휩쓰는 줄 ----

    /** 세로와 가로를 번갈아 쓴다. 안전한 줄은 상대가 걸어서 닿을 수 있게 바로 옆에 둔다. */
    private void announce(int turn, List<LivingEntity> foes) {
        boolean along = turn % 2 == 0;
        double[] rows = along ? COLUMNS : LINES;
        LivingEntity target = chloris.getTarget() == null ? foes.get(0) : chloris.getTarget();
        Vec3 gap = target.position().subtract(middle);
        double stands = along ? gap.dot(right) : -gap.dot(ahead);
        int near = 0;
        for (int i = 1; i < rows.length; i++) if (Math.abs(rows[i] - stands) < Math.abs(rows[near] - stands)) near = i;
        int safe = near + (chloris.getRandom().nextBoolean() ? 1 : -1);
        if (safe < 0 || safe >= rows.length) safe = near == 0 ? 1 : near - 1;
        // 셋째 줄부터는 안전한 줄이 하나 더 있을 때도 있다.
        int second = turn >= 2 ? chloris.getRandom().nextInt(rows.length) : safe;
        List<Vec3> dangerous = new ArrayList<>(List.of(chloris.position())), calm = new ArrayList<>(dangerous);
        List<Row> next = new ArrayList<>();
        for (int i = 0; i < rows.length; i++) {
            Row row = along ? new Row(place(rows[i], COLUMN_FROM), place(rows[i], COLUMN_TO)) : new Row(place(-LINE_HALF, rows[i]), place(LINE_HALF, rows[i]));
            boolean safely = i == safe || i == second;
            if (!safely) next.add(row);
            (safely ? calm : dangerous).addAll(List.of(row.from, row.to));
        }
        dangers = next;
        swept.clear();
        // 첫 자리는 장면의 앞을 정하는 데만 쓴다.
        ChlorisCue.DREAM_ROWS.showAt(chloris, middle, dangerous);
        ChlorisCue.DREAM_PATHS.showAt(chloris, middle, calm);
        chloris.level.playSound(null, middle.x, middle.y, middle.z, ModSounds.SKY_FLOWER_WARN, chloris.getSoundSource(), 1.5F, 1.4F);
        drift();
    }

    private void sweep(double part, List<LivingEntity> foes) {
        if (part == 0) chloris.level.playSound(null, middle.x, middle.y, middle.z, ModSounds.CHLORIS_FLAP, chloris.getSoundSource(), 3, 1.3F);
        for (LivingEntity victim : foes) {
            if (swept.contains(victim) || Math.abs(victim.getY() - middle.y) > ROW_HIGH) continue;
            for (Row row : dangers) {
                Vec3 way = row.to.subtract(row.from), gap = victim.position().subtract(row.from).multiply(1, 0, 1);
                double length = way.length(), along = gap.dot(way) / length;
                if (Math.abs(along - part * length) > 1.4 || gap.subtract(way.scale(along / length)).length() > ROW_HALF) continue;
                swept.add(victim);
                if (victim.hurt(DamageSource.indirectMagic(chloris, chloris), ROW_DAMAGE)) Chloris.toss(victim, way.scale(0.5 / length).add(0, 0.3, 0));
                break;
            }
        }
    }

    // ---- 금빛 나비 ----

    /** 위험한 줄 가운데 한 곳으로 옮겨 간다. */
    private void drift() {
        if (dangers.isEmpty()) return;
        Row row = dangers.get(chloris.getRandom().nextInt(dangers.size()));
        goal = row.at(0.25 + 0.5 * chloris.getRandom().nextDouble()).add(0, HIGH, 0);
    }

    private void flutter(List<LivingEntity> foes) {
        LivingEntity hunter = foes.stream().min(Comparator.comparingDouble(moth::distanceToSqr)).orElseThrow();
        Vec3 here = moth.position();
        if (resting > 0) {
            moth.setPos(here.x, Mth.lerp(0.25, here.y, middle.y + LOW), here.z);
            if (--resting == 0) moth.setState(ChlorisAsh.CALMED);
            return;
        }
        double away = hunter.position().subtract(here).horizontalDistance();
        boolean flees = away < (moth.state() == ChlorisAsh.FLEEING ? CALM : SCARED);
        if (flees && (moth.state() != ChlorisAsh.FLEEING || here.distanceToSqr(goal) < 1)) escape(hunter, here);
        if (flees != (moth.state() == ChlorisAsh.FLEEING)) moth.setState(flees ? ChlorisAsh.FLEEING : ChlorisAsh.CALMED);
        if (flees && ++fled >= BREATH) {
            fled = 0;
            resting = TIRED;
            moth.setState(ChlorisAsh.RESTING);
            return;
        }
        double time = chloris.tickCount * 0.2;
        Vec3 way = goal.add(0.3 * Math.sin(time), 0.25 * Math.sin(time * 1.5), 0.25 * Math.sin(time * 1.3 + 1)).subtract(here);
        double speed = Math.min(flees ? FLEE : DRIFT, way.length());
        if (way.lengthSqr() < 1e-4) return;
        way = way.normalize();
        moth.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        moth.setPos(here.add(way.scale(speed)));
    }

    /** 위험한 줄에서 쫓는 이와 가장 먼 쪽으로 달아난다. */
    private void escape(LivingEntity hunter, Vec3 here) {
        double best = -100;
        for (Row row : dangers) {
            for (int i = 1; i < 8; i++) {
                Vec3 spot = row.at(i / 8.0);
                double score = spot.subtract(hunter.position()).horizontalDistance() - 0.35 * spot.subtract(here).horizontalDistance();
                if (score <= best) continue;
                best = score;
                goal = spot.add(0, HIGH, 0);
            }
        }
    }

    /** 금빛 나비를 맞혔다. 꿈이 깨지고 클로리스가 떨어진다. */
    static void wake(HardChloris chloris, ChlorisAsh moth) {
        if (chloris.action() != Action.NIGHTMARE) return;
        ChlorisCue.AWAKEN.showAt(chloris, moth.position(), List.of(chloris.position()));
        chloris.level.playSound(null, moth.blockPosition(), SoundEvents.GLASS_BREAK, chloris.getSoundSource(), 3, 0.7F);
        chloris.level.playSound(null, moth.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, chloris.getSoundSource(), 3, 1);
        moth.discard();
        chloris.start(Action.FALLEN);
    }
}
