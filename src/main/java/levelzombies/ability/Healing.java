package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

/** 회복과 방어막. 숫자는 모두 화면에 보이는 체력 기준이다. */
public final class Healing {
    private static final int BARRIER_TICKS = 200;

    private Healing() {
    }

    /** 스스로 하는 회복. 남는 양은 [방어막]이 있으면 방어막이 된다. */
    public static void healSelf(Zombie zombie, ZombieData data, float amount) {
        float missing = (zombie.getMaxHealth() - zombie.getHealth()) * data.healthScale();
        if (missing > 0) zombie.heal(Math.min(amount, missing));

        int lv = data.level(MidAbilities.BARRIER);
        float left = amount - Math.max(0, missing);
        if (lv == 0 || left <= 0) return;
        float limit = zombie.getMaxHealth() * data.healthScale() * (0.05F + 0.05F * lv);
        data.setBarrier(Math.min(limit, data.barrier() + left), zombie.level.getGameTime() + BARRIER_TICKS);
    }

    /** 방어막이 먼저 막고 남은 피해를 돌려준다. */
    static float absorb(ZombieData data, float damage) {
        if (data.barrier() <= 0) return damage;
        float blocked = Math.min(damage, data.barrier());
        data.setBarrier(data.barrier() - blocked, data.barrierUntil());
        return damage - blocked;
    }

    public static void onSecond(Zombie zombie, ZombieData data) {
        if (data.barrier() > 0 && zombie.level.getGameTime() >= data.barrierUntil()) data.setBarrier(0, 0);
        if (data.auraHeal > 0) {
            if (zombie.getHealth() < zombie.getMaxHealth()) zombie.heal(data.auraHeal);
            data.auraHeal = 0;
        }
    }
}
