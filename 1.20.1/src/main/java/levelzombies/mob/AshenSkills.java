package levelzombies.mob;

import levelzombies.Harm;
import levelzombies.ModSounds;
import levelzombies.mob.Chloris.Action;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 각성한 클로리스만 쓰는 스킬. 스킬이 시든 꽃을 남기고, 꽃이 많이 쌓이면 시든 만개를 쓴다. */
final class AshenSkills {
    private static final List<Action> BIG = List.of(Action.QUILLS, Action.DROUGHT, Action.FLOCK, Action.EMBERS, Action.WRAP, Action.FULL_BLOOM, Action.NIGHTMARE);
    private static final List<Action> ALOFT = List.of(Action.QUILLS, Action.EMBERS, Action.DROUGHT, Action.FLOCK);
    private static final List<Action> BELOW = List.of(Action.WRAP, Action.FULL_BLOOM);
    /** 큰 스킬 사이에 쉬는 틱 */
    private static final int REST = 45;

    static final int QUILL_COUNT = 9;
    private static final int QUILL_BLOOMS = 3;

    private static final int RAIN_FROM = 16;
    private static final int RAIN_TO = 72;
    private static final int RAIN_EVERY = 4;
    /** 이만큼 떨어질 때마다 하나가 시든 꽃으로 핀다. 모두 네 송이다. */
    private static final int RAIN_BLOOMS = 4;
    private static final double RAIN_RANGE = 7;

    private static final double SCOURGE_REACH = 6;
    private static final float SCOURGE_DAMAGE = 8;
    /** 이보다 높이 뛰어올라 있으면 채찍이 발밑을 지나간다. */
    private static final double SCOURGE_HIGH = 0.45;
    private static final double FURROW_AWAY = 4.3;

    private static final int FLIES = 8;
    private static final int FLY_AT = 14;

    private static final double DART_AWAY = 8;
    private static final double DART_SPEED = 0.95;

    private static final double LEAF_REACH = ChlorisCue.LEAF_RANGE - 0.7;
    private static final float SWALLOWED = 14;
    private static final float WRAP_HEAL = 0.1F;
    private static final int WRAP_BLOOMS = 4;

    static final int BLOOMS_LEAST = 10;
    private static final int BLIND_TICKS = 200;
    private static final double BLIND_RANGE = 24;
    private static final int WHITE_FLOWERS = 3;
    private static final float FIRST_BLAST = 8;
    private static final float NEXT_BLAST = 4;
    private static final float MOST_BLAST = 14;

    private static final double WILT_RANGE = 2;
    private static final int WILT_MOST = 2;

    private final HardChloris chloris;
    private final Map<Action, Integer> readyAt = new EnumMap<>(Action.class);
    private int restUntil;
    private boolean busy;

    private int dropped;
    private final Set<LivingEntity> touched = new HashSet<>();
    /** 채찍이 지나는 부채꼴의 가운데 */
    private float sweepYaw;
    private Vec3 dartGoal = Vec3.ZERO;
    private float dartAngle;

    @Nullable
    private ChlorisAsh leaves;
    private int closeTicks;
    /** 잎이 닫히는 동안 안에 있던 상대 */
    private final Set<LivingEntity> wrapped = new HashSet<>();

    @Nullable
    private Nightmare dream;

    private int openTicks;
    private int burstAt;
    private List<DeadBloom> bursting = List.of();
    private final Map<LivingEntity, Float> blasted = new HashMap<>();

    AshenSkills(HardChloris chloris) {
        this.chloris = chloris;
    }

    private static int cooldown(Action action) {
        return switch (action) {
            case QUILLS -> 280;
            case DROUGHT -> 400;
            case SCOURGE -> 100;
            case FLOCK -> 320;
            case EMBERS -> 360;
            case WRAP -> 1200;
            case NIGHTMARE -> 1400;
            default -> 800;
        };
    }

    /** 다시 피어나자마자 감싸는 잎을 쓴다. */
    void begin() {
        readyAt.clear();
        restUntil = now();
        readyAt.put(Action.EMBERS, now() + 460);
        readyAt.put(Action.FLOCK, now() + 520);
        readyAt.put(Action.NIGHTMARE, now() + 700);
    }

    void ready() {
        readyAt.clear();
        restUntil = 0;
    }

    private int now() {
        return chloris.tickCount;
    }

    void tick() {
        boolean now = BIG.contains(chloris.action());
        if (busy && !now) restUntil = now() + chloris.rage.pace(REST);
        busy = now;
        if (now() % 20 == 0) wilt();
    }

    /** 시든 꽃 가까이에 있으면 계속 다친다. 여러 송이가 겹쳐도 두 송이까지만 센다. */
    private void wilt() {
        List<DeadBloom> blooms = DeadBloom.of(chloris);
        if (blooms.isEmpty()) return;
        for (LivingEntity victim : chloris.level().getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(40, 12, 40), chloris::isFoe)) {
            long near = blooms.stream().filter(bloom -> bloom.isOpen() && bloom.distanceToSqr(victim) < WILT_RANGE * WILT_RANGE).limit(WILT_MOST).count();
            if (near == 0) continue;
            chloris.sicken(victim, chloris.damageSources().indirectMagic(chloris, chloris), near);
            ((ServerLevel) chloris.level()).sendParticles(ParticleTypes.CRIMSON_SPORE, victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.3, 0.4, 0.3, 0);
        }
    }

    // ---- 고르기 ----

    boolean choose(LivingEntity target) {
        if (Drowsiness.isAsleep(target)) return false;
        if (canUse(Action.SCOURGE, target)) return cast(Action.SCOURGE, target);
        if (now() < restUntil) return false;
        // 감싸는 잎과 시든 만개는 쓸 수 있으면 먼저 쓴다.
        if (canUse(Action.WRAP, target)) return cast(Action.WRAP, target);
        if (canUse(Action.FULL_BLOOM, target)) return cast(Action.FULL_BLOOM, target);
        List<Action> choices = BIG.stream().filter(action -> canUse(action, target)).toList();
        return !choices.isEmpty() && cast(choices.get(chloris.getRandom().nextInt(choices.size())), target);
    }

    private boolean cast(Action action, LivingEntity target) {
        spend(action);
        chloris.use(action, target);
        return true;
    }

    private void spend(Action action) {
        readyAt.put(action, now() + action.ticks + chloris.rage.pace(cooldown(action)));
    }

    /** 광폭화한 동안 날면서 쓰는 스킬과 내려와서 쓰는 큰 스킬 */
    boolean chooseRaging(LivingEntity target, boolean aloft) {
        List<Action> choices = (aloft ? ALOFT : BELOW).stream().filter(action -> canUse(action, target)).toList();
        if (choices.isEmpty()) return false;
        if (aloft) return cast(choices.get(chloris.getRandom().nextInt(choices.size())), target);
        spend(choices.get(0));
        chloris.rage.plunge(choices.get(0), target);
        return true;
    }

    private boolean canUse(Action action, LivingEntity target) {
        if (now() < readyAt.getOrDefault(action, 0) || !chloris.hasLineOfSight(target)) return false;
        double distance = chloris.distanceTo(target);
        // 드레스를 두른 채로는 달리거나 웅크리지 않는다.
        boolean free = !chloris.isGowned();
        return switch (action) {
            case SCOURGE -> free && distance < SCOURGE_REACH - 0.8 && Math.abs(target.getY() - chloris.getY()) < 1.5;
            case QUILLS -> distance < 20;
            case DROUGHT -> distance < 18 && chloris.level().canSeeSky(target.blockPosition().above());
            case FLOCK -> distance < 20;
            case EMBERS -> free && distance < 20;
            case WRAP -> free && distance < 12;
            case NIGHTMARE -> distance < 14 && Math.abs(target.getY() - chloris.getY()) < 2;
            case FULL_BLOOM -> free && distance < BLIND_RANGE && DeadBloom.of(chloris).size() >= BLOOMS_LEAST;
            default -> false;
        };
    }

    void prepare(Action action, LivingEntity target) {
        dropped = 0;
        touched.clear();
        switch (action) {
            case QUILLS -> {
                for (int i = 0; i < QUILL_COUNT; i++) ChlorisAsh.quill(chloris, i, i % QUILL_BLOOMS == QUILL_BLOOMS - 1);
            }
            case EMBERS -> {
                Vec3 gap = chloris.position().subtract(target.position());
                dartAngle = (float) Math.toDegrees(Math.atan2(-gap.x, gap.z));
            }
            case WRAP -> {
                closeTicks = chloris.isAlone() ? chloris.temper().leafCloseAlone : chloris.temper().leafClose;
                wrapped.clear();
                leaves = ChlorisAsh.leaves(chloris, closeTicks);
            }
            case FULL_BLOOM -> {
                openTicks = chloris.isAlone() ? ChlorisCue.BLOOM_OPEN_ALONE : ChlorisCue.BLOOM_OPEN;
                burstAt = 0;
                blasted.clear();
                ChlorisCue.ASH_BREATH.show(chloris);
            }
            case NIGHTMARE -> dream = new Nightmare(chloris, target);
            default -> {
            }
        }
    }

    // ---- 하기 ----

    void act(Action action, int age) {
        switch (action) {
            case DROUGHT -> {
                if (age >= RAIN_FROM && age <= RAIN_TO && age % RAIN_EVERY == 0) drop();
            }
            case SCOURGE -> scourge(age);
            case FLOCK -> {
                if (age >= FLY_AT && age < FLY_AT + FLIES * 2 && age % 2 == 0) ChlorisAsh.fly(chloris, (age - FLY_AT) / 2);
            }
            case EMBERS -> dart(age);
            case WRAP -> wrap(age);
            case FULL_BLOOM -> fullBloom(age);
            case NIGHTMARE -> {
                if (dream != null) dream.tick(age - ChlorisCue.DREAM_AT);
            }
            default -> {
            }
        }
    }

    // ---- 마른 꽃비 ----

    /** 셋 중 하나는 상대의 곁을 노린다. 지붕이 있으면 지붕 위에 떨어진다. */
    private void drop() {
        LivingEntity target = chloris.getTarget();
        if (target == null) return;
        boolean aims = chloris.getRandom().nextInt(3) == 0;
        Vec3 place = target.position().add(Vec3.directionFromRotation(0, chloris.getRandom().nextFloat() * 360).scale((aims ? 1 : RAIN_RANGE) * Math.sqrt(chloris.getRandom().nextFloat())));
        double top = chloris.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(place.x), Mth.floor(place.z));
        if (Math.abs(top - target.getY()) > 12) return;
        ChlorisAsh.blossom(chloris, new Vec3(place.x, top, place.z), ++dropped % RAIN_BLOOMS == RAIN_BLOOMS - 1);
    }

    // ---- 마른 덩굴 채찍 ----

    /** 오른쪽에서 왼쪽으로 낮게 휩쓸고, 지나간 자리마다 땅이 갈라져 가시가 남는다. */
    private void scourge(int age) {
        if (age == ChlorisCue.SCOURGE_AT - 2) sweepYaw = chloris.yBodyRot;
        if (age < ChlorisCue.SCOURGE_AT || age > ChlorisCue.SCOURGE_AT + ChlorisCue.SCOURGE_TICKS) return;
        int step = age - ChlorisCue.SCOURGE_AT;
        double now = ChlorisCue.scourgeAngle(step), before = ChlorisCue.scourgeAngle(step - 1);
        for (LivingEntity victim : chloris.level().getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(SCOURGE_REACH, 1, SCOURGE_REACH), chloris::isFoe)) {
            Vec3 gap = victim.position().subtract(chloris.position());
            double side = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-gap.x, gap.z)) - sweepYaw);
            if (gap.horizontalDistance() > SCOURGE_REACH || side > before || side < now || gap.y > SCOURGE_HIGH || !chloris.hasLineOfSight(victim)) continue;
            if (touched.add(victim) && victim.hurt(chloris.damageSources().mobAttack(chloris), SCOURGE_DAMAGE)) Chloris.toss(victim, gap.multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.25, 0));
        }
        Vec3 ground = chloris.groundBelow(chloris.position().add(Vec3.directionFromRotation(0, sweepYaw + (float) now).scale(FURROW_AWAY)).add(0, 1, 0));
        if (ground != null && Math.abs(ground.y - chloris.getY()) < 2) ChlorisAsh.furrow(chloris, ground);
        if (step == 2) chloris.playSound(ModSounds.CHLORIS_STOMP, 1.2F, 1.2F);
    }

    // ---- 불씨 질주 ----

    /** 상대의 둘레를 빠르게 옮겨 다니며, 멈출 때마다 불씨 둘을 던진다. */
    private void dart(int age) {
        LivingEntity target = chloris.getTarget();
        int time = age % ChlorisCue.DART_LEG;
        if (target == null || age >= ChlorisCue.DARTS * ChlorisCue.DART_LEG) {
            chloris.start(Action.NONE);
            return;
        }
        if (time == 0 || age == 1) {
            dartAngle += 80 + chloris.getRandom().nextInt(50);
            dartGoal = target.position().add(Vec3.directionFromRotation(0, dartAngle).scale(DART_AWAY));
            chloris.playSound(ModSounds.CHLORIS_DASH, 1.4F, 1.2F);
        }
        Vec3 ground = chloris.groundBelow(chloris.position());
        double rise = ground == null ? -0.2 : Mth.clamp(ground.y + 0.35 - chloris.getY(), -0.5, 0.5);
        if (time < ChlorisCue.DART_MOVE) {
            Vec3 left = dartGoal.subtract(chloris.position()).multiply(1, 0, 1), step = left.normalize().scale(Math.min(DART_SPEED, left.length()));
            chloris.setDeltaMovement(step.x, chloris.horizontalCollision ? 0.6 : rise, step.z);
            if (left.length() > 0.5) chloris.turnAlong(left);
            ((ServerLevel) chloris.level()).sendParticles(ParticleTypes.ASH, chloris.getX(), chloris.getY(0.4), chloris.getZ(), 12, 0.5, 0.7, 0.5, 0);
            return;
        }
        chloris.setDeltaMovement(0, rise, 0);
        chloris.faceTo(target);
        if (time == ChlorisCue.DART_MOVE + 5 || time == ChlorisCue.DART_MOVE + 8) {
            if (chloris.hasLineOfSight(target)) ChlorisAsh.spark(chloris, target.position());
            chloris.playSound(ModSounds.CHLORIS_THROW, 1, 1.5F);
        }
    }

    // ---- 감싸는 잎 ----

    private void wrap(int age) {
        int closing = age - ChlorisCue.LEAF_RISE;
        if (leaves == null || !leaves.isAlive()) {
            chloris.start(Action.UNFOLD);
            return;
        }
        if (chloris.isBare() && closing < closeTicks) {
            leaves.setState(ChlorisAsh.TORN);
            chloris.playSound(ModSounds.CHLORIS_BURST, 2, 0.8F);
            chloris.start(Action.DAZED);
            return;
        }
        if (closing < 0) return;
        List<LivingEntity> near = chloris.level().getEntitiesOfClass(LivingEntity.class, leaves.getBoundingBox().inflate(ChlorisCue.LEAF_RANGE + 8, 10, ChlorisCue.LEAF_RANGE + 8), chloris::isFoe);
        for (LivingEntity victim : near) if (away(victim) < ChlorisCue.LEAF_RANGE) wrapped.add(victim);
        wrapped.removeIf(victim -> !victim.isAlive() || victim.level() != chloris.level() || EntitySelector.NO_CREATIVE_OR_SPECTATOR.negate().test(victim));
        if (closing < closeTicks + ChlorisCue.LEAF_SWALLOW) wrapped.forEach(this::keepInside);
        if (closing == closeTicks) {
            leaves.setState(ChlorisAsh.SHUT);
            chloris.playSound(ModSounds.CHLORIS_BURST, 2, 0.5F);
            for (LivingEntity victim : wrapped) victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ChlorisCue.LEAF_SWALLOW + 25), chloris);
        }
        if (closing == closeTicks + ChlorisCue.LEAF_SWALLOW) spitOut();
    }

    private double away(LivingEntity victim) {
        return victim.position().subtract(leaves.position()).horizontalDistance();
    }

    /** 닫히는 잎 밖으로는 나갈 수 없다. 아주 멀리 나갔으면 도로 데려온다. */
    private void keepInside(LivingEntity victim) {
        double away = away(victim);
        if (away < LEAF_REACH) return;
        Vec3 in = leaves.position().subtract(victim.position()).multiply(1, 0, 1).normalize();
        if (away > ChlorisCue.LEAF_RANGE + 1.5) {
            Vec3 back = chloris.groundBelow(leaves.position().subtract(in.scale(LEAF_REACH - 1)).add(0, 1, 0));
            Vec3 place = back == null ? leaves.position() : back;
            victim.teleportTo(place.x, place.y, place.z);
        } else Chloris.toss(victim, in.scale(0.35).add(0, Math.min(0, victim.getDeltaMovement().y), 0));
    }

    /** 삼킨 사람을 뱉어 내고, 회복하며 둘레에 시든 꽃을 피운다. */
    private void spitOut() {
        leaves.setState(ChlorisAsh.SPAT);
        chloris.playSound(ModSounds.CHLORIS_BURST, 2, 1);
        for (LivingEntity victim : wrapped) {
            Vec3 out = victim.position().subtract(leaves.position()).multiply(1, 0, 1);
            victim.invulnerableTime = 0;
            victim.hurt(chloris.damageSources().mobAttack(chloris), SWALLOWED);
            Chloris.toss(victim, (out.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, chloris.yBodyRot) : out.normalize()).scale(1.1).add(0, 0.65, 0));
        }
        float most = chloris.getMaxHealth() * HardChloris.REBORN_HEALTH;
        if (chloris.getHealth() < most) chloris.setHealth(Math.min(most, chloris.getHealth() + chloris.getMaxHealth() * WRAP_HEAL));
        float turn = chloris.getRandom().nextFloat() * 360;
        for (int i = 0; i < WRAP_BLOOMS; i++) DeadBloom.grow(chloris, chloris.position().add(Vec3.directionFromRotation(0, turn + 360F * i / WRAP_BLOOMS).scale(3.2)));
        chloris.start(Action.UNFOLD);
    }

    // ---- 시든 만개 ----

    private void fullBloom(int age) {
        if (age == ChlorisCue.BREATH_AT) breathe();
        if (age == ChlorisCue.ROOTS_AT) {
            chloris.playSound(ModSounds.CHLORIS_DRAIN, 2, 0.7F);
            for (DeadBloom bloom : DeadBloom.of(chloris)) bloom.root(openTicks);
        }
        if (age <= ChlorisCue.ROOTS_AT) return;
        int blast = age - ChlorisCue.ROOTS_AT - ChlorisCue.ROOT_TICKS - openTicks;
        if (blast < 0) {
            if (DeadBloom.of(chloris).isEmpty()) chloris.start(Action.DAZED);
            else if (blast == -ChlorisCue.SWELL_TICKS) chloris.playSound(ModSounds.SKY_FLOWER_WARN, 3, 1);
            return;
        }
        if (blast == 0) bursting = DeadBloom.of(chloris);
        if (blast % ChlorisCue.BLAST_GAP != 0) return;
        if (burstAt >= bursting.size()) {
            if (blast > burstAt * ChlorisCue.BLAST_GAP + 20) chloris.start(Action.NONE);
            return;
        }
        DeadBloom bloom = bursting.get(burstAt++);
        if (bloom.isAlive()) blast(bloom);
    }

    /** 앞을 캄캄하게 하는 재를 불고, 재를 걷어 내는 하얀 꽃을 둘레에 피운다. */
    private void breathe() {
        chloris.playSound(ModSounds.POLLEN_BURST, 2, 0.5F);
        List<LivingEntity> victims = chloris.level().getEntitiesOfClass(LivingEntity.class, chloris.getBoundingBox().inflate(BLIND_RANGE), chloris::isFoe);
        for (LivingEntity victim : victims) victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS), chloris);
        LivingEntity target = chloris.getTarget();
        Vec3 middle = target == null ? chloris.position() : target.position();
        float turn = chloris.getRandom().nextFloat() * 360;
        for (int i = 0; i < WHITE_FLOWERS; i++) {
            Vec3 ground = chloris.groundBelow(middle.add(Vec3.directionFromRotation(0, turn + 360F * i / WHITE_FLOWERS).scale(3.5)).add(0, 1, 0));
            if (ground != null) ChlorisAsh.white(chloris, ground);
        }
    }

    /** 첫 폭발은 크게, 이어지는 폭발은 작게 다치고, 한 번의 만개에서 다치는 양에는 끝이 있다. */
    private void blast(DeadBloom bloom) {
        bloom.burst();
        chloris.ruin(bloom.position(), ChlorisCue.BLAST_RANGE);
        for (LivingEntity victim : chloris.level().getEntitiesOfClass(LivingEntity.class, bloom.getBoundingBox().inflate(ChlorisCue.BLAST_RANGE, 2, ChlorisCue.BLAST_RANGE), chloris::isFoe)) {
            if (victim.position().subtract(bloom.position()).horizontalDistance() > ChlorisCue.BLAST_RANGE) continue;
            float taken = blasted.getOrDefault(victim, 0F), damage = Math.min(taken == 0 ? FIRST_BLAST : NEXT_BLAST, MOST_BLAST - taken);
            if (damage <= 0) continue;
            blasted.put(victim, taken + damage);
            victim.invulnerableTime = 0;
            victim.hurt(Harm.blast(chloris), damage);
            Chloris.toss(victim, victim.position().subtract(bloom.position()).multiply(1, 0, 1).normalize().scale(0.6).add(0, 0.35, 0));
        }
    }

    /** 가까이에 혼자 싸우는 사람만 있는가 */
    static boolean isAlone(HardChloris chloris) {
        return chloris.level().getEntitiesOfClass(Player.class, chloris.getBoundingBox().inflate(40), EntitySelector.NO_CREATIVE_OR_SPECTATOR).size() <= 1;
    }
}
