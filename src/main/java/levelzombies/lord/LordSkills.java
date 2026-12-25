package levelzombies.lord;

import levelzombies.ModSounds;
import levelzombies.ability.Boost;
import levelzombies.ability.CrowdControl;
import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static levelzombies.lord.Frame.ramp;

/** 망자의 군주의 스킬이 서버에서 하는 일. 시각은 스킬을 시작한 뒤의 틱이고, 화면의 장면(LordScenes)과 같은 박자다. */
final class LordSkills {
    /** [시체 파도]로 몸이 무너졌다가 돌아오는 시각 */
    static final int WAVE_OUT = 19;
    /** [천장 습격]에서 떨어지기 시작하는 시각 */
    static final int AMBUSH_DROP = 28;
    static final int WAVE_BACK = 87;
    private static final int[] FRENZY = {12, 23, 31, 37, 42, 47};
    private static final int[] TOLLS = {16, 34, 52};
    private static final double TOLL_RANGE = 6.75;
    private static final double WAVE_WIDTH = 4;

    private final DeadLord lord;
    private final Random random;
    private Frame frame = new Frame(Vec3.ZERO, 0);
    private List<Vec3> places = List.of();
    @Nullable
    private LivingEntity target;
    /** 이미 맞은 상대와 맞은 시각 */
    private final Map<LivingEntity, Integer> struck = new HashMap<>();
    private final List<LordProp> props = new ArrayList<>();
    /** 벽에 부딪혀 돌진이 끝났는가 */
    private boolean stopped;
    /** 최근에 쓴 스킬 둘 */
    private final List<Skill> recent = new ArrayList<>();

    LordSkills(DeadLord lord) {
        this.lord = lord;
        this.random = lord.getRandom();
    }

    // ---- 고르기 ----

    /** 지금 거리에서 쓸 수 있는 것 가운데 하나. 방금 쓴 스킬은 다른 둘을 쓴 뒤에야 다시 나온다. */
    @Nullable
    Skill choose(double distance, float health) {
        List<Skill> all = lord.mutant() == Mutant.JUMBLED ? Skill.any(lord.form()) : Skill.of(lord.form(), lord.mix());
        // 가진 스킬이 셋보다 적으면 방금 쓴 것 하나만 뺀다.
        int skip = Math.min(recent.size(), Math.min(2, all.size() - 1));
        List<Skill> usable = all.stream().filter(skill -> !recent.subList(0, skip).contains(skill) && distance <= skill.range + lord.form().hitWidth / 2).toList();
        if (usable.isEmpty()) return null;
        int sum = usable.stream().mapToInt(skill -> weight(skill, health)).sum();
        int roll = random.nextInt(sum);
        for (Skill skill : usable) {
            roll -= weight(skill, health);
            if (roll < 0) return skill;
        }
        return null;
    }

    private static int weight(Skill skill, float health) {
        return switch (skill) {
            case POINT, CANNON -> health > 0.6F ? 4 : 2;
            case TOLL -> health > 0.6F ? 1 : 3;
            case WAVE -> health < 0.3F ? 5 : 1;
            case BITE, SMASH, POUNCE, SLAM, THROW -> 2;
            default -> 3;
        };
    }

    // ---- 시작과 끝 ----

    void begin(Skill skill, LivingEntity target) {
        recent.remove(skill);
        recent.add(0, skill);
        this.target = target;
        struck.clear();
        props.clear();
        stopped = false;
        Vec3 at = target.position();
        frame = new Frame(lord.position(), Stage.yawTo(lord.position(), at));
        double distance = Math.sqrt(at.subtract(frame.origin()).horizontalDistanceSqr());
        places = switch (skill) {
            case POUNCE, THROW, HURL, CIRCLE -> List.of(at);
            case AMBUSH -> List.of(at, at.add(0, height(at), 0));
            case SPIT -> List.of(frame.at(0, Mth.clamp(distance + 2, 7.4, 14)));
            case GALLOP, CHARGE, LANCE, RETURN -> List.of(frame.at(0, Mth.clamp(distance + 5, 8, 14)));
            case RODS -> List.of(at, floor(at, 2, 2), floor(at, -2, 2), floor(at, -2, -2), floor(at, 2, -2));
            case COCOON -> List.of(ground(frame.at(-2.1, 2.9)), ground(frame.at(1.9, 3.3)));
            case BANNER, REVIVAL -> List.of(ground(frame.at(0, 3)));
            case RAIN -> around(at, 12, 0.5, 4.5);
            case TEMPEST -> around(Vec3.ZERO, 9, 1.4, 3.7);
            case CANNON -> List.of(at);
            default -> List.of();
        };
        lord.turnTo(frame.yaw());
        Stage.showFrom(Scene.LORD, lord, frame.origin(), frame.at(0, 1), 0, skill.ordinal(), places);
        warn(skill);
    }

    /** 경고음은 첫 타격에 맞춰 끝난다. */
    private void warn(Skill skill) {
        double strike = switch (skill) {
            case POUNCE, THROW -> 1.6;
            case AMBUSH -> 1.75;
            case HURL, SLAM -> 1.2;
            case PIN, WEB, RAIN, DRAIN, BANNER, REVIVAL, TEMPEST -> 1;
            case BITE, SMASH, SPIT, POINT, WAVE -> 0.95;
            default -> 0.8;
        };
        if (skill.form == Form.KING) lord.sound(ModSounds.LORD_WARN_KING, 2, 0.85 / strike);
        else if (strike > 1.1) lord.sound(ModSounds.LORD_WARN_LONG, 1.5, 1.6 / strike);
        else lord.sound(ModSounds.LORD_WARN_SHORT, 1.5, 0.9 / strike);
    }

    private List<Vec3> around(Vec3 center, int count, double min, double max) {
        List<Vec3> found = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = min + random.nextDouble() * (max - min);
            Vec3 place = center.add(Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
            found.add(center == Vec3.ZERO ? place : ground(place));
        }
        return found;
    }

    private Vec3 floor(Vec3 center, double x, double z) {
        return ground(center.add(x, 0, z));
    }

    /** 그 자리의 바닥. 위로 2블록까지의 턱은 올라간다. */
    private Vec3 ground(Vec3 place) {
        Vec3 from = place.add(0, 2, 0);
        return lord.level.clip(new ClipContext(from, from.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, lord)).getLocation();
    }

    /** 습격하기 전에 매달릴 높이. 천장이 없으면 하늘에 건 실에 매달린다. */
    private double height(Vec3 place) {
        double ceiling = lord.ceiling(place.x, place.y, place.z);
        return ceiling < 0 ? 7 : Math.max(2.5, ceiling - DeadLord.HANG_DEPTH);
    }

    void end(@Nullable Skill skill) {
        if (skill == null) return;
        lord.setNoGravity(false);
        lord.noPhysics = false;
        for (LordProp prop : props) prop.finish();
        props.clear();
        if (skill == Skill.WAVE) {
            lord.setInvisible(false);
            lord.seat();
        }
    }

    // ---- 매 틱 ----

    void tick(Skill skill, int t) {
        double u = t / 20.0;
        if (!skill.walks()) {
            lord.getNavigation().stop();
            lord.setDeltaMovement(0, lord.isNoGravity() ? 0 : lord.getDeltaMovement().y, 0);
            if (skill != Skill.CIRCLE && skill != Skill.FRENZY && skill != Skill.WHIRL && skill != Skill.RETURN) lord.turnTo(frame.yaw());
        }
        switch (skill) {
            case BITE -> {
                if (t != 18) return;
                lord.sound(ModSounds.LORD_BITE, 2, 0.9);
                for (LivingEntity foe : lord.foes(frame.origin(), 3.4)) if (isInCone(foe, 58) && lord.canReach(foe)) lord.strike(foe, 1);
            }
            case SMASH -> {
                if (t == 19) pound(frame.at(0, 1.8), 2.3, 1.2, 0.45);
            }
            case POUNCE -> pounce(t);
            case SLAM -> slam(t);
            case THROW -> {
                if (t == 18) lord.sound(ModSounds.LORD_TEAR_ARM, 2, 1);
                if (t == 32) lord.sound(ModSounds.LORD_THROW, 2, 1);
                if (t == 43) pound(places.get(0), 1.6, 1.1, 0.4);
            }
            case SPIT -> {
                for (int i = 0; i < 6; i++) dart(i, t - (i < 3 ? 19 : 28));
            }
            case BREATH -> breath(t, u);
            case MEND -> mend(t);
            case FRENZY -> frenzy(t);
            case GALLOP -> dash(t, 14, 42, 1.5, 1.1);
            case CHARGE -> {
                dash(t, 16, 44, 1.7, 1.1);
                if (stopped) {
                    lord.makeDizzy();
                    pound(lord.position(), 2, 0.3, 0.2);
                    lord.stopSkill();
                }
            }
            case ROAR -> {
                if (t == 16) roar();
            }
            case PIN -> pin(t);
            case WEB -> web(t);
            case COCOON -> {
                if (t != 10) return;
                for (Vec3 place : places) LordProp.place(lord, LordProp.Type.COCOON, place, frame.yaw());
                ModSounds.playAt(lord.level, places.get(0), ModSounds.LORD_COCOON, 1.5F, 1);
            }
            case AMBUSH -> ambush(t);
            case CIRCLE -> circle(t, u);
            case HANDS -> {
                if (t == 16 || t == 25 || t == 34) for (int i = -1; i <= 1; i++) {
                    LordProp hand = LordProp.place(lord, LordProp.Type.HAND, frame.at(i * 0.8, -1.4), frame.yaw());
                    hand.chase(target);
                    }
                if (t == 16 || t == 25 || t == 34) lord.sound(ModSounds.LORD_HAND, 1.5, 1);
            }
            case HURL -> hurl(t);
            case RODS -> rods(t);
            case GATHER -> {
                if (t >= 10 && t <= 37 && t % 3 == 1) {
                    double angle = random.nextDouble() * Math.PI * 2, far = 4.5 + random.nextDouble() * 3;
                    LordProp.place(lord, LordProp.Type.BONE, ground(frame.at(Math.sin(angle) * far, Math.cos(angle) * far)).add(0, 0.3, 0), frame.yaw());
                }
            }
            case WHIRL -> whirl(t);
            case BANNER, REVIVAL -> {
                if (t != 20) return;
                LordProp.place(lord, skill == Skill.BANNER ? LordProp.Type.BANNER : LordProp.Type.REVIVAL_BANNER, places.get(0), frame.yaw());
                pound(places.get(0), 1.2, 0.5, 0.2);
            }
            case RAIN -> {
                for (int i = 0; i < places.size(); i++) {
                    if (t != 20 + (int) Math.round(i * 2.6)) continue;
                    ModSounds.playAt(lord.level, places.get(i), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.3F);
                    for (LivingEntity foe : lord.foes(places.get(i), 1)) if (again(foe, t, 6)) lord.strike(foe, 0.6);
                }
            }
            case DRAIN -> {
                if (t != 20 && t != 28 && t != 36) return;
                lord.sound(ModSounds.LORD_DRAIN, 1.5, 1);
                for (LivingEntity foe : lord.foes(frame.at(0, 2), 2.2)) {
                    if (!lord.canReach(foe) || !lord.strike(foe, 0.5)) continue;
                    lord.heal(lord.power * 0.6F);
                }
            }
            case LANCE -> dash(t, 16, 40, 1.3, 1.3);
            case RETURN -> returning(t);
            case TEMPEST -> {
                if (t == 6) lord.sound(ModSounds.LORD_TEMPEST, 2, 1);
                for (int i = 0; i < places.size(); i++) {
                    if (t != 20 + i * 6) continue;
                    Vec3 place = lord.position().add(places.get(i));
                    ModSounds.playAt(lord.level, place, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.2F);
                    for (LivingEntity foe : lord.foes(place, 1.1)) lord.strike(foe, 0.6);
                }
            }
            case POINT -> {
                // 한 줄씩 앞으로 솟는다.
                for (int row = 0; row < 16; row++) {
                    if (t != 18 + (int) Math.round(row * 1.7)) continue;
                    Vec3 place = frame.at(0, 2.25 + row * 0.65);
                    if (row % 2 == 0) ModSounds.playAt(lord.level, place, ModSounds.LORD_HAND, 1.2F, 0.9F + row * 0.02F);
                    for (LivingEntity foe : lord.foes(place, 0.9)) {
                        if (!again(foe, t, 100) || !lord.strike(foe, 1)) continue;
                        CrowdControl.stun(foe, 12);
                    }
                }
            }
            case WAVE -> wave(t, u);
            case CANNON -> cannon(t);
            case TOLL -> toll(t);
        }
    }

    // ---- 함께 쓰는 것 ----

    /** gap틱이 지나야 같은 상대를 다시 때린다. */
    private boolean again(LivingEntity foe, int t, int gap) {
        Integer last = struck.get(foe);
        if (last != null && t - last < gap) return false;
        struck.put(foe, t);
        return true;
    }

    private boolean isInCone(LivingEntity foe, double degrees) {
        double front = frame.front(foe.position()), right = frame.right(foe.position());
        return front * front + right * right < 1.5 || Math.toDegrees(Math.abs(Math.atan2(right, front))) <= degrees;
    }

    private void pound(Vec3 place, double range, double factor, double up) {
        ModSounds.playAt(lord.level, place, ModSounds.LORD_SLAM, (float) Math.min(2, 0.6 + range * 0.5), 1);
        for (LivingEntity foe : lord.foes(place, range)) {
            if (!lord.strike(foe, factor)) continue;
            Vec3 away = foe.position().subtract(lord.position()).multiply(1, 0, 1).normalize();
            DeadLord.fling(foe, away.scale(0.5).add(0, up, 0));
        }
    }

    /** 부딪히며 옮긴다. 막혀서 거의 못 갔으면 false */
    private boolean glide(Vec3 step) {
        Vec3 before = lord.position();
        lord.move(MoverType.SELF, step);
        double wanted = step.horizontalDistance();
        return wanted < 0.05 || lord.position().subtract(before).horizontalDistance() > wanted * 0.3;
    }

    /** from틱부터 to틱까지 앞으로 달리며 부딪힌 상대를 날린다. */
    private void dash(int t, int from, int to, double width, double factor) {
        if (t < from || t > to || stopped) return;
        double length = frame.front(places.get(0));
        double step = length * (ramp(from, to, t) - ramp(from, to, t - 1));
        if (t == from) lord.sound(ModSounds.LORD_RUN, 1.5, lord.form() == Form.GIANT ? 0.85 : 1);
        if (!glide(frame.front().scale(step).add(0, -0.3, 0))) {
            stopped = true;
            return;
        }
        ram(t, width, factor);
    }

    private void ram(int t, double width, double factor) {
        for (LivingEntity foe : lord.foes(lord.position().add(frame.front().scale(0.6)), width)) {
            if (!again(foe, t, 100) || !lord.strike(foe, factor)) continue;
            Vec3 side = frame.at(frame.right(foe.position()) < 0 ? -1 : 1, 0).subtract(frame.origin());
            DeadLord.fling(foe, frame.front().scale(0.6).add(side.scale(0.7)).add(0, 0.55, 0));
        }
    }

    // ---- 삼두 좀비 ----

    /** 세 갈래로 날아가는 삼지창. 두 번째에는 틈의 자리가 바뀐다. */
    private void dart(int index, int age) {
        if (age < 1 || age > 10) return;
        if (age == 1 && index % 3 == 1) lord.sound(ModSounds.LORD_SPIT, 1.5, index < 3 ? 1 : 1.1);
        double angle = (index % 3 - 1) * 0.42 + (index / 3) * 0.21, far = frame.front(places.get(0)) * age / 10;
        Vec3 place = frame.at(-Math.sin(angle) * far, Math.cos(angle) * far);
        int volley = index < 3 ? 0 : 1000;
        for (LivingEntity foe : lord.foes(place, 0.9)) if (lord.canReach(foe) && again(foe, volley + age, 500)) lord.strike(foe, 0.7);
    }

    private void breath(int t, double u) {
        if (t < 16 || t > 50) return;
        if (t == 16) lord.sound(ModSounds.LORD_BREATH, 2, 1);
        double angle = 44 - 88 * ramp(0.8, 2.5, u);
        for (LivingEntity foe : lord.foes(frame.origin(), 7)) {
            double at = Math.toDegrees(Math.atan2(-frame.right(foe.position()), frame.front(foe.position())));
            if (Math.abs(at - angle) < 9 && lord.canReach(foe) && again(foe, t, 12)) lord.strike(foe, 0.6);
        }
    }

    /** 맞으면 0.5초 동안 회복이 끊긴다. */
    private void mend(int t) {
        if (t >= 12 && t < 52 && lord.tickCount - lord.hurtAt > 10) lord.heal(lord.getMaxHealth() * 0.002F);
        if (t == 12) lord.sound(ModSounds.LORD_MEND, 1.5, 1);
        if (t != 20 && t != 29 && t != 40) return;
        lord.sound(ModSounds.LORD_BITE, 1.5, 1);
        for (LivingEntity foe : lord.foes(frame.at(0, 1.4), 1.9)) if (lord.canReach(foe)) lord.strike(foe, 0.6);
    }

    private void frenzy(int t) {
        if (target != null && t < 47 && target.isAlive()) {
            frame = new Frame(lord.position(), Mth.approachDegrees(frame.yaw(), Stage.yawTo(lord.position(), target.position()), 5));
            lord.turnTo(frame.yaw());
            if (t >= 12 && lord.distanceTo(target) > 1.6) glide(frame.front().scale(0.1 + t * 0.002).add(0, -0.2, 0));
        }
        for (int at : FRENZY) {
            if (t != at) continue;
            lord.sound(ModSounds.LORD_BITE, 1.6, 0.85 + t * 0.009);
            for (LivingEntity foe : lord.foes(frame.at(0, 1.5), 1.7)) if (lord.canReach(foe)) lord.strike(foe, 0.45);
        }
    }

    private void roar() {
        lord.sound(ModSounds.LORD_ROAR, 3, 1);
        List<Zombie> called = new ArrayList<>(lord.level.getEntitiesOfClass(Zombie.class, lord.getBoundingBox().inflate(20), Zombie::isAlive));
        called.sort((a, b) -> Double.compare(a.distanceToSqr(lord), b.distanceToSqr(lord)));
        for (Zombie zombie : called.subList(0, Math.min(6, called.size()))) {
            ZombieData data = ZombieData.ready(zombie);
            if (data == null || data.kind().isPassive()) continue;
            zombie.setTarget(target);
            if (data.boost(Boost.RUSH, 3, lord.level.getGameTime() + 120, lord.getUUID())) ZombieStats.refresh(zombie, data);
        }
    }

    // ---- 시체 거미 ----

    /** 뛰어오른 뒤 정해진 자리에 정해진 시각에 떨어진다. */
    private void pounce(int t) {
        if (t == 20) lord.sound(ModSounds.LEAP, 1.5, 0.7);
        if (t < 20 || t > 32) return;
        lord.setNoGravity(true);
        Vec3 gap = places.get(0).subtract(frame.origin());
        Vec3 land = places.get(0).subtract(gap.multiply(1, 0, 1).normalize().scale(0.5));
        double q = (t - 20) / 12.0, left = Math.max(1, 33 - t);
        Vec3 now = lord.position(), flat = land.subtract(now).multiply(1 / left, 0, 1 / left);
        double y = Mth.lerp(q, frame.origin().y, land.y) + 11 * q * (1 - q);
        lord.move(MoverType.SELF, new Vec3(flat.x, y - now.y, flat.z));
        if (t != 32) return;
        lord.setNoGravity(false);
        pound(lord.position(), 1.9, 1.1, 0.35);
    }

    private void pin(int t) {
        if (t != 20) return;
        lord.sound(ModSounds.LORD_ROD, 2, 1.1);
        for (LivingEntity foe : lord.foes(frame.at(0, 2.6), 1.5)) if (lord.canReach(foe) && lord.strike(foe, 0.9)) CrowdControl.stun(foe, 20);
    }

    private void web(int t) {
        boolean first = t == 36 || t == 50 || t == 62;
        if (t == 16 || first) lord.sound(ModSounds.LORD_WEB, 1.5, first ? 1.2 : 1);
        if (!(t >= 36 && t < 41 || t >= 50 && t < 55 || t >= 62 && t < 66)) return;
        // 뛰어서 줄에 닿지 않으면 감전되지 않는다.
        for (LivingEntity foe : lord.foes(frame.origin(), 4.9)) {
            if (!foe.isOnGround() || !again(foe, t, 9) || !lord.strike(foe, 0.6)) continue;
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
            CrowdControl.markSlowed(foe, 30);
        }
    }

    private void ambush(int t) {
        Vec3 floor = places.get(0), top = places.get(1);
        if (t < AMBUSH_DROP) {
            lord.setNoGravity(true);
            lord.noPhysics = true;
            Vec3 wanted = target != null && target.isAlive() && t < 20 ? new Vec3(target.getX(), top.y, target.getZ()) : new Vec3(lord.getX(), top.y, lord.getZ());
            double pull = t < 12 ? 0.3 : 0.22;
            lord.setPos(lord.position().add(wanted.subtract(lord.position()).scale(pull)));
            return;
        }
        if (t == AMBUSH_DROP) places = List.of(ground(new Vec3(lord.getX(), floor.y, lord.getZ())), top);
        if (t <= 35) {
            double q = (t - AMBUSH_DROP) / 7.0;
            lord.setPos(lord.getX(), Mth.lerp(q * q, top.y, places.get(0).y), lord.getZ());
        }
        if (t == 35) {
            lord.setNoGravity(false);
            lord.noPhysics = false;
            pound(lord.position(), 1.8, 1.2, 0.2);
        }
        if (t == 39) for (LivingEntity foe : lord.foes(lord.position(), 2.4)) lord.strike(foe, 0.4);
    }

    /** 한 바퀴 반을 돌고 가운데를 가로질러 돌진한다. */
    private void circle(int t, double u) {
        Vec3 center = places.get(0);
        double start = Math.atan2(frame.origin().x - center.x, frame.origin().z - center.z);
        double far = Mth.lerp(ramp(0, 0.5, u), Math.sqrt(frame.origin().subtract(center).horizontalDistanceSqr()), 4.2);
        if (t <= 52) {
            double angle = start + ramp(0, 2.6, u) * Math.PI * 3;
            Vec3 wanted = center.add(Math.sin(angle) * far, 0, Math.cos(angle) * far), step = wanted.subtract(lord.position()).multiply(1, 0, 1);
            if (step.length() > 0.9) step = step.normalize().scale(0.9);
            glide(step.add(0, -0.3, 0));
            lord.turnTo(Stage.yawTo(Vec3.ZERO, step));
            if (t % 5 == 0) lord.sound(ModSounds.LORD_SPIDER_STEP, 1.5, 1);
            if (t == 52) {
                frame = new Frame(lord.position(), Stage.yawTo(lord.position(), center));
                lord.turnTo(frame.yaw());
            }
            return;
        }
        lord.turnTo(frame.yaw());
        if (t == 55) lord.sound(ModSounds.LORD_RUN, 1.5, 1.2);
        if (t < 55 || t > 66) return;
        glide(frame.front().scale(0.85).add(0, -0.3, 0));
        ram(t, 1.5, 1.1);
    }

    // ---- 뼈 거인 ----

    private void slam(int t) {
        if (t == 24) {
            pound(frame.at(0, 2.1), 2.2, 1.3, 0.4);
            lord.sound(ModSounds.LORD_SHOCKWAVE, 2, 1);
        }
        if (t <= 24) return;
        // 물결이 지나갈 때 땅에 있는 상대만 다친다.
        double ring = 0.4 + (t - 24) * 0.225;
        if (ring > 8) return;
        Vec3 center = frame.at(0, 2.1);
        for (LivingEntity foe : lord.foes(center, ring + 0.6)) {
            double gap = foe.position().subtract(center).horizontalDistance();
            if (gap < ring - 0.7 || !foe.isOnGround() || Math.abs(foe.getY() - center.y) > 1.5 || !again(foe, t, 100)) continue;
            if (lord.strike(foe, 0.7)) DeadLord.fling(foe, new Vec3(0, 0.6, 0));
        }
    }

    private void hurl(int t) {
        if (t == 24) lord.sound(ModSounds.LORD_THROW, 2, 0.9);
        if (t < 25 || t > 32) return;
        Vec3 end = places.get(0);
        for (LivingEntity foe : lord.foes(frame.origin().add(end.subtract(frame.origin()).scale((t - 24) / 8.0)), 1.1)) {
            if (again(foe, t, 100) && lord.canReach(foe)) lord.strike(foe, 1.2);
        }
        if (t != 32) return;
        pound(ground(end), 1.5, 0.4, 0.2);
        LordProp.place(lord, LordProp.Type.SPEAR, ground(end), frame.yaw());
    }

    private void rods(int t) {
        if (t == 20) {
            for (Vec3 place : places.subList(1, 5)) props.add(LordProp.place(lord, LordProp.Type.ROD, place, frame.yaw()));
            ModSounds.playAt(lord.level, places.get(0), ModSounds.LORD_ROD, 2, 1);
        }
        if (t < 36 || t > 66 || t % 10 != 6 || props.stream().anyMatch(Entity::isRemoved)) return;
        ModSounds.playAt(lord.level, places.get(0), SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F, 1.4F);
        for (LivingEntity foe : lord.level.getEntitiesOfClass(LivingEntity.class, new AABB(places.get(0), places.get(0)).inflate(2.3, 2.5, 2.3), lord::isFoe)) {
            lord.strike(foe, 0.45);
        }
    }

    private void whirl(int t) {
        if (t == 52) lord.makeDizzy();
        if (t < 14 || t > 50) return;
        if (t == 14) lord.sound(ModSounds.LORD_WHIRL, 2, 1);
        if (target != null && target.isAlive()) {
            Vec3 gap = target.position().subtract(lord.position()).multiply(1, 0, 1);
            if (gap.length() > 1) glide(gap.normalize().scale(0.15).add(0, -0.2, 0));
        }
        for (LivingEntity foe : lord.foes(lord.position(), 2.9)) {
            if (!lord.canReach(foe) || !again(foe, t, 9) || !lord.strike(foe, 0.5)) continue;
            DeadLord.fling(foe, foe.position().subtract(lord.position()).multiply(1, 0, 1).normalize().scale(0.45).add(0, 0.2, 0));
        }
    }

    /** 베고 지나간 뒤 돌아서서 한 번 더 벤다. */
    private void returning(int t) {
        if (t < 32) {
            lord.turnTo(frame.yaw());
            dash(t, 14, 26, 1.6, 0.8);
            return;
        }
        if (t == 32) {
            struck.clear();
            stopped = false;
            Vec3 back = frame.origin();
            frame = new Frame(lord.position(), target != null && target.isAlive() ? Stage.yawTo(lord.position(), target.position()) : Stage.yawTo(lord.position(), back));
            places = List.of(frame.at(0, frame.front(back) > 2 ? Math.max(8, frame.front(back)) : 9));
            Stage.showFrom(Scene.LORD, lord, frame.origin(), frame.at(0, 1), 1, Skill.RETURN.ordinal(), places);
        }
        lord.turnTo(frame.yaw());
        dash(t, 39, 50, 1.6, 0.9);
    }

    // ---- 망자의 왕 ----

    /** 왕좌가 무너져 좀비들이 밀려갔다가 돌아온다. 그동안 네크로맨서는 혼자 남는다. */
    private void wave(int t, double u) {
        if (t == WAVE_OUT) {
            Zombie king = lord.owner();
            lord.setInvisible(true);
            lord.ejectPassengers();
            if (king != null) {
                king.moveTo(lord.getX(), lord.getY(), lord.getZ(), frame.yaw(), 0);
                CrowdControl.hold(king, WAVE_BACK - WAVE_OUT);
            }
            lord.sound(ModSounds.LORD_WAVE, 3, 1);
        }
        if (t == WAVE_BACK) {
            lord.setInvisible(false);
            lord.seat();
            lord.sound(ModSounds.NECRO_LORD, 1.5, 1);
        }
        if (t <= WAVE_OUT || t >= WAVE_BACK - 4) return;
        double far = 0.5 + 9 * ramp(1, 2.4, u), back = Mth.clamp((u - 2.9) / 1.4, 0, 1);
        double head = Mth.lerp(back * back, far, 0.4), tail = Math.max(0.4, head - 4.5);
        for (LivingEntity foe : lord.level.getEntitiesOfClass(LivingEntity.class, new AABB(frame.origin(), frame.origin()).inflate(11, 1.4, 11), lord::isFoe)) {
            double front = frame.front(foe.position());
            // 1.2블록보다 높은 곳에는 닿지 않는다.
            if (foe.getY() > frame.origin().y + 1.2 || front < tail - 0.4 || front > head + 0.6 || Math.abs(frame.right(foe.position())) > WAVE_WIDTH) continue;
            if (!again(foe, t, 9) || !lord.strike(foe, 0.45)) continue;
            DeadLord.fling(foe, frame.front().scale(back > 0 ? -0.35 : 0.5).add(0, 0.15, 0));
        }
    }

    private void cannon(int t) {
        if (t == 6) {
            for (int i = 0; i < 3; i++) {
                LordProp skull = LordProp.place(lord, LordProp.Type.SKULL, frame.at(0, 0.4).add(0, 2.5, 0), frame.yaw());
                skull.hover(frame.at(new double[]{0, -3.6, 3.6}[i], 1.3).add(0, new double[]{7, 5.8, 5.8}[i], 0));
                props.add(skull);
            }
        }
        for (int shot = 0; shot < 6; shot++) {
            if (t != 30 + shot * 9 || shot % 3 >= props.size()) continue;
            LordProp skull = props.get(shot % 3);
            if (!skull.isRemoved() && target != null && target.isAlive()) skull.shoot(ground(target.position()));
        }
    }

    private void toll(int t) {
        for (int i = 0; i < TOLLS.length; i++) if (t == TOLLS[i]) lord.sound(ModSounds.LORD_BELL, 4, 1 - i * 0.12);
        if (t == TOLLS[2]) lord.sound(ModSounds.LORD_BELL_LAST, 3, 1);
        if (t != TOLLS[2] + 5) return;
        for (LivingEntity foe : lord.foes(frame.origin(), TOLL_RANGE)) {
            if (!lord.strike(foe, 1.7)) continue;
            DeadLord.fling(foe, foe.position().subtract(lord.position()).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.5, 0));
        }
    }
}
