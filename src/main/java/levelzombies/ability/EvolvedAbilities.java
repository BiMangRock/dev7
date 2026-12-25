package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

import static levelzombies.ability.Abilities.add;

/** 상위 스킬. 기본 스킬을 충분히 키우면 얻고, 한 마리는 하나만 가진다. 모두 쓰기 전에 신호가 있다. */
public final class EvolvedAbilities {
    /** 네크로맨서: 소환수 셋을 합쳐 거대한 좀비 하나로 만든다. */
    public static final Ability DEAD_LORD = add(new Evolved("dead_lord", ParticleTypes.SOUL_FIRE_FLAME) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || zombie.getTarget() == null || !canCast(zombie, data)) return;
            if (Minions.mergeable(zombie).size() < Minions.MERGED) return;
            cast(zombie, data, null, 40, 800);
            zombie.playSound(ModSounds.WARN_NECRO, 2, 0.8F);
        }

        @Override
        void whileCasting(Zombie zombie, ZombieData data) {
            for (Zombie minion : Minions.mergeable(zombie)) line(zombie, minion.position().add(0, 1, 0), zombie.position().add(0, 1, 0), ParticleTypes.SOUL);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            Minions.merge(zombie, lv);
        }
    });

    /** 살인자: 15초 동안 제물이 계속 나오고, 잡을 때마다 강해진다. */
    public static final Ability BLOOD_FEAST = add(new Evolved("blood_feast", ParticleTypes.CRIMSON_SPORE) {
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
            Offerings.summon(zombie, 10);
            Offerings.hunt(zombie);
            zombie.level.playSound(null, zombie.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 4, 0.6F);
        }

        @Override
        public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
            if (!Offerings.isOffering(victim)) return;
            data.feastStacks = Math.min(MAX_STACKS, data.feastStacks + 1);
            data.feastStackUntil = zombie.level.getGameTime() + STACK_TICKS;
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
    public static final Ability REVIVAL_LIGHT = add(new Evolved("revival_light", ParticleTypes.END_ROD) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || !canCast(zombie, data)) return;
            data.corpse = Corpses.findNear(zombie);
            if (data.corpse == null) return;
            cast(zombie, data, null, 40, (int) (20 * at(lv, 30, 27, 24, 21, 18)));
            zombie.playSound(ModSounds.WARN_RESURRECT, 1.5F, 1);
        }

        @Override
        void whileCasting(Zombie zombie, ZombieData data) {
            if (data.corpse == null) return;
            for (double height = 0; height < 4; height += 0.4) {
                Vec3 place = data.corpse.place();
                ((ServerLevel) zombie.level).sendParticles(ParticleTypes.END_ROD, place.x, place.y + height, place.z, 1, 0.1, 0, 0.1, 0);
            }
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            if (data.corpse != null) Corpses.revive(zombie, data.corpse);
            data.corpse = null;
        }
    });

    /** 지휘관: 주변 좀비가 모두 한 명에게 돌진한다. */
    public static final Ability ALL_OUT_ATTACK = add(new Evolved("all_out_attack", ParticleTypes.ANGRY_VILLAGER) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (zombie.tickCount % 10 != 0 || target == null || !canCast(zombie, data) || !zombie.hasLineOfSight(target)) return;
            if (SpecialAbilities.countOthers(zombie, SpecialAbilities.commandRange(data)) < 2) return;
            cast(zombie, data, target, 30, (int) (20 * at(lv, 40, 36, 32, 28, 24)));
            zombie.playSound(ModSounds.COMMAND, 3, 1);
        }

        /** 누구를 노리는지 발밑의 원으로 알린다. */
        @Override
        void whileCasting(Zombie zombie, ZombieData data) {
            if (data.castTarget != null) ring(zombie, data.castTarget.position(), 1.5, 16, ParticleTypes.FLAME);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            if (target == null || !target.isAlive() || target.level != zombie.level) return;
            long until = zombie.level.getGameTime() + 100;
            Nearby.zombies(zombie, SpecialAbilities.commandRange(data), (other, otherData) -> {
                if (other == zombie || otherData.kind().isPassive()) return;
                other.setTarget(target);
                if (otherData.boost(Boost.RUSH, lv, until, zombie.getUUID())) ZombieStats.refresh(other, otherData);
            });
        }
    });

    /** 기마병: 유령 말들과 함께 한꺼번에 돌진한다. 달리는 동안의 움직임은 KindGoals에 있다. */
    public static final Ability GHOST_CAVALRY = add(new Evolved("ghost_cavalry", ParticleTypes.SOUL) {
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
    public static final Ability STORM_EYE = add(new Evolved("storm_eye", ParticleTypes.ELECTRIC_SPARK) {
        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
        }
    });

    /** 아프로디테: 원 안의 동물과 골렘을 한꺼번에 홀린다. */
    public static final Ability MASS_CHARM = add(new Evolved("mass_charm", ParticleTypes.HEART) {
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
            for (int delay = 0; delay < WARNING_TICKS; delay += 3) {
                TickEndQueue.add(delay, () -> ring(zombie, center, radius, (int) (radius * 8), Charm.PINK));
            }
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
        private Evolved(String id, ParticleOptions particle) {
            super(id, Tier.EVOLVED, particle);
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

    static void ring(Zombie zombie, Vec3 center, double radius, int count, ParticleOptions particle) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            ((ServerLevel) zombie.level).sendParticles(particle, center.x + Math.cos(angle) * radius, center.y + 0.15,
                    center.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    static void line(Zombie zombie, Vec3 from, Vec3 to, ParticleOptions particle) {
        Vec3 gap = to.subtract(from);
        int count = (int) Math.ceil(gap.length() / 0.7);
        for (int i = 0; i < count; i++) {
            Vec3 place = from.add(gap.scale(i / (double) count));
            ((ServerLevel) zombie.level).sendParticles(particle, place.x, place.y, place.z, 1, 0, 0, 0, 0);
        }
    }

    /** [폭풍의 눈] 1초 동안 모인 뒤 5초 동안 1초마다 안에 있는 적에게 번개가 친다. */
    static void startStorm(Zombie zombie, Vec3 center) {
        ModSounds.playAt(zombie.level, center, ModSounds.STORM_EYE, 1.5F, 1);
        for (int delay = 0; delay < CLOUD_TICKS; delay += 4) {
            boolean strikes = delay >= 20 && delay % 20 == 0;
            TickEndQueue.add(delay, () -> {
                ServerLevel level = (ServerLevel) zombie.level;
                ring(zombie, center, CLOUD_RADIUS, 16, ParticleTypes.ELECTRIC_SPARK);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 3, center.z, 8, CLOUD_RADIUS / 2, 0.2, CLOUD_RADIUS / 2, 0);
                List<LivingEntity> victims = strikes ? Nearby.foes(zombie, center, CLOUD_RADIUS) : List.of();
                if (!victims.isEmpty()) Shots.showLightning(victims.get(0));
                for (LivingEntity victim : victims) Sides.strike(zombie, victim, 4);
            });
        }
    }
}
