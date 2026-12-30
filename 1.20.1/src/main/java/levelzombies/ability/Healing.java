package levelzombies.ability;

import levelzombies.ModSounds;
import levelzombies.data.ZombieData;
import net.minecraft.world.entity.monster.Zombie;

/** 회복과 방어막. 숫자는 모두 화면에 보이는 체력 기준이다. */
public final class Healing {
    private static final int BARRIER_TICKS = 200;
    /** 근처 이 범위의 좀비가 이 시간 안에 때리거나 맞았으면 싸우는 중이다. */
    private static final double FIGHT_RANGE = 16;
    private static final int FIGHT_TICKS = 200;

    private Healing() {
    }

    /** 스스로 하는 회복. 남는 양은 [방어막]이 있으면 방어막이 된다. */
    public static void healSelf(Zombie zombie, ZombieData data, float amount) {
        float missing = (zombie.getMaxHealth() - zombie.getHealth()) * data.healthScale();
        if (missing > 0) zombie.heal(Math.min(amount, missing));

        int lv = data.level(MidAbilities.BARRIER);
        if (lv > 0 && addBarrier(zombie, data, amount - Math.max(0, missing), maxHealth(zombie, data) * (0.05F + 0.05F * lv)) > 0) data.overhealed = false;
    }

    /** 한도까지 더하고 실제로 늘어난 양을 돌려준다. 다른 능력으로 더 많이 쌓인 것을 줄이지는 않는다. */
    private static float addBarrier(Zombie zombie, ZombieData data, float amount, float limit) {
        float before = data.barrier();
        if (amount <= 0 || before >= limit) return 0;
        long until = Math.max(data.barrierUntil(), zombie.level().getGameTime() + BARRIER_TICKS);
        data.setBarrier(Math.min(limit, before + amount), until);
        if (before <= 0) ModSounds.playRarely(zombie, ModSounds.BARRIER, 100, 0.7F, 1);
        return data.barrier() - before;
    }

    private static float maxHealth(Zombie zombie, ZombieData data) {
        return zombie.getMaxHealth() * data.healthScale();
    }

    /** [과치유]로 쌓이는 보호막의 한도 */
    static float overhealLimit(Zombie zombie, ZombieData data, int lv) {
        return maxHealth(zombie, data) * 0.1F * lv;
    }

    /** 다른 좀비를 치유하고 치유한 좀비가 받을 경험치를 돌려준다. 보호막은 근처에서 싸울 때만 절반을 센다. */
    static float healOther(Zombie healer, ZombieData healerData, Zombie zombie, ZombieData data, float amount) {
        float healed = Math.min(amount, Math.max(0, (zombie.getMaxHealth() - zombie.getHealth()) * data.healthScale()));
        if (healed > 0) zombie.heal(healed);
        int overheal = healerData.level(SpecialAbilities.OVERHEAL);
        float shield = overheal == 0 ? 0
                : addBarrier(zombie, data, amount - healed, overhealLimit(zombie, data, overheal));
        if (shield > 0) data.overhealed = true;
        // [나눔]은 가장 많이 회복시킨 한 마리만 센다.
        if (zombie != healer) healerData.shareHeal = Math.max(healerData.shareHeal, healed);
        return healed + (shield > 0 && isFightNear(healer) ? shield / 2 : 0);
    }

    /** 가만히 있는 좀비에게 보호막을 채워 주기만 해도 끝없이 자라는 것을 막는다. */
    private static boolean isFightNear(Zombie healer) {
        boolean[] fight = {false};
        Nearby.zombies(healer, FIGHT_RANGE, (zombie, data) -> fight[0] |= isFighting(zombie));
        return fight[0];
    }

    private static boolean isFighting(Zombie zombie) {
        return zombie.getLastHurtMob() != null && zombie.tickCount - zombie.getLastHurtMobTimestamp() < FIGHT_TICKS
                || zombie.getLastHurtByMob() != null && zombie.tickCount - zombie.getLastHurtByMobTimestamp() < FIGHT_TICKS;
    }

    /** 방어막이 먼저 막고 남은 피해를 돌려준다. */
    static float absorb(Zombie zombie, ZombieData data, float damage) {
        if (data.barrier() <= 0) return damage;
        float blocked = Math.min(damage, data.barrier());
        data.setBarrier(data.barrier() - blocked, data.barrierUntil());
        if (data.barrier() <= 0) ModSounds.playRarely(zombie, ModSounds.BARRIER_BREAK, 40, 1, 1);
        return damage - blocked;
    }

    public static void onSecond(Zombie zombie, ZombieData data) {
        if (data.barrier() > 0 && zombie.level().getGameTime() >= data.barrierUntil()) data.setBarrier(0, 0);
        if (data.auraHeal > 0) {
            ZombieData healerData = ZombieData.ready(data.auraHealer);
            if (healerData != null) healOther(data.auraHealer, healerData, zombie, data, data.auraHeal);
            data.auraHeal = 0;
            data.auraHealer = null;
        }
        if (data.shareHeal > 0) {
            int sharing = data.level(SpecialAbilities.SHARING);
            if (sharing > 0) healSelf(zombie, data, data.shareHeal * 0.1F * sharing);
            data.shareHeal = 0;
        }
    }
}
