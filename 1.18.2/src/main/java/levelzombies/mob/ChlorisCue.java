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
    BLAZE,
    /** 재로 무너진 몸, 갈라지는 땅, 다시 열리는 새싹 */
    REBIRTH,
    /** 각성: 가시가 박힐 자리와 박히는 순간 */
    QUILL,
    /** 마른 꽃송이가 떨어질 자리의 그림자와 떨어지는 순간 */
    BLOSSOM,
    /** 채찍이 가른 골 */
    FURROW,
    /** 불씨가 터진다. */
    EMBER_BURST,
    /** 감싸는 잎이 일어나고 닫히는 땅과 하늘 */
    LEAVES,
    /** 앞을 가리는 재를 분다. */
    ASH_BREATH,
    /** 시든 꽃이 돋는다. */
    DEAD_BLOOM,
    /** 시든 꽃이 뿌리로 이어져 벌어진다. 바닥에 폭발할 범위가 퍼진다. */
    OPENING,
    /** 다 벌어진 꽃이 터지며 꽃잎이 휘날린다. */
    BLAST,
    /** 시든 꽃이 부서진다. */
    BROKEN,
    /** 하얀 꽃가루가 재를 씻어 낸다. */
    CLEARED,
    /** 재 버섯의 재 구름과 검은 웅덩이 */
    ASH_CLOUD,
    ASH_PUDDLE,
    /** 해바라기가 띄운 검은 해가 클로리스에게 간다. */
    ECLIPSE,
    /** 가시 비행: 도는 몸의 날개 끝에서 끌리는 꼬리와 꽃잎 */
    FLIGHT,
    /** 가시 비행의 울타리가 닫혔다. places는 가시가 있는 자리 */
    RINGED,
    /** 연속 돌진: 몸을 감싼 꽃잎 창 */
    RUSH,
    /** 지쳐서 쉬는 동안의 별과 금빛 꽃 */
    REST,
    /** 검은 하늘 꽃 밑의 위험한 땅과 내려오는 빛 */
    GLOOM,
    /** 환각 무도회의 바닥과 도는 리본 */
    HALL,
    /** 가짜가 나비로 흩어진다. */
    MOTHS,
    /** 각성: 맞기 직전에 나비로 흩어져 옮겨 간다. places[0]은 옮겨 갈 자리 */
    SHIFT,
    /** 각성: 나비 악몽의 꿈속 꽃밭. places[0]은 클로리스가 있던 자리 */
    DREAM,
    /** 꿈속에서 나비 떼가 휩쓸 줄. places는 줄마다 처음과 끝의 자리 */
    DREAM_ROWS,
    /** 꿈속의 안전한 줄 */
    DREAM_PATHS,
    /** 꿈이 유리처럼 깨진다. */
    AWAKEN,
    /** 각성한 클로리스가 쓰러져 나비로 흩어지고 꽃밭이 돌아온다. */
    LAST,
    /** 이지의 뿌리박힌 식물: 흙을 밀고 자란다. */
    SPROUT,
    /** 스킬을 예고하는 몸짓과, 스킬 */
    PLANT_WARN,
    PLANT_ACT,
    /** 말라서 바스러진다. */
    CRUMBLE,
    /** 부서져 꽃잎으로 흩어진다. */
    PLUCKED,
    /** 화가 나서 눈이 붉어지는 순간 */
    ANGER,
    /** 떨다가 “살인자!!!”를 외치며 땅과 하늘이 터진다. */
    MURDER,
    /** 광폭화: 내리꽂을 자리와 내리꽂은 자리. DIVE의 places[0]은 떨어질 자리 */
    DIVE,
    DIVED,
    /** 심은 꽃이 뿌리내린다. */
    PLANTED,
    /** 뿌리내리기 전에 뽑혔다. */
    UPROOTED,
    /** 꽃밭이 번지며 광폭화가 풀린다. places는 심은 꽃의 자리 */
    CALMED;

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
    /** 드레스를 다 두르기까지의 초와 치맛단의 꽃 수. 꽃은 1초에 한 송이씩 진다. */
    public static final float GOWN_WEAR = 1.4F;
    public static final int GOWN_BUDS = 8;
    /** 땅이 갈라지고 첫 기둥이 솟기까지 */
    public static final int PILLAR_AT = 6;

    /** 가시 비행에서 도는 동안 (틱) */
    public static final int CIRCLE_FROM = 18;
    public static final int CIRCLE_TO = CIRCLE_FROM + 120;
    /** 연속 돌진 한 번에 걸리는 틱, 그중 겨누는 틱 */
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

    /** 각성의 때 (틱): 몸이 나비로 흩어지고, 하늘에 모인 나비가 떨어지기 시작하고, 뭉쳐서 각성한다. */
    public static final int ASHES = 26;
    public static final int HUSK_OPEN = 72;
    public static final int REBORN = 86;
    /** 나비 이동 (틱): 자리를 옮기고, 다시 나타나고, 빈틈이 끝난다. */
    public static final int SHIFT_MOVE = 20;
    public static final int SHIFT_BACK = 26;
    static final int SHIFT_OPEN = 20;
    /** 나비 악몽 (틱): 꿈이 덮치기까지, 줄이 보이고 휩쓸기까지, 휩쓰는 동안, 다음 줄까지 */
    public static final int DREAM_AT = 30;
    public static final int ROW_WARN = 23;
    public static final int ROW_SWEEP = 17;
    static final int ROW_EVERY = 46;
    /** 회복하는 동안의 초. 1초에 1%씩 회복한다. */
    public static final int DREAM_SECONDS = 15;
    /** 쓰러질 때의 초: 몸이 흩어지기 시작하고, 꽃밭이 돌아오고, 마지막 나비가 내려앉는다. */
    public static final double LAST_FALL = 1.5;
    public static final double LAST_DAY = 3.6;
    public static final double LAST_SIT = 6.6;
    /** 고개를 숙이고 떨다가 외치는 때, 내리꽂기 시작하는 때, 심은 꽃이 뿌리내리는 때 (틱) */
    public static final int ROAR_AT = 61;
    public static final int DIVE_AT = 16;
    public static final int ROOTED = 60;
    /** 채찍이 땅을 휩쓸기 시작하는 때와 휩쓰는 동안 */
    public static final int SCOURGE_AT = 14;
    static final int SCOURGE_TICKS = 8;
    /** 불씨 질주에서 옮겨 다니는 횟수, 한 번에 걸리는 틱, 그중 움직이는 틱 */
    static final int DARTS = 5;
    public static final int DART_LEG = 24;
    public static final int DART_MOVE = 11;
    /** 감싸는 잎: 일어나고, 닫히고, 삼키는 동안 (틱)과 반지름 (블록) */
    public static final int LEAF_RISE = 40;
    static final int LEAF_CLOSE = 180;
    static final int LEAF_CLOSE_ALONE = 260;
    public static final int LEAF_SWALLOW = 24;
    public static final double LEAF_RANGE = 6;
    /** 시든 만개: 재를 불고, 뿌리를 잇기 시작하고, 다 이어지고, 벌어지는 동안 (틱) */
    public static final int BREATH_AT = 22;
    public static final int ROOTS_AT = 40;
    public static final int ROOT_TICKS = 30;
    static final int BLOOM_OPEN = 160;
    static final int BLOOM_OPEN_ALONE = 240;
    /** 터지기 전에 부푸는 동안과 폭발 사이의 틱, 폭발의 반지름 (블록) */
    public static final int SWELL_TICKS = 32;
    static final int BLAST_GAP = 3;
    public static final double BLAST_RANGE = 4;

    /** 휩쓸기 시작한 뒤 그 틱에 채찍이 향하는 각도. 0은 앞, 오른쪽이 +다. */
    static double scourgeAngle(int step) {
        return 100 - 20.0 * step;
    }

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

    /** 두른 지 seconds초 뒤에 져 있는 치맛단의 꽃 수 */
    public static int gownSpent(double seconds) {
        return Mth.clamp((int) seconds, 0, GOWN_BUDS);
    }

    /** 드레스를 두르고 돈 라디안과 떠오른 높이 (모델의 픽셀) */
    public static double twirlTurn(double seconds) {
        return 6.5 * ease(0.12, 1.1, seconds) - 0.22 * ease(0, 0.16, seconds) * (1 - ease(0.16, 0.4, seconds)) - 0.217 * ease(0.95, 1.35, seconds);
    }

    public static double twirlRise(double seconds) {
        return 11 * Math.sin(Math.PI * ease(0.12, 1.15, seconds));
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

    void showAt(Entity source, Vec3 place, List<Vec3> places) {
        Stage.showFrom(Scene.CHLORIS, source, place, places.isEmpty() ? place : places.get(0), 0, ordinal(), places);
    }

    void showFrom(Entity source, List<Vec3> places) {
        Stage.showFrom(Scene.CHLORIS, source, source.position(), places.get(places.size() - 1), 0, ordinal(), places);
    }
}
