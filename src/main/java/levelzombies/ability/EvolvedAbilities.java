package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import levelzombies.lord.Lords;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static levelzombies.ability.Abilities.add;

/** 상위 스킬. 기본 스킬을 충분히 키우면 얻고, 한 마리는 하나만 가진다. 모두 쓰기 전에 신호가 있다. */
public final class EvolvedAbilities {
    /** 네크로맨서: 소환수를 셋부터 열둘까지 한곳으로 끌어모아 괴물 하나로 합친다. */
    public static final Ability DEAD_LORD = add(new Evolved("dead_lord", Scene.OVERLORD_READY) {
        private static final int PULL_TICKS = 60;
        /** 다 모이기를 기다려 주는 시간 */
        private static final int PATIENCE = 400;

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (data.casting == this) Minions.pull(zombie, data);
            if (zombie.tickCount % 10 != 0 || zombie.getTarget() == null || !canCast(zombie, data)) return;
            List<Zombie> minions = Minions.mergeable(zombie);
            if (minions.size() < Lords.LEAST) {
                data.lordWait = 0;
                return;
            }
            data.lordWait += 10;
            // 더 부를 수 있으면 조금 기다린다. 위험해지면 있는 만큼만 합친다.
            boolean full = minions.size() >= Math.min(Lords.MOST, SpecialAbilities.raiseLimit(data, data.level(SpecialAbilities.RAISE_DEAD)));
            if (!full && data.lordWait < PATIENCE && zombie.getHealth() > zombie.getMaxHealth() * 0.6F) return;
            data.lordWait = 0;
            data.lordPlace = Minions.gatheringPlace(zombie);
            cast(zombie, data, null, minions.stream().map(Zombie::position).toList(), PULL_TICKS, 800);
            zombie.playSound(ModSounds.WARN_NECRO, 2, 0.8F);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            Minions.merge(zombie, data, lv);
        }
    });

    /** 살인자: 15초 동안 제물이 계속 나오고, 잡을 때마다 강해진다. */
    public static final Ability BLOOD_FEAST = add(new Evolved("blood_feast", Scene.FEAST_READY) {
        private static final int FEAST_TICKS = 300;
        private static final int VILLAGER_TICKS = 40;
        private static final int STACK_TICKS = 200;
        private static final int MAX_STACKS = 8;

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            long now = zombie.level.getGameTime();
            if (data.feastStacks > 0 && now >= data.feastStackUntil) {
                data.feastStacks = 0;
                ZombieStats.refresh(zombie, data);
            }
            if (data.feastUntil > 0) {
                feast(zombie, data, now);
                return;
            }
            if (zombie.tickCount % 10 != 0 || !canCast(zombie, data)
                    || !zombie.level.hasNearbyAlivePlayer(zombie.getX(), zombie.getY(), zombie.getZ(), 24)) return;
            cast(zombie, data, null, 30, (int) (20 * at(lv, 60, 55, 50, 45, 40)));
            zombie.playSound(ModSounds.WARN_BLOOD, 2, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            data.feastUntil = zombie.level.getGameTime() + FEAST_TICKS;
            Stage.show(Scene.FEAST, zombie);
            zombie.playSound(ModSounds.BLOOD_START, 2, 1);
            data.dirty = true;
        }

        private void feast(Zombie zombie, ZombieData data, long now) {
            if (now >= data.feastUntil) {
                data.feastUntil = 0;
                data.dirty = true;
                return;
            }
            long left = data.feastUntil - now;
            if (left % VILLAGER_TICKS != 0) return;
            Vec3 place = Offerings.findPlace(zombie);
            Offerings.summon(zombie, place, 10);
            Stage.show(Scene.OFFERING, zombie, null, 0, 0, List.of(place));
            Offerings.hunt(zombie);
            zombie.level.playSound(null, zombie.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 4, 0.6F);
        }

        @Override
        public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
            if (!Offerings.isOffering(victim)) return;
            data.feastStacks = Math.min(MAX_STACKS, data.feastStacks + 1);
            data.feastStackUntil = zombie.level.getGameTime() + STACK_TICKS;
            Stage.showAt(Scene.FEAST_KILL, zombie, victim.position(), 0, 0);
            // 쌓일 때마다 한 음씩 올라간다.
            zombie.playSound(ModSounds.BLOOD_KILL, 1, 0.8F * (float) Math.pow(2, (data.feastStacks - 1) / 6.0));
            ZombieStats.refresh(zombie, data);
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.speedPercent += 0.05 * data.feastStacks;
            stats.attackPercent += 0.1 * data.feastStacks;
        }
    });

    /** 힐러: 방금 죽은 좀비 하나를 되살린다. */
    public static final Ability REVIVAL_LIGHT = add(new Evolved("revival_light", Scene.REVIVE_READY) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || !canCast(zombie, data)) return;
            data.corpse = Corpses.findNear(zombie);
            if (data.corpse == null) return;
            cast(zombie, data, null, List.of(data.corpse.place()), 40, (int) (20 * at(lv, 30, 27, 24, 21, 18)));
            zombie.playSound(ModSounds.WARN_RESURRECT, 1.5F, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            if (data.corpse != null) Corpses.revive(zombie, data.corpse);
            data.corpse = null;
        }
    });

    /** 지휘관: 주변 좀비가 모두 한 명에게 돌진한다. */
    public static final Ability ALL_OUT_ATTACK = add(new Evolved("all_out_attack", Scene.ASSAULT_READY) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 10 != 0 || target == null || !canCast(zombie, data) || !zombie.hasLineOfSight(target)) return;
            if (SpecialAbilities.countOthers(zombie, SpecialAbilities.commandRange(data)) < 2) return;
            List<Vec3> runners = new ArrayList<>();
            Nearby.zombies(zombie, SpecialAbilities.commandRange(data), (other, otherData) -> {
                if (other != zombie && !otherData.kind().isPassive()) runners.add(other.position());
            });
            cast(zombie, data, target, runners, 30, (int) (20 * at(lv, 40, 36, 32, 28, 24)));
            zombie.playSound(ModSounds.COMMAND, 3, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            if (target == null || !target.isAlive() || target.level != zombie.level) return;
            long until = zombie.level.getGameTime() + 100;
            Stage.show(Scene.ASSAULT, zombie, target, 0, 0, data.castPlaces);
            Nearby.zombies(zombie, SpecialAbilities.commandRange(data), (other, otherData) -> {
                if (other == zombie || otherData.kind().isPassive()) return;
                other.setTarget(target);
                if (otherData.boost(Boost.RUSH, lv, until, zombie.getUUID())) ZombieStats.refresh(other, otherData);
            });
        }
    });

    /** 기마병: 유령 말들과 함께 한꺼번에 돌진한다. 달리는 동안의 움직임은 KindGoals에 있다. */
    public static final Ability GHOST_CAVALRY = add(new Evolved("ghost_cavalry", null) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 10 != 0 || target == null || zombie.isNoAi() || zombie.distanceToSqr(target) > 18 * 18
                    || zombie.level.getGameTime() < data.chargeUntil || !zombie.hasLineOfSight(target)) return;
            if (data.useCooldown(this, zombie.level.getGameTime(), (int) (20 * at(lv, 30, 28, 26, 24, 22)))) {
                GhostHorse.cavalry(zombie, data, target.position());
            }
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
        }
    });

    /** 삼지창: 던진 자리에 번개 구름이 남는다. */
    public static final Ability STORM_EYE = add(new Evolved("storm_eye", null) {
        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
        }
    });

    /** 아프로디테: 원 안의 동물과 골렘을 한꺼번에 홀린다. */
    public static final Ability MASS_CHARM = add(new Evolved("mass_charm", null) {
        private static final int WARNING_TICKS = 30;

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 20 != 0 || zombie.isNoAi() || !(zombie.getTarget() instanceof Player player)) return;
            if (data.isOnCooldown(this, zombie.level.getGameTime())) return;
            double radius = 3 + lv;
            Vec3 center = Charm.bestCenter(zombie, radius);
            if (center == null) return;
            data.useCooldown(this, zombie.level.getGameTime(), 500);
            ModSounds.playAt(zombie.level, center, ModSounds.CHARM, 2, 0.7F);
            Stage.showAt(Scene.CHARM_READY, zombie, center, WARNING_TICKS / 20.0, radius);
            TickEndQueue.add(WARNING_TICKS, () -> {
                if (zombie.isAlive() && player.isAlive()) Charm.castAt(zombie, data, player, center, radius);
            });
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
        }
    });

    private static final int CLOUD_TICKS = 120;
    private static final double CLOUD_RADIUS = 2.5;

    /** 처음 얻는 일은 AbilityDraw가 하고, 여기서는 이미 가진 것의 레벨만 올린다. */
    private abstract static class Evolved extends Active {
        private Evolved(String id, @Nullable Scene ready) {
            super(id, Tier.EVOLVED, ready);
        }

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.ownLevel(this) > 0 && isDrawable(zombie, data);
        }
    }

    private EvolvedAbilities() {
    }

    static void init() {
    }

    /** [폭풍의 눈] 1초 동안 모인 뒤 5초 동안 1초마다 안에 있는 적에게 번개가 친다. */
    static void startStorm(Zombie zombie, Vec3 center) {
        ModSounds.playAt(zombie.level, center, ModSounds.STORM_EYE, 1.5F, 1);
        Stage.showAt(Scene.STORM_EYE, zombie, center, CLOUD_TICKS / 20.0, CLOUD_RADIUS);
        for (int delay = 20; delay < CLOUD_TICKS; delay += 20) {
            TickEndQueue.add(delay, () -> {
                List<LivingEntity> victims = Nearby.foes(zombie, center, CLOUD_RADIUS);
                if (!victims.isEmpty()) Shots.showLightning(victims.get(0));
                for (LivingEntity victim : victims) Sides.strike(zombie, victim, 4);
            });
        }
    }
}
