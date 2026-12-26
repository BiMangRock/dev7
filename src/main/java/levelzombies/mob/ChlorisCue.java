package levelzombies.mob;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** 클로리스가 보여 주는 장면. 순서가 번호로 전해진다. */
public enum ChlorisCue {
    /** 꽃잎 베기의 바람과 흩날리는 꽃잎 */
    CUT,
    /** 땅이 갈라지고 꽃이 솟는다. places는 꽃이 솟는 자리 */
    SLAM,
    /** 꽃봉오리 방어막과 바닥에 차오르는 범위 */
    GUARD,
    /** 꽃봉오리가 확 핀다. */
    BURST,
    /** 두 색 씨앗이 떨어질 자리의 표시와 솟는 흙. 자리는 씨앗이 떨어지는 곳 */
    LANDING,
    /** 꽃이 활짝 열린다. */
    OPENED,
    /** 꽃잎으로 흩어지거나 꽃잎에서 나타난다. */
    SCATTER,
    /** 수박이 터져 조각이 날아간다. */
    MELON,
    /** 하드: 뿌리가 사방으로 퍼진다. places는 꽃이나 가시가 솟는 자리 */
    RING,
    /** 하드: 꽃잎 드레스를 두르고 있는 동안의 꽃잎 */
    GOWN,
    /** 하드: 드레스가 한 바퀴 돌며 꽃잎을 뿌린다. */
    TWIRL,
    /** 날아온 것이 치맛자락을 타고 돈다. places[0]은 날아온 자리 */
    CATCH,
    /** 걷는 식물: 수박의 부풀기, 넝쿨이 감는 자리, 헛친 자리, 독 홀씨, 날아가는 하트, 햇빛 기둥 */
    FUSE,
    COIL,
    SNAP,
    SPORES,
    HEART,
    SUNLIGHT,
    /** 홀린 상대를 도는 하트 */
    CHARMED,
    /** 뿌리 기둥이 솟을 자리. places의 순서대로 한 틱씩 늦게 솟는다. */
    PILLARS,
    /** 시든 클로리스: 달려들 줄. places는 줄을 따라 있는 땅 */
    LINE,
    /** 작은 가시가 떨어져 솟고, 조금 뒤 그 자리가 다시 갈라지며 큰 가시가 자란다. */
    PRICKLE,
    /** 뿌리 감옥이 솟을 자리 */
    CAGE,
    /** 검은 하늘 꽃에서 떨어지는 독 방울과 가시 */
    VENOM,
    SPIKE,
    /** 식물에서 흘러드는 생명력 */
    LEECH,
    /** 세 가지 가루의 소용돌이. places는 환각, 불씨, 간질의 가운데 */
    GUST,
    /** 뿌리로 땅을 긁는 불꽃과 불타며 달리는 몸 */
    SCRATCH,
    /** 불타는 길의 한 자리 */
    BLAZE;

    /** 꽃잎 베기가 닿는 때 (틱) */
    static final int[] CUT_AT = {15, 27, 50};
    /** 뿌리가 땅을 찍는 때와 첫 꽃이 솟는 때, 다음 꽃까지의 사이 (틱) */
    static final int SLAM_AT = 23;
    static final int ERUPT_AT = SLAM_AT + 24;
    public static final int ERUPT_GAP = 2;

    /** 사방으로 퍼지는 뿌리의 줄 수와 줄마다의 꽃, 바깥 꽃이 늦게 솟는 사이 (틱) */
    public static final int RING_LINES = 8;
    public static final int RING_ROWS = 4;
    public static final int RING_GAP = 4;
    public static final int RING_AT = 9;
    /** 튕긴 것이 치맛자락을 타고 돌다가 날아가는 때 (틱) */
    public static final int RIDE = 8;
    public static final int TWIRL_TICKS = 34;
    /** 땅이 갈라지고 첫 기둥이 솟기까지 */
    public static final int PILLAR_AT = 6;

    /** 가시 비행에서 도는 동안 (틱) */
    public static final int CIRCLE_FROM = 18;
    public static final int CIRCLE_TO = CIRCLE_FROM + 120;
    /** 연속 돌진의 횟수, 한 번에 걸리는 틱, 그중 겨누는 틱 */
    public static final int CHARGES = 3;
    public static final int CHARGE_LEG = 29;
    public static final int CHARGE_AIM = 14;
    static final int DANCE_GAP = 11;
    static final int GLOOM_AT = 12;
    static final int LEECH_AT = 14;
    /** 불타는 돌진에서 달리기 시작하는 때 */
    public static final int BURN_AT = 18;
    /** 포자 돌풍이 퍼지기 시작하는 때와 다 퍼지기까지, 그 범위 (블록) */
    public static final int GUST_AT = 14;
    public static final int GUST_TICKS = 60;
    public static final double GUST_RANGE = 7;

    /** 퍼지기 시작한 뒤 가루가 닿은 거리 (블록) */
    public static double gustReach(double seconds) {
        return 0.8 + (GUST_RANGE - 0.8) * Mth.clamp(seconds * 20 / GUST_TICKS, 0, 1);
    }

    /** 씨앗 순간이동의 때 (틱): 던지고, 몸이 흩어지고, 씨앗이 떨어지고, 줄기가 다 자라고, 꽃이 열리고, 땅에 내려선다. */
    public static final int THROWN = 16;
    public static final int GONE = THROWN + 8;
    public static final int LANDED = THROWN + 24;
    public static final int GROWN = LANDED + 36;
    public static final int OPEN = GROWN + 20;
    static final int LOWERED = OPEN + 32;
    /** 줄기의 높이와 꽃이 열릴 때 밀쳐 내는 범위 */
    public static final double STALK_HEIGHT = 3;
    public static final double OPEN_RANGE = 2;

    /** {꽃잎 베기를 시작한 뒤의 초, 큰 꽃잎이 향하는 각도}. 0은 앞, 오른쪽이 +다. */
    private static final double[][] BLADE = {{0, 80}, {0.62, 122}, {0.84, -92}, {1.22, -120}, {1.44, 92}, {1.95, 128}, {2.35, 142}, {2.78, -236}, {3.3, -250}, {9, -250}};

    public static double bladeAngle(double seconds) {
        int i = 0;
        while (i < BLADE.length - 2 && seconds > BLADE[i + 1][0]) i++;
        return Mth.lerp(ease(BLADE[i][0], BLADE[i + 1][0], seconds), BLADE[i][1], BLADE[i + 1][1]);
    }

    /** 큰 꽃잎이 돋아났다 지는 크기. 마지막 회전에서 더 크다. */
    public static double bladeSize(double seconds) {
        return (0.78 + 0.2 * ease(2, 2.4, seconds)) * ease(0.1, 0.5, seconds) * (1 - ease(2.9, 3.25, seconds));
    }

    public static double ease(double from, double to, double now) {
        double part = Mth.clamp((now - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** 씨앗을 던진 순간부터 센 초 */
    public static double secondsOf(int tick) {
        return (tick - THROWN) / 20.0;
    }

    public void show(Entity source) {
        Stage.show(Scene.CHLORIS, source, 0, ordinal());
    }

    public void showAt(Entity source, Vec3 place) {
        Stage.showAt(Scene.CHLORIS, source, place, 0, ordinal());
    }

    void showFrom(Entity source, List<Vec3> places) {
        Stage.showFrom(Scene.CHLORIS, source, source.position(), places.get(places.size() - 1), 0, ordinal(), places);
    }
}
