package levelzombies.data;

import levelzombies.ability.Ability;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.Random;
import java.util.Set;

/** 좀비의 종류. 모두 게임의 좀비이고 무기, 행동, 뽑는 능력만 다르다. */
public enum Kind {
    NORMAL(0, 0),
    TRIDENT(20, 17),
    STORM_TRIDENT(10, 8),
    HORSEMAN(15, 13, "leaper", "flying", "digger", "blink");

    /** 3등급 이상 중 특수한 종류가 나올 확률 % */
    private static final int SPECIAL_CHANCE = 40;

    /** 특수한 종류끼리의 비율 % (3등급, 4등급 이상) */
    private final int weight3;
    private final int weight4;
    /** 이 종류가 뽑지 않는 능력 */
    private final Set<String> excluded;

    Kind(int weight3, int weight4, String... excluded) {
        this.weight3 = weight3;
        this.weight4 = weight4;
        this.excluded = Set.of(excluded);
    }

    public boolean allows(Ability ability) {
        return !excluded.contains(ability.id);
    }

    public boolean throwsTridents() {
        return this == TRIDENT || this == STORM_TRIDENT;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public TranslatableComponent displayName() {
        return new TranslatableComponent("levelzombies.kind." + id());
    }

    public static Kind roll(int grade, Random random) {
        if (grade < 3 || random.nextInt(100) >= SPECIAL_CHANCE) return NORMAL;
        int roll = random.nextInt(100);
        for (Kind kind : values()) {
            roll -= grade == 3 ? kind.weight3 : kind.weight4;
            if (roll < 0) return kind;
        }
        return NORMAL;
    }

    public static Kind byId(String id) {
        for (Kind kind : values()) if (kind.id().equals(id)) return kind;
        return NORMAL;
    }
}
