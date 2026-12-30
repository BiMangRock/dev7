package levelzombies.dawn;

import levelzombies.ModSounds;
import levelzombies.hostage.Hostage;
import levelzombies.hostage.Hostages;
import levelzombies.mob.ModMobs;
import levelzombies.net.Vision;
import levelzombies.net.Vision.Kind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 교주를 따르는 신도 여섯과 그들이 숨을 고해소 여섯. 신도는 한 종류에 하나뿐이라 베이면 다시 오지 않는다.
 * 싸우는 동안 고해소로 밀어 넣으면 구한 것이고, 끝까지 남은 신도는 제물이 된다.
 */
final class Congregation {
    enum Fate {ALIVE, SAVED, SLAIN, OFFERED}

    /** 고해소 하나가 바라보는 방향과 자리. 양옆에 셋씩 있다. */
    private static final double BOOTH_SIDE = 10.4;
    private static final double BOOTH_GAP = 6;
    private static final double BOOTH_TURN = 58;
    private static final double BOOTH_FRONT = 2.06;
    static final int BOOTHS = 6;
    private static final double RELIC_Z = 4.75;

    /** 문 앞에서 이 거리 안이면 밀려 들어간다. */
    private static final double SHELTER = 3.4;
    private static final double SHELTER_ANGLE = 0.35;

    /** 한꺼번에 상대를 붙들러 가는 신도의 수 */
    private static final int MOST_CHASING = 2;
    private static final int SHIFT = 160;
    /** 상인 셋의 곁을 지키는 신도. 왼쪽부터 차례대로 */
    private static final Follower.Kind[] GUARDS = {Follower.Kind.CONFESSOR, Follower.Kind.CANDLE, Follower.Kind.CHOIR};
    private static final double GUARD_ANGLE = Math.cos(Math.toRadians(60));

    private final DawnPriest boss;
    private final Map<Follower.Kind, Follower> flock = new EnumMap<>(Follower.Kind.class);
    private final Map<Follower.Kind, Fate> fates = new EnumMap<>(Follower.Kind.class);
    private final Follower.Kind[] sheltered = new Follower.Kind[BOOTHS];
    private final DawnProp[] booths = new DawnProp[BOOTHS];
    @Nullable
    private DawnProp relic;
    private boolean unlocked;
    private int prayUntil;
    /** 신도가 곁을 지키는 상인들 */
    private final Map<Follower.Kind, Hostage> wards = new EnumMap<>(Follower.Kind.class);

    Congregation(DawnPriest boss) {
        this.boss = boss;
        for (Follower.Kind kind : Follower.Kind.values()) fates.put(kind, Fate.ALIVE);
    }

    // ---- 구한 수 ----

    Fate fate(Follower.Kind kind) {
        return fates.get(kind);
    }

    int count(Fate fate) {
        return (int) fates.values().stream().filter(one -> one == fate).count();
    }

    void sacrifice(Follower.Kind kind) {
        fates.put(kind, Fate.OFFERED);
        Follower follower = flock.remove(kind);
        if (follower != null) follower.vanish();
    }

    /** 시험용. 구한 수를 정한다. 모자라면 남은 신도부터 넣고, 많으면 다시 풀어 준다. */
    void setSaved(int count) {
        for (int i = 0; i < BOOTHS; i++) {
            Follower.Kind kind = Follower.Kind.values()[i];
            sheltered[i] = i < count ? kind : null;
            fates.put(kind, i < count ? Fate.SAVED : boss.isLast() ? Fate.OFFERED : Fate.ALIVE);
            Follower follower = i < count ? flock.remove(kind) : null;
            if (follower != null) follower.vanish();
        }
    }

    // ---- 매 틱 ----

    void tick() {
        if (boss.phase() == DawnPriest.Phase.ENDING) return;
        flock.values().removeIf(follower -> !follower.isAlive() || follower.isRemoved());
        if (boss.tickCount % 10 == 1) {
            wards.clear();
            for (Hostage hostage : Hostages.of(boss)) wards.put(GUARDS[hostage.slot()], hostage);
        }
        if (boss.tickCount % 10 == 2) furnish();
        boolean vigil = boss.phase() == DawnPriest.Phase.VIGIL, gone = boss.phase() == DawnPriest.Phase.RISING || boss.phase() == DawnPriest.Phase.OFFER || boss.isLast();
        if (boss.tickCount % (vigil ? 3 : 12) == 0 && !gone && (vigil || boss.getTarget() != null)) {
            for (Follower.Kind kind : Follower.Kind.values()) {
                if (flock.containsKey(kind) || fate(kind) != Fate.ALIVE) continue;
                call(kind);
                break;
            }
        }
        if (boss.tickCount % 20 == 0) sendOut();
    }

    // ---- 고해소와 유물 ----

    private Vec3 booth(int index) {
        return boss.on(index < 3 ? -BOOTH_SIDE : BOOTH_SIDE, (index % 3 - 1) * BOOTH_GAP);
    }

    /** 문이 바라보는 쪽 */
    private static Vec3 front(int index) {
        double angle = Math.toRadians(index < 3 ? BOOTH_TURN : -BOOTH_TURN);
        return new Vec3(Math.sin(angle), 0, -Math.cos(angle));
    }

    /** 있어야 할 것이 없으면 다시 세운다. 월드에 저장하지 않으므로 다시 들어왔을 때도 여기서 세운다. */
    private void furnish() {
        for (int i = 0; i < BOOTHS; i++) {
            if (booths[i] == null || booths[i].isRemoved()) booths[i] = DawnProp.booth(boss, booth(i), (float) (index(i) * BOOTH_TURN));
            booths[i].setLeft(sheltered[i] != null ? DawnProp.SHUT : unlocked || boss.phase() != DawnPriest.Phase.OPENING && boss.phase() != DawnPriest.Phase.VIGIL ? DawnProp.OPEN : DawnProp.LOCKED);
        }
        if (boss.phase() == DawnPriest.Phase.VIGIL && (relic == null || relic.isRemoved())) relic = DawnProp.relic(boss, boss.on(0, RELIC_Z));
        if (boss.phase() != DawnPriest.Phase.VIGIL && relic != null) relic.discard();
    }

    private static int index(int booth) {
        return booth < 3 ? -1 : 1;
    }

    /** 싸움이 시작되면 쇠사슬이 하나씩 풀린다. */
    void unlock(int index) {
        unlocked = true;
        if (booths[index] == null || booths[index].isRemoved()) return;
        booths[index].setLeft(sheltered[index] != null ? DawnProp.SHUT : DawnProp.OPEN);
        ModSounds.playAt(boss.level, booths[index].position(), ModSounds.DAWN_SHIELD_BREAK, 1, 1.5F);
    }

    /** 밀려나는 신도가 빈 고해소의 문 앞이면 안으로 들어가고 문이 닫힌다. */
    boolean shelter(Follower follower, Vec3 way, @Nullable LivingEntity by) {
        if (boss.phase() != DawnPriest.Phase.LAW && boss.phase() != DawnPriest.Phase.PURGE || fate(follower.kind()) != Fate.ALIVE) return false;
        for (int i = 0; i < BOOTHS; i++) {
            if (sheltered[i] != null) continue;
            Vec3 place = booth(i), gap = place.subtract(follower.position()).multiply(1, 0, 1);
            if (place.add(front(i).scale(BOOTH_FRONT)).subtract(follower.position()).horizontalDistance() > SHELTER || gap.normalize().dot(way.normalize()) < SHELTER_ANGLE) continue;
            sheltered[i] = follower.kind();
            fates.put(follower.kind(), Fate.SAVED);
            freeWard(follower, by);
            follower.enter(place);
            boss.savedOne();
            boss.send(new Vision(Kind.SAVED, boss.getId(), -1, place, boss.saved(), List.of(front(i))));
            ModSounds.playAt(boss.level, place, ModSounds.DAWN_CONFESS, 2, 1.2F);
            ModSounds.playAt(boss.level, place, ModSounds.DAWN_ALTAR, 1.2F, 1.6F);
            for (LivingEntity foe : boss.foes()) if (foe instanceof Player player) player.displayClientMessage(new TranslatableComponent("message.levelzombies.dawn.saved", follower.getDisplayName(), boss.saved()), true);
            return true;
        }
        return false;
    }

    // ---- 신도 ----

    @Nullable
    Hostage wardOf(Follower.Kind kind) {
        Hostage ward = wards.get(kind);
        return ward != null && ward.isBound() ? ward : null;
    }

    @Nullable
    Follower guardOf(Hostage hostage) {
        Follower guard = flock.get(GUARDS[hostage.slot()]);
        return guard != null && guard.isAlive() ? guard : null;
    }

    /** 신도를 밀쳐내거나 베면 기도가 끊기고 상인이 풀려난다. */
    void freeWard(Follower follower, @Nullable LivingEntity by) {
        Hostage ward = wardOf(follower.kind());
        if (ward != null && ward.state() == Hostage.State.PRAYING) ward.free(by);
    }

    private void call(Follower.Kind kind) {
        Follower follower = ModMobs.DAWN_FOLLOWER.get().create(boss.level);
        if (follower == null) return;
        Vec3 post = boss.phase() == DawnPriest.Phase.VIGIL ? follower.route(boss, kind) : post(kind);
        follower.join(boss, kind);
        follower.moveTo(post.x, post.y, post.z, 180, 0);
        boss.level.addFreshEntity(follower);
        flock.put(kind, follower);
    }

    /** 신도가 서 있는 자리 */
    Vec3 post(Follower.Kind kind) {
        if (kind == Follower.Kind.KNIGHT && boss.phase() != DawnPriest.Phase.OPENING) return boss.ground(boss.position().add(Vec3.directionFromRotation(0, boss.getYRot()).scale(2.2)));
        Hostage ward = wardOf(kind);
        if (ward != null) return boss.ground(Hostages.beside(ward));
        double angle = (kind.ordinal() * 60 + 30) * Mth.DEG_TO_RAD;
        return boss.on(Math.sin(angle) * 6.2, Math.cos(angle) * 6 + 0.5);
    }

    /** 순교자와 고해 사제가 먼저 나서고, 나머지는 돌아가며 나선다. */
    private void sendOut() {
        List<Follower> ready = new ArrayList<>(flock.values());
        ready.removeIf(follower -> {
            Hostage ward = wardOf(follower.kind());
            boolean stays = follower.kind() == Follower.Kind.KNIGHT || ward != null && ward.needsGuard();
            if (stays) follower.chase(false);
            return stays;
        });
        int turn = boss.tickCount / SHIFT;
        ready.sort(Comparator.comparingInt(follower -> (follower.kind().ordinal() + turn) % Follower.Kind.values().length));
        boolean calm = boss.phase() != DawnPriest.Phase.LAW && boss.phase() != DawnPriest.Phase.PURGE || boss.skill() != null && boss.skill().calmsFlock();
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
        return boss.tickCount < prayUntil;
    }

    void killed(Follower follower, @Nullable LivingEntity killer) {
        if (fate(follower.kind()) == Fate.ALIVE) fates.put(follower.kind(), Fate.SLAIN);
        freeWard(follower, killer);
        boolean martyr = follower.kind() == Follower.Kind.MARTYR;
        if (martyr) {
            for (Follower other : all()) if (other != follower && other.isAlive()) other.bless();
        }
        if (killer != null && boss.isFoe(killer)) boss.sinned(killer, martyr ? 2 : 1);
    }

    void leave() {
        all().forEach(Follower::vanish);
        flock.clear();
        for (DawnProp booth : booths) if (booth != null) booth.discard();
        if (relic != null) relic.discard();
    }

    // ---- 저장 ----

    void save(CompoundTag tag) {
        CompoundTag kept = new CompoundTag();
        fates.forEach((kind, fate) -> kept.putString(kind.name(), fate.name()));
        tag.put("Fates", kept);
        tag.putIntArray("Booths", Arrays.stream(sheltered).mapToInt(kind -> kind == null ? -1 : kind.ordinal()).toArray());
    }

    /** 예전에 저장한 싸움에는 적혀 있지 않다. 그때는 모두 살아 있고 아무도 구하지 않은 것이다. */
    void load(CompoundTag tag) {
        CompoundTag kept = tag.getCompound("Fates");
        int[] inside = tag.getIntArray("Booths");
        for (Follower.Kind kind : Follower.Kind.values()) if (kept.contains(kind.name())) fates.put(kind, Fate.valueOf(kept.getString(kind.name())));
        for (int i = 0; i < Math.min(BOOTHS, inside.length); i++) sheltered[i] = inside[i] < 0 ? null : Follower.Kind.values()[inside[i]];
    }
}
