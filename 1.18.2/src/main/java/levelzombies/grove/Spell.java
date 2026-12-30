package levelzombies.grove;

/** 신수와 꽃가루가 적에게 거는 것 */
public enum Spell {
    /** 사슴만 쫓는다. */
    TAUNT,
    /** 자기편을 때린다. */
    CHARM,
    /** 솜털에 매달려 떠 있다. */
    FLOAT,
    /** 잠들어 있고, 처음 맞을 때 두 배로 다친다. */
    SLEEP,
    /** 재채기할 때마다 뒤로 밀려난다. */
    SNEEZE,
    /** 셋을 센 뒤 터진다. */
    SPARK;

    /** 걸린 동안 스스로 아무것도 하지 못하는가 */
    boolean holds() {
        return this == FLOAT || this == SLEEP;
    }

    /** 걸린 동안 공격이 들어가지 않는가 */
    boolean disarms() {
        return holds() || this == CHARM || this == SNEEZE;
    }
}
