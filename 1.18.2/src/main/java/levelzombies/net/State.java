package levelzombies.net;

import levelzombies.ability.Boost;
import levelzombies.data.ZombieData;

import java.util.EnumSet;
import java.util.Set;

/** 몸을 감싸는 빛으로 보여 주는 상태 */
public enum State {
    /** 광포화, 최후의 발악, 남은 쌍둥이, 피의 축제, 복수 명령, 총공격 명령 */
    RAGE,
    SHIELD,
    /** [과치유]로 쌓인 보호막 */
    OVERHEAL,
    /** [하데스의 힘]으로 쓰러져 있는 동안은 다치지 않는다. */
    INVULNERABLE,
    FLYING;

    public static Set<State> of(ZombieData data) {
        Set<State> states = EnumSet.noneOf(State.class);
        boolean[] raging = {data.isRaging() || data.lastStand || data.twinRage() || data.feastStacks > 0};
        data.forEachBoost((boost, lv) -> raging[0] |= boost == Boost.FURY || boost == Boost.RUSH);
        if (raging[0]) states.add(RAGE);
        if (data.barrier() > 0) states.add(data.overhealed ? OVERHEAL : SHIELD);
        if (data.fallenUntil() > 0) states.add(INVULNERABLE);
        if (data.flying) states.add(FLYING);
        return states;
    }

    static int toBits(Set<State> states) {
        return states.stream().mapToInt(state -> 1 << state.ordinal()).sum();
    }

    static Set<State> fromBits(int bits) {
        Set<State> states = EnumSet.noneOf(State.class);
        for (State state : values()) if ((bits & 1 << state.ordinal()) != 0) states.add(state);
        return states;
    }
}
