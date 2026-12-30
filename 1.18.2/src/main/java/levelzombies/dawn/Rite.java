package levelzombies.dawn;

import net.minecraft.world.damagesource.DamageSource;

/** 교주가 하는 일 하나. 끝날 때까지 다른 일을 하지 않는다. */
abstract class Rite {
    final DawnPriest boss;
    private final int length;

    Rite(DawnPriest boss, double seconds) {
        this.boss = boss;
        this.length = ticks(seconds);
    }

    static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    /** seconds가 되는 바로 그 틱인가 */
    static boolean at(int age, double seconds) {
        return age == ticks(seconds);
    }

    static boolean between(int age, double from, double to) {
        return age >= ticks(from) && age < ticks(to);
    }

    /** age는 0부터 센다. */
    abstract void tick(int age);

    boolean isOver(int age) {
        return age >= length;
    }

    /** 끝나거나 끊겼을 때 뒷정리를 한다. */
    void end() {
    }

    /** 이 공격을 막는가. 막는 김에 벌을 내리기도 한다. */
    boolean guards(DamageSource source) {
        return false;
    }

    /** 막지 못하고 맞았다. */
    void struck(DamageSource source) {
    }

    /** 신도가 사라진 자리의 빛기둥이 함께 솟아도 되는가 */
    boolean letsGeysers() {
        return true;
    }

    /** 받는 피해에 곱하는 수 */
    float weakness() {
        return 1;
    }
}
