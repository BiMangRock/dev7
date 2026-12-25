package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/** 등급별 확률표로 능력을 뽑는다. */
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

    private AbilityDraw() {
    }

    /** atLevelUp이 false면 태어날 때의 시작 능력 */
    @Nullable
    public static Ability draw(Zombie zombie, ZombieData data, boolean atLevelUp) {
        Random random = zombie.getRandom();
        // 신화를 가장 먼저 확인하므로 어떤 종류든 신화가 나올 확률은 표와 같다.
        if (random.nextInt(100) < CHANCES[data.grade()][Tier.MYTHIC.ordinal()]) {
            Ability mythic = pick(zombie, data, Tier.MYTHIC);
            if (mythic != null) return mythic;
        }
        if (random.nextInt(100) < EXCLUSIVE_CHANCE) {
            Ability exclusive = pick(zombie, data, Tier.SPECIAL);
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
    private static Ability pick(Zombie zombie, ZombieData data, Tier tier) {
        List<Ability> pool = Abilities.all().stream().filter(ability -> ability.tier == tier && ability.canDraw(zombie, data)).toList();
        return pool.isEmpty() ? null : pool.get(zombie.getRandom().nextInt(pool.size()));
    }

    /** 표에서 신화를 뺀 나머지의 비율대로 */
    static Tier rollCommonTier(int grade, Random random) {
        int[] chances = CHANCES[grade];
        int roll = random.nextInt(100 - chances[Tier.MYTHIC.ordinal()]);
        for (int i = 0; i < Tier.MYTHIC.ordinal(); i++) {
            roll -= chances[i];
            if (roll < 0) return Tier.values()[i];
        }
        throw new IllegalStateException("확률의 합이 100이 아님: 등급 " + grade);
    }
}
