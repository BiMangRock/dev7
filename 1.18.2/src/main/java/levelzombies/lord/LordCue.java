package levelzombies.lord;

/** 스킬이 아니라 한순간에 끝나는 장면. 스킬의 번호 뒤에 이어진다. */
public enum LordCue {
    /** 합쳐져 태어남, 돌연변이로 태어남 */
    BORN, BORN_WRONG,
    /** 좀비가 떨어져 나옴, 한 단계 작아짐, 다시 붙음 */
    SHED, SHRINK, REJOIN,
    /** 모두 흩어짐, [폭주]가 터짐 */
    END, BURST,
    /** 떠오른 해골이 places의 첫 자리에서 둘째 자리로 불을 쏨 */
    SHOT;

    public int number() {
        return Skill.values().length + ordinal();
    }
}
