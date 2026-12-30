package levelzombies.lord;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Locale;
import net.minecraft.util.RandomSource;

/** 합쳐지는 장면. 모이기 시작할 때 셋 가운데 하나가 똑같은 확률로 정해지고, 모두에게 같은 것이 보인다. 걸리는 시간과 규칙은 셋이 같다. */
public enum Rise {
    /** 시체 더미: 서로 밟고 기어올라 굳은 더미를 뚫고 나온다. */
    HEAP,
    /** 무덤에서 끌려가기: 뼈 손이 하나씩 땅속으로 끌고 가고, 가운데에서 기어 나온다. */
    GRAVE,
    /** 뼈와 살의 폭풍: 회오리에 뜯긴 조각이 뼈대부터 다시 붙는다. */
    STORM;

    /** 모이는 시간 */
    public static final int GATHER_TICKS = 60;
    /** 일어서는 동안 제자리에서 상대만 노려보는 시간 */
    public static final int STAND_TICKS = 30;
    /** 뼈 손이 처음 움켜쥐는 때와 마지막으로 움켜쥐는 때까지 (초) */
    private static final double FIRST_GRAB = 0.45;
    private static final double GRABS = 1.35;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    static Rise byId(String id) {
        for (Rise rise : values()) if (rise.id().equals(id)) return rise;
        return null;
    }

    public static Rise pick(RandomSource random) {
        return values()[random.nextInt(values().length)];
    }

    /** 전체 count마리 가운데 index번째가 뼈 손에 붙잡히는 때 (모이기 시작한 뒤의 초) */
    public static double grabbedAt(int index, int count) {
        return FIRST_GRAB + GRABS * (count > 1 ? index / (count - 1.0) : 0);
    }

    /** 붙잡힌 자리에 멈춰 있는가. 몸은 땅속으로 끌려가는 것처럼 보여도 그 자리에서 계속 때릴 수 있다. */
    boolean holds(int index, int count, int age) {
        return this == GRAVE && age / 20.0 >= grabbedAt(index, count);
    }

    static float yawTo(Vec3 gap) {
        return (float) (Mth.atan2(gap.z, gap.x) * Mth.RAD_TO_DEG) - 90;
    }
}
