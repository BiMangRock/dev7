package levelzombies.dawn;

import levelzombies.mob.ModMobs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 교주를 따르는 신도들. 한 종류에 하나씩 있고, 베이면 한참 뒤에 다시 온다. */
final class Congregation {
    private static final int RETURN_LAW = 500;
    private static final int RETURN_PURGE = 800;
    private static final int MOST_PURGE = 3;
    /** 한꺼번에 상대를 붙들러 가는 신도의 수 */
    private static final int MOST_CHASING = 2;
    private static final int SHIFT = 160;
    private static final double GUARD_ANGLE = Math.cos(Math.toRadians(60));

    private final DawnPriest boss;
    private final Map<Follower.Kind, Follower> flock = new EnumMap<>(Follower.Kind.class);
    private final Map<Follower.Kind, Integer> returns = new EnumMap<>(Follower.Kind.class);
    private int prayUntil;

    Congregation(DawnPriest boss) {
        this.boss = boss;
    }

    void tick() {
        if (boss.phase() == DawnPriest.Phase.ENDING) return;
        flock.values().removeIf(follower -> {
            if (follower.isAlive() && !follower.isRemoved()) return false;
            returns.put(follower.kind(), boss.tickCount + (boss.isTitan() ? RETURN_PURGE : RETURN_LAW));
            return true;
        });
        // 하늘에서 내려온 다음에 하나씩 모여든다.
        if (boss.tickCount % 12 == 0 && boss.phase() != DawnPriest.Phase.RISING && boss.getTarget() != null && (!boss.isTitan() || flock.size() < MOST_PURGE)) {
            for (Follower.Kind kind : Follower.Kind.values()) {
                if (flock.containsKey(kind) || returns.getOrDefault(kind, 0) > boss.tickCount) continue;
                call(kind);
                break;
            }
        }
        if (boss.tickCount % 20 == 0) sendOut();
    }

    private void call(Follower.Kind kind) {
        Follower follower = ModMobs.DAWN_FOLLOWER.get().create(boss.level);
        if (follower == null) return;
        Vec3 post = post(kind);
        follower.join(boss, kind);
        follower.moveTo(post.x, post.y, post.z, 180, 0);
        boss.level.addFreshEntity(follower);
        flock.put(kind, follower);
    }

    /** 신도가 서 있는 자리 */
    Vec3 post(Follower.Kind kind) {
        if (kind == Follower.Kind.KNIGHT) return boss.ground(boss.position().add(Vec3.directionFromRotation(0, boss.getYRot()).scale(2.2)));
        double angle = (kind.ordinal() * 60 + 30) * Mth.DEG_TO_RAD;
        return boss.on(Math.sin(angle) * 8.5, Math.cos(angle) * 7 + 1);
    }

    /** 순교자와 고해 사제가 먼저 나서고, 나머지는 돌아가며 나선다. */
    private void sendOut() {
        List<Follower> ready = new ArrayList<>(flock.values());
        ready.removeIf(follower -> follower.kind() == Follower.Kind.KNIGHT);
        int turn = boss.tickCount / SHIFT;
        ready.sort(Comparator.comparingInt(follower -> (follower.kind().ordinal() + turn) % Follower.Kind.values().length));
        boolean calm = boss.phase() != DawnPriest.Phase.LAW && boss.phase() != DawnPriest.Phase.PURGE || boss.skill() == DawnPriest.Skill.GENESIS || boss.skill() == DawnPriest.Skill.SOULS;
        for (int i = 0; i < ready.size(); i++) ready.get(i).chase(!calm && i < MOST_CHASING);
    }

    List<Follower> all() {
        return List.copyOf(flock.values());
    }

    /** 그쪽에서 오는 공격을 막아선 성기사 */
    @Nullable
    Follower guarding(@Nullable Vec3 from) {
        Follower knight = flock.get(Follower.Kind.KNIGHT);
        if (knight == null || from == null || !knight.isAlive() || !knight.canGuard() || knight.distanceToSqr(boss) > 3.4 * 3.4) return null;
        Vec3 there = from.subtract(boss.position()).multiply(1, 0, 1), here = knight.position().subtract(boss.position()).multiply(1, 0, 1);
        return there.lengthSqr() < 0.01 || here.lengthSqr() < 0.01 || there.normalize().dot(here.normalize()) < GUARD_ANGLE ? null : knight;
    }

    void pray(int ticks) {
        prayUntil = boss.tickCount + ticks;
    }

    boolean isPraying() {
        return boss.tickCount < prayUntil || boss.phase() == DawnPriest.Phase.OPENING;
    }

    void killed(Follower follower, @Nullable LivingEntity killer) {
        boolean martyr = follower.kind() == Follower.Kind.MARTYR;
        if (martyr) {
            for (Follower other : all()) if (other != follower && other.isAlive()) other.bless();
        }
        if (killer != null && boss.isFoe(killer)) boss.sinned(killer, martyr ? 2 : 1);
    }

    void leave() {
        all().forEach(Follower::vanish);
        flock.clear();
    }
}
