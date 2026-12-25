package levelzombies.dawn;

/** 화면 아래에 자막으로 나오는 대사 */
public enum Line {
    OPEN(140), HUBRIS(80), TOTEM(80), BLOOD(70), FLOCK(80), TITAN(60), GENESIS(60), DEATH(140), END(190);

    public final int ticks;

    Line(int ticks) {
        this.ticks = ticks;
    }

    public String key() {
        return "levelzombies.dawn.line." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
