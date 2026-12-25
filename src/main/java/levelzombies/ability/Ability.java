package levelzombies.ability;

import levelzombies.data.ZombieData;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;

import java.util.Set;

/**
 * 레벨업으로 얻는 능력 하나. 필요한 메서드만 덮어쓴다.
 * lv는 1부터 시작한다.
 */
public abstract class Ability {
    public final String id;
    public final Tier tier;
    public final int maxLevel;
    /** 함께 붙지 않는 능력 */
    private final Set<String> conflicts;

    protected Ability(String id, Tier tier, int maxLevel, String... conflicts) {
        this.id = id;
        this.tier = tier;
        this.maxLevel = maxLevel;
        this.conflicts = Set.of(conflicts);
    }

    public TranslatableComponent name() {
        return new TranslatableComponent("levelzombies.ability." + id);
    }

    /** 지금 이 좀비가 뽑을 수 있는가 */
    public boolean canDraw(Zombie zombie, ZombieData data) {
        if (data.level(this) >= maxLevel) return false;
        return data.abilities().keySet().stream()
                .noneMatch(other -> conflicts.contains(other.id) || other.conflicts.contains(id));
    }

    public void addStats(Stats stats, int lv) {
    }

    /** 직접 때리거나 쏜 공격이 실제로 피해를 줬을 때 */
    public void onHit(Zombie zombie, LivingEntity victim, float damage, int lv) {
    }

    /** 1초마다 */
    public void onSecond(Zombie zombie, int lv) {
    }

    /** 처치했을 때 더 받는 경험치 */
    public float killExperience(LivingEntity victim, int lv) {
        return 0;
    }

    /** 레벨별 수치 표에서 값을 꺼낸다. */
    protected static double at(int lv, double... values) {
        return values[Math.min(lv, values.length) - 1];
    }
}
