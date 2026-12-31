package levelzombies.ability;

import net.minecraft.network.chat.MutableComponent;
import levelzombies.data.ZombieData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;

import java.util.Set;

/**
 * 레벨업으로 얻는 능력 하나. 필요한 메서드만 덮어쓴다.
 * lv는 1부터 시작한다.
 */
public abstract class Ability {
    /** 소환수까지 좀비를 부르면 끝없이 늘어난다. 곧 사라지는 소환수는 플레이어를 삼키지 않는다. */
    private static final Set<String> NOT_FOR_MINIONS = Set.of("raise_dead", "summoner", "twin", "offering", "absorption", "fellowship", "domain", "copy", "doom");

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

    public MutableComponent name() {
        return Component.translatable("levelzombies.ability." + id);
    }

    /** 한 좀비에게 함께 붙지 않는가 */
    final boolean clashes(Ability other) {
        return conflicts.contains(other.id) || other.conflicts.contains(id);
    }

    /** 지금 이 좀비가 뽑을 수 있는가 */
    public boolean canDraw(Zombie zombie, ZombieData data) {
        if (data.isMinion() && (tier == Tier.MYTHIC || NOT_FOR_MINIONS.contains(id))) return false;
        if (!data.kind().allows(this) || data.ownLevel(this) >= maxLevel || data.level(this) >= maxLevel) return false;
        return data.abilities().keySet().stream().noneMatch(this::clashes);
    }

    /** 수치가 바뀌는 상황이 있으면 ZombieStats.refresh를 다시 불러야 한다. */
    public void addStats(Stats stats, ZombieData data, int lv) {
    }

    /** 직접 때리거나 쏜 공격이 실제로 피해를 줬을 때 */
    public void onHit(Zombie zombie, ZombieData data, LivingEntity victim, float damage, int lv) {
    }

    /** 직접 때릴 때 피해에 곱하는 값. 방어구 계산 전 */
    public float damageMultiplier(LivingEntity victim, int lv) {
        return 1;
    }

    /** 직접 때릴 때 더하는 피해. 막힌 공격에는 더하지 않는다. */
    public float bonusDamage(int lv) {
        return 0;
    }

    /** 받는 피해에 곱하는 값. 방어구 계산 전 */
    public float hurtMultiplier(Zombie zombie, DamageSource source, int lv) {
        return 1;
    }

    /** 뽑아서 얻거나 레벨이 올랐을 때. 좀비가 아직 월드에 없을 수 있다. */
    public void onGain(Zombie zombie, ZombieData data, int lv) {
    }

    /** 피해를 입었을 때. damage는 방어구까지 계산한 값 */
    public void onHurt(Zombie zombie, ZombieData data, DamageSource source, float damage, int lv) {
    }

    /** 처치했을 때 */
    public void onKill(Zombie zombie, ZombieData data, LivingEntity victim, int lv) {
    }

    /** 죽었을 때 */
    public void onDeath(Zombie zombie, int lv) {
    }

    public void onTick(Zombie zombie, ZombieData data, int lv) {
    }

    /** 1초마다 */
    public void onSecond(Zombie zombie, ZombieData data, int lv) {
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
