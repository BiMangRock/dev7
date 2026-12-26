package levelzombies.mob;

/** 자라는 뱀이 하는 동작. 시각은 틱이고, 화면에서 같은 시각으로 자세를 만든다. */
public enum SnakeMove {
    NONE(0, 0, false),
    /** 멈춰 있는 상대를 제자리에서 문다. */
    BITE(40, 0, true),
    /** 달아나는 상대를 달리면서 문다. */
    CHASE_BITE(33, 0, false),
    /** 독사: 몸을 낮췄다가 갈 자리를 앞질러 덮친다. */
    POUNCE(37, 12, true),
    /** 코브라: 둘레를 돌며 좁혀 와서 감는다. */
    COIL(98, 42, true),
    /** 코브라: 미끄러지며 독니를 세 번 뿌린다. */
    SPRAY(74, 0, false),
    /** 거대 뱀: 몸을 비틀었다가 한 바퀴 돌며 꼬리로 쓴다. */
    SWEEP(48, 0, true),
    /** 거대 뱀: 바위를 뜯어 던진다. */
    THROW(74, 0, true),
    /** 거대 뱀: 땅속으로 들어가 쫓아간다. */
    DIG(70, 14, true),
    /** 거대 뱀: 발밑에서 바로 튀어나온다. */
    BURST(58, 14, true),
    /** 거대 뱀: 뒤로 물러났다가, 숨은 상대를 막은 벽을 머리로 들이받아 부순다. */
    RAM(52, 27, true);

    public final int ticks;
    /** 준비가 끝나는 때 */
    public final int ready;
    /** 이 동작을 하는 동안 스스로 걷지 않는가 */
    final boolean still;

    SnakeMove(int ticks, int ready, boolean still) {
        this.ticks = ticks;
        this.ready = ready;
        this.still = still;
    }
}
