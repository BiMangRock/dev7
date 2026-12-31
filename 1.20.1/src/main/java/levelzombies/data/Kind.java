package levelzombies.data;

import levelzombies.ability.Ability;
import levelzombies.myth.MythConfig;
import net.minecraft.network.chat.MutableComponent;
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
    TRIDENT(17, 15),
    STORM_TRIDENT(9, 7),
    HORSEMAN(13, 11, "leaper", "flying", "digger", "blink"),
    HEALER(17, 15, Kind.HARMLESS),
    KILLER(17, 15),
    NECROMANCER(13, 11, Kind.HARMLESS, "twin"),
    COMMANDER(0, 13, Kind.HARMLESS, "twin"),
    /** 싸우는 동안 주사위를 굴려 능력을 얻는다. */
    GAMBLER(14, 13),
    /** 낚싯대로 끌어온다. 배에 삼키는 능력과 빼앗은 무기가 같은 자리를 쓴다. */
    FISHER(12, 12, "magnet_pull", "absorption", "leaper", "flying", "digger", "blink"),
    /** 싸우지 않고 도망만 다닌다. 늘어나거나 숨거나 되살아나면 보물이 너무 많아지거나 잡을 수 없다. */
    TREASURE(4, 4, Kind.HARMLESS, "twin", "splitting", "summoner", "absorption", "invisible", "stealth", "digger", "flying", "blink", "explosive",
            "commander", "giant", "terror", "thorns", "cruelty", "leaper", "trident_revenge", "hades", "aion", "nyx", "chronos", "titan",
            "copy", "domain", "doom", "seal");

    /** 직접 때리지 않는 종류가 뽑지 않는 능력. 순서 때문에 문자열 하나로 둔다. */
    private static final String HARMLESS = "attack,hunter,venom,blazing,slam,infectious,berserk,vampiric,frost,cursed,wrecker,"
            + "last_stand,gluttony,soul_siphon,offering,blood_scent,magnet_pull,zeus,poseidon,midas,aphrodite,apollo";


    /** 특수한 종류끼리의 비율 (3등급, 4등급 이상) */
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

    /** 다른 좀비와 함께 싸우는가. 도망만 다니는 좀비는 소환수, 붉은 달의 무리, 망자의 군주에 끼지 않는다. */
    public Kind inCrew() {
        return this == TREASURE ? NORMAL : this;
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
            case FISHER -> Items.FISHING_ROD;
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
        if (grade < 3 || random.nextDouble() * 100 >= MythConfig.SPECIAL_CHANCE.get()) return NORMAL;
        int all = 0;
        for (Kind kind : values()) all += grade == 3 ? kind.weight3 : kind.weight4;
        int roll = random.nextInt(all);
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
