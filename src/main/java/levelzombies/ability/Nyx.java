package levelzombies.ability;

import levelzombies.data.ZombieData;
import levelzombies.growth.ZombieStats;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Zombie;

import java.util.List;

/** [닉스의 힘] 밤에만 생기는 능력과 어두울 때 강해지는 효과 */
public final class Nyx {
    private static final int MAX_EXTRA = 8;

    private Nyx() {
    }

    /** 닉스가 없어져도 밤 능력을 치워야 하므로 모든 좀비에 대해 부른다. */
    public static void onSecond(Zombie zombie, ZombieData data) {
        int lv = data.level(MythicAbilities.NYX);
        if (lv == 0 && data.night().isEmpty() && !data.dark) return;
        boolean changed = lv > 0 && zombie.level.isNight() ? fill(zombie, data, lv) : clear(zombie, data);
        boolean dark = lv > 0 && zombie.level.getMaxLocalRawBrightness(zombie.blockPosition()) <= 7;
        if (changed || dark != data.dark) {
            data.dark = dark;
            ZombieStats.refresh(zombie, data);
        }
    }

    private static boolean fill(Zombie zombie, ZombieData data, int lv) {
        boolean first = data.night().isEmpty();
        boolean changed = false;
        // 비행은 무작위 능력과 따로 센다.
        int flying = Math.max(0, lv - data.ownLevel(HighAbilities.FLYING));
        if (data.night().getOrDefault(HighAbilities.FLYING, 0) != flying) {
            data.setNight(HighAbilities.FLYING, flying);
            changed = true;
        }
        int wanted = Math.min(MAX_EXTRA, lv + data.level() / 10);
        while (extras(data) < wanted) {
            Ability ability = pick(zombie, data);
            if (ability == null) break;
            data.setNight(ability, (int) Ability.at(lv, 1, 1, 2, 2, 3));
            changed = true;
        }
        if (first && changed) {
            ((ServerLevel) zombie.level).sendParticles(ParticleTypes.PORTAL, zombie.getX(), zombie.getY(0.5), zombie.getZ(), 60, 0.4, 0.8, 0.4, 0.5);
            zombie.playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1, 0.7F);
        }
        return changed;
    }

    private static long extras(ZombieData data) {
        return data.night().keySet().stream().filter(ability -> ability != HighAbilities.FLYING).count();
    }

    private static Ability pick(Zombie zombie, ZombieData data) {
        for (int i = 0; i < 30; i++) {
            Tier tier = AbilityDraw.rollTier(data.grade(), zombie.getRandom());
            if (tier == Tier.BASIC || tier == Tier.MYTHIC) continue;
            List<Ability> pool = Abilities.all().stream().filter(ability -> ability.tier == tier && isNightly(ability)
                    && !data.night().containsKey(ability) && ability.canDraw(zombie, data)).toList();
            if (!pool.isEmpty()) return pool.get(zombie.getRandom().nextInt(pool.size()));
        }
        return null;
    }

    /** 짝과 마법부여는 낮에도 남으므로 밤 능력으로 나오지 않는다. */
    private static boolean isNightly(Ability ability) {
        return ability != HighAbilities.TWIN && ability != HighAbilities.STACKING && ability != HighAbilities.FLYING;
    }

    private static boolean clear(Zombie zombie, ZombieData data) {
        if (data.night().isEmpty()) return false;
        data.clearNight();
        Digging.stop(zombie, data);
        // 떠 있었으면 다치지 않고 천천히 내려온다.
        data.safeFallUntil = zombie.level.getGameTime() + 200;
        return true;
    }

    /** 낮에 햇빛을 받고 있는가 */
    static boolean isInSun(Zombie zombie) {
        return zombie.level.isDay() && !zombie.level.isRaining() && zombie.level.canSeeSky(zombie.blockPosition());
    }
}
