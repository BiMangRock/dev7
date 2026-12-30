package levelzombies.ability;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import levelzombies.Harm;
import java.util.List;
import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.Gear;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Network;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import java.util.stream.Stream;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

import static levelzombies.ability.Abilities.add;

/** 상급 능력 */
public final class HighAbilities {
    public static final Ability SPLITTING = add(new Ability("splitting", Tier.HIGH, 5) {
        @Override
        public void onDeath(Zombie zombie, int lv) {
            // 폭발이 있으면 터진 뒤에 나온다.
            ZombieData data = ZombieData.get(zombie);
            int delay = data.level(MidAbilities.EXPLOSIVE) > 0 ? MidAbilities.FUSE_TICKS + 1 : 0;
            TickEndQueue.add(delay, () -> Minions.split(zombie, data, 1 + lv));
        }
    });

    public static final Ability TWIN = add(new Ability("twin", Tier.HIGH, 5) {
        /** 짝은 다시 뽑지 못한다. */
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return !data.isRewardless() && super.canDraw(zombie, data);
        }

        @Override
        public void onGain(Zombie zombie, ZombieData data, int lv) {
            TickEndQueue.add(() -> {
                // 그 사이에 능력을 지웠으면 만들지 않는다.
                if (zombie.isAlive() && zombie.isAddedToWorld() && !Minions.isGathered(zombie, data) && data.twin() == null && data.ownLevel(this) > 0) Minions.addTwin(zombie, data);
            });
        }

        @Override
        public void onDeath(Zombie zombie, int lv) {
            Minions.enrageTwin(zombie);
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            if (!data.twinRage()) return;
            stats.attack += 3 * at(lv, 1, 2, 2, 3, 3);
            stats.speedPercent += 0.2 * at(lv, 1, 1, 2, 2, 3);
        }
    });

    public static final Ability SUMMONER = add(new Ability("summoner", Tier.HIGH, 5) {
        /** 바닥에 자리가 보이고 나서 좀비가 일어날 때까지 */
        private static final int READY_TICKS = 20;

        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            if (zombie.getTarget() == null || Minions.isGathered(zombie, data) || Minions.countOf(zombie) >= lv || Minions.isCrowded(zombie)) return;
            Vec3 place = Motion.randomFloor(zombie, 1.5, 4);
            if (place == null || !data.useCooldown(this, zombie.level().getGameTime(), 200)) return;
            Stage.show(Scene.SUMMON_READY, zombie, null, READY_TICKS / 20.0, 0, List.of(place));
            ModSounds.playAt(zombie.level(), place, ModSounds.WARN_SUMMON, 0.8F, 1);
            TickEndQueue.add(READY_TICKS, () -> {
                if (zombie.isAlive() && !Minions.isGathered(zombie, data)) Minions.summon(zombie, place);
            });
        }
    });

    /** 받는 쪽의 수치는 updateCommand와 ZombieStats에서 적용한다. */
    public static final Ability COMMANDER = add(new Ability("commander", Tier.HIGH, 5, "stealth") {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            Nearby.zombies(zombie, 2 + 2 * lv, (other, otherData) -> {
                if (other != zombie) otherData.nextCommand = Math.max(otherData.nextCommand, lv);
            });
            boolean fighting = zombie.getTarget() != null;
            if (fighting && data.useCooldown(this, zombie.level().getGameTime(), 60)) Stage.show(Scene.COMMAND, zombie, 0, 2 + 2 * lv);
        }
    });

    /** 화면에서 숨기는 일은 ClientZombies가 한다. */
    public static final Ability INVISIBLE = add(new Evasive("invisible") {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            reveal(zombie, data);
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            reveal(zombie, data);
        }

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (data.revealed && zombie.level().getGameTime() >= data.revealedUntil) {
                data.revealed = false;
                Stage.show(Scene.SHIMMER, zombie);
                ModSounds.playRarely(zombie, ModSounds.SHIMMER_HIDE, 40, 0.6F, 1);
                data.dirty = true;
            }
        }

        private void reveal(Zombie zombie, ZombieData data) {
            if (!data.revealed) Stage.show(Scene.SHIMMER, zombie);
            data.revealedUntil = zombie.level().getGameTime() + 40;
            data.revealed = true;
            data.dirty = true;
        }
    });

    public static final Ability STEALTH = add(new Evasive("stealth") {
    });

    public static final Ability BLINK = add(new Evasive("blink") {
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (zombie.isPassenger() || zombie.getRandom().nextFloat() >= 0.05F + 0.1F * lv) return;
            if (!data.useCooldown(this, zombie.level().getGameTime(), 60)) return;
            // 이번 피해로 죽지 않았을 때만 사라진다.
            TickEndQueue.add(() -> {
                Vec3 place = zombie.isAlive() ? Motion.randomFloor(zombie, 2, 3 + lv) : null;
                if (place == null) return;
                Stage.show(Scene.BLINK, zombie, null, 0, 0, List.of(place));
                zombie.teleportTo(place.x, place.y, place.z);
                zombie.setDeltaMovement(Vec3.ZERO);
                zombie.getNavigation().stop();
                zombie.playSound(ModSounds.BLINK, 1, 1);
            });
        }
    });

    /** 떠 있는 동안의 움직임은 Motion, 낙하 피해는 AbilityEvents에 있다. */
    public static final Ability FLYING = add(new Ability("flying", Tier.HIGH, 5) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 5 != 0 || target == null || data.flying || !zombie.onGround() || zombie.isPassenger()) return;
            double height = Motion.freeHeight(zombie, 2 + lv);
            if (height < 1 || !data.useCooldown(this, zombie.level().getGameTime(), (9 - lv) * 20)) return;
            Motion.takeOff(zombie, data, height);
        }
    });

    public static final Ability DIGGER = add(new Ability("digger", Tier.HIGH, 5) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            Digging.tick(zombie, data, lv, 90 - 10 * lv);
        }

        @Override
        public void onDeath(Zombie zombie, int lv) {
            Digging.stop(zombie, ZombieData.get(zombie));
        }
    });

    public static final Ability ARROW_PROOF = add(new Ability("arrow_proof", Tier.HIGH, 5, "magic_proof") {
        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            return source.is(DamageTypeTags.IS_PROJECTILE) ? 1 - 0.15F * lv : 1;
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (!source.is(DamageTypeTags.IS_PROJECTILE)) return;
            Stage.show(Scene.RESISTED, zombie, source.getEntity(), 0, 0, List.of());
            ModSounds.playRarely(zombie, ModSounds.RESIST, 10, 0.7F, 1);
        }
    });

    public static final Ability MAGIC_PROOF = add(new Ability("magic_proof", Tier.HIGH, 5) {
        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            return isMagic(source) ? 1 - 0.15F * lv : 1;
        }

        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (!isMagic(source)) return;
            Stage.show(Scene.RESISTED, zombie, source.getEntity(), 0, 1, List.of());
            ModSounds.playRarely(zombie, ModSounds.RESIST, 10, 0.7F, 1.2F);
        }

        private boolean isMagic(DamageSource source) {
            return Harm.isMagic(source) || source.is(DamageTypes.LIGHTNING_BOLT);
        }
    });

    public static final Ability MAGNET_PULL = add(new Ability("magnet_pull", Tier.HIGH, 5) {
        private static final int WARNING_TICKS = 14;
        private static final int PULL_TICKS = 40;
        private static final double STOP_DISTANCE = 1.5;

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            long now = zombie.level().getGameTime();
            double range = 3 + lv;
            if (now < data.pullUntil) {
                if (now == data.pullFrom) {
                    zombie.playSound(ModSounds.PULL, 1, 1);
                    Stage.show(Scene.PULL, zombie, PULL_TICKS / 20.0, range);
                }
                if (now >= data.pullFrom) pullAll(zombie, range);
                return;
            }
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 5 != 0 || target == null || zombie.distanceToSqr(target) > range * range) return;
            if (!data.useCooldown(this, now, (22 - 2 * lv) * 20)) return;
            data.pullFrom = now + WARNING_TICKS;
            data.pullUntil = data.pullFrom + PULL_TICKS;
            zombie.playSound(ModSounds.WARN_PULL, 1.5F, 1);
            Stage.show(Scene.PULL_READY, zombie, WARNING_TICKS / 20.0, range);
        }

        private void pullAll(Zombie zombie, double range) {
            for (LivingEntity victim : zombie.level().getEntitiesOfClass(LivingEntity.class, zombie.getBoundingBox().inflate(range))) {
                if (!Sides.isFoe(victim) || victim.distanceToSqr(zombie) > range * range || !zombie.hasLineOfSight(victim)) continue;
                if (CrowdControl.claimPull(zombie, victim)) pull(zombie, victim);
            }
        }

        private void pull(Zombie zombie, LivingEntity victim) {
            Vec3 gap = zombie.position().subtract(victim.position()).multiply(1, 0, 1);
            double power = 1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            if (gap.length() <= STOP_DISTANCE || power <= 0) return;
            // 공중에서는 거의 느려지지 않으므로 훨씬 약하게 민다.
            Vec3 speed = gap.normalize().scale(power * (victim.onGround() ? 0.09 : 0.02));
            if (victim instanceof ServerPlayer player) {
                Network.push(player, speed);
            } else {
                victim.push(speed.x, 0, speed.z);
            }
        }
    });

    /** 마법부여를 붙이는 일은 Gear에 있다. */
    public static final Ability STACKING = add(new Ability("stacking", Tier.HIGH, 1) {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.grade() == ZombieData.MAX_GRADE && Gear.hasEnchantedGear(zombie) && super.canDraw(zombie, data);
        }
    });

    /** 플레이어를 죽일 때마다 한 단계 오른다. 삼키고 돌려주는 일은 Devouring에 있다. */
    public static final Ability ABSORPTION = add(new Ability("absorption", Tier.HIGH, 6) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.copiedHealth += data.stomach().health();
            stats.attack += data.stomach().attack();
            stats.armor += data.stomach().armor();
        }
    });

    /** 투명한, 은신, 순간이동은 셋 중 두 개까지만 함께 붙는다. */
    private static class Evasive extends Ability {
        private Evasive(String id) {
            super(id, Tier.HIGH, 5);
        }

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            long others = Stream.of(INVISIBLE, STEALTH, BLINK)
                    .filter(ability -> ability != this && data.level(ability) > 0).count();
            return others < 2 && super.canDraw(zombie, data);
        }
    }

    private HighAbilities() {
    }

    static void init() {
    }

    /** [투명한]의 몸과 [은신]의 머리 위 표시가 보이는 거리 */
    public static double sightRange(int lv) {
        return 14 - 2 * lv;
    }

    /** 서버에서만 뜻이 있다. 소리는 서버가 정한다. */
    public static boolean isQuiet(Entity entity) {
        ZombieData data = ZombieData.ready(entity);
        return data != null && data.level(STEALTH) >= 3;
    }

    /** 골렘이 알아채는 거리의 배수 */
    static double golemSight(ZombieData data, double golemRange) {
        int stealth = data.level(STEALTH);
        double sight = stealth > 0 ? 0.95 - 0.15 * stealth : 1;
        int invisible = data.level(INVISIBLE);
        return invisible > 0 && !data.revealed ? Math.min(sight, sightRange(invisible) / golemRange) : sight;
    }

    /** 지난 1초 동안 받은 [지휘관]과 [지휘관의 투구] 중 가장 높은 하나를 적용한다. */
    public static void updateCommand(Zombie zombie, ZombieData data) {
        data.formation = data.nextFormation;
        data.nextFormation = 0;
        if (data.command != data.nextCommand) {
            data.command = data.nextCommand;
            ZombieStats.refresh(zombie, data);
        }
        data.nextCommand = 0;
        data.haste = data.nextHaste;
        data.nextHaste = 0;
    }
}
