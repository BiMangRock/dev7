package levelzombies.ability;

/** 능력 단계. 순서가 높을수록 드물다. */
public enum Tier {
    BASIC, LOW, MID, HIGH, MYTHIC,
    /** 정해진 종류의 좀비만 뽑는 능력 */
    SPECIAL,
    /** 특수 좀비 4종의 액티브와 패시브. 레벨업할 때만 뽑는다. */
    CROSS,
    /** 상위 스킬. 기본 스킬을 충분히 키우면 얻는다. */
    EVOLVED
}
