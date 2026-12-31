package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import levelzombies.growth.TickEndQueue;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import levelzombies.net.Scene;
import levelzombies.net.Stage;

/** 능력 목록. 새 능력은 여기에 등록하면 뽑기에 들어간다. */
public final class Abilities {
    private static final Map<String, Ability> ALL = new LinkedHashMap<>();

    // ---- 기본 ----

    /** 레벨 상한이 없다. */
    public static final Ability MAX_HEALTH = add(new Ability("max_health", Tier.BASIC, Integer.MAX_VALUE) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.health += 5.0 * lv;
        }
    });

    public static final Ability ATTACK = add(new Ability("attack", Tier.BASIC, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.attack += lv;
        }
    });

    public static final Ability HUNTER = add(new Ability("hunter", Tier.BASIC, 5) {
        @Override
        public float killExperience(LivingEntity victim, int lv) {
            return victim.getMaxHealth() * 0.1F * lv;
        }
    });

    // ---- 하급 ----

    public static final Ability SWIFT = add(new Ability("swift", Tier.LOW, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.speedPercent += 0.1 * lv;
        }
    });

    public static final Ability TOUGH = add(new Ability("tough", Tier.LOW, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.armor += 2 * lv;
        }
    });

    public static final Ability HEAVY = add(new Ability("heavy", Tier.LOW, 5) {
        @Override
        public boolean canDraw(Zombie zombie, ZombieData data) {
            return super.canDraw(zombie, data)
                    && zombie.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 0.999;
        }

        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.knockbackResistance += 0.2 * lv;
        }
    });

    public static final Ability PERSISTENT = add(new Ability("persistent", Tier.LOW, 5) {
        @Override
        public void onSecond(Zombie zombie, ZombieData data, int lv) {
            Healing.healSelf(zombie, data, (float) at(lv, 1, 1.5, 2, 2.5, 3));
        }
    });

    public static final Ability LIGHT = add(new Ability("light", Tier.LOW, 5, "giant") {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.speedPercent += 0.1 + 0.1 * lv;
            stats.healthMultiplier *= 0.5;
        }
    });

    public static final Ability VENOM = add(new Ability("venom", Tier.LOW, 5) {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, (1 + 2 * lv) * 20), zombie);
            Stage.show(Scene.VENOM, victim);
            ModSounds.playRarely(victim, ModSounds.VENOM, 40, 0.6F, 1);
        }
    });

    public static final Ability BLAZING = add(new Ability("blazing", Tier.LOW, 5) {
        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            victim.setSecondsOnFire(2 * lv);
            Stage.show(Scene.BLAZE, victim);
        }
    });

    public static final Ability SLAM = add(new Ability("slam", Tier.LOW, 5) {
        @Override
        public void addStats(Stats stats, ZombieData data, int lv) {
            stats.knockback += lv;
        }

        @Override
        public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
            Stage.show(Scene.SLAM, victim);
            if (lv < 4) return;
            // 밀치기가 끝난 뒤에 띄워야 덮어써지지 않는다.
            TickEndQueue.add(() -> {
                double lift = 0.2 * (1 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                if (lift > 0 && victim.isAlive()) {
                    victim.push(0, lift, 0);
                    victim.hurtMarked = true;
                }
            });
        }
    });

    /** 감염 처리는 InfectionEvents에 있다. */
    public static final Ability INFECTIOUS = add(new Ability("infectious", Tier.LOW, 5) {
    });

    private Abilities() {
    }

    static Ability add(Ability ability) {
        if (ALL.put(ability.id, ability) != null) {
            throw new IllegalStateException("같은 이름의 능력이 있음: " + ability.id);
        }
        return ability;
    }

    /** 목록을 미리 불러온다. */
    public static void init() {
        MidAbilities.init();
        HighAbilities.init();
        GrimAbilities.init();
        MythicAbilities.init();
        KindAbilities.init();
        Fishing.init();
        Treasure.init();
        SpecialAbilities.init();
        EvolvedAbilities.init();
    }

    public static Collection<Ability> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    @Nullable
    public static Ability byId(String id) {
        return ALL.get(id);
    }
}
