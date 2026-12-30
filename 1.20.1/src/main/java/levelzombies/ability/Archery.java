package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.ability.Shots.Shot;
import levelzombies.ability.Shots.Volley;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.net.Scene;
import levelzombies.net.ShotLook;
import levelzombies.net.Stage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

/** 삼지창 던지기, 기마병의 연사, 활에 붙는 모드 마법부여 */
public final class Archery {
    private static final int VOLLEY_TICKS = 20;
    private static final float ARROW_DAMAGE = 2;
    private static final float ARROW_SPEED = 2;
    private static final int MAX_ARROWS = 30;
    private static final int MAX_LIMIT = 18;
    private static final int MAX_FIREWORK_PER_SECOND = 60;

    private static long fireworkSecond;
    private static int fireworkCount;

    private Archery() {
    }

    // ---- 삼지창 ----

    static double tridentRange(ZombieData data) {
        return (data.kind() == Kind.STORM_TRIDENT ? 20 : 15) + 2 * data.level(KindAbilities.RANGE);
    }

    static int throwInterval(ZombieData data) {
        return 40 - 4 * data.level(KindAbilities.QUICK_AIM);
    }

    /** 던질 자세를 잡는 시간. 다음에 던질 때보다 길어지지 않는다. */
    static int throwWindUp(ZombieData data) {
        return Math.min(data.kind() == Kind.STORM_TRIDENT ? 22 : 18, throwInterval(data) - 2);
    }

    private static float tridentSpeed(ZombieData data) {
        return 1.6F * (1 + 0.05F * data.level(KindAbilities.RANGE));
    }

    /** 부채꼴로 던질 때 가운데에서 벗어나는 각도(도) */
    private static double[] throwAngles(ZombieData data) {
        int lv = data.level(KindAbilities.TRIDENT_VOLLEY);
        double[] angles = new double[1 + lv];
        for (int i = 0; i < angles.length && lv > 0; i++) angles[i] = (10 + 10 * lv) * (i / (double) lv - 0.5);
        return angles;
    }

    /** 이번에 던지면 [폭풍의 눈]이 생기는가 */
    private static boolean bringsStorm(Zombie zombie, ZombieData data) {
        return data.level(EvolvedAbilities.STORM_EYE) > 0 && !data.isOnCooldown(EvolvedAbilities.STORM_EYE, zombie.level().getGameTime());
    }

    /** 던지기 전에 삼지창이 떨어질 자리들을 바닥에 표시한다. */
    static void warnThrow(Zombie zombie, ZombieData data, Vec3 place, int ticks) {
        Vec3 gap = place.subtract(zombie.position());
        List<Vec3> places = Arrays.stream(throwAngles(data)).mapToObj(angle -> zombie.position().add(gap.yRot((float) Math.toRadians(angle)))).toList();
        Stage.show(bringsStorm(zombie, data) ? Scene.EYE_READY : data.kind() == Kind.STORM_TRIDENT ? Scene.STORM_READY : Scene.THROW_READY, zombie, null, ticks / 20.0,
                gap.length() / tridentSpeed(data) / 20, places);
        // 소리는 0.8초라서 준비가 끝날 때 함께 끝나도록 빠르기를 맞춘다.
        zombie.playSound(ModSounds.WARN_THROW, 1.2F, Math.max(0.5F, Math.min(2, 16F / ticks)));
    }

    /** 표시한 자리로 던진다. 그사이 비켰으면 맞지 않는다. */
    static void throwAt(Zombie zombie, ZombieData data, Vec3 place) {
        Stage.show(bringsStorm(zombie, data) ? Scene.EYE : data.kind() == Kind.STORM_TRIDENT ? Scene.STORM : Scene.THROW, zombie, null, 0, 0, List.of(place));
        throwTridents(zombie, data, place.add(0, 0.5, 0));
    }

    public static void throwTridents(Zombie zombie, ZombieData data, LivingEntity target) {
        throwTridents(zombie, data, target.position().add(0, target.getBbHeight() * 0.5, 0));
    }

    private static void throwTridents(Zombie zombie, ZombieData data, Vec3 goal) {
        boolean storm = data.kind() == Kind.STORM_TRIDENT;
        int lv = data.level(KindAbilities.THROW_DAMAGE);
        double base = storm ? Ability.at(lv + 1, 4, 4.5, 5, 5.5, 6, 7) : Ability.at(lv + 1, 8, 9, 10.5, 12, 13.5, 15);
        double[] angles = throwAngles(data);
        int stormLv = data.level(EvolvedAbilities.STORM_EYE);
        Volley volley = new Volley(Float.MAX_VALUE, false);
        for (int i = 0; i < angles.length; i++) {
            Shot shot = new Shot(zombie, volley, damage(data, base, 1));
            shot.pierce = data.level(KindAbilities.PIERCE);
            shot.lightningChance = 0.1 * data.level(KindAbilities.LIGHTNING);
            ThrownTrident trident = new ThrownTrident(zombie.level(), zombie, new ItemStack(Items.TRIDENT));
            float speed = tridentSpeed(data);
            // 물건은 틱마다 0.05씩 더 떨어지므로 그만큼 위를 겨눈다.
            Vec3 aim = aim(trident, goal, speed).yRot((float) Math.toRadians(angles[i]));
            trident.shoot(aim.x, aim.y, aim.z, speed, 2);
            if (i == angles.length / 2 && stormLv > 0 && data.useCooldown(EvolvedAbilities.STORM_EYE, zombie.level().getGameTime(), (9 - stormLv) * 20)) {
                shot.onEnd = place -> EvolvedAbilities.startStorm(zombie, place);
            }
            Shots.launch(trident, shot);
        }
        zombie.swing(InteractionHand.MAIN_HAND);
        zombie.playSound(ModSounds.TRIDENT_THROW, 1, 0.9F + zombie.getRandom().nextFloat() * 0.2F);
    }

    /** 공격력 능력을 원거리 공격에도 적용한다. share는 더하는 공격력을 한 발에 얼마나 나눠 주는지 */
    private static float damage(ZombieData data, double base, double share) {
        return (float) ((base + data.attackBonus * share) * (1 + data.attackPercent));
    }

    private static Vec3 aim(AbstractArrow arrow, Vec3 goal, double speed) {
        Vec3 gap = goal.subtract(arrow.position());
        double ticks = Math.sqrt(gap.x * gap.x + gap.z * gap.z) / speed;
        return gap.add(0, 0.025 * ticks * ticks, 0);
    }

    // ---- 기마병 ----

    static int arrowCount(ZombieData data) {
        int count = (int) Ability.at(Math.max(1, data.level(KindAbilities.RAPID_VOLLEY)), 5, 7, 9, 12, 15);
        return Math.min(MAX_ARROWS, (int) Math.round(count * (1 + 0.2 * data.rageStage())));
    }

    static int damageLimit(ZombieData data) {
        return Math.min(MAX_LIMIT, 7 + Math.max(1, data.level(KindAbilities.RAPID_VOLLEY)) + data.rageStage());
    }

    /** 1초 동안 화살을 퍼붓는다. targetSpeed는 표적이 한 틱에 움직인 거리 */
    public static void shootVolley(Zombie zombie, ZombieData data, LivingEntity target, Vec3 targetSpeed) {
        int streakLv = data.level(GearPowers.STREAK);
        double streak = streakLv == 0 ? 0 : Math.min(data.streak * Ability.at(streakLv, 0.03, 0.04, 0.05, 0.06, 0.08),
                Ability.at(streakLv, 0.3, 0.4, 0.5, 0.6, 0.8));
        boolean finisher = streakLv >= 5 && streak >= 0.8;
        if (finisher) data.streak = 0;

        Volley volley = new Volley((float) (damageLimit(data) * (1 + streak)), true);
        ItemStack bow = zombie.getMainHandItem();
        int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
        double base = ARROW_DAMAGE * (power == 0 ? 1 : 1.25 + 0.25 * power) * (1 + streak);
        int count = arrowCount(data);
        boolean trident = zombie.getRandom().nextFloat() < neptuneChance(data);
        for (int i = 0; i < count; i++) {
            boolean first = i == 0;
            TickEndQueue.add(i * VOLLEY_TICKS / count, () -> {
                if (!zombie.isAlive() || !target.isAlive() || CrowdControl.isStunned(zombie) || data.fallenUntil() > 0) return;
                if (first && trident) {
                    shootNeptune(zombie, data, target);
                    return;
                }
                Shot shot = new Shot(zombie, volley, damage(data, base, 0.25));
                if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow) > 0) shot.fireSeconds = 5;
                shot.punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bow);
                if (first && finisher) {
                    shot.pierce = 3;
                    shot.lightningChance = 1;
                    shot.look = ShotLook.FINISHER;
                }
                shot.onKill = victim -> firework(zombie, data, victim, 1);
                shootArrow(zombie, data, target, targetSpeed, shot);
            });
        }
        if (streakLv > 0 && !finisher) {
            // 마지막 화살이 날아갈 시간까지 기다렸다가 맞았는지 본다.
            TickEndQueue.add(VOLLEY_TICKS + 30, () -> data.streak = volley.landed ? data.streak + 1 : streakLv >= 3 ? data.streak / 2 : 0);
        }
    }

    private static void shootArrow(Zombie zombie, ZombieData data, LivingEntity target, Vec3 targetSpeed, Shot shot) {
        int precise = Math.max(1, data.level(KindAbilities.PRECISE_SHOT));
        Arrow arrow = new Arrow(zombie.level(), zombie);
        double ticks = target.distanceTo(zombie) / ARROW_SPEED;
        Vec3 goal = target.position().add(0, target.getBbHeight() * 0.6, 0).add(targetSpeed.multiply(1, 0, 1).scale(ticks * 0.2 * precise));
        Vec3 aim = aim(arrow, goal, ARROW_SPEED);
        arrow.shoot(aim.x, aim.y, aim.z, ARROW_SPEED, 12 - 2 * precise);
        Shots.launch(arrow, shot);
        zombie.playSound(SoundEvents.SKELETON_SHOOT, 0.8F, 1 / (zombie.getRandom().nextFloat() * 0.4F + 0.8F));
    }

    // ---- 해신의 활 ----

    private static double neptuneChance(ZombieData data) {
        int lv = data.level(GearPowers.NEPTUNES_BOW);
        return lv == 0 ? 0 : Ability.at(lv, 0.2, 0.35, 0.5, 0.7, 1);
    }

    private static void shootNeptune(Zombie zombie, ZombieData data, LivingEntity target) {
        int lv = data.level(GearPowers.NEPTUNES_BOW);
        ThrownTrident trident = new ThrownTrident(zombie.level(), zombie, new ItemStack(Items.TRIDENT));
        Shot shot = new Shot(zombie, new Volley(Float.MAX_VALUE, true), damage(data, 8, 1));
        shot.pierce = 3;
        boolean lightning = lv >= 3 || lv == 2 && zombie.level().isRainingAt(target.blockPosition());
        shot.lightningChance = lightning ? 1 : 0;
        shot.chain = lv >= 5 ? 4 : lv == 4 ? 2 : 0;
        Vec3 aim = aim(trident, target.position().add(0, target.getBbHeight() * 0.5, 0), ARROW_SPEED);
        trident.shoot(aim.x, aim.y, aim.z, ARROW_SPEED, 1);
        Shots.launch(trident, shot);
        zombie.playSound(ModSounds.TRIDENT_THROW, 1, 1.15F);
    }

    // ---- 연쇄 폭죽 ----

    private static void firework(Zombie zombie, ZombieData data, LivingEntity victim, int chain) {
        int lv = data.level(GearPowers.CHAIN_FIREWORK);
        if (lv == 0 || chain > Ability.at(lv, 1, 1, 2, 2, 3)) return;
        if (zombie.getRandom().nextFloat() >= Ability.at(lv, 0.5, 0.6, 0.7, 0.85, 1)) return;
        ServerLevel level = (ServerLevel) zombie.level();
        long second = level.getGameTime() / 20;
        if (second != fireworkSecond) {
            fireworkSecond = second;
            fireworkCount = 0;
        }
        int count = Math.min((int) Ability.at(lv, 3, 5, 8, 10, 12), MAX_FIREWORK_PER_SECOND - fireworkCount);
        fireworkCount += Math.max(0, count);
        Stage.show(Scene.FIREWORK, victim);
        victim.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1, 1);
        Volley volley = new Volley(MAX_LIMIT, true);
        for (int i = 0; i < count; i++) {
            Arrow arrow = new Arrow(level, victim.getX(), victim.getY(0.5), victim.getZ());
            arrow.setOwner(zombie);
            double angle = Math.PI * 2 * i / count;
            arrow.shoot(Math.cos(angle), 0.15, Math.sin(angle), 1.2F, 2);
            Shot shot = new Shot(zombie, volley, damage(data, ARROW_DAMAGE, 0.25));
            shot.ignore(victim);
            shot.look = ShotLook.spark(i);
            if (lv >= 3) shot.fireSeconds = 3;
            shot.onKill = next -> firework(zombie, data, next, chain + 1);
            if (lv >= 5 && i == count - 1) shot.onEnd = place -> HarmlessToAllies.explode(zombie, arrow.position(), 1.5F);
            Shots.launch(arrow, shot);
        }
    }
}
