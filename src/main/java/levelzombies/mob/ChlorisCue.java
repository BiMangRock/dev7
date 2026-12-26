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
    MELON;

    /** 꽃잎 베기가 닿는 때 (틱) */
    static final int[] CUT_AT = {15, 27, 50};
    /** 뿌리가 땅을 찍는 때와 첫 꽃이 솟는 때, 다음 꽃까지의 사이 (틱) */
    static final int SLAM_AT = 23;
    static final int ERUPT_AT = SLAM_AT + 24;
    public static final int ERUPT_GAP = 2;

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
