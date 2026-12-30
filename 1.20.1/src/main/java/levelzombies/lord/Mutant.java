package levelzombies.lord;

import java.util.Locale;

/** 합체가 잘못되면 나오는 돌연변이 */
public enum Mutant {
    NONE,
    /** 절반 세기의 둘로 갈라진다. */
    MIRROR,
    /** 천장에 거꾸로 붙어 다닌다. */
    FLIPPED,
    /** 맞을수록 커지고 빨라지다가 터진다. */
    RAMPAGE,
    /** 부품과 눈만 보인다. */
    GHOST,
    /** 부품이 엉뚱한 곳에 붙고 아무 스킬이나 쓴다. */
    JUMBLED;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Mutant byId(String id) {
        for (Mutant mutant : values()) if (mutant.id().equals(id)) return mutant;
        return NONE;
    }
}
