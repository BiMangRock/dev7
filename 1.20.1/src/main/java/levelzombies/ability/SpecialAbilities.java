package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;
import levelzombies.growth.Growth;
import levelzombies.growth.ZombieStats;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static levelzombies.ability.Abilities.add;

/** 특수 좀비 4종(네크로맨서, 살인자, 힐러, 지휘관)의 액티브, 패시브, 액티브 강화 */
public final class SpecialAbilities {
    private static final int MAX_RAISED = 8;
    /** [망자의 군주]를 얻으면 상한이 이만큼 늘어난다. */
    private static final int LORD_BONUS = 4;
    private static final double HEAL_SEARCH_RANGE = 16;

    // ---- 도박사 ----

    public static final Ability DICE_ROLL = add(new Dice("dice_roll"));

    // ---- 네크로맨서 ----

    public static final Ability RAISE_DEAD = add(new Active("raise_dead", Tier.CROSS, Scene.RAISE_READY, "summoner") {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || zombie.getTarget() == null || !canCast(zombie, data)) return;
            if (Minions.countOf(zombie) >= raiseLimit(data, lv) || Minions.isCrowded(zombie)) return;
            // 마법진이 뜬 자리에서 나온다.
            List<Vec3> places = new ArrayList<>();
            for (int i = Minions.countOf(zombie); i < raiseLimit(data, lv); i++) {
                Vec3 place = Motion.randomFloor(zombie, 1.5, 5);
                places.add(place == null ? zombie.position() : place);
            }
            cast(zombie, data, null, places, 40, (int) (20 * at(data.level(FAST_RAISE) + 1, 20, 18, 16, 14, 12, 10)));
            zombie.playSound(ModSounds.WARN_NECRO, 1.5F, 1);
        }

        /** 시전 중에 맞으면 끊긴다. */
        @Override
        public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
            if (data.casting != this) return;
            cancel(data);
            Stage.show(Scene.STOP, zombie);
            zombie.playSound(ModSounds.CAST_FAIL, 1, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            int count = Math.min(data.castPlaces.size(), raiseLimit(data, lv) - Minions.countOf(zombie));
            for (int i = 0; i < count && !Minions.isCrowded(zombie); i++) Minions.raise(zombie, data, data.castPlaces.get(i));
            Stage.show(Scene.RAISE, zombie, null, 0, 0, data.castPlaces);
            if (count > 0) zombie.playSound(ModSounds.RAISE_DEAD, 1.5F, 1);
        }

        @Override
        public void onDeath(Zombie zombie, int lv) {
            Minions.doomRaised(zombie);
        }
    });

    /** 대신 맞는 처리는 Minions.sacrifice에 있다. */
    public static final Ability SACRIFICE = add(new Passive("sacrifice"));
    /** 소환수가 죽었을 때의 처리는 Minions.harvest에 있다. */
    public static final Ability SOUL_HARVEST = add(new Passive("soul_harvest"));

    // ---- 살인자 ----

    public static final Ability OFFERING = add(new Active("offering", Tier.CROSS, Scene.OFFERING_READY) {
        private static final double PLAYER_RANGE = 32;
        private static final double HUNT_SPEED = 0.25;

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return !data.isMinion() && super.canDraw(zombie, data);
        }

        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || data.isMinion()) return;
            boolean hunts = Offerings.isOf(zombie.getTarget(), zombie);
            if (hunts != data.huntsOffering) {
                data.huntsOffering = hunts;
                data.dirty = true;
                ZombieStats.refresh(zombie, data);
            }
            if (data.feastUntil > 0) return;
            Offerings.hunt(zombie);
            if (!canCast(zombie, data) || !zombie.level().hasNearbyAlivePlayer(zombie.getX(), zombie.getY(), zombie.getZ(), PLAYER_RANGE)) return;
            List<Vec3> places = new ArrayList<>();
            for (int i = 0; i < at(lv, 1, 1, 2, 2, 3); i++) places.add(Offerings.findPlace(zombie));
            cast(zombie, data, null, places, 20, (int) (20 * at(lv, 25, 22, 19, 16, 13)));
            zombie.playSound(ModSounds.WARN_OFFERING, 1.2F, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            for (Vec3 place : data.castPlaces) Offerings.summon(zombie, place, at(lv, 10, 12, 14, 17, 20));
            Stage.show(Scene.OFFERING, zombie, null, 0, 0, data.castPlaces);
            zombie.playSound(ModSounds.OFFERING, 1.5F, 1);
            Offerings.hunt(zombie);
        }

        /** 달아나는 제물에게는 뛰어간다. */
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            if (data.huntsOffering) stats.speedPercent += HUNT_SPEED;
        }
    });

    /** 필요한 경험치는 ZombieData.experienceToNext에서 줄인다. */
    public static final Ability KILLING_INSTINCT = add(new Passive("killing_instinct"));

    public static final Ability BLOOD_SCENT = add(new Passive("blood_scent") {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 5 != 0) return;
            LivingEntity target = zombie.getTarget();
            boolean smells = target != null && target.isAlive() && target.getHealth() <= target.getMaxHealth() * 0.5F;
            if (smells == data.smellsBlood) return;
            data.smellsBlood = smells;
            data.dirty = true;
            if (smells) {
                Stage.show(Scene.SCENT, zombie, target, 0, 0, List.of());
                ModSounds.playRarely(zombie, ModSounds.SCENT, 200, 0.8F, 1);
            }
            ZombieStats.refresh(zombie, data);
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            if (!data.smellsBlood) return;
            stats.speedPercent += 0.05 * lv;
            stats.attackPercent += 0.05 + 0.05 * lv;
        }
    });

    // ---- 힐러 ----

    /** 멀리 있는 환자에게 다가가는 일은 SpecialGoals에 있다. */
    public static final Ability HEAL = add(new Active("heal", Tier.CROSS, Scene.HEAL_READY) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 5 != 0) return;
            data.patient = null;
            if (!canCast(zombie, data) || zombie.level().getGameTime() < data.fleeUntil) return;
            double reach = healReach(data);
            // 직접 싸우는 좀비는 환자를 찾아 전투를 떠나지 않는다.
            Zombie patient = findPatient(zombie, data, data.kind().isPassive() ? HEAL_SEARCH_RANGE : reach);
            if (patient == null) return;
            if (patient != zombie && zombie.distanceTo(patient) > reach) {
                data.patient = patient;
                return;
            }
            double interval = 20 * at(data.level(FAST_HEAL) + 1, 10, 8.5, 7, 5.5, 4, 3);
            int mass = data.level(MASS_HEAL);
            if (mass > 0) interval *= 1.6 - 0.1 * mass;
            cast(zombie, data, patient, 40, (int) interval);
            zombie.playSound(ModSounds.WARN_HEAL, 0.8F, 1);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            // 시전하는 동안 너무 멀어졌으면 빗나간다.
            if (!(target instanceof Zombie patient) || !patient.isAlive() || zombie.distanceTo(patient) > healReach(data) + 4) return;
            int mass = data.level(MASS_HEAL);
            float[] amount = {2 + 2 * lv};
            if (mass > 0) amount[0] *= 0.4F + 0.1F * mass;
            float[] experience = {0};
            patient.playSound(ModSounds.HEAL, 0.8F, 1);
            Stage.show(Scene.HEAL, zombie, patient, 0, mass > 0 ? 2 + mass : 0, List.of());
            Nearby.zombies(patient, mass > 0 ? 2 + mass : 0.1, (other, otherData) -> {
                if (mass == 0 && other != patient) return;
                experience[0] += Healing.healOther(zombie, data, other, otherData, amount[0]);
                int purify = data.level(PURIFY);
                if (purify > 0) Purify.cleanse(other, otherData, purify);
                Stage.show(Scene.HEALED, other);
            });
            Growth.addExperience(zombie, data, experience[0]);
        }
    });

    /** 넘친 치유를 보호막으로 바꾸는 일은 Healing.healOther에 있다. */
    public static final Ability OVERHEAL = add(new Passive("overheal"));
    public static final Ability SHARING = add(new Passive("sharing"));

    public static final Ability LAST_PRAYER = add(new Passive("last_prayer") {
        @Override
        public void onDeath(Zombie zombie, int lv) {
            Stage.show(Scene.PRAYER, zombie, 0, 5 + lv);
            zombie.playSound(ModSounds.PRAYER, 1.2F, 1);
            Nearby.zombies(zombie, 5 + lv, (other, data) -> {
                if (other == zombie || data.decoy() > 0) return;
                other.heal(other.getMaxHealth() * data.healthScale() * (0.1F + 0.05F * lv));
                Stage.show(Scene.HEALED, other);
            });
        }
    });

    // ---- 지휘관 ----

    public static final Ability BANNER = add(new Active("banner", Tier.CROSS, Scene.RALLY_READY) {
        @Override
        public void onTick(Zombie zombie, ZombieData data, int lv) {
            if (zombie.tickCount % 10 != 0 || !canCast(zombie, data) || countOthers(zombie, commandRange(data)) == 0) return;
            cast(zombie, data, null, 20, 200);
            zombie.playSound(ModSounds.WARN_RALLY, 1.5F, 1);
        }

        @Override
        double reach(ZombieData data) {
            return commandRange(data);
        }

        @Override
        void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv) {
            boostOthers(zombie, commandRange(data), Boost.BANNER, lv, 240);
            Stage.show(Scene.RALLY, zombie, 0, commandRange(data));
            zombie.playSound(ModSounds.RALLY, 2, 1);
        }
    });

    public static final Ability ESCORT = add(new Passive("escort") {
        @Override
        public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
            return 1 - 0.02F * lv * Math.min(5, countOthers(zombie, 8));
        }
    });

    public static final Ability AVENGE_ORDER = add(new Passive("avenge_order") {
        @Override
        public void onDeath(Zombie zombie, int lv) {
            boostOthers(zombie, 5 + lv, Boost.FURY, lv, 200);
            Stage.show(Scene.REVENGE, zombie, 0, 5 + lv);
            zombie.playSound(ModSounds.AVENGE, 1.5F, 1);
        }
    });

    // ---- 액티브 강화 ----

    public static final Ability HEAL_RANGE = add(upgrade("heal_range", HEAL, 1));
    public static final Ability FAST_HEAL = add(upgrade("fast_heal", HEAL, 1));
    public static final Ability MASS_HEAL = add(upgrade("mass_heal", HEAL, 3));
    public static final Ability PURIFY = add(upgrade("purify", HEAL, 5));

    public static final Ability FAST_RAISE = add(upgrade("fast_raise", RAISE_DEAD, 1));
    public static final Ability HARD_BONE = add(new MinionUpgrade("hard_bone"));
    public static final Ability SHARP_CLAW = add(new MinionUpgrade("sharp_claw"));

    public static final Ability COMMAND_RANGE = add(upgrade("command_range", BANNER, 1));
    public static final Ability BATTLE_CRY = add(new Upgrade("battle_cry", BANNER, 1) {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            LivingEntity target = zombie.getTarget();
            if (target == null || !zombie.hasLineOfSight(target) || !data.useCooldown(this, zombie.level().getGameTime(), 300)) return;
            boostOthers(zombie, commandRange(data), Boost.CRY, lv, 100);
            zombie.playSound(ModSounds.BATTLE_CRY, 2, 1);
        }
    });
    /** 피해 감소는 AbilityEvents.guard에서 수호자와 비교해 높은 쪽만 적용한다. */
    public static final Ability IRON_FORMATION = add(new Upgrade("iron_formation", BANNER, 1) {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            double range = commandRange(data);
            if (countOthers(zombie, range) < 3) return;
            Nearby.zombies(zombie, range, (other, otherData) -> {
                if (other != zombie) otherData.nextFormation = Math.max(otherData.nextFormation, lv);
            });
        }
    });

    private SpecialAbilities() {
    }

    static void init() {
    }

    /** 매 틱 시전을 이어 간다. */
    public static void tickCast(Zombie zombie, ZombieData data) {
        Active.onTick(zombie, data);
    }

    /** 태어날 때 모두 1레벨로 가지는 액티브와 패시브 */
    public static Ability[] innate(Kind kind) {
        return switch (kind) {
            case NECROMANCER -> new Ability[]{RAISE_DEAD, SACRIFICE, SOUL_HARVEST};
            case KILLER -> new Ability[]{OFFERING, KILLING_INSTINCT, BLOOD_SCENT};
            case HEALER -> new Ability[]{HEAL, OVERHEAL, SHARING, LAST_PRAYER};
            case COMMANDER -> new Ability[]{BANNER, ESCORT, AVENGE_ORDER};
            case GAMBLER -> new Ability[]{DICE_ROLL};
            case HORSEMAN -> new Ability[]{KindAbilities.PRECISE_SHOT, KindAbilities.RAPID_VOLLEY};
            case FISHER -> new Ability[]{Fishing.FISHING};
            case TREASURE -> new Ability[]{Treasure.TREASURE};
            default -> new Ability[0];
        };
    }

    /** 함께 있을 수 있는 소환수의 수. 네크로맨서로 태어나면 등급과 레벨에 따라 더 많다. */
    static int raiseLimit(ZombieData data, int lv) {
        return raiseLimit(data.kind(), data.grade(), data.level(), lv, data.level(EvolvedAbilities.DEAD_LORD) > 0);
    }

    /** 한 번에 거느리는 소환수의 수 */
    public static int raiseLimit(Kind kind, int grade, int level, int lv, boolean lord) {
        int bonus = kind == Kind.NECROMANCER ? Math.max(0, grade - 2) + level / 3 : 0;
        return Math.min(MAX_RAISED, lv + bonus) + (lord ? LORD_BONUS : 0);
    }

    private static double healReach(ZombieData data) {
        return 3 + 2 * data.level(HEAL_RANGE);
    }

    /** 체력이 절반 이하면 자신, 아니면 체력 비율이 가장 낮은 좀비 */
    @Nullable
    private static Zombie findPatient(Zombie healer, ZombieData healerData, double range) {
        if (healer.getHealth() <= healer.getMaxHealth() * 0.5F) return healer;
        Zombie[] best = {null, null};
        float[] lowest = {1, Float.MAX_VALUE};
        int overheal = healerData.level(OVERHEAL);
        Nearby.zombies(healer, range, (zombie, data) -> {
            if (data.decoy() > 0) return;
            float ratio = zombie.getHealth() / zombie.getMaxHealth();
            if (ratio < lowest[0]) {
                lowest[0] = ratio;
                best[0] = zombie;
            }
            // 다친 좀비가 없으면 보호막이 가장 덜 찬 좀비
            float shield = data.barrier() / Healing.overhealLimit(zombie, data, Math.max(1, overheal));
            if (overheal > 0 && shield < 0.99F && shield < lowest[1]) {
                lowest[1] = shield;
                best[1] = zombie;
            }
        });
        return best[0] != null ? best[0] : best[1];
    }

    static double commandRange(ZombieData data) {
        return 10 + 2 * data.level(COMMAND_RANGE);
    }

    static int countOthers(Zombie center, double range) {
        int[] count = {0};
        Nearby.zombies(center, range, (zombie, data) -> {
            if (zombie != center && data.decoy() == 0) count[0]++;
        });
        return count[0];
    }

    private static void boostOthers(Zombie giver, double range, Boost boost, int lv, int ticks) {
        long until = giver.level().getGameTime() + ticks;
        Nearby.zombies(giver, range, (zombie, data) -> {
            if (zombie == giver || !data.boost(boost, lv, until, giver.getUUID())) return;
            ZombieStats.refresh(zombie, data);
            Stage.show(Scene.RALLIED, zombie);
            ModSounds.playRarely(zombie, ModSounds.RALLIED, 40, 0.6F, 0.9F + 0.2F * zombie.getRandom().nextFloat());
        });
    }

    private static Ability upgrade(String id, Ability active, int minLevel) {
        return new Upgrade(id, active, minLevel);
    }

    private static class Passive extends Ability {
        private Passive(String id) {
            super(id, Tier.CROSS, 5);
        }

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.kind().isSpecial() && super.canDraw(zombie, data);
        }
    }

    /** 그 액티브를 가진 좀비만 뽑는다. */
    private static class Upgrade extends Ability {
        private final Ability active;
        /** 뽑히기 시작하는 좀비 레벨 */
        private final int minLevel;

        private Upgrade(String id, Ability active, int minLevel) {
            super(id, Tier.SPECIAL, 5);
            this.active = active;
            this.minLevel = minLevel;
        }

        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return data.ownLevel(active) > 0 && data.level() >= minLevel && super.canDraw(zombie, data);
        }
    }

    /** 살아 있는 소환수에게도 바로 적용된다. */
    private static class MinionUpgrade extends Upgrade {
        private MinionUpgrade(String id) {
            super(id, RAISE_DEAD, 1);
        }

        @Override
        public void onGain(Zombie zombie, ZombieData data, int lv) {
            Minions.strengthenRaised(zombie, data);
        }
    }
}
