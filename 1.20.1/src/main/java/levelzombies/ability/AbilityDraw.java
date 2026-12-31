package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import java.util.function.Supplier;

/** 등급별 확률표로 능력을 뽑는다. 레벨업할 때는 셋을 뽑아 가장 어울리는 하나를 고른다. */
public final class AbilityDraw {
    /** [등급][단계] %. 단계는 기본, 하급, 중급, 상급, 신화 순서 */
    private static final int[][] CHANCES = {
            {45, 40, 13, 2, 0},
            {40, 38, 17, 5, 0},
            {33, 36, 23, 8, 0},
            {25, 32, 27, 13, 3},
            {18, 25, 31, 19, 7},
            {10, 18, 32, 27, 13},
    };
    /** 전용 강화를 뽑을 수 있는 좀비가 그쪽에서 뽑을 확률 % */
    private static final int EXCLUSIVE_CHANCE = 40;
    /** 특수 좀비가 레벨업할 때 액티브와 패시브를 뽑을 확률 % */
    private static final int CROSS_CHANCE = 10;
    private static final int CANDIDATES = 3;
    /** 상위 스킬로 이어지는 기본 스킬이 후보 한 자리를 차지할 확률 % */
    private static final int BASE_SKILL_CHANCE = 45;

    private AbilityDraw() {
    }

    /** atLevelUp이 false면 태어날 때의 시작 능력. 이때는 고르지 않고 하나만 뽑는다. */
    @Nullable
    public static Ability draw(Zombie zombie, ZombieData data, boolean atLevelUp) {
        if (atLevelUp) {
            Ability evolved = Evolutions.ready(data);
            if (evolved != null) return evolved;
        }
        // 신화인지는 고르기 전에 한 번만 정한다. 셋 중에 고르더라도 신화가 나올 확률은 표와 같다.
        if (zombie.getRandom().nextInt(100) < CHANCES[data.grade()][Tier.MYTHIC.ordinal()]) {
            Ability mythic = select(zombie, data, atLevelUp, true, () -> pick(zombie, data, Tier.MYTHIC));
            if (mythic != null) return mythic;
        }
        return select(zombie, data, atLevelUp, false, () -> drawCommon(zombie, data, atLevelUp));
    }

    @Nullable
    private static Ability select(Zombie zombie, ZombieData data, boolean atLevelUp, boolean mythic, Supplier<Ability> source) {
        if (!atLevelUp) return source.get();
        List<Ability> candidates = new ArrayList<>();
        // 상위 스킬로 이어지는 기본 스킬은 보통 뽑기로는 거의 안 나오므로 따로 후보에 넣는다. 늘 넣으면 그것만 고르게 된다.
        Ability growing = zombie.getRandom().nextInt(100) < BASE_SKILL_CHANCE ? Evolutions.growing(data) : null;
        if (growing != null && growing.tier == Tier.MYTHIC == mythic && growing.canDraw(zombie, data)) candidates.add(growing);
        for (int tries = 0; tries < CANDIDATES * 4 && candidates.size() < CANDIDATES; tries++) {
            Ability ability = source.get();
            if (ability != null && !candidates.contains(ability)) candidates.add(ability);
        }
        return candidates.isEmpty() ? null : Evolutions.choose(zombie, data, candidates);
    }

    @Nullable
    private static Ability drawCommon(Zombie zombie, ZombieData data, boolean atLevelUp) {
        RandomSource random = zombie.getRandom();
        if (random.nextInt(100) < EXCLUSIVE_CHANCE) {
            Ability exclusive = pick(zombie, data, Tier.SPECIAL, Tier.EVOLVED);
            if (exclusive != null) return exclusive;
        }
        if (atLevelUp && random.nextInt(100) < CROSS_CHANCE) {
            Ability cross = pick(zombie, data, Tier.CROSS);
            if (cross != null) return cross;
        }
        // 뽑힌 단계에 남은 능력이 없으면 한 단계 아래에서 뽑는다.
        for (int tier = rollCommonTier(data.grade(), random).ordinal(); tier >= 0; tier--) {
            Ability ability = pick(zombie, data, Tier.values()[tier]);
            if (ability != null) return ability;
        }
        return null;
    }

    @Nullable
    private static Ability pick(Zombie zombie, ZombieData data, Tier... tiers) {
        List<Tier> wanted = List.of(tiers);
        List<Ability> pool = Abilities.all().stream().filter(ability -> wanted.contains(ability.tier) && ability.canDraw(zombie, data)).toList();
        return pool.isEmpty() ? null : pool.get(zombie.getRandom().nextInt(pool.size()));
    }

    /** 정해진 단계에서 하나. 그 단계에 뽑을 것이 없으면 한 단계씩 아래에서 뽑는다. taken은 함께 얻는 것이라서 겹치거나 부딪치지 않게 뺀다. */
    @Nullable
    static Ability drawFrom(Zombie zombie, ZombieData data, Tier most, List<Ability> taken) {
        for (int tier = most.ordinal(); tier >= 0; tier--) {
            Tier now = Tier.values()[tier];
            List<Ability> pool = Abilities.all().stream().filter(ability -> ability.tier == now && !taken.contains(ability)
                    && taken.stream().noneMatch(ability::clashes) && ability.canDraw(zombie, data)).toList();
            if (!pool.isEmpty()) return pool.get(zombie.getRandom().nextInt(pool.size()));
        }
        return null;
    }

    /** 표에서 신화를 뺀 나머지의 비율대로 */
    static Tier rollCommonTier(int grade, RandomSource random) {
        int[] chances = CHANCES[grade];
        int roll = random.nextInt(100 - chances[Tier.MYTHIC.ordinal()]);
        for (int i = 0; i < Tier.MYTHIC.ordinal(); i++) {
            roll -= chances[i];
            if (roll < 0) return Tier.values()[i];
        }
        throw new IllegalStateException("확률의 합이 100이 아님: 등급 " + grade);
    }
}
