package levelzombies.dawn;

/** 화면 아래에 자막으로 나오는 대사 */
public enum Line {
    OPEN(140), HUBRIS(80), TOTEM(80), BLOOD(70), FLOCK(80), TITAN(60), GENESIS(60), DEATH(140), END(190),
    /** 유물을 깼을 때와 신도를 베었을 때 */
    DARE(80), SLAY(100), GATHER(70),
    /** 마지막 제물. NONE은 여섯을 모두 구했을 때, ALONE은 아무도 구하지 않았을 때다. */
    OFFER(100), NONE(120), ALONE(120), LAST(80),
    /** 구한 수에 따른 신의 이름 */
    DAWN_0(90), DAWN_1(90), DAWN_2(90), DAWN_3(90), DAWN_4(90), DAWN_5(90), DAWN_6(90);

    public final int ticks;

    Line(int ticks) {
        this.ticks = ticks;
    }

    static Line dawn(int saved) {
        return values()[DAWN_0.ordinal() + saved];
    }

    /** 화면 가운데에 크게 나오는 말인가 */
    public boolean isShout() {
        return this == TITAN || this == GENESIS || ordinal() >= DAWN_0.ordinal();
    }

    public String key() {
        return "levelzombies.dawn.line." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
