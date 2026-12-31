package levelzombies.nemesis;

import levelzombies.ability.Ability;
import levelzombies.data.Kind;
import levelzombies.data.ZombieData;

import java.util.Locale;

/** 숙적이 어떤 좀비였는지에 따라 달라지는 깃발. 꾸미기만 한다. */
public enum FlagStyle {
    NORMAL, FIRE, VENOM, FROST, ABSORB, TRIDENT, NECRO, HORSE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** 깃대 옆으로 날리는 깃발인가 */
    public boolean isSideways() {
        return this == TRIDENT || this == HORSE;
    }

    public static FlagStyle at(int index) {
        return values()[Math.floorMod(index, values().length)];
    }

    /** 특수 좀비면 그 종류, 아니면 몸의 모습을 정한 가장 먼저 얻은 능력 */
    static FlagStyle of(ZombieData data) {
        if (data.kind() == Kind.TRIDENT || data.kind() == Kind.STORM_TRIDENT) return TRIDENT;
        if (data.kind() == Kind.NECROMANCER) return NECRO;
        if (data.kind() == Kind.HORSEMAN) return HORSE;
        for (Ability ability : data.abilities().keySet()) {
            switch (ability.id) {
                case "blazing" -> {
                    return FIRE;
                }
                case "venom" -> {
                    return VENOM;
                }
                case "frost" -> {
                    return FROST;
                }
                case "absorption" -> {
                    return ABSORB;
                }
                default -> { }
            }
        }
        return NORMAL;
    }
}
