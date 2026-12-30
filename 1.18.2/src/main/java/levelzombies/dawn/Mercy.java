package levelzombies.dawn;

/** 구한 신도의 수(0~6)에 따라 달라지는 것들. 많이 구할수록 마지막 싸움이 누그러진다. */
final class Mercy {
    /** 단두대의 살아남는 칸 */
    static final int[] SAFE_PANES = {1, 1, 1, 2, 3, 3, 4};
    /** 둘레와 머리 위의 거울 */
    static final int[] MIRRORS = {8, 8, 7, 6, 5, 5, 4};
    static final int[] UPPER_MIRRORS = {3, 2, 2, 1, 1, 0, 0};
    /** 프리즘을 돌릴 때 출혈이 쌓이는 가장 큰 수 */
    static final int[] BLEEDING = {5, 4, 3, 2, 1, 1, 0};
    /** 실명 때 밀쳐내는 횟수 */
    static final int[] BLIND_PUSHES = {3, 3, 2, 2, 2, 1, 1};
    /** 천지개벽 때 밀쳐내는 횟수. 아무도 못 구했으면 끝없이 밀쳐낸다. */
    static final int[] GENESIS_PUSHES = {99, 4, 3, 2, 2, 1, 0};
    static final int[] GENESIS_PILLARS = {6, 6, 5, 4, 2, 1, 0};
    /** 하늘의 프리즘: 개수, 크기, 피할 시간(초) */
    static final int[] FALLING = {40, 32, 25, 18, 13, 9, 6};
    static final double[] FALLING_SIZE = {1.65, 1.45, 1.25, 1, 0.85, 0.72, 0.6};
    static final double[] FALLING_WARN = {0.9, 1.02, 1.18, 1.4, 1.65, 1.95, 2.3};
    /** 이만큼 구하면 실명의 그림자가 하나뿐이다. */
    static final int NO_TWIN = 5;
    /** 이만큼 구하면 돌려 둔 프리즘이 되돌아가지 않는다. */
    static final int PRISMS_STAY = 5;

    private Mercy() {
    }
}
