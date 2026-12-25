package levelzombies.dawn;

/** 교주와 빛의 거신의 몸짓. 이름은 모델의 동작 이름과 같다. */
public enum Gesture {
    IDLE(true), GLIDE(true),
    /** 종 앞에서 계율을 선언한다. */
    JUDGE(false), JUDGING(true),
    SPEARS(false), FLING(true),
    /** 천칭을 누른다. */
    PRESS(false), PRESSING(true),
    POINT(false), POINTING(true),
    PRAY(true), BLESS(false), BLESSING(true), GENESIS(true),
    /** 힘이 다해 주저앉는다. 크게 다친다. */
    TIRED(true),
    HURT(false), FALLEN(true), UNMASK(false), COCOON(true),
    /** 여섯 날개로 크게 한 번 친다. */
    BEAT(false);

    public final String clip = name().toLowerCase(java.util.Locale.ROOT);
    public final boolean loops;

    Gesture(boolean loops) {
        this.loops = loops;
    }

    /** 한 번뿐인 몸짓이 끝난 자세 그대로 이어지는 몸짓 */
    public Gesture held() {
        return switch (this) {
            case JUDGE -> JUDGING;
            case SPEARS -> FLING;
            case PRESS -> PRESSING;
            case POINT -> POINTING;
            case BLESS -> BLESSING;
            case UNMASK, BEAT -> GENESIS;
            case HURT -> TIRED;
            default -> this;
        };
    }
}
