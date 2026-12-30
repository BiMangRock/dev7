package levelzombies.data;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.ability.Ability;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.Locale;
import net.minecraft.util.RandomSource;
import java.util.Set;

/** 좀비의 종류. 모두 게임의 좀비이고 무기, 행동, 뽑는 능력만 다르다. */
public enum Kind {
    NORMAL(0, 0),
    TRIDENT(20, 17),
    STORM_TRIDENT(10, 8),
    HORSEMAN(15, 13, "leaper", "flying", "digger", "blink"),
    HEALER(20, 17, Kind.HARMLESS),
    KILLER(20, 17),
    NECROMANCER(15, 13, Kind.HARMLESS, "twin"),
    COMMANDER(0, 15, Kind.HARMLESS, "twin");

    /** 직접 때리지 않는 종류가 뽑지 않는 능력. 순서 때문에 문자열 하나로 둔다. */
    private static final String HARMLESS = "attack,hunter,venom,blazing,slam,infectious,berserk,vampiric,frost,cursed,wrecker,"
            + "last_stand,gluttony,soul_siphon,offering,blood_scent,magnet_pull,zeus,poseidon,midas,aphrodite,apollo";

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
        this.excluded = Set.of(String.join(",", excluded).split(","));
    }

    public boolean allows(Ability ability) {
        return !excluded.contains(ability.id);
    }

    /** 서로의 액티브와 패시브를 뽑을 수 있는 4종 */
    public boolean isSpecial() {
        return this == KILLER || isPassive();
    }

    /** 나올 수 있는 가장 낮은 등급 */
    public int minGrade() {
        return this == NORMAL ? 0 : weight3 > 0 ? 3 : 4;
    }

    /** 직접 때리지 않는가 */
    public boolean isPassive() {
        return this == HEALER || this == NECROMANCER || this == COMMANDER;
    }

    /** 늘 들고 있는 것. null이면 등급에 맞는 검을 든다. */
    @Nullable
    public Item weapon() {
        return switch (this) {
            case TRIDENT, STORM_TRIDENT -> Items.TRIDENT;
            case HORSEMAN -> Items.BOW;
            case HEALER -> Items.GOLDEN_APPLE;
            case NECROMANCER -> Items.BONE;
            case COMMANDER -> Items.RED_BANNER;
            default -> null;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent displayName() {
        return Component.translatable("levelzombies.kind." + id());
    }

    public static Kind roll(int grade, RandomSource random) {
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
