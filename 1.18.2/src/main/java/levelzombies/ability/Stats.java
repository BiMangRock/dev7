package levelzombies.ability;

/** 능력들이 더한 수치를 모으는 곳. 합계 상한은 ZombieStats에서 적용한다. */
public class Stats {
    /** 공격력에 더하는 값 */
    public double attack;
    /** 공격력 비율. 0.2 = +20% */
    public double attackPercent;
    /** 이동 속도 비율 */
    public double speedPercent;
    public double armor;
    public double knockbackResistance;
    /** 때릴 때 밀치는 힘. 마법부여 "밀치기" 단계와 같다. */
    public double knockback;
    /** 처음 체력에 곱하는 비율 */
    public double healthPercent;
    /** 고정으로 더하는 체력 */
    public double health;
    /** 마지막에 곱하는 체력 배수 */
    public double healthMultiplier = 1;
    /** 다른 배수를 곱하지 않고 그대로 더하는 체력 */
    public double copiedHealth;
    /** 보이는 크기와 맞는 범위의 배수 */
    public double bodyScale = 1;
}
