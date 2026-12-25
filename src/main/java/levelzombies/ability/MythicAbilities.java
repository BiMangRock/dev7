package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.TickEndQueue;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static levelzombies.ability.Abilities.add;

/** 신화 능력 */
public final class MythicAbilities {
    public static final Ability ZEUS = add(new Mythic("zeus") {
        private static final int WARNING_TICKS = 20;
        private static final double RADIUS = 2;

        /** 맞은 직후에는 추가 피해가 안 들어가므로 원래 공격에 더한다. */
        @Override
        public float bonusDamage(int lv) {
            return 0.5F + 0.5F * lv;
        }

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            ServerLevel level = (ServerLevel) zombie.level;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(1) + 0.5, victim.getZ(), 15, 0.1, 0.8, 0.1, 0.1);
            if (data.countHit(victim.getUUID(), level.getGameTime()) < 5) return;
            data.resetHits(victim.getUUID());
            warn(zombie, victim, lv);
        }

        /** 피할 수 없는 상태면 풀릴 때까지 기다린 뒤 표시부터 시작한다. */
        private void warn(Zombie zombie, LivingEntity victim, int lv) {
            if (!zombie.isAlive() || !victim.isAlive() || victim.level != zombie.level) return;
            if (CrowdControl.isHelpless(victim)) {
                TickEndQueue.add(1, () -> warn(zombie, victim, lv));
                return;
            }
            Vec3 place = victim.position();
            ModSounds.playAt(zombie.level, place, ModSounds.WARN_ZEUS, 1.5F, 1);
            for (int delay = 0; delay < WARNING_TICKS; delay += 4) {
                TickEndQueue.add(delay, () -> ring(zombie, place, RADIUS, 20, ParticleTypes.ELECTRIC_SPARK));
            }
            TickEndQueue.add(WARNING_TICKS, () -> strike(zombie, place, 6 + 2 * lv));
        }

        private void strike(Zombie zombie, Vec3 place, float damage) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(zombie.level);
            if (bolt == null) return;
            // 보이기만 하는 번개라 불이 나지 않고 주민도 마녀로 변하지 않는다.
            bolt.setVisualOnly(true);
            bolt.moveTo(place);
            zombie.level.addFreshEntity(bolt);
            ModSounds.playAt(zombie.level, place, ModSounds.ZEUS, 2, 1);
            for (LivingEntity victim : Nearby.foes(zombie, place, RADIUS)) Sides.strike(zombie, victim, damage);
        }
    });

    public static final Ability MEDUSA = add(new Mythic("medusa") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (Sides.isAlly(victim) || !CrowdControl.stun(victim, 5 + 5 * lv)) return;
            ModSounds.playAt(victim.level, victim.position(), ModSounds.MEDUSA, 1, 1);
        }
    });

    /** 죽음을 막는 처리는 AbilityEvents, 다시 일어나는 처리는 아래 tickFallen에 있다. */
    public static final Ability HADES = add(new Mythic("hades") {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return !data.revived() && super.canDraw(zombie, data);
        }
    });

    public static final Ability POSEIDON = add(new Mythic("poseidon") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (++data.waveHits < 3) return;
            data.waveHits = 0;
            // 이번 공격의 계산이 끝난 뒤에 퍼진다.
            TickEndQueue.add(() -> wave(zombie, victim, lv));
        }

        private void wave(Zombie zombie, LivingEntity center, int lv) {
            boolean wet = center.isInWater() || zombie.level.isRainingAt(center.blockPosition());
            double range = (2.5 + 0.5 * lv) * (wet ? 1.5 : 1);
            Vec3 place = center.position();
            for (double radius = 1; radius <= range; radius += 1) ring(zombie, place, radius, 24, ParticleTypes.SPLASH);
            ModSounds.playAt(zombie.level, place, ModSounds.POSEIDON, 1.5F, 1);
            for (LivingEntity victim : Nearby.foes(zombie, place, range)) {
                Sides.strike(zombie, victim, (1 + lv) * (wet ? 1.5F : 1));
                victim.clearFire();
                victim.knockback(0.5 * at(lv, 1, 1, 2, 2, 3), zombie.getX() - victim.getX(), zombie.getZ() - victim.getZ());
                victim.hurtMarked = true;
            }
        }
    });

    public static final Ability MIDAS = add(new Mythic("midas") {
        private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            boolean cracking = false;
            for (EquipmentSlot slot : ARMOR) {
                ItemStack stack = victim.getItemBySlot(slot);
                if (stack.isEmpty() || !stack.isDamageableItem()) continue;
                int max = stack.getMaxDamage();
                stack.hurtAndBreak(Math.max(1, Math.round(max * (0.01F + 0.01F * lv))), victim, owner -> owner.broadcastBreakEvent(slot));
                cracking |= !stack.isEmpty() && max - stack.getDamageValue() < max * 0.1;
            }
            if (cracking) victim.level.playSound(null, victim.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.8F, 1.5F);
        }
    });

    public static final Ability CHRONOS = add(new Mythic("chronos") {
        private static final int ACTIVE_TICKS = 100;
        private static final int EFFECT_TICKS = 20;

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0) return;
            long now = zombie.level.getGameTime();
            double range = 3 + lv;
            LivingEntity target = zombie.getTarget();
            if (now >= data.slowTimeUntil && target != null && zombie.distanceToSqr(target) <= range * range
                    && data.useCooldown(this, now, ACTIVE_TICKS + (11 - lv) * 20)) {
                data.slowTimeUntil = now + ACTIVE_TICKS;
                zombie.playSound(ModSounds.CHRONOS, 1.5F, 1);
            }
            if (now >= data.slowTimeUntil) return;
            clock(zombie, range, now);
            int strength = (int) at(lv, 0, 0, 1, 1, 2);
            for (LivingEntity victim : Nearby.foes(zombie, zombie.position(), range)) {
                slow(victim, MobEffects.MOVEMENT_SLOWDOWN, strength);
                slow(victim, MobEffects.WEAKNESS, 0);
                slow(victim, MobEffects.DIG_SLOWDOWN, strength);
                CrowdControl.markSlowed(victim, EFFECT_TICKS);
            }
        }

        private void slow(LivingEntity victim, MobEffect effect, int strength) {
            victim.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, strength, true, false, true));
        }

        /** 시간이 갈수록 도는 바늘과 열두 눈금 */
        private void clock(Zombie zombie, double range, long now) {
            ServerLevel level = (ServerLevel) zombie.level;
            ring(zombie, zombie.position(), range, 36, ParticleTypes.ENCHANT);
            ring(zombie, zombie.position(), range, 12, ParticleTypes.END_ROD);
            double angle = now / 10 * Math.PI / 6;
            for (double at = 0.5; at < range; at += 0.5) {
                level.sendParticles(ParticleTypes.END_ROD, zombie.getX() + Math.cos(angle) * at, zombie.getY() + 0.1,
                        zombie.getZ() + Math.sin(angle) * at, 1, 0, 0, 0, 0);
            }
        }
    });

    /** 밤 능력은 Nyx에 있다. */
    public static final Ability NYX = add(new Mythic("nyx") {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            if (!data.dark) return;
            stats.attackPercent += 0.05 + 0.05 * lv;
            stats.speedPercent += 0.05 * lv;
        }

        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            return Nyx.isInSun(zombie) ? 1.2F : 1;
        }
    });

    public static final Ability APHRODITE = add(new Mythic("aphrodite") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (victim instanceof Player player && data.useCooldown(this, zombie.level.getGameTime(), (22 - 2 * lv) * 20)) {
                Charm.cast(zombie, data, player);
            }
        }
    });

    /** 플레이어가 가까이 있는 동안 시간이 지나면 저절로 레벨이 오른다. */
    public static final Ability AION = add(new Mythic("aion") {
        private static final double PLAYER_RANGE = 64;

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            if (data.isMinion() || !zombie.level.hasNearbyAlivePlayer(zombie.getX(), zombie.getY(), zombie.getZ(), PLAYER_RANGE)) return;
            if (data.addAionSecond() < 60 * at(lv, 5, 4, 3, 2.5, 2)) return;
            data.resetAion();
            Growth.levelUp(zombie, data);
            zombie.playSound(ModSounds.AION, 1, 1);
        }
    });

    public static final Ability APOLLO = add(new Mythic("apollo") {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            SunBeam.tick(this, zombie, data, lv);
        }

        /** 맞아서 밀려나면 조준이 풀린다. */
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (source.getEntity() != null && zombie.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) data.aimTicks = 0;
        }
    });

    public static final Ability TITAN = add(new Ability("titan", Tier.MYTHIC, 3) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.healthMultiplier *= Math.pow(2, lv);
            stats.bodyScale *= 1 + 0.1 * lv;
        }

        @Override
        public void onGain(Zombie zombie, ZombieData data, int lv) {
            if (!zombie.isAddedToWorld()) return;
            zombie.playSound(ModSounds.TITAN, 1.5F, 1);
            ((ServerLevel) zombie.level).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    zombie.getX(), zombie.getY() + 0.1, zombie.getZ(), 20, 0.7, 0.1, 0.7, 0.01);
        }
    });

    private static final int FALLEN_TICKS = 40;

    private static class Mythic extends Ability {
        private Mythic(String id) {
            super(id, Tier.MYTHIC, 5);
        }
    }

    private MythicAbilities() {
    }

    static void init() {
    }

    private static void ring(Zombie zombie, Vec3 center, double radius, int count, ParticleOptions particle) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            ((ServerLevel) zombie.level).sendParticles(particle, center.x + Math.cos(angle) * radius, center.y + 0.1,
                    center.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    // ---- 하데스 ----

    /** 죽는 대신 2초 동안 쓰러진다. 평생 한 번이다. */
    static boolean cheatDeath(Zombie zombie, ZombieData data, DamageSource source) {
        if (source.isBypassInvul() || data.revived() || data.level(HADES) == 0) return false;
        data.fall(zombie.level.getGameTime() + FALLEN_TICKS);
        zombie.setHealth(1);
        zombie.ejectPassengers();
        zombie.stopRiding();
        CrowdControl.hold(zombie, FALLEN_TICKS);
        // 소리의 2초 지점에서 쿵 하고 일어난다.
        zombie.playSound(ModSounds.HADES, 1.5F, 1);
        return true;
    }

    /** 쓰러져 있으면 true. 그동안은 다른 능력도 멈춘다. */
    public static boolean tickFallen(Zombie zombie, ZombieData data) {
        if (data.fallenUntil() == 0) return false;
        ServerLevel level = (ServerLevel) zombie.level;
        if (level.getGameTime() < data.fallenUntil()) {
            zombie.setPose(Pose.SLEEPING);
            zombie.clearFire();
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, zombie.getX(), zombie.getY() + 0.2, zombie.getZ(), 3, 0.5, 0.1, 0.5, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, zombie.getX(), zombie.getY() + 0.2, zombie.getZ(), 1, 0.4, 0.1, 0.4, 0.01);
            return true;
        }
        data.standUp();
        zombie.setPose(Pose.STANDING);
        for (MobEffectInstance effect : List.copyOf(zombie.getActiveEffects())) {
            if (!effect.getEffect().isBeneficial()) zombie.removeEffect(effect.getEffect());
        }
        zombie.clearFire();
        zombie.setTicksFrozen(0);
        zombie.setHealth(zombie.getMaxHealth() * (0.1F + 0.1F * data.level(HADES)));
        return false;
    }
}
