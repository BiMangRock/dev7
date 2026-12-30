package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.enchant.GearEnchantments;
import levelzombies.growth.ZombieStats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** 모드 마법부여의 효과. 능력과 같은 방식으로 움직이지만 뽑기에는 들어가지 않는다. */
public final class GearPowers {
    public static final Ability COWERING = new Power("cowering") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            Weakening.cower(zombie, victim, lv);
        }
    };

    public static final Ability OVERCHARGE = new Power("overcharge") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (++data.chargeHits < at(lv, 4, 3, 3, 2, 1)) return;
            data.chargeHits = 0;
            MagicOrb.shoot(zombie, victim, 2 + lv, lv >= 3, lv >= 5 ? 3 : 0);
        }
    };

    public static final Ability HUNGRY_BLADE = new Power("hungry_blade") {
        @Override
        public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
            data.feedBlade(0.5F, (float) at(lv, 2, 3, 5, 7, 10));
            ZombieStats.refresh(zombie, data);
            if (lv >= 5) Healing.healSelf(zombie, data, 1);
            Stage.show(Scene.ABSORB, victim, zombie, 0, 1, List.of());
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.attack += Math.min(data.bladeAttack(), at(lv, 2, 3, 5, 7, 10));
        }
    };

    public static final Ability ALCHEMY = new Power("alchemy") {
        /** 활에 붙었을 때만 쏜 화살이 물약 화살이 된다. */
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            if (!(zombie.getMainHandItem().getItem() instanceof BowItem)) return;
            int bow = EnchantmentHelper.getEnchantments(zombie.getMainHandItem()).getOrDefault(GearEnchantments.ALCHEMY, 0);
            if (bow == 0 || zombie.getRandom().nextFloat() >= at(bow, 0.15, 0.25, 0.4, 0.55, 0.75)) return;
            victim.addEffect(Revenge.randomEffect(zombie.getRandom(), Math.min(4, 1 + bow)), zombie);
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (!canAnswer(zombie, source) || !data.useCooldown(this, zombie.level().getGameTime(), (int) at(lv, 160, 120, 80, 60, 40))) return;
            Revenge.throwPotions(zombie, (LivingEntity) source.getEntity(), (int) at(lv, 1, 1, 1, 2, 3), Math.min(4, 1 + lv));
        }
    };

    // ---- 활. 쏘는 처리는 Archery에 있다. ----
    public static final Ability NEPTUNES_BOW = new Power("neptunes_bow") {
    };
    public static final Ability CHAIN_FIREWORK = new Power("chain_firework") {
    };
    public static final Ability STREAK = new Power("streak") {
    };

    public static final Ability EMERGENCY_TOTEM = new Power("emergency_totem") {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            if (zombie.getHealth() > zombie.getMaxHealth() * (0.25F + 0.05F * lv)) return;
            if (!data.useCooldown(this, zombie.level().getGameTime(), (int) at(lv, 1800, 1500, 1200, 900, 600))) return;
            for (int i = 0; i < (lv >= 5 ? 2 : 1); i++) HealingTotem.place(zombie, lv);
        }
    };

    public static final Ability HIVE_ARMOR = new Power("hive_armor") {
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (!canAnswer(zombie, source) || !data.useCooldown(this, zombie.level().getGameTime(), (12 - 2 * lv) * 20)) return;
            Revenge.releaseBees(zombie, (LivingEntity) source.getEntity(), (int) at(lv, 1, 1, 2, 3, 4), lv >= 3);
        }
    };

    public static final Ability TAUNT = new Power("taunt") {
        private static final double SPLASH_RANGE = 6;

        private double reduction(int lv) {
            return at(lv, 0.15, 0.2, 0.25, 0.35, 0.5);
        }

        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            return (float) (1 - reduction(lv));
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (Sides.isThorns(source)) return;
            if (lv >= 3 && source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker) {
                // 줄어든 만큼 = 줄기 전 피해 - 받은 피해
                double saved = damage * reduction(lv) / (1 - reduction(lv));
                attacker.hurt(zombie.damageSources().thorns(zombie), (float) saved * 0.2F);
            }
            if (lv < 5) return;
            List<LivingEntity> foes = Nearby.foes(zombie, zombie.position(), SPLASH_RANGE);
            for (LivingEntity foe : foes) Sides.strike(zombie, foe, damage * 0.3F / foes.size());
        }

        /** 다른 좀비를 노리던 골렘이 이 좀비를 노린다. */
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            double range = at(lv, 6, 8, 10, 14, 20);
            for (IronGolem golem : zombie.level().getEntitiesOfClass(IronGolem.class, zombie.getBoundingBox().inflate(range))) {
                boolean taunted = golem.getTarget() instanceof Zombie other
                        && (ZombieData.ready(other) == null || ZombieData.ready(other).level(this) == 0);
                if (taunted && !Charm.isCharmed(golem) && golem.distanceToSqr(zombie) <= range * range) {
                    golem.setTarget(zombie);
                    Stage.show(Scene.TAUNT, zombie, golem, 0, 0, List.of());
                    ModSounds.playRarely(zombie, ModSounds.TAUNT, 60, 1, 1);
                }
            }
        }
    };

    /** 빨라진 공격은 MeleeAttackGoalMixin에서 적용한다. */
    public static final Ability COMMANDERS_HELMET = new Power("commanders_helmet") {
        private double range(int lv) {
            return at(lv, 6, 8, 10, 12, 16);
        }

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            boolean fighting = zombie.getTarget() != null;
            long now = zombie.level().getGameTime();
            if (lv >= 5 && fighting && !data.wasFighting && data.useCooldown(this, now, 1200)) {
                data.rallyUntil = now + 200;
                Stage.show(Scene.RALLY, zombie, 0, range(lv));
                zombie.playSound(ModSounds.BATTLE_CRY, 1.2F, 1.1F);
            }
            data.wasFighting = fighting;
        }

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            float haste = (float) at(lv, 0.1, 0.15, 0.2, 0.3, 0.4) * (zombie.level().getGameTime() < data.rallyUntil ? 2 : 1);
            Nearby.zombies(zombie, range(lv), (other, otherData) -> {
                if (other != zombie) otherData.nextHaste = Math.max(otherData.nextHaste, haste);
            });
        }
    };

    public static final Ability DECOY = new Power("decoy") {
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (source.getEntity() == null || !data.useCooldown(this, zombie.level().getGameTime(), (35 - 5 * lv) * 20)) return;
            Minions.addDecoys(zombie, lv);
        }
    };

    private static class Power extends Ability {
        private Power(String id) {
            // 뽑기 목록에 등록하지 않으므로 단계는 쓰이지 않는다.
            super(id, Tier.BASIC, 5);
        }
    }

    private GearPowers() {
    }

    /** 되받아칠 상대가 있는가. 반격이 다시 반격을 부르지 않게 한다. */
    private static boolean canAnswer(Zombie zombie, DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof LivingEntity living && living.isAlive() && attacker != zombie && !Sides.isAlly(attacker)
                && !Sides.isThorns(source) && !Revenge.isRevenge(source.getDirectEntity());
    }
}
