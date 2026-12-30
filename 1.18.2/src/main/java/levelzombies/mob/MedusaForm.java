package levelzombies.mob;

/** 하드 메두사의 세 모습. 체력이 줄면 허물을 벗고 다음 모습이 된다. */
public enum MedusaForm {
    /** 속임수를 쓴다. */
    OBSIDIAN("a", 12, 0.7F, 3, 0.85F),
    /** 독과 뱀을 쓴다. */
    EMERALD("b", 24, 0.4F, 8, 0.62F, 0.54F, 0.46F),
    /** 돌기둥과 돌 병사를 쓴다. */
    MARBLE("c", 12, 0, 3, 0.3F, 0.1F);

    /** 대리석은 여기서 한 번 돌기둥으로 되살아난다. */
    static final float REVIVE_AT = 0.2F;

    /** 모델과 그림 이름의 끝 글자 */
    public final String key;
    /** 머리에 붙은 뱀의 수 */
    public final int heads;
    /** 체력이 이만큼 남으면 허물을 벗는다. */
    final float until;
    /** 한 번에 떨어지는 뱀의 수와, 떨어지는 때의 남은 체력 */
    final int falls;
    private final float[] shedAt;

    MedusaForm(String key, int heads, float until, int falls, float... shedAt) {
        this.key = key;
        this.heads = heads;
        this.until = until;
        this.falls = falls;
        this.shedAt = shedAt;
    }

    int allHair() {
        return (1 << heads) - 1;
    }

    public MedusaForm next() {
        return this == OBSIDIAN ? EMERALD : MARBLE;
    }

    /** 남은 체력이 left일 때까지 뱀을 떨어뜨려야 하는 횟수 */
    int shedsDue(float left) {
        int count = 0;
        for (float at : shedAt) if (left <= at + 0.0001F) count++;
        return count;
    }

    int sheds() {
        return shedAt.length;
    }

    static MedusaForm of(float left) {
        return left > OBSIDIAN.until ? OBSIDIAN : left > EMERALD.until ? EMERALD : MARBLE;
    }

    static MedusaForm named(String name) {
        for (MedusaForm form : values()) if (form.name().equals(name)) return form;
        return OBSIDIAN;
    }
}
