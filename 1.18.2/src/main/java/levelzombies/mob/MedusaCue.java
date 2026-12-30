package levelzombies.mob;

import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 하드 메두사와 돌 병사의 장면. 순서가 번호로 전해진다. 시각은 모두 도안의 초이고 서버와 화면이 함께 쓴다. */
public enum MedusaCue {
    /** 시선을 준비한다. 눈을 감고 속일 때도 똑같이 보인다. */
    GAZE_READY,
    /** 시선이 뻗어 나간다. */
    GAZE,
    /** 허물이 찢어지고 새 모습이 나온다. seconds는 벗은 모습의 번호 */
    SLOUGH,
    /** 가짜 둘이 갈라져 나온다. */
    SPLIT,
    /** 그림자로 녹아든다. */
    SINK,
    /** 그림자에서 솟는다. */
    EMERGE,
    /** 등 뒤를 노리는 눈이 상대의 그림자에서 열린다. target은 상대 */
    SHADOW_EYES,
    /** 가짜가 흩어진다. */
    VANISH,
    /** 눈에 빛을 모은다. */
    CHARGE,
    /** 광선이 땅을 훑는다. places는 훑는 가운데, seconds는 도는 쪽(1이나 -1) */
    BEAM,
    /** 알이 날아가 놓인다. places는 놓일 자리 */
    EGGS,
    /** 입에서 독이 솟는다. */
    SPIT,
    /** 거품이 오르고 송곳니가 떨어져 웅덩이가 된다. places는 그 자리 */
    POOLS,
    /** 머리 뱀이 하나로 꼬여 땅으로 들어간다. */
    BRAID,
    /** 흙이 들썩이며 다가온다. places는 솟을 자리 */
    TUNNEL,
    /** 거대 뱀이 솟는다. 앞이 상대 쪽이다. */
    GIANT_RISE,
    /** 거대 뱀이 내리꽂힌다. places는 꽂힐 자리 */
    GIANT_STRIKE,
    /** 땅을 내리쳐 금이 기둥 자리로 뻗는다. places는 그 자리 */
    CRACKS,
    /** 금빛이 기둥으로 흘러간다. places는 기둥 자리 */
    CALL,
    /** 몸이 무너져 금빛이 기둥으로 스민다. places의 첫째가 되살아날 기둥이다. */
    CRUMBLE,
    /** 기둥이 터지며 되살아난다. */
    REVIVED,
    /** 돌아갈 기둥이 없어 가루가 도로 달라붙는다. */
    DENIED,
    /** 막아 낸 불꽃. target은 막은 사람 */
    PARRY,
    /** 돌기둥이 깨진다. */
    PILLAR_BREAK,
    /** 뱀 알이 깨진다. */
    EGG_BREAK,
    /** 뱀 알이 깨어난다. */
    EGG_HATCH;

    // ---- 허물 벗기 ----
    /** 찢어질 때 */
    public static final double TEAR = 2.4;
    /** 빈 허물이 다 부서질 때까지 */
    public static final double HUSK_LASTS = 7.6;

    // ---- 그림자 걸음 ----
    public static final int STEP_GONE = 23, STEP_AIM = 40, STEP_MOVE = 48, STEP_UP = 58, STEP_HIT = 69, STEP_TICKS = 78;

    // ---- 눈빛 광선 ----
    public static final double BEAM_FROM = 1.08, BEAM_TURNS = 2.05, BEAM_TO = 3.15;
    /** 훑는 너비의 절반 (블록) */
    private static final double SWEEP = 4.6;

    /** 광선을 쏘기 시작한 지 seconds초에 땅에 닿는 자리. front는 메두사에서 상대 쪽 */
    public static Vec3 beamSpot(Vec3 center, Vec3 front, int side, double seconds) {
        double at = Math.max(BEAM_FROM, Math.min(BEAM_TO, seconds)), along, deep;
        if (at < BEAM_TURNS) {
            along = -1 + 2 * (at - BEAM_FROM) / (BEAM_TURNS - BEAM_FROM);
            deep = 0.6 * Math.sin((at - BEAM_FROM) * 3);
        } else {
            along = 1 - 2 * (at - BEAM_TURNS) / (BEAM_TO - BEAM_TURNS);
            deep = -0.4 + 0.8 * Math.sin((at - BEAM_TURNS) * 2.6);
        }
        return center.add(new Vec3(-front.z, 0, front.x).scale(along * side * SWEEP)).subtract(front.scale(deep));
    }

    // ---- 뱀 알과 독니 비 ----
    public static final int EGG_FLIGHT = 12;
    /** 송곳니가 떨어지기 전에 거품이 오르는 시간과 웅덩이가 남는 시간 */
    public static final double POOL_WARN = 1.4, POOL_LASTS = 6;
    public static final double POOL_LATER = 0.16;
    public static final double[] POOL_WIDE = {1.06, 0.94, 1, 0.88, 0.94};

    // ---- 거대 뱀 ----
    public static final int GIANT_DIG = 30, GIANT_UP = 64, GIANT_AIM = 81, GIANT_HIT = 94, GIANT_GONE = 146;

    // ---- 부활 ----
    public static final int REVIVE_MOVE = 40, REVIVE_OUT = 62, REVIVE_TICKS = 92;

    public void show(Entity source) {
        Stage.show(Scene.MEDUSA, source, 0, ordinal());
    }

    public void show(Entity source, double seconds, List<Vec3> places) {
        Stage.show(Scene.MEDUSA, source, null, seconds, ordinal(), places);
    }

    public void show(Entity source, @Nullable LivingEntity target) {
        Stage.show(Scene.MEDUSA, source, target, 0, ordinal(), List.of());
    }

    /** from에서 벌어지고 toward 쪽이 앞이다. */
    public void showFrom(Entity source, Vec3 from, Vec3 toward, double seconds, List<Vec3> places) {
        Stage.showFrom(Scene.MEDUSA, source, from, toward, seconds, ordinal(), places);
    }
}
