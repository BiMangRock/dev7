package levelzombies.ability;

import java.util.List;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static levelzombies.ability.Abilities.add;

/** 중급 능력 */
public final class MidAbilities {
    public static final Ability GIANT = add(new Ability("giant", Tier.MID, 5, "light") {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.healthPercent += 0.5 * lv;
            stats.bodyScale *= 1 + 0.1 * lv;
            stats.knockbackResistance += 0.5;
            stats.speedPercent -= 0.1;
        }
    });

    public static final Ability BERSERK = add(new Ability("berserk", Tier.MID, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.attackPercent += 0.2 * lv;
        }
    });

    public static final Ability VAMPIRIC = add(new Ability("vampiric", Tier.MID, 5) {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            Healing.healSelf(zombie, data, damage * 0.1F * lv);
            Stage.show(Scene.DRAIN, zombie, victim, 0, 0, List.of());
            ModSounds.playRarely(zombie, ModSounds.DRAIN, 20, 0.6F, 1);
        }
    });

    public static final Ability FROST = add(new Ability("frost", Tier.MID, 5) {
        private static final String FROST = "LevelZombiesFrost";
        private static final int FORGET_TICKS = 60;

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    (int) at(lv, 40, 50, 60, 80, 100), (int) at(lv, 0, 0, 1, 1, 2)), zombie);
            CrowdControl.markSlowed(victim, 100);
            Stage.show(Scene.FROST, victim);
            ModSounds.playRarely(victim, ModSounds.FROST, 20, 0.6F, 1);
            if (!victim.canFreeze()) return;
            // 게임의 얼음은 다음 공격 전에 다 녹으므로 쌓인 양을 따로 적어 둔다.
            CompoundTag frost = victim.getPersistentData().getCompound(FROST);
            long now = victim.level().getGameTime();
            float stacked = now - frost.getLong("Time") > FORGET_TICKS ? 0 : frost.getFloat("Amount");
            stacked = Math.min(1, stacked + (float) at(lv, 0.25, 0.35, 0.5, 0.75, 1));
            frost.putFloat("Amount", stacked);
            frost.putLong("Time", now);
            victim.getPersistentData().put(FROST, frost);
            int ticks = (int) (victim.getTicksRequiredToFreeze() * stacked);
            // 완전히 얼면 다음 피해(2초마다)가 들어갈 만큼 유지한다.
            if (stacked >= 1) ticks += 90;
            victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), ticks));
        }
    });

    public static final Ability CURSED = add(new Ability("cursed", Tier.MID, 5) {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            victim.addEffect(zombie.getRandom().nextBoolean()
                    ? new MobEffectInstance(MobEffects.WEAKNESS, (2 + lv) * 20)
                    : new MobEffectInstance(MobEffects.WITHER, (int) at(lv, 40, 50, 60, 80, 100), lv >= 5 ? 1 : 0), zombie);
            Stage.show(Scene.CURSE, victim);
            ModSounds.playRarely(victim, ModSounds.CURSE, 40, 0.6F, 1);
        }
    });

    public static final Ability WRECKER = add(new Ability("wrecker", Tier.MID, 5) {
        @Override
        public float damageMultiplier(LivingEntity victim, int lv) {
            return Sides.isVillageSide(victim) ? (float) at(lv, 1.4, 1.6, 1.8, 2, 2.5) : 1;
        }

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (!Sides.isVillageSide(victim)) return;
            Stage.show(Scene.WRECK, victim);
            ModSounds.playRarely(victim, ModSounds.WRECK, 15, 0.8F, 1);
        }
    });

    public static final Ability THORNS = add(new Ability("thorns", Tier.MID, 5) {
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (Sides.isThorns(source) || !(source.getDirectEntity() instanceof LivingEntity attacker)
                    || attacker != source.getEntity()) return;
            attacker.hurt(zombie.damageSources().thorns(zombie), Math.max(1, damage * 0.1F * lv));
            Stage.show(Scene.THORNS, zombie, attacker, 0, 0, List.of());
            ModSounds.playRarely(attacker, ModSounds.THORNS, 10, 0.7F, 1);
        }
    });

    static final int FUSE_TICKS = 10;

    public static final Ability EXPLOSIVE = add(new Ability("explosive", Tier.MID, 5) {
        @Override
        public void onDeath(Zombie zombie, int lv) {
            zombie.playSound(ModSounds.WARN_EXPLODE, 1.5F, 1);
            ServerLevel level = (ServerLevel) zombie.level();
            float power = (float) at(lv, 1, 1.5, 2, 2.5, 3);
            Stage.showAt(Scene.EXPLODE_READY, zombie, zombie.position(), FUSE_TICKS / 20.0, power * 2);
            TickEndQueue.add(FUSE_TICKS, () -> {
                ModSounds.playAt(level, zombie.position(), ModSounds.EXPLODE, 1.5F, 1);
                HarmlessToAllies.explode(zombie, power);
            });
        }
    });

    public static final Ability LAST_STAND = add(new Ability("last_stand", Tier.MID, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            if (!data.lastStand) return;
            stats.speedPercent += 0.1 * lv;
            stats.attackPercent += 0.2 * lv;
        }

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            boolean active = zombie.getHealth() <= zombie.getMaxHealth() * 0.3F;
            if (active != data.lastStand) {
                data.lastStand = active;
                ZombieStats.refresh(zombie, data);
                if (active) ModSounds.playRarely(zombie, ModSounds.LAST_STAND, 200, 1, 1);
            }
        }
    });

    public static final Ability LEAPER = add(new Ability("leaper", Tier.MID, 5) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 5 != 0 || target == null || !zombie.onGround() || zombie.isPassenger()) return;
            if (!Motion.isBlocked(zombie) || zombie.distanceToSqr(target) > 256 || zombie.distanceToSqr(target) < 4) return;
            double height = at(lv, 2, 2.5, 3, 3.5, 4);
            // 천장이 있으면 뛰지 않는다.
            if (!zombie.level().noCollision(zombie, zombie.getBoundingBox().expandTowards(0, height, 0))) return;
            long now = zombie.level().getGameTime();
            if (!data.useCooldown(this, now, (int) at(lv, 120, 100, 80, 70, 60))) return;
            Vec3 toward = target.position().subtract(zombie.position()).multiply(1, 0, 1).normalize().scale(0.3);
            zombie.setDeltaMovement(toward.x, Motion.jumpSpeed(height), toward.z);
            zombie.hasImpulse = true;
            data.safeFallUntil = now + 100;
            Stage.show(Scene.LEAP, zombie);
            zombie.playSound(ModSounds.LEAP, 0.8F, 1);
        }
    });

    /** 피해 감소는 AbilityEvents에서 한 마리만 골라 적용한다. */
    public static final Ability GUARDIAN = add(new Ability("guardian", Tier.MID, 5) {
    });

    public static final Ability MENDING_AURA = add(new Ability("mending_aura", Tier.MID, 5) {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            float amount = (float) at(lv, 0.5, 0.75, 1, 1.5, 2);
            boolean[] needed = {false};
            Nearby.zombies(zombie, 3 + lv, (other, otherData) -> {
                needed[0] |= other != zombie && other.getHealth() < other.getMaxHealth();
                if (other == zombie || amount <= otherData.auraHeal) return;
                otherData.auraHeal = amount;
                otherData.auraHealer = zombie;
            });
            if (!needed[0] || !data.useCooldown(this, zombie.level().getGameTime(), 40)) return;
            Stage.show(Scene.MEND, zombie, 0, 3 + lv);
            ModSounds.playRarely(zombie, ModSounds.MEND, 120, 0.5F, 1);
        }
    });

    public static final Ability TERROR = add(new Ability("terror", Tier.MID, 5) {
        private static final String NEXT = "LevelZombiesNextTerror";

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            double range = at(lv, 5, 6, 7, 8, 10);
            long now = zombie.level().getGameTime();
            for (Player player : zombie.level().getEntitiesOfClass(Player.class, zombie.getBoundingBox().inflate(range))) {
                if (player.isCreative() || player.isSpectator() || player.distanceToSqr(zombie) > range * range) continue;
                // 여럿이 있어도 겹치지 않게 플레이어 쪽에 다음 시각을 적어 둔다.
                if (now < player.getPersistentData().getLong(NEXT)) continue;
                player.getPersistentData().putLong(NEXT, now + (13 - lv) * 20L);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) at(lv, 40, 40, 60, 60, 80)), zombie);
                Stage.show(Scene.TERROR, zombie, player, 0, 0, List.of());
                ModSounds.playAt(player.level(), player.position(), ModSounds.TERROR, 0.8F, 1);
            }
        }
    });

    /** 처리는 Healing에 있다. */
    public static final Ability BARRIER = add(new Ability("barrier", Tier.MID, 5) {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            boolean healsItself = data.level(Abilities.PERSISTENT) > 0 || data.level(VAMPIRIC) > 0
                    || data.level(SpecialAbilities.SOUL_HARVEST) > 0 || data.level(SpecialAbilities.SHARING) > 0;
            return healsItself && super.canDraw(zombie, data);
        }
    });

    public static final Ability TRIDENT_REVENGE = add(new Ability("trident_revenge", Tier.MID, 5) {
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == zombie || !attacker.isAlive()
                    || Sides.isThorns(source) || Revenge.isRevenge(source.getDirectEntity())) return;
            if (!data.useCooldown(this, zombie.level().getGameTime(), (int) at(lv, 80, 70, 60, 50, 40))) return;
            // 이번 피해로 죽지 않았을 때만 반격한다.
            TickEndQueue.add(() -> {
                if (zombie.isAlive() && attacker.isAlive() && attacker.level() == zombie.level()) Revenge.strike(zombie, attacker, lv);
            });
        }
    });

    public static final Ability GLUTTONY = add(new Ability("gluttony", Tier.MID, 5) {
        @Override
        public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
            absorb(zombie, data, victim, victim.getMaxHealth() * 0.05 * lv);
        }
    });

    public static final Ability SOUL_SIPHON = add(new Ability("soul_siphon", Tier.MID, 5) {
        @Override
        public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
            absorb(zombie, data, victim, 3 + lv);
        }
    });

    /** 곁에서 다른 좀비가 죽으면 능력을 얻는다. {@link levelzombies.nemesis.Fellows}가 한다. */
    public static final Ability FELLOWSHIP = add(new Ability("fellowship", Tier.MID, 5) {
    });

    private MidAbilities() {
    }

    static void init() {
    }

    private static void absorb(Zombie zombie, ZombieData data, LivingEntity victim, double amount) {
        if (!Sides.givesHealth(victim)) return;
        data.absorbHealth(amount);
        ZombieStats.refresh(zombie, data);
        Stage.show(Scene.ABSORB, victim, zombie, 0, 0, List.of());
        zombie.playSound(ModSounds.ABSORB, 0.8F, 1);
    }
}
