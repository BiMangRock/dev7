package levelzombies.mob;

import net.minecraft.world.phys.Vec3;

/** 자라는 뱀이 보여 주는 장면. 순서가 번호로 전해진다. */
public enum SnakeCue {
    /** 허물을 벗고 자랐다. */
    GROW,
    /** 쓰러진 동료의 힘이 넘어온다. */
    BOND,
    /** 독니가 떨어진다. places는 떨어질 자리 */
    FANGS,
    /** 바위를 물고 겨눈다. */
    ROCK,
    /** 바위가 날아가 갈라져 떨어진다. places는 떨어질 자리 */
    ROCKS,
    /** 땅속으로 들어가 흙이 솟으며 쫓아간다. */
    DIG,
    /** 발밑이 갈라졌다가 솟구친다. places는 튀어나오는 자리와 들어가는 자리 */
    BURST,
    /** 꼬리가 쓸고 지나간다. */
    SWEEP,
    /** 표시가 뜨고 종유석이 떨어져 쪼개진다. */
    STALACTITE,
    /** 소용돌이처럼 좁혀 온다. */
    COIL;

    /** 종유석: 표시가 뜨고 떨어질 때까지(초) */
    public static final double WARN = 1.1;
    /** 독니가 입을 떠날 때까지와 떨어질 때까지(초) */
    public static final double FANG_OUT = 0.47;
    public static final double FANG_LAND = 1.19;
    /** 바위: 표시가 뜬 뒤 던질 때까지와 떨어질 때까지(초) */
    public static final double ROCK_OUT = 0.85;
    public static final double ROCK_LAND = 1.7;

    /** 꼬리 쓸기 동작이 도안의 몇 초부터 시작하는지 */
    public static final double SWEEP_FROM = 1.1;

    /** 도안의 그 시각에 몸이 돌아간 각도. 반대로 비틀었다가 한 바퀴 돈다. */
    public static double sweep(double at) {
        if (at < 1) return 0;
        if (at < 1.72) return -52 * smooth((at - 1) / 0.66);
        return -52 + 412 * smooth((at - 1.72) / 1.35);
    }

    private static double smooth(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    // ---- 휘감는 길. 0.1초마다 가운데에서 떨어진 자리 ----

    private static final double[][] SPIRAL = {
            {1.10, 2.36}, {0.88, 2.48}, {0.66, 2.58}, {0.65, 2.58}, {0.65, 2.58}, {0.66, 2.58}, {0.88, 2.48}, {1.14, 2.33},
            {1.32, 2.21}, {1.59, 1.96}, {1.91, 1.56}, {2.17, 0.98}, {2.27, 0.23}, {2.08, -0.61}, {1.50, -1.37}, {0.54, -1.79},
            {-0.55, -1.58}, {-1.28, -0.67}, {-1.06, 0.50}, {0.07, 0.84}, {0.54, -0.23}, {-0.53, -0.30}, {0.10, 0.58}
    };

    public static Vec3 spiral(double at) {
        double k = Math.max(0, Math.min(SPIRAL.length - 1.001, at * 10));
        double[] a = SPIRAL[(int) k];
        double[] b = SPIRAL[(int) k + 1];
        double part = k - (int) k;
        return new Vec3(a[0] + (b[0] - a[0]) * part, 0, a[1] + (b[1] - a[1]) * part);
    }

    /** 소용돌이의 가운데는 상대를 천천히만 따라간다. */
    static Vec3 drift(Vec3 centre, Vec3 toward) {
        Vec3 way = toward.subtract(centre);
        Vec3 flat = way.multiply(1, 0, 1);
        if (flat.length() > 0.07) flat = flat.normalize().scale(0.07);
        return centre.add(flat.x, way.y * 0.3, flat.z);
    }

    // ---- 땅속으로 들어가는 길 ----

    /** 몸 가운데에서 머리를 박는 구멍까지 */
    public static final double HOLE = 4.5;
    /** 몸이 빨려 들어가는 빠르기(블록/틱) */
    public static final double DIVE = 0.95;

    // ---- 솟구치는 길. 서버와 화면이 같은 길을 쓴다 ----

    private static final double CHORD = 10.6;
    private static final double DEEP = -1.94;
    private static final double TOP = 7.03;
    /** 땅을 뚫는 자리가 포물선의 어디인지 */
    private static final double CROSS = 0.5 - Math.sqrt(0.25 + DEEP / (4 * TOP));
    /** 튀어나온 자리에서 다시 들어가는 자리까지 */
    public static final double SPAN = CHORD * (1 - 2 * CROSS);
    /** 들어간 뒤 땅 위로 다시 나올 때까지 */
    private static final double RETURN = 5;
    /** 튀어나온 자리에서 다 나와 땅에 엎드리는 자리까지 */
    public static final double WHOLE = SPAN + RETURN + 2;
    /** 앞으로 나아가는 빠르기(블록/틱) */
    public static final double RUSH = 0.6;
    /** 몸 가운데에서 머리까지 */
    public static final double FRONT = 5;

    /**
     * 솟구치는 길 위의 자리.
     *
     * @param along 튀어나오는 자리에서 앞으로 간 거리. 그 앞이면 음수
     */
    public static Vec3 leap(Vec3 from, float yaw, double along) {
        double u = CROSS + along / CHORD;
        double y;
        if (u < 0 || along > SPAN && u > 1) y = DEEP;
        else y = DEEP + TOP * 4 * u * (1 - u);
        if (along > SPAN) {
            double k = Math.min(1, (along - SPAN) / RETURN);
            double deep = -Math.sin(k * Math.PI) * -DEEP * 0.9;
            y = k >= 1 ? 0 : deep;
        }
        return from.add(Vec3.directionFromRotation(0, yaw).scale(along)).add(0, y, 0);
    }
}
