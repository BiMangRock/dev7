package levelzombies.ability;

import levelzombies.data.ZombieData;
import levelzombies.net.Scene;
import levelzombies.net.Stage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** 특수 좀비의 액티브와 상위 스킬. 잠깐 멈춰 서서 시전하고, 끝나면 효과가 난다. */
abstract class Active extends Ability {
    /** 시전하는 동안의 자세와 바닥 표시. 시전하지 않는 스킬은 null */
    @Nullable
    private final Scene ready;

    Active(String id, Tier tier, @Nullable Scene ready, String... conflicts) {
        super(id, tier, 5, conflicts);
        this.ready = ready;
    }

    Active(String id, Tier tier, @Nullable Scene ready, int maxLevel) {
        super(id, tier, maxLevel);
        this.ready = ready;
    }

    @Override
    public boolean canDraw(Zombie zombie, ZombieData data) {
        return data.kind().isSpecial() && super.canDraw(zombie, data);
    }

    /** 상한, 좀비 종류, 함께 못 붙는 능력만 본다. */
    final boolean isDrawable(Zombie zombie, ZombieData data) {
        return super.canDraw(zombie, data);
    }

    /** 바닥 표시의 반지름(블록). 크기가 정해진 표시는 0 */
    double reach(ZombieData data) {
        return 0;
    }

    /** 시전이 끝났을 때 */
    abstract void finish(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int lv);

    boolean canCast(Zombie zombie, ZombieData data) {
        return data.casting == null && !Minions.isGathered(zombie, data) && !data.isOnCooldown(this, zombie.level().getGameTime()) && !zombie.isNoAi();
    }

    /** 재사용 시간은 시전을 시작할 때부터 흐른다. 끊겨도 돌려받지 않는다. */
    void cast(Zombie zombie, ZombieData data, @Nullable LivingEntity target, int castTicks, int cooldown) {
        cast(zombie, data, target, List.of(), castTicks, cooldown);
    }

    /** places는 화면에 표시할, 스킬이 떨어질 자리들 */
    void cast(Zombie zombie, ZombieData data, @Nullable LivingEntity target, List<Vec3> places, int castTicks, int cooldown) {
        long now = zombie.level().getGameTime();
        data.useCooldown(this, now, cooldown);
        data.casting = this;
        data.castUntil = now + castTicks;
        data.castTarget = target;
        data.castPlaces = places;
        if (ready != null) Stage.show(ready, zombie, target, castTicks / 20.0, reach(data), places);
    }

    static void cancel(ZombieData data) {
        data.casting = null;
        data.castTarget = null;
    }

    static void onTick(Zombie zombie, ZombieData data) {
        if (!(data.casting instanceof Active active)) return;
        if (zombie.level().getGameTime() < data.castUntil) return;
        LivingEntity target = data.castTarget;
        cancel(data);
        int lv = data.level(active);
        if (lv > 0) active.finish(zombie, data, target, lv);
    }
}
