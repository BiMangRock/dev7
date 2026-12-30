package levelzombies.bounty;

/** 수배 등급. 레벨이 오르면 저절로 올라간다. */
public enum Rank {
    NONE(0, 0, 0xFFFFFF),
    /** 현상수배: 이름이 금색이 되고 가까운 사람에게 알린다. */
    WANTED(10, 5, 0xFFD23E),
    /** 흉악범: 붉은 기운이 돌고 온 서버에 전단이 뿌려진다. */
    OUTLAW(15, 10, 0xFF8A3A),
    /** 재앙: 하늘로 붉은 기둥이 솟는다. */
    DISASTER(20, 20, 0xFF4038),
    /** 전설: 왕관과 체력바, 음악이 생긴다. */
    LEGEND(25, 30, 0xF9E08A);

    public final int level;
    /** 처음 걸리는 정수의 수 */
    public final int base;
    public final int color;

    Rank(int level, int base, int color) {
        this.level = level;
        this.base = base;
        this.color = color;
    }

    public static Rank of(int level) {
        Rank found = NONE;
        for (Rank rank : values()) if (level >= rank.level) found = rank;
        return found;
    }

    public String key() {
        return "levelzombies.bounty.rank." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
