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

    private AbilityDraw() {
    }

    @Nullable
    public static Ability draw(Zombie zombie, ZombieData data) {
        Random random = zombie.getRandom();
        // 뽑힌 단계에 남은 능력이 없으면 한 단계 아래에서 뽑는다.
        for (int tier = rollTier(data.grade(), random).ordinal(); tier >= 0; tier--) {
            Tier wanted = Tier.values()[tier];
            List<Ability> pool = Abilities.all().stream()
                    .filter(ability -> ability.tier == wanted && ability.canDraw(zombie, data))
                    .toList();
            if (!pool.isEmpty()) return pool.get(random.nextInt(pool.size()));
        }
        return null;
    }

    static Tier rollTier(int grade, Random random) {
        int roll = random.nextInt(100);
        int[] chances = CHANCES[grade];
        for (int i = 0; i < chances.length; i++) {
            roll -= chances[i];
            if (roll < 0) return Tier.values()[i];
        }
        throw new IllegalStateException("확률의 합이 100이 아님: 등급 " + grade);
    }
}
