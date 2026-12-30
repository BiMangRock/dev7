package levelzombies.reward;

/** 강화 n단계의 힘. 강화할 때마다 똑같은 만큼 늘고 끝이 없다. 길이는 블록, 시간은 초 */
public final class Powers {
    public static final int EMERALDS = 32;
    /** 겹쳐 나온 유물을 부수면 나오는 여신의 조각 */
    public static final int BROKEN = 3;

    private Powers() {
    }

    /** n단계에서 한 번 더 올릴 때 드는 여신의 조각 */
    public static long cost(int n) {
        return 1 + n / 5;
    }

    /** 유물의 모습. 5강, 10강, 20강에서 바뀐다. */
    public static int look(int n) {
        return n >= 20 ? 3 : n >= 10 ? 2 : n >= 5 ? 1 : 0;
    }

    /** 피해에 곱하는 값 */
    public static double might(int n) {
        return 1 + 0.08 * n;
    }

    /** 몇 초인지를 틱으로. 아주 큰 수에서도 넘치지 않는다. */
    public static int ticks(double seconds) {
        return (int) Math.min(Integer.MAX_VALUE / 4, Math.round(seconds * 20));
    }

    /** 여명의 날개. saved는 구한 신도의 수 */
    public static final class Wings {
        private Wings() {
        }

        public static double push(int saved, int n) {
            return saved + 2 + 0.3 * n;
        }

        public static double wide(int saved, int n) {
            return 2 + 0.4 * saved + 0.2 * n;
        }

        public static double air(int n) {
            return 1 + 0.1 * n;
        }

        public static long prisms(int saved, int n) {
            return 2L * saved + 2 + n / 2;
        }
    }

    /** 여섯 촛불 */
    public static final class Candles {
        private Candles() {
        }

        public static double stay(int n) {
            return 20 + 2.0 * n;
        }

        public static double heal(int n) {
            return 1 + 0.1 * n;
        }

        public static double shield(int n) {
            return 10.0 + n;
        }

        public static int blocks(int n) {
            return 5 + n / 2;
        }

        public static double haste(int n) {
            return 0.2 + 0.02 * n;
        }

        public static double pure(int n) {
            return 3 + 0.5 * n;
        }

        public static int instead(int n) {
            return 1 + n / 5;
        }
    }

    /** 붉은 여명의 심장 */
    public static final class Heart {
        private Heart() {
        }

        public static double time(int n) {
            return 20 + 2.0 * n;
        }

        public static double floor(int n) {
            return 3 + 0.5 * n;
        }

        public static double push(int n) {
            return 5 + 0.3 * n;
        }

        /** 단두대가 떨어지는 네모의 한 변 */
        public static double rain(int n) {
            return 6 + 0.3 * n;
        }

        /** 30강부터 둘레에 꽂히는 프리즘. 10강마다 하나씩 는다. */
        public static int splits(int n) {
            return n < 30 ? 0 : 3 + n / 10;
        }
    }

    /** 금 간 제단의 검 */
    public static final class Sword {
        private Sword() {
        }

        public static double wide(int n) {
            return 6 + 0.3 * n;
        }

        /** 지금 남은 체력에서 깎는 몫 */
        public static double cut(int n) {
            return Math.min(1, 0.4 + 0.01 * n);
        }

        /** 남은 체력이 이 몫보다 적으면 즉사한다. 0이면 아직 열리지 않았다. */
        public static double execute(int n) {
            return n < 5 ? 0 : Math.min(1, (15.0 + n) / 100);
        }

        /** 레벨로 즉사하는가. 10강은 나보다 낮은 적, 그 뒤로는 강화 하나마다 한 레벨 높은 적까지 */
        public static boolean outranks(int n, int mine, int theirs) {
            return n >= 10 && (n == 10 ? theirs < mine : theirs <= (long) mine + n - 10);
        }

        /** 보스에게서 깎는 최대 체력의 몫 */
        public static double boss(int n) {
            return 0.05 + 0.002 * n;
        }
    }
}
